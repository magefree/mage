package mage.client.preference;

import com.google.common.collect.Sets;
import mage.client.MageFrame;
import mage.client.util.ClientDefaultSettings;

import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

// TODO: Move all preference related logic from MageFrame and PreferencesDialog to this class.
public final class MagePreferences {

    private static final String KEY_SERVER_ADDRESS = "serverAddress";
    private static final String KEY_SERVER_PORT = "serverPort";
    private static final String KEY_USER_NAME = "userName";
    private static final String KEY_PASSWORD = "password";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_AUTO_CONNECT = "autoConnect";
    private static final String NODE_KEY_IGNORE_LIST = "ignoreListString";
    private static final String NODE_KEY_FRIENDS_LIST = "friendsListString";
    private static final String NODE_KEY_RESTORE_SESSIONS_LIST = "restoreSessionsListString";

    private static String lastServerAddress = "";
    private static int lastServerPort = 0;
    private static String lastServerUser = "";
    private static String lastServerPassword = "";

    private static Preferences prefs() {
        // TODO: Move MageFrame.prefs to this class.
        return MageFrame.getPreferences();
    }

    public static String getServerAddress() {
        return prefs().get(KEY_SERVER_ADDRESS, "");
    }

    public static String getServerAddressWithDefault(String defaultValue) {
        return prefs().get(KEY_SERVER_ADDRESS, defaultValue);
    }

    public static void setServerAddress(String serverAddress) {
        prefs().put(KEY_SERVER_ADDRESS, serverAddress);
    }

    public static int getServerPort() {
        return prefs().getInt(KEY_SERVER_PORT, 0);
    }

    public static int getServerPortWithDefault(int defaultValue) {
        return prefs().getInt(KEY_SERVER_PORT, defaultValue);
    }

    public static void setServerPort(int port) {
        prefs().putInt(KEY_SERVER_PORT, port);
    }

    private static String prefixedKey(String prefix, String key) {
        return prefix + '/' + key;
    }

    public static String getUserName(String serverAddress) {
        String userName = prefs().get(prefixedKey(serverAddress, KEY_USER_NAME), "");

        if (!userName.isEmpty()) {
            return userName;
        }
        // For clients older than 1.4.7, userName is stored without a serverAddress prefix.
        // TODO: outdated code, can be removed, 2023-12-05
        return prefs().get(KEY_USER_NAME, "");
    }

    public static String getUserNames() {
        StringBuilder userIds = new StringBuilder();
        try {
            String[] keys = prefs().keys();
            for (String key : keys) {
                if (key.matches(".*userName$")) {
                    userIds.append(',').append(prefs().get(key, null));
                }
                if (key.matches(".*DeckPath.*")) {
                    userIds.append(',').append(prefs().get(key, null));
                }
            }
        } catch (BackingStoreException ex) {
        }
        return userIds.toString();
    }

    public static void setUserName(String serverAddress, String userName) {
        prefs().put(prefixedKey(serverAddress, KEY_USER_NAME), userName);
    }

    public static String getPassword(String serverAddress) {
        return prefs().get(prefixedKey(serverAddress, KEY_PASSWORD), "");
    }

    public static void setPassword(String serverAddress, String password) {
        prefs().put(prefixedKey(serverAddress, KEY_PASSWORD), password);
    }

    public static String getEmail(String serverAddress) {
        return prefs().get(prefixedKey(serverAddress, KEY_EMAIL), "");
    }

    public static void setEmail(String serverAddress, String userName) {
        prefs().put(prefixedKey(serverAddress, KEY_EMAIL), userName);
    }

    public static boolean getAutoConnect() {
        return prefs().getBoolean(KEY_AUTO_CONNECT, false);
    }

    public static void setAutoConnect(boolean autoConnect) {
        prefs().putBoolean(KEY_AUTO_CONNECT, autoConnect);
    }

    public static void addIgnoredUser(String serverAddress, String username) {
        addUserToList(NODE_KEY_IGNORE_LIST, serverAddress, username);
    }

    public static boolean removeIgnoredUser(String serverAddress, String username) {
        return removeUserFromList(NODE_KEY_IGNORE_LIST, serverAddress, username);
    }

    public static Set<String> ignoreList(String serverAddress) {
        return getUserList(NODE_KEY_IGNORE_LIST, serverAddress);
    }

