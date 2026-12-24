package mage.cards.e;

import mage.abilities.Ability;
import mage.abilities.common.DiesAttachedTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.effects.common.ExileTargetEffect;
import mage.abilities.effects.common.continuous.BoostEquippedEffect;
import mage.abilities.keyword.*;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.game.ExileZone;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.util.CardUtil;

import java.util.UUID;

/**
 * @author jeffwadsworth
 */
public final class EaterOfVirtue extends CardImpl {

    public EaterOfVirtue(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{1}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.EQUIPMENT);

        // Whenever equipped creature dies, exile it.
        this.addAbility(new DiesAttachedTriggeredAbility(
                new ExileTargetEffect().setToSourceExileZone(true).setText("exile it"),
                "equipped creature", false, true, SetTargetPointer.CARD));

        // Equipped creature gets +2/+0.
        this.addAbility(new SimpleStaticAbility(new BoostEquippedEffect(2, 0, Duration.WhileOnBattlefield)));

        // As long as a card exiled with Eater of Virtue has flying, equipped creature has flying. The same is true for first strike, double strike, deathtouch, haste, hexproof, indestructible, lifelink, menace, protection, reach, trample, and vigilance.
        this.addAbility(new SimpleStaticAbility(new EaterOfVirtueGainAbilityAttachedEffect()));

        // Equip {1}
        this.addAbility(new EquipAbility(Outcome.BoostCreature, new GenericManaCost(1), false));

    }

    private EaterOfVirtue(final EaterOfVirtue card) {
        super(card);
    }

    @Override
    public EaterOfVirtue copy() {
        return new EaterOfVirtue(this);
    }
}

class EaterOfVirtueGainAbilityAttachedEffect extends ContinuousEffectImpl {

    EaterOfVirtueGainAbilityAttachedEffect() {
        super(Duration.WhileOnBattlefield, Layer.AbilityAddingRemovingEffects_6, SubLayer.NA, Outcome.AddAbility);
        staticText = "As long as a card exiled with {this} has flying, equipped creature has flying. The same is true for first strike, double strike, deathtouch, haste, hexproof, indestructible, lifelink, menace, protection, reach, trample, and vigilance";
    }

    private EaterOfVirtueGainAbilityAttachedEffect(final EaterOfVirtueGainAbilityAttachedEffect effect) {
        super(effect);
    }

    @Override
    public EaterOfVirtueGainAbilityAttachedEffect copy() {
        return new EaterOfVirtueGainAbilityAttachedEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent eater = source.getSourcePermanentIfItStillExists(game);
        Permanent permanent = source.getPermanentSourceAttachedToIfItStillExists(game);
        if (eater == null || permanent == null) {
            return false;
        }
        // Keyed by this Eater object, so a returned Eater ignores cards it exiled before.
        ExileZone exileZone = game.getExile().getExileZone(
                CardUtil.getExileZoneId(game, eater.getId(), eater.getZoneChangeCounter(game)));
        if (exileZone == null) {
            return false;
        }
        for (Card card : exileZone.getCards(game)) {
            for (Ability a : card.getAbilities(game)) {
                // HexproofBaseAbility covers "hexproof from" as well as plain hexproof.
                if (a instanceof FlyingAbility
                        || a instanceof FirstStrikeAbility
                        || a instanceof DoubleStrikeAbility
                        || a instanceof DeathtouchAbility
                        || a instanceof HasteAbility
                        || a instanceof HexproofBaseAbility
                        || a instanceof IndestructibleAbility
                        || a instanceof LifelinkAbility
                        || a instanceof MenaceAbility
                        || a instanceof ProtectionAbility
                        || a instanceof ReachAbility
                        || a instanceof TrampleAbility
                        || a instanceof VigilanceAbility) {
                    permanent.addAbility(a, source.getSourceId(), game);
                }
            }
        }
        return true;
    }
}
