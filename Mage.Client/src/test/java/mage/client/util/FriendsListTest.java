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
public class FriendsListTest {

    private static final String TEST_SERVER = "test.friends.xx";

    @Before
    public void setUp() throws Exception {
        MagePreferences.clearFriendsList(TEST_SERVER);
    }

    @After
    public void tearDown() throws Exception {
        MagePreferences.clearFriendsList(TEST_SERVER);
    }

    @Test
    public void test_AddRemoveAndQueryFriend() {
        assertFalse(FriendsList.isFriend(TEST_SERVER, "alice"));
        assertTrue(FriendsList.addFriend(TEST_SERVER, "alice"));
        assertFalse(FriendsList.addFriend(TEST_SERVER, "alice"));
        assertTrue(FriendsList.isFriend(TEST_SERVER, "alice"));

        assertTrue(FriendsList.addFriend(TEST_SERVER, "Mr. Clean"));
        assertTrue(FriendsList.isFriend(TEST_SERVER, "Mr. Clean"));
        assertEquals(2, FriendsList.getFriends(TEST_SERVER).size());

        assertTrue(FriendsList.removeFriend(TEST_SERVER, "alice"));
        assertFalse(FriendsList.removeFriend(TEST_SERVER, "alice"));
        assertFalse(FriendsList.isFriend(TEST_SERVER, "alice"));
        assertEquals(1, FriendsList.getFriends(TEST_SERVER).size());
    }

    @Test
    public void test_EmptyAndNullIgnored() {
        assertFalse(FriendsList.addFriend(TEST_SERVER, ""));
        assertFalse(FriendsList.addFriend(TEST_SERVER, null));
        assertFalse(FriendsList.removeFriend(TEST_SERVER, ""));
        assertFalse(FriendsList.removeFriend(TEST_SERVER, null));
        assertFalse(FriendsList.isFriend(TEST_SERVER, ""));
        assertFalse(FriendsList.isFriend(TEST_SERVER, null));
        assertTrue(FriendsList.getFriends(TEST_SERVER).isEmpty());
    }

    @Test
    public void test_SetFriendsReplacesList() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("charlie", "alice", "bob"));
        Set<String> friends = FriendsList.getFriends(TEST_SERVER);
        assertEquals(3, friends.size());
        assertTrue(friends.containsAll(Arrays.asList("alice", "bob", "charlie")));

        FriendsList.setFriends(TEST_SERVER, Arrays.asList("bob", "dave"));
        friends = FriendsList.getFriends(TEST_SERVER);
        assertEquals(2, friends.size());
        assertTrue(friends.contains("bob"));
        assertTrue(friends.contains("dave"));
        assertFalse(friends.contains("alice"));
    }

    @Test
    public void test_MaxSizeEnforced() {
        assertEquals(999, Constants.MAX_USER_LIST_SIZE);
        assertEquals(Constants.MAX_USER_LIST_SIZE, FriendsList.MAX_FRIENDS_LIST_SIZE);
        for (int i = 0; i < FriendsList.MAX_FRIENDS_LIST_SIZE; i++) {
            assertTrue(FriendsList.addFriend(TEST_SERVER, "friend_" + i));
        }
        assertFalse(FriendsList.addFriend(TEST_SERVER, "overflow_friend"));
        assertEquals(FriendsList.MAX_FRIENDS_LIST_SIZE, FriendsList.getFriends(TEST_SERVER).size());
    }

    @Test
    public void test_InvalidKeyLengthAndNulRejected() {
        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i <= java.util.prefs.Preferences.MAX_KEY_LENGTH; i++) {
            tooLong.append('x');
        }
        assertFalse(FriendsList.addFriend(TEST_SERVER, tooLong.toString()));
        assertFalse(FriendsList.addFriend(TEST_SERVER, "bad\0friend"));
        assertTrue(FriendsList.getFriends(TEST_SERVER).isEmpty());
    }

    @Test
    public void test_CaseInsensitiveMatchingAndRemoval() {
        assertTrue(FriendsList.addFriend(TEST_SERVER, "AliceFriend"));
        assertFalse(FriendsList.addFriend(TEST_SERVER, "alicefriend"));
        assertEquals(1, FriendsList.getFriends(TEST_SERVER).size());
        assertTrue(FriendsList.isFriend(TEST_SERVER, "ALICEFRIEND"));
        assertTrue(FriendsList.removeFriend(TEST_SERVER, "ALICEFRIEND"));
        assertFalse(FriendsList.isFriend(TEST_SERVER, "AliceFriend"));
    }
}
