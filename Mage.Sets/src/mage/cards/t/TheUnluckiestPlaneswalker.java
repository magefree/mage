package mage.cards.t;

import mage.abilities.Ability;
import mage.abilities.DelayedTriggeredAbility;
import mage.abilities.LoyaltyAbility;
import mage.abilities.common.CanBeYourCommanderAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.effects.mana.AddManaOfAnyColorEffect;
import mage.abilities.keyword.EnchantAbility;
import mage.abilities.keyword.RulebreakerAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.FilterPermanent;
import mage.filter.FilterPlayer;
import mage.filter.common.FilterControlledPermanent;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.other.PlayerIdPredicate;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.game.permanent.token.Gremlin11Token;
import mage.game.stack.Spell;
import mage.players.Player;
import mage.target.Target;
import mage.target.TargetPlayer;
import mage.util.CardUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public final class TheUnluckiestPlaneswalker extends CardImpl {

    public TheUnluckiestPlaneswalker(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.PLANESWALKER}, "{2}{R}");

        this.supertype.add(SuperType.LEGENDARY);
        this.setStartingLoyalty(4);

        // Rulebreaker -- A deck with this commander can have Aura cards of any color identity and any basic land cards.
        this.addAbility(RulebreakerAbility.subtypeRuleBreaker(SubType.AURA).setText(
                CardUtil.italicizeWithEmDash("Rulebreaker")
                        + "A deck with this commander can have Aura cards of any color identity and any basic land cards."
        ));

        // +1: Add one mana of any color. When you spend this mana to cast an Aura spell this turn, create a 1/1 red Gremlin creature token.
        this.addAbility(new LoyaltyAbility(new TheUnluckiestPlaneswalkerManaEffect(), 1));

        // -3: Discard your hand, then draw cards equal to twice the number of Auras you control. For each Aura attached to you, attach it to an opponent of your choice.
        this.addAbility(new LoyaltyAbility(new TheUnluckiestPlaneswalkerAuraEffect(), -3));

        // The Unluckiest Planeswalker can be your commander.
        this.addAbility(CanBeYourCommanderAbility.getInstance());
    }

    private TheUnluckiestPlaneswalker(final TheUnluckiestPlaneswalker card) {
        super(card);
    }

    @Override
    public TheUnluckiestPlaneswalker copy() {
        return new TheUnluckiestPlaneswalker(this);
    }
}

class TheUnluckiestPlaneswalkerManaEffect extends OneShotEffect {

    TheUnluckiestPlaneswalkerManaEffect() {
        super(Outcome.PutManaInPool);
        staticText = "add one mana of any color. When you spend this mana to cast an Aura spell this turn, "
                + "create a 1/1 red Gremlin creature token";
    }

    private TheUnluckiestPlaneswalkerManaEffect(final TheUnluckiestPlaneswalkerManaEffect effect) {
        super(effect);
    }

    @Override
    public TheUnluckiestPlaneswalkerManaEffect copy() {
        return new TheUnluckiestPlaneswalkerManaEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        // the mana remembers the original id of its source: a new one for each activation tells "this mana" from the others
        Ability manaSource = source.copy();
        manaSource.newOriginalId();
        if (!new AddManaOfAnyColorEffect().apply(game, manaSource)) {
            return false;
        }
        game.addDelayedTriggeredAbility(new TheUnluckiestPlaneswalkerTriggeredAbility(manaSource.getOriginalId(), game.getTurnNum()), source);
        return true;
    }
}

class TheUnluckiestPlaneswalkerTriggeredAbility extends DelayedTriggeredAbility {

    private final UUID manaAbilityId;
    private final int turnNum;

    TheUnluckiestPlaneswalkerTriggeredAbility(UUID manaAbilityId, int turnNum) {
        super(new CreateTokenEffect(new Gremlin11Token()), Duration.EndOfTurn, true, false);
        this.manaAbilityId = manaAbilityId;
        this.turnNum = turnNum;
        setTriggerPhrase("When you spend this mana to cast an Aura spell this turn, ");
    }

