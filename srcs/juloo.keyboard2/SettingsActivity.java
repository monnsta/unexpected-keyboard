package juloo.keyboard2;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.preference.ListPreference;
import android.preference.Preference;
import android.provider.OpenableColumns;
import android.widget.Toast;
import android.preference.PreferenceActivity;
import android.preference.PreferenceManager;

public class SettingsActivity extends PreferenceActivity
{
  private static final int PICK_THEME_IMPORT = 501;
  private static final int PICK_THEME_EXPORT = 502;
  private static final int PICK_SETTINGS_BACKUP_IMPORT = 503;
  private static final int PICK_SETTINGS_BACKUP_EXPORT = 504;
  private ListPreference themePackPreference;
  private boolean skipProtectedPreferenceCopy;
  private SettingsBackup.PreparedRestore pendingRestore;
  private String exportingThemeId;
  @Override
  public void onCreate(Bundle savedInstanceState)
  {
    super.onCreate(savedInstanceState);
    // The preferences can't be read when in direct-boot mode. Avoid crashing
    // and don't allow changing the settings.
    // Run the config migration on this prefs as it might be different from the
    // one used by the keyboard, which have been migrated.
    try
    {
      Config.migrate(getPreferenceManager().getSharedPreferences());
    }
    catch (Exception _e) { fallbackEncrypted(); return; }
    addPreferencesFromResource(R.xml.settings);
    themePackPreference = (ListPreference)findPreference("theme_pack");
    refreshThemeList();
    themePackPreference.setOnPreferenceChangeListener(
        new Preference.OnPreferenceChangeListener()
        {
          @Override
          public boolean onPreferenceChange(Preference preference, Object newValue)
          {
            findPreference("theme_pack_delete").setEnabled(
                !ThemePack.isBundled(SettingsActivity.this, String.valueOf(newValue)));
            return true;
          }
        });

    findPreference("theme_pack_import").setOnPreferenceClickListener(
        new Preference.OnPreferenceClickListener()
        {
          @Override
          public boolean onPreferenceClick(Preference preference)
          {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, PICK_THEME_IMPORT);
            return true;
          }
        });

    findPreference("theme_pack_export").setOnPreferenceClickListener(
        new Preference.OnPreferenceClickListener()
        {
          @Override
          public boolean onPreferenceClick(Preference preference)
          {
            exportingThemeId = themePackPreference.getValue();
            if (exportingThemeId == null || exportingThemeId.isEmpty())
            {
              Toast.makeText(SettingsActivity.this,
                  R.string.theme_pack_select_before_export, Toast.LENGTH_SHORT).show();
              return true;
            }
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/zip");
            intent.putExtra(Intent.EXTRA_TITLE, exportingThemeId + ".ukt");
            startActivityForResult(intent, PICK_THEME_EXPORT);
            return true;
          }
        });


    findPreference("settings_backup_export").setOnPreferenceClickListener(
        new Preference.OnPreferenceClickListener()
        {
          @Override
          public boolean onPreferenceClick(Preference preference)
          {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/zip");
            intent.putExtra(Intent.EXTRA_TITLE, "unexpected-keyboard-backup.zip");
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            startActivityForResult(intent, PICK_SETTINGS_BACKUP_EXPORT);
            return true;
          }
        });

