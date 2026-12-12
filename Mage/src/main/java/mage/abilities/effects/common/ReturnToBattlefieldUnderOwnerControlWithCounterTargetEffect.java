package mage.abilities.effects.common;

import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.counters.Counter;
import mage.counters.Counters;
import mage.game.Game;
import mage.util.CardUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * @author Susucr
 */
public class ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect extends ReturnToBattlefieldUnderOwnerControlTargetEffect {

    private final Counters counters;
    private String counterText;

    public ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(Counter counter) {
        this(counter, false, false, false);
    }

    public ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(Counter counter, boolean additional, boolean tapped, boolean returnFromExileZoneOnly) {
        this(new Counters(counter), additional, tapped, returnFromExileZoneOnly);
    }

    public ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(Counters counters) {
        this(counters, false, false, false);
    }

    public ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(Counters counters, boolean additional, boolean tapped, boolean returnFromExileZoneOnly) {
        super(tapped, returnFromExileZoneOnly);
        this.counters = counters.copy();
        this.counterText = makeText(this.counters, additional);
    }

    protected ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(final ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect effect) {
        super(effect);
        this.counters = effect.counters.copy();
        this.counterText = effect.counterText;
    }

    @Override
    public ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect copy() {
        return new ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect(this);
    }

    public ReturnToBattlefieldUnderOwnerControlWithCounterTargetEffect withCountersText(String counterText) {
        this.counterText = " with " + counterText;
        return this;
    }

    @Override
    public boolean apply(Game game, Ability source) {
        for (UUID cardId : getCardsToReturn(game, source)) {
            game.setEnterWithCounters(cardId, counters.copy());
        }
        return super.apply(game, source);
    }

    private static String makeText(Counters counters, boolean additional) {
        List<String> parts = new ArrayList<>();
        for (Counter counter : counters.values()) {
            StringBuilder sb = new StringBuilder();
            if (additional) {
                sb.append(CardUtil.numberToText(counter.getCount(), "an"));
                sb.append(" additional");
            } else {
                sb.append(CardUtil.numberToText(counter.getCount(), "a"));
            }
            sb.append(' ');
            sb.append(counter.getName());
            sb.append(" counter");
            if (counter.getCount() != 1) {
                sb.append('s');
            }
            parts.add(sb.toString());
        }
        return " with " + CardUtil.concatWithAnd(parts);
    }

    @Override
    public String getText(Mode mode) {
        if (staticText != null && !staticText.isEmpty()) {
            return staticText;
        }
        return super.getText(mode) + counterText + (getTargetPointer().isPlural(mode.getTargets()) ? " on them" : " on it");
    }
}
