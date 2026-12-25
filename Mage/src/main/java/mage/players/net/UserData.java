package mage.players.net;

import java.io.Serializable;
import java.util.*;

/**
 * User data that is passed during connection to the server.
 *
 * @author ayrat, JayDi85
 */
public class UserData implements Serializable {

    private static final long serialVersionUID = 1L;

    protected int groupId; // visible for all players
    protected int avatarId; // visible for all players
    protected boolean allowRequestShowHandCards; // visible for controlled player only
    protected boolean confirmEmptyManaPool; // visible for controlled player only
    protected UserSkipPrioritySteps userSkipPrioritySteps; // visible for controlled player only
    protected String flagName; // visible for all players
    protected boolean askMoveToGraveOrder; // visible for controlled player only
    protected boolean manaPoolAutomatic; // visible for controlled player only
    protected boolean manaPoolAutomaticRestricted; // visible for controlled player only
    protected boolean passPriorityCast; // visible for controlled player only
    protected boolean passPriorityActivation; // visible for controlled player only
    protected boolean autoOrderTrigger; // visible for controlled player only, auto-order triggers with same rule text
    protected int autoTargetLevel; // visible for controlled player only
    protected boolean useSameSettingsForReplacementEffects; // visible for controlled player only
    protected boolean useFirstManaAbility = false; // visible for controlled player only
    // server-only fields below (never sent in PlayerView, even to the controlled player)
    private String userIdStr; // TODO: delete as un-used or use for hardware id instead?
    protected Map<UUID, Set<UUID>> requestedHandPlayersList; // game -> players list

    protected String matchHistory; // visible for all players
    protected int matchQuitRatio; // visible for all players
    protected String tourneyHistory; // visible for all players
    protected int tourneyQuitRatio; // visible for all players

    private int generalRating; // visible for all players
    private int constructedRating; // visible for all players
    private int limitedRating; // visible for all players

    public UserData(UserGroup userGroup,
                    int avatarId,
                    boolean allowRequestShowHandCards,
                    boolean confirmEmptyManaPool,
                    UserSkipPrioritySteps userSkipPrioritySteps,
                    String flagName,
                    boolean askMoveToGraveOrder,
                    boolean manaPoolAutomatic,
                    boolean manaPoolAutomaticRestricted,
                    boolean passPriorityCast,
                    boolean passPriorityActivation,
                    boolean autoOrderTrigger,
                    int autoTargetLevel,
                    boolean useSameSettingsForReplacementEffects,
                    boolean useFirstManaAbility,
                    String userIdStr) {
        this.groupId = userGroup.getGroupId();
        this.avatarId = avatarId;
        this.allowRequestShowHandCards = allowRequestShowHandCards;
        this.userSkipPrioritySteps = userSkipPrioritySteps;
        this.confirmEmptyManaPool = confirmEmptyManaPool;
        this.flagName = flagName;
        this.askMoveToGraveOrder = askMoveToGraveOrder;
        this.manaPoolAutomatic = manaPoolAutomatic;
        this.manaPoolAutomaticRestricted = manaPoolAutomaticRestricted;
        this.passPriorityCast = passPriorityCast;
        this.passPriorityActivation = passPriorityActivation;
        this.autoOrderTrigger = autoOrderTrigger;
        this.autoTargetLevel = autoTargetLevel;
        this.useSameSettingsForReplacementEffects = useSameSettingsForReplacementEffects;
        this.useFirstManaAbility = useFirstManaAbility;
        this.matchHistory = "";
        this.matchQuitRatio = 0;
        this.tourneyHistory = "";
        this.tourneyQuitRatio = 0;
        this.userIdStr = userIdStr;
        this.requestedHandPlayersList = new HashMap<>();
    }

    public void update(UserData userData) {
        this.groupId = userData.groupId;
        this.avatarId = userData.avatarId;
        this.allowRequestShowHandCards = userData.allowRequestShowHandCards;
        this.userSkipPrioritySteps = userData.userSkipPrioritySteps;
        this.confirmEmptyManaPool = userData.confirmEmptyManaPool;
        this.flagName = userData.flagName;
        this.askMoveToGraveOrder = userData.askMoveToGraveOrder;
        this.manaPoolAutomatic = userData.manaPoolAutomatic;
        this.manaPoolAutomaticRestricted = userData.manaPoolAutomaticRestricted;
        this.passPriorityCast = userData.passPriorityCast;
        this.passPriorityActivation = userData.passPriorityActivation;
        this.autoOrderTrigger = userData.autoOrderTrigger;
        this.autoTargetLevel = userData.autoTargetLevel;
        this.useSameSettingsForReplacementEffects = userData.useSameSettingsForReplacementEffects;
        this.useFirstManaAbility = userData.useFirstManaAbility;
        this.userIdStr = userData.userIdStr;
        // todo: why we don't update user stats here? => can't be updated from client side
    }

