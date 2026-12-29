package mage.cards.q;

import mage.MageInt;
import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.common.AttacksTriggeredAbility;
import mage.abilities.effects.mana.AddManaOfAnyColorEffect;
import mage.abilities.keyword.MenaceAbility;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SubType;
import mage.game.Game;
import mage.players.Player;

import java.util.UUID;

public final class QonosQuartermaster extends CardImpl {

    public QonosQuartermaster(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{1}{R}");
        this.addSubType(SubType.KLINGON, SubType.WARRIOR);
        this.power = new MageInt(2);
        this.toughness = new MageInt(2);

        // Menace
        this.addAbility(new MenaceAbility(false));

        // Whenever this creature attacks, add one mana of any color. Until end of turn, you don't lose this mana as steps and phases end.
        this.addAbility(new AttacksTriggeredAbility(new QuartermasterManaEffect()
                .setText("add one mana of any color. Until end of turn, you don't lose this mana as steps and phases end"), false));
    }

    private QonosQuartermaster(final QonosQuartermaster card) {
        super(card);
    }

    @Override
    public QonosQuartermaster copy() {
        return new QonosQuartermaster(this);
    }
}

final class QuartermasterManaEffect extends AddManaOfAnyColorEffect {

    QuartermasterManaEffect() {
        super(1);
    }

    private QuartermasterManaEffect(final QuartermasterManaEffect effect) {
        super(effect);
    }

    @Override
    protected void addManaToPool(Player player, Mana mana, Game game, Ability source) {
        player.getManaPool().addMana(mana, game, source, true);
    }

    @Override
    public QuartermasterManaEffect copy() {
        return new QuartermasterManaEffect(this);
    }
}
