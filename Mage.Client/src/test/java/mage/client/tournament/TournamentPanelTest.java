package mage.client.tournament;

import mage.client.ClientGuiTestBase;
import mage.client.dialog.PreferencesDialog;
import mage.client.preference.MagePreferences;
import mage.client.table.TournamentMatchesTableModel;
import mage.client.themes.ThemeType;
import mage.client.util.FriendsList;
import mage.client.util.GUISizeHelper;
import mage.client.util.IgnoreList;
import mage.client.util.gui.UserListUiHelper;
import mage.client.util.gui.countryBox.CountryUtil;
import mage.components.table.MageTable;
import mage.components.table.TableModelWithTooltip;
import mage.constants.RangeOfInfluence;
import mage.constants.TournamentPlayerState;
import mage.game.GameInfo;
import mage.game.match.MatchImpl;
import mage.game.match.MatchOptions;
import mage.game.result.ResultProtos.TourneyQuitStatus;
import mage.game.tournament.LimitedOptions;
import mage.game.tournament.Round;
import mage.game.tournament.TournamentImpl;
import mage.game.tournament.TournamentOptions;
import mage.game.tournament.TournamentPairing;
import mage.game.tournament.TournamentPlayer;
import mage.game.tournament.TournamentType;
import mage.players.PlayerType;
import mage.players.StubPlayer;
import mage.players.net.UserData;
import mage.view.TournamentView;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.TableColumn;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static mage.client.dialog.PreferencesDialog.KEY_GUI_CHAT_FONT_SIZE;
import static mage.client.dialog.PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE;
import static mage.client.dialog.PreferencesDialog.KEY_MAGE_PANEL_LAST_SIZE;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_DIVIDER_LOCATION_1;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_DIVIDER_LOCATION_2;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_MATCH_COLUMNS_LAYOUT;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_PLAYER_COLUMNS_LAYOUT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * @author JayDi85
 */
public class TournamentPanelTest extends ClientGuiTestBase {

    private static final String TEST_SERVER = "test.tournament.panel.xx";
    private static final String SELF_USER = "Player1";

    @Before
    public void setUp() throws Exception {
        clearTournamentPrefs();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        onSwing(() -> applyFontScale(14, 14));
    }

    @After
    public void tearDown() throws Exception {
        drainSwing();
        clearTournamentPrefs();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        onSwing(CountryUtil::changeGUISize);
    }

    @Test
    public void test_TablesAreMageTablesWithNoBlankActionButtons() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TournamentPanel panel = new TournamentPanel();
            JTable players = panel.getPlayersTable();
            JTable matches = panel.getMatchesTable();

            assertTrue(players instanceof MageTable);
            assertTrue(matches instanceof MageTable);
            assertTrue(players.getFillsViewportHeight());
            assertTrue(matches.getFillsViewportHeight());
            assertEquals(JTable.AUTO_RESIZE_LAST_COLUMN, players.getAutoResizeMode());
            assertEquals(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS, matches.getAutoResizeMode());
            assertEquals("Round", matches.getModel().getColumnName(TournamentMatchesTableModel.ROUND_COLUMN));
            assertEquals(Integer.class, players.getModel().getColumnClass(TournamentPanel.PLAYERS_COL_POINTS));

            TournamentView watchable = makeTournament(4, "Dueling", false, true, 0);
            panel.update(watchable);

            int actionCol = matches.convertColumnIndexToView(TournamentMatchesTableModel.ACTION_COLUMN);
            // Row 0 is Finished -> blank, non-editable, must NOT render as a JButton
            assertEquals("", matches.getModel().getValueAt(0, TournamentMatchesTableModel.ACTION_COLUMN));
            assertFalse(matches.getModel().isCellEditable(0, TournamentMatchesTableModel.ACTION_COLUMN));
            Component finishedCell = matches.prepareRenderer(matches.getCellRenderer(0, actionCol), 0, actionCol);
            assertFalse("Finished match must not render a blank button", finishedCell instanceof JButton);

            // Row 1 is Dueling with watchingAllowed=true -> Watch button, editable
            assertEquals("Watch", matches.getModel().getValueAt(1, TournamentMatchesTableModel.ACTION_COLUMN));
            assertTrue(matches.getModel().isCellEditable(1, TournamentMatchesTableModel.ACTION_COLUMN));
            Component duelingCell = matches.prepareRenderer(matches.getCellRenderer(1, actionCol), 1, actionCol);
            assertTrue("Active watchable match must render a JButton", duelingCell instanceof JButton);
            assertEquals("Watch", ((JButton) duelingCell).getText());

            // Negative case: Dueling with watchingAllowed=false -> no button and non-editable
            TournamentView noWatch = makeTournament(4, "Dueling", false, false, 0);
            panel.update(noWatch);
            assertEquals("", matches.getModel().getValueAt(1, TournamentMatchesTableModel.ACTION_COLUMN));
            assertFalse(matches.getModel().isCellEditable(1, TournamentMatchesTableModel.ACTION_COLUMN));
            Component unwatchableCell = matches.prepareRenderer(matches.getCellRenderer(1, actionCol), 1, actionCol);
            assertFalse("Unwatchable match must not render a button", unwatchableCell instanceof JButton);

