package mage.cards.d;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.condition.Condition;
import mage.abilities.costs.AlternativeCostSourceAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.CrewAbility;
import mage.abilities.keyword.FlyingAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Layer;
import mage.constants.Outcome;
import mage.constants.SubLayer;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.util.CardUtil;

import java.util.UUID;

public final class DragonsSmile extends CardImpl {

    public DragonsSmile(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{5}{R}{R}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.VEHICLE);
        this.power = new MageInt(4);
        this.toughness = new MageInt(5);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Once during each of your turns, you may pay {0} rather than pay the mana cost for a spell you cast from exile.
        this.addAbility(new SimpleStaticAbility(new DragonsSmileCostEffect()));

        // Whenever Dragon's Smile deals combat damage to a player, that player exiles that many cards from the top of their library. You may play those cards this turn.
        this.addAbility(new DealsCombatDamageToAPlayerTriggeredAbility(new DragonsSmileExileEffect(), false, true));

        // Crew 3
        this.addAbility(new CrewAbility(3));
    }

    private DragonsSmile(final DragonsSmile card) {
        super(card);
    }

    @Override
    public DragonsSmile copy() {
        return new DragonsSmile(this);
    }
}

class DragonsSmileCostEffect extends ContinuousEffectImpl {

    DragonsSmileCostEffect() {
        super(Duration.WhileOnBattlefield, Layer.RulesEffects, SubLayer.NA, Outcome.PlayForFree);
        staticText = "once during each of your turns, you may pay {0} rather than pay the mana cost for a spell you cast from exile";
    }

    private DragonsSmileCostEffect(final DragonsSmileCostEffect effect) {
        super(effect);
    }

    @Override
    public DragonsSmileCostEffect copy() {
        return new DragonsSmileCostEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Permanent permanent = source.getSourcePermanentIfItStillExists(game);
        if (controller == null || permanent == null || !game.isActivePlayer(controller.getId())) {
            return false;
        }
        String key = DragonsSmileAlternativeCost.makeKey(permanent, game);
        if (game.getState().getValue(key) == null) {
            DragonsSmileAlternativeCost alternativeCost = new DragonsSmileAlternativeCost(key);
            alternativeCost.setSourceId(source.getSourceId());
            controller.getAlternativeSourceCosts().add(alternativeCost);
        }
        return true;
    }
}

enum DragonsSmileCondition implements Condition {
    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        if (!(source instanceof SpellAbility)) {
            return false;
        }
        // playable checks look at the card in exile, real casts look at the spell
        Spell spell = game.getStack().getSpell(source.getId(), false);
        if (spell == null) {
            spell = game.getSpell(source.getSourceId());
        }
        return spell != null
                ? spell.getFromZone() == Zone.EXILED
                : game.getState().getZone(source.getSourceId()) == Zone.EXILED;
    }

    @Override
    public String toString() {
        return "";
    }
}

class DragonsSmileAlternativeCost extends AlternativeCostSourceAbility {

    private final String usedKey;

    DragonsSmileAlternativeCost(String usedKey) {
        super(new ManaCostsImpl<>("{0}"), DragonsSmileCondition.instance);
        this.usedKey = usedKey;
    }

    private DragonsSmileAlternativeCost(final DragonsSmileAlternativeCost ability) {
        super(ability);
        this.usedKey = ability.usedKey;
    }

    @Override
    public DragonsSmileAlternativeCost copy() {
        return new DragonsSmileAlternativeCost(this);
    }

    static String makeKey(Permanent permanent, Game game) {
        return "DragonsSmile" + permanent.getId() + '_' + permanent.getZoneChangeCounter(game) + '_' + game.getTurnNum();
    }

    @Override
    public boolean activateAlternativeCosts(Ability ability, Game game) {
        if (!super.activateAlternativeCosts(ability, game)) {
            return false;
        }
        game.getState().setValue(usedKey, true);
        return true;
    }
}

class DragonsSmileExileEffect extends OneShotEffect {

    DragonsSmileExileEffect() {
        super(Outcome.PlayForFree);
        staticText = "that player exiles that many cards from the top of their library. You may play those cards this turn";
    }

    private DragonsSmileExileEffect(final DragonsSmileExileEffect effect) {
        super(effect);
    }

    @Override
    public DragonsSmileExileEffect copy() {
        return new DragonsSmileExileEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(getTargetPointer().getFirst(game, source));
        Integer damage = (Integer) getValue("damage");
        if (player == null || damage == null || damage < 1) {
            return false;
        }
        Cards cards = new CardsImpl(player.getLibrary().getTopCards(game, damage));
        player.moveCards(cards, Zone.EXILED, source, game);
        cards.retainZone(Zone.EXILED, game);
        for (Card card : cards.getCards(game)) {
            CardUtil.makeCardPlayable(game, source, card, false, Duration.EndOfTurn, false);
        }
        return true;
    }
}
