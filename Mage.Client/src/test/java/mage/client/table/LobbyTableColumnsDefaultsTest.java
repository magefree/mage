package mage.client.table;

import mage.client.dialog.PreferencesDialog;
import mage.client.themes.ThemeType;
import mage.client.util.GUISizeHelper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.TableColumn;

import static mage.client.dialog.PreferencesDialog.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Verifies default column widths, headers, ID-based layout persistence, and GUI size scaling in lobby tables.
 *
 * @author JayDi85
 */
public class LobbyTableColumnsDefaultsTest {

    private static final String LEGACY_USERS_WIDTH_KEY = "userPanelColumnWidth";
    private static final String LEGACY_TABLES_WIDTH_KEY = "tablePanelColumnWidth";

    private String previousDialogFontSize;
    private String previousUsersLayout;
    private String previousTablesLayout;
    private String previousLegacyUsersWidth;
    private String previousLegacyTablesWidth;
    private ThemeType previousTheme;

    @Before
    public void setUp() {
        previousDialogFontSize = PreferencesDialog.getCachedValue(KEY_GUI_DIALOG_FONT_SIZE, "14");
        previousUsersLayout = PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_LAYOUT, null);
        previousTablesLayout = PreferencesDialog.getCachedValue(KEY_TABLES_COLUMNS_LAYOUT, null);
        previousLegacyUsersWidth = PreferencesDialog.getCachedValue(LEGACY_USERS_WIDTH_KEY, null);
        previousLegacyTablesWidth = PreferencesDialog.getCachedValue(LEGACY_TABLES_WIDTH_KEY, null);
        previousTheme = PreferencesDialog.getCurrentTheme();

        PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
        PreferencesDialog.removeValue(KEY_USERS_COLUMNS_LAYOUT);
        PreferencesDialog.removeValue(KEY_TABLES_COLUMNS_LAYOUT);
        applyFontSize(14);
    }

    @After
    public void tearDown() {
        restoreKey(KEY_USERS_COLUMNS_LAYOUT, previousUsersLayout);
        restoreKey(KEY_TABLES_COLUMNS_LAYOUT, previousTablesLayout);
        restoreKey(LEGACY_USERS_WIDTH_KEY, previousLegacyUsersWidth);
        restoreKey(LEGACY_TABLES_WIDTH_KEY, previousLegacyTablesWidth);
        PreferencesDialog.saveValue(KEY_GUI_DIALOG_FONT_SIZE,
                previousDialogFontSize == null ? "14" : previousDialogFontSize);
        GUISizeHelper.calculateGUISizes();
        if (previousTheme != null) {
            PreferencesDialog.setCurrentTheme(previousTheme);
        }
    }

    private static void restoreKey(String key, String value) {
        if (value == null) {
            PreferencesDialog.removeValue(key);
        } else {
            PreferencesDialog.saveValue(key, value);
        }
    }

    private static void applyFontSize(int size) {
        PreferencesDialog.saveValue(KEY_GUI_DIALOG_FONT_SIZE, String.valueOf(size));
        GUISizeHelper.calculateGUISizes();
    }

    private static TableColumn columnByModelIndex(JTable table, int modelIndex) {
        return table.getColumnModel().getColumn(table.convertColumnIndexToView(modelIndex));
    }

    @Test
    public void test_PlayersChatPanel_FreshInstallUsesReadableScaledDefaultsAndShortRatingHeaders() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Even if broken legacy 15px widths exist, new ID-based layout key ignores them and leaves them untouched
            PreferencesDialog.saveValue(LEGACY_USERS_WIDTH_KEY, "15,15,15,15,15,15,15,15,15,15");

            PlayersChatPanel panel100 = new PlayersChatPanel();
            JTable table100 = panel100.getPlayersTable();

            assertEquals(10, table100.getColumnCount());
            assertEquals("CR", table100.getModel().getColumnName(2));
            assertEquals("LR", table100.getModel().getColumnName(3));
            assertEquals("Ping", table100.getModel().getColumnName(9));

            int[] expected100 = {38, 145, 58, 58, 165, 52, 125, 52, 185, 95};
            for (int col = 0; col < expected100.length; col++) {
                assertEquals("Unexpected 100% width for players column " + col,
                        expected100[col], columnByModelIndex(table100, col).getPreferredWidth());
            }

            // Reordering and saving writes to new KEY_USERS_COLUMNS_LAYOUT and leaves legacy key untouched
            table100.moveColumn(table100.convertColumnIndexToView(1), 0);
            panel100.cleanUp();
            String savedLayout = PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_LAYOUT, null);
            assertNotNull(savedLayout);
            assertTrue(savedLayout.startsWith("player_name=145,flag=38,"));
            assertEquals("15,15,15,15,15,15,15,15,15,15",
                    PreferencesDialog.getCachedValue(LEGACY_USERS_WIDTH_KEY, null));

            // Clear saved layout before testing live & startup 150% scaling
            PreferencesDialog.removeValue(KEY_USERS_COLUMNS_LAYOUT);
            PlayersChatPanel panelLive = new PlayersChatPanel();
            JTable tableLive = panelLive.getPlayersTable();
            applyFontSize(21);
            panelLive.changeGUISize();
            for (int col = 0; col < expected100.length; col++) {
                int expected150 = Math.round(expected100[col] * 1.5f);
                assertEquals("Unexpected live-scaled 150% width for players column " + col,
                        expected150, columnByModelIndex(tableLive, col).getPreferredWidth());
            }

            // Fresh construction at 150% also initializes with scaled defaults
            PlayersChatPanel panel150 = new PlayersChatPanel();
            JTable table150 = panel150.getPlayersTable();
            for (int col = 0; col < expected100.length; col++) {
                int expected150 = Math.round(expected100[col] * 1.5f);
                assertEquals("Unexpected startup 150% width for players column " + col,
                        expected150, columnByModelIndex(table150, col).getPreferredWidth());
            }
        });
    }

    @Test
    public void test_TablesPanel_FreshInstallConfiguresAll15ColumnsAndScalesWithGuiSize() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PreferencesDialog.saveValue(LEGACY_TABLES_WIDTH_KEY, "35,150,100");

            TablesPanel panel100 = new TablesPanel();
            JTable table100 = panel100.getActiveTablesTable();

            assertEquals(15, table100.getColumnCount());
            int[] expected100 = {44, 215, 215, 68, 170, 180, 285, 152, 78, 140, 82, 56, 64, 84, 84};
            for (int col = 0; col < expected100.length; col++) {
                assertEquals("Unexpected 100% width for tables column " + col,
                        expected100[col], columnByModelIndex(table100, col).getPreferredWidth());
            }

            // Moving Action to front and saving persists ID-based layout under KEY_TABLES_COLUMNS_LAYOUT
            table100.moveColumn(table100.convertColumnIndexToView(TablesTableModel.ACTION_COLUMN), 0);
            panel100.cleanUp();
            String savedLayout = PreferencesDialog.getCachedValue(KEY_TABLES_COLUMNS_LAYOUT, null);
            assertNotNull(savedLayout);
            assertTrue(savedLayout.startsWith("action=84,type_icon=44,deck_type=215,"));
            assertEquals("35,150,100", PreferencesDialog.getCachedValue(LEGACY_TABLES_WIDTH_KEY, null));

            // Restoring into a new TablesPanel preserves Action at column 0
            TablesPanel restored = new TablesPanel();
            assertEquals(TablesTableModel.ACTION_COLUMN,
                    restored.getActiveTablesTable().convertColumnIndexToModel(0));

            // Clear layout and test live & startup 150% scaling
            PreferencesDialog.removeValue(KEY_TABLES_COLUMNS_LAYOUT);
            TablesPanel panelLive = new TablesPanel();
            JTable tableLive = panelLive.getActiveTablesTable();
            applyFontSize(21);
            panelLive.changeGUISize();
            for (int col = 0; col < expected100.length; col++) {
                int expected150 = Math.round(expected100[col] * 1.5f);
                assertEquals("Unexpected live-scaled 150% width for tables column " + col,
                        expected150, columnByModelIndex(tableLive, col).getPreferredWidth());
            }

            TablesPanel panel150 = new TablesPanel();
            JTable table150 = panel150.getActiveTablesTable();
            assertTrue(columnByModelIndex(table150, TablesTableModel.COLUMN_INFO).getPreferredWidth() >= 420);
            assertEquals(Math.round(84 * 1.5f),
                    columnByModelIndex(table150, TablesTableModel.COLUMN_MINIMUM_RATING).getPreferredWidth());
            assertEquals(Math.round(84 * 1.5f),
                    columnByModelIndex(table150, TablesTableModel.ACTION_COLUMN).getPreferredWidth());
        });
    }
}
