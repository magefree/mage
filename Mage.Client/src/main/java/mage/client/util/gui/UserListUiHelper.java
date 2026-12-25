package mage.client.util.gui;

import mage.client.MageFrame;
import mage.client.SessionHandler;
import mage.client.dialog.PreferencesDialog;
import mage.client.util.FriendsList;
import mage.client.util.GUISizeHelper;
import mage.client.util.IgnoreList;
import mage.components.table.MageTable;
import mage.players.PlayerType;
import mage.remote.Session;
import mage.view.SeatView;
import mage.view.TableView;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntFunction;

/**
 * Shared client helper for Friends and Ignore list relation lookup, theme-aware colors,
 * and Nimbus-safe table cell highlighting.
 *
 * @author JayDi85
 */
public final class UserListUiHelper {

    public enum UserRelation {
        NONE,
        FRIEND,
        IGNORED
    }

    @FunctionalInterface
    public interface RowRelationProvider {
        UserRelation getRelation(JTable table, int modelRow);
    }

    public static final class TableUsersRelation {

        public static final TableUsersRelation EMPTY = new TableUsersRelation(
                UserRelation.NONE,
                Collections.emptyList(),
                Collections.emptyList(),
                ""
        );

        private final UserRelation relation;
        private final List<String> friends;
        private final List<String> ignored;
        private final String ownerName;

