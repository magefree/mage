package mage.client.tournament;

import mage.client.MageFrame;
import mage.client.SessionHandler;
import mage.client.chat.ChatPanelBasic;
import mage.client.dialog.PreferencesDialog;
import mage.client.table.TablesButtonColumn;
import mage.client.table.TablesUtil;
import mage.client.table.TournamentMatchesTableModel;
import mage.client.util.Format;
import mage.client.util.GUISizeHelper;
import mage.client.util.gui.TableUtil;
import mage.client.util.gui.UserListUiHelper;
import mage.client.util.gui.countryBox.CountryUtil;
import mage.components.table.MageTable;
import mage.components.table.TableInfo;
import mage.components.table.TableModelWithTooltip;
import mage.constants.PlayerAction;
import mage.view.TournamentGameView;
import mage.view.TournamentPlayerView;
import mage.view.TournamentView;
import mage.view.UserRequestMessage;
import org.apache.log4j.Logger;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JDesktopPane;
import javax.swing.JLabel;
import javax.swing.JPopupMenu;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.Border;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static mage.client.dialog.PreferencesDialog.KEY_MAGE_PANEL_LAST_SIZE;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_DIVIDER_LOCATION_1;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_DIVIDER_LOCATION_2;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_MATCH_COLUMNS_ORDER;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_MATCH_COLUMNS_WIDTH;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_PLAYER_COLUMNS_ORDER;
import static mage.client.dialog.PreferencesDialog.KEY_TOURNAMENT_PLAYER_COLUMNS_WIDTH;

/**
 * @author BetaSteward_at_googlemail.com, JayDi85
 */
public class TournamentPanel extends javax.swing.JPanel {

    private static final Logger LOGGER = Logger.getLogger(TournamentPanel.class);

    static final int PLAYERS_COL_LOC = 0;
    static final int PLAYERS_COL_NAME = 1;
    static final int PLAYERS_COL_STATE = 2;
    static final int PLAYERS_COL_POINTS = 3;
    static final int PLAYERS_COL_RESULTS = 4;
    static final int PLAYERS_COL_HISTORY = 5;

    private static final int[] DEFAULT_COLUMNS_WIDTH_PLAYERS = {46, 155, 175, 62, 140, 300};
    private static final int[] MIN_COLUMNS_WIDTH_PLAYERS = {38, 95, 100, 52, 78, 90};

    private static final int[] DEFAULT_COLUMNS_WIDTH_MATCHES = {64, 260, 145, 315, 92};
    private static final int[] MIN_COLUMNS_WIDTH_MATCHES = {58, 125, 88, 100, 74};
    private static final int MAX_ROUND_COL_WIDTH = 90;
    private static final int MAX_ACTION_COL_WIDTH = 120;

    private static final double DEFAULT_TABLES_CHAT_RATIO = 0.72;
    private static final int BASE_MIN_TABLES_WIDTH = 440;
    private static final int BASE_MIN_CHAT_WIDTH = 220;
    private static final int BASE_MIN_PLAYERS_HEIGHT = 92;
    private static final int BASE_MIN_MATCHES_HEIGHT = 120;
    private static final int MIN_AUTO_PLAYER_ROWS = 2;
    private static final int MAX_AUTO_PLAYER_ROWS = 10;

    private static final TableInfo playersTableInfo = new TableInfo()
            .addColumn(PLAYERS_COL_LOC, DEFAULT_COLUMNS_WIDTH_PLAYERS[PLAYERS_COL_LOC], Icon.class, "Loc", "Player country flag")
            .addColumn(PLAYERS_COL_NAME, DEFAULT_COLUMNS_WIDTH_PLAYERS[PLAYERS_COL_NAME], String.class, "Player Name", "Player name")
            .addColumn(PLAYERS_COL_STATE, DEFAULT_COLUMNS_WIDTH_PLAYERS[PLAYERS_COL_STATE], String.class, "State", "Current tournament status")
            .addColumn(PLAYERS_COL_POINTS, DEFAULT_COLUMNS_WIDTH_PLAYERS[PLAYERS_COL_POINTS], Integer.class, "Points", "Tournament points")
            .addColumn(PLAYERS_COL_RESULTS, DEFAULT_COLUMNS_WIDTH_PLAYERS[PLAYERS_COL_RESULTS], String.class, "Results", "Match and game results")
            .addColumn(PLAYERS_COL_HISTORY, DEFAULT_COLUMNS_WIDTH_PLAYERS[PLAYERS_COL_HISTORY], String.class, "History", "Player match and tournament history");

    private static final TableInfo matchesTableInfo = new TableInfo()
            .addColumn(TournamentMatchesTableModel.ROUND_COLUMN, DEFAULT_COLUMNS_WIDTH_MATCHES[TournamentMatchesTableModel.ROUND_COLUMN], String.class, "Round", "Round number")
            .addColumn(TournamentMatchesTableModel.PLAYERS_COLUMN, DEFAULT_COLUMNS_WIDTH_MATCHES[TournamentMatchesTableModel.PLAYERS_COLUMN], String.class, "Players", "Match players")
            .addColumn(TournamentMatchesTableModel.STATE_COLUMN, DEFAULT_COLUMNS_WIDTH_MATCHES[TournamentMatchesTableModel.STATE_COLUMN], String.class, "State", "Match state and duration")
            .addColumn(TournamentMatchesTableModel.RESULT_COLUMN, DEFAULT_COLUMNS_WIDTH_MATCHES[TournamentMatchesTableModel.RESULT_COLUMN], String.class, "Result", "Match result")
            .addColumn(TournamentMatchesTableModel.ACTION_COLUMN, DEFAULT_COLUMNS_WIDTH_MATCHES[TournamentMatchesTableModel.ACTION_COLUMN], String.class, "Action", "Watch active match");

    private UUID tournamentId;
    private boolean firstInitDone = false;
    private boolean closed = false;
    private float appliedGuiScale = 0f;

    private boolean restoredSavedVerticalDivider = false;
    private boolean pendingSavedVerticalDividerApply = false;
    private int savedVerticalDivider = -1;
    private boolean userAdjustedVerticalDivider = false;
    private boolean updatingVerticalDivider = false;
    private int lastAutoFitPlayerRows = -1;
    private int lastSplit1Height = 0;

