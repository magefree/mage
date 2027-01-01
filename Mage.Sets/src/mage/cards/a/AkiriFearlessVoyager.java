package mage.cards.a;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AttacksPlayerWithCreaturesTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.mana.ColoredManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.keyword.IndestructibleAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.filter.FilterPermanent;
import mage.filter.StaticFilters;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.predicate.permanent.AttachedToPredicate;
import mage.filter.predicate.permanent.EquippedPredicate;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.targetpointer.FixedTarget;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class AkiriFearlessVoyager extends CardImpl {

    private static final FilterControlledCreaturePermanent filter
            = new FilterControlledCreaturePermanent("equipped creatures");

    static {
        filter.add(EquippedPredicate.instance);
    }

    public AkiriFearlessVoyager(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{R}{W}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.KOR);
        this.subtype.add(SubType.WARRIOR);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // Whenever you attack a player with one or more equipped creatures, draw a card.
        this.addAbility(new AttacksPlayerWithCreaturesTriggeredAbility(
                new DrawCardSourceControllerEffect(1), filter, SetTargetPointer.NONE
        ).setTriggerPhrase("Whenever you attack a player with one or more equipped creatures, "));

        // {W}: You may unattach an Equipment from a creature you control. If you do, tap that creature and it gains indestructible until end of turn.
        this.addAbility(new SimpleActivatedAbility(
                new AkiriFearlessVoyagerEffect(), new ColoredManaCost(ColoredManaSymbol.W)
        ));
    }

    private AkiriFearlessVoyager(final AkiriFearlessVoyager card) {
        super(card);
    }

    @Override
    public AkiriFearlessVoyager copy() {
        return new AkiriFearlessVoyager(this);
    }
}

class AkiriFearlessVoyagerEffect extends OneShotEffect {

    private static final FilterPermanent filter
            = new FilterPermanent(SubType.EQUIPMENT, "equipment attached to a creature you control");

    static {
        filter.add(new AttachedToPredicate(StaticFilters.FILTER_CONTROLLED_CREATURE));
    }

    AkiriFearlessVoyagerEffect() {
        super(Outcome.Benefit);
        staticText = "You may unattach an Equipment from a creature you control. " +
                "If you do, tap that creature and it gains indestructible until end of turn.";
    }

    private AkiriFearlessVoyagerEffect(final AkiriFearlessVoyagerEffect effect) {
        super(effect);
    }

    @Override
    public AkiriFearlessVoyagerEffect copy() {
        return new AkiriFearlessVoyagerEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }
        TargetPermanent target = new TargetPermanent(1, 1, filter, true);
        if (!target.canChoose(source.getControllerId(), source, game)
                || !player.chooseUse(outcome, "Unnattach an equipment from a creature you control?", source, game)) {
            return false;
        }
        player.choose(outcome, target, source, game);
        Permanent equipment = game.getPermanent(target.getFirstTarget());
        if (equipment == null) {
            return false;
        }
        Permanent creature = game.getPermanent(equipment.getAttachedTo());
        if (creature == null) {
            return false;
        }
        creature.removeAttachment(equipment.getId(), source, game);
        creature.tap(source, game);
        game.addEffect(new GainAbilityTargetEffect(
                IndestructibleAbility.getInstance(), Duration.EndOfTurn
        ).setTargetPointer(new FixedTarget(creature, game)), source);
        return true;
    }
}
