package mage.client.table;

import mage.cards.decks.Deck;
import mage.cards.decks.DeckValidator;
import mage.client.dialog.PreferencesDialog;
import mage.client.preference.MagePreferences;
import mage.client.themes.ThemeType;
import mage.client.util.FriendsList;
import mage.client.util.GUISizeHelper;
import mage.client.util.IgnoreList;
import mage.client.util.gui.UserListUiHelper;
import mage.constants.RangeOfInfluence;
import mage.constants.SkillLevel;
import mage.constants.TableState;
import mage.game.Table;
import mage.game.match.MatchImpl;
import mage.game.match.MatchOptions;
import mage.players.PlayerType;
import mage.players.StubPlayer;
import mage.view.RoomUsersView;
import mage.view.TableView;
import mage.view.UsersView;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

/**
 * Black-box Swing tests for lobby tables and players list highlighting and ignore filtering.
 *
 * @author JayDi85
 */
public class LobbyUserHighlightingTest {

    private static final String TEST_SERVER = "test.lobbyhighlight.xx";
    private static final String CURRENT_USER = "SelfPlayer";
    private ThemeType previousTheme;

    @Before
    public void setUp() throws Exception {
        previousTheme = PreferencesDialog.getCurrentTheme();
        PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
        GUISizeHelper.calculateGUISizes();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
    }

    @After
    public void tearDown() throws Exception {
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        if (previousTheme != null) {
            PreferencesDialog.setCurrentTheme(previousTheme);
        }
    }

