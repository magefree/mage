package mage.abilities.effects.common;

import mage.MageObject;
import mage.ObjectColor;
import mage.abilities.Ability;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.Mode;
import mage.abilities.common.delayed.AtTheBeginOfNextEndStepDelayedTriggeredAbility;
import mage.abilities.common.delayed.AtTheBeginOfNextUpkeepDelayedTriggeredAbility;
import mage.abilities.common.delayed.AtTheEndOfCombatDelayedTriggeredAbility;
import mage.abilities.effects.ContinuousEffect;
import mage.abilities.effects.Effect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.HasteAbility;
import mage.cards.Card;
import mage.constants.*;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.permanent.token.Token;
import mage.target.targetpointer.FixedTargets;
import mage.util.CardUtil;
import mage.util.functions.CopyApplier;
import mage.util.functions.CopyTokenFunction;
import mage.util.functions.EmptyCopyApplier;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author LevelX2
 */
public class CreateTokenCopyTargetEffect extends OneShotEffect {

    @FunctionalInterface
    public interface PermanentModifier {
        void apply(Token token);
    }

    private final Set<Class<? extends Ability>> abilityClazzesToRemove;
    private final List<Permanent> addedTokenPermanents;
    private final List<Ability> additionalAbilities;
    private final CardType additionalCardType;
    private final List<SubType> additionalSubTypes = new ArrayList<>();
    private final Set<UUID> attackedDefenders;
    private UUID attachedTo = null;
    private final boolean attacking;
    private boolean becomesArtifact;
    private ObjectColor onlyColor;
    private ObjectColor extraColor;
    private CounterType counter;
    private final boolean gainsFlying;
    private boolean hasHaste;
    private Duration gainsHasteDuration = null;
    private boolean isntLegendary = false;
    private int number;
    private int numberOfCounters;
    private SubType onlySubType;
    private final UUID playerId;
    private final boolean tapped;
    private Permanent savedPermanent = null;
    private int startingLoyalty = -1;
    private int tokenPower;
    private int tokenToughness;
    private boolean useLKI = false;
    private PermanentModifier permanentModifier = null;

    // TODO: These constructors are a mess. Copy effects need to be reworked altogether, hopefully clean it up then.

    public CreateTokenCopyTargetEffect(boolean useLKI) {
        this();
        this.useLKI = useLKI;
    }

    public CreateTokenCopyTargetEffect() {
        this((UUID) null);
    }

    public CreateTokenCopyTargetEffect(CounterType counter, int numberOfCounters) {
        this((UUID) null);
        this.counter = counter;
        this.numberOfCounters = numberOfCounters;
    }

    public CreateTokenCopyTargetEffect(UUID playerId) {
        this(playerId, null, false);
    }

    public CreateTokenCopyTargetEffect(UUID playerId, CardType additionalCardType, boolean hasHaste) {
        this(playerId, additionalCardType, hasHaste, 1);
    }

    public CreateTokenCopyTargetEffect(UUID playerId, CardType additionalCardType, boolean hasHaste, int number) {
        this(playerId, additionalCardType, hasHaste, number, false, false);
    }

    /**
     * @param playerId           null the token is controlled/owned by the controller of
     *                           the source ability
     * @param additionalCardType the token gains this card type in addition
     * @param hasHaste           the token has haste as part of the copy ("except it has haste"),
     *                           for "that token gains haste" use setGainsHaste
     * @param number             number of tokens to put into play
     * @param tapped
     * @param attacking
     */
    public CreateTokenCopyTargetEffect(UUID playerId, CardType additionalCardType, boolean hasHaste, int number, boolean tapped, boolean attacking) {
        this(playerId, additionalCardType, hasHaste, number, tapped, attacking, null);
    }

    public CreateTokenCopyTargetEffect(UUID playerId, CardType additionalCardType, boolean hasHaste, int number, boolean tapped, boolean attacking, Set<UUID> attackedDefenders) {
        this(playerId, additionalCardType, hasHaste, number, tapped, attacking, attackedDefenders, Integer.MIN_VALUE, Integer.MIN_VALUE, false);
    }

    public CreateTokenCopyTargetEffect(UUID playerId, CardType additionalCardType, boolean hasHaste, int number, boolean tapped, boolean attacking, Set<UUID> attackedDefenders, int power, int toughness, boolean gainsFlying) {
        super(Outcome.PutCreatureInPlay);
        this.playerId = playerId;
        this.additionalCardType = additionalCardType;
        this.hasHaste = hasHaste;
        this.addedTokenPermanents = new ArrayList<>();
        this.number = number;
        this.tapped = tapped;
        this.attacking = attacking;
        this.attackedDefenders = attackedDefenders;
        this.tokenPower = power;
        this.tokenToughness = toughness;
        this.gainsFlying = gainsFlying;

        this.abilityClazzesToRemove = new HashSet<>();
        this.additionalAbilities = new ArrayList<>();
    }

