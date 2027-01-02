package mage.cards.i;

import mage.ConditionalMana;
import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.condition.Condition;
import mage.abilities.costs.common.TapSourceCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.common.DrawDiscardControllerEffect;
import mage.abilities.mana.ConditionalColorlessManaAbility;
import mage.abilities.mana.builder.ConditionalManaBuilder;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.game.Game;

import java.util.UUID;

public final class IsolinearProcessor extends CardImpl {

    public IsolinearProcessor(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT}, "{2}");

        // {T}: Add {C}. Spend this mana only to cast an artifact spell or activate an ability of an artifact source.
        // {2}, {T}: Draw a card, then discard a card.
        this.addAbility(new ConditionalColorlessManaAbility(1, new IsolinearProcessorManaBuilder()));
        Ability loot = new SimpleActivatedAbility(new DrawDiscardControllerEffect(), new ManaCostsImpl<>("{2}"));
        loot.addCost(new TapSourceCost());
        this.addAbility(loot);
    }

    private IsolinearProcessor(final IsolinearProcessor card) {
        super(card);
    }

    @Override
    public IsolinearProcessor copy() {
        return new IsolinearProcessor(this);
    }
}

class IsolinearProcessorManaBuilder extends ConditionalManaBuilder {

    @Override
    public ConditionalMana build(Object... options) {
        ConditionalMana restricted = new ConditionalMana(mana);
        restricted.addCondition(IsolinearProcessorManaCondition.INSTANCE);
        return restricted;
    }

    @Override
    public String getRule() {
        return "Spend this mana only to cast an artifact spell or activate an ability of an artifact source";
    }
}

enum IsolinearProcessorManaCondition implements Condition {
    INSTANCE;

    @Override
    public boolean apply(Game game, Ability source) {
        MageObject object = game.getObject(source);
        return object != null && object.isArtifact(game);
    }
}