    private boolean restoredSavedHorizontalDivider = false;
    private boolean pendingSavedHorizontalDividerApply = false;
    private int savedHorizontalDivider = -1;
    private boolean userAdjustedHorizontalDivider = false;
    private boolean updatingHorizontalDivider = false;
    private int lastSplit2Width = 0;

    private final TournamentPlayersTableModel playersModel;
    private final TournamentMatchesTableModel matchesModel;
    private UpdateTournamentTask updateTask;
    private final DateFormat df;

    private final TablesButtonColumn actionButtonColumn1;

    /**
     * Creates new form TournamentPanel
     */
    public TournamentPanel() {
        playersModel = new TournamentPlayersTableModel(this::getPlayerRelation);
        matchesModel = new TournamentMatchesTableModel(this::getMatchRelation);

        initComponents();
        btnQuitTournament.setVisible(false);
        btnQuitTournament.setToolTipText("Drop out of this tournament");
        btnCloseWindow.setToolTipText("Close this tournament window");

        df = DateFormat.getDateTimeInstance();

        tablePlayers.createDefaultColumnsFromModel();
        tablePlayers.setFillsViewportHeight(true);
        UserListUiHelper.RowRelationProvider playerRelationProvider = (table, modelRow) ->
                getPlayerRelation(playersModel.getPlayer(modelRow));
        // Install flag renderer directly on the Loc column before column reordering so it survives Nimbus UI updates
        tablePlayers.getColumnModel().getColumn(PLAYERS_COL_LOC).setCellRenderer(
                UserListUiHelper.createHighlightRenderer(new TournamentCountryCellRenderer(), playerRelationProvider, false));
        tablePlayers.setDefaultRenderer(String.class, UserListUiHelper.createHighlightRenderer(
                tablePlayers.getDefaultRenderer(String.class), playerRelationProvider, false));
        tablePlayers.setDefaultRenderer(Integer.class, UserListUiHelper.createHighlightRenderer(
                tablePlayers.getDefaultRenderer(Integer.class), playerRelationProvider, false));
        TableUtil.setColumnWidthAndOrder(
                tablePlayers,
                scaleColumnWidths(DEFAULT_COLUMNS_WIDTH_PLAYERS),
                KEY_TOURNAMENT_PLAYER_COLUMNS_WIDTH,
                KEY_TOURNAMENT_PLAYER_COLUMNS_ORDER
        );
        tablePlayers.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        UserListUiHelper.installTableContextMenu(tablePlayers, this::createPlayerContextMenuForModelRow);

        tableMatches.createDefaultColumnsFromModel();
        tableMatches.setFillsViewportHeight(true);
        UserListUiHelper.RowRelationProvider matchRelationProvider = (table, modelRow) ->
                getMatchRelation(matchesModel.getGame(modelRow)).getRelation();
        tableMatches.getColumnModel().getColumn(TournamentMatchesTableModel.ROUND_COLUMN).setCellRenderer(
                UserListUiHelper.createHighlightRenderer(new CenteredCellRenderer(), matchRelationProvider, false));
        tableMatches.setDefaultRenderer(String.class, UserListUiHelper.createHighlightRenderer(
                tableMatches.getDefaultRenderer(String.class), matchRelationProvider, false));
        TableUtil.setColumnWidthAndOrder(
                tableMatches,
                scaleColumnWidths(DEFAULT_COLUMNS_WIDTH_MATCHES),
                KEY_TOURNAMENT_MATCH_COLUMNS_WIDTH,
                KEY_TOURNAMENT_MATCH_COLUMNS_ORDER
        );
        tableMatches.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);

        chatPanel1.useExtendedView(ChatPanelBasic.VIEW_MODE.NONE);
        chatPanel1.setChatType(ChatPanelBasic.ChatType.TOURNAMENT);

        Action action = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String searchID = e.getActionCommand();
                int modelRow = TablesUtil.findTableRowFromSearchId(matchesModel, searchID);
                if (modelRow == -1) {
                    return;
                }

                String state = String.valueOf(matchesModel.getValueAt(modelRow, TournamentMatchesTableModel.STATE_COLUMN));
                String actionText = String.valueOf(matchesModel.getValueAt(modelRow, TournamentMatchesTableModel.ACTION_COLUMN));
                String tableIdStr = String.valueOf(matchesModel.getValueAt(modelRow, TournamentMatchesTableModel.ACTION_COLUMN + 1));
                String gameIdStr = String.valueOf(matchesModel.getValueAt(modelRow, TournamentMatchesTableModel.ACTION_COLUMN + 3));
                if (tableIdStr.isEmpty()) {
                    return;
                }

