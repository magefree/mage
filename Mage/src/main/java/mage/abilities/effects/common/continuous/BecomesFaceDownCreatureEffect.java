package mage.abilities.effects.common.continuous;

import mage.MageObject;
import mage.MageObjectReference;
import mage.ObjectColor;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.common.TurnFaceUpAbility;
import mage.abilities.costs.Cost;
import mage.abilities.costs.CostAdjuster;
import mage.abilities.costs.Costs;
import mage.abilities.costs.CostsImpl;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.effects.common.InfoEffect;
import mage.abilities.keyword.WardAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.DoubleFacedCard;
import mage.cards.MeldCard;
import mage.cards.repository.TokenInfo;
import mage.cards.repository.TokenRepository;
import mage.constants.*;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.permanent.PermanentMeld;
import mage.game.permanent.token.EmptyToken;
import mage.game.permanent.token.Token;
import mage.util.CardUtil;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Support different face down types: morph/manifest and disguise/cloak
 * <p>
 * WARNING, if you use it custom effect then must create it for left side card,
 * not main (see findDefaultCardSideForFaceDown)
 *
 * <p>
 * This effect lets the card be a 2/2 face-down creature, with no text, no name,
 * no subtypes, and no mana cost, if it's face down on the battlefield. And it
 * adds the TurnFaceUpAbility and other additional abilities
 * <p>
 * Warning, if a card has multiple face down abilities then keep only one face up cost
 * Example: Mischievous Quanar
 * - a. Turn Mischievous Quanar face down - BecomesFaceDownCreatureEffect without turn up cost
 * - b. Morph - BecomesFaceDownCreatureEffect with turn up cost inside
 *
 * @author LevelX2, JayDi85
 */
public class BecomesFaceDownCreatureEffect extends ContinuousEffectImpl {

    private static final Logger logger = Logger.getLogger(BecomesFaceDownCreatureEffect.class);

    public enum FaceDownType {
        MANIFESTED,
        MANUAL,
        MORPHED,
        MEGAMORPHED,
        DISGUISED,
        CLOAKED
    }

    protected int zoneChangeCounter;
    protected List<Ability> additionalAbilities = new ArrayList<>();
    protected MageObjectReference objectReference = null;
    protected boolean foundPermanent;
    protected FaceDownType faceDownType;

    public BecomesFaceDownCreatureEffect(Duration duration, FaceDownType faceDownType) {
        this(null, null, duration, faceDownType);
    }

    public BecomesFaceDownCreatureEffect(Costs<Cost> turnFaceUpCosts, FaceDownType faceDownType) {
        this(turnFaceUpCosts, null, faceDownType);
    }

    public BecomesFaceDownCreatureEffect(Costs<Cost> turnFaceUpCosts, MageObjectReference objectReference, FaceDownType faceDownType) {
        this(turnFaceUpCosts, objectReference, Duration.WhileOnBattlefield, faceDownType);
    }

    public BecomesFaceDownCreatureEffect(Cost cost, MageObjectReference objectReference, Duration duration, FaceDownType faceDownType) {
        this(createCosts(cost), objectReference, duration, faceDownType);
    }

    public BecomesFaceDownCreatureEffect(Costs<Cost> cost, MageObjectReference objectReference, Duration duration, FaceDownType faceDownType) {
        this(createCosts(cost), objectReference, duration, faceDownType, null);
    }

    public BecomesFaceDownCreatureEffect(Cost cost, MageObjectReference objectReference, Duration duration, FaceDownType faceDownType, CostAdjuster costAdjuster) {
        this(createCosts(cost), objectReference, duration, faceDownType, costAdjuster);
    }

