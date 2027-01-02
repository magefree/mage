package mage.cards.t;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.EntersBattlefieldTriggeredAbility;
import mage.abilities.condition.common.IsStepCondition;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.keyword.FlashAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.PhaseStep;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.filter.StaticFilters;
import mage.game.Game;
import mage.game.combat.CombatGroup;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetPermanent;
import mage.target.common.TargetDefender;

public final class TuvokChiefTacticalOfficer extends CardImpl {

    public TuvokChiefTacticalOfficer(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.addSubType(SubType.VULCAN, SubType.OFFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(3);

        // Flash
        this.addAbility(FlashAbility.getInstance());

        // When Tuvok enters during the declare attackers step, choose up to two target attacking creatures. For each of them, you may reselect which player or permanent that creature is attacking. (A creature can't attack its controller.)
        Ability ability = new EntersBattlefieldTriggeredAbility(new TuvokReselectEffect())
                .withTriggerCondition(new IsStepCondition(PhaseStep.DECLARE_ATTACKERS, false));
        ability.addTarget(new TargetPermanent(0, 2, StaticFilters.FILTER_ATTACKING_CREATURES));
        this.addAbility(ability);
    }

    private TuvokChiefTacticalOfficer(final TuvokChiefTacticalOfficer card) {
        super(card);
    }

    @Override
    public TuvokChiefTacticalOfficer copy() {
        return new TuvokChiefTacticalOfficer(this);
    }
}

final class TuvokReselectEffect extends OneShotEffect {

    TuvokReselectEffect() {
        super(Outcome.Benefit);
        staticText = "choose up to two target attacking creatures. For each of them, you may reselect which player or permanent that creature is attacking";
    }

    private TuvokReselectEffect(final TuvokReselectEffect effect) {
        super(effect);
    }

    @Override
    public TuvokReselectEffect copy() {
        return new TuvokReselectEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player chooser = game.getPlayer(source.getControllerId());
        if (chooser == null) {
            return false;
        }
        for (UUID id : getTargetPointer().getTargets(game, source)) {
            Permanent attacker = game.getPermanent(id);
            CombatGroup group = game.getCombat().findGroup(id);
            if (attacker == null || group == null
                    || !chooser.chooseUse(Outcome.Benefit, "Reselect the defender for " + attacker.getLogName() + "?", source, game)) {
                continue;
            }
            Set<UUID> defenders = new HashSet<>();
            Set<UUID> opponents = game.getOpponents(attacker.getControllerId());
            for (UUID candidate : game.getCombat().getDefenders()) {
                Permanent permanent = game.getPermanent(candidate);
                UUID player = permanent == null ? candidate
                        : permanent.isBattle(game) ? permanent.getProtectorId() : permanent.getControllerId();
                if (opponents.contains(player)) {
                    defenders.add(candidate);
                }
            }
            TargetDefender target = new TargetDefender(defenders);
            if (!chooser.chooseTarget(Outcome.Damage, target, source, game)
                    || group.getDefenderId().equals(target.getFirstTarget())) {
                continue;
            }
            if (group.getAttackers().size() == 1) {
                group.changeDefenderPostDeclaration(target.getFirstTarget(), game);
                continue;
            }
            // only the chosen creature is moved from a band, and it's not declared as an attacker again
            if (attacker.getBandedCards() != null) {
                for (UUID bandedId : attacker.getBandedCards()) {
                    Permanent banded = game.getPermanent(bandedId);
                    if (banded != null) {
                        banded.removeBandedCard(id);
                    }
                }
            }
            attacker.clearBandedCards();
            group.getAttackers().remove(id);
            game.getCombat().addAttackerToCombat(id, target.getFirstTarget(), game);
        }
        return true;
    }
}
