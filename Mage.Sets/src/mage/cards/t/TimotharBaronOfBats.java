package mage.cards.t;

import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.TriggeredAbility;
import mage.abilities.common.DealsCombatDamageToAPlayerTriggeredAbility;
import mage.abilities.common.DiesCreatureTriggeredAbility;
import mage.abilities.costs.common.DiscardCardCost;
import mage.abilities.costs.mana.ManaCost;
import mage.abilities.costs.mana.ManaCosts;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.SacrificeSourceEffect;
import mage.abilities.effects.common.continuous.GainAbilityTargetEffect;
import mage.abilities.hint.StaticHint;
import mage.abilities.keyword.WardAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.*;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.predicate.mageobject.AnotherPredicate;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.permanent.token.BatToken;
import mage.players.Player;
import mage.target.targetpointer.FixedTargets;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class TimotharBaronOfBats extends CardImpl {

    private static final FilterPermanent anotherVampireFilter = new FilterControlledCreaturePermanent("another nontoken Vampire you control");
    static {
        anotherVampireFilter.add(AnotherPredicate.instance);
        anotherVampireFilter.add(SubType.VAMPIRE.getPredicate());
    }

    public TimotharBaronOfBats(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{B}{B}");

        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.VAMPIRE);
        this.addSubType(SubType.NOBLE);

        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // Ward—Discard a card.
        this.addAbility(new WardAbility(new DiscardCardCost(), false));

        // Whenever another nontoken Vampire you control dies, you may pay {1} and exile it.
        // If you do, create a 1/1 black Bat creature token with flying.
        // It gains “When this creature deals combat damage to a player,
        // sacrifice it and return the exiled card to the battlefield tapped.”
        this.addAbility(new DiesCreatureTriggeredAbility(
                new TimotharBaronOfBatsCreateBatEffect(),
                false,
                anotherVampireFilter,
                true
        ));
    }

    private TimotharBaronOfBats(final TimotharBaronOfBats card) { super(card); }

    @Override
    public TimotharBaronOfBats copy() { return new TimotharBaronOfBats(this); }
}

class TimotharBaronOfBatsCreateBatEffect extends OneShotEffect {
    // TODO: this could be reworked to use DoIfCostPaid rather than reimplementing that functionality

    TimotharBaronOfBatsCreateBatEffect() {
        super(Outcome.Benefit);
        staticText = "you may pay {1} and exile it. " +
                "If you do, create a 1/1 black Bat creature token with flying. " +
                "It gains \"When this creature deals combat damage to a player, " +
                "sacrifice it and return the exiled card to the battlefield tapped.\"";
    }

    private TimotharBaronOfBatsCreateBatEffect(final TimotharBaronOfBatsCreateBatEffect effect) { super(effect); }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }

        // Check vampire card(s) still exist and are still in the graveyard
        Set<Card> vampireCards = new CardsImpl(getTargetPointer().getTargets(game, source)).getCards(game);
        if (vampireCards.isEmpty()) {
            return false;
        }
        Permanent permanent = (Permanent) getValue("creatureDied");
        String displayName = permanent != null
                ? permanent.getName()
                : vampireCards.stream().map(Card::getName).collect(Collectors.joining(", "));

        // Create costs
        ManaCosts<ManaCost> costs = new ManaCostsImpl<>("{1}");
        // Exiling the card is handled after the owner pays the mana cost.
        String costPromptMessage = "Pay {1} and exile " + displayName + "? " +
                "If you do, create a create a 1/1 black Bat creature token with flying. " +
                "It gains \"When this creature deals combat damage to a player, " +
                "sacrifice it and return the exiled card to the battlefield tapped\".";

        // Ask player if they wanna pay cost
        if (!costs.canPay(source, source, controller.getId(), game)) {
            return false;
        }
        if (!controller.chooseUse(Outcome.Benefit, costPromptMessage, source, game)) {
            return false;
        }
        if (!costs.pay(source, game, source, controller.getId(),false)) {
            return false;
        }
        // Exile the card as part of the cost.
        // Handled this way so that the player doesn't have to dig through their graveyard for the card.
        if (!controller.moveCards(vampireCards, Zone.EXILED, source, game)) {
            return false;
        }

        BatToken bat = new BatToken();
        bat.putOntoBattlefield(1, game, source);

        List<MageObjectReference> mors = new ArrayList<>();
        for (Card vampireCard : vampireCards) {
            mors.add(new MageObjectReference(vampireCard, game));
        }
        TriggeredAbility sacAndReturnAbility = new DealsCombatDamageToAPlayerTriggeredAbility(
                new SacrificeSourceEffect().setText("sacrifice it"),
                false).setTriggerPhrase("When this creature deals combat damage to a player, ");
        sacAndReturnAbility.addEffect(new TimotharBaronOfBatsReturnEffect(mors).concatBy("and"));
        sacAndReturnAbility.addHint(new StaticHint("Exiled card: " + vampireCards.stream().map(Card::getName).collect(Collectors.joining(", "))));

        GainAbilityTargetEffect gainAbilityTargetEffect = new GainAbilityTargetEffect(sacAndReturnAbility, Duration.Custom);
        gainAbilityTargetEffect.setTargetPointer(new FixedTargets(bat, game));
        game.addEffect(gainAbilityTargetEffect, source);

        return true;
    }

    @Override
    public TimotharBaronOfBatsCreateBatEffect copy() { return new TimotharBaronOfBatsCreateBatEffect(this); }
}

class TimotharBaronOfBatsReturnEffect extends OneShotEffect {

    private final List<MageObjectReference> morsOfCardsToReturn = new ArrayList<>();

    TimotharBaronOfBatsReturnEffect(List<MageObjectReference> morsOfCardsToReturn) {
        super(Outcome.PutCreatureInPlay);
        staticText = "return the exiled card to the battlefield tapped";
        this.morsOfCardsToReturn.addAll(morsOfCardsToReturn);
    }

    private TimotharBaronOfBatsReturnEffect(final TimotharBaronOfBatsReturnEffect effect) {
        super(effect);
        this.morsOfCardsToReturn.addAll(effect.morsOfCardsToReturn);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }

        Set<Card> cards = new LinkedHashSet<>();
        for (MageObjectReference mor : morsOfCardsToReturn) {
            Card card = mor.getCard(game);
            if (card != null) {
                cards.add(card);
            }
        }
        if (cards.isEmpty()) {
            return false;
        }

        return player.moveCards(cards, Zone.BATTLEFIELD, source, game, true, false, true, null);
    }

    @Override
    public TimotharBaronOfBatsReturnEffect copy() { return new TimotharBaronOfBatsReturnEffect(this); }
}
