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

    private static final String[] RESET_LAYOUT_KEYS = {
            KEY_USERS_COLUMNS_LAYOUT,
            KEY_TABLES_COLUMNS_LAYOUT,
            KEY_TABLE_WAITING_COLUMNS_LAYOUT,
            KEY_TOURNAMENT_PLAYER_COLUMNS_LAYOUT,
            KEY_TOURNAMENT_MATCH_COLUMNS_LAYOUT
    };

    private static final String LEGACY_USERS_WIDTH_KEY = "userPanelColumnWidth";
    private static final String LEGACY_USERS_ORDER_KEY = "userPanelColumnSort";
    private static final String LEGACY_TABLES_WIDTH_KEY = "tablePanelColumnWidth";
    private static final String LEGACY_TABLES_ORDER_KEY = "tablePanelColumnSort";

    private static final String[] LEGACY_KEYS = {
            LEGACY_USERS_WIDTH_KEY,
            LEGACY_USERS_ORDER_KEY,
            LEGACY_TABLES_WIDTH_KEY,
            LEGACY_TABLES_ORDER_KEY,
            "tableWaitingPanelColumnWidth",
            "tableWaitingPanelColumnSort",
            "tournamentPlayerPanelColumnWidth",
            "tournamentPlayerPanelColumnSort",
            "tournamentMatchPanelColumnWidth",
            "tournamentMatchPanelColumnSort"
    };

    private static final String UNRELATED_KEY = "testUnrelatedSettingForMigration";

    private Map<String, String> savedValues;

    @Before
    public void setUp() {
        savedValues = new LinkedHashMap<>();
        snapshotKey(KEY_SETTINGS_VERSION);
        snapshotKey(UNRELATED_KEY);
        for (String key : RESET_LAYOUT_KEYS) {
            snapshotKey(key);
        }
        for (String key : LEGACY_KEYS) {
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
    public void test_UpdateUserSettings_V1ToV2ResetsNewLayoutKeysAndLeavesLegacyKeysUntouched() {
        PreferencesDialog.saveValue(KEY_SETTINGS_VERSION, "1");
        PreferencesDialog.saveValue(UNRELATED_KEY, "userPreference");

        // Pre-release layout keys get reset during v1->v2
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_LAYOUT, "flag=38,player_name=145");
        PreferencesDialog.saveValue(KEY_TABLES_COLUMNS_LAYOUT, "type_icon=44,deck_type=215");
        PreferencesDialog.saveValue(KEY_TABLE_WAITING_COLUMNS_LAYOUT, "seat=52,player_name=160");
        PreferencesDialog.saveValue(KEY_TOURNAMENT_PLAYER_COLUMNS_LAYOUT, "flag=46,player_name=155");
        PreferencesDialog.saveValue(KEY_TOURNAMENT_MATCH_COLUMNS_LAYOUT, "round=64,players=260");

        // Legacy index-based keys must remain untouched for compatibility with older clients
        PreferencesDialog.saveValue(LEGACY_USERS_WIDTH_KEY, "15,15,15,15,15,15,15,15,15,15");
        PreferencesDialog.saveValue(LEGACY_USERS_ORDER_KEY, "9,8,7,6,5,4,3,2,1,0");
        PreferencesDialog.saveValue(LEGACY_TABLES_WIDTH_KEY, "35,150,100,50,120,180,80,120,80,60,40,40,60");
        PreferencesDialog.saveValue(LEGACY_TABLES_ORDER_KEY, "0,2,1,3,4,5,6,7,8,9,10,11,12,13,14");

        MageFrame.updateUserSettings();

        assertEquals(MageFrame.CURRENT_SETTINGS_VERSION, PreferencesDialog.getCachedValue(KEY_SETTINGS_VERSION, 0));
        assertEquals("userPreference", PreferencesDialog.getCachedValue(UNRELATED_KEY, null));
        for (String key : RESET_LAYOUT_KEYS) {
            assertNull("Expected layout key to be reset on v1->v2 migration: " + key,
                    PreferencesDialog.getCachedValue(key, null));
        }
        assertEquals("15,15,15,15,15,15,15,15,15,15", PreferencesDialog.getCachedValue(LEGACY_USERS_WIDTH_KEY, null));
        assertEquals("9,8,7,6,5,4,3,2,1,0", PreferencesDialog.getCachedValue(LEGACY_USERS_ORDER_KEY, null));
        assertEquals("35,150,100,50,120,180,80,120,80,60,40,40,60",
                PreferencesDialog.getCachedValue(LEGACY_TABLES_WIDTH_KEY, null));
        assertEquals("0,2,1,3,4,5,6,7,8,9,10,11,12,13,14",
                PreferencesDialog.getCachedValue(LEGACY_TABLES_ORDER_KEY, null));
    }

    @Test
    public void test_UpdateUserSettings_FreshInstallV0RunsSequentialMigrationToCurrentVersion() {
        PreferencesDialog.removeValue(KEY_SETTINGS_VERSION);
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_LAYOUT, "flag=38,player_name=145");
        PreferencesDialog.saveValue(LEGACY_USERS_WIDTH_KEY, "15,15,15,15,15,15,15,15,15,15");

        MageFrame.updateUserSettings();

        assertEquals(MageFrame.CURRENT_SETTINGS_VERSION, PreferencesDialog.getCachedValue(KEY_SETTINGS_VERSION, 0));
        assertNull(PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_LAYOUT, null));
        assertEquals("15,15,15,15,15,15,15,15,15,15", PreferencesDialog.getCachedValue(LEGACY_USERS_WIDTH_KEY, null));
    }

    @Test
    public void test_UpdateUserSettings_AlreadyAtCurrentVersionPreservesCustomLayouts() {
        PreferencesDialog.saveValue(KEY_SETTINGS_VERSION, String.valueOf(MageFrame.CURRENT_SETTINGS_VERSION));
        PreferencesDialog.saveValue(KEY_USERS_COLUMNS_LAYOUT, "player_name=180,flag=40,constructed_rating=60");
        PreferencesDialog.saveValue(KEY_TABLES_COLUMNS_LAYOUT, "action=90,deck_type=240,name=220");

        MageFrame.updateUserSettings();

        assertEquals(MageFrame.CURRENT_SETTINGS_VERSION, PreferencesDialog.getCachedValue(KEY_SETTINGS_VERSION, 0));
        assertEquals("player_name=180,flag=40,constructed_rating=60",
                PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_LAYOUT, null));
        assertEquals("action=90,deck_type=240,name=220",
                PreferencesDialog.getCachedValue(KEY_TABLES_COLUMNS_LAYOUT, null));
    }
}
