package mage.filter.predicate.mageobject;

import mage.MageObject;
import mage.filter.predicate.Predicate;
import mage.game.Game;

public enum SeaMonsterPredicate implements Predicate<MageObject> {
    instance;

    @Override
    public boolean apply(MageObject input, Game game) {
        return input.isSeaMonster(game);
    }

    @Override
    public String toString() {
        return "Sea monster";
    }
}
