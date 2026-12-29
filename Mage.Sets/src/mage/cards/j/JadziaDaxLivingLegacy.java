package mage.cards.j;

import mage.MageInt;
import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.DiscardSourceCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.dynamicvalue.common.CountersSourceCount;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.counter.AddCountersSourceEffect;
import mage.abilities.effects.common.counter.AddCountersTargetEffect;
import mage.abilities.effects.mana.AddManaToManaPoolSourceControllerEffect;
import mage.abilities.triggers.BeginningOfFirstMainTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.counters.CounterType;
import mage.game.Game;
import mage.target.common.TargetCreaturePermanent;

import java.util.UUID;

public final class JadziaDaxLivingLegacy extends CardImpl {

    public JadziaDaxLivingLegacy(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{G}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.TRILL);
        this.subtype.add(SubType.SCIENTIST);
        this.power = new MageInt(0);
        this.toughness = new MageInt(1);

        // At the beginning of your first main phase, put a +1/+1 counter on Jadzia Dax, then add an amount of {G} equal to the number of counters on her.
        Ability main = new BeginningOfFirstMainTriggeredAbility(
                new AddCountersSourceEffect(CounterType.P1P1.createInstance())
        );
        main.addEffect(new JadziaDaxManaEffect());
        this.addAbility(main);

        // Transfer Symbiont — {2}{G}, Discard this card: Put two +1/+1 counters on target creature.
        Ability transfer = new SimpleActivatedAbility(
                Zone.HAND, new AddCountersTargetEffect(CounterType.P1P1.createInstance(2)),
                new ManaCostsImpl<>("{2}{G}")
        );
        transfer.addCost(new DiscardSourceCost());
        transfer.addTarget(new TargetCreaturePermanent());
        this.addAbility(transfer.withFlavorWord("Transfer Symbiont"));
    }

    private JadziaDaxLivingLegacy(final JadziaDaxLivingLegacy card) {
        super(card);
    }

    @Override
    public JadziaDaxLivingLegacy copy() {
        return new JadziaDaxLivingLegacy(this);
    }
}

class JadziaDaxManaEffect extends OneShotEffect {

    JadziaDaxManaEffect() {
        super(Outcome.PutManaInPool);
        staticText = ", then add an amount of {G} equal to the number of counters on her";
    }

    private JadziaDaxManaEffect(final JadziaDaxManaEffect effect) {
        super(effect);
    }

    @Override
    public JadziaDaxManaEffect copy() {
        return new JadziaDaxManaEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        int amount = CountersSourceCount.ANY.calculate(game, source, this);
        return new AddManaToManaPoolSourceControllerEffect(Mana.GreenMana(amount)).apply(game, source);
    }
}
