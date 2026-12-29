package mage.cards.k;

import mage.MageInt;
import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.common.AsEntersBattlefieldAbility;
import mage.abilities.effects.common.ChooseACardNameEffect;
import mage.abilities.effects.common.LoseLifeTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.stack.StackAbility;
import mage.game.stack.StackObject;
import mage.target.targetpointer.FixedTarget;
import mage.util.CardUtil;

import java.util.UUID;

public final class KaiWinnFaithlessLeader extends CardImpl {

    public KaiWinnFaithlessLeader(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{B}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.BAJORAN);
        this.subtype.add(SubType.CLERIC);
        this.power = new MageInt(3);
        this.toughness = new MageInt(1);

        // As Kai Winn enters, choose a nonland card name.
        this.addAbility(new AsEntersBattlefieldAbility(
                new ChooseACardNameEffect(ChooseACardNameEffect.TypeOfName.NON_LAND_NAME)
        ));

        // Whenever an opponent casts a spell with the chosen name or activates an ability of a source with the chosen name, that player loses 3 life.
        this.addAbility(new KaiWinnTriggeredAbility());
    }

    private KaiWinnFaithlessLeader(final KaiWinnFaithlessLeader card) {
        super(card);
    }

    @Override
    public KaiWinnFaithlessLeader copy() {
        return new KaiWinnFaithlessLeader(this);
    }
}

class KaiWinnTriggeredAbility extends TriggeredAbilityImpl {

    KaiWinnTriggeredAbility() {
        super(Zone.BATTLEFIELD, new LoseLifeTargetEffect(3).setText("that player loses 3 life"));
        setTriggerPhrase("Whenever an opponent casts a spell with the chosen name or activates an ability of a source with the chosen name, ");
    }

    private KaiWinnTriggeredAbility(final KaiWinnTriggeredAbility ability) {
        super(ability);
    }

    @Override
    public KaiWinnTriggeredAbility copy() {
        return new KaiWinnTriggeredAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.SPELL_CAST
                || event.getType() == GameEvent.EventType.ACTIVATED_ABILITY;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (!game.getOpponents(getControllerId()).contains(event.getPlayerId())) {
            return false;
        }
        String chosen = (String) game.getState().getValue(getSourceId().toString() + ChooseACardNameEffect.INFO_KEY);
        MageObject object;
        if (event.getType() == GameEvent.EventType.SPELL_CAST) {
            object = game.getSpell(event.getTargetId());
        } else {
            StackObject stack = game.getStack().getStackObject(event.getTargetId());
            if (stack instanceof StackAbility) {
                Ability ability = (StackAbility) stack;
                object = ability.getZone() == Zone.BATTLEFIELD
                        ? ability.getSourcePermanentOrLKI(game) : ability.getSourceObject(game);
            } else {
                object = game.getPermanentOrLKIBattlefield(event.getSourceId());
                if (object == null) {
                    object = game.getObject(event.getSourceId());
                }
            }
        }
        if (chosen == null || object == null || !CardUtil.haveSameNames(object, chosen, game)) {
            return false;
        }
        getEffects().setTargetPointer(new FixedTarget(event.getPlayerId()));
        return true;
    }
}