    /**
     * @param turnFaceUpCosts costs for the turn face up ability
     * @param objectReference
     * @param duration
     * @param faceDownType    type of face down (morph, disguise, manifest, etc...)
     * @param costAdjuster    optional costAdjuster for the turn face up ability
     */
    public BecomesFaceDownCreatureEffect(Costs<Cost> turnFaceUpCosts, MageObjectReference objectReference, Duration duration, FaceDownType faceDownType, CostAdjuster costAdjuster) {
        super(duration, Layer.CopyEffects_1, SubLayer.FaceDownEffects_1b, Outcome.BecomeCreature);
        this.objectReference = objectReference;
        this.zoneChangeCounter = Integer.MIN_VALUE;

        if (turnFaceUpCosts != null) {
            // add real face up ability for activate (hidden from rules)
            this.additionalAbilities.add(
                    new TurnFaceUpAbility(turnFaceUpCosts, faceDownType == FaceDownType.MEGAMORPHED)
                            .setCostAdjuster(costAdjuster)
            );
        }

        switch (faceDownType) {
            case MORPHED:
            case MEGAMORPHED:
                // add fake face up ability for rules and opponents
                this.additionalAbilities.add(new SimpleStaticAbility(Zone.ALL, new InfoEffect(
                        "Turn it face up any time for its morph cost."
                )));
                break;
            case DISGUISED:
            case CLOAKED:
                // add fake face up ability for rules and opponents
                this.additionalAbilities.add(new SimpleStaticAbility(Zone.ALL, new InfoEffect(
                        "Turn it face up any time for its disguise/cloaked cost."
                )));

                // add real and fake ward ability
                // Ward {2} -- should not be dependent on turnFaceUpCosts.
                this.additionalAbilities.add(new WardAbility(new ManaCostsImpl<>("{2}")).withFaceDownUsage());
                this.additionalAbilities.add(new SimpleStaticAbility(Zone.ALL, new InfoEffect(
                        "A face-down creature that was cloaked or cast with disguise has ward {2}. " 
                        + "<i>(Whenever that creature becomes the target of a spell or ability an opponent " 
                        + "controls, counter it unless that player pays {2}.)</i>"
                )));
                break;
            case MANUAL:
            case MANIFESTED:
                // no face up abilities
                break;
            default:
                throw new IllegalArgumentException("Un-supported face down type: " + faceDownType);
        }

        staticText = "{this} becomes a 2/2 face-down creature, with no text, no name, no subtypes, and no mana cost";
        foundPermanent = false;
        this.faceDownType = faceDownType;
    }

    protected BecomesFaceDownCreatureEffect(final BecomesFaceDownCreatureEffect effect) {
        super(effect);
        this.zoneChangeCounter = effect.zoneChangeCounter;
        effect.additionalAbilities.forEach(ability -> {
            this.additionalAbilities.add(ability.copy());
        });
        this.objectReference = effect.objectReference;
        this.foundPermanent = effect.foundPermanent;
        this.faceDownType = effect.faceDownType;
    }

    private static Costs<Cost> createCosts(Cost cost) {
        if (cost == null) {
            return null; // ignore warning, null is used specifically
        }
        Costs<Cost> costs = new CostsImpl<>();
        costs.add(cost);
        return costs;
    }

    @Override
    public BecomesFaceDownCreatureEffect copy() {
        return new BecomesFaceDownCreatureEffect(this);
    }

    @Override
    public void init(Ability source, Game game) {
        super.init(source, game);
        if (faceDownType == FaceDownType.MANUAL) {
            Permanent permanent;
            if (objectReference != null) {
                permanent = objectReference.getPermanent(game);
            } else {
                permanent = game.getPermanent(source.getSourceId());
            }
            if (permanent != null && !permanent.turnFaceDown(source, game, source.getControllerId())) {
                discard();
            }
        }
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent permanent;
        if (objectReference != null) {
            permanent = objectReference.getPermanent(game);
        } else {
            permanent = game.getPermanent(source.getSourceId());
        }

        if (permanent != null && permanent.isFaceDown(game)) {
            if (!foundPermanent) {
                foundPermanent = true;
                switch (faceDownType) {
                    case MANIFESTED:
                    case MANUAL: // sets manifested image // TODO: wtf
                        permanent.setManifested(true);
                        break;
                    case MORPHED:
                    case MEGAMORPHED:
                        permanent.setMorphed(true);
                        break;
                    case DISGUISED:
                        permanent.setDisguised(true);
                        break;
                    case CLOAKED:
                        permanent.setCloaked(true);
                        break;
                    default:
                        throw new UnsupportedOperationException("FaceDownType not yet supported: " + faceDownType);
                }
            }
            makeFaceDownObject(game, source.getSourceId(), permanent, faceDownType, this.additionalAbilities);
        } else if (duration == Duration.Custom && foundPermanent) {
            discard();
        }
        return true;
    }

