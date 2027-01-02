package mage.cards.n;

import mage.MageInt;
import mage.abilities.Ability;
import mage.abilities.common.SimpleStaticAbility;
import mage.abilities.effects.EntersBattlefieldEffect;
import mage.abilities.common.SpellCastOpponentTriggeredAbility;
import mage.abilities.effects.OneShotEffect;
import mage.abilities.effects.common.DrawCardSourceControllerEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.SetTargetPointer;
import mage.constants.SubType;
import mage.constants.SuperType;
import mage.constants.Zone;
import mage.filter.FilterSpell;
import mage.filter.predicate.ObjectSourcePlayer;
import mage.filter.predicate.ObjectSourcePlayerPredicate;
import mage.game.Game;
import mage.game.permanent.Permanent;
import mage.game.stack.StackObject;
import mage.players.Player;

import java.util.UUID;

public final class NyotaUhuraCommunications extends CardImpl {

    private static final FilterSpell FILTER = new FilterSpell("a spell with mana value equal to the chosen number");

    static {
        FILTER.add(UhuraManaValuePredicate.INSTANCE);
    }

    public NyotaUhuraCommunications(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.CREATURE}, "{2}{U}");
        this.supertype.add(SuperType.LEGENDARY);
        this.subtype.add(SubType.HUMAN);
        this.subtype.add(SubType.OFFICER);
        this.power = new MageInt(2);
        this.toughness = new MageInt(4);

        // Hailing Frequencies — As Nyota Uhura enters, choose a number between 0 and 10.
        this.addAbility(new SimpleStaticAbility(Zone.ALL, new EntersBattlefieldEffect(
                new UhuraChooseNumberEffect(), null, "as {this} enters, choose a number between 0 and 10", true, false))
                .withFlavorWord("Hailing Frequencies"));

        // Open a Channel — Whenever an opponent casts a spell with mana value equal to the chosen number, you draw a card.
        this.addAbility(new SpellCastOpponentTriggeredAbility(
                Zone.BATTLEFIELD, new DrawCardSourceControllerEffect(1, true), FILTER, false, SetTargetPointer.NONE
        ).withFlavorWord("Open a Channel"));
    }

    private NyotaUhuraCommunications(final NyotaUhuraCommunications card) {
        super(card);
    }

    @Override
    public NyotaUhuraCommunications copy() {
        return new NyotaUhuraCommunications(this);
    }
}

enum UhuraManaValuePredicate implements ObjectSourcePlayerPredicate<StackObject> {
    INSTANCE;

    @Override
    public boolean apply(ObjectSourcePlayer<StackObject> input, Game game) {
        Object chosen = game.getState().getValue(UhuraChooseNumberEffect.key(input.getSource()));
        return chosen instanceof Integer && input.getObject().getManaValue() == (Integer) chosen;
    }
}

class UhuraChooseNumberEffect extends OneShotEffect {

    UhuraChooseNumberEffect() {
        super(Outcome.Benefit);
        staticText = "choose a number between 0 and 10";
    }

    private UhuraChooseNumberEffect(final UhuraChooseNumberEffect effect) {
        super(effect);
    }

    static String key(Ability source) {
        return "uhuraNumber_" + source.getSourceId() + '_' + source.getStackMomentSourceZCC();
    }

    @Override
    public UhuraChooseNumberEffect copy() {
        return new UhuraChooseNumberEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player controller = game.getPlayer(source.getControllerId());
        if (controller == null) {
            return false;
        }
        int number = controller.getAmount(0, 10, "Choose a number", source, game);
        game.getState().setValue(key(source), number);
        Permanent permanent = game.getPermanentEntering(source.getSourceId());
        if (permanent != null) {
            permanent.addInfo("chosen number", "Chosen number: " + number, game);
            game.informPlayers(permanent.getLogName() + ", chosen number: " + number);
        }
        return true;
    }
}
