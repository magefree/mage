package mage.cards.k;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.combat.GoadTargetEffect;
import mage.abilities.effects.common.counter.AddCountersTargetEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;
import mage.target.common.TargetControlledCreaturePermanent;
import mage.target.targetpointer.FixedTargets;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class KangSuspiciousCaptain extends CardImpl {

    public KangSuspiciousCaptain(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{R}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.KLINGON, SubType.WARRIOR, SubType.OFFICER);
        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // When Kang enters, choose target creature an opponent controls. Kang and that creature are goaded for as long as you control Kang. (They attack each combat if able and attack a player other than you if able.)
        Ability enters = new EntersBattlefieldTriggeredAbility(new KangGoadPairEffect());
        enters.addTarget(new TargetPermanent(StaticFilters.FILTER_OPPONENTS_PERMANENT_CREATURE));
        this.addAbility(enters);

        // Whenever one or more goaded creatures attack, put a +1/+1 counter on target creature you control.
        this.addAbility(new KangAttackTriggeredAbility());
    }

    private KangSuspiciousCaptain(final KangSuspiciousCaptain card) {
        super(card);
    }

    @Override
    public KangSuspiciousCaptain copy() {
        return new KangSuspiciousCaptain(this);
    }
}

final class KangGoadPairEffect extends OneShotEffect {

    KangGoadPairEffect() {
        super(Outcome.Detriment);
        staticText = "choose target creature an opponent controls. "
                + "{this} and that creature are goaded for as long as you control {this}";
    }

    private KangGoadPairEffect(final KangGoadPairEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent kang = source.getSourcePermanentIfItStillExists(game);
        if (kang == null || !kang.isControlledBy(source.getControllerId())) {
            return false;
        }
        List<Permanent> permanents = new ArrayList<>();
        permanents.add(kang);
        Permanent target = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (target != null) {
            permanents.add(target);
        }
        game.addEffect(new KangGoadDuration().setTargetPointer(new FixedTargets(permanents, game)), source);
        return true;
    }

    @Override
    public KangGoadPairEffect copy() {
        return new KangGoadPairEffect(this);
    }
}

final class KangGoadDuration extends GoadTargetEffect {

    KangGoadDuration() {
        super(Duration.Custom);
    }

    private KangGoadDuration(final KangGoadDuration effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent kang = source.getSourcePermanentIfItStillExists(game);
        if (kang == null || !kang.isControlledBy(source.getControllerId())) {
            discard();
            return false;
        }
        return super.apply(game, source);
    }

    @Override
    public KangGoadDuration copy() {
        return new KangGoadDuration(this);
    }
}

final class KangAttackTriggeredAbility extends TriggeredAbilityImpl {

    KangAttackTriggeredAbility() {
        super(Zone.BATTLEFIELD, new AddCountersTargetEffect(CounterType.P1P1.createInstance()), false);
        setTriggerPhrase("Whenever one or more goaded creatures attack, ");
        addTarget(new TargetControlledCreaturePermanent());
    }

    private KangAttackTriggeredAbility(final KangAttackTriggeredAbility ability) {
        super(ability);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.DECLARED_ATTACKERS;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        return game.getCombat().getAttackers().stream().map(game::getPermanent)
                .filter(Objects::nonNull).anyMatch(attacker -> !attacker.getGoadingPlayers().isEmpty());
    }

    @Override
    public KangAttackTriggeredAbility copy() {
        return new KangAttackTriggeredAbility(this);
    }
}
