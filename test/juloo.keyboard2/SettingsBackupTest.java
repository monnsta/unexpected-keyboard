package juloo.keyboard2;

import org.junit.Test;
import static org.junit.Assert.*;

public class SettingsBackupTest
{
	@Test
	public void acceptsBackupStorageEntries()
	{
		assertTrue(SettingsBackup.isSafeArchivePath("credential/preferences.json"));
		assertTrue(SettingsBackup.isSafeArchivePath("credential/files/"));
		assertTrue(SettingsBackup.isSafeArchivePath("credential/files/themes/custom/theme.json"));
		assertTrue(SettingsBackup.isSafeArchivePath("device_protected/files/dictionaries/en.dict"));
		assertTrue(SettingsBackup.isSafeArchivePath("credential/databases/app.db"));
	}

	@Test
	public void rejectsPathsOutsideBackupStorage()
	{
		assertFalse(SettingsBackup.isSafeArchivePath("../manifest.json"));
		assertFalse(SettingsBackup.isSafeArchivePath("/credential/files/theme.json"));
		assertFalse(SettingsBackup.isSafeArchivePath("credential/files/../../outside"));
		assertFalse(SettingsBackup.isSafeArchivePath("credential\\files\\theme.json"));
		assertFalse(SettingsBackup.isSafeArchivePath("other/files/theme.json"));
		assertFalse(SettingsBackup.isSafeArchivePath("credential/preferences.json/"));
		assertFalse(SettingsBackup.isSafeArchivePath("credential/shared_prefs/preferences.xml"));
	}
}
