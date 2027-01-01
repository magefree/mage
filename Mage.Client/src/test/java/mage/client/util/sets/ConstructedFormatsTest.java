package mage.client.util.sets;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/**
 * Verifies deterministic rebuild detection in ConstructedFormats.ensureLists().
 *
 * @author JayDi85
 */
public class ConstructedFormatsTest {

    private static final List<String> BUILTIN_FORMATS = Arrays.asList(
            ConstructedFormats.STANDARD,
            ConstructedFormats.EXTENDED,
            ConstructedFormats.FRONTIER,
            ConstructedFormats.PIONEER,
            ConstructedFormats.MODERN,
            ConstructedFormats.VINTAGE_LEGACY,
            ConstructedFormats.HISTORIC,
            ConstructedFormats.JOKE,
            ConstructedFormats.CUSTOM,
            ConstructedFormats.XMAGE_SETS
    );

    @Test
    public void test_EnsureLists_DoesNotRebuildWhenOnlySomeFormatsEmpty() {
        try {
            ConstructedFormats.buildLists();

            clearAllFormatListsExceptXmage();
            List<String> xmageBefore = ConstructedFormats.getSetsByFormat(ConstructedFormats.XMAGE_SETS);
            Assert.assertNotNull(xmageBefore);
            Assert.assertFalse("XMAGE sets must remain populated", xmageBefore.isEmpty());

            ConstructedFormats.ensureLists();
            Assert.assertSame(
                    "ensureLists must not rebuild when populated formats exist",
                    xmageBefore,
                    ConstructedFormats.getSetsByFormat(ConstructedFormats.XMAGE_SETS)
            );
        } finally {
            ConstructedFormats.buildLists();
        }
    }

    @Test
    public void test_EnsureLists_RebuildsWhenAllFormatListsEmpty() {
        try {
            ConstructedFormats.buildLists();

            clearAllFormatListsExceptXmage();
            ConstructedFormats.getSetsByFormat(ConstructedFormats.XMAGE_SETS).clear();
            Assert.assertTrue(ConstructedFormats.getSetsByFormat(ConstructedFormats.XMAGE_SETS).isEmpty());

            ConstructedFormats.ensureLists();
            Assert.assertFalse(
                    "ensureLists must rebuild when all format lists are empty",
                    ConstructedFormats.getSetsByFormat(ConstructedFormats.XMAGE_SETS).isEmpty()
            );
        } finally {
            ConstructedFormats.buildLists();
        }
    }

    private static void clearAllFormatListsExceptXmage() {
        for (String format : BUILTIN_FORMATS) {
            if (!ConstructedFormats.XMAGE_SETS.equals(format)) {
                List<String> sets = ConstructedFormats.getSetsByFormat(format);
                if (sets != null) {
                    sets.clear();
                }
            }
        }
        for (String type : ConstructedFormats.getTypes(true)) {
            if (!ConstructedFormats.ALL_SETS.equals(type) && !ConstructedFormats.XMAGE_SETS.equals(type)) {
                List<String> sets = ConstructedFormats.getSetsByFormat(type);
                if (sets != null) {
                    sets.clear();
                }
            }
        }
    }
}