    /**
     * Returns a copy containing only public profile fields visible to other players and watchers
     * (no private gameplay settings, hand-request state, or userIdStr).
     */
    public UserData copyPublicOnly() {
        UserData copy = getDefaultUserDataView();
        copy.groupId = this.groupId; // visible for all players
        copy.avatarId = this.avatarId; // visible for all players
        copy.flagName = this.flagName; // visible for all players
        copy.matchHistory = this.matchHistory; // visible for all players
        copy.matchQuitRatio = this.matchQuitRatio; // visible for all players
        copy.tourneyHistory = this.tourneyHistory; // visible for all players
        copy.tourneyQuitRatio = this.tourneyQuitRatio; // visible for all players
        copy.generalRating = this.generalRating; // visible for all players
        copy.constructedRating = this.constructedRating; // visible for all players
        copy.limitedRating = this.limitedRating; // visible for all players
        return copy;
    }

    /**
     * Returns a copy containing public profile fields plus personal gameplay settings visible only
     * to the controlled player (never server-only fields such as userIdStr or requestedHandPlayersList).
     */
    public UserData copyPublicAndMeOnly() {
        UserData copy = copyPublicOnly();
        copy.allowRequestShowHandCards = this.allowRequestShowHandCards; // visible for controlled player only
        copy.confirmEmptyManaPool = this.confirmEmptyManaPool; // visible for controlled player only
        copy.userSkipPrioritySteps = this.userSkipPrioritySteps != null
                ? this.userSkipPrioritySteps.copy()
                : new UserSkipPrioritySteps(); // visible for controlled player only
        copy.askMoveToGraveOrder = this.askMoveToGraveOrder; // visible for controlled player only
        copy.manaPoolAutomatic = this.manaPoolAutomatic; // visible for controlled player only
        copy.manaPoolAutomaticRestricted = this.manaPoolAutomaticRestricted; // visible for controlled player only
        copy.passPriorityCast = this.passPriorityCast; // visible for controlled player only
        copy.passPriorityActivation = this.passPriorityActivation; // visible for controlled player only
        copy.autoOrderTrigger = this.autoOrderTrigger; // visible for controlled player only
        copy.autoTargetLevel = this.autoTargetLevel; // visible for controlled player only
        copy.useSameSettingsForReplacementEffects = this.useSameSettingsForReplacementEffects; // visible for controlled player only
        copy.useFirstManaAbility = this.useFirstManaAbility; // visible for controlled player only
        return copy;
    }

    public static UserData getDefaultUserDataView() {
        return new UserData(
                UserGroup.DEFAULT,
                0,
                false,
                true,
                new UserSkipPrioritySteps(),
                getDefaultFlagName(),
                false,
                true,
                true,
                false,
                false,
                true,
                1,
                true,
                false,
                ""
        );
    }

    public void setGroupId(int groupId) {
        this.groupId = groupId;
    }

    public int getGroupId() {
        return groupId;
    }

    public int getAvatarId() {
        return avatarId;
    }

    public void setAvatarId(int avatarId) {
        this.avatarId = avatarId;
    }

    public boolean isAllowRequestHandToAll() {
        return allowRequestShowHandCards;
    }

    public boolean isAllowRequestHandToPlayer(UUID gameId, UUID requesterPlayerId) {
        // once per game
        boolean allowToPlayer = !requestedHandPlayersList.containsKey(gameId) || !requestedHandPlayersList.get(gameId).contains(requesterPlayerId);
        return isAllowRequestHandToAll() && allowToPlayer;
    }

    public void addPlayerToRequestedHandList(UUID gameId, UUID requesterPlayerId) {
        if (!requestedHandPlayersList.containsKey(gameId)) {
            requestedHandPlayersList.put(gameId, new HashSet<>());
        }
        Set<UUID> requestedPlayers = requestedHandPlayersList.get(gameId);
        requestedPlayers.add(requesterPlayerId);
    }

    public void setAllowRequestShowHandCards(boolean allowRequestShowHandCards) {
        this.allowRequestShowHandCards = allowRequestShowHandCards;
    }

