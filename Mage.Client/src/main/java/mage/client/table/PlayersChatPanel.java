package mage.client.table;

import mage.client.MageFrame;
import mage.client.cards.BigCard;
import mage.client.chat.ChatPanelBasic;
import mage.client.util.FriendsList;
import mage.client.util.GUISizeHelper;
import mage.client.util.MageTableRowSorter;
import mage.client.util.gui.TableUtil;
import mage.client.util.gui.UserListUiHelper;
import mage.client.util.gui.countryBox.CountryCellRenderer;
import mage.client.util.gui.countryBox.CountryUtil;
import mage.components.table.MageTable;
import mage.components.table.TableInfo;
import mage.components.table.TableModelWithTooltip;
import mage.remote.MageRemoteException;
import mage.view.RoomUsersView;
import mage.view.UsersView;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static mage.client.chat.ChatPanelBasic.CHAT_ALPHA;
import static mage.client.dialog.PreferencesDialog.KEY_USERS_COLUMNS_ORDER;
import static mage.client.dialog.PreferencesDialog.KEY_USERS_COLUMNS_WIDTH;

/**
 * @author BetaSteward_at_googlemail.com, nantuko, JayDi85
 */
public class PlayersChatPanel extends javax.swing.JPanel {

    public static final int TAB_PLAYERS_ALL = 0;
    public static final int TAB_PLAYERS_FRIENDS = 1;

    private final List<String> players = new ArrayList<>();
    private final UserTableModel userTableModel;
    private final MageTableRowSorter playersTableSorter;
    private final JTabbedPane jTabbedPanePlayers;
    private final JPanel tabPlayersAllHost;
    private final JPanel tabPlayersFriendsHost;
    private final JPanel playersTabBody;
    private final JPanel playerSearchPanel;
    private final JLabel lblPlayerSearch;
    private final JTextField txtPlayerSearch;
    private final JButton btnClearPlayerSearch;
    private float appliedGuiScale = 0f;
    private static final TableInfo tableInfo = new TableInfo()
            .addColumn(0, 38, Icon.class, "Flag", null)
            .addColumn(1, 145, String.class, "Players",
                    "<b>User name</b>"
                            + "<br>(the number behind the header text is the number of users online)")
            .addColumn(2, 58, Integer.class, "CR", "<b>Constructed Rating</b>")
            .addColumn(3, 58, Integer.class, "LR", "<b>Limited Rating</b>")
            .addColumn(4, 165, String.class, "Matches",
                    "<b>Number of matches the user played so far</b>"
                            + "<br>Q = number of matches quit"
                            + "<br>I = number of matches lost because of idle timeout"
                            + "<br>T = number of matches lost because of match timeout")
            .addColumn(5, 52, Integer.class, "MQP",
                    "<b>Percent-Ratio of matches played related to matches quit</b>"
                            + "<br>this calculation does not include tournament matches")
            .addColumn(6, 125, String.class, "Tourneys",
                    "<b>Number of tournaments the user played so far</b>"
                            + "<br>D = number of tournaments left during draft phase"
                            + "<br>C = number of tournaments left during constructing phase"
                            + "<br>R = number of tournaments left during rounds")
            .addColumn(7, 52, Integer.class, "TQP",
                    "<b>Percent-Ratio of tournament matches played related to tournament matches quit</b>"
                            + "<br>this calculation does not include non tournament matches")
            .addColumn(8, 185, String.class, "Games",
                    "<b>Current activities of the player</b>"
                            + "<BR>the header itself shows the number of currently active games"
                            + "<BR>T: = number of games threads "
                            + "<BR><i>(that can vary from active games because of sideboarding or crashed games)</i>"
                            + "<BR>limt: the maximum of games the server is configured to"
                            + "<BR><i>(if the number of started games exceed that limit, the games have to wait"
                            + "<BR>until active games end)</i>")
            .addColumn(9, 95, String.class, "Ping", null);

