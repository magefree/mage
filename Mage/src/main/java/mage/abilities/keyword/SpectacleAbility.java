package mage.abilities.keyword;

import mage.ApprovingObject;
import mage.MageIdentifier;
import mage.abilities.SpellAbility;
import mage.abilities.costs.mana.ManaCost;
import mage.abilities.dynamicvalue.common.OpponentsLostLifeCount;
import mage.abilities.hint.common.OpponentsLostLifeHint;
import mage.cards.Card;
import mage.constants.SpellAbilityType;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.game.Game;

import java.util.Set;
import java.util.UUID;

/**
 * @author TheElk801
 */
public class SpectacleAbility extends SpellAbility {

    public static final String SPECTACLE_ACTIVATION_VALUE_KEY = "spectacleActivation";

    private final String rule;

    public SpectacleAbility(Card card, ManaCost spectacleCosts) {
        super(card.getSpellAbility());
        // verify check: spectacle copies the main spell ability, so it must be added after all spell's effects and targets
        if (card.isInstantOrSorcery() && this.getEffects().isEmpty()) {
            throw new IllegalArgumentException("Wrong code usage: spectacle ability must be added after spell's effects - " + card.getName());
        }
        if (card.hasSubtype(SubType.AURA, null) && (this.getTargets().isEmpty() || this.getEffects().isEmpty())) {
            throw new IllegalArgumentException("Wrong code usage: spectacle ability must be added after the aura target and effects - " + card.getName());
        }
        this.newId();
        this.setCardName(card.getName() + " with spectacle");
        zone = Zone.HAND;
        spellAbilityType = SpellAbilityType.BASE_ALTERNATE;

        this.clearManaCosts();
        this.clearManaCostsToPay();
        this.addCost(spectacleCosts.copy());

        this.setRuleAtTheTop(true);
        this.rule = "Spectacle " + spectacleCosts.getText()
                + " <i>(You may cast this spell for its spectacle cost rather than its mana cost if an opponent lost life this turn.)</i>";
        this.addHint(OpponentsLostLifeHint.instance);
    }

    protected SpectacleAbility(final SpectacleAbility ability) {
        super(ability);
        this.rule = ability.rule;
    }

    @Override
    public ActivationStatus canActivate(UUID playerId, Game game) {
        if (OpponentsLostLifeCount.instance.calculate(game, playerId) > 0
                && super.canActivate(playerId, game).canActivate()) {
            return new ActivationStatus(new ApprovingObject(this, game));
        }
        return ActivationStatus.getFalse();
    }

    @Override
    public boolean activate(Game game, Set<MageIdentifier> allowedIdentifiers, boolean noMana) {
        if (super.activate(game, allowedIdentifiers, noMana)) {
            this.setCostsTag(SPECTACLE_ACTIVATION_VALUE_KEY, null);
            return true;
        }
        return false;
    }

    @Override
    public SpectacleAbility copy() {
        return new SpectacleAbility(this);
    }

    @Override
    public String getRule(boolean all) {
        return getRule();
    }

    @Override
    public String getRule() {
        return rule;
    }

}
