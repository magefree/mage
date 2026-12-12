package mage.cards.d;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.replacement.ThatSpellGraveyardExileReplacementEffect;
import mage.abilities.keyword.FlyingAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.CardType;
import mage.constants.ComparisonType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.filter.FilterCard;
import mage.filter.common.FilterInstantOrSorceryCard;
import mage.filter.predicate.mageobject.ManaValuePredicate;
import mage.game.Game;
import mage.players.Player;
import mage.target.targetpointer.FixedTarget;
import mage.util.CardUtil;

/**
 *
 * @author Jmlundeen, JayDi85
 */
public final class DivinerOfMist extends CardImpl {

    public DivinerOfMist(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{U}");
        
        this.subtype.add(SubType.DRAGON);
        this.power = new MageInt(4);
        this.toughness = new MageInt(5);

        // Flying
        this.addAbility(FlyingAbility.getInstance());

        // Whenever this creature attacks, mill four cards. You may cast an instant or sorcery spell from your graveyard with mana value 4 or less without paying its mana cost. If that spell would be put into your graveyard, exile it instead.
        this.addAbility(new AttacksTriggeredAbility(new DivinerOfMistEffect()));
    }

    private DivinerOfMist(final DivinerOfMist card) {
        super(card);
    }

    @Override
    public DivinerOfMist copy() {
        return new DivinerOfMist(this);
    }
}

class DivinerOfMistEffect extends OneShotEffect {

    private static final FilterCard filter = new FilterInstantOrSorceryCard();

    static {
        filter.add(new ManaValuePredicate(ComparisonType.OR_LESS, 4));
    }

    public DivinerOfMistEffect() {
        super(Outcome.PlayForFree);
        staticText = "mill four cards. You may cast an instant or sorcery spell from your graveyard " +
                "with mana value 4 or less without paying its mana cost. " +
                "If that spell would be put into your graveyard, exile it instead";
    }

    protected DivinerOfMistEffect(final DivinerOfMistEffect effect) {
        super(effect);
    }

    @Override
    public DivinerOfMistEffect copy() {
        return new DivinerOfMistEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        controller.millCards(4, source, game);
        CardUtil.castSpellWithAttributesForFree(
                controller, source, game, new CardsImpl(controller.getGraveyard()),
                filter, DivinerOfMistTracker.instance
        );
        return true;
    }
}

enum DivinerOfMistTracker implements CardUtil.SpellCastTracker {
    instance;

    @Override
    public boolean checkCard(Card card, Game game) {
        return true;
    }

    @Override
    public void addCard(Card card, Ability source, Game game) {
        game.addEffect(new ThatSpellGraveyardExileReplacementEffect(true)
                .setTargetPointer(new FixedTarget(card, game)), source);
    }
}