    public PlayersChatPanel() {
        userTableModel = new UserTableModel(); // needs to be set before initComponents();

        initComponents();
        setBackground(new Color(0, 0, 0, CHAT_ALPHA));

        jTablePlayers.setBackground(new Color(0, 0, 0, CHAT_ALPHA));
        jTablePlayers.setForeground(Color.white);
        playersTableSorter = new MageTableRowSorter(userTableModel);
        jTablePlayers.setRowSorter(playersTableSorter);

        // Players tabs (All / Friends) and quick search bar directly above the online players table
        playerSearchPanel = new JPanel(new GridBagLayout());
        lblPlayerSearch = new JLabel("Search:");
        txtPlayerSearch = new JTextField();
        txtPlayerSearch.setToolTipText("Filter online players by username");
        btnClearPlayerSearch = new JButton("Clear");
        btnClearPlayerSearch.setToolTipText("Clear player search");
        btnClearPlayerSearch.setEnabled(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.insets = new Insets(2, 4, 2, 4);
        playerSearchPanel.add(lblPlayerSearch, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(2, 0, 2, 4);
        playerSearchPanel.add(txtPlayerSearch, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.insets = new Insets(2, 0, 2, 4);
        playerSearchPanel.add(btnClearPlayerSearch, gbc);

        playersTabBody = new JPanel(new BorderLayout(0, 2));
        playersTabBody.setOpaque(false);
        playersTabBody.add(playerSearchPanel, BorderLayout.NORTH);
        playersTabBody.add(jScrollPanePlayers, BorderLayout.CENTER);

        tabPlayersAllHost = new JPanel(new BorderLayout());
        tabPlayersAllHost.setOpaque(false);
        tabPlayersAllHost.add(playersTabBody, BorderLayout.CENTER);

        tabPlayersFriendsHost = new JPanel(new BorderLayout());
        tabPlayersFriendsHost.setOpaque(false);

        jTabbedPanePlayers = new JTabbedPane(JTabbedPane.TOP);
        jTabbedPanePlayers.addTab(formatAllPlayersTabTitle(0), tabPlayersAllHost);
        jTabbedPanePlayers.addTab(formatFriendsPlayersTabTitle(0, 0), tabPlayersFriendsHost);
        jSplitPane1.setTopComponent(jTabbedPanePlayers);

        txtPlayerSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updatePlayersFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updatePlayersFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updatePlayersFilter();
            }
        });
        btnClearPlayerSearch.addActionListener(e -> {
            txtPlayerSearch.setText("");
            txtPlayerSearch.requestFocusInWindow();
        });
        jTabbedPanePlayers.addChangeListener(e -> {
            JPanel targetHost = jTabbedPanePlayers.getSelectedIndex() == TAB_PLAYERS_FRIENDS
                    ? tabPlayersFriendsHost
                    : tabPlayersAllHost;
            if (playersTabBody.getParent() != targetHost) {
                targetHost.add(playersTabBody, BorderLayout.CENTER);
                targetHost.revalidate();
                targetHost.repaint();
            }
            updatePlayersFilter();
        });

        setGUISize();

        UserListUiHelper.RowRelationProvider playerRelationProvider = (table, modelRow) ->
                UserListUiHelper.getRelation(
                        getActiveServerAddress(),
                        getActiveUserName(),
                        userTableModel.getPlayerName(modelRow)
                );
        // Install flag renderer on the column directly so Nimbus updateUI() cannot overwrite Icon.class defaults
        TableCellRenderer flagRenderer = UserListUiHelper.createHighlightRenderer(
                new CountryCellRenderer(), playerRelationProvider, true);
        jTablePlayers.getColumnModel().getColumn(0).setCellRenderer(flagRenderer);
        jTablePlayers.setDefaultRenderer(Icon.class, flagRenderer);
        jTablePlayers.setDefaultRenderer(String.class, UserListUiHelper.createHighlightRenderer(
                jTablePlayers.getDefaultRenderer(String.class), playerRelationProvider, true));
        jTablePlayers.setDefaultRenderer(Integer.class, UserListUiHelper.createHighlightRenderer(
                jTablePlayers.getDefaultRenderer(Integer.class), playerRelationProvider, true));

        TableUtil.setColumnWidthAndOrder(
                jTablePlayers,
                TableUtil.scaleColumnWidths(tableInfo.getColumnsWidth()),
                KEY_USERS_COLUMNS_WIDTH,
                KEY_USERS_COLUMNS_ORDER
        );
        appliedGuiScale = GUISizeHelper.dialogGuiScale > 0f ? GUISizeHelper.dialogGuiScale : 1.0f;
        UserListUiHelper.installTableContextMenu(jTablePlayers, this::createPlayerContextMenuForModelRow);

        jScrollPaneTalk.setSystemMessagesPane(colorPaneSystem);
        jScrollPaneTalk.setOpaque(false);

        jScrollPaneSystem.getViewport().setOpaque(false);
        jScrollPaneSystem.setViewportBorder(null);

        colorPaneSystem.setExtBackgroundColor(new Color(0, 0, 0, CHAT_ALPHA)); // Alpha = 255 not transparent
        colorPaneSystem.setBorder(new EmptyBorder(5, 5, 5, 5));
        if (jScrollPanePlayers != null) {
            jScrollPanePlayers.setBackground(new Color(0, 0, 0, CHAT_ALPHA));
            jScrollPanePlayers.getViewport().setBackground(new Color(0, 0, 0, CHAT_ALPHA));
            jScrollPanePlayers.setViewportBorder(null);
        }

        updatePlayersTabTitles();
    }

