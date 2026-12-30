package mage.cards.s;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.keyword.BeamMeUpAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Layer;
import mage.constants.Outcome;
import mage.constants.SubLayer;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.TurnPhase;
import mage.filter.StaticFilters;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.mageobject.MageObjectReferencePredicate;
import mage.game.Game;
import mage.players.Player;
import mage.util.CardUtil;

import java.util.UUID;

/**
 * @author BrandonPurvis
 */
public final class ScottyMiracleWorker extends CardImpl {

    public ScottyMiracleWorker(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{U}{U}");

        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.ARTIFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(3);

        // During your main phase, each card in your graveyard has beam me up. The beam me up cost is equal to that spell's mana cost. Scotty can't be beamed up to cast a spell this way.
        this.addAbility(new SimpleStaticAbility(new ScottyMiracleWorkerEffect()));
    }

    private ScottyMiracleWorker(final ScottyMiracleWorker card) {
        super(card);
    }

    @Override
    public ScottyMiracleWorker copy() {
        return new ScottyMiracleWorker(this);
    }
}

class ScottyMiracleWorkerEffect extends ContinuousEffectImpl {

    ScottyMiracleWorkerEffect() {
        super(Duration.WhileOnBattlefield, Layer.AbilityAddingRemovingEffects_6, SubLayer.NA, Outcome.AddAbility);
        staticText = "during your main phase, each card in your graveyard has beam me up. " +
                "The beam me up cost is equal to that spell's mana cost. " +
                "{this} can't be beamed up to cast a spell this way";
    }

    private ScottyMiracleWorkerEffect(final ScottyMiracleWorkerEffect effect) {
        super(effect);
    }

    @Override
    public ScottyMiracleWorkerEffect copy() {
        return new ScottyMiracleWorkerEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        // no phase at the start of the game or turn
        TurnPhase turnPhase = game.getTurnPhaseType();
        if (turnPhase == null || !turnPhase.isMain() || !game.isActivePlayer(source.getControllerId())) {
            return false;
        }
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }
        for (Card card : player.getGraveyard().getCards(game)) {
            // castable parts: split halves, card faces, adventures, etc
            for (Card part : CardUtil.getCastableComponents(card, StaticFilters.FILTER_CARD_INSTANT_OR_SORCERY, source, player, game, null, false)) {
                BeamMeUpAbility ability = new BeamMeUpAbility(
                        part, part.getManaCost().getText(),
                        Predicates.not(new MageObjectReferencePredicate(source.getSourceId(), game))
                );
                ability.setAbilityName(part.getName());
                ability.setSourceId(part.getId());
                ability.setControllerId(part.getOwnerId());
                game.getState().addOtherAbility(part, ability);
            }
        }
        return true;
    }
}
