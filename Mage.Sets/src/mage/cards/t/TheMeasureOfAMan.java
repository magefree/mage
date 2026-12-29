package mage.cards.t;

import mage.abilities.common.SagaAbility;
import mage.abilities.effects.common.ExileTargetEffect;
import mage.abilities.effects.common.GainLifeEffect;
import mage.abilities.effects.common.ReturnFromExileForSourceEffect;
import mage.abilities.effects.keyword.InvestigateEffect;
import mage.cards.CardImpl;
import mage.cards.CardSetInfo;
import mage.constants.CardType;
import mage.constants.SagaChapter;
import mage.constants.SubType;
import mage.constants.Zone;
import mage.filter.FilterPermanent;
import mage.filter.predicate.Predicates;
import mage.filter.predicate.permanent.TokenPredicate;
import mage.target.TargetPermanent;

import java.util.UUID;

public final class TheMeasureOfAMan extends CardImpl {

    private static final FilterPermanent EXILE = new FilterPermanent("nontoken artifact or creature");

    static {
        EXILE.add(Predicates.or(CardType.ARTIFACT.getPredicate(), CardType.CREATURE.getPredicate()));
        EXILE.add(TokenPredicate.FALSE);
    }

    public TheMeasureOfAMan(UUID ownerId, CardSetInfo setInfo) {
        super(ownerId, setInfo, new CardType[]{CardType.ENCHANTMENT}, "{2}{W}");
        this.subtype.add(SubType.SAGA);

        // I — Exile up to one target nontoken artifact or creature.
        // II — Investigate. (Create a Clue token. It's an artifact with "{2}, Sacrifice this token: Draw a card.")
        // III — Return the exiled card to the battlefield under its owner's control. You gain 2 life.
        SagaAbility saga = new SagaAbility(this);
        saga.addChapterEffect(this, SagaChapter.CHAPTER_I,
                new ExileTargetEffect().setToSourceExileZone(true), new TargetPermanent(0, 1, EXILE));
        saga.addChapterEffect(this, SagaChapter.CHAPTER_II, new InvestigateEffect());
        saga.addChapterEffect(this, SagaChapter.CHAPTER_III,
                new ReturnFromExileForSourceEffect(Zone.BATTLEFIELD)
                        .setText("Return the exiled card to the battlefield under its owner's control"),
                new GainLifeEffect(2));
        this.addAbility(saga);
    }

    private TheMeasureOfAMan(final TheMeasureOfAMan card) {
        super(card);
    }

    @Override
    public TheMeasureOfAMan copy() {
        return new TheMeasureOfAMan(this);
    }
}