    public ChatPanelBasic getUserChatPanel() {
        return jScrollPaneTalk;
    }

    public Set<String> getOnlinePlayers() {
        return userTableModel.getOnlinePlayers();
    }

    public void repaintPlayersTable() {
        jTablePlayers.repaint();
    }

    public void onUserListsChanged() {
        updatePlayersTabTitles();
        updatePlayersFilter();
        jTablePlayers.repaint();
    }

    private void updatePlayersTabTitles() {
        int totalOnline = userTableModel.getRowCount();
        String serverAddress = getActiveServerAddress();
        Set<String> friends = serverAddress != null ? FriendsList.getFriends(serverAddress) : Collections.emptySet();
        int totalFriends = friends.size();
        int onlineFriends = 0;
        if (totalFriends > 0 && totalOnline > 0) {
            Set<String> onlinePlayers = userTableModel.getOnlinePlayers();
            for (String friend : friends) {
                if (onlinePlayers.contains(friend)) {
                    onlineFriends++;
                }
            }
        }
        jTabbedPanePlayers.setTitleAt(TAB_PLAYERS_ALL, formatAllPlayersTabTitle(totalOnline));
        jTabbedPanePlayers.setTitleAt(TAB_PLAYERS_FRIENDS, formatFriendsPlayersTabTitle(onlineFriends, totalFriends));
    }

    private void updatePlayersFilter() {
        final boolean friendsOnly = jTabbedPanePlayers.getSelectedIndex() == TAB_PLAYERS_FRIENDS;
        final String rawQuery = txtPlayerSearch.getText();
        final String query = rawQuery.trim().toLowerCase(Locale.ROOT);
        btnClearPlayerSearch.setEnabled(!rawQuery.isEmpty());

        if (!friendsOnly && query.isEmpty()) {
            playersTableSorter.setRowFilter(null);
            return;
        }

        playersTableSorter.setRowFilter(new RowFilter<Object, Object>() {
            @Override
            public boolean include(Entry<? extends Object, ? extends Object> entry) {
                Object id = entry.getIdentifier();
                String playerName = (id instanceof Integer)
                        ? userTableModel.getPlayerName((Integer) id)
                        : entry.getStringValue(1);
                if (friendsOnly) {
                    String serverAddress = getActiveServerAddress();
                    if (serverAddress == null || !FriendsList.isFriend(serverAddress, playerName)) {
                        return false;
                    }
                }
                if (!query.isEmpty()) {
                    return playerName != null && playerName.toLowerCase(Locale.ROOT).contains(query);
                }
                return true;
            }
        });
    }

