package net.swordie.ms.client.character;

import net.swordie.ms.loaders.MonsterCollectionData;
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionGroup;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionRegion;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionSession;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Page rewards and region medals: when they can be claimed, and the records the window reads them claimed from. */
public class MonsterCollectionRewardClaimTest {

    private static final int REGION = 0, PAGE = 3, OTHER_PAGE = 4, REGION_RECORD = 100, PAGE_RECORD = 104;
    private static final int FIRST_MOB = 9_900_000, SLOTS_PER_PAGE = 25;

    private Map<Integer, List<MonsterCollectionMobInfo>> slots;
    private Map<Integer, MobCollectionRegion> regions;
    private MobCollectionRegion previousRegion;

    @Before
    public void fakeRegion() throws Exception {
        slots = field("monsterInfo");
        regions = field("mobCollectionRegions");
        previousRegion = regions.get(REGION);
        MobCollectionRegion region = new MobCollectionRegion();
        region.setRegionId(REGION);
        region.setRecordId(REGION_RECORD);
        for (int page : new int[]{PAGE, OTHER_PAGE}) {
            MobCollectionSession session = new MobCollectionSession();
            session.setSessionId(page);
            session.setRecordId(PAGE_RECORD + page - PAGE);
            session.setRewardId(2434763);
            session.setRewardCount(1);
            region.addSession(session);
            for (int g = 0; g < 5; g++) {
                MobCollectionGroup group = new MobCollectionGroup();
                group.setGroupId(g);
                session.addGroup(group);
                for (int i = 0; i < 5; i++) {
                    int position = g * 5 + i;
                    int mob = mob(page, position);
                    group.addMob(mob, 0, position);
                    slots.put(mob, List.of(new MonsterCollectionMobInfo(mob, REGION, page, g, i, position, 0)));
                }
            }
        }
        regions.put(REGION, region);
    }

    @After
    public void restore() {
        for (int page : new int[]{PAGE, OTHER_PAGE}) {
            for (int position = 0; position < SLOTS_PER_PAGE; position++) {
                slots.remove(mob(page, position));
            }
        }
        if (previousRegion == null) {
            regions.remove(REGION);
        } else {
            regions.put(REGION, previousRegion);
        }
    }

