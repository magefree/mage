package mage.abilities.keyword;

import mage.ApprovingObject;
import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.StaticAbility;
import mage.abilities.TriggeredAbilityImpl;
import mage.abilities.condition.Condition;
import mage.abilities.costs.VariableCost;
import mage.abilities.costs.VariableCostType;
import mage.abilities.costs.common.PayLifeCost;
import mage.abilities.costs.mana.ManaCost;
import mage.abilities.costs.mana.ManaCosts;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.cards.Card;
import mage.constants.*;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.MadnessCardExiledEvent;
import mage.game.events.ZoneChangeEvent;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.util.CardUtil;

import java.util.List;
import java.util.UUID;

/**
 * 702.33. Madness
 * <p>
 * 702.33a. Madness is a keyword that represents two abilities.
 * <p>
 * The first is a static ability that functions while the card with madness is
 * in a player's hand. The second is a triggered ability that functions when the
 * first ability is applied.
 * <p>
 * "Madness [cost]" means "If a player would discard this card, that player
 * discards it, but may exile it instead of putting it into their graveyard" and
 * "When this card is exiled this way, its owner may cast it by paying [cost]
 * rather than paying its mana cost. If that player doesn't, they put this
 * card into their graveyard.
 * <p>
 * 702.33b. Casting a spell using its madness ability follows the rules for
 * paying alternative costs in rules 601.2b and 601.2e-g.
 * <p>
 * SOI Changes: If you discard a card with madness, you exile it instead of
 * putting it into your graveyard. Note that the mandatory discard into exile is
 * a small change from previous rules. Before, you could discard a card with
 * madness into your graveyard and skip the whole madness thing. This may be
 * relevant with cards like Jace, Vryn's Prodigy.
 *
 * @author LevelX2, JayDi85
 */
public class MadnessAbility extends StaticAbility {

    private final String rule;

    public MadnessAbility(ManaCosts<ManaCost> madnessCost) {
        this(madnessCost, 0, false);
    }

    public MadnessAbility(ManaCosts<ManaCost> madnessCost, int lifeCost) {
        this(madnessCost, lifeCost, false);
    }

    /**
     * Creates a madness ability whose madness cost is equal to the spell's mana cost
     * (e.g. Falkenrath Gorger). For multi-part cards (MDFC, Adventure, Split), the cost
     * is taken from the face or half actually chosen when casting.
     */
    public static MadnessAbility createWithManaCost(Card card) {
        return new MadnessAbility(card.getManaCost(), 0, true);
    }

    private MadnessAbility(ManaCosts<ManaCost> madnessCost, int lifeCost, boolean useSpellManaCost) {
        super(Zone.HAND, new MadnessReplacementEffect(madnessCost, lifeCost));
        ManaCosts<ManaCost> costCopy = madnessCost != null ? madnessCost.copy() : new ManaCostsImpl<>();
        addSubAbility(new MadnessTriggeredAbility(costCopy, lifeCost, useSpellManaCost, getOriginalId()));

        String costText;

        if (lifeCost > 0) {
            costText = "Madness—" + costCopy.getText() + ", Pay " + lifeCost + " life.";
        } else {
            costText = costCopy.isEmpty() ? "Madness" : "Madness " + costCopy.getText();
        }

        this.rule = costText + " <i>(If you discard this card, discard it into exile. " +
                "When you do, cast it for its madness cost or put it into your graveyard.)</i>";
    }


    private MadnessAbility(final MadnessAbility ability) {
        super(ability);
        this.rule = ability.rule;
    }

    @Override
    public MadnessAbility copy() {
        return new MadnessAbility(this);
    }

    public static Condition getCondition() {
        return MadnessCondition.instance;
    }

    @Override
    public String getRule() {
        return rule;
    }
}

class MadnessReplacementEffect extends ReplacementEffectImpl {

