package mage.components.table;

import org.junit.Test;

import javax.swing.Icon;

import static org.junit.Assert.assertArrayEquals;

/**
 * Tests for TableInfo column definitions and default width extraction.
 *
 * @author JayDi85
 */
public class TableInfoTest {

    @Test
    public void test_GetColumnsWidthReturnsConfiguredWidthsNotIndices() {
        TableInfo info = new TableInfo()
                .addColumn(0, 38, Icon.class, "Flag", null)
                .addColumn(1, 145, String.class, "Players", "Online players")
                .addColumn(2, 58, Integer.class, "CR", "Constructed Rating")
                .addColumn(3, 165, String.class, "Matches", "Match history");

        assertArrayEquals(new int[]{38, 145, 58, 165}, info.getColumnsWidth());
    }
}
