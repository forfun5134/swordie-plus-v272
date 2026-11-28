package net.swordie.ms.client.character;

import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Quanah World's Grandis skip, Quest.wz 69529-69533 [Quanah] Cutting Edge Tech (worldList 40, 42; lvmin 265-285) and
 * the v272 notes (47132.txt Quanah World Perks: Lv. 5 Sacred Symbol Coupons at 265, 270, 275 and 280, Carcion skipped
 * at 285).
 */
public class QuanahStorySkipTest {
    private static final int HERO = 112;
    private static final int ARCUS = 69529;
    private static final int ODIUM = 69530;
    private static final int SHANGRI_LA = 69531;
    private static final int ARTERIA = 69532;
    private static final int CARCION = 69533;
    private static final Map<Integer, Integer> COUPONS = Map.of(ARCUS, 2639960, ODIUM, 2639961,
            SHANGRI_LA, 2832284, ARTERIA, 2832285);

    private final World challenger = mock(World.class);
    private final Map<Integer, QuestInfo> savedQuests = new HashMap<>();
    private final Map<Integer, ItemInfo> savedItems = new HashMap<>();

    @Before
    public void quanahIsTheChallengerWorldsLeapTarget() {
        for (ArcaneRiverSkipModule.Area area : ArcaneRiverSkipModule.GRANDIS_AREAS) {
            for (int q : area.getQuests()) {
                seedQuest(q);
            }
            seedQuest(area.getQuanahQuest());
        }
        for (ArcaneRiverSkipModule.Area area : ArcaneRiverSkipModule.AREAS) {
            for (int q : area.getQuests()) {
                seedQuest(q);
            }
        }
        seedQuest(QuestConstants.FIFTH_JOB_QUEST);
        for (int coupon : COUPONS.values()) {
            ItemInfo info = new ItemInfo();
            info.setItemId(coupon);
            info.setInvType(InvType.CONSUME);
            info.setSlotMax(1);
            savedItems.put(coupon, ItemData.getItems().get(coupon));
            ItemData.addItemInfo(info);
        }
        Item.setIdAssigner(mock(IdAssigner.class));
        when(challenger.getWorldId()).thenReturn(WorldId.Challenger);
        Server.getInstance().getWorlds().add(challenger);
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, true,
                Feature.CHALLENGER_LEAP_WORLD, WorldId.Quanah.getVal()));
        FeatureOverrides.setWorld(WorldId.Quanah.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, false));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, false));
    }

    private void seedQuest(int questId) {
        if (questId == 0 || savedQuests.containsKey(questId)) {
            return;
        }
        QuestInfo info = new QuestInfo();
        info.setQuestID(questId);
        savedQuests.put(questId, QuestData.getBaseQuests().put(questId, info));
    }

    @After
    public void clear() {
        Server.getInstance().getWorlds().remove(challenger);
        FeatureOverrides.clear();
        savedQuests.forEach((id, old) -> {
            if (old == null) {
                QuestData.getBaseQuests().remove(id);
            } else {
                QuestData.getBaseQuests().put(id, old);
            }
        });
        savedItems.forEach((id, old) -> {
            if (old == null) {
                ItemData.getItems().remove(id);
            } else {
                ItemData.addItemInfo(old);
            }
        });
    }

    private static Char character(WorldId world, int level) {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.setAccount(new Account(7, world.getVal()));
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setJob(HERO);
        return chr;
    }

    private static void start(Char chr, int questId) {
        chr.getQuestManager().getQuests().put(questId, new Quest(questId, QuestStatus.Started));
    }

    private static ArcaneRiverSkipModule.Area area(int questId) {
        return QuanahStorySkip.areaOf(questId);
    }

    private static int coupons(Char chr, int coupon) {
        return chr.getConsumeInventory().getQuantity(coupon);
    }

    @Test
    public void eachCuttingEdgeQuestIsOneGrandisAreaAtItsLevel() {
        assertEquals("Hotel Arcus", area(ARCUS).getName());
        assertEquals("Odium", area(ODIUM).getName());
        assertEquals("Shangri-La", area(SHANGRI_LA).getName());
        assertEquals("Arteria", area(ARTERIA).getName());
        assertEquals("Carcion", area(CARCION).getName());
        assertEquals(List.of(265, 270, 275, 280, 285), List.of(ARCUS, ODIUM, SHANGRI_LA, ARTERIA, CARCION).stream()
                .map(q -> area(q).getLevel()).toList());
        COUPONS.forEach((quest, coupon) -> assertEquals((int) coupon, area(quest).getQuanahCoupon()));
        assertEquals("the notes give no coupon at 285", 0, area(CARCION).getQuanahCoupon());
        assertNull(area(0));
        assertNull(area(38101));
    }

    @Test
    public void onlyTheLeapTargetIsQuanahWorld() {
        assertTrue(QuanahStorySkip.isQuanahWorld(character(WorldId.Quanah, 265)));
        assertFalse(QuanahStorySkip.isQuanahWorld(character(WorldId.Bera, 265)));
        assertFalse(QuanahStorySkip.isQuanahWorld(character(WorldId.Challenger, 265)));
    }

    @Test
    public void aQuanahCharacterAtEachLevelGetsItsAreaSkippedAndItsCouponOnce() {
        for (int quest : List.of(ARCUS, ODIUM, SHANGRI_LA, ARTERIA, CARCION)) {
            ArcaneRiverSkipModule.Area area = area(quest);
            Char chr = character(WorldId.Quanah, area.getLevel());
            QuestManager qm = chr.getQuestManager();
            start(chr, quest);
            assertTrue(area.getName(), QuanahStorySkip.complete(chr, quest));
            assertTrue(qm.hasQuestCompleted(quest));
            for (int q : area.getQuests()) {
                assertTrue(area.getName() + " " + q, qm.hasQuestCompleted(q));
            }
            int coupon = COUPONS.getOrDefault(quest, 0);
            if (coupon != 0) {
                assertEquals(area.getName(), 1, coupons(chr, coupon));
            }
            assertFalse("a completed quest skips nothing again", QuanahStorySkip.complete(chr, quest));
            if (coupon != 0) {
                assertEquals(1, coupons(chr, coupon));
            }
        }
    }

    @Test
    public void onlyTheQuestsAreaIsSkipped() {
        Char chr = character(WorldId.Quanah, 270);
        start(chr, ODIUM);
        assertTrue(QuanahStorySkip.complete(chr, ODIUM));
        for (int q : area(ARCUS).getQuests()) {
            assertFalse(String.valueOf(q), chr.getQuestManager().hasQuestCompleted(q));
        }
        assertEquals(0, coupons(chr, COUPONS.get(ARCUS)));
    }

    @Test
    public void belowTheAreasLevelNothingHappens() {
        Char chr = character(WorldId.Quanah, 269);
        start(chr, ODIUM);
        assertFalse(QuanahStorySkip.complete(chr, ODIUM));
        assertEquals(0, coupons(chr, COUPONS.get(ODIUM)));
        assertFalse(chr.getQuestManager().hasQuestCompleted(area(ODIUM).getQuests()[0]));
    }

    @Test
    public void anotherWorldsCharacterGetsNothing() {
        for (WorldId world : List.of(WorldId.Bera, WorldId.Challenger)) {
            Char chr = character(world, 300);
            start(chr, ARCUS);
            assertFalse(QuanahStorySkip.complete(chr, ARCUS));
            assertFalse(chr.getQuestManager().hasQuestCompleted(ARCUS));
            assertEquals(0, coupons(chr, COUPONS.get(ARCUS)));
            for (int q : area(ARCUS).getQuests()) {
                assertFalse(world + " " + q, chr.getQuestManager().hasQuestCompleted(q));
            }
        }
    }

    @Test
    public void questsAlreadyDoneAreNotTouched() {
        Char chr = character(WorldId.Quanah, 265);
        int[] chain = area(ARCUS).getQuests();
        Quest done = new Quest(chain[0], QuestStatus.Completed);
        FileTime then = FileTime.fromEpochMillis(1_700_000_000_000L);
        done.setCompletedTime(then);
        chr.getQuestManager().getQuests().put(chain[0], done);
        start(chr, ARCUS);
        assertTrue(QuanahStorySkip.complete(chr, ARCUS));
        assertSame(done, chr.getQuestManager().getQuestById(chain[0]));
        assertSame(then, done.getCompletedTime());
        assertTrue(chr.getQuestManager().hasQuestCompleted(chain[chain.length - 1]));
    }

    @Test
    public void spiegelmannsGrandisOfferIsNotMadeInQuanahWorld() {
        for (WorldId world : List.of(WorldId.Quanah, WorldId.Bera)) {
            FeatureOverrides.setWorld(world.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, false,
                    Feature.ARCANE_SKIP, true));
            Char chr = character(world, 265);
            chr.getQuestManager().getQuests().put(QuestConstants.FIFTH_JOB_QUEST,
                    new Quest(QuestConstants.FIFTH_JOB_QUEST, QuestStatus.Completed));
            start(chr, ArcaneRiverSkipModule.GRANDIS_AREAS.get(0).getQuests()[0]);
            ArcaneRiverSkipModule.onLevelUp(chr, 264, 265);
            String offered = chr.getQuestManager().getHiddenRecord(GameConstants.ARCANE_SKIP_PROMPT_QR);
            boolean marked = offered != null && ("," + offered + ",").contains(",g1,");
            assertEquals(world.toString(), world != WorldId.Quanah, marked);
        }
    }
}