    public void resetRequestedHandPlayersList(UUID gameId) {
        this.requestedHandPlayersList.remove(gameId);
    }

    public UserSkipPrioritySteps getUserSkipPrioritySteps() {
        return userSkipPrioritySteps;
    }

    public void setUserSkipPrioritySteps(UserSkipPrioritySteps userSkipPrioritySteps) {
        this.userSkipPrioritySteps = userSkipPrioritySteps;
    }

    public boolean confirmEmptyManaPool() {
        return confirmEmptyManaPool;
    }

    public void setConfirmEmptyManaPool(boolean confirmEmptyManaPool) {
        this.confirmEmptyManaPool = confirmEmptyManaPool;
    }

    public String getFlagName() {
        return flagName;
    }

    public void setFlagName(String flagName) {
        this.flagName = flagName;
    }

    public boolean askMoveToGraveOrder() {
        return askMoveToGraveOrder;
    }

    public void setAskMoveToGraveOrder(boolean askMoveToGraveOrder) {
        this.askMoveToGraveOrder = askMoveToGraveOrder;
    }

    public boolean isManaPoolAutomatic() {
        return manaPoolAutomatic;
    }

    public void setManaPoolAutomatic(boolean manaPoolAutomatic) {
        this.manaPoolAutomatic = manaPoolAutomatic;
    }

    public boolean isManaPoolAutomaticRestricted() {
        return manaPoolAutomaticRestricted;
    }

    public void setManaPoolAutomaticRestricted(boolean manaPoolAutomaticRestricted) {
        this.manaPoolAutomaticRestricted = manaPoolAutomaticRestricted;
    }

    public boolean isPassPriorityCast() {
        return passPriorityCast;
    }

    public void setPassPriorityCast(boolean passPriorityCast) {
        this.passPriorityCast = passPriorityCast;
    }

    public boolean isPassPriorityActivation() {
        return passPriorityActivation;
    }

    public void setPassPriorityActivation(boolean passPriorityActivation) {
        this.passPriorityActivation = passPriorityActivation;
    }

    public boolean isAutoOrderTrigger() {
        return autoOrderTrigger;
    }

    public void setAutoOrderTrigger(boolean autoOrderTrigger) {
        this.autoOrderTrigger = autoOrderTrigger;
    }

    public int getAutoTargetLevel() {
        return autoTargetLevel;
    }

    public void setAutoTargetLevel(int autoTargetLevel) {
        this.autoTargetLevel = autoTargetLevel;
    }

    public boolean isUseSameSettingsForReplacementEffects() {
        return useSameSettingsForReplacementEffects;
    }

    public boolean isUseFirstManaAbility() {
        return useFirstManaAbility;
    }

    public void setUseFirstManaAbility(boolean useFirstManaAbility) {
        this.useFirstManaAbility = useFirstManaAbility;
    }

    public String getHistory() {
        if (UserGroup.COMPUTER.equals(this.groupId)) { // Why we are checking UserGroup and integer equality??
            return "";
        }
        // todo: add preference to hide rating?
        return "Matches: " + this.matchHistory + " (" + this.matchQuitRatio + "%), Tourneys: " + this.tourneyHistory + " (" + this.tourneyQuitRatio + "%)"
                + ", Constructed Rating: " + getConstructedRating()
                + ", Limited Rating: " + getLimitedRating();
    }

    public void setMatchHistory(String history) {
        this.matchHistory = history;
    }

    public String getMatchHistory() {
        return matchHistory;
    }

    public void setMatchQuitRatio(int ratio) {
        this.matchQuitRatio = ratio;
    }

    public int getMatchQuitRatio() {
        return matchQuitRatio;
    }

    public void setTourneyHistory(String history) {
        this.tourneyHistory = history;
    }

    public String getTourneyHistory() {
        return tourneyHistory;
    }

    public void setTourneyQuitRatio(int ratio) {
        this.tourneyQuitRatio = ratio;
    }

    public int getTourneyQuitRatio() {
        return tourneyQuitRatio;
    }

    public int getGeneralRating() {
        return generalRating;
    }

    public void setGeneralRating(int generalRating) {
        this.generalRating = generalRating;
    }

    public int getConstructedRating() {
        return constructedRating;
    }

    public void setConstructedRating(int constructedRating) {
        this.constructedRating = constructedRating;
    }

    public int getLimitedRating() {
        return limitedRating;
    }

    public void setLimitedRating(int limitedRating) {
        this.limitedRating = limitedRating;
    }

    public static String getDefaultFlagName() {
        return "world.png";
    }
}
