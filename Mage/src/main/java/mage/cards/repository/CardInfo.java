package mage.cards.repository;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import mage.ObjectColor;
import mage.abilities.SpellAbility;
import mage.cards.*;
import mage.cards.mock.MockCard;
import mage.cards.mock.MockSplitCard;
import mage.constants.*;
import mage.util.CardUtil;
import mage.util.SubTypes;
import org.apache.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Auto-generated table on each release, so no need SQL-updates on structure changes.
 *
 * @author North, JayDi85
 */
@DatabaseTable(tableName = "card")
public class CardInfo {

    private static final int MAX_RULE_LENGTH = 750;

    private static final String SEPARATOR = "@@@";

    public static final String SPLIT_MANA_SEPARATOR_SHORT = "*";
    public static final String SPLIT_MANA_SEPARATOR_FULL = "{" + SPLIT_MANA_SEPARATOR_SHORT + "}";
    public static final String SPLIT_MANA_SEPARATOR_RENDER = " / ";

    @DatabaseField(indexName = "name_index")
    protected String name;
    @DatabaseField(indexName = "setCode_cardNumber_index")
    protected String setCode;
    @DatabaseField(indexName = "setCode_cardNumber_index")
    protected String cardNumber;
    /**
     * Fast access to numerical card number (number without prefix/postfix: 123b -> 123)
     */
    @DatabaseField(indexName = "cardNumberAsInt_index")
    protected int cardNumberAsInt;
    @DatabaseField(indexName = "className_index")
    protected String className;
    @DatabaseField
    protected String power;
    @DatabaseField
    protected String toughness;
    @DatabaseField
    protected String startingLoyalty;
    @DatabaseField
    protected String startingDefense;
    @DatabaseField
    protected int manaValue;
    @DatabaseField(dataType = DataType.ENUM_STRING)
    protected Rarity rarity;
    @DatabaseField
    protected String types;
    @DatabaseField
    protected String subtypes;
    @DatabaseField
    protected String supertypes;
    @DatabaseField
    protected String manaCosts;
    @DatabaseField(dataType = DataType.STRING, width = MAX_RULE_LENGTH)
    protected String rules;
    @DatabaseField
    protected boolean black;
    @DatabaseField
    protected boolean blue;
    @DatabaseField
    protected boolean green;
    @DatabaseField
    protected boolean red;
    @DatabaseField
    protected boolean white;
    @DatabaseField
    protected String frameColor;
    @DatabaseField
    protected String frameStyle;
    @DatabaseField
    protected boolean variousArt;
    @DatabaseField
    protected boolean splitCard;
    @DatabaseField
    protected boolean splitCardFuse;
    @DatabaseField
    protected boolean splitCardAftermath;
    @DatabaseField
    protected boolean splitCardHalf;
    @DatabaseField
    protected boolean flipCard;
    @DatabaseField(indexName = "nightCard_index")
    protected boolean nightCard;
    @DatabaseField
    protected boolean meldCard;
    @DatabaseField
    protected String flipCardName;
    @DatabaseField
    protected boolean cardWithSpellOption;
    @DatabaseField
    protected String spellOptionCardName;
    @DatabaseField
    protected boolean doubleFacedCard;
    @DatabaseField
    protected boolean modalDoubleFacedCard;
    @DatabaseField
    protected String doubleFacedSecondSideName;
    @DatabaseField
    protected String alternativeTypes;
    @DatabaseField
    protected String alternativeSupertypes;
    @DatabaseField
    protected String meldsToCardName;
    @DatabaseField
    protected boolean isExtraDeckCard;

    // if you add new field with card side name then update CardInfo.getAlternativeName and CardRepository.NAME_QUERY_COLUMNS too

    public enum ManaCostSide {
        LEFT, RIGHT, ALL
    }

    public CardInfo() {
    }