        public TableUsersRelation(UserRelation relation,
                                  List<String> friends,
                                  List<String> ignored,
                                  String ownerName) {
            this.relation = relation;
            this.friends = friends.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(friends));
            this.ignored = ignored.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(ignored));
            this.ownerName = ownerName == null ? "" : ownerName;
        }

        public UserRelation getRelation() {
            return relation;
        }

        public List<String> getFriends() {
            return friends;
        }

        public List<String> getIgnored() {
            return ignored;
        }

        public String getOwnerName() {
            return ownerName;
        }
    }

    // Light-surface table highlight colors (softer than open-seats badge #9CF092)
    public static final Color LIGHT_FRIEND_BG = new Color(210, 244, 204);
    public static final Color LIGHT_IGNORED_BG = new Color(252, 210, 210);
    private static final Color LIGHT_FRIEND_SELECTED_TINT = new Color(102, 198, 108);
    private static final Color LIGHT_IGNORED_SELECTED_TINT = new Color(224, 96, 102);

    // Chat Unicode prefix indicators (extensible for future role markers like admin/moderator)
    public static final char CHAT_FRIEND_SYMBOL = '\u2605';
    public static final char CHAT_IGNORED_SYMBOL = '\u2716';
    public static final String CHAT_FRIEND_SYMBOL_HTML = "&#9733;";
    public static final String CHAT_IGNORED_SYMBOL_HTML = "&#10006;";
    public static final String CHAT_FRIEND_COLOR = "#4ADE80";
    public static final String CHAT_IGNORED_COLOR = "#FF5252";

    private static final String[] CHAT_SYMBOL_FALLBACK_FONTS = {
            "Segoe UI Symbol",
            "DejaVu Sans",
            "Lucida Sans Unicode",
            "Apple Symbols",
            "Dialog",
            "SansSerif"
    };
    private static final String SYMBOL_FONT_ASCII_FALLBACK = "\0";
    private static final Map<String, String> CHAT_SYMBOL_FONT_CACHE = new ConcurrentHashMap<>();
    private static volatile Set<String> availableFontFamilies;

    // Dark-surface table highlight colors (Carbon Fiber theme and dark translucent PlayersChatPanel)
    public static final Color DARK_FRIEND_BG = new Color(38, 96, 50);
    public static final Color DARK_IGNORED_BG = new Color(122, 42, 44);
    private static final Color DARK_FRIEND_SELECTED_TINT = new Color(56, 140, 72);
    private static final Color DARK_IGNORED_SELECTED_TINT = new Color(168, 58, 60);
    private static final Color DARK_FRIEND_FG = new Color(240, 248, 240);
    private static final Color DARK_IGNORED_FG = new Color(252, 240, 240);

    private static final Border CELL_PADDING_BORDER = new EmptyBorder(0, 4, 0, 4);

    private UserListUiHelper() {
    }

    public static String getCurrentServerAddress() {
        Session session = SessionHandler.getSession();
        if (session == null || !session.isConnected()) {
            return null;
        }
        String host = session.getServerHost();
        return (host == null || host.isEmpty()) ? null : host;
    }

    public static String getCurrentUserName() {
        Session session = SessionHandler.getSession();
        if (session == null || !session.isConnected()) {
            return null;
        }
        String userName = session.getUserName();
        return (userName == null || userName.isEmpty()) ? null : userName;
    }

    public static UserRelation getRelation(String username) {
        return getRelation(getCurrentServerAddress(), getCurrentUserName(), username);
    }

    public static UserRelation getRelation(String serverAddress, String currentUserName, String username) {
        if (serverAddress == null || serverAddress.isEmpty() || username == null || username.isEmpty()) {
            return UserRelation.NONE;
        }
        if (currentUserName != null && username.equalsIgnoreCase(currentUserName)) {
            return UserRelation.NONE;
        }
        // Ignore list always takes precedence over friends list
        if (IgnoreList.userIsIgnored(serverAddress, username)) {
            return UserRelation.IGNORED;
        }
        if (FriendsList.isFriend(serverAddress, username)) {
            return UserRelation.FRIEND;
        }
        return UserRelation.NONE;
    }

    public static UserRelation getSeatRelation(SeatView seat, String serverAddress, String currentUserName) {
        if (seat == null || seat.getPlayerId() == null || seat.getPlayerType() != PlayerType.HUMAN) {
            return UserRelation.NONE;
        }
        return getRelation(serverAddress, currentUserName, seat.getPlayerName());
    }

    public static TableUsersRelation getMatchPlayersRelation(String playersText,
                                                             Collection<String> knownPlayerNames,
                                                             String serverAddress,
                                                             String currentUserName) {
        if (playersText == null || playersText.isEmpty() || serverAddress == null || serverAddress.isEmpty()) {
            return TableUsersRelation.EMPTY;
        }

        List<String> extracted = extractMatchPlayerNames(playersText, knownPlayerNames);
        Set<String> friends = new LinkedHashSet<>();
        Set<String> ignored = new LinkedHashSet<>();
        for (String name : extracted) {
            UserRelation relation = getRelation(serverAddress, currentUserName, name);
            if (relation == UserRelation.IGNORED) {
                ignored.add(name);
            } else if (relation == UserRelation.FRIEND) {
                friends.add(name);
            }
        }

        UserRelation overall;
        if (!ignored.isEmpty()) {
            overall = UserRelation.IGNORED;
        } else if (!friends.isEmpty()) {
            overall = UserRelation.FRIEND;
        } else {
            overall = UserRelation.NONE;
        }
        return new TableUsersRelation(overall, new ArrayList<>(friends), new ArrayList<>(ignored), "");
    }

    // TODO: remove string parsing once tournament views (GameInfo / TournamentGameView / TournamentPlayerView)
    //       provide structured player data (participants list and PlayerType) directly from the server.
    static List<String> extractMatchPlayerNames(String playersText, Collection<String> knownPlayerNames) {
        if (playersText == null || playersText.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        String separator = " - ";
        int len = playersText.length();
        int pos = 0;
        while (pos < len) {
            String bestMatch = null;
            if (knownPlayerNames != null && !knownPlayerNames.isEmpty()) {
                for (String known : knownPlayerNames) {
                    if (known == null || known.isEmpty()) {
                        continue;
                    }
                    int end = pos + known.length();
                    if (end <= len
                            && playersText.regionMatches(pos, known, 0, known.length())
                            && (end == len || playersText.startsWith(separator, end))) {
                        if (bestMatch == null || known.length() > bestMatch.length()) {
                            bestMatch = known;
                        }
                    }
                }
            }
            if (bestMatch != null) {
                result.add(bestMatch);
                pos += bestMatch.length();
                if (playersText.startsWith(separator, pos)) {
                    pos += separator.length();
                }
            } else {
                int nextSep = playersText.indexOf(separator, pos);
                if (nextSep < 0) {
                    String tail = playersText.substring(pos).trim();
                    if (!tail.isEmpty()) {
                        result.add(tail);
                    }
                    break;
                }
                String part = playersText.substring(pos, nextSep).trim();
                if (!part.isEmpty()) {
                    result.add(part);
                }
                pos = nextSep + separator.length();
            }
        }
        return result;
    }

    public static List<String> getTableHumanPlayerNames(TableView table) {
        if (table == null) {
            return Collections.emptyList();
        }
        String ownerName = extractTableOwnerName(table);
        Set<String> players = new LinkedHashSet<>();
        boolean ownerMatchedNonHumanSeat = false;

        List<SeatView> seats = table.getSeats();
        if (seats != null) {
            for (SeatView seat : seats) {
                if (seat == null || seat.getPlayerId() == null) {
                    continue;
                }
                String playerName = seat.getPlayerName();
                if (playerName == null || playerName.isEmpty()) {
                    continue;
                }
                if (seat.getPlayerType() != PlayerType.HUMAN) {
                    if (playerName.equals(ownerName)) {
                        ownerMatchedNonHumanSeat = true;
                    }
                    continue;
                }
                if (playerName.equals(ownerName)) {
                    players.add(playerName);
                }
            }
            // Add remaining seated human players after owner
            for (SeatView seat : seats) {
                if (seat == null || seat.getPlayerId() == null || seat.getPlayerType() != PlayerType.HUMAN) {
                    continue;
                }
                String playerName = seat.getPlayerName();
                if (playerName != null && !playerName.isEmpty()) {
                    players.add(playerName);
                }
            }
        }

        if (!ownerName.isEmpty() && !ownerMatchedNonHumanSeat) {
            players.add(ownerName);
        }
        return players.isEmpty() ? Collections.emptyList() : new ArrayList<>(players);
    }

    public static TableUsersRelation getTableRelation(TableView table) {
        return getTableRelation(table, getCurrentServerAddress(), getCurrentUserName());
    }

    public static TableUsersRelation getTableRelation(TableView table, String serverAddress, String currentUserName) {
        if (table == null || serverAddress == null || serverAddress.isEmpty()) {
            return TableUsersRelation.EMPTY;
        }

        String ownerName = extractTableOwnerName(table);

        Set<String> friends = new LinkedHashSet<>();
        Set<String> ignored = new LinkedHashSet<>();
        boolean ownerMatchedNonHumanSeat = false;

        List<SeatView> seats = table.getSeats();
        if (seats != null) {
            for (SeatView seat : seats) {
                if (seat == null || seat.getPlayerId() == null) {
                    continue;
                }
                String playerName = seat.getPlayerName();
                if (playerName == null || playerName.isEmpty()) {
                    continue;
                }
                if (seat.getPlayerType() != PlayerType.HUMAN) {
                    if (playerName.equals(ownerName)) {
                        ownerMatchedNonHumanSeat = true;
                    }
                    continue;
                }
                UserRelation seatRelation = getRelation(serverAddress, currentUserName, playerName);
                if (seatRelation == UserRelation.IGNORED) {
                    ignored.add(playerName);
                } else if (seatRelation == UserRelation.FRIEND) {
                    friends.add(playerName);
                }
            }
        }

        // Cover unseated table owner (e.g., tournament controller before/outside seats)
        if (!ownerName.isEmpty() && !ownerMatchedNonHumanSeat) {
            UserRelation ownerRelation = getRelation(serverAddress, currentUserName, ownerName);
            if (ownerRelation == UserRelation.IGNORED) {
                ignored.add(ownerName);
            } else if (ownerRelation == UserRelation.FRIEND) {
                friends.add(ownerName);
            }
        }

        UserRelation overall;
        if (!ignored.isEmpty()) {
            overall = UserRelation.IGNORED;
        } else if (!friends.isEmpty()) {
            overall = UserRelation.FRIEND;
        } else {
            overall = UserRelation.NONE;
        }

        return new TableUsersRelation(
                overall,
                new ArrayList<>(friends),
                new ArrayList<>(ignored),
                ownerName
        );
    }

    public static String extractTableOwnerName(TableView table) {
        if (table == null) {
            return "";
        }
        String controllerDisplay = table.getControllerName();
        if (controllerDisplay == null || controllerDisplay.isEmpty()) {
            return "";
        }

        // TableView appends ", <playerName>" to table.getControllerName() for additional seated players.
        // Check actual human seats first so usernames containing commas are matched cleanly.
        List<SeatView> seats = table.getSeats();
        if (seats != null) {
            for (SeatView seat : seats) {
                if (seat == null || seat.getPlayerId() == null || seat.getPlayerType() != PlayerType.HUMAN) {
                    continue;
                }
                String seatName = seat.getPlayerName();
                if (seatName != null && !seatName.isEmpty()
                        && (controllerDisplay.equals(seatName) || controllerDisplay.startsWith(seatName + ", "))) {
                    return seatName;
                }
            }
        }

        int commaIdx = controllerDisplay.indexOf(", ");
        return commaIdx >= 0 ? controllerDisplay.substring(0, commaIdx) : controllerDisplay;
    }

    public static boolean isDarkThemeTableSurface() {
        return isDarkSurface(PreferencesDialog.getCurrentTheme().getNimbusLightBackground());
    }

    public static boolean isDarkSurface(Color color) {
        if (color == null) {
            return false;
        }
        double luminance = 0.299 * color.getRed() + 0.587 * color.getGreen() + 0.114 * color.getBlue();
        return luminance < 128.0;
    }

    public static Color getHighlightBackground(UserRelation relation,
                                               boolean darkSurface,
                                               boolean isSelected,
                                               Color selectionBackground) {
        if (relation == null || relation == UserRelation.NONE) {
            return null;
        }
        Color base = darkSurface
                ? (relation == UserRelation.IGNORED ? DARK_IGNORED_BG : DARK_FRIEND_BG)
                : (relation == UserRelation.IGNORED ? LIGHT_IGNORED_BG : LIGHT_FRIEND_BG);
        if (!isSelected) {
            return base;
        }
        Color tint = darkSurface
                ? (relation == UserRelation.IGNORED ? DARK_IGNORED_SELECTED_TINT : DARK_FRIEND_SELECTED_TINT)
                : (relation == UserRelation.IGNORED ? LIGHT_IGNORED_SELECTED_TINT : LIGHT_FRIEND_SELECTED_TINT);
        if (selectionBackground == null) {
            return tint;
        }
        return blendColors(selectionBackground, tint, 0.50f);
    }

    public static Color getHighlightForeground(UserRelation relation,
                                               boolean darkSurface,
                                               boolean isSelected,
                                               Color highlightBackground) {
        if (relation == null || relation == UserRelation.NONE) {
            return null;
        }
        if (isSelected && highlightBackground != null) {
            return isDarkSurface(highlightBackground) ? Color.WHITE : Color.BLACK;
        }
        if (darkSurface) {
            return relation == UserRelation.IGNORED ? DARK_IGNORED_FG : DARK_FRIEND_FG;
        }
        return Color.BLACK;
    }

    private static Color blendColors(Color c1, Color c2, float ratioC2) {
        float ratioC1 = 1.0f - ratioC2;
        int r = Math.min(255, Math.max(0, Math.round(c1.getRed() * ratioC1 + c2.getRed() * ratioC2)));
        int g = Math.min(255, Math.max(0, Math.round(c1.getGreen() * ratioC1 + c2.getGreen() * ratioC2)));
        int b = Math.min(255, Math.max(0, Math.round(c1.getBlue() * ratioC1 + c2.getBlue() * ratioC2)));
        return new Color(r, g, b);
    }

    public static String formatUserTooltip(String baseText, UserRelation relation) {
        String safeBase = baseText == null ? "" : escapeHtml(baseText);
        if (relation == UserRelation.FRIEND) {
            return safeBase.isEmpty() ? "Friend" : safeBase + " (Friend)";
        }
        if (relation == UserRelation.IGNORED) {
            return safeBase.isEmpty() ? "Ignored" : safeBase + " (Ignored)";
        }
        return safeBase;
    }

    public static String formatChatUserIndicator(UserRelation relation, Font chatFont) {
        if (relation == UserRelation.FRIEND) {
            return formatChatSymbol(CHAT_FRIEND_SYMBOL, CHAT_FRIEND_SYMBOL_HTML, "*", CHAT_FRIEND_COLOR, chatFont);
        }
        if (relation == UserRelation.IGNORED) {
            return formatChatSymbol(CHAT_IGNORED_SYMBOL, CHAT_IGNORED_SYMBOL_HTML, "x", CHAT_IGNORED_COLOR, chatFont);
        }
        return "";
    }

    /**
     * Formats an inline colored Unicode symbol for chat panes, falling back to an installed
     * symbol font (e.g. Segoe UI Symbol on Windows Java 8 when Arial lacks the glyph) or ASCII.
     */
    public static String formatChatSymbol(char symbol,
                                          String htmlEntity,
                                          String fallbackAscii,
                                          String colorHex,
                                          Font chatFont) {
        Font effectiveFont = chatFont != null ? chatFont : GUISizeHelper.chatFont;
        String fontFace = resolveChatSymbolFontFace(symbol, effectiveFont);
        if (SYMBOL_FONT_ASCII_FALLBACK.equals(fontFace)) {
            return "<font color='" + colorHex + "'>" + escapeHtml(fallbackAscii) + "</font> ";
        }
        if (fontFace.isEmpty()) {
            return "<font color='" + colorHex + "'>" + htmlEntity + "</font> ";
        }
        return "<font face='" + escapeHtml(fontFace) + "' color='" + colorHex + "'>" + htmlEntity + "</font> ";
    }

    static String resolveChatSymbolFontFace(char symbol, Font preferredFont) {
        String preferredFamily = preferredFont != null ? preferredFont.getFamily() : "";
        String cacheKey = preferredFamily + ':' + (int) symbol;
        String cached = CHAT_SYMBOL_FONT_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        String resolved = computeChatSymbolFontFace(symbol, preferredFont);
        CHAT_SYMBOL_FONT_CACHE.put(cacheKey, resolved);
        return resolved;
    }

    private static String computeChatSymbolFontFace(char symbol, Font preferredFont) {
        if (preferredFont != null && preferredFont.canDisplay(symbol)) {
            return "";
        }
        Set<String> installed = getAvailableFontFamilies();
        int testSize = preferredFont != null ? Math.max(12, preferredFont.getSize()) : 14;
        for (String candidate : CHAT_SYMBOL_FALLBACK_FONTS) {
            boolean isLogical = Font.DIALOG.equals(candidate) || Font.SANS_SERIF.equals(candidate);
            if (!isLogical && !installed.contains(candidate)) {
                continue;
            }
            Font fallbackFont = new Font(candidate, Font.PLAIN, testSize);
            if (fallbackFont.canDisplay(symbol)) {
                return candidate;
            }
        }
        return SYMBOL_FONT_ASCII_FALLBACK;
    }

    private static Set<String> getAvailableFontFamilies() {
        Set<String> families = availableFontFamilies;
        if (families != null) {
            return families;
        }
        try {
            String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            families = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(names)));
        } catch (Throwable ignore) {
            families = Collections.emptySet();
        }
        availableFontFamilies = families;
        return families;
    }

    public static String formatTablePlayersTooltip(String baseText, TableUsersRelation tableRelation) {
        String safeBase = baseText == null ? "" : escapeHtml(baseText);
        if (tableRelation == null
                || (tableRelation.getFriends().isEmpty() && tableRelation.getIgnored().isEmpty())) {
            return safeBase;
        }
        StringBuilder sb = new StringBuilder(safeBase);
        if (!tableRelation.getFriends().isEmpty()) {
            sb.append("<br><b>Friends:</b> ").append(joinEscaped(tableRelation.getFriends()));
        }
        if (!tableRelation.getIgnored().isEmpty()) {
            sb.append("<br><b>Ignored:</b> ").append(joinEscaped(tableRelation.getIgnored()));
        }
        return sb.toString();
    }

    private static String joinEscaped(List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(escapeHtml(names.get(i)));
        }
        return sb.toString();
    }

    private static String escapeHtml(String text) {
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    public static void openUserListsDialog() {
        MageFrame mageFrame = MageFrame.getInstance();
        if (mageFrame != null) {
            mageFrame.showUserListsDialog();
        }
    }

    /**
     * Installs a cross-platform right-click context menu on a table (handles both mousePressed
     * on macOS and mouseReleased on Windows/Linux), selecting the row under the cursor first.
     */
    public static void installTableContextMenu(JTable table, IntFunction<JPopupMenu> menuSupplier) {
        if (table == null || menuSupplier == null) {
            return;
        }
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowPopup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowPopup(e);
            }

            private void maybeShowPopup(MouseEvent e) {
                if (!e.isPopupTrigger()) {
                    return;
                }
                int viewRow = table.rowAtPoint(e.getPoint());
                if (viewRow < 0) {
                    return;
                }
                if (!table.isRowSelected(viewRow)) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                }
                int modelRow = MageTable.getModelRowFromView(table, viewRow);
                if (modelRow < 0) {
                    return;
                }
                JPopupMenu menu = menuSupplier.apply(modelRow);
                if (menu != null && menu.getComponentCount() > 0) {
                    menu.show(e.getComponent(), e.getX(), e.getY());
                }
            }
        });
    }

    /**
     * Builds a context menu for a single player (Add/Remove Friend, Add/Remove Ignore, Manage Lists).
     * Never includes private message / whisper actions.
     */
    public static JPopupMenu createPlayerContextMenu(Component parent,
                                                     String serverAddress,
                                                     String currentUserName,
                                                     String targetUserName,
                                                     Runnable onLocalChanged,
                                                     Runnable openManageListsAction) {
        if (serverAddress == null || serverAddress.isEmpty()
                || targetUserName == null || targetUserName.isEmpty()) {
            return null;
        }

        JPopupMenu menu = new JPopupMenu();
        boolean isSelf = currentUserName != null && !currentUserName.isEmpty()
                && currentUserName.equals(targetUserName);

        JMenuItem headerItem;
        if (isSelf) {
            headerItem = createContextMenuHeader(targetUserName + " (You)");
            menu.add(headerItem);
        } else {
            boolean isFriend = FriendsList.isFriend(serverAddress, targetUserName);
            boolean isIgnored = IgnoreList.userIsIgnored(serverAddress, targetUserName);
            headerItem = createContextMenuHeader(formatPlayerMenuLabel(targetUserName, isFriend, isIgnored));
            menu.add(headerItem);
            menu.addSeparator();
            addPlayerListToggleItems(menu, parent, serverAddress, targetUserName, isFriend, isIgnored, onLocalChanged);
        }

        menu.addSeparator();
        menu.add(createManageListsMenuItem(openManageListsAction));
        applyContextMenuStyle(menu, headerItem);
        return menu;
    }

    /**
     * Builds a context menu for a table row containing one or more human players.
     * Uses a flat menu when a single non-self player is present, or per-player submenus for multi-player tables.
     */
    public static JPopupMenu createPlayersGroupContextMenu(Component parent,
                                                           String serverAddress,
                                                           String currentUserName,
                                                           List<String> playerNames,
                                                           Runnable onLocalChanged,
                                                           Runnable openManageListsAction) {
        if (serverAddress == null || serverAddress.isEmpty()
                || playerNames == null || playerNames.isEmpty()) {
            return null;
        }

        Set<String> others = new LinkedHashSet<>();
        boolean hasSelf = false;
        for (String name : playerNames) {
            if (name == null || name.isEmpty()) {
                continue;
            }
            if (currentUserName != null && !currentUserName.isEmpty() && currentUserName.equals(name)) {
                hasSelf = true;
            } else {
                others.add(name);
            }
        }

        if (others.isEmpty()) {
            if (hasSelf) {
                return createPlayerContextMenu(parent, serverAddress, currentUserName, currentUserName,
                        onLocalChanged, openManageListsAction);
            }
            return null;
        }

        if (others.size() == 1) {
            String onlyOther = others.iterator().next();
            return createPlayerContextMenu(parent, serverAddress, currentUserName, onlyOther,
                    onLocalChanged, openManageListsAction);
        }

        JPopupMenu menu = new JPopupMenu();
        JMenuItem headerItem = createContextMenuHeader("Table Players");
        menu.add(headerItem);
        menu.addSeparator();
        for (String playerName : others) {
            boolean isFriend = FriendsList.isFriend(serverAddress, playerName);
            boolean isIgnored = IgnoreList.userIsIgnored(serverAddress, playerName);
            JMenu playerSubMenu = new JMenu(formatPlayerMenuLabel(playerName, isFriend, isIgnored));
            addPlayerListToggleItems(playerSubMenu, parent, serverAddress, playerName, isFriend, isIgnored, onLocalChanged);
            menu.add(playerSubMenu);
        }
        menu.addSeparator();
        menu.add(createManageListsMenuItem(openManageListsAction));
        applyContextMenuStyle(menu, headerItem);
        return menu;
    }

    private static String formatPlayerMenuLabel(String playerName, boolean isFriend, boolean isIgnored) {
        if (isIgnored) {
            return playerName + " (Ignored)";
        }
        if (isFriend) {
            return playerName + " (Friend)";
        }
        return playerName;
    }

    private static JMenuItem createContextMenuHeader(String label) {
        JMenuItem header = new JMenuItem(label);
        header.setEnabled(false);
        return header;
    }

    private static JMenuItem createManageListsMenuItem(Runnable openManageListsAction) {
        JMenuItem manageItem = new JMenuItem("Manage Friends & Ignore Lists...");
        manageItem.addActionListener(e -> {
            if (openManageListsAction != null) {
                openManageListsAction.run();
            } else {
                openUserListsDialog();
            }
        });
        return manageItem;
    }

    private static void addPlayerListToggleItems(JComponent container,
                                                 Component parent,
                                                 String serverAddress,
                                                 String targetUserName,
                                                 boolean isFriend,
                                                 boolean isIgnored,
                                                 Runnable onLocalChanged) {
        JMenuItem friendItem = new JMenuItem(isFriend ? "Remove from Friends" : "Add to Friends");
        friendItem.addActionListener(e -> {
            if (isFriend) {
                FriendsList.removeFriend(serverAddress, targetUserName);
                notifyLocalChangeIfStandalone(onLocalChanged);
            } else {
                boolean added = FriendsList.addFriend(serverAddress, targetUserName);
                if (!added && !FriendsList.isFriend(serverAddress, targetUserName)) {
                    JOptionPane.showMessageDialog(
                            parent,
                            "Could not add \"" + targetUserName + "\" to your friends list (max "
                                    + FriendsList.MAX_FRIENDS_LIST_SIZE + " users).",
                            "Friends List",
                            JOptionPane.WARNING_MESSAGE
                    );
                } else {
                    notifyLocalChangeIfStandalone(onLocalChanged);
                }
            }
        });
        container.add(friendItem);

        JMenuItem ignoreItem = new JMenuItem(isIgnored ? "Remove from Ignore" : "Add to Ignore");
        ignoreItem.addActionListener(e -> {
            if (isIgnored) {
                IgnoreList.removeIgnoredUser(serverAddress, targetUserName);
                notifyLocalChangeIfStandalone(onLocalChanged);
            } else {
                boolean added = IgnoreList.addIgnoredUser(serverAddress, targetUserName);
                if (!added && !IgnoreList.userIsIgnored(serverAddress, targetUserName)) {
                    JOptionPane.showMessageDialog(
                            parent,
                            "Could not add \"" + targetUserName + "\" to your ignore list (max "
                                    + IgnoreList.MAX_IGNORE_LIST_SIZE + " users).",
                            "Ignore List",
                            JOptionPane.WARNING_MESSAGE
                    );
                } else {
                    notifyLocalChangeIfStandalone(onLocalChanged);
                }
            }
        });
        container.add(ignoreItem);
    }

    private static void notifyLocalChangeIfStandalone(Runnable onLocalChanged) {
        if (MageFrame.getInstance() == null && onLocalChanged != null) {
            onLocalChanged.run();
        }
    }

    private static void applyContextMenuStyle(JPopupMenu menu, JMenuItem headerItem) {
        GUISizeHelper.changePopupMenuFont(menu);
        if (headerItem != null && GUISizeHelper.dialogFont != null) {
            headerItem.setFont(GUISizeHelper.dialogFont.deriveFont(Font.BOLD));
        }
        // Nimbus hardcodes MenuItem[Enabled].textForeground to dark charcoal even on Carbon Fiber dark theme
        if (isDarkThemeTableSurface() && PreferencesDialog.getCurrentTheme() != null) {
            Color textColor = PreferencesDialog.getCurrentTheme().getTextColor();
            if (textColor != null) {
                applyMenuTextForeground(menu, textColor);
            }
        }
    }

    private static void applyMenuTextForeground(JPopupMenu menu, Color textColor) {
        for (Component comp : menu.getComponents()) {
            if (comp instanceof JMenuItem && comp.isEnabled()) {
                comp.setForeground(textColor);
                if (comp instanceof JMenu) {
                    applyMenuTextForeground(((JMenu) comp).getPopupMenu(), textColor);
                }
            }
        }
    }

    /**
     * Wraps an existing table cell renderer so rows matching Friends/Ignore lists paint
     * reliably under Nimbus LAF (including Carbon Fiber and dark translucent tables) while
     * leaving normal rows completely untouched.
     */
    public static DefaultTableCellRenderer createHighlightRenderer(TableCellRenderer delegate,
                                                                   RowRelationProvider relationProvider,
                                                                   boolean forceDarkSurface) {
        return new UserHighlightTableCellRenderer(delegate, relationProvider, forceDarkSurface);
    }

    private static final class UserHighlightTableCellRenderer extends DefaultTableCellRenderer {

        private final TableCellRenderer delegate;
        private final RowRelationProvider relationProvider;
        private final boolean forceDarkSurface;
        // Dedicated non-Synth JLabel guarantees Nimbus respects solid background colors (same pattern as seatsCellRenderer)
        private final JLabel highlightLabel = new JLabel();

        private UserHighlightTableCellRenderer(TableCellRenderer delegate,
                                               RowRelationProvider relationProvider,
                                               boolean forceDarkSurface) {
            this.delegate = delegate;
            this.relationProvider = relationProvider;
            this.forceDarkSurface = forceDarkSurface;
            this.highlightLabel.setOpaque(true);
            this.highlightLabel.setBorder(CELL_PADDING_BORDER);
        }

        @Override
        public void updateUI() {
            super.updateUI();
            if (delegate instanceof Component) {
                SwingUtilities.updateComponentTreeUI((Component) delegate);
            }
            if (highlightLabel != null) {
                highlightLabel.updateUI();
                highlightLabel.setOpaque(true);
                highlightLabel.setBorder(CELL_PADDING_BORDER);
            }
        }

        @Override
        public Component getTableCellRendererComponent(JTable table,
                                                       Object value,
                                                       boolean isSelected,
                                                       boolean hasFocus,
                                                       int row,
                                                       int column) {
            Component comp = delegate != null
                    ? delegate.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
                    : super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            int modelRow = MageTable.getModelRowFromView(table, row);
            if (modelRow < 0) {
                return comp;
            }

            UserRelation relation = relationProvider.getRelation(table, modelRow);
            if (relation == null || relation == UserRelation.NONE) {
                return comp;
            }

            boolean darkSurface = forceDarkSurface || isDarkThemeTableSurface();
            Color bg = getHighlightBackground(relation, darkSurface, isSelected, table.getSelectionBackground());
            Color fg = getHighlightForeground(relation, darkSurface, isSelected, bg);

            if (comp instanceof JLabel) {
                JLabel src = (JLabel) comp;
                highlightLabel.setText(src.getText());
                highlightLabel.setIcon(src.getIcon());
                highlightLabel.setHorizontalAlignment(src.getHorizontalAlignment());
                highlightLabel.setVerticalAlignment(src.getVerticalAlignment());
                highlightLabel.setFont(src.getFont());
                highlightLabel.setToolTipText(src.getToolTipText());
                highlightLabel.setComponentOrientation(src.getComponentOrientation());
                highlightLabel.setBackground(bg);
                highlightLabel.setForeground(fg);
                return highlightLabel;
            }

            if (comp instanceof JComponent) {
                ((JComponent) comp).setOpaque(true);
            }
            comp.setBackground(bg);
            comp.setForeground(fg);
            return comp;
        }
    }
}
