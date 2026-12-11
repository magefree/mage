package mage.cards.h;

import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.CompoundAbility;
import mage.abilities.common.DiesCreatureTriggeredAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.common.ZoneChangeTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenCopyTargetEffect;
import mage.abilities.effects.common.continuous.BoostControlledEffect;
import mage.abilities.effects.common.continuous.GainAbilityControlledEffect;
import mage.abilities.keyword.HasteAbility;
import mage.abilities.keyword.TrampleAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.cards.CardsImpl;
import mage.constants.*;
import mage.filter.FilterPermanent;
import mage.filter.common.FilterControlledCreaturePermanent;
import mage.filter.common.FilterCreaturePermanent;
import mage.filter.predicate.mageobject.AnotherPredicate;
import mage.filter.predicate.permanent.TokenPredicate;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * @author TheElk801
 */
public final class HofriGhostforge extends CardImpl {

    private static final FilterCreaturePermanent filter
            = new FilterCreaturePermanent(SubType.SPIRIT, "Spirits");
    private static final FilterPermanent filter2
            = new FilterPermanent(SubType.SPIRIT, "");
    private static final FilterPermanent filter3
            = new FilterControlledCreaturePermanent("another nontoken creature you control");

    static {
        filter3.add(AnotherPredicate.instance);
        filter3.add(TokenPredicate.FALSE);
    }

    public HofriGhostforge(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{R}{W}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.DWARF);
        this.subtype.add(SubType.CLERIC);
        this.power = new MageInt(4);
        this.toughness = new MageInt(5);

        // Spirits you control get +1/+1 and have trample and haste.
        Ability ability = new SimpleStaticAbility(new BoostControlledEffect(
                1, 1, Duration.WhileOnBattlefield, filter
        ));
        ability.addEffect(new GainAbilityControlledEffect(
                new CompoundAbility(
                        TrampleAbility.getInstance(), HasteAbility.getInstance()
                ), Duration.WhileOnBattlefield, filter2
        ).setText("and have trample and haste"));
        this.addAbility(ability);

        // Whenever another nontoken creature you control dies, exile it. If you do, create a token that's a copy of that creature, except it's a Spirit in addition to its other types and it has "When this creature leaves the battlefield, return the exiled card to your graveyard."
        this.addAbility(new DiesCreatureTriggeredAbility(
                new HofriGhostforgeEffect(), false, filter3, true
        ));
    }

    private HofriGhostforge(final HofriGhostforge card) {
        super(card);
    }

    @Override
    public HofriGhostforge copy() {
        return new HofriGhostforge(this);
    }
}

class HofriGhostforgeEffect extends OneShotEffect {

    HofriGhostforgeEffect() {
        super(Outcome.Benefit);
        staticText = "exile it. If you do, create a token that's a copy of that creature, " +
                "except it's a Spirit in addition to its other types and it has " +
                "\"When this token leaves the battlefield, return the exiled card to its owner's graveyard.\"";
    }

    private HofriGhostforgeEffect(final HofriGhostforgeEffect effect) {
        super(effect);
    }

    @Override
    public HofriGhostforgeEffect copy() {
        return new HofriGhostforgeEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        Permanent permanent = (Permanent) getValue("creatureDied");
        Set<Card> cards = new CardsImpl(getTargetPointer().getTargets(game, source)).getCards(game);
        if (player == null || permanent == null || cards.isEmpty()) {
            return false;
        }
        if (player.moveCards(cards, Zone.EXILED, source, game)) {
            CreateTokenCopyTargetEffect effect = new CreateTokenCopyTargetEffect(source.getControllerId());
            effect.setSavedPermanent(permanent);
            effect.withAdditionalSubType(SubType.SPIRIT);
            effect.addAdditionalAbilities(new ZoneChangeTriggeredAbility(
                    Zone.ALL, Zone.BATTLEFIELD, null, new HofriGhostforgeReturnEffect(cards, game),
                    "When this creature leaves the battlefield, ", false
            ));
            effect.apply(game, source);
        }
        return true;
    }
}

class HofriGhostforgeReturnEffect extends OneShotEffect {

    private final List<MageObjectReference> mors = new ArrayList<>();

    HofriGhostforgeReturnEffect(Set<Card> cards, Game game) {
        super(Outcome.Benefit);
        for (Card card : cards) {
            this.mors.add(new MageObjectReference(card, game));
        }
        staticText = "return the exiled card to its owner's graveyard";
    }

    private HofriGhostforgeReturnEffect(final HofriGhostforgeReturnEffect effect) {
        super(effect);
        this.mors.addAll(effect.mors);
    }

    @Override
    public HofriGhostforgeReturnEffect copy() {
        return new HofriGhostforgeReturnEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }
        Set<Card> cards = new LinkedHashSet<>();
        for (MageObjectReference mor : mors) {
            Card card = mor.getCard(game);
            if (card != null) {
                cards.add(card);
            }
        }
        return !cards.isEmpty() && player.moveCards(cards, Zone.GRAVEYARD, source, game);
    }
}