                if (state.startsWith("Dueling") && "Watch".equals(actionText)) {
                    UUID tableId = UUID.fromString(tableIdStr);
                    LOGGER.info("Watching game " + gameIdStr);
                    SessionHandler.watchTournamentTable(tableId);
                }
            }
        };

        // action button, don't delete this
        actionButtonColumn1 = new TournamentActionButtonColumn(
                tableMatches,
                action,
                tableMatches.convertColumnIndexToView(TournamentMatchesTableModel.ACTION_COLUMN)
        );

        installSplitPaneListeners();
        loadSavedDividerLocations();

        appliedGuiScale = GUISizeHelper.dialogGuiScale;
        setGUISize();
    }

    private void installSplitPaneListeners() {
        jSplitPane1.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY, evt -> {
            if (!updatingVerticalDivider && lastSplit1Height > 0 && jSplitPane1.getHeight() == lastSplit1Height) {
                userAdjustedVerticalDivider = true;
            }
        });
        jSplitPane1.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                syncVerticalDivider();
            }
        });

        jSplitPane2.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY, evt -> {
            if (!updatingHorizontalDivider && lastSplit2Width > 0 && jSplitPane2.getWidth() == lastSplit2Width) {
                userAdjustedHorizontalDivider = true;
            }
        });
        jSplitPane2.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                syncHorizontalDivider();
            }
        });
    }

    @Override
    public void doLayout() {
        super.doLayout();
        syncHorizontalDivider();
        syncVerticalDivider();
    }

    private void syncVerticalDivider() {
        int splitHeight = jSplitPane1.getHeight();
        if (splitHeight <= 0) {
            return;
        }
        boolean heightChanged = (splitHeight != lastSplit1Height);
        lastSplit1Height = splitHeight;
        if (pendingSavedVerticalDividerApply) {
            pendingSavedVerticalDividerApply = false;
            setVerticalDividerProgrammatically(clampVerticalDivider(savedVerticalDivider, splitHeight));
        } else if (!restoredSavedVerticalDivider && !userAdjustedVerticalDivider && playersModel.getRowCount() > 0) {
            int target = calculateAutoPlayersDivider(playersModel.getRowCount(), splitHeight);
            if (heightChanged || jSplitPane1.getDividerLocation() != target) {
                lastAutoFitPlayerRows = playersModel.getRowCount();
                setVerticalDividerProgrammatically(target);
            }
        } else if (heightChanged) {
            int current = jSplitPane1.getDividerLocation();
            int clamped = clampVerticalDivider(current, splitHeight);
            if (clamped != current) {
                setVerticalDividerProgrammatically(clamped);
            }
        }
    }

    private void syncHorizontalDivider() {
        int splitWidth = jSplitPane2.getWidth();
        if (splitWidth <= 0) {
            return;
        }
        boolean widthChanged = (splitWidth != lastSplit2Width);
        lastSplit2Width = splitWidth;
        if (pendingSavedHorizontalDividerApply) {
            pendingSavedHorizontalDividerApply = false;
            setHorizontalDividerProgrammatically(clampHorizontalDivider(savedHorizontalDivider, splitWidth));
        } else if (!restoredSavedHorizontalDivider && !userAdjustedHorizontalDivider) {
            int defaultLoc = (int) Math.round(splitWidth * DEFAULT_TABLES_CHAT_RATIO);
            int target = clampHorizontalDivider(defaultLoc, splitWidth);
            if (widthChanged || jSplitPane2.getDividerLocation() != target) {
                setHorizontalDividerProgrammatically(target);
            }
        } else if (widthChanged) {
            int current = jSplitPane2.getDividerLocation();
            int clamped = clampHorizontalDivider(current, splitWidth);
            if (clamped != current) {
                setHorizontalDividerProgrammatically(clamped);
            }
        }
    }

    public void cleanUp() {
        this.stopTasks();
        if (this.chatPanel1 != null) {
            this.chatPanel1.cleanUp();
        }
    }

    public void changeGUISize() {
        setGUISize();
    }

    public void onUserListsChanged() {
        if (!closed) {
            tablePlayers.repaint();
            tableMatches.repaint();
        }
    }

    private void setGUISize() {
        Font dialogFont = GUISizeHelper.dialogFont;
        Font captionFont = dialogFont.deriveFont(Font.BOLD, Math.max(11f, dialogFont.getSize2D() - 2f));
        lblName.setFont(captionFont);
        lblType.setFont(captionFont);
        lblState.setFont(captionFont);
        lblStartTime.setFont(captionFont);
        lblEndTime.setFont(captionFont);

        int vPad = GUISizeHelper.dialogGuiScaleSize(2);
        int hPad = GUISizeHelper.dialogGuiScaleSize(6);
        Border fieldBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createEtchedBorder(),
                BorderFactory.createEmptyBorder(vPad, hPad, vPad, hPad)
        );
        for (JTextField field : new JTextField[]{txtName, txtType, txtTournamentState, txtStartTime, txtEndTime}) {
            field.setFont(dialogFont);
            field.setBorder(fieldBorder);
        }

        btnQuitTournament.setFont(dialogFont);
        btnCloseWindow.setFont(dialogFont);

        tablePlayers.getTableHeader().setFont(GUISizeHelper.tableFont);
        tablePlayers.setFont(GUISizeHelper.tableFont);
        tablePlayers.setRowHeight(GUISizeHelper.tableRowHeight);

        tableMatches.getTableHeader().setFont(GUISizeHelper.tableFont);
        tableMatches.setFont(GUISizeHelper.tableFont);
        tableMatches.setRowHeight(Math.max(GUISizeHelper.tableRowHeight, GUISizeHelper.dialogGuiScaleSize(24)));

        chatPanel1.changeGUISize(GUISizeHelper.chatFont);

        jSplitPane1.setDividerSize(GUISizeHelper.dividerBarSize);
        jSplitPane2.setDividerSize(GUISizeHelper.dividerBarSize);
        jScrollPane1.getVerticalScrollBar().setPreferredSize(new Dimension(GUISizeHelper.scrollBarSize, 0));
        jScrollPane1.getHorizontalScrollBar().setPreferredSize(new Dimension(0, GUISizeHelper.scrollBarSize));
        jScrollPane2.getVerticalScrollBar().setPreferredSize(new Dimension(GUISizeHelper.scrollBarSize, 0));
        jScrollPane2.getHorizontalScrollBar().setPreferredSize(new Dimension(0, GUISizeHelper.scrollBarSize));

        // Keep Swing minimumSize compact so high GUI scales never force TournamentPane wider than the screen;
        // actual divider bounds are enforced dynamically via clampHorizontalDivider / clampVerticalDivider.
        jScrollPane1.setMinimumSize(new Dimension(0, 72));
        jScrollPane2.setMinimumSize(new Dimension(0, 96));
        jSplitPane1.setMinimumSize(new Dimension(240, 180));
        chatPanel1.setMinimumSize(new Dimension(160, 0));

        actionButtonColumn1.changeGUISize();

        float newScale = GUISizeHelper.dialogGuiScale;
        if (appliedGuiScale > 0f && Float.compare(newScale, appliedGuiScale) != 0) {
            float scaleRatio = newScale / appliedGuiScale;
            rescaleTableColumns(tablePlayers, MIN_COLUMNS_WIDTH_PLAYERS, scaleRatio, false);
            rescaleTableColumns(tableMatches, MIN_COLUMNS_WIDTH_MATCHES, scaleRatio, true);

            if (jSplitPane1.getHeight() > 0) {
                if (!restoredSavedVerticalDivider && !userAdjustedVerticalDivider && playersModel.getRowCount() > 0) {
                    setVerticalDividerProgrammatically(calculateAutoPlayersDivider(playersModel.getRowCount(), jSplitPane1.getHeight()));
                } else if (jSplitPane1.getDividerLocation() > 0) {
                    int scaledDiv = Math.round(jSplitPane1.getDividerLocation() * scaleRatio);
                    setVerticalDividerProgrammatically(clampVerticalDivider(scaledDiv, jSplitPane1.getHeight()));
                }
            }
            if (jSplitPane2.getWidth() > 0) {
                int currentH = jSplitPane2.getDividerLocation();
                int clampedH = clampHorizontalDivider(currentH, jSplitPane2.getWidth());
                if (clampedH != currentH) {
                    setHorizontalDividerProgrammatically(clampedH);
                }
            }
            appliedGuiScale = newScale;
        } else {
            applyTableColumnConstraints(tablePlayers, MIN_COLUMNS_WIDTH_PLAYERS, false);
            applyTableColumnConstraints(tableMatches, MIN_COLUMNS_WIDTH_MATCHES, true);
        }

        invalidateGroupLayout(actionPanel);
        invalidateGroupLayout(this);
        revalidate();
        repaint();
    }

    private static void invalidateGroupLayout(java.awt.Container container) {
        if (container.getLayout() instanceof LayoutManager2) {
            ((LayoutManager2) container.getLayout()).invalidateLayout(container);
        }
        container.invalidate();
    }

    private static int[] scaleColumnWidths(int[] baseWidths) {
        int[] scaled = new int[baseWidths.length];
        for (int i = 0; i < baseWidths.length; i++) {
            scaled[i] = GUISizeHelper.dialogGuiScaleSize(baseWidths[i]);
        }
        return scaled;
    }

    private static void applyTableColumnConstraints(JTable table, int[] minWidths, boolean boundCompactColumns) {
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            int modelIndex = column.getModelIndex();
            if (modelIndex >= 0 && modelIndex < minWidths.length) {
                int minWidth = GUISizeHelper.dialogGuiScaleSize(minWidths[modelIndex]);
                column.setMinWidth(minWidth);
                if (boundCompactColumns) {
                    applyMatchesColumnMaxWidth(column, modelIndex, minWidth);
                }
                if (column.getPreferredWidth() < minWidth) {
                    column.setPreferredWidth(minWidth);
                }
            }
        }
    }

    private static void rescaleTableColumns(JTable table, int[] minWidths, float scaleRatio, boolean boundCompactColumns) {
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            int modelIndex = column.getModelIndex();
            int minWidth = (modelIndex >= 0 && modelIndex < minWidths.length)
                    ? GUISizeHelper.dialogGuiScaleSize(minWidths[modelIndex])
                    : 20;
            column.setMinWidth(minWidth);
            int scaledPref = Math.max(minWidth, Math.round(column.getPreferredWidth() * scaleRatio));
            if (boundCompactColumns) {
                int maxWidth = applyMatchesColumnMaxWidth(column, modelIndex, minWidth);
                if (maxWidth > 0 && scaledPref > maxWidth) {
                    scaledPref = maxWidth;
                }
            }
            column.setPreferredWidth(scaledPref);
        }
    }

    private static int applyMatchesColumnMaxWidth(TableColumn column, int modelIndex, int minWidth) {
        if (modelIndex == TournamentMatchesTableModel.ROUND_COLUMN) {
            int maxWidth = Math.max(minWidth, GUISizeHelper.dialogGuiScaleSize(MAX_ROUND_COL_WIDTH));
            column.setMaxWidth(maxWidth);
            return maxWidth;
        }
        if (modelIndex == TournamentMatchesTableModel.ACTION_COLUMN) {
            int maxWidth = Math.max(minWidth, GUISizeHelper.dialogGuiScaleSize(MAX_ACTION_COL_WIDTH));
            column.setMaxWidth(maxWidth);
            return maxWidth;
        }
        return -1;
    }

    private int getMinTablesPaneWidth() {
        return GUISizeHelper.dialogGuiScaleSize(BASE_MIN_TABLES_WIDTH);
    }

    private int getMinChatPaneWidth() {
        return GUISizeHelper.dialogGuiScaleSize(BASE_MIN_CHAT_WIDTH);
    }

    private int getMinPlayersPaneHeight() {
        int headerHeight = Math.max(GUISizeHelper.tableHeaderHeight, getTableHeaderHeight(tablePlayers));
        return Math.max(
                GUISizeHelper.dialogGuiScaleSize(BASE_MIN_PLAYERS_HEIGHT),
                headerHeight + GUISizeHelper.tableRowHeight * MIN_AUTO_PLAYER_ROWS + GUISizeHelper.dialogGuiScaleSize(8)
        );
    }

    private int getMinMatchesPaneHeight() {
        return GUISizeHelper.dialogGuiScaleSize(BASE_MIN_MATCHES_HEIGHT);
    }

    private static int getTableHeaderHeight(JTable table) {
        if (table.getTableHeader() != null) {
            int pref = table.getTableHeader().getPreferredSize().height;
            if (pref > 0) {
                return pref;
            }
        }
        return GUISizeHelper.tableHeaderHeight;
    }

    private int calculateAutoPlayersDivider(int playerCount, int splitHeight) {
        int visibleRows = Math.max(MIN_AUTO_PLAYER_ROWS, Math.min(MAX_AUTO_PLAYER_ROWS, playerCount));
        Insets spInsets = jScrollPane1.getInsets();
        int borderHeight = spInsets != null ? spInsets.top + spInsets.bottom : 0;
        int extraPadding = Math.max(borderHeight, GUISizeHelper.dialogGuiScaleSize(6)) + GUISizeHelper.dialogGuiScaleSize(6);
        int desired = getTableHeaderHeight(tablePlayers) + visibleRows * tablePlayers.getRowHeight() + extraPadding;
        return clampVerticalDivider(desired, splitHeight);
    }

    private int clampVerticalDivider(int desired, int splitHeight) {
        int minTop = getMinPlayersPaneHeight();
        int maxTop = Math.max(minTop, splitHeight - jSplitPane1.getDividerSize() - getMinMatchesPaneHeight());
        return Math.max(minTop, Math.min(desired, maxTop));
    }

    private int clampHorizontalDivider(int desired, int splitWidth) {
        int minLeft = Math.min(getMinTablesPaneWidth(), Math.max(200, splitWidth / 2));
        int minRight = Math.min(getMinChatPaneWidth(), Math.max(150, splitWidth / 4));
        int maxLeft = Math.max(minLeft, splitWidth - jSplitPane2.getDividerSize() - minRight);
        return Math.max(minLeft, Math.min(desired, maxLeft));
    }

    private void setVerticalDividerProgrammatically(int location) {
        updatingVerticalDivider = true;
        try {
            jSplitPane1.setDividerLocation(location);
        } finally {
            updatingVerticalDivider = false;
        }
    }

    private void setHorizontalDividerProgrammatically(int location) {
        updatingHorizontalDivider = true;
        try {
            jSplitPane2.setDividerLocation(location);
        } finally {
            updatingHorizontalDivider = false;
        }
    }

    private static int parsePositiveInt(String value) {
        if (value == null || value.trim().isEmpty()) {
            return -1;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? parsed : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private void saveDividerLocations() {
        JDesktopPane desktop = MageFrame.getDesktop();
        if (desktop != null) {
            Rectangle rec = desktop.getBounds();
            if (rec != null && rec.width > 0 && rec.height > 0) {
                String sb = Double.toString(rec.getWidth()) + 'x' + rec.getHeight();
                PreferencesDialog.saveValue(KEY_MAGE_PANEL_LAST_SIZE, sb);
            }
        }
        if ((userAdjustedVerticalDivider || restoredSavedVerticalDivider) && jSplitPane1.getDividerLocation() > 0) {
            PreferencesDialog.saveValue(KEY_TOURNAMENT_DIVIDER_LOCATION_1, Integer.toString(jSplitPane1.getDividerLocation()));
        }
        if ((userAdjustedHorizontalDivider || restoredSavedHorizontalDivider) && jSplitPane2.getDividerLocation() > 0) {
            PreferencesDialog.saveValue(KEY_TOURNAMENT_DIVIDER_LOCATION_2, Integer.toString(jSplitPane2.getDividerLocation()));
        }
    }

    private void loadSavedDividerLocations() {
        JDesktopPane desktop = MageFrame.getDesktop();
        if (desktop == null) {
            return;
        }
        Rectangle rec = desktop.getBounds();
        if (rec == null || rec.width <= 0 || rec.height <= 0) {
            return;
        }
        String size = PreferencesDialog.getCachedValue(KEY_MAGE_PANEL_LAST_SIZE, null);
        String currentBounds = Double.toString(rec.getWidth()) + 'x' + rec.getHeight();
        // use divider positions only if screen size is the same as when the settings were saved
        if (size == null || !size.equals(currentBounds)) {
            return;
        }
        int saved1 = parsePositiveInt(PreferencesDialog.getCachedValue(KEY_TOURNAMENT_DIVIDER_LOCATION_1, null));
        if (saved1 > 0) {
            restoredSavedVerticalDivider = true;
            savedVerticalDivider = saved1;
            pendingSavedVerticalDividerApply = true;
        }
        int saved2 = parsePositiveInt(PreferencesDialog.getCachedValue(KEY_TOURNAMENT_DIVIDER_LOCATION_2, null));
        if (saved2 > 0) {
            restoredSavedHorizontalDivider = true;
            savedHorizontalDivider = saved2;
            pendingSavedHorizontalDividerApply = true;
        }
    }

    public synchronized void showTournament(UUID tournamentId) {
        this.tournamentId = tournamentId;
        Optional<UUID> chatRoomId = SessionHandler.getTournamentChatId(tournamentId);
        if (SessionHandler.joinTournament(tournamentId) && chatRoomId.isPresent()) {
            this.chatPanel1.connect(chatRoomId.get());
            startTasks();
            this.setVisible(true);
            this.repaint();
        } else {
            hideTournament();
        }
    }

    public UUID getTournamentId() {
        return tournamentId;
    }

    public void hideTournament() {
        if (closed) {
            return;
        }
        closed = true;

        stopTasks();
        this.saveDividerLocations();
        if (tablePlayers.getColumnModel().getColumnCount() > 0 && tablePlayers.getWidth() > 0) {
            TableUtil.saveColumnWidthAndOrderToPrefs(tablePlayers, KEY_TOURNAMENT_PLAYER_COLUMNS_WIDTH, KEY_TOURNAMENT_PLAYER_COLUMNS_ORDER);
        }
        if (tableMatches.getColumnModel().getColumnCount() > 0 && tableMatches.getWidth() > 0) {
            TableUtil.saveColumnWidthAndOrderToPrefs(tableMatches, KEY_TOURNAMENT_MATCH_COLUMNS_WIDTH, KEY_TOURNAMENT_MATCH_COLUMNS_ORDER);
        }
        if (this.chatPanel1 != null) {
            this.chatPanel1.cleanUp();
        }

        Component c = this.getParent();
        while (c != null && !(c instanceof TournamentPane)) {
            c = c.getParent();
        }
        if (c != null) {
            ((TournamentPane) c).removeTournament();
        }
    }

    String getActiveServerAddress() {
        return UserListUiHelper.getCurrentServerAddress();
    }

    String getActiveUserName() {
        return UserListUiHelper.getCurrentUserName();
    }

    void openUserListsDialog() {
        UserListUiHelper.openUserListsDialog();
    }

    JPopupMenu createPlayerContextMenuForModelRow(int modelRow) {
        TournamentPlayerView player = playersModel.getPlayer(modelRow);
        if (player == null) {
            return null;
        }
        return UserListUiHelper.createPlayerContextMenu(
                this,
                getActiveServerAddress(),
                getActiveUserName(),
                player.getName(),
                this::onUserListsChanged,
                this::openUserListsDialog
        );
    }

    private UserListUiHelper.UserRelation getPlayerRelation(TournamentPlayerView player) {
        if (player == null) {
            return UserListUiHelper.UserRelation.NONE;
        }
        return UserListUiHelper.getRelation(getActiveServerAddress(), getActiveUserName(), player.getName());
    }

    private UserListUiHelper.TableUsersRelation getMatchRelation(TournamentGameView game) {
        if (game == null) {
            return UserListUiHelper.TableUsersRelation.EMPTY;
        }
        return UserListUiHelper.getMatchPlayersRelation(
                game.getPlayers(),
                playersModel.getPlayerNames(),
                getActiveServerAddress(),
                getActiveUserName()
        );
    }

    public void update(TournamentView tournament) {
        if (closed || tournament == null) {
            return;
        }
        if (!firstInitDone) {
            Component c = this.getParent();
            while (c != null && !(c instanceof TournamentPane)) {
                c = c.getParent();
            }
            if (c != null) {
                ((TournamentPane) c).setTitle("Tournament [" + tournament.getTournamentName() + ']');
            }
            setFieldTextAndTooltip(txtName, tournament.getTournamentName());
            setFieldTextAndTooltip(txtType, tournament.getTournamentType());
            Date startTime = tournament.getStartTime();
            setFieldTextAndTooltip(txtStartTime, startTime != null ? df.format(startTime) : "");
            setFieldTextAndTooltip(txtEndTime, "running...");

            firstInitDone = true;
        }
        String stateText = buildTournamentStateText(tournament);
        setFieldTextAndTooltip(txtTournamentState, stateText);

        if (txtEndTime != null && "running...".equals(txtEndTime.getText()) && tournament.getEndTime() != null) {
            setFieldTextAndTooltip(txtEndTime, df.format(tournament.getEndTime()));
        }

        int selectedPlayerRow = tablePlayers.getSelectedRow();
        boolean playersChanged = playersModel.loadData(tournament);
        if (playersChanged) {
            tablePlayers.repaint();
            if (selectedPlayerRow >= 0 && selectedPlayerRow < tablePlayers.getRowCount()) {
                tablePlayers.getSelectionModel().setSelectionInterval(selectedPlayerRow, selectedPlayerRow);
            }
        }

        int selectedMatchRow = tableMatches.getSelectedRow();
        boolean matchesChanged = matchesModel.loadData(tournament);
        if (matchesChanged) {
            tableMatches.repaint();
            if (selectedMatchRow >= 0 && selectedMatchRow < tableMatches.getRowCount()) {
                tableMatches.getSelectionModel().setSelectionInterval(selectedMatchRow, selectedMatchRow);
            }
        }

        if (!restoredSavedVerticalDivider && !userAdjustedVerticalDivider
                && playersModel.getRowCount() != lastAutoFitPlayerRows
                && jSplitPane1.getHeight() > 0) {
            lastAutoFitPlayerRows = playersModel.getRowCount();
            setVerticalDividerProgrammatically(calculateAutoPlayersDivider(lastAutoFitPlayerRows, jSplitPane1.getHeight()));
        }

        // Show Quit Tournament only while the local player is still active in a running tournament
        boolean showQuit = false;
        String currentUserName = getActiveUserName();
        if (tournament.getEndTime() == null && currentUserName != null && !currentUserName.isEmpty()) {
            for (TournamentPlayerView player : tournament.getPlayers()) {
                if (currentUserName.equals(player.getName())) {
                    showQuit = !player.hasQuit();
                    break;
                }
            }
        }
        if (btnQuitTournament.isVisible() != showQuit) {
            btnQuitTournament.setVisible(showQuit);
        }
    }

    static String buildTournamentStateText(TournamentView tournament) {
        String state = tournament.getTournamentState() != null ? tournament.getTournamentState() : "";
        StringBuilder sb = new StringBuilder(state);
        Date stepStart = tournament.getStepStartTime();
        Date serverTime = tournament.getServerTime();
        switch (state) {
            case "Constructing":
                String timeLeft = "";
                if (stepStart != null && serverTime != null) {
                    long elapsedSec = (serverTime.getTime() - stepStart.getTime()) / 1000L;
                    long remainingSec = Math.max(0L, tournament.getConstructionTime() - elapsedSec);
                    timeLeft = Format.getDuration(remainingSec);
                }
                sb.append(" (").append(timeLeft).append(')');
                break;
            case "Dueling":
            case "Drafting":
                String usedTime = "";
                if (stepStart != null && serverTime != null) {
                    long elapsedSec = Math.max(0L, (serverTime.getTime() - stepStart.getTime()) / 1000L);
                    usedTime = Format.getDuration(elapsedSec);
                }
                sb.append(" (").append(usedTime).append(')');
                break;
            default:
                break;
        }
        String runningInfo = tournament.getRunningInfo();
        if (runningInfo != null && !runningInfo.isEmpty()) {
            sb.append(", ").append(runningInfo);
        }
        return sb.toString();
    }

    private static void setFieldTextAndTooltip(JTextField field, String text) {
        String safeText = text != null ? text : "";
        if (!safeText.equals(field.getText())) {
            field.setText(safeText);
        }
        field.setToolTipText(safeText.isEmpty() ? null : safeText);
    }

    public void startTasks() {
        if (SessionHandler.getSession() != null) {
            if (updateTask == null || updateTask.isDone()) {
                updateTask = new UpdateTournamentTask(tournamentId, this);
                updateTask.execute();
            }
        }
    }

    public void stopTasks() {
        if (updateTask != null) {
            updateTask.cancel(true);
        }
    }

    JTable getPlayersTable() {
        return tablePlayers;
    }

    JTable getMatchesTable() {
        return tableMatches;
    }

    JSplitPane getPlayersMatchesSplitPane() {
        return jSplitPane1;
    }

    JSplitPane getMainSplitPane() {
        return jSplitPane2;
    }

    ChatPanelBasic getChatPanel() {
        return chatPanel1;
    }

    JButton getQuitTournamentButton() {
        return btnQuitTournament;
    }

    JButton getCloseWindowButton() {
        return btnCloseWindow;
    }

    JTextField getNameField() {
        return txtName;
    }

    JTextField getTypeField() {
        return txtType;
    }

    JTextField getStateField() {
        return txtTournamentState;
    }

    JTextField getStartTimeField() {
        return txtStartTime;
    }

    JTextField getEndTimeField() {
        return txtEndTime;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        actionPanel = new javax.swing.JPanel();
        txtName = new javax.swing.JTextField();
        txtType = new javax.swing.JTextField();
        txtStartTime = new javax.swing.JTextField();
        txtEndTime = new javax.swing.JTextField();
        txtTournamentState = new javax.swing.JTextField();
        btnQuitTournament = new javax.swing.JButton();
        btnCloseWindow = new javax.swing.JButton();
        lblName = new javax.swing.JLabel();
        lblType = new javax.swing.JLabel();
        lblState = new javax.swing.JLabel();
        lblStartTime = new javax.swing.JLabel();
        lblEndTime = new javax.swing.JLabel();
        jSplitPane2 = new javax.swing.JSplitPane();
        jSplitPane1 = new javax.swing.JSplitPane();
        jScrollPane1 = new javax.swing.JScrollPane();
        tablePlayers = new MageTable(playersTableInfo);
        jScrollPane2 = new javax.swing.JScrollPane();
        tableMatches = new MageTable(matchesTableInfo);
        chatPanel1 = new mage.client.chat.ChatPanelBasic();

        setPreferredSize(new java.awt.Dimension(960, 600));

        txtName.setEditable(false);
        txtName.setHorizontalAlignment(javax.swing.JTextField.LEFT);
        txtName.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        txtName.setFocusable(false);
        txtName.setOpaque(false);
        txtName.setRequestFocusEnabled(false);

        txtType.setEditable(false);
        txtType.setHorizontalAlignment(javax.swing.JTextField.LEFT);
        txtType.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        txtType.setFocusable(false);
        txtType.setOpaque(false);
        txtType.setRequestFocusEnabled(false);

        txtStartTime.setEditable(false);
        txtStartTime.setHorizontalAlignment(javax.swing.JTextField.LEFT);
        txtStartTime.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        txtStartTime.setFocusable(false);
        txtStartTime.setOpaque(false);
        txtStartTime.setRequestFocusEnabled(false);

        txtEndTime.setEditable(false);
        txtEndTime.setHorizontalAlignment(javax.swing.JTextField.LEFT);
        txtEndTime.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        txtEndTime.setFocusable(false);
        txtEndTime.setOpaque(false);
        txtEndTime.setRequestFocusEnabled(false);

        txtTournamentState.setEditable(false);
        txtTournamentState.setHorizontalAlignment(javax.swing.JTextField.LEFT);
        txtTournamentState.setBorder(javax.swing.BorderFactory.createEtchedBorder());
        txtTournamentState.setFocusable(false);
        txtTournamentState.setOpaque(false);
        txtTournamentState.setRequestFocusEnabled(false);

        btnQuitTournament.setText("Quit Tournament");
        btnQuitTournament.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        btnQuitTournament.addActionListener(evt -> btnQuitTournamentActionPerformed(evt));

        btnCloseWindow.setText("Close Window");
        btnCloseWindow.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
        btnCloseWindow.addActionListener(evt -> btnCloseWindowActionPerformed(evt));

        lblName.setText("Name:");

        lblType.setText("Type:");

        lblState.setText("State:");

        lblStartTime.setText("Start time:");

        lblEndTime.setText("End time:");

        javax.swing.GroupLayout actionPanelLayout = new javax.swing.GroupLayout(actionPanel);
        actionPanel.setLayout(actionPanelLayout);
        actionPanelLayout.setHorizontalGroup(
                actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(actionPanelLayout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(lblName)
                                        .addComponent(txtName, 0, 280, Short.MAX_VALUE)
                                        .addComponent(lblState)
                                        .addComponent(txtTournamentState, 0, 280, Short.MAX_VALUE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(lblType)
                                        .addComponent(txtType, 0, 440, Short.MAX_VALUE)
                                        .addGroup(actionPanelLayout.createSequentialGroup()
                                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                        .addComponent(lblStartTime)
                                                        .addComponent(txtStartTime, 0, 215, Short.MAX_VALUE))
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                        .addComponent(lblEndTime)
                                                        .addComponent(txtEndTime, 0, 215, Short.MAX_VALUE))))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(btnQuitTournament, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(btnCloseWindow, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                .addContainerGap())
        );
        actionPanelLayout.setVerticalGroup(
                actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(actionPanelLayout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(lblName)
                                        .addComponent(lblType))
                                .addGap(2, 2, 2)
                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(btnQuitTournament))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(lblState)
                                        .addComponent(lblStartTime)
                                        .addComponent(lblEndTime))
                                .addGap(2, 2, 2)
                                .addGroup(actionPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(txtTournamentState, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtStartTime, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtEndTime, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(btnCloseWindow))
                                .addContainerGap())
        );

        jSplitPane2.setResizeWeight(0.72);

        jSplitPane1.setDividerLocation(200);
        jSplitPane1.setOrientation(javax.swing.JSplitPane.VERTICAL_SPLIT);
        jSplitPane1.setResizeWeight(0.45);

        jScrollPane1.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        jScrollPane1.setPreferredSize(new java.awt.Dimension(600, 180));

        tablePlayers.setModel(this.playersModel);
        jScrollPane1.setViewportView(tablePlayers);

        jSplitPane1.setTopComponent(jScrollPane1);

        jScrollPane2.setPreferredSize(new java.awt.Dimension(600, 220));

        tableMatches.setModel(matchesModel);
        jScrollPane2.setViewportView(tableMatches);

        jSplitPane1.setBottomComponent(jScrollPane2);

        jSplitPane2.setLeftComponent(jSplitPane1);
        jSplitPane2.setRightComponent(chatPanel1);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(actionPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jSplitPane2)
                                .addContainerGap())
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(actionPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jSplitPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 470, Short.MAX_VALUE)
                                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnCloseWindowActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseWindowActionPerformed
        hideTournament();
    }//GEN-LAST:event_btnCloseWindowActionPerformed

    private void btnQuitTournamentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnQuitTournamentActionPerformed
        UserRequestMessage message = new UserRequestMessage("Confirm quit tournament", "Are you sure you want to quit the tournament?");
        message.setButton1("No", null);
        message.setButton2("Yes", PlayerAction.CLIENT_QUIT_TOURNAMENT);
        message.setTournamentId(tournamentId);
        MageFrame.getInstance().showUserRequestDialog(message);
    }//GEN-LAST:event_btnQuitTournamentActionPerformed

    private static class CenteredCellRenderer extends DefaultTableCellRenderer {

        CenteredCellRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }
    }

    private static class TournamentCountryCellRenderer extends DefaultTableCellRenderer {

        TournamentCountryCellRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
            label.setText("");
            String flagCode = value != null ? value.toString() : "";
            if (flagCode.isEmpty()) {
                flagCode = "world";
            }
            label.setToolTipText(CountryUtil.getCountryName(flagCode));
            label.setIcon(CountryUtil.getCountryFlagIcon(flagCode));
            return label;
        }
    }

    private static class TournamentActionButtonColumn extends TablesButtonColumn {

        TournamentActionButtonColumn(JTable table, Action action, int column) {
            super(table, action, column);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            if (value == null || value.toString().isEmpty()) {
                return table.getDefaultRenderer(String.class)
                        .getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
            }
            return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel actionPanel;
    private javax.swing.JButton btnCloseWindow;
    private javax.swing.JButton btnQuitTournament;
    private mage.client.chat.ChatPanelBasic chatPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JSplitPane jSplitPane2;
    private javax.swing.JLabel lblEndTime;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblStartTime;
    private javax.swing.JLabel lblState;
    private javax.swing.JLabel lblType;
    private javax.swing.JTable tableMatches;
    private javax.swing.JTable tablePlayers;
    private javax.swing.JTextField txtEndTime;
    private javax.swing.JTextField txtName;
    private javax.swing.JTextField txtStartTime;
    private javax.swing.JTextField txtTournamentState;
    private javax.swing.JTextField txtType;
    // End of variables declaration//GEN-END:variables

}

class TournamentPlayersTableModel extends AbstractTableModel implements TableModelWithTooltip {

    private final String[] columnNames = new String[]{"Loc", "Player Name", "State", "Points", "Results", "History"};
    private final Function<TournamentPlayerView, UserListUiHelper.UserRelation> playerRelationResolver;
    private TournamentPlayerView[] players = new TournamentPlayerView[0];
    private List<String> playerNames = Collections.emptyList();
    private boolean loadedOnce = false;

    TournamentPlayersTableModel() {
        this(null);
    }

    TournamentPlayersTableModel(Function<TournamentPlayerView, UserListUiHelper.UserRelation> playerRelationResolver) {
        this.playerRelationResolver = playerRelationResolver;
    }

    public boolean loadData(TournamentView tournament) {
        TournamentPlayerView[] newPlayers = tournament.getPlayers().toArray(new TournamentPlayerView[0]);
        boolean changed = !loadedOnce || !playersEqual(players, newPlayers);
        players = newPlayers;
        List<String> names = new ArrayList<>(newPlayers.length);
        for (TournamentPlayerView player : newPlayers) {
            if (player != null && player.getName() != null && !player.getName().isEmpty()) {
                names.add(player.getName());
            }
        }
        playerNames = names.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(names);
        loadedOnce = true;
        if (changed) {
            this.fireTableDataChanged();
        }
        return changed;
    }

    public Collection<String> getPlayerNames() {
        return playerNames;
    }

    private static boolean playersEqual(TournamentPlayerView[] a, TournamentPlayerView[] b) {
        if (a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            TournamentPlayerView p1 = a[i];
            TournamentPlayerView p2 = b[i];
            if (!Objects.equals(p1.getFlagName(), p2.getFlagName())
                    || !Objects.equals(p1.getName(), p2.getName())
                    || !Objects.equals(p1.getState(), p2.getState())
                    || p1.getPoints() != p2.getPoints()
                    || !Objects.equals(p1.getResults(), p2.getResults())
                    || !Objects.equals(p1.getHistory(), p2.getHistory())
                    || p1.hasQuit() != p2.hasQuit()) {
                return false;
            }
        }
        return true;
    }

    public TournamentPlayerView getPlayer(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= players.length) {
            return null;
        }
        return players[rowIndex];
    }

    @Override
    public int getRowCount() {
        return players.length;
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        if (rowIndex < 0 || rowIndex >= players.length) {
            return "";
        }
        TournamentPlayerView player = players[rowIndex];
        switch (columnIndex) {
            case TournamentPanel.PLAYERS_COL_LOC:
                return player.getFlagName();
            case TournamentPanel.PLAYERS_COL_NAME:
                return player.getName();
            case TournamentPanel.PLAYERS_COL_STATE:
                return player.getState();
            case TournamentPanel.PLAYERS_COL_POINTS:
                return player.getPoints();
            case TournamentPanel.PLAYERS_COL_RESULTS:
                return player.getResults();
            case TournamentPanel.PLAYERS_COL_HISTORY:
                return player.getHistory();
            default:
                return "";
        }
    }

    @Override
    public String getTooltipAt(int rowIndex, int columnIndex) {
        if (rowIndex < 0 || rowIndex >= players.length) {
            return null;
        }
        TournamentPlayerView player = players[rowIndex];
        UserListUiHelper.UserRelation relation = playerRelationResolver != null
                ? playerRelationResolver.apply(player)
                : UserListUiHelper.UserRelation.NONE;
        switch (columnIndex) {
            case TournamentPanel.PLAYERS_COL_LOC:
                String flagCode = player.getFlagName();
                if (flagCode == null || flagCode.isEmpty()) {
                    flagCode = "world";
                }
                String countryName = CountryUtil.getCountryName(flagCode);
                return UserListUiHelper.formatUserTooltip(countryName == null ? "Unknown" : countryName, relation);
            case TournamentPanel.PLAYERS_COL_NAME:
                String playerName = nonEmptyOrNull(player.getName());
                return playerName != null ? UserListUiHelper.formatUserTooltip(playerName, relation) : null;
            case TournamentPanel.PLAYERS_COL_STATE:
                return nonEmptyOrNull(player.getState());
            case TournamentPanel.PLAYERS_COL_POINTS:
                return "Points: " + player.getPoints();
            case TournamentPanel.PLAYERS_COL_RESULTS:
                return nonEmptyOrNull(player.getResults());
            case TournamentPanel.PLAYERS_COL_HISTORY:
                return nonEmptyOrNull(player.getHistory());
            default:
                return null;
        }
    }

    private static String nonEmptyOrNull(String value) {
        return (value != null && !value.isEmpty()) ? value : null;
    }

    @Override
    public String getColumnName(int columnIndex) {
        if (columnIndex >= 0 && columnIndex < getColumnCount()) {
            return columnNames[columnIndex];
        }
        return "";
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        switch (columnIndex) {
            case TournamentPanel.PLAYERS_COL_LOC:
                return Icon.class;
            case TournamentPanel.PLAYERS_COL_POINTS:
                return Integer.class;
            default:
                return String.class;
        }
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

}

class UpdateTournamentTask extends SwingWorker<Void, TournamentView> {

    private final UUID tournamentId;
    private final TournamentPanel panel;

    private static final Logger logger = Logger.getLogger(UpdateTournamentTask.class);

    UpdateTournamentTask(UUID tournamentId, TournamentPanel panel) {
        this.tournamentId = tournamentId;
        this.panel = panel;
    }

    @Override
    protected Void doInBackground() throws Exception {
        while (!isCancelled()) {
            TournamentView view = SessionHandler.getTournament(tournamentId);
            if (view != null) {
                this.publish(view);
            }
            TimeUnit.SECONDS.sleep(2);
        }
        return null;
    }

    @Override
    protected void process(List<TournamentView> view) {
        if (view != null && !view.isEmpty()) {
            panel.update(view.get(view.size() - 1));
        }
    }

    @Override
    protected void done() {
        try {
            get();
        } catch (InterruptedException | ExecutionException ex) {
            logger.fatal("Update Tournament Task error", ex);
        } catch (CancellationException ex) {
        }
    }

}