    protected CreateTokenCopyTargetEffect(final CreateTokenCopyTargetEffect effect) {
        super(effect);

        // TODO: need resarch, miss deep copy and possible data leak/modification between game states
        // - abilityClazzesToRemove
        // - addedTokenPermanents
        // - additionalAbilities
        // - savedPermanent
        // - permanentModifier
        this.abilityClazzesToRemove = new HashSet<>(effect.abilityClazzesToRemove);
        this.addedTokenPermanents = new ArrayList<>(effect.addedTokenPermanents);
        this.additionalAbilities = new ArrayList<>(effect.additionalAbilities);
        this.additionalCardType = effect.additionalCardType;
        this.additionalSubTypes.addAll(effect.additionalSubTypes);
        this.attackedDefenders = CardUtil.deepCopyObject(effect.attackedDefenders);
        this.attachedTo = effect.attachedTo;
        this.attacking = effect.attacking;
        this.becomesArtifact = effect.becomesArtifact;
        this.onlyColor = effect.onlyColor;
        this.extraColor = effect.extraColor;
        this.counter = effect.counter;
        this.gainsFlying = effect.gainsFlying;
        this.hasHaste = effect.hasHaste;
        this.gainsHasteDuration = effect.gainsHasteDuration;
        this.isntLegendary = effect.isntLegendary;
        this.number = effect.number;
        this.numberOfCounters = effect.numberOfCounters;
        this.onlySubType = effect.onlySubType;
        this.playerId = effect.playerId;
        this.savedPermanent = effect.savedPermanent;
        this.startingLoyalty = effect.startingLoyalty;
        this.tapped = effect.tapped;
        this.tokenPower = effect.tokenPower;
        this.tokenToughness = effect.tokenToughness;
        this.useLKI = effect.useLKI;
        this.permanentModifier = effect.permanentModifier;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        List<Permanent> targetList = new ArrayList<>();
        List<Token> creationList = new ArrayList<>();
        if (savedPermanent != null) {
            targetList.add(savedPermanent);
        } else if (useLKI) {
            targetList.add(getTargetPointer().getFirstTargetPermanentOrLKI(game, source));
        } else {
            targetList = getTargetPointer().getTargets(game, source).stream().map(game::getPermanentOrLKIBattlefield).collect(Collectors.toList());
        }
        for (Permanent permanent: targetList) {
            // can target card or permanent
            Card copyFrom;
            CopyApplier applier = null;
            if (permanent != null) {
                // handle copies of copies
                Permanent copyFromPermanent = permanent;
                for (ContinuousEffect effect : game.getState().getContinuousEffects().getLayeredEffects(game)) {
                    if (effect instanceof CopyEffect) {
                        CopyEffect copyEffect = (CopyEffect) effect;
                        // there is another copy effect that our targetPermanent copies stats from
                        if (copyEffect.getSourceId().equals(permanent.getId())) {
                            MageObject object = ((CopyEffect) effect).getTarget();
                            if (object instanceof Permanent) {
                                copyFromPermanent = (Permanent) object;
                                if (copyEffect.getApplier() != null) {
                                    applier = copyEffect.getApplier();
                                }
                            }
                        }
                    }
                }
                // check if permanent was copying, but copy effect is no longer active
                if (applier == null) {
                    if (permanent.isCopy() && permanent.getCopyFrom() instanceof Permanent) {
                        copyFromPermanent = (Permanent) permanent.getCopyFrom();
                    }
                    applier = new EmptyCopyApplier();
                }
                copyFrom = copyFromPermanent;
            } else {
                copyFrom = game.getCard(getTargetPointer().getFirst(game, source));
                applier = new EmptyCopyApplier();
            }

            if (copyFrom == null) {
                continue;
            }

            // create token and modify all attributes permanently (without game usage)
            Token token = CopyTokenFunction.createTokenCopy(copyFrom, game); // needed so that entersBattlefield triggered abilities see the attributes (e.g. Master Biomancer)
            applier.apply(game, token, source, copyFrom.getId());
            // the active face should have the modified attributes
            if (token.isEntersTransformed()) {
                applyAdditionsToToken(token.getBackFace());
            } else {
                applyAdditionsToToken(token);
            }
            creationList.add(token);
        }
        if (!creationList.isEmpty()) {
            Token firstToken = creationList.get(0);
            firstToken.putOntoBattlefield(number, game, source, playerId == null ? source.getControllerId() : playerId, tapped, attacking, attackedDefenders, attachedTo, true, creationList);
            List<Permanent> createdPermanents = new ArrayList<>();
            for (UUID tokenId : firstToken.getLastAddedTokenIds()) { // by cards like Doubling Season multiple tokens can be added to the battlefield
                Permanent tokenPermanent = game.getPermanent(tokenId);
                if (tokenPermanent != null) {
                    addedTokenPermanents.add(tokenPermanent);
                    createdPermanents.add(tokenPermanent);
                    // TODO: Workaround to add counters to all created tokens, necessary for correct interactions with cards like Chatterfang, Squirrel General and Ochre Jelly / Printlifter Ooze. See #10786
                    if (counter != null && numberOfCounters > 0) {
                        tokenPermanent.addCounters(counter.createInstance(numberOfCounters), source.getControllerId(), source, game);
                    }
                }
            }
            if (gainsHasteDuration != null && !createdPermanents.isEmpty()) {
                game.addEffect(new GainAbilityTargetEffect(HasteAbility.getInstance(), gainsHasteDuration)
                        .setTargetPointer(new FixedTargets(createdPermanents, game)), source);
            }
        }
        return true;
    }

