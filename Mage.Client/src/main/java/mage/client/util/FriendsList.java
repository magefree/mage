package mage.client.util;

import mage.client.MageFrame;
import mage.client.preference.MagePreferences;
import mage.constants.Constants;

import java.util.Collection;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Client-side per-server friends list stored in user preferences.
 *
 * @author JayDi85
 */
public final class FriendsList {

    public static final int MAX_FRIENDS_LIST_SIZE = Constants.MAX_USER_LIST_SIZE;

    private FriendsList() {
    }

    public static Set<String> getFriends(String serverAddress) {
        return MagePreferences.friendsList(serverAddress);
    }

    public static void setFriends(String serverAddress, Collection<String> users) throws BackingStoreException {
        MagePreferences.setFriendsUsers(serverAddress, users);
        notifyUserListsChanged();
    }

    public static boolean addFriend(String serverAddress, String user) {
        if (user == null || user.isEmpty() || user.length() > Preferences.MAX_KEY_LENGTH || user.indexOf('\0') >= 0) {
            return false;
        }
        if (isFriend(serverAddress, user)) {
            return false;
        }
        Set<String> current = MagePreferences.friendsList(serverAddress);
        if (current.size() >= MAX_FRIENDS_LIST_SIZE) {
            return false;
        }
        MagePreferences.addFriendUser(serverAddress, user);
        notifyUserListsChanged();
        return true;
    }

    public static boolean removeFriend(String serverAddress, String user) {
        if (user == null || user.isEmpty()) {
            return false;
        }
        boolean removed = MagePreferences.removeFriendUser(serverAddress, user);
        if (removed) {
            notifyUserListsChanged();
        }
        return removed;
    }

    public static boolean isFriend(String serverAddress, String username) {
        return MagePreferences.isFriendUser(serverAddress, username);
    }

    private static void notifyUserListsChanged() {
        MageFrame mageFrame = MageFrame.getInstance();
        if (mageFrame != null) {
            mageFrame.onUserListsChanged();
        }
    }
}
