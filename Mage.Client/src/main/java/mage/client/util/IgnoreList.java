package mage.client.util;

import mage.client.MageFrame;
import mage.client.preference.MagePreferences;
import mage.constants.Constants;
import mage.view.ChatMessage;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Client-side per-server ignore list stored in user preferences.
 *
 * @author JayDi85
 */
public final class IgnoreList {

    public static final int MAX_IGNORE_LIST_SIZE = Constants.MAX_USER_LIST_SIZE;
    public static final Set<ChatMessage.MessageType> IGNORED_MESSAGE_TYPES = Collections.unmodifiableSet(
            EnumSet.of(ChatMessage.MessageType.TALK, ChatMessage.MessageType.WHISPER_FROM)
    );

    private IgnoreList() {
    }

    public static Set<String> getIgnoredUsers(String serverAddress) {
        return MagePreferences.ignoreList(serverAddress);
    }

    public static void setIgnoredUsers(String serverAddress, Collection<String> users) throws BackingStoreException {
        MagePreferences.setIgnoredUsers(serverAddress, users);
        notifyUserListsChanged();
    }

    public static boolean addIgnoredUser(String serverAddress, String user) {
        if (user == null || user.isEmpty() || user.length() > Preferences.MAX_KEY_LENGTH || user.indexOf('\0') >= 0) {
            return false;
        }
        if (userIsIgnored(serverAddress, user)) {
            return false;
        }
        if (getIgnoredUsers(serverAddress).size() >= MAX_IGNORE_LIST_SIZE) {
            return false;
        }
        MagePreferences.addIgnoredUser(serverAddress, user);
        notifyUserListsChanged();
        return true;
    }

    public static boolean removeIgnoredUser(String serverAddress, String user) {
        if (user == null || user.isEmpty()) {
            return false;
        }
        boolean removed = MagePreferences.removeIgnoredUser(serverAddress, user);
        if (removed) {
            notifyUserListsChanged();
        }
        return removed;
    }

    public static boolean userIsIgnored(String serverAddress, String username) {
        return MagePreferences.isIgnoredUser(serverAddress, username);
    }

    private static void notifyUserListsChanged() {
        MageFrame mageFrame = MageFrame.getInstance();
        if (mageFrame != null) {
            mageFrame.onUserListsChanged();
        }
    }
}
