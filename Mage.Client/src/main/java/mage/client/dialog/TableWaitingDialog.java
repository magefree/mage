package mage.client.dialog;

import mage.client.MageFrame;
import mage.client.SessionHandler;
import mage.client.chat.ChatPanelBasic;
import mage.client.components.MageComponents;
import mage.client.components.tray.MageTray;
import mage.client.util.GUISizeHelper;
import mage.client.util.SettingsManager;
import mage.client.util.audio.AudioManager;
import mage.client.util.gui.GuiDisplayUtil;
import mage.client.util.gui.TableUtil;
import mage.client.util.gui.UserListUiHelper;
import mage.client.util.gui.countryBox.CountryUtil;
import mage.components.table.MageTable;
import mage.components.table.TableInfo;
import mage.components.table.TableModelWithTooltip;
import mage.players.PlayerType;
import mage.remote.Session;
import mage.view.SeatView;
import mage.view.TableView;
import org.apache.log4j.Logger;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPopupMenu;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.Point;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_COLUMNS_ORDER;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_COLUMNS_WIDTH;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_DIVIDER_LOCATION;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_HEIGHT;
import static mage.client.dialog.PreferencesDialog.KEY_TABLE_WAITING_WIDTH;

/**
 * App GUI: waiting other players before join to a table
 * <p>
 * Do not use modal/callback, send direct commands to server
 *
 * @author JayDi85
 */
public class TableWaitingDialog extends MageDialog {

    private static final Logger LOGGER = Logger.getLogger(TableWaitingDialog.class);

    static final String BASE_TITLE = "Waiting for players";

    static final int COLUMN_SEAT = 0;
    static final int COLUMN_LOC = 1;
    static final int COLUMN_PLAYER_NAME = 2;
    static final int COLUMN_RATING = 3;
    static final int COLUMN_PLAYER_TYPE = 4;
    static final int COLUMN_HISTORY = 5;

    private static final Dimension BASE_DIALOG_SIZE = new Dimension(780, 460);
    private static final Dimension BASE_DIALOG_MIN_SIZE = new Dimension(540, 360);
    private static final int BASE_MIN_SEATS_HEIGHT = 70;
    private static final int BASE_MIN_CHAT_HEIGHT = 120;
    private static final int MIN_AUTO_SEAT_ROWS = 2;
    private static final int MAX_AUTO_SEAT_ROWS = 8;

    private static final int[] DEFAULT_COLUMNS_WIDTH = {52, 46, 160, 68, 110, 310};
    private static final int[] MIN_COLUMNS_WIDTH = {46, 40, 110, 58, 96, 150};

    private static final TableInfo tableInfo = new TableInfo()
            .addColumn(COLUMN_SEAT, DEFAULT_COLUMNS_WIDTH[COLUMN_SEAT], String.class, "Seat", "Seat number")
            .addColumn(COLUMN_LOC, DEFAULT_COLUMNS_WIDTH[COLUMN_LOC], Icon.class, "Loc", "Player country flag")
            .addColumn(COLUMN_PLAYER_NAME, DEFAULT_COLUMNS_WIDTH[COLUMN_PLAYER_NAME], String.class, "Player Name", "Player name")
            .addColumn(COLUMN_RATING, DEFAULT_COLUMNS_WIDTH[COLUMN_RATING], Integer.class, "Rating", "Player rating for this format")
            .addColumn(COLUMN_PLAYER_TYPE, DEFAULT_COLUMNS_WIDTH[COLUMN_PLAYER_TYPE], String.class, "Player Type", "Human or AI player type")
            .addColumn(COLUMN_HISTORY, DEFAULT_COLUMNS_WIDTH[COLUMN_HISTORY], String.class, "History", "Player match and tournament history");

    private UUID tableId;
    private UUID roomId;
    private boolean isTournament;
    private final TableWaitModel tableWaitModel;
    private UpdateSeatsTask updateTask;

    private boolean tableReadyToStart = false;
    private boolean closed = false;
    private float appliedGuiScale = 0f;

    private boolean restoredSavedDivider = false;
    private boolean pendingSavedDividerApply = false;
    private int savedDividerLocation = -1;
    private boolean userAdjustedDivider = false;
    private boolean updatingDivider = false;
    private int lastAutoFitRowCount = -1;
    private int lastSplitHeight = 0;

