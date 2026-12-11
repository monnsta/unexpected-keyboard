package juloo.keyboard2;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.preference.PreferenceManager;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class SettingsBackup
{
	private static final int FORMAT_VERSION = 1;
	private static final int MAX_ENTRIES = 20000;
	private static final long MAX_ENTRY_BYTES = 256L * 1024L * 1024L;
	private static final long MAX_TOTAL_BYTES = 1024L * 1024L * 1024L;
	private static final int MAX_MANIFEST_BYTES = 1024 * 1024;
	private static final int MAX_PREFERENCES_BYTES = 16 * 1024 * 1024;
	private static final int BUFFER_SIZE = 8192;
	private static final String[] DATA_DIRECTORIES = {"files", "databases", "no_backup"};

	private SettingsBackup() {}

	public static void exportToUri(Context context, Uri uri)
			throws IOException, JSONException
	{
		OutputStream output = context.getContentResolver().openOutputStream(uri);
		if (output == null)
			throw new IOException("Couldn't create the backup file");

		ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(output));
		ArchiveCounter counter = new ArchiveCounter();
		try
		{
			List<Storage> storages = getStorages(context);
			JSONObject manifest = new JSONObject();
			JSONArray storageNames = new JSONArray();
			JSONArray directories = new JSONArray();
			for (Storage storage : storages)
				storageNames.put(storage.name);
			for (String directory : DATA_DIRECTORIES)
				directories.put(directory);
			manifest.put("formatVersion", FORMAT_VERSION);
			manifest.put("createdAt", System.currentTimeMillis());
			manifest.put("packageName", context.getPackageName());
			manifest.put("storages", storageNames);
			manifest.put("dataDirectories", directories);
			writeZipBytes(zip, "manifest.json",
					manifest.toString().getBytes(StandardCharsets.UTF_8), counter);

			for (Storage storage : storages)
			{
				JSONObject preferences = encodePreferences(storage);
				writeZipBytes(zip, storage.name + "/preferences.json",
						preferences.toString().getBytes(StandardCharsets.UTF_8), counter);
				for (String directory : DATA_DIRECTORIES)
					addDirectoryToZip(zip, storage,
							new File(storage.dataDir, directory), directory, counter);
			}
			zip.finish();
		}
		finally
		{
			zip.close();
		}
	}

	public static PreparedRestore prepareRestore(Context context, Uri uri)
			throws IOException, JSONException
	{
		File cache = context.getCacheDir();
		if (!cache.exists() && !cache.mkdirs())
			throw new IOException("Couldn't create a temporary restore directory");
		File staging = new File(cache, "settings-restore-" + System.nanoTime());
		if (!staging.mkdirs())
			throw new IOException("Couldn't create a temporary restore directory");

		boolean prepared = false;
		try
		{
			InputStream input = context.getContentResolver().openInputStream(uri);
			if (input == null)
				throw new IOException("Couldn't open the selected backup");
			byte[] manifestBytes = null;
			ArchiveCounter counter = new ArchiveCounter();
			Set<String> entryNames = new HashSet<String>();
			ZipInputStream zip = new ZipInputStream(new BufferedInputStream(input));
			try
			{
				ZipEntry entry;
				while ((entry = zip.getNextEntry()) != null)
				{
					counter.addEntry();
					String name = entry.getName();
					if (!entryNames.add(name))
						throw new IOException("The backup contains duplicate entries");
					if (name.equals("manifest.json"))
					{
						if (entry.isDirectory())
							throw new IOException("The backup manifest is invalid");
						manifestBytes = readZipEntry(zip, MAX_MANIFEST_BYTES, counter);
					}
					else
					{
						if (!isSafeArchivePath(name))
							throw new IOException("The backup contains an unsafe file path");
						long entryLimit = name.endsWith("/preferences.json")
								? MAX_PREFERENCES_BYTES : MAX_ENTRY_BYTES;
						File destination = new File(staging, name);
						if (!isWithin(staging, destination))
							throw new IOException("The backup contains an unsafe file path");
						if (entry.isDirectory())
						{
							if (destination.exists() && !destination.isDirectory())
								throw new IOException("The backup contains conflicting paths");
							if (!destination.mkdirs() && !destination.isDirectory())
								throw new IOException("Couldn't unpack the backup");
						}
						else
						{
							if (destination.exists())
								throw new IOException("The backup contains conflicting paths");
							File parent = destination.getParentFile();
							if (!parent.exists() && !parent.mkdirs())
								throw new IOException("Couldn't unpack the backup");
							FileOutputStream file = new FileOutputStream(destination);
							try { copyLimited(zip, file, entryLimit, counter); }
							finally { file.close(); }
						}
					}
					zip.closeEntry();
				}
			}
			finally
			{
				zip.close();
			}

			if (manifestBytes == null)
				throw new IOException("This is not an Unexpected Keyboard backup");
			JSONObject manifest = new JSONObject(
					new String(manifestBytes, StandardCharsets.UTF_8));
			if (manifest.getInt("formatVersion") != FORMAT_VERSION)
				throw new IOException("This backup format is not supported");

			Set<String> storageNames = readStorageNames(manifest);
			if (!storageNames.contains("credential"))
				throw new IOException("The backup is missing its main storage");
			if (storageNames.contains("device_protected")
					&& Build.VERSION.SDK_INT < 24)
				throw new IOException("This backup requires Android 7.0 or newer");

			JSONArray directories = manifest.getJSONArray("dataDirectories");
			Set<String> roots = new HashSet<String>();
			for (int i = 0; i < directories.length(); i++)
			{
				String root = directories.getString(i);
				if (!Arrays.asList(DATA_DIRECTORIES).contains(root) || !roots.add(root))
					throw new IOException("The backup directory list is invalid");
			}
			if (roots.size() != DATA_DIRECTORIES.length)
				throw new IOException("The backup is missing stored app data");

			for (String storageName : storageNames)
			{
				File storageDirectory = new File(staging, storageName);
				if (!storageDirectory.isDirectory())
					throw new IOException("The backup is missing a storage section");
				File preferencesFile = new File(storageDirectory, "preferences.json");
				if (!preferencesFile.isFile())
					throw new IOException("The backup is missing its preferences");
				for (String root : DATA_DIRECTORIES)
				{
					if (!new File(storageDirectory, root).isDirectory())
						throw new IOException("The backup is missing stored app data");
				}
				validatePreferences(readJsonFile(preferencesFile, MAX_PREFERENCES_BYTES));
			}

			if (!storageNames.contains("device_protected")
					&& new File(staging, "device_protected").exists())
				throw new IOException("The backup contains an unknown storage section");

			JSONObject credentialPreferences = readJsonFile(
					new File(staging, "credential/preferences.json"),
					MAX_PREFERENCES_BYTES);
			JSONObject devicePreferences = storageNames.contains("device_protected")
					? readJsonFile(new File(staging, "device_protected/preferences.json"),
							MAX_PREFERENCES_BYTES)
					: null;

			prepared = true;
			return new PreparedRestore(staging, credentialPreferences,
					devicePreferences, storageNames.contains("device_protected"));
		}
		finally
		{
			if (!prepared)
				deleteRecursively(staging);
		}
	}

	static boolean isSafeArchivePath(String path)
	{
		if (path == null || path.isEmpty() || path.startsWith("/")
				|| path.indexOf('\\') >= 0 || path.indexOf('\0') >= 0
				|| path.indexOf(':') >= 0)
			return false;
		String normalized = path.endsWith("/")
				? path.substring(0, path.length() - 1) : path;
		if (normalized.isEmpty())
			return false;
		String[] parts = normalized.split("/", -1);
		for (String part : parts)
			if (part.isEmpty() || part.equals(".") || part.equals(".."))
				return false;
		if (!(parts[0].equals("credential")
				|| parts[0].equals("device_protected")))
			return false;
		if (parts.length < 2)
			return false;
		if (parts[1].equals("preferences.json"))
			return parts.length == 2 && !path.endsWith("/");
		if (!Arrays.asList(DATA_DIRECTORIES).contains(parts[1]))
			return false;
		return true;
	}

	private static List<Storage> getStorages(Context context)
	{
		List<Storage> storages = new ArrayList<Storage>();
		storages.add(new Storage("credential", context));
		if (Build.VERSION.SDK_INT >= 24)
			storages.add(new Storage("device_protected",
					context.createDeviceProtectedStorageContext()));
		return storages;
	}

	private static JSONObject encodePreferences(Storage storage)
			throws JSONException, IOException
	{
		JSONObject result = new JSONObject();
		for (String name : getPreferenceNames(storage))
		{
			SharedPreferences preferences =
					storage.context.getSharedPreferences(name, Context.MODE_PRIVATE);
			JSONObject values = new JSONObject();
			for (Map.Entry<String, ?> entry : preferences.getAll().entrySet())
				values.put(entry.getKey(), encodePreferenceValue(entry.getValue()));
			result.put(name, values);
		}
		return result;
	}

	private static JSONObject encodePreferenceValue(Object value)
			throws JSONException, IOException
	{
		JSONObject result = new JSONObject();
		if (value instanceof Boolean)
			result.put("type", "boolean").put("value", value);
		else if (value instanceof Integer)
			result.put("type", "integer").put("value", value);
		else if (value instanceof Long)
			result.put("type", "long").put("value", value);
		else if (value instanceof Float)
			result.put("type", "float").put("value", ((Float)value).doubleValue());
		else if (value instanceof String)
			result.put("type", "string").put("value", value);
		else if (value instanceof Set)
		{
			JSONArray values = new JSONArray();
			for (Object item : (Set<?>)value)
			{
				if (!(item instanceof String))
					throw new IOException("A stored preference has an unsupported value");
				values.put(item);
			}
			result.put("type", "string_set").put("value", values);
		}
		else
			throw new IOException("A stored preference has an unsupported value");
		return result;
	}

	private static void validatePreferences(JSONObject preferences)
			throws JSONException, IOException
	{
		for (java.util.Iterator<String> names = preferences.keys(); names.hasNext(); )
		{
			String name = names.next();
			if (!isValidPreferenceName(name))
				throw new IOException("The backup contains an invalid preference name");
			JSONObject values = preferences.getJSONObject(name);
			for (java.util.Iterator<String> keys = values.keys(); keys.hasNext(); )
			{
				String key = keys.next();
				if (key.isEmpty())
					throw new IOException("The backup contains an invalid preference key");
				decodePreferenceValue(values.getJSONObject(key));
			}
		}
	}

	private static Object decodePreferenceValue(JSONObject value)
			throws JSONException, IOException
	{
		switch (value.getString("type"))
		{
			case "boolean": return value.getBoolean("value");
			case "integer": return value.getInt("value");
			case "long": return value.getLong("value");
			case "float": return (float)value.getDouble("value");
			case "string": return value.getString("value");
			case "string_set":
			{
				JSONArray array = value.getJSONArray("value");
				Set<String> result = new LinkedHashSet<String>();
				for (int i = 0; i < array.length(); i++)
					result.add(array.getString(i));
				return result;
			}
			default: throw new IOException("The backup contains an unknown preference type");
		}
	}

	private static Set<String> getPreferenceNames(Storage storage)
	{
		Set<String> names = new LinkedHashSet<String>();
		names.add(PreferenceManager.getDefaultSharedPreferencesName(storage.context));
		names.add("dictionaries");
		names.add("pinned_clipboards");
		File directory = new File(storage.dataDir, "shared_prefs");
		File[] files = directory.listFiles();
		if (files != null)
			for (File file : files)
			{
				String name = file.getName();
				if (file.isFile() && name.endsWith(".xml"))
				{
					name = name.substring(0, name.length() - 4);
					if (isValidPreferenceName(name))
						names.add(name);
				}
			}
		return names;
	}

	private static boolean isValidPreferenceName(String name)
	{
		if (name == null || name.isEmpty())
			return false;
		for (int i = 0; i < name.length(); i++)
		{
			char c = name.charAt(i);
			if (!(Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '.'))
				return false;
		}
		return true;
	}

	private static Set<String> readStorageNames(JSONObject manifest)
			throws JSONException, IOException
	{
		JSONArray names = manifest.getJSONArray("storages");
		Set<String> result = new LinkedHashSet<String>();
		for (int i = 0; i < names.length(); i++)
		{
			String name = names.getString(i);
			if (!(name.equals("credential") || name.equals("device_protected"))
					|| !result.add(name))
				throw new IOException("The backup storage list is invalid");
		}
		return result;
	}

	private static JSONObject readJsonFile(File file, int limit)
			throws IOException, JSONException
	{
		FileInputStream input = new FileInputStream(file);
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		try { copyLimited(input, output, limit, null); }
		finally { input.close(); }
		return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
	}

	private static void addDirectoryToZip(ZipOutputStream zip, Storage storage,
			File directory, String directoryName, ArchiveCounter counter)
			throws IOException
	{
		String prefix = storage.name + "/" + directoryName + "/";
		writeZipDirectory(zip, prefix, counter);
		if (directory.isDirectory())
			addDirectoryContents(zip, directory, directory, prefix, counter,
					new HashSet<String>());
	}

	private static void addDirectoryContents(ZipOutputStream zip, File root,
			File directory, String prefix, ArchiveCounter counter, Set<String> visited)
			throws IOException
	{
		String canonical = directory.getCanonicalPath();
		if (!isWithin(root, directory) || !visited.add(canonical))
			return;
		File[] children = directory.listFiles();
		if (children == null)
			throw new IOException("Couldn't read app data for the backup");
		Arrays.sort(children, new Comparator<File>()
		{
			@Override
			public int compare(File a, File b)
			{
				return a.getName().compareTo(b.getName());
			}
		});
		for (File child : children)
		{
			if (!isWithin(root, child))
				continue;
			if (child.isDirectory())
			{
				String childPrefix = prefix + child.getName() + "/";
				writeZipDirectory(zip, childPrefix, counter);
				addDirectoryContents(zip, root, child, childPrefix, counter, visited);
			}
			else if (child.isFile())
			{
				if (!isSafeArchivePath(prefix + child.getName()))
					throw new IOException("App data contains an unsupported file name");
				ZipEntry entry = new ZipEntry(prefix + child.getName());
				zip.putNextEntry(entry);
				counter.addEntry();
				FileInputStream input = new FileInputStream(child);
				try { copyLimited(input, zip, MAX_ENTRY_BYTES, counter); }
				finally { input.close(); }
				zip.closeEntry();
			}
		}
	}

	private static void writeZipDirectory(ZipOutputStream zip, String name,
			ArchiveCounter counter) throws IOException
	{
		zip.putNextEntry(new ZipEntry(name));
		counter.addEntry();
		zip.closeEntry();
	}

	private static void writeZipBytes(ZipOutputStream zip, String name,
			byte[] bytes, ArchiveCounter counter) throws IOException
	{
		zip.putNextEntry(new ZipEntry(name));
		counter.addEntry();
		counter.addBytes(bytes.length);
		zip.write(bytes);
		zip.closeEntry();
	}

	private static byte[] readZipEntry(InputStream input, int limit,
			ArchiveCounter counter) throws IOException
	{
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		copyLimited(input, output, limit, counter);
		return output.toByteArray();
	}

	private static long copyLimited(InputStream input, OutputStream output,
			long limit, ArchiveCounter counter) throws IOException
	{
		byte[] buffer = new byte[BUFFER_SIZE];
		long total = 0;
		int read;
		while ((read = input.read(buffer)) != -1)
		{
			total += read;
			if (total > limit)
				throw new IOException("A backup entry is too large");
			if (counter != null)
				counter.addBytes(read);
			output.write(buffer, 0, read);
		}
		return total;
	}

	private static boolean isWithin(File root, File file) throws IOException
	{
		String rootPath = root.getCanonicalPath();
		String filePath = file.getCanonicalPath();
		return filePath.equals(rootPath) || filePath.startsWith(rootPath + File.separator);
	}

	private static void copyDirectory(File source, File destination)
			throws IOException
	{
		if (!source.isDirectory())
			throw new IOException("The backup is missing stored app data");
		if (!destination.mkdirs() && !destination.isDirectory())
			throw new IOException("Couldn't prepare the restored app data");
		File[] children = source.listFiles();
		if (children == null)
			throw new IOException("Couldn't read the staged app data");
		for (File child : children)
		{
			File target = new File(destination, child.getName());
			if (child.isDirectory())
				copyDirectory(child, target);
			else if (child.isFile())
			{
				FileInputStream input = new FileInputStream(child);
				FileOutputStream output = new FileOutputStream(target);
				try
				{
					byte[] buffer = new byte[BUFFER_SIZE];
					int read;
					while ((read = input.read(buffer)) != -1)
						output.write(buffer, 0, read);
				}
				finally
				{
					input.close();
					output.close();
				}
			}
		}
	}

	private static void applyPreferences(Storage storage, JSONObject preferences)
			throws JSONException, IOException
	{
		Set<String> names = getPreferenceNames(storage);
		for (java.util.Iterator<String> it = preferences.keys(); it.hasNext(); )
			names.add(it.next());
		for (String name : names)
		{
			JSONObject values = preferences.optJSONObject(name);
			SharedPreferences.Editor editor = storage.context
					.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear();
			if (values != null)
			{
				for (java.util.Iterator<String> keys = values.keys(); keys.hasNext(); )
				{
					String key = keys.next();
					Object value = decodePreferenceValue(values.getJSONObject(key));
					if (value instanceof Boolean)
						editor.putBoolean(key, (Boolean)value);
					else if (value instanceof Integer)
						editor.putInt(key, (Integer)value);
					else if (value instanceof Long)
						editor.putLong(key, (Long)value);
					else if (value instanceof Float)
						editor.putFloat(key, (Float)value);
					else if (value instanceof String)
						editor.putString(key, (String)value);
					else if (value instanceof Set)
						editor.putStringSet(key, (Set<String>)value);
				}
			}
			if (!editor.commit())
				throw new IOException("Couldn't restore app preferences");
		}
	}

	private static void replaceDirectory(File source, File destination,
			File old, File incoming) throws IOException
	{
		deleteRecursively(old);
		deleteRecursively(incoming);
		copyDirectory(source, incoming);
		boolean hadPrevious = destination.exists();
		if (hadPrevious && !destination.renameTo(old))
		{
			deleteRecursively(incoming);
			throw new IOException("Couldn't replace existing app data");
		}
		if (!incoming.renameTo(destination))
		{
			if (hadPrevious)
				old.renameTo(destination);
			deleteRecursively(incoming);
			throw new IOException("Couldn't install restored app data");
		}
	}

	private static void rollbackDirectory(File destination, File old)
	{
		deleteRecursively(destination);
		if (old.exists())
			old.renameTo(destination);
	}

	private static boolean deleteRecursively(File file)
	{
		if (file == null || !file.exists())
			return true;
		if (file.isDirectory())
		{
			File[] children = file.listFiles();
			if (children != null)
				for (File child : children)
					if (!deleteRecursively(child))
						return false;
		}
		return file.delete();
	}

	private static final class ArchiveCounter
	{
		int entries;
		long bytes;

		void addEntry() throws IOException
		{
			if (++entries > MAX_ENTRIES)
				throw new IOException("The backup contains too many files");
		}

		void addBytes(long count) throws IOException
		{
			bytes += count;
			if (bytes > MAX_TOTAL_BYTES)
				throw new IOException("The backup is too large");
		}
	}

	private static final class Storage
	{
		final String name;
		final Context context;
		final File dataDir;

		Storage(String name, Context context)
		{
			this.name = name;
			this.context = context;
			this.dataDir = context.getFilesDir().getParentFile();
		}
	}

	public static final class PreparedRestore implements Closeable
	{
		private final File staging;
		private final JSONObject credentialPreferences;
		private final JSONObject devicePreferences;
		private final boolean hasDeviceProtectedStorage;
		private boolean closed;

		PreparedRestore(File staging, JSONObject credentialPreferences,
				JSONObject devicePreferences, boolean hasDeviceProtectedStorage)
		{
			this.staging = staging;
			this.credentialPreferences = credentialPreferences;
			this.devicePreferences = devicePreferences;
			this.hasDeviceProtectedStorage = hasDeviceProtectedStorage;
		}

		public void restore(Context context) throws IOException, JSONException
		{
			if (closed)
				throw new IOException("The prepared backup is no longer available");
			List<Storage> storages = getStorages(context);
			Map<String, JSONObject> previousPreferences =
					new LinkedHashMap<String, JSONObject>();
			List<DirectoryReplacement> replacements =
					new ArrayList<DirectoryReplacement>();
			String token = Long.toString(System.nanoTime());
			boolean success = false;
			try
			{
				for (Storage storage : storages)
				{
					previousPreferences.put(storage.name, encodePreferences(storage));
					File sourceStorage = new File(staging,
							storage.name.equals("device_protected")
									&& !hasDeviceProtectedStorage
									? "credential" : storage.name);
					for (String directory : DATA_DIRECTORIES)
					{
						File destination = new File(storage.dataDir, directory);
						File old = new File(storage.dataDir,
								".settings-backup-old-" + token + "-" + storage.name + "-" + directory);
						File incoming = new File(storage.dataDir,
								".settings-backup-new-" + token + "-" + storage.name + "-" + directory);
						if (!storage.dataDir.exists() && !storage.dataDir.mkdirs())
							throw new IOException("Couldn't access app storage");
						replaceDirectory(new File(sourceStorage, directory),
								destination, old, incoming);
						replacements.add(new DirectoryReplacement(destination, old));
					}
				}

				for (Storage storage : storages)
				{
					JSONObject preferences = storage.name.equals("device_protected")
							? (hasDeviceProtectedStorage ? devicePreferences
									: credentialPreferences)
							: credentialPreferences;
					applyPreferences(storage, preferences);
				}
				success = true;
			}
			catch (Exception error)
			{
				for (Storage storage : storages)
				{
					JSONObject previous = previousPreferences.get(storage.name);
					if (previous != null)
						try { applyPreferences(storage, previous); }
						catch (Exception ignored) {}
				}
				for (int i = replacements.size() - 1; i >= 0; i--)
				{
					DirectoryReplacement replacement = replacements.get(i);
					rollbackDirectory(replacement.destination, replacement.old);
				}
				if (error instanceof IOException)
					throw (IOException)error;
				if (error instanceof JSONException)
					throw (JSONException)error;
				throw new IOException("Couldn't restore the backup", error);
			}
			finally
			{
				if (success)
					for (DirectoryReplacement replacement : replacements)
						deleteRecursively(replacement.old);
				close();
			}
		}

		@Override
		public void close()
		{
			if (!closed)
			{
				closed = true;
				deleteRecursively(staging);
			}
		}
	}

	private static final class DirectoryReplacement
	{
		final File destination;
		final File old;

		DirectoryReplacement(File destination, File old)
		{
			this.destination = destination;
			this.old = old;
		}
	}
}
