package mage.client.preference;

import mage.client.dialog.PreferencesDialog;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;

import static org.junit.Assert.*;

public class MagePreferencesTest {
    @Before
    public void setUp() throws Exception {
        MagePreferences.clearIgnoreList("test.com.xx");
        MagePreferences.clearFriendsList("test.com.xx");
        MagePreferences.clearFriendsList("other.com.xx");
    }

    @After
    public void tearDown() throws Exception {
        MagePreferences.clearIgnoreList("test.com.xx");
        MagePreferences.clearFriendsList("test.com.xx");
        MagePreferences.clearFriendsList("other.com.xx");
    }

    @Test
    public void testIgnoreList() throws Exception {
        assertEquals(0, MagePreferences.ignoreList("test.com.xx").size());
        assertFalse(MagePreferences.removeIgnoredUser("test.com.xx", "test"));

        MagePreferences.addIgnoredUser("test.com.xx", "test");
        assertEquals(1, MagePreferences.ignoreList("test.com.xx").size());
        assertEquals(0, MagePreferences.ignoreList("other.com.xx").size());

        MagePreferences.addIgnoredUser("test.com.xx", "lul");
        assertEquals(2, MagePreferences.ignoreList("test.com.xx").size());

        assertTrue(MagePreferences.ignoreList("test.com.xx").contains("test"));
        assertTrue(MagePreferences.ignoreList("test.com.xx").contains("lul"));

        assertTrue(MagePreferences.removeIgnoredUser("test.com.xx", "test"));
        assertFalse(MagePreferences.removeIgnoredUser("test.com.xx", "test"));
        assertEquals(1, MagePreferences.ignoreList("test.com.xx").size());

        assertTrue(MagePreferences.removeIgnoredUser("test.com.xx", "lul"));
        assertFalse(MagePreferences.removeIgnoredUser("test.com.xx", "lul"));
        assertEquals(0, MagePreferences.ignoreList("test.com.xx").size());

        assertFalse(MagePreferences.ignoreList("test.com.xx").contains("test"));
        assertFalse(MagePreferences.ignoreList("test.com.xx").contains("lul"));
    }

    @Test
    public void testFriendsListAndBulkSet() throws Exception {
        assertEquals(0, MagePreferences.friendsList("test.com.xx").size());
        assertFalse(MagePreferences.removeFriendUser("test.com.xx", "alice"));

        MagePreferences.addFriendUser("test.com.xx", "alice");
        assertEquals(1, MagePreferences.friendsList("test.com.xx").size());
        assertEquals(0, MagePreferences.friendsList("other.com.xx").size());
        assertEquals(0, MagePreferences.ignoreList("test.com.xx").size());

        MagePreferences.setFriendsUsers("test.com.xx", Arrays.asList("alice", "bob", "Mr. Clean"));
        Set<String> friends = MagePreferences.friendsList("test.com.xx");
        assertEquals(3, friends.size());
        assertTrue(friends.contains("alice"));
        assertTrue(friends.contains("bob"));
        assertTrue(friends.contains("Mr. Clean"));

        MagePreferences.setFriendsUsers("test.com.xx", Collections.singletonList("bob"));
        friends = MagePreferences.friendsList("test.com.xx");
        assertEquals(1, friends.size());
        assertTrue(friends.contains("bob"));
        assertFalse(friends.contains("alice"));

        MagePreferences.setIgnoredUsers("test.com.xx", Arrays.asList("troll1", "troll2"));
        assertEquals(2, MagePreferences.ignoreList("test.com.xx").size());
        assertEquals(1, MagePreferences.friendsList("test.com.xx").size());
    }

