package mage.deck;

/**
 * @author andreacosta
 */
public class CenturionCommander extends Commander {

    public CenturionCommander() {
        super("Centurion Commander");

        // https://www.centurioncommander.eu/ban-list/
        // Last update: https://www.centurioncommander.eu/banlist-update-october-15th-2026/

        // Artifact
        banned.add("Black Lotus");
        banned.add("Chrome Mox");
        banned.add("Grim Monolith");
        banned.add("Jeweled Lotus");
        banned.add("Mana Crypt");
        banned.add("Mana Vault");
        banned.add("Mox Diamond");
        banned.add("Mox Emerald");
        banned.add("Mox Jet");
        banned.add("Mox Pearl");
        banned.add("Mox Ruby");
        banned.add("Mox Sapphire");
        banned.add("Sensei’s Divining Top");
        banned.add("Sol Ring");
        banned.add("The One Ring");
        banned.add("Time Vault");

        // Enchantment
        banned.add("Back to Basics");
        banned.add("Fastbond");
        banned.add("Humility");
        banned.add("Parallax Tide");
        banned.add("Underworld Breach");
        banned.add("Food Chain");

        // Sorcery
        banned.add("Balance");
        banned.add("Channel");
        banned.add("Demonic Tutor");
        banned.add("Imperial Seal");
        banned.add("Natural Order");
        banned.add("Time Walk");
        banned.add("Tinker");
        banned.add("Treasure Cruise");

        // Instant
        banned.add("Ancestral Recall");
        banned.add("Deadly Rollick");
        banned.add("Deflecting Swat");
        banned.add("Entomb");
        banned.add("Fierce Guardianship");
        banned.add("Flash");
        banned.add("Gifts Ungiven");
        banned.add("Intuition");
        banned.add("Invert Polarity");
        banned.add("Mana Drain");
        banned.add("Mystical Tutor");
        banned.add("Price of Progress");
        banned.add("Vampiric Tutor");

        // Creature
        banned.add("Emrakul, the Aeons Torn");
        banned.add("Emrakul, the Promised End");
        banned.add("Necrotic Ooze");
        banned.add("Thassa’s Oracle");
        banned.add("Trazyn the Infinite");

        // Land
        banned.add("Ancient Tomb");
        banned.add("Gaea’s Cradle");
        banned.add("Karakas");
        banned.add("Mishra’s Workshop");
        banned.add("Strip Mine");
        banned.add("The Tabernacle at Pendrell Vale");
        banned.add("Tolarian Academy");

        // Planeswalker
        banned.add("Comet, Stellar Pup");

        bannedCommander.add("Derevi, Empyrial Tactician");
        bannedCommander.add("Edgar Markov");
        bannedCommander.add("Emry, Lurker of the Loch");
        bannedCommander.add("Eris, Roar of the Storm");
        bannedCommander.add("Inalla, Archmage Ritualist");
        bannedCommander.add("Nadu, Winged Wisdom");
        bannedCommander.add("Raffine, Scheming Seer");
        bannedCommander.add("Tamiyo, Inquisitive Student");
        bannedCommander.add("Uro, Titan of Nature's Wrath");
        bannedCommander.add("Winota, Joiner of Forces");
        bannedCommander.add("Yuriko, the Tiger’s Shadow");

        bannedCompanion.add("Lutri, the Spellchaser");
    }
}
