package mage.cards.b;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.TrampleAbility;
import mage.abilities.keyword.VigilanceAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.counters.CounterType;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;

public final class BElannaTorresScrapper extends CardImpl {

    public BElannaTorresScrapper(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{U}{R}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.KLINGON, SubType.HUMAN, SubType.ARTIFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // Vigilance
        this.addAbility(VigilanceAbility.getInstance());

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // {2}, {T}: Surveil 2, then you may reveal the top card of your library. If an artifact card is revealed this way, draw a card. If you don't draw a card this way, put two +1/+1 counters on B'Elanna Torres.
        Ability ability = new SimpleActivatedAbility(new TorresSalvageEffect(), new GenericManaCost(2));
        ability.addCost(new TapSourceCost());
        this.addAbility(ability);
    }

    private BElannaTorresScrapper(final BElannaTorresScrapper card) {
        super(card);
    }

    @Override
    public BElannaTorresScrapper copy() {
        return new BElannaTorresScrapper(this);
    }
}

final class TorresSalvageEffect extends OneShotEffect {

    TorresSalvageEffect() {
        super(Outcome.Benefit);
        staticText = "surveil 2, then you may reveal the top card of your library. If an artifact card is revealed this way, draw a card. If you don't draw a card this way, put two +1/+1 counters on {this}";
    }

    private TorresSalvageEffect(final TorresSalvageEffect effect) {
        super(effect);
    }

    @Override
    public TorresSalvageEffect copy() {
        return new TorresSalvageEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        controller.surveil(2, source, game);
        Card top = controller.getLibrary().getFromTop(game);
        if (top != null && controller.chooseUse(Outcome.Benefit, "Reveal the top card of your library?", source, game)) {
            controller.revealCards("B'Elanna Torres, Scrapper", new CardsImpl(top), game);
            if (top.isArtifact(game) && controller.drawCards(1, source, game) > 0) {
                return true;
            }
        }
        Permanent torres = source.getSourcePermanentIfItStillExists(game);
        if (torres != null) {
            torres.addCounters(CounterType.P1P1.createInstance(2), source, game);
        }
        return true;
    }
}
