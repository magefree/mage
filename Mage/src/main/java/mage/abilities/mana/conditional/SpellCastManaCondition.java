package mage.abilities.mana.conditional;

import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.condition.Condition;
import mage.abilities.costs.Cost;
import mage.cards.Card;
import mage.filter.FilterSpell;
import mage.game.Game;
import mage.game.command.Commander;
import mage.game.stack.Spell;
import mage.game.stack.StackObject;

import java.util.UUID;

/**
 * @author LevelX2, JayDi85
 */
public class SpellCastManaCondition extends ManaCondition implements Condition {

    private final FilterSpell filter;

    public SpellCastManaCondition(FilterSpell filter) {
        this.filter = filter;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        if (source instanceof SpellAbility && !source.isActivated()) {
            MageObject object = game.getObject(source);
            if ((object instanceof StackObject)) {
                return filter.match((StackObject) object, source.getControllerId(), source, game);
            }

            // checking mana without real cast
            if (game.inCheckPlayableState()) {
                Spell spell = null;
                Card cardToCast = ((SpellAbility) source).getCharacteristics(game);
                if (object instanceof Card) {
                    spell = new Spell(
                            cardToCast != null ? cardToCast : (Card) object,
                            (SpellAbility) source.copy(), source.getControllerId(),
                            game.getState().getZone(source.getSourceId()), game
                    );
                } else if (object instanceof Commander) {
                    spell = new Spell(
                            cardToCast != null ? cardToCast : ((Commander) object).getSourceObject(),
                            (SpellAbility) source.copy(), source.getControllerId(),
                            game.getState().getZone(source.getSourceId()), game
                    );
                }
                return filter.match(spell, source.getControllerId(), source, game);
            }
        }
        return false;
    }

    @Override
    public boolean apply(Game game, Ability source, UUID originalId, Cost costToPay) {
        return apply(game, source);
    }
}
