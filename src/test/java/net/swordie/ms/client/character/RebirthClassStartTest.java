package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.flora.Ark;
import net.swordie.ms.client.jobs.nova.AngelicBuster;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.security.InvalidParameterException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * A reborn character that picks Angelic Buster or Ark with @job ends its class's job advancements as the class's own
 * advancements leave it: Angelic Buster wears her Soul Ring as a new one does, an Ark at the 2nd job has Master
 * Corruption and wears the Secondary Pass, and the kit items the class's GMS advancement puts on go on over what is
 * worn, which moves to the Equip tab; another class's kit weapon goes only on an empty slot.
 */
@SuppressWarnings("unchecked")
public class RebirthClassStartTest {
    private static final int AB_FINAL_JOB = JobEnum.ANGELIC_BUSTER_4.getJobId();
    private static final int ARK_FINAL_JOB = JobEnum.ARK_4.getJobId();
    private static final int SOUL_SHOOTER = 1222001;
    private static final int FILLER = 1302000;
    private static final int CASH_SECONDARY = 1352999;
    private static final int ARK_KNUCKLE = 1482000;
    private static final int INITIAL_PATH = 1353600;
    private static final int KAISER_SWORD = 1402177;
    private static final int NOVAS_ESSENCE = 1352500;
    private static final int KAISER_FINAL_JOB = JobEnum.KAISER_4.getJobId();
    private static final int HERO_FINAL_JOB = JobEnum.HERO.getJobId();
    private static final int HERO_SWORD = 1402076;
    private static final int MIST_CUTTER = 1542044;
    private static final int SECONDARY_PASS = 1353608;
    private static final int OUT_OF_REACH_LEVEL = 200;
    private static final int EQUIP_TAB_SLOTS = 6;
    private static final int PIRATE = 16;
    private static final int KIT_LEVEL = 10;
    private static final int ARK_2ND_JOB_LEVEL = 30;

    @Rule public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, EquipItemInfo> savedEquips = new HashMap<>();
    private SkillInfo savedSkill;
    private java.lang.reflect.Field offsets;
    private Object savedOffsets;

