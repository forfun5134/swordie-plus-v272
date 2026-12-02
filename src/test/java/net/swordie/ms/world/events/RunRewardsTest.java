package net.swordie.ms.world.events;

import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.RunRewards.RewardValue;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** A run's reward slots replace the shipped ones one slot at a time. */
public class RunRewardsTest {
    private static final int LEVEL = 215;
    private static final int POTION = 2000005;
    private static final int POTION_COUNT = 3;
    private static final int OTHER_COUNT = 7;
    private static final int SOL_ERDA = 0;
    private static final int NO_SUCH_ITEM = 2_100_000_000;
    private static final int ARCANE_SYMBOL = 1712002;
    private static final int SYMBOL_LEVEL = 10;
    private static final String SUPPORT_SLOT = "hyper:30:0";
    private static final String BEYOND_SLOT = "beyond:261:1";
    private static final String HYPER_SLOT = "hyper:215:1";
    private final BurningEventData shipped = BurningEventData.load();

    private BurningEventData with(String key, RewardValue value) {
        return shipped.with(RunOverrides.of(Map.of(), Map.of(), null, Map.of(key, value)));
    }

    private static Reward slot(List<Reward> rewards, int level, int slot) {
        return rewards.stream().filter(r -> r.level() == level && r.slot() == slot).findFirst().orElseThrow();
    }

    @Test
    public void noRunGivesShipped() {
        assertEquals(RunRewards.of(shipped, Kind.HYPER), RunRewards.of(Optional.empty(), Kind.HYPER));
        assertNotNull(slot(RunRewards.of(Optional.empty(), Kind.HYPER), LEVEL, 1));
    }

    @Test
    public void overrideReplacesOneSlot() {
        List<Reward> before = RunRewards.of(shipped, Kind.HYPER);
        List<Reward> after = RunRewards.of(with("hyper:215:1", new RewardValue(POTION, POTION_COUNT, 0)), Kind.HYPER);
        assertEquals(POTION, slot(after, LEVEL, 1).item());
        assertEquals(POTION_COUNT, slot(after, LEVEL, 1).count());
        assertEquals(slot(before, LEVEL, 2), slot(after, LEVEL, 2));
        assertEquals(before.size(), after.size());
    }

    @Test
    public void overrideKeyChangesWithTheItem() {
        List<Reward> after = RunRewards.of(with("hyper:215:2", new RewardValue(POTION, POTION_COUNT, 0)), Kind.HYPER);
        assertEquals("hyper:215:" + POTION, slot(after, LEVEL, 2).key());
        assertNotEquals(slot(RunRewards.of(shipped, Kind.HYPER), LEVEL, 2).key(), slot(after, LEVEL, 2).key());
    }

    @Test
    public void countOnlyEditKeepsTheKey() {
        Reward base = slot(RunRewards.of(shipped, Kind.HYPER), LEVEL, 2);
        List<Reward> after = RunRewards.of(with("hyper:215:2", new RewardValue(base.item(), OTHER_COUNT, 0)),
                Kind.HYPER);
        assertEquals(base.key(), slot(after, LEVEL, 2).key());
        assertEquals(OTHER_COUNT, slot(after, LEVEL, 2).count());
    }

    private static String json(int item, int count, int symbolLevel) {
        return RunRewards.json(new RewardValue(item, count, symbolLevel));
    }

    @Test
    public void solErdaOnlyBelongsToABeyondStep() {
        assertNotNull(RunRewards.problem(HYPER_SLOT, json(SOL_ERDA, 1, 0)));
        assertNull(RunRewards.problem(BEYOND_SLOT, json(SOL_ERDA, 1, 0)));
    }

    @Test
    public void anItemTheGameDataLacksIsRefused() {
        GameDataAssume.dats();
        assertNotNull(RunRewards.problem(HYPER_SLOT, json(NO_SUCH_ITEM, 1, 0)));
        assertNull(RunRewards.problem(HYPER_SLOT, json(POTION, 1, 0)));
    }

    @Test
    public void theSupportGiftIsNoStepSlot() {
        assertNotNull(RunRewards.problem(SUPPORT_SLOT, json(POTION, 1, 0)));
    }

    @Test
    public void aSymbolNeedsItsLevelAndIsGivenOnce() {
        GameDataAssume.dats();
        assertNotNull(RunRewards.problem("hyper:210:1", json(ARCANE_SYMBOL, 1, 0)));
        assertNotNull(RunRewards.problem("hyper:210:1", json(ARCANE_SYMBOL, 2, SYMBOL_LEVEL)));
        assertNull(RunRewards.problem("hyper:210:1", json(ARCANE_SYMBOL, 1, SYMBOL_LEVEL)));
    }

    @Test
    public void aTwentyOfAnItemCanBeSavedInAHyperSlot() {
        GameDataAssume.dats();
        assertNull(RunRewards.checkForSave(HYPER_SLOT, json(POTION, 20, 0)));
    }