    public CardInfo(Card card) {
        this.name = card.getName();
        this.cardNumber = card.getCardNumber();
        this.cardNumberAsInt = CardUtil.parseCardNumberAsInt(card.getCardNumber());
        this.setCode = card.getExpansionSetCode();
        this.className = card.getClass().getCanonicalName();
        this.power = card.getPower().toString();
        this.toughness = card.getToughness().toString();
        this.manaValue = card.getManaValue();
        this.rarity = card.getRarity();
        this.splitCard = card instanceof SplitCard;
        this.splitCardFuse = card.getSpellAbility() != null && card.getSpellAbility().getSpellAbilityType() == SpellAbilityType.SPLIT_FUSED;
        this.splitCardAftermath = card.getSpellAbility() != null && card.getSpellAbility().getSpellAbilityType() == SpellAbilityType.SPLIT_AFTERMATH;

        this.flipCard = card.isFlipCard();
        this.flipCardName = card.getFlipCardName();
        this.alternativeTypes = "";
        this.alternativeSupertypes = "";
        if (card.isFlipCard() && card.getFlipCardName() != null && !card.getFlipCardName().isEmpty()) {
            this.setAlternativeTypes(card.getFlipCardTypes());
            this.setAlternativeSuperTypes(card.getSuperType());
        }

        Card meldToCard = card.getMeldsToCard();
        if (meldToCard != null) {
            this.meldsToCardName = meldToCard.getName();
        }

        this.nightCard = card.isNightCard();
        this.meldCard = card instanceof MeldCard;

        if (card instanceof CardWithSpellOption) {
            this.cardWithSpellOption = true;
            SpellOptionCard spellCard = ((CardWithSpellOption) card).getSpellCard();
            this.spellOptionCardName = spellCard.getName();
            this.setAlternativeTypes(spellCard.getCardType());
            this.setAlternativeSuperTypes(spellCard.getSuperType());
        }

        if (card instanceof DoubleFacedCard) {
            this.doubleFacedCard = true;
            this.modalDoubleFacedCard = card instanceof ModalDoubleFacedCard;
            DoubleFacedCardHalf rightHalf = ((DoubleFacedCard) card).getRightHalfCard();
            this.doubleFacedSecondSideName = rightHalf.getName();
            this.setAlternativeTypes(rightHalf.getCardType());
            this.setAlternativeSuperTypes(rightHalf.getSuperType());
        }

        if (card.getFrameStyle() != null) {
            this.frameStyle = card.getFrameStyle().toString();
        }
        this.frameColor = card.getFrameColor(null).toString();
        this.variousArt = card.getUsesVariousArt();
        this.blue = card.getColor(null).isBlue();
        this.black = card.getColor(null).isBlack();
        this.green = card.getColor(null).isGreen();
        this.red = card.getColor(null).isRed();
        this.white = card.getColor(null).isWhite();

        this.setTypes(card.getCardType());
        this.setSubtypes(card.getSubtype().stream().map(SubType::toString).collect(Collectors.toList()));
        this.setSuperTypes(card.getSuperType());

        // mana cost can contains multiple cards (split left/right, modal double faces, card/adventure)
        if (card instanceof SplitCard) {
            List<String> manaCostLeft = ((SplitCard) card).getLeftHalfCard().getManaCostSymbols();
            List<String> manaCostRight = ((SplitCard) card).getRightHalfCard().getManaCostSymbols();
            this.setManaCosts(CardUtil.concatManaSymbols(SPLIT_MANA_SEPARATOR_FULL, manaCostLeft, manaCostRight));
        } else if (card instanceof ModalDoubleFacedCard) {
            List<String> manaCostLeft = ((ModalDoubleFacedCard) card).getLeftHalfCard().getManaCostSymbols();
            List<String> manaCostRight = ((ModalDoubleFacedCard) card).getRightHalfCard().getManaCostSymbols();
            this.setManaCosts(CardUtil.concatManaSymbols(SPLIT_MANA_SEPARATOR_FULL, manaCostLeft, manaCostRight));
        } else if (card instanceof CardWithSpellOption) {
            List<String> manaCostLeft = ((CardWithSpellOption) card).getSpellCard().getManaCostSymbols();
            List<String> manaCostRight = card.getManaCostSymbols();
            this.setManaCosts(CardUtil.concatManaSymbols(SPLIT_MANA_SEPARATOR_FULL, manaCostLeft, manaCostRight));
        } else {
            this.setManaCosts(card.getManaCostSymbols());
        }

        int length = 0;
        List<String> rulesList = new ArrayList<>();
        // All cards must use getRules logic, so no special code here for rules, example:
        // - split card: show all rules from both sides
        // - mdf card: return main side's rules only (GUI can toggle it to another side)
        for (String rule : card.getRules()) {
            length += rule.length();
            rulesList.add(rule);
        }

        if (length > MAX_RULE_LENGTH) {
            length = 0;
            List<String> shortRules = new ArrayList<>();
            for (String rule : rulesList) {
                if (length + rule.length() + 3 <= MAX_RULE_LENGTH) {
                    shortRules.add(rule);
                    length += rule.length() + 3;
                } else {
                    shortRules.add(rule.substring(0, MAX_RULE_LENGTH - (length + 3)));
                    break;
                }
            }
            Logger.getLogger(CardInfo.class).warn("Card rule text was cut - cardname: " + card.getName());
            this.setRules(shortRules);
        } else {
            this.setRules(rulesList);
        }

        SpellAbility spellAbility = card.getSpellAbility();
        if (spellAbility != null) {
            SpellAbilityType spellAbilityType = spellAbility.getSpellAbilityType();
            if (spellAbilityType == SpellAbilityType.SPLIT_LEFT || spellAbilityType == SpellAbilityType.SPLIT_RIGHT) {
                this.className = this.setCode + '.' + this.name;
                this.splitCardHalf = true;
            }
        }

        // Starting loyalty
        this.startingLoyalty = CardUtil.convertLoyaltyOrDefense(card.getStartingLoyalty());
        this.startingDefense = CardUtil.convertLoyaltyOrDefense(card.getStartingDefense());

        this.isExtraDeckCard = card.isExtraDeckCard();
    }

