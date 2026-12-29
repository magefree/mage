package mage.cards.v;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.continuous.GainAbilityControlledSpellsEffect;
import mage.abilities.effects.common.cost.CostModificationEffectImpl;
import mage.abilities.keyword.UndauntedAbility;
import mage.abilities.meta.OrTriggeredAbility;
import mage.abilities.triggers.BeginningOfFirstMainTriggeredAbility;
import mage.cards.Card;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.CostModificationType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.WatcherScope;
import mage.constants.Zone;
import mage.filter.common.FilterNonlandCard;
import mage.filter.predicate.ObjectSourcePlayer;
import mage.filter.predicate.ObjectSourcePlayerPredicate;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.stack.Spell;
import mage.util.CardUtil;
import mage.watchers.Watcher;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class VoxChildOfTheCollective extends CardImpl {

    public VoxChildOfTheCollective(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT, CardType.CREATURE}, "{4}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.BORG);
        this.power = new MageInt(3);
        this.toughness = new MageInt(3);

        // When Vox enters and at the beginning of your first main phase, the next artifact creature spell and the next Spacecraft spell you cast this turn have undaunted. (They cost {1} less to cast for each opponent.)
        this.addAbility(new OrTriggeredAbility(Zone.BATTLEFIELD, new VoxGrantEffect(), false,
                "When {this} enters and at the beginning of your first main phase, ",
                new EntersBattlefieldTriggeredAbility(null), new BeginningOfFirstMainTriggeredAbility(null)),
                new VoxCastWatcher());
    }

    private VoxChildOfTheCollective(final VoxChildOfTheCollective card) {
        super(card);
    }

    @Override
    public VoxChildOfTheCollective copy() {
        return new VoxChildOfTheCollective(this);
    }
}

final class VoxGrantEffect extends OneShotEffect {

    VoxGrantEffect() {
        super(Outcome.Benefit);
        staticText = "the next artifact creature spell and the next Spacecraft spell you cast this turn have undaunted";
    }

    private VoxGrantEffect(final VoxGrantEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        VoxCastWatcher watcher = game.getState().getWatcher(VoxCastWatcher.class);
        if (watcher == null) {
            return false;
        }
        UUID player = source.getControllerId();
        int artifactsCast = watcher.count(player, false);
        int spacecraftCast = watcher.count(player, true);
        game.addEffect(new VoxCostEffect(false, artifactsCast), source);
        game.addEffect(new VoxCostEffect(true, spacecraftCast), source);

        FilterNonlandCard creatures = new FilterNonlandCard("the next artifact creature spell you cast this turn");
        creatures.add(CardType.ARTIFACT.getPredicate());
        creatures.add(CardType.CREATURE.getPredicate());
        creatures.add(new VoxNextSpellPredicate(false, artifactsCast));
        FilterNonlandCard spacecraft = new FilterNonlandCard("the next Spacecraft spell you cast this turn");
        spacecraft.add(SubType.SPACECRAFT.getPredicate());
        spacecraft.add(new VoxNextSpellPredicate(true, spacecraftCast));
        game.addEffect(new GainAbilityControlledSpellsEffect(new UndauntedAbility(), creatures)
                .setDuration(Duration.EndOfTurn), source);
        game.addEffect(new GainAbilityControlledSpellsEffect(new UndauntedAbility(), spacecraft)
                .setDuration(Duration.EndOfTurn), source);
        return true;
    }

    @Override
    public VoxGrantEffect copy() {
        return new VoxGrantEffect(this);
    }
}

final class VoxNextSpellPredicate implements ObjectSourcePlayerPredicate<Card> {
    private final boolean spacecraft;
    private final int previous;

    VoxNextSpellPredicate(boolean spacecraft, int previous) {
        this.spacecraft = spacecraft;
        this.previous = previous;
    }

    @Override
    public boolean apply(ObjectSourcePlayer<Card> context, Game game) {
        VoxCastWatcher watcher = game.getState().getWatcher(VoxCastWatcher.class);
        if (watcher == null) {
            return false;
        }
        Card card = context.getObject();
        return card instanceof Spell && watcher != null
                && watcher.order(card.getId(), spacecraft) == previous + 1;
    }
}

final class VoxCostEffect extends CostModificationEffectImpl {

    private final boolean spacecraft;
    private final int previous;

    VoxCostEffect(boolean spacecraft, int previous) {
        super(Duration.EndOfTurn, Outcome.Benefit, CostModificationType.REDUCE_COST);
        this.spacecraft = spacecraft;
        this.previous = previous;
    }

    private VoxCostEffect(final VoxCostEffect effect) {
        super(effect);
        this.spacecraft = effect.spacecraft;
        this.previous = effect.previous;
    }

    @Override
    public boolean applies(Ability casting, Ability source, Game game) {
        if (!(casting instanceof SpellAbility) || !casting.isControlledBy(source.getControllerId())) {
            return false;
        }
        VoxCastWatcher watcher = game.getState().getWatcher(VoxCastWatcher.class);
        Card card = ((SpellAbility) casting).getCharacteristics(game);
        if (watcher == null || card == null || watcher.count(source.getControllerId(), spacecraft) != previous) {
            return false;
        }
        return spacecraft ? card.hasSubtype(SubType.SPACECRAFT, game) : card.isArtifact(game) && card.isCreature(game);
    }

    @Override
    public boolean apply(Game game, Ability source, Ability casting) {
        // cost depends on the player who casts the spell, even if the card is owned by another player
        CardUtil.reduceCost(casting, game.getOpponents(source.getControllerId()).size());
        return true;
    }

    @Override
    public VoxCostEffect copy() {
        return new VoxCostEffect(this);
    }
}

final class VoxCastWatcher extends Watcher {

    private final Map<UUID, Integer> artifacts = new HashMap<>();
    private final Map<UUID, Integer> spacecraft = new HashMap<>();
    private final Map<UUID, Integer> artifactSpells = new HashMap<>();
    private final Map<UUID, Integer> spacecraftSpells = new HashMap<>();

    VoxCastWatcher() {
        super(WatcherScope.GAME);
    }

    @Override
    public void watch(GameEvent event, Game game) {
        if (event.getType() != GameEvent.EventType.SPELL_CAST) {
            return;
        }
        Spell spell = game.getSpell(event.getTargetId());
        if (spell == null) {
            return;
        }
        if (spell.isArtifact(game) && spell.isCreature(game)) {
            artifactSpells.put(spell.getId(), artifacts.merge(event.getPlayerId(), 1, Integer::sum));
        }
        if (spell.hasSubtype(SubType.SPACECRAFT, game)) {
            spacecraftSpells.put(spell.getId(), spacecraft.merge(event.getPlayerId(), 1, Integer::sum));
        }
    }

    int count(UUID player, boolean forSpacecraft) {
        return (forSpacecraft ? spacecraft : artifacts).getOrDefault(player, 0);
    }

    int order(UUID spell, boolean forSpacecraft) {
        return (forSpacecraft ? spacecraftSpells : artifactSpells).getOrDefault(spell, 0);
    }

    @Override
    public void reset() {
        super.reset();
        artifacts.clear();
        spacecraft.clear();
        artifactSpells.clear();
        spacecraftSpells.clear();
    }
}
