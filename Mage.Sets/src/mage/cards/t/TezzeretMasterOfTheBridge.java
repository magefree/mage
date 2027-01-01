package mage.cards.t;

import mage.abilities.Ability;
import mage.abilities.LoyaltyAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.dynamicvalue.common.ArtifactYouControlCount;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DamagePlayersEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.ReturnFromGraveyardToHandTargetEffect;
import mage.abilities.effects.common.continuous.GainAbilityControlledSpellsEffect;
import mage.abilities.hint.common.ArtifactYouControlHint;
import mage.abilities.keyword.AffinityForArtifactsAbility;
import mage.cards.*;
import mage.constants.*;
import mage.filter.StaticFilters;
import mage.filter.common.FilterNonlandCard;
import mage.filter.predicate.Predicates;
import mage.game.Game;
import mage.players.Player;
import mage.target.common.TargetCardInYourGraveyard;

import java.util.UUID;

/**
 * @author TheElk801
 */
public final class TezzeretMasterOfTheBridge extends CardImpl {

    private static final FilterNonlandCard filter = new FilterNonlandCard("creature and planeswalker spells you cast");

    static {
        filter.add(Predicates.or(
                CardType.PLANESWALKER.getPredicate(),
                CardType.CREATURE.getPredicate()
        ));
    }

    public TezzeretMasterOfTheBridge(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.PLANESWALKER}, "{4}{U}{B}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.TEZZERET);
        this.setStartingLoyalty(5);

        // Creature and planeswalker spells you cast have affinity for artifacts.
        this.addAbility(new SimpleStaticAbility(new GainAbilityControlledSpellsEffect(
                new AffinityForArtifactsAbility(), filter
        )));

        // +2: Tezzeret, Master of the Bridge deals X damage to each opponent, where X is the number of artifacts you control. You gain X life.
        Ability ability = new LoyaltyAbility(new DamagePlayersEffect(ArtifactYouControlCount.instance, TargetController.OPPONENT)
                .setText("{this} deals X damage to each opponent, where X is the number of artifacts you control"), 2);
        ability.addEffect(new GainLifeEffect(ArtifactYouControlCount.instance).setText("You gain X life"));
        this.addAbility(ability.addHint(ArtifactYouControlHint.instance));

        // -3: Return target artifact card from your graveyard to your hand.
        ability = new LoyaltyAbility(new ReturnFromGraveyardToHandTargetEffect(), -3);
        ability.addTarget(new TargetCardInYourGraveyard(StaticFilters.FILTER_CARD_ARTIFACT_FROM_YOUR_GRAVEYARD));
        this.addAbility(ability);

        // -8: Exile the top ten cards of your library. Put all artifact cards from among them onto the battlefield.
        this.addAbility(new LoyaltyAbility(new TezzeretMasterOfTheBridgeEffect2(), -8));
    }

    private TezzeretMasterOfTheBridge(final TezzeretMasterOfTheBridge card) {
        super(card);
    }

    @Override
    public TezzeretMasterOfTheBridge copy() {
        return new TezzeretMasterOfTheBridge(this);
    }
}

class TezzeretMasterOfTheBridgeEffect2 extends OneShotEffect {

    TezzeretMasterOfTheBridgeEffect2() {
        super(Outcome.Benefit);
        staticText = "Exile the top ten cards of your library. " +
                "Put all artifact cards from among them onto the battlefield.";
    }

    private TezzeretMasterOfTheBridgeEffect2(final TezzeretMasterOfTheBridgeEffect2 effect) {
        super(effect);
    }

    @Override
    public TezzeretMasterOfTheBridgeEffect2 copy() {
        return new TezzeretMasterOfTheBridgeEffect2(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }
        Cards cards = new CardsImpl(player.getLibrary().getTopCards(game, 10));
        player.moveCards(cards, Zone.EXILED, source, game);
        Cards cards2 = new CardsImpl();
        for (Card card : cards.getCards(game)) {
            if (card.isArtifact(game)) {
                cards2.add(card);
            }
        }
        return player.moveCards(cards2, Zone.BATTLEFIELD, source, game);
    }
}
