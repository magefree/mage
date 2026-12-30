package mage.filter.predicate.other;

import mage.MageObject;
import mage.filter.predicate.Predicate;
import mage.game.Game;
import mage.game.stack.StackAbility;
import mage.game.stack.StackObject;

/**
 * @author LevelX2
 */
public enum ArtifactSourcePredicate implements Predicate<StackObject> {
    instance;

    @Override
    public boolean apply(StackObject input, Game game) {
        if (!(input instanceof StackAbility)) {
            return false;
        }
        // source can be null, example: delayed trigger of a token that no longer exists
        MageObject sourceObject = ((StackAbility) input).getSourceObject(game);
        return sourceObject != null && sourceObject.isArtifact(game);
    }

    @Override
    public String toString() {
        return "Source(Artifact)";
    }
}
