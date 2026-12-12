package mage.abilities.keyword;

import mage.abilities.Ability;
import mage.abilities.StaticAbility;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.hint.common.DayNightHint;
import mage.cards.Card;
import mage.cards.DoubleFacedCard;
import mage.constants.*;
import mage.game.Game;

/**
 * @author TheElk801
 */
public class NightboundAbility extends StaticAbility {

    public NightboundAbility() {
        super(Zone.BATTLEFIELD, new NightboundEffect());
        this.addHint(DayNightHint.instance);
    }

    private NightboundAbility(final NightboundAbility ability) {
        super(ability);
    }

    @Override
    public String getRule() {
        return "nightbound <i>(If a player casts at least two spells during their own turn, it becomes day next turn.)</i>";
    }

    @Override
    public NightboundAbility copy() {
        return new NightboundAbility(this);
    }

    public static boolean checkCard(Card card, Game game) {
        if (card == null || !game.checkDayNight(false)) {
            return false;
        }
        Card mainCard = card.getMainCard();
        return mainCard instanceof DoubleFacedCard
                && ((DoubleFacedCard) mainCard).getLeftHalfCard().getAbilities().containsClass(DayboundAbility.class);
    }
}

class NightboundEffect extends ContinuousEffectImpl {

    NightboundEffect() {
        super(Duration.WhileOnBattlefield, Layer.PlayerEffects, SubLayer.NA, Outcome.Benefit);
    }

    private NightboundEffect(final NightboundEffect effect) {
        super(effect);
    }

    @Override
    public NightboundEffect copy() {
        return new NightboundEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        if (!game.hasDayNight()) {
            // 702.145f
            // Any time a player controls a permanent that is back face up with nightbound and it’s day,
            // that player transforms that permanent. This happens immediately and isn’t a state-based action.
            game.setDaytime(false);
        }
        return true;
    }
}
