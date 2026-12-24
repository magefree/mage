package mage.cards.a;

import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.RestrictionEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.abilities.effects.common.TargetPlayerGainControlSourceEffect;
import mage.abilities.effects.common.continuous.CantBeSacrificedSourceEffect;
import mage.abilities.keyword.IndestructibleAbility;
import mage.abilities.keyword.TrampleAbility;
import mage.abilities.triggers.BeginningOfEndStepTriggeredAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.target.common.TargetOpponent;

/**
 *
 * @author muz
 */
public final class Anthrozoan extends CardImpl {

    public Anthrozoan(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ARTIFACT, CardType.CREATURE}, "{7}");

        this.subtype.add(SubType.CONSTRUCT);
        this.power = new MageInt(7);
        this.toughness = new MageInt(7);

        // Trample
        this.addAbility(TrampleAbility.getInstance());

        // Indestructible
        this.addAbility(IndestructibleAbility.getInstance());

        // This creature can't be sacrificed and can't attack its owner.
        this.addAbility(new SimpleStaticAbility(new CantBeSacrificedSourceEffect()
                .setText("This creature can't be sacrificed")));
        this.addAbility(new SimpleStaticAbility(new AnthrozoanCantAttackOwnerEffect()));

        // At the beginning of your end step, target opponent gains control of this creature. If they do, you draw two cards.
        Ability ability = new BeginningOfEndStepTriggeredAbility(new AnthrozoanControlEffect());
        ability.addTarget(new TargetOpponent());
        this.addAbility(ability);
    }

    private Anthrozoan(final Anthrozoan card) {
        super(card);
    }

    @Override
    public Anthrozoan copy() {
        return new Anthrozoan(this);
    }
}

class AnthrozoanCantAttackOwnerEffect extends RestrictionEffect {

    AnthrozoanCantAttackOwnerEffect() {
        super(Duration.WhileOnBattlefield, Outcome.Detriment);
        staticText = "This creature can't attack its owner";
    }

    private AnthrozoanCantAttackOwnerEffect(final AnthrozoanCantAttackOwnerEffect effect) {
        super(effect);
    }

    @Override
    public boolean applies(Permanent permanent, Ability source, Game game) {
        return permanent.getId().equals(source.getSourceId());
    }

    @Override
    public boolean canAttack(Permanent attacker, UUID defenderId, Ability source, Game game, boolean canUseChooseDialogs) {
        if (defenderId == null || attacker == null) {
            return true;
        }
        return !defenderId.equals(attacker.getOwnerId());
    }

    @Override
    public AnthrozoanCantAttackOwnerEffect copy() {
        return new AnthrozoanCantAttackOwnerEffect(this);
    }
}

class AnthrozoanControlEffect extends TargetPlayerGainControlSourceEffect {

    AnthrozoanControlEffect() {
        super();
        staticText = "target opponent gains control of {this}. If they do, you draw two cards";
    }

    private AnthrozoanControlEffect(final AnthrozoanControlEffect effect) {
        super(effect);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        if (!super.apply(game, source)) {
            return false;
        }
        game.processAction();
        UUID opponentId = getTargetPointer().getFirst(game, source);
        Permanent permanent = source.getSourcePermanentIfItStillExists(game);
        if (permanent == null || !permanent.isControlledBy(opponentId)) {
            return false;
        }
        return new DrawCardSourceControllerEffect(2).apply(game, source);
    }

    @Override
    public AnthrozoanControlEffect copy() {
        return new AnthrozoanControlEffect(this);
    }
}
