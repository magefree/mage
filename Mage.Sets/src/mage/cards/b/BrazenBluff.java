package mage.cards.b;

import mage.abilities.Ability;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.ExileTargetEffect;
import mage.abilities.effects.common.cost.CastFromHandForFreeEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.TargetController;
import mage.filter.FilterCard;
import mage.filter.FilterSpell;
import mage.filter.common.FilterNonlandCard;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.TargetSpell;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;

public final class BrazenBluff extends CardImpl {

    private static final FilterSpell TARGET = new FilterSpell("noncreature spell an opponent controls");
    private static final FilterCard HAND = new FilterNonlandCard("a noncreature spell");

    static {
        TARGET.add(Predicates.not(CardType.CREATURE.getPredicate()));
        TARGET.add(TargetController.OPPONENT.getControllerPredicate());
        HAND.add(Predicates.not(CardType.CREATURE.getPredicate()));
    }

    public BrazenBluff(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{R}{R}");

        // Choose target noncreature spell an opponent controls. That player may exile it. If they don't, you may cast a noncreature spell from your hand without paying its mana cost.
        this.getSpellAbility().addTarget(new TargetSpell(TARGET));
        this.getSpellAbility().addEffect(new BrazenBluffEffect(HAND));
    }

    private BrazenBluff(final BrazenBluff card) {
        super(card);
    }

    @Override
    public BrazenBluff copy() {
        return new BrazenBluff(this);
    }
}

class BrazenBluffEffect extends OneShotEffect {

    private final FilterCard hand;

    BrazenBluffEffect(FilterCard hand) {
        super(Outcome.Benefit);
        this.hand = hand;
        staticText = "Choose target noncreature spell an opponent controls. That player may exile it. "
                + "If they don't, you may cast a noncreature spell from your hand without paying its mana cost";
    }

    private BrazenBluffEffect(final BrazenBluffEffect effect) {
        super(effect);
        this.hand = effect.hand;
    }

    @Override
    public BrazenBluffEffect copy() {
        return new BrazenBluffEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Spell spell = game.getSpell(getTargetPointer().getFirst(game, source));
        if (spell == null) {
            return false;
        }
        Player opponent = game.getPlayer(spell.getControllerId());
        if (opponent != null && opponent.chooseUse(Outcome.Neutral, "Exile " + spell.getLogName() + '?', source, game)
                && new ExileTargetEffect().setTargetPointer(new FixedTarget(spell.getId())).apply(game, source)) {
            return true;
        }
        return new CastFromHandForFreeEffect(hand).apply(game, source);
    }
}
