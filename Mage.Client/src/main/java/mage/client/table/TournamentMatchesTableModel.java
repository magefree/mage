package mage.client.table;

import mage.client.util.gui.UserListUiHelper;
import mage.components.table.TableModelWithTooltip;
import mage.view.RoundView;
import mage.view.TournamentGameView;
import mage.view.TournamentView;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * @author JayDi85
 */
public class TournamentMatchesTableModel extends AbstractTableModel implements TableModelWithTooltip {

    public static final int ROUND_COLUMN = 0;
    public static final int PLAYERS_COLUMN = 1;
    public static final int STATE_COLUMN = 2;
    public static final int RESULT_COLUMN = 3;
    public static final int ACTION_COLUMN = 4; // column the action is located

    private final String[] columnNames = new String[]{"Round", "Players", "State", "Result", "Action"};
    private final Function<TournamentGameView, UserListUiHelper.TableUsersRelation> matchRelationResolver;
    private TournamentGameView[] games = new TournamentGameView[0];
    private boolean watchingAllowed;
    private boolean loadedOnce = false;

    public TournamentMatchesTableModel() {
        this(null);
    }

    public TournamentMatchesTableModel(Function<TournamentGameView, UserListUiHelper.TableUsersRelation> matchRelationResolver) {
        this.matchRelationResolver = matchRelationResolver;
    }

    public boolean loadData(TournamentView tournament) {
        List<TournamentGameView> views = new ArrayList<>();
        boolean newWatchingAllowed = tournament.isWatchingAllowed();
        for (RoundView round : tournament.getRounds()) {
            views.addAll(round.getGames());
        }
        TournamentGameView[] newGames = views.toArray(new TournamentGameView[0]);
        boolean changed = !loadedOnce || watchingAllowed != newWatchingAllowed || !gamesEqual(games, newGames);
        watchingAllowed = newWatchingAllowed;
        games = newGames;
        loadedOnce = true;
        if (changed) {
            this.fireTableDataChanged();
        }
        return changed;
    }

    private static boolean gamesEqual(TournamentGameView[] a, TournamentGameView[] b) {
        if (a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            TournamentGameView g1 = a[i];
            TournamentGameView g2 = b[i];
            if (g1.getRoundNum() != g2.getRoundNum()
                    || !Objects.equals(g1.getMatchId(), g2.getMatchId())
                    || !Objects.equals(g1.getGameId(), g2.getGameId())
                    || !Objects.equals(g1.getTableId(), g2.getTableId())
                    || !Objects.equals(g1.getPlayers(), g2.getPlayers())
                    || !Objects.equals(g1.getState(), g2.getState())
                    || !Objects.equals(g1.getResult(), g2.getResult())) {
                return false;
            }
        }
        return true;
    }

    public TournamentGameView getGame(int row) {
        if (row < 0 || row >= this.games.length) {
            return null;
        }
        return this.games[row];
    }

    public String getTableAndGameInfo(int row) {
        return this.games[row].getTableId().toString() + ";" + games[row].toString();
    }

    public String findTableAndGameInfoByRow(int row) {
        if (row >= 0 && row < this.games.length) {
            return getTableAndGameInfo(row);
        } else {
            return null;
        }
    }

    public int findRowByTableAndGameInfo(String tableAndGame) {
        for (int i = 0; i < this.games.length; i++) {
            String rowID = this.games[i].getTableId().toString() + ";" + this.games[i].toString();
            if (tableAndGame.equals(rowID)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int getRowCount() {
        return games.length;
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        if (rowIndex < 0 || rowIndex >= games.length) {
            return "";
        }
        TournamentGameView game = games[rowIndex];
        switch (columnIndex) {
            case ROUND_COLUMN:
                return Integer.toString(game.getRoundNum());
            case PLAYERS_COLUMN:
                return game.getPlayers();
            case STATE_COLUMN:
                return game.getState();
            case RESULT_COLUMN:
                return game.getResult();
            case ACTION_COLUMN:
                if (watchingAllowed && game.getState() != null && game.getState().startsWith("Dueling")) {
                    return "Watch";
                }
                return "";
            case 5:
                return game.getTableId() != null ? game.getTableId().toString() : "";
            case 6:
                return game.getMatchId() != null ? game.getMatchId().toString() : "";
            case 7:
                return game.getGameId() != null ? game.getGameId().toString() : "";
            default:
                return "";
        }
    }

    @Override
    public String getTooltipAt(int rowIndex, int columnIndex) {
        if (rowIndex < 0 || rowIndex >= games.length) {
            return null;
        }
        TournamentGameView game = games[rowIndex];
        switch (columnIndex) {
            case ROUND_COLUMN:
                return "Round " + game.getRoundNum();
            case PLAYERS_COLUMN:
                String players = nonEmptyOrNull(game.getPlayers());
                if (players == null) {
                    return null;
                }
                if (matchRelationResolver != null) {
                    return UserListUiHelper.formatTablePlayersTooltip(players, matchRelationResolver.apply(game));
                }
                return players;
            case STATE_COLUMN:
                return nonEmptyOrNull(game.getState());
            case RESULT_COLUMN:
                return nonEmptyOrNull(game.getResult());
            case ACTION_COLUMN:
                Object action = getValueAt(rowIndex, ACTION_COLUMN);
                return "Watch".equals(action) ? "Watch this tournament game" : null;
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
        return String.class;
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        if (columnIndex != ACTION_COLUMN) {
            return false;
        }
        Object action = getValueAt(rowIndex, ACTION_COLUMN);
        return action != null && !action.toString().isEmpty();
    }

}
