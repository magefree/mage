package mage.cards.s;

import java.util.UUID;

import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.PermanentsOnBattlefieldCount;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CastSourceTriggeredAbility;
import mage.abilities.effects.common.CopySourceSpellEffect;
import mage.abilities.effects.common.continuous.GainAbilityAttachedEffect;
import mage.abilities.hint.Hint;
import mage.abilities.hint.ValueHint;
import mage.abilities.keyword.EquipAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.AttachmentType;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.predicate.Predicate;
import mage.filter.predicate.mageobject.AnotherPredicate;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetCard;
import mage.target.common.TargetCardInHand;

/**
 *
 * @author muz
 */
public final class StarfleetCommunicator extends CardImpl {

    private static final FilterControlledCreaturePermanent filter
        = new FilterControlledCreaturePermanent("other creatures you control with a Communicator attached to them");

    static {
        // The granted ability's source is the equipped creature, so this excludes it.
        filter.add(AnotherPredicate.instance);
        filter.add(CommunicatorAttachedPredicate.instance);
    }

    private static final DynamicValue xValue = new PermanentsOnBattlefieldCount(filter);
    private static final Hint hint = new ValueHint("Other creatures you control with a Communicator attached", xValue);

    public StarfleetCommunicator(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{3}");

        this.subtype.add(SubType.COMMUNICATOR);
        this.subtype.add(SubType.EQUIPMENT);

        // When you cast this spell, copy it.
        this.addAbility(new CastSourceTriggeredAbility(new CopySourceSpellEffect().setText("copy it")));

        // Equipped creature has "Whenever this creature attacks, draw X cards, then you may put up to X land cards from your hand onto the battlefield tapped, where X is the number of other creatures you control with a Communicator attached to them."
        this.addAbility(new SimpleStaticAbility(new GainAbilityAttachedEffect(
            new AttacksTriggeredAbility(new StarfleetCommunicatorEffect(xValue)).addHint(hint),
            AttachmentType.EQUIPMENT
        )));

        // Equip {1}
        this.addAbility(new EquipAbility(1));
    }

    private StarfleetCommunicator(final StarfleetCommunicator card) {
        super(card);
    }

    @Override
    public StarfleetCommunicator copy() {
        return new StarfleetCommunicator(this);
    }
}

class StarfleetCommunicatorEffect extends OneShotEffect {

    private final DynamicValue xValue;

    StarfleetCommunicatorEffect(DynamicValue xValue) {
        super(Outcome.Benefit);
        this.xValue = xValue;
        staticText = "draw X cards, then you may put up to X land cards from your hand onto the battlefield tapped, " +
            "where X is the number of other creatures you control with a Communicator attached to them";
    }

    private StarfleetCommunicatorEffect(final StarfleetCommunicatorEffect effect) {
        super(effect);
        this.xValue = effect.xValue.copy();
    }

    @Override
    public StarfleetCommunicatorEffect copy() {
        return new StarfleetCommunicatorEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        int count = xValue.calculate(game, source, this);
        if (count < 1) {
            return true;
        }
        controller.drawCards(count, source, game);
        game.processAction();
        TargetCard targetCard = new TargetCardInHand(0, count, StaticFilters.FILTER_CARD_LANDS);
        controller.choose(outcome, controller.getHand(), targetCard, source, game);
        controller.moveCards(new CardsImpl(targetCard.getTargets()).getCards(game), Zone.BATTLEFIELD, source, game, true, false, false, null);
        return true;
    }
}

enum CommunicatorAttachedPredicate implements Predicate<Permanent> {
    instance;

    @Override
    public boolean apply(Permanent creature, Game game) {
        return creature.getAttachments().stream()
            .map(game::getPermanent)
            .anyMatch(attachment -> attachment != null && attachment.hasSubtype(SubType.COMMUNICATOR, game));
    }

    @Override
    public String toString() {
        return "has a Communicator attached";
    }
}
