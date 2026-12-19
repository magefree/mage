package mage.client.dialog;

import mage.cards.decks.Deck;
import mage.cards.decks.DeckValidator;
import mage.client.preference.MagePreferences;
import mage.client.themes.ThemeType;
import mage.client.util.FriendsList;
import mage.client.util.GUISizeHelper;
import mage.client.util.IgnoreList;
import mage.client.util.SettingsManager;
import mage.client.util.gui.UserListUiHelper;
import mage.client.util.gui.countryBox.CountryUtil;
import mage.components.table.MageTable;
import mage.components.table.TableModelWithTooltip;
import mage.constants.RangeOfInfluence;
import mage.constants.SkillLevel;
import mage.constants.TableState;
import mage.game.GameException;
import mage.game.Table;
import mage.game.match.MatchImpl;
import mage.game.match.MatchOptions;
import mage.players.PlayerType;
import mage.players.StubPlayer;
import mage.players.net.UserData;
import mage.view.TableView;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static mage.client.dialog.PreferencesDialog.KEY_GUI_CHAT_FONT_SIZE;
import static mage.client.dialog.PreferencesDialog.KEY_GUI_DIALOG_FONT_SIZE;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_COLUMNS_ORDER;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_COLUMNS_WIDTH;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_DIVIDER_LOCATION;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_HEIGHT;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_WIDTH;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * @author JayDi85
 */
public class TableWaitingDialogTest {

    private static final String TEST_SERVER = "test.tablewaiting.xx";
    private static final String CURRENT_USER = "SelfPlayer";

    private String savedDialogFontSize;
    private String savedChatFontSize;
    private ThemeType savedTheme;
    private int savedScreenWidth;
    private int savedScreenHeight;

    @Before
    public void setUp() throws Exception {
        savedDialogFontSize = PreferencesDialog.getCachedValue(KEY_GUI_DIALOG_FONT_SIZE, "14");
        savedChatFontSize = PreferencesDialog.getCachedValue(KEY_GUI_CHAT_FONT_SIZE, "14");
        savedTheme = PreferencesDialog.getCurrentTheme();
        savedScreenWidth = SettingsManager.instance.getScreenWidth();
        savedScreenHeight = SettingsManager.instance.getScreenHeight();

        SettingsManager.instance.setScreenWidthAndHeight(1400, 900);
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        clearWaitingDialogPrefs();
        applyFontScale(14, 14);
    }

    @After
    public void tearDown() throws Exception {
        clearWaitingDialogPrefs();
        MagePreferences.clearFriendsList(TEST_SERVER);
        MagePreferences.clearIgnoreList(TEST_SERVER);
        PreferencesDialog.saveValue(KEY_GUI_DIALOG_FONT_SIZE, savedDialogFontSize);
        PreferencesDialog.saveValue(KEY_GUI_CHAT_FONT_SIZE, savedChatFontSize);
        if (savedTheme != null) {
            PreferencesDialog.setCurrentTheme(savedTheme);
        }
        GUISizeHelper.calculateGUISizes();
        CountryUtil.changeGUISize();
        SettingsManager.instance.setScreenWidthAndHeight(savedScreenWidth, savedScreenHeight);
    }

    @Test
    public void test_VerticalSplitAndDefaultScaledSizing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TableWaitingDialog dialog100 = new TableWaitingDialog();
            assertEquals(JSplitPane.VERTICAL_SPLIT, dialog100.getSplitPane().getOrientation());
            assertEquals(0.0, dialog100.getSplitPane().getResizeWeight(), 0.001);
            assertEquals(new Dimension(780, 460), dialog100.getSize());
            assertEquals(new Dimension(540, 360), dialog100.getMinimumSize());
            assertTrue(dialog100.getSeatsTable() instanceof MageTable);
            assertEquals(JTable.AUTO_RESIZE_LAST_COLUMN, dialog100.getSeatsTable().getAutoResizeMode());
            dialog100.doClose();

            clearWaitingDialogPrefs();
            applyFontScale(21, 21);
            TableWaitingDialog dialog150 = new TableWaitingDialog();
            assertEquals(new Dimension(1170, 690), dialog150.getSize());
            assertEquals(new Dimension(810, 540), dialog150.getMinimumSize());
            dialog150.doClose();

