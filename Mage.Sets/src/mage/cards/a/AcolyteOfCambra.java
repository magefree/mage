package mage.cards.a;

import java.util.UUID;
import mage.MageInt;
import mage.constants.SubType;
import mage.filter.common.FilterControlledPermanent;
import mage.filter.predicate.permanent.TokenPredicate;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.targetpointer.FixedTarget;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.condition.common.CastFromEverywhereSourceCondition;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenCopyTargetEffect;
import mage.abilities.keyword.VigilanceAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;

/**
 *
 * @author muz
 */
public final class AcolyteOfCambra extends CardImpl {

    public AcolyteOfCambra(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{4}{W}{W}");

        this.subtype.add(SubType.SEAL);
        this.subtype.add(SubType.CLERIC);
        this.power = new MageInt(4);
        this.toughness = new MageInt(4);

        // Vigilance
        this.addAbility(VigilanceAbility.getInstance());

        // When this creature enters, if you cast it, for each token you control, create a token that's a copy of it.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new AcolyteOfCambraEffect())
            .withInterveningIf(CastFromEverywhereSourceCondition.instance));
    }

    private AcolyteOfCambra(final AcolyteOfCambra card) {
        super(card);
    }

    @Override
    public AcolyteOfCambra copy() {
        return new AcolyteOfCambra(this);
    }
}

class AcolyteOfCambraEffect extends OneShotEffect {

    AcolyteOfCambraEffect() {
        super(Outcome.Benefit);
        this.staticText = "for each token you control, create a token that's a copy of it";
    }

    private AcolyteOfCambraEffect(final AcolyteOfCambraEffect effect) {
        super(effect);
    }

    @Override
    public AcolyteOfCambraEffect copy() {
        return new AcolyteOfCambraEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller != null) {
            FilterControlledPermanent filter = new FilterControlledPermanent("each token you control");
            filter.add(TokenPredicate.TRUE);
            for (Permanent permanent : game.getBattlefield().getAllActivePermanents(filter, controller.getId(), game)) {
                if (permanent != null) {
                    CreateTokenCopyTargetEffect effect = new CreateTokenCopyTargetEffect();
                    effect.setTargetPointer(new FixedTarget(permanent, game));
                    effect.apply(game, source);
                }
            }
            return true;
        }
        return false;
    }
}
