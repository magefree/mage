package mage.client.util;

import com.google.common.collect.ImmutableSet;
import mage.client.MageFrame;
import mage.client.preference.MagePreferences;
import mage.constants.Constants;
import mage.view.ChatMessage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Client-side per-server ignore list stored in user preferences.
 *
 * @author JayDi85
 */
public final class IgnoreList {

    private static final String USAGE = ""
            + "<br><font color=yellow>\\ignore - shows your ignore list on this server."
            + "<br>\\ignore username - add username to ignore list (they won't be able to chat or join to your new game)."
            + "<br>\\unignore username - remove a username from your ignore list on this server.</font>";

    public static final int MAX_IGNORE_LIST_SIZE = Constants.MAX_USER_LIST_SIZE;
    public static final Set<ChatMessage.MessageType> IGNORED_MESSAGE_TYPES
            = ImmutableSet.of(ChatMessage.MessageType.TALK,
            ChatMessage.MessageType.WHISPER_FROM);

    public static String usage(String serverAddress) {
        return "<br>Your ignored list on server " + serverAddress + ": " + getIgnoredUsers(serverAddress).size()
                + USAGE;
    }

    public static Set<String> getIgnoredUsers(String serverAddress) {
        return MagePreferences.ignoreList(serverAddress);
    }

    public static void setIgnoredUsers(String serverAddress, Collection<String> users) throws BackingStoreException {
        MagePreferences.setIgnoredUsers(serverAddress, users);
        updateServerLobbyTables();
    }

    public static String getIgnoreListInfo(String serverAddress) {
        List<String> list = new ArrayList<>(getIgnoredUsers(serverAddress));
        Collections.sort(list);
        return "<font color=yellow>Current ignore list on " + serverAddress + " (total: " + list.size() + "): "
                + "[" + String.join(", ", list) + "]"
                + "</font>";
    }

    public static String ignore(String serverAddress, String user) {
        if (user == null || user.isEmpty()) {
            return getIgnoreListInfo(serverAddress);
        }

        if (user.length() > Preferences.MAX_KEY_LENGTH || user.indexOf('\0') >= 0) {
            return "Invalid username (max " + Preferences.MAX_KEY_LENGTH + " characters).";
        }

        if (getIgnoredUsers(serverAddress).size() >= MAX_IGNORE_LIST_SIZE) {
            return "Your ignore list is too big (max " + MAX_IGNORE_LIST_SIZE + "), remove a user to be able to add a new one.";
        }

        if (userIsIgnored(serverAddress, user)) {
            return user + " is already on your ignore list on " + serverAddress;
        }

        MagePreferences.addIgnoredUser(serverAddress, user);
        updateServerLobbyTables();

        return "Added " + user + " to your ignore list on " + serverAddress + " (total: " + getIgnoredUsers(serverAddress).size() + ")";
    }

    private static void updateServerLobbyTables() {
        MageFrame mageFrame = MageFrame.getInstance();
        if (mageFrame != null) {
            mageFrame.onUserListsChanged();
        }
    }

    public static String unignore(String serverAddress, String user) {
        if (user == null || user.isEmpty()) {
            return usage(serverAddress);
        }
        if (MagePreferences.removeIgnoredUser(serverAddress, user)) {
            updateServerLobbyTables();
            return "Removed " + user + " from your ignore list on " + serverAddress + " (total: " + getIgnoredUsers(serverAddress).size() + ")";
        } else {
            return "No such user \"" + user + "\" on your ignore list on " + serverAddress + " (total: " + getIgnoredUsers(serverAddress).size() + ")";
        }
    }

    public static boolean userIsIgnored(String serverAddress, String username) {
        return MagePreferences.isIgnoredUser(serverAddress, username);
    }
}
