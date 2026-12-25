package mage.components.table;

import org.junit.Test;

import javax.swing.Icon;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

/**
 * Tests for TableInfo column definitions, stable IDs, and default width extraction.
 *
 * @author JayDi85
 */
public class TableInfoTest {

    @Test
    public void test_GetColumnsWidthAndLookupById() {
        TableInfo info = new TableInfo()
                .addColumn(0, "flag", 38, Icon.class, "Flag", null)
                .addColumn(1, "player_name", 145, String.class, "Players", "Online players")
                .addColumn(2, "constructed_rating", 58, Integer.class, "CR", "Constructed Rating")
                .addColumn(3, "matches", 165, String.class, "Matches", "Match history");

        assertArrayEquals(new int[]{38, 145, 58, 165}, info.getColumnsWidth());
        assertEquals(Integer.valueOf(2), info.getColumnById("constructed_rating").getIndex());
        assertEquals("matches", info.getColumnByIndex(3).getId());
        assertNull(info.getColumnById("nonexistent"));
        assertNull(info.getColumnById(null));
    }

    @Test
    public void test_RejectsInvalidAndDuplicateColumnIdsOrIndices() {
        TableInfo info = new TableInfo()
                .addColumn(0, "flag", 38, Icon.class, "Flag", null);

        try {
            info.addColumn(1, "flag", 50, String.class, "DupId", null);
            fail("Expected duplicate column id to fail");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            info.addColumn(0, "other_id", 50, String.class, "DupIndex", null);
            fail("Expected duplicate column index to fail");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        for (String badId : new String[]{null, "", "UpperCase", "with space", "with=equals", "with,comma"}) {
            try {
                new TableInfo().addColumn(0, badId, 50, String.class, "Bad", null);
                fail("Expected invalid column id to fail: " + badId);
            } catch (IllegalArgumentException expected) {
                // expected
            }
        }
    }
}
