package mage.cards.c;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.discard.DiscardEachPlayerEffect;
import mage.abilities.keyword.DeathtouchAbility;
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
 * @author PurpleCrowbar, JayDi85
 */
public final class CruelGrimnarch extends CardImpl {

    public CruelGrimnarch(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{5}{B}");
        this.subtype.add(SubType.PHYREXIAN, SubType.CLERIC);
        this.power = new MageInt(5);
        this.toughness = new MageInt(5);

        // Deathtouch
        this.addAbility(DeathtouchAbility.getInstance());

        // When Cruel Grimnarch enters the battlefield, each opponent discards a card. For each opponent who can't, you gain 4 life.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new CruelGrimnarchEffect()));
    }

    private CruelGrimnarch(final CruelGrimnarch card) {
        super(card);
    }

    @Override
    public CruelGrimnarch copy() {
        return new CruelGrimnarch(this);
    }
}

class CruelGrimnarchEffect extends OneShotEffect {

    CruelGrimnarchEffect() {
        super(Outcome.Benefit);
        this.staticText = "each opponent discards a card. For each opponent who can't, you gain 4 life";
    }

    private CruelGrimnarchEffect(final CruelGrimnarchEffect effect) {
        super(effect);
    }

    @Override
    public CruelGrimnarchEffect copy() {
        return new CruelGrimnarchEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Map<UUID, Cards> discarded = DiscardEachPlayerEffect.doDiscard(game, source, TargetController.OPPONENT, 1);
        if (controller != null) {
            for (Cards cards : discarded.values()) {
                if (cards.isEmpty()) {
                    controller.gainLife(4, game, source);
                }
            }
        }
        return true;
    }
}
