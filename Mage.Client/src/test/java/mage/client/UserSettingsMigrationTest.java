package mage.client;

import mage.client.dialog.PreferencesDialog;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static mage.client.dialog.PreferencesDialog.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Tests startup user settings migration via KEY_SETTINGS_VERSION and PreferencesDialog.removeValue.
 *
 * @author JayDi85
 */
public class UserSettingsMigrationTest {

    private static final String[] RESET_COLUMN_KEYS = {
            KEY_USERS_COLUMNS_WIDTH,
            KEY_USERS_COLUMNS_ORDER,
            KEY_TABLES_COLUMNS_WIDTH,
            KEY_TABLES_COLUMNS_ORDER,
            KEY_TABLE_WAITING_COLUMNS_WIDTH,
            KEY_TABLE_WAITING_COLUMNS_ORDER,
            KEY_TOURNAMENT_PLAYER_COLUMNS_WIDTH,
            KEY_TOURNAMENT_PLAYER_COLUMNS_ORDER,
            KEY_TOURNAMENT_MATCH_COLUMNS_WIDTH,
            KEY_TOURNAMENT_MATCH_COLUMNS_ORDER
    };

    private static final String UNRELATED_KEY = "testUnrelatedSettingForMigration";

    private Map<String, String> savedValues;

    @Before
    public void setUp() {
        savedValues = new LinkedHashMap<>();
        snapshotKey(KEY_SETTINGS_VERSION);
        snapshotKey(UNRELATED_KEY);
        for (String key : RESET_COLUMN_KEYS) {
            snapshotKey(key);
        }
    }

    @After
    public void tearDown() {
        for (Map.Entry<String, String> entry : savedValues.entrySet()) {
            if (entry.getValue() == null) {
                PreferencesDialog.removeValue(entry.getKey());
            } else {
                PreferencesDialog.saveValue(entry.getKey(), entry.getValue());
            }
        }
    }

    private void snapshotKey(String key) {
        savedValues.put(key, PreferencesDialog.getCachedValue(key, null));
    }

    @Test
    public void test_RemoveValueClearsPreferencesAndCache() {
        PreferencesDialog.saveValue(UNRELATED_KEY, "keptValue");
        assertEquals("keptValue", PreferencesDialog.getCachedValue(UNRELATED_KEY, null));

        PreferencesDialog.removeValue(UNRELATED_KEY);
        assertNull(PreferencesDialog.getCachedValue(UNRELATED_KEY, null));
        assertEquals("fallback", PreferencesDialog.getCachedValue(UNRELATED_KEY, "fallback"));
    }

    @Test
    public void test_UpdateUserSettings_V1ToV2ResetsAllTableColumnsAndKeepsUnrelatedSettings() {
        PreferencesDialog.saveValue(KEY_SETTINGS_VERSION, "1");
        PreferencesDialog.saveValue(UNRELATED_KEY, "userPreference");
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_WIDTH, "15,15,15,15,15,15,15,15,15,15");
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_ORDER, "9,8,7,6,5,4,3,2,1,0");
        PreferencesDialog.saveValue(KEY_TABLES_COLUMNS_WIDTH, "35,150,100,50,120,180,80,120,80,60,40,40,60");
        PreferencesDialog.saveValue(KEY_TABLES_COLUMNS_ORDER, "0,2,1,3,4,5,6,7,8,9,10,11,12,13,14");
        PreferencesDialog.saveValue(KEY_TABLE_WAITING_COLUMNS_WIDTH, "20,50,100,100,100,100");
        PreferencesDialog.saveValue(KEY_TABLE_WAITING_COLUMNS_ORDER, "5,4,3,2,1,0");
        PreferencesDialog.saveValue(KEY_TOURNAMENT_PLAYER_COLUMNS_WIDTH, "20,80,80,30,400,60");
        PreferencesDialog.saveValue(KEY_TOURNAMENT_PLAYER_COLUMNS_ORDER, "5,4,3,2,1,0");
        PreferencesDialog.saveValue(KEY_TOURNAMENT_MATCH_COLUMNS_WIDTH, "30,80,80,400,40");
        PreferencesDialog.saveValue(KEY_TOURNAMENT_MATCH_COLUMNS_ORDER, "4,3,2,1,0");

        MageFrame.updateUserSettings();

        assertEquals(MageFrame.CURRENT_SETTINGS_VERSION, PreferencesDialog.getCachedValue(KEY_SETTINGS_VERSION, 0));
        assertEquals("userPreference", PreferencesDialog.getCachedValue(UNRELATED_KEY, null));
        for (String key : RESET_COLUMN_KEYS) {
            assertNull("Expected key to be reset on v1->v2 migration: " + key,
                    PreferencesDialog.getCachedValue(key, null));
        }
    }

    @Test
    public void test_UpdateUserSettings_FreshInstallV0RunsSequentialMigrationToCurrentVersion() {
        PreferencesDialog.removeValue(KEY_SETTINGS_VERSION);
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_WIDTH, "15,15,15,15,15,15,15,15,15,15");
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_ORDER, "1,0,2,3,4,5,6,7,8,9");

        MageFrame.updateUserSettings();

        assertEquals(MageFrame.CURRENT_SETTINGS_VERSION, PreferencesDialog.getCachedValue(KEY_SETTINGS_VERSION, 0));
        assertNull(PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_WIDTH, null));
        assertNull(PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_ORDER, null));
    }

    @Test
    public void test_UpdateUserSettings_AlreadyAtCurrentVersionPreservesCustomColumns() {
        PreferencesDialog.saveValue(KEY_SETTINGS_VERSION, String.valueOf(MageFrame.CURRENT_SETTINGS_VERSION));
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_WIDTH, "40,180,60,60,170,55,130,55,190,100");
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_ORDER, "0,1,2,3,4,5,6,7,8,9");
        PreferencesDialog.saveValue(KEY_TABLES_COLUMNS_WIDTH, "50,240,220,70,180,180,300,150,80,140,85,60,65,85,90");
        PreferencesDialog.saveValue(KEY_TABLES_COLUMNS_ORDER, "0,2,1,3,4,5,6,7,8,9,10,11,12,13,14");

        MageFrame.updateUserSettings();

        assertEquals(MageFrame.CURRENT_SETTINGS_VERSION, PreferencesDialog.getCachedValue(KEY_SETTINGS_VERSION, 0));
        assertEquals("40,180,60,60,170,55,130,55,190,100",
                PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_WIDTH, null));
        assertEquals("0,1,2,3,4,5,6,7,8,9",
                PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_ORDER, null));
        assertEquals("50,240,220,70,180,180,300,150,80,140,85,60,65,85,90",
                PreferencesDialog.getCachedValue(KEY_TABLES_COLUMNS_WIDTH, null));
        assertEquals("0,2,1,3,4,5,6,7,8,9,10,11,12,13,14",
                PreferencesDialog.getCachedValue(KEY_TABLES_COLUMNS_ORDER, null));
    }
}
