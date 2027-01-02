package mage.cards.l;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.GenericManaCost;
import mage.abilities.dynamicvalue.common.StrangeNewWorldsValue;
import mage.abilities.effects.OneShotEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.Cards;
import mage.cards.CardsImpl;
import mage.constants.AbilityWord;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.players.Player;
import mage.target.common.TargetOpponent;
import mage.util.CardUtil;

import java.util.UUID;

public final class LieutenantNyotaUhura extends CardImpl {

    public LieutenantNyotaUhura(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.HUMAN, SubType.OFFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(3);

        // Strange new worlds — {4}, {T}: Target opponent exiles the top X cards of their library, where X is the number of differently named lands you control. You may cast an instant or sorcery spell from among them without paying its mana cost. Then that player puts the rest on the bottom of their library in a random order.
        Ability ability = new SimpleActivatedAbility(new LieutenantNyotaUhuraEffect(), new GenericManaCost(4));
        ability.addCost(new TapSourceCost());
        ability.addTarget(new TargetOpponent());
        ability.setAbilityWord(AbilityWord.STRANGE_NEW_WORLDS);
        this.addAbility(ability);
    }

    private LieutenantNyotaUhura(final LieutenantNyotaUhura card) {
        super(card);
    }

    @Override
    public LieutenantNyotaUhura copy() {
        return new LieutenantNyotaUhura(this);
    }
}

final class LieutenantNyotaUhuraEffect extends OneShotEffect {

    LieutenantNyotaUhuraEffect() {
        super(Outcome.PlayForFree);
        staticText = "target opponent exiles the top X cards of their library, where X is the number of differently named lands you control. You may cast an instant or sorcery spell from among them without paying its mana cost. Then that player puts the rest on the bottom of their library in a random order";
    }

    private LieutenantNyotaUhuraEffect(final LieutenantNyotaUhuraEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        Player opponent = game.getPlayer(getTargetPointer().getFirst(game, source));
        if (controller == null || opponent == null) {
            return false;
        }
        Cards exiled = new CardsImpl(opponent.getLibrary().getTopCards(game, StrangeNewWorldsValue.instance.calculate(game, source, this)));
        opponent.moveCards(exiled, Zone.EXILED, source, game);
        exiled.retainZone(Zone.EXILED, game);
        CardUtil.castSpellWithAttributesForFree(controller, source, game, exiled,
                StaticFilters.FILTER_CARD_INSTANT_OR_SORCERY);
        exiled.retainZone(Zone.EXILED, game);
        opponent.putCardsOnBottomOfLibrary(exiled, game, source, false);
        return true;
    }

    @Override
    public LieutenantNyotaUhuraEffect copy() {
        return new LieutenantNyotaUhuraEffect(this);
    }
}
