package mage.sets;

import mage.cards.ExpansionSet;
import mage.constants.Rarity;
import mage.constants.SetType;

/**
 * @author muz, JayDi85
 */

public final class MysteryBoosterCommanderEdition extends ExpansionSet {

    private static final MysteryBoosterCommanderEdition instance = new MysteryBoosterCommanderEdition();

    public static MysteryBoosterCommanderEdition getInstance() {
        return instance;
    }

    private MysteryBoosterCommanderEdition() {
        super("Mystery Booster Commander Edition", "MBC", ExpansionSet.buildDate(2026, 11, 9), SetType.SUPPLEMENTAL);
        this.blockName = "Mystery Booster Commander Edition";

        this.hasBasicLands = false;

        cards.add(new SetCardInfo("Arzakon", 33, Rarity.RARE, mage.cards.a.Arzakon.class));
        cards.add(new SetCardInfo("Ashaya's Enduring Bond", 34, Rarity.RARE, mage.cards.a.AshayasEnduringBond.class));
        cards.add(new SetCardInfo("Autumn Willow, Harmony", 27, Rarity.RARE, mage.cards.a.AutumnWillowHarmony.class));
        cards.add(new SetCardInfo("Balefang the Unslayable", 20, Rarity.RARE, mage.cards.b.BalefangTheUnslayable.class));
        cards.add(new SetCardInfo("Blor the Impervious", 28, Rarity.RARE, mage.cards.b.BlorTheImpervious.class));
        cards.add(new SetCardInfo("Boss Uramon, Shadow's Reach", 13, Rarity.RARE, mage.cards.b.BossUramonShadowsReach.class));
        cards.add(new SetCardInfo("Case of the Lost Witness", 62, Rarity.UNCOMMON, mage.cards.c.CaseOfTheLostWitness.class));
        cards.add(new SetCardInfo("Chaos Warp", 72, Rarity.RARE, mage.cards.c.ChaosWarp.class, FUTURE_ART));
        cards.add(new SetCardInfo("Chief Magistrate of Mercadia", 35, Rarity.RARE, mage.cards.c.ChiefMagistrateOfMercadia.class));
        cards.add(new SetCardInfo("Chromatic Lantern", 73, Rarity.RARE, mage.cards.c.ChromaticLantern.class, FUTURE_ART));
        cards.add(new SetCardInfo("Davvol, Evincar of Rath", 36, Rarity.RARE, mage.cards.d.DavvolEvincarOfRath.class));
        cards.add(new SetCardInfo("Dust to Dust", 71, Rarity.UNCOMMON, mage.cards.d.DustToDust.class, FUTURE_ART));
        cards.add(new SetCardInfo("Dyfed, the Guiding Hand", 7, Rarity.RARE, mage.cards.d.DyfedTheGuidingHand.class));
        cards.add(new SetCardInfo("Ekthi, Contaminator Priest", 1, Rarity.RARE, mage.cards.e.EkthiContaminatorPriest.class));
        cards.add(new SetCardInfo("Elda, Conjurer of Spectacle", 37, Rarity.RARE, mage.cards.e.EldaConjurerofSpectacle.class));
        cards.add(new SetCardInfo("Emerald Collector", 63, Rarity.UNCOMMON, mage.cards.e.EmeraldCollector.class));
        cards.add(new SetCardInfo("Euru, Acorn Scrounger", 70, Rarity.UNCOMMON, mage.cards.e.EuruAcornScrounger.class));
        cards.add(new SetCardInfo("Exotic Orchard", 79, Rarity.RARE, mage.cards.e.ExoticOrchard.class, FUTURE_ART));
        cards.add(new SetCardInfo("Fellwar Stone", 74, Rarity.UNCOMMON, mage.cards.f.FellwarStone.class, FUTURE_ART));
        cards.add(new SetCardInfo("Feroz, Ulgrotha's Warden", 38, Rarity.RARE, mage.cards.f.FerozUlgrothasWarden.class));
        cards.add(new SetCardInfo("Flitwing, Lyev Detective", 8, Rarity.RARE, mage.cards.f.FlitwingLyevDetective.class));
        cards.add(new SetCardInfo("Grakk the Pacifist", 2, Rarity.RARE, mage.cards.g.GrakkThePacifist.class));
        cards.add(new SetCardInfo("Grandmother Goby", 9, Rarity.RARE, mage.cards.g.GrandmotherGoby.class));
        cards.add(new SetCardInfo("Greensleeves", 30, Rarity.RARE, mage.cards.g.Greensleeves.class));
        cards.add(new SetCardInfo("Grizzlegom, Hurloon Hero", 39, Rarity.RARE, mage.cards.g.GrizzlegomHurloonHero.class));
        cards.add(new SetCardInfo("Homer, the Hermit", 40, Rarity.RARE, mage.cards.h.HomerTheHermit.class));
        cards.add(new SetCardInfo("Istvan, Butcher of Eln", 14, Rarity.RARE, mage.cards.i.IstvanButcherOfEln.class));
        cards.add(new SetCardInfo("Jandor, Fortuned Traveler", 42, Rarity.RARE, mage.cards.j.JandorFortunedTraveler.class));
        cards.add(new SetCardInfo("Jeweled Amulet", 75, Rarity.UNCOMMON, mage.cards.j.JeweledAmulet.class, FUTURE_ART));
        cards.add(new SetCardInfo("Joven and Chandler", 24, Rarity.RARE, mage.cards.j.JovenAndChandler.class));
        cards.add(new SetCardInfo("Lyna, Veil of Vengeance", 43, Rarity.RARE, mage.cards.l.LynaVeilofVengeance.class));
        cards.add(new SetCardInfo("Maular, the Next Evolution", 31, Rarity.RARE, mage.cards.m.MaularTheNextEvolution.class));
        cards.add(new SetCardInfo("Meatsqueak, Hoard Lord", 32, Rarity.RARE, mage.cards.m.MeatsqueakHoardLord.class));
        cards.add(new SetCardInfo("Mind Stone", 76, Rarity.UNCOMMON, mage.cards.m.MindStone.class, FUTURE_ART));
        cards.add(new SetCardInfo("Nephilim Epochal", 47, Rarity.RARE, mage.cards.n.NephilimEpochal.class));
        cards.add(new SetCardInfo("Nivea, Beloved Battlemage", 3, Rarity.RARE, mage.cards.n.NiveaBelovedBattlemage.class));
        cards.add(new SetCardInfo("Olag and Miau, New Friends", 48, Rarity.RARE, mage.cards.o.OlagAndMiauNewFriends.class));
        cards.add(new SetCardInfo("Oracle of the Alpha", 64, Rarity.UNCOMMON, mage.cards.o.OracleOfTheAlpha.class));
        cards.add(new SetCardInfo("Overcooked", 67, Rarity.UNCOMMON, mage.cards.o.Overcooked.class));
        cards.add(new SetCardInfo("Path of Ancestry", 80, Rarity.COMMON, mage.cards.p.PathOfAncestry.class, FUTURE_ART));
        cards.add(new SetCardInfo("Rikala, Homarid King", 49, Rarity.RARE, mage.cards.r.RikalaHomaridKing.class));
        cards.add(new SetCardInfo("Ruby Collector", 61, Rarity.UNCOMMON, mage.cards.r.RubyCollector.class));
        cards.add(new SetCardInfo("Selenia, the Cursed Heart", 50, Rarity.RARE, mage.cards.s.SeleniaTheCursedHeart.class));
        cards.add(new SetCardInfo("Seluma, Light of Aysen", 4, Rarity.RARE, mage.cards.s.SelumaLightOfAysen.class));
        cards.add(new SetCardInfo("Swiftfoot Boots", 77, Rarity.UNCOMMON, mage.cards.s.SwiftfootBoots.class, FUTURE_ART));
        cards.add(new SetCardInfo("Sifa Grent", 51, Rarity.RARE, mage.cards.s.SifaGrent.class));
        cards.add(new SetCardInfo("The Everforger", 59, Rarity.RARE, mage.cards.t.TheEverforger.class));
        cards.add(new SetCardInfo("Thought Vessel", 78, Rarity.UNCOMMON, mage.cards.t.ThoughtVessel.class, FUTURE_ART));
        cards.add(new SetCardInfo("Tolabow, Loch Rascal", 12, Rarity.RARE, mage.cards.t.TolabowLochRascal.class));
        cards.add(new SetCardInfo("Tresserhorn's Lord, Returned", 52, Rarity.RARE, mage.cards.t.TresserhornsLordReturned.class));
        cards.add(new SetCardInfo("Tsagan, Raider Warlord", 53, Rarity.RARE, mage.cards.t.TsaganRaiderWarlord.class));
        cards.add(new SetCardInfo("Uugguu, the Omniplasm", 54, Rarity.RARE, mage.cards.u.UugguuTheOmniplasm.class));
        cards.add(new SetCardInfo("Valko Indorian", 60, Rarity.RARE, mage.cards.v.ValkoIndorian.class));
        cards.add(new SetCardInfo("Whtz, the Bibliophile", 57, Rarity.RARE, mage.cards.w.WhtzTheBibliophile.class));
        cards.add(new SetCardInfo("Worzel, the Protector", 5, Rarity.RARE, mage.cards.w.WorzelTheProtector.class));
        cards.add(new SetCardInfo("Zagorka, Mother of Sanctum", 58, Rarity.RARE, mage.cards.z.ZagorkaMotherOfSanctum.class));
    }
}