    @Test
    public void aBeyondStepCannotGiveASymbol() {
        GameDataAssume.dats();
        RunRewards.Refusal refusal = RunRewards.check(BEYOND_SLOT, json(ARCANE_SYMBOL, 1, SYMBOL_LEVEL));
        assertNotNull(refusal);
        assertEquals(RunRewards.Problem.SYMBOL_NOT_GIVEN, refusal.code());
        assertNull(RunRewards.check("hyper:210:1", json(ARCANE_SYMBOL, 1, SYMBOL_LEVEL)));
    }

    @Test
    public void aSecondSlotOfALevelCannotGiveTheSameItem() {
        int nodestone = slot(RunRewards.of(shipped, Kind.HYPER), LEVEL, 1).item();
        assertTrue(RunRewards.sharesItem(Map.of("hyper:215:2", new RewardValue(nodestone, 1, 0)), "hyper:215:2"));
        assertTrue(!RunRewards.sharesItem(Map.of("hyper:215:2", new RewardValue(POTION, 1, 0)), "hyper:215:2"));
    }

    @Test
    public void aBadValueIsNamed() {
        GameDataAssume.dats(); // item 2000005 comes from the game data, not from another test
        assertNull(RunRewards.problem("hyper:215:1", RunRewards.json(new RewardValue(POTION, 1, 0))));
        assertNotNull(RunRewards.problem("hyper:215:9", RunRewards.json(new RewardValue(POTION, 1, 0))));
        assertNotNull(RunRewards.problem("hyper:215:1", RunRewards.json(new RewardValue(POTION, 0, 0))));
        assertNotNull(RunRewards.problem("hyper:215:1", "{}"));
    }

    @Test
    public void itemKeySlotAllowsArbitraryCountWithoutCountPictureAndAllowsDuplicates() {
        GameDataAssume.dats();
        RunRewards.SlotSpec spec = RunRewards.specOf("item:key").orElseThrow();
        assertEquals(Track.ITEM_BURNING_PLUS, spec.track());
        assertEquals("Stage Key", spec.group());
        assertEquals(1, spec.index());
        assertEquals(new RewardValue(2340001, 2, 0), spec.shipped());
        assertFalse(spec.requiresCountPicture());
        assertFalse(spec.checkDuplicateInStep());
        assertTrue(RunRewards.specsFor(Track.ITEM_BURNING_PLUS).contains(spec));
        assertEquals(Optional.of(Track.ITEM_BURNING_PLUS), RunRewards.track("item:key"));

        assertNull(RunRewards.checkForSave("item:key", json(POTION, 3, 0)));
        assertNotNull(RunRewards.checkForSave("item:key", json(SOL_ERDA, 1, 0)));
        assertTrue(!RunRewards.sharesItem(Map.of("item:key", new RewardValue(POTION, 3, 0)), "item:key"));
    }

    @Test
    public void shinePassRegistersAll57SlotsWithShippedDefaultsAndFreeCounts() {
        GameDataAssume.dats();
        List<RunRewards.SlotSpec> specs = RunRewards.specsFor(Track.SHINE_PASS);
        assertEquals(57, specs.size());
        assertEquals(15, specs.stream().filter(s -> "Normal".equals(s.group())).count());
        assertEquals(15, specs.stream().filter(s -> "Premium".equals(s.group())).count());
        assertEquals(9, specs.stream().filter(s -> "Complete".equals(s.group())).count());
        assertEquals(14, specs.stream().filter(s -> "Fashion".equals(s.group())).count());
        assertEquals(4, specs.stream().filter(s -> "Time Gift".equals(s.group())).count());

        for (RunRewards.SlotSpec spec : specs) {
            assertEquals(Track.SHINE_PASS, spec.track());
            assertFalse(spec.key(), spec.requiresCountPicture());
            assertFalse(spec.key(), spec.checkDuplicateInStep());
            assertEquals(Optional.of(Track.SHINE_PASS), RunRewards.track(spec.key()));
        }

        assertEquals(new RewardValue(2832117, 1, 0), RunRewards.specOf("shine:normal:0").orElseThrow().shipped());
        assertEquals(new RewardValue(2832132, 1, 0), RunRewards.specOf("shine:premium:15").orElseThrow().shipped());
        assertEquals(new RewardValue(2436078, 30, 0), RunRewards.specOf("shine:complete:30").orElseThrow().shipped());
        assertEquals(new RewardValue(2637353, 5000, 0), RunRewards.specOf("shine:complete:34").orElseThrow().shipped());
        assertEquals(new RewardValue(2832370, 1, 0), RunRewards.specOf("shine:fashion:39").orElseThrow().shipped());
        assertEquals(new RewardValue(2832147, 1, 0), RunRewards.specOf("shine:time:0").orElseThrow().shipped());
        assertEquals(new RewardValue(2832150, 1, 0), RunRewards.specOf("shine:time:3").orElseThrow().shipped());

        assertNull(RunRewards.checkForSave("shine:normal:0", json(POTION, 3, 0)));
        assertNull(RunRewards.checkForSave("shine:time:3", json(POTION, 7, 0)));
        assertNotNull(RunRewards.checkForSave("shine:normal:0", json(SOL_ERDA, 1, 0)));
        assertFalse(RunRewards.sharesItem(Map.of("shine:normal:0", new RewardValue(POTION, 1, 0),
                "shine:normal:1", new RewardValue(POTION, 1, 0)), "shine:normal:1"));
    }
}
