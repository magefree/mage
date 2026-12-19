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
import static org.junit.Assert.assertTrue;

/**
 * Verifies default column widths, headers, and GUI size scaling in lobby tables and online players list.
 *
 * @author JayDi85
 */
public class LobbyTableColumnsDefaultsTest {

    private String previousDialogFontSize;
    private String previousUsersWidth;
    private String previousUsersOrder;
    private String previousTablesWidth;
    private String previousTablesOrder;
    private ThemeType previousTheme;

    @Before
    public void setUp() {
        previousDialogFontSize = PreferencesDialog.getCachedValue(KEY_GUI_DIALOG_FONT_SIZE, "14");
        previousUsersWidth = PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_WIDTH, null);
        previousUsersOrder = PreferencesDialog.getCachedValue(KEY_USERS_COLUMNS_ORDER, null);
        previousTablesWidth = PreferencesDialog.getCachedValue(KEY_TABLES_COLUMNS_WIDTH, null);
        previousTablesOrder = PreferencesDialog.getCachedValue(KEY_TABLES_COLUMNS_ORDER, null);
        previousTheme = PreferencesDialog.getCurrentTheme();

        PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
        PreferencesDialog.removeValue(KEY_USERS_COLUMNS_WIDTH);
        PreferencesDialog.removeValue(KEY_USERS_COLUMNS_ORDER);
        PreferencesDialog.removeValue(KEY_TABLES_COLUMNS_WIDTH);
        PreferencesDialog.removeValue(KEY_TABLES_COLUMNS_ORDER);
        applyFontSize(14);
    }

    @After
    public void tearDown() {
        restoreKey(KEY_USERS_COLUMNS_WIDTH, previousUsersWidth);
        restoreKey(KEY_USERS_COLUMNS_ORDER, previousUsersOrder);
        restoreKey(KEY_TABLES_COLUMNS_WIDTH, previousTablesWidth);
        restoreKey(KEY_TABLES_COLUMNS_ORDER, previousTablesOrder);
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

            // Live GUI scale change from 100% (14pt) to 150% (21pt) rescales columns proportionally
            applyFontSize(21);
            panel100.changeGUISize();
            for (int col = 0; col < expected100.length; col++) {
                int expected150 = Math.round(expected100[col] * 1.5f);
                assertEquals("Unexpected live-scaled 150% width for players column " + col,
                        expected150, columnByModelIndex(table100, col).getPreferredWidth());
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
            TablesPanel panel100 = new TablesPanel();
            JTable table100 = panel100.getActiveTablesTable();

            assertEquals(15, table100.getColumnCount());
            int[] expected100 = {44, 215, 215, 68, 170, 180, 285, 152, 78, 140, 82, 56, 64, 84, 84};
            for (int col = 0; col < expected100.length; col++) {
                assertEquals("Unexpected 100% width for tables column " + col,
                        expected100[col], columnByModelIndex(table100, col).getPreferredWidth());
            }

            // Live GUI scale change from 100% to 150% rescales active tables columns
            applyFontSize(21);
            panel100.changeGUISize();
            for (int col = 0; col < expected100.length; col++) {
                int expected150 = Math.round(expected100[col] * 1.5f);
                assertEquals("Unexpected live-scaled 150% width for tables column " + col,
                        expected150, columnByModelIndex(table100, col).getPreferredWidth());
            }

            // Fresh construction at 150% initializes with scaled defaults including Min Rating and Action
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
