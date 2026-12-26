package mage.client.util;

import mage.client.preference.MagePreferences;
import mage.constants.Constants;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * @author JayDi85
 */
public class IgnoreListTest {

    private static final String TEST_SERVER = "test.com.xx";

    @Before
    public void setUp() throws Exception {
        MagePreferences.clearIgnoreList(TEST_SERVER);
    }

    @After
    public void tearDown() throws Exception {
        MagePreferences.clearIgnoreList(TEST_SERVER);
    }

    @Test
    public void test_AddRemoveAndQueryIgnoredUser() {
        assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, "kranken"));
        assertTrue(IgnoreList.addIgnoredUser(TEST_SERVER, "kranken"));
        assertFalse(IgnoreList.addIgnoredUser(TEST_SERVER, "kranken"));
        assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "kranken"));

        assertTrue(IgnoreList.addIgnoredUser(TEST_SERVER, "test test test"));
        assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "test test test"));
        assertTrue(IgnoreList.addIgnoredUser(TEST_SERVER, " "));
        assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, " "));
        assertEquals(3, IgnoreList.getIgnoredUsers(TEST_SERVER).size());

        assertTrue(IgnoreList.removeIgnoredUser(TEST_SERVER, "kranken"));
        assertFalse(IgnoreList.removeIgnoredUser(TEST_SERVER, "kranken"));
        assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, "kranken"));
        assertEquals(2, IgnoreList.getIgnoredUsers(TEST_SERVER).size());
    }

    @Test
    public void test_CaseInsensitiveMatchingAndRemoval() {
        assertTrue(IgnoreList.addIgnoredUser(TEST_SERVER, "TrollUser"));
        assertFalse(IgnoreList.addIgnoredUser(TEST_SERVER, "trolluser"));
        assertFalse(IgnoreList.addIgnoredUser(TEST_SERVER, "TROLLUSER"));
        assertEquals(1, IgnoreList.getIgnoredUsers(TEST_SERVER).size());

        assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "TrollUser"));
        assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "trolluser"));
        assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "TROLLUSER"));

        assertTrue(IgnoreList.removeIgnoredUser(TEST_SERVER, "trolluser"));
        assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, "TrollUser"));
        assertTrue(IgnoreList.getIgnoredUsers(TEST_SERVER).isEmpty());
    }

    @Test
    public void test_EmptyAndNullIgnored() {
        assertFalse(IgnoreList.addIgnoredUser(TEST_SERVER, ""));
        assertFalse(IgnoreList.addIgnoredUser(TEST_SERVER, null));
        assertFalse(IgnoreList.removeIgnoredUser(TEST_SERVER, ""));
        assertFalse(IgnoreList.removeIgnoredUser(TEST_SERVER, null));
        assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, ""));
        assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, null));
        assertTrue(IgnoreList.getIgnoredUsers(TEST_SERVER).isEmpty());
    }

    @Test
    public void test_SetIgnoredUsersReplacesAndPreservesDistinctCaseSpellings() throws Exception {
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("TrollOne", "trollone", "OtherBad"));
        Set<String> ignored = IgnoreList.getIgnoredUsers(TEST_SERVER);
        assertEquals(3, ignored.size());
        assertTrue(ignored.contains("TrollOne"));
        assertTrue(ignored.contains("trollone"));
        assertTrue(ignored.contains("OtherBad"));
        assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "TROLLONE"));
    }

    @Test
    public void test_MaxSizeEnforced() {
        assertEquals(999, Constants.MAX_USER_LIST_SIZE);
        assertEquals(Constants.MAX_USER_LIST_SIZE, IgnoreList.MAX_IGNORE_LIST_SIZE);
        for (int i = 0; i < IgnoreList.MAX_IGNORE_LIST_SIZE; i++) {
            assertTrue(IgnoreList.addIgnoredUser(TEST_SERVER, "" + i));
        }
        assertFalse(IgnoreList.addIgnoredUser(TEST_SERVER, "lul"));
        assertEquals(IgnoreList.MAX_IGNORE_LIST_SIZE, IgnoreList.getIgnoredUsers(TEST_SERVER).size());
    }

    @Test
    public void test_InvalidKeyLengthAndNulRejected() {
        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i <= java.util.prefs.Preferences.MAX_KEY_LENGTH; i++) {
            tooLong.append('a');
        }
        assertFalse(IgnoreList.addIgnoredUser(TEST_SERVER, tooLong.toString()));
        assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, tooLong.toString()));

        assertFalse(IgnoreList.addIgnoredUser(TEST_SERVER, "bad\0name"));
        assertFalse(IgnoreList.userIsIgnored(TEST_SERVER, "bad\0name"));
    }
}
