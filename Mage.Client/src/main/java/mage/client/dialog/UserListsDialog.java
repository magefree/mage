package mage.client.dialog;

import mage.client.MageFrame;
import mage.client.components.MageEditorPane;
import mage.client.util.FriendsList;
import mage.client.util.GUISizeHelper;
import mage.client.util.IgnoreList;
import mage.client.util.SettingsManager;
import mage.client.util.gui.GuiDisplayUtil;
import org.apache.log4j.Logger;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import javax.swing.text.BadLocationException;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * App GUI: dialog to view and edit per-server friends and ignore lists.
 *
 * @author JayDi85
 */
public class UserListsDialog extends MageDialog {

    private static final Logger logger = Logger.getLogger(UserListsDialog.class);

    public static final int TAB_FRIENDS = 0;
    public static final int TAB_IGNORE = 1;

    private static final Dimension BASE_DIALOG_SIZE = new Dimension(540, 520);
    private static final Dimension BASE_DIALOG_MIN_SIZE = new Dimension(420, 340);
    private static final int BASE_PADDING = 8;
    private static final int BASE_SEARCH_GAP = 6;

    private static final String FRIENDS_TAB_DESCRIPTION =
            "All players on your friends list are highlighted in green in the lobby and players list "
                    + "(purple if a table also has an ignored player), and you can see their online status.";
    private static final String IGNORE_TAB_DESCRIPTION =
            "All players on your ignore list can't send you chat messages, can't join your tables, "
                    + "and are highlighted in red in the lobby and players list (purple if a table also has a friend).";

