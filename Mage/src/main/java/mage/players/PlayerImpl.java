package mage.players;

import java.io.Serializable;
import java.util.*;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import org.apache.log4j.Logger;

import com.google.common.collect.ImmutableMap;

import mage.*;
import mage.abilities.*;
import mage.abilities.ActivatedAbility.ActivationStatus;
import mage.abilities.common.PassAbility;
import mage.abilities.common.PlayLandAsCommanderAbility;
import mage.abilities.common.WhileSearchingPlayFromLibraryAbility;
import mage.abilities.costs.*;
import mage.abilities.costs.mana.AlternateManaPaymentAbility;
import mage.abilities.costs.mana.ManaCost;
import mage.abilities.costs.mana.ManaCosts;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.RestrictionEffect;
import mage.abilities.effects.RestrictionUntapNotMoreThanEffect;
import mage.abilities.keyword.*;
import mage.abilities.mana.ActivatedManaAbilityImpl;
import mage.abilities.mana.ManaOptions;
import mage.cards.*;
import mage.cards.decks.Deck;
import mage.choices.Choice;
import mage.choices.ChoiceImpl;
import mage.constants.*;
import mage.counters.Counter;
import mage.counters.CounterType;
import mage.counters.Counters;
import mage.designations.Designation;
import mage.designations.DesignationType;
import mage.designations.Speed;
import mage.filter.FilterCard;
import mage.filter.FilterMana;
import mage.filter.StaticFilters;
import mage.filter.common.FilterControlledPermanent;
import mage.filter.common.FilterCreatureForCombat;
import mage.filter.common.FilterCreatureForCombatBlock;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.permanent.PermanentIdPredicate;
import mage.game.*;
import mage.game.combat.CombatGroup;
import mage.game.command.CommandObject;
import mage.game.events.*;
import mage.game.match.MatchPlayer;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentCard;
import mage.game.permanent.PermanentToken;
import mage.game.permanent.token.SquirrelToken;
import mage.game.stack.Spell;
import mage.game.stack.StackAbility;
import mage.game.stack.StackObject;
import mage.game.turn.Step;
import mage.players.net.UserData;
import mage.target.Target;
import mage.target.TargetAmount;
import mage.target.TargetCard;
import mage.target.TargetPermanent;
import mage.target.common.TargetCardInLibrary;
import mage.target.common.TargetControlledCreaturePermanent;
import mage.target.common.TargetDiscard;
import mage.util.CardUtil;
import mage.util.GameLog;
import mage.util.RandomUtil;

/**
 * Server: basic player implementation, shared for human and AI
 * <p>
 * WARNING, if you add new fields then sync it with constructor, restore, reset and init methods
 */
public abstract class PlayerImpl implements Player, Serializable {

    private static final Logger logger = Logger.getLogger(PlayerImpl.class);

    /**
     * During some steps we can't play anything
     */
    static final Map<PhaseStep, Step.StepPart> SILENT_PHASES_STEPS = ImmutableMap.<PhaseStep, Step.StepPart>builder().
            put(PhaseStep.DECLARE_ATTACKERS, Step.StepPart.PRE).build();

    /**
     * Used to cancel waiting requests send to the player
     */
    protected boolean abort;

    protected final UUID playerId;
    protected String name;
    protected boolean human;

    protected int life;
    protected boolean wins;
    protected boolean draws;
    protected boolean loses;

    protected int startingDeckSize;
    protected Library library;
    protected Cards sideboard;
    protected Cards hand;
    protected Graveyard graveyard;
    protected Set<UUID> commandersIds = new HashSet<>();

    protected Abilities<Ability> abilities;
    protected Counters counters;
    protected int landsPlayed;
    protected int landsPerTurn = 1;
    protected int maxHandSize = 7;
    protected int maxAttackedBy = Integer.MAX_VALUE;
    protected ManaPool manaPool;

    // priority control
    protected boolean passed; // player passed priority
    protected boolean passedTurn; // F4
    protected boolean passedTurnSkipStack; // F6 // TODO: research
    protected boolean passedUntilEndOfTurn; // F5
    protected boolean passedUntilNextMain; // F7
    protected boolean passedUntilStackResolved; // F10
    protected Date dateLastAddedToStack;
    protected boolean passedUntilEndStepBeforeMyTurn; // F11
    protected boolean skippedAtLeastOnce; // used to track if passed started in specific phase
    /**
     * This indicates that player passed all turns until their own turn starts
     * (F9). Note! This differs from passedTurn as it doesn't care about spells
     * and abilities in the stack and will pass them as well.
     */
    protected boolean passedAllTurns; // F9
    protected AbilityType justActivatedType; // used to check if priority can be passed automatically

    protected int turns;
    protected int storedBookmark = -1;
    protected int priorityTimeLeft = Integer.MAX_VALUE;
    protected int bufferTimeLeft = 0;

    // conceded or connection lost game
    protected boolean left;
    // set if the player quits the complete match
    protected boolean quit;
    // set if the player lost match because of priority timeout
    protected boolean timerTimeout;
    // set if the player lost match because of idle timeout
    protected boolean idleTimeout;

    protected RangeOfInfluence range;
    protected Set<UUID> inRange = new HashSet<>(); // players list in current range of influence (updates each turn due rules)

    protected boolean isTestMode = false;
    protected boolean isFastFailInTestMode = true;
    protected boolean canGainLife = true;
    protected boolean canLoseLife = true;
    protected EnumSet<PayLifeCostRestriction> payLifeCostRestrictions = EnumSet.noneOf(PayLifeCostRestriction.class);
    protected boolean loseByZeroOrLessLife = true;
    protected boolean canPlotFromTopOfLibrary = false;
    protected boolean drawsFromBottom = false;
    protected boolean drawsOnOpponentsTurn = false;
    protected int speed = 0;

    protected List<AlternativeSourceCosts> alternativeSourceCosts = new ArrayList<>();

    // TODO: rework turn controller to use single list (see other todos)
    //  see PlayerUnderControlTest
    //protected Stack<UUID> allTurnControllers = new Stack<>();
    protected boolean isGameUnderControl = true; // TODO: replace with allTurnControllers.isEmpty
    protected UUID turnController; // null on own control TODO: replace with allTurnControllers.last
    protected List<UUID> turnControllers = new ArrayList<>(); // TODO: remove
    protected Set<UUID> playersUnderYourControl = new HashSet<>(); // TODO: replace with game method and search in allTurnControllers

    protected Set<UUID> usersAllowedToSeeHandCards = new HashSet<>();
    protected List<UUID> attachments = new ArrayList<>();
    protected boolean topCardRevealed = false;

    // 800.4i When a player leaves the game, any continuous effects with durations that last until that player's next turn
    // or until a specific point in that turn will last until that turn would have begun.
    // They neither expire immediately nor last indefinitely.
    protected boolean reachedNextTurnAfterLeaving = false;

    // indicates that the spell with the set sourceId can be cast with an alternate mana costs (can also be no mana costs)
    // support multiple cards with alternative mana cost
    //
    // A card may be able to cast multiple way with multiple methods.
    // The specific MageIdentifier should be checked, before checking null as a fallback.
    // TODO: must rework playable methods to static
    protected Map<UUID, PlayerCastSourceIdWithAlternativeList> castSourceIdWithAlternateCosts = new HashMap<>();

    // indicates that the player is in mana payment phase
    protected boolean payManaMode = false;

    protected UserData userData;
    protected MatchPlayer matchPlayer;

    protected List<Designation> designations = new ArrayList<>();

    // mana colors the player can handle like Phyrexian mana
    protected FilterMana phyrexianColors;

    // Used during available mana calculation to give back possible available net mana from triggered mana abilities (No need to copy)
    protected final List<List<Mana>> availableTriggeredManaList = new ArrayList<>();

    protected PlayerImpl(String name, RangeOfInfluence range) {
        this(UUID.randomUUID());
        this.name = name;
        this.range = range;
        hand = new CardsImpl();
        graveyard = new Graveyard();
        abilities = new AbilitiesImpl<>();
        counters = new Counters();
        manaPool = new ManaPool(playerId);
        library = new Library(playerId);
        sideboard = new CardsImpl();
        phyrexianColors = null;
    }

    protected PlayerImpl(UUID id) {
        this.playerId = id; // TODO: miss another fields init?
    }

    protected PlayerImpl(final PlayerImpl player) {
        this.abort = player.abort;
        this.playerId = player.playerId;

        this.name = player.name;
        this.human = player.human;
        this.life = player.life;
        this.wins = player.wins;
        this.draws = player.draws;
        this.loses = player.loses;

        this.library = player.library.copy();
        this.startingDeckSize = player.startingDeckSize;
        this.sideboard = player.sideboard.copy();
        this.hand = player.hand.copy();
        this.graveyard = player.graveyard.copy();
        this.commandersIds.addAll(player.commandersIds);
        this.abilities = player.abilities.copy();
        this.counters = player.counters.copy();

        this.landsPlayed = player.landsPlayed;
        this.landsPerTurn = player.landsPerTurn;
        this.maxHandSize = player.maxHandSize;
        this.maxAttackedBy = player.maxAttackedBy;
        this.manaPool = player.manaPool.copy();
        this.turns = player.turns;

        this.left = player.left;
        this.quit = player.quit;
        this.timerTimeout = player.timerTimeout;
        this.idleTimeout = player.idleTimeout;
        this.range = player.range;
        this.canGainLife = player.canGainLife;
        this.canLoseLife = player.canLoseLife;
        this.loseByZeroOrLessLife = player.loseByZeroOrLessLife;
        this.canPlotFromTopOfLibrary = player.canPlotFromTopOfLibrary;
        this.drawsFromBottom = player.drawsFromBottom;
        this.drawsOnOpponentsTurn = player.drawsOnOpponentsTurn;
        this.speed = player.speed;

        this.attachments.addAll(player.attachments);

        this.inRange.addAll(player.inRange);
        this.userData = player.userData;
        this.matchPlayer = player.matchPlayer;

        this.payLifeCostRestrictions.addAll(player.payLifeCostRestrictions);
        this.alternativeSourceCosts = CardUtil.deepCopyObject(player.alternativeSourceCosts);
        this.storedBookmark = player.storedBookmark;

        this.topCardRevealed = player.topCardRevealed;
        this.usersAllowedToSeeHandCards.addAll(player.usersAllowedToSeeHandCards);

        this.isTestMode = player.isTestMode;
        this.isFastFailInTestMode = player.isFastFailInTestMode;

        this.isGameUnderControl = player.isGameUnderControl;
        this.turnController = player.turnController;
        this.turnControllers.addAll(player.turnControllers);
        this.playersUnderYourControl.addAll(player.playersUnderYourControl);

        this.passed = player.passed;
        this.passedTurn = player.passedTurn;
        this.passedTurnSkipStack = player.passedTurnSkipStack;
        this.passedUntilEndOfTurn = player.passedUntilEndOfTurn;
        this.passedUntilNextMain = player.passedUntilNextMain;
        this.passedUntilStackResolved = player.passedUntilStackResolved;
        this.dateLastAddedToStack = player.dateLastAddedToStack;
        this.passedUntilEndStepBeforeMyTurn = player.passedUntilEndStepBeforeMyTurn;
        this.skippedAtLeastOnce = player.skippedAtLeastOnce;
        this.passedAllTurns = player.passedAllTurns;
        this.justActivatedType = player.justActivatedType;

        this.priorityTimeLeft = player.getPriorityTimeLeft();
        this.bufferTimeLeft = player.getBufferTimeLeft();
        this.reachedNextTurnAfterLeaving = player.reachedNextTurnAfterLeaving;

        this.castSourceIdWithAlternateCosts = CardUtil.deepCopyObject(player.castSourceIdWithAlternateCosts);

        this.payManaMode = player.payManaMode;
        this.phyrexianColors = player.getPhyrexianColors() != null ? player.phyrexianColors.copy() : null;
        this.designations = CardUtil.deepCopyObject(player.designations);
    }

    /**
     * Restore on rollback
     *
     * @param player
     */
    @Override
    public void restore(Player player) {
        if (!(player instanceof PlayerImpl)) {
            throw new IllegalArgumentException("Wrong code usage: can't restore from player class " + player.getClass().getName());
        }

        this.name = player.getName();
        this.human = player.isHuman();
        this.life = player.getLife();

        this.passed = player.isPassed();

        // Don't restore more global states. If restored they are probably cause for unintended draws (https://github.com/magefree/mage/issues/1205).
//        this.wins = player.hasWon();
//        this.loses = player.hasLost();
//        this.left = player.hasLeft();
//        this.quit = player.hasQuit();
        // Makes no sense to restore
//        this.priorityTimeLeft = player.getPriorityTimeLeft();
//        this.idleTimeout = player.hasIdleTimeout();
//        this.timerTimeout = player.hasTimerTimeout();
        // can't change so no need to restore
//        this.isTestMode = player.isTestMode();
        // This is meta data and shouldn't be restored by rollback
//        this.userData = player.getUserData();
        this.library = player.getLibrary().copy();
        this.sideboard = player.getSideboard().copy();
        this.hand = player.getHand().copy();
        this.graveyard = player.getGraveyard().copy();

        //noinspection deprecation - it's ok to use it in inner methods
        this.commandersIds = new HashSet<>(player.getCommandersIds());

        this.abilities = player.getAbilities().copy();
        this.counters = player.getCountersAsCopy();

        this.landsPlayed = player.getLandsPlayed();
        this.landsPerTurn = player.getLandsPerTurn();
        this.maxHandSize = player.getMaxHandSize();
        this.maxAttackedBy = player.getMaxAttackedBy();
        this.manaPool = player.getManaPool().copy();
        // Restore user specific settings in case changed since state save
        this.manaPool.setAutoPayment(this.getUserData().isManaPoolAutomatic());
        this.manaPool.setAutoPaymentRestricted(this.getUserData().isManaPoolAutomaticRestricted());

        this.turns = player.getTurns();

        this.range = player.getRange();
        this.canGainLife = player.isCanGainLife();
        this.canLoseLife = player.isCanLoseLife();
        this.attachments.clear();
        this.attachments.addAll(player.getAttachments());

        this.inRange.clear();
        this.inRange.addAll(((PlayerImpl) player).inRange);
        this.payLifeCostRestrictions.clear();
        this.payLifeCostRestrictions.addAll(player.getPayLifeCostRestrictions());
        this.loseByZeroOrLessLife = player.canLoseByZeroOrLessLife();
        this.canPlotFromTopOfLibrary = player.canPlotFromTopOfLibrary();
        this.drawsFromBottom = player.isDrawsFromBottom();
        this.drawsOnOpponentsTurn = player.isDrawsOnOpponentsTurn();
        this.alternativeSourceCosts = CardUtil.deepCopyObject(((PlayerImpl) player).alternativeSourceCosts);
        this.speed = player.getSpeed();

        this.topCardRevealed = player.isTopCardRevealed();

        this.isGameUnderControl = player.isGameUnderControl();
        this.turnController = this.getId().equals(player.getTurnControlledBy()) ? null : player.getTurnControlledBy();
        this.turnControllers.clear();
        this.turnControllers.addAll(player.getTurnControllers());
        this.playersUnderYourControl.clear();
        this.playersUnderYourControl.addAll(player.getPlayersUnderYourControl());

        this.reachedNextTurnAfterLeaving = player.hasReachedNextTurnAfterLeaving();

        this.clearCastSourceIdWithAlternateCosts();
        for (Entry<UUID, PlayerCastSourceIdWithAlternativeList> entry : player.getCastSourceIdWithAlternateCosts().entrySet()) {
            this.castSourceIdWithAlternateCosts.put(entry.getKey(), entry.getValue() == null ? null : entry.getValue().copy());
        }

        this.phyrexianColors = player.getPhyrexianColors() != null ? player.getPhyrexianColors().copy() : null;

        this.designations.clear();
        for (Designation object : player.getDesignations()) {
            this.designations.add(object.copy());
        }

        // Don't restore!
        // this.storedBookmark
        // this.usersAllowedToSeeHandCards
    }

    @Override
    public void useDeck(Deck deck, Game game) {
        library.clear();
        library.addAll(deck.getMaindeckCards(), game);
        sideboard.clear();
        for (Card card : deck.getSideboard()) {
            sideboard.add(card);
        }
    }

    @Override
    public void init(Game game) {
        this.abort = false;

        // keep old
        //this.playerId;
        //this.name;
        //this.human;

        this.life = game.getStartingLife();
        this.wins = false;
        this.draws = false;
        this.loses = false;

        this.library.reset();
        this.sideboard.clear();
        this.hand.clear();
        this.graveyard.clear();
        this.commandersIds.clear();

        this.abilities.clear();
        this.counters.clear();
        this.landsPlayed = 0;
        this.landsPerTurn = 1;
        this.maxHandSize = 7;
        this.maxAttackedBy = Integer.MAX_VALUE;
        this.getManaPool().init(); // needed to remove mana that not empties on step change from previous game if left

        this.passed = false;
        this.passedTurn = false;
        this.passedTurnSkipStack = false;
        this.passedUntilEndOfTurn = false;
        this.passedUntilNextMain = false;
        this.passedUntilStackResolved = false;
        this.dateLastAddedToStack = null;
        this.passedUntilEndStepBeforeMyTurn = false;
        this.skippedAtLeastOnce = false;
        this.passedAllTurns = false;
        this.justActivatedType = null;

        this.turns = 0;
        this.storedBookmark = -1;
        this.priorityTimeLeft = Integer.MAX_VALUE;
        this.bufferTimeLeft = 0;

        // reset is necessary because in tournament player will be used for each round
        this.left = false;
        this.quit = false;
        this.timerTimeout = false;
        this.idleTimeout = false;

        //this.range; // must keep
        this.inRange.clear();

        //this.isTestMode // must keep
        this.canGainLife = true;
        this.canLoseLife = true;
        this.payLifeCostRestrictions.clear();
        this.loseByZeroOrLessLife = true;
        this.canPlotFromTopOfLibrary = false;
        this.drawsFromBottom = false;
        this.drawsOnOpponentsTurn = false;
        this.speed = 0;

        this.alternativeSourceCosts.clear();

        this.isGameUnderControl = true;
        this.turnController = null;
        this.turnControllers.clear();
        this.playersUnderYourControl.clear();

        //this.usersAllowedToSeeHandCards; // must keep
        this.attachments.clear();
        this.topCardRevealed = false;

        this.reachedNextTurnAfterLeaving = false;
        this.clearCastSourceIdWithAlternateCosts();
        this.payManaMode = false;

        // must keep
        //this.userData;
        //this.matchPlayer;

        this.designations.clear();
        this.phyrexianColors = null;
        this.availableTriggeredManaList.clear();
    }

    /**
     * called before apply effects
     */
    @Override
    public void reset() {
        this.abilities.clear();
        this.landsPerTurn = 1;
        this.maxHandSize = 7;
        this.maxAttackedBy = Integer.MAX_VALUE;
        this.canGainLife = true;
        this.canLoseLife = true;
        this.payLifeCostRestrictions.clear();
        this.loseByZeroOrLessLife = true;
        this.canPlotFromTopOfLibrary = false;
        this.drawsFromBottom = false;
        this.drawsOnOpponentsTurn = false;
        this.topCardRevealed = false;
        this.alternativeSourceCosts.clear();
        this.clearCastSourceIdWithAlternateCosts();
        this.getManaPool().clearEmptyManaPoolRules();
        this.phyrexianColors = null;
    }

    @Override
    public Counters getCountersAsCopy() {
        return counters.copy();
    }

    @Override
    public void beginTurn(Game game) {
        resetLandsPlayed();
        updateRange(game);
        game.getState().removeTurnStartEffect(game);
    }

    @Override
    public RangeOfInfluence getRange() {
        return range;
    }

    @Override
    public void updateRange(Game game) {
        // 20100423 - 801.2c
        // 801.2c The particular players within each player’s range of influence are determined as each turn begins.
        // BUT it also uses before game start to fill game and card data in starting game events
        inRange.clear();
        inRange.add(this.playerId);
        inRange.addAll(getAllNearPlayers(game, true));
        inRange.addAll(getAllNearPlayers(game, false));
    }

    private Set<UUID> getAllNearPlayers(Game game, boolean needPrevious) {
        // find all near players (search from current player position)
        Set<UUID> foundedList = new HashSet<>();
        PlayerList players = game.getState().getPlayerList(this.playerId);
        int needAmount = this.getRange().getRange(); // distance to search (0 - ALL range)
        int foundedAmount = 0;
        while (needAmount == 0 || foundedAmount < needAmount) {
            Player foundedPlayer = needPrevious ? players.getPrevious(game) : players.getNext(game, false);

            // PlayerList is inifine, so stops on repeats
            if (foundedPlayer == null || foundedPlayer.getId().equals(this.playerId) || foundedList.contains(foundedPlayer.getId())) {
                break;
            }
            // skip leaved player (no needs cause next/previous code already checks it)

            foundedList.add(foundedPlayer.getId());
            foundedAmount++;
        }
        return foundedList;
    }

    @Override
    public boolean hasPlayerInRange(UUID checkingPlayerId) {
        if (inRange.isEmpty()) {
            // runtime check: inRange filled on beginTurn, but unit tests adds cards by cheat engine before game starting,
            // so inRange will be empty and some ETB effects can be broken (example: Spark Double puts direct to battlefield).
            // Cheat engine already have a workaround, so that error must not be visible in normal situation.
            // TODO: that's error possible on GameView call before real game start (too laggy players on starting???)
            throw new IllegalStateException("Wrong code usage (game is not started, but you call hasPlayerInRange in some effects).");
        }

        return inRange.contains(checkingPlayerId);
    }

    @Override
    public Set<UUID> getPlayersUnderYourControl() {
        return this.playersUnderYourControl;
    }

    @Override
    public boolean controlPlayersTurn(Game game, UUID playerUnderControlId, String info) {
        Player playerUnderControl = game.getPlayer(playerUnderControlId);

        // TODO: add support computer over computer
        // TODO: add support computer over human
        if (this.isComputer()) {
            // not supported yet
            game.informPlayers(getLogName() + " is AI and can't take control over " + playerUnderControl.getLogName() + info);
            return false;
        }

        playerUnderControl.setTurnControlledBy(this.getId());
        game.informPlayers(getLogName() + " taken turn control of " + playerUnderControl.getLogName() + info);
        if (!playerUnderControlId.equals(this.getId())) {
            this.playersUnderYourControl.add(playerUnderControlId);
            if (playerUnderControl.isInGame()) {
                playerUnderControl.setGameUnderYourControl(game, false);
            }
            // control will reset on start of the turn
        }

        return true;
    }

    @Override
    public void setTurnControlledBy(UUID playerId) {
        if (playerId == null) {
            throw new IllegalArgumentException("Can't add unknown player to turn controllers: " + playerId);
        }
        this.turnController = playerId;
        this.turnControllers.add(playerId);
    }

    @Override
    public List<UUID> getTurnControllers() {
        return this.turnControllers;
    }

    @Override
    public UUID getTurnControlledBy() {
        return this.turnController == null ? this.getId() : this.turnController;
    }

    @Override
    public void resetOtherTurnsControlled() {
        playersUnderYourControl.clear();
    }

    /**
     * returns true if the player has the control itself - false if the player
     * is controlled by another player
     *
     * @return
     */
    @Override
    public boolean isGameUnderControl() {
        return isGameUnderControl;
    }

    @Override
    public void setGameUnderYourControl(Game game, boolean value) {
        setGameUnderYourControl(game, value, true);
    }

    @Override
    public void setGameUnderYourControl(Game game, boolean value, boolean fullRestore) {
        this.isGameUnderControl = value;
        if (isGameUnderControl) {
            removeMeFromPlayersUnderControl(game);
            if (fullRestore) {
                // to own
                this.turnControllers.clear();
                this.turnController = null;
                this.isGameUnderControl = true;
            } else {
                // to prev player
                if (!turnControllers.isEmpty()) {
                    this.turnControllers.remove(turnControllers.size() - 1);
                }
                if (turnControllers.isEmpty()) {
                    this.turnController = null;
                    this.isGameUnderControl = true;
                } else {
                    this.turnController = turnControllers.get(turnControllers.size() - 1);
                    isGameUnderControl = false;
                    addMeToPlayersUnderControl(game, this.turnController);
                }
            }
        }
    }

    private void removeMeFromPlayersUnderControl(Game game) {
        game.getPlayers().values().forEach(p -> {
            p.getPlayersUnderYourControl().remove(this.getId());
        });
    }

    private void addMeToPlayersUnderControl(Game game, UUID newTurnController) {
        game.getPlayers().values().forEach(p -> {
            if (p.getId().equals(newTurnController)) {
                p.getPlayersUnderYourControl().add(this.getId());
            }
        });
    }

    @Override
    public void endOfTurn(Game game) {
        this.passedTurn = false;
        this.passedTurnSkipStack = false;
    }

    @Override
    public boolean canBeTargetedBy(MageObject sourceObject, UUID sourceControllerId, Ability source, Game game) {
        if (!this.isInGame()) {
            return false;
        }
        if (sourceObject != null) {
            if (abilities.containsKey(ShroudAbility.getInstance().getId())
                    && game.getContinuousEffects().asThough(this.getId(), AsThoughEffectType.SHROUD, null, sourceControllerId, game).isEmpty()) {
                return false;
            }

            if (sourceControllerId != null
                    && this.hasOpponent(sourceControllerId, game)
                    && game.getContinuousEffects().asThough(this.getId(), AsThoughEffectType.HEXPROOF, null, sourceControllerId, game).isEmpty()
                    && abilities.stream()
                    .filter(HexproofBaseAbility.class::isInstance)
                    .map(HexproofBaseAbility.class::cast)
                    .anyMatch(ability -> ability.checkObject(sourceObject, source, game))) {
                return false;
            }

            if (hasProtectionFrom(sourceObject, game)) {
                return false;
            }

            // example: Peace Talks
            return !game.getContinuousEffects().preventedByRuleModification(
                    new TargetEvent(this, sourceObject.getId(), sourceControllerId),
                    null,
                    game,
                    true
            );
        }
        return true;
    }