            panel.hideTournament();
        });
    }

    @Test
    public void test_NarrowSavedColumnWidthsRespectScaledMinimums() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            String narrowPlayersLayout = "flag=20,player_name=80,state=80,points=30,results=400,history=60";
            String narrowMatchesLayout = "round=30,players=80,state=80,result=400,action=40";
            PreferencesDialog.saveValue(KEY_TOURNAMENT_PLAYER_COLUMNS_LAYOUT, narrowPlayersLayout);
            PreferencesDialog.saveValue(KEY_TOURNAMENT_MATCH_COLUMNS_LAYOUT, narrowMatchesLayout);
            TournamentPanel panel100 = new TournamentPanel();

            assertTrue(columnByModelIndex(panel100.getPlayersTable(), TournamentPanel.PLAYERS_COL_LOC).getPreferredWidth() >= 38);
            assertTrue(columnByModelIndex(panel100.getPlayersTable(), TournamentPanel.PLAYERS_COL_POINTS).getPreferredWidth() >= 52);
            assertTrue(columnByModelIndex(panel100.getMatchesTable(), TournamentMatchesTableModel.ROUND_COLUMN).getPreferredWidth() >= 58);
            assertTrue(columnByModelIndex(panel100.getMatchesTable(), TournamentMatchesTableModel.ACTION_COLUMN).getPreferredWidth() >= 74);
            panel100.hideTournament();

            PreferencesDialog.saveValue(KEY_TOURNAMENT_PLAYER_COLUMNS_LAYOUT, narrowPlayersLayout);
            PreferencesDialog.saveValue(KEY_TOURNAMENT_MATCH_COLUMNS_LAYOUT, narrowMatchesLayout);
            applyFontScale(21, 21);
            TournamentPanel panel150 = new TournamentPanel();
            assertTrue(columnByModelIndex(panel150.getPlayersTable(), TournamentPanel.PLAYERS_COL_LOC).getPreferredWidth() >= 57);
            assertTrue(columnByModelIndex(panel150.getMatchesTable(), TournamentMatchesTableModel.ROUND_COLUMN).getPreferredWidth() >= 87);
            assertTrue(columnByModelIndex(panel150.getMatchesTable(), TournamentMatchesTableModel.ACTION_COLUMN).getPreferredWidth() >= 111);
            panel150.hideTournament();
        });
    }

    @Test
    public void test_LiveGuiScalingUpdatesHeaderFieldsButtonsTablesAndChat() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TournamentPanel panel = new TournamentPanel();
            assertEquals(14, panel.getNameField().getFont().getSize());
            assertEquals(14, panel.getTypeField().getFont().getSize());
            assertEquals(14, panel.getStateField().getFont().getSize());
            assertEquals(14, panel.getStartTimeField().getFont().getSize());
            assertEquals(14, panel.getEndTimeField().getFont().getSize());
            assertEquals(14, panel.getQuitTournamentButton().getFont().getSize());
            assertEquals(14, panel.getCloseWindowButton().getFont().getSize());
            assertEquals(14, panel.getPlayersTable().getFont().getSize());
            assertEquals(14, panel.getMatchesTable().getFont().getSize());
            assertEquals(14, panel.getChatPanel().getTxtMessageInputComponent().getFont().getSize());
            int initialMatchRowHeight = panel.getMatchesTable().getRowHeight();

            applyFontScale(21, 21);
            panel.changeGUISize();

            assertEquals(21, panel.getNameField().getFont().getSize());
            assertEquals(21, panel.getTypeField().getFont().getSize());
            assertEquals(21, panel.getStateField().getFont().getSize());
            assertEquals(21, panel.getStartTimeField().getFont().getSize());
            assertEquals(21, panel.getEndTimeField().getFont().getSize());
            assertEquals(21, panel.getQuitTournamentButton().getFont().getSize());
            assertEquals(21, panel.getCloseWindowButton().getFont().getSize());
            assertEquals(21, panel.getPlayersTable().getFont().getSize());
            assertEquals(21, panel.getPlayersTable().getTableHeader().getFont().getSize());
            assertEquals(21, panel.getMatchesTable().getFont().getSize());
            assertEquals(21, panel.getMatchesTable().getTableHeader().getFont().getSize());
            assertEquals(21, panel.getChatPanel().getTxtMessageInputComponent().getFont().getSize());
            assertTrue(panel.getMatchesTable().getRowHeight() > initialMatchRowHeight);

            panel.hideTournament();
        });
    }

    @Test
    public void test_CountryFlagRendererSurvivesNimbusUpdateUIAndTooltips() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                PreferencesDialog.setCurrentTheme(ThemeType.CARBON_FIBER);
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            TournamentPanel panel = new TournamentPanel();
            panel.update(makeTournament(4, "Dueling", false, true, 0));

            SwingUtilities.updateComponentTreeUI(panel);
            panel.changeGUISize();

            JTable players = panel.getPlayersTable();
            int locCol = players.convertColumnIndexToView(TournamentPanel.PLAYERS_COL_LOC);
            Component comp = players.prepareRenderer(players.getCellRenderer(0, locCol), 0, locCol);
            assertTrue(comp instanceof JLabel);
            assertNotNull("Player country flag must survive Nimbus updateComponentTreeUI", ((JLabel) comp).getIcon());
            assertEquals("United States of America", ((JLabel) comp).getToolTipText());

            TableModelWithTooltip playersTip = (TableModelWithTooltip) players.getModel();
            assertEquals("United States of America", playersTip.getTooltipAt(0, TournamentPanel.PLAYERS_COL_LOC));
            assertEquals("Player1", playersTip.getTooltipAt(0, TournamentPanel.PLAYERS_COL_NAME));
            assertTrue(playersTip.getTooltipAt(0, TournamentPanel.PLAYERS_COL_POINTS).startsWith("Points: "));
            assertTrue(playersTip.getTooltipAt(0, TournamentPanel.PLAYERS_COL_HISTORY).contains("Matches: 42"));

            TableModelWithTooltip matchesTip = (TableModelWithTooltip) panel.getMatchesTable().getModel();
            assertEquals("Round 1", matchesTip.getTooltipAt(0, TournamentMatchesTableModel.ROUND_COLUMN));
            assertNull(matchesTip.getTooltipAt(0, TournamentMatchesTableModel.ACTION_COLUMN));
            assertEquals("Watch this tournament game", matchesTip.getTooltipAt(1, TournamentMatchesTableModel.ACTION_COLUMN));

            panel.hideTournament();
        });
    }

    @Test
    public void test_DefaultSplitRatiosAndAutoPlayersDivider() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            int div4 = measurePlayersDivider(makeTournament(4, "Dueling", false, true, 0));
            int div8 = measurePlayersDivider(makeTournament(8, "Dueling", false, true, 0));
            int div12 = measurePlayersDivider(makeTournament(12, "Dueling", false, true, 0));
            int div16 = measurePlayersDivider(makeTournament(16, "Dueling", false, true, 0));

            assertTrue("8-player divider should exceed 4-player divider: " + div4 + " vs " + div8, div8 > div4);
            assertTrue("12-player divider should exceed 8-player divider: " + div8 + " vs " + div12, div12 > div8);
            assertEquals("Auto divider should cap at 10 visible player rows", div12, div16);

            TournamentPanel panel = new TournamentPanel();
            panel.setBounds(0, 0, 1280, 760);
            panel.update(makeTournament(8, "Dueling", false, true, 0));
            layoutTree(panel);
            layoutTree(panel);

            int mainDiv = panel.getMainSplitPane().getDividerLocation();
            int mainW = panel.getMainSplitPane().getWidth();
            assertTrue("Horizontal divider should default near 72% (was " + mainDiv + "/" + mainW + ")",
                    mainDiv >= (int) (mainW * 0.68) && mainDiv <= (int) (mainW * 0.76));
            panel.hideTournament();
        });
    }

    @Test
    public void test_StateTimerClampingQuitVisibilityAndHideIdempotence() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Negative remaining construction time must clamp to 0:00:00 (not negative duration)
            TournamentView expiredConstructing = makeTournament(4, "Constructing", false, true, 900);
            String expiredText = TournamentPanel.buildTournamentStateText(expiredConstructing);
            assertEquals("Constructing (0:00:00)", expiredText);

            // Active participant sees Quit Tournament
            TournamentPanel activePanel = createPanelForUser("Player1");
            activePanel.update(makeTournament(4, "Dueling", false, true, 60));
            assertTrue(activePanel.getQuitTournamentButton().isVisible());
            assertEquals("Test Draft", activePanel.getNameField().getText());
            assertEquals("Test Draft", activePanel.getNameField().getToolTipText());
            assertEquals("running...", activePanel.getEndTimeField().getText());

            // Finished tournament hides Quit Tournament and populates End time
            activePanel.update(makeTournament(4, "Finished", true, true, 60));
            assertFalse(activePanel.getQuitTournamentButton().isVisible());
            assertFalse("running...".equals(activePanel.getEndTimeField().getText()));

            // Spectator (not in player list) does NOT see Quit Tournament on running tournament
            TournamentPanel spectatorPanel = createPanelForUser("SpectatorUser");
            spectatorPanel.update(makeTournament(4, "Dueling", false, true, 60));
            assertFalse(spectatorPanel.getQuitTournamentButton().isVisible());

            // Player who already quit does NOT see Quit Tournament
            TournamentPanel droppedPanel = createPanelForUser("Player4");
            droppedPanel.update(makeTournament(4, "Dueling", false, true, 60));
            assertFalse(droppedPanel.getQuitTournamentButton().isVisible());

            // Repeated hideTournament and subsequent update remain safe no-ops
            activePanel.hideTournament();
            activePanel.hideTournament();
            activePanel.update(makeTournament(4, "Dueling", false, true, 60));
            spectatorPanel.hideTournament();
            droppedPanel.hideTournament();
        });
    }

    @Test
    public void test_PlayersAndMatchesHighlightingPrecedenceAndNimbusUpdateUI() throws Exception {
        // Self (Player1) is in Friends to verify self-exclusion; Player5 is in both to verify Ignored > Friend
        FriendsList.setFriends(TEST_SERVER, Arrays.asList(SELF_USER, "Player2", "Player5"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("Player4", "Player5"));

        SwingUtilities.invokeAndWait(() -> {
            try {
                PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            TournamentPanel panel = createPanelForSession(TEST_SERVER, SELF_USER);
            panel.update(makeHighlightTournament());

            // 1. Default light theme verification across all columns
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 0, null, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG);
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 1, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG);
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 2, null, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG);
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 3, UserListUiHelper.LIGHT_IGNORED_BG, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG);
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 4, UserListUiHelper.LIGHT_IGNORED_BG, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG);
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 5, null, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG);

            assertMatchRowBackgrounds(panel.getMatchesTable(), 0, null, false, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG, UserListUiHelper.LIGHT_MIXED_BG);
            assertMatchRowBackgrounds(panel.getMatchesTable(), 1, UserListUiHelper.LIGHT_FRIEND_BG, false, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG, UserListUiHelper.LIGHT_MIXED_BG);
            assertMatchRowBackgrounds(panel.getMatchesTable(), 2, UserListUiHelper.LIGHT_IGNORED_BG, false, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG, UserListUiHelper.LIGHT_MIXED_BG);
            assertMatchRowBackgrounds(panel.getMatchesTable(), 3, UserListUiHelper.LIGHT_FRIEND_BG, true, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG, UserListUiHelper.LIGHT_MIXED_BG);
            assertMatchRowBackgrounds(panel.getMatchesTable(), 4, UserListUiHelper.LIGHT_MIXED_BG, true, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG, UserListUiHelper.LIGHT_MIXED_BG);
            assertMatchRowBackgrounds(panel.getMatchesTable(), 5, UserListUiHelper.LIGHT_IGNORED_BG, false, UserListUiHelper.LIGHT_FRIEND_BG, UserListUiHelper.LIGHT_IGNORED_BG, UserListUiHelper.LIGHT_MIXED_BG);

            // 2. Switch to Carbon Fiber dark theme + updateComponentTreeUI -> dark highlights and flags survive
            try {
                PreferencesDialog.setCurrentTheme(ThemeType.CARBON_FIBER);
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            SwingUtilities.updateComponentTreeUI(panel);
            panel.changeGUISize();

            assertPlayerRowBackgrounds(panel.getPlayersTable(), 0, null, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_IGNORED_BG);
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 1, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_IGNORED_BG);
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 3, UserListUiHelper.DARK_IGNORED_BG, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_IGNORED_BG);
            assertPlayerRowBackgrounds(panel.getPlayersTable(), 4, UserListUiHelper.DARK_IGNORED_BG, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_IGNORED_BG);

            assertMatchRowBackgrounds(panel.getMatchesTable(), 1, UserListUiHelper.DARK_FRIEND_BG, false, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_IGNORED_BG, UserListUiHelper.DARK_MIXED_BG);
            assertMatchRowBackgrounds(panel.getMatchesTable(), 3, UserListUiHelper.DARK_FRIEND_BG, true, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_IGNORED_BG, UserListUiHelper.DARK_MIXED_BG);
            assertMatchRowBackgrounds(panel.getMatchesTable(), 4, UserListUiHelper.DARK_MIXED_BG, true, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_IGNORED_BG, UserListUiHelper.DARK_MIXED_BG);
            assertMatchRowBackgrounds(panel.getMatchesTable(), 5, UserListUiHelper.DARK_IGNORED_BG, false, UserListUiHelper.DARK_FRIEND_BG, UserListUiHelper.DARK_IGNORED_BG, UserListUiHelper.DARK_MIXED_BG);

            int locCol = panel.getPlayersTable().convertColumnIndexToView(TournamentPanel.PLAYERS_COL_LOC);
            Component friendFlag = panel.getPlayersTable().prepareRenderer(
                    panel.getPlayersTable().getCellRenderer(1, locCol), 1, locCol);
            assertTrue(friendFlag instanceof JLabel);
            assertNotNull("Highlighted friend flag must survive Nimbus updateComponentTreeUI", ((JLabel) friendFlag).getIcon());

            panel.hideTournament();
        });
    }

    @Test
    public void test_PlayersAndMatchesTooltipsReflectFriendAndIgnoredStatus() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList(SELF_USER, "Player2", "Player5"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("Player4", "Player5"));

        SwingUtilities.invokeAndWait(() -> {
            TournamentPanel panel = createPanelForSession(TEST_SERVER, SELF_USER);
            panel.update(makeHighlightTournament());

            TableModelWithTooltip playersTip = (TableModelWithTooltip) panel.getPlayersTable().getModel();
            // Self (Player1) excluded even though present in Friends
            assertEquals("United States of America", playersTip.getTooltipAt(0, TournamentPanel.PLAYERS_COL_LOC));
            assertEquals("Player1", playersTip.getTooltipAt(0, TournamentPanel.PLAYERS_COL_NAME));
            // Friend (Player2)
            assertEquals("Germany (Friend)", playersTip.getTooltipAt(1, TournamentPanel.PLAYERS_COL_LOC));
            assertEquals("Player2 (Friend)", playersTip.getTooltipAt(1, TournamentPanel.PLAYERS_COL_NAME));
            // Neutral (Player3)
            assertEquals("Russian Federation", playersTip.getTooltipAt(2, TournamentPanel.PLAYERS_COL_LOC));
            assertEquals("Player3", playersTip.getTooltipAt(2, TournamentPanel.PLAYERS_COL_NAME));
            // Ignored (Player4) and Dual (Player5 -> Ignored wins)
            assertEquals("United Kingdom of Great Britain and Northern Ireland (Ignored)",
                    playersTip.getTooltipAt(3, TournamentPanel.PLAYERS_COL_LOC));
            assertEquals("Player4 (Ignored)", playersTip.getTooltipAt(3, TournamentPanel.PLAYERS_COL_NAME));
            assertEquals("Japan (Ignored)", playersTip.getTooltipAt(4, TournamentPanel.PLAYERS_COL_LOC));
            assertEquals("Player5 (Ignored)", playersTip.getTooltipAt(4, TournamentPanel.PLAYERS_COL_NAME));

            TableModelWithTooltip matchesTip = (TableModelWithTooltip) panel.getMatchesTable().getModel();
            // Row 0: Self vs Neutral -> plain tooltip
            assertEquals("Player1 - Player3", matchesTip.getTooltipAt(0, TournamentMatchesTableModel.PLAYERS_COLUMN));
            // Row 1: Friend vs Neutral -> Friends section only
            String friendMatchTip = matchesTip.getTooltipAt(1, TournamentMatchesTableModel.PLAYERS_COLUMN);
            assertTrue(friendMatchTip.contains("<br><b>Friends:</b> Player2"));
            assertFalse(friendMatchTip.contains("Ignored:"));
            // Row 2: Neutral vs Ignored -> Ignored section only
            String ignoredMatchTip = matchesTip.getTooltipAt(2, TournamentMatchesTableModel.PLAYERS_COLUMN);
            assertTrue(ignoredMatchTip.contains("<br><b>Ignored:</b> Player4"));
            assertFalse(ignoredMatchTip.contains("Friends:"));
            // Row 4: Friend vs Ignored -> both sections present
            String mixedMatchTip = matchesTip.getTooltipAt(4, TournamentMatchesTableModel.PLAYERS_COLUMN);
            assertTrue(mixedMatchTip.contains("<br><b>Friends:</b> Player2"));
            assertTrue(mixedMatchTip.contains("<br><b>Ignored:</b> Player4"));

            panel.hideTournament();
        });
    }

    @Test
    public void test_UserListsLiveChangeUpdatesPlayersAndMatchesHighlights() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            TournamentPanel panel = createPanelForSession(TEST_SERVER, SELF_USER);
            panel.update(makeHighlightTournament());

            int playerNameCol = panel.getPlayersTable().convertColumnIndexToView(TournamentPanel.PLAYERS_COL_NAME);
            int matchPlayersCol = panel.getMatchesTable().convertColumnIndexToView(TournamentMatchesTableModel.PLAYERS_COLUMN);

            // Initially neutral
            assertNotEquals(UserListUiHelper.LIGHT_FRIEND_BG,
                    cellBackground(panel.getPlayersTable(), 1, playerNameCol));
            assertNotEquals(UserListUiHelper.LIGHT_FRIEND_BG,
                    cellBackground(panel.getMatchesTable(), 1, matchPlayersCol));

            // Add Player2 to Friends -> live update highlights both tables without reloading TournamentView
            FriendsList.addFriend(TEST_SERVER, "Player2");
            panel.onUserListsChanged();
            assertEquals(UserListUiHelper.LIGHT_FRIEND_BG,
                    cellBackground(panel.getPlayersTable(), 1, playerNameCol));
            assertEquals(UserListUiHelper.LIGHT_FRIEND_BG,
                    cellBackground(panel.getMatchesTable(), 1, matchPlayersCol));
            assertEquals(UserListUiHelper.LIGHT_FRIEND_BG,
                    cellBackground(panel.getMatchesTable(), 4, matchPlayersCol));

            // Add Player4 to Ignore -> match row 4 (Player2 vs Player4) transitions green -> purple (mixed)
            IgnoreList.addIgnoredUser(TEST_SERVER, "Player4");
            panel.onUserListsChanged();
            assertEquals(UserListUiHelper.LIGHT_MIXED_BG,
                    cellBackground(panel.getMatchesTable(), 4, matchPlayersCol));

            // Add Player2 to Ignore -> Ignored overrides Friend immediately on single player and match row 4 becomes red
            IgnoreList.addIgnoredUser(TEST_SERVER, "Player2");
            panel.onUserListsChanged();
            assertEquals(UserListUiHelper.LIGHT_IGNORED_BG,
                    cellBackground(panel.getPlayersTable(), 1, playerNameCol));
            assertEquals(UserListUiHelper.LIGHT_IGNORED_BG,
                    cellBackground(panel.getMatchesTable(), 1, matchPlayersCol));
            assertEquals(UserListUiHelper.LIGHT_IGNORED_BG,
                    cellBackground(panel.getMatchesTable(), 4, matchPlayersCol));

            // Remove Player2 and Player4 from lists -> returns to neutral
            IgnoreList.removeIgnoredUser(TEST_SERVER, "Player2");
            IgnoreList.removeIgnoredUser(TEST_SERVER, "Player4");
            FriendsList.removeFriend(TEST_SERVER, "Player2");
            panel.onUserListsChanged();
            assertNotEquals(UserListUiHelper.LIGHT_FRIEND_BG,
                    cellBackground(panel.getPlayersTable(), 1, playerNameCol));
            assertNotEquals(UserListUiHelper.LIGHT_IGNORED_BG,
                    cellBackground(panel.getPlayersTable(), 1, playerNameCol));
            assertNotEquals(UserListUiHelper.LIGHT_FRIEND_BG,
                    cellBackground(panel.getMatchesTable(), 1, matchPlayersCol));
            assertNotEquals(UserListUiHelper.LIGHT_IGNORED_BG,
                    cellBackground(panel.getMatchesTable(), 1, matchPlayersCol));
            assertNotEquals(UserListUiHelper.LIGHT_MIXED_BG,
                    cellBackground(panel.getMatchesTable(), 4, matchPlayersCol));

            // TournamentPane wrapper delegates onUserListsChanged cleanly
            TournamentPane pane = new TournamentPane();
            pane.onUserListsChanged();

            panel.hideTournament();
        });
    }

    @Test
    public void test_TournamentPlayerContextMenuUpdatesPlayersAndMatchesHighlights() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                PreferencesDialog.setCurrentTheme(ThemeType.DEFAULT);
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            AtomicInteger manageOpened = new AtomicInteger();
            TournamentPanel panel = new TournamentPanel() {
                @Override
                String getActiveServerAddress() {
                    return TEST_SERVER;
                }

                @Override
                String getActiveUserName() {
                    return SELF_USER;
                }

                @Override
                void openUserListsDialog() {
                    manageOpened.incrementAndGet();
                }
            };
            panel.update(makeHighlightTournament());

            int playerNameCol = panel.getPlayersTable().convertColumnIndexToView(TournamentPanel.PLAYERS_COL_NAME);
            int matchPlayersCol = panel.getMatchesTable().convertColumnIndexToView(TournamentMatchesTableModel.PLAYERS_COLUMN);

            // Right-click Player2 -> Add to Friends immediately highlights Player2 and Player2's match
            JPopupMenu p2Menu = panel.createPlayerContextMenuForModelRow(1);
            assertNotNull(p2Menu);
            JMenuItem addFriend = findMenuItem(p2Menu, "Add to Friends");
            assertNotNull(addFriend);
            addFriend.doClick();
            assertTrue(FriendsList.isFriend(TEST_SERVER, "Player2"));
            assertEquals(UserListUiHelper.LIGHT_FRIEND_BG, cellBackground(panel.getPlayersTable(), 1, playerNameCol));
            assertEquals(UserListUiHelper.LIGHT_FRIEND_BG, cellBackground(panel.getMatchesTable(), 1, matchPlayersCol));

            // Self row (Player1) -> no Add/Ignore, Manage Lists fires callback
            JPopupMenu selfMenu = panel.createPlayerContextMenuForModelRow(0);
            assertNotNull(selfMenu);
            assertNull(findMenuItem(selfMenu, "Add to Friends"));
            JMenuItem manage = findMenuItem(selfMenu, "Manage Friends & Ignore Lists...");
            assertNotNull(manage);
            manage.doClick();
            assertEquals(1, manageOpened.get());

            panel.hideTournament();
        });
    }

    private static JMenuItem findMenuItem(JPopupMenu menu, String text) {
        for (Component c : menu.getComponents()) {
            if (c instanceof JMenuItem && text.equals(((JMenuItem) c).getText())) {
                return (JMenuItem) c;
            }
        }
        return null;
    }

    private static TournamentPanel createPanelForUser(String userName) {
        return createPanelForSession(null, userName);
    }

    private static TournamentPanel createPanelForSession(String serverAddress, String userName) {
        return new TournamentPanel() {
            @Override
            String getActiveServerAddress() {
                return serverAddress;
            }

            @Override
            String getActiveUserName() {
                return userName;
            }
        };
    }

    private static Color cellBackground(JTable table, int viewRow, int viewCol) {
        return table.prepareRenderer(table.getCellRenderer(viewRow, viewCol), viewRow, viewCol).getBackground();
    }

    private static void assertPlayerRowBackgrounds(JTable players, int row, Color expectedBg,
                                                   Color friendBg, Color ignoredBg) {
        for (int col = 0; col < players.getColumnCount(); col++) {
            Color bg = cellBackground(players, row, col);
            if (expectedBg != null) {
                assertEquals("Unexpected highlight background at player row " + row + " col " + col, expectedBg, bg);
            } else {
                assertNotEquals("Neutral player row " + row + " col " + col + " must not use friend highlight", friendBg, bg);
                assertNotEquals("Neutral player row " + row + " col " + col + " must not use ignored highlight", ignoredBg, bg);
            }
        }
    }

    private static void assertMatchRowBackgrounds(JTable matches, int row, Color expectedBg,
                                                  boolean expectWatchButton, Color friendBg, Color ignoredBg, Color mixedBg) {
        int actionViewCol = matches.convertColumnIndexToView(TournamentMatchesTableModel.ACTION_COLUMN);
        for (int col = 0; col < matches.getColumnCount(); col++) {
            Component comp = matches.prepareRenderer(matches.getCellRenderer(row, col), row, col);
            if (col == actionViewCol && expectWatchButton) {
                assertTrue("Active watchable match must render Watch button at row " + row, comp instanceof JButton);
                continue;
            }
            Color bg = comp.getBackground();
            if (expectedBg != null) {
                assertEquals("Unexpected highlight background at match row " + row + " col " + col, expectedBg, bg);
            } else {
                assertNotEquals("Neutral match row " + row + " col " + col + " must not use friend highlight", friendBg, bg);
                assertNotEquals("Neutral match row " + row + " col " + col + " must not use ignored highlight", ignoredBg, bg);
                assertNotEquals("Neutral match row " + row + " col " + col + " must not use mixed highlight", mixedBg, bg);
            }
        }
    }

    private static TournamentView makeHighlightTournament() {
        TournamentOptions opts = new TournamentOptions("Highlight Draft", "Two Player Duel", false);
        opts.setTournamentType("Booster Draft Swiss");
        opts.getMatchOptions().setDeckType("Limited");
        opts.setLimitedOptions(new LimitedOptions());
        opts.getLimitedOptions().setConstructionTime(600);
        opts.setNumberRounds(3);
        opts.setWatchingAllowed(true);

        TournamentImpl tournament = new TournamentImpl(opts) {
            {
                this.tournamentType = new TournamentType() {
                    {
                        this.name = "Booster Draft Swiss";
                        this.limited = true;
                        this.minPlayers = 2;
                        this.maxPlayers = 16;
                    }
                };
                this.startTime = new Date(System.currentTimeMillis() - 1200_000L);
                this.stepStartTime = new Date(System.currentTimeMillis() - 60_000L);
                this.endTime = null;
                this.tournamentState = "Dueling";
            }

            @Override
            public void nextStep() {
            }

            @Override
            protected void runTournament() {
            }
        };

        List<String> flags = Arrays.asList("us", "de", "ru", "gb", "jp", "fr");
        List<TournamentPlayer> tPlayers = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            StubPlayer sp = new StubPlayer("Player" + (i + 1), RangeOfInfluence.ALL);
            UserData ud = UserData.getDefaultUserDataView();
            ud.setFlagName(flags.get(i));
            ud.setConstructedRating(1600 + i * 10);
            ud.setLimitedRating(1580 + i * 10);
            ud.setMatchHistory("42 (Q: 1, I: 0, T: 0)");
            ud.setMatchQuitRatio(2);
            ud.setTourneyHistory("8 (D: 0, C: 0, R: 0)");
            ud.setTourneyQuitRatio(0);
            sp.setUserData(ud);
            tournament.addPlayer(sp, PlayerType.HUMAN);
            TournamentPlayer tp = tournament.getPlayer(sp.getId());
            tp.setPoints((6 - i) * 3);
            tp.setState(TournamentPlayerState.DUELING);
            tp.setResults("1-0 (2-0)");
            tPlayers.add(tp);
        }

        // Round 1 (Finished matches - blank Action cells should adopt row highlight)
        Round round1 = new Round(1, tournament);
        addPair(round1, tPlayers.get(0), tPlayers.get(2), "Finished (12:30)", "Player1 won 2-0"); // Self vs Neutral
        addPair(round1, tPlayers.get(1), tPlayers.get(5), "Finished (11:10)", "Player2 won 2-0"); // Friend vs Neutral
        addPair(round1, tPlayers.get(2), tPlayers.get(3), "Finished (15:00)", "Player3 won 2-1"); // Neutral vs Ignored
        tournament.getRounds().add(round1);

        // Round 2 (Dueling + Finished matches)
        Round round2 = new Round(2, tournament);
        addPair(round2, tPlayers.get(0), tPlayers.get(1), "Dueling (05:10)", ""); // Self vs Friend (Watch)
        addPair(round2, tPlayers.get(1), tPlayers.get(3), "Dueling (06:20)", ""); // Friend vs Ignored (Watch)
        addPair(round2, tPlayers.get(5), tPlayers.get(4), "Finished (00:00)", "Player6 won"); // Neutral vs Dual
        tournament.getRounds().add(round2);

        return new TournamentView(tournament);
    }

    private static int measurePlayersDivider(TournamentView view) {
        TournamentPanel panel = new TournamentPanel();
        panel.setBounds(0, 0, 1280, 760);
        panel.update(view);
        layoutTree(panel);
        layoutTree(panel);
        int div = panel.getPlayersMatchesSplitPane().getDividerLocation();
        panel.hideTournament();
        return div;
    }

    private static TableColumn columnByModelIndex(JTable table, int modelIndex) {
        int viewIndex = table.convertColumnIndexToView(modelIndex);
        return table.getColumnModel().getColumn(viewIndex);
    }

    private static void layoutTree(Container root) {
        root.validate();
        root.doLayout();
        for (Component c : root.getComponents()) {
            if (c instanceof Container) {
                layoutTree((Container) c);
            }
        }
    }

    private static void applyFontScale(int dialogFontSize, int chatFontSize) {
        PreferencesDialog.saveValue(KEY_GUI_DIALOG_FONT_SIZE, Integer.toString(dialogFontSize));
        PreferencesDialog.saveValue(KEY_GUI_CHAT_FONT_SIZE, Integer.toString(chatFontSize));
        GUISizeHelper.calculateGUISizes();
        CountryUtil.changeGUISize();
    }

    private static void clearTournamentPrefs() {
        PreferencesDialog.removeValue(KEY_TOURNAMENT_PLAYER_COLUMNS_LAYOUT);
        PreferencesDialog.removeValue(KEY_TOURNAMENT_MATCH_COLUMNS_LAYOUT);
        PreferencesDialog.saveValue(KEY_TOURNAMENT_DIVIDER_LOCATION_1, "");
        PreferencesDialog.saveValue(KEY_TOURNAMENT_DIVIDER_LOCATION_2, "");
        PreferencesDialog.saveValue(KEY_MAGE_PANEL_LAST_SIZE, "");
    }

    private static TournamentView makeTournament(int playerCount, String state, boolean finished,
                                                 boolean watchingAllowed, int stepElapsedSeconds) {
        TournamentOptions opts = new TournamentOptions("Test Draft", "Two Player Duel", false);
        opts.setTournamentType("Booster Draft Swiss");
        opts.getMatchOptions().setDeckType("Limited");
        opts.setLimitedOptions(new LimitedOptions());
        opts.getLimitedOptions().setConstructionTime(600);
        opts.setNumberRounds(3);
        opts.setWatchingAllowed(watchingAllowed);

        TournamentImpl tournament = new TournamentImpl(opts) {
            {
                this.tournamentType = new TournamentType() {
                    {
                        this.name = "Booster Draft Swiss";
                        this.limited = true;
                        this.minPlayers = 2;
                        this.maxPlayers = 16;
                    }
                };
                this.startTime = new Date(System.currentTimeMillis() - 1200_000L);
                this.stepStartTime = new Date(System.currentTimeMillis() - stepElapsedSeconds * 1000L);
                this.endTime = finished ? new Date(System.currentTimeMillis() - 30_000L) : null;
                this.tournamentState = state;
            }

            @Override
            public void nextStep() {
            }

            @Override
            protected void runTournament() {
            }
        };

        List<String> flags = Arrays.asList("us", "de", "ru", "gb", "jp", "fr");
        List<TournamentPlayer> tPlayers = new ArrayList<>();
        for (int i = 0; i < playerCount; i++) {
            StubPlayer sp = new StubPlayer("Player" + (i + 1), RangeOfInfluence.ALL);
            UserData ud = UserData.getDefaultUserDataView();
            ud.setFlagName(flags.get(i % flags.size()));
            ud.setConstructedRating(1600 + i * 10);
            ud.setLimitedRating(1580 + i * 10);
            ud.setMatchHistory("42 (Q: 1, I: 0, T: 0)");
            ud.setMatchQuitRatio(2);
            ud.setTourneyHistory("8 (D: 0, C: 0, R: 0)");
            ud.setTourneyQuitRatio(0);
            sp.setUserData(ud);
            tournament.addPlayer(sp, PlayerType.HUMAN);
            TournamentPlayer tp = tournament.getPlayer(sp.getId());
            tp.setPoints((playerCount - i) * 3);
            tp.setState(finished ? TournamentPlayerState.FINISHED : TournamentPlayerState.DUELING);
            tp.setResults("1-0 (2-0)");
            if (i == playerCount - 1) {
                tp.setQuit("dropped", TourneyQuitStatus.DURING_ROUND);
            }
            tPlayers.add(tp);
        }

        if (tPlayers.size() >= 4) {
            Round round1 = new Round(1, tournament);
            addPair(round1, tPlayers.get(0), tPlayers.get(1), "Finished (12:30)", "Player1 won 2-0");
            addPair(round1, tPlayers.get(2), tPlayers.get(3), "Dueling (05:10)", "");
            tournament.getRounds().add(round1);
        }

        return new TournamentView(tournament);
    }

    private static void addPair(Round round, TournamentPlayer p1, TournamentPlayer p2, String state, String result) {
        UUID matchId = UUID.randomUUID();
        UUID gameId = UUID.randomUUID();
        UUID tableId = UUID.randomUUID();
        GameInfo gi = new GameInfo(
                round.getRoundNumber(),
                matchId,
                gameId,
                state,
                result,
                p1.getPlayer().getName() + " - " + p2.getPlayer().getName(),
                tableId
        );
        MatchOptions mOpts = new MatchOptions("Round " + round.getRoundNumber(), "Two Player Duel", false);
        MatchImpl match = new MatchImpl(mOpts) {
            @Override
            public void startGame() {
            }

            @Override
            public List<GameInfo> getGamesInfo() {
                return Collections.singletonList(gi);
            }

            @Override
            public boolean hasEnded() {
                return true;
            }
        };
        TournamentPairing pair = new TournamentPairing(p1, p2);
        pair.setMatchAndTable(match, tableId);
        round.addPairing(pair);
    }
}
