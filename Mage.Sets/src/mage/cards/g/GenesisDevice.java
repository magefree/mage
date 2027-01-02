package mage.cards.g;

import mage.abilities.Ability;
import mage.abilities.common.ActivateAsSorceryActivatedAbility;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.costs.common.SacrificeSourceCost;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.search.SearchLibraryPutInPlayEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.FilterCard;
import mage.filter.StaticFilters;
import mage.filter.common.FilterLandCard;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.common.TargetCardInLibrary;
import mage.target.common.TargetSacrifice;

import java.util.UUID;

public final class GenesisDevice extends CardImpl {

    private static final FilterCard FIRST_SEARCH = new FilterCard("a basic land card or Planet card");

    static {
        FIRST_SEARCH.add(Predicates.or(
                Predicates.and(CardType.LAND.getPredicate(), SuperType.BASIC.getPredicate()),
                SubType.PLANET.getPredicate()
        ));
    }

    public GenesisDevice(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{2}{G}");
        this.supertype.add(SuperType.LEGENDARY);

        // When Genesis Device enters, search your library for a basic land card or Planet card, put it onto the battlefield tapped, then shuffle.
        this.addAbility(new EntersBattlefieldTriggeredAbility(
                new SearchLibraryPutInPlayEffect(new TargetCardInLibrary(FIRST_SEARCH), true)
        ));

        // {3}{G}{G}, {T}, Sacrifice Genesis Device: Sacrifice any number of lands you control, then search your library for up to that many land cards, put them onto the battlefield tapped, then shuffle. Activate only as a sorcery.
        Ability ability = new ActivateAsSorceryActivatedAbility(
                new GenesisDeviceEffect(), new ManaCostsImpl<>("{3}{G}{G}")
        );
        ability.addCost(new TapSourceCost());
        ability.addCost(new SacrificeSourceCost());
        this.addAbility(ability);
    }

    private GenesisDevice(final GenesisDevice card) {
        super(card);
    }

    @Override
    public GenesisDevice copy() {
        return new GenesisDevice(this);
    }
}

class GenesisDeviceEffect extends OneShotEffect {

    GenesisDeviceEffect() {
        super(Outcome.PutLandInPlay);
        staticText = "Sacrifice any number of lands you control, then search your library for up to that many land cards, "
                + "put them onto the battlefield tapped, then shuffle";
    }

    private GenesisDeviceEffect(final GenesisDeviceEffect effect) {
        super(effect);
    }

    @Override
    public GenesisDeviceEffect copy() {
        return new GenesisDeviceEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        TargetSacrifice lands = new TargetSacrifice(0, Integer.MAX_VALUE, StaticFilters.FILTER_LANDS);
        int sacrificed = 0;
        if (controller.choose(Outcome.Sacrifice, lands, source, game)) {
            for (UUID id : lands.getTargets()) {
                Permanent land = game.getPermanent(id);
                if (land != null && land.sacrifice(source, game)) {
                    sacrificed++;
                }
            }
        }
        // must search and shuffle even if no lands were sacrificed
        return new SearchLibraryPutInPlayEffect(
                new TargetCardInLibrary(0, sacrificed, new FilterLandCard("land cards")), true
        ).apply(game, source);
    }
}
