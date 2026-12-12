package mage.cards;

import mage.MageIdentifier;
import mage.abilities.Ability;
import mage.abilities.SpellAbility;
import mage.constants.CardType;
import mage.constants.SpellAbilityType;
import mage.constants.Zone;
import mage.game.Game;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * @author LevelX2, JayDi85
 */
public class SplitCardHalfImpl extends CardImpl implements SplitCardHalf {

    SplitCard splitCardParent;

    public SplitCardHalfImpl(UUID ownerId, CardSetInfo setInfo, CardType[] cardTypes, String costs, SplitCard splitCardParent, SpellAbilityType spellAbilityType) {
        super(ownerId, setInfo, cardTypes, costs, spellAbilityType);
        this.splitCardParent = splitCardParent;

        // split aftermath support
        if (spellAbilityType == SpellAbilityType.SPLIT_RIGHT
                && splitCardParent.getSpellAbility() != null
                && splitCardParent.getSpellAbility().getSpellAbilityType() == SpellAbilityType.SPLIT_AFTERMATH) {
            SpellAbility aftermathSpellAbility = new AftermathSpellAbility(this.getSpellAbility());
            this.replaceSpellAbility(aftermathSpellAbility);
            this.spellAbility = aftermathSpellAbility;
        }
    }

    protected SplitCardHalfImpl(final SplitCardHalfImpl card) {
        super(card);
        this.splitCardParent = card.splitCardParent;
    }

    @Override
    public UUID getOwnerId() {
        return splitCardParent.getOwnerId();
    }

    @Override
    public String getExpansionSetCode() {
        return splitCardParent.getExpansionSetCode();
    }

    @Override
    public String getCardNumber() {
        return splitCardParent.getCardNumber();
    }

    @Override
    public boolean moveToZone(Zone toZone, Ability source, Game game, boolean flag, List<UUID> appliedEffects) {
        return splitCardParent.moveToZone(toZone, source, game, flag, appliedEffects);
    }

    @Override
    public boolean moveToExile(UUID exileId, String name, Ability source, Game game, List<UUID> appliedEffects) {
        return splitCardParent.moveToExile(exileId, name, source, game, appliedEffects);
    }

    @Override
    public boolean removeFromZone(Game game, Zone fromZone, Ability source) {
        return splitCardParent.removeFromZone(game, fromZone, source);
    }

    @Override
    public SplitCard getMainCard() {
        return splitCardParent;
    }

    @Override
    public void setZone(Zone zone, Game game) {
        game.setZone(splitCardParent.getId(), zone);
        game.setZone(splitCardParent.getLeftHalfCard().getId(), zone);
        game.setZone(splitCardParent.getRightHalfCard().getId(), zone);
    }

    @Override
    public SplitCardHalfImpl copy() {
        return new SplitCardHalfImpl(this);
    }

    @Override
    public void setParentCard(SplitCard card) {
        this.splitCardParent = card;
    }

    @Override
    public SplitCard getParentCard() {
        return this.splitCardParent;
    }
}

class AftermathSpellAbility extends SpellAbility {

    AftermathSpellAbility(SpellAbility baseSpellAbility) {
        super(baseSpellAbility);
    }

    private AftermathSpellAbility(final AftermathSpellAbility ability) {
        super(ability);
    }

    @Override
    public Set<MageIdentifier> spellCanBeActivatedNow(UUID playerId, Game game) {
        // 702.127a: "This half of this split card can't be cast from any zone other than a graveyard."
        // (common check for all cast ways, including effects like Miracle, Cascade, Mindclaw Shaman, Mizzix's Mastery)
        Card spellCard = game.getCard(this.getSourceId());
        if (spellCard instanceof SplitCardHalf) {
            Card card = ((SplitCardHalf) spellCard).getParentCard();
            if (card != null && game.getState().getZone(card.getId()) != Zone.GRAVEYARD) {
                return Collections.emptySet();
            }
        }
        return super.spellCanBeActivatedNow(playerId, game);
    }

    @Override
    public AftermathSpellAbility copy() {
        return new AftermathSpellAbility(this);
    }
}