    public MadnessReplacementEffect(ManaCosts<ManaCost> madnessCost, int lifeCost) {
        super(Duration.EndOfGame, Outcome.Benefit);

        String costText;

        if (lifeCost > 0) {
            costText = "Madness—" + (madnessCost != null ? madnessCost.getText() : "") + ", Pay " + lifeCost + " life.";
        } else {
            costText = (madnessCost == null || madnessCost.isEmpty()) ? "Madness" : "Madness " + madnessCost.getText();
        }

        staticText = costText + " <i>(If you discard this card, you may cast it for its madness cost instead of putting it into your graveyard.)</i>";
    }

    private MadnessReplacementEffect(final MadnessReplacementEffect effect) {
        super(effect);
    }

    @Override
    public MadnessReplacementEffect copy() {
        return new MadnessReplacementEffect(this);
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }

        Card card = game.getCard(event.getTargetId());
        if (card == null) {
            return false;
        }

        if (!controller.moveCards(card, Zone.EXILED, source, game)) {
            return false;
        }

        // needed to add Madness ability to cards (e.g. by Falkenrath Gorger)
        game.processAction();

        GameEvent gameEvent = new MadnessCardExiledEvent(card.getId(), source, controller.getId());
        game.fireEvent(gameEvent);

        return true;
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.ZONE_CHANGE;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        UUID mainCardId = CardUtil.getMainCardId(game, source.getSourceId());
        return event.getTargetId().equals(mainCardId)
                && ((ZoneChangeEvent) event).getFromZone() == Zone.HAND
                && ((ZoneChangeEvent) event).getToZone() == Zone.GRAVEYARD;
    }

}

/**
 * Checks for the MADNESS_CARD_EXILED event to ask the player if they want to
 * cast the card by its Madness cost. If not, the card goes to the graveyard.
 */
class MadnessTriggeredAbility extends TriggeredAbilityImpl {

    private final UUID madnessOriginalId;

    MadnessTriggeredAbility(ManaCosts<ManaCost> madnessCost, int lifeCost, boolean useSpellManaCost, UUID madnessOriginalId) {
        super(Zone.EXILED, new MadnessCastEffect(madnessCost, lifeCost, useSpellManaCost), true);
        this.madnessOriginalId = madnessOriginalId;
        this.setRuleVisible(false);
        setTriggerPhrase("When this card is exiled this way, ");
    }

    private MadnessTriggeredAbility(final MadnessTriggeredAbility ability) {
        super(ability);
        this.madnessOriginalId = ability.madnessOriginalId;
    }

    @Override
    public MadnessTriggeredAbility copy() {
        return new MadnessTriggeredAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.MADNESS_CARD_EXILED;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        // Check that the event was from the connected replacement effect
        return event.getSourceId().equals(madnessOriginalId);
    }

    @Override
    public boolean resolve(Game game) {
        if (super.resolve(game)) {
            return true;
        }

        UUID mainCardId = CardUtil.getMainCardId(game, getSourceId());
        Card card = game.getCard(mainCardId);
        if (card == null
                || game.getState().getZone(card.getId()) != Zone.EXILED
                || card.getZoneChangeCounter(game) != getStackMomentSourceZCC()) {
            return false;
        }

        Player owner = game.getPlayer(card.getOwnerId());
        if (owner == null) {
            return false;
        }

        // if cast was not successful, the card is moved to graveyard
        if (owner.moveCards(card, Zone.GRAVEYARD, this, game)
                && game.getState().getZone(card.getId()) == Zone.GRAVEYARD) {
            // 702.35c / 400.7k: effects referencing the discarded card can find that card
            GameEvent event = GameEvent.getEvent(
                    GameEvent.EventType.MADNESS_CARD_PUT_INTO_GRAVEYARD,
                    card.getId(), this, owner.getId()
            );
            game.fireEvent(event);
        }
        return false;
    }
}

class MadnessCastEffect extends OneShotEffect {