    private static final Comparator<String> USERNAME_COMPARATOR =
            String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder());

    private final JPanel rootPanel;
    private final JPanel topPanel;
    private final JPanel searchPanel;
    private final JPanel friendsTabPanel;
    private final JPanel ignoreTabPanel;
    private final JPanel bottomPanel;
    private final JPanel buttonsPanel;
    private final Component buttonsGap;

    private final JLabel lblServerInfo;
    private final JLabel lblSearch;
    private final JTextField txtSearch;
    private final JButton btnFindNext;
    private final JButton btnSearchClear;
    private final JLabel lblSearchStatus;
    private final JButton btnAddFromSearch;

    private final JTabbedPane tabbedPane;
    private final MageEditorPane txtFriendsDescription;
    private final JTextArea txtFriends;
    private final JScrollPane scrollFriends;
    private final MageEditorPane txtIgnoreDescription;
    private final JTextArea txtIgnore;
    private final JScrollPane scrollIgnore;

    private final JLabel lblStatus;
    private final JButton btnSave;
    private final JButton btnClose;

    private String serverAddress = "";
    private Set<String> onlineUsers = Collections.emptySet();
    private Set<String> savedFriends = Collections.emptySet();
    private Set<String> savedIgnored = Collections.emptySet();
    private boolean updatingText = false;
    private boolean hasUnsavedChanges = false;
    private float appliedGuiScale = 0f;

    static final class SearchMatch {
        final int lineStart;
        final int lineEnd;
        final int matchIndex;
        final int totalMatches;

        SearchMatch(int lineStart, int lineEnd, int matchIndex, int totalMatches) {
            this.lineStart = lineStart;
            this.lineEnd = lineEnd;
            this.matchIndex = matchIndex;
            this.totalMatches = totalMatches;
        }
    }

    static final class ValidationResult {
        final boolean valid;
        final String errorMessage;
        final String invalidEntry;

        private ValidationResult(boolean valid, String errorMessage, String invalidEntry) {
            this.valid = valid;
            this.errorMessage = errorMessage;
            this.invalidEntry = invalidEntry;
        }

        static ValidationResult ok() {
            return new ValidationResult(true, null, null);
        }

        static ValidationResult error(String message, String invalidEntry) {
            return new ValidationResult(false, message, invalidEntry);
        }
    }

    public UserListsDialog() {
        setTitle("User Lists");
        setResizable(true);
        setClosable(true);
        setMaximizable(false);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setModal(false);

        rootPanel = new JPanel(new BorderLayout(BASE_PADDING, BASE_PADDING));
        rootPanel.setBorder(new EmptyBorder(BASE_PADDING, BASE_PADDING, BASE_PADDING, BASE_PADDING));

        // Top panel: server info + search bar
        topPanel = new JPanel(new BorderLayout(BASE_PADDING, BASE_PADDING));

        lblServerInfo = new JLabel();
        topPanel.add(lblServerInfo, BorderLayout.NORTH);

        searchPanel = new JPanel(new GridBagLayout());
        lblSearch = new JLabel("Search:");
        txtSearch = new JTextField();
        txtSearch.setToolTipText("Find a username in the active list (Enter for next match)");
        btnFindNext = new JButton("Next");
        btnFindNext.setToolTipText("Select next matching username");
        btnFindNext.setEnabled(false);
        btnSearchClear = new JButton("Clear");
        btnSearchClear.setToolTipText("Clear search text");
        lblSearchStatus = new JLabel("");
        lblSearchStatus.setVisible(false);
        btnAddFromSearch = new JButton("Add");
        btnAddFromSearch.setToolTipText("Add the searched username to the current list");
        btnAddFromSearch.setVisible(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, BASE_SEARCH_GAP);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        searchPanel.add(lblSearch, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        searchPanel.add(txtSearch, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.NONE;
        searchPanel.add(btnFindNext, gbc);

        gbc.gridx = 3;
        searchPanel.add(btnAddFromSearch, gbc);

        gbc.gridx = 4;
        gbc.insets = new Insets(0, 0, 0, 0);
        searchPanel.add(btnSearchClear, gbc);

        gbc.gridx = 5;
        gbc.insets = new Insets(0, BASE_SEARCH_GAP, 0, 0);
        searchPanel.add(lblSearchStatus, gbc);

        topPanel.add(searchPanel, BorderLayout.SOUTH);
        rootPanel.add(topPanel, BorderLayout.NORTH);

        // Center panel: tabs with descriptions and Friends / Ignore text areas
        tabbedPane = new JTabbedPane();

        txtFriendsDescription = createDescriptionArea(FRIENDS_TAB_DESCRIPTION);
        txtFriends = createListTextArea();
        scrollFriends = new JScrollPane(txtFriends);
        friendsTabPanel = createListTabPanel(txtFriendsDescription, scrollFriends);
        tabbedPane.addTab(formatFriendsTabTitle(0, 0), friendsTabPanel);

        txtIgnoreDescription = createDescriptionArea(IGNORE_TAB_DESCRIPTION);
        txtIgnore = createListTextArea();
        scrollIgnore = new JScrollPane(txtIgnore);
        ignoreTabPanel = createListTabPanel(txtIgnoreDescription, scrollIgnore);
        tabbedPane.addTab(formatIgnoreTabTitle(0), ignoreTabPanel);

        rootPanel.add(tabbedPane, BorderLayout.CENTER);

        // Bottom panel: status label (left/center), Save / Close buttons (right)
        bottomPanel = new JPanel(new BorderLayout(BASE_PADDING, 0));

        lblStatus = new JLabel("");
        bottomPanel.add(lblStatus, BorderLayout.CENTER);

        buttonsPanel = new JPanel();
        buttonsPanel.setLayout(new BoxLayout(buttonsPanel, BoxLayout.X_AXIS));
        btnSave = new JButton("Save");
        btnClose = new JButton("Close");
        buttonsGap = Box.createHorizontalStrut(BASE_PADDING);
        buttonsPanel.add(btnSave);
        buttonsPanel.add(buttonsGap);
        buttonsPanel.add(btnClose);
        bottomPanel.add(buttonsPanel, BorderLayout.EAST);

        rootPanel.add(bottomPanel, BorderLayout.SOUTH);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(rootPanel, BorderLayout.CENTER);

        initListeners();
        changeGUISize();
    }

    private static MageEditorPane createDescriptionArea(String text) {
        MageEditorPane pane = new MageEditorPane() {
            @Override
            public void updateUI() {
                super.updateUI();
                enableTextLabelMode();
            }

            @Override
            public Dimension getPreferredSize() {
                Container parent = getParent();
                if (parent != null && parent.getWidth() > 0 && getUI() != null) {
                    Insets insets = parent.getInsets();
                    int availWidth = parent.getWidth() - insets.left - insets.right;
                    if (availWidth > 0) {
                        getUI().getRootView(this).setSize(availWidth, Float.MAX_VALUE);
                    }
                }
                return super.getPreferredSize();
            }
        };
        pane.setEditable(false);
        pane.enableTextLabelMode();
        pane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        updateDescriptionText(pane, text);
        return pane;
    }

    private static void updateDescriptionText(MageEditorPane pane, String text) {
        Color textColor = PreferencesDialog.getCurrentTheme().getTextColor();
        String hexColor = String.format("#%02x%02x%02x", textColor.getRed(), textColor.getGreen(), textColor.getBlue());
        pane.setText("<html><body style='margin:0; color:" + hexColor + ";'>" + text + "</body></html>");
    }

    private static JPanel createListTabPanel(MageEditorPane descriptionArea, JScrollPane scrollPane) {
        JPanel panel = new JPanel(new BorderLayout(0, BASE_PADDING));
        panel.setBorder(new EmptyBorder(BASE_PADDING, BASE_PADDING, BASE_PADDING, BASE_PADDING));
        panel.add(descriptionArea, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                panel.revalidate();
            }
        });
        return panel;
    }

    private static JTextArea createListTextArea() {
        JTextArea area = new JTextArea();
        area.setLineWrap(false);
        area.setWrapStyleWord(false);
        return area;
    }

    private void initListeners() {
        DocumentListener listChangeListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onListTextChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onListTextChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onListTextChanged();
            }
        };
        txtFriends.getDocument().addDocumentListener(listChangeListener);
        txtIgnore.getDocument().addDocumentListener(listChangeListener);

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                performSearch(false);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                performSearch(false);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                performSearch(false);
            }
        });
        txtSearch.addActionListener(e -> performSearch(true));
        btnFindNext.addActionListener(e -> performSearch(true));
        btnAddFromSearch.addActionListener(e -> onAddFromSearch());
        btnSearchClear.addActionListener(e -> {
            txtSearch.setText("");
            clearSearchState();
            txtSearch.requestFocusInWindow();
        });

        tabbedPane.addChangeListener(e -> {
            if (!txtSearch.getText().trim().isEmpty()) {
                performSearch(false);
            } else {
                clearSearchState();
            }
        });

        btnSave.addActionListener(e -> onSave());
        btnClose.addActionListener(e -> onCancel());

        addInternalFrameListener(new InternalFrameAdapter() {
            @Override
            public void internalFrameClosing(InternalFrameEvent e) {
                onCancel();
            }
        });

        // Close on "ESC"
        registerKeyboardAction(
                e -> onCancel(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT
        );

        // Focus search field on Ctrl+F
        registerKeyboardAction(
                e -> {
                    txtSearch.requestFocusInWindow();
                    txtSearch.selectAll();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT
        );
    }

    public void showDialog(String serverAddress, Collection<String> currentOnlineUsers) {
        showDialog(serverAddress, currentOnlineUsers, -1);
    }

    public void showDialog(String serverAddress, Collection<String> currentOnlineUsers, int tabIndex) {
        String normalizedServer = serverAddress == null ? "" : serverAddress.trim();
        if (isVisible() && normalizedServer.equals(this.serverAddress)) {
            updateOnlineUsers(currentOnlineUsers);
            if (tabIndex >= 0) {
                selectTab(tabIndex);
            }
            this.setVisible(true);
            return;
        }

        loadLists(normalizedServer, currentOnlineUsers);
        if (tabIndex >= 0) {
            selectTab(tabIndex);
        }

        this.changeGUISize();
        if (getWidth() == 0 || getHeight() == 0) {
            applyScaledSize();
        }

        // windows settings
        MageFrame.getDesktop().remove(this);
        MageFrame.getDesktop().add(this, this.isModal() ? JLayeredPane.MODAL_LAYER : JLayeredPane.PALETTE_LAYER);
        this.makeWindowCentered();

        this.setVisible(true);
    }

    void loadLists(String serverAddress, Collection<String> currentOnlineUsers) {
        this.serverAddress = serverAddress == null ? "" : serverAddress.trim();
        this.onlineUsers = copyUsers(currentOnlineUsers);

        setTitle("User Lists - " + this.serverAddress);
        lblServerInfo.setText("Server: " + this.serverAddress + "   (one username per line)");

        reloadListsFromPreferences();
        txtSearch.setText("");
        clearSearchState();
    }

    public void updateOnlineUsers(Collection<String> currentOnlineUsers) {
        this.onlineUsers = copyUsers(currentOnlineUsers);
        updateTabTitles();
    }

    public void selectTab(int tabIndex) {
        if (tabIndex >= 0 && tabIndex < tabbedPane.getTabCount()) {
            tabbedPane.setSelectedIndex(tabIndex);
        }
    }

    public String getServerAddress() {
        return serverAddress;
    }

    public boolean hasUnsavedChanges() {
        return hasUnsavedChanges;
    }

    private void reloadListsFromPreferences() {
        Set<String> friends = FriendsList.getFriends(this.serverAddress);
        Set<String> ignored = IgnoreList.getIgnoredUsers(this.serverAddress);
        savedFriends = new HashSet<>(friends);
        savedIgnored = new HashSet<>(ignored);

        updatingText = true;
        try {
            txtFriends.setText(formatUsernamesForEditor(friends));
            txtFriends.setCaretPosition(0);

            txtIgnore.setText(formatUsernamesForEditor(ignored));
            txtIgnore.setCaretPosition(0);
        } finally {
            updatingText = false;
        }

        hasUnsavedChanges = false;
        lblStatus.setText("");
        updateTabTitles(friends, ignored);
    }

    private void onListTextChanged() {
        if (updatingText) {
            return;
        }
        Set<String> friends = parseUsernames(txtFriends.getText());
        Set<String> ignored = parseUsernames(txtIgnore.getText());
        updateDirtyState(friends, ignored);
        updateTabTitles(friends, ignored);
        refreshSearchStatusWithoutMovingCaret();
    }

    private void updateDirtyState(Set<String> currentFriends, Set<String> currentIgnored) {
        hasUnsavedChanges = !currentFriends.equals(savedFriends) || !currentIgnored.equals(savedIgnored);
        lblStatus.setText(hasUnsavedChanges ? "Unsaved changes" : "");
    }

    private void updateTabTitles() {
        updateTabTitles(parseUsernames(txtFriends.getText()), parseUsernames(txtIgnore.getText()));
    }

    private void updateTabTitles(Set<String> friends, Set<String> ignored) {
        int onlineFriends = countOnlineUsers(friends, this.onlineUsers);
        tabbedPane.setTitleAt(TAB_FRIENDS, formatFriendsTabTitle(friends.size(), onlineFriends));
        tabbedPane.setTitleAt(TAB_IGNORE, formatIgnoreTabTitle(ignored.size()));
    }

    private void onAddFromSearch() {
        String entry = txtSearch.getText().trim();
        if (entry.isEmpty()) {
            return;
        }

        boolean isIgnoreTab = tabbedPane.getSelectedIndex() == TAB_IGNORE;
        JTextArea textArea = getActiveTextArea();
        String listName = isIgnoreTab ? "Ignore list" : "Friends list";
        int maxSize = isIgnoreTab ? IgnoreList.MAX_IGNORE_LIST_SIZE : FriendsList.MAX_FRIENDS_LIST_SIZE;

        Set<String> candidate = parseUsernames(textArea.getText());
        if (candidate.contains(entry)) {
            performSearch(false);
            return;
        }
        candidate.add(entry);
        ValidationResult validation = validateUsernames(listName, candidate, maxSize);
        if (!validation.valid) {
            JOptionPane.showMessageDialog(
                    MageFrame.getDesktop(),
                    validation.errorMessage,
                    "Invalid Entry",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String currentText = textArea.getText();
        String updatedText;
        if (currentText.trim().isEmpty()) {
            updatedText = entry;
        } else if (currentText.endsWith("\n")) {
            updatedText = currentText + entry;
        } else {
            updatedText = currentText + "\n" + entry;
        }

        textArea.setText(updatedText);
        performSearch(false);
    }

    private boolean onSave() {
        Set<String> friends = parseUsernames(txtFriends.getText());
        ValidationResult friendsValidation = validateUsernames("Friends list", friends, FriendsList.MAX_FRIENDS_LIST_SIZE);
        if (!friendsValidation.valid) {
            handleValidationError(TAB_FRIENDS, txtFriends, friendsValidation);
            return false;
        }

        Set<String> ignored = parseUsernames(txtIgnore.getText());
        ValidationResult ignoreValidation = validateUsernames("Ignore list", ignored, IgnoreList.MAX_IGNORE_LIST_SIZE);
        if (!ignoreValidation.valid) {
            handleValidationError(TAB_IGNORE, txtIgnore, ignoreValidation);
            return false;
        }

        try {
            FriendsList.setFriends(this.serverAddress, friends);
            IgnoreList.setIgnoredUsers(this.serverAddress, ignored);
        } catch (BackingStoreException ex) {
            logger.error("Error saving user lists for server " + this.serverAddress, ex);
            JOptionPane.showMessageDialog(
                    MageFrame.getDesktop(),
                    "Could not save user lists: " + ex.getMessage(),
                    "Save Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return false;
        }

        savedFriends = new HashSet<>(friends);
        savedIgnored = new HashSet<>(ignored);

        updatingText = true;
        try {
            txtFriends.setText(formatUsernamesForEditor(friends));
            txtFriends.setCaretPosition(0);

            txtIgnore.setText(formatUsernamesForEditor(ignored));
            txtIgnore.setCaretPosition(0);
        } finally {
            updatingText = false;
        }

        hasUnsavedChanges = false;
        lblStatus.setText("Saved");
        updateTabTitles(friends, ignored);
        if (!txtSearch.getText().trim().isEmpty()) {
            performSearch(false);
        }
        return true;
    }

    private void handleValidationError(int tabIndex, JTextArea textArea, ValidationResult validation) {
        tabbedPane.setSelectedIndex(tabIndex);
        if (validation.invalidEntry != null) {
            SearchMatch match = findMatch(textArea.getText(), validation.invalidEntry, 0);
            if (match != null) {
                selectAndScrollToMatch(textArea, match);
            }
        }
        JOptionPane.showMessageDialog(
                MageFrame.getDesktop(),
                validation.errorMessage,
                "Invalid Entry",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private void onCancel() {
        if (hasUnsavedChanges) {
            int choice = JOptionPane.showConfirmDialog(
                    MageFrame.getDesktop(),
                    "You have unsaved changes. Save before closing?",
                    "Unsaved Changes",
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (!applyCloseConfirmationChoice(choice)) {
                return;
            }
        }
        this.hideDialog();
    }

    boolean applyCloseConfirmationChoice(int choice) {
        if (choice == JOptionPane.YES_OPTION) {
            return onSave();
        }
        return choice == JOptionPane.NO_OPTION;
    }

    private JTextArea getActiveTextArea() {
        return tabbedPane.getSelectedIndex() == TAB_IGNORE ? txtIgnore : txtFriends;
    }

    private void performSearch(boolean findNext) {
        String query = txtSearch.getText().trim();
        if (query.isEmpty()) {
            clearSearchState();
            return;
        }

        JTextArea textArea = getActiveTextArea();
        String text = textArea.getText();
        int startOffset = 0;
        if (findNext) {
            int selectionEnd = Math.max(textArea.getCaretPosition(), textArea.getSelectionEnd());
            // advance past current line so Find Next always moves to the following matching entry
            int nextNewLine = text.indexOf('\n', Math.min(selectionEnd, text.length()));
            startOffset = (nextNewLine >= 0) ? (nextNewLine + 1) : text.length();
        }

        SearchMatch match = findMatch(text, query, startOffset);
        if (match == null) {
            setSearchState("Not found", false, true);
            return;
        }

        selectAndScrollToMatch(textArea, match);
        setSearchState(match.matchIndex + " / " + match.totalMatches, true, false);
    }

    private void refreshSearchStatusWithoutMovingCaret() {
        String query = txtSearch.getText().trim();
        if (query.isEmpty()) {
            clearSearchState();
            return;
        }
        SearchMatch match = findMatch(getActiveTextArea().getText(), query, 0);
        if (match == null) {
            setSearchState("Not found", false, true);
        } else {
            setSearchState(match.matchIndex + " / " + match.totalMatches, true, false);
        }
    }

    private void clearSearchState() {
        setSearchState("", false, false);
    }

    private void setSearchState(String statusText, boolean hasMatches, boolean canAdd) {
        String value = (statusText == null) ? "" : statusText;
        lblSearchStatus.setText(value);
        lblSearchStatus.setVisible(!value.isEmpty());
        // Swap Add into Next's slot when search finds nothing so the search bar stays compact even at minimum width
        btnFindNext.setVisible(!canAdd);
        btnFindNext.setEnabled(hasMatches);
        btnAddFromSearch.setVisible(canAdd);
        searchPanel.revalidate();
        searchPanel.repaint();
    }

    private void selectAndScrollToMatch(JTextArea textArea, SearchMatch match) {
        textArea.setCaretPosition(match.lineStart);
        textArea.moveCaretPosition(match.lineEnd);
        textArea.getCaret().setSelectionVisible(true);
        // Ensure viewport has updated view size before scrolling (e.g., right after appending a new line via Add)
        Container parent = textArea.getParent();
        if (parent != null) {
            Dimension pref = textArea.getPreferredSize();
            textArea.setSize(
                    Math.max(parent.getWidth(), pref.width),
                    Math.max(parent.getHeight(), pref.height)
            );
            parent.validate();
        }
        try {
            Rectangle startRect = textArea.modelToView(match.lineStart);
            Rectangle endRect = textArea.modelToView(match.lineEnd);
            if (startRect != null) {
                Rectangle targetRect = endRect != null ? startRect.union(endRect) : startRect;
                textArea.scrollRectToVisible(targetRect);
            }
        } catch (BadLocationException ignored) {
        }
    }

    @Override
    public void changeGUISize() {
        super.changeGUISize();

        Font font = GUISizeHelper.dialogFont;
        int padding = GUISizeHelper.dialogGuiScaleSize(BASE_PADDING);
        int searchGap = GUISizeHelper.dialogGuiScaleSize(BASE_SEARCH_GAP);
        int scrollBarSize = GUISizeHelper.scrollBarSize;

        rootPanel.setBorder(new EmptyBorder(padding, padding, padding, padding));
        ((BorderLayout) rootPanel.getLayout()).setHgap(padding);
        ((BorderLayout) rootPanel.getLayout()).setVgap(padding);
        ((BorderLayout) topPanel.getLayout()).setHgap(padding);
        ((BorderLayout) topPanel.getLayout()).setVgap(padding);

        updateTabPanelSpacing(friendsTabPanel, padding);
        updateTabPanelSpacing(ignoreTabPanel, padding);

        ((BorderLayout) bottomPanel.getLayout()).setHgap(padding);
        Dimension gapDim = new Dimension(padding, 0);
        buttonsGap.setMinimumSize(gapDim);
        buttonsGap.setPreferredSize(gapDim);
        buttonsGap.setMaximumSize(gapDim);

        GridBagLayout searchLayout = (GridBagLayout) searchPanel.getLayout();
        updateSearchInsets(searchLayout, lblSearch, new Insets(0, 0, 0, searchGap));
        updateSearchInsets(searchLayout, txtSearch, new Insets(0, 0, 0, searchGap));
        updateSearchInsets(searchLayout, btnFindNext, new Insets(0, 0, 0, searchGap));
        updateSearchInsets(searchLayout, btnAddFromSearch, new Insets(0, 0, 0, searchGap));
        updateSearchInsets(searchLayout, btnSearchClear, new Insets(0, 0, 0, 0));
        updateSearchInsets(searchLayout, lblSearchStatus, new Insets(0, searchGap, 0, 0));

        lblServerInfo.setFont(font);
        lblSearch.setFont(font);
        txtSearch.setFont(font);
        btnFindNext.setFont(font);
        btnSearchClear.setFont(font);
        lblSearchStatus.setFont(font);
        btnAddFromSearch.setFont(font);

        tabbedPane.setFont(font);
        txtFriendsDescription.changeGUISize(font);
        txtIgnoreDescription.changeGUISize(font);
        updateDescriptionText(txtFriendsDescription, FRIENDS_TAB_DESCRIPTION);
        updateDescriptionText(txtIgnoreDescription, IGNORE_TAB_DESCRIPTION);
        txtFriends.setFont(font);
        txtIgnore.setFont(font);

        scrollFriends.getVerticalScrollBar().setPreferredSize(new Dimension(scrollBarSize, 0));
        scrollFriends.getHorizontalScrollBar().setPreferredSize(new Dimension(0, scrollBarSize));
        scrollIgnore.getVerticalScrollBar().setPreferredSize(new Dimension(scrollBarSize, 0));
        scrollIgnore.getHorizontalScrollBar().setPreferredSize(new Dimension(0, scrollBarSize));

        lblStatus.setFont(font);
        btnSave.setFont(font);
        btnClose.setFont(font);

        setMinimumSize(GUISizeHelper.dialogGuiScaleSize(BASE_DIALOG_MIN_SIZE));

        if (Float.compare(GUISizeHelper.dialogGuiScale, appliedGuiScale) != 0) {
            applyScaledSize();
            appliedGuiScale = GUISizeHelper.dialogGuiScale;
        }

        revalidate();
        repaint();
    }

    private void applyScaledSize() {
        Dimension scaled = GUISizeHelper.dialogGuiScaleSize(BASE_DIALOG_SIZE);
        int screenWidth = SettingsManager.instance.getScreenWidth();
        int screenHeight = SettingsManager.instance.getScreenHeight();
        if (screenWidth > 0 && screenHeight > 0) {
            scaled = new Dimension(
                    Math.min(scaled.width, Math.max(200, screenWidth - 40)),
                    Math.min(scaled.height, Math.max(200, screenHeight - 40))
            );
        }
        setSize(scaled);
        if (isVisible() && getGraphicsConfiguration() != null) {
            Point location = getLocation();
            GuiDisplayUtil.keepComponentInsideScreen(location.x, location.y, this);
        }
    }

    private static void updateTabPanelSpacing(JPanel tabPanel, int padding) {
        tabPanel.setBorder(new EmptyBorder(padding, padding, padding, padding));
        ((BorderLayout) tabPanel.getLayout()).setVgap(padding);
    }

    private static void updateSearchInsets(GridBagLayout layout, Component comp, Insets insets) {
        GridBagConstraints c = layout.getConstraints(comp);
        c.insets = insets;
        layout.setConstraints(comp, c);
    }

    private static Set<String> copyUsers(Collection<String> users) {
        if (users == null || users.isEmpty()) {
            return Collections.emptySet();
        }
        return new HashSet<>(users);
    }

    static String formatFriendsTabTitle(int totalCount, int onlineCount) {
        return String.format("Friends (%d, %d online)", totalCount, onlineCount);
    }

    static String formatIgnoreTabTitle(int totalCount) {
        return String.format("Ignore (%d)", totalCount);
    }

    static String formatUsernamesForEditor(Collection<String> usernames) {
        if (usernames == null || usernames.isEmpty()) {
            return "";
        }
        List<String> sorted = new ArrayList<>(usernames);
        sorted.sort(USERNAME_COMPARATOR);
        return String.join("\n", sorted);
    }

    static Set<String> parseUsernames(String text) {
        Set<String> result = new LinkedHashSet<>();
        if (text == null || text.isEmpty()) {
            return result;
        }
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    static int countOnlineUsers(Collection<String> listUsers, Collection<String> onlineUsers) {
        if (listUsers == null || listUsers.isEmpty() || onlineUsers == null || onlineUsers.isEmpty()) {
            return 0;
        }
        Set<String> listLower = new HashSet<>(listUsers.size());
        for (String user : listUsers) {
            if (user != null && !user.isEmpty()) {
                listLower.add(user.toLowerCase(Locale.ROOT));
            }
        }
        Set<String> matchedOnline = new HashSet<>();
        for (String onlineUser : onlineUsers) {
            if (onlineUser != null && listLower.contains(onlineUser.toLowerCase(Locale.ROOT))) {
                matchedOnline.add(onlineUser);
            }
        }
        return matchedOnline.size();
    }

    static ValidationResult validateUsernames(String listName, Collection<String> usernames, int maxSize) {
        if (usernames.size() > maxSize) {
            return ValidationResult.error(
                    String.format("%s is too big (%d entries, max %d). Remove some entries before saving.",
                            listName, usernames.size(), maxSize),
                    null
            );
        }
        for (String user : usernames) {
            if (user.indexOf('\0') >= 0) {
                return ValidationResult.error(
                        String.format("%s contains an invalid character in username: \"%s\"",
                                listName, user),
                        user
                );
            }
            if (user.length() > Preferences.MAX_KEY_LENGTH) {
                return ValidationResult.error(
                        String.format("%s contains a username longer than %d characters: \"%s\"",
                                listName, Preferences.MAX_KEY_LENGTH, user),
                        user
                );
            }
        }
        return ValidationResult.ok();
    }

    static SearchMatch findMatch(String text, String query, int startOffset) {
        if (text == null || text.isEmpty() || query == null) {
            return null;
        }
        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        if (normalizedQuery.isEmpty()) {
            return null;
        }

        List<int[]> matches = new ArrayList<>();
        int length = text.length();
        int pos = 0;
        while (pos <= length) {
            int nl = text.indexOf('\n', pos);
            int rawEnd = (nl >= 0) ? nl : length;
            int lineEnd = rawEnd;
            if (lineEnd > pos && text.charAt(lineEnd - 1) == '\r') {
                lineEnd--;
            }
            String line = text.substring(pos, lineEnd);
            if (!line.trim().isEmpty() && line.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
                matches.add(new int[]{pos, lineEnd});
            }
            if (nl < 0) {
                break;
            }
            pos = nl + 1;
        }

        if (matches.isEmpty()) {
            return null;
        }

        int clampedStart = Math.max(0, startOffset);
        for (int i = 0; i < matches.size(); i++) {
            int[] range = matches.get(i);
            if (range[0] >= clampedStart) {
                return new SearchMatch(range[0], range[1], i + 1, matches.size());
            }
        }

        // wrap around to the first match
        int[] first = matches.get(0);
        return new SearchMatch(first[0], first[1], 1, matches.size());
    }

    JTabbedPane getTabbedPane() {
        return tabbedPane;
    }

    JTextArea getFriendsTextArea() {
        return txtFriends;
    }

    JTextArea getIgnoreTextArea() {
        return txtIgnore;
    }

    JTextField getSearchField() {
        return txtSearch;
    }

    JLabel getSearchStatusLabel() {
        return lblSearchStatus;
    }

    JButton getFindNextButton() {
        return btnFindNext;
    }

    JButton getAddFromSearchButton() {
        return btnAddFromSearch;
    }

    JButton getSearchClearButton() {
        return btnSearchClear;
    }

    JButton getSaveButton() {
        return btnSave;
    }

    JButton getCloseButton() {
        return btnClose;
    }
}