    /**
     * Creates new form TableWaitingDialog
     */
    public TableWaitingDialog() {

        tableWaitModel = new TableWaitModel(this::getSeatRelation);

        initComponents();

        btnMoveUp.setToolTipText("Move selected player up one seat");
        btnMoveDown.setToolTipText("Move selected player down one seat");
        btnStart.setToolTipText("Start the match or tournament");
        btnCancel.setToolTipText("Leave the table and close this dialog");

        jTableSeats.createDefaultColumnsFromModel();
        jTableSeats.setFillsViewportHeight(true);
        UserListUiHelper.RowRelationProvider seatRelationProvider = (table, modelRow) ->
                getSeatRelation(tableWaitModel.getSeat(modelRow));
        // Install per-column renderers before column reordering so they survive Nimbus UI updates
        jTableSeats.getColumnModel().getColumn(COLUMN_SEAT).setCellRenderer(
                UserListUiHelper.createHighlightRenderer(new SeatNumberCellRenderer(), seatRelationProvider, false));
        jTableSeats.getColumnModel().getColumn(COLUMN_LOC).setCellRenderer(
                UserListUiHelper.createHighlightRenderer(new SeatCountryCellRenderer(), seatRelationProvider, false));
        jTableSeats.setDefaultRenderer(String.class, UserListUiHelper.createHighlightRenderer(
                jTableSeats.getDefaultRenderer(String.class), seatRelationProvider, false));
        jTableSeats.setDefaultRenderer(Integer.class, UserListUiHelper.createHighlightRenderer(
                jTableSeats.getDefaultRenderer(Integer.class), seatRelationProvider, false));
        TableUtil.setColumnWidthAndOrder(
                jTableSeats,
                scaleColumnWidths(DEFAULT_COLUMNS_WIDTH),
                KEY_TABLE_WAITING_COLUMNS_WIDTH,
                KEY_TABLE_WAITING_COLUMNS_ORDER
        );
        jTableSeats.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        UserListUiHelper.installTableContextMenu(jTableSeats, this::createSeatContextMenuForModelRow);

        jTableSeats.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateMoveButtonsState();
            }
        });

        jSplitPane1.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY, evt -> {
            if (!updatingDivider && lastSplitHeight > 0 && jSplitPane1.getHeight() == lastSplitHeight) {
                userAdjustedDivider = true;
            }
        });
        jSplitPane1.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int splitHeight = jSplitPane1.getHeight();
                if (splitHeight <= 0) {
                    return;
                }
                lastSplitHeight = splitHeight;
                if (pendingSavedDividerApply) {
                    pendingSavedDividerApply = false;
                    setDividerLocationProgrammatically(clampDividerLocation(savedDividerLocation, splitHeight));
                } else if (!restoredSavedDivider && !userAdjustedDivider && tableWaitModel.getRowCount() > 0) {
                    setDividerLocationProgrammatically(calculateAutoDividerLocation(tableWaitModel.getRowCount(), splitHeight));
                } else {
                    int current = jSplitPane1.getDividerLocation();
                    int clamped = clampDividerLocation(current, splitHeight);
                    if (clamped != current) {
                        setDividerLocationProgrammatically(clamped);
                    }
                }
            }
        });

        chatPanel.useExtendedView(ChatPanelBasic.VIEW_MODE.NONE);
        MageFrame.getUI().addButton(MageComponents.TABLE_WAITING_START_BUTTON, btnStart);

        appliedGuiScale = GUISizeHelper.dialogGuiScale;
        restoreDialogSize();
        setGUISize();
    }

    @Override
    public void changeGUISize() {
        super.changeGUISize();
        setGUISize();
    }

    @Override
    public void onUserListsChanged() {
        if (!closed) {
            jTableSeats.repaint();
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

    JPopupMenu createSeatContextMenuForModelRow(int modelRow) {
        SeatView seat = tableWaitModel.getSeat(modelRow);
        if (seat == null || seat.getPlayerId() == null || seat.getPlayerType() != PlayerType.HUMAN) {
            return null;
        }
        return UserListUiHelper.createPlayerContextMenu(
                this,
                getActiveServerAddress(),
                getActiveUserName(),
                seat.getPlayerName(),
                this::onUserListsChanged,
                this::openUserListsDialog
        );
    }

    private UserListUiHelper.UserRelation getSeatRelation(SeatView seat) {
        return UserListUiHelper.getSeatRelation(seat, getActiveServerAddress(), getActiveUserName());
    }

    private void setGUISize() {
        jTableSeats.getTableHeader().setFont(GUISizeHelper.tableFont);
        jTableSeats.setFont(GUISizeHelper.tableFont);
        jTableSeats.setRowHeight(GUISizeHelper.tableRowHeight);

        btnMoveUp.setFont(GUISizeHelper.dialogFont);
        btnMoveDown.setFont(GUISizeHelper.dialogFont);
        btnStart.setFont(GUISizeHelper.dialogFont);
        btnCancel.setFont(GUISizeHelper.dialogFont);

        chatPanel.changeGUISize(GUISizeHelper.chatFont);

        jSplitPane1.setDividerSize(GUISizeHelper.dividerBarSize);
        jScrollPane1.getVerticalScrollBar().setPreferredSize(new Dimension(GUISizeHelper.scrollBarSize, 0));
        jScrollPane1.getHorizontalScrollBar().setPreferredSize(new Dimension(0, GUISizeHelper.scrollBarSize));

        Dimension minDialogSize = getClampedMinDialogSize();
        setMinimumSize(minDialogSize);
        jScrollPane1.setMinimumSize(new Dimension(0, getMinSeatsPaneHeight()));
        chatPanel.setMinimumSize(new Dimension(0, getMinChatPaneHeight()));

        float newScale = GUISizeHelper.dialogGuiScale;
        if (appliedGuiScale > 0f && Float.compare(newScale, appliedGuiScale) != 0) {
            float scaleRatio = newScale / appliedGuiScale;
            rescaleColumns(scaleRatio);

            Dimension currentSize = getSize();
            Dimension targetSize = new Dimension(
                    Math.round(currentSize.width * scaleRatio),
                    Math.round(currentSize.height * scaleRatio)
            );
            setSize(clampDialogSize(targetSize));
            if (isVisible() && getGraphicsConfiguration() != null) {
                Point location = getLocation();
                GuiDisplayUtil.keepComponentInsideScreen(location.x, location.y, this);
            }

            int splitHeight = getEffectiveSplitHeight();
            if (!restoredSavedDivider && !userAdjustedDivider && tableWaitModel.getRowCount() > 0) {
                setDividerLocationProgrammatically(calculateAutoDividerLocation(tableWaitModel.getRowCount(), splitHeight));
            } else if (jSplitPane1.getDividerLocation() > 0) {
                int scaledDivider = Math.round(jSplitPane1.getDividerLocation() * scaleRatio);
                setDividerLocationProgrammatically(clampDividerLocation(scaledDivider, splitHeight));
            }
            appliedGuiScale = newScale;
        } else {
            applyMinimumColumnWidths();
            Dimension currentSize = getSize();
            Dimension clampedSize = clampDialogSize(currentSize);
            if (!clampedSize.equals(currentSize)) {
                setSize(clampedSize);
            }
        }

        Container contentPane = getContentPane();
        if (contentPane.getLayout() instanceof LayoutManager2) {
            ((LayoutManager2) contentPane.getLayout()).invalidateLayout(contentPane);
        }
        contentPane.invalidate();
        revalidate();
        repaint();
    }

    private void restoreDialogSize() {
        int prefWidth = parsePositiveInt(PreferencesDialog.getCachedValue(KEY_TABLE_WAITING_WIDTH, null));
        int prefHeight = parsePositiveInt(PreferencesDialog.getCachedValue(KEY_TABLE_WAITING_HEIGHT, null));
        Dimension targetSize;
        if (prefWidth > 40 && prefHeight > 40) {
            targetSize = new Dimension(prefWidth, prefHeight);
        } else {
            targetSize = GUISizeHelper.dialogGuiScaleSize(BASE_DIALOG_SIZE);
        }
        setSize(clampDialogSize(targetSize));
    }

    private Dimension getClampedMinDialogSize() {
        Dimension minSize = GUISizeHelper.dialogGuiScaleSize(BASE_DIALOG_MIN_SIZE);
        int screenWidth = SettingsManager.instance.getScreenWidth();
        int screenHeight = SettingsManager.instance.getScreenHeight();
        if (screenWidth > 0 && screenHeight > 0) {
            minSize = new Dimension(
                    Math.min(minSize.width, Math.max(320, screenWidth - 40)),
                    Math.min(minSize.height, Math.max(240, screenHeight - 40))
            );
        }
        return minSize;
    }

    private Dimension clampDialogSize(Dimension size) {
        Dimension minSize = getClampedMinDialogSize();
        int width = Math.max(size.width, minSize.width);
        int height = Math.max(size.height, minSize.height);
        int screenWidth = SettingsManager.instance.getScreenWidth();
        int screenHeight = SettingsManager.instance.getScreenHeight();
        if (screenWidth > 0 && screenHeight > 0) {
            width = Math.min(width, Math.max(minSize.width, screenWidth - 40));
            height = Math.min(height, Math.max(minSize.height, screenHeight - 40));
        }
        return new Dimension(width, height);
    }

    private static int[] scaleColumnWidths(int[] baseWidths) {
        int[] scaled = new int[baseWidths.length];
        for (int i = 0; i < baseWidths.length; i++) {
            scaled[i] = GUISizeHelper.dialogGuiScaleSize(baseWidths[i]);
        }
        return scaled;
    }

    private void applyMinimumColumnWidths() {
        for (int i = 0; i < jTableSeats.getColumnModel().getColumnCount(); i++) {
            TableColumn column = jTableSeats.getColumnModel().getColumn(i);
            int modelIndex = column.getModelIndex();
            if (modelIndex >= 0 && modelIndex < MIN_COLUMNS_WIDTH.length) {
                int minWidth = GUISizeHelper.dialogGuiScaleSize(MIN_COLUMNS_WIDTH[modelIndex]);
                column.setMinWidth(minWidth);
                if (column.getPreferredWidth() < minWidth) {
                    column.setPreferredWidth(minWidth);
                }
            }
        }
    }

    private void rescaleColumns(float scaleRatio) {
        for (int i = 0; i < jTableSeats.getColumnModel().getColumnCount(); i++) {
            TableColumn column = jTableSeats.getColumnModel().getColumn(i);
            int modelIndex = column.getModelIndex();
            int minWidth = (modelIndex >= 0 && modelIndex < MIN_COLUMNS_WIDTH.length)
                    ? GUISizeHelper.dialogGuiScaleSize(MIN_COLUMNS_WIDTH[modelIndex])
                    : 20;
            int scaledPref = Math.max(minWidth, Math.round(column.getPreferredWidth() * scaleRatio));
            column.setMinWidth(minWidth);
            column.setPreferredWidth(scaledPref);
        }
    }

    private int getMinSeatsPaneHeight() {
        int headerHeight = Math.max(GUISizeHelper.tableHeaderHeight, getTableHeaderHeight());
        return Math.max(
                GUISizeHelper.dialogGuiScaleSize(BASE_MIN_SEATS_HEIGHT),
                headerHeight + GUISizeHelper.tableRowHeight * 2 + GUISizeHelper.dialogGuiScaleSize(8)
        );
    }

    private int getMinChatPaneHeight() {
        return GUISizeHelper.dialogGuiScaleSize(BASE_MIN_CHAT_HEIGHT);
    }

    private int getTableHeaderHeight() {
        if (jTableSeats.getTableHeader() != null) {
            int pref = jTableSeats.getTableHeader().getPreferredSize().height;
            if (pref > 0) {
                return pref;
            }
        }
        return GUISizeHelper.tableHeaderHeight;
    }

    private int getEffectiveSplitHeight() {
        if (jSplitPane1.getHeight() > 0) {
            return jSplitPane1.getHeight();
        }
        int estimatedChrome = GUISizeHelper.dialogGuiScaleSize(96);
        return Math.max(getMinSeatsPaneHeight() + getMinChatPaneHeight() + jSplitPane1.getDividerSize(),
                getHeight() - estimatedChrome);
    }

    private int calculateAutoDividerLocation(int seatCount, int splitHeight) {
        int visibleRows = Math.max(MIN_AUTO_SEAT_ROWS, Math.min(MAX_AUTO_SEAT_ROWS, seatCount));
        Insets spInsets = jScrollPane1.getInsets();
        int borderHeight = (spInsets != null ? spInsets.top + spInsets.bottom : 0);
        int extraPadding = Math.max(borderHeight, GUISizeHelper.dialogGuiScaleSize(6)) + GUISizeHelper.dialogGuiScaleSize(4);
        int desired = getTableHeaderHeight() + visibleRows * jTableSeats.getRowHeight() + extraPadding;
        return clampDividerLocation(desired, splitHeight);
    }

    private int clampDividerLocation(int desired, int splitHeight) {
        int minTop = getMinSeatsPaneHeight();
        int maxTop = Math.max(minTop, splitHeight - jSplitPane1.getDividerSize() - getMinChatPaneHeight());
        return Math.max(minTop, Math.min(desired, maxTop));
    }

    private void setDividerLocationProgrammatically(int location) {
        updatingDivider = true;
        try {
            jSplitPane1.setDividerLocation(location);
        } finally {
            updatingDivider = false;
        }
    }

    private void restoreDividerLocation() {
        int saved = parsePositiveInt(PreferencesDialog.getCachedValue(KEY_TABLE_WAITING_DIVIDER_LOCATION, null));
        if (saved > 0) {
            restoredSavedDivider = true;
            savedDividerLocation = saved;
            if (jSplitPane1.getHeight() > 0) {
                setDividerLocationProgrammatically(clampDividerLocation(saved, jSplitPane1.getHeight()));
            } else {
                pendingSavedDividerApply = true;
                setDividerLocationProgrammatically(clampDividerLocation(saved, getEffectiveSplitHeight()));
            }
        } else {
            restoredSavedDivider = false;
            pendingSavedDividerApply = false;
            int rows = tableWaitModel.getRowCount() > 0 ? tableWaitModel.getRowCount() : 4;
            setDividerLocationProgrammatically(calculateAutoDividerLocation(rows, getEffectiveSplitHeight()));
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

    void setTableOwner(boolean isOwner) {
        this.btnStart.setVisible(isOwner);
        this.btnMoveUp.setVisible(isOwner);
        this.btnMoveDown.setVisible(isOwner);
    }

    private void updateMoveButtonsState() {
        int row = jTableSeats.getSelectedRow();
        int rowCount = jTableSeats.getRowCount();
        this.btnMoveUp.setEnabled(tableReadyToStart && row > 0 && row < rowCount);
        this.btnMoveDown.setEnabled(tableReadyToStart && row >= 0 && row < rowCount - 1);
    }

    static String buildDialogTitle(TableView table) {
        StringBuilder sb = new StringBuilder(BASE_TITLE);
        String seatsInfo = table.getSeatsInfo();
        if (seatsInfo != null && !seatsInfo.isEmpty()) {
            sb.append(" (").append(seatsInfo).append(')');
        }
        String deckType = table.getDeckType();
        String gameType = table.getGameType();
        boolean hasDeck = deckType != null && !deckType.isEmpty();
        boolean hasGame = gameType != null && !gameType.isEmpty();
        if (hasDeck && hasGame) {
            sb.append(" - ").append(deckType).append(" / ").append(gameType);
        } else if (hasDeck) {
            sb.append(" - ").append(deckType);
        } else if (hasGame) {
            sb.append(" - ").append(gameType);
        }
        return sb.toString();
    }

    public void update(TableView table) {
        if (closed) {
            return;
        }
        try {
            if (table != null) {
                switch (table.getTableState()) {
                    case READY_TO_START:
                        this.tableReadyToStart = true;
                        this.btnStart.setEnabled(true);
                        break;
                    case WAITING:
                        this.tableReadyToStart = false;
                        this.btnStart.setEnabled(false);
                        break;
                    default:
                        doClose();
                        return;
                }
                int row = this.jTableSeats.getSelectedRow();
                String newTitle = buildDialogTitle(table);
                if (!newTitle.equals(getTitle())) {
                    setTitle(newTitle);
                }
                boolean dataChanged = tableWaitModel.loadData(table);
                if (dataChanged) {
                    this.jTableSeats.repaint();
                    if (row >= 0 && row < this.jTableSeats.getRowCount()) {
                        this.jTableSeats.getSelectionModel().setSelectionInterval(row, row);
                    }
                }
                if (!restoredSavedDivider && !userAdjustedDivider && tableWaitModel.getRowCount() != lastAutoFitRowCount) {
                    lastAutoFitRowCount = tableWaitModel.getRowCount();
                    setDividerLocationProgrammatically(calculateAutoDividerLocation(lastAutoFitRowCount, getEffectiveSplitHeight()));
                }
                updateMoveButtonsState();
            } else {
                doClose();
            }
        } catch (Exception ex) {
            LOGGER.error("Error updating table waiting dialog", ex);
            doClose();
        }
    }

    public void showDialog(UUID roomId, UUID tableId, boolean isTournament) {
        Optional<UUID> chatId = SessionHandler.getTableChatId(tableId);
        updateTask = new UpdateSeatsTask(SessionHandler.getSession(), roomId, tableId, this);

        this.roomId = roomId;
        this.tableId = tableId;
        this.isTournament = isTournament;

        setTableOwner(SessionHandler.isTableOwner(roomId, tableId));

        if (chatId.isPresent()) {
            this.chatPanel.connect(chatId.get());
            updateTask.execute();
            this.setModal(false);
            this.makeWindowCentered();
            this.setVisible(true);
            restoreDividerLocation();
        } else {
            doClose();
        }
    }

    public void doClose() {
        if (closed) {
            return;
        }
        closed = true;

        if (updateTask != null) {
            updateTask.cancel(true);
        }

        if (jTableSeats.getColumnModel().getColumnCount() > 0 && jTableSeats.getWidth() > 0) {
            TableUtil.saveColumnWidthAndOrderToPrefs(jTableSeats, KEY_TABLE_WAITING_COLUMNS_WIDTH, KEY_TABLE_WAITING_COLUMNS_ORDER);
        }
        if (getWidth() > 0 && getHeight() > 0) {
            PreferencesDialog.saveValue(KEY_TABLE_WAITING_WIDTH, Integer.toString(getWidth()));
            PreferencesDialog.saveValue(KEY_TABLE_WAITING_HEIGHT, Integer.toString(getHeight()));
        }
        if ((userAdjustedDivider || restoredSavedDivider) && jSplitPane1.getDividerLocation() > 0) {
            GuiDisplayUtil.saveDividerLocationToPrefs(KEY_TABLE_WAITING_DIVIDER_LOCATION, jSplitPane1.getDividerLocation());
        }
        if (MageFrame.getDesktop() != null) {
            GuiDisplayUtil.saveCurrentBoundsToPrefs();
        }

        this.chatPanel.cleanUp();
        MageFrame.getUI().removeButton(MageComponents.TABLE_WAITING_START_BUTTON);
        if (MageFrame.getDesktop() != null) {
            this.removeDialog();
        } else {
            this.setVisible(false);
        }
    }

    JTable getSeatsTable() {
        return jTableSeats;
    }

    JSplitPane getSplitPane() {
        return jSplitPane1;
    }

    ChatPanelBasic getChatPanel() {
        return chatPanel;
    }

    JButton getStartButton() {
        return btnStart;
    }

    JButton getCancelButton() {
        return btnCancel;
    }

    JButton getMoveUpButton() {
        return btnMoveUp;
    }

    JButton getMoveDownButton() {
        return btnMoveDown;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        btnMoveUp = new javax.swing.JButton();
        btnMoveDown = new javax.swing.JButton();
        btnCancel = new javax.swing.JButton();
        btnStart = new javax.swing.JButton();
        jSplitPane1 = new javax.swing.JSplitPane();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTableSeats = new MageTable(tableInfo);
        chatPanel = new mage.client.chat.ChatPanelBasic();

        setResizable(true);
        setTitle("Waiting for players");

        btnMoveUp.setText("Move Up");
        btnMoveUp.setEnabled(false);
        btnMoveUp.addActionListener(evt -> btnMoveUpActionPerformed(evt));

        btnMoveDown.setText("Move Down");
        btnMoveDown.setEnabled(false);
        btnMoveDown.addActionListener(evt -> btnMoveDownActionPerformed(evt));

        btnCancel.setText("Cancel");
        btnCancel.addActionListener(evt -> btnCancelActionPerformed(evt));

        btnStart.setText("Start");
        btnStart.setEnabled(false);
        btnStart.addActionListener(evt -> btnStartActionPerformed(evt));

        jSplitPane1.setDividerLocation(140);
        jSplitPane1.setDividerSize(10);
        jSplitPane1.setOrientation(javax.swing.JSplitPane.VERTICAL_SPLIT);
        jSplitPane1.setResizeWeight(0.0);

        jTableSeats.setModel(tableWaitModel);
        jTableSeats.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        jScrollPane1.setViewportView(jTableSeats);

        jSplitPane1.setTopComponent(jScrollPane1);
        jSplitPane1.setBottomComponent(chatPanel);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(jSplitPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 760, Short.MAX_VALUE)
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(btnMoveUp)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(btnMoveDown)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                .addComponent(btnStart)
                                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(btnCancel)))
                                .addContainerGap())
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jSplitPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 380, Short.MAX_VALUE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(btnMoveUp)
                                        .addComponent(btnMoveDown)
                                        .addComponent(btnStart)
                                        .addComponent(btnCancel))
                                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnStartActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnStartActionPerformed
        if (!isTournament) {
            if (SessionHandler.startMatch(roomId, tableId)) {
                doClose();
            }
        } else if (SessionHandler.startTournament(roomId, tableId)) {
            doClose();
        }
    }//GEN-LAST:event_btnStartActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        try {
            if (!SessionHandler.leaveTable(roomId, tableId)) {
                return; // already started, so leave no more possible
            }
        } catch (Exception e) {
            //swallow exception
            LOGGER.error(e);
        }
        doClose();
    }//GEN-LAST:event_btnCancelActionPerformed

    private void btnMoveDownActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMoveDownActionPerformed
        int row = this.jTableSeats.getSelectedRow();
        if (tableReadyToStart && row >= 0 && row < this.jTableSeats.getRowCount() - 1) {
            SessionHandler.swapSeats(roomId, tableId, row, row + 1);
            this.jTableSeats.getSelectionModel().setSelectionInterval(row + 1, row + 1);
            updateMoveButtonsState();
        }
    }//GEN-LAST:event_btnMoveDownActionPerformed

    private void btnMoveUpActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMoveUpActionPerformed
        int row = this.jTableSeats.getSelectedRow();
        if (tableReadyToStart && row > 0 && row < this.jTableSeats.getRowCount()) {
            SessionHandler.swapSeats(roomId, tableId, row, row - 1);
            this.jTableSeats.getSelectionModel().setSelectionInterval(row - 1, row - 1);
            updateMoveButtonsState();
        }
    }//GEN-LAST:event_btnMoveUpActionPerformed

    private static class SeatNumberCellRenderer extends DefaultTableCellRenderer {

        SeatNumberCellRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }
    }

    private static class SeatCountryCellRenderer extends DefaultTableCellRenderer {

        SeatCountryCellRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, "", isSelected, hasFocus, row, column);
            label.setText("");
            if (value == null) {
                label.setIcon(null);
                label.setToolTipText(null);
                return label;
            }
            String flagCode = value.toString();
            if (flagCode.isEmpty()) {
                flagCode = "world";
            }
            label.setToolTipText(CountryUtil.getCountryName(flagCode));
            label.setIcon(CountryUtil.getCountryFlagIcon(flagCode));
            return label;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnMoveDown;
    private javax.swing.JButton btnMoveUp;
    private javax.swing.JButton btnStart;
    private mage.client.chat.ChatPanelBasic chatPanel;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JTable jTableSeats;
    // End of variables declaration//GEN-END:variables

}

