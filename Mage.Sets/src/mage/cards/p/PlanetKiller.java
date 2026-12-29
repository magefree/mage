package mage.cards.p;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AttacksEachCombatStaticAbility;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.IndestructibleAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.counters.CounterType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;

import java.util.UUID;

public final class PlanetKiller extends CardImpl {

    public PlanetKiller(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT, CardType.CREATURE}, "{8}");
        this.addSubType(SubType.CONSTRUCT);
        this.power = new MageInt(9);
        this.toughness = new MageInt(9);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Indestructible
        this.addAbility(IndestructibleAbility.getInstance());

        // This creature attacks each combat if able.
        this.addAbility(new AttacksEachCombatStaticAbility());

        // Whenever this creature deals combat damage to a player, put a +1/+1 counter on it for each land that player controls.
        this.addAbility(new DealsCombatDamageToAPlayerTriggeredAbility(new PlanetKillerCountersEffect(), false, true));
    }

    private PlanetKiller(final PlanetKiller card) {
        super(card);
    }

    @Override
    public PlanetKiller copy() {
        return new PlanetKiller(this);
    }
}

final class PlanetKillerCountersEffect extends OneShotEffect {

    PlanetKillerCountersEffect() {
        super(Outcome.BoostCreature);
        staticText = "put a +1/+1 counter on {this} for each land that player controls";
    }

    private PlanetKillerCountersEffect(final PlanetKillerCountersEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        UUID damaged = getTargetPointer().getFirst(game, source);
        Permanent killer = source.getSourcePermanentIfItStillExists(game);
        if (damaged == null || killer == null) {
            return false;
        }
        int lands = game.getBattlefield().count(StaticFilters.FILTER_CONTROLLED_PERMANENT_A_LAND, damaged, source, game);
        if (lands > 0) {
            killer.addCounters(CounterType.P1P1.createInstance(lands), source, game);
        }
        return true;
    }

    @Override
    public PlanetKillerCountersEffect copy() {
        return new PlanetKillerCountersEffect(this);
    }
}