    private TheUnluckiestPlaneswalkerTriggeredAbility(final TheUnluckiestPlaneswalkerTriggeredAbility ability) {
        super(ability);
        this.manaAbilityId = ability.manaAbilityId;
        this.turnNum = ability.turnNum;
    }

    @Override
    public TheUnluckiestPlaneswalkerTriggeredAbility copy() {
        return new TheUnluckiestPlaneswalkerTriggeredAbility(this);
    }

    @Override
    public boolean checkEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.MANA_PAID;
    }

    @Override
    public boolean checkTrigger(GameEvent event, Game game) {
        if (game.getTurnNum() != turnNum
                || !getSourceId().equals(event.getSourceId())
                || !manaAbilityId.toString().equals(event.getData())) {
            return false;
        }
        Spell spell = game.getStack().getSpell(event.getTargetId());
        return spell != null && spell.isControlledBy(getControllerId()) && spell.hasSubtype(SubType.AURA, game);
    }
}

class TheUnluckiestPlaneswalkerAuraEffect extends OneShotEffect {

    private static final FilterPermanent filter = new FilterControlledPermanent(SubType.AURA, "Auras you control");

    TheUnluckiestPlaneswalkerAuraEffect() {
        super(Outcome.DrawCard);
        staticText = "discard your hand, then draw cards equal to twice the number of Auras you control. "
                + "For each Aura attached to you, attach it to an opponent of your choice";
    }

    private TheUnluckiestPlaneswalkerAuraEffect(final TheUnluckiestPlaneswalkerAuraEffect effect) {
        super(effect);
    }

    @Override
    public TheUnluckiestPlaneswalkerAuraEffect copy() {
        return new TheUnluckiestPlaneswalkerAuraEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        controller.discard(controller.getHand(), false, source, game);
        controller.drawCards(2 * game.getBattlefield().count(filter, controller.getId(), source, game), source, game);
        for (UUID attachmentId : new ArrayList<>(controller.getAttachments())) {
            Permanent aura = game.getPermanent(attachmentId);
            if (aura == null || !aura.hasSubtype(SubType.AURA, game)) {
                continue;
            }
            Player opponent = chooseOpponent(controller, aura, source, game);
            if (opponent != null && controller.removeAttachment(aura, source, game)) {
                opponent.addAttachment(aura.getId(), source, game);
            }
        }
        return true;
    }

    private Player chooseOpponent(Player controller, Permanent aura, Ability source, Game game) {
        // 303.4j an Aura can be attached only to a player it can legally enchant
        List<UUID> candidates = game
                .getState()
                .getPlayersInRange(controller.getId(), game)
                .stream()
                .filter(playerId -> controller.hasOpponent(playerId, game))
                .filter(playerId -> canEnchant(aura, game.getPlayer(playerId), game))
                .collect(Collectors.toList());
        if (candidates.size() < 2) {
            return candidates.isEmpty() ? null : game.getPlayer(candidates.get(0));
        }
        FilterPlayer filter = new FilterPlayer("an opponent to attach " + aura.getIdName() + " to");
        filter.add(Predicates.or(candidates.stream().map(PlayerIdPredicate::new).collect(Collectors.toList())));
        TargetPlayer target = new TargetPlayer(1, 1, true, filter);
        controller.choose(Outcome.Detriment, target, source, game);
        return game.getPlayer(target.getFirstTarget());
    }

    private static boolean canEnchant(Permanent aura, Player player, Game game) {
        if (player == null || player.hasProtectionFrom(aura, game)) {
            return false;
        }
        for (Ability ability : aura.getAbilities(game)) {
            if (ability instanceof EnchantAbility) {
                for (Target target : ability.getTargets()) {
                    if (!(target.getFilter() instanceof FilterPlayer)
                            || !((FilterPlayer) target.getFilter()).match(player, aura.getControllerId(), ability, game)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
