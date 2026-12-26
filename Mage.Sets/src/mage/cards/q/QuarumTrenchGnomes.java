package mage.cards.q;

import mage.MageInt;
import mage.MageObjectReference;
import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.ReplacementEffectImpl;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.*;
import mage.filter.FilterPermanent;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.events.ManaEvent;
import mage.game.events.TappedForManaEvent;
import mage.game.permanent.Permanent;
import mage.target.TargetPermanent;

import java.util.UUID;

public final class QuarumTrenchGnomes extends CardImpl {

    private static final FilterPermanent filter = new FilterPermanent(SubType.PLAINS, "Plains");

    public QuarumTrenchGnomes(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{3}{R}");

        this.subtype.add(SubType.GNOME);
        this.power = new MageInt(1);
        this.toughness = new MageInt(1);

        // {T}: If target Plains is tapped for mana, it produces colorless mana instead of white mana. (This effect lasts indefinitely.)
        Ability ability = new SimpleActivatedAbility(new QuarumTrenchGnomesEffect(), new TapSourceCost());
        ability.addTarget(new TargetPermanent(filter));
        this.addAbility(ability);
    }

    private QuarumTrenchGnomes(final QuarumTrenchGnomes card) {
        super(card);
    }

    @Override
    public QuarumTrenchGnomes copy() {
        return new QuarumTrenchGnomes(this);
    }
}

class QuarumTrenchGnomesEffect extends OneShotEffect {

    QuarumTrenchGnomesEffect() {
        super(Outcome.Detriment);
        staticText = "If target Plains is tapped for mana, it produces colorless mana instead of white mana. " +
                "<i>(This effect lasts indefinitely.)</i>";
    }

    private QuarumTrenchGnomesEffect(final QuarumTrenchGnomesEffect effect) {
        super(effect);
    }

    @Override
    public QuarumTrenchGnomesEffect copy() {
        return new QuarumTrenchGnomesEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent targetPlains = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (targetPlains == null) {
            return false;
        }
        game.addEffect(new QuarumTrenchGnomesReplacementEffect(new MageObjectReference(targetPlains, game)), source);
        return true;
    }
}

class QuarumTrenchGnomesReplacementEffect extends ReplacementEffectImpl {

    private final MageObjectReference targetPlains;

    QuarumTrenchGnomesReplacementEffect(MageObjectReference targetPlains) {
        super(Duration.Custom, Outcome.Detriment);
        this.targetPlains = targetPlains;
    }

    private QuarumTrenchGnomesReplacementEffect(final QuarumTrenchGnomesReplacementEffect effect) {
        super(effect);
        this.targetPlains = effect.targetPlains;
    }

    @Override
    public QuarumTrenchGnomesReplacementEffect copy() {
        return new QuarumTrenchGnomesReplacementEffect(this);
    }

    @Override
    public boolean checksEventType(GameEvent event, Game game) {
        return event.getType() == GameEvent.EventType.TAPPED_FOR_MANA;
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        if (targetPlains.getPermanent(game) == null) {
            discard();
            return false;
        }
        Permanent tapped = ((TappedForManaEvent) event).getPermanent();
        if (tapped == null || !targetPlains.refersTo(tapped, game)) {
            return false;
        }
        // replaces only white mana (ruling 2008-08-01)
        Mana mana = ((ManaEvent) event).getMana();
        return mana != null && mana.getWhite() > 0;
    }

    @Override
    public boolean replaceEvent(GameEvent event, Ability source, Game game) {
        Mana mana = ((ManaEvent) event).getMana();
        int white = mana.getWhite();
        if (white > 0) {
            mana.setWhite(0);
            mana.add(Mana.ColorlessMana(white));
        }
        return false;
    }
}