    public static void setIgnoredUsers(String serverAddress, Collection<String> usernames) throws BackingStoreException {
        setUserList(NODE_KEY_IGNORE_LIST, serverAddress, usernames);
    }

    public static void clearIgnoreList(String serverAddress) throws BackingStoreException {
        clearUserList(NODE_KEY_IGNORE_LIST, serverAddress);
    }

    public static void addFriendUser(String serverAddress, String username) {
        addUserToList(NODE_KEY_FRIENDS_LIST, serverAddress, username);
    }

    public static boolean removeFriendUser(String serverAddress, String username) {
        return removeUserFromList(NODE_KEY_FRIENDS_LIST, serverAddress, username);
    }

    public static Set<String> friendsList(String serverAddress) {
        return getUserList(NODE_KEY_FRIENDS_LIST, serverAddress);
    }

    public static void setFriendsUsers(String serverAddress, Collection<String> usernames) throws BackingStoreException {
        setUserList(NODE_KEY_FRIENDS_LIST, serverAddress, usernames);
    }

    public static void clearFriendsList(String serverAddress) throws BackingStoreException {
        clearUserList(NODE_KEY_FRIENDS_LIST, serverAddress);
    }

    private static void addUserToList(String nodeKey, String serverAddress, String username) {
        userListNode(nodeKey, serverAddress).putBoolean(username, true);
    }

    private static boolean removeUserFromList(String nodeKey, String serverAddress, String username) {
        Preferences userList = userListNode(nodeKey, serverAddress);
        boolean exists = userList.getBoolean(username, false);
        if (exists) {
            userList.remove(username);
        }

        return exists;
    }

    private static Set<String> getUserList(String nodeKey, String serverAddress) {
        try {
            return Sets.newHashSet(userListNode(nodeKey, serverAddress).keys());
        } catch (BackingStoreException e) {
            e.printStackTrace();
        }
        return Sets.newHashSet();
    }

    private static void setUserList(String nodeKey, String serverAddress, Collection<String> usernames) throws BackingStoreException {
        Preferences userList = userListNode(nodeKey, serverAddress);
        Set<String> newUsers = new LinkedHashSet<>();
        if (usernames != null) {
            for (String username : usernames) {
                if (username != null && !username.isEmpty()) {
                    newUsers.add(username);
                }
            }
        }

        Set<String> existingUsers = Sets.newHashSet(userList.keys());
        for (String existing : existingUsers) {
            if (!newUsers.contains(existing)) {
                userList.remove(existing);
            }
        }
        for (String username : newUsers) {
            if (!existingUsers.contains(username)) {
                userList.putBoolean(username, true);
            }
        }
        userList.flush();
    }

    private static void clearUserList(String nodeKey, String serverAddress) throws BackingStoreException {
        userListNode(nodeKey, serverAddress).clear();
    }

    private static Preferences userListNode(String nodeKey, String serverAddress) {
        return prefs().node(nodeKey).node(serverAddress);
    }

    private static Preferences restoreSessionsListNode(String serverAddress) {
        return prefs().node(NODE_KEY_RESTORE_SESSIONS_LIST).node(serverAddress);
    }

    public static void saveRestoreSession(String serverAddress, String userName, String sessionId) {
        restoreSessionsListNode(serverAddress).put(userName, sessionId);
        restoreSessionsListNode(serverAddress).putLong("lastUpdated", new Date().getTime());
    }

    public static String findRestoreSession(String serverAddress, String userName) {
        return restoreSessionsListNode(serverAddress).get(userName, "");
    }

    public static void saveLastServer() {
        lastServerAddress = getServerAddressWithDefault(ClientDefaultSettings.serverName);
        lastServerPort = getServerPortWithDefault(ClientDefaultSettings.port);
        lastServerUser = getUserName(lastServerAddress);
        lastServerPassword = getPassword(lastServerAddress);
    }

    public static String getLastServerAddress() {
        return lastServerAddress.isEmpty() ? getServerAddress() : lastServerAddress;
    }

    public static int getLastServerPort() {
        return lastServerPort == 0 ? getServerPort() : lastServerPort;
    }

    public static String getLastServerUser() {
        return lastServerUser.isEmpty() ? getUserName(getLastServerAddress()) : lastServerUser;
    }

    public static String getLastServerPassword() {
        return lastServerPassword.isEmpty() ? getPassword(getLastServerAddress()) : lastServerPassword;
    }
}
