package mage.cards.c;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.dynamicvalue.common.FacedDilemmaCount;
import mage.abilities.dynamicvalue.common.PermanentsOnBattlefieldCount;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.hint.Hint;
import mage.abilities.hint.ValueHint;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.*;
import mage.filter.FilterCard;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterControlledPermanent;
import mage.filter.predicate.mageobject.ManaValuePredicate;
import mage.game.Game;
import mage.game.permanent.token.OfficerToken;
import mage.players.Player;
import mage.util.CardUtil;
import mage.watchers.common.FacedDilemmaWatcher;

import java.util.UUID;

/**
 * @author JayDi85
 */
public final class CaptainBenjaminSisko extends CardImpl {

    private static final FilterPermanent officerFilter = new FilterControlledPermanent(SubType.OFFICER, "Officers you control");
    private static final Hint officerHint = new ValueHint(
            "Officers you control", new PermanentsOnBattlefieldCount(officerFilter)
    );

    public CaptainBenjaminSisko(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{W}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.OFFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // At the beginning of your end step, create a 1/1 red Officer creature token for each dilemma you've faced this turn.
        this.addAbility(new BeginningOfEndStepTriggeredAbility(
                new CreateTokenEffect(new OfficerToken(), FacedDilemmaCount.instance)
        ).addHint(FacedDilemmaCount.getHint()), new FacedDilemmaWatcher());

        // {2}{W}{U}{B}{R}{G}, {T}: Exile the top five cards of your library. You may cast any number of spells with mana value less than or equal to the number of Officers you control from among those cards without paying their mana costs.
        Ability ability = new SimpleActivatedAbility(
                new CaptainBenjaminSiskoEffect(), new ManaCostsImpl<>("{2}{W}{U}{B}{R}{G}")
        );
        ability.addCost(new TapSourceCost());
        this.addAbility(ability.addHint(officerHint));
    }

    private CaptainBenjaminSisko(final CaptainBenjaminSisko card) {
        super(card);
    }

    @Override
    public CaptainBenjaminSisko copy() {
        return new CaptainBenjaminSisko(this);
    }
}

class CaptainBenjaminSiskoEffect extends OneShotEffect {

    private static final FilterPermanent officerFilter = new FilterControlledPermanent(SubType.OFFICER);

    CaptainBenjaminSiskoEffect() {
        super(Outcome.PlayForFree);
        staticText = "exile the top five cards of your library. You may cast any number of spells " +
                "with mana value less than or equal to the number of Officers you control " +
                "from among those cards without paying their mana costs";
    }

    private CaptainBenjaminSiskoEffect(final CaptainBenjaminSiskoEffect effect) {
        super(effect);
    }

    @Override
    public CaptainBenjaminSiskoEffect copy() {
        return new CaptainBenjaminSiskoEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        
        // exile
        Cards cards = new CardsImpl(controller.getLibrary().getTopCards(game, 5));
        controller.moveCards(cards, Zone.EXILED, source, game);
        game.processAction();
        cards.retainZone(Zone.EXILED, game);

        // free cast
        int officerCount = game.getBattlefield().count(officerFilter, source.getControllerId(), source, game);
        FilterCard filter = new FilterCard();
        filter.add(new ManaValuePredicate(ComparisonType.OR_LESS, officerCount));
        CardUtil.castMultipleWithAttributeForFree(controller, source, game, cards, filter);

        return true;
    }
}
