package mage.abilities.effects.common;

import mage.abilities.Ability;
import mage.abilities.Mode;
import mage.abilities.dynamicvalue.DynamicValue;
import mage.abilities.dynamicvalue.common.StaticValue;
import mage.abilities.effects.OneShotEffect;
import mage.cards.Card;
import mage.cards.repository.CardCriteria;
import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import mage.constants.CardType;
import mage.constants.Outcome;
import mage.constants.Zone;
import mage.game.Game;
import mage.players.Player;
import mage.util.CardUtil;
import mage.util.RandomUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ConjureRandomArtifactEffect extends OneShotEffect {

    private final DynamicValue manaValue;
    private final int amount;

    public ConjureRandomArtifactEffect(int manaValue, int amount) {
        this(StaticValue.get(manaValue), amount);
    }

    public ConjureRandomArtifactEffect(DynamicValue manaValue, int amount) {
        super(Outcome.PutCardInPlay);
        if (amount < 1) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        this.manaValue = manaValue;
        this.amount = amount;
    }

    private ConjureRandomArtifactEffect(final ConjureRandomArtifactEffect effect) {
        super(effect);
        this.manaValue = effect.manaValue.copy();
        this.amount = effect.amount;
    }

    @Override
    public ConjureRandomArtifactEffect copy() {
        return new ConjureRandomArtifactEffect(this);
    }

    @Override
    public boolean apply(Game game, Ability source) {
        Player player = game.getPlayer(source.getControllerId());
        if (player == null) {
            return false;
        }

        // The AI's simulations run on threads that get interrupted, and an interrupted read closes the
        // card database for the whole server. Cards must not query it there (magefree/mage#7014).
        if (game.isSimulation()) {
            return true;
        }

        int value = manaValue.calculate(game, source, this);
        List<CardInfo> options = CardRepository.instance.findCards(
                new CardCriteria().types(CardType.ARTIFACT).manaValue(value)
        );
        if (options == null || options.isEmpty()) {
            game.informPlayers("No random artifact card with mana value of " + value + " was found.");
            return false;
        }

        List<CardInfo> validOptions = getUniqueCardOptions(options);
        Set<Card> cards = new HashSet<>();
        for (int i = 0; i < amount; i++) {
            Card card = createRandomCard(validOptions);
            if (card == null) {
                game.informPlayers("No usable random artifact card with mana value of " + value + " was found.");
                return false;
            }
            cards.add(card);
        }

        game.loadCards(cards, player.getId());
        return player.moveCards(cards, Zone.BATTLEFIELD, source, game);
    }

    static List<CardInfo> getUniqueCardOptions(List<CardInfo> options) {
        Map<String, CardInfo> cardsByName = new LinkedHashMap<>();
        for (CardInfo cardInfo : options) {
            cardsByName.putIfAbsent(cardInfo.getName(), cardInfo);
        }
        return new ArrayList<>(cardsByName.values());
    }

    private Card createRandomCard(List<CardInfo> options) {
        while (!options.isEmpty()) {
            int index = RandomUtil.nextInt(options.size());
            Card card = options.get(index).createCard();
            if (card != null) {
                return card;
            }
            options.remove(index);
        }
        return null;
    }

    @Override
    public String getText(Mode mode) {
        if (staticText != null && !staticText.isEmpty()) {
            return staticText;
        }
        return "conjure " + CardUtil.numberToText(amount, "a") + " random artifact card"
                + (amount == 1 ? " with mana value " : "s with mana value ")
                + manaValue + " onto the battlefield";
    }
}
