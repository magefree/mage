package mage.cards.h;

import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.Effects;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.AttachEffect;
import mage.abilities.effects.common.combat.CantAttackBlockAttachedEffect;
import mage.abilities.effects.common.continuous.GainAbilityWithAttachmentEffect;
import mage.abilities.keyword.EnchantAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.AttachmentType;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.TimingRule;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.Targets;
import mage.target.common.TargetCreaturePermanent;

import java.util.Optional;
import java.util.UUID;

/**
 *
 * @author weirddan455
 */
public final class HoldForRansom extends CardImpl {

    public HoldForRansom(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{1}{W}");

        this.subtype.add(SubType.AURA);

        // Enchant creature
        TargetPermanent auraTarget = new TargetCreaturePermanent();
        this.getSpellAbility().addTarget(auraTarget);
        this.getSpellAbility().addEffect(new AttachEffect(Outcome.Removal));
        this.addAbility(new EnchantAbility(auraTarget));

        // Enchanted creature can't attack or block and has "{7}: Hold for Ransom's controller sacrifices it and draws a card. Activate only as a sorcery."
        Ability ability = new SimpleStaticAbility(new CantAttackBlockAttachedEffect(AttachmentType.AURA));
        ability.addEffect(new GainAbilityWithAttachmentEffect(
                "and has \"{7}: {this}'s controller sacrifices it and draws a card. Activate only as a sorcery.\"",
                new Effects(new HoldForRansomSacrificeEffect()), new Targets(), null,
                activatedAbility -> activatedAbility.setTiming(TimingRule.SORCERY),
                new GenericManaCost(7)
        ));
        this.addAbility(ability);
    }

    private HoldForRansom(final HoldForRansom card) {
        super(card);
    }

    @Override
    public HoldForRansom copy() {
        return new HoldForRansom(this);
    }
}

class HoldForRansomSacrificeEffect extends OneShotEffect {

    HoldForRansomSacrificeEffect() {
        super(Outcome.Sacrifice);
    }

    private HoldForRansomSacrificeEffect(final HoldForRansomSacrificeEffect effect) {
        super(effect);
    }

    @Override
    public HoldForRansomSacrificeEffect copy() {
        return new HoldForRansomSacrificeEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent aura = (Permanent) getValue("attachedPermanent");
        if (aura == null) {
            return false;
        }
        Player auraController = game.getPlayer(aura.getControllerId());
        aura.sacrifice(source, game);
        if (auraController != null) {
            auraController.drawCards(1, source, game);
        }
        return true;
    }

    @Override
    public String getText(Mode mode) {
        return Optional.ofNullable((Permanent) getValue("attachedPermanent"))
                .map(MageObject::getName)
                .orElse("Hold for Ransom") +
                "'s controller sacrifices it and draws a card";
    }
}