    /**
     * Create normal card (with full abilities)
     */
    public Card createCard() {
        return CardImpl.createCard(className, new CardSetInfo(name, setCode, cardNumber, rarity, new CardGraphicInfo(FrameStyle.valueOf(frameStyle), variousArt)));
    }

    /**
     * Create deck editor's mock card (with text only instead real abilities)
     */
    public Card createMockCard() {
        if (this.splitCard) {
            return new MockSplitCard(this);
        } else {
            return new MockCard(this);
        }
    }

    public boolean usesVariousArt() {
        return variousArt;
    }

    public ObjectColor getColor() {
        ObjectColor color = new ObjectColor();
        color.setBlack(black);
        color.setBlue(blue);
        color.setGreen(green);
        color.setRed(red);
        color.setWhite(white);
        return color;
    }

    public ObjectColor getFrameColor() {
        return new ObjectColor(frameColor);
    }

    public FrameStyle getFrameStyle() {
        return FrameStyle.valueOf(this.frameStyle);
    }

    private String joinList(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (Object item : items) {
            sb.append(item.toString()).append(SEPARATOR);
        }
        return sb.toString();
    }

    public static List<String> parseList(String list, ManaCostSide manaCostSide) {
        if (list.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> res = new ArrayList<>();
        boolean leftSide = true;
        for (String s : list.split(SEPARATOR)) {
            if (s.equals(SPLIT_MANA_SEPARATOR_FULL)) {
                leftSide = false;
                continue;
            }

            if (manaCostSide.equals(ManaCostSide.ALL)
                    || (manaCostSide.equals(ManaCostSide.LEFT) && leftSide)
                    || (manaCostSide.equals(ManaCostSide.RIGHT) && !leftSide)) {
                res.add(s);
            }
        }

        return res;
    }

    public final List<CardType> getTypes() {
        List<CardType> list = new ArrayList<>();
        for (String type : this.types.split(SEPARATOR)) {
            try {
                list.add(CardType.valueOf(type));
            } catch (IllegalArgumentException e) {
            }
        }
        return list;
    }

    public final void setTypes(List<CardType> types) {
        StringBuilder sb = new StringBuilder();
        for (CardType item : types) {
            sb.append(item.name()).append(SEPARATOR);
        }
        this.types = sb.toString();
    }

    public int getManaValue() {
        return manaValue;
    }

    public final List<String> getManaCosts(ManaCostSide manaCostSide) {
        return parseList(manaCosts, manaCostSide);
    }

    public final void setManaCosts(List<String> manaCosts) {
        this.manaCosts = joinList(manaCosts);
    }

    public String getName() {
        return name;
    }

    public String getPower() {
        return power;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public final List<String> getRules() {
        return parseList(rules, ManaCostSide.ALL);
    }

    public final void setRules(List<String> rules) {
        this.rules = joinList(rules);
    }

    public final SubTypes getSubTypes() {
        SubTypes sl = new SubTypes();
        if (subtypes.trim().isEmpty()) {
            return sl;
        }
        for (String s : subtypes.split(SEPARATOR)) {
            sl.add(SubType.fromString(s));
        }
        return sl;
    }

    public final void setSubtypes(List<String> subtypes) {
        this.subtypes = joinList(subtypes);
    }

    public final List<SuperType> getSupertypes() {
        List<SuperType> list = new ArrayList<>();
        for (String type : this.supertypes.split(SEPARATOR)) {
            try {
                list.add(SuperType.valueOf(type));
            } catch (IllegalArgumentException e) {
            }
        }
        return list;
    }

    public final void setSuperTypes(List<SuperType> superTypes) {
        StringBuilder sb = new StringBuilder();
        for (SuperType item : superTypes) {
            sb.append(item.name()).append(SEPARATOR);
        }
        this.supertypes = sb.toString();
    }

    public String getToughness() {
        return toughness;
    }

    public String getStartingLoyalty() {
        return startingLoyalty;
    }

    public String getStartingDefense() {
        return startingDefense;
    }

    public String getSetCode() {
        return setCode;
    }

    public String getClassName() {
        return className;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public int getCardNumberAsInt() {
        return cardNumberAsInt;
    }

    public boolean isSplitCard() {
        return splitCard;
    }

    public boolean isSplitFuseCard() {
        return splitCardFuse;
    }

    public boolean isSplitAftermathCard() {
        return splitCardAftermath;
    }

    public boolean isSplitCardHalf() {
        return splitCardHalf;
    }

    public boolean isFlipCard() {
        return flipCard;
    }

    public String getFlipCardName() {
        return flipCardName;
    }

    public String getMeldsToCardName() {
        return meldsToCardName;
    }

    public boolean isNightCard() {
        return nightCard;
    }

    public boolean isMeldCard() {
        return meldCard;
    }

    public boolean isCardWithSpellOption() {
        return cardWithSpellOption;
    }

    /**
     * used for spell card portion of adventure/omen cards
     * @return name of the spell
     */
    public String getSpellOptionCardName() {
        return spellOptionCardName;
    }

    public boolean isDoubleFacedCard() {
        return doubleFacedCard;
    }

    public boolean isModalDoubleFacedCard() {
        return modalDoubleFacedCard;
    }

    public String getDoubleFacedSecondSideName() {
        return doubleFacedSecondSideName;
    }

    public String getAlternativeName() {
        if (doubleFacedSecondSideName != null && !doubleFacedSecondSideName.isEmpty()) {
            return doubleFacedSecondSideName;
        }
        if (spellOptionCardName != null && !spellOptionCardName.isEmpty()) {
            return spellOptionCardName;
        }
        if (flipCardName != null && !flipCardName.isEmpty()) {
            return flipCardName;
        }
        return null;
    }

    public final List<CardType> getAlternativeTypes() {
        if (this.alternativeTypes == null || this.alternativeTypes.isEmpty()) {
            return Collections.emptyList();
        }
        List<CardType> list = new ArrayList<>();
        for (String type : this.alternativeTypes.split(SEPARATOR)) {
            try {
                list.add(CardType.valueOf(type));
            } catch (IllegalArgumentException e) {
            }
        }
        return list;
    }

    public final void setAlternativeTypes(List<CardType> types) {
        StringBuilder sb = new StringBuilder();
        for (CardType item : types) {
            sb.append(item.name()).append(SEPARATOR);
        }
        this.alternativeTypes = sb.toString();
    }

    public final List<SuperType> getAlternativeSupertypes() {
        if (this.alternativeSupertypes == null || this.alternativeSupertypes.isEmpty()) {
            return Collections.emptyList();
        }
        List<SuperType> list = new ArrayList<>();
        for (String type : this.alternativeSupertypes.split(SEPARATOR)) {
            try {
                list.add(SuperType.valueOf(type));
            } catch (IllegalArgumentException e) {
            }
        }
        return list;
    }

    public final void setAlternativeSuperTypes(List<SuperType> superTypes) {
        StringBuilder sb = new StringBuilder();
        for (SuperType item : superTypes) {
            sb.append(item.name()).append(SEPARATOR);
        }
        this.alternativeSupertypes = sb.toString();
    }

    boolean hasType(CardType type) {
        return hasSerializedToken(this.types, type.name());
    }

    boolean hasSupertype(SuperType superType) {
        return hasSerializedToken(this.supertypes, superType.name());
    }

    boolean hasAlternativeType(CardType type) {
        return hasSerializedToken(this.alternativeTypes, type.name());
    }

    boolean hasAlternativeSupertype(SuperType superType) {
        return hasSerializedToken(this.alternativeSupertypes, superType.name());
    }

    private static boolean hasSerializedToken(String serialized, String token) {
        if (serialized == null || serialized.isEmpty()) {
            return false;
        }
        String withSep = token + SEPARATOR;
        return serialized.startsWith(withSep) || serialized.contains(SEPARATOR + withSep);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || !(o instanceof CardInfo)) return false;
        CardInfo other = (CardInfo) o;
        return (this.name.equals(other.name)
                && this.setCode.equals(other.setCode)
                && this.cardNumber.equals(other.cardNumber));
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, setCode, cardNumber);
    }

    @Override
    public String toString() {
        return String.format("%s (%s, %s)", getName(), getSetCode(), getCardNumber());
    }

    public boolean isExtraDeckCard() {
        return isExtraDeckCard;
    }
}