    private final ManaCosts<ManaCost> madnessCost;
    private final int lifeCost;
    private final boolean useSpellManaCost;

    public MadnessCastEffect(ManaCosts<ManaCost> madnessCost, int lifeCost, boolean useSpellManaCost) {
        super(Outcome.Benefit);
        this.madnessCost = madnessCost != null ? madnessCost.copy() : new ManaCostsImpl<>();
        this.lifeCost = lifeCost;
        this.useSpellManaCost = useSpellManaCost;

        String costText;

        if (lifeCost > 0) {
            costText = this.madnessCost.getText() + " and " + lifeCost + " life";
        } else if (useSpellManaCost && this.madnessCost.isEmpty()) {
            costText = "its madness cost";
        } else {
            costText = this.madnessCost.getText();
        }

        staticText = "you may cast it by paying " + costText + " instead of putting it into your graveyard";
    }

    private MadnessCastEffect(final MadnessCastEffect effect) {
        super(effect);
        this.madnessCost = effect.madnessCost.copy();
        this.lifeCost = effect.lifeCost;
        this.useSpellManaCost = effect.useSpellManaCost;
    }

    @Override
    public MadnessCastEffect copy() {
        return new MadnessCastEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        UUID mainCardId = CardUtil.getMainCardId(game, source.getSourceId());
        Card card = game.getCard(mainCardId);
        if (card == null
                || game.getState().getZone(card.getId()) != Zone.EXILED
                || card.getZoneChangeCounter(game) != source.getStackMomentSourceZCC()) {
            return false;
        }

        Player owner = game.getPlayer(card.getOwnerId());
        if (owner == null) {
            return false;
        }

        // same as miracle
        List<Card> castableComponents = CardUtil.getCastableComponents(card, null, source, owner, game, null, false);
        if (castableComponents.isEmpty()) {
            return false;
        }

        try {
            castableComponents.forEach(partCard -> game.getState().setValue("PlayFromNotOwnHandZone" + partCard.getId(), Boolean.TRUE));
            SpellAbility chosen = owner.chooseAbilityForCast(card, game, true);
            if (chosen == null) {
                return false;
            }

            SpellAbility castByMadness = chosen.copy();
            castByMadness.setSpellAbilityCastMode(SpellAbilityCastMode.MADNESS);
            ManaCosts<ManaCost> costRef = castByMadness.getManaCostsToPay();
            if (useSpellManaCost) {
                if (costRef.isEmpty()) {
                    // Card face has no mana cost -> madness cost equal to its mana cost is unpayable (CR 118.6a)
                    return false;
                }
            } else {
                // Keep additional variable mana costs (e.g. "As an additional cost to cast this spell, waterbend {X}")
                costRef.removeIf(cost -> !(cost instanceof VariableCost && ((VariableCost) cost).getCostType() == VariableCostType.ADDITIONAL));
                costRef.add(madnessCost.copy());
            }
            if (this.lifeCost > 0) {
                castByMadness.addCost(new PayLifeCost(this.lifeCost));
            }

            return owner.cast(castByMadness, game, false, new ApprovingObject(source, game));
        } finally {
            castableComponents.forEach(partCard -> game.getState().setValue("PlayFromNotOwnHandZone" + partCard.getId(), null));
        }
    }
}

enum MadnessCondition implements Condition {

    instance;

    @Override
    public boolean apply(Game game, Ability source) {
        MageObject madnessSpell = game.getLastKnownInformation(source.getSourceId(), Zone.STACK, source.getStackMomentSourceZCC() - 1);
        if (!(madnessSpell instanceof Spell)) {
            return false;
        }

        if (((Spell) madnessSpell).getSpellAbility() == null) {
            return false;
        }

        return ((Spell) madnessSpell).getSpellAbility().getSpellAbilityCastMode() == SpellAbilityCastMode.MADNESS;
    }

    @Override
    public String toString() {
        return "its madness cost was paid";
    }
}
