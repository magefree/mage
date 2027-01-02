package mage.cards.t;

import mage.MageInt;
import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.effects.common.continuous.BoostControlledEffect;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.DoubleFacedCard;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Layer;
import mage.constants.Outcome;
import mage.constants.SubLayer;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.WatcherScope;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.permanent.AttackingPredicate;
import mage.filter.predicate.permanent.BlockingPredicate;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.stack.Spell;
import mage.game.stack.StackObject;
import mage.util.CardUtil;
import mage.watchers.Watcher;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TheMuckslingerGang extends CardImpl {

    private static final FilterCreaturePermanent filter = new FilterCreaturePermanent();

    static {
        filter.add(Predicates.not(AttackingPredicate.instance));
        filter.add(Predicates.not(BlockingPredicate.instance));
    }

    public TheMuckslingerGang(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{B}{R}{G}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.GOBLIN);
        this.subtype.add(SubType.LIZARD);
        this.subtype.add(SubType.BEAST);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Each other creature you control gets +3/+3 as long as it's not attacking or blocking.
        this.addAbility(new SimpleStaticAbility(new BoostControlledEffect(3, 3, Duration.WhileOnBattlefield, filter, true)
                .setText("each other creature you control gets +3/+3 as long as it's not attacking or blocking")));

        // Creature spells you control and creature cards you own in any zone other than the battlefield or the stack get +3/+3.
        this.addAbility(new SimpleStaticAbility(new TheMuckslingerGangCardsEffect()), new TheMuckslingerGangWatcher());
    }

    private TheMuckslingerGang(final TheMuckslingerGang card) {
        super(card);
    }

    @Override
    public TheMuckslingerGang copy() {
        return new TheMuckslingerGang(this);
    }
}

/**
 * Cards aren't reset by the layers like permanents, so this effect only says that the ability exists, and
 * {@link TheMuckslingerGangUpdateEffect} calculates the bonus of all cards from scratch, also after the ability is gone.
 */
class TheMuckslingerGangCardsEffect extends ContinuousEffectImpl {

    TheMuckslingerGangCardsEffect() {
        super(Duration.WhileOnBattlefield, Layer.PTChangingEffects_7, SubLayer.SetPT_7b, Outcome.BoostCreature);
        staticText = "creature spells you control and creature cards you own in any zone "
                + "other than the battlefield or the stack get +3/+3";
    }

    private TheMuckslingerGangCardsEffect(final TheMuckslingerGangCardsEffect effect) {
        super(effect);
    }

    @Override
    public TheMuckslingerGangCardsEffect copy() {
        return new TheMuckslingerGangCardsEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        boolean exists = game
                .getContinuousEffects()
                .getLayeredEffects(game)
                .stream()
                .anyMatch(TheMuckslingerGangUpdateEffect.class::isInstance);
        if (!exists) {
            game.addEffect(new TheMuckslingerGangUpdateEffect(), source);
            TheMuckslingerGangUpdateEffect.update(game); // the new effect starts with the next recalculation
        }
        return true;
    }
}

class TheMuckslingerGangUpdateEffect extends ContinuousEffectImpl {

    private static final int BONUS = 3;

    TheMuckslingerGangUpdateEffect() {
        super(Duration.EndOfGame, Layer.PTChangingEffects_7, SubLayer.ModifyPT_7c, Outcome.BoostCreature);
    }

    private TheMuckslingerGangUpdateEffect(final TheMuckslingerGangUpdateEffect effect) {
        super(effect);
    }

    @Override
    public TheMuckslingerGangUpdateEffect copy() {
        return new TheMuckslingerGangUpdateEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        update(game);
        return true;
    }

    static void update(Game game) {
        // the abilities are already settled by layer 6
        Map<UUID, Integer> bonuses = new HashMap<>();
        for (Permanent permanent : game.getBattlefield().getAllActivePermanents()) {
            for (Ability ability : permanent.getAbilities(game)) {
                if (ability.getEffects().stream().anyMatch(TheMuckslingerGangCardsEffect.class::isInstance)) {
                    bonuses.merge(permanent.getControllerId(), BONUS, Integer::sum);
                }
            }
        }
        for (Card card : game.getCards()) {
            setBonus(card, isAffectedCard(card, game) ? bonuses.getOrDefault(card.getOwnerId(), 0) : 0);
        }
        for (StackObject stackObject : game.getStack()) {
            if (stackObject instanceof Spell) {
                Spell spell = (Spell) stackObject;
                setBonus(spell, spell.isCreature(game) ? bonuses.getOrDefault(spell.getControllerId(), 0) : 0);
            }
        }
    }

    private static boolean isAffectedCard(Card card, Game game) {
        Card mainCard = card.getMainCard();
        if (mainCard != card && !(mainCard instanceof DoubleFacedCard && ((DoubleFacedCard) mainCard).getLeftHalfCard() == card)) {
            return false; // only the characteristics of the front face exist outside the battlefield and the stack
        }
        switch (game.getState().getZone(mainCard.getId())) {
            case HAND:
            case LIBRARY:
            case GRAVEYARD:
            case EXILED:
            case COMMAND:
                return !mainCard.isFaceDown(game) && mainCard.isCreature(game);
            default:
                return false;
        }
    }

    private static void setBonus(MageObject object, int bonus) {
        setBonus(object.getPower(), bonus);
        setBonus(object.getToughness(), bonus);
    }

    private static void setBonus(MageInt value, int bonus) {
        if (value.getBaseValue() == MageInt.EmptyMageInt.getBaseValue()) {
            return; // no power and toughness
        }
        int newValue = CardUtil.overflowInc(value.getModifiedBaseValue(), bonus);
        if (value.getValue() != newValue) {
            value.setBoostedValue(newValue);
        }
    }
}

/**
 * A rollback restores the effects but not the cards, so a game restored to a turn before the first Muckslinger Gang needs a clean up.
 */
class TheMuckslingerGangWatcher extends Watcher {

    TheMuckslingerGangWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        switch (event.getType()) {
            case UNTAP_STEP_PRE:
            case UPKEEP_STEP_PRE:
                TheMuckslingerGangUpdateEffect.update(game);
        }
    }
}
