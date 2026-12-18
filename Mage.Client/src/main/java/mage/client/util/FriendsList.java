package mage.client.util;

import mage.client.preference.MagePreferences;

import java.util.Collection;
import java.util.Set;
import java.util.prefs.BackingStoreException;

/**
 * Client-side per-server friends list stored in user preferences.
 *
 * @author JayDi85
 */
public final class FriendsList {

    public static final int MAX_FRIENDS_LIST_SIZE = 500;

    private FriendsList() {
    }

    public static Set<String> getFriends(String serverAddress) {
        return MagePreferences.friendsList(serverAddress);
    }

    public static void setFriends(String serverAddress, Collection<String> users) throws BackingStoreException {
        MagePreferences.setFriendsUsers(serverAddress, users);
    }

    public static boolean addFriend(String serverAddress, String user) {
        if (user == null || user.isEmpty()) {
            return false;
        }
        Set<String> current = MagePreferences.friendsList(serverAddress);
        if (current.size() >= MAX_FRIENDS_LIST_SIZE || current.contains(user)) {
            return false;
        }
        MagePreferences.addFriendUser(serverAddress, user);
        return true;
    }

    public static boolean removeFriend(String serverAddress, String user) {
        if (user == null || user.isEmpty()) {
            return false;
        }
        return MagePreferences.removeFriendUser(serverAddress, user);
    }

    public static boolean isFriend(String serverAddress, String username) {
        if (username == null || username.isEmpty()) {
            return false;
        }
        return MagePreferences.friendsList(serverAddress).contains(username);
    }
}
