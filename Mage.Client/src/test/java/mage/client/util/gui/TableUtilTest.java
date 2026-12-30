package mage.client.util.gui;

import mage.client.ClientGuiTestBase;
import mage.client.dialog.PreferencesDialog;
import mage.client.util.GUISizeHelper;
import mage.components.table.TableInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * Tests for ID-based TableUtil column layout persistence, migration resilience, and GUI scaling helpers.
 *
 * @author JayDi85
 */
public class TableUtilTest extends ClientGuiTestBase {

    private static final String TEST_LAYOUT_KEY = "testTableUtilColumnsLayout";

    @Before
    public void setUp() throws Exception {
        PreferencesDialog.removeValue(TEST_LAYOUT_KEY);
        PreferencesDialog.saveValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, "14");
        calculateGuiSizesOnSwing();
    }

    @After
    public void tearDown() {
        PreferencesDialog.removeValue(TEST_LAYOUT_KEY);
    }

    private static TableInfo baseTableInfo() {
        return new TableInfo()
                .addColumn(0, "deck_type", 200, String.class, "Deck Type", null)
                .addColumn(1, "name", 180, String.class, "Name", null)
                .addColumn(2, "seats", 68, String.class, "Seats", null)
                .addColumn(3, "action", 84, String.class, "Action", null);
    }

    private static JTable makeTable(String... headers) {
        return new JTable(new DefaultTableModel(new Object[][]{}, headers));
    }

    @Test
    public void test_SetColumnLayout_AppliesScaledDefaultsOnFreshInstall() throws Exception {
        TableInfo info = baseTableInfo();
        onSwing(() -> {
            JTable table100 = makeTable("Deck Type", "Name", "Seats", "Action");

            TableUtil.setColumnLayout(table100, info, TEST_LAYOUT_KEY);

            assertEquals(JTable.AUTO_RESIZE_OFF, table100.getAutoResizeMode());
            assertEquals(200, table100.getColumnModel().getColumn(0).getPreferredWidth());
            assertEquals(180, table100.getColumnModel().getColumn(1).getPreferredWidth());
            assertEquals(68, table100.getColumnModel().getColumn(2).getPreferredWidth());
            assertEquals(84, table100.getColumnModel().getColumn(3).getPreferredWidth());

            // 150% scale (21pt / 14pt)
            PreferencesDialog.saveValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, "21");
            GUISizeHelper.calculateGUISizes();
            JTable table150 = makeTable("Deck Type", "Name", "Seats", "Action");
            TableUtil.setColumnLayout(table150, info, TEST_LAYOUT_KEY);
            assertEquals(300, table150.getColumnModel().getColumn(0).getPreferredWidth());
            assertEquals(270, table150.getColumnModel().getColumn(1).getPreferredWidth());
            assertEquals(102, table150.getColumnModel().getColumn(2).getPreferredWidth());
            assertEquals(126, table150.getColumnModel().getColumn(3).getPreferredWidth());
        });
    }

    @Test
    public void test_SaveAndRestoreColumnLayoutRoundTrip() throws Exception {
        TableInfo info = baseTableInfo();
        onSwing(() -> {
            JTable table = makeTable("Deck Type", "Name", "Seats", "Action");
            TableUtil.setColumnLayout(table, info, TEST_LAYOUT_KEY);

            // User moves Action (model 3) to position 0 and widens Name (model 1) to 260
            table.moveColumn(table.convertColumnIndexToView(3), 0);
            int nameViewIdx = table.convertColumnIndexToView(1);
            table.getColumnModel().getColumn(nameViewIdx).setWidth(260);
            table.getColumnModel().getColumn(nameViewIdx).setPreferredWidth(260);

            TableUtil.saveColumnLayoutToPrefs(table, info, TEST_LAYOUT_KEY);
            assertEquals("action=84,deck_type=200,name=260,seats=68",
                    PreferencesDialog.getCachedValue(TEST_LAYOUT_KEY, null));

            // Restore into a fresh JTable instance
            JTable restored = makeTable("Deck Type", "Name", "Seats", "Action");
            TableUtil.setColumnLayout(restored, info, TEST_LAYOUT_KEY);

            assertEquals(3, restored.convertColumnIndexToModel(0));
            assertEquals(0, restored.convertColumnIndexToModel(1));
            assertEquals(1, restored.convertColumnIndexToModel(2));
            assertEquals(2, restored.convertColumnIndexToModel(3));
            assertEquals(84, restored.getColumnModel().getColumn(0).getPreferredWidth());
            assertEquals(200, restored.getColumnModel().getColumn(1).getPreferredWidth());
            assertEquals(260, restored.getColumnModel().getColumn(2).getPreferredWidth());
            assertEquals(68, restored.getColumnModel().getColumn(3).getPreferredWidth());
        });
    }

    @Test
    public void test_SetColumnLayout_PreservesLayoutWhenColumnInsertedOrRemovedInMiddle() throws Exception {
        // Saved layout from previous version (4 columns, user moved action first and widened name)
        PreferencesDialog.saveValue(TEST_LAYOUT_KEY, "action=92,deck_type=230,name=260,seats=74");

        // New version inserts "priority" in the middle at model index 2, shifting seats->3 and action->4
        TableInfo insertedMiddleInfo = new TableInfo()
                .addColumn(0, "deck_type", 200, String.class, "Deck Type", null)
                .addColumn(1, "name", 180, String.class, "Name", null)
                .addColumn(2, "priority", 95, String.class, "Priority", null)
                .addColumn(3, "seats", 68, String.class, "Seats", null)
                .addColumn(4, "action", 84, String.class, "Action", null);
        TableInfo removedMiddleInfo = new TableInfo()
                .addColumn(0, "name", 180, String.class, "Name", null)
                .addColumn(1, "seats", 68, String.class, "Seats", null)
                .addColumn(2, "action", 84, String.class, "Action", null);

        onSwing(() -> {
            JTable expanded = makeTable("Deck Type", "Name", "Priority", "Seats", "Action");

            TableUtil.setColumnLayout(expanded, insertedMiddleInfo, TEST_LAYOUT_KEY);

            // Existing columns keep exact saved widths and order; new column goes to the end with its default width
            assertEquals(4, expanded.convertColumnIndexToModel(0)); // action
            assertEquals(0, expanded.convertColumnIndexToModel(1)); // deck_type
            assertEquals(1, expanded.convertColumnIndexToModel(2)); // name
            assertEquals(3, expanded.convertColumnIndexToModel(3)); // seats
            assertEquals(2, expanded.convertColumnIndexToModel(4)); // priority (new, at end)
            assertEquals(92, expanded.getColumnModel().getColumn(0).getPreferredWidth());
            assertEquals(230, expanded.getColumnModel().getColumn(1).getPreferredWidth());
            assertEquals(260, expanded.getColumnModel().getColumn(2).getPreferredWidth());
            assertEquals(74, expanded.getColumnModel().getColumn(3).getPreferredWidth());
            assertEquals(95, expanded.getColumnModel().getColumn(4).getPreferredWidth());

            // Removing "deck_type" from the middle skips the unknown ID without shifting or scrambling remaining columns
            JTable shrunk = makeTable("Name", "Seats", "Action");

            TableUtil.setColumnLayout(shrunk, removedMiddleInfo, TEST_LAYOUT_KEY);

            assertEquals(2, shrunk.convertColumnIndexToModel(0)); // action
            assertEquals(0, shrunk.convertColumnIndexToModel(1)); // name
            assertEquals(1, shrunk.convertColumnIndexToModel(2)); // seats
            assertEquals(92, shrunk.getColumnModel().getColumn(0).getPreferredWidth());
            assertEquals(260, shrunk.getColumnModel().getColumn(1).getPreferredWidth());
            assertEquals(74, shrunk.getColumnModel().getColumn(2).getPreferredWidth());
        });
    }

    @Test
    public void test_SetColumnLayout_RejectsCorruptLayoutStringsCleanly() throws Exception {
        TableInfo info = baseTableInfo();
        String[] corruptOrEmptyValues = {
                "",
                "   ",
                ",",
                ",,,",
                "=",
                "=100",
                "action=",
                ",action=84",
                "action=84,,name=200",
                "15,15,15,15",
                "action=bad,name=200",
                "action=0,name=200",
                "action=-10,name=200",
                "action=9999999999999,name=200",
                "action=2147483647,name=200",
                "action=84,action=90",
                "BadId=84,name=200",
                "action=84=90",
                "hello\nworld",
                "\u0444\u043b\u0430\u0433=100",
                "only_obsolete_a=120,only_obsolete_b=80"
        };

        onSwing(() -> {
            for (String corrupt : corruptOrEmptyValues) {
                PreferencesDialog.saveValue(TEST_LAYOUT_KEY, corrupt);
                JTable table = makeTable("Deck Type", "Name", "Seats", "Action");
                TableUtil.setColumnLayout(table, info, TEST_LAYOUT_KEY);

                assertEquals("Corrupt value should keep default order: " + corrupt, 0, table.convertColumnIndexToModel(0));
                assertEquals("Corrupt value should keep default order: " + corrupt, 1, table.convertColumnIndexToModel(1));
                assertEquals("Corrupt value should keep default order: " + corrupt, 2, table.convertColumnIndexToModel(2));
                assertEquals("Corrupt value should keep default order: " + corrupt, 3, table.convertColumnIndexToModel(3));
                assertEquals(200, table.getColumnModel().getColumn(0).getPreferredWidth());
                assertEquals(180, table.getColumnModel().getColumn(1).getPreferredWidth());
                assertEquals(68, table.getColumnModel().getColumn(2).getPreferredWidth());
                assertEquals(84, table.getColumnModel().getColumn(3).getPreferredWidth());
            }
        });
    }

    @Test
    public void test_ScaleColumnWidthsAndRescaleColumns() throws Exception {
        int[] base = {40, 100, 200};
        TableInfo info = new TableInfo()
                .addColumn(0, "col_a", 40, String.class, "A", null)
                .addColumn(1, "col_b", 100, String.class, "B", null)
                .addColumn(2, "col_c", 200, String.class, "C", null);

        onSwing(() -> {
            // Uninitialized scale (0f) safely treats scale as 1.0 instead of collapsing to 1px
            GUISizeHelper.dialogGuiScale = 0f;
            assertArrayEquals(new int[]{40, 100, 200}, TableUtil.scaleColumnWidths(base));

            // 150% scale (21pt / 14pt)
            PreferencesDialog.saveValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, "21");
            GUISizeHelper.calculateGUISizes();
            assertArrayEquals(new int[]{60, 150, 300}, TableUtil.scaleColumnWidths(base));

            PreferencesDialog.saveValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, "14");
            GUISizeHelper.calculateGUISizes();
            JTable table = makeTable("A", "B", "C");
            TableUtil.setColumnLayout(table, info, TEST_LAYOUT_KEY);
            TableUtil.rescaleColumns(table, 1.5f);
            assertEquals(60, table.getColumnModel().getColumn(0).getPreferredWidth());
            assertEquals(150, table.getColumnModel().getColumn(1).getPreferredWidth());
            assertEquals(300, table.getColumnModel().getColumn(2).getPreferredWidth());
        });
    }
}