    // TODO: implement multiple face down types?!
    public static FaceDownType findFaceDownType(Game game, Permanent permanent) {
        if (permanent.isMorphed()) {
            return BecomesFaceDownCreatureEffect.FaceDownType.MORPHED;
        } else if (permanent.isDisguised()) {
            return BecomesFaceDownCreatureEffect.FaceDownType.DISGUISED;
        } else if (permanent.isManifested()) {
            return BecomesFaceDownCreatureEffect.FaceDownType.MANIFESTED;
        } else if (permanent.isCloaked()) {
            return BecomesFaceDownCreatureEffect.FaceDownType.CLOAKED;
        } else if (permanent.isFaceDown(game)) {
            return BecomesFaceDownCreatureEffect.FaceDownType.MANUAL;
        } else {
            return null;
        }
    }

    /**
     * Convert any object (card, token) to face down (remove/hide all face up information and make it a 2/2 creature)
     */
    public static void makeFaceDownObject(Game game, UUID sourceId, MageObject object, FaceDownType faceDownType, List<Ability> additionalAbilities) {
        String originalObjectInfo = object.toString();

        // warning, it's a direct changes to the object (without game state, so no game param here)
        object.setName(EmptyNames.FACE_DOWN_CREATURE.getObjectName());
        object.removeAllSuperTypes();
        object.getSubtype().clear();
        object.removeAllCardTypes();
        object.addCardType(CardType.CREATURE);
        object.getColor().setColor(ObjectColor.COLORLESS);

        // remove wrong abilities
        Card card = game.getCard(object.getId());
        List<Ability> abilitiesToRemove = new ArrayList<>();
        for (Ability ability : object.getAbilities()) {

            // keep gained abilities from other sources, removes only own (card text)
            if (card != null && !card.getAbilities().contains(ability)) {
                continue;
            }

            // 701.33c
            // If a card with morph is manifested, its controller may turn that card face up using
            // either the procedure described in rule 702.36e to turn a face-down permanent with morph face up
            // or the procedure described above to turn a manifested permanent face up.

            // keep face down abilities active, but hide it from rules description
            if (ability.getWorksFaceDown()) {

                // example: When Dog Walker is turned face up, create two tapped 1/1 white Dog creature tokens
                ability.setRuleVisible(false);

                // becomes a 2/2 face-down creature - it hides a real ability too, but adds fake rule, see
                if (!ability.getEffects().isEmpty()) {
                    if (ability.getEffects().get(0) instanceof BecomesFaceDownCreatureEffect) {
                        // enable for stack
                        ability.setRuleVisible(true);
                    }
                }
                continue;
            }

            // all other can be removed
            abilitiesToRemove.add(ability);
        }

        // add additional abilities like face up (real ability hidden and duplicated with information without cost data)
        if (object instanceof Permanent) {
            // as permanent
            Permanent permanentObject = (Permanent) object;
            permanentObject.removeAbilities(abilitiesToRemove, sourceId, game);
            if (additionalAbilities != null) {
                additionalAbilities.forEach(blueprintAbility -> {
                    Ability newAbility = blueprintAbility.copy();
                    newAbility.setRuleVisible(CardUtil.isInformationAbility(newAbility));
                    permanentObject.addAbility(newAbility, sourceId, game);
                });
            }
        } else if (object instanceof CardImpl) {
            // as card
            CardImpl cardObject = (CardImpl) object;
            cardObject.getAbilities().removeAll(abilitiesToRemove);
            if (additionalAbilities != null) {
                additionalAbilities.forEach(blueprintAbility -> {
                    Ability newAbility = blueprintAbility.copy();
                    newAbility.setRuleVisible(CardUtil.isInformationAbility(newAbility));
                    cardObject.addAbility(newAbility);
                });
            }
        }

        object.getPower().setModifiedBaseValue(2);
        object.getToughness().setModifiedBaseValue(2);

        // image
        String tokenName;
        switch (faceDownType) {
            case MORPHED:
            case MEGAMORPHED:
                tokenName = TokenRepository.XMAGE_IMAGE_NAME_FACE_DOWN_MORPH;
                break;
            case DISGUISED:
                tokenName = TokenRepository.XMAGE_IMAGE_NAME_FACE_DOWN_DISGUISE;
                break;
            case MANIFESTED:
                tokenName = TokenRepository.XMAGE_IMAGE_NAME_FACE_DOWN_MANIFEST;
                break;
            case CLOAKED:
                tokenName = TokenRepository.XMAGE_IMAGE_NAME_FACE_DOWN_CLOAK;
                break;
            case MANUAL:
                tokenName = TokenRepository.XMAGE_IMAGE_NAME_FACE_DOWN_MANUAL;
                break;
            default:
                throw new IllegalArgumentException("Un-supported face down type for image: " + faceDownType);
        }

        Token faceDownToken = new EmptyToken();
        TokenInfo faceDownInfo = TokenRepository.instance.findPreferredTokenInfoForXmage(tokenName, object.getId());
        if (faceDownInfo != null) {
            faceDownToken.setExpansionSetCode(faceDownInfo.getSetCode());
            faceDownToken.setUsesVariousArt(false);
            faceDownToken.setCardNumber("0");
            faceDownToken.setImageFileName(faceDownInfo.getName());
            faceDownToken.setImageNumber(faceDownInfo.getImageNumber());
        } else {
            logger.error("Can't find face down image for " + tokenName + ": " + originalObjectInfo);
            // TODO: add default image like backface (warning, missing image info must be visible in card popup)?
        }

        CardUtil.copySetAndCardNumber(object, faceDownToken);

        // hide rarity info
        if (object instanceof Card) {
            ((Card) object).setRarity(Rarity.SPECIAL);
        }
    }