    static String formatAllPlayersTabTitle(int onlineCount) {
        return "All (" + onlineCount + ")";
    }

    static String formatFriendsPlayersTabTitle(int onlineFriendsCount, int totalFriendsCount) {
        if (onlineFriendsCount > 0) {
            return "Friends (" + onlineFriendsCount + " of " + totalFriendsCount + ")";
        }
        return "Friends (" + totalFriendsCount + ")";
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
        return UserListUiHelper.createPlayerContextMenu(
                this,
                getActiveServerAddress(),
                getActiveUserName(),
                userTableModel.getPlayerName(modelRow),
                this::onUserListsChanged,
                this::openUserListsDialog
        );
    }

    JTable getPlayersTable() {
        return jTablePlayers;
    }

    JTabbedPane getPlayersTabbedPane() {
        return jTabbedPanePlayers;
    }

    JTextField getPlayerSearchField() {
        return txtPlayerSearch;
    }

    JButton getClearPlayerSearchButton() {
        return btnClearPlayerSearch;
    }

    public void cleanUp() {
        userTableModel.clearOnlinePlayers();
        TableUtil.saveColumnWidthAndOrderToPrefs(jTablePlayers, KEY_USERS_COLUMNS_WIDTH, KEY_USERS_COLUMNS_ORDER);
        jScrollPaneTalk.cleanUp();
    }

    public void setGameData(UUID gameId, BigCard bigCard) {
        colorPaneSystem.setGameData(gameId, bigCard);
    }

    public void changeGUISize() {
        setGUISize();
    }

    private void setGUISize() {
        jTablePlayers.getTableHeader().setFont(GUISizeHelper.tableFont);
        jTablePlayers.setFont(GUISizeHelper.tableFont);
        jTablePlayers.setRowHeight(GUISizeHelper.tableRowHeight);
        float newScale = GUISizeHelper.dialogGuiScale;
        if (appliedGuiScale > 0f && newScale > 0f && Float.compare(newScale, appliedGuiScale) != 0) {
            TableUtil.rescaleColumns(jTablePlayers, newScale / appliedGuiScale);
            appliedGuiScale = newScale;
        }
        jScrollPanePlayers.getVerticalScrollBar().setPreferredSize(new Dimension(GUISizeHelper.scrollBarSize, 0));
        jScrollPanePlayers.getHorizontalScrollBar().setPreferredSize(new Dimension(0, GUISizeHelper.scrollBarSize));
        jScrollPaneSystem.getVerticalScrollBar().setPreferredSize(new Dimension(GUISizeHelper.scrollBarSize, 0));
        jScrollPaneSystem.getHorizontalScrollBar().setPreferredSize(new Dimension(0, GUISizeHelper.scrollBarSize));

        jTabbedPanePlayers.setFont(GUISizeHelper.tableFont);
        lblPlayerSearch.setFont(GUISizeHelper.tableFont);
        txtPlayerSearch.setFont(GUISizeHelper.tableFont);
        btnClearPlayerSearch.setFont(GUISizeHelper.tableFont);

        jTabbedPaneText.setFont(GUISizeHelper.tableFont);
        jSplitPane1.setDividerSize(GUISizeHelper.dividerBarSize);

        // chats and logs
        colorPaneSystem.changeGUISize(GUISizeHelper.chatFont);
        jScrollPaneTalk.changeGUISize(GUISizeHelper.chatFont);
    }

    public void setSplitDividerLocation(int location) {
        if (jSplitPane1 != null) {
            jSplitPane1.setDividerLocation(location);
        }
    }

    public int getSplitDividerLocation() {
        if (jSplitPane1 == null) {
            return 0;
        }
        return this.jSplitPane1.getDividerLocation();
    }

    class UserTableModel extends AbstractTableModel implements TableModelWithTooltip {

        private UsersView[] players = new UsersView[0];
        private Set<String> onlinePlayers = Collections.emptySet();

