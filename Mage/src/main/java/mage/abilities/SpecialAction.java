package mage.abilities;

import mage.abilities.costs.mana.ActivationManaAbilityStep;
import mage.abilities.costs.mana.AlternateManaPaymentAbility;
import mage.abilities.costs.mana.ManaCost;
import mage.abilities.mana.ManaOptions;
import mage.constants.AbilityType;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.stack.Spell;
import mage.game.stack.StackObject;

import java.util.UUID;

/**
 * @author BetaSteward_at_googlemail.com, JayDi85
 */
public abstract class SpecialAction extends ActivatedAbilityImpl {

    private final AlternateManaPaymentAbility manaAbility; // mana actions generates on every pay cycle, no need to copy it

    public SpecialAction() {
        this(Zone.ALL);
    }

    public SpecialAction(Zone zone) {
        this(zone, null);
    }

    public SpecialAction(Zone zone, AlternateManaPaymentAbility manaAbility) {
        super(AbilityType.SPECIAL_ACTION, zone);
        this.usesStack = false;
        this.manaAbility = manaAbility;
    }

    protected SpecialAction(final SpecialAction action) {
        super(action);
        this.manaAbility = action.manaAbility;
    }

    public boolean isManaAction() {
        return manaAbility != null;
    }

    /**
     * Whether mana abilities can no longer be activated for the spell after this action is used (convoke, delve, improvise).
     */
    public boolean endsManaAbilities() {
        return manaAbility != null && manaAbility.useOnActivationManaAbilityStep() == ActivationManaAbilityStep.AFTER;
    }

    public ManaOptions getManaOptions(UUID playerId, Ability source, Game game, ManaCost unpaid) {
        if (manaAbility != null) {
            return manaAbility.getManaOptions(playerId, source, game, unpaid);
        }
        return null;
    }

    @Override
    public ActivationStatus canActivate(UUID playerId, Game game) {
        if (isManaAction()) {
            // limit play mana abilities by steps
            int currentStepOrder = 0;
            StackObject stackObject = game.getStack().getFirstOrNull();
            if (stackObject instanceof Spell) {
                currentStepOrder = ((Spell) stackObject).getCurrentActivatingManaAbilitiesStep().getStepOrder();
            }
            if (currentStepOrder > manaAbility.useOnActivationManaAbilityStep().getStepOrder()) {
                return ActivationStatus.getFalse();
            }
        }
        return super.canActivate(playerId, game);
    }
}
