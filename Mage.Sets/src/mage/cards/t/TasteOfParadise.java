package mage.cards.t;

import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.StaticAbility;
import mage.abilities.costs.OptionalAdditionalCost;
import mage.abilities.costs.OptionalAdditionalCostImpl;
import mage.abilities.costs.OptionalAdditionalSourceCosts;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.players.Player;
import mage.util.CardUtil;

import java.util.UUID;

public final class TasteOfParadise extends CardImpl {

    public TasteOfParadise(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.SORCERY}, "{3}{G}");

        // As an additional cost to cast this spell, you may pay {1}{G} any number of times.
        this.addAbility(new TasteOfParadiseAdditionalCostAbility());

        // You gain 3 life plus an additional 3 life for each additional {1}{G} you paid.
        this.getSpellAbility().addEffect(new TasteOfParadiseEffect());
    }

    private TasteOfParadise(final TasteOfParadise card) {
        super(card);
    }

    @Override
    public TasteOfParadise copy() {
        return new TasteOfParadise(this);
    }
}

class TasteOfParadiseAdditionalCostAbility extends StaticAbility implements OptionalAdditionalSourceCosts {

    static final String ADDITIONAL_COUNT_KEY = "tasteOfParadiseAdditionalCount";
    private final OptionalAdditionalCost additionalCost;

    TasteOfParadiseAdditionalCostAbility() {
        super(Zone.STACK, null);
        this.additionalCost = new OptionalAdditionalCostImpl(
                "As an additional cost to cast this spell, you may pay {1}{G} any number of times",
                "",
                new ManaCostsImpl<>("{1}{G}")
        );
        this.additionalCost.setRepeatable(true);
        this.setRuleAtTheTop(true);
    }

    private TasteOfParadiseAdditionalCostAbility(final TasteOfParadiseAdditionalCostAbility ability) {
        super(ability);
        this.additionalCost = ability.additionalCost.copy();
    }

    @Override
    public TasteOfParadiseAdditionalCostAbility copy() {
        return new TasteOfParadiseAdditionalCostAbility(this);
    }

    @Override
    public void addOptionalAdditionalCosts(Ability ability, Game game) {
        if (!(ability instanceof SpellAbility)) {
            return;
        }
        Player player = game.getPlayer(ability.getControllerId());
        if (player == null) {
            return;
        }
        additionalCost.reset();
        int count = 0;
        // AIDontUseIt - same as kicker or replicate, AI would pay it without end
        while (additionalCost.canPay(ability, this, ability.getControllerId(), game)
                && player.chooseUse(Outcome.AIDontUseIt, "Pay additional {1}{G} to gain 3 more life? (Paid " + count + " times)", ability, game)) {
            additionalCost.activate();
            ability.addCost(additionalCost.copy());
            count++;
        }
        if (count > 0) {
            ability.setCostsTag(ADDITIONAL_COUNT_KEY, count);
        }
    }

    @Override
    public String getCastMessageSuffix() {
        return additionalCost.getCastSuffixMessage(0);
    }

    @Override
    public String getRule() {
        return "As an additional cost to cast this spell, you may pay {1}{G} any number of times.";
    }
}

class TasteOfParadiseEffect extends OneShotEffect {

    TasteOfParadiseEffect() {
        super(Outcome.GainLife);
        staticText = "You gain 3 life plus an additional 3 life for each additional {1}{G} you paid";
    }

    private TasteOfParadiseEffect(final TasteOfParadiseEffect effect) {
        super(effect);
    }

    @Override
    public TasteOfParadiseEffect copy() {
        return new TasteOfParadiseEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        int timesPaid = CardUtil.getSourceCostsTag(game, source, TasteOfParadiseAdditionalCostAbility.ADDITIONAL_COUNT_KEY, 0);
        int amount = 3 + 3 * timesPaid;
        controller.gainLife(amount, game, source);
        return true;
    }
}