        public String getPlayerName(int rowIndex) {
            if (rowIndex >= 0 && rowIndex < players.length) {
                return players[rowIndex].getUserName();
            }
            return "";
        }

        public Set<String> getOnlinePlayers() {
            return onlinePlayers;
        }

        public void clearOnlinePlayers() {
            this.players = new UsersView[0];
            this.onlinePlayers = Collections.emptySet();
            notifyOnlinePlayersUpdated();
            updatePlayersTabTitles();
            this.fireTableDataChanged();
        }

        private void notifyOnlinePlayersUpdated() {
            MageFrame mageFrame = MageFrame.getInstance();
            if (mageFrame != null) {
                mageFrame.onOnlinePlayersUpdated(this.onlinePlayers);
            }
        }

        public void loadData(Collection<RoomUsersView> roomUserInfoList) throws MageRemoteException {
            RoomUsersView roomUserInfo = roomUserInfoList.iterator().next();
            this.players = roomUserInfo.getUsersView().toArray(new UsersView[0]);
            Set<String> currentOnline = new HashSet<>(this.players.length);
            for (UsersView userView : this.players) {
                if (userView.getUserName() != null && !userView.getUserName().isEmpty()) {
                    currentOnline.add(userView.getUserName());
                }
            }
            this.onlinePlayers = Collections.unmodifiableSet(currentOnline);
            notifyOnlinePlayersUpdated();
            JTableHeader th = jTablePlayers.getTableHeader();
            TableColumnModel tcm = th.getColumnModel();

            tcm.getColumn(jTablePlayers.convertColumnIndexToView(tableInfo.getColumnByName("Players").getIndex())).setHeaderValue("Players (" + this.players.length + ')');
            tcm.getColumn(jTablePlayers.convertColumnIndexToView(tableInfo.getColumnByName("Games").getIndex())).setHeaderValue("Games "
                    + roomUserInfo.getNumberActiveGames()
                    + (roomUserInfo.getNumberActiveGames() != roomUserInfo.getNumberGameThreads() ? " (T:" + roomUserInfo.getNumberGameThreads() : " (")
                    + " limit: " + roomUserInfo.getNumberMaxGames() + ')');
            th.repaint();
            updatePlayersTabTitles();
            this.fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return players.length;
        }

        @Override
        public int getColumnCount() {
            return tableInfo.getColumns().size();
        }

        @Override
        public Object getValueAt(int rowIndex, int colIndex) {
            switch (colIndex) {
                case 0:
                    return players[rowIndex].getFlagName();
                case 1:
                    return players[rowIndex].getUserName();
                case 2:
                    return players[rowIndex].getConstructedRating();
                case 3:
                    return players[rowIndex].getLimitedRating();
                case 4:
                    return players[rowIndex].getMatchHistory();
                case 5:
                    return players[rowIndex].getMatchQuitRatio();
                case 6:
                    return players[rowIndex].getTourneyHistory();
                case 7:
                    return players[rowIndex].getTourneyQuitRatio();
                case 8:
                    return players[rowIndex].getInfoGames();
                case 9:
                    return players[rowIndex].getInfoPing();
                default:
                    return "";
            }
        }

        @Override
        public String getColumnName(int columnIndex) {
            return tableInfo.getColumnByIndex(columnIndex).getHeaderName();
        }

        @Override
        public Class getColumnClass(int columnIndex) {
            return tableInfo.getColumnByIndex(columnIndex).getColClass();
        }

