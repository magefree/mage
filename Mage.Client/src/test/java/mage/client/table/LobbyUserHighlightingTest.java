package mage.client.table;

import mage.cards.decks.Deck;
import mage.cards.decks.DeckValidator;
import mage.client.ClientGuiTestBase;
import mage.client.dialog.PreferencesDialog;
import mage.client.preference.MagePreferences;
import mage.client.themes.ThemeType;
import mage.client.util.FriendsList;
import mage.client.util.IgnoreList;
import mage.client.util.gui.TableUtil;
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
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

/**
 * Black-box Swing tests for lobby tables and players list highlighting and ignore filtering.
 *
 * @author JayDi85
 */
public class LobbyUserHighlightingTest extends ClientGuiTestBase {

    private static final String TEST_SERVER = "test.lobbyhighlight.xx";
    private static final String CURRENT_USER = "SelfPlayer";
    private String previousFilterSettings;

    @Before
    public void setUp() throws Exception {
        previousFilterSettings = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_TABLES_FILTER_SETTINGS, "");
        setThemeOnSwing(ThemeType.DEFAULT);
        PreferencesDialog.saveValue(PreferencesDialog.KEY_TABLES_FILTER_SETTINGS, "");
        calculateGuiSizesOnSwing();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
    }

    @After
    public void tearDown() throws Exception {
        drainSwing();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        PreferencesDialog.saveValue(PreferencesDialog.KEY_TABLES_FILTER_SETTINGS,
                previousFilterSettings == null ? "" : previousFilterSettings);
    }

    @Test
    public void test_TablesPanel_HighlightsFriendAndIgnoredTablesWithoutHidingIgnoredHosts() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "Teferi", "OverlapUser"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("BadHost", "TrollGuest", "OverlapUser"));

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
                        makeMatchTable("Dual user only", "OtherHost", Arrays.asList("OtherHost", "OverlapUser"), 4, TableState.WAITING),
                        makeMatchTable("Mixed pod", "PodHost", Arrays.asList("PodHost", "Teferi", "TrollGuest"), 4, TableState.WAITING),
                        makeMatchTable("Mixed full dueling", "Alice", Arrays.asList("Alice", "TrollGuest"), 2, TableState.DUELING),
                        makeMatchTable("Ignored solo", "BadHost", Collections.singletonList("BadHost"), 2, TableState.WAITING),
                        makeMatchTable("Ignored multi-seat", "BadHost", Arrays.asList("BadHost", "Innocent"), 4, TableState.WAITING),
                        makeMatchTable("Friend full dueling", "Teferi", Arrays.asList("Teferi", "Stranger"), 2, TableState.DUELING)
                );

                panel.updateTables(tables);
                panel.setTableFilter();

                JTable table = panel.getActiveTablesTable();
                TablesTableModel model = panel.getActiveTablesModel();

                // All tables stay visible (ignored tables are highlighted red instead of hidden)
                assertEquals(9, table.getRowCount());

                int friendRow = findViewRowByTableName(table, "Friend host");
                int ignoredGuestRow = findViewRowByTableName(table, "Ignored guest");
                int dualOnlyRow = findViewRowByTableName(table, "Dual user only");
                int ignoredSoloRow = findViewRowByTableName(table, "Ignored solo");
                int ignoredMultiRow = findViewRowByTableName(table, "Ignored multi-seat");
                int mixedRow = findViewRowByTableName(table, "Mixed pod");
                int fullMixedRow = findViewRowByTableName(table, "Mixed full dueling");
                int neutralRow = findViewRowByTableName(table, "Neutral solo");
                int fullFriendRow = findViewRowByTableName(table, "Friend full dueling");

                assertTrue(friendRow >= 0);
                assertTrue(ignoredGuestRow >= 0);
                assertTrue(dualOnlyRow >= 0);
                assertTrue(ignoredSoloRow >= 0);
                assertTrue(ignoredMultiRow >= 0);
                assertTrue(mixedRow >= 0);
                assertTrue(fullMixedRow >= 0);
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
                // Single dual-listed user still highlights red (Ignored overrides Friend for one player)
                assertEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, dualOnlyRow, TablesTableModel.COLUMN_OWNER));
                // Mixed table (both Friend and Ignored players) highlights purple across all columns including full Seats
                assertEquals(UserListUiHelper.LIGHT_MIXED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_ICON));
                assertEquals(UserListUiHelper.LIGHT_MIXED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_OWNER));
                assertEquals(UserListUiHelper.LIGHT_MIXED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_CREATED));
                assertEquals(UserListUiHelper.LIGHT_MIXED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_SKILL));
                assertEquals(UserListUiHelper.LIGHT_MIXED_BG, renderBg(table, fullMixedRow, TablesTableModel.COLUMN_SEATS));
                // Neutral row is not highlighted
                assertNotEquals(UserListUiHelper.LIGHT_FRIEND_BG, renderBg(table, neutralRow, TablesTableModel.COLUMN_OWNER));
                assertNotEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, neutralRow, TablesTableModel.COLUMN_OWNER));
                assertNotEquals(UserListUiHelper.LIGHT_MIXED_BG, renderBg(table, neutralRow, TablesTableModel.COLUMN_OWNER));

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
                assertEquals(UserListUiHelper.DARK_IGNORED_BG, renderBg(table, dualOnlyRow, TablesTableModel.COLUMN_OWNER));
                assertEquals(UserListUiHelper.DARK_MIXED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_OWNER));
                assertEquals(UserListUiHelper.DARK_MIXED_BG, renderBg(table, fullMixedRow, TablesTableModel.COLUMN_SEATS));

                // Live refresh when unignoring BadHost clears highlight immediately while keeping all tables visible
                PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
                IgnoreList.removeIgnoredUser(TEST_SERVER, "BadHost");
                panel.onUserListsChanged();
                assertEquals(9, table.getRowCount());
                assertNotEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredSoloRow, TablesTableModel.COLUMN_OWNER));
                assertNotEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, ignoredMultiRow, TablesTableModel.COLUMN_OWNER));

                // Live transition on Mixed pod: purple -> green (unignore TrollGuest) -> purple (re-ignore) -> red (unfriend Teferi)
                IgnoreList.removeIgnoredUser(TEST_SERVER, "TrollGuest");
                panel.onUserListsChanged();
                assertEquals(UserListUiHelper.LIGHT_FRIEND_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_OWNER));

                IgnoreList.addIgnoredUser(TEST_SERVER, "TrollGuest");
                panel.onUserListsChanged();
                assertEquals(UserListUiHelper.LIGHT_MIXED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_OWNER));

                FriendsList.removeFriend(TEST_SERVER, "Teferi");
                panel.onUserListsChanged();
                assertEquals(UserListUiHelper.LIGHT_IGNORED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_OWNER));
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

    @Test
    public void test_PlayersChatPanel_TabCountsAllVsFriendsAndSearchFilter() throws Exception {
        assertEquals("All (0)", PlayersChatPanel.formatAllPlayersTabTitle(0));
        assertEquals("All (12)", PlayersChatPanel.formatAllPlayersTabTitle(12));
        assertEquals("Friends (0)", PlayersChatPanel.formatFriendsPlayersTabTitle(0));
        assertEquals("Friends (3)", PlayersChatPanel.formatFriendsPlayersTabTitle(3));
        assertEquals("Friends (7)", PlayersChatPanel.formatFriendsPlayersTabTitle(7));

        FriendsList.setFriends(TEST_SERVER, Arrays.asList(
                "Alice", "DragonMaster", "Teferi", "Offline1", "Offline2", "Offline3", "Offline4"
        ));

        SwingUtilities.invokeAndWait(() -> {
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

            JTabbedPane tabs = panel.getPlayersTabbedPane();
            JTable playersTable = panel.getPlayersTable();
            JTextField searchField = panel.getPlayerSearchField();
            JButton clearButton = panel.getClearPlayerSearchButton();

            assertEquals(2, tabs.getTabCount());
            assertFalse(clearButton.isEnabled());

            // Online players with 0 friends online (even when 7 total friends are saved) -> Friends tab shows "Friends (0)"
            RoomUsersView noOnlineFriends = new RoomUsersView(Arrays.asList(
                    new UsersView("de", "BadHost", "5", 10, "0", 0, "", "50ms", 1400, 1400, 1400),
                    new UsersView("jp", "NeutralHost", "10", 0, "1", 0, "", "40ms", 1500, 1500, 1500)
            ), 1, 1, 20);
            panel.setRoomUserInfo(Collections.singletonList(Collections.singletonList(noOnlineFriends)));
            assertEquals("All (2)", tabs.getTitleAt(PlayersChatPanel.TAB_PLAYERS_ALL));
            assertEquals("Friends (0)", tabs.getTitleAt(PlayersChatPanel.TAB_PLAYERS_FRIENDS));

            // 3 of 7 friends come online -> Friends tab shows online count only: "Friends (3)"
            RoomUsersView withFriends = new RoomUsersView(Arrays.asList(
                    new UsersView("us", "Alice", "10", 0, "1", 0, "", "20ms", 1600, 1600, 1600),
                    new UsersView("de", "BadHost", "5", 10, "0", 0, "", "50ms", 1400, 1400, 1400),
                    new UsersView("fr", "DragonMaster", "20", 0, "3", 0, "", "30ms", 1700, 1700, 1700),
                    new UsersView("jp", "NeutralHost", "10", 0, "1", 0, "", "40ms", 1500, 1500, 1500),
                    new UsersView("us", "Teferi", "15", 0, "2", 0, "", "25ms", 1650, 1650, 1650)
            ), 2, 2, 20);
            panel.setRoomUserInfo(Collections.singletonList(Collections.singletonList(withFriends)));
            assertEquals("All (5)", tabs.getTitleAt(PlayersChatPanel.TAB_PLAYERS_ALL));
            assertEquals("Friends (3)", tabs.getTitleAt(PlayersChatPanel.TAB_PLAYERS_FRIENDS));
            assertEquals(5, playersTable.getRowCount());

            // Switch to Friends tab -> only the 3 online friends are visible
            tabs.setSelectedIndex(PlayersChatPanel.TAB_PLAYERS_FRIENDS);
            assertEquals(3, playersTable.getRowCount());
            assertTrue(findPlayerViewRow(playersTable, "Alice") >= 0);
            assertTrue(findPlayerViewRow(playersTable, "DragonMaster") >= 0);
            assertTrue(findPlayerViewRow(playersTable, "Teferi") >= 0);
            assertEquals(-1, findPlayerViewRow(playersTable, "BadHost"));

            // Combine Friends tab with case-insensitive search
            searchField.setText("DR");
            assertTrue(clearButton.isEnabled());
            assertEquals(1, playersTable.getRowCount());
            assertTrue(findPlayerViewRow(playersTable, "DragonMaster") >= 0);

            // Clear button resets search and restores all 3 online friends
            clearButton.doClick();
            assertEquals("", searchField.getText());
            assertFalse(clearButton.isEnabled());
            assertEquals(3, playersTable.getRowCount());

            // Live update when removing a friend refreshes both title and visible rows
            FriendsList.removeFriend(TEST_SERVER, "Teferi");
            panel.onUserListsChanged();
            assertEquals("Friends (2)", tabs.getTitleAt(PlayersChatPanel.TAB_PLAYERS_FRIENDS));
            assertEquals(2, playersTable.getRowCount());
            assertEquals(-1, findPlayerViewRow(playersTable, "Teferi"));

            // Switch back to All tab and search case-insensitively across all players
            tabs.setSelectedIndex(PlayersChatPanel.TAB_PLAYERS_ALL);
            assertEquals(5, playersTable.getRowCount());
            searchField.setText("HOST");
            assertEquals(2, playersTable.getRowCount());
            assertTrue(findPlayerViewRow(playersTable, "BadHost") >= 0);
            assertTrue(findPlayerViewRow(playersTable, "NeutralHost") >= 0);
        });
    }

    @Test
    public void test_TablesPanel_FriendsToggleFilterAndLegacyPrefsCompatibility() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList("Alice", "Teferi"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("BadHost", "TrollGuest"));

        // Verify fresh install (empty prefs) and older 23-char prefs enable all 25 positive filters and keep Friends OFF
        PreferencesDialog.saveValue(PreferencesDialog.KEY_TABLES_FILTER_SETTINGS, "");
        SwingUtilities.invokeAndWait(() -> {
            TablesPanel freshPanel = new TablesPanel() {
                @Override
                String getActiveServerAddress() {
                    return TEST_SERVER;
                }

                @Override
                String getActiveUserName() {
                    return CURRENT_USER;
                }
            };
            assertEquals(26, freshPanel.filterButtons.length);
            for (int i = 0; i < 25; i++) {
                assertTrue("Positive filter button at index " + i + " must default to ON on fresh install",
                        freshPanel.filterButtons[i].isSelected());
            }
            assertFalse("Restrictive Friends button must default to OFF on fresh install",
                    freshPanel.getFriendsFilterButton().isSelected());
        });

        // Older 23-char prefs (before Oathbreaker, Pioneer, Friends) must still default missing positive buttons ON and Friends OFF
        PreferencesDialog.saveValue(PreferencesDialog.KEY_TABLES_FILTER_SETTINGS, "xxxxxxxxxxxxxxxxxxxxxxx");
        SwingUtilities.invokeAndWait(() -> {
            TablesPanel oldPanel = new TablesPanel() {
                @Override
                String getActiveServerAddress() {
                    return TEST_SERVER;
                }

                @Override
                String getActiveUserName() {
                    return CURRENT_USER;
                }
            };
            assertTrue(oldPanel.filterButtons[23].isSelected());
            assertTrue(oldPanel.filterButtons[24].isSelected());
            assertFalse(oldPanel.getFriendsFilterButton().isSelected());
        });

        // Legacy 25-character filter string (before Friends button was added at index 25)
        PreferencesDialog.saveValue(PreferencesDialog.KEY_TABLES_FILTER_SETTINGS, "xxxxxxxxxxxxxxxxxxxxxxxxx");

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

                // Friends button must be at the very end of filterButtons and stay OFF for legacy 25-char prefs
                assertEquals(26, panel.filterButtons.length);
                assertSame(panel.getFriendsFilterButton(), panel.filterButtons[panel.filterButtons.length - 1]);
                assertFalse(panel.getFriendsFilterButton().isSelected());

                List<TableView> tables = Arrays.asList(
                        makeMatchTable("Neutral solo", "RandomHost", Collections.singletonList("RandomHost"), 2, TableState.WAITING),
                        makeMatchTable("Friend host", "Alice", Collections.singletonList("Alice"), 2, TableState.WAITING),
                        makeMatchTable("Ignored guest", "OtherHost", Arrays.asList("OtherHost", "TrollGuest"), 4, TableState.WAITING),
                        makeMatchTable("Mixed pod", "PodHost", Arrays.asList("PodHost", "Teferi", "TrollGuest"), 4, TableState.WAITING),
                        makeMatchTable("Ignored solo", "BadHost", Collections.singletonList("BadHost"), 2, TableState.WAITING)
                );
                panel.updateTables(tables);

                JTable table = panel.getActiveTablesTable();
                assertEquals(5, table.getRowCount());

                // Enable Friends filter -> only Friend host and Mixed pod (contains friend Teferi) stay visible
                panel.getFriendsFilterButton().doClick();
                assertTrue(panel.getFriendsFilterButton().isSelected());
                assertEquals(2, table.getRowCount());
                assertTrue(findViewRowByTableName(table, "Friend host") >= 0);
                int mixedRow = findViewRowByTableName(table, "Mixed pod");
                assertTrue(mixedRow >= 0);
                // Mixed pod highlights purple due to both Friend and Ignored players
                assertEquals(UserListUiHelper.LIGHT_MIXED_BG, renderBg(table, mixedRow, TablesTableModel.COLUMN_OWNER));

                // Live removal of Teferi immediately updates filtered table list
                FriendsList.removeFriend(TEST_SERVER, "Teferi");
                panel.onUserListsChanged();
                assertEquals(1, table.getRowCount());
                assertTrue(findViewRowByTableName(table, "Friend host") >= 0);

                // Persisting filter state saves 26th char 'x' and restores Friends filter ON for next launch
                TableUtil.saveActiveFiltersToPrefs(PreferencesDialog.KEY_TABLES_FILTER_SETTINGS, panel.filterButtons);
                String saved = PreferencesDialog.getCachedValue(PreferencesDialog.KEY_TABLES_FILTER_SETTINGS, "");
                assertEquals(26, saved.length());
                assertEquals('x', saved.charAt(25));

                // Simulate startup before session connects, then connect: dynamic server lookup still filters properly
                final boolean[] connected = {false};
                TablesPanel restartedPanel = new TablesPanel() {
                    @Override
                    String getActiveServerAddress() {
                        return connected[0] ? TEST_SERVER : null;
                    }

                    @Override
                    String getActiveUserName() {
                        return connected[0] ? CURRENT_USER : null;
                    }
                };
                assertTrue(restartedPanel.getFriendsFilterButton().isSelected());
                connected[0] = true;
                restartedPanel.updateTables(tables);
                assertEquals(1, restartedPanel.getActiveTablesTable().getRowCount());
                assertTrue(findViewRowByTableName(restartedPanel.getActiveTablesTable(), "Friend host") >= 0);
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

    @Test
    public void test_PlayersAndTablesContextMenuActionsUpdateUiAndExcludeAiSeats() throws Exception {
        TableView singleHostTable = makeMatchTable("Open 1v1", "BadHost",
                Collections.singletonList("BadHost"), 2, TableState.WAITING);
        TableView multiWithAi = makeCustomTypeTable("Pod With AI", "Alice",
                Arrays.asList("Alice", "NeutralUser", "Computer - mad"),
                Arrays.asList(PlayerType.HUMAN, PlayerType.HUMAN, PlayerType.COMPUTER_MAD),
                TableState.WAITING);

        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger manageOpened = new AtomicInteger();

            // 1. PlayersChatPanel context menu: Add to Friends updates Friends tab count & highlight
            PlayersChatPanel playersPanel = new PlayersChatPanel() {
                @Override
                String getActiveServerAddress() {
                    return TEST_SERVER;
                }

                @Override
                String getActiveUserName() {
                    return CURRENT_USER;
                }

                @Override
                void openUserListsDialog() {
                    manageOpened.incrementAndGet();
                }
            };
            RoomUsersView roomUsers = new RoomUsersView(Arrays.asList(
                    new UsersView("ru", CURRENT_USER, "10", 0, "1", 0, "", "20ms", 1600, 1600, 1600),
                    new UsersView("us", "Alice", "10", 0, "1", 0, "", "20ms", 1600, 1600, 1600)
            ), 1, 1, 20);
            playersPanel.setRoomUserInfo(Collections.singletonList(Collections.singletonList(roomUsers)));

            int aliceModelRow = playersPanel.getPlayersTable().convertRowIndexToModel(
                    findPlayerViewRow(playersPanel.getPlayersTable(), "Alice"));
            JPopupMenu aliceMenu = playersPanel.createPlayerContextMenuForModelRow(aliceModelRow);
            assertNotNull(aliceMenu);
            findMenuItemByText(aliceMenu, "Add to Friends").doClick();
            assertTrue(FriendsList.isFriend(TEST_SERVER, "Alice"));
            assertEquals("Friends (1)", playersPanel.getPlayersTabbedPane().getTitleAt(PlayersChatPanel.TAB_PLAYERS_FRIENDS));

            int selfModelRow = playersPanel.getPlayersTable().convertRowIndexToModel(
                    findPlayerViewRow(playersPanel.getPlayersTable(), CURRENT_USER));
            JPopupMenu selfMenu = playersPanel.createPlayerContextMenuForModelRow(selfModelRow);
            assertNotNull(selfMenu);
            assertNull(findMenuItemByText(selfMenu, "Add to Friends"));
            findMenuItemByText(selfMenu, "Manage Friends & Ignore Lists...").doClick();
            assertEquals(1, manageOpened.get());

            // 2. TablesPanel context menu: 1v1 table -> flat menu; multi-player table excludes AI seats
            TablesPanel tablesPanel = new TablesPanel() {
                @Override
                String getActiveServerAddress() {
                    return TEST_SERVER;
                }

                @Override
                String getActiveUserName() {
                    return CURRENT_USER;
                }

                @Override
                void openUserListsDialog() {
                    manageOpened.incrementAndGet();
                }
            };
            tablesPanel.updateTables(Arrays.asList(singleHostTable, multiWithAi));

            int hostTableModelRow = tablesPanel.getActiveTablesTable().convertRowIndexToModel(
                    findViewRowByTableName(tablesPanel.getActiveTablesTable(), "Open 1v1"));
            JPopupMenu hostMenu = tablesPanel.createTableContextMenuForModelRow(hostTableModelRow);
            assertNotNull(hostMenu);
            findMenuItemByText(hostMenu, "Add to Ignore").doClick();
            assertTrue(IgnoreList.userIsIgnored(TEST_SERVER, "BadHost"));

            int multiModelRow = tablesPanel.getActiveTablesTable().convertRowIndexToModel(
                    findViewRowByTableName(tablesPanel.getActiveTablesTable(), "Pod With AI"));
            JPopupMenu multiMenu = tablesPanel.createTableContextMenuForModelRow(multiModelRow);
            assertNotNull(multiMenu);
            assertNotNull(findSubMenuByText(multiMenu, "Alice (Friend)"));
            assertNotNull(findSubMenuByText(multiMenu, "NeutralUser"));
            assertNull("AI player must never appear in table context menu",
                    findSubMenuByText(multiMenu, "Computer - mad"));
        });
    }

    private static JMenuItem findMenuItemByText(JPopupMenu menu, String text) {
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenuItem && !(c instanceof JMenu) && text.equals(((JMenuItem) c).getText())) {
                return (JMenuItem) c;
            }
        }
        return null;
    }

    private static JMenu findSubMenuByText(JPopupMenu menu, String text) {
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenu && text.equals(((JMenu) c).getText())) {
                return (JMenu) c;
            }
        }
        return null;
    }

    private static TableView makeCustomTypeTable(String tableName,
                                                 String host,
                                                 List<String> seatedPlayers,
                                                 List<PlayerType> seatTypes,
                                                 TableState state) throws Exception {
        MatchOptions opts = new MatchOptions(tableName, "Commander Free For All", false);
        opts.setDeckType("Commander - Free For All");
        opts.setSkillLevel(SkillLevel.CASUAL);
        opts.setSpectatorsAllowed(true);
        MatchImpl match = new MatchImpl(opts) {
            @Override
            public void startGame() {
            }
        };
        DeckValidator validator = new DeckValidator("Commander - Free For All", "EDH") {
            @Override
            public boolean validate(Deck deck) {
                return true;
            }

            @Override
            public int getDeckMinSize() {
                return 100;
            }

            @Override
            public int getSideboardMinSize() {
                return 0;
            }
        };
        Table table = new Table(
                UUID.randomUUID(), "Commander Free For All", tableName, host, validator,
                new ArrayList<>(seatTypes), null, match, false
        );
        for (int i = 0; i < seatedPlayers.size(); i++) {
            StubPlayer player = new StubPlayer(seatedPlayers.get(i), RangeOfInfluence.ALL);
            table.joinTable(player, table.getSeats()[i]);
            match.addPlayer(player, new Deck());
        }
        table.setState(state);
        return new TableView(table);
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
                types, null, match, false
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
