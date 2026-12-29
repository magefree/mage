package mage.cards.t;

import mage.MageObjectReference;
import mage.ObjectColor;
import mage.abilities.Ability;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.common.SagaAbility;
import mage.abilities.dynamicvalue.common.SavedDamageValue;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.ReturnFromGraveyardToBattlefieldTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SagaChapter;
import mage.constants.SubType;
import mage.filter.FilterCard;
import mage.filter.common.FilterCreatureCard;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.mageobject.ColorPredicate;
import mage.game.Game;
import mage.game.events.DamagedEvent;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.permanent.token.TreasureToken;
import mage.target.common.TargetCardInYourGraveyard;
import mage.target.common.TargetCreaturePermanent;

import java.util.UUID;

public final class TheInnerLight extends CardImpl {

    private static final FilterCard CREATURE = new FilterCreatureCard("green or white creature card from your graveyard");

    static {
        CREATURE.add(Predicates.or(new ColorPredicate(ObjectColor.GREEN), new ColorPredicate(ObjectColor.WHITE)));
    }

    public TheInnerLight(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{3}{G}{W}");
        this.subtype.add(SubType.SAGA);

        // I — Return target green or white creature card from your graveyard to the battlefield.
        // II — Choose target creature. Whenever it deals combat damage to a player this turn, you draw that many cards.
        // III — You gain life equal to the greatest power among creatures you control. Create a Treasure token.
        SagaAbility saga = new SagaAbility(this);
        saga.addChapterEffect(this, SagaChapter.CHAPTER_I,
                new ReturnFromGraveyardToBattlefieldTargetEffect(), new TargetCardInYourGraveyard(CREATURE));
        saga.addChapterEffect(this, SagaChapter.CHAPTER_II, new TheInnerLightDamageEffect(), new TargetCreaturePermanent());
        saga.addChapterEffect(this, SagaChapter.CHAPTER_III, new TheInnerLightLifeEffect(),
                new CreateTokenEffect(new TreasureToken()));
        this.addAbility(saga);
    }

    private TheInnerLight(final TheInnerLight card) {
        super(card);
    }

    @Override
    public TheInnerLight copy() {
        return new TheInnerLight(this);
    }
}

class TheInnerLightDamageEffect extends OneShotEffect {

    TheInnerLightDamageEffect() {
        super(Outcome.Benefit);
        staticText = "Choose target creature. Whenever it deals combat damage to a player this turn, you draw that many cards";
    }

    private TheInnerLightDamageEffect(final TheInnerLightDamageEffect effect) {
        super(effect);
    }

    @Override
    public TheInnerLightDamageEffect copy() {
        return new TheInnerLightDamageEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent creature = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (creature == null) {
            return false;
        }
        game.addDelayedTriggeredAbility(new TheInnerLightDrawAbility(new MageObjectReference(creature, game)), source);
        return true;
    }
}

class TheInnerLightDrawAbility extends DelayedTriggeredAbility {

    private final MageObjectReference creature;

    TheInnerLightDrawAbility(MageObjectReference creature) {
        super(new DrawCardSourceControllerEffect(SavedDamageValue.MANY).setText("you draw that many cards"),
                Duration.EndOfTurn, false);
        this.creature = creature;
        setTriggerPhrase("Whenever that creature deals combat damage to a player this turn, ");
    }

    private TheInnerLightDrawAbility(final TheInnerLightDrawAbility ability) {
        super(ability);
        this.creature = ability.creature;
    }

    @Override
    public TheInnerLightDrawAbility copy() {
        return new TheInnerLightDrawAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.DAMAGED_PLAYER;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (((DamagedEvent) event).isCombatDamage() && creature.getSourceId().equals(event.getSourceId())
                && creature.getPermanent(game) != null) {
            getEffects().setValue("damage", event.getAmount());
            return true;
        }
        return false;
    }
}

class TheInnerLightLifeEffect extends OneShotEffect {

    TheInnerLightLifeEffect() {
        super(Outcome.GainLife);
        staticText = "You gain life equal to the greatest power among creatures you control";
    }

    private TheInnerLightLifeEffect(final TheInnerLightLifeEffect effect) {
        super(effect);
    }

    @Override
    public TheInnerLightLifeEffect copy() {
        return new TheInnerLightLifeEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        int power = game.getBattlefield().getAllActivePermanents(source.getControllerId()).stream()
                .filter(p -> p.isCreature(game)).mapToInt(p -> p.getPower().getValue()).max().orElse(0);
        return new GainLifeEffect(Math.max(0, power)).apply(game, source);
    }
}
