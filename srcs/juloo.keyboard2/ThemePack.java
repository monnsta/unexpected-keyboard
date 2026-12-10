package juloo.keyboard2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.util.Log;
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
  public final Integer emojiButtonBackground;
  public final Integer emojiButtonText;
  public final Integer emojiGridText;
  public final Integer clipboardDividerColor;

  public final Float borderRadiusDp;
  public final Float borderWidthDp;
  public final Float pressedBorderWidthDp;
  public final Float actionBorderWidthDp;
  public final Float spacebarBorderWidthDp;
  public final Float clipboardDividerHeightDp;
  public final Float secondaryDimming;
  public final Float greyedDimming;
  public final Boolean lightNavigationBar;

  private static boolean bundledThemesReady;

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
    public final boolean builtIn;

    Info(String id, String name, String description, boolean builtIn)
    {
      this.id = id;
      this.name = name;
      this.description = description;
      this.builtIn = builtIn;
    }
  }

  private ThemePack(Context context, File directory, JSONObject manifest, ThemePack fallback)
  {
    id = manifest.optString("id");
    name = manifest.optString("name");
    description = manifest.optString("description", "");

    JSONObject variant = activeVariant(context, manifest);
    JSONObject colors = mergeObjects(manifest.optJSONObject("colors"),
        variant == null ? null : variant.optJSONObject("colors"));
    JSONObject shape = mergeObjects(manifest.optJSONObject("shape"),
        variant == null ? null : variant.optJSONObject("shape"));
    JSONObject text = mergeObjects(manifest.optJSONObject("text"),
        variant == null ? null : variant.optJSONObject("text"));
    applySystemPalette(context, manifest.optString("systemPalette", ""), colors);

    keyboardBackground = or(color(colors, "keyboardBackground"), fallback == null ? null : fallback.keyboardBackground);
    keyboardGradientStart = or(color(colors, "keyboardGradientStart"), fallback == null ? null : fallback.keyboardGradientStart);
    keyboardGradientEnd = or(color(colors, "keyboardGradientEnd"), fallback == null ? null : fallback.keyboardGradientEnd);
    keyBackgroundColor = or(color(colors, "keyBackground"), fallback == null ? null : fallback.keyBackgroundColor);
    keyPressedBackground = or(color(colors, "keyPressedBackground"), fallback == null ? null : fallback.keyPressedBackground);
    actionKeyBackground = or(color(colors, "actionKeyBackground"), fallback == null ? null : fallback.actionKeyBackground);
    spacebarBackground = or(color(colors, "spacebarBackground"), fallback == null ? null : fallback.spacebarBackground);
    labelColor = or(color(colors, "label"), fallback == null ? null : fallback.labelColor);
    pressedLabelColor = or(color(colors, "pressedLabel"), fallback == null ? null : fallback.pressedLabelColor);
    activatedLabelColor = or(color(colors, "activatedLabel"), fallback == null ? null : fallback.activatedLabelColor);
    lockedLabelColor = or(color(colors, "lockedLabel"), fallback == null ? null : fallback.lockedLabelColor);
    subLabelColor = or(color(colors, "subLabel"), fallback == null ? null : fallback.subLabelColor);
    secondaryLabelColor = or(color(colors, "secondaryLabel"), fallback == null ? null : fallback.secondaryLabelColor);
    greyedLabelColor = or(color(colors, "greyedLabel"), fallback == null ? null : fallback.greyedLabelColor);
    borderLeftColor = or(color(colors, "borderLeft"), fallback == null ? null : fallback.borderLeftColor);
    borderTopColor = or(color(colors, "borderTop"), fallback == null ? null : fallback.borderTopColor);
    borderRightColor = or(color(colors, "borderRight"), fallback == null ? null : fallback.borderRightColor);
    borderBottomColor = or(color(colors, "borderBottom"), fallback == null ? null : fallback.borderBottomColor);
    navigationBarColor = or(color(colors, "navigationBar"), fallback == null ? null : fallback.navigationBarColor);
    suggestionsBackground = or(color(colors, "suggestionsBackground"), fallback == null ? null : fallback.suggestionsBackground);
    suggestionsLabelColor = or(color(colors, "suggestionsLabel"), fallback == null ? null : fallback.suggestionsLabelColor);
    suggestionsSecondaryLabelColor = or(color(colors, "suggestionsSecondaryLabel"), fallback == null ? null : fallback.suggestionsSecondaryLabelColor);
    keyGradientStart = or(color(colors, "keyGradientStart"), fallback == null ? null : fallback.keyGradientStart);
    keyGradientEnd = or(color(colors, "keyGradientEnd"), fallback == null ? null : fallback.keyGradientEnd);
    emojiButtonBackground = or(color(colors, "emojiButtonBackground"), fallback == null ? null : fallback.emojiButtonBackground);
    emojiButtonText = or(color(colors, "emojiButtonText"), fallback == null ? null : fallback.emojiButtonText);
    emojiGridText = or(color(colors, "emojiGridText"), fallback == null ? null : fallback.emojiGridText);
    clipboardDividerColor = or(color(colors, "clipboardDivider"), fallback == null ? null : fallback.clipboardDividerColor);

    borderRadiusDp = or(number(shape, "borderRadiusDp"), fallback == null ? null : fallback.borderRadiusDp);
    borderWidthDp = or(number(shape, "borderWidthDp"), fallback == null ? null : fallback.borderWidthDp);
    pressedBorderWidthDp = or(number(shape, "pressedBorderWidthDp"), fallback == null ? null : fallback.pressedBorderWidthDp);
    actionBorderWidthDp = or(number(shape, "actionBorderWidthDp"), fallback == null ? null : fallback.actionBorderWidthDp);
    spacebarBorderWidthDp = or(number(shape, "spacebarBorderWidthDp"), fallback == null ? null : fallback.spacebarBorderWidthDp);
    clipboardDividerHeightDp = or(number(shape, "clipboardDividerHeightDp"), fallback == null ? null : fallback.clipboardDividerHeightDp);
    secondaryDimming = or(number(text, "secondaryDimming"), fallback == null ? null : fallback.secondaryDimming);
    greyedDimming = or(number(text, "greyedDimming"), fallback == null ? null : fallback.greyedDimming);

    Boolean light = null;
    if (variant != null && variant.has("lightNavigationBar"))
      light = Boolean.valueOf(variant.optBoolean("lightNavigationBar"));
    else if (manifest.has("lightNavigationBar"))
      light = Boolean.valueOf(manifest.optBoolean("lightNavigationBar"));
    lightNavigationBar = light != null ? light : (fallback == null ? null : fallback.lightNavigationBar);

    JSONObject fonts = manifest.optJSONObject("fonts");
    JSONObject images = manifest.optJSONObject("images");
    labelFont = or(loadFont(directory, fonts, "label"), fallback == null ? null : fallback.labelFont);
    subLabelFont = or(loadFont(directory, fonts, "sublabel"), fallback == null ? null : fallback.subLabelFont);
    specialFont = or(loadFont(directory, fonts, "special"), fallback == null ? null : fallback.specialFont);
    iconFont = or(loadFont(directory, fonts, "icons"), fallback == null ? null : fallback.iconFont);
    keyboardBackgroundImage = or(loadImage(directory, images, "keyboardBackground"), fallback == null ? null : fallback.keyboardBackgroundImage);
    keyBackgroundImage = or(loadImage(directory, images, "keyBackground"), fallback == null ? null : fallback.keyBackgroundImage);
    icons = mergeIcons(fallback == null ? null : fallback.icons,
        readIcons(manifest.optJSONObject("icons")));
  }

  private static Integer or(Integer value, Integer fallback)
  {
    return value == null ? fallback : value;
  }

  private static Float or(Float value, Float fallback)
  {
    return value == null ? fallback : value;
  }

  private static Typeface or(Typeface value, Typeface fallback)
  {
    return value == null ? fallback : value;
  }

  private static Bitmap or(Bitmap value, Bitmap fallback)
  {
    return value == null ? fallback : value;
  }

  private static JSONObject activeVariant(Context context, JSONObject manifest)
  {
    JSONObject variants = manifest.optJSONObject("variants");
    if (variants == null)
      return null;
    int nightMode = context.getResources().getConfiguration().uiMode
        & Configuration.UI_MODE_NIGHT_MASK;
    String mode = nightMode == Configuration.UI_MODE_NIGHT_NO ? "light" : "dark";
    return variants.optJSONObject(mode);
  }

  private static JSONObject mergeObjects(JSONObject base, JSONObject override)
  {
    JSONObject result = new JSONObject();
    copyObject(base, result);
    copyObject(override, result);
    return result;
  }

  private static void copyObject(JSONObject source, JSONObject destination)
  {
    if (source == null)
      return;
    Iterator<String> keys = source.keys();
    while (keys.hasNext())
    {
      String key = keys.next();
      try { destination.put(key, source.get(key)); }
      catch (JSONException _e) {}
    }
  }

  private static Map<String, String> mergeIcons(Map<String, String> base,
      Map<String, String> override)
  {
    Map<String, String> result = new HashMap<String, String>();
    if (base != null)
      result.putAll(base);
    if (override != null)
      result.putAll(override);
    return result;
  }

  private static void applySystemPalette(Context context, String palette, JSONObject colors)
  {
    if (palette.isEmpty())
      return;
    int nightMode = context.getResources().getConfiguration().uiMode
        & Configuration.UI_MODE_NIGHT_MASK;
    boolean dark = palette.equals("monet-dark")
        || (palette.equals("monet") && nightMode != Configuration.UI_MODE_NIGHT_NO);
    if (!palette.equals("monet") && !palette.equals("monet-light")
        && !palette.equals("monet-dark"))
      return;
    if (palette.equals("monet-light"))
      dark = false;

    Resources resources = context.getResources();
    putResourceColor(resources, colors, "keyboardBackground",
        dark ? R.color.system_neutral1_900 : R.color.system_neutral1_100);
    putResourceColor(resources, colors, "keyBackground",
        dark ? R.color.system_neutral1_800 : R.color.system_neutral1_50);
    putResourceColor(resources, colors, "keyPressedBackground",
        dark ? R.color.system_neutral1_900 : R.color.system_neutral1_100);
    putResourceColor(resources, colors, "actionKeyBackground",
        dark ? R.color.system_neutral1_700 : R.color.system_neutral1_200);
    putResourceColor(resources, colors, "spacebarBackground",
        dark ? R.color.system_neutral1_800 : R.color.system_neutral1_200);
    putResourceColor(resources, colors, "label",
        dark ? R.color.system_neutral1_0 : R.color.system_neutral1_800);
    putResourceColor(resources, colors, "activatedLabel", R.color.system_accent1_400);
    putResourceColor(resources, colors, "lockedLabel", R.color.system_accent1_600);
    putResourceColor(resources, colors, "subLabel",
        dark ? R.color.system_neutral1_400 : R.color.system_neutral1_500);
    putResourceColor(resources, colors, "emojiButtonBackground",
        dark ? R.color.system_neutral1_900 : R.color.system_neutral1_100);
    putResourceColor(resources, colors, "emojiButtonText",
        dark ? R.color.system_neutral1_0 : R.color.system_neutral1_800);
    putResourceColor(resources, colors, "emojiGridText",
        dark ? R.color.system_neutral1_900 : R.color.system_neutral1_100);
    putResourceColor(resources, colors, "clipboardDivider",
        dark ? R.color.system_neutral1_800 : R.color.system_neutral1_50);
  }

  private static void putResourceColor(Resources resources, JSONObject colors,
      String key, int resourceId)
  {
    try
    {
      colors.put(key, String.format(Locale.ROOT, "#%08X", resources.getColor(resourceId)));
    }
    catch (Exception _e) {}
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
    ensureBundledThemes(context);
    ThemePack fallback = loadOne(context, "default", null);
    if (fallback == null)
      return null;
    if (id == null || id.isEmpty() || id.equals("default"))
      return fallback;
    ThemePack selected = loadOne(context, id, fallback);
    return selected == null ? fallback : selected;
  }

  private static ThemePack loadOne(Context context, String id, ThemePack fallback)
  {
    if (!isValidId(id))
      return null;
    try
    {
      File directory = new File(getThemesDirectory(context), id);
      JSONObject manifest = readManifest(new File(directory, "theme.json"));
      if (!id.equals(manifest.optString("id")))
        return null;
      return new ThemePack(context, directory, manifest, fallback);
    }
    catch (Exception e)
    {
      return null;
    }
  }

  public static List<Info> list(Context context)
  {
    ensureBundledThemes(context);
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
          result.add(new Info(id, name, manifest.optString("description", ""),
              isBundled(context, id)));
      }
      catch (Exception _e) {}
    }
    Collections.sort(result, new Comparator<Info>()
        {
          @Override
          public int compare(Info a, Info b)
          {
            if (a.id.equals("default"))
              return b.id.equals("default") ? 0 : -1;
            if (b.id.equals("default"))
              return 1;
            return a.name.compareToIgnoreCase(b.name);
          }
        });
    return result;
  }

  public static Info importFromUri(Context context, Uri uri, String displayName)
      throws IOException, JSONException
  {
    ensureBundledThemes(context);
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
      return new Info(id, manifest.getString("name"), manifest.optString("description", ""), false);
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
    ensureBundledThemes(context);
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
    ensureBundledThemes(context);
    if (!isValidId(id))
      throw new IOException("No custom theme is selected");
    if (isBundled(context, id))
      throw new IOException("Built-in theme packs cannot be removed");
    File directory = new File(getThemesDirectory(context), id);
    if (directory.exists() && !deleteRecursively(directory))
      throw new IOException("Couldn't remove the selected theme");
  }

  public static boolean isBundled(Context context, String id)
  {
    if (id == null || id.isEmpty())
      return false;
    try
    {
      String[] bundled = context.getAssets().list("themes");
      if (bundled == null)
        return false;
      for (String name : bundled)
        if (id.equals(name))
          return true;
    }
    catch (IOException _e) {}
    return false;
  }

  private static synchronized void ensureBundledThemes(Context context)
  {
    if (bundledThemesReady)
      return;
    try
    {
      File root = getThemesDirectory(context);
      if (!root.exists() && !root.mkdirs())
        throw new IOException("Can't create the themes directory");
      String[] bundled = context.getAssets().list("themes");
      if (bundled == null)
        return;
      for (String id : bundled)
        if (isValidId(id))
          copyAssetTree(context, "themes/" + id, new File(root, id));
      bundledThemesReady = true;
    }
    catch (IOException e)
    {
      Log.e("ThemePack", "Couldn't install bundled themes", e);
    }
  }

  private static void copyAssetTree(Context context, String assetPath, File destination)
      throws IOException
  {
    String[] children = context.getAssets().list(assetPath);
    if (children == null || children.length == 0)
    {
      File parent = destination.getParentFile();
      if (!parent.exists() && !parent.mkdirs())
        throw new IOException("Couldn't create bundled theme directory");
      InputStream input = context.getAssets().open(assetPath);
      try
      {
        FileOutputStream output = new FileOutputStream(destination);
        try { copyLimited(input, output, MAX_ENTRY_BYTES); }
        finally { output.close(); }
      }
      finally { input.close(); }
      return;
    }
    if (!destination.exists() && !destination.mkdirs())
      throw new IOException("Couldn't create bundled theme directory");
    for (String child : children)
      copyAssetTree(context, assetPath + "/" + child, new File(destination, child));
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

    validateColors(manifest.optJSONObject("colors"));
    validateShape(manifest.optJSONObject("shape"));
    validateText(manifest.optJSONObject("text"));
    JSONObject variants = manifest.optJSONObject("variants");
    if (variants != null)
    {
      for (String mode : new String[]{"light", "dark"})
      {
        JSONObject variant = variants.optJSONObject(mode);
        if (variant == null)
          continue;
        validateColors(variant.optJSONObject("colors"));
        validateShape(variant.optJSONObject("shape"));
        validateText(variant.optJSONObject("text"));
      }
    }
    String palette = manifest.optString("systemPalette", "");
    if (!palette.isEmpty() && !palette.equals("monet")
        && !palette.equals("monet-light") && !palette.equals("monet-dark"))
      throw new IOException("Unsupported system palette: " + palette);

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

  private static void validateColors(JSONObject colors) throws IOException
  {
    if (colors == null)
      return;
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

  private static void validateShape(JSONObject shape) throws IOException
  {
    if (shape == null)
      return;
    String[] keys = {"borderRadiusDp", "borderWidthDp", "pressedBorderWidthDp",
      "actionBorderWidthDp", "spacebarBorderWidthDp", "clipboardDividerHeightDp"};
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

  private static void validateText(JSONObject text) throws IOException
  {
    if (text == null)
      return;
    String[] keys = {"secondaryDimming", "greyedDimming"};
    for (String key : keys)
    {
      if (!text.has(key))
        continue;
      double value = text.optDouble(key, Double.NaN);
      if (Double.isNaN(value) || Double.isInfinite(value)
          || value < 0 || value > 1)
        throw new IOException("Invalid text value for '" + key + "'");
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
