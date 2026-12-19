package mage.client.util.gui;

import mage.client.dialog.PreferencesDialog;
import mage.client.util.GUISizeHelper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * Tests for TableUtil column width restoration, validation, and GUI scaling helpers.
 *
 * @author JayDi85
 */
public class TableUtilTest {

    private static final String TEST_WIDTH_KEY = "testTableUtilColumnWidth";
    private static final String TEST_ORDER_KEY = "testTableUtilColumnOrder";

    private String previousDialogFontSize;
    private float previousDialogGuiScale;

    @Before
    public void setUp() {
        previousDialogFontSize = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, "14");
        previousDialogGuiScale = GUISizeHelper.dialogGuiScale;
        PreferencesDialog.removeValue(TEST_WIDTH_KEY);
        PreferencesDialog.removeValue(TEST_ORDER_KEY);
    }

    @After
    public void tearDown() {
        PreferencesDialog.removeValue(TEST_WIDTH_KEY);
        PreferencesDialog.removeValue(TEST_ORDER_KEY);
        PreferencesDialog.saveValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE,
                previousDialogFontSize == null ? "14" : previousDialogFontSize);
        GUISizeHelper.calculateGUISizes();
        if (previousDialogGuiScale > 0f) {
            GUISizeHelper.dialogGuiScale = previousDialogGuiScale;
        }
    }

    @Test
    public void test_SetColumnWidthAndOrder_AppliesDefaultsAndIgnoresExtraDefaultEntries() {
        JTable table = new JTable(new DefaultTableModel(new Object[][]{}, new String[]{"A", "B", "C"}));
        int[] defaultsLongerThanTable = {40, 120, 80, 99, 150};

        TableUtil.setColumnWidthAndOrder(table, defaultsLongerThanTable, TEST_WIDTH_KEY, TEST_ORDER_KEY);

        assertEquals(JTable.AUTO_RESIZE_OFF, table.getAutoResizeMode());
        assertEquals(40, table.getColumnModel().getColumn(0).getPreferredWidth());
        assertEquals(120, table.getColumnModel().getColumn(1).getPreferredWidth());
        assertEquals(80, table.getColumnModel().getColumn(2).getPreferredWidth());
    }

    @Test
    public void test_SetColumnWidthAndOrder_RestoresValidSavedValuesAndFallsBackOnCorruptedEntries() {
        JTable table = new JTable(new DefaultTableModel(new Object[][]{}, new String[]{"A", "B", "C"}));
        int[] defaults = {40, 120, 80};

        // Positive saved widths and valid permutation order are applied
        PreferencesDialog.saveValue(TEST_WIDTH_KEY, "55,150,95");
        PreferencesDialog.saveValue(TEST_ORDER_KEY, "2,0,1");
        TableUtil.setColumnWidthAndOrder(table, defaults, TEST_WIDTH_KEY, TEST_ORDER_KEY);

        assertEquals(2, table.convertColumnIndexToModel(0));
        assertEquals(0, table.convertColumnIndexToModel(1));
        assertEquals(1, table.convertColumnIndexToModel(2));
        assertEquals(95, table.getColumnModel().getColumn(0).getPreferredWidth());
        assertEquals(55, table.getColumnModel().getColumn(1).getPreferredWidth());
        assertEquals(150, table.getColumnModel().getColumn(2).getPreferredWidth());

        // Non-positive/corrupt saved widths fall back to default; corrupt order (duplicates/non-numeric/negative) is ignored
        JTable table2 = new JTable(new DefaultTableModel(new Object[][]{}, new String[]{"A", "B", "C"}));
        PreferencesDialog.saveValue(TEST_WIDTH_KEY, "bad,0,90");
        PreferencesDialog.saveValue(TEST_ORDER_KEY, "bad,1,2");
        TableUtil.setColumnWidthAndOrder(table2, defaults, TEST_WIDTH_KEY, TEST_ORDER_KEY);

        assertEquals(0, table2.convertColumnIndexToModel(0));
        assertEquals(1, table2.convertColumnIndexToModel(1));
        assertEquals(2, table2.convertColumnIndexToModel(2));
        assertEquals(40, table2.getColumnModel().getColumn(0).getPreferredWidth());
        assertEquals(120, table2.getColumnModel().getColumn(1).getPreferredWidth());
        assertEquals(90, table2.getColumnModel().getColumn(2).getPreferredWidth());

        JTable table3 = new JTable(new DefaultTableModel(new Object[][]{}, new String[]{"A", "B", "C"}));
        PreferencesDialog.saveValue(TEST_ORDER_KEY, "0,0,1");
        TableUtil.setColumnWidthAndOrder(table3, defaults, TEST_WIDTH_KEY, TEST_ORDER_KEY);
        assertEquals(0, table3.convertColumnIndexToModel(0));
        assertEquals(1, table3.convertColumnIndexToModel(1));
        assertEquals(2, table3.convertColumnIndexToModel(2));
    }

    @Test
    public void test_SetColumnWidthAndOrder_PreservesOrderWhenColumnsAddedOrRemovedAtEnd() {
        // New column D added at the end: saved order for A,B,C stays intact and D stays at the end
        JTable expandedTable = new JTable(new DefaultTableModel(new Object[][]{}, new String[]{"A", "B", "C", "D"}));
        int[] expandedDefaults = {40, 120, 80, 60};
        PreferencesDialog.saveValue(TEST_WIDTH_KEY, "55,150,95");
        PreferencesDialog.saveValue(TEST_ORDER_KEY, "2,0,1");

        TableUtil.setColumnWidthAndOrder(expandedTable, expandedDefaults, TEST_WIDTH_KEY, TEST_ORDER_KEY);

        assertEquals(2, expandedTable.convertColumnIndexToModel(0));
        assertEquals(0, expandedTable.convertColumnIndexToModel(1));
        assertEquals(1, expandedTable.convertColumnIndexToModel(2));
        assertEquals(3, expandedTable.convertColumnIndexToModel(3));
        assertEquals(95, expandedTable.getColumnModel().getColumn(0).getPreferredWidth());
        assertEquals(55, expandedTable.getColumnModel().getColumn(1).getPreferredWidth());
        assertEquals(150, expandedTable.getColumnModel().getColumn(2).getPreferredWidth());
        assertEquals(60, expandedTable.getColumnModel().getColumn(3).getPreferredWidth());

        // Tail column removed (or older client reading newer prefs): out-of-range tail index is skipped
        JTable shrunkTable = new JTable(new DefaultTableModel(new Object[][]{}, new String[]{"A", "B", "C"}));
        int[] shrunkDefaults = {40, 120, 80};
        PreferencesDialog.saveValue(TEST_WIDTH_KEY, "55,150,95,70");
        PreferencesDialog.saveValue(TEST_ORDER_KEY, "3,2,0,1");

        TableUtil.setColumnWidthAndOrder(shrunkTable, shrunkDefaults, TEST_WIDTH_KEY, TEST_ORDER_KEY);

        assertEquals(2, shrunkTable.convertColumnIndexToModel(0));
        assertEquals(0, shrunkTable.convertColumnIndexToModel(1));
        assertEquals(1, shrunkTable.convertColumnIndexToModel(2));
        assertEquals(95, shrunkTable.getColumnModel().getColumn(0).getPreferredWidth());
        assertEquals(55, shrunkTable.getColumnModel().getColumn(1).getPreferredWidth());
        assertEquals(150, shrunkTable.getColumnModel().getColumn(2).getPreferredWidth());
    }

    @Test
    public void test_ScaleColumnWidthsAndRescaleColumns() {
        int[] base = {40, 100, 200};

        // Uninitialized scale (0f) safely treats scale as 1.0 instead of collapsing to 1px
        GUISizeHelper.dialogGuiScale = 0f;
        assertArrayEquals(new int[]{40, 100, 200}, TableUtil.scaleColumnWidths(base));

        // 150% scale (21pt / 14pt)
        PreferencesDialog.saveValue(PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE, "21");
        GUISizeHelper.calculateGUISizes();
        assertArrayEquals(new int[]{60, 150, 300}, TableUtil.scaleColumnWidths(base));

        JTable table = new JTable(new DefaultTableModel(new Object[][]{}, new String[]{"A", "B", "C"}));
        TableUtil.setColumnWidthAndOrder(table, base, TEST_WIDTH_KEY, TEST_ORDER_KEY);
        TableUtil.rescaleColumns(table, 1.5f);
        assertEquals(60, table.getColumnModel().getColumn(0).getPreferredWidth());
        assertEquals(150, table.getColumnModel().getColumn(1).getPreferredWidth());
        assertEquals(300, table.getColumnModel().getColumn(2).getPreferredWidth());
    }
}
