package juloo.keyboard2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class ThemePack
{
  private static final int MAX_ENTRIES = 64;
  private static final int MAX_ENTRY_BYTES = 10 * 1024 * 1024;
  private static final int MAX_PACK_BYTES = 25 * 1024 * 1024;
  private static final int MAX_MANIFEST_BYTES = 1024 * 1024;

  public final String id;
  public final String name;
  public final String description;

  public final Integer keyboardBackground;
  public final Integer keyboardGradientStart;
  public final Integer keyboardGradientEnd;
  public final Integer keyBackgroundColor;
  public final Integer keyPressedBackground;
  public final Integer actionKeyBackground;
  public final Integer spacebarBackground;
  public final Integer labelColor;
  public final Integer pressedLabelColor;
  public final Integer activatedLabelColor;
  public final Integer lockedLabelColor;
  public final Integer subLabelColor;
  public final Integer secondaryLabelColor;
  public final Integer greyedLabelColor;
  public final Integer borderLeftColor;
  public final Integer borderTopColor;
  public final Integer borderRightColor;
  public final Integer borderBottomColor;
  public final Integer navigationBarColor;
  public final Integer suggestionsBackground;
  public final Integer suggestionsLabelColor;
  public final Integer suggestionsSecondaryLabelColor;
  public final Integer keyGradientStart;
  public final Integer keyGradientEnd;

  public final Float borderRadiusDp;
  public final Float borderWidthDp;
  public final Float pressedBorderWidthDp;
  public final Float actionBorderWidthDp;
  public final Float spacebarBorderWidthDp;
  public final Boolean lightNavigationBar;

  public final Typeface labelFont;
  public final Typeface subLabelFont;
  public final Typeface specialFont;
  public final Typeface iconFont;
  public final Bitmap keyboardBackgroundImage;
  public final Bitmap keyBackgroundImage;
  public final Map<String, String> icons;

  public static final class Info
  {
    public final String id;
    public final String name;
    public final String description;

    Info(String id, String name, String description)
    {
      this.id = id;
      this.name = name;
      this.description = description;
    }
  }

  private ThemePack(Context context, File directory, JSONObject manifest)
  {
    id = manifest.optString("id");
    name = manifest.optString("name");
    description = manifest.optString("description", "");

    JSONObject colors = manifest.optJSONObject("colors");
    JSONObject shape = manifest.optJSONObject("shape");
    JSONObject fonts = manifest.optJSONObject("fonts");
    JSONObject images = manifest.optJSONObject("images");

    keyboardBackground = color(colors, "keyboardBackground");
    keyboardGradientStart = color(colors, "keyboardGradientStart");
    keyboardGradientEnd = color(colors, "keyboardGradientEnd");
    keyBackgroundColor = color(colors, "keyBackground");
    keyPressedBackground = color(colors, "keyPressedBackground");
    actionKeyBackground = color(colors, "actionKeyBackground");
    spacebarBackground = color(colors, "spacebarBackground");
    labelColor = color(colors, "label");
    pressedLabelColor = color(colors, "pressedLabel");
    activatedLabelColor = color(colors, "activatedLabel");
    lockedLabelColor = color(colors, "lockedLabel");
    subLabelColor = color(colors, "subLabel");
    secondaryLabelColor = color(colors, "secondaryLabel");
    greyedLabelColor = color(colors, "greyedLabel");
    borderLeftColor = color(colors, "borderLeft");
    borderTopColor = color(colors, "borderTop");
    borderRightColor = color(colors, "borderRight");
    borderBottomColor = color(colors, "borderBottom");
    navigationBarColor = color(colors, "navigationBar");
    suggestionsBackground = color(colors, "suggestionsBackground");
    suggestionsLabelColor = color(colors, "suggestionsLabel");
    suggestionsSecondaryLabelColor = color(colors, "suggestionsSecondaryLabel");
    keyGradientStart = color(colors, "keyGradientStart");
    keyGradientEnd = color(colors, "keyGradientEnd");

    borderRadiusDp = number(shape, "borderRadiusDp");
    borderWidthDp = number(shape, "borderWidthDp");
    pressedBorderWidthDp = number(shape, "pressedBorderWidthDp");
    actionBorderWidthDp = number(shape, "actionBorderWidthDp");
    spacebarBorderWidthDp = number(shape, "spacebarBorderWidthDp");
    lightNavigationBar = manifest.has("lightNavigationBar")
        ? Boolean.valueOf(manifest.optBoolean("lightNavigationBar")) : null;

    labelFont = loadFont(directory, fonts, "label");
    subLabelFont = loadFont(directory, fonts, "sublabel");
    specialFont = loadFont(directory, fonts, "special");
    iconFont = loadFont(directory, fonts, "icons");
    keyboardBackgroundImage = loadImage(directory, images, "keyboardBackground");
    keyBackgroundImage = loadImage(directory, images, "keyBackground");
    icons = readIcons(manifest.optJSONObject("icons"));
  }

  public static File getThemesDirectory(Context context)
  {
    Context storage = storageContext(context);
    return new File(storage.getFilesDir(), "themes");
  }

  private static Context storageContext(Context context)
  {
    if (Build.VERSION.SDK_INT >= 24)
      return context.createDeviceProtectedStorageContext();
    return context;
  }

  public static ThemePack load(Context context, String id)
  {
    if (!isValidId(id))
      return null;
    try
    {
      File directory = new File(getThemesDirectory(context), id);
      JSONObject manifest = readManifest(new File(directory, "theme.json"));
      if (!id.equals(manifest.optString("id")))
        return null;
      return new ThemePack(context, directory, manifest);
    }
    catch (Exception e)
    {
      return null;
    }
  }

  public static List<Info> list(Context context)
  {
    File directory = getThemesDirectory(context);
    File[] children = directory.listFiles();
    if (children == null)
      return Collections.emptyList();
    List<Info> result = new ArrayList<Info>();
    for (File child : children)
    {
      if (!child.isDirectory() || !isValidId(child.getName()))
        continue;
      try
      {
        JSONObject manifest = readManifest(new File(child, "theme.json"));
        String id = manifest.optString("id");
        String name = manifest.optString("name");
        if (child.getName().equals(id) && !name.trim().isEmpty())
          result.add(new Info(id, name, manifest.optString("description", "")));
      }
      catch (Exception _e) {}
    }
    Collections.sort(result, new Comparator<Info>()
        {
          @Override
          public int compare(Info a, Info b)
          {
            return a.name.compareToIgnoreCase(b.name);
          }
        });
    return result;
  }

  public static Info importFromUri(Context context, Uri uri, String displayName)
      throws IOException, JSONException
  {
    File base = getThemesDirectory(context);
    if (!base.exists() && !base.mkdirs())
      throw new IOException("Can't create the themes directory");

    File staging = new File(base, ".import-" + System.nanoTime());
    if (!staging.mkdirs())
      throw new IOException("Can't create a temporary import directory");

    boolean imported = false;
    try
    {
      String lowerName = (displayName == null) ? "" : displayName.toLowerCase(Locale.ROOT);
      InputStream input = context.getContentResolver().openInputStream(uri);
      if (input == null)
        throw new IOException("Couldn't open the selected file");
      try
      {
        if (lowerName.endsWith(".json"))
        {
          File manifest = new File(staging, "theme.json");
          FileOutputStream output = new FileOutputStream(manifest);
          try { copyLimited(input, output, MAX_MANIFEST_BYTES); }
          finally { output.close(); }
        }
        else
          extractArchive(input, staging);
      }
      finally { input.close(); }

      JSONObject manifest = readManifest(new File(staging, "theme.json"));
      validateManifest(staging, manifest);

      String originalId = manifest.getString("id");
      String id = originalId;
      int suffix = 2;
      while (new File(base, id).exists())
      {
        String suffixText = "-" + suffix++;
        id = originalId.substring(0, Math.min(originalId.length(), 39 - suffixText.length()))
            + suffixText;
      }
      if (!id.equals(originalId))
      {
        manifest.put("id", id);
        writeManifest(new File(staging, "theme.json"), manifest);
      }

      File destination = new File(base, id);
      if (!staging.renameTo(destination))
        throw new IOException("Couldn't install the theme pack");
      imported = true;
      return new Info(id, manifest.getString("name"), manifest.optString("description", ""));
    }
    finally
    {
      if (!imported)
        deleteRecursively(staging);
    }
  }

  public static void exportToUri(Context context, String id, Uri uri)
      throws IOException
  {
    if (!isValidId(id))
      throw new IOException("No custom theme is selected");
    File directory = new File(getThemesDirectory(context), id);
    if (!new File(directory, "theme.json").isFile())
      throw new IOException("The selected theme no longer exists");

    OutputStream output = context.getContentResolver().openOutputStream(uri);
    if (output == null)
      throw new IOException("Couldn't create the destination file");
    ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(output));
    try
    {
      addToArchive(directory, directory, zip);
      zip.finish();
    }
    finally { zip.close(); }
  }

  public static void delete(Context context, String id) throws IOException
  {
    if (!isValidId(id))
      throw new IOException("No custom theme is selected");
    File directory = new File(getThemesDirectory(context), id);
    if (directory.exists() && !deleteRecursively(directory))
      throw new IOException("Couldn't remove the selected theme");
  }

  public static boolean isValidId(String id)
  {
    return id != null && id.matches("[a-z0-9][a-z0-9_-]{0,39}");
  }

  public static boolean isSafeRelativePath(String path)
  {
    if (path == null || path.length() == 0 || path.startsWith("/")
        || path.indexOf('\\') >= 0 || path.indexOf(':') >= 0)
      return false;
    String[] parts = path.split("/");
    for (String part : parts)
      if (part.length() == 0 || part.equals(".") || part.equals(".."))
        return false;
    return true;
  }

  private static void extractArchive(InputStream input, File destination)
      throws IOException
  {
    ZipInputStream zip = new ZipInputStream(new BufferedInputStream(input));
    byte[] buffer = new byte[8192];
    int entries = 0;
    int total = 0;
    ZipEntry entry;
    while ((entry = zip.getNextEntry()) != null)
    {
      if (++entries > MAX_ENTRIES)
        throw new IOException("The theme archive contains too many entries");
      if (entry.isDirectory())
        continue;
      String path = entry.getName();
      if (path.equals(".DS_Store") || path.startsWith("__MACOSX/"))
        continue;
      if (!isAllowedArchivePath(path))
        throw new IOException("Unsupported or unsafe file in theme archive: " + path);
      File target = new File(destination, path);
      ensureInside(destination, target);
      File parent = target.getParentFile();
      if (!parent.exists() && !parent.mkdirs())
        throw new IOException("Couldn't create a theme asset directory");
      FileOutputStream output = new FileOutputStream(target);
      int copied;
      try
      {
        copied = copyLimited(zip, output, Math.min(MAX_ENTRY_BYTES, MAX_PACK_BYTES - total));
      }
      finally { output.close(); }
      total += copied;
      if (total > MAX_PACK_BYTES)
        throw new IOException("The theme archive is too large");
      zip.closeEntry();
    }
  }

  private static boolean isAllowedArchivePath(String path)
  {
    if (!isSafeRelativePath(path))
      return false;
    if (path.equals("theme.json"))
      return true;
    String lower = path.toLowerCase(Locale.ROOT);
    return (lower.startsWith("fonts/") &&
        (lower.endsWith(".ttf") || lower.endsWith(".otf")))
        || (lower.startsWith("images/") &&
        (lower.endsWith(".png") || lower.endsWith(".jpg")
         || lower.endsWith(".jpeg") || lower.endsWith(".webp")));
  }

  private static void validateManifest(File directory, JSONObject manifest)
      throws IOException, JSONException
  {
    int version = manifest.optInt("formatVersion", 0);
    if (version != 1)
      throw new IOException("Unsupported theme format version: " + version);
    String id = manifest.optString("id");
    String name = manifest.optString("name");
    if (!isValidId(id))
      throw new IOException("Theme id must use lowercase letters, numbers, '-' or '_'");
    if (name.trim().isEmpty() || name.length() > 80)
      throw new IOException("Theme name must contain 1 to 80 characters");
    String description = manifest.optString("description", "");
    if (description.length() > 500)
      throw new IOException("Theme description is too long");

    JSONObject colors = manifest.optJSONObject("colors");
    if (colors != null)
    {
      Iterator<String> keys = colors.keys();
      while (keys.hasNext())
      {
        String key = keys.next();
        if (colors.isNull(key))
          continue;
        try { Color.parseColor(colors.getString(key)); }
        catch (Exception e) { throw new IOException("Invalid color for '" + key + "'"); }
      }
    }

    JSONObject shape = manifest.optJSONObject("shape");
    if (shape != null)
    {
      String[] keys = {"borderRadiusDp", "borderWidthDp", "pressedBorderWidthDp",
        "actionBorderWidthDp", "spacebarBorderWidthDp"};
      for (String key : keys)
      {
        if (!shape.has(key))
          continue;
        double value = shape.optDouble(key, -1);
        if (Double.isNaN(value) || Double.isInfinite(value)
            || value < 0 || value > 32)
          throw new IOException("Invalid shape value for '" + key + "'");
      }
    }

    JSONObject fonts = manifest.optJSONObject("fonts");
    validateAsset(directory, fonts, "label", ".ttf", ".otf");
    validateAsset(directory, fonts, "sublabel", ".ttf", ".otf");
    validateAsset(directory, fonts, "special", ".ttf", ".otf");
    validateAsset(directory, fonts, "icons", ".ttf", ".otf");
    JSONObject images = manifest.optJSONObject("images");
    validateAsset(directory, images, "keyboardBackground", ".png", ".jpg", ".jpeg", ".webp");
    validateAsset(directory, images, "keyBackground", ".png", ".jpg", ".jpeg", ".webp");

    JSONObject icons = manifest.optJSONObject("icons");
    if (icons != null)
    {
      if (icons.length() > 256)
        throw new IOException("A theme can define at most 256 icons");
      Iterator<String> keys = icons.keys();
      while (keys.hasNext())
      {
        String key = keys.next();
        String glyph = icons.optString(key, "");
        if (key.length() > 64 || glyph.length() == 0 || glyph.length() > 16)
          throw new IOException("Invalid icon mapping for '" + key + "'");
      }
    }
  }

  private static void validateAsset(File directory, JSONObject object,
      String key, String... extensions) throws IOException
  {
    if (object == null || !object.has(key) || object.isNull(key))
      return;
    String path = object.optString(key, "");
    if (!isSafeRelativePath(path))
      throw new IOException("Unsafe asset path for '" + key + "'");
    String lower = path.toLowerCase(Locale.ROOT);
    boolean accepted = false;
    for (String extension : extensions)
      accepted |= lower.endsWith(extension);
    if (!accepted)
      throw new IOException("Unsupported asset type for '" + key + "'");
    File file = new File(directory, path);
    ensureInside(directory, file);
    if (!file.isFile())
      throw new IOException("Missing theme asset: " + path);
  }

  private static void ensureInside(File directory, File file) throws IOException
  {
    String root = directory.getCanonicalPath() + File.separator;
    if (!file.getCanonicalPath().startsWith(root))
      throw new IOException("Unsafe file path in theme archive");
  }

  private static void addToArchive(File root, File file, ZipOutputStream zip)
      throws IOException
  {
    File[] children = file.listFiles();
    if (children == null)
      return;
    for (File child : children)
    {
      if (child.getName().startsWith("."))
        continue;
      if (child.isDirectory())
        addToArchive(root, child, zip);
      else
      {
        String path = root.toURI().relativize(child.toURI()).getPath();
        if (!isAllowedArchivePath(path))
          continue;
        zip.putNextEntry(new ZipEntry(path));
        FileInputStream input = new FileInputStream(child);
        try
        {
          byte[] buffer = new byte[8192];
          int count;
          while ((count = input.read(buffer)) != -1)
            zip.write(buffer, 0, count);
        }
        finally { input.close(); }
        zip.closeEntry();
      }
    }
  }

  private static JSONObject readManifest(File file) throws IOException, JSONException
  {
    if (!file.isFile() || file.length() > MAX_MANIFEST_BYTES)
      throw new IOException("theme.json is missing or too large");
    FileInputStream input = new FileInputStream(file);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    try
    {
      byte[] buffer = new byte[8192];
      int count;
      while ((count = input.read(buffer)) != -1)
        output.write(buffer, 0, count);
    }
    finally { input.close(); }
    return new JSONObject(new String(output.toByteArray(), "UTF-8"));
  }

  private static void writeManifest(File file, JSONObject manifest) throws IOException
  {
    FileOutputStream output = new FileOutputStream(file);
    try { output.write(manifest.toString(2).getBytes("UTF-8")); }
    catch (JSONException e) { throw new IOException(e); }
    finally { output.close(); }
  }

  private static int copyLimited(InputStream input, OutputStream output, int limit)
      throws IOException
  {
    byte[] buffer = new byte[8192];
    int total = 0;
    int count;
    while ((count = input.read(buffer)) != -1)
    {
      total += count;
      if (total > limit)
        throw new IOException("The selected theme file is too large");
      output.write(buffer, 0, count);
    }
    return total;
  }

  private static boolean deleteRecursively(File file)
  {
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

  private static Integer color(JSONObject object, String key)
  {
    if (object == null || !object.has(key) || object.isNull(key))
      return null;
    try { return Color.parseColor(object.getString(key)); }
    catch (Exception _e) { return null; }
  }

  private static Float number(JSONObject object, String key)
  {
    if (object == null || !object.has(key))
      return null;
    double value = object.optDouble(key, Double.NaN);
    if (Double.isNaN(value) || Double.isInfinite(value) || value < 0 || value > 32)
      return null;
    return Float.valueOf((float)value);
  }

  private static Typeface loadFont(File directory, JSONObject fonts, String key)
  {
    if (fonts == null || !fonts.has(key))
      return null;
    try
    {
      File file = new File(directory, fonts.getString(key));
      return Typeface.createFromFile(file);
    }
    catch (Exception _e) { return null; }
  }

  private static Bitmap loadImage(File directory, JSONObject images, String key)
  {
    if (images == null || !images.has(key))
      return null;
    try
    {
      File file = new File(directory, images.getString(key));
      BitmapFactory.Options bounds = new BitmapFactory.Options();
      bounds.inJustDecodeBounds = true;
      BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0)
        return null;
      int sample = 1;
      while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048
          || (long)(bounds.outWidth / sample) * (bounds.outHeight / sample) > 4194304L)
        sample *= 2;
      BitmapFactory.Options options = new BitmapFactory.Options();
      options.inSampleSize = sample;
      options.inPreferredConfig = Bitmap.Config.ARGB_8888;
      return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }
    catch (Exception _e) { return null; }
  }

  private static Map<String, String> readIcons(JSONObject object)
  {
    Map<String, String> result = new HashMap<String, String>();
    if (object == null)
      return result;
    Iterator<String> keys = object.keys();
    while (keys.hasNext())
    {
      String key = keys.next();
      String glyph = object.optString(key, "");
      if (!glyph.isEmpty())
        result.put(key, glyph);
    }
    return result;
  }
}