    @Override
    public boolean hasProtectionFrom(MageObject source, Game game) {
        for (ProtectionAbility ability : abilities.getProtectionAbilities()) {
            if (!ability.canTarget(source, game)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int drawCards(int num, Ability source, Game game) {
        return drawCards(num, source, game, null);
    }

    /*
     * 614.11. Some effects replace card draws. These effects are applied even if no cards could be drawn because
     * there are no cards in the affected player's library.
     * 614.11a. If an effect replaces a draw within a sequence of card draws, all actions required by the replacement
     * are completed, if possible, before resuming the sequence.
     * 614.11b. If an effect would have a player both draw a card and perform an additional action on that card, and
     * the draw is replaced, the additional action is not performed on any cards that are drawn as a result of that
     * replacement effect.
     */
    @Override
    public int drawCards(int num, Ability source, Game game, GameEvent event) {
        if (num == 0) {
            return 0;
        }
        if (num >= 2) {
            // Event for replacement effects that only apply when two or more cards are drawn
            DrawTwoOrMoreCardsEvent multiDrawEvent = new DrawTwoOrMoreCardsEvent(getId(), source, event, num);
            if (game.replaceEvent(multiDrawEvent)) {
                return multiDrawEvent.getCardsDrawn();
            }
            num = multiDrawEvent.getAmount();
        }
        int numDrawn = 0;
        for (int i = 0; i < num; i++) {
            DrawCardEvent drawCardEvent = new DrawCardEvent(getId(), source, event);
            if (game.replaceEvent(drawCardEvent)) {
                numDrawn += drawCardEvent.getCardsDrawn();
                continue;
            }
            Card card = isDrawsFromBottom() ? getLibrary().drawFromBottom(game) : getLibrary().drawFromTop(game);
            if (card != null) {
                card.moveToZone(Zone.HAND, source, game, false); // if you want to use event.getSourceId() here then thinks x10 times
                if (isTopCardRevealed() && !isDrawsFromBottom()) {
                    game.informPlayers(getLogName() + " draws a revealed card  (" + card.getLogName() + ')');
                }
                game.fireEvent(new DrewCardEvent(card.getId(), getId(), source, event));
                numDrawn++;
            }
        }
        if ((!isTopCardRevealed() || isDrawsFromBottom()) && numDrawn > 0) {
            game.informPlayers(getLogName() + " draws " + CardUtil.numberToText(numDrawn, "a")
                    + " card" + (numDrawn > 1 ? "s" : "")
                    + (isDrawsFromBottom() ? " from the bottom of their library" : ""));
        }

        // if this method was called from a replacement event, pass the number of cards back through
        //
        // cards drawn by another player instead of you (Notion Thief, Alms Collector) are counted too
        //
        // Onslaught FAQ for "drawn this way": "However, it doesn't matter *who* drew the cards. ... Plagiarize
        // could cause another player to draw cards from Read the Runes instead of you; that would not affect
        // the number of cards you'd need to discard."
        // (Onslaught FAQ, 2002-09-22)
        //
        // 614.11b excludes only an additional action on that card itself (e.g. reveal it), not a count of drawn cards
        if (event instanceof DrawCardEvent) {
            ((DrawCardEvent) event).incrementCardsDrawn(numDrawn);
        }
        if (event instanceof DrawTwoOrMoreCardsEvent) {
            ((DrawTwoOrMoreCardsEvent) event).incrementCardsDrawn(numDrawn);
        }

        return numDrawn;
    }

    @Override
    public void discardToMax(Game game) {
        if (hand.size() > this.maxHandSize) {
            if (!game.isSimulation()) {
                game.informPlayers(getLogName() + " discards down to "
                        + this.maxHandSize
                        + (this.maxHandSize == 1
                        ? " hand card" : " hand cards"));
            }
            discard(hand.size() - this.maxHandSize, false, false, null, game);
        }
    }

    @Override
    public boolean removeFromHand(Card card, Game game) {
        return hand.remove(card.getId());
    }

    @Override
    public boolean removeFromLibrary(Card card, Game game) {
        if (card == null) {
            return false;
        }
        library.remove(card.getId(), game);
        // must return true all the time (some cards can be removed directly from library, see getLibrary().removeFromTop)
        // TODO: replace removeFromTop logic to normal with moveToZone
        return true;
    }

    @Override
    public Card discardOne(boolean random, boolean payForCost, Ability source, Game game) {
        return discard(1, random, payForCost, source, game).getRandom(game);
    }

    @Override
    public Cards discard(int amount, boolean random, boolean payForCost, Ability source, Game game) {
        if (random) {
            return discard(getRandomToDiscard(amount, source, game), payForCost, source, game);
        }
        return discard(amount, amount, payForCost, source, game);
    }

    @Override
    public Cards discard(int minAmount, int maxAmount, boolean payForCost, Ability source, Game game) {
        return discard(getToDiscard(minAmount, maxAmount, source, game), payForCost, source, game);
    }

    @Override
    public Cards discard(Cards cards, boolean payForCost, Ability source, Game game) {
        Cards discardedCards = new CardsImpl();
        if (cards == null) {
            return discardedCards;
        }
        for (Card card : cards.getCards(game)) {
            if (doDiscard(card, source, game, payForCost, false)) {
                discardedCards.add(card);
            }
        }
        if (!discardedCards.isEmpty()) {
            game.fireEvent(new DiscardedCardsEvent(source, playerId, discardedCards.size(), discardedCards));
        }
        return discardedCards;
    }

    @Override
    public boolean discard(Card card, boolean payForCost, Ability source, Game game) {
        return doDiscard(card, source, game, payForCost, true);
    }

    private Cards getToDiscard(int minAmount, int maxAmount, Ability source, Game game) {
        Cards toDiscard = new CardsImpl();
        if (minAmount > maxAmount) {
            return getToDiscard(maxAmount, minAmount, source, game);
        }
        if (maxAmount < 1) {
            return toDiscard;
        }
        if (getHand().size() <= minAmount) {
            toDiscard.addAll(getHand());
            return toDiscard;
        }
        TargetDiscard target = new TargetDiscard(minAmount, maxAmount, StaticFilters.FILTER_CARD, getId());
        target.choose(Outcome.Discard, getId(), source, game);
        toDiscard.addAll(target.getTargets());
        return toDiscard;
    }

    private Cards getRandomToDiscard(int amount, Ability source, Game game) {
        Cards toDiscard = new CardsImpl();
        Cards theHand = getHand().copy();
        for (int i = 0; i < amount; i++) {
            if (theHand.isEmpty()) {
                break;
            }
            Card card = theHand.getRandom(game);
            theHand.remove(card);
            toDiscard.add(card);
        }
        return toDiscard;
    }

    private boolean doDiscard(Card card, Ability source, Game game, boolean payForCost, boolean fireFinalEvent) {
        //20100716 - 701.7
        /* 701.7. Discard #
         701.7a To discard a card, move it from its owner's hand to that player's graveyard.
         701.7b By default, effects that cause a player to discard a card allow the affected
         player to choose which card to discard. Some effects, however, require a random
         discard or allow another player to choose which card is discarded.
         701.7c If a card is discarded, but an effect causes it to be put into a hidden zone
         instead of into its owner's graveyard without being revealed, all values of that
         card's characteristics are considered to be undefined.
         TODO:
         If a card is discarded this way to pay a cost that specifies a characteristic
         about the discarded card, that cost payment is illegal; the game returns to
         the moment before the cost was paid (see rule 717, "Handling Illegal Actions").
         */
        if (card == null) {
            return false;
        }
        GameEvent gameEvent = GameEvent.getEvent(GameEvent.EventType.DISCARD_CARD, card.getId(), source, playerId);
        gameEvent.setFlag(!payForCost); // event from effect (1) or from cost (0)
        if (game.replaceEvent(gameEvent, source)) {
            return false;
        }
        // write info to game log first so game log infos from triggered or replacement effects follow in the game log
        if (!game.isSimulation()) {
            game.informPlayers(getLogName() + " discards " + card.getLogName() + CardUtil.getSourceLogName(game, source));
        }
        /* If a card is discarded while Rest in Peace is on the battlefield, abilities that function
         * when a card is discarded (such as madness) still work, even though that card never reaches
         * a graveyard. In addition, spells or abilities that check the characteristics of a discarded
         * card (such as Chandra Ablaze's first ability) can find that card in exile. */
        card.moveToZone(Zone.GRAVEYARD, source, game, false);
        // So discard is also successful if card is moved to another zone by replacement effect!
        game.fireEvent(GameEvent.getEvent(GameEvent.EventType.DISCARDED_CARD, card.getId(), source, playerId));

        if (fireFinalEvent) {
            game.fireEvent(new DiscardedCardsEvent(source, playerId, 1, new CardsImpl(card)));
        }
        return true;
    }

    @Override
    public List<UUID> getAttachments() {
        return attachments;
    }

    @Override
    public boolean addAttachment(UUID permanentId, Ability source, Game game) {
        if (!this.attachments.contains(permanentId)) {
            Permanent aura = game.getPermanent(permanentId);
            if (aura == null) {
                aura = game.getPermanentEntering(permanentId);
            }
            if (aura != null && !game.replaceEvent(new EnchantPlayerEvent(playerId, aura, source))) {
                this.attachments.add(permanentId);
                aura.attachTo(playerId, source, game);
                game.fireEvent(new EnchantedPlayerEvent(playerId, aura, source));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean removeAttachment(Permanent attachment, Ability source, Game game) {
        if (this.attachments.contains(attachment.getId())
                && !game.replaceEvent(new UnattachEvent(playerId, attachment.getId(), attachment, source))) {
            this.attachments.remove(attachment.getId());
            attachment.attachTo(null, source, game);
            game.fireEvent(new UnattachedEvent(playerId, attachment.getId(), attachment, source));
            return true;
        }
        return false;
    }

    @Override
    public boolean removeFromBattlefield(Permanent permanent, Ability source, Game game) {
        permanent.removeFromCombat(game, false);
        game.getBattlefield().removePermanent(permanent.getId());
        if (permanent.getAttachedTo() != null) {
            Permanent attachedTo = game.getPermanent(permanent.getAttachedTo());
            if (attachedTo != null) {
                attachedTo.removeAttachment(permanent.getId(), source, game);
            } else {
                Player attachedToPlayer = game.getPlayer(permanent.getAttachedTo());
                if (attachedToPlayer != null) {
                    attachedToPlayer.removeAttachment(permanent, source, game);
                } else {
                    Card attachedToCard = game.getCard(permanent.getAttachedTo());
                    if (attachedToCard != null) {
                        attachedToCard.removeAttachment(permanent.getId(), source, game);
                    }
                }
            }

        }
        if (permanent.getPairedMOR() != null) {
            Permanent pairedCard = permanent.getPairedMOR().getPermanent(game);
            if (pairedCard != null) {
                pairedCard.setUnpaired();
            }
        }
        if (permanent.getBandedCards() != null && !permanent.getBandedCards().isEmpty()) {
            for (UUID bandedId : permanent.getBandedCards()) {
                Permanent banded = game.getPermanent(bandedId);
                if (banded != null) {
                    banded.removeBandedCard(permanent.getId());
                }
            }
        }
        return true;
    }

    @Override
    public boolean putInGraveyard(Card card, Game game) {
        if (card.isOwnedBy(playerId)) {
            this.graveyard.add(card);
        } else {
            return game.getPlayer(card.getOwnerId()).putInGraveyard(card, game);
        }
        return true;
    }

    @Override
    public boolean removeFromGraveyard(Card card, Game game) {
        return this.graveyard.remove(card);
    }

    @Override
    public boolean putCardsOnBottomOfLibrary(Card card, Game game, Ability source) {
        return putCardsOnBottomOfLibrary(new CardsImpl(card), game, source, false);
    }

    @Override
    public boolean putCardsOnBottomOfLibrary(Cards cardsToLibrary, Game game, Ability source, boolean anyOrder) {
        if (!cardsToLibrary.isEmpty()) {
            Cards cards = new CardsImpl(cardsToLibrary); // prevent possible ConcurrentModificationException
            if (!anyOrder) {
                // random order
                List<UUID> ids = new ArrayList<>(cards);
                Collections.shuffle(ids, RandomUtil.getRandom());
                for (UUID id : ids) {
                    moveObjectToLibrary(id, source, game, false);
                }
            } else {
                // user defined order
                UUID cardOwner = cards.getRandom(game).getOwnerId();
                TargetCard target = new TargetCard(Zone.ALL,
                        new FilterCard("card ORDER to put on the BOTTOM of " +
                                (cardOwner.equals(playerId) ? "your" : game.getPlayer(cardOwner).getName() + "'s") +
                                " library (last one chosen will be bottommost)"));
                target.setRequired(true);
                while (cards.size() > 1 && this.canRespond()
                        && this.choose(Outcome.Neutral, cards, target, source, game)) {
                    UUID targetObjectId = target.getFirstTarget();
                    if (targetObjectId == null) {
                        break;
                    }
                    cards.remove(targetObjectId);
                    moveObjectToLibrary(targetObjectId, source, game, false);
                    target.clearChosen();
                }
                for (UUID c : cards) {
                    moveObjectToLibrary(c, source, game, false);
                }
            }
        }
        return true;
    }

    @Override
    public boolean shuffleCardsToLibrary(Cards cards, Game game, Ability source) {
        if (cards.isEmpty()) {
            return true;
        }
        game.informPlayers(getLogName() + " shuffles " + CardUtil.numberToText(cards.size(), "a")
                + " card" + (cards.size() == 1 ? "" : "s")
                + " into their library" + CardUtil.getSourceLogName(game, source));
        boolean status = moveCards(cards, Zone.LIBRARY, source, game);
        shuffleLibrary(source, game);
        return status;
    }

    @Override
    public boolean shuffleCardsToLibrary(Card card, Game game, Ability source) {
        if (card == null) {
            return true;
        }
        return shuffleCardsToLibrary(new CardsImpl(card), game, source);
    }

    @Override
    public boolean putCardOnTopXOfLibrary(Card card, Game game, Ability source, int xFromTheTop, boolean withName) {
        if (card.isOwnedBy(getId())) {
            if (library.size() + 1 < xFromTheTop) {
                putCardsOnBottomOfLibrary(new CardsImpl(card), game, source, true);
            } else {
                if (card.moveToZone(Zone.LIBRARY, source, game, true)
                        && !(card instanceof PermanentToken) && !card.isCopy()) {
                    Card cardInLib = getLibrary().getFromTop(game);
                    if (cardInLib != null && cardInLib.getId().equals(card.getMainCard().getId())) { // check needed because e.g. commander can go to command zone
                        cardInLib = getLibrary().removeFromTop(game);
                        getLibrary().putCardToTopXPos(cardInLib, xFromTheTop, game);
                        game.informPlayers((withName ? cardInLib.getLogName() : "A card")
                                + " is put into "
                                + getLogName()
                                + "'s library "
                                + CardUtil.numberToOrdinalText(xFromTheTop)
                                + " from the top" + CardUtil.getSourceLogName(game, source, cardInLib.getId()));
                    }
                } else {
                    return false;
                }
            }
        } else {
            return game.getPlayer(card.getOwnerId()).putCardOnTopXOfLibrary(card, game, source, xFromTheTop, withName);
        }
        return true;
    }

    @Override
    public boolean putCardsOnTopXOfLibrary(Cards cards, Game game, Ability source, int xFromTheTop, boolean withName) {
        if (cards.isEmpty()) {
            return false;
        }
        Map<UUID, Cards> playerMap = new HashMap<>();
        for (Card card : cards.getCards(game)) {
            playerMap.computeIfAbsent(card.getOwnerId(), k -> new CardsImpl()).add(card);
        }
        for (UUID playerId : game.getState().getPlayersInRange(this.getId(), game)) {
            Player owner = game.getPlayer(playerId);
            Cards ownedCards = playerMap.getOrDefault(playerId, new CardsImpl());
            if (owner != null && !ownedCards.isEmpty()) {
                if (owner.getLibrary().size() + 1 < xFromTheTop) {
                    owner.putCardsOnBottomOfLibrary(ownedCards, game, source, true);
                    continue;
                }
                if (ownedCards.size() == 1) {
                    owner.putCardOnTopXOfLibrary(ownedCards.getRandom(game), game, source, xFromTheTop, withName);
                    continue;
                }
                // 401.4. If an effect puts two or more cards in a specific position in a library at the same time,
                // the owner of those cards may arrange them in any order.
                // That library's owner doesn't reveal the order in which the cards go into the library.
                TargetCard target = new TargetCard(Zone.ALL,
                        new FilterCard("card ORDER to put " + CardUtil.numberToOrdinalText(xFromTheTop) +
                                " from the TOP of your library (last one chosen will be topmost)"));
                target.setRequired(true);
                while (ownedCards.size() > 1
                        && owner.canRespond()
                        && owner.choose(Outcome.Neutral, ownedCards, target, source, game)) {
                    UUID targetObjectId = target.getFirstTarget();
                    if (targetObjectId == null) {
                        break;
                    }
                    ownedCards.remove(targetObjectId);
                    owner.putCardOnTopXOfLibrary(game.getCard((targetObjectId)), game, source, xFromTheTop, false);
                    target.clearChosen();
                }
                for (UUID c : ownedCards) {
                    owner.putCardOnTopXOfLibrary(game.getCard((c)), game, source, xFromTheTop, false);
                }
            }
        }
        return true;
    }

    /**
     * Can be cards or permanents that go to library
     *
     * @param cardsToLibrary
     * @param game
     * @param source
     * @param anyOrder
     * @return
     */
    @Override
    public boolean putCardsOnTopOfLibrary(Cards cardsToLibrary, Game game, Ability source, boolean anyOrder) {
        if (cardsToLibrary != null && !cardsToLibrary.isEmpty()) {
            Cards cards = new CardsImpl(cardsToLibrary); // prevent possible ConcurrentModificationException
            if (!anyOrder) {
                // random order
                List<UUID> ids = new ArrayList<>(cards);
                Collections.shuffle(ids, RandomUtil.getRandom());
                for (UUID id : ids) {
                    moveObjectToLibrary(id, source, game, true);
                }
            } else {
                // user defined order
                UUID cardOwner = cards.getRandom(game).getOwnerId();
                TargetCard target = new TargetCard(Zone.ALL,
                        new FilterCard("card ORDER to put on the TOP of " +
                                (cardOwner.equals(playerId) ? "your" : game.getPlayer(cardOwner).getName() + "'s") +
                                " library (last one chosen will be topmost)"));
                target.setRequired(true);
                while (cards.size() > 1
                        && this.canRespond()
                        && this.choose(Outcome.Neutral, cards, target, source, game)) {
                    UUID targetObjectId = target.getFirstTarget();
                    if (targetObjectId == null) {
                        break;
                    }
                    cards.remove(targetObjectId);
                    moveObjectToLibrary(targetObjectId, source, game, true);
                    target.clearChosen();
                }
                for (UUID c : cards) {
                    moveObjectToLibrary(c, source, game, true);
                }
            }
        }
        return true;
    }

    @Override
    public boolean putCardsOnTopOfLibrary(Card cardToLibrary, Game game, Ability source, boolean anyOrder) {
        if (cardToLibrary != null) {
            return putCardsOnTopOfLibrary(new CardsImpl(cardToLibrary), game, source, anyOrder);
        }
        return true;
    }

    private void moveObjectToLibrary(UUID objectId, Ability source, Game game, boolean toTop) {
        MageObject mageObject = game.getObject(objectId);
        if (mageObject instanceof Spell && mageObject.isCopy()) {
            // Spell copies are not moved as cards, so here the no copy spell has to be selected to move
            // (but because copy and original have the same objectId the wrong spell can be selected from stack).
            // So let's check if the original spell is on the stack and has to be selected. // TODO: Better handling so each spell could be selected by a unique id
            Spell spellNoCopy = game.getStack().getSpell(source.getSourceId(), false);
            if (spellNoCopy != null) {
                mageObject = spellNoCopy;
            }
        }
        if (mageObject != null) {
            Zone fromZone = game.getState().getZone(objectId);
            if ((mageObject instanceof Permanent)) {
                this.moveCardToLibraryWithInfo((Permanent) mageObject, source, game, fromZone, toTop, false);
            } else if (mageObject instanceof Card) {
                this.moveCardToLibraryWithInfo((Card) mageObject, source, game, fromZone, toTop, false);
            }
        }
    }

    @Override
    public void setCastSourceIdWithAlternateCosts(UUID sourceId, ManaCosts<ManaCost> manaCosts, Costs<Cost> costs, MageIdentifier identifier) {
        // cost must be copied for data consistency between game simulations
        castSourceIdWithAlternateCosts
                .computeIfAbsent(sourceId, k -> new PlayerCastSourceIdWithAlternativeList())
                .put(identifier, new PlayerCastSourceIdWithAlternativeItem(identifier, manaCosts, costs));
    }

    @Override
    public Map<UUID, PlayerCastSourceIdWithAlternativeList> getCastSourceIdWithAlternateCosts() {
        return castSourceIdWithAlternateCosts;
    }

    @Override
    public void clearCastSourceIdWithAlternateCosts() {
        this.castSourceIdWithAlternateCosts.clear();
    }

    @Override
    public void setPayManaMode(boolean payManaMode) {
        this.payManaMode = payManaMode;
    }

    @Override
    public boolean isInPayManaMode() {
        return payManaMode;
    }

    @Override
    public boolean playCard(Card card, Game game, boolean noMana, ApprovingObject approvingObject) {
        if (card == null) {
            return false;
        }

        // play without timing and from any zone
        boolean result;
        if (card.isLand(game)) {
            result = playLand(card, game, true);
        } else {
            result = CardUtil.castSingle(this, null, game, card, noMana, null, approvingObject);
        }

        if (!result) {
            game.informPlayer(this, "You can't play " + card.getIdName() + '.');
        }
        return result;
    }

    /**
     * @param originalAbility
     * @param game
     * @param noMana          cast it without paying mana costs
     * @param approvingObject which object approved the cast
     * @return
     */
    @Override
    public boolean cast(SpellAbility originalAbility, Game game, boolean noMana, ApprovingObject approvingObject) {
        if (game == null || originalAbility == null) {
            return false;
        }

        // Use ability copy to avoid problems with targets and costs on recast (issue https://github.com/magefree/mage/issues/5189).
        SpellAbility ability = originalAbility.copy();
        Set<MageIdentifier> allowedIdentifiers = originalAbility.spellCanBeActivatedNow(getId(), game);
        ability.setControllerId(getId());
        ability.initSourceObjectZoneChangeCounter(game, true);

        //20091005 - 601.2a
        if (ability.getSourceId() == null) {
            logger.error("Ability without sourceId turn " + game.getTurnNum() + ". Ability: " + ability.getRule());
            return false;
        }
        Card card = game.getCard(ability.getSourceId());
        if (card != null) {
            Zone fromZone = game.getState().getZone(card.getMainCard().getId());
            GameEvent castEvent = GameEvent.getEvent(GameEvent.EventType.CAST_SPELL,
                    ability.getId(), ability, playerId, approvingObject);
            castEvent.setZone(fromZone);
            if (!game.replaceEvent(castEvent, ability)) {
                int bookmark = game.bookmarkState();
                setStoredBookmark(bookmark); // move global bookmark to current state (if you activated mana before then you can't rollback it)
                card.cast(game, fromZone, ability, playerId);
                Spell spell = game.getStack().getSpell(ability.getId());
                if (spell == null) {
                    logger.error("Got no spell from stack. ability: " + ability.getRule());
                    return false;
                }
                if (card.isCopy()) {
                    spell.setCopy(true, null);
                }
                // Update the zcc to the stack
                ability.initSourceObjectZoneChangeCounter(game, true);

                // ALTERNATIVE COST from dynamic effects
                // some effects set sourceId to cast without paying mana costs or other costs
                PlayerCastSourceIdWithAlternativeList alternateList = getCastSourceIdWithAlternateCosts().get(ability.getSourceId());
                PlayerCastSourceIdWithAlternativeItem alternateItem = alternateList != null
                        ? alternateList.find(approvingObject)
                        : null;

                if (alternateItem != null) {
                    Ability spellAbility = spell.getSpellAbility();
                    if (alternateItem.getManaCosts() == null) {
                        noMana = true;
                    } else {
                        spellAbility.clearManaCosts();
                        spellAbility.clearManaCostsToPay();
                        spellAbility.addCost(alternateItem.getManaCosts().copy());
                    }

                    // 118.9a Only one alternative cost can be applied to any one spell as it's being cast.
                    // The controller of the spell announces their intentions to pay that cost as described in rule 601.2b.
                    allowedIdentifiers = Collections.emptySet();

                    spellAbility.clearCosts();
                    spellAbility.addCost(alternateItem.getCosts());
                }
                clearCastSourceIdWithAlternateCosts(); // TODO: test multiple alternative cost for different cards as same time

                castEvent = GameEvent.getEvent(GameEvent.EventType.CAST_SPELL,
                        spell.getSpellAbility().getId(), spell.getSpellAbility(), playerId, approvingObject);
                castEvent.setZone(fromZone);
                game.fireEvent(castEvent);
                if (spell.activate(game, allowedIdentifiers, noMana)) {
                    game.processAction();
                    GameEvent castedEvent = GameEvent.getEvent(GameEvent.EventType.SPELL_CAST,
                            ability.getId(), ability, playerId, approvingObject);
                    castedEvent.setZone(fromZone);
                    game.fireEvent(castedEvent);
                    if (!game.isSimulation()) {
                        game.informPlayers(getLogName() + spell.getActivatedMessage(game, fromZone));
                    }
                    game.removeBookmark(bookmark);
                    resetStoredBookmark(game);
                    return true;
                }
                restoreState(bookmark, ability.getRule(), game);
            }
        }
        return false;
    }

    @Override
    public boolean playLand(Card card, Game game, boolean ignoreTiming) {
        if (card == null) {
            return false;
        }
        ActivatedAbility playLandAbility = null;
        for (Ability ability : card.getAbilities(game)) {
            if (ability instanceof PlayLandAbility) {
                playLandAbility = (ActivatedAbility) ability;
            }
        }

        if (playLandAbility == null) {
            return false;
        }

        //20091005 - 114.2a
        ActivationStatus activationStatus = playLandAbility.canActivate(this.playerId, game);
        if (ignoreTiming) {
            if (!canPlayLand() || !isActivePlayer(game)) {
                // ignore timing does not mean that more lands than normal can be played
                // it also has to be your turn
                return false;
            }
        } else {
            if (!activationStatus.canActivate()) {
                return false;
            }
        }

        ApprovingObjectResult approvingResult = chooseApprovingObject(
                game,
                activationStatus.getApprovingObjects().stream().collect(Collectors.toList()),
                false
        );
        if (approvingResult.status.equals(ApprovingObjectResultStatus.NOT_REQUIRED_NO_CHOICE)) {
            return false; // canceled choice of approving object.
        }

        //20091005 - 305.1
        if (!game.replaceEvent(GameEvent.getEvent(GameEvent.EventType.PLAY_LAND,
                card.getId(), playLandAbility, playerId, approvingResult.approvingObject))) {
            // int bookmark = game.bookmarkState();
            // land events must return original zone (uses for commander watcher)
            Zone cardZoneBefore = game.getState().getZone(card.getId());
            GameEvent landEventBefore = GameEvent.getEvent(GameEvent.EventType.PLAY_LAND,
                    card.getId(), playLandAbility, playerId, approvingResult.approvingObject);
            landEventBefore.setZone(cardZoneBefore);
            game.fireEvent(landEventBefore);

            if (moveCards(card, Zone.BATTLEFIELD, playLandAbility, game, false, false, false, null)) {
                incrementLandsPlayed();
                GameEvent landEventAfter = GameEvent.getEvent(GameEvent.EventType.LAND_PLAYED,
                        card.getId(), playLandAbility, playerId, approvingResult.approvingObject);
                landEventAfter.setZone(cardZoneBefore);
                game.fireEvent(landEventAfter);

                String playText = getLogName() + " plays " + card.getLogName();
                if (card instanceof ModalDoubleFacedCardHalf) {
                    ModalDoubleFacedCard mdfCard = (ModalDoubleFacedCard) card.getMainCard();
                    playText = getLogName() + " plays " + GameLog.replaceNameByColoredName(card, card.getName(), mdfCard)
                            + " as MDF side of " + GameLog.getColoredObjectIdName(mdfCard);
                }
                game.informPlayers(playText);
                // game.removeBookmark(bookmark);
                resetStoredBookmark(game); // prevent undo after playing a land
                return true;
            }
            // putOntoBattlefield returned false if putOntoBattlefield was replaced by replacement effect (e.g. Kjeldoran Outpost).
            // But that would undo the effect completely,
            // what makes no real sense. So it makes no sense to generally do a restoreState here.
            // restoreState(bookmark, card.getName(), game);
        }
        // if the to play the land is replaced (e.g. Kjeldoran Outpost and don't sacrificing a Plains) it's a valid state so returning true here
        return true;
    }

    private enum ApprovingObjectResultStatus {
        CHOSEN,
        NO_POSSIBLE_CHOICE,
        NOT_REQUIRED_NO_CHOICE,
    }

    private static class ApprovingObjectResult {
        public final ApprovingObjectResultStatus status;
        public final ApprovingObject approvingObject; // not null iff status is CHOSEN

        private ApprovingObjectResult(ApprovingObjectResultStatus status, ApprovingObject approvingObject) {
            this.status = status;
            this.approvingObject = approvingObject;
        }
    }

    private ApprovingObjectResult chooseApprovingObject(Game game, List<ApprovingObject> possibleApprovingObjects, boolean required) {
        // Choosing
        if (possibleApprovingObjects.isEmpty()) {
            return new ApprovingObjectResult(ApprovingObjectResultStatus.NO_POSSIBLE_CHOICE, null);
        } else {
            // Select the ability that you use to permit the action
            Map<String, String> keyChoices = new HashMap<>();
            int i = 0;
            for (ApprovingObject possibleApprovingObject : possibleApprovingObjects) {
                MageObject mageObject = game.getObject(possibleApprovingObject.getApprovingAbility().getSourceId());
                String choiceValue = "";
                MageIdentifier identifier = possibleApprovingObject.getApprovingAbility().getIdentifier();
                if (!identifier.getAdditionalText().isEmpty()) {
                    choiceValue += identifier.getAdditionalText() + ": ";
                }
                if (mageObject == null) {
                    choiceValue += possibleApprovingObject.getApprovingAbility().getRule();
                } else {
                    choiceValue += mageObject.getIdName() + ": ";
                    String moreDetails = possibleApprovingObject.getApprovingAbility().getRule(mageObject.getName());
                    choiceValue += moreDetails.isEmpty() ? "Cast normally" : moreDetails;
                }
                keyChoices.put((i++) + "", choiceValue);
            }

            int choice = 0;
            if (!game.inCheckPlayableState() && keyChoices.size() > 1) {
                Choice choicePermitting = new ChoiceImpl(required);
                choicePermitting.setMessage("Choose the permitting object");
                choicePermitting.setKeyChoices(keyChoices);
                if (canRespond()) {
                    if (choose(Outcome.Neutral, choicePermitting, game)) {
                        String choiceKey = choicePermitting.getChoiceKey();
                        if (choiceKey != null) {
                            choice = Integer.parseInt(choiceKey);
                        }
                    } else {
                        return new ApprovingObjectResult(ApprovingObjectResultStatus.NOT_REQUIRED_NO_CHOICE, null);
                    }
                }
            }
            return new ApprovingObjectResult(ApprovingObjectResultStatus.CHOSEN, possibleApprovingObjects.get(choice));
        }
    }

    protected boolean playManaAbility(ActivatedManaAbilityImpl ability, Game game) {
        // 605.3c Once a player begins to activate a mana ability, that ability can't be activated again until it has resolved.
        if (game.getState().isActivatingManaAbility(ability)) {
            return false;
        }
        int bookmark = game.bookmarkState();
        String activatingKey = game.getState().startActivatingManaAbility(ability);
        try {
            // 20260116 - 109.4a
            // The controller of a mana ability is determined as though it were on the stack.
            // Don't generate a new id because it's not necessary and breaks mana events, see #14822
            // ability.newId();
            ability.setControllerId(playerId);
            if (ability.activate(game, false)) {
                fireActivatedAbilityEvent(ability, game);
                if (ability.resolve(game)) {
                    if (ability.isUndoPossible()) {
                        if (storedBookmark == -1 || storedBookmark > bookmark) { // e.g. useful for undo Nykthos, Shrine to Nyx
                            setStoredBookmark(bookmark);
                        }
                    } else {
                        game.removeBookmark(bookmark);
                        resetStoredBookmark(game);
                    }
                    return true;
                }
            }
            // 605.3b "An activated mana ability doesn't go on the stack"
            restoreStateKeepingStack(bookmark, ability.getRule(), game);
            return false;
        } finally {
            game.getState().finishActivatingManaAbility(activatingKey);
        }
    }

    /**
     * Fire activated ability event for both normal abilities with stack and mana abilities without stack (602.2b + 601.2i, 605.3)
     * Special actions aren't activated abilities and ignored here (116.1)
     */
    private void fireActivatedAbilityEvent(ActivatedAbility ability, Game game) {
        game.fireEvent(GameEvent.getEvent(GameEvent.EventType.ACTIVATED_ABILITY, ability.getId(), ability, playerId));
    }

    protected boolean playAbility(ActivatedAbility ability, Game game) {
        //20091005 - 602.2a
        int bookmark = game.bookmarkState();
        if (ability.isUsesStack()) {
            // put to stack
            setStoredBookmark(bookmark); // move global bookmark to current state (if you activated mana before then you can't rollback it)
            ability.newId();
            ability.setControllerId(playerId);
            game.getStack().push(game, new StackAbility(ability, playerId));
            if (ability.activate(game, false)) {
                fireActivatedAbilityEvent(ability, game);
                if (!game.isSimulation()) {
                    game.informPlayers(getLogName() + ability.getGameLogMessage(game));
                }
                game.removeBookmark(bookmark);
                resetStoredBookmark(game);
                return true;
            }
        } else {
            // resolve without stack
            if (ability.activate(game, false)) {
                fireActivatedAbilityEvent(ability, game);
                ability.resolve(game);
                game.removeBookmark(bookmark);
                resetStoredBookmark(game);
                return true;
            }
        }
        restoreState(bookmark, ability.getRule(), game);
        return false;
    }

    protected boolean specialAction(SpecialAction action, Game game) {
        //20091005 - 114
        if (!game.replaceEvent(GameEvent.getEvent(GameEvent.EventType.TAKE_SPECIAL_ACTION,
                action.getId(), action, getId()))) {
            int bookmark = game.bookmarkState();
            action.setControllerId(playerId); // for Volrath's Curse / Lost in Thought
            if (action.activate(game, false)) {
                game.fireEvent(GameEvent.getEvent(GameEvent.EventType.TAKEN_SPECIAL_ACTION,
                        action.getId(), action, getId()));
                if (!game.isSimulation()) {
                    game.informPlayers(getLogName() + action.getGameLogMessage(game));
                }
                if (action.resolve(game)) {
                    game.removeBookmark(bookmark);
                    resetStoredBookmark(game);
                    return true;
                }
            }
            restoreState(bookmark, action.getRule(), game);
        }
        return false;
    }

    protected boolean specialManaPayment(SpecialAction action, Game game) {
        //20091005 - 114
        if (!game.replaceEvent(GameEvent.getEvent(GameEvent.EventType.TAKE_SPECIAL_MANA_PAYMENT,
                action.getId(), action, getId()))) {
            int bookmark = game.bookmarkState();
            action.setControllerId(playerId);
            if (action.activate(game, false)) {
                game.fireEvent(GameEvent.getEvent(GameEvent.EventType.TAKEN_SPECIAL_MANA_PAYMENT,
                        action.getId(), action, getId()));
                if (!game.isSimulation()) {
                    game.informPlayers(getLogName() + action.getGameLogMessage(game));
                }
                if (action.resolve(game)) {
                    game.removeBookmark(bookmark);
                    resetStoredBookmark(game);
                    return true;
                }
            }
            // like mana abilities, special mana payments don't use the stack
            restoreStateKeepingStack(bookmark, action.getRule(), game);
        }
        return false;
    }

    @Override
    public boolean activateAbility(ActivatedAbility ability, Game game) {
        if (ability == null) {
            return false;
        }
        boolean result;
        if (ability instanceof PassAbility) {
            pass(game);
            return true;
        }
        Card card = game.getCard(ability.getSourceId());
        if (ability instanceof PlayLandAsCommanderAbility) {

            // LAND as commander: play land with cost, but without stack
            ActivationStatus activationStatus = ability.canActivate(this.playerId, game);
            if (!activationStatus.canActivate() || !this.canPlayLand()) {
                return false;
            }
            if (card == null) {
                return false;
            }

            // Copy, and try to pay for and apply effects
            Ability activatingAbility = ability.copy();
            if (activatingAbility.activate(game, false)) {
                result = playLand(card, game, false);
            } else {
                result = false;
            }

        } else if (ability instanceof PlayLandAbility) {

            // LAND as normal card: without cost and stack
            result = playLand(card, game, false);

        } else {

            // ABILITY
            ActivationStatus activationStatus = ability.canActivate(this.playerId, game);
            if (!activationStatus.canActivate()) {
                return false;
            }

            switch (ability.getAbilityType()) {
                case SPECIAL_ACTION:
                    result = specialAction((SpecialAction) ability.copy(), game);
                    break;
                case SPECIAL_MANA_PAYMENT:
                    result = specialManaPayment((SpecialAction) ability.copy(), game);
                    break;
                case ACTIVATED_MANA:
                    result = playManaAbility((ActivatedManaAbilityImpl) ability.copy(), game);
                    break;
                case SPELL:
                    ApprovingObjectResult approvingResult = chooseApprovingObject(
                            game,
                            activationStatus.getApprovingObjects().stream().collect(Collectors.toList()),
                            false
                    );
                    if (approvingResult.status.equals(ApprovingObjectResultStatus.NOT_REQUIRED_NO_CHOICE)) {
                        return false; // chosen to not approve any AsThough.
                    }

                    result = cast((SpellAbility) ability, game, false, approvingResult.approvingObject);
                    break;
                default:
                    result = playAbility(ability.copy(), game);
                    break;
            }
        }

        //if player has taken an action then reset all player passed flags
        justActivatedType = null;
        if (result) {
            if (isHuman() && (ability.getAbilityType() == AbilityType.SPELL || ability.getAbilityType().isActivatedAbility())) {
                if (ability.isUsesStack()) { // if the ability does not use the stack (e.g. Suspend) auto pass would go to next phase unintended
                    setJustActivatedType(ability.getAbilityType());
                }
            }
            game.getPlayers().resetPassed();
        }
        return result;
    }

    @Override
    public boolean triggerAbility(TriggeredAbility triggeredAbility, Game game) {
        if (triggeredAbility == null) {
            logger.warn("Null source in triggerAbility method");
            throw new IllegalArgumentException("source TriggeredAbility  must not be null");
        }
        //20091005 - 603.3c, 603.3d
        int bookmark = game.bookmarkState();
        TriggeredAbility ability = triggeredAbility.copy();
        ability.adjustTargets(game);
        if (ability.canChooseTarget(game, playerId)) {
            if (ability.isUsesStack()) {
                game.getStack().push(game, new StackAbility(ability, playerId));
            }
            if (ability.activate(game, false)) {
                if ((ability.isUsesStack()
                        || ability.getRuleVisible())
                        && !game.isSimulation()) {
                    game.informPlayers(getLogName() + " - " + ability.getGameLogMessage(game));
                }
                if (!ability.isUsesStack()) {
                    ability.resolve(game);
                } else {
                    game.fireEvent(new GameEvent(
                            GameEvent.EventType.TRIGGERED_ABILITY,
                            ability.getId(), ability, ability.getControllerId()
                    ));
                }
                game.removeBookmark(bookmark);
                return true;
            }
        }
        restoreState(bookmark, triggeredAbility.getRule(), game); // why restore is needed here? (to remove the triggered ability from the stack because of no possible targets)
        return false;
    }

    /**
     * Return spells for possible cast Uses in GUI to show only playable spells
     * for choosing from the card (example: effect allow to cast card and player
     * must choose the spell ability)
     *
     * @param game
     * @param playerId
     * @param object
     * @param zone
     * @param noMana
     * @return
     */
    public static Map<UUID, SpellAbility> getCastableSpellAbilities(Game game, UUID playerId, MageObject object, Zone zone, boolean noMana) {
        // it uses simple check from spellCanBeActivatedNow
        // reason: no approved info here (e.g. forced to choose spell ability from cast card)
        LinkedHashMap<UUID, SpellAbility> useable = new LinkedHashMap<>();
        Abilities<Ability> allAbilities;
        if (object instanceof Card) {
            allAbilities = ((Card) object).getAbilities(game);
        } else {
            allAbilities = object.getAbilities();
        }
        for (SpellAbility spellAbility : allAbilities
                .stream()
                .filter(SpellAbility.class::isInstance)
                .map(SpellAbility.class::cast)
                .collect(Collectors.toList())) {
            switch (spellAbility.getSpellAbilityType()) {
                case BASE_ALTERNATE:
                    // rules:
                    // If you cast a spell “without paying its mana cost,” you can’t choose to cast it for
                    // any alternative costs. You can, however, pay additional costs, such as kicker costs.
                    // If the card has any mandatory additional costs, those must be paid to cast the spell.
                    // (2021-02-05)
                    if (!noMana) {
                        Set<MageIdentifier> allowedToBeCastNow = spellAbility.spellCanBeActivatedNow(playerId, game);
                        if (allowedToBeCastNow.contains(MageIdentifier.Default) || allowedToBeCastNow.contains(spellAbility.getIdentifier())) {
                            useable.put(spellAbility.getId(), spellAbility);  // example: Chandra, Torch of Defiance +1 loyal ability
                        }
                        return useable;
                    }
                    break;
                case SPLIT_FUSED:
                    // rules:
                    // If you cast a split card with fuse from your hand without paying its mana cost,
                    // you can choose to use its fuse ability and cast both halves without paying their mana costs.
                    if (zone == Zone.HAND && spellAbility.canChooseTarget(game, playerId)) {
                        useable.put(spellAbility.getId(), spellAbility);
                    }
                case SPLIT:
                    if (((SplitCard) object).getLeftHalfCard().getSpellAbility().canChooseTarget(game, playerId)) {
                        useable.put(
                                ((SplitCard) object).getLeftHalfCard().getSpellAbility().getId(),
                                ((SplitCard) object).getLeftHalfCard().getSpellAbility()
                        );
                    }
                    if (((SplitCard) object).getRightHalfCard().getSpellAbility().canChooseTarget(game, playerId)) {
                        useable.put(
                                ((SplitCard) object).getRightHalfCard().getSpellAbility().getId(),
                                ((SplitCard) object).getRightHalfCard().getSpellAbility()
                        );
                    }
                    return useable;
                case SPLIT_AFTERMATH:
                    // TODO: wtf, all splut cases must be reworked to use shared logic
                    // SplitCard.getAbilities(game) filters out SPLIT_AFTERMATH and exposes SPLIT_LEFT/SPLIT_RIGHT instead
                    // (handled in default via AftermathSpellAbility.spellCanBeActivatedNow), so this branch is unreachable.
                    throw new IllegalStateException("Wrong code usage: SPLIT_AFTERMATH must be filtered out by SplitCard.getAbilities and handled per half - " + object.getName());
                default: {
                    Set<MageIdentifier> allowedToBeCastNow = spellAbility.spellCanBeActivatedNow(playerId, game);
                    if (allowedToBeCastNow.contains(MageIdentifier.Default) || allowedToBeCastNow.contains(spellAbility.getIdentifier())) {
                        useable.put(spellAbility.getId(), spellAbility);
                    }
                }
            }
        }
        return useable;
    }

    @Override
    public Map<UUID, ActivatedAbility> getPlayableActivatedAbilities(MageObject object, Zone zone, Game game) {
        LinkedHashMap<UUID, ActivatedAbility> useable = new LinkedHashMap<>();
        // stack abilities - can't activate anything
        // spell ability - can activate additional abilities (example: "Lightning Storm")
        if (object instanceof StackAbility || object == null) {
            return useable;
        }

        // collect and filter playable activated abilities
        // GUI: user clicks on card, but it must activate ability from ANY card's parts (main, left, right)
        Set<UUID> needIds = CardUtil.getObjectParts(object);

        // workaround to find all abilities first and filter it for one object
        List<ActivatedAbility> allPlayable = getPlayable(game, true, zone, false);
        for (ActivatedAbility ability : allPlayable) {
            if (needIds.contains(ability.getSourceId())) {
                useable.putIfAbsent(ability.getId(), ability);
            }
        }

        return useable;
    }

    protected Map<UUID, ActivatedManaAbilityImpl> getUseableManaAbilities(MageObject object, Zone zone, Game game) {
        LinkedHashMap<UUID, ActivatedManaAbilityImpl> useable = new LinkedHashMap<>();
        boolean canUse = !(object instanceof Permanent) || ((Permanent) object).canUseActivatedAbilities(game);
        for (ActivatedManaAbilityImpl ability : object.getAbilities().getActivatedManaAbilities(zone)) {
            if (canUse || ability.getAbilityType() == AbilityType.SPECIAL_ACTION) {
                if (ability.canActivate(playerId, game).canActivate()) {
                    useable.put(ability.getId(), ability);
                }
            }
        }
        return useable;
    }

    @Override
    public void incrementLandsPlayed() {
        landsPlayed++;
    }

    @Override
    public void resetLandsPlayed() {
        landsPlayed = 0;
    }

    @Override
    public int getLandsPlayed() {
        return landsPlayed;
    }

    @Override
    public boolean canPlayLand() {
        //20091005 - 114.2a
        return landsPlayed < landsPerTurn;
    }

    protected boolean isActivePlayer(Game game) {
        return game.isActivePlayer(this.playerId);
    }

    @Override
    public void shuffleLibrary(Ability source, Game game) {
        if (!game.replaceEvent(GameEvent.getEvent(GameEvent.EventType.SHUFFLE_LIBRARY, playerId, source, playerId))) {
            this.library.shuffle();
            if (!game.isSimulation()) {
                game.informPlayers(getLogName() + "'s library is shuffled" + CardUtil.getSourceLogName(game, source));
            }
            game.fireEvent(GameEvent.getEvent(GameEvent.EventType.LIBRARY_SHUFFLED, playerId, source, playerId));
        }
    }

    @Override
    public void revealCards(Ability source, Cards cards, Game game) {
        revealCards(source, null, cards, game, true);
    }

    @Override
    public void revealCards(String titleSuffix, Cards cards, Game game) {
        revealCards(titleSuffix, cards, game, true);
    }

    @Override
    public void revealCards(String titleSuffix, Cards cards, Game game, boolean postToLog) {
        revealCards(null, titleSuffix, cards, game, postToLog);
    }

    @Override
    public void revealCards(Ability source, String titleSuffix, Cards cards, Game game) {
        revealCards(source, titleSuffix, cards, game, true);
    }

    @Override
    public void revealCards(Ability source, String titleSuffix, Cards cards, Game game, boolean postToLog) {
        if (cards == null || cards.isEmpty()) {
            return;
        }
        if (postToLog) {
            game.getState().getRevealed().add(CardUtil.createObjectRelatedWindowTitle(source, game, titleSuffix), cards);
        } else {
            game.getState().getRevealed().update(CardUtil.createObjectRelatedWindowTitle(source, game, titleSuffix), cards);
        }
        if (postToLog && !game.isSimulation()) {
            StringBuilder sb = new StringBuilder(getLogName()).append(" reveals ");
            int current = 0;
            int last = cards.size();
            for (Card card : cards.getCards(game)) {
                current++;
                if (card instanceof PermanentCard && card.isFaceDown(game)) {
                    sb.append(GameLog.getColoredObjectName(card.getMainCard()));
                } else {
                    sb.append(GameLog.getColoredObjectName(card)); // TODO: see same usage in OfferingAbility for hide card's id (is it needs for reveal too?!)
                }
                if (current < last) {
                    sb.append(", ");
                }
            }
            sb.append(CardUtil.getSourceLogName(game, source));
            game.informPlayers(sb.toString());
        }
    }

    @Override
    public void lookAtCards(String titleSuffix, Card card, Game game) {
        game.getState().getLookedAt(this.playerId).add(titleSuffix, card);
        game.fireUpdatePlayersEvent();
    }

    @Override
    public void lookAtCards(String titleSuffix, Cards cards, Game game) {
        this.lookAtCards(null, titleSuffix, cards, game);
    }

    @Override
    public void lookAtCards(Ability source, String titleSuffix, Cards cards, Game game) {
        game.getState().getLookedAt(this.playerId).add(CardUtil.createObjectRelatedWindowTitle(source, game, titleSuffix), cards);
        game.fireUpdatePlayersEvent();
    }

    @Override
    public void phasing(Game game) {
        //20091005 - 502.1
        List<Permanent> phasedOut = game.getBattlefield().getPhasedOut(playerId);
        for (Permanent permanent : game.getBattlefield().getPhasingOut(game, playerId)) {
            // 502.15i When a permanent phases out, any local enchantments or Equipment
            // attached to that permanent phase out at the same time. This alternate way of
            // phasing out is known as phasing out "indirectly." An enchantment or Equipment
            // that phased out indirectly won't phase in by itself, but instead phases in
            // along with the card it's attached to.
            Permanent attachedTo = game.getPermanent(permanent.getAttachedTo());
            if (!(attachedTo != null && attachedTo.isControlledBy(this.getId()))) {
                permanent.phaseOut(game, false);
            }
        }
        for (Permanent permanent : phasedOut) {
            if (!permanent.isPhasedOutIndirectly()) {
                permanent.phaseIn(game);
            }
        }
    }

    @Override
    public void untap(Game game) {
        // create list of all "notMoreThan" effects to track which one are consumed
        Map<Entry<RestrictionUntapNotMoreThanEffect, Set<Ability>>, Integer> notMoreThanEffectsUsage = new HashMap<>();
        for (Entry<RestrictionUntapNotMoreThanEffect, Set<Ability>> restrictionEffect
                : game.getContinuousEffects().getApplicableRestrictionUntapNotMoreThanEffects(this, game).entrySet()) {
            notMoreThanEffectsUsage.put(restrictionEffect, restrictionEffect.getKey().getNumber());
        }

        if (!notMoreThanEffectsUsage.isEmpty()) {
            // create list of all permanents that can be untapped generally
            List<Permanent> canBeUntapped = new ArrayList<>();
            for (Permanent permanent : game.getBattlefield().getAllActivePermanents(playerId)) {
                boolean untap = true;
                for (RestrictionEffect effect : game.getContinuousEffects().getApplicableRestrictionEffects(permanent, game).keySet()) {
                    untap &= effect.canBeUntapped(permanent, null, game, true);
                }
                if (untap) {
                    canBeUntapped.add(permanent);
                }
            }
            // selected permanents to untap
            List<Permanent> selectedToUntap = new ArrayList<>();

            // player can cancel the selection of an effect to use a preferred order of restriction effects
            boolean playerCanceledSelection;
            do {
                playerCanceledSelection = false;
                // select permanents to untap to consume the "notMoreThan" effects
                for (Map.Entry<Entry<RestrictionUntapNotMoreThanEffect, Set<Ability>>, Integer> handledEntry : notMoreThanEffectsUsage.entrySet()) {
                    // select a permanent to untap for this entry
                    int numberToUntap = handledEntry.getValue();
                    if (numberToUntap > 0) {

                        List<Permanent> leftForUntap = getPermanentsThatCanBeUntapped(game,
                                canBeUntapped,
                                handledEntry.getKey().getKey(),
                                notMoreThanEffectsUsage);

                        FilterControlledPermanent filter = handledEntry.getKey().getKey().getFilter().copy();
                        String message = filter.getMessage();
                        // omit already from other untap effects selected permanents
                        for (Permanent permanent : selectedToUntap) {
                            filter.add(Predicates.not(new PermanentIdPredicate(permanent.getId())));
                        }
                        // while targets left and there is still allowed to untap
                        while (canRespond() && !leftForUntap.isEmpty() && numberToUntap > 0) {
                            // player has to select the permanent they want to untap for this restriction
                            Ability ability = handledEntry.getKey().getValue().iterator().next();
                            if (ability != null) {
                                StringBuilder sb = new StringBuilder(message).append(" to untap").append(" (").append(Math.min(leftForUntap.size(),
                                        numberToUntap)).append(" in total");
                                MageObject effectSource = game.getObject(ability.getSourceId());
                                if (effectSource != null) {
                                    sb.append(" from ").append(effectSource.getLogName());
                                }
                                sb.append(')');
                                filter.setMessage(sb.toString());
                                Target target = new TargetPermanent(1, 1, filter, true);
                                if (!this.chooseTarget(Outcome.Untap, target, ability, game)) {
                                    // player canceled, go on with the next effect (if no other effect available, this effect will be active again)
                                    playerCanceledSelection = true;
                                    break;
                                }
                                Permanent selectedPermanent = game.getPermanent(target.getFirstTarget());
                                if (leftForUntap.contains(selectedPermanent)) {
                                    selectedToUntap.add(selectedPermanent);
                                    numberToUntap--;
                                    // don't allow to select same permanent twice
                                    filter.add(Predicates.not(new PermanentIdPredicate(selectedPermanent.getId())));
                                    // reduce available untap numbers from other "UntapNotMoreThan" effects if selected permanent applies to their filter too
                                    for (Entry<Entry<RestrictionUntapNotMoreThanEffect, Set<Ability>>, Integer> notMoreThanEffect : notMoreThanEffectsUsage.entrySet()) {
                                        if (notMoreThanEffect.getValue() > 0
                                                && notMoreThanEffect.getKey().getKey().getFilter().match(selectedPermanent, game)) {
                                            notMoreThanEffect.setValue(notMoreThanEffect.getValue() - 1);
                                        }
                                    }
                                    // update the left for untap list
                                    leftForUntap = getPermanentsThatCanBeUntapped(game,
                                            canBeUntapped,
                                            handledEntry.getKey().getKey(),
                                            notMoreThanEffectsUsage);
                                    // remove already selected permanents
                                    for (Permanent permanent : selectedToUntap) {
                                        leftForUntap.remove(permanent);
                                    }

                                } else {
                                    // player selected a permanent that is restricted by another effect, disallow it (so AI can select another one)
                                    filter.add(Predicates.not(new PermanentIdPredicate(selectedPermanent.getId())));
                                    if (this.isHuman() && !game.isSimulation()) {
                                        game.informPlayer(this, "This permanent can't be untapped because of other restricting effect.");
                                    }
                                }
                            }
                        }
                    }
                }

            } while (canRespond() && playerCanceledSelection);

            if (!game.isSimulation()) {
                // show in log which permanents were selected to untap
                for (Permanent permanent : selectedToUntap) {
                    game.informPlayers(this.getLogName() + " untapped " + permanent.getLogName());
                }
            }
            // untap if permanent is not concerned by notMoreThan effects or is included in the selectedToUntapList
            for (Permanent permanent : canBeUntapped) {
                boolean doUntap = true;
                if (!selectedToUntap.contains(permanent)) {
                    // if the permanent is covered by one of the restriction effects, don't untap it
                    for (Entry<Entry<RestrictionUntapNotMoreThanEffect, Set<Ability>>, Integer> notMoreThanEffect : notMoreThanEffectsUsage.entrySet()) {
                        if (notMoreThanEffect.getKey().getKey().getFilter().match(permanent, game)) {
                            doUntap = false;
                            break;
                        }
                    }
                }
                if (permanent != null && doUntap) {
                    permanent.untap(game);
                }

            }

        } else {
            //20091005 - 502.2

            for (Permanent permanent : game.getBattlefield().getAllActivePermanents(playerId)) {
                boolean untap = true;
                for (RestrictionEffect effect : game.getContinuousEffects().getApplicableRestrictionEffects(permanent, game).keySet()) {
                    untap &= effect.canBeUntapped(permanent, null, game, true);
                }
                if (untap) {
                    permanent.untap(game);
                }
            }
        }
    }

    private List<Permanent> getPermanentsThatCanBeUntapped(Game game, List<Permanent> canBeUntapped, RestrictionUntapNotMoreThanEffect handledEffect, Map<Entry<RestrictionUntapNotMoreThanEffect, Set<Ability>>, Integer> notMoreThanEffectsUsage) {
        List<Permanent> leftForUntap = new ArrayList<>();
        // select permanents that can still be untapped
        for (Permanent permanent : canBeUntapped) {
            if (handledEffect.getFilter().match(permanent, game)) { // matches the restricted permanents of handled entry
                boolean canBeSelected = true;
                // check if the permanent is restricted by another restriction that has left no permanent
                for (Entry<Entry<RestrictionUntapNotMoreThanEffect, Set<Ability>>, Integer> notMoreThanEffect : notMoreThanEffectsUsage.entrySet()) {
                    if (notMoreThanEffect.getKey().getKey().getFilter().match(permanent, game)
                            && notMoreThanEffect.getValue() == 0) {
                        canBeSelected = false;
                        break;
                    }
                }
                if (canBeSelected) {
                    leftForUntap.add(permanent);
                }
            }
        }
        return leftForUntap;
    }

    @Override
    public UUID getId() {
        return playerId;
    }

    @Override
    public Cards getHand() {
        return hand;
    }

    @Override
    public Graveyard getGraveyard() {
        return graveyard;
    }

    @Override
    public ManaPool getManaPool() {
        return this.manaPool;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getLogName() {
        return GameLog.getColoredPlayerName(name);
    }

    @Override
    public boolean isHuman() {
        return human;
    }

    @Override
    public Library getLibrary() {
        return library;
    }

    @Override
    public Cards getSideboard() {
        return sideboard;
    }

    @Override
    public int getLife() {
        return life;
    }

    @Override
    public void initLife(int life) {
        this.life = life;
    }

    @Override
    public void setLife(int life, Game game, Ability source) {
        // rule 118.5
        if (life > this.life) {
            gainLife(life - this.life, game, source);
        } else if (life < this.life) {
            loseLife(this.life - life, game, source, false);
        }
    }

    @Override
    public void setLifeTotalCanChange(boolean lifeTotalCanChange) {
        this.canGainLife = lifeTotalCanChange;
        this.canLoseLife = lifeTotalCanChange;
    }

    @Override
    public boolean isLifeTotalCanChange() {
        return canGainLife || canLoseLife;
    }

    @Override
    public List<AlternativeSourceCosts> getAlternativeSourceCosts() {
        return alternativeSourceCosts;
    }

    @Override
    public boolean isCanLoseLife() {
        return canLoseLife;
    }

    @Override
    public void setCanLoseLife(boolean canLoseLife) {
        this.canLoseLife = canLoseLife;
    }

    @Override
    public int loseLife(int amount, Game game, Ability source, boolean atCombat, UUID attackerId) {
        if (!canLoseLife || !this.isInGame()) {
            return 0;
        }
        GameEvent event = new GameEvent(GameEvent.EventType.LOSE_LIFE,
                playerId, source, playerId, amount, atCombat);
        if (!game.replaceEvent(event)) {
            this.life = CardUtil.overflowDec(this.life, event.getAmount());
            if (!game.isSimulation()) {
                UUID needId = attackerId;
                if (needId == null) {
                    needId = source == null ? null : source.getSourceId();
                }
                game.informPlayers(this.getLogName() + " loses " + event.getAmount() + " life"
                        + (atCombat ? " at combat" : "") + CardUtil.getSourceLogName(game, " from ", needId, "", ""));
            }
            if (event.getAmount() > 0) {
                LifeLostEvent lifeLostEvent = new LifeLostEvent(playerId, source, event.getAmount(), atCombat);
                game.fireEvent(lifeLostEvent);
                game.getState().addSimultaneousLifeLossToBatch(lifeLostEvent, game);
            }
            return event.getAmount();
        }
        return 0;
    }

    @Override
    public int loseLife(int amount, Game game, Ability source, boolean atCombat) {
        return loseLife(amount, game, source, atCombat, null);
    }

    @Override
    public boolean isCanGainLife() {
        return canGainLife;
    }

    @Override
    public void setCanGainLife(boolean canGainLife) {
        this.canGainLife = canGainLife;
    }

    @Override
    public int gainLife(int amount, Game game, Ability source) {
        if (!canGainLife || amount <= 0) {
            return 0;
        }
        GameEvent event = new GameEvent(GameEvent.EventType.GAIN_LIFE,
                playerId, source, playerId, amount, false);
        if (!game.replaceEvent(event)) {
            // TODO: lock life at Integer.MAX_VALUE if reached, until it's set to a different amount
            // (https://magic.wizards.com/en/articles/archive/news/unstable-faqawaslfaqpaftidawabiajtbt-2017-12-06 - "infinite" life total stays infinite no matter how much is gained or lost)
            // this.life += event.getAmount();
            this.life = CardUtil.overflowInc(this.life, event.getAmount());
            if (!game.isSimulation()) {
                game.informPlayers(this.getLogName() + " gains " + event.getAmount() + " life" + CardUtil.getSourceLogName(game, source));
            }
            game.fireEvent(GameEvent.getEvent(GameEvent.EventType.GAINED_LIFE,
                    playerId, source, playerId, event.getAmount()));
            return event.getAmount();
        }
        return 0;
    }

    @Override
    public void exchangeLife(Player player, Ability source, Game game) {
        int lifePlayer1 = getLife();
        int lifePlayer2 = player.getLife();
        if ((lifePlayer1 != lifePlayer2 && this.isLifeTotalCanChange() && player.isLifeTotalCanChange())
                && (lifePlayer1 >= lifePlayer2 || (this.isCanGainLife() && player.isCanLoseLife()))
                && (lifePlayer1 <= lifePlayer2 || (this.isCanLoseLife() && player.isCanGainLife()))) {
            this.setLife(lifePlayer2, game, source);
            player.setLife(lifePlayer1, game, source);
        }
    }

    @Override
    public int damage(int damage, Ability source, Game game) {
        return doDamage(damage, source.getSourceId(), source, game, false, true, null);
    }

    @Override
    public int damage(int damage, UUID attackerId, Ability source, Game game) {
        return doDamage(damage, attackerId, source, game, false, true, null);
    }

    @Override
    public int damage(int damage, UUID attackerId, Ability source, Game game, boolean combatDamage, boolean preventable) {
        return doDamage(damage, attackerId, source, game, combatDamage, preventable, null);
    }

    @Override
    public int damage(int damage, UUID attackerId, Ability source, Game game, boolean combatDamage, boolean preventable, List<UUID> appliedEffects) {
        return doDamage(damage, attackerId, source, game, combatDamage, preventable, appliedEffects);
    }

    private int doDamage(int damage, UUID attackerId, Ability source, Game game, boolean combat, boolean preventable, List<UUID> appliedEffects) {
        if (!this.isInGame()) {
            return 0;
        }

        if (damage < 1) {
            return 0;
        }
        DamageEvent event = new DamagePlayerEvent(playerId, attackerId, playerId, damage, preventable, combat);
        event.addAppliedEffects(appliedEffects);
        // Even if no damage was dealt, some watchers would need a reset next time actions are processed.
        // For instance PhantomPreventionWatcher used by the [[Phantom Wurm]] type of replacement effect.
        game.getState().addBatchDamageCouldHaveBeenFired(combat, game);
        if (game.replaceEvent(event)) {
            return 0;
        }
        int actualDamage = checkProtectionAbilities(event, attackerId, source, game);
        if (actualDamage < 1) {
            return 0;
        }
        UUID sourceControllerId = null;
        Abilities sourceAbilities = null;
        MageObject attacker = game.getPermanentOrLKIBattlefield(attackerId);
        if (attacker == null) {
            StackObject stackObject = game.getStack().getStackObject(attackerId);
            if (stackObject != null) {
                attacker = stackObject.getStackAbility().getSourceObject(game);
            } else {
                attacker = game.getObject(attackerId);
            }
            if (attacker instanceof Spell) {
                sourceAbilities = ((Spell) attacker).getAbilities(game);
                sourceControllerId = ((Spell) attacker).getControllerId();
            } else if (attacker instanceof Card) {
                sourceAbilities = ((Card) attacker).getAbilities(game);
                sourceControllerId = ((Card) attacker).getOwnerId();
            } else if (attacker instanceof CommandObject) {
                sourceControllerId = ((CommandObject) attacker).getControllerId();
                sourceAbilities = attacker.getAbilities();
            }
        } else {
            sourceAbilities = ((Permanent) attacker).getAbilities(game);
            sourceControllerId = ((Permanent) attacker).getControllerId();
        }
        if (event.isAsThoughInfect() || (sourceAbilities != null && sourceAbilities.containsKey(InfectAbility.getInstance().getId()))) {
            addCounters(CounterType.POISON.createInstance(actualDamage), sourceControllerId, source, game);
        } else {
            GameEvent damageToLifeLossEvent = new GameEvent(GameEvent.EventType.DAMAGE_CAUSES_LIFE_LOSS,
                    playerId, source, playerId, actualDamage, combat);
            if (!game.replaceEvent(damageToLifeLossEvent)) {
                this.loseLife(damageToLifeLossEvent.getAmount(), game, source, combat, attackerId);
            }
        }
        if (sourceAbilities != null && sourceAbilities.containsKey(LifelinkAbility.getInstance().getId())) {
            if (combat) {
                game.getPermanent(attackerId).markLifelink(actualDamage);
            } else {
                Player player = game.getPlayer(sourceControllerId);
                player.gainLife(actualDamage, game, source);
            }
        }
        if (combat && sourceAbilities != null && sourceAbilities.containsClass(ToxicAbility.class)) {
            int countersToAdd = CardUtil
                    .castStream(sourceAbilities.stream(), ToxicAbility.class)
                    .mapToInt(ToxicAbility::getAmount)
                    .sum();
            addCounters(CounterType.POISON.createInstance(countersToAdd), sourceControllerId, source, game);
        }
        // Unstable ability - Earl of Squirrel
        if (sourceAbilities != null && sourceAbilities.containsKey(SquirrellinkAbility.getInstance().getId())) {
            Player player = game.getPlayer(sourceControllerId);
            new SquirrelToken().putOntoBattlefield(actualDamage, game, source, player.getId());
        }
        DamagedEvent damagedEvent = new DamagedPlayerEvent(playerId, attackerId, playerId, actualDamage, combat);
        game.fireEvent(damagedEvent);
        game.getState().addSimultaneousDamage(damagedEvent, game);
        return actualDamage;
    }

    private int checkProtectionAbilities(GameEvent event, UUID attackerId, Ability source, Game game) {
        MageObject attacker = game.getObject(attackerId);
        if (attacker != null && hasProtectionFrom(attacker, game)) {
            GameEvent preventEvent = new PreventDamageEvent(playerId, attackerId, source, playerId, event.getAmount(), ((DamageEvent) event).isCombatDamage());
            if (!game.replaceEvent(preventEvent)) {
                int preventedDamage = event.getAmount();
                event.setAmount(0);
                game.fireEvent(new PreventedDamageEvent(playerId, attackerId, source, playerId, preventedDamage));
                game.informPlayers(preventedDamage + " damage from " + attacker.getLogName() + " to " + getLogName()
                        + (preventedDamage > 1 ? " were" : "was") + " prevented because of protection");
                return 0;
            }
        }
        return event.getAmount();
    }

    @Override
    public boolean addCounters(Counter counter, UUID playerAddingCounters, Ability source, Game game) {
        return addCounters(counter, playerAddingCounters, source, game, true);
    }

    @Override
    public boolean addCounters(Counter counter, UUID playerAddingCounters, Ability source, Game game, boolean isEffect) {
        if (counter == null || counter.getCount() <= 0) {
            return false;
        }
        boolean returnCode = true;
        AddCountersEvent addingAllEvent = new AddCountersEvent(playerId, playerId, null);
        addingAllEvent.addCounters(counter, playerAddingCounters, source, isEffect);
        if (!game.replaceEvent(addingAllEvent)) {
            CountersAddedEvent addedAllEvent = new CountersAddedEvent(playerId, playerId);
            for (AddCountersEvent.CounterEntry entry : addingAllEvent.getCounters()) {
                int amount = entry.getCount();
                if (amount <= 0) {
                    continue;
                }
                int startAmount = this.counters.getCount(entry.getCounterName());
                int addedAmount = amount;
                boolean isEffectFlag = entry.isEffect();
                for (int i = 0; i < amount; i++) {
                    Counter eventCounter = entry.getCounter().copy();
                    eventCounter.remove(eventCounter.getCount() - 1); // make 1 counter
                    GameEvent addingOneEvent = GameEvent.getEvent(
                            GameEvent.EventType.ADD_COUNTER, playerId, entry.getSource(),
                            entry.getPlayerId(), entry.getCounterName(), 1
                    );
                    addingOneEvent.addAppliedEffects(addingAllEvent.getAppliedEffects());
                    addingOneEvent.setFlag(isEffectFlag);
                    if (!game.replaceEvent(addingOneEvent)) {
                        this.counters.addCounter(eventCounter);
                        GameEvent addedOneEvent = GameEvent.getEvent(
                                GameEvent.EventType.COUNTER_ADDED, playerId, entry.getSource(),
                                entry.getPlayerId(), entry.getCounterName(), 1
                        );
                        addedOneEvent.setFlag(addingOneEvent.getFlag());
                        game.fireEvent(addedOneEvent);
                    } else {
                        addedAmount--;
                        returnCode = false;
                    }
                }
                if (addedAmount > 0) {
                    CardUtil.informPlayersCountersChange(entry.getPlayerId(), entry.getCounterName(), startAmount, startAmount + addedAmount, this, game, entry.getSource());
                    Counter addedCounter = entry.getCounter().copy();
                    addedCounter.remove(addedCounter.getCount() - addedAmount);
                    addedAllEvent.addCounters(addedCounter, entry.getPlayerId(), entry.getSource(), isEffectFlag);
                }
            }
            if (addedAllEvent.hasCounters()) {
                game.fireEvent(addedAllEvent);
            }
        } else {
            returnCode = false;
        }
        return returnCode;
    }

    @Override
    public void loseCounters(String counterName, int amount, Ability source, Game game) {

        GameEvent removeCountersEvent = new RemoveCountersEvent(counterName, this, source, amount, false);
        if (game.replaceEvent(removeCountersEvent)) {
            return;
        }

        int startAmount = this.counters.getCount(counterName);
        int removedAmount = 0;
        for (int i = 0; i < amount; i++) {

            GameEvent event = new RemoveCounterEvent(counterName, this, source, false);
            if (game.replaceEvent(event)) {
                continue;
            }

            if (!counters.removeCounter(counterName, 1)) {
                break;
            }
            event = new CounterRemovedEvent(counterName, this, source, false);
            game.fireEvent(event);
            removedAmount++;
        }

        CardUtil.informPlayersCountersChange(null, counterName, startAmount, startAmount - removedAmount, this, game, source);
        GameEvent event = new CountersRemovedEvent(counterName, this, source, removedAmount, false);
        game.fireEvent(event);
    }

    @Override
    public int loseAllCounters(Ability source, Game game) {
        int amountBefore = getCountersTotalCount();
        for (Counter counter : getCountersAsCopy().values()) {
            loseCounters(counter.getName(), counter.getCount(), source, game);
        }
        int amountAfter = getCountersTotalCount();
        return Math.max(0, amountBefore - amountAfter);
    }

    @Override
    public int loseAllCounters(String counterName, Ability source, Game game) {
        int amountBefore = getCountersCount(counterName);
        loseCounters(counterName, amountBefore, source, game);
        int amountAfter = getCountersCount(counterName);
        return Math.max(0, amountBefore - amountAfter);
    }

    @Override
    public int getCountersCount(CounterType counterType) {
        return counters.getCount(counterType);
    }

    @Override
    public int getCountersCount(String counterName) {
        return counters.getCount(counterName);
    }

    @Override
    public int getCountersTotalCount() {
        return counters.getTotalCount();
    }

    @Override
    public Abilities<Ability> getAbilities() {
        return this.abilities;
    }

    @Override
    public void addAbility(Ability ability) {
        ability.setSourceId(playerId);
        this.abilities.add(ability);
        this.abilities.addAll(ability.getSubAbilities());
    }

    @Override
    public int getLandsPerTurn() {
        return this.landsPerTurn;
    }

    @Override
    public void setLandsPerTurn(int landsPerTurn) {
        this.landsPerTurn = landsPerTurn;
    }

    @Override
    public int getMaxHandSize() {
        return maxHandSize;
    }

    @Override
    public void setMaxHandSize(int maxHandSize) {
        this.maxHandSize = maxHandSize;
    }

    @Override
    public void setMaxAttackedBy(int maxAttackedBy) {
        this.maxAttackedBy = maxAttackedBy;
    }

    @Override
    public int getMaxAttackedBy() {
        return maxAttackedBy;
    }

    @Override
    public void setResponseString(String responseString) {
    }

    @Override
    public void setResponseManaType(UUID manaTypePlayerId, ManaType responseManaType) {
    }

    @Override
    public void setResponseUUID(UUID responseUUID) {
    }

    @Override
    public void setResponseBoolean(Boolean responseBoolean) {
    }

    @Override
    public void setResponseInteger(Integer responseInteger) {
    }

    @Override
    public boolean isPassed() {
        return passed;
    }

    @Override
    public void pass(Game game) {
        this.passed = true;
        resetStoredBookmark(game);
    }

    @Override
    public void resetPassed() {
        this.passed = !this.isInGame();
    }

    @Override
    public void resetPlayerPassedActions() {
        this.passed = false;
        this.passedTurn = false;
        this.passedTurnSkipStack = false;
        this.passedUntilEndOfTurn = false;
        this.passedUntilNextMain = false;
        this.passedUntilStackResolved = false;
        this.dateLastAddedToStack = null;
        this.passedUntilEndStepBeforeMyTurn = false;
        this.skippedAtLeastOnce = false;
        this.passedAllTurns = false;
        this.justActivatedType = null;
    }

    @Override
    public void quit(Game game) {
        quit = true;
        this.concede(game);
        logger.debug(getName() + " quits the match.");
        game.informPlayers(getLogName() + " quits the match.");
    }

    @Override
    public void timerTimeout(Game game) {
        quit = true;
        timerTimeout = true;
        this.concede(game);
        game.informPlayers(getLogName() + " has run out of time, losing the match.");
    }

    @Override
    public void idleTimeout(Game game) {
        quit = true;
        idleTimeout = true;
        this.concede(game);
        game.informPlayers(getLogName() + " was idle for too long, losing the Match.");
    }

    @Override
    public void concede(Game game) {
        game.setConcedingPlayer(playerId);

        lost(game); // it's ok to be ignored by "can't lose abilities" here (setConcedingPlayer done all work above)
    }

    @Override
    public void setTechnicalResult(boolean won) {
        // direct result without game events to stop errored game
        this.wins = won;
        this.loses = !won;
        this.draws = false;
    }

    @Override
    public void sendPlayerAction(PlayerAction playerAction, Game game, Object data) {
        switch (playerAction) {
            case PASS_PRIORITY_UNTIL_MY_NEXT_TURN: // F9
                resetPlayerPassedActions();
                passedAllTurns = true;
                this.skip();
                break;
            case PASS_PRIORITY_UNTIL_TURN_END_STEP: // F5
                resetPlayerPassedActions();
                passedUntilEndOfTurn = true;
                skippedAtLeastOnce = PhaseStep.END_TURN != game.getTurnStepType();
                this.skip();
                break;
            case PASS_PRIORITY_UNTIL_NEXT_TURN: // F4
                resetPlayerPassedActions();
                passedTurn = true;
                this.skip();
                break;
            case PASS_PRIORITY_UNTIL_NEXT_TURN_SKIP_STACK: // F6
                resetPlayerPassedActions();
                passedTurnSkipStack = true;
                this.skip();
                break;
            case PASS_PRIORITY_UNTIL_NEXT_MAIN_PHASE: //F7
                resetPlayerPassedActions();
                passedUntilNextMain = true;
                skippedAtLeastOnce = !(game.getTurnStepType() == PhaseStep.POSTCOMBAT_MAIN
                        || game.getTurnStepType() == PhaseStep.PRECOMBAT_MAIN);
                this.skip();
                break;
            case PASS_PRIORITY_UNTIL_STACK_RESOLVED: // Default F10 - Skips until the current stack is resolved
                if (!game.getStack().isEmpty()) { // If stack is empty do nothing
                    resetPlayerPassedActions();
                    passedUntilStackResolved = true;
                    dateLastAddedToStack = game.getStack().getDateLastAdded();
                    this.skip();
                }
                break;
            case PASS_PRIORITY_UNTIL_END_STEP_BEFORE_MY_NEXT_TURN: //F11
                resetPlayerPassedActions();
                passedUntilEndStepBeforeMyTurn = true;
                this.skip();
                break;
            case PASS_PRIORITY_CANCEL_ALL_ACTIONS:
                resetPlayerPassedActions();
                break;
            case PERMISSION_REQUESTS_ALLOWED_OFF:
                userData.setAllowRequestShowHandCards(false);
                break;
            case PERMISSION_REQUESTS_ALLOWED_ON:
                userData.setAllowRequestShowHandCards(true);
                userData.resetRequestedHandPlayersList(game.getId()); // users can send request again
                break;
        }
        logger.trace("PASS Priority: " + playerAction);
    }

    @Override
    public void leave() {
        this.passed = true;
        this.loses = true;
        this.left = true;
        this.abort();
        //20100423 - 800.4a
        this.hand.clear();
        this.graveyard.clear();
        this.library.clear();
    }

    @Override
    public boolean hasLeft() {
        return this.left;
    }

    @Override
    public boolean lost(Game game) {
        if (canLose(game)) {
            lostForced(game);
            return true;
        }
        return false;
    }

    @Override
    public void lostForced(Game game) {
        logger.debug(this.getName() + " has lost gameId: " + game.getId());
        //20100423 - 603.9
        if (!this.wins) {
            this.loses = true;
            game.fireEvent(GameEvent.getEvent(GameEvent.EventType.LOST, null, null, playerId));
            game.informPlayers(this.getLogName() + " has lost the game");
        } else {
            logger.debug(this.getName() + " has already won - stop lost");
        }
        // for draw - first all players that have lost have to be set to lost
        if (!hasLeft()) {
            logger.debug("Game over playerId: " + playerId);
            game.setConcedingPlayer(playerId);
        }
    }

    @Override
    public boolean canLose(Game game) {
        return hasLeft() // If a player concedes or has left the match they lose also if effect would say otherwise
                || !game.replaceEvent(new GameEvent(GameEvent.EventType.LOSES, null, null, playerId));
    }

    @Override
    public void won(Game game) {
        boolean opponentInGame = false;
        for (UUID opponentId : game.getOpponents(playerId)) {
            Player opponent = game.getPlayer(opponentId);

            if (opponent != null && opponent.isInGame()) {
                opponentInGame = true;
                break;
            }
        }
        if (!opponentInGame
                || // if no more opponent is in game the wins event may no longer be replaced
                !game.replaceEvent(new GameEvent(GameEvent.EventType.WINS, null, null, playerId))) {
            logger.debug("player won -> start: " + this.getName());
            if (!this.loses) {
                //20130501 - 800.7, 801.16
                // all opponents in range loose the game
                for (UUID opponentId : game.getOpponents(playerId)) {
                    Player opponent = game.getPlayer(opponentId);
                    if (opponent != null && !opponent.hasLost()) {
                        logger.debug("player won -> calling opponent lost: "
                                + this.getName() + "  opponent: " + opponent.getName());
                        opponent.lostForced(game);
                    }
                }
                // if no more opponents alive (independent from range), you win and the game ends
                int opponentsAlive = 0;
                for (UUID playerIdToCheck : game.getPlayerList()) {
                    if (game.isOpponent(this, playerIdToCheck)) { // Check without range
                        Player opponent = game.getPlayer(playerIdToCheck);
                        if (opponent != null && !opponent.hasLost()) {
                            opponentsAlive++;
                        }
                    }
                }
                if (opponentsAlive == 0 && !hasWon()) {
                    logger.debug("player won -> No more opponents alive game won: " + this.getName());
                    game.informPlayers(this.getLogName() + " has won the game");
                    this.wins = true;
                    game.end();
                }
            } else {
                logger.debug("player won -> but already lost before or other players still alive: " + this.getName());
            }
        }
    }

    @Override
    public void drew(Game game) {
        if (!hasLost()) {
            this.draws = true;
            game.fireEvent(GameEvent.getEvent(GameEvent.EventType.DRAW_PLAYER, null, null, playerId));
            game.informPlayers("For " + this.getLogName() + " the game is a draw.");
            game.setConcedingPlayer(playerId);
        }
    }

    @Override
    public boolean hasLost() {
        return this.loses;
    }

    @Override
    public boolean isInGame() {
        return !hasQuit() && !hasLost() && !hasWon() && !hasDrew() && !hasLeft();
    }

    @Override
    public boolean canRespond() {
        // abort is checked here to get out of player requests (as example: after disconnect)
        // thread is checked here to get out of AI game simulations or close by third party tools
        return isInGame() && !abort && !Thread.currentThread().isInterrupted();
    }

    @Override
    public boolean hasWon() {
        return !this.loses && this.wins;
    }

    @Override
    public boolean hasDrew() {
        return this.draws;
    }

    @Override
    public void declareAttacker(UUID attackerId, UUID defenderId, Game game, boolean allowUndo) {
        if (allowUndo) {
            // TODO: allowUndo is smells bad, must be researched (what will be restored on allowUndo = false and why there are so diff usage), 2024-01-16
            setStoredBookmark(game.bookmarkState()); // makes it possible to UNDO a declared attacker with costs from e.g. Propaganda
        }
        Permanent attacker = game.getPermanent(attackerId);
        if (attacker != null
                && attacker.canAttack(defenderId, game)
                && attacker.isControlledBy(playerId)
                && !game.getCombat().declareAttacker(attackerId, defenderId, playerId, game)) {
            game.undo(playerId);
        }
    }

    @Override
    public void declareBlocker(UUID defenderId, UUID blockerId, UUID attackerId, Game game) {
        declareBlocker(defenderId, blockerId, attackerId, game, true);
    }

    @Override
    public void declareBlocker(UUID defenderId, UUID blockerId, UUID attackerId, Game game, boolean allowUndo) {
        if (isHuman() && allowUndo) {
            setStoredBookmark(game.bookmarkState());
        }
        Permanent blocker = game.getPermanent(blockerId);
        CombatGroup group = game.getCombat().findGroup(attackerId);
        if (blocker != null && group != null && group.canBlock(blocker, game)) {
            group.addBlocker(blockerId, playerId, game);
            game.getCombat().addBlockingGroup(blockerId, attackerId, playerId, game);
        } else if (this.isHuman() && !game.isSimulation()) {
            game.informPlayer(this, "You can't block this creature.");
        }
    }

    @Override
    public boolean searchLibrary(TargetCardInLibrary target, Ability source, Game game) {
        return searchLibrary(target, source, game, playerId);
    }

    @Override
    public boolean searchLibrary(TargetCardInLibrary target, Ability source, Game game, UUID targetPlayerId) {
        //20091005 - 701.14c

        // searching control can be intercepted by another player, see Opposition Agent
        SearchLibraryEvent searchEvent = new SearchLibraryEvent(targetPlayerId, source, playerId, Integer.MAX_VALUE);
        if (game.replaceEvent(searchEvent)) {
            return false;
        }

        Player targetPlayer = game.getPlayer(targetPlayerId);
        Player searchingPlayer = this;
        Player searchingController = game.getPlayer(searchEvent.getSearchingControllerId());
        if (targetPlayer == null || searchingController == null) {
            return false;
        }

        String searchInfo = searchingPlayer.getLogName();
        if (!searchingPlayer.getId().equals(searchingController.getId())) {
            searchInfo = searchInfo + " under control of " + searchingPlayer.getLogName();
        }
        if (targetPlayer.getId().equals(searchingPlayer.getId())) {
            searchInfo = searchInfo + " searches their library";
        } else {
            searchInfo = searchInfo + " searches the library of " + targetPlayer.getLogName();
        }

        if (!game.isSimulation()) {
            game.informPlayers(searchInfo + CardUtil.getSourceLogName(game, source));
        }

        // https://www.reddit.com/r/magicTCG/comments/jj8gh9/opposition_agent_and_panglacial_wurm_interaction/
        // You must take full player control while searching, e.g. you can cast opponent's cards by Panglacial Wurm effect:
        // * While you’re searching your library, you may cast Panglacial Wurm from your library.
        // So use here same code as Word of Command
        // P.S. no needs in searchingController, but it helps with unit tests, see TakeControlWhileSearchingLibraryTest
        boolean takeControl = false;
        if (!searchingPlayer.getId().equals(searchingController.getId())) {
            // game logs added in child's call
            CardUtil.takeControlUnderPlayerStart(game, source, searchingController, searchingPlayer, true);
            takeControl = true;
        }

        Library searchingLibrary = targetPlayer.getLibrary();
        TargetCardInLibrary newTarget = target.copy();
        int count;
        int librarySearchLimit = searchEvent.getAmount();
        List<Card> cardsFromTop = null;
        do {
            // TODO: prevent shuffling from moving the visualized cards
            if (librarySearchLimit == Integer.MAX_VALUE) {
                count = searchingLibrary.count(target.getFilter(), game);
            } else {
                if (cardsFromTop == null) {
                    cardsFromTop = new ArrayList<>(searchingLibrary.getTopCards(game, librarySearchLimit));
                } else {
                    cardsFromTop.retainAll(searchingLibrary.getCards(game));
                }
                newTarget.setCardLimit(Math.min(librarySearchLimit, cardsFromTop.size()));
                count = Math.min(searchingLibrary.count(target.getFilter(), game), librarySearchLimit);
            }

            if (count < target.getMinNumberOfTargets()) {
                newTarget.setMinNumberOfTargets(count);
            }

            // handling Panglacial Wurm - cast cards while searching from own library
            if (targetPlayer.getId().equals(searchingPlayer.getId())) {
                if (handleCastableCardsWhileLibrarySearching(library, targetPlayer, source, game)) {
                    // clear all choices to start from scratch (casted cards must be removed from library)
                    newTarget.clearChosen();
                    continue;
                }
            }

            if (newTarget.choose(Outcome.Neutral, searchingController.getId(), targetPlayer.getId(), source, game)) {
                target.getTargets().clear();
                for (UUID targetId : newTarget.getTargets()) {
                    target.add(targetId, game);
                }
            }

            // END SEARCH
            if (takeControl) {
                // game logs added in child's call
                CardUtil.takeControlUnderPlayerEnd(game, source, searchingController, searchingPlayer);
            }

            LibrarySearchedEvent searchedEvent = new LibrarySearchedEvent(targetPlayer.getId(), source, searchingPlayer.getId(), target);
            if (!game.replaceEvent(searchedEvent)) {
                game.fireEvent(searchedEvent);
            }
            break;
        } while (true);

        return true;
    }

    @Override
    public boolean seekCard(FilterCard filter, Ability source, Game game) {
        return seekCards(Collections.singletonList(filter), source, game) > 0;
    }

    @Override
    public int seekCards(List<FilterCard> filters, Ability source, Game game) {
        Cards soughtCards = new CardsImpl();
        for (FilterCard filter : filters) {
            Set<Card> cards = this.getLibrary()
                    .getCards(game)
                    .stream()
                    .filter(card -> !soughtCards.contains(card.getId()))
                    .filter(card -> filter.match(card, getId(), source, game))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            Card card = RandomUtil.randomFromCollection(cards);
            if (card != null) {
                soughtCards.add(card);
            }
        }
        if (soughtCards.isEmpty()) {
            return 0;
        }
        game.informPlayers(this.getLogName() + " seeks " + CardUtil.numberToText(soughtCards.size(), "a")
                + (soughtCards.size() > 1 ? " cards" : " card") + " from their library");
        this.moveCards(soughtCards, Zone.HAND, source, game);
        // one seek action is one event, whatever the number of sought cards
        game.fireEvent(GameEvent.getEvent(GameEvent.EventType.SOUGHT, getId(), source, getId(), soughtCards.size()));
        return soughtCards.size();
    }

    @Override
    public void lookAtAllLibraries(Ability source, Game game) {
        for (UUID playerId : game.getState().getPlayersInRange(this.getId(), game)) {
            Player player = game.getPlayer(playerId);
            String playerName = this.getName().equals(player.getName()) ? "Your " : player.getName() + "'s ";
            playerName += "library";
            Cards cardsInLibrary = new CardsImpl(player.getLibrary().getTopCards(game, player.getLibrary().size()));
            lookAtCards(playerName, cardsInLibrary, game);
        }
    }

    private boolean handleCastableCardsWhileLibrarySearching(Library library, Player targetPlayer, Ability source, Game game) {
        // must return true after cast try (to restart searching process without casted cards)
        // uses for handling Panglacial Wurm:
        // * While you're searching your library, you may cast Panglacial Wurm from your library.

        List<UUID> castableCards = library.getCards(game).stream()
                .filter(card -> card.getAbilities(game).containsClass(WhileSearchingPlayFromLibraryAbility.class))
                .map(MageItem::getId)
                .collect(Collectors.toList());
        if (castableCards.isEmpty()) {
            return false;
        }

        // only humans can use it
        if (targetPlayer.isComputer()) {
            return false;
        }

        if (!targetPlayer.chooseUse(Outcome.AIDontUseIt, "There are " + castableCards.size() + " cards you can cast while searching your library. Cast any of them?", null, game)) {
            return false;
        }

        boolean casted = false;
        TargetCard targetCard = new TargetCard(0, 1, Zone.LIBRARY, StaticFilters.FILTER_CARD);
        targetCard.withTargetName("card to cast from library");
        targetCard.withNotTarget(true);
        while (!castableCards.isEmpty()) {
            targetCard.clearChosen();
            if (!targetPlayer.choose(Outcome.AIDontUseIt, new CardsImpl(castableCards), targetCard, source, game)) {
                break;
            }

            Card card = game.getCard(targetCard.getFirstTarget());
            if (card == null) {
                break;
            }

            // AI NOTICE: if you want AI implement here then remove selected card from castable after each
            // choice (otherwise you catch infinite freeze on uncastable use case)
            // casting selected card
            // TODO: fix costs (why is Panglacial Wurm automatically accepting payment?)
            CardUtil.castSingle(targetPlayer, null, game, card, false, null, null);
            castableCards.remove(card.getId());
            casted = true;
        }
        return casted;
    }

    /**
     * @param source
     * @param game
     * @param winnable
     * @return if winnable, true if player won the toss, if not winnable, true
     * for heads and false for tails
     */
    @Override
    public boolean flipCoin(Ability source, Game game, boolean winnable) {
        return flipCoins(source, game, 1, winnable).get(0);
    }

    @Override
    public List<Boolean> flipCoins(Ability source, Game game, int amount, boolean winnable) {
        List<Boolean> results = new ArrayList<>();
        FlipCoinsEvent flipsEvent = new FlipCoinsEvent(this.getId(), amount, source);
        game.replaceEvent(flipsEvent);
        for (int i = 0; i < flipsEvent.getAmount(); i++) {
            if (flipsEvent.isHeadsAndWon()) {
                if (winnable) {
                    game.informPlayers(getLogName() + " chose " + CardUtil.booleanToFlipName(true));
                }
                game.informPlayers(getLogName() + " flipped " + CardUtil.booleanToFlipName(true) + CardUtil.getSourceLogName(game, source));
                if (winnable) {
                    game.informPlayers(getLogName() + " won the flip" + CardUtil.getSourceLogName(game, source));
                }
                game.fireEvent(new FlipCoinEvent(playerId, source, true, true, true).createFlippedEvent());
                results.add(true);
                continue;
            }
            boolean chosen;
            if (winnable) {
                chosen = this.chooseUse(Outcome.Benefit, "Heads or tails?", "", "Heads", "Tails", source, game);
                game.informPlayers(getLogName() + " chose " + CardUtil.booleanToFlipName(chosen));
            } else {
                chosen = false;
            }
            boolean result = this.flipCoinResult(game);
            FlipCoinEvent event = new FlipCoinEvent(playerId, source, result, chosen, winnable);
            game.replaceEvent(event);
            game.informPlayers(getLogName() + " flipped " + CardUtil.booleanToFlipName(event.getResult())
                    + CardUtil.getSourceLogName(game, source));
            if (event.getFlipCount() > 1) {
                boolean canChooseHeads = event.getResult();
                boolean canChooseTails = !event.getResult();
                for (int j = 1; j < event.getFlipCount(); j++) {
                    boolean tempFlip = this.flipCoinResult(game);
                    canChooseHeads = canChooseHeads || tempFlip;
                    canChooseTails = canChooseTails || !tempFlip;
                    game.informPlayers(getLogName() + " flipped " + CardUtil.booleanToFlipName(tempFlip));
                }
                if (canChooseHeads && canChooseTails) {
                    event.setResult(chooseUse(Outcome.Benefit, "Choose which flip to keep",
                            (event.isWinnable() ? "(You called " + event.getChosenName() + ")" : null),
                            "Heads", "Tails", source, game
                    ));
                } else {
                    event.setResult(canChooseHeads);
                }
                game.informPlayers(getLogName() + " chose to keep " + CardUtil.booleanToFlipName(event.getResult()));
            }
            if (event.isWinnable()) {
                game.informPlayers(getLogName() + " " + (event.getResult() == event.getChosen() ? "won" : "lost") + " the flip"
                        + CardUtil.getSourceLogName(game, source));
            }
            game.fireEvent(event.createFlippedEvent());
            results.add(event.isWinnable() ? event.getResult() == event.getChosen() : event.getResult());
        }
        return results;
    }

    /**
     * Return result for next flip coint try (can be contolled in tests)
     *
     * @return
     */
    @Override
    public boolean flipCoinResult(Game game) {
        return RandomUtil.nextBoolean();
    }

    private static final class RollDieResult {

        // 706.2.
        // After the roll, the number indicated on the top face of the die before any modifiers is
        // the natural result. The instruction may include modifiers to the roll which add to or
        // subtract from the natural result. Modifiers may also come from other sources. After
        // considering all applicable modifiers, the final number is the result of the die roll.
        private final int naturalResult;
        private final int modifier;
        private final PlanarDieRollResult planarResult;

        RollDieResult(int naturalResult, int modifier, PlanarDieRollResult planarResult) {
            this.naturalResult = naturalResult;
            this.modifier = modifier;
            this.planarResult = planarResult;
        }

        public int getResult() {
            return this.naturalResult + this.modifier;
        }

        public PlanarDieRollResult getPlanarResult() {
            return this.planarResult;
        }
    }

    @Override
    public int rollDieResult(int sides, Game game) {
        return RandomUtil.nextInt(sides) + 1;
    }

    /**
     * Roll single die. Support both die types: planar and numerical.
     *
     * @param outcome
     * @param game
     * @param source
     * @param rollDieType
     * @param sidesAmount
     * @param chaosSidesAmount
     * @param planarSidesAmount
     * @param rollsAmount
     * @return
     */
    private Object rollDieInner(Outcome outcome, Game game, Ability source, RollDieType rollDieType,
                                int sidesAmount, int chaosSidesAmount, int planarSidesAmount, int rollsAmount) {
        if (rollsAmount == 1) {
            return rollDieInnerWithReplacement(game, source, rollDieType, sidesAmount, chaosSidesAmount, planarSidesAmount);
        }
        Set<Object> choices = new LinkedHashSet<>();
        for (int j = 0; j < rollsAmount; j++) {
            choices.add(rollDieInnerWithReplacement(game, source, rollDieType, sidesAmount, chaosSidesAmount, planarSidesAmount));
        }
        if (choices.size() == 1) {
            return choices.stream().findFirst().orElse(0);
        }

        // AI hint - use max/min values
        if (this.isComputer()) {
            if (rollDieType == RollDieType.NUMERICAL) {
                // numerical
                if (outcome.isGood()) {
                    return choices.stream()
                            .map(Integer.class::cast)
                            .max(Comparator.naturalOrder())
                            .orElse(null);
                } else {
                    return choices.stream()
                            .map(Integer.class::cast)
                            .min(Comparator.naturalOrder())
                            .orElse(null);
                }
            } else {
                // planar
                // priority: chaos -> planar -> blank
                return choices.stream()
                        .map(PlanarDieRollResult.class::cast)
                        .max(Comparator.comparingInt(PlanarDieRollResult::getAIPriority))
                        .orElse(null);
            }
        }

        Choice choice = new ChoiceImpl(true);
        choice.setMessage("Choose which die roll result to keep (the rest will be ignored)");
        choice.setChoices(choices.stream().sorted().map(Object::toString).collect(Collectors.toSet()));

        this.choose(Outcome.Neutral, choice, game);
        Object defaultChoice = choices.iterator().next();
        return choices.stream()
                .filter(o -> o.toString().equals(choice.getChoice()))
                .findFirst()
                .orElse(defaultChoice);
    }

    private Object rollDieInnerWithReplacement(Game game, Ability source, RollDieType rollDieType, int numSides, int numChaosSides, int numPlanarSides) {
        switch (rollDieType) {

            case NUMERICAL: {
                int result = rollDieResult(numSides, game);
                // Clam-I-Am workaround:
                // If you roll a 3 on a six-sided die, you may reroll that die.
                if (numSides == 6
                        && result == 3
                        && game.replaceEvent(GameEvent.getEvent(GameEvent.EventType.REPLACE_ROLLED_DIE, source.getControllerId(), source, source.getControllerId()))
                        && chooseUse(Outcome.Neutral, "Re-roll the 3?", source, game)) {
                    result = rollDieResult(numSides, game);
                }
                return result;
            }

            case PLANAR: {
                if (numChaosSides + numPlanarSides > numSides) {
                    numChaosSides = GameOptions.PLANECHASE_PLANAR_DIE_CHAOS_SIDES;
                    numPlanarSides = GameOptions.PLANECHASE_PLANAR_DIE_PLANAR_SIDES;
                }
                // for 9 sides:
                // 1..2 - chaos
                // 3..7 - blank
                // 8..9 - planar
                int result = this.rollDieResult(numSides, game);
                PlanarDieRollResult roll;
                if (result <= numChaosSides) {
                    roll = PlanarDieRollResult.CHAOS_ROLL;
                } else if (result > numSides - numPlanarSides) {
                    roll = PlanarDieRollResult.PLANAR_ROLL;
                } else {
                    roll = PlanarDieRollResult.BLANK_ROLL;
                }
                return roll;
            }

            default: {
                throw new IllegalArgumentException("Unknown roll die type " + rollDieType);
            }
        }
    }

    /**
     * @param outcome
     * @param source
     * @param game
     * @param sidesAmount        number of sides the dice has
     * @param rollsAmount        number of tries to roll the dice
     * @param ignoreLowestAmount remove the lowest rolls from the results
     * @return the number that the player rolled
     */
    @Override
    public List<Integer> rollDice(Outcome outcome, Ability source, Game game, int sidesAmount, int rollsAmount, int ignoreLowestAmount) {
        return rollDiceInner(outcome, source, game, RollDieType.NUMERICAL, sidesAmount, 0, 0, rollsAmount, ignoreLowestAmount)
                .stream()
                .map(Integer.class::cast)
                .collect(Collectors.toList());
    }

    /**
     * Inner code to roll a dice. Support normal and planar types.
     *
     * @param outcome
     * @param source
     * @param game
     * @param rollDieType        die type to roll, e.g. planar or numerical
     * @param sidesAmount        sides per die
     * @param chaosSidesAmount   for planar die: chaos sides
     * @param planarSidesAmount  for planar die: planar sides
     * @param rollsAmount        rolls
     * @param ignoreLowestAmount for numerical die: ignore multiple rolls with
     *                           the lowest values
     * @return
     */
    private List<Object> rollDiceInner(Outcome outcome, Ability source, Game game, RollDieType rollDieType,
                                       int sidesAmount, int chaosSidesAmount, int planarSidesAmount,
                                       int rollsAmount, int ignoreLowestAmount) {
        RollDiceEvent rollDiceEvent = new RollDiceEvent(source, this.getId(), rollDieType, sidesAmount, rollsAmount);
        if (ignoreLowestAmount > 0) {
            rollDiceEvent.incIgnoreLowestAmount(ignoreLowestAmount);
        }
        game.replaceEvent(rollDiceEvent);

        // 706.6.
        // In a Planechase game, rolling the planar die will cause any ability that triggers whenever a
        // player rolls one or more dice to trigger. However, any effect that refers to a numerical
        // result of a die roll, including ones that compare the results of that roll to other rolls
        // or to a given number, ignores the rolling of the planar die. See rule 901, “Planechase.”
        // ROLL MULTIPLE dies
        // results amount can be less than a rolls amount (example: The Big Idea allows rolling 2x instead 1x)
        List<Object> dieResults = new ArrayList<>();
        List<RollDieResult> dieRolls = new ArrayList<>();
        for (int i = 0; i < rollDiceEvent.getAmount(); i++) {
            // ROLL SINGLE die
            RollDieEvent rollDieEvent = new RollDieEvent(source, this.getId(), rollDiceEvent.getRollDieType(), rollDiceEvent.getSides());
            game.replaceEvent(rollDieEvent);

            Object rollResult;
            // big idea logic for numerical rolls only
            if (rollDieEvent.getRollDieType() == RollDieType.NUMERICAL && rollDieEvent.getBigIdeaRollsAmount() > 0) {
                // rolls 2x + sum results
                // The Big Idea: roll two six-sided dice and use the total of those results
                int totalSum = 0;
                for (int j = 0; j < rollDieEvent.getBigIdeaRollsAmount() + 1; j++) {
                    int singleResult = (Integer) rollDieInner(
                            outcome,
                            game,
                            source,
                            rollDieEvent.getRollDieType(),
                            rollDieEvent.getSides(),
                            chaosSidesAmount,
                            planarSidesAmount,
                            rollDieEvent.getRollsAmount());
                    totalSum += singleResult;
                    dieRolls.add(new RollDieResult(singleResult, rollDieEvent.getResultModifier(), null));
                }
                rollResult = totalSum;
            } else {
                // rolls 1x
                switch (rollDieEvent.getRollDieType()) {
                    default:
                    case NUMERICAL: {
                        int naturalResult = (Integer) rollDieInner(
                                outcome,
                                game,
                                source,
                                rollDieEvent.getRollDieType(),
                                rollDieEvent.getSides(),
                                chaosSidesAmount,
                                planarSidesAmount,
                                rollDieEvent.getRollsAmount()
                        );
                        dieRolls.add(new RollDieResult(naturalResult, rollDieEvent.getResultModifier(), null));
                        rollResult = naturalResult;
                        break;
                    }

                    case PLANAR: {
                        PlanarDieRollResult planarResult = (PlanarDieRollResult) rollDieInner(
                                outcome,
                                game,
                                source,
                                rollDieEvent.getRollDieType(),
                                rollDieEvent.getSides(),
                                chaosSidesAmount,
                                planarSidesAmount,
                                rollDieEvent.getRollsAmount()
                        );
                        dieRolls.add(new RollDieResult(0, 0, planarResult));
                        rollResult = planarResult;
                        break;
                    }
                }
            }
            dieResults.add(rollResult);
        }

        // ignore the lowest results
        // planar dies: due to 706.6. planar die results must be fully ignored
        //
        // 706.5.
        // If a player is instructed to roll two or more dice and ignore the lowest roll, the roll
        // that yielded the lowest result is considered to have never happened. No abilities trigger
        // because of the ignored roll, and no effects apply to that roll. If multiple results are tied
        // for the lowest, the player chooses one of those rolls to be ignored.
        int diceRolledTotal = dieRolls.size();
        String ignoreMessage;
        if (rollDiceEvent.getRollDieType() == RollDieType.NUMERICAL && rollDiceEvent.getIgnoreLowestAmount() > 0) {
            // find ignored values
            List<Integer> ignoredResults = new ArrayList<>();
            for (int i = 0; i < rollDiceEvent.getIgnoreLowestAmount(); i++) {
                int min = dieResults.stream().map(Integer.class::cast).mapToInt(Integer::intValue).min().orElse(0);
                dieResults.remove(Integer.valueOf(min));
                ignoredResults.add(min);
            }
            ignoreMessage = String.format(
                    ignoredResults.size() > 1 ? ", ignoring [%s]" : ", ignoring %s",
                    ignoredResults
                            .stream()
                            .map(x -> "" + x)
                            .collect(Collectors.joining(", "))
            );
            // remove ignored rolls (they not exist anymore)
            List<RollDieResult> newRolls = new ArrayList<>();
            for (RollDieResult rollDieResult : dieRolls) {
                if (ignoredResults.contains(rollDieResult.getResult())) {
                    ignoredResults.remove((Integer) rollDieResult.getResult());
                } else {
                    newRolls.add(rollDieResult);
                }
            }
            dieRolls.clear();
            dieRolls.addAll(newRolls);
        } else if (rollDiceEvent.getRollDieType() == RollDieType.PLANAR && rollDiceEvent.getAmount() > 1) {
            final Choice choice = new ChoiceImpl(true);
            choice.setMessage("Choose which die roll result to keep (the rest will be ignored)");
            choice.setChoices(dieRolls.stream().map(RollDieResult::getPlanarResult).map(PlanarDieRollResult::toString).collect(Collectors.toSet()));
            this.choose(Outcome.Neutral, choice, game);
            final RollDieResult chosen = dieRolls.stream()
                    .filter(o -> o.getPlanarResult().toString().equals(choice.getChoice()))
                    .findFirst()
                    .orElse(dieRolls.get(0));
            dieRolls.remove(chosen);
            ignoreMessage = String.format(
                dieRolls.size() > 1 ? ", ignoring [%s]" : ", ignoring %s",
                dieRolls.stream().map(RollDieResult::getPlanarResult).map(PlanarDieRollResult::toString).collect(Collectors.joining(", "))
            );
            dieRolls.clear();
            dieRolls.add(chosen);
            dieResults.clear();
            dieResults.add(chosen.getPlanarResult());
        } else {
            ignoreMessage = "";
        }

        // raise affected roll events
        for (RollDieResult result : dieRolls) {
            game.fireEvent(new DieRolledEvent(source, this.getId(), rollDiceEvent.getRollDieType(), rollDiceEvent.getSides(), result.naturalResult, result.modifier, result.planarResult));
        }
        game.fireEvent(new DiceRolledEvent(rollDiceEvent.getSides(), dieResults, source, this.getId()));

        String resultString = dieResults
                .stream()
                .map(Object::toString)
                .collect(Collectors.joining(", "));
        String message;
        switch (rollDiceEvent.getRollDieType()) {
            default:
            case NUMERICAL:
                // [Roll a die] user rolled 4d6, results: [4, 6], ignoring [1, 3] (source: xxx)
                message = String.format("[Roll a die] %s rolled %sd%s, result%s: %s%s%s",
                        getLogName(),
                        diceRolledTotal > 1 ? diceRolledTotal : "a ",
                        rollDiceEvent.getSides(),
                        dieResults.size() > 1 ? 's' : "",
                        dieResults.size() > 1 ? '[' + resultString + ']' : resultString,
                        ignoreMessage,
                        CardUtil.getSourceLogName(game, source));
                break;
            case PLANAR:
                // [Roll a planar die] user rolled CHAOS (source: xxx)
                message = String.format("[Roll a planar die] %s rolled %s%s",
                        getLogName(),
                        dieResults.size() > 1 ? '[' + resultString + ']' : resultString,
                        CardUtil.getSourceLogName(game, source));
                break;
        }
        game.informPlayers(message);
        return dieResults;
    }

    /**
     * @param source
     * @param game
     * @param chaosSidesAmount  The number of chaos sides the planar die
     *                          currently has (normally 1 but can be 5)
     * @param planarSidesAmount The number of chaos sides the planar die
     *                          currently has (normally 1)
     * @return the outcome that the player rolled. Either ChaosRoll, PlanarRoll
     * or BlankRoll
     */
    @Override
    public PlanarDieRollResult rollPlanarDie(Outcome outcome, Ability source, Game game, int chaosSidesAmount, int planarSidesAmount) {
        return rollDiceInner(outcome, source, game, RollDieType.PLANAR, GameOptions.PLANECHASE_PLANAR_DIE_TOTAL_SIDES, chaosSidesAmount, planarSidesAmount, 1, 0)
                .stream()
                .map(o -> (PlanarDieRollResult) o)
                .findFirst()
                .orElse(PlanarDieRollResult.BLANK_ROLL);
    }

    @Override
    public List<Permanent> getAvailableAttackers(Game game) {
        // TODO: get available opponents and their planeswalkers, check for each if permanent can attack one
        return getAvailableAttackers(null, game);
    }

    @Override
    public List<Permanent> getAvailableAttackers(UUID defenderId, Game game) {
        FilterCreatureForCombat filter = new FilterCreatureForCombat();
        List<Permanent> attackers = game.getBattlefield().getAllActivePermanents(filter, playerId, game);
        attackers.removeIf(entry -> !entry.canAttack(defenderId, game));
        return attackers;
    }

    @Override
    public List<Permanent> getAvailableBlockers(Game game) {
        FilterCreatureForCombatBlock blockFilter = new FilterCreatureForCombatBlock();
        return game.getBattlefield().getAllActivePermanents(blockFilter, playerId, game);
    }

    /**
     * Returns the mana options the player currently has. That means which
     * combinations of mana are available to cast spells or activate abilities
     * etc.
     *
     * @param originalGame
     * @return
     */
    @Override
    public ManaOptions getManaAvailable(Game originalGame) {
        // workaround to fix a triggers list modification bug (game must be immutable on playable calculations)
        Game game = originalGame.createSimulationForPlayableCalc();

        ManaOptions availableMana = new ManaOptions();
        availableMana.addMana(manaPool.getMana());
        // conditional mana
        for (ConditionalMana conditionalMana : manaPool.getConditionalMana()) {
            availableMana.addMana(conditionalMana);
        }

        List<Abilities<ActivatedManaAbilityImpl>> sourceWithoutManaCosts = new ArrayList<>();
        List<Abilities<ActivatedManaAbilityImpl>> sourceWithCosts = new ArrayList<>();
        for (Card card : getHand().getCards(game)) {
            Abilities<ActivatedManaAbilityImpl> manaAbilities
                    = card.getAbilities(game).getAvailableActivatedManaAbilities(Zone.HAND, playerId, game);
            for (ActivatedManaAbilityImpl ability : manaAbilities) {
                Abilities<ActivatedManaAbilityImpl> noTapAbilities = new AbilitiesImpl<>(ability);
                if (ability.getManaCosts().isEmpty() && !ability.isPoolDependant()) {
                    sourceWithoutManaCosts.add(noTapAbilities);
                } else {
                    sourceWithCosts.add(noTapAbilities);
                }
            }
        }

        for (Permanent permanent : game.getBattlefield().getActivePermanents(playerId, game)) { // Some permanents allow use of abilities from non controlling players. so check all permanents in range
            Boolean canUse = null;
            boolean canAdd = false;
            boolean useLater = false; // sources with mana costs or mana pool dependency
            Abilities<ActivatedManaAbilityImpl> manaAbilities
                    = permanent.getAbilities(game).getAvailableActivatedManaAbilities(Zone.BATTLEFIELD, playerId, game); // returns ability only if canActivate is true
            for (Iterator<ActivatedManaAbilityImpl> it = manaAbilities.iterator(); it.hasNext(); ) {
                ActivatedManaAbilityImpl ability = it.next();
                if (canUse == null) {
                    canUse = permanent.canUseActivatedAbilities(game);
                }
                if (canUse) {
                    // abilities without Tap costs have to be handled as separate sources, because they can be used also
                    if (!ability.hasTapCost()) {
                        it.remove();
                        Abilities<ActivatedManaAbilityImpl> noTapAbilities = new AbilitiesImpl<>(ability);
                        if (ability.getManaCosts().isEmpty() && !ability.isPoolDependant()) {
                            sourceWithoutManaCosts.add(noTapAbilities);
                        } else {
                            sourceWithCosts.add(noTapAbilities);
                        }
                        continue;
                    }

                    canAdd = true;
                    if (!ability.getManaCosts().isEmpty() || ability.isPoolDependant()) {
                        useLater = true;
                        break;
                    }
                }
            }
            if (canAdd) {
                if (useLater) {
                    sourceWithCosts.add(manaAbilities);
                } else {
                    sourceWithoutManaCosts.add(manaAbilities);
                }
            }
        }

        for (Abilities<ActivatedManaAbilityImpl> manaAbilities : sourceWithoutManaCosts) {
            availableMana.addMana(manaAbilities, game);
        }

        boolean anAbilityWasUsed = true;
        boolean usePoolDependantAbilities = false; // use such abilities later than other if possible because it can maximize mana production
        while (anAbilityWasUsed && !sourceWithCosts.isEmpty()) {
            anAbilityWasUsed = false;
            for (Iterator<Abilities<ActivatedManaAbilityImpl>> iterator = sourceWithCosts.iterator(); iterator.hasNext(); ) {
                Abilities<ActivatedManaAbilityImpl> manaAbilities = iterator.next();
                if (usePoolDependantAbilities || !manaAbilities.hasPoolDependantAbilities()) {
                    boolean used;
                    if (manaAbilities.hasPoolDependantAbilities()) {
                        used = availableMana.addManaPoolDependant(manaAbilities, game);
                    } else {
                        used = availableMana.addManaWithCost(manaAbilities, game);
                    }
                    if (used) {
                        iterator.remove();
                        anAbilityWasUsed = true;
                    }
                }
            }
            if (!anAbilityWasUsed && !usePoolDependantAbilities) {
                usePoolDependantAbilities = true;
                anAbilityWasUsed = true;
            }
        }

        availableMana.removeFullyIncludedVariations();
        availableMana.remove(new Mana()); // Remove any empty mana that was left over from the way the code is written

        // make sure it independent of sim game
        return availableMana.copy();
    }

    /**
     * Used during calculation of available mana to gather the amount of
     * producable triggered mana caused by using mana sources. So the set value
     * is only used during the calculation of the mana produced by one source
     * and cleared thereafter
     *
     * @param netManaAvailable the net mana produced by the triggered mana
     *                         ability
     */
    @Override
    public void addAvailableTriggeredMana(List<Mana> netManaAvailable
    ) {
        this.availableTriggeredManaList.add(netManaAvailable);
    }

    /**
     * Used during calculation of available mana to get the amount of producable
     * triggered mana caused by using mana sources. The list is cleared as soon
     * the value is retrieved during available mana calculation.
     *
     * @return
     */
    @Override
    public List<List<Mana>> getAvailableTriggeredMana() {
        return availableTriggeredManaList;
    }
    // returns only mana producers that don't require mana payment

    protected List<MageObject> getAvailableManaProducers(Game game) {
        List<MageObject> result = new ArrayList<>();
        for (Permanent permanent : game.getBattlefield().getActivePermanents(playerId, game)) { // Some permanents allow use of abilities from non controlling players. so check all permanents in range
            Boolean canUse = null;
            boolean canAdd = false;
            for (ActivatedManaAbilityImpl ability : permanent.getAbilities().getActivatedManaAbilities(Zone.BATTLEFIELD)) {
                if (!ability.getManaCosts().isEmpty()) {
                    canAdd = false;
                    break;
                }
                if (canUse == null) {
                    canUse = permanent.canUseActivatedAbilities(game);
                }
                if (canUse && ability.canActivate(playerId, game).canActivate()) {
                    canAdd = true;
                }
            }
            if (canAdd) {
                result.add(permanent);
            }
        }
        for (Card card : getHand().getCards(game)) {
            boolean canAdd = false;
            for (ActivatedManaAbilityImpl ability : card.getAbilities(game).getActivatedManaAbilities(Zone.HAND)) {
                if (!ability.getManaCosts().isEmpty()) {
                    canAdd = false;
                    break;
                }
                if (ability.canActivate(playerId, game).canActivate()) {
                    canAdd = true;
                }
            }
            if (canAdd) {
                result.add(card);
            }
        }
        return result;
    }

    // returns only mana producers that require mana payment
    public List<Permanent> getAvailableManaProducersWithCost(Game game) {
        List<Permanent> result = new ArrayList<>();
        for (Permanent permanent : game.getBattlefield().getActivePermanents(playerId, game)) {
            Boolean canUse = null;
            for (ActivatedManaAbilityImpl ability : permanent.getAbilities().getActivatedManaAbilities(Zone.BATTLEFIELD)) {
                if (canUse == null) {
                    canUse = permanent.canUseActivatedAbilities(game);
                }
                if (canUse && ability.canActivate(playerId, game).canActivate()
                        && !ability.getManaCosts().isEmpty()) {
                    result.add(permanent);
                    break;
                }
            }
        }
        return result;
    }

    /**
     * @param ability
     * @param availableMana if null, it won't be checked if enough mana is
     *                      available
     * @param game
     * @return
     */
    /**
     * GUI only: collect the real cost to pay for a card in own hand, even if it can't be cast
     * right now (example: sorcery on opponent's turn), see PlayableObjectsList
     *
     * @param costsOutput object id -> real costs to pay
     * @param card        card in own hand
     */
    private static void addHandCostToPay(Map<UUID, List<String>> costsOutput, Card card, Game game) {
        // double faced cards keep their cast abilities on the front half, but GUI asks for the main card
        Card frontCard = card;
        if (card instanceof TransformingDoubleFacedCard) {
            frontCard = ((TransformingDoubleFacedCard) card).getLeftHalfCard();
        } else if (card instanceof ModalDoubleFacedCard) {
            frontCard = ((ModalDoubleFacedCard) card).getLeftHalfCard();
        }

        for (Ability ability : frontCard.getAbilities(game)) {
            if (!(ability instanceof SpellAbility)) {
                continue;
            }
            // normal cast of the front face only, alternative casts come from canPlay
            SpellAbilityType spellAbilityType = ((SpellAbility) ability).getSpellAbilityType();
            if (spellAbilityType != SpellAbilityType.BASE
                    && spellAbilityType != SpellAbilityType.TRANSFORMED_LEFT
                    && spellAbilityType != SpellAbilityType.MODAL_LEFT) {
                continue;
            }
            ActivatedAbility costAbility = (ActivatedAbility) ability.copy();
            costAbility.adjustX(game);
            game.getContinuousEffects().costModification(costAbility, game);
            String costToPay = getCostToPayText(costAbility);
            if (costToPay != null) {
                addCostToPay(costsOutput, card.getId(), costToPay);
            }
        }
    }

    /**
     * GUI only: real cost to pay for a way to cast or play an object, see PlayableObjectsList
     *
     * @param ability ability with already applied cost modification
     * @return null if there is nothing to show
     */
    private static String getCostToPayText(ActivatedAbility ability) {
        String costToPay = ability.getManaCostsToPay().getText();
        if (!costToPay.isEmpty()) {
            return costToPay;
        }
        if (ability.getManaCosts().isEmpty()) {
            // nothing to pay at all, e.g. a land or a spell with an unpayable cost
            return null;
        }
        // cost reduced down to nothing, so it must be visible as free
        return "{0}";
    }

    /**
     * GUI only: collect the real cost to pay for a way to cast or play an object,
     * see PlayableObjectsList
     *
     * @param costsOutput object id -> real costs to pay
     * @param ability     ability with already applied cost modification
     */
    private static void addCostToPay(Map<UUID, List<String>> costsOutput, ActivatedAbility ability) {
        // activated abilities are ignored here, their costs are part of the rules text
        if (!(ability instanceof SpellAbility) && !(ability instanceof PlayLandAbility)) {
            return;
        }
        String costToPay = getCostToPayText(ability);
        if (costToPay != null) {
            addCostToPay(costsOutput, ability.getSourceId(), costToPay);
        }
    }

    /**
     * GUI only: collect a cost to pay for an object, see PlayableObjectsList
     *
     * @param costsOutput object id -> real costs to pay
     */
    private static void addCostToPay(Map<UUID, List<String>> costsOutput, UUID objectId, String costToPay) {
        List<String> costs = costsOutput.computeIfAbsent(objectId, x -> new ArrayList<>());
        if (!costs.contains(costToPay)) {
            costs.add(costToPay);
        }
    }

    /**
     * GUI only: collect an alternative way to cast an object, e.g. Fist of Suns or a free cast,
     * see PlayableObjectsList
     *
     * @param costsOutput    object id -> real costs to pay
     * @param alternateCosts mana costs of that alternative, null or empty if it needs no mana
     * @param hasOtherCosts  true if that alternative replaces the mana by another kind of cost
     */
    private static void addAlternativeCostToPay(Map<UUID, List<String>> costsOutput, Ability ability, ManaCosts alternateCosts, boolean hasOtherCosts) {
        String costToPay = alternateCosts == null ? "" : alternateCosts.getText();
        if (costToPay.isEmpty()) {
            if (hasOtherCosts) {
                // mana replaced by discard, sacrifice or similar, so the printed cost must stay
                return;
            }
            costToPay = "{0}";
        }
        addCostToPay(costsOutput, ability.getSourceId(), costToPay);
    }

    protected boolean canPlay(ActivatedAbility ability, ManaOptions availableMana, MageObject sourceObject, Game game, Map<UUID, List<String>> costsOutput) {
        if (ability.isManaActivatedAbility()) {
            return false;
        }
        // Copy is needed because cost reduction effects modify e.g. the mana to activate/cast the ability
        ActivatedAbility copy = ability.copy();
        ActivationStatus activationStatus = copy.canActivate(playerId, game);
        if (!activationStatus.canActivate()) {
            return false;
        }
        copy.setControllerId(playerId); // same as playAbility/cast does - controller is activating/casting player

        // 1. NON-SPELL ABILITIES (activated abilities, special actions, play land)
        if (!(copy instanceof SpellAbility)) {
            copy.adjustX(game);
            if (availableMana != null) {
                // TODO: need research, why it look at availableMana here - can delete condition?
                game.getContinuousEffects().costModification(copy, game);
            }
            return canPayMinimumManaCost(copy, availableMana, game);
        }

        // 2. SPELL ABILITIES: check timing and each approving permission separately
        Set<MageIdentifier> allowedIdentifiers = ((SpellAbility) copy).spellCanBeActivatedNow(playerId, game);
        boolean canCheckRegularCast = activationStatus.getApprovingObjects().isEmpty();

        // 2a. ALTERNATIVE COST FROM dynamic effects (matched per approving object)
        if (!activationStatus.getApprovingObjects().isEmpty()) {
            Player player = game.getPlayer(playerId);
            PlayerCastSourceIdWithAlternativeList alternateList = player != null
                    ? player.getCastSourceIdWithAlternateCosts().get(copy.getSourceId())
                    : null;

            for (ApprovingObject approvingObject : activationStatus.getApprovingObjects()) {
                PlayerCastSourceIdWithAlternativeItem alternateItem = alternateList != null
                        ? alternateList.find(approvingObject)
                        : null;
                if (alternateItem == null) {
                    // Approving permission allows regular casting (e.g. Future Sight, or regular hand cast)
                    canCheckRegularCast = true;
                    continue;
                }

                // Timing check: allowed only if timing lifts for Default or this specific identifier
                if (!(allowedIdentifiers.contains(MageIdentifier.Default)
                        || allowedIdentifiers.contains(alternateItem.getIdentifier()))) {
                    continue;
                }

                // Non-mana alternative costs check
                Costs<Cost> alternateCosts = alternateItem.getCosts();
                if (alternateCosts != null && !alternateCosts.canPay(copy, copy, playerId, game)) {
                    continue;
                }

                // Mana alternative costs check on a fresh copy with cost modifications applied
                ActivatedAbility altCopy = ability.copy();
                altCopy.setControllerId(playerId); // same as cast does - controller is casting player
                ManaCosts<ManaCost> alternateManaCosts = alternateItem.getManaCosts();
                if (alternateManaCosts == null) {
                    // Cast without paying mana cost: clear manaCostsToPay, keep printed manaCosts (same as PlayerImpl.cast)
                    altCopy.clearManaCostsToPay();
                } else {
                    altCopy.clearManaCosts();
                    altCopy.clearManaCostsToPay();
                    altCopy.addCost(alternateManaCosts.copy());
                }

                altCopy.adjustX(game);
                if (availableMana != null) {
                    game.getContinuousEffects().costModification(altCopy, game);
                }

                if (costsOutput != null) {
                    // GUI: alternative way to cast, cost modification is already applied here,
                    // see PlayableObjectsList
                    addAlternativeCostToPay(costsOutput, altCopy, altCopy.getManaCostsToPay(),
                            alternateCosts != null && !alternateCosts.isEmpty());
                }

                if (canPayMinimumManaCost(altCopy, availableMana, game)) {
                    return true;
                }
            }
        }

        // 2b. REGULAR CAST AND CARD/CONTROLLER ALTERNATIVE COSTS (only when a regular cast permission exists)
        if (canCheckRegularCast) {
            // Apply dynamic costs and cost modification
            copy.adjustX(game);
            if (availableMana != null) {
                // TODO: need research, why it look at availableMana here - can delete condition?
                game.getContinuousEffects().costModification(copy, game);
            }

            if (costsOutput != null) {
                // GUI: real cost to pay instead printed cost, see PlayableObjectsList
                addCostToPay(costsOutput, copy);
            }

            boolean canBeCastRegularly = true;
            if (copy.getManaCosts().isEmpty() && copy.getCosts().isEmpty()) {
                // 117.6. Some mana costs contain no mana symbols. This represents an unpayable cost...
                // 117.6a (...) If an alternative cost is applied to an unpayable cost,
                // including an effect that allows a player to cast a spell without paying its mana cost, the alternative cost may be paid.
                canBeCastRegularly = false;
            }
            if (!allowedIdentifiers.contains(MageIdentifier.Default)) {
                // If the timing restriction is lifted only for specific MageIdentifier, the default cast can not be used.
                canBeCastRegularly = false;
            }
            if (canBeCastRegularly && canPayMinimumManaCost(copy, availableMana, game)) {
                return true;
            }

            // ALTERNATIVE COST from source card or controller (any AlternativeSourceCosts)
            if (AbilityType.SPELL.equals(ability.getAbilityType())) {
                return canPlayCardByAlternateCost(game.getCard(ability.getSourceId()), availableMana, copy, game, costsOutput);
            }
        }

        return false;
    }

    /**
     * Returns a boolean indicating if the minimum mana cost of a given ability can be paid.
     *
     * @param ability       The ability to pay for.
     * @param availableMana The available mana.
     * @param game          The game to calculate this for.
     * @return Boolean. True if the minimum can be paid, false otherwise.
     */
    protected boolean canPayMinimumManaCost(ActivatedAbility ability, ManaOptions availableMana, Game game) {
        ManaOptions abilityOptions = ability.getMinimumCostToActivate(playerId, game); // All possible combinations of mana costs
        if (abilityOptions.isEmpty()) {
            return true;
        } else {
            if (availableMana == null) {
                return true;
            }
            // Check for pay option with like phyrexian mana
            if (getPhyrexianColors() != null) {
                addPhyrexianLikePayOptions(abilityOptions);
            }

            // Get the ability, if any, which allows for spending many as if it were another color.
            Set<ApprovingObject> approvingObjects = game.getContinuousEffects().asThough(ability.getSourceId(),
                    AsThoughEffectType.SPEND_OTHER_MANA, ability, ability.getControllerId(), game);
            for (Mana mana : abilityOptions) {
                if (mana.count() == 0) {
                    return true;
                }
                // Iterate through combinations of available mana
                for (Mana avail : availableMana) {
                    // TODO: SPEND_OTHER_MANA effects with getAsThoughManaType can change mana type to pay,
                    //  but that code processing it as any color, need to test and fix another use cases
                    //  (example: Sunglasses of Urza - may spend white mana as though it were red mana)

                    // TODO: add tests for non any color like Sunglasses of Urza
                    // TODO: Describe this
                    // Abilities that let us spend mana as if it were any (or other colors/types) must be handled separately
                    // and can't be incorporated into calculating availableMana since the number of combinations would explode.
                    if (!approvingObjects.isEmpty() && mana.count() <= avail.count()) {
                        // TODO: I think this is wrong for spell that require colorless
                        return true;
                    }
                    // TODO: Why is this second? Shouldn't conditional mana be checked before the above line?
                    if (avail instanceof ConditionalMana && !((ConditionalMana) avail).apply(ability, game, getId(), ability.getManaCosts())) {
                        continue;
                    }
                    if (mana.enough(avail)) { // here we need to check if spend mana as though allow to pay the mana cost
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void addPhyrexianLikePayOptions(ManaOptions abilityOptions) {
        int maxLifeMana = getLife() / 2;
        if (maxLifeMana > 0) {
            Set<Mana> phyrexianOptions = new HashSet<>();
            for (Mana mana : abilityOptions) {
                if (getPhyrexianColors().isBlack()) {
                    createReducedManaPayOption(maxLifeMana, mana, phyrexianOptions, ManaType.BLACK);
                }
                if (getPhyrexianColors().isBlue()) {
                    createReducedManaPayOption(maxLifeMana, mana, phyrexianOptions, ManaType.BLUE);
                }
                if (getPhyrexianColors().isRed()) {
                    createReducedManaPayOption(maxLifeMana, mana, phyrexianOptions, ManaType.RED);
                }
                if (getPhyrexianColors().isGreen()) {
                    createReducedManaPayOption(maxLifeMana, mana, phyrexianOptions, ManaType.GREEN);
                }
                if (getPhyrexianColors().isWhite()) {
                    createReducedManaPayOption(maxLifeMana, mana, phyrexianOptions, ManaType.WHITE);
                }
            }
            abilityOptions.addAll(phyrexianOptions);
        }
    }

    private int createReducedManaPayOption(int availableLifeMana, Mana oldPayOption, Set<Mana> phyrexianOptions, ManaType manaType) {
        if (oldPayOption.get(manaType) > 0) {
            Mana manaCopy = oldPayOption.copy();
            int restVal;
            if (availableLifeMana > oldPayOption.get(manaType)) {
                restVal = 0;
                availableLifeMana -= oldPayOption.get(manaType);
            } else {
                restVal = CardUtil.overflowDec(oldPayOption.get(manaType), availableLifeMana);
                availableLifeMana = 0;
            }
            manaCopy.set(manaType, restVal);
            phyrexianOptions.add(manaCopy);
        }
        return availableLifeMana;
    }

    /**
     * Returns a boolean indicating if any of the alternative mana costs for the given card can be afforded.
     *
     * @param sourceObject  The card
     * @param availableMana The mana available for payments.
     * @param ability       The ability to play it by.
     * @param game          The game to check for.
     * @return Boolean, true if the card can be played by *any* of the available alternative costs, false otherwise.
     */
    protected boolean canPlayCardByAlternateCost(Card sourceObject, ManaOptions availableMana, Ability ability, Game game, Map<UUID, List<String>> costsOutput) {
        // TODO: Why is the "sourceObject instanceof Permanent" in there?
        if (sourceObject == null || (sourceObject instanceof Permanent)) {
            return false;
        }
        Ability copyAbility; // for alternative cost and reduce tries
        Set<MageIdentifier> allowedIdentifiers = null;
        if (ability instanceof SpellAbility) {
            // This returns the set of MageIdentifier that allow to play the card at that timing.
            // If MageIdentifier.Default is in the set, everything is allowed to be cast at this time.
            // If not, then only the AlternativeSourceCosts with a matching MageIdentifier are allowed at this time.
            allowedIdentifiers = ((SpellAbility) ability).spellCanBeActivatedNow(getId(), game);
        }
        // Try the source specific AlternativeSourceCosts
        for (Ability alternateSourceCostsAbility : sourceObject.getAbilities(game)) {
            // if cast for noMana no Alternative costs are allowed
            if (!(alternateSourceCostsAbility instanceof AlternativeSourceCosts)) {
                continue;
            }
            if (!((AlternativeSourceCosts) alternateSourceCostsAbility).isAvailable(ability, game)) {
                continue;
            }
            if (!alternateSourceCostsAbility.getCosts().canPay(ability, ability, playerId, game)) {
                continue;
            }
            if (allowedIdentifiers != null && !allowedIdentifiers.contains(MageIdentifier.Default)
                    && !allowedIdentifiers.contains(alternateSourceCostsAbility.getIdentifier())) {
                continue;
            }
            ManaCostsImpl manaCosts = new ManaCostsImpl<>();
            boolean hasOtherCosts = false; // GUI: mana replaced by another kind of cost, e.g. discard or sacrifice
            for (Cost cost : alternateSourceCostsAbility.getCosts()) {
                // AlternativeCost2 replaced by real cost on activate, so getPlayable need to extract that costs here
                if (cost instanceof AlternativeCost) {
                    if (((AlternativeCost) cost).getCost() instanceof ManaCost) {
                        manaCosts.add((ManaCost) ((AlternativeCost) cost).getCost());
                    } else {
                        hasOtherCosts = true;
                    }
                } else {
                    if (cost instanceof ManaCost) {
                        manaCosts.add((ManaCost) cost);
                    } else {
                        hasOtherCosts = true;
                    }
                }
            }

            if (manaCosts.isEmpty()) {
                if (costsOutput != null) {
                    addAlternativeCostToPay(costsOutput, ability, null, hasOtherCosts);
                }
                return true;
            } else {
                if (availableMana == null) {
                    if (costsOutput != null) {
                        addAlternativeCostToPay(costsOutput, ability, manaCosts, hasOtherCosts);
                    }
                    return true;
                }

                // alternative cost reduce
                copyAbility = ability.copy();
                copyAbility.clearManaCostsToPay();
                copyAbility.addManaCostsToPay(manaCosts.copy());
                // apply dynamic costs and cost modification
                copyAbility.adjustX(game);
                game.getContinuousEffects().costModification(copyAbility, game);

                // reduced all cost
                if (copyAbility.getManaCostsToPay().isEmpty()) {
                    if (costsOutput != null) {
                        addAlternativeCostToPay(costsOutput, ability, null, hasOtherCosts);
                    }
                    return true;
                }

                for (Mana mana : copyAbility.getManaCostsToPay().getOptions()) {
                    if (availableMana.enough(mana)) {
                        if (costsOutput != null) {
                            addAlternativeCostToPay(costsOutput, ability, copyAbility.getManaCostsToPay(), hasOtherCosts);
                        }
                        return true;
                    }
                }
            }
        }

        // controller specific alternate spell costs
        for (AlternativeSourceCosts alternateSourceCosts : getAlternativeSourceCosts()) {
            if (!(alternateSourceCosts instanceof Ability)) {
                continue;
            }
            if (!alternateSourceCosts.isAvailable(ability, game)) {
                continue;
            }
            if (!((Ability) alternateSourceCosts).getCosts().canPay(ability, ability, playerId, game)) {
                continue;
            }
            if (allowedIdentifiers != null && !allowedIdentifiers.contains(MageIdentifier.Default)
                    && !allowedIdentifiers.contains(((Ability) alternateSourceCosts).getIdentifier())) {
                continue;
            }
            ManaCostsImpl manaCosts = new ManaCostsImpl<>();
            boolean hasOtherCosts = false; // GUI: mana replaced by another kind of cost, e.g. discard or sacrifice
            for (Cost cost : ((Ability) alternateSourceCosts).getCosts()) {
                // AlternativeCost2 replaced by real cost on activate, so getPlayable need to extract that costs here
                if (cost instanceof AlternativeCost) {
                    if (((AlternativeCost) cost).getCost() instanceof ManaCost) {
                        manaCosts.add((ManaCost) ((AlternativeCost) cost).getCost());
                    } else {
                        hasOtherCosts = true;
                    }
                } else {
                    if (cost instanceof ManaCost) {
                        manaCosts.add((ManaCost) cost);
                    } else {
                        hasOtherCosts = true;
                    }
                }
            }

            // Add a copy of the dynamic cost for this ability if there is one.
            // E.g. from Kentaro, the Smiling Cat
            if (alternateSourceCosts instanceof AlternativeCostSourceAbility) {
                DynamicCost dynamicCost = ((AlternativeCostSourceAbility) alternateSourceCosts).getDynamicCost();
                if (dynamicCost != null) {
                    Cost cost = dynamicCost.getCost(ability, game);
                    // TODO: I don't know if this first if-check is needed, I don't think any of the dynamics values are alternative costs.
                    if (cost instanceof AlternativeCost) {
                        cost = ((AlternativeCost) cost).getCost();
                    }
                    if (cost instanceof ManaCost) {
                        manaCosts.add((ManaCost) cost);
                    }
                }
            }

            if (manaCosts.isEmpty()) {
                if (costsOutput != null) {
                    addAlternativeCostToPay(costsOutput, ability, null, hasOtherCosts);
                }
                return true;
            } else {
                // TODO: Why is it returning true if availableMana == null, one would think it should return false
                if (availableMana == null) {
                    if (costsOutput != null) {
                        addAlternativeCostToPay(costsOutput, ability, manaCosts, hasOtherCosts);
                    }
                    return true;
                }

                // alternative cost reduce
                copyAbility = ability.copy();
                copyAbility.clearManaCostsToPay();
                copyAbility.addManaCostsToPay(manaCosts.copy());
                // apply dynamic costs and cost modification
                copyAbility.adjustX(game);
                game.getContinuousEffects().costModification(copyAbility, game);

                // reduced all cost
                if (copyAbility.getManaCostsToPay().isEmpty()) {
                    if (costsOutput != null) {
                        addAlternativeCostToPay(costsOutput, ability, null, hasOtherCosts);
                    }
                    return true;
                }

                for (Mana mana : copyAbility.getManaCostsToPay().getOptions()) {
                    if (availableMana.enough(mana)) {
                        if (costsOutput != null) {
                            addAlternativeCostToPay(costsOutput, ability, copyAbility.getManaCostsToPay(), hasOtherCosts);
                        }
                        return true;
                    }
                }
            }
        }
        return false;
    }

    protected ActivatedAbility findActivatedAbilityFromPlayable(MageObject object, ManaOptions availableMana, Ability ability, Game game, Map<UUID, List<String>> costsOutput) {

        // special mana to pay spell cost
        ManaOptions manaFull = availableMana.copy();
        if (ability instanceof SpellAbility) {
            for (AlternateManaPaymentAbility altAbility : CardUtil.getAbilities(object, game).stream()
                    .filter(AlternateManaPaymentAbility.class::isInstance)
                    .map(a -> (AlternateManaPaymentAbility) a)
                    .collect(Collectors.toList())) {
                ManaOptions manaSpecial = altAbility.getManaOptions(this.getId(), ability, game, ability.getManaCostsToPay());
                manaFull.addMana(manaSpecial);
            }
        }

        // replace alternative abilities by real play abilities (e.g. morph/facedown static ability by play land)
        if (ability instanceof ActivatedManaAbilityImpl) {
            // mana ability
            if (((ActivatedManaAbilityImpl) ability).canActivate(this.getId(), game).canActivate()) {
                return (ActivatedManaAbilityImpl) ability;
            }
        } else if (ability instanceof AlternativeSourceCosts) {
            // alternative cost must be replaced by real play ability
            return findActivatedAbilityFromAlternativeSourceCost(object, manaFull, ability, game, costsOutput);
        } else if (ability instanceof ActivatedAbility) {
            // all other abilities (include PlayLandAbility & SpellAbility)
            if (canPlay((ActivatedAbility) ability, manaFull, object, game, costsOutput)) {
                return (ActivatedAbility) ability;
            }
        }

        // non playable abilities like static
        return null;
    }

    protected ActivatedAbility findActivatedAbilityFromAlternativeSourceCost(MageObject object, ManaOptions availableMana, Ability ability, Game game, Map<UUID, List<String>> costsOutput) {
        // return play ability that can activate AlternativeSourceCosts
        if (ability instanceof AlternativeSourceCosts && object != null && !(object instanceof Permanent)) {
            ActivatedAbility playAbility = null;
            if (object.isLand(game)) {
                playAbility = (PlayLandAbility) CardUtil.getAbilities(object, game).stream().filter(PlayLandAbility.class::isInstance).findFirst().orElse(null);
            } else if (object instanceof Card) {
                playAbility = ((Card) object).getSpellAbility();
            }
            if (playAbility == null) {
                return null;
            }

            // 707.4.Objects that are cast face down are turned face down before they are put onto the stack
            // E.g. no lands per turn limit, no cast restrictions, cost reduce, etc.
            // Even mana cost can't be checked here without lookahead
            // So make it available all the time
            boolean canUse;
            if (ability instanceof MorphAbility && object instanceof Card && (game.canPlaySorcery(getId())
                    || (!game.getContinuousEffects().asThough(object.getId(), AsThoughEffectType.CAST_AS_INSTANT, playAbility, this.getId(), game).isEmpty()))) {
                canUse = canPlayCardByAlternateCost((Card) object, availableMana, playAbility, game, costsOutput);
            } else {
                canUse = canPlay(playAbility, availableMana, object, game, costsOutput); // canPlay already checks alternative source costs and all conditions
            }

            if (canUse) {
                return playAbility;
            }
        }
        return null;
    }

    private void getPlayableFromObjectAll(Game game, Zone fromZone, MageObject object, ManaOptions availableMana, List<ActivatedAbility> output, Map<UUID, List<String>> costsOutput) {
        if (fromZone == null || object == null) {
            return;
        }

        // BASIC abilities
        if (object instanceof SplitCard) {
            SplitCard mainCard = (SplitCard) object;
            getPlayableFromObjectSingle(game, fromZone, mainCard.getLeftHalfCard(), mainCard.getLeftHalfCard().getAbilities(game), availableMana, output, costsOutput);
            getPlayableFromObjectSingle(game, fromZone, mainCard.getRightHalfCard(), mainCard.getRightHalfCard().getAbilities(game), availableMana, output, costsOutput);
            getPlayableFromObjectSingle(game, fromZone, mainCard, mainCard.getSharedAbilities(game), availableMana, output, costsOutput);
        } else if (object instanceof ModalDoubleFacedCard) {
            ModalDoubleFacedCard mainCard = (ModalDoubleFacedCard) object;
            getPlayableFromObjectSingle(game, fromZone, mainCard.getLeftHalfCard(), mainCard.getLeftHalfCard().getAbilities(game), availableMana, output, costsOutput);
            getPlayableFromObjectSingle(game, fromZone, mainCard.getRightHalfCard(), mainCard.getRightHalfCard().getAbilities(game), availableMana, output, costsOutput);
            getPlayableFromObjectSingle(game, fromZone, mainCard, mainCard.getSharedAbilities(game), availableMana, output, costsOutput);
        } else if (object instanceof TransformingDoubleFacedCard) {
            TransformingDoubleFacedCard mainCard = (TransformingDoubleFacedCard) object;
            getPlayableFromObjectSingle(game, fromZone, mainCard.getLeftHalfCard(), mainCard.getLeftHalfCard().getAbilities(game), availableMana, output, costsOutput);
            getPlayableFromObjectSingle(game, fromZone, mainCard, mainCard.getSharedAbilities(game), availableMana, output, costsOutput);
        } else if (object instanceof CardWithSpellOption) {
            // adventure must use different card characteristics for different spells (main or adventure)
            CardWithSpellOption cardWithSpellOption = (CardWithSpellOption) object;
            getPlayableFromObjectSingle(game, fromZone, cardWithSpellOption.getSpellCard(), cardWithSpellOption.getSpellCard().getAbilities(game), availableMana, output, costsOutput);
            getPlayableFromObjectSingle(game, fromZone, cardWithSpellOption, cardWithSpellOption.getSharedAbilities(game), availableMana, output, costsOutput);
        } else if (object instanceof Card) {
            getPlayableFromObjectSingle(game, fromZone, object, ((Card) object).getAbilities(game), availableMana, output, costsOutput);
        } else if (object instanceof StackObject) {
            // spells on stack are processing by Card above, other stack objects must be ignored
        } else {
            // other things like CommandObject
            getPlayableFromObjectSingle(game, fromZone, object, object.getAbilities(), availableMana, output, costsOutput);
        }

        // DYNAMIC ADDED abilities are adds in getAbilities(game)
    }

    private void getPlayableFromObjectSingle(Game game, Zone fromZone, MageObject object, Abilities<Ability> candidateAbilities, ManaOptions availableMana, List<ActivatedAbility> output, Map<UUID, List<String>> costsOutput) {
        // check "can play" condition as affected controller (BUT play from not own hand zone must be checked as original controller)
        // must check all abilities, not activated only
        for (Ability ability : candidateAbilities) {
            // Note: SpellAbility and PlayLandAbility are ActivatedAbility
            if (!(ability instanceof ActivatedAbility)) {
                continue;
            }
            boolean isPlaySpell = (ability instanceof SpellAbility);
            boolean isPlayLand = (ability instanceof PlayLandAbility);

            // as original controller
            // play land restrictions
            if (isPlayLand && game.getContinuousEffects().preventedByRuleModification(
                    GameEvent.getEvent(GameEvent.EventType.PLAY_LAND, ability.getSourceId(),
                            ability, this.getId()), ability, game, true)) {
                continue;
            }
            // cast spell restrictions 1
            GameEvent castEvent = GameEvent.getEvent(GameEvent.EventType.CAST_SPELL, ability.getId(), ability, this.getId());
            castEvent.setZone(fromZone);
            if (isPlaySpell && game.getContinuousEffects().preventedByRuleModification(
                    castEvent, ability, game, true)) {
                continue;
            }
            // cast spell restrictions 2
            GameEvent castLateEvent = GameEvent.getEvent(GameEvent.EventType.CAST_SPELL_LATE,
                    ability.getId(), ability, this.getId());
            castLateEvent.setZone(fromZone);
            if (isPlaySpell && game.getContinuousEffects().preventedByRuleModification(
                    castLateEvent, ability, game, true)) {
                continue;
            }

            Set<ApprovingObject> approvingObjects;
            if ((isPlaySpell || isPlayLand) && (fromZone != Zone.BATTLEFIELD)) {
                // play card from non hand zone (except battlefield - you can't play already played permanents)
                approvingObjects = new HashSet<>();
                approvingObjects.addAll(game.getContinuousEffects().asThough(object.getId(),
                        AsThoughEffectType.PLAY_FROM_NOT_OWN_HAND_ZONE, ability, this.getId(), game));
                if (isPlaySpell) {
                    approvingObjects.addAll(game.getContinuousEffects().asThough(object.getId(),
                            AsThoughEffectType.CAST_FROM_NOT_OWN_HAND_ZONE, ability, this.getId(), game));
                }

                if (approvingObjects.isEmpty() && isPlaySpell
                        && ((SpellAbility) ability).getSpellAbilityType().equals(SpellAbilityType.ADVENTURE_SPELL)) {
                    approvingObjects = game.getContinuousEffects().asThough(object.getId(),
                            AsThoughEffectType.CAST_ADVENTURE_FROM_NOT_OWN_HAND_ZONE, ability, this.getId(), game);
                }

                // TODO: warning, PLAY_FROM_NOT_OWN_HAND_ZONE save some playable info in player's castSourceXXX fields
                //  it must be reworked (available/playable methods must be static, all play info must be stored in GameState)
                // Current workaround to sync sim info with real game, remove here and from regexp search: asThough\(.+AsThoughEffectType.PLAY_FROM_NOT_OWN_HAND_ZONE
                Player simPlayer = game.getPlayer(this.getId());
                this.castSourceIdWithAlternateCosts = new HashMap<>(simPlayer.getCastSourceIdWithAlternateCosts());
            } else {
                // other abilities from direct zones
                approvingObjects = new HashSet<>();
            }

            boolean possibleToPlay = !approvingObjects.isEmpty()
                    && ability.getZone().match(Zone.HAND)
                    && (isPlaySpell || isPlayLand);

            // spell/hand abilities (play from all zones)
            // need permittingObject or canPlayCardsFromGraveyard
            // zone's abilities (play from specific zone)
            // no need in permittingObject
            if (fromZone != Zone.ALL && ability.getZone().match(fromZone)) {
                possibleToPlay = true;
            }

            if (!possibleToPlay) {
                continue;
            }

            // direct mode (with original controller)
            ActivatedAbility playAbility = findActivatedAbilityFromPlayable(object, availableMana, ability, game, costsOutput);
            if (playAbility != null && !output.contains(playAbility)) {
                output.add(playAbility);
                continue;
            }

            // from non hand mode (with affected controller)
            if (!approvingObjects.isEmpty() && !Objects.equals(ability.getControllerId(), this.getId())) {
                UUID savedControllerId = ability.getControllerId();
                ability.setControllerId(this.getId());
                try {
                    playAbility = findActivatedAbilityFromPlayable(object, availableMana, ability, game, costsOutput);
                    if (playAbility != null && !output.contains(playAbility)) {
                        output.add(playAbility);
                    }
                } finally {
                    ability.setControllerId(savedControllerId);
                }
            }
        }
    }

    @Override
    public List<ActivatedAbility> getPlayable(Game game, boolean hidden) {
        return getPlayable(game, hidden, Zone.ALL, true);
    }

    /**
     * Returns a list of all available spells and abilities the player can
     * currently cast/activate with his available resources.
     * Without target validation.
     *
     * @param originalGame
     * @param hidden                  also from hidden objects (e.g. turned face down cards ?)
     * @param fromZone                of objects from which zone (ALL = from all zones)
     * @param hideDuplicatedAbilities if equal abilities exist return only the
     *                                first instance
     * @return
     */
    public List<ActivatedAbility> getPlayable(Game originalGame, boolean hidden, Zone fromZone, boolean hideDuplicatedAbilities) {
        return getPlayable(originalGame, hidden, fromZone, hideDuplicatedAbilities, null);
    }

    /**
     * @param costsOutput GUI only: if not null then it will be filled by real
     *                    costs to pay (object id -> mana cost texts), see
     *                    PlayableObjectsList
     */
    public List<ActivatedAbility> getPlayable(Game originalGame, boolean hidden, Zone fromZone, boolean hideDuplicatedAbilities, Map<UUID, List<String>> costsOutput) {
        List<ActivatedAbility> playable = new ArrayList<>();
        if (shouldSkipGettingPlayable(originalGame)) {
            return playable;
        }

        Game game = originalGame.createSimulationForPlayableCalc();
        ManaOptions availableMana = getManaAvailable(game); // get available mana options (mana pool and conditional mana added (but conditional still lose condition))
        if (hidden && fromZone.match(Zone.HAND)) {
            for (Card card : hand.getCards(game)) {
                if (costsOutput != null) {
                    addHandCostToPay(costsOutput, card, game);
                }
                for (Ability ability : card.getAbilities(game)) { // gets this activated ability from hand? (Morph?)
                    if (ability.getZone().match(Zone.HAND)) {
                        boolean isPlaySpell = (ability instanceof SpellAbility);
                        boolean isPlayLand = (ability instanceof PlayLandAbility);

                        // ignore backside of TDFC
                        // TODO: maybe better way to ignore
                        if (isPlaySpell && ((SpellAbility) ability).getSpellAbilityType() == SpellAbilityType.TRANSFORMED_RIGHT) {
                            continue;
                        }

                        // play land restrictions
                        if (isPlayLand && game.getContinuousEffects().preventedByRuleModification(
                                GameEvent.getEvent(GameEvent.EventType.PLAY_LAND, ability.getSourceId(),
                                        ability, this.getId()), ability, game, true)) {
                            continue;
                        }
                        // cast spell restrictions 1
                        GameEvent castEvent = GameEvent.getEvent(GameEvent.EventType.CAST_SPELL,
                                ability.getId(), ability, this.getId());
                        castEvent.setZone(fromZone);
                        if (isPlaySpell && game.getContinuousEffects().preventedByRuleModification(
                                castEvent, ability, game, true)) {
                            continue;
                        }
                        // cast spell restrictions 2
                        GameEvent castLateEvent = GameEvent.getEvent(GameEvent.EventType.CAST_SPELL_LATE,
                                ability.getId(), ability, this.getId());
                        castLateEvent.setZone(fromZone);
                        if (isPlaySpell && game.getContinuousEffects().preventedByRuleModification(
                                castLateEvent, ability, game, true)) {
                            continue;
                        }

                        ActivatedAbility playAbility = findActivatedAbilityFromPlayable(card, availableMana, ability, game, costsOutput);
                        if (playAbility != null && !playable.contains(playAbility)) {
                            playable.add(playAbility);
                        }
                    }
                }
            }
        }

        if (fromZone.match(Zone.GRAVEYARD)) {
            for (UUID playerId : game.getState().getPlayersInRange(getId(), game)) {
                Player player = game.getPlayer(playerId);
                if (player == null) {
                    continue;
                }
                for (Card card : player.getGraveyard().getCards(game)) {
                    getPlayableFromObjectAll(game, Zone.GRAVEYARD, card, availableMana, playable, costsOutput);
                }
            }
        }

        if (fromZone.match(Zone.EXILED)) {
            for (ExileZone exile : game.getExile().getExileZones()) {
                for (Card card : exile.getCards(game)) {
                    getPlayableFromObjectAll(game, Zone.EXILED, card, availableMana, playable, costsOutput);
                }
            }
        }

        // check to play revealed cards
        if (fromZone.match(Zone.ALL)) {
            for (Cards revealedCards : game.getState().getRevealed().values()) {
                for (Card card : revealedCards.getCards(game)) {
                    // revealed cards can be from any zones
                    getPlayableFromObjectAll(game, game.getState().getZone(card.getId()), card, availableMana, playable, costsOutput);
                }
            }
        }

        // outside cards
        if (fromZone.match(Zone.OUTSIDE)) {
            // companion cards
            for (Cards companionCards : game.getState().getCompanion().values()) {
                for (Card card : companionCards.getCards(game)) {
                    getPlayableFromObjectAll(game, Zone.OUTSIDE, card, availableMana, playable, costsOutput);
                }
            }

            // sideboard cards (example: Wish)
            for (UUID sideboardCardId : this.getSideboard()) {
                Card sideboardCard = game.getCard(sideboardCardId);
                if (sideboardCard != null) {
                    getPlayableFromObjectAll(game, Zone.OUTSIDE, sideboardCard, availableMana, playable, costsOutput);
                }
            }
        }

        // check if it's possible to play the top card of a library
        if (fromZone.match(Zone.LIBRARY)) {
            for (UUID playerInRangeId : game.getState().getPlayersInRange(getId(), game)) {
                Player player = game.getPlayer(playerInRangeId);
                if (player != null && player.getLibrary().hasCards()) {
                    Card card = player.getLibrary().getFromTop(game);
                    if (card != null) {
                        getPlayableFromObjectAll(game, Zone.LIBRARY, card, availableMana, playable, costsOutput);
                    }
                }
            }
        }

        // check the hand zone (Sen Triplets)
        // TODO: remove direct hand check (reveal fix in Sen Triplets)?
        // human games: cards from opponent's hand must be revealed before play
        // AI games: computer can see and play cards from opponent's hand without reveal
        if (fromZone.match(Zone.HAND)) {
            for (UUID playerInRangeId : game.getState().getPlayersInRange(getId(), game)) {
                Player player = game.getPlayer(playerInRangeId);
                if (player != null && !player.getHand().isEmpty()) {
                    for (Card card : player.getHand().getCards(game)) {
                        if (card != null) {
                            getPlayableFromObjectAll(game, Zone.HAND, card, availableMana, playable, costsOutput);
                        }
                    }
                }
            }
        }

        // eliminate duplicate activated abilities (uses for AI plays)
        Map<String, ActivatedAbility> activatedUnique = new HashMap<>();
        List<ActivatedAbility> activatedAll = new ArrayList<>();

        // activated abilities from battlefield objects
        if (fromZone.match(Zone.BATTLEFIELD)) {
            for (Permanent permanent : game.getBattlefield().getAllActivePermanents()) {
                boolean canUseActivated = permanent.canUseActivatedAbilities(game);
                List<ActivatedAbility> currentPlayable = new ArrayList<>();
                getPlayableFromObjectAll(game, Zone.BATTLEFIELD, permanent, availableMana, currentPlayable, costsOutput);
                for (ActivatedAbility ability : currentPlayable) {
                    if (ability instanceof SpecialAction || canUseActivated) {
                        activatedUnique.putIfAbsent(ability.toString(), ability);
                        activatedAll.add(ability);
                    }
                }
            }
        }

        // activated abilities from stack objects
        if (fromZone.match(Zone.STACK)) {
            for (StackObject stackObject : game.getState().getStack()) {
                List<ActivatedAbility> currentPlayable = new ArrayList<>();
                getPlayableFromObjectAll(game, Zone.STACK, stackObject, availableMana, currentPlayable, costsOutput);
                for (ActivatedAbility ability : currentPlayable) {
                    activatedUnique.put(ability.toString(), ability);
                    activatedAll.add(ability);
                }
            }
        }

        // activated abilities from objects in the command zone (emblems or commanders)
        if (fromZone.match(Zone.COMMAND)) {
            for (CommandObject commandObject : game.getState().getCommand()) {
                List<ActivatedAbility> currentPlayable = new ArrayList<>();
                getPlayableFromObjectAll(game, Zone.COMMAND, commandObject, availableMana, currentPlayable, costsOutput);
                for (ActivatedAbility ability : currentPlayable) {
                    activatedUnique.put(ability.toString(), ability);
                    activatedAll.add(ability);
                }
            }
        }

        if (hideDuplicatedAbilities) {
            playable.addAll(activatedUnique.values());
        } else {
            playable.addAll(activatedAll);
        }

        // make sure it independent of sim game
        return playable.stream()
                .map(ActivatedAbility::copy)
                .collect(Collectors.toList());
    }

    /**
     * Creates a list of card ids that are currently playable.
     * <br>
     * Used to mark the playable cards in GameView
     * Also contains number of playable abilities for that object
     * <br>
     * GUI only feature for the users, all real logic processing by server side
     * in getPlayable and other places
     *
     * @param game
     * @return A Set of cardIds that are playable and amount of playable
     * abilities
     */
    @Override
    public PlayableObjectsList getPlayableObjects(Game game, Zone zone) {
        // collect abilities per object
        Map<UUID, List<String>> costsToPay = new HashMap<>();
        List<ActivatedAbility> playableAbilities = getPlayable(game, true, zone, false, costsToPay); // do not hide duplicated abilities/cards
        Map<UUID, List<ActivatedAbility>> playableObjects = new HashMap<>();
        for (ActivatedAbility ability : playableAbilities) {
            if (ability.getSourceId() != null) {

                // normal card
                putToPlayableObjects(playableObjects, ability.getSourceId(), ability);

                // main card - must be marked playable in GUI
                Card card = game.getCard(ability.getSourceId());
                if (card != null && !Objects.equals(card.getMainCard().getId(), card.getId())) {
                    putToPlayableObjects(playableObjects, card.getMainCard().getId(), ability);
                }

                // spell on stack - can have activated abilities,
                // so mark it as playable too (users must able to clicks on stack objects)
                // example: Lightning Storm
                Spell spell = game.getSpell(ability.getSourceId());
                if (spell != null) {
                    putToPlayableObjects(playableObjects, spell.getId(), ability);
                }
            } else {
                // TODO: is it an error or a normal use case?
                throw new IllegalStateException("Wrong code usage: ability without source id");
            }
        }
        return new PlayableObjectsList(playableObjects, costsToPay);
    }

    private void putToPlayableObjects(Map<UUID, List<ActivatedAbility>> playableObjects, UUID objectId, ActivatedAbility ability) {
        if (!playableObjects.containsKey(objectId)) {
            playableObjects.put(objectId, new ArrayList<>());
        }
        playableObjects.get(objectId).add(ability);
    }

    /**
     * Skip "silent" phase step when players are not allowed to cast anything.
     * E.g. players can't play or cast anything during declaring attackers.
     *
     * @param game
     * @return
     */
    static private boolean shouldSkipGettingPlayable(Game game) {
        if (game.getStep() == null) { // happens at the start of the game
            return true;
        }
        for (Entry<PhaseStep, Step.StepPart> phaseStep : SILENT_PHASES_STEPS.entrySet()) {
            if (game.getPhase() != null
                    && game.getPhase().getStep() != null
                    && phaseStep.getKey() == game.getPhase().getStep().getType()) {
                if (phaseStep.getValue() == null
                        || phaseStep.getValue() == game.getPhase().getStep().getStepPart()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * AI related code
     */
    @Override
    public List<Ability> getPlayableOptions(Ability ability, Game game) {
        List<Ability> options = new ArrayList<>();
        if (ability.isModal()) {
            ability.getModes().clearSelectedModes(); // clear default first mode too
            if (ability.getModes().getChooseController() != TargetController.YOU) {
                // 700.2e: another player chooses the modes, so AI can't preselect them;
                // no options means the ability is activated as is and that player is asked
                return options;
            }
            addModeOptions(options, ability, game);
        } else if (ability.getTargets().getNextUnchosen(game) != null) {
            // TODO: Handle other variable costs than mana costs
            if (!ability.getManaCosts().getVariableCosts().isEmpty()) {
                addVariableXOptions(options, ability, 0, game);
            } else {
                addTargetOptions(options, ability, 0, game);
            }
        } else if (ability.getCosts().getTargets().getNextUnchosen(game) != null) {
            addCostTargetOptions(options, ability, 0, game);
        }
        return options;
    }

    /**
     * AI related code
     */
    private void addModeOptions(List<Ability> options, Ability option, Game game) {
        // there are possible ifinite modes to select due isMayChooseSameModeMoreThanOnce
        // so used protection logic:
        // - fill modes one by one until reach required conditionals or game engine limit
        // - also must put any valid up to options

        Modes modes = option.getModes();
        boolean isValidSelection =
            (modes.getMaxPawPrints() == 0 && modes.getSelectedModes().size() >= modes.getMinModes())
            || (modes.getMaxPawPrints() > 0 && modes.getSelectedPawPrints() <= modes.getMaxPawPrints())
            || (modes.isMayChooseNone() && modes.getSelectedModes().isEmpty());
        if (isValidSelection) {
            // add valid option and continue to generate new ones (it already prepared targets in parent call)
            // see tests paw prints like Galadriel, Light of Valinor, etc.
            // it can be 0 of 5, 3 of 5, etc
            Ability finalizedOption = option.copy();
            finalizedOption.getModes().setPreselected(true);
            options.add(finalizedOption);
        }

        List<Mode> availableModes = modes.getAvailableModes(option, game).stream()
                .filter(mode -> !option.getModes().getSelectedModes().contains(mode.getId()) || option.getModes().isMayChooseSameModeMoreThanOnce())
                .filter(mode -> mode.getTargets().canChoose(this.playerId, option, game))
                .collect(Collectors.toList());
        if (availableModes.isEmpty()) {
            // all modes selected, nothing to do here
            return;
        }

        // continue to adding more modes
        for (Mode mode : availableModes) {
            Ability newOption = option.copy();
            newOption.getModes().addSelectedMode(mode.getId());
            newOption.getModes().setActiveMode(mode);

            // fill each mode with completed targets
            List<Ability> withTargetsFilled = new ArrayList<>();
            if (newOption.getTargets().getNextUnchosen(game) != null) {
                // 1
                if (!newOption.getManaCosts().getVariableCosts().isEmpty()) {
                    // 1.1
                    addVariableXOptions(withTargetsFilled, newOption, 0, game);
                } else {
                    // 1.2
                    addTargetOptions(withTargetsFilled, newOption, 0, game);
                }
            } else if (newOption.getCosts().getTargets().getNextUnchosen(game) != null) {
                // 2
                addCostTargetOptions(withTargetsFilled, newOption, 0, game);
            } else {
                // 3
                withTargetsFilled.add(newOption);
            }

            // now we have added mode with combination of filled targets
            // add it recursively with additional modes
            for (Ability filled : withTargetsFilled) {
                addModeOptions(options, filled, game);
            }
        }
    }

    /**
     * AI related code
     */
    protected void addVariableXOptions(List<Ability> options, Ability option, int targetNum, Game game) {
        addTargetOptions(options, option, targetNum, game);
    }

    /**
     * AI related code, generate all possible usage use cases for activating ability (all possible targets combination)
     */
    protected void addTargetOptions(List<Ability> options, Ability option, int targetNum, Game game) {
        // TODO: target options calculated for triggered ability too, but do not used in real game
        if (targetNum >= option.getTargets().size()) {
            return;
        }

        // already selected for some reason (TODO: is it possible?)
        Target currentTarget = option.getTargets().get(targetNum);
        if (currentTarget.isChoiceSelected()) {
            return;
        }

        // analyse all possible use cases
        for (Target targetOption : currentTarget.getTargetOptions(this.playerId, option, game)) {
            // fill target
            Ability newOption = option.copy();
            if (targetOption instanceof TargetAmount) {
                for (UUID targetId : targetOption.getTargets()) {
                    int amount = targetOption.getTargetAmount(targetId);
                    newOption.getTargets().get(targetNum).addTarget(targetId, amount, newOption, game, true);
                }
            } else {
                for (UUID targetId : targetOption.getTargets()) {
                    newOption.getTargets().get(targetNum).addTarget(targetId, newOption, game, true);
                }
            }
            // don't forget about target's status (if it zero then must set skip choice too)
            newOption.getTargets().get(targetNum).setSkipChoice(targetOption.isSkipChoice());

            if (targetNum + 1 < option.getTargets().size()) {
                // fill more targets
                addTargetOptions(options, newOption, targetNum + 1, game);
            } else if (!option.getCosts().getTargets().isEmpty()) {
                // fill cost
                addCostTargetOptions(options, newOption, 0, game);
            } else {
                // all filled, ability ready with all targets and costs
                newOption.getModes().setPreselected(true);
                options.add(newOption);
            }
        }
    }

    /**
     * AI related code
     */
    private void addCostTargetOptions(List<Ability> options, Ability option, int targetNum, Game game) {
        for (UUID targetId : option.getCosts().getTargets().get(targetNum).possibleTargets(playerId, option, game)) {
            Ability newOption = option.copy();
            newOption.getCosts().getTargets().get(targetNum).addTarget(targetId, option, game, true);
            if (targetNum < option.getCosts().getTargets().size() - 1) {
                addCostTargetOptions(options, newOption, targetNum + 1, game);
            } else {
                newOption.getModes().setPreselected(true);
                options.add(newOption);
            }
        }
    }

    @Override
    public boolean isTestMode() {
        return isTestMode;
    }

    @Override
    public void setTestMode(boolean value) {
        this.isTestMode = value;
    }

    @Override
    public boolean isFastFailInTestMode() {
        return isFastFailInTestMode;
    }

    @Override
    public void setFastFailInTestMode(boolean value) {
        this.isFastFailInTestMode = value;
    }

    @Override
    public boolean isTopCardRevealed() {
        return topCardRevealed;
    }

    @Override
    public void setTopCardRevealed(boolean topCardRevealed) {
        this.topCardRevealed = topCardRevealed;
    }

    @Override
    public UserData getUserData() {
        return this.userData;
    }

    @Override
    public UserData getControllingPlayersUserData(Game game) {
        if (!isGameUnderControl()) {
            Player player = game.getPlayer(getTurnControlledBy());
            if (player.isHuman()) {
                return player.getUserData();
            }
        }
        return this.userData;
    }

    @Override
    public void setUserData(UserData userData) {
        this.userData = userData;
        getManaPool().setAutoPayment(userData.isManaPoolAutomatic());
        getManaPool().setAutoPaymentRestricted(userData.isManaPoolAutomaticRestricted());
    }

    @Override
    public void setAllowBadMoves(boolean allowBadMoves) {
        // do nothing
    }

    @Override
    public boolean canPayLifeCost(Ability ability) {
        if (!isLifeTotalCanChange()) {
            return false;
        }

        boolean canPay = true;
        for (PayLifeCostRestriction restriction : payLifeCostRestrictions) {
            switch (restriction) {
                case CAST_SPELLS:
                    canPay &= ability.getAbilityType() != AbilityType.SPELL;
                    break;
                case ACTIVATE_NON_MANA_ABILITIES:
                    canPay &= !ability.isNonManaActivatedAbility();
                    break;
                case ACTIVATE_MANA_ABILITIES:
                    canPay &= !ability.isManaActivatedAbility();
                    break;
            }
        }
        return canPay;
    }

    @Override
    public EnumSet<PayLifeCostRestriction> getPayLifeCostRestrictions() {
        return payLifeCostRestrictions;
    }


    @Override
    public void addPayLifeCostRestriction(PayLifeCostRestriction payLifeCostRestriction) {
        this.payLifeCostRestrictions.add(payLifeCostRestriction);
    }

    @Override
    public boolean canPaySacrificeCost(Permanent permanent, Ability source, UUID controllerId, Game game) {
        if (!permanent.canBeSacrificed()) {
            return false;
        }
        String sourceIdString = source.getId().toString();
        return !(game.replaceEvent(GameEvent.getEvent(GameEvent.EventType.PAY_SACRIFICE_COST, permanent.getId(), source, controllerId, sourceIdString, 1)));
    }

    @Override
    public boolean canLoseByZeroOrLessLife() {
        return loseByZeroOrLessLife;
    }

    @Override
    public void setLoseByZeroOrLessLife(boolean loseByZeroOrLessLife) {
        this.loseByZeroOrLessLife = loseByZeroOrLessLife;
    }

    @Override
    public int getStartingDeckSize() {
        return startingDeckSize;
    }

    @Override
    public void initStartingDeckSize() {
        this.startingDeckSize = getLibrary().size();
    }

    @Override
    public boolean canPlotFromTopOfLibrary() {
        return canPlotFromTopOfLibrary;
    }

    @Override
    public void setPlotFromTopOfLibrary(boolean canPlotFromTopOfLibrary) {
        this.canPlotFromTopOfLibrary = canPlotFromTopOfLibrary;
    }

    @Override
    public void setDrawsFromBottom(boolean drawsFromBottom) {
        this.drawsFromBottom = drawsFromBottom;
    }

    @Override
    public boolean isDrawsFromBottom() {
        return drawsFromBottom;
    }

    @Override
    public void setDrawsOnOpponentsTurn(boolean drawsOnOpponentsTurn) {
        this.drawsOnOpponentsTurn = drawsOnOpponentsTurn;
    }

    @Override
    public boolean isDrawsOnOpponentsTurn() {
        return drawsOnOpponentsTurn;
    }

    @Override
    public int getSpeed() {
        return speed;
    }

    @Override
    public void initSpeed(Game game) {
        if (speed > 0) {
            return;
        }
        speed = 1;
        game.getState().addDesignation(new Speed(), game, getId());
        game.informPlayers(this.getLogName() + "'s speed is now 1.");
    }

    @Override
    public void increaseSpeed(Game game) {
        if (speed < 4) {
            speed++;
            game.informPlayers(this.getLogName() + "'s speed has increased to " + speed);
        }
    }

    @Override
    public void decreaseSpeed(Game game) {
        if (speed > 1) {
            speed--;
            game.informPlayers(this.getLogName() + "'s speed has decreased to " + speed);
        }
    }

    @Override
    public boolean autoLoseGame() {
        return false;
    }

    @Override
    public void becomesActivePlayer() {
        this.passedAllTurns = false;
        this.passedUntilEndStepBeforeMyTurn = false;
        this.turns++;
    }

    @Override
    public int getTurns() {
        return turns;
    }

    @Override
    public int getStoredBookmark() {
        return storedBookmark;
    }

    @Override
    public void setStoredBookmark(int storedBookmark) {
        this.storedBookmark = storedBookmark;
    }

    @Override
    public synchronized void resetStoredBookmark(Game game) {
        // Only disables player undo; must not remove game bookmarks because outer engine actions may own newer local bookmarks (#6941)
        setStoredBookmark(-1);
    }

    @Override
    public boolean lookAtFaceDownCard(Card card, Game game, int abilitiesToActivate) {
        if (!game.getContinuousEffects().asThough(card.getId(),
                AsThoughEffectType.LOOK_AT_FACE_DOWN, null, this.getId(), game).isEmpty()) {
            // two modes: look at the card or do not look and activate other abilities
            String lookMessage = "Look at " + card.getIdName();
            String lookYes = "Yes, look at the card";
            String lookNo = "No, play/activate the card/ability";
            if (chooseUse(Outcome.Benefit, lookMessage, "", lookYes, lookNo, null, game)) {
                Cards cards = new CardsImpl(card);
                this.lookAtCards(getName() + " - " + card.getIdName() + " - "
                        + CardUtil.sdf.format(System.currentTimeMillis()), cards, game);
                return true;
            }
        }
        return false;
    }

    @Override
    public void setPriorityTimeLeft(int timeLeft) {
        priorityTimeLeft = timeLeft;
    }

    @Override
    public int getPriorityTimeLeft() {
        return priorityTimeLeft;
    }

    @Override
    public void setBufferTimeLeft(int timeLeft) {
        bufferTimeLeft = timeLeft;
    }

    @Override
    public int getBufferTimeLeft() {
        return bufferTimeLeft;
    }

    @Override
    public boolean hasQuit() {
        return quit;
    }

    @Override
    public boolean hasTimerTimeout() {
        return timerTimeout;
    }

    @Override
    public boolean hasIdleTimeout() {
        return idleTimeout;
    }

    @Override
    public void setReachedNextTurnAfterLeaving(boolean reachedNextTurnAfterLeaving) {
        this.reachedNextTurnAfterLeaving = reachedNextTurnAfterLeaving;
    }

    @Override
    public boolean hasReachedNextTurnAfterLeaving() {
        return reachedNextTurnAfterLeaving;
    }

    @Override
    public boolean canJoinTable(Table table
    ) {
        return !table.userIsBanned(name);
    }

    @Override
    public void addCommanderId(UUID commanderId
    ) {
        this.commandersIds.add(commanderId);
    }

    @Override
    public Set<UUID> getCommandersIds() {
        return this.commandersIds;
    }

    @Override
    public boolean moveCards(Card card, Zone toZone, Ability source, Game game) {
        return moveCards(card, toZone, source, game, false, false, false, null);
    }

    @Override
    public boolean moveCards(Card card, Zone toZone, Ability source, Game game, boolean tapped, boolean faceDown, boolean byOwner, List<UUID> appliedEffects) {
        Set<Card> cardList = new HashSet<>();
        if (card != null) {
            cardList.add(card);
        }
        return moveCards(cardList, toZone, source, game, tapped, faceDown, byOwner, appliedEffects);
    }

    @Override
    public boolean moveCards(Cards cards, Zone toZone, Ability source, Game game) {
        return moveCards(cards.getCards(game), toZone, source, game);
    }

    @Override
    public boolean moveCards(Set<? extends Card> cards, Zone toZone,
                             Ability source, Game game
    ) {
        return moveCards(cards, toZone, source, game, false, false, false, null);
    }

    @Override
    public boolean moveCards(Set<? extends Card> cards, Zone toZone, Ability source, Game game, boolean tapped, boolean faceDown, boolean byOwner, List<UUID> appliedEffects) {
        if (cards.isEmpty()) {
            return true;
        }
        Set<Card> successfulMovedCards = new LinkedHashSet<>();
        Zone fromZone = null;
        switch (toZone) {
            case GRAVEYARD:
                fromZone = game.getState().getZone(cards.iterator().next().getId());
                successfulMovedCards = moveCardsToGraveyardWithInfo(cards, source, game, fromZone);
                return !successfulMovedCards.isEmpty();
            case BATTLEFIELD: // new logic that does not yet add the permanents to battlefield while replacement effects are handled
                List<ZoneChangeInfo> infoList = new ArrayList<>();
                for (Card card : cards) {
                    fromZone = game.getState().getZone(card.getId());
                    ZoneChangeEvent event = new ZoneChangeEvent(card.getId(), source,
                            byOwner ? card.getOwnerId() : getId(), fromZone, Zone.BATTLEFIELD, appliedEffects);
                    infoList.add(new ZoneChangeInfo.Battlefield(event, faceDown, tapped, source));
                }
                infoList = ZonesHandler.moveCards(infoList, source, game);
                for (ZoneChangeInfo info : infoList) {
                    Permanent permanent = game.getPermanent(info.event.getTargetId());
                    if (permanent != null) {
                        successfulMovedCards.add(permanent);
                        if (!game.isSimulation()) {
                            Player eventPlayer = game.getPlayer(info.event.getPlayerId());
                            fromZone = info.event.getFromZone();
                            if (eventPlayer != null && fromZone != null) {
                                game.informPlayers(eventPlayer.getLogName() + " puts "
                                        + GameLog.getColoredObjectIdName(permanent) + " from "
                                        + fromZone.toString().toLowerCase(Locale.ENGLISH) + " onto the Battlefield"
                                        + CardUtil.getSourceLogName(game, source, permanent.getId()));
                            }
                        }
                    }
                }
                game.applyEffects(); // without LKI reset
                break;
            case HAND:
                for (Card card : cards) {
                    fromZone = game.getState().getZone(card.getId());
                    boolean hideCard = fromZone == Zone.LIBRARY
                            || (card.isFaceDown(game)
                            && fromZone != Zone.STACK
                            && fromZone != Zone.BATTLEFIELD);
                    if (moveCardToHandWithInfo(card, source, game, !hideCard)) {
                        successfulMovedCards.add(card);
                    }
                }
                break;
            case EXILED:
                for (Card card : cards) {
                    // 708.9.
                    // If a face-down permanent or a face-down component of a merged permanent moves from the
                    // battlefield to any other zone, its owner must reveal it to all players as they move it.
                    // If a face-down spell moves from the stack to any zone other than the battlefield,
                    // its owner must reveal it to all players as they move it. If a player leaves the game,
                    // all face-down permanents, face-down components of merged permanents, and face-down spells
                    // owned by that player must be revealed to all players. At the end of each game, all
                    // face-down permanents, face-down components of merged permanents, and face-down spells must
                    // be revealed to all players.

                    // force to show face down name in logs
                    // TODO: replace it to real reveal code somehow?
                    fromZone = game.getState().getZone(card.getId());
                    boolean withName = (fromZone == Zone.BATTLEFIELD
                            || fromZone == Zone.STACK)
                            || !card.isFaceDown(game);

                    if (moveCardToExileWithInfo(card, null, "", source, game, fromZone, withName)) {
                        successfulMovedCards.add(card);
                    }
                }
                break;
            case LIBRARY:
                for (Card card : cards) {
                    if (card instanceof Spell) {
                        fromZone = game.getState().getZone(((Spell) card).getSourceId());
                    } else {
                        fromZone = game.getState().getZone(card.getId());
                    }
                    boolean hideCard = fromZone == Zone.HAND || fromZone == Zone.LIBRARY;
                    if (moveCardToLibraryWithInfo(card, source, game, fromZone, true, !hideCard)) {
                        successfulMovedCards.add(card);
                    }
                }
                break;
            case COMMAND:
                for (Card card : cards) {
                    fromZone = game.getState().getZone(card.getId());
                    if (moveCardToCommandWithInfo(card, source, game, fromZone)) {
                        successfulMovedCards.add(card);
                    }
                }
                break;
            case OUTSIDE:
                for (Card card : cards) {
                    if (card instanceof Permanent) {
                        game.getBattlefield().removePermanent(card.getId());
                        ZoneChangeEvent event = new ZoneChangeEvent((Permanent) card, source,
                                byOwner ? card.getOwnerId() : getId(), Zone.BATTLEFIELD, Zone.OUTSIDE, appliedEffects);
                        game.fireEvent(event);
                    }
                }
                break;
            default:
                throw new UnsupportedOperationException("to Zone" + toZone + " not supported yet");
        }
        return !successfulMovedCards.isEmpty();
    }

    @Override
    public boolean moveCardsToExile(Card card, Ability source, Game game, boolean withName, UUID exileId, String exileZoneName) {
        Set<Card> cards = new HashSet<>();
        if (card != null) {
            cards.add(card);
        }
        return moveCardsToExile(cards, source, game, withName, exileId, exileZoneName);
    }

    @Override
    public boolean moveCardsToExile(Set<? extends Card> cards, Ability source, Game game, boolean withName, UUID exileId, String exileZoneName) {
        if (cards.isEmpty()) {
            return true;
        }
        boolean result = false;
        for (Card card : cards) {
            Zone fromZone = game.getState().getZone(card.getId());
            result |= moveCardToExileWithInfo(card, exileId, exileZoneName, source, game, fromZone, withName);
        }
        return result;
    }

    @Override
    public boolean moveCardsToHandWithInfo(Cards cards, Ability source, Game game, boolean withName) {
        Player player = this;
        for (Card card : cards.getCards(game)) {
            player.moveCardToHandWithInfo(card, source, game, withName);
        }
        return true;
    }

    @Override
    public boolean moveCardToHandWithInfo(Card card, Ability source, Game game, boolean withName) {
        boolean result = false;
        Zone fromZone = game.getState().getZone(card.getId());
        if (fromZone == Zone.BATTLEFIELD && !(card instanceof Permanent)) {
            card = game.getPermanent(card.getId());
        }
        if (card.moveToZone(Zone.HAND, source, game, false)) {
            if (card instanceof PermanentCard && game.getCard(card.getId()) != null) {
                card = game.getCard(card.getId());
            }
            if (!game.isSimulation()) {
                game.informPlayers(getLogName() + " puts "
                        + (withName ? card.getLogName() : (card.isFaceDown(game) ? "a face down card" : "a card"))
                        + " from " + fromZone.toString().toLowerCase(Locale.ENGLISH) + ' '
                        + (card.isOwnedBy(this.getId()) ? "into their hand" : "into its owner's hand"
                        + CardUtil.getSourceLogName(game, source, card.getId()))
                );
            }
            result = true;
        }
        return result;
    }

    @Override
    public Set<Card> moveCardsToGraveyardWithInfo(Set<? extends Card> allCards, Ability source, Game game, Zone fromZone) {
        Set<Card> movedCards = new LinkedHashSet<>();
        while (!allCards.isEmpty()) {
            // identify cards from one owner
            Cards cards = new CardsImpl();
            UUID ownerId = null;
            for (Iterator<? extends Card> it = allCards.iterator(); it.hasNext(); ) {
                Card card = it.next();
                if (cards.isEmpty()) {
                    ownerId = card.getOwnerId();
                }
                if (card.isOwnedBy(ownerId)) {
                    it.remove();
                    cards.add(card);
                }
            }
            // move cards to graveyard in order the owner decides
            if (!cards.isEmpty()) {
                Player choosingPlayer = this;
                if (!Objects.equals(ownerId, this.getId())) {
                    choosingPlayer = game.getPlayer(ownerId);
                }
                if (choosingPlayer == null) {
                    continue;
                }
                boolean chooseOrder = false;
                if (userData.askMoveToGraveOrder() && (cards.size() > 1)) {
                    chooseOrder = choosingPlayer.chooseUse(Outcome.Neutral,
                            "Choose the order in which the cards go to the graveyard?", source, game);
                }
                if (chooseOrder) {
                    TargetCard target = new TargetCard(fromZone,
                            new FilterCard("card to put on the top of your graveyard (last one chosen will be topmost)"));
                    target.setRequired(true);
                    while (choosingPlayer.canRespond() && cards.size() > 1) {
                        choosingPlayer.chooseTarget(Outcome.Neutral, cards, target, source, game);
                        UUID targetObjectId = target.getFirstTarget();
                        Card card = cards.get(targetObjectId, game);
                        cards.remove(targetObjectId);
                        if (card != null) {
                            fromZone = game.getState().getZone(card.getId());
                            if (choosingPlayer.moveCardToGraveyardWithInfo(card, source, game, fromZone)) {
                                movedCards.add(card);
                            }
                        }
                        target.clearChosen();
                    }
                    if (cards.size() == 1) {
                        Card card = cards.getCards(game).iterator().next();
                        if (card != null && choosingPlayer.moveCardToGraveyardWithInfo(card, source, game, fromZone)) {
                            movedCards.add(card);
                        }
                    }
                } else {
                    for (Card card : cards.getCards(game)) {
                        if (choosingPlayer.moveCardToGraveyardWithInfo(card, source, game, fromZone)) {
                            movedCards.add(card);
                        }
                    }
                }
            }
        }
        return movedCards;
    }

    @Override
    public boolean moveCardToGraveyardWithInfo(Card card, Ability source, Game game, Zone fromZone) {
        if (card == null) {
            return false;
        }
        boolean result = false;
        if (card.moveToZone(Zone.GRAVEYARD, source, game, false)) {
            if (!game.isSimulation()) {
                if (card instanceof PermanentCard && game.getCard(card.getId()) != null) {
                    card = game.getCard(card.getId());
                }
                StringBuilder sb = new StringBuilder(this.getLogName())
                        .append(" puts ").append(card.getLogName()).append(' ').append(card.isCopy() ? "(Copy) " : "")
                        .append(fromZone != null ? "from " + fromZone.toString().toLowerCase(Locale.ENGLISH) + ' ' : "");
                if (card.isOwnedBy(getId())) {
                    sb.append("into their graveyard");
                } else {
                    sb.append("it into its owner's graveyard");
                }
                sb.append(CardUtil.getSourceLogName(game, source, card.getId()));
                game.informPlayers(sb.toString());
            }
            result = true;
        }
        return result;
    }

    @Override
    public boolean moveCardToLibraryWithInfo(Card card, Ability source, Game game, Zone fromZone, boolean toTop, boolean withName) {
        if (card == null) {
            return false;
        }
        boolean result = false;
        if (card.moveToZone(Zone.LIBRARY, source, game, toTop)) {
            if (!game.isSimulation()) {
                if (card instanceof PermanentCard && game.getCard(card.getId()) != null) {
                    card = game.getCard(card.getId());
                }
                StringBuilder sb = new StringBuilder(this.getLogName())
                        .append(" puts ").append(withName ? card.getLogName() : "a card").append(' ');
                if (fromZone != null) {
                    sb.append("from ").append(fromZone.toString().toLowerCase(Locale.ENGLISH)).append(' ');
                }
                sb.append("to the ").append(toTop ? "top" : "bottom");
                if (card.isOwnedBy(getId())) {
                    sb.append(" of their library");
                } else {
                    Player player = game.getPlayer(card.getOwnerId());
                    if (player != null) {
                        sb.append(" of ").append(player.getLogName()).append("'s library");
                    }
                }
                sb.append(CardUtil.getSourceLogName(game, source, card.getId()));
                game.informPlayers(sb.toString());
            }
            result = true;
        }
        return result;
    }

    @Override
    public boolean moveCardToCommandWithInfo(Card card, Ability source, Game game, Zone fromZone) {
        if (card == null) {
            return false;
        }
        boolean result = false;
        if (card.moveToZone(Zone.COMMAND, source, game, true)) {
            if (!game.isSimulation()) {
                if (card instanceof PermanentCard && game.getCard(card.getId()) != null) {
                    card = game.getCard(card.getId());
                }
                StringBuilder sb = new StringBuilder(this.getLogName())
                        .append(" puts ").append(card.getLogName()).append(' ');
                if (fromZone != null) {
                    sb.append("from ").append(fromZone.toString().toLowerCase(Locale.ENGLISH)).append(' ');
                }
                if (card.isOwnedBy(getId())) {
                    sb.append(" to their command zone");
                } else {
                    Player player = game.getPlayer(card.getOwnerId());
                    if (player != null) {
                        sb.append(" to ").append(player.getLogName()).append("'s command zone");
                    }
                }
                sb.append(CardUtil.getSourceLogName(game, source, card.getId()));
                game.informPlayers(sb.toString());
            }
            result = true;
        }
        return result;
    }

    @Override
    public boolean moveCardToExileWithInfo(Card card, UUID exileId, String exileName, Ability source, Game game, Zone fromZone, boolean withName) {
        if (card == null) {
            return false;
        }
        boolean result = false;
        if (card.moveToExile(exileId, exileName, source, game)) {
            if (card instanceof Permanent)
                ((Permanent) card).getMutateObjects().stream()
                        .map(game::getCard)
                        .filter(Objects::nonNull)
                        .forEach(c -> c.moveToExile(exileId, exileName, source, game));
            if (!game.isSimulation()) {
                Card cardToMove = card;
                if (cardToMove instanceof PermanentCard) {
                    // in case it's face down or name was changed by copying from other permanent
                    Card basicCard = game.getCard(cardToMove.getMainCard().getId());
                    if (basicCard != null) {
                        cardToMove = basicCard;
                    }
                } else if (cardToMove instanceof Spell) {
                    final Spell spell = (Spell) cardToMove;
                    if (spell.isCopy()) {
                        // copied spell, only remove from stack
                        game.getStack().remove(spell, game);
                    } else {
                        cardToMove = spell.getMainCard();
                    }
                }
                if (Zone.EXILED.equals(game.getState().getZone(cardToMove.getId()))) { // only if target zone was not replaced
                    String visibleName;
                    if (withName && !(cardToMove instanceof PermanentToken)) {
                        // warning, withName param used to forced name show of the face down card (see 708.9.)
                        if (cardToMove.getName().isEmpty()) {
                            throw new IllegalStateException("Wrong code usage: method must find real card name, but found nothing", new Throwable());
                        }
                        visibleName = cardToMove.getLogName() + (cardToMove.isCopy() ? " (Copy)" : "");
                    } else {
                        visibleName = "a " + GameLog.getNeutralObjectIdName(EmptyNames.FACE_DOWN_CARD.getObjectName(), cardToMove.getId());
                    }
                    game.informPlayers(this.getLogName() + " moves " + visibleName
                            + (fromZone != null ? " from " + fromZone.toString().toLowerCase(Locale.ENGLISH) : "")
                            + " to the exile zone" + CardUtil.getSourceLogName(game, source, cardToMove.getId()));
                }

            }
            result = true;
        }
        return result;
    }

    @Override
    public Cards millCards(int toMill, Ability source, Game game) {
        if (toMill < 1) {
            return new CardsImpl();
        }
        GameEvent event = GameEvent.getEvent(GameEvent.EventType.MILL_CARDS, getId(), source, getId(), toMill);
        if (game.replaceEvent(event) || event.getAmount() < 1) {
            return new CardsImpl();
        }
        Cards cards = new CardsImpl(this.getLibrary().getTopCards(game, event.getAmount()));
        this.moveCards(cards, Zone.GRAVEYARD, source, game);
        for (Card card : cards.getCards(game)) {
            MilledCardEvent milledEvent = new MilledCardEvent(card, getId(), source);
            game.fireEvent(milledEvent);
            game.getState().addSimultaneousMilledCardToBatch(milledEvent, game);
        }
        return cards;
    }

    @Override
    public boolean hasOpponent(UUID playerToCheckId, Game game) {
        return !this.getId().equals(playerToCheckId)
                && game.isOpponent(this, playerToCheckId)
                && hasPlayerInRange(playerToCheckId);
    }

    @Override
    public void cleanUpOnMatchEnd() {

    }

    @Override
    public boolean getPassedAllTurns() {
        return passedAllTurns;
    }

    @Override
    public boolean getPassedUntilNextMain() {
        return passedUntilNextMain;
    }

    @Override
    public boolean getPassedUntilEndOfTurn() {
        return passedUntilEndOfTurn;
    }

    @Override
    public boolean getPassedTurn() {
        return passedTurn;
    }

    @Override
    public boolean getPassedUntilStackResolved() {
        return passedUntilStackResolved;
    }

    @Override
    public boolean getPassedUntilEndStepBeforeMyTurn() {
        return passedUntilEndStepBeforeMyTurn;
    }

    @Override
    public AbilityType getJustActivatedType() {
        return justActivatedType;
    }

    @Override
    public void setJustActivatedType(AbilityType justActivatedType
    ) {
        this.justActivatedType = justActivatedType;
    }

    @Override
    public void revokePermissionToSeeHandCards() {
        usersAllowedToSeeHandCards.clear();
    }

    @Override
    public void addPermissionToShowHandCards(UUID watcherUserId
    ) {
        usersAllowedToSeeHandCards.add(watcherUserId);
    }

    @Override
    public boolean isPlayerAllowedToRequestHand(UUID gameId, UUID requesterPlayerId) {
        return userData.isAllowRequestHandToPlayer(gameId, requesterPlayerId);
    }

    @Override
    public void addPlayerToRequestedHandList(UUID gameId, UUID requesterPlayerId) {
        userData.addPlayerToRequestedHandList(gameId, requesterPlayerId);
    }

    @Override
    public boolean hasUserPermissionToSeeHand(UUID userId
    ) {
        return usersAllowedToSeeHandCards.contains(userId);
    }

    @Override
    public Set<UUID> getUsersAllowedToSeeHandCards() {
        return usersAllowedToSeeHandCards;
    }

    @Override
    public void setMatchPlayer(MatchPlayer matchPlayer
    ) {
        this.matchPlayer = matchPlayer;
    }

    @Override
    public MatchPlayer getMatchPlayer() {
        return matchPlayer;
    }

    @Override
    public void abortReset() {
        abort = false;
    }

    @Override
    public void signalPlayerConcede(boolean stopCurrentChooseDialog) {
    }

    @Override
    public void signalPlayerCheat() {
    }

    @Override
    public boolean scry(int value, Ability source, Game game) {
        GameEvent event = new GameEvent(GameEvent.EventType.SCRY, getId(), source, getId(), value, true);
        if (game.replaceEvent(event)) {
            return false;
        }
        // 701.22b If a player is instructed to scry 0, no scry event occurs.
        // Abilities that trigger whenever a player scries won't trigger.
        if (event.getAmount() < 1) {
            return false;
        }
        game.informPlayers(getLogName() + " scries " + event.getAmount() + CardUtil.getSourceLogName(game, source));
        Cards cards = new CardsImpl();
        cards.addAllCards(getLibrary().getTopCards(game, event.getAmount()));
        if (!cards.isEmpty()) {
            TargetCard target = new TargetCard(0, cards.size(), Zone.LIBRARY,
                    new FilterCard("card" + (cards.size() == 1 ? "" : "s")
                            + " to PUT on the BOTTOM of your library (Scry)"));
            chooseTarget(Outcome.Benefit, cards, target, source, game);
            putCardsOnBottomOfLibrary(new CardsImpl(target.getTargets()), game, source, true);
            if (!target.getTargets().isEmpty()) {
                game.fireEvent(GameEvent.getEvent(
                        GameEvent.EventType.SCRY_TO_BOTTOM, getId(),
                        source, getId(), target.getTargets().size()
                ));
            }
            cards.removeIf(target.getTargets()::contains);
            putCardsOnTopOfLibrary(cards, game, source, true);
        }
        game.fireEvent(new GameEvent(GameEvent.EventType.SCRIED, getId(), source, getId(), event.getAmount(), true));
        return true;
    }

    @Override
    public SurveilResult doSurveil(int value, Ability source, Game game) {
        GameEvent event = new GameEvent(GameEvent.EventType.SURVEIL, getId(), source, getId(), value, true);
        if (game.replaceEvent(event) || event.getAmount() < 1) {
            return SurveilResult.noSurveil();
        }
        game.informPlayers(getLogName() + " surveils " + event.getAmount() + CardUtil.getSourceLogName(game, source));
        Cards cards = new CardsImpl();
        cards.addAllCards(getLibrary().getTopCards(game, event.getAmount()));
        Cards cardsPutInGraveyard = new CardsImpl();
        Cards cardsPutOnTop = new CardsImpl();
        if (!cards.isEmpty()) {
            TargetCard target = new TargetCard(0, cards.size(), Zone.LIBRARY,
                    new FilterCard("card" + (cards.size() == 1 ? "" : "s")
                            + " to PUT into your GRAVEYARD (Surveil)"));
            chooseTarget(Outcome.Benefit, cards, target, source, game);
            Cards cardsToMove = new CardsImpl(target.getTargets());
            if (!cardsToMove.isEmpty()) {
                Set<Card> movedCards = moveCardsToGraveyardWithInfo(cardsToMove.getCards(game), source, game, Zone.LIBRARY);
                cardsPutInGraveyard.addAllCards(movedCards);
            }
            cards.removeIf(target.getTargets()::contains);
            putCardsOnTopOfLibrary(cards, game, source, true);
            cardsPutOnTop.addAll(cards);
        }
        game.fireEvent(new SurveilledEvent(getId(), source, event.getAmount(), cardsPutInGraveyard.getCards(game)));
        return SurveilResult.surveil(cardsPutInGraveyard, cardsPutOnTop);
    }

    @Override
    public boolean addTargets(Ability ability, Game game
    ) {
        // only used for TestPlayer to preSet Targets
        return true;
    }

    @Override
    public boolean hasDesignation(DesignationType designationName) {
        for (Designation designation : designations) {
            if (designation.getDesignationType().equals(designationName)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void addDesignation(Designation designation) {
        if (!designation.isUnique() || !this.hasDesignation(designation.getDesignationType())) {
            designations.add(designation);
        }
    }

    @Override
    public List<Designation> getDesignations() {
        return designations;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        Player obj = (Player) o;
        if (this.getId() == null || obj.getId() == null) {
            return false;
        }

        return this.getId().equals(obj.getId());
    }

    @Override
    public int hashCode() {
        int hash = 7;
        hash = 89 * hash + Objects.hashCode(this.playerId);
        return hash;
    }

    @Override
    public void addPhyrexianToColors(FilterMana colors) {
        if (phyrexianColors == null) {
            phyrexianColors = colors.copy();
        } else {
            if (colors.isWhite()) {
                this.phyrexianColors.setWhite(true);
            }
            if (colors.isBlue()) {
                this.phyrexianColors.setBlue(true);
            }
            if (colors.isBlack()) {
                this.phyrexianColors.setBlack(true);
            }
            if (colors.isRed()) {
                this.phyrexianColors.setRed(true);
            }
            if (colors.isGreen()) {
                this.phyrexianColors.setGreen(true);
            }
        }
    }

    @Override
    public FilterMana getPhyrexianColors() {
        return this.phyrexianColors;
    }

    @Override
    public Permanent getRingBearer(Game game) {
        return game.getBattlefield()
                .getActivePermanents(
                        StaticFilters.FILTER_CONTROLLED_RINGBEARER,
                        getId(), null, game)
                .stream()
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    // 701.52a Certain spells and abilities have the text “the Ring tempts you.” Each time the Ring tempts
    // you, choose a creature you control. That creature becomes your Ring-bearer until another
    // creature becomes your Ring-bearer or another player gains control of it.
    @Override
    public void chooseRingBearer(Game game) {
        Permanent currentBearer = getRingBearer(game);
        UUID currentBearerId = currentBearer == null ? null : currentBearer.getId();

        List<UUID> ids = game.getBattlefield()
                .getActivePermanents(StaticFilters.FILTER_CONTROLLED_CREATURE, getId(), null, game)
                .stream()
                .filter(Objects::nonNull)
                .map(p -> p.getId())
                .collect(Collectors.toList());

        if (ids.isEmpty()) {
            game.informPlayers(getLogName() + " has no creature to be Ring-bearer.");
            return;
        }

        // There should always be a creature at the end.
        UUID newBearerId;
        if (ids.size() == 1) {
            // Only one creature, it will be the Ring-bearer.
            // The player does not have to make any choice.
            newBearerId = ids.get(0);
        } else {
            // Multiple possible Ring-bearer.
            // Asking first if the player wants to change Ring-bearer.
            boolean mustChoose = currentBearer == null || !(currentBearer.isCreature(game));
            boolean choosing = mustChoose;
            if (!mustChoose) {
                choosing = chooseUse(Outcome.Neutral, "Choose a new Ring-bearer?", null, game);
            }

            if (choosing) {
                TargetPermanent target = new TargetControlledCreaturePermanent();
                target.withNotTarget(true);
                target.withChooseHint("to be your Ring-bearer");
                target.choose(Outcome.Neutral, getId(), null, null, game);
                newBearerId = target.getFirstTarget();
            } else {
                newBearerId = currentBearerId;
            }
        }

        if (currentBearerId != null && Objects.equals(currentBearerId, newBearerId)) {
            // Oracle Ruling for Call of the Ring
            //
            // If the creature you choose as your Ring-bearer was already your Ring-bearer,
            // that still counts as choosing that creature as your Ring-bearer for the purpose
            // f abilities that trigger "whenever you choose a creature as your Ring-bearer"
            // or abilities that care about which creature was chosen as your Ring-bearer.
            // (2023-06-16)
            game.informPlayers(getLogName() + " did not choose a new Ring-bearer. " +
                    "It is still " + (currentBearer == null ? "" : currentBearer.getLogName()) + ".");
            game.fireEvent(GameEvent.getEvent(GameEvent.EventType.RING_BEARER_CHOSEN, currentBearerId, null, getId()));
        } else {
            Permanent ringBearer = game.getPermanent(newBearerId);
            if (ringBearer != null) {
                // The setRingBearer method is taking care of removing
                // the status from the current ring bearer, if existing.
                ringBearer.setRingBearer(game, true);

                game.informPlayers(getLogName() + " has chosen " + ringBearer.getLogName() + " as Ring-bearer.");
                game.fireEvent(GameEvent.getEvent(GameEvent.EventType.RING_BEARER_CHOSEN, newBearerId, null, getId()));
            }
        }
    }

    @Override
    public ActivatedAbility chooseLandOrSpellAbility(Card card, Game game, boolean noMana) {
        return card.getSpellAbility();
    }

    @Override
    public SpellAbility chooseAbilityForCast(Card card, Game game, boolean noMana) {
        return card.getSpellAbility();
    }

    @Override
    public String toString() {
        return getName() + " (" + super.getClass().getSimpleName() + ")";
    }

    @Override
    public Player getRealPlayer() {
        return this;
    }
}
