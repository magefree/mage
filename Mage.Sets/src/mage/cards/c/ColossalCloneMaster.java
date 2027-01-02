package mage.cards.c;

import mage.MageInt;
import mage.MageObject;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldAbility;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.dynamicvalue.common.StrangeNewWorldsValue;
import mage.abilities.effects.common.CopyPermanentEffect;
import mage.abilities.effects.common.continuous.SetBasePowerToughnessSourceEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.util.functions.CopyApplier;

import java.util.UUID;

public final class ColossalCloneMaster extends CardImpl {

    public ColossalCloneMaster(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{5}{U}");
        this.addSubType(SubType.GIANT);
        this.power = new MageInt(0);
        this.toughness = new MageInt(0);

        // Strange new worlds — You may have this creature enter as a copy of any creature on the battlefield, except it isn't legendary and it has "This creature's power and toughness are each equal to the number of differently named lands you control."
        this.addAbility(new EntersBattlefieldAbility(new CopyPermanentEffect(
                StaticFilters.FILTER_PERMANENT_CREATURE, new ColossalCloneApplier())
                .setText("as a copy of any creature on the battlefield, except it isn't legendary "
                        + "and it has \"This creature's power and toughness are each equal to the number of differently named lands you control.\""), true).withFlavorWord("Strange new worlds"));
    }

    private ColossalCloneMaster(final ColossalCloneMaster card) {
        super(card);
    }

    @Override
    public ColossalCloneMaster copy() {
        return new ColossalCloneMaster(this);
    }
}

final class ColossalCloneApplier extends CopyApplier {

    @Override
    public boolean apply(Game game, MageObject blueprint, Ability source, UUID copyToObjectId) {
        blueprint.removeSuperType(SuperType.LEGENDARY);
        blueprint.getAbilities().add(new SimpleStaticAbility(new SetBasePowerToughnessSourceEffect(
                StrangeNewWorldsValue.instance).setText("This creature's power and toughness are each equal to "
                        + "the number of differently named lands you control")));
        return true;
    }
}
