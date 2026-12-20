package mage.abilities.effects.common;

import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import org.junit.Assert;
import org.junit.Test;
import org.mage.test.serverside.base.CardTestPlayerBase;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ConjureRandomArtifactEffectTest extends CardTestPlayerBase {

    @Test
    public void cardReprintsHaveOnlyOneRandomEntry() {
        List<CardInfo> solRingPrintings = CardRepository.instance.findCards("Sol Ring");
        List<CardInfo> manaVaultPrintings = CardRepository.instance.findCards("Mana Vault");
        Assert.assertTrue("test requires multiple Sol Ring printings", solRingPrintings.size() > 1);
        Assert.assertTrue("test requires multiple Mana Vault printings", manaVaultPrintings.size() > 1);

        List<CardInfo> options = new ArrayList<>(solRingPrintings);
        options.addAll(manaVaultPrintings);

        List<String> uniqueNames = ConjureRandomArtifactEffect.getUniqueCardOptions(options).stream()
                .map(CardInfo::getName)
                .collect(Collectors.toList());

        Assert.assertEquals(2, uniqueNames.size());
        Assert.assertTrue(uniqueNames.contains("Sol Ring"));
        Assert.assertTrue(uniqueNames.contains("Mana Vault"));
    }
}