    findPreference("settings_backup_import").setOnPreferenceClickListener(
        new Preference.OnPreferenceClickListener()
        {
          @Override
          public boolean onPreferenceClick(Preference preference)
          {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, PICK_SETTINGS_BACKUP_IMPORT);
            return true;
          }
        });

    findPreference("theme_pack_delete").setOnPreferenceClickListener(
        new Preference.OnPreferenceClickListener()
        {
          @Override
          public boolean onPreferenceClick(Preference preference)
          {
            final String selected = themePackPreference.getValue();
            if (selected == null || selected.isEmpty())
            {
              Toast.makeText(SettingsActivity.this,
                  R.string.theme_pack_select_before_delete, Toast.LENGTH_SHORT).show();
              return true;
            }
            if (ThemePack.isBundled(SettingsActivity.this, selected))
            {
              Toast.makeText(SettingsActivity.this,
                  R.string.theme_pack_cannot_delete_builtin, Toast.LENGTH_SHORT).show();
              return true;
            }
            new AlertDialog.Builder(SettingsActivity.this)
                .setTitle(R.string.theme_pack_delete_title)
                .setMessage(R.string.theme_pack_delete_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.theme_pack_delete, (dialog, which) ->
                {
                  try
                  {
                    ThemePack.delete(SettingsActivity.this, selected);
                    if (selected.equals(themePackPreference.getValue()))
                      themePackPreference.setValue("default");
                    refreshThemeList();
                  }
                  catch (Exception e)
                  {
                    showThemeError(e);
                  }
                })
                .show();
            return true;
          }
        });

    boolean foldableDevice = FoldStateTracker.isFoldableDevice(this);
    findPreference("margin_bottom_portrait_unfolded").setEnabled(foldableDevice);
    findPreference("margin_bottom_landscape_unfolded").setEnabled(foldableDevice);
    findPreference("horizontal_margin_portrait_unfolded").setEnabled(foldableDevice);
    findPreference("horizontal_margin_landscape_unfolded").setEnabled(foldableDevice);
    findPreference("keyboard_height_unfolded").setEnabled(foldableDevice);
    findPreference("keyboard_height_landscape_unfolded").setEnabled(foldableDevice);
  }

  private void refreshThemeList()
  {
    if (themePackPreference == null)
      return;
    java.util.List<ThemePack.Info> themes = ThemePack.list(this);
    CharSequence[] entries = new CharSequence[themes.size()];
    CharSequence[] values = new CharSequence[themes.size()];
    boolean selectedExists = false;
    for (int i = 0; i < themes.size(); i++)
    {
      ThemePack.Info theme = themes.get(i);
      entries[i] = theme.name;
      values[i] = theme.id;
      selectedExists |= theme.id.equals(themePackPreference.getValue());
    }
    themePackPreference.setEntries(entries);
    themePackPreference.setEntryValues(values);
    if (!selectedExists)
      themePackPreference.setValue("default");
    findPreference("theme_pack_delete").setEnabled(
        !ThemePack.isBundled(this, themePackPreference.getValue()));
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data)
  {
    super.onActivityResult(requestCode, resultCode, data);
    if (resultCode != RESULT_OK || data == null || data.getData() == null)
      return;
    Uri uri = data.getData();
    if (requestCode == PICK_SETTINGS_BACKUP_IMPORT)
    {
      prepareSettingsRestore(uri);
      return;
    }
    if (requestCode == PICK_SETTINGS_BACKUP_EXPORT)
    {
      exportSettingsBackup(uri);
      return;
    }
    try
    {
      if (requestCode == PICK_THEME_IMPORT)
      {
        ThemePack.Info imported = ThemePack.importFromUri(
            this, uri, getDisplayName(uri));
        themePackPreference.setValue(imported.id);
        refreshThemeList();
        Toast.makeText(this, getString(R.string.theme_pack_imported, imported.name),
            Toast.LENGTH_LONG).show();
      }
      else if (requestCode == PICK_THEME_EXPORT)
      {
        ThemePack.exportToUri(this, exportingThemeId, uri);
        Toast.makeText(this, R.string.theme_pack_exported, Toast.LENGTH_LONG).show();
      }
    }
    catch (Exception e)
    {
      showThemeError(e);
    }
  }


  private void exportSettingsBackup(final Uri uri)
  {
    Toast.makeText(this, R.string.settings_backup_exporting, Toast.LENGTH_SHORT).show();
    new Thread(() ->
    {
      try
      {
        SettingsBackup.exportToUri(getApplicationContext(), uri);
        runOnUiThread(() ->
        {
          if (!isFinishing())
            Toast.makeText(this, R.string.settings_backup_exported,
                Toast.LENGTH_LONG).show();
        });
      }
      catch (final Exception error)
      {
        runOnUiThread(() ->
        {
          if (!isFinishing())
            showSettingsBackupError(error);
        });
      }
    }, "settings-backup-export").start();
  }

  private void prepareSettingsRestore(final Uri uri)
  {
    Toast.makeText(this, R.string.settings_backup_checking, Toast.LENGTH_SHORT).show();
    new Thread(() ->
    {
      final SettingsBackup.PreparedRestore prepared;
      try
      {
        prepared = SettingsBackup.prepareRestore(getApplicationContext(), uri);
      }
      catch (final Exception error)
      {
        runOnUiThread(() ->
        {
          if (!isFinishing())
            showSettingsBackupError(error);
        });
        return;
      }

      runOnUiThread(() ->
      {
        if (isFinishing())
        {
          prepared.close();
          return;
        }
        pendingRestore = prepared;
        new AlertDialog.Builder(this)
            .setTitle(R.string.settings_backup_restore_title)
            .setMessage(R.string.settings_backup_restore_message)
            .setNegativeButton(android.R.string.cancel, (dialog, which) ->
            {
              prepared.close();
              pendingRestore = null;
            })
            .setPositiveButton(R.string.settings_backup_restore, (dialog, which) ->
            {
              pendingRestore = null;
              restoreSettingsBackup(prepared);
            })
            .setOnCancelListener(dialog ->
            {
              prepared.close();
              pendingRestore = null;
            })
            .show();
      });
    }, "settings-backup-check").start();
  }

  private void restoreSettingsBackup(final SettingsBackup.PreparedRestore prepared)
  {
    Toast.makeText(this, R.string.settings_backup_restoring, Toast.LENGTH_SHORT).show();
    new Thread(() ->
    {
      try
      {
        prepared.restore(getApplicationContext());
        runOnUiThread(() ->
        {
          skipProtectedPreferenceCopy = true;
          Toast.makeText(this, R.string.settings_backup_restored,
              Toast.LENGTH_LONG).show();
          finish();
          android.os.Process.killProcess(android.os.Process.myPid());
        });
      }
      catch (final Exception error)
      {
        runOnUiThread(() ->
        {
          if (!isFinishing())
            showSettingsBackupError(error);
        });
      }
    }, "settings-backup-restore").start();
  }

  private void showSettingsBackupError(Exception error)
  {
    String message = error.getMessage();
    if (message == null || message.isEmpty())
      message = error.getClass().getSimpleName();
    Toast.makeText(this, getString(R.string.settings_backup_error, message),
        Toast.LENGTH_LONG).show();
  }

  @Override
  protected void onDestroy()
  {
    if (pendingRestore != null)
    {
      pendingRestore.close();
      pendingRestore = null;
    }
    super.onDestroy();
  }

  private String getDisplayName(Uri uri)
  {
    Cursor cursor = getContentResolver().query(uri,
        new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
    if (cursor == null)
      return "";
    try
    {
      if (cursor.moveToFirst())
        return cursor.getString(0);
    }
    finally { cursor.close(); }
    return "";
  }

  private void showThemeError(Exception error)
  {
    String message = error.getMessage();
    if (message == null || message.isEmpty())
      message = error.getClass().getSimpleName();
    Toast.makeText(this, getString(R.string.theme_pack_error, message),
        Toast.LENGTH_LONG).show();
  }

  void fallbackEncrypted()
  {
    // Can't communicate with the user here.
    finish();
  }

  protected void onStop()
  {
    if (!skipProtectedPreferenceCopy)
      DirectBootAwarePreferences
        .copy_preferences_to_protected_storage(this,
            getPreferenceManager().getSharedPreferences());
    super.onStop();
  }
}