    private static int mob(int page, int position) {
        return FIRST_MOB + page * 100 + position;
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(String name) throws Exception {
        Field field = MonsterCollectionData.class.getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(null);
    }

    private static MonsterCollection collection(Set<Integer> mobs, Set<MonsterCollectionReward> claims) {
        MonsterCollection mc = new MonsterCollection();
        mc.setMobs(new HashSet<>(mobs));
        mc.setMonsterCollectionRewards(new HashSet<>(claims));
        return mc;
    }

    private static Set<Integer> page(int page, int upTo) {
        Set<Integer> mobs = new HashSet<>();
        for (int position = 0; position < upTo; position++) {
            mobs.add(mob(page, position));
        }
        return mobs;
    }

    @Test
    public void theAnvilNeedsEveryRowOfThePage() {
        assertFalse(collection(page(PAGE, SLOTS_PER_PAGE - 1), Set.of()).isPageComplete(REGION, PAGE));
        assertTrue(collection(page(PAGE, SLOTS_PER_PAGE), Set.of()).isPageComplete(REGION, PAGE));
        assertFalse("a page the collection has no mob of", collection(page(PAGE, SLOTS_PER_PAGE), Set.of())
                .isPageComplete(REGION, OTHER_PAGE));
        assertFalse("a page Etc.wz doesn't have", collection(page(PAGE, SLOTS_PER_PAGE), Set.of())
                .isPageComplete(REGION, 99));
    }

    @Test
    public void aClaimedAnvilIsInThePageRecordOnce() {
        MonsterCollection mc = collection(page(PAGE, SLOTS_PER_PAGE), Set.of());
        assertTrue(mc.claimReward(REGION, PAGE, 0));
        assertFalse(mc.isPageClaimed(REGION, PAGE));
        assertTrue(mc.claimReward(REGION, PAGE, MonsterCollectionReward.WHOLE));
        assertFalse("claimed twice", mc.claimReward(REGION, PAGE, MonsterCollectionReward.WHOLE));
        assertTrue(mc.isPageClaimed(REGION, PAGE));
        assertEquals("G:0:3:0:0=1;S:0:3:0:0=1", mc.claimedValue(REGION, PAGE));
        assertEquals("G:0:3:0:0=1;S:0:3:0:0=1", mc.collectionRecords().get(PAGE_RECORD));
    }

    @Test
    public void aRelogShowsTheAnvilAndTheMedalsClaimed() {
        Set<Integer> mobs = page(PAGE, SLOTS_PER_PAGE);
        mobs.addAll(page(OTHER_PAGE, SLOTS_PER_PAGE));
        MonsterCollection relog = collection(mobs, Set.of(
                new MonsterCollectionReward(REGION, PAGE, MonsterCollectionReward.WHOLE),
                new MonsterCollectionReward(REGION, MonsterCollectionReward.MEDAL, 50)));
        assertTrue(relog.isPageClaimed(REGION, PAGE));
        assertFalse(relog.isPageClaimed(REGION, OTHER_PAGE));
        Map<Integer, String> records = relog.collectionRecords();
        assertEquals("S:0:3:0:0=1", records.get(PAGE_RECORD));
        assertEquals("cc50=1", records.get(REGION_RECORD));
        assertEquals(100, relog.nextMedal(REGION).clearCount());
    }

    @Test
    public void medalsGoInOrderOfTheirCount() {
        Set<Integer> mobs = page(PAGE, SLOTS_PER_PAGE);
        mobs.addAll(page(OTHER_PAGE, SLOTS_PER_PAGE));
        MonsterCollection mc = collection(mobs, Set.of());
        assertEquals(50, mc.registeredCount(REGION));
        MonsterCollection.Medal first = mc.nextMedal(REGION);
        assertEquals(50, first.clearCount());
        assertEquals(1142928, first.medalId());
        assertEquals(15251, first.titleQuestId());
        assertEquals(REGION_RECORD, first.recordId());
        assertFalse("no medal record before a claim", mc.collectionRecords().containsKey(REGION_RECORD));

        assertTrue(mc.claimReward(REGION, MonsterCollectionReward.MEDAL, first.clearCount()));
        assertEquals("cc50=1", mc.medalsValue(REGION));
        MonsterCollection.Medal second = mc.nextMedal(REGION);
        assertEquals(100, second.clearCount());
        assertEquals(1142929, second.medalId());

        assertTrue(mc.claimReward(REGION, MonsterCollectionReward.MEDAL, second.clearCount()));
        assertEquals("cc50=1;cc100=1", mc.medalsValue(REGION));
        assertNull("both claimed", mc.nextMedal(REGION));
    }

    @Test
    public void aPageAndAMedalSharingARecordIdKeepBothClaims() {
        regions.get(REGION).getSession(OTHER_PAGE).setRecordId(REGION_RECORD);
        Set<Integer> mobs = page(PAGE, SLOTS_PER_PAGE);
        mobs.addAll(page(OTHER_PAGE, SLOTS_PER_PAGE));
        MonsterCollection mc = collection(mobs, Set.of());
        assertTrue(mc.claimReward(REGION, OTHER_PAGE, 0));
        assertTrue(mc.claimReward(REGION, MonsterCollectionReward.MEDAL, mc.nextMedal(REGION).clearCount()));
        assertEquals("G:0:4:0:0=1;cc50=1", mc.collectionRecords().get(REGION_RECORD));
    }

    @Test
    public void everyRegionWithAMedalIsInTheTable() {
        for (int region = 0; region <= 12; region++) {
            assertFalse("region " + region, MonsterCollection.medals(region).isEmpty());
            for (MonsterCollection.Medal medal : MonsterCollection.medals(region)) {
                assertEquals(100 + region * 10, medal.recordId());
                assertTrue(medal.titleQuestId() > 0);
            }
        }
    }
}