        @Override
        public String getTooltipAt(int rowIndex, int columnIndex) {
            if (rowIndex < 0 || rowIndex >= players.length) {
                return "";
            }
            String playerName = players[rowIndex].getUserName();
            UserListUiHelper.UserRelation relation = UserListUiHelper.getRelation(
                    getActiveServerAddress(),
                    getActiveUserName(),
                    playerName
            );
            if (columnIndex == 0) {
                String flag = players[rowIndex].getFlagName();
                String countryName = CountryUtil.getCountryName(flag == null || flag.isEmpty() ? "world" : flag);
                return UserListUiHelper.formatUserTooltip(countryName == null ? "Unknown" : countryName, relation);
            }
            if (columnIndex == 1) {
                return UserListUiHelper.formatUserTooltip(playerName, relation);
            }
            Object val = getValueAt(rowIndex, columnIndex);
            return val == null ? "" : val.toString();
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return false;
        }

    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jSpinner1 = new javax.swing.JSpinner();
        jSplitPane1 = new javax.swing.JSplitPane();
        jScrollPanePlayers = new javax.swing.JScrollPane();
        jTablePlayers = new MageTable(tableInfo);
        jTabbedPaneText = new javax.swing.JTabbedPane();
        jScrollPaneTalk = new mage.client.chat.ChatPanelSeparated();
        jScrollPaneSystem = new javax.swing.JScrollPane();
        colorPaneSystem = new mage.client.components.ColorPane();

        jSplitPane1.setBorder(null);
        jSplitPane1.setDividerSize(10);
        jSplitPane1.setOrientation(javax.swing.JSplitPane.VERTICAL_SPLIT);
        jSplitPane1.setResizeWeight(0.25);

        jScrollPanePlayers.setBorder(null);

        jTablePlayers.setModel(this.userTableModel);
        jTablePlayers.setToolTipText("Connected players");
        jTablePlayers.setAutoscrolls(false);
        jTablePlayers.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        jTablePlayers.setOpaque(false);
        jTablePlayers.setRequestFocusEnabled(false);
        jTablePlayers.setRowSelectionAllowed(false);
        jTablePlayers.setShowHorizontalLines(false);
        jTablePlayers.setShowVerticalLines(false);
        jTablePlayers.setUpdateSelectionOnSort(false);
        jTablePlayers.setVerifyInputWhenFocusTarget(false);
        jScrollPanePlayers.setViewportView(jTablePlayers);
        jTablePlayers.getAccessibleContext().setAccessibleDescription("");

        jSplitPane1.setTopComponent(jScrollPanePlayers);

        jTabbedPaneText.setTabPlacement(javax.swing.JTabbedPane.BOTTOM);
        jTabbedPaneText.addTab("Talk", jScrollPaneTalk);

        jScrollPaneSystem.setBorder(null);
        jScrollPaneSystem.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        jScrollPaneSystem.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        jScrollPaneSystem.setFocusable(false);
        jScrollPaneSystem.setOpaque(false);

        colorPaneSystem.setEditable(false);
        colorPaneSystem.setBackground(new java.awt.Color(0, 0, 0));
        colorPaneSystem.setBorder(null);
        colorPaneSystem.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        colorPaneSystem.setMargin(new java.awt.Insets(0, 0, 0, 0));
        colorPaneSystem.setOpaque(false);
        jScrollPaneSystem.setViewportView(colorPaneSystem);

        jTabbedPaneText.addTab("System", jScrollPaneSystem);

        jSplitPane1.setRightComponent(jTabbedPaneText);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(jSplitPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 350, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addComponent(jSplitPane1)
                                .addGap(0, 0, 0))
        );
    }// </editor-fold>//GEN-END:initComponents

    public void setRoomUserInfo(List<Collection<RoomUsersView>> view) {
        try {
            userTableModel.loadData(view.get(0));
        } catch (Exception ex) {
            this.players.clear();
            userTableModel.clearOnlinePlayers();
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private mage.client.components.ColorPane colorPaneSystem;
    private javax.swing.JScrollPane jScrollPanePlayers;
    private javax.swing.JScrollPane jScrollPaneSystem;
    private mage.client.chat.ChatPanelSeparated jScrollPaneTalk;
    private javax.swing.JSpinner jSpinner1;
    private javax.swing.JSplitPane jSplitPane1;
    private javax.swing.JTabbedPane jTabbedPaneText;
    private MageTable jTablePlayers;
    // End of variables declaration//GEN-END:variables
}
