package mage.server;

import mage.cards.decks.DeckValidatorFactory;
import mage.interfaces.callback.ClientCallback;
import mage.interfaces.callback.ClientCallbackMethod;
import mage.server.game.GameFactory;
import mage.server.game.GameManagerImpl;
import mage.server.game.PlayerFactory;
import mage.server.managers.*;
import mage.server.tournament.TournamentFactory;
import mage.server.util.ConfigFactory;
import mage.server.util.ConfigWrapper;
import mage.server.util.PluginUtil;
import mage.server.util.config.Config;
import mage.server.util.config.GamePlugin;
import mage.server.util.config.Plugin;
import mage.server.util.config.Server;
import mage.view.ChatMessage;
import mage.view.UserView;

import java.util.*;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Lightweight ManagerFactory for server unit tests without starting background thread pools.
 * Uses real ChatManagerImpl, TableManagerImpl, GameManagerImpl, and ConfigWrapper
 * with in-memory user storage and a no-op executor.
 *
 * @author JayDi85
 */
public class TestManagerFactory implements ManagerFactory {

    private final Map<UUID, User> users = new HashMap<>();
    private final ConfigSettings configSettings;
    private final ChatManager chatManager;
    private final GameManager gameManager;
    private final TableManager tableManager;
    private final UserManager userManager;
    private final ThreadExecutor threadExecutor;

    public TestManagerFactory() {
        Config config = new Config();
        Server server = new Server();
        server.setSaveGameActivated(false);
        config.setServer(server);
        this.configSettings = new ConfigWrapper(config);
        this.threadExecutor = new NoOpThreadExecutor();
        this.chatManager = new ChatManagerImpl(this);
        this.gameManager = new GameManagerImpl(this);
        this.tableManager = new TableManagerImpl(this);
        this.userManager = new InMemoryUserManager(users);
    }

    public static synchronized void ensurePluginsLoaded() {
        if (!GameFactory.instance.getGameTypes().isEmpty()) {
            return;
        }
        ConfigSettings config = new ConfigWrapper(ConfigFactory.loadFromFile("config/config.xml"));
        for (GamePlugin plugin : config.getGameTypes()) {
            GameFactory.instance.addGameType(plugin.getName(), PluginUtil.loadGameType(plugin), PluginUtil.loadPlugin(plugin, plugin.getClassName()));
        }
        for (GamePlugin plugin : config.getTournamentTypes()) {
            TournamentFactory.instance.addTournamentType(plugin.getName(), PluginUtil.loadTournamentType(plugin), PluginUtil.loadPlugin(plugin, plugin.getClassName()));
        }
        for (Plugin plugin : config.getPlayerTypes()) {
            PlayerFactory.instance.addPlayerType(plugin.getName(), PluginUtil.loadPlugin(plugin, plugin.getClassName()));
        }
        for (Plugin plugin : config.getDeckTypes()) {
            DeckValidatorFactory.instance.addDeckType(plugin.getName(), PluginUtil.loadPlugin(plugin, plugin.getClassName()));
        }
    }

    public User addUser(String name) {
        return addRecordingUser(name);
    }

    public RecordingUser addRecordingUser(String name) {
        RecordingUser user = new RecordingUser(this, name);
        users.put(user.getId(), user);
        return user;
    }

    public static final class RecordingUser extends User {

        private final List<ClientCallback> callbacks = new CopyOnWriteArrayList<>();

        private RecordingUser(ManagerFactory managerFactory, String userName) {
            super(managerFactory, userName, "127.0.0.1", null);
        }

        @Override
        public void fireCallback(ClientCallback call) {
            call.decompressData();
            callbacks.add(call);
        }

        @Override
        public void addCallback(ClientCallback call) {
            call.decompressData();
            callbacks.add(call);
        }

        @Override
        public void flushCallbacksQueue() {
            // callbacks already recorded directly
        }

        public List<ClientCallback> getCallbacks() {
            return callbacks;
        }

        public void clearCallbacks() {
            callbacks.clear();
        }

        @SuppressWarnings("unchecked")
        public List<String> getUserMessages() {
            return callbacks.stream()
                    .filter(c -> c.getMethod() == ClientCallbackMethod.SHOW_USERMESSAGE)
                    .map(c -> {
                        List<String> data = (List<String>) c.getData();
                        return data.get(0) + ": " + data.get(1);
                    })
                    .collect(Collectors.toList());
        }