    private void applyAdditionsToToken(Token token) {
        if (becomesArtifact) {
            token.addCardType(CardType.ARTIFACT);
        }
        if (isntLegendary) {
            token.removeSuperType(SuperType.LEGENDARY);
        }

        if (startingLoyalty != -1) {
            token.setStartingLoyalty(startingLoyalty);
        }
        if (additionalCardType != null) {
            token.addCardType(additionalCardType);
        }
        if (hasHaste) {
            token.addAbility(HasteAbility.getInstance());
        }
        if (gainsFlying) {
            token.addAbility(FlyingAbility.getInstance());
        }
        if (tokenPower != Integer.MIN_VALUE) {
            token.removePTCDA();
            token.setPower(tokenPower);
        }
        if (tokenToughness != Integer.MIN_VALUE) {
            token.removePTCDA();
            token.setToughness(tokenToughness);
        }
        if (onlySubType != null) {
            token.removeAllCreatureTypes();
            token.addSubType(onlySubType);
        }
        if (!additionalSubTypes.isEmpty()) {
            for (SubType additionalSubType : additionalSubTypes) {
                token.addSubType(additionalSubType);
            }
        }
        if (onlyColor != null) {
            token.setColor(onlyColor);
        }
        if (extraColor != null) {
            token.getColor().addColor(extraColor);
        }
        additionalAbilities.stream().forEach(token::addAbility);
        if (permanentModifier != null) {
            permanentModifier.apply(token);
        }

        if (!this.abilityClazzesToRemove.isEmpty()) {
            List<Ability> abilitiesToRemoveTmp = new ArrayList<>();

            // Find the ones to remove
            for (Ability ability : token.getAbilities()) {
                if (this.abilityClazzesToRemove.contains(ability.getClass())) {
                    abilitiesToRemoveTmp.add(ability);
                }
            }

            // Remove them
            for (Ability ability : abilitiesToRemoveTmp) {
                // Remove subabilities
                token.removeAbilities(ability.getSubAbilities());
                // Remove the ability
                token.removeAbility(ability);
            }
        }
    }

    @Override
    public CreateTokenCopyTargetEffect copy() {
        return new CreateTokenCopyTargetEffect(this);
    }

    @Override
    public String getText(Mode mode) {
        if (staticText != null && !staticText.isEmpty()) {
            return staticText;
        }
        StringBuilder sb = new StringBuilder("create ");
        if (number == 1) {
            sb.append("a ");
            if (tapped && !attacking) {
                sb.append("tapped ");
            }
            sb.append("token that's a copy of ");
        } else {
            sb.append(number);
            sb.append(" ");
            if (tapped && !attacking) {
                sb.append("tapped ");
            }
            sb.append("tokens that are copies of ");
        }
        sb.append(getTargetPointer().describeTargets(mode.getTargets(), "it"));

        if (attacking) {
            sb.append(" that are");
            if (tapped) {
                sb.append(" tapped and");
            }
            sb.append(" attacking");
        }
        return sb.toString();
    }

    public List<Permanent> getAddedPermanents() {
        return addedTokenPermanents;
    }

    public CreateTokenCopyTargetEffect withAdditionalSubType(SubType additionalSubType) {
        this.additionalSubTypes.add(additionalSubType);
        return this;
    }

