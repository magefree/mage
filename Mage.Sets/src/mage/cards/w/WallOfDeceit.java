
package mage.cards.w;

import java.util.UUID;
import mage.MageInt;
import mage.MageObjectReference;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.continuous.BecomesFaceDownCreatureEffect;
import mage.abilities.keyword.DefenderAbility;
import mage.abilities.keyword.MorphAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.game.Game;
import mage.game.permanent.Permanent;

/**
 *
 * @author fireshoes
 */
public final class WallOfDeceit extends CardImpl {

    public WallOfDeceit(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{U}");
        this.subtype.add(SubType.WALL);
        this.power = new MageInt(0);
        this.toughness = new MageInt(5);

        // Defender
        this.addAbility(DefenderAbility.getInstance());

        // {3}: Turn Wall of Deceit face down.
        this.addAbility(new SimpleActivatedAbility(new WallOfDeceitEffect(), new ManaCostsImpl<>("{3}")));

        // Morph {U}
        this.addAbility(new MorphAbility(this, new ManaCostsImpl<>("{U}")));
    }

    private WallOfDeceit(final WallOfDeceit card) {
        super(card);
    }

    @Override
    public WallOfDeceit copy() {
        return new WallOfDeceit(this);
    }
}

class WallOfDeceitEffect extends OneShotEffect {

    WallOfDeceitEffect() {
        super(Outcome.Detriment);
        this.staticText = "Turn {this} face down";
    }

    private WallOfDeceitEffect(final WallOfDeceitEffect effect) {
        super(effect);
    }

    @Override
    public WallOfDeceitEffect copy() {
        return new WallOfDeceitEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent sourcePermanent = source.getSourcePermanentIfItStillExists(game);
        if (sourcePermanent != null && BecomesFaceDownCreatureEffect.canBeTurnedFaceDown(sourcePermanent, game)) {
            game.addEffect(new BecomesFaceDownCreatureEffect(
                    null, new MageObjectReference(sourcePermanent, game), Duration.Custom,
                    BecomesFaceDownCreatureEffect.FaceDownType.MANUAL
            ), source);
            return true;
        }
        return false;
    }
}