            // At 200% scale, default size (1560x920) is clamped to 1400x900 screen bounds minus margin
            clearWaitingDialogPrefs();
            applyFontScale(28, 28);
            TableWaitingDialog dialog200 = new TableWaitingDialog();
            assertEquals(1360, dialog200.getWidth());
            assertEquals(860, dialog200.getHeight());
            dialog200.doClose();
        });
    }

    @Test
    public void test_LiveGuiScalingUpdatesButtonsChatTableAndSize() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TableWaitingDialog dialog = new TableWaitingDialog();
            assertEquals(14, dialog.getStartButton().getFont().getSize());
            assertEquals(14, dialog.getCancelButton().getFont().getSize());
            assertEquals(14, dialog.getMoveUpButton().getFont().getSize());
            assertEquals(14, dialog.getMoveDownButton().getFont().getSize());
            assertEquals(14, dialog.getSeatsTable().getFont().getSize());
            assertEquals(14, dialog.getSeatsTable().getTableHeader().getFont().getSize());
            assertEquals(14, dialog.getChatPanel().getTxtMessageInputComponent().getFont().getSize());
            int initialWidth = dialog.getWidth();
            int initialHeight = dialog.getHeight();

            applyFontScale(21, 21);
            dialog.changeGUISize();

            assertEquals(21, dialog.getStartButton().getFont().getSize());
            assertEquals(21, dialog.getCancelButton().getFont().getSize());
            assertEquals(21, dialog.getMoveUpButton().getFont().getSize());
            assertEquals(21, dialog.getMoveDownButton().getFont().getSize());
            assertEquals(21, dialog.getSeatsTable().getFont().getSize());
            assertEquals(21, dialog.getSeatsTable().getTableHeader().getFont().getSize());
            assertEquals(21, dialog.getChatPanel().getTxtMessageInputComponent().getFont().getSize());
            assertTrue("Dialog width should scale up", dialog.getWidth() > initialWidth);
            assertTrue("Dialog height should scale up", dialog.getHeight() > initialHeight);
            dialog.doClose();
        });
    }

    @Test
    public void test_PersistAndRestoreDialogSizeOnClose() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TableWaitingDialog dialog = new TableWaitingDialog();
            dialog.setSize(920, 540);
            dialog.doClose();

            assertEquals("920", PreferencesDialog.getCachedValue(KEY_TABLE_WAITING_WIDTH, ""));
            assertEquals("540", PreferencesDialog.getCachedValue(KEY_TABLE_WAITING_HEIGHT, ""));

            TableWaitingDialog reopened = new TableWaitingDialog();
            assertEquals(new Dimension(920, 540), reopened.getSize());
            reopened.doClose();

            // Negative case: undersized saved preferences clamp up to scaled minimum size
            PreferencesDialog.saveValue(KEY_TABLE_WAITING_WIDTH, "300");
            PreferencesDialog.saveValue(KEY_TABLE_WAITING_HEIGHT, "200");
            TableWaitingDialog clampedMin = new TableWaitingDialog();
            assertEquals(new Dimension(540, 360), clampedMin.getSize());
            clampedMin.doClose();

            // Negative case: oversized saved preferences clamp down to screen bounds
            PreferencesDialog.saveValue(KEY_TABLE_WAITING_WIDTH, "5000");
            PreferencesDialog.saveValue(KEY_TABLE_WAITING_HEIGHT, "4000");
            TableWaitingDialog clampedMax = new TableWaitingDialog();
            assertEquals(1360, clampedMax.getWidth());
            assertEquals(860, clampedMax.getHeight());
            clampedMax.doClose();
        });
    }

    @Test
    public void test_AutoDividerAdaptsToSeatCountWithoutWastedSpace() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TableView twoSeats = makeTable("Modern", "Two Player Duel", 2, 2, false, TableState.READY_TO_START);
            TableView fourSeats = makeTable("Commander", "Commander Free For All", 4, 3, false, TableState.WAITING);
            TableView eightSeats = makeTable("Limited", "Booster Draft", 8, 6, true, TableState.WAITING);
            TableView sixteenSeats = makeTable("Limited", "Swiss Draft", 16, 10, true, TableState.WAITING);

            int div2 = measureAutoDivider(twoSeats);
            int div4 = measureAutoDivider(fourSeats);
            int div8 = measureAutoDivider(eightSeats);
            int div16 = measureAutoDivider(sixteenSeats);

            assertTrue("4-seat divider should exceed 2-seat divider: " + div2 + " vs " + div4, div4 > div2);
            assertTrue("8-seat divider should exceed 4-seat divider: " + div4 + " vs " + div8, div8 > div4);
            assertEquals("16-seat auto divider should cap at 8 visible rows", div8, div16);
            assertEquals("Unadjusted auto divider should not overwrite divider preference",
                    "", PreferencesDialog.getCachedValue(KEY_TABLE_WAITING_DIVIDER_LOCATION, ""));
        });
    }

    @Test
    public void test_LegacyNarrowColumnWidthsRespectScaledMinimums() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PreferencesDialog.saveValue(KEY_TABLE_WAITING_COLUMNS_WIDTH, "20,50,100,100,100,100");
            TableWaitingDialog dialog100 = new TableWaitingDialog();
            JTable table100 = dialog100.getSeatsTable();
            assertTrue("Seat column width should expand above legacy 20px",
                    columnByModelIndex(table100, TableWaitingDialog.COLUMN_SEAT).getPreferredWidth() >= 46);
            assertTrue("Player Name column should respect minimum width",
                    columnByModelIndex(table100, TableWaitingDialog.COLUMN_PLAYER_NAME).getPreferredWidth() >= 110);
            assertTrue("History column should respect minimum width",
                    columnByModelIndex(table100, TableWaitingDialog.COLUMN_HISTORY).getPreferredWidth() >= 150);
            dialog100.doClose();

            PreferencesDialog.saveValue(KEY_TABLE_WAITING_COLUMNS_WIDTH, "20,50,100,100,100,100");
            applyFontScale(21, 21);
            TableWaitingDialog dialog150 = new TableWaitingDialog();
            JTable table150 = dialog150.getSeatsTable();
            assertTrue("Seat column minimum should scale at 150%",
                    columnByModelIndex(table150, TableWaitingDialog.COLUMN_SEAT).getPreferredWidth() >= 69);
            assertTrue("Player Type column minimum should scale at 150%",
                    columnByModelIndex(table150, TableWaitingDialog.COLUMN_PLAYER_TYPE).getPreferredWidth() >= 144);
            dialog150.doClose();
        });
    }

    @Test
    public void test_FreshInstallDefaultColumnWidthsFitPlayerTypeWithoutClipping() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PreferencesDialog.removeValue(KEY_TABLE_WAITING_COLUMNS_WIDTH);
            PreferencesDialog.removeValue(KEY_TABLE_WAITING_COLUMNS_ORDER);

            TableWaitingDialog dialog100 = new TableWaitingDialog();
            JTable table100 = dialog100.getSeatsTable();
            assertEquals(125, columnByModelIndex(table100, TableWaitingDialog.COLUMN_PLAYER_TYPE).getPreferredWidth());
            assertEquals(295, columnByModelIndex(table100, TableWaitingDialog.COLUMN_HISTORY).getPreferredWidth());
            dialog100.doClose();
        });
    }

    @Test
    public void test_CountryFlagRendererSurvivesNimbusUpdateUIAndSkipsEmptySeats() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                PreferencesDialog.setCurrentTheme(ThemeType.CARBON_FIBER);
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            TableWaitingDialog dialog = new TableWaitingDialog();
            TableView tableView = makeTable("Commander", "Commander Free For All", 4, 3, false, TableState.WAITING);
            dialog.update(tableView);

            // Simulate theme reload that wipes JTable default Icon.class renderers in Nimbus
            SwingUtilities.updateComponentTreeUI(dialog);
            dialog.changeGUISize();

            JTable table = dialog.getSeatsTable();
            int locViewCol = table.convertColumnIndexToView(TableWaitingDialog.COLUMN_LOC);
            TableCellRenderer occupiedRenderer = table.getCellRenderer(0, locViewCol);
            Component occupiedComp = table.prepareRenderer(occupiedRenderer, 0, locViewCol);
            assertTrue(occupiedComp instanceof JLabel);
            assertNotNull("Occupied seat must retain its country flag icon after Nimbus updateUI",
                    ((JLabel) occupiedComp).getIcon());
            assertEquals("United States of America", ((JLabel) occupiedComp).getToolTipText());

            // Negative case: empty seat must NOT show a fallback world flag icon
            Component emptyComp = table.prepareRenderer(occupiedRenderer, 3, locViewCol);
            assertTrue(emptyComp instanceof JLabel);
            assertNull("Empty seat must not display a country flag icon", ((JLabel) emptyComp).getIcon());
            assertNull("Empty seat must not display a country tooltip", ((JLabel) emptyComp).getToolTipText());

            // Model contract and tooltips
            assertNull("Empty seat Loc value must be null", table.getModel().getValueAt(3, TableWaitingDialog.COLUMN_LOC));
            assertNull("Empty seat Rating value must be null", table.getModel().getValueAt(3, TableWaitingDialog.COLUMN_RATING));
            assertEquals(Integer.valueOf(1650), table.getModel().getValueAt(0, TableWaitingDialog.COLUMN_RATING));
            assertTrue(table.getModel() instanceof TableModelWithTooltip);
            TableModelWithTooltip tooltipModel = (TableModelWithTooltip) table.getModel();
            assertEquals("United States of America", tooltipModel.getTooltipAt(0, TableWaitingDialog.COLUMN_LOC));
            assertEquals("Constructed Rating: 1650", tooltipModel.getTooltipAt(0, TableWaitingDialog.COLUMN_RATING));
            assertTrue(tooltipModel.getTooltipAt(0, TableWaitingDialog.COLUMN_HISTORY).contains("Matches: 42"));
            assertNull("Empty seat tooltip must be null", tooltipModel.getTooltipAt(3, TableWaitingDialog.COLUMN_HISTORY));

            // Limited table displays limited rating
            TableView limitedView = makeTable("Limited", "Booster Draft", 4, 2, true, TableState.WAITING);
            dialog.update(limitedView);
            assertEquals(Integer.valueOf(1720), table.getModel().getValueAt(0, TableWaitingDialog.COLUMN_RATING));
            assertEquals("Limited Rating: 1720", tooltipModel.getTooltipAt(0, TableWaitingDialog.COLUMN_RATING));

            dialog.doClose();
        });
    }

    @Test
    public void test_MoveButtonsOrderAndSelectionGuards() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TableWaitingDialog dialog = new TableWaitingDialog();
            dialog.setTableOwner(true);
            layoutTree(dialog);

            JButton btnMoveUp = dialog.getMoveUpButton();
            JButton btnMoveDown = dialog.getMoveDownButton();
            assertTrue("Move Up should be to the left of Move Down",
                    btnMoveUp.getX() < btnMoveDown.getX());

            // In WAITING state, Start, Move Up, and Move Down are all disabled even with a middle row selected
            TableView waiting = makeTable("Commander", "Commander Free For All", 4, 3, false, TableState.WAITING);
            dialog.update(waiting);
            dialog.getSeatsTable().getSelectionModel().setSelectionInterval(1, 1);
            assertFalse(dialog.getStartButton().isEnabled());
            assertFalse(btnMoveUp.isEnabled());
            assertFalse(btnMoveDown.isEnabled());

            // In READY_TO_START state, Start is enabled, and Move buttons require valid selected row bounds
            TableView ready = makeTable("Commander", "Commander Free For All", 4, 4, false, TableState.READY_TO_START);
            dialog.update(ready);
            assertTrue(dialog.getStartButton().isEnabled());

            // Negative case: no selection (row == -1) -> both Move Up and Move Down must be disabled
            dialog.getSeatsTable().clearSelection();
            assertFalse("Move Up must be disabled when no row is selected", btnMoveUp.isEnabled());
            assertFalse("Move Down must be disabled when no row is selected", btnMoveDown.isEnabled());

            // Top seat (row 0): only Move Down enabled
            dialog.getSeatsTable().getSelectionModel().setSelectionInterval(0, 0);
            assertFalse("Move Up must be disabled on top seat", btnMoveUp.isEnabled());
            assertTrue("Move Down must be enabled on top seat", btnMoveDown.isEnabled());

            // Middle seat (row 1): both enabled
            dialog.getSeatsTable().getSelectionModel().setSelectionInterval(1, 1);
            assertTrue(btnMoveUp.isEnabled());
            assertTrue(btnMoveDown.isEnabled());

            // Bottom seat (row 3): only Move Up enabled
            dialog.getSeatsTable().getSelectionModel().setSelectionInterval(3, 3);
            assertTrue("Move Up must be enabled on bottom seat", btnMoveUp.isEnabled());
            assertFalse("Move Down must be disabled on bottom seat", btnMoveDown.isEnabled());

            dialog.doClose();
        });
    }

    @Test
    public void test_TitleUpdatesWithSeatCountOwnerVisibilityAndCloseIdempotence() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TableWaitingDialog dialog = new TableWaitingDialog();
            assertEquals("Waiting for players", dialog.getTitle());

            dialog.setTableOwner(false);
            assertFalse(dialog.getStartButton().isVisible());
            assertFalse(dialog.getMoveUpButton().isVisible());
            assertFalse(dialog.getMoveDownButton().isVisible());
            assertTrue(dialog.getCancelButton().isVisible());

            dialog.setTableOwner(true);
            assertTrue(dialog.getStartButton().isVisible());
            assertTrue(dialog.getMoveUpButton().isVisible());
            assertTrue(dialog.getMoveDownButton().isVisible());

            TableView threeOfFour = makeTable("Commander - Free For All", "Commander Free For All", 4, 3, false, TableState.WAITING);
            dialog.update(threeOfFour);
            assertEquals("Waiting for players (3/4) - Commander - Free For All / Commander Free For All", dialog.getTitle());

            TableView fourOfFour = makeTable("Commander - Free For All", "Commander Free For All", 4, 4, false, TableState.READY_TO_START);
            dialog.update(fourOfFour);
            assertEquals("Waiting for players (4/4) - Commander - Free For All / Commander Free For All", dialog.getTitle());

            // Transition to DUELING closes the dialog; repeated doClose and late updates remain safe no-ops
            TableView started = makeTable("Commander - Free For All", "Commander Free For All", 4, 4, false, TableState.DUELING);
            dialog.update(started);
            assertFalse(dialog.isVisible());
            dialog.doClose();
            dialog.update(threeOfFour);
            assertEquals("Waiting for players (4/4) - Commander - Free For All / Commander Free For All", dialog.getTitle());
        });
    }

    @Test
    public void test_SeatHighlightingFriendsIgnoredPrecedenceSelfAiAndEmpty() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList(CURRENT_USER, "FriendUser", "DualUser"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("IgnoredUser", "DualUser"));

        TableView mixedPod = makeCustomSeatTable(Arrays.asList(
                seatSpec(CURRENT_USER, "ru", PlayerType.HUMAN),     // 0: self (in Friends) -> neutral
                seatSpec("FriendUser", "de", PlayerType.HUMAN),     // 1: friend -> green
                seatSpec("NeutralUser", "us", PlayerType.HUMAN),    // 2: neutral -> none
                seatSpec("IgnoredUser", "gb", PlayerType.HUMAN),    // 3: ignored -> red
                seatSpec("DualUser", "jp", PlayerType.HUMAN),       // 4: both -> red (Ignore wins)
                seatSpec("FriendUser", "de", PlayerType.COMPUTER_MAD),  // 5: AI named like friend -> none
                seatSpec("IgnoredUser", "gb", PlayerType.COMPUTER_MAD)  // 6: AI named like ignored -> none
        ), 8, TableState.WAITING);                                  // 7: empty seat -> none

        SwingUtilities.invokeAndWait(() -> {
            applyTheme(ThemeType.DEFAULT);
            TableWaitingDialog dialog = createDialogForSession(TEST_SERVER, CURRENT_USER);
            dialog.update(mixedPod);
            dialog.getSeatsTable().clearSelection();

            assertRowHighlight(dialog.getSeatsTable(), 0, null);
            assertRowHighlight(dialog.getSeatsTable(), 1, UserListUiHelper.LIGHT_FRIEND_BG);
            assertRowHighlight(dialog.getSeatsTable(), 2, null);
            assertRowHighlight(dialog.getSeatsTable(), 3, UserListUiHelper.LIGHT_IGNORED_BG);
            assertRowHighlight(dialog.getSeatsTable(), 4, UserListUiHelper.LIGHT_IGNORED_BG);
            assertRowHighlight(dialog.getSeatsTable(), 5, null);
            assertRowHighlight(dialog.getSeatsTable(), 6, null);
            assertRowHighlight(dialog.getSeatsTable(), 7, null);

            // Switch to Carbon Fiber + Nimbus updateComponentTreeUI: dark highlight colors and flags survive
            applyTheme(ThemeType.CARBON_FIBER);
            SwingUtilities.updateComponentTreeUI(dialog);
            dialog.changeGUISize();
            dialog.getSeatsTable().clearSelection();

            assertRowHighlight(dialog.getSeatsTable(), 0, null);
            assertRowHighlight(dialog.getSeatsTable(), 1, UserListUiHelper.DARK_FRIEND_BG);
            assertRowHighlight(dialog.getSeatsTable(), 2, null);
            assertRowHighlight(dialog.getSeatsTable(), 3, UserListUiHelper.DARK_IGNORED_BG);
            assertRowHighlight(dialog.getSeatsTable(), 4, UserListUiHelper.DARK_IGNORED_BG);
            assertRowHighlight(dialog.getSeatsTable(), 5, null);
            assertRowHighlight(dialog.getSeatsTable(), 6, null);
            assertRowHighlight(dialog.getSeatsTable(), 7, null);

            // Flag icons still present for occupied highlighted rows, absent for empty seat
            JTable table = dialog.getSeatsTable();
            int locCol = table.convertColumnIndexToView(TableWaitingDialog.COLUMN_LOC);
            assertNotNull(((JLabel) table.prepareRenderer(table.getCellRenderer(1, locCol), 1, locCol)).getIcon());
            assertNotNull(((JLabel) table.prepareRenderer(table.getCellRenderer(3, locCol), 3, locCol)).getIcon());
            assertNull(((JLabel) table.prepareRenderer(table.getCellRenderer(7, locCol), 7, locCol)).getIcon());

            dialog.doClose();
        });
    }

    @Test
    public void test_SeatTooltipsShowFriendAndIgnoredStatus() throws Exception {
        FriendsList.setFriends(TEST_SERVER, Arrays.asList(CURRENT_USER, "FriendUser", "DualUser"));
        IgnoreList.setIgnoredUsers(TEST_SERVER, Arrays.asList("IgnoredUser", "DualUser"));

        TableView mixedPod = makeCustomSeatTable(Arrays.asList(
                seatSpec(CURRENT_USER, "ru", PlayerType.HUMAN),
                seatSpec("FriendUser", "de", PlayerType.HUMAN),
                seatSpec("NeutralUser", "us", PlayerType.HUMAN),
                seatSpec("IgnoredUser", "gb", PlayerType.HUMAN),
                seatSpec("DualUser", "jp", PlayerType.HUMAN),
                seatSpec("FriendUser", "de", PlayerType.COMPUTER_MAD)
        ), 7, TableState.WAITING);

        SwingUtilities.invokeAndWait(() -> {
            TableWaitingDialog dialog = createDialogForSession(TEST_SERVER, CURRENT_USER);
            dialog.update(mixedPod);
            TableModelWithTooltip model = (TableModelWithTooltip) dialog.getSeatsTable().getModel();

            // Self is never labeled as Friend even if present in Friends list
            assertEquals(CURRENT_USER, model.getTooltipAt(0, TableWaitingDialog.COLUMN_PLAYER_NAME));
            assertEquals("FriendUser (Friend)", model.getTooltipAt(1, TableWaitingDialog.COLUMN_PLAYER_NAME));
            assertEquals("Germany (Friend)", model.getTooltipAt(1, TableWaitingDialog.COLUMN_LOC));
            assertEquals("NeutralUser", model.getTooltipAt(2, TableWaitingDialog.COLUMN_PLAYER_NAME));
            assertEquals("United States of America", model.getTooltipAt(2, TableWaitingDialog.COLUMN_LOC));
            assertEquals("IgnoredUser (Ignored)", model.getTooltipAt(3, TableWaitingDialog.COLUMN_PLAYER_NAME));
            assertTrue(model.getTooltipAt(3, TableWaitingDialog.COLUMN_LOC).endsWith(" (Ignored)"));
            assertEquals("DualUser (Ignored)", model.getTooltipAt(4, TableWaitingDialog.COLUMN_PLAYER_NAME));
            assertEquals("FriendUser", model.getTooltipAt(5, TableWaitingDialog.COLUMN_PLAYER_NAME));
            assertNull(model.getTooltipAt(6, TableWaitingDialog.COLUMN_PLAYER_NAME));

            dialog.doClose();
        });
    }

    @Test
    public void test_UserListsLiveChangeUpdatesSeatHighlight() throws Exception {
        TableView tableView = makeCustomSeatTable(Arrays.asList(
                seatSpec(CURRENT_USER, "ru", PlayerType.HUMAN),
                seatSpec("DynamicUser", "us", PlayerType.HUMAN)
        ), 2, TableState.READY_TO_START);

        SwingUtilities.invokeAndWait(() -> {
            applyTheme(ThemeType.DEFAULT);
            TableWaitingDialog dialog = createDialogForSession(TEST_SERVER, CURRENT_USER);
            dialog.update(tableView);
            dialog.getSeatsTable().clearSelection();
            TableModelWithTooltip model = (TableModelWithTooltip) dialog.getSeatsTable().getModel();

            // Initially neutral
            assertRowHighlight(dialog.getSeatsTable(), 1, null);
            assertEquals("DynamicUser", model.getTooltipAt(1, TableWaitingDialog.COLUMN_PLAYER_NAME));

            // Add to Friends -> immediately highlights green
            FriendsList.addFriend(TEST_SERVER, "DynamicUser");
            dialog.onUserListsChanged();
            assertRowHighlight(dialog.getSeatsTable(), 1, UserListUiHelper.LIGHT_FRIEND_BG);
            assertEquals("DynamicUser (Friend)", model.getTooltipAt(1, TableWaitingDialog.COLUMN_PLAYER_NAME));

            // Add to Ignore as well -> Ignore overrides Friend -> red
            IgnoreList.ignore(TEST_SERVER, "DynamicUser");
            dialog.onUserListsChanged();
            assertRowHighlight(dialog.getSeatsTable(), 1, UserListUiHelper.LIGHT_IGNORED_BG);
            assertEquals("DynamicUser (Ignored)", model.getTooltipAt(1, TableWaitingDialog.COLUMN_PLAYER_NAME));

            // Remove from both -> returns to neutral
            IgnoreList.unignore(TEST_SERVER, "DynamicUser");
            FriendsList.removeFriend(TEST_SERVER, "DynamicUser");
            dialog.onUserListsChanged();
            assertRowHighlight(dialog.getSeatsTable(), 1, null);
            assertEquals("DynamicUser", model.getTooltipAt(1, TableWaitingDialog.COLUMN_PLAYER_NAME));

            dialog.doClose();
        });
    }

    @Test
    public void test_SeatContextMenuWorksForHumanSeatsAndSkipsEmptyOrAiSeats() throws Exception {
        TableView mixedPod = makeCustomSeatTable(Arrays.asList(
                seatSpec(CURRENT_USER, "ru", PlayerType.HUMAN),         // 0: self
                seatSpec("HumanGuest", "de", PlayerType.HUMAN),         // 1: other human
                seatSpec("BotPlayer", "us", PlayerType.COMPUTER_MAD)    // 2: AI
        ), 4, TableState.WAITING);                                      // 3: empty seat

        SwingUtilities.invokeAndWait(() -> {
            applyTheme(ThemeType.DEFAULT);
            TableWaitingDialog dialog = createDialogForSession(TEST_SERVER, CURRENT_USER);
            dialog.update(mixedPod);
            dialog.getSeatsTable().clearSelection();

            // Human guest seat -> Add to Friends highlights row immediately
            JPopupMenu guestMenu = dialog.createSeatContextMenuForModelRow(1);
            assertNotNull(guestMenu);
            JMenuItem addFriend = findMenuItem(guestMenu, "Add to Friends");
            assertNotNull(addFriend);
            addFriend.doClick();
            assertTrue(FriendsList.isFriend(TEST_SERVER, "HumanGuest"));
            assertRowHighlight(dialog.getSeatsTable(), 1, UserListUiHelper.LIGHT_FRIEND_BG);

            // Self seat -> Manage Lists only (no Add/Ignore)
            JPopupMenu selfMenu = dialog.createSeatContextMenuForModelRow(0);
            assertNotNull(selfMenu);
            assertNull(findMenuItem(selfMenu, "Add to Friends"));
            assertNotNull(findMenuItem(selfMenu, "Manage Friends & Ignore Lists..."));

            // Negative cases: AI seat and empty seat return null menu
            assertNull("AI seat must not expose player list context menu", dialog.createSeatContextMenuForModelRow(2));
            assertNull("Empty seat must not expose player list context menu", dialog.createSeatContextMenuForModelRow(3));

            dialog.doClose();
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

    private static TableWaitingDialog createDialogForSession(String serverAddress, String userName) {
        return new TableWaitingDialog() {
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

    private static void applyTheme(ThemeType theme) {
        try {
            PreferencesDialog.setCurrentTheme(theme);
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            UIManager.put("nimbusBlueGrey", theme.getNimbusBlueGrey());
            UIManager.put("control", theme.getControl());
            UIManager.put("nimbusLightBackground", theme.getNimbusLightBackground());
            UIManager.put("info", theme.getInfo());
            UIManager.put("nimbusBase", theme.getNimbusBase());
            UIManager.put("text", theme.getTextColor());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void assertRowHighlight(JTable table, int row, Color expectedHighlightBg) {
        for (int col = 0; col < table.getColumnCount(); col++) {
            Component comp = table.prepareRenderer(table.getCellRenderer(row, col), row, col);
            if (expectedHighlightBg != null) {
                assertEquals("Row " + row + " col " + col + " highlight bg",
                        expectedHighlightBg, comp.getBackground());
            } else {
                assertNotEquals("Row " + row + " col " + col + " must not be light-friend highlighted",
                        UserListUiHelper.LIGHT_FRIEND_BG, comp.getBackground());
                assertNotEquals("Row " + row + " col " + col + " must not be light-ignored highlighted",
                        UserListUiHelper.LIGHT_IGNORED_BG, comp.getBackground());
                assertNotEquals("Row " + row + " col " + col + " must not be dark-friend highlighted",
                        UserListUiHelper.DARK_FRIEND_BG, comp.getBackground());
                assertNotEquals("Row " + row + " col " + col + " must not be dark-ignored highlighted",
                        UserListUiHelper.DARK_IGNORED_BG, comp.getBackground());
            }
        }
    }

    private static final class SeatSpec {
        final String name;
        final String flag;
        final PlayerType playerType;

        SeatSpec(String name, String flag, PlayerType playerType) {
            this.name = name;
            this.flag = flag;
            this.playerType = playerType;
        }
    }

    private static SeatSpec seatSpec(String name, String flag, PlayerType playerType) {
        return new SeatSpec(name, flag, playerType);
    }

    private static TableView makeCustomSeatTable(List<SeatSpec> occupied, int numSeats, TableState state) {
        MatchOptions opts = new MatchOptions("Highlight Test Table", "Commander Free For All", numSeats > 2);
        opts.setDeckType("Commander - Free For All");
        opts.setSkillLevel(SkillLevel.CASUAL);
        opts.setSpectatorsAllowed(true);
        MatchImpl match = new MatchImpl(opts) {
            @Override
            public void startGame() {
            }
        };
        List<PlayerType> types = new ArrayList<>();
        for (int i = 0; i < numSeats; i++) {
            types.add(i < occupied.size() ? occupied.get(i).playerType : PlayerType.HUMAN);
        }
        DeckValidator validator = new DeckValidator("Commander - Free For All", "Commander - Free For All") {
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
        String host = occupied.isEmpty() ? CURRENT_USER : occupied.get(0).name;
        Table table = new Table(UUID.randomUUID(), "Commander Free For All", "Highlight Test Table", host,
                validator, types, null, match, Collections.emptySet(), false);
        for (int i = 0; i < occupied.size(); i++) {
            SeatSpec spec = occupied.get(i);
            StubPlayer player = new StubPlayer(spec.name, RangeOfInfluence.ALL);
            UserData ud = UserData.getDefaultUserDataView();
            ud.setFlagName(spec.flag);
            ud.setConstructedRating(1600 + i * 15);
            ud.setLimitedRating(1550 + i * 15);
            ud.setMatchHistory("42 (Q: 1, I: 0, T: 0)");
            ud.setMatchQuitRatio(2);
            ud.setTourneyHistory("8 (D: 0, C: 0, R: 0)");
            ud.setTourneyQuitRatio(0);
            player.setUserData(ud);
            try {
                table.joinTable(player, table.getSeats()[i]);
            } catch (GameException e) {
                throw new IllegalStateException(e);
            }
            match.addPlayer(player, new Deck());
        }
        table.setState(state);
        return new TableView(table);
    }

    private static int measureAutoDivider(TableView tableView) {
        TableWaitingDialog dialog = new TableWaitingDialog();
        layoutTree(dialog);
        dialog.update(tableView);
        layoutTree(dialog);
        int divider = dialog.getSplitPane().getDividerLocation();
        dialog.doClose();
        return divider;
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

    private static void clearWaitingDialogPrefs() {
        PreferencesDialog.saveValue(KEY_TABLE_WAITING_WIDTH, "");
        PreferencesDialog.saveValue(KEY_TABLE_WAITING_HEIGHT, "");
        PreferencesDialog.saveValue(KEY_TABLE_WAITING_COLUMNS_WIDTH, "");
        PreferencesDialog.saveValue(KEY_TABLE_WAITING_COLUMNS_ORDER, "");
        PreferencesDialog.saveValue(KEY_TABLE_WAITING_DIVIDER_LOCATION, "");
    }

    private static TableView makeTable(String deckType, String gameType, int numSeats, int occupiedSeats,
                                       boolean limited, TableState state) {
        MatchOptions opts = new MatchOptions("Test Table", gameType, numSeats > 2);
        opts.setDeckType(deckType);
        opts.setLimited(limited);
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
        Table table = new Table(UUID.randomUUID(), gameType, "Test Table", "Player1", validator, types, null, match, Collections.emptySet(), false);
        List<String> flags = Arrays.asList("us", "de", "ru", "gb", "jp", "fr");
        for (int i = 0; i < occupiedSeats; i++) {
            StubPlayer player = new StubPlayer("Player" + (i + 1), RangeOfInfluence.ALL);
            UserData ud = UserData.getDefaultUserDataView();
            ud.setFlagName(flags.get(i % flags.size()));
            ud.setConstructedRating(1650 + i * 10);
            ud.setLimitedRating(1720 + i * 10);
            ud.setMatchHistory("42 (Q: 1, I: 0, T: 0)");
            ud.setMatchQuitRatio(2);
            ud.setTourneyHistory("8 (D: 0, C: 0, R: 0)");
            ud.setTourneyQuitRatio(0);
            player.setUserData(ud);
            try {
                table.joinTable(player, table.getSeats()[i]);
            } catch (GameException e) {
                throw new IllegalStateException(e);
            }
            match.addPlayer(player, new Deck());
        }
        table.setState(state);
        return new TableView(table);
    }
}
