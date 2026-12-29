package mage.cards.g;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.CreateTokenEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.permanent.token.NeurofluxHeirloomToken;
import mage.target.TargetPermanent;
import mage.util.functions.EmptyCopyApplier;

import java.util.UUID;

public final class GwyndalaTheProgeny extends CardImpl {

    public GwyndalaTheProgeny(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.VAU_NAKAT);
        this.subtype.add(SubType.ADVISOR);
        this.power = new MageInt(1);
        this.toughness = new MageInt(1);

        // When Gwyndala enters, create a colorless Equipment artifact token named Neuroflux Heirloom with "Equipped creature gets +1/+1" and equip {2}. Attach it to Gwyndala.
        this.addAbility(new EntersBattlefieldTriggeredAbility(new GwyndalaHeirloomEffect()));

        // {2}: Each Equipment token you control becomes a copy of target Equipment you control until end of turn.
        Ability ability = new SimpleActivatedAbility(new GwyndalaCopyEquipmentEffect(), new ManaCostsImpl<>("{2}"));
        ability.addTarget(new TargetPermanent(StaticFilters.FILTER_CONTROLLED_PERMANENT_EQUIPMENT));
        this.addAbility(ability);
    }

    private GwyndalaTheProgeny(final GwyndalaTheProgeny card) {
        super(card);
    }

    @Override
    public GwyndalaTheProgeny copy() {
        return new GwyndalaTheProgeny(this);
    }
}

class GwyndalaHeirloomEffect extends OneShotEffect {

    GwyndalaHeirloomEffect() {
        super(Outcome.PutCreatureInPlay);
        staticText = "create a colorless Equipment artifact token named Neuroflux Heirloom with "
                + "\"Equipped creature gets +1/+1\" and equip {2}. Attach it to {this}";
    }

    private GwyndalaHeirloomEffect(final GwyndalaHeirloomEffect effect) {
        super(effect);
    }

    @Override
    public GwyndalaHeirloomEffect copy() {
        return new GwyndalaHeirloomEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        CreateTokenEffect create = new CreateTokenEffect(new NeurofluxHeirloomToken());
        create.apply(game, source);
        Permanent gwyndala = source.getSourcePermanentIfItStillExists(game);
        if (gwyndala != null) {
            for (UUID id : create.getLastAddedTokenIds()) {
                Permanent token = game.getPermanent(id);
                if (token != null && token.hasSubtype(SubType.EQUIPMENT, game)) {
                    gwyndala.addAttachment(id, source, game);
                }
            }
        }
        return true;
    }
}

class GwyndalaCopyEquipmentEffect extends OneShotEffect {

    GwyndalaCopyEquipmentEffect() {
        super(Outcome.Copy);
        staticText = "Each Equipment token you control becomes a copy of target Equipment you control until end of turn";
    }

    private GwyndalaCopyEquipmentEffect(final GwyndalaCopyEquipmentEffect effect) {
        super(effect);
    }

    @Override
    public GwyndalaCopyEquipmentEffect copy() {
        return new GwyndalaCopyEquipmentEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Permanent equipment = game.getPermanent(getTargetPointer().getFirst(game, source));
        if (equipment == null) {
            return false;
        }
        for (Permanent permanent : game.getBattlefield().getAllActivePermanents(source.getControllerId())) {
            if (permanent.isToken() && permanent.hasSubtype(SubType.EQUIPMENT, game)
                    && !permanent.getId().equals(equipment.getId())) {
                game.copyPermanent(Duration.EndOfTurn, equipment, permanent.getId(), source, new EmptyCopyApplier());
            }
        }
        return true;
    }
}