    /**
     * 708.2b A face-down permanent can’t be turned face down. If a spell or ability attempts to turn a face-down
     * permanent face down, nothing happens and that effect doesn’t change any of its characteristics or their
     * copiable values.
     * <p>
     * 712.13. Double-faced permanents can’t be turned face down. If a spell or ability tries to turn a double-faced
     * permanent face down, nothing happens and the resulting effect doesn’t change any of its characteristics or
     * copiable values.
     * <p>
     * 713.7. Meld cards on the battlefield can’t be turned face down. If a spell or ability tries to turn a meld card
     * on the battlefield face down, nothing happens and the resulting effect doesn’t change any of that permanent’s
     * characteristics or copiable values. If an effect allows a player to cast a meld card as a face-down creature
     * spell, or if a meld card enters the battlefield face down, it will have the characteristics given to it by the
     * rule or effect that caused it to be face down. That card remains hidden, using a face-down substitute card
     * (see rule 714) and/or opaque sleeves.
     * <p>
     * 731.2j A face-up merged permanent that contains a double-faced component can’t be turned face down. If a spell
     * or ability tries to turn a face-up merged permanent that contains a double-faced component face down, nothing
     * happens and that effect doesn’t change any of its characteristics or their copiable values.
     */
    public static boolean canBeTurnedFaceDown(Permanent permanent, Game game) {
        // can't do face down on:
        // - already face down (708.2b)
        // - double-faced permanents (712.13)
        // - meld permanents (713.7)
        // - merged permanent with double-faced part (731.2j)
        if (permanent == null
                || permanent.isFaceDown(game)
                || permanent.isTransformable()
                || permanent instanceof PermanentMeld
                || isDoubleFacedOrMeldCard(permanent.getMainCard())) {
            return false;
        }
        for (UUID mutateId : permanent.getMutateObjects()) {
            if (isDoubleFacedOrMeldCard(game.getCard(mutateId))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isDoubleFacedOrMeldCard(Card card) {
        if (card == null) {
            return false;
        }
        Card mainCard = card.getMainCard();
        return mainCard.isTransformable()
                || mainCard instanceof DoubleFacedCard
                || mainCard instanceof MeldCard
                || mainCard.getMeldsToClazz() != null;
    }

    /**
     * There are cards with multiple sides like MDFC, but face down must use only main/left side all the time.
     * So try to find that side.
     */
    public static Card findDefaultCardSideForFaceDown(Game game, Card card) {
        // rules example:
        // If a double-faced card is manifested, it will be put onto the battlefield face down. While face down,
        // it can't transform. If the front face of the card is a creature card, you can turn it face up by paying
        // its mana cost. If you do, its front face will be up.

        if (card instanceof DoubleFacedCard) {
            // only MDFC uses independent card sides on 2024
            return ((DoubleFacedCard) card).getLeftHalfCard();
        } else {
            return card;
        }
    }
}
