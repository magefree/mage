package mage.game.permanent.token;

import mage.MageInt;
import mage.abilities.keyword.FlyingAbility;
import mage.constants.CardType;
import mage.constants.SubType;

public final class SpacecraftIllusionToken extends TokenImpl {

    public SpacecraftIllusionToken() {
        super("Spacecraft Illusion Token", "4/3 colorless Spacecraft Illusion artifact creature token with flying");
        cardType.add(CardType.ARTIFACT);
        cardType.add(CardType.CREATURE);
        addSubType(SubType.SPACECRAFT, SubType.ILLUSION);
        power = new MageInt(4);
        toughness = new MageInt(3);
        addAbility(FlyingAbility.getInstance());
    }

    private SpacecraftIllusionToken(final SpacecraftIllusionToken token) {
        super(token);
    }

    @Override
    public SpacecraftIllusionToken copy() {
        return new SpacecraftIllusionToken(this);
    }
}