class TableWaitModel extends AbstractTableModel implements TableModelWithTooltip {

    private final String[] columnNames = new String[]{"Seat", "Loc", "Player Name", "Rating", "Player Type", "History"};
    private final Function<SeatView, UserListUiHelper.UserRelation> seatRelationResolver;
    private SeatView[] seats = new SeatView[0];
    private boolean limited;
    private boolean loadedOnce = false;

    TableWaitModel() {
        this(seat -> UserListUiHelper.getSeatRelation(
                seat,
                UserListUiHelper.getCurrentServerAddress(),
                UserListUiHelper.getCurrentUserName()
        ));
    }

    TableWaitModel(Function<SeatView, UserListUiHelper.UserRelation> seatRelationResolver) {
        this.seatRelationResolver = seatRelationResolver;
    }

    public SeatView getSeat(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= seats.length) {
            return null;
        }
        return seats[rowIndex];
    }

    public boolean loadData(TableView table) {
        SeatView[] newSeats = table.getSeats().toArray(new SeatView[0]);
        boolean newLimited = table.isLimited();
        boolean changed = !loadedOnce || limited != newLimited || !seatsEqual(seats, newSeats);
        seats = newSeats;
        limited = newLimited;
        loadedOnce = true;
        if (changed) {
            this.fireTableDataChanged();
        }
        return changed;
    }

    private static boolean seatsEqual(SeatView[] a, SeatView[] b) {
        if (a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            SeatView s1 = a[i];
            SeatView s2 = b[i];
            if (!Objects.equals(s1.getPlayerId(), s2.getPlayerId())
                    || !Objects.equals(s1.getFlagName(), s2.getFlagName())
                    || !Objects.equals(s1.getPlayerName(), s2.getPlayerName())
                    || s1.getConstructedRating() != s2.getConstructedRating()
                    || s1.getLimitedRating() != s2.getLimitedRating()
                    || s1.getPlayerType() != s2.getPlayerType()
                    || !Objects.equals(s1.getHistory(), s2.getHistory())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int getRowCount() {
        return seats.length;
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        if (rowIndex < 0 || rowIndex >= seats.length) {
            return null;
        }
        SeatView seat = seats[rowIndex];
        if (seat.getPlayerId() == null) {
            switch (columnIndex) {
                case TableWaitingDialog.COLUMN_SEAT:
                    return Integer.toString(rowIndex + 1);
                case TableWaitingDialog.COLUMN_LOC:
                case TableWaitingDialog.COLUMN_RATING:
                    return null;
                default:
                    return "";
            }
        }
        switch (columnIndex) {
            case TableWaitingDialog.COLUMN_SEAT:
                return Integer.toString(rowIndex + 1);
            case TableWaitingDialog.COLUMN_LOC:
                return seat.getFlagName();
            case TableWaitingDialog.COLUMN_PLAYER_NAME:
                return seat.getPlayerName();
            case TableWaitingDialog.COLUMN_RATING:
                return limited ? seat.getLimitedRating() : seat.getConstructedRating();
            case TableWaitingDialog.COLUMN_PLAYER_TYPE:
                return seat.getPlayerType();
            case TableWaitingDialog.COLUMN_HISTORY:
                return seat.getHistory();
            default:
                return "";
        }
    }

    @Override
    public String getTooltipAt(int rowIndex, int columnIndex) {
        if (rowIndex < 0 || rowIndex >= seats.length) {
            return null;
        }
        SeatView seat = seats[rowIndex];
        if (seat.getPlayerId() == null) {
            return null;
        }
        UserListUiHelper.UserRelation relation = seatRelationResolver.apply(seat);
        switch (columnIndex) {
            case TableWaitingDialog.COLUMN_SEAT:
                return "Seat " + (rowIndex + 1);
            case TableWaitingDialog.COLUMN_LOC:
                String flagCode = seat.getFlagName();
                if (flagCode == null || flagCode.isEmpty()) {
                    flagCode = "world";
                }
                String countryName = CountryUtil.getCountryName(flagCode);
                return UserListUiHelper.formatUserTooltip(countryName == null ? "Unknown" : countryName, relation);
            case TableWaitingDialog.COLUMN_PLAYER_NAME:
                return UserListUiHelper.formatUserTooltip(seat.getPlayerName(), relation);
            case TableWaitingDialog.COLUMN_RATING:
                int rating = limited ? seat.getLimitedRating() : seat.getConstructedRating();
                return (limited ? "Limited Rating: " : "Constructed Rating: ") + rating;
            case TableWaitingDialog.COLUMN_PLAYER_TYPE:
                return seat.getPlayerType() != null ? seat.getPlayerType().toString() : null;
            case TableWaitingDialog.COLUMN_HISTORY:
                String history = seat.getHistory();
                return (history != null && !history.isEmpty()) ? history : null;
            default:
                return null;
        }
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
            case TableWaitingDialog.COLUMN_LOC:
                return Icon.class;
            case TableWaitingDialog.COLUMN_RATING:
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

class UpdateSeatsTask extends SwingWorker<Void, TableView> {

    private final Session session;
    private final UUID roomId;
    private final UUID tableId;
    private final TableWaitingDialog dialog;
    private int count = 0;

    private static final Logger logger = Logger.getLogger(TableWaitingDialog.class);

    UpdateSeatsTask(Session session, UUID roomId, UUID tableId, TableWaitingDialog dialog) {
        this.session = session;
        this.roomId = roomId;
        this.tableId = tableId;
        this.dialog = dialog;
    }

    @Override
    protected Void doInBackground() throws Exception {
        while (!isCancelled()) {
            Optional<TableView> tableView = SessionHandler.getTable(roomId, tableId);
            if (tableView.isPresent()) {
                publish(tableView.get());
            } else {
                SwingUtilities.invokeLater(dialog::doClose);
                break;
            }
            TimeUnit.SECONDS.sleep(1);
        }
        return null;
    }

    @Override
    protected void process(List<TableView> view) {
        TableView tableView = view.get(view.size() - 1);
        if (count == 0) {
            count = getPlayersCount(tableView);
        } else {
            int current = getPlayersCount(tableView);
            if (current != count) {
                if (count > 0) {
                    if (current == tableView.getSeats().size()) {
                        MageTray.instance.displayMessage("The game can start.");
                        AudioManager.playGameCanStart();
                    } else if (current > count) {
                        MageTray.instance.displayMessage("New player joined your game.");
                        AudioManager.playPlayerJoinedTable();
                    } else {
                        MageTray.instance.displayMessage("A player left your game.");
                        AudioManager.playPlayerLeft();
                    }
                    MageTray.instance.blink();
                }
                count = current;
            }
        }
        dialog.update(tableView);
    }

    private int getPlayersCount(TableView tableView) {
        int playerCount = 0;
        if (tableView != null) {
            for (SeatView seatView : tableView.getSeats()) {
                if (seatView.getPlayerId() != null && seatView.getPlayerType() == PlayerType.HUMAN) {
                    playerCount++;
                }
            }
        }
        return playerCount;
    }

    @Override
    protected void done() {
        try {
            get();
        } catch (InterruptedException | ExecutionException ex) {
            logger.fatal("Update Seats Task error", ex);
        } catch (CancellationException ex) {
        }
    }

}
