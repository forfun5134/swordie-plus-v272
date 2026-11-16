package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Every way of starting a burn goes through the account's count. A Burninator is the exception: it's its own allowance,
 * so it spends nothing, but it still has to wait for the limit at once and must not be counted later.
 */
public class BurningAllowanceRulesTest {

    private static final int MEGA_BURNINATOR = 2534000; // levels 10-149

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

    private static Char character(Account acc, int id, int level) {
        Char chr = MockUtil.createChar();
        chr.setId(id);
        chr.setAccount(acc);
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setJob(100);
        acc.getCharacters().add(chr);
        return chr;
    }

    private static int burningType(Char chr) {
        return chr.getAvatarData().getCharacterStat().getBurningType();
    }

    private void useUpHyperBurns(Account acc) {
        BurnAllowance.spend(acc, BurnType.HYPER, ServerFeatures.forAccount(acc));
        BurnAllowance.spend(acc, BurnType.HYPER, ServerFeatures.forAccount(acc));
    }

    @Test
    public void aCharacterCanStartWhileTheAccountHasBurnsLeft() {
        Char chr = character(BurnAllowanceTest.account(), 1, 15);

        Assert.assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));
        Assert.assertEquals(BurningModule.TYPE_HYPER_MAX, burningType(chr));
    }

    @Test
    public void noneLeftRefusesAndSaysEventsCanGiveMore() {
        Account acc = BurnAllowanceTest.account();
        Char chr = character(acc, 1, 15);
        useUpHyperBurns(acc);

        String blocker = BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX);

        Assert.assertNotNull(blocker);
        Assert.assertTrue(blocker, blocker.contains("Hyper Burns") && blocker.contains("vents"));
        Assert.assertEquals(BurningModule.TYPE_NONE, burningType(chr));
    }

    @Test
    public void anUnreadableLedgerRefusesAndSpendsNothing() {
        Char chr = character(BurnAllowanceTest.account(), 1, 15);
        store.unreadable = true;

        String blocker = BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX);

        Assert.assertNotNull(blocker);
        Assert.assertTrue(blocker, blocker.contains("try again"));
        Assert.assertEquals(0, store.writes);
        Assert.assertEquals(BurningModule.TYPE_NONE, burningType(chr));
    }

    @Test
    public void startingSpendsOneOfTheRightType() {
        Char chr = character(BurnAllowanceTest.account(), 1, 260);

        Assert.assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_BEYOND));

        Assert.assertEquals(1, store.used("beyond_free"));
        Assert.assertEquals(0, store.used("hyper_free"));
    }

    @Test
    public void aRefusedStartSpendsNothing() {
        Char chr = character(BurnAllowanceTest.account(), 1, 100);

        Assert.assertNotNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX));

        Assert.assertEquals(0, store.used("hyper_free"));
    }

    @Test
    public void aBurninatorSpendsNothing() {
        Account acc = BurnAllowanceTest.account();
        Char chr = character(acc, 1, 15);

        Assert.assertNull(BurningModule.useBurninator(chr, MEGA_BURNINATOR));

        Assert.assertEquals(BurningModule.TYPE_HYPER_MAX, burningType(chr));
        Assert.assertEquals(0, store.used("hyper_free"));
    }

    @Test
    public void aBurninatorWorksWithNoneLeft() {
        Account acc = BurnAllowanceTest.account();
        Char chr = character(acc, 1, 15);
        useUpHyperBurns(acc);

        Assert.assertNull(BurningModule.useBurninator(chr, MEGA_BURNINATOR));
    }

    @Test
    public void aBurninatorStillObeysTheLimitAtOnce() {
        Account acc = BurnAllowanceTest.account();
        for (int id = 1; id <= BurningModule.MAX_BURNING_PER_ACCOUNT; id++) {
            acc.getCharacters().add(BurnAllowanceTest.burned(id, BurningModule.TYPE_HYPER_MAX));
        }
        Char chr = character(acc, 99, 15);

        String blocker = BurningModule.useBurninator(chr, MEGA_BURNINATOR);

        Assert.assertNotNull(blocker);
        Assert.assertTrue(blocker, blocker.contains("that's the most at once"));
    }

    @Test
    public void aBurninatorOnAnUnseededAccountIsNotCounted() {
        Account acc = BurnAllowanceTest.account();
        Char chr = character(acc, 1, 15);

        BurningModule.useBurninator(chr, MEGA_BURNINATOR);

        Assert.assertEquals(2, BurnAllowance.left(acc, BurnType.HYPER, ServerFeatures.forAccount(acc)));
    }

    @Test
    public void rollingIntoBeyondSpendsNothing() {
        Char chr = character(BurnAllowanceTest.account(), 1, 15);
        BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX);
        chr.getAvatarData().getCharacterStat().setLevel(260);

        Assert.assertEquals(1, BurningModule.getExtraLevels(chr, 261));

        Assert.assertEquals(1, store.used("hyper_free"));
        Assert.assertEquals(0, store.used("beyond_free"));
    }

    @Test
    public void theLoginClockNeedsAHyperBurnLeft() {
        Account acc = BurnAllowanceTest.account();
        BurningWindows.Window hyper = BurningWindows.of(BurningWindows.Kind.HYPER);
        Assert.assertTrue(hyper.contains(BurningModule.getLoginClock(acc).toLocalDateTime()));

        useUpHyperBurns(acc); // a Burning Beyond is still left, which the character select button can't start

        LocalDateTime clock = BurningModule.getLoginClock(acc).toLocalDateTime();
        Assert.assertTrue(clock.toString(), Math.abs(Duration.between(LocalDateTime.now(), clock).toMinutes()) < 1);
    }

    /** The login comes before character select, so burned characters are counted before any can be deleted. */
    @Test
    public void theLoginCountsBurnedCharactersEvenWithBurningOff() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.BURNING, false));
        Account acc = BurnAllowanceTest.account(BurnAllowanceTest.burned(1, BurningModule.TYPE_HYPER_MAX));

        BurningModule.getLoginClock(acc);
        acc.getCharacters().clear();
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());

        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, ServerFeatures.forAccount(acc)));
    }

    @Test
    public void endingEarlyGivesNothingBack() {
        GameDataAssume.wz();
        Account acc = BurnAllowanceTest.account();
        Char chr = character(acc, 1, 15);
        BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_MAX);

        Assert.assertNull(BurningModule.endBurning(chr));

        Assert.assertEquals(1, BurnAllowance.left(acc, BurnType.HYPER, ServerFeatures.forAccount(acc)));
    }

    @Test
    public void theRulesShowWhatTheAccountHasLeft() {
        Account acc = BurnAllowanceTest.account();
        Char chr = character(acc, 1, 15);

        Assert.assertTrue(BurningModule.getRules(chr), BurningModule.getRules(chr).contains(
                BurnAllowance.describeLeft(2, 1)));
    }

    private static Char challengerCharacter(Account acc, int id) {
        Char chr = character(acc, id, 1);
        chr.getAvatarData().getCharacterStat().setJob(19000);
        return chr;
    }

    private static Account challengerAccount() {
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.of(Feature.CHALLENGER_WORLD, true));
        Set<Char> chars = new HashSet<>();
        return new Account(7, WorldId.Challenger.getVal()) {
            @Override
            public Set<Char> getCharacters() {
                return chars;
            }
        };
    }

    @Test
    public void theQuanahWorldLeapCharacterUsesNoneOfTheAccountsBurns() {
        Account acc = challengerAccount();
        Char chr = challengerCharacter(acc, 1);
        useUpHyperBurns(acc);

        Assert.assertNull(BurningModule.startBurning(chr, BurningModule.TYPE_HYPER_CHALLENGER));
        Assert.assertEquals(BurningModule.TYPE_HYPER_CHALLENGER, burningType(chr));
    }

    @Test
    public void anAccountHasOneQuanahWorldLeapCharacter() {
        Account acc = challengerAccount();
        Assert.assertNull(BurningModule.startBurning(challengerCharacter(acc, 1), BurningModule.TYPE_HYPER_CHALLENGER));
        Char second = challengerCharacter(acc, 2);

        Assert.assertNotNull(BurningModule.startBurning(second, BurningModule.TYPE_HYPER_CHALLENGER));
        Assert.assertEquals(BurningModule.TYPE_NONE, burningType(second));
    }

    @Test
    public void theClientIsOfferedHyperBurningMaxOnlyWhileTheAccountHasBurnsLeft() {
        Account acc = challengerAccount();
        challengerCharacter(acc, 1);
        Assert.assertEquals(0, BurningCounts.of(acc).hyperMax());

        useUpHyperBurns(acc);

        Assert.assertEquals(1, BurningCounts.of(acc).hyperMax());
    }

    @Test
    public void aQuanahWorldLeapStartCountsAsQuanahNotAsHyperBurningMax() {
        Account acc = challengerAccount();
        Assert.assertNull(BurningModule.startBurning(challengerCharacter(acc, 1), BurningModule.TYPE_HYPER_CHALLENGER));

        Assert.assertEquals(new BurningCounts(0, 0, 1, true), BurningCounts.of(acc));
    }
}
