package mage.cards.q;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.ContinuousEffectImpl;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.abilities.triggers.BeginningOfUpkeepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Layer;
import mage.constants.Outcome;
import mage.constants.SubLayer;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.TargetController;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.permanent.token.TreasureToken;

import java.util.UUID;

public final class QuarkHumbleProprietor extends CardImpl {

    public QuarkHumbleProprietor(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{R}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.FERENGI);
        this.subtype.add(SubType.ROGUE);
        this.power = new MageInt(1);
        this.toughness = new MageInt(2);

        // You can't sacrifice Treasure tokens.
        this.addAbility(new SimpleStaticAbility(new QuarkTreasureRestriction()));

        // At the beginning of each upkeep, create a Treasure token. (It's an artifact with "{T}, Sacrifice this token: Add one mana of any color.")
        this.addAbility(new BeginningOfUpkeepTriggeredAbility(
                TargetController.ANY, new CreateTokenEffect(new TreasureToken()), false
        ));
    }

    private QuarkHumbleProprietor(final QuarkHumbleProprietor card) {
        super(card);
    }

    @Override
    public QuarkHumbleProprietor copy() {
        return new QuarkHumbleProprietor(this);
    }
}

class QuarkTreasureRestriction extends ContinuousEffectImpl {

    QuarkTreasureRestriction() {
        super(Duration.WhileOnBattlefield, Layer.RulesEffects, SubLayer.NA, Outcome.Detriment);
        staticText = "You can't sacrifice Treasure tokens";
    }

    private QuarkTreasureRestriction(final QuarkTreasureRestriction effect) {
        super(effect);
    }

    @Override
    public QuarkTreasureRestriction copy() {
        return new QuarkTreasureRestriction(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        for (Permanent permanent : game.getBattlefield().getAllActivePermanents(source.getControllerId())) {
            if (permanent.isToken() && permanent.hasSubtype(SubType.TREASURE, game)) {
                permanent.setCanBeSacrificed(false);
            }
        }
        return true;
    }
}