    @Test
    public void testUserListCacheCoherenceAndDefensiveCopy() throws Exception {
        MagePreferences.addFriendUser("test.com.xx", "alice");
        MagePreferences.addIgnoredUser("test.com.xx", "troll");

        assertTrue(MagePreferences.isFriendUser("test.com.xx", "alice"));
        assertFalse(MagePreferences.isFriendUser("test.com.xx", "bob"));
        assertTrue(MagePreferences.isIgnoredUser("test.com.xx", "troll"));
        assertFalse(MagePreferences.isIgnoredUser("other.com.xx", "troll"));

        // Mutating returned copies must not corrupt internal cache
        Set<String> friendsCopy = MagePreferences.friendsList("test.com.xx");
        friendsCopy.add("injected");
        friendsCopy.remove("alice");
        assertTrue(MagePreferences.isFriendUser("test.com.xx", "alice"));
        assertFalse(MagePreferences.isFriendUser("test.com.xx", "injected"));

        // Cold reload from backing Preferences after cache clear
        MagePreferences.clearUserListCache();
        assertTrue(MagePreferences.isFriendUser("test.com.xx", "alice"));
        assertTrue(MagePreferences.isIgnoredUser("test.com.xx", "troll"));

        // Removal and clear keep cache coherent
        assertTrue(MagePreferences.removeFriendUser("test.com.xx", "alice"));
        assertFalse(MagePreferences.isFriendUser("test.com.xx", "alice"));
        MagePreferences.clearIgnoreList("test.com.xx");
        assertFalse(MagePreferences.isIgnoredUser("test.com.xx", "troll"));

        // Null / empty server or username guards
        assertFalse(MagePreferences.isFriendUser(null, "alice"));
        assertFalse(MagePreferences.isFriendUser("", "alice"));
        assertFalse(MagePreferences.isIgnoredUser("test.com.xx", null));
        assertFalse(MagePreferences.isIgnoredUser("test.com.xx", ""));
        assertTrue(MagePreferences.friendsList(null).isEmpty());
        assertTrue(MagePreferences.ignoreList("").isEmpty());
    }

    @Test
    public void testUserListPreservesExactSpellingsAndMatchesCaseInsensitively() throws Exception {
        // Distinct case spellings are all preserved as entered in storage/display
        MagePreferences.addFriendUser("test.com.xx", "DragonMaster");
        MagePreferences.addFriendUser("test.com.xx", "dragonmaster");
        assertEquals(2, MagePreferences.friendsList("test.com.xx").size());
        assertTrue(MagePreferences.friendsList("test.com.xx").contains("DragonMaster"));
        assertTrue(MagePreferences.friendsList("test.com.xx").contains("dragonmaster"));
        assertTrue(MagePreferences.isFriendUser("test.com.xx", "DragonMaster"));
        assertTrue(MagePreferences.isFriendUser("test.com.xx", "dragonmaster"));
        assertTrue(MagePreferences.isFriendUser("test.com.xx", "DRAGONMASTER"));

        // Removing by any case clears all matching variants cleanly
        assertTrue(MagePreferences.removeFriendUser("test.com.xx", "DRAGONMASTER"));
        assertFalse(MagePreferences.isFriendUser("test.com.xx", "DragonMaster"));
        assertTrue(MagePreferences.friendsList("test.com.xx").isEmpty());

        // Bulk set preserves all distinct case spellings as entered (only exact duplicates collapse)
        MagePreferences.setIgnoredUsers("test.com.xx", Arrays.asList("TrollOne", "trollone", "TROLLONE", "TrollOne", "OtherBad"));
        Set<String> ignored = MagePreferences.ignoreList("test.com.xx");
        assertEquals(4, ignored.size());
        assertTrue(ignored.contains("TrollOne"));
        assertTrue(ignored.contains("trollone"));
        assertTrue(ignored.contains("TROLLONE"));
        assertTrue(ignored.contains("OtherBad"));
        assertTrue(MagePreferences.isIgnoredUser("test.com.xx", "tRoLlOnE"));

        // Cold reload from backing Preferences preserves all exact spellings and case-insensitive lookup
        MagePreferences.clearUserListCache();
        Set<String> reloaded = MagePreferences.ignoreList("test.com.xx");
        assertEquals(4, reloaded.size());
        assertTrue(reloaded.contains("TrollOne"));
        assertTrue(reloaded.contains("trollone"));
        assertTrue(reloaded.contains("TROLLONE"));
        assertTrue(MagePreferences.isIgnoredUser("test.com.xx", "tRoLlOnE"));
        assertTrue(MagePreferences.removeIgnoredUser("test.com.xx", "tRoLlOnE"));
        assertFalse(MagePreferences.isIgnoredUser("test.com.xx", "TrollOne"));
    }

    @Test
    public void testGuiSizeRecommends() {
        // possible presets
        // 1366 x 768
        // 1920 x 1080
        // 2560 x 1440
        // 3840 x 2160
        PreferencesDialog.DefaultSizeSettings defaultSizeSettings = PreferencesDialog.getDefaultSizeSettings();

        String needPreset = "1366 x 768";
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 0));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 100));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 767));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 768));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 769));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 1079));

        needPreset = "1920 x 1080";
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 1080));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 1081));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 1439));

        needPreset = "2560 x 1440";
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 1440));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 1441));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 2159));

        needPreset = "3840 x 2160";
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 2160));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 5000));
        Assert.assertEquals(needPreset, defaultSizeSettings.findBestPreset(96, 5000));
    }
}