    public CreateTokenCopyTargetEffect setOnlySubType(SubType onlySubType) {
        this.onlySubType = onlySubType;
        return this;
    }

    public CreateTokenCopyTargetEffect setOnlyColor(ObjectColor color) {
        this.onlyColor = color;
        return this;
    }

    public CreateTokenCopyTargetEffect setExtraColor(ObjectColor extraColor) {
        this.extraColor = extraColor;
        return this;
    }

    public CreateTokenCopyTargetEffect setUseLKI(boolean useLKI) {
        this.useLKI = useLKI;
        return this;
    }

    public CreateTokenCopyTargetEffect setBecomesArtifact(boolean becomesArtifact) {
        this.becomesArtifact = becomesArtifact;
        return this;
    }

    public CreateTokenCopyTargetEffect setIsntLegendary(boolean isntLegendary) {
        this.isntLegendary = isntLegendary;
        return this;
    }

    /**
     * For "except it has haste": haste is part of the token, so it is lost if another token is created instead
     */
    public CreateTokenCopyTargetEffect setHasHaste(boolean hasHaste) {
        this.hasHaste = hasHaste;
        return this;
    }

    /**
     * For "that token gains haste": applied to the created tokens, even if they were replaced (example: Divine Visitation)
     */
    public CreateTokenCopyTargetEffect setGainsHaste(Duration duration) {
        this.gainsHasteDuration = duration;
        return this;
    }

    public CreateTokenCopyTargetEffect setStartingLoyalty(int startingLoyalty) {
        this.startingLoyalty = startingLoyalty;
        return this;
    }

    public CreateTokenCopyTargetEffect setNumber(int number) {
        this.number = number;
        return this;
    }

    public CreateTokenCopyTargetEffect setPower(int tokenPower) {
        this.tokenPower = tokenPower;
        return this;
    }

    public CreateTokenCopyTargetEffect setToughness(int tokenToughness) {
        this.tokenToughness = tokenToughness;
        return this;
    }

    public CreateTokenCopyTargetEffect addAbilityClassesToRemoveFromTokens(Class<? extends Ability> clazz) {
        this.abilityClazzesToRemove.add(clazz);
        return this;
    }

    public CreateTokenCopyTargetEffect addAdditionalAbilities(Ability... abilities) {
        this.additionalAbilities.addAll(Arrays.asList(abilities));
        return this;
    }


    public CreateTokenCopyTargetEffect setSavedPermanent(Permanent savedPermanent) {
        this.savedPermanent = savedPermanent;
        return this;
    }

    public CreateTokenCopyTargetEffect setPermanentModifier(PermanentModifier permanentModifier) {
        this.permanentModifier = permanentModifier;
        return this;
    }

    public CreateTokenCopyTargetEffect setAttachedTo(UUID attachedTo) {
        this.attachedTo = attachedTo;
        return this;
    }

    public List<Permanent> getAddedTokenPermanents() {
        return new ArrayList<>(addedTokenPermanents);
    }

    public void sacrificeTokensCreatedAtNextEndStep(Game game, Ability source) {
        this.removeTokensCreatedAt(game, source, false, PhaseStep.END_TURN, TargetController.ANY);
    }

    public void exileTokensCreatedAtNextEndStep(Game game, Ability source) {
        this.removeTokensCreatedAt(game, source, true, PhaseStep.END_TURN, TargetController.ANY);
    }

    public void removeTokensCreatedAt(Game game, Ability source, boolean exile, PhaseStep phaseStep, TargetController targetController) {
        Effect effect = exile
                ? new ExileTargetEffect(null, "", Zone.BATTLEFIELD).setText("exile the token copies")
                : new SacrificeTargetEffect("sacrifice the token copies", source.getControllerId());
        effect.setTargetPointer(new FixedTargets(new ArrayList<>(addedTokenPermanents), game));

        DelayedTriggeredAbility exileAbility;
        switch (phaseStep) {
            case END_TURN:
                exileAbility = new AtTheBeginOfNextEndStepDelayedTriggeredAbility(effect, targetController);
                break;
            case END_COMBAT:
                exileAbility = new AtTheEndOfCombatDelayedTriggeredAbility(effect);
                break;
            case UPKEEP:
                exileAbility = new AtTheBeginOfNextUpkeepDelayedTriggeredAbility(effect);
                break;
            default:
                throw new UnsupportedOperationException("Unsupported PhaseStep in CreateTokenCopyTargetEffect::removeTokensCreatedAt");
        }

        game.addDelayedTriggeredAbility(exileAbility, source);
    }
}