        public List<ChatMessage> getChatMessages() {
            return callbacks.stream()
                    .filter(c -> c.getMethod() == ClientCallbackMethod.CHATMESSAGE)
                    .map(c -> (ChatMessage) c.getData())
                    .collect(Collectors.toList());
        }

        public boolean hasCallback(ClientCallbackMethod method) {
            return callbacks.stream().anyMatch(c -> c.getMethod() == method);
        }
    }

    @Override
    public ChatManager chatManager() {
        return chatManager;
    }

    @Override
    public DraftManager draftManager() {
        return null;
    }

    @Override
    public GameManager gameManager() {
        return gameManager;
    }

    @Override
    public GamesRoomManager gamesRoomManager() {
        return null;
    }

    @Override
    public MailClient mailClient() {
        return null;
    }

    @Override
    public MailClient mailgunClient() {
        return null;
    }

    @Override
    public ReplayManager replayManager() {
        return null;
    }

    @Override
    public SessionManager sessionManager() {
        return null;
    }

    @Override
    public TableManager tableManager() {
        return tableManager;
    }

    @Override
    public UserManager userManager() {
        return userManager;
    }

    @Override
    public ConfigSettings configSettings() {
        return configSettings;
    }

    @Override
    public ThreadExecutor threadExecutor() {
        return threadExecutor;
    }

    @Override
    public TournamentManager tournamentManager() {
        return null;
    }

    private static final class InMemoryUserManager implements UserManager {

        private final Map<UUID, User> users;

        private InMemoryUserManager(Map<UUID, User> users) {
            this.users = users;
        }

        @Override
        public Optional<User> createUser(String userName, String host, AuthorizedUser authorizedUser) {
            return Optional.empty();
        }

        @Override
        public Optional<User> getUser(UUID userId) {
            return Optional.ofNullable(users.get(userId));
        }

        @Override
        public Optional<User> getUserByName(String userName) {
            return users.values().stream().filter(u -> u.getName().equals(userName)).findFirst();
        }

        @Override
        public Collection<User> getUsers() {
            return users.values();
        }

        @Override
        public boolean connectToSession(String sessionId, UUID userId) {
            return false;
        }

        @Override
        public void disconnect(UUID userId, DisconnectReason reason) {
        }

        @Override
        public boolean isAdmin(UUID userId) {
            return false;
        }

        @Override
        public void informUserOpponents(UUID userId, String message) {
        }

        @Override
        public boolean extendUserSession(UUID userId, String pingInfo) {
            return false;
        }

        @Override
        public void removeUser(UUID userId) {
            users.remove(userId);
        }

        @Override
        public List<UserView> getUserInfoList() {
            return Collections.emptyList();
        }

        @Override
        public void handleException(Exception ex) {
        }

        @Override
        public String getUserHistory(String userName) {
            return "";
        }

        @Override
        public void updateUserHistory() {
        }

        @Override
        public void checkHealth() {
        }
    }

    private static final class NoOpThreadExecutor implements ThreadExecutor {

        private final ExecutorService noOp = new AbstractExecutorService() {
            private volatile boolean shutdown = false;

            @Override
            public void shutdown() {
                shutdown = true;
            }

            @Override
            public List<Runnable> shutdownNow() {
                shutdown = true;
                return Collections.emptyList();
            }

            @Override
            public boolean isShutdown() {
                return shutdown;
            }

            @Override
            public boolean isTerminated() {
                return shutdown;
            }

            @Override
            public boolean awaitTermination(long timeout, TimeUnit unit) {
                return true;
            }

            @Override
            public void execute(Runnable command) {
                // discard async tasks in unit tests
            }
        };

        @Override
        public int getActiveThreads(ExecutorService executerService) {
            return 0;
        }

        @Override
        public ExecutorService getGameExecutor() {
            return noOp;
        }

        @Override
        public ExecutorService getTourneyExecutor() {
            return noOp;
        }

        @Override
        public ExecutorService getCallExecutor() {
            return noOp;
        }

        @Override
        public ScheduledExecutorService getTimeoutExecutor() {
            return null;
        }

        @Override
        public ScheduledExecutorService getTimeoutIdleExecutor() {
            return null;
        }

        @Override
        public ScheduledExecutorService getServerHealthExecutor() {
            return null;
        }
    }
}
