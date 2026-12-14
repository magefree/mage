
package mage.cards.p;

import mage.MageObject;
import mage.Mana;
import mage.ObjectColor;
import mage.abilities.Ability;
import mage.abilities.common.SimpleActivatedAbility;
import mage.abilities.costs.common.PayLifeCost;
import mage.abilities.costs.mana.ManaCostsImpl;
import mage.abilities.effects.PreventionEffectImpl;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Duration;
import mage.constants.Outcome;
import mage.game.Game;
import mage.game.events.GameEvent;
import mage.game.permanent.Permanent;
import mage.players.Player;
import mage.target.TargetSource;
import mage.util.CardUtil;

import java.util.List;
import java.util.UUID;

/**
 *
 * @author jeffwadsworth
 */
public final class ProtectiveSphere extends CardImpl {

    public ProtectiveSphere(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{2}{W}");

        // {1}, Pay 1 life: Prevent all damage that would be dealt to you this turn by a source of your choice that shares a color with the mana spent on this activation cost.
        Ability ability = new SimpleActivatedAbility(new ProtectiveSphereEffect(), new ManaCostsImpl<>("{1}"));
        ability.addCost(new PayLifeCost(1));
        this.addAbility(ability);

    }

    private ProtectiveSphere(final ProtectiveSphere card) {
        super(card);
    }

    @Override
    public ProtectiveSphere copy() {
        return new ProtectiveSphere(this);
    }
}

class ProtectiveSphereEffect extends PreventionEffectImpl {

    private final TargetSource target;
    private Mana manaUsed;

    public ProtectiveSphereEffect() {
        super(Duration.EndOfTurn, Integer.MAX_VALUE, false, false);
        this.staticText = "Prevent all damage that would be dealt to you "
                + "this turn by a source of your choice that shares a color "
                + "with the mana spent on this activation cost.";
        this.target = new TargetSource();
    }

    private ProtectiveSphereEffect(final ProtectiveSphereEffect effect) {
        super(effect);
        this.target = effect.target.copy();
        this.manaUsed = effect.manaUsed == null ? null : effect.manaUsed.copy();
    }

    @Override
    public ProtectiveSphereEffect copy() {
        return new ProtectiveSphereEffect(this);
    }

    @Override
    public void init(Ability source, Game game) {
        super.init(source, game);
        target.withNotTarget(true);
        target.setRequired(false);
        this.manaUsed = source.getManaCostsToPay().getUsedManaToPay();
        Player controller = game.getPlayer(source.getControllerId());
        Permanent protectiveSphere = game.getPermanent(source.getSourceId());
        if (controller != null && protectiveSphere != null) {
            protectiveSphere.addInfo("MANA USED",
                    CardUtil.addToolTipMarkTags("Last mana used for protective ability: " + this.manaUsed), game);
        }
        this.target.choose(Outcome.PreventDamage, source.getControllerId(), source.getSourceId(), source, game);
    }

    @Override
    public boolean applies(GameEvent event, Ability source, Game game) {
        if (super.applies(event, source, game) && manaUsed != null) {
            if (event.getTargetId().equals(source.getControllerId())
                    && event.getSourceId().equals(target.getFirstTarget())) {
                MageObject sourceObject = game.getObject(target.getFirstTarget());
                if (sourceObject != null) {
                    List<ObjectColor> colorsOfChosenSource = sourceObject.getColor(game).getColors();
                    if (colorsOfChosenSource.stream().anyMatch(c -> manaUsed.getColor(c.getOneColoredManaSymbol()) > 0)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
