package mage.cards.s;

import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.costs.VariableCost;
import mage.abilities.costs.mana.ColoredManaCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.costs.mana.ManaCost;
import mage.abilities.costs.mana.VariableManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.InfoEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.FilterMana;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetAnyTarget;
import mage.util.CardUtil;

import java.util.UUID;

/**
 * @author Johnny E. Hastings, JayDi85
 */
public final class SoulBurn extends CardImpl {

    private static final FilterMana filterBlackOrRed = new FilterMana();

    static {
        filterBlackOrRed.setBlack(true);
        filterBlackOrRed.setRed(true);
    }

    public SoulBurn(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{X}{2}{B}");

        // Spend only black or red mana on X.
        this.addAbility(new SimpleStaticAbility(
                Zone.ALL, new InfoEffect("Spend only black and/or red mana on X")).setRuleAtTheTop(true)
        );

        // Soul Burn deals X damage to any target. You gain life equal to the damage dealt for each black mana spent on X; not more life than the player's life total before Soul Burn dealt damage, or the creature's toughness.
        this.getSpellAbility().addTarget(new TargetAnyTarget());
        this.getSpellAbility().addEffect(new SoulBurnEffect());
        VariableCost variableCost = this.getSpellAbility().getManaCostsToPay().getVariableCosts().get(0);
        if (variableCost instanceof VariableManaCost) {
            ((VariableManaCost) variableCost).setColorFilter(filterBlackOrRed);
        }
    }

    private SoulBurn(final SoulBurn card) {
        super(card);
    }

    @Override
    public SoulBurn copy() {
        return new SoulBurn(this);
    }
}

class SoulBurnEffect extends OneShotEffect {

    SoulBurnEffect() {
        super(Outcome.Damage);
        staticText = "{this} deals X damage to any target. You gain life equal to the damage dealt, " +
                "but not more than the amount of {B} spent on X, the player's life total before the damage was dealt, " +
                "the planeswalker's loyalty before the damage was dealt, or the creature's toughness.";
    }

    private SoulBurnEffect(final SoulBurnEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        int totalXAmount = CardUtil.getSourceCostsTag(game, source, "X", 0);
        if (totalXAmount <= 0) {
            return true;
        }

        // Track actual mana spent on the restricted X portion vs fixed costs so cost reductions/increases
        // never distort X damage or grant life for unspent black mana.
        int paidOnX = 0;
        int blackPaidOnColored = 0;
        for (ManaCost manaCost : source.getManaCostsToPay()) {
            if (manaCost instanceof GenericManaCost && manaCost.hasColorFilter()) {
                paidOnX += manaCost.getUsedManaToPay().count();
            } else if (manaCost instanceof ColoredManaCost) {
                blackPaidOnColored += manaCost.getUsedManaToPay().getBlack();
            }
        }
        Mana totalUsed = source.getManaCostsToPay().getUsedManaToPay();
        int totalPaid = totalUsed.count();
        int blackRemaining = Math.max(0, totalUsed.getBlack() - blackPaidOnColored);
        int nonBlackRemaining = Math.max(0, totalPaid - totalUsed.getBlack());
        int nonXGenericPaid = Math.max(0, totalPaid - blackPaidOnColored - paidOnX);
        int blackRequiredForNonX = Math.max(0, nonXGenericPaid - nonBlackRemaining);
        int lifetogain = Math.min(paidOnX, Math.max(0, blackRemaining - blackRequiredForNonX));
        Permanent permanent = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (permanent != null) {
            if (permanent.isCreature(game)) {
                lifetogain = Math.min(permanent.getToughness().getValue(), lifetogain);
            } else if (permanent.isPlaneswalker(game)) {
                lifetogain = Math.min(permanent.getCounters(game).getCount(CounterType.LOYALTY), lifetogain);
            } else {
                return false;
            }
            permanent.damage(totalXAmount, source.getSourceId(), source, game);
        } else {
            Player player = game.getPlayer(getTargetPointer().getFirst(game, source));
            if (player == null) {
                return false;
            }
            lifetogain = Math.min(player.getLife(), lifetogain);
            player.damage(totalXAmount, source.getSourceId(), source, game);
        }
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        controller.gainLife(lifetogain, game, source);
        return true;
    }

    @Override
    public SoulBurnEffect copy() {
        return new SoulBurnEffect(this);
    }

}
