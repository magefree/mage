
package mage.abilities.effects.common;

import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.effects.ContinuousEffect;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.cards.Card;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.common.TargetControlledCreaturePermanent;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;

import mage.ApprovingObject;

/**
 * 702.99
 * Cipher
 * <p>
 * 702.99a
 * Cipher appears on some instants and sorceries. It represents two abilities. The first is a
 * spell ability that functions while the spell with cipher is on the stack. The second is a
 * static ability that functions while the card with cipher is in the exile zone. "Cipher" means
 * "If this spell is represented by a card, you may exile this card encoded on a creature you
 * control" and "For as long as this card is encoded on that creature, that creature has 'Whenever
 * this creature deals combat damage to a player, you may copy the encoded card and you may cast
 * the copy without paying its mana cost.'"
 * <p>
 * 702.99b
 * The term "encoded" describes the relationship between the card with cipher while in the exile
 * zone and the creature chosen when the spell represented by that card resolves.
 * <p>
 * 702.99c
 * The card with cipher remains encoded on the chosen creature as long as the card with cipher
 * remains exiled and the creature remains on the battlefield. The card remains encoded on that
 * object even if it changes controller or stops being a creature, as long as it remains on the
 * battlefield.
 * <p>
 * TODO: Implement Cipher as two static abilities concerning the rules.
 *
 * @author LevelX2
 */
public class CipherEffect extends OneShotEffect {

    public CipherEffect() {
        super(Outcome.Copy);
        staticText = "<br><br/>Cipher <i>(Then you may exile this spell card encoded on a creature you control. Whenever that creature deals combat damage to a player, its controller may cast a copy of the encoded card without paying its mana cost.)</i>";
    }

    protected CipherEffect(final CipherEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        // 702.99a: "If this spell is represented by a card, you may exile this card encoded on a creature you control"
        Spell spell = game.getStack().getSpell(source.getId());
        if (spell == null || spell.isCopy()) {
            return true;
        }
        TargetControlledCreaturePermanent target = new TargetControlledCreaturePermanent();
        target.withNotTarget(true);
        if (target.canChoose(source.getControllerId(), source, game)
                && controller.chooseUse(outcome, "Cipher this spell to a creature?", source, game)) {
            controller.chooseTarget(outcome, target, source, game);
            Card sourceCard = spell.getMainCard();
            Permanent targetCreature = game.getPermanent(target.getFirstTarget());
            if (targetCreature != null && sourceCard != null) {
                if (controller.moveCards(spell, Zone.EXILED, source, game)
                        && Zone.EXILED.equals(game.getState().getZone(sourceCard.getId()))) {
                    String ruleText = "you may cast a copy of " + sourceCard.getLogName() + " without paying its mana cost";
                    Ability ability = new DealsCombatDamageToAPlayerTriggeredAbility(new CipherStoreEffect(sourceCard.getId(), ruleText), true);
                    ContinuousEffect effect = new GainAbilityTargetEffect(ability, Duration.Custom);
                    effect.setTargetPointer(new FixedTarget(target.getFirstTarget(), game));
                    game.addEffect(effect, source);
                    if (!game.isSimulation()) {
                        game.informPlayers(sourceCard.getLogName() + ": Spell ciphered to " + targetCreature.getLogName());
                    }
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    @Override
    public CipherEffect copy() {
        return new CipherEffect(this);
    }
}

class CipherStoreEffect extends OneShotEffect {

    private final UUID cipherCardId;

    public CipherStoreEffect(UUID cipherCardId, String ruleText) {
        super(Outcome.Copy);
        this.cipherCardId = cipherCardId;
        staticText = ruleText;
    }

    protected CipherStoreEffect(final CipherStoreEffect effect) {
        super(effect);
        this.cipherCardId = effect.cipherCardId;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Card cipherCard = game.getCard(cipherCardId);
        if (cipherCard != null && controller != null) {
            Card copyCard = game.copyCard(cipherCard, source, controller.getId());
            SpellAbility ability = copyCard.getSpellAbility();
            // remove the cipher effect from the copy
            ability.getEffects().removeIf(CipherEffect.class::isInstance);
            controller.cast(ability, game, true, new ApprovingObject(source, game));

        }

        return false;
    }

    @Override
    public CipherStoreEffect copy() {
        return new CipherStoreEffect(this);
    }
}
