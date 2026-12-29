package mage.cards.c;

import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.condition.Condition;
import mage.abilities.effects.common.CastSourceTriggeredAbility;
import mage.abilities.effects.common.CopySourceSpellEffect;
import mage.abilities.effects.common.combat.CantBeBlockedSourceEffect;
import mage.abilities.effects.common.continuous.GainAbilityAttachedEffect;
import mage.abilities.keyword.EquipAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.AttachmentType;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.SubType;
import mage.game.Game;
import mage.game.permanent.Permanent;

import java.util.UUID;

public final class Combadge extends CardImpl {

    public Combadge(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{3}");
        this.subtype.add(SubType.COMMUNICATOR);
        this.subtype.add(SubType.EQUIPMENT);

        // When you cast this spell, copy it. (The copy becomes a token.)
        this.addAbility(new CastSourceTriggeredAbility(new CopySourceSpellEffect().setText("copy it"), false));

        // Equipped creature has "Whenever this creature attacks while you control another creature with a Communicator attached to it, this creature can't be blocked this turn."
        Ability attack = new AttacksTriggeredAbility(
                new CantBeBlockedSourceEffect(Duration.EndOfTurn).setText("this creature can't be blocked this turn")
        ).setTriggerPhrase("Whenever this creature attacks, ").withTriggerCondition(CombadgeCondition.INSTANCE);
        this.addAbility(new SimpleStaticAbility(new GainAbilityAttachedEffect(attack, AttachmentType.EQUIPMENT)));

        // Equip {2} ({2}: Attach to target creature you control. Equip only as a sorcery.)
        this.addAbility(new EquipAbility(2));
    }

    private Combadge(final Combadge card) {
        super(card);
    }

    @Override
    public Combadge copy() {
        return new Combadge(this);
    }
}

enum CombadgeCondition implements Condition {
    INSTANCE;

    @Override
    public String toString() {
        return "you control another creature with a Communicator attached to it";
    }

    @Override
    public boolean apply(Game game, Ability source) {
        for (Permanent permanent : game.getBattlefield().getAllActivePermanents(source.getControllerId())) {
            if (permanent.getId().equals(source.getSourceId()) || !permanent.isCreature(game)) {
                continue;
            }
            for (UUID id : permanent.getAttachments()) {
                Permanent attached = game.getPermanent(id);
                if (attached != null && attached.hasSubtype(SubType.COMMUNICATOR, game)) {
                    return true;
                }
            }
        }
        return false;
    }
}
