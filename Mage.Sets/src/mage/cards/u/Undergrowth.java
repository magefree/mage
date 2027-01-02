package mage.cards.u;

import mage.ObjectColor;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.StaticAbility;
import mage.abilities.costs.OptionalAdditionalCost;
import mage.abilities.costs.OptionalAdditionalCostImpl;
import mage.abilities.costs.OptionalAdditionalSourceCosts;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.PreventAllDamageByAllPermanentsEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.mageobject.ColorPredicate;
import mage.game.Game;
import mage.players.Player;
import mage.util.CardUtil;

import java.util.UUID;

public final class Undergrowth extends CardImpl {

    public Undergrowth(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.INSTANT}, "{G}");

        // As an additional cost to cast this spell, you may pay {2}{R}.
        this.addAbility(new UndergrowthAdditionalCostAbility());

        // Prevent all combat damage that would be dealt this turn. If this spell's additional cost was paid, this effect doesn't affect combat damage that would be dealt by red creatures.
        this.getSpellAbility().addEffect(new UndergrowthEffect());
    }

    private Undergrowth(final Undergrowth card) {
        super(card);
    }

    @Override
    public Undergrowth copy() {
        return new Undergrowth(this);
    }
}

class UndergrowthAdditionalCostAbility extends StaticAbility implements OptionalAdditionalSourceCosts {

    static final String ADDITIONAL_COST_KEY = "undergrowthAdditionalCostPaid";
    private final OptionalAdditionalCost additionalCost;

    UndergrowthAdditionalCostAbility() {
        super(Zone.STACK, null);
        this.additionalCost = new OptionalAdditionalCostImpl(
                "As an additional cost to cast this spell, you may pay {2}{R}",
                "",
                new ManaCostsImpl<>("{2}{R}")
        );
        this.additionalCost.setRepeatable(false);
        this.setRuleAtTheTop(true);
    }

    private UndergrowthAdditionalCostAbility(final UndergrowthAdditionalCostAbility ability) {
        super(ability);
        this.additionalCost = ability.additionalCost.copy();
    }

    @Override
    public UndergrowthAdditionalCostAbility copy() {
        return new UndergrowthAdditionalCostAbility(this);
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
        if (additionalCost.canPay(ability, this, ability.getControllerId(), game)
                && player.chooseUse(Outcome.Benefit, "Pay additional cost {2}{R} so red creatures still deal combat damage?", ability, game)) {
            additionalCost.activate();
            ability.addCost(additionalCost.copy());
            ability.setCostsTag(ADDITIONAL_COST_KEY, null);
        }
    }

    @Override
    public String getCastMessageSuffix() {
        return additionalCost.getCastSuffixMessage(0);
    }

    @Override
    public String getRule() {
        return "As an additional cost to cast this spell, you may pay {2}{R}.";
    }
}

class UndergrowthEffect extends OneShotEffect {

    private static final FilterCreaturePermanent filterNonRed = new FilterCreaturePermanent("nonred creatures");

    static {
        filterNonRed.add(Predicates.not(new ColorPredicate(ObjectColor.RED)));
    }

    UndergrowthEffect() {
        super(Outcome.PreventDamage);
        staticText = "Prevent all combat damage that would be dealt this turn. " +
                "If this spell's additional cost was paid, this effect doesn't affect combat damage that would be dealt by red creatures";
    }

    private UndergrowthEffect(final UndergrowthEffect effect) {
        super(effect);
    }

    @Override
    public UndergrowthEffect copy() {
        return new UndergrowthEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        boolean paid = CardUtil.checkSourceCostsTagExists(game, source, UndergrowthAdditionalCostAbility.ADDITIONAL_COST_KEY);
        if (paid) {
            game.addEffect(new PreventAllDamageByAllPermanentsEffect(filterNonRed, Duration.EndOfTurn, true), source);
        } else {
            game.addEffect(new PreventAllDamageByAllPermanentsEffect(Duration.EndOfTurn, true), source);
        }
        return true;
    }
}