    @Test
    public void test_TablesPanel_HighlightsFriendAndIgnoredTablesWithoutHidingIgnoredHosts() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "Teferi"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("BadHost", "TrollGuest"));

        SwingUtilities.invokeAndWait(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");

                TablesPanel panel = new TablesPanel() {
                    @Override
                    String getActiveServerAddress() {
                        return TEST_SERVER;
                    }

                    @Override
                    String getActiveUserName() {
                        return CURRENT_USER;
                    }
                };
                // Simulate LAF / theme update to verify Nimbus does not wipe Icon.class highlight renderer
                SwingUtilities.updateComponentTreeUI(panel);

                List<TableView> tables = Arrays.asList(
                        makeMatchTable("Neutral solo", "RandomHost", Collections.singletonList("RandomHost"), 2, TableState.WAITING),
                        makeMatchTable("Friend host", "Alice", Collections.singletonList("Alice"), 2, TableState.WAITING),
                        makeMatchTable("Ignored guest", "OtherHost", Arrays.asList("OtherHost", "TrollGuest"), 4, TableState.WAITING),
                        makeMatchTable("Mixed pod", "PodHost", Arrays.asList("PodHost", "Teferi", "TrollGuest"), 4, TableState.WAITING),
                        makeMatchTable("Ignored solo", "BadHost", Collections.singletonList("BadHost"), 2, TableState.WAITING),
                        makeMatchTable("Ignored multi-seat", "BadHost", Arrays.asList("BadHost", "Innocent"), 4, TableState.WAITING),
                        makeMatchTable("Friend full dueling", "Teferi", Arrays.asList("Teferi", "Stranger"), 2, TableState.DUELING)
                );

                panel.updateTables(tables);
                panel.setTableFilter();

                JTable table = panel.getActiveTablesTable();
                TablesTableModel model = panel.getActiveTablesModel();

                // All tables stay visible (ignored tables are highlighted red instead of hidden)
                assertEquals(7, table.getRowCount());

                int friendRow = findViewRowByTableName(table, "Friend host");
                int ignoredGuestRow = findViewRowByTableName(table, "Ignored guest");
                int ignoredSoloRow = findViewRowByTableName(table, "Ignored solo");
                int ignoredMultiRow = findViewRowByTableName(table, "Ignored multi-seat");
                int mixedRow = findViewRowByTableName(table, "Mixed pod");
                int neutralRow = findViewRowByTableName(table, "Neutral solo");
                int fullFriendRow = findViewRowByTableName(table, "Friend full dueling");

                assertTrue(friendRow >= 0);
                assertTrue(ignoredGuestRow >= 0);
                assertTrue(ignoredSoloRow >= 0);
                assertTrue(ignoredMultiRow >= 0);
                assertTrue(mixedRow >= 0);
                assertTrue(neutralRow >= 0);
                assertTrue(fullFriendRow >= 0);

                // Default (light) theme highlighting across Icon, Owner/Players, Created, and full Seats
                assertEquals(UserListUiHelper.LIGHT_FRIEND_BG, renderBg(table, friendRow, TablesTableModel.COLUMN_ICON));
                assertEquals(UserListUiHelper.LIGHT_FRIEND_BG, renderBg(table, friendRow, TablesTableModel.COLUMN_OWNER));
                assertEquals(UserListUiHelper.LIGHT_FRIEND_BG, renderBg(table, friendRow, TablesTableModel.COLUMN_CREATED));
                assertEquals(UserListUiHelper.LIGHT_FRIEND_BG, renderBg(table, fullFriendRow, TablesTableModel.COLUMN_SEATS));

                assertEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredSoloRow, TablesTableModel.COLUMN_ICON));
                assertEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredSoloRow, TablesTableModel.COLUMN_OWNER));
                assertEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredMultiRow, TablesTableModel.COLUMN_OWNER));
                assertEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredGuestRow, TablesTableModel.COLUMN_ICON));
                assertEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredGuestRow, TablesTableModel.COLUMN_OWNER));
                // Mixed table: Ignored takes precedence over Friend
                assertEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_OWNER));
                // Neutral row is not highlighted
                assertNotEquals(UserListUiHelper.LIGHT_FRIEND_BG, renderBg(table, neutralRow, TablesTableModel.COLUMN_OWNER));
                assertNotEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, neutralRow, TablesTableModel.COLUMN_OWNER));

                // Tooltip on mixed table lists both Friends and Ignored
                int mixedModelRow = table.convertRowIndexToModel(mixedRow);
                String mixedTooltip = model.getTooltipAt(mixedModelRow, TablesTableModel.COLUMN_OWNER);
                assertTrue(mixedTooltip.contains("<b>Friends:</b> Teferi"));
                assertTrue(mixedTooltip.contains("<b>Ignored:</b> TrollGuest"));

                // Carbon Fiber dark theme switches to dark-surface highlight colors
                PreferencesDialog.setCurrentTheme(ThemeType.CARBON_FIBER);
                assertEquals(UserListUiHelper.DARK_FRIEND_BG, renderBg(table, friendRow, TablesTableModel.COLUMN_OWNER));
                assertEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(table, ignoredSoloRow, TablesTableModel.COLUMN_OWNER));
                assertEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(table, ignoredGuestRow, TablesTableModel.COLUMN_OWNER));

                // Live refresh when unignoring BadHost clears highlight immediately while keeping all tables visible
                PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
                IgnoreList.unignore(TEST_SERVER, "BadHost");
                panel.onUserListsChanged();
                assertEquals(7, table.getRowCount());
                assertNotEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredSoloRow, TablesTableModel.COLUMN_OWNER));
                assertNotEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredMultiRow, TablesTableModel.COLUMN_OWNER));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    public void test_PlayersChatPanel_RowHighlightingFlagSurvivalAndTooltips() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "BothUser"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("Troll", "BothUser"));

        SwingUtilities.invokeAndWait(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");

                PlayersChatPanel panel = new PlayersChatPanel() {
                    @Override
                    String getActiveServerAddress() {
                        return TEST_SERVER;
                    }

                    @Override
                    String getActiveUserName() {
                        return CURRENT_USER;
                    }
                };
                // Simulate LAF / theme update to ensure Flag column renderer and highlight survive Nimbus updateUI()
                SwingUtilities.updateComponentTreeUI(panel);

                RoomUsersView roomUsers = new RoomUsersView(Arrays.asList(
                        new UsersView("us", "Alice", "10", 0, "1", 0, "", "20ms", 1600, 1600, 1600),
                        new UsersView("de", "Troll", "5", 20, "0", 0, "", "50ms", 1400, 1400, 1400),
                        new UsersView("gb", "BothUser", "8", 5, "0", 0, "", "30ms", 1500, 1500, 1500),
                        new UsersView("ru", CURRENT_USER, "50", 0, "5", 0, "", "15ms", 1800, 1800, 1800),
                        new UsersView("fr", "Neutral", "12", 0, "2", 0, "", "40ms", 1550, 1550, 1550)
                ), 2, 2, 20);

                panel.setRoomUserInfo(Collections.singletonList(Collections.singletonList(roomUsers)));

                JTable playersTable = panel.getPlayersTable();
                assertEquals(5, playersTable.getRowCount());

                int aliceRow = findPlayerViewRow(playersTable, "Alice");
                int trollRow = findPlayerViewRow(playersTable, "Troll");
                int bothRow = findPlayerViewRow(playersTable, "BothUser");
                int selfRow = findPlayerViewRow(playersTable, CURRENT_USER);
                int neutralRow = findPlayerViewRow(playersTable, "Neutral");

                // All columns including Flag (0), Players (1), and Integer rating (2) are highlighted with dark-surface colors
                Component aliceFlagComp = renderComp(playersTable, aliceRow, 0);
                assertEquals(UserListUiHelper.DARK_FRIEND_BG, aliceFlagComp.getBackground());
                assertTrue(aliceFlagComp instanceof JLabel);
                assertNotNull("Country flag icon must survive Nimbus updateUI()", ((JLabel) aliceFlagComp).getIcon());
                assertEquals(UserListUiHelper.DARK_FRIEND_BG, renderBg(playersTable, aliceRow, 1));
                assertEquals(UserListUiHelper.DARK_FRIEND_BG, renderBg(playersTable, aliceRow, 2));

                assertEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(playersTable, trollRow, 0));
                assertEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(playersTable, trollRow, 1));
                assertEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(playersTable, trollRow, 2));

                // Both lists -> Ignored wins
                assertEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(playersTable, bothRow, 1));

                // Self and neutral are not highlighted
                assertNotEquals(UserListUiHelper.DARK_FRIEND_BG, renderBg(playersTable, selfRow, 1));
                assertNotEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(playersTable, selfRow, 1));
                assertNotEquals(UserListUiHelper.DARK_FRIEND_BG, renderBg(playersTable, neutralRow, 1));
                assertNotEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(playersTable, neutralRow, 1));

                // Tooltips reflect Friend / Ignored status
                PlayersChatPanel.UserTableModel model = (PlayersChatPanel.UserTableModel) playersTable.getModel();
                assertEquals("Alice (Friend)", model.getTooltipAt(playersTable.convertRowIndexToModel(aliceRow), 1));
                assertEquals("Troll (Ignored)", model.getTooltipAt(playersTable.convertRowIndexToModel(trollRow), 1));
                assertEquals("BothUser (Ignored)", model.getTooltipAt(playersTable.convertRowIndexToModel(bothRow), 1));
                assertEquals(CURRENT_USER, model.getTooltipAt(playersTable.convertRowIndexToModel(selfRow), 1));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static Component renderComp(JTable table, int viewRow, int modelCol) {
        int viewCol = table.convertColumnIndexToView(modelCol);
        return table.prepareRenderer(table.getCellRenderer(viewRow, viewCol), viewRow, viewCol);
    }

    private static Color renderBg(JTable table, int viewRow, int modelCol) {
        return renderComp(table, viewRow, modelCol).getBackground();
    }

    private static int findViewRowByTableName(JTable table, String name) {
        int nameCol = table.convertColumnIndexToView(TablesTableModel.COLUMN_NAME);
        for (int r = 0; r < table.getRowCount(); r++) {
            if (name.equals(table.getValueAt(r, nameCol))) {
                return r;
            }
        }
        return -1;
    }

    private static int findPlayerViewRow(JTable table, String username) {
        int nameCol = table.convertColumnIndexToView(1);
        for (int r = 0; r < table.getRowCount(); r++) {
            if (username.equals(table.getValueAt(r, nameCol))) {
                return r;
            }
        }
        return -1;
    }

    private static TableView makeMatchTable(String tableName,
                                            String host,
                                            List<String> seatedPlayers,
                                            int numSeats,
                                            TableState state) throws Exception {
        String deckType = numSeats > 2 ? "Commander - Free For All" : "Constructed - Modern";
        String gameType = numSeats > 2 ? "Commander Free For All" : "Two Player Duel";
        MatchOptions opts = new MatchOptions(tableName, gameType, false);
        opts.setDeckType(deckType);
        opts.setSkillLevel(SkillLevel.CASUAL);
        opts.setSpectatorsAllowed(true);
        MatchImpl match = new MatchImpl(opts) {
            @Override
            public void startGame() {
            }
        };
        List<PlayerType> types = new ArrayList<>();
        for (int i = 0; i < numSeats; i++) {
            types.add(PlayerType.HUMAN);
        }
        DeckValidator validator = new DeckValidator(deckType, deckType) {
            @Override
            public boolean validate(Deck deck) {
                return true;
            }

            @Override
            public int getDeckMinSize() {
                return 60;
            }

            @Override
            public int getSideboardMinSize() {
                return 0;
            }
        };
        Table table = new Table(
                UUID.randomUUID(), gameType, tableName, host, validator,
                types, null, match, Collections.emptySet(), false
        );
        for (int i = 0; i < seatedPlayers.size(); i++) {
            StubPlayer player = new StubPlayer(seatedPlayers.get(i), RangeOfInfluence.ALL);
            table.joinTable(player, table.getSeats()[i]);
            match.addPlayer(player, new Deck());
        }
        table.setState(state);
        return new TableView(table);
    }
}