    @Before public void seed() throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int id : new int[]{AngelicBuster.PINK_SOUL_RING, SOUL_SHOOTER, FILLER, CASH_SECONDARY, ARK_KNUCKLE,
                INITIAL_PATH, KAISER_SWORD, NOVAS_ESSENCE, HERO_SWORD, MIST_CUTTER, SECONDARY_PASS}) {
            savedEquips.put(id, ItemData.getEquips().get(id));
            var info = new EquipItemInfo();
            info.setItemId(id);
            info.setCash(id == CASH_SECONDARY);
            info.setrJob((short) (id == KAISER_SWORD || id == NOVAS_ESSENCE || id == HERO_SWORD || id == MIST_CUTTER
                    ? 0 : PIRATE));
            info.setrLevel((short) KIT_LEVEL);
            info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
            ItemData.getEquips().put(id, info);
        }
        savedSkill = SkillData.getSkillInfos().get(Ark.MASTER_CORRUPTION);
        var si = new SkillInfo();
        si.setSkillId(Ark.MASTER_CORRUPTION);
        si.setRootId(JobEnum.ARK_2.getJobId());
        si.setMaxLevel(1);
        SkillData.getSkillInfos().put(Ark.MASTER_CORRUPTION, si);
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = SkillOffsets.real();
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        testOffsets.put(Ark.MASTER_CORRUPTION, 0);
        offsets.set(null, testOffsets);
    }

    @After public void restore() throws Exception {
        FeatureOverrides.clear();
        offsets.set(null, savedOffsets);
        savedEquips.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
        if (savedSkill == null) {
            SkillData.getSkillInfos().remove(Ark.MASTER_CORRUPTION);
        } else {
            SkillData.getSkillInfos().put(Ark.MASTER_CORRUPTION, savedSkill);
        }
    }

    /** What a rebirth leaves: the Explorer Beginner without a sub job at the level a job path is chosen at. */
    private static Char reborn(int level) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setPosition(new Position(0, 0));
        var look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        var union = new Union();
        union.setPresets(3);
        union.setUnionBoards(new ArrayList<>());
        union.setAccount(chr.getAccount());
        chr.getAccount().setUnion(union);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(JobEnum.BEGINNER.getJobId());
        cs.setSubJob(0);
        cs.setLevel(level);
        cs.setHp(100);
        cs.setMaxHp(100);
        chr.getEquipInventory().setSlots(EQUIP_TAB_SLOTS);
        return chr;
    }

    private static Equip wearSecondary(Char chr, int itemId) {
        Equip worn = ItemData.getEquipDeepCopy(itemId, false);
        worn.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(worn);
        return worn;
    }

    private static void fillEquipTab(Char chr) {
        while (!chr.getEquipInventory().isFull()) {
            chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(FILLER, false));
        }
    }

    /** The items the story skip gives with an advancement (StorySkipModule.giveItems, less the job medal). */
    private static void storySkipItems(Char chr, int finalJob, int index) {
        List<Integer> path = JobPathModule.getJobPath(finalJob);
        chr.getAvatarData().getCharacterStat().setJob(path.get(index));
        JobPathModule.giveClassAdvancementItems(chr, path, index);
        JobStarterKit.giveMissing(chr, finalJob);
    }

    private static long owned(Char chr, int itemId) {
        return chr.getInventories().stream().flatMap(inv -> inv.getItems().stream())
                .filter(i -> i.getItemId() == itemId).count();
    }

    /** The job advancements @job makes for a beginner at its level, as {@link JobPathModule#choosePath} does. */
    private static void advance(Char chr, int finalJob, int advancements) {
        List<Integer> path = JobPathModule.getJobPath(finalJob);
        for (int i = 0; i < advancements; i++) {
            chr.getAvatarData().getCharacterStat().setJob(path.get(i));
            JobPathModule.giveClassAdvancementItems(chr, path, i);
        }
        JobStarterKit.give(chr, finalJob);
    }

    private static long carried(Char chr, int itemId) {
        return chr.getEquipInventory().getItems().stream().filter(i -> i.getItemId() == itemId).count();
    }

    @Test public void aRebornAngelicBusterWearsHerSoulRingAsANewOneDoes() {
        Char chr = reborn(KIT_LEVEL);
        advance(chr, AB_FINAL_JOB, 1);

        assertEquals(JobEnum.ANGELIC_BUSTER_1.getJobId(), chr.getJob());
        assertEquals(0, chr.getSubJob());
        Item secondary = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        assertNotNull("the Soul Ring is worn", secondary);
        assertEquals(AngelicBuster.PINK_SOUL_RING, secondary.getItemId());
        assertNull(chr.getEquipRequirementFailure((Equip) secondary, null));
        assertEquals("no second Soul Ring from the kit", 0, carried(chr, AngelicBuster.PINK_SOUL_RING));
        assertEquals("the kit's Purple Haze is worn", SOUL_SHOOTER, chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
        assertEquals(0, carried(chr, SOUL_SHOOTER));
    }

    private static Equip wearWeapon(Char chr, int itemId) {
        Equip worn = ItemData.getEquipDeepCopy(itemId, false);
        worn.setBagIndex(BodyPart.Weapon.getVal());
        chr.getEquippedInventory().addItem(worn);
        return worn;
    }

    /** A reborn Hayato that keeps its katana on and picks Angelic Buster. */
    @Test public void aWornKatanaGoesToTheEquipTabAndTheKitWeaponIsWorn() {
        Char chr = reborn(KIT_LEVEL);
        Equip katana = wearWeapon(chr, MIST_CUTTER);
        chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(FILLER, false));

        advance(chr, AB_FINAL_JOB, 1);

        assertEquals(SOUL_SHOOTER, chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
        assertEquals(AngelicBuster.PINK_SOUL_RING, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertTrue(chr.getEquipInventory().getItems().contains(katana));
        assertEquals("the first free Equip slot, as GMS moves it", 2, katana.getBagIndex());
        assertEquals(0, carried(chr, SOUL_SHOOTER));
    }

    @Test public void aWornWeaponTheNewJobCouldUseIsSwappedToo() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearWeapon(chr, HERO_SWORD);

        JobStarterKit.give(chrAt(chr, KAISER_FINAL_JOB), KAISER_FINAL_JOB);

        assertNull(chr.getEquipRequirementFailure(worn, null));
        assertEquals(KAISER_SWORD, chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
        assertEquals(1, worn.getBagIndex());
        assertTrue(chr.getEquipInventory().getItems().contains(worn));
    }

    @Test public void aFullEquipTabKeepsTheWornWeaponOn() {
        Char chr = reborn(KIT_LEVEL);
        Equip katana = wearWeapon(chr, MIST_CUTTER);
        fillEquipTab(chr);
        int carriedBefore = chr.getEquipInventory().getItems().size();

        String result = JobPathModule.choosePath(chr, AB_FINAL_JOB);

        assertTrue(result, result.contains("starter kit"));
        assertSame(katana, chr.getEquippedItemByBodyPart(BodyPart.Weapon));
        assertEquals(carriedBefore, chr.getEquipInventory().getItems().size());
    }

    @Test public void oneFreeSlotIsEnoughForTheSwapOfAKitOfOne() {
        Char chr = reborn(KIT_LEVEL);
        Equip katana = wearWeapon(chr, MIST_CUTTER);
        chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(AngelicBuster.PINK_SOUL_RING, false));
        fillEquipTab(chr);
        chr.getEquipInventory().removeItem(chr.getEquipInventory().getItemBySlot((short) EQUIP_TAB_SLOTS), false);

        JobStarterKit.give(chrAt(chr, AB_FINAL_JOB), AB_FINAL_JOB);

        assertEquals(SOUL_SHOOTER, chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
        assertEquals(EQUIP_TAB_SLOTS, katana.getBagIndex());
        assertTrue(chr.getEquipInventory().isFull());
    }

    @Test public void anExplorerKitWeaponGoesToTheEquipTabNextToAWornOne() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearWeapon(chr, MIST_CUTTER);

        advance(chr, HERO_FINAL_JOB, 1);

        assertSame(worn, chr.getEquippedItemByBodyPart(BodyPart.Weapon));
        assertEquals(1, carried(chr, HERO_SWORD));
    }

    @Test public void anExplorerKitWeaponGoesOnAnEmptySlot() {
        Char chr = reborn(KIT_LEVEL);
        advance(chr, HERO_FINAL_JOB, 1);

        assertEquals(HERO_SWORD, chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
    }

    @Test public void aKitWeaponTheCharacterCannotWearYetGoesToTheEquipTab() {
        Char chr = reborn(KIT_LEVEL);
        ItemData.getEquips().get(SOUL_SHOOTER).setrLevel((short) OUT_OF_REACH_LEVEL);

        advance(chr, AB_FINAL_JOB, 1);

        assertNull(chr.getEquippedItemByBodyPart(BodyPart.Weapon));
        assertEquals(1, carried(chr, SOUL_SHOOTER));
    }

    @Test public void aRebornArkWearsTheKitKnuckleAndCarriesInitialPathAsGmsLeavesIt() {
        Char chr = reborn(KIT_LEVEL);
        advance(chr, ARK_FINAL_JOB, 1);

        assertEquals(ARK_KNUCKLE, chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
        assertNull(chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(1, carried(chr, INITIAL_PATH));
        assertEquals(0, carried(chr, ARK_KNUCKLE));
    }

    @Test public void aRebornKaiserWearsTheKitWeaponAndSecondary() {
        Char chr = reborn(KIT_LEVEL);
        List<String> kit = JobStarterKit.give(chrAt(chr, KAISER_FINAL_JOB), KAISER_FINAL_JOB);

        assertEquals(KAISER_SWORD, chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
        assertEquals(NOVAS_ESSENCE, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertTrue(chr.getEquipInventory().getItems().isEmpty());
        assertEquals(2, kit.size());
        assertTrue(kit.toString(), kit.stream().allMatch(name -> name.endsWith(" (equipped)")));
    }

    @Test public void aWornSecondaryMakesWayForTheKitSecondaryTheClassWears() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, FILLER);

        JobStarterKit.give(chrAt(chr, KAISER_FINAL_JOB), KAISER_FINAL_JOB);

        assertEquals(NOVAS_ESSENCE, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertTrue(chr.getEquipInventory().getItems().contains(worn));
        assertEquals(0, carried(chr, NOVAS_ESSENCE));
        assertEquals(KAISER_SWORD, chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
    }

    @Test public void aWornCashSecondaryStaysOnAndTheKitSecondaryIsCarried() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, CASH_SECONDARY);

        JobStarterKit.give(chrAt(chr, KAISER_FINAL_JOB), KAISER_FINAL_JOB);

        assertSame(worn, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(1, carried(chr, NOVAS_ESSENCE));
    }

    private static Char chrAt(Char chr, int finalJob) {
        chr.getAvatarData().getCharacterStat().setJob(JobPathModule.getJobPath(finalJob).get(0));
        return chr;
    }

    @Test public void theSecondaryWornFromTheLastLifeGoesToTheInventory() {
        Char chr = reborn(KIT_LEVEL);
        Equip old = ItemData.getEquipDeepCopy(SOUL_SHOOTER, false);
        old.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(old);

        advance(chr, AB_FINAL_JOB, 1);

        assertEquals(AngelicBuster.PINK_SOUL_RING, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertEquals("the old one, no second one from the kit", 1, carried(chr, SOUL_SHOOTER));
    }

    @Test public void jobWithAFullEquipTabChangesNothing() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, SOUL_SHOOTER);
        fillEquipTab(chr);
        int carriedBefore = chr.getEquipInventory().getItems().size();

        String result = JobPathModule.choosePath(chr, AB_FINAL_JOB);

        assertTrue(result, result.contains("starter kit"));
        assertEquals(JobEnum.BEGINNER.getJobId(), chr.getJob());
        assertTrue(JobPathModule.getActivePath(chr).isEmpty());
        assertSame(worn, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(carriedBefore, chr.getEquipInventory().getItems().size());
    }

    @Test public void theStorySkipWithAFullEquipTabKeepsTheWornSecondary() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, SOUL_SHOOTER);
        fillEquipTab(chr);
        int carriedBefore = chr.getEquipInventory().getItems().size();

        storySkipItems(chr, AB_FINAL_JOB, 0);

        assertEquals(JobEnum.ANGELIC_BUSTER_1.getJobId(), chr.getJob());
        assertSame(worn, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(carriedBefore, chr.getEquipInventory().getItems().size());
        assertEquals("the ring comes later, from the missing-secondary check", 0,
                owned(chr, AngelicBuster.PINK_SOUL_RING));
    }

    @Test public void theStorySkipWithRoomWearsTheRing() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, SOUL_SHOOTER);

        storySkipItems(chr, AB_FINAL_JOB, 0);

        assertEquals(AngelicBuster.PINK_SOUL_RING, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertTrue(chr.getEquipInventory().getItems().contains(worn));
        assertEquals(1, owned(chr, AngelicBuster.PINK_SOUL_RING));
    }

    @Test public void aWornCashSecondaryGoesToTheCashTab() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, CASH_SECONDARY);

        advance(chr, AB_FINAL_JOB, 1);

        assertEquals(AngelicBuster.PINK_SOUL_RING, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertTrue(chr.getDecInventory().getItems().contains(worn));
        assertFalse(chr.getEquipInventory().getItems().contains(worn));
    }

    @Test public void aFullCashTabLeavesTheCashSecondaryOnAndTheRingInTheEquipTab() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, CASH_SECONDARY);
        chr.getDecInventory().setSlots(1);
        chr.getDecInventory().addItem(ItemData.getEquipDeepCopy(CASH_SECONDARY, false));

        advance(chr, AB_FINAL_JOB, 1);

        assertSame(worn, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(1, carried(chr, AngelicBuster.PINK_SOUL_RING));
    }

    @Test public void theRingFromTheLastLifeIsWornInsteadOfANewOne() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, FILLER);
        Equip ring = ItemData.getEquipDeepCopy(AngelicBuster.PINK_SOUL_RING, false);
        chr.getEquipInventory().addItem(ring);
        short ringSlot = (short) ring.getBagIndex();
        chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(SOUL_SHOOTER, false));
        fillEquipTab(chr);

        advance(chr, AB_FINAL_JOB, 1);

        assertSame(ring, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(ringSlot, worn.getBagIndex());
        assertTrue(chr.getEquipInventory().getItems().contains(worn));
        assertEquals(1, owned(chr, AngelicBuster.PINK_SOUL_RING));
    }

    @Test public void eachRebirthKeepsOneStarterKit() {
        Char chr = reborn(KIT_LEVEL);
        chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(AngelicBuster.PINK_SOUL_RING, false));
        chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(SOUL_SHOOTER, false));

        advance(chr, AB_FINAL_JOB, 1);

        assertEquals(1, owned(chr, AngelicBuster.PINK_SOUL_RING));
        assertEquals(1, owned(chr, SOUL_SHOOTER));
        assertEquals(AngelicBuster.PINK_SOUL_RING, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
    }

    @Test public void giveAndEquipStillSwapsAndStillRefusesAFullTabByThrowing() {
        Char chr = reborn(KIT_LEVEL);
        Equip worn = wearSecondary(chr, SOUL_SHOOTER);
        chr.getScriptManager().giveAndEquip(CASH_SECONDARY);
        assertEquals(CASH_SECONDARY, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertTrue(chr.getEquipInventory().getItems().contains(worn));

        Char full = reborn(KIT_LEVEL);
        Equip kept = wearSecondary(full, SOUL_SHOOTER);
        fillEquipTab(full);
        assertThrows(InvalidParameterException.class, () -> full.getScriptManager().giveAndEquip(AngelicBuster.PINK_SOUL_RING));
        assertSame(kept, full.getEquippedItemByBodyPart(BodyPart.Shield));
    }

    @Test public void theLoginCheckPutsOnTheRingSheCarries() {
        Char chr = reborn(KIT_LEVEL);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.ANGELIC_BUSTER_1.getJobId());
        Equip ring = ItemData.getEquipDeepCopy(AngelicBuster.PINK_SOUL_RING, false);
        chr.getEquipInventory().addItem(ring);

        JobStarterKit.giveMissingSecondary(chr);

        assertSame(ring, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(1, owned(chr, AngelicBuster.PINK_SOUL_RING));
    }

    @Test public void theLoginCheckLeavesAnotherWornSecondaryOn() {
        Char chr = reborn(KIT_LEVEL);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.ANGELIC_BUSTER_1.getJobId());
        Equip worn = wearSecondary(chr, CASH_SECONDARY);
        chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(AngelicBuster.PINK_SOUL_RING, false));

        JobStarterKit.giveMissingSecondary(chr);

        assertSame(worn, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(1, carried(chr, AngelicBuster.PINK_SOUL_RING));
    }

    @Test public void aRebornArkAtTheSecondJobHasMasterCorruption() {
        Char chr = reborn(ARK_2ND_JOB_LEVEL);
        advance(chr, ARK_FINAL_JOB, 2);

        assertEquals(JobEnum.ARK_2.getJobId(), chr.getJob());
        assertNotNull(chr.getSkill(Ark.MASTER_CORRUPTION));
        assertEquals(1, chr.getSkill(Ark.MASTER_CORRUPTION).getCurrentLevel());
    }

    @Test public void anArkStillAtTheFirstJobHasNoMasterCorruption() {
        Char chr = reborn(KIT_LEVEL);
        advance(chr, ARK_FINAL_JOB, 1);

        assertEquals(JobEnum.ARK_1.getJobId(), chr.getJob());
        assertNull(chr.getSkill(Ark.MASTER_CORRUPTION));
        assertEquals(0, owned(chr, SECONDARY_PASS));
    }

    /** The 2nd job puts the Secondary Pass on at -10; Initial Path stays in the Equip tab. */
    @Test public void aRebornArkAtTheSecondJobWearsTheSecondaryPass() {
        Char chr = reborn(ARK_2ND_JOB_LEVEL);
        advance(chr, ARK_FINAL_JOB, 2);

        assertEquals(SECONDARY_PASS, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertEquals(1, owned(chr, SECONDARY_PASS));
        assertEquals(1, carried(chr, INITIAL_PATH));
    }

    @Test public void anArkReachingTheSecondJobLaterWearsTheSecondaryPassOnce() {
        Char chr = reborn(ARK_2ND_JOB_LEVEL);
        advance(chr, ARK_FINAL_JOB, 2);
        JobPathModule.giveClassAdvancementItems(chr, JobPathModule.getJobPath(ARK_FINAL_JOB), 1);

        assertEquals(1, owned(chr, SECONDARY_PASS));
    }

    @Test public void anArkThatReachedTheSecondJobWithoutItGetsItBack() {
        Char chr = reborn(ARK_2ND_JOB_LEVEL);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.ARK_3.getJobId());
        Ark.giveMissingMasterCorruption(chr);
        assertNotNull(chr.getSkill(Ark.MASTER_CORRUPTION));
    }
}
