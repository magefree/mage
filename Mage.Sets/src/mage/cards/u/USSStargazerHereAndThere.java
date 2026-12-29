package mage.cards.u;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.common.delayed.AtTheEndOfCombatDelayedTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.ExileTargetEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.abilities.keyword.StationAbility;
import mage.abilities.keyword.StationLevelAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.game.Game;
import mage.game.permanent.token.SpacecraftIllusionToken;
import mage.target.targetpointer.FixedTargets;

import java.util.UUID;

public final class USSStargazerHereAndThere extends CardImpl {

    public USSStargazerHereAndThere(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{3}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.SPACECRAFT);
        this.power = new MageInt(4);
        this.toughness = new MageInt(3);

        // Station (Tap another creature you control: Put charge counters equal to its power on this Spacecraft. Station only as a sorcery. It's an artifact creature at 6+.)
        // 6+ | Flying
        // Picard Maneuver — Whenever U.S.S. Stargazer attacks, create a tapped and attacking 4/3 colorless Spacecraft Illusion artifact creature token with flying. Exile that token at end of combat.
        this.addAbility(new StationAbility());
        AttacksTriggeredAbility maneuver = new AttacksTriggeredAbility(new StargazerDecoyEffect(), false);
        maneuver.setTriggerPhrase("Picard Maneuver — Whenever {this} attacks, ");
        this.addAbility(new StationLevelAbility(6).withPT(4, 3)
                .withLevelAbility(FlyingAbility.getInstance()).withLevelAbility(maneuver));
    }

    private USSStargazerHereAndThere(final USSStargazerHereAndThere card) {
        super(card);
    }

    @Override
    public USSStargazerHereAndThere copy() {
        return new USSStargazerHereAndThere(this);
    }
}

final class StargazerDecoyEffect extends OneShotEffect {

    StargazerDecoyEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "create a tapped and attacking 4/3 colorless Spacecraft Illusion artifact creature token with flying. Exile that token at end of combat";
    }

    private StargazerDecoyEffect(final StargazerDecoyEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        SpacecraftIllusionToken token = new SpacecraftIllusionToken();
        token.putOntoBattlefield(1, game, source, source.getControllerId(), true, true);
        game.addDelayedTriggeredAbility(new AtTheEndOfCombatDelayedTriggeredAbility(
                new ExileTargetEffect().setTargetPointer(new FixedTargets(token, game))), source);
        return true;
    }

    @Override
    public StargazerDecoyEffect copy() {
        return new StargazerDecoyEffect(this);
    }
}
