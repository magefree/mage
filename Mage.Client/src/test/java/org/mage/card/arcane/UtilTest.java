package org.mage.card.arcane;

import org.junit.Assert;
import org.junit.Test;

import java.util.Locale;

/**
 * Verifies OS detection flags on Util.
 *
 * @author JayDi85
 */
public class UtilTest {

    @Test
    public void test_OsFlags_MatchSystemOsName() {
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ENGLISH);
        Assert.assertEquals("Util.isWindows must match os.name", osName.contains("windows"), Util.isWindows);
        Assert.assertEquals("Util.isMac must match os.name", osName.contains("mac"), Util.isMac);
    }
}
