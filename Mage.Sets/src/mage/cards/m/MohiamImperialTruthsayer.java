package mage.cards.m;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.common.delayed.ReflexiveTriggeredAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DoWhenCostPaid;
import mage.abilities.effects.common.LookLibraryTopCardTargetPlayerEffect;
import mage.abilities.keyword.PlotAbility;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.*;
import mage.constants.*;
import mage.game.Game;
import mage.players.Player;
import mage.target.TargetPlayer;

import java.util.UUID;

/**
 * @author PurpleCrowbar
 */
public final class MohiamImperialTruthsayer extends CardImpl {

    public MohiamImperialTruthsayer(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{U}{B}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN, SubType.ADVISOR);
        this.power = new MageInt(1);
        this.toughness = new MageInt(3);

        // {T}: Look at the top card of target player's library. You may put it into their graveyard.
        Ability ability = new SimpleActivatedAbility(new LookLibraryTopCardTargetPlayerEffect(1, true)
                .setText("Look at the top card of target player's library. You may put it into their graveyard"),
                new TapSourceCost()
        );
        ability.addTarget(new TargetPlayer());
        this.addAbility(ability);

        // At the beginning of your end step, you may pay {2}. When you do, exile the top card of two target players' libraries. For each nonland card exiled this way, its owner loses life equal to its mana value and it becomes plotted.
        ReflexiveTriggeredAbility plotAbility = new ReflexiveTriggeredAbility(
                new MohiamImperialTruthsayerEffect(), false
        );
        plotAbility.addTarget(new TargetPlayer(2));
        ability = new BeginningOfEndStepTriggeredAbility(
                new DoWhenCostPaid(plotAbility, new GenericManaCost(2), "Pay {2}?")
        );
        this.addAbility(ability);
    }

    private MohiamImperialTruthsayer(final MohiamImperialTruthsayer card) {
        super(card);
    }

    @Override
    public MohiamImperialTruthsayer copy() {
        return new MohiamImperialTruthsayer(this);
    }
}

class MohiamImperialTruthsayerEffect extends OneShotEffect {

    MohiamImperialTruthsayerEffect() {
        super(Outcome.Benefit);
        staticText = "exile the top card of two target players' libraries. For each nonland card exiled " +
                "this way, its owner loses life equal to its mana value and it becomes plotted. <i>(Its " +
                "owner may cast it as a sorcery on a later turn without paying its mana cost.)</i>";
    }

    private MohiamImperialTruthsayerEffect(final MohiamImperialTruthsayerEffect effect) {
        super(effect);
    }

    @Override
    public MohiamImperialTruthsayerEffect copy() {
        return new MohiamImperialTruthsayerEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        for (UUID playerId : source.getTargets().get(0).getTargets()) {
            Player player = game.getPlayer(playerId);
            if (player == null) {
                continue;
            }
            Card card = player.getLibrary().getFromTop(game);
            if (card == null) {
                continue;
            }
            if (card.isLand(game)) {
                controller.moveCards(card, Zone.EXILED, source, game);
                continue;
            }
            player.loseLife(card.getManaValue(), game, source, false);
            PlotAbility.doExileAndPlotCard(card, game, source);
        }
        return true;
    }
}
