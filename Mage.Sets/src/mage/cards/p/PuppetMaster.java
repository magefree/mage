package mage.cards.p;

import mage.abilities.Ability;
import mage.abilities.common.DiesAttachedTriggeredAbility;
import mage.abilities.costs.Cost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.AttachEffect;
import mage.abilities.keyword.EnchantAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SetTargetPointer;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.game.Game;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.common.TargetCreaturePermanent;

import java.util.Set;
import java.util.UUID;

/**
 * @author L_J, JayDi85
 */
public final class PuppetMaster extends CardImpl {

    public PuppetMaster(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{U}{U}{U}");
        this.subtype.add(SubType.AURA);

        // Enchant creature
        TargetPermanent auraTarget = new TargetCreaturePermanent();
        this.getSpellAbility().addTarget(auraTarget);
        this.getSpellAbility().addEffect(new AttachEffect(Outcome.BoostCreature));
        Ability ability = new EnchantAbility(auraTarget);
        this.addAbility(ability);

        // When enchanted creature dies, return that card to its owner's hand. If that card is returned to its owner's hand this way, you may pay {U}{U}{U}. If you do, return Puppet Master to its owner's hand.
        this.addAbility(new DiesAttachedTriggeredAbility(
                new PuppetMasterEffect(), "enchanted creature", false, true, SetTargetPointer.CARD
        ));
    }

    private PuppetMaster(final PuppetMaster card) {
        super(card);
    }

    @Override
    public PuppetMaster copy() {
        return new PuppetMaster(this);
    }
}

class PuppetMasterEffect extends OneShotEffect {

    PuppetMasterEffect() {
        super(Outcome.ReturnToHand);
        staticText = "return that card to its owner's hand. If that card is returned to its owner's hand this way, " +
                "you may pay {U}{U}{U}. If you do, return {this} to its owner's hand";
    }

    private PuppetMasterEffect(final PuppetMasterEffect effect) {
        super(effect);
    }

    @Override
    public PuppetMasterEffect copy() {
        return new PuppetMasterEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        Cards cards = new CardsImpl(getTargetPointer().getTargets(game, source));
        if (cards.isEmpty()) {
            return false;
        }
        Set<Card> cardSet = cards.getCards(game);
        controller.moveCards(cardSet, Zone.HAND, source, game);
        if (cardSet.stream().noneMatch(c -> game.getState().getZone(c.getId()) == Zone.HAND)) {
            return false;
        }
        Card puppetMaster = game.getCard(source.getSourceId());
        if (puppetMaster == null || puppetMaster.getZoneChangeCounter(game) != source.getStackMomentSourceZCC() + 1) {
            return false;
        }
        Cost cost = new ManaCostsImpl<>("{U}{U}{U}");
        if (!controller.chooseUse(Outcome.Neutral, "Pay " + cost.getText()
                + " to return " + puppetMaster.getLogName() + " to its owner's hand?", source, game)
                || !cost.pay(source, game, source, controller.getId(), false, null)) {
            return true;
        }
        controller.moveCards(puppetMaster, Zone.HAND, source, game);
        return true;
    }
}
