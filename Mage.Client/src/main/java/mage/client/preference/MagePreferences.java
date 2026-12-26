package mage.client.preference;

import com.google.common.collect.Sets;
import mage.client.MageFrame;
import mage.client.util.ClientDefaultSettings;

import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Client preferences storage and cached user lists.
 *
 * @author JayDi85
 */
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

    private static final Map<String, Map<String, Set<String>>> USER_LIST_CACHE = new ConcurrentHashMap<>();
    private static final Object USER_LIST_CACHE_LOCK = new Object();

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

    public static boolean isIgnoredUser(String serverAddress, String username) {
        return isUserInList(NODE_KEY_IGNORE_LIST, serverAddress, username);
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

    public static boolean isFriendUser(String serverAddress, String username) {
        return isUserInList(NODE_KEY_FRIENDS_LIST, serverAddress, username);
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

    public static void clearUserListCache() {
        synchronized (USER_LIST_CACHE_LOCK) {
            USER_LIST_CACHE.clear();
        }
    }

    private static boolean isUserInList(String nodeKey, String serverAddress, String username) {
        if (username == null || username.isEmpty()) {
            return false;
        }
        Set<String> cached = getCachedUserList(nodeKey, serverAddress);
        if (cached.contains(username)) {
            return true;
        }
        for (String entry : cached) {
            if (entry.equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    private static void addUserToList(String nodeKey, String serverAddress, String username) {
        if (serverAddress == null || serverAddress.isEmpty() || username == null || username.isEmpty()) {
            return;
        }
        synchronized (USER_LIST_CACHE_LOCK) {
            Set<String> current = getCachedUserListLocked(nodeKey, serverAddress);
            userListNode(nodeKey, serverAddress).putBoolean(username, true);
            if (!current.contains(username)) {
                Set<String> updated = new LinkedHashSet<>(current);
                updated.add(username);
                putCachedUserListLocked(nodeKey, serverAddress, updated);
            }
        }
    }

    private static boolean removeUserFromList(String nodeKey, String serverAddress, String username) {
        if (serverAddress == null || serverAddress.isEmpty() || username == null || username.isEmpty()) {
            return false;
        }
        synchronized (USER_LIST_CACHE_LOCK) {
            Set<String> current = getCachedUserListLocked(nodeKey, serverAddress);
            Preferences userList = userListNode(nodeKey, serverAddress);
            boolean removed = false;
            Set<String> updated = new LinkedHashSet<>(current.size());
            for (String entry : current) {
                if (entry.equalsIgnoreCase(username)) {
                    userList.remove(entry);
                    removed = true;
                } else {
                    updated.add(entry);
                }
            }
            if (!removed && userList.getBoolean(username, false)) {
                userList.remove(username);
                removed = true;
            }
            if (removed) {
                putCachedUserListLocked(nodeKey, serverAddress, updated);
            }
            return removed;
        }
    }

    private static Set<String> getUserList(String nodeKey, String serverAddress) {
        return new LinkedHashSet<>(getCachedUserList(nodeKey, serverAddress));
    }

    private static Set<String> getCachedUserList(String nodeKey, String serverAddress) {
        if (serverAddress == null || serverAddress.isEmpty()) {
            return Collections.emptySet();
        }
        Map<String, Set<String>> serverMap = USER_LIST_CACHE.get(nodeKey);
        if (serverMap != null) {
            Set<String> cached = serverMap.get(serverAddress);
            if (cached != null) {
                return cached;
            }
        }
        synchronized (USER_LIST_CACHE_LOCK) {
            return getCachedUserListLocked(nodeKey, serverAddress);
        }
    }

    private static Set<String> getCachedUserListLocked(String nodeKey, String serverAddress) {
        Map<String, Set<String>> serverMap = USER_LIST_CACHE.get(nodeKey);
        if (serverMap != null) {
            Set<String> cached = serverMap.get(serverAddress);
            if (cached != null) {
                return cached;
            }
        }
        try {
            String[] keys = userListNode(nodeKey, serverAddress).keys();
            Set<String> loaded = new LinkedHashSet<>(keys.length);
            Collections.addAll(loaded, keys);
            return putCachedUserListLocked(nodeKey, serverAddress, loaded);
        } catch (BackingStoreException e) {
            e.printStackTrace();
            return Collections.emptySet();
        }
    }

    private static Set<String> putCachedUserListLocked(String nodeKey, String serverAddress, Set<String> users) {
        Set<String> snapshot = users.isEmpty()
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(users));
        USER_LIST_CACHE
                .computeIfAbsent(nodeKey, key -> new ConcurrentHashMap<>())
                .put(serverAddress, snapshot);
        return snapshot;
    }

    private static void invalidateCachedUserListLocked(String nodeKey, String serverAddress) {
        Map<String, Set<String>> serverMap = USER_LIST_CACHE.get(nodeKey);
        if (serverMap != null) {
            serverMap.remove(serverAddress);
        }
    }

    private static void setUserList(String nodeKey, String serverAddress, Collection<String> usernames) throws BackingStoreException {
        if (serverAddress == null || serverAddress.isEmpty()) {
            return;
        }
        Set<String> newUsers = new LinkedHashSet<>();
        if (usernames != null) {
            for (String username : usernames) {
                if (username != null && !username.isEmpty()) {
                    newUsers.add(username);
                }
            }
        }

        synchronized (USER_LIST_CACHE_LOCK) {
            try {
                Preferences userList = userListNode(nodeKey, serverAddress);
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
                putCachedUserListLocked(nodeKey, serverAddress, newUsers);
            } catch (BackingStoreException e) {
                invalidateCachedUserListLocked(nodeKey, serverAddress);
                throw e;
            }
        }
    }

    private static void clearUserList(String nodeKey, String serverAddress) throws BackingStoreException {
        if (serverAddress == null || serverAddress.isEmpty()) {
            return;
        }
        synchronized (USER_LIST_CACHE_LOCK) {
            try {
                userListNode(nodeKey, serverAddress).clear();
                putCachedUserListLocked(nodeKey, serverAddress, Collections.emptySet());
            } catch (BackingStoreException e) {
                invalidateCachedUserListLocked(nodeKey, serverAddress);
                throw e;
            }
        }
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
