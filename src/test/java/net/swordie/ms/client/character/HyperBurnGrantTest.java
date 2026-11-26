package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.Map;

/**
 * !hyperburn (BurningModule.grantHyperBurning): an Admin gives Hyper Burning MAX at any level below 260, where the event
 * only allows a new character or one at level 200-258, and it spends nothing from the account.
 */
public class HyperBurnGrantTest {

    private final BurnAllowanceTest.MemoryStore store = new BurnAllowanceTest.MemoryStore();
    private BurnAllowance.Store realStore;

    @Before
    public void useMemory() {
        realStore = BurnAllowance.useStore(store);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After
    public void putBack() {
        BurnAllowance.useStore(realStore);
        FeatureOverrides.clear();
    }

    private static Char character(int level) {
        Account acc = BurnAllowanceTest.account();
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.setAccount(acc);
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setJob(14212);
        acc.getCharacters().add(chr);
        return chr;
    }

    private static int burningType(Char chr) {
        return chr.getAvatarData().getCharacterStat().getBurningType();
    }

    @Test
    public void anAdminGrantsHyperBurningAtLevel136() {
        Char chr = character(136);

        Assert.assertNotNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        Assert.assertNull(BurningModule.grantHyperBurning(chr));
        Assert.assertEquals(BurningModule.TYPE_HYPER_MAX, burningType(chr));
        Assert.assertEquals(4, BurningModule.getExtraLevels(chr.getAvatarData().getCharacterStat(), 137));
    }

    @Test
    public void twoCharactersOnOneAccountCanBothBeGranted() {
        Char first = character(136);
        Char second = MockUtil.createChar();
        second.setId(2);
        second.setAccount(first.getAccount());
        second.setQuestManager(new QuestManager(second));
        second.getAvatarData().getCharacterStat().setLevel(150);
        second.getAvatarData().getCharacterStat().setJob(14212);
        first.getAccount().getCharacters().add(second);

        Assert.assertNull(BurningModule.grantHyperBurning(first));
        Assert.assertNull(BurningModule.grantHyperBurning(second));
        Assert.assertEquals(BurningModule.TYPE_HYPER_MAX, burningType(second));
    }

    @Test
    public void theGrantStopsAtHyperBurningsLastLevel() {
        Char chr = character(260);

        Assert.assertNotNull(BurningModule.grantHyperBurning(chr));
        Assert.assertEquals(BurningModule.TYPE_NONE, burningType(chr));
    }
}
