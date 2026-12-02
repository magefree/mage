package mage.cards.r;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.abilities.keyword.AffinityForArtifactsAbility;
import mage.abilities.keyword.FlyingAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.TargetController;
import mage.game.Game;
import mage.players.Player;

import java.util.Map;
import java.util.UUID;

/**
 * @author Susucr, JayDi85
 */
public final class RefurbishedFamiliar extends CardImpl {

    public RefurbishedFamiliar(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT, CardType.CREATURE}, "{3}{B}");

        this.subtype.add(SubType.ZOMBIE);
        this.subtype.add(SubType.RAT);
        this.power = new MageInt(2);
        this.toughness = new MageInt(1);

        // Affinity for artifacts
        this.addAbility(new AffinityForArtifactsAbility());
        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // When Refurbished Familiar enters the battlefield, each opponent discards a card. For each opponent who can't, you draw a card.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new RefurbishedFamiliarEffect()));
    }

    private RefurbishedFamiliar(final RefurbishedFamiliar card) {
        super(card);
    }

    @Override
    public RefurbishedFamiliar copy() {
        return new RefurbishedFamiliar(this);
    }
}

class RefurbishedFamiliarEffect extends OneShotEffect {

    RefurbishedFamiliarEffect() {
        super(Outcome.DrawCard);
        staticText = "each opponent discards a card. For each opponent who can't, you draw a card";
    }

    private RefurbishedFamiliarEffect(final RefurbishedFamiliarEffect effect) {
        super(effect);
    }

    @Override
    public RefurbishedFamiliarEffect copy() {
        return new RefurbishedFamiliarEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Map<UUID, Cards> discarded = DiscardEachPlayerEffect.doDiscard(game, source, TargetController.OPPONENT, 1);
        int toDraw = (int) discarded.values().stream().filter(Cards::isEmpty).count();
        if (toDraw > 0) {
            controller.drawCards(toDraw, source, game);
        }
        return true;
    }

}