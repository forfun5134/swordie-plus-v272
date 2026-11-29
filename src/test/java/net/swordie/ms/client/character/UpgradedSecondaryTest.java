package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.nova.AngelicBuster;
import net.swordie.ms.client.jobs.nova.Kaiser;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Classes whose job advancements upgrade the worn secondary in place (Kaiser, Angelic Buster, Xenon, Demon, Mihile):
 * tiers 1-3 for Kaiser, Angelic Buster and Xenon are unchangeable in Character.wz, so every advancement path (@job,
 * story skip, job quests, quest-skip NPCs and login repair) must upgrade them to the job's tier without overwriting
 * them with the starter kit's tier-1 piece or replacing non-tier secondaries like Princess No or Frozen.
 */
public class UpgradedSecondaryTest {

    private static final int WARRIOR = 1;
    private static final int PIRATE = 16;
    private static final int THIEF_AND_PIRATE = 24;

    private static final int KAISER_SWORD = 1402177;
    private static final int AB_SHOOTER = 1222001;
    private static final int XENON_BLADE = 1242001;
    private static final int MIHILE_SWORD = 1302077;
    private static final int DS_SCEPTER = 1322122;
    private static final int DA_DESPERADO = 1232001;

    private static final int KAISER_TUTORIAL_ESSENCE = 1352504;
    private static final int KAISER_PNO = 1352506;
    private static final int AB_TUTORIAL_RING = 1352600;
    private static final int AB_FROZEN = 1352607;
    private static final int XENON_PNO = 1353006;
    private static final int OTHER_CLASS_SECONDARY = 1352200;

    private static final int[][] KAISER_TIERS = {{1352500, 10, 1}, {1352501, 30, 1}, {1352502, 60, 1}, {1352503, 100, 0}};
    private static final int[][] AB_TIERS = {{1352601, 10, 1}, {1352602, 30, 1}, {1352603, 60, 1}, {1352604, 100, 0}};
    private static final int[][] XENON_TIERS = {{1353001, 10, 1}, {1353002, 30, 1}, {1353003, 60, 1}, {1353004, 100, 0}};
    private static final int[][] DS_TIERS = {{1099000, 10, 0}, {1099002, 30, 0}, {1099003, 60, 0}, {1099004, 100, 0}};
    private static final int[][] DA_TIERS = {{1099006, 10, 0}, {1099007, 30, 0}, {1099008, 60, 0}, {1099009, 100, 0}};
    private static final int[][] MIHILE_TIERS = {{1098000, 10, 0}, {1098001, 30, 0}, {1098002, 60, 0}, {1098003, 100, 0}};

    @Rule public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();

    private void seedEquip(int id, int reqJob, int reqLevel, boolean unchangeable) {
        saved.putIfAbsent(id, ItemData.getEquips().get(id));
        var info = new EquipItemInfo();
        info.setItemId(id);
        info.setrJob((short) reqJob);
        info.setrLevel((short) reqLevel);
        info.setUnchangeable(unchangeable);
        info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        ItemData.getEquips().put(id, info);
    }

    @Before public void seed() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int[] t : KAISER_TIERS) seedEquip(t[0], WARRIOR, t[1], t[2] != 0);
        for (int[] t : AB_TIERS) seedEquip(t[0], PIRATE, t[1], t[2] != 0);
        for (int[] t : XENON_TIERS) seedEquip(t[0], THIEF_AND_PIRATE, t[1], t[2] != 0);
        for (int[] t : DS_TIERS) seedEquip(t[0], WARRIOR, t[1], t[2] != 0);
        for (int[] t : DA_TIERS) seedEquip(t[0], WARRIOR, t[1], t[2] != 0);
        for (int[] t : MIHILE_TIERS) seedEquip(t[0], WARRIOR, t[1], t[2] != 0);
        seedEquip(KAISER_TUTORIAL_ESSENCE, WARRIOR, 0, true);
        seedEquip(AB_TUTORIAL_RING, PIRATE, 0, true);
        seedEquip(Xenon.DUAL_CORE_CONTROLLER, 0, 1, true);
        seedEquip(KAISER_PNO, WARRIOR, 140, false);
        seedEquip(AB_FROZEN, PIRATE, 100, false);
        seedEquip(XENON_PNO, THIEF_AND_PIRATE, 140, false);
        seedEquip(OTHER_CLASS_SECONDARY, WARRIOR, 30, false);
        seedEquip(KAISER_SWORD, WARRIOR, 10, false);
        seedEquip(AB_SHOOTER, PIRATE, 10, false);
        seedEquip(XENON_BLADE, THIEF_AND_PIRATE, 10, false);
        seedEquip(MIHILE_SWORD, WARRIOR, 10, false);
        seedEquip(DS_SCEPTER, WARRIOR, 10, false);
        seedEquip(DA_DESPERADO, WARRIOR, 10, false);
    }

    @After public void restore() {
        FeatureOverrides.clear();
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    private static Char character(int job, int level) {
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
        cs.setJob(job);
        cs.setLevel(level);
        return chr;
    }

    private static Equip wearSecondary(Char chr, int itemId) {
        Equip eq = ItemData.getEquipDeepCopy(itemId, false);
        eq.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(eq);
        return eq;
    }

    private static int wornSecondary(Char chr) {
        Item worn = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        assertNotNull("a secondary is worn", worn);
        return worn.getItemId();
    }

    private static long owned(Char chr, int itemId) {
        return chr.getInventories().stream().flatMap(inv -> inv.getItems().stream())
                .filter(i -> i.getItemId() == itemId).count();
    }

    private static void advanceAll(Char chr, int finalJob, int advancements) {
        List<Integer> path = JobPathModule.getJobPath(finalJob);
        for (int i = 0; i < advancements; i++) {
            chr.getAvatarData().getCharacterStat().setJob(path.get(i));
            JobPathModule.giveClassAdvancementItems(chr, path, i);
        }
        JobStarterKit.give(chr, finalJob);
    }

    @Test
    public void kaiserAdvancementsUpgradeNovaEssenceThroughFourthJob() {
        Char chr = character(JobEnum.KAISER_1.getJobId(), 100);
        wearSecondary(chr, Kaiser.NOVAS_ESSENCE);
        List<Integer> path = JobPathModule.getJobPath(JobEnum.KAISER_4.getJobId());
        int[] jobs = {JobEnum.KAISER_2.getJobId(), JobEnum.KAISER_3.getJobId(), JobEnum.KAISER_4.getJobId()};

        for (int tier = 2; tier <= 4; tier++) {
            int job = jobs[tier - 2];
            chr.getAvatarData().getCharacterStat().setJob(job);
            JobPathModule.giveClassAdvancementItems(chr, path, path.indexOf(job));

            assertEquals(KAISER_TIERS[tier - 1][0], wornSecondary(chr));
            assertEquals(0, owned(chr, KAISER_TIERS[tier - 2][0]));
            assertEquals(1, owned(chr, KAISER_TIERS[tier - 1][0]));
        }
    }

    @Test
    public void mihileAdvancementsUpgradeSoulShieldThroughFourthJob() {
        Char chr = character(JobEnum.MIHILE_1.getJobId(), 100);
        wearSecondary(chr, MIHILE_TIERS[0][0]);
        List<Integer> path = JobPathModule.getJobPath(JobEnum.MIHILE_4.getJobId());
        int[] jobs = {JobEnum.MIHILE_2.getJobId(), JobEnum.MIHILE_3.getJobId(), JobEnum.MIHILE_4.getJobId()};

        for (int tier = 2; tier <= 4; tier++) {
            int job = jobs[tier - 2];
            chr.getAvatarData().getCharacterStat().setJob(job);
            JobPathModule.giveClassAdvancementItems(chr, path, path.indexOf(job));

            assertEquals(MIHILE_TIERS[tier - 1][0], wornSecondary(chr));
            assertEquals(0, owned(chr, MIHILE_TIERS[tier - 2][0]));
        }
    }

    @Test
    public void jobAtLevel100WearsFourthJobSecondaryNotLockedStarter() {
        int[][] cases = {
                {JobEnum.KAISER_4.getJobId(), KAISER_TIERS[0][0], KAISER_TIERS[3][0]},
                {JobEnum.ANGELIC_BUSTER_4.getJobId(), AB_TIERS[0][0], AB_TIERS[3][0]},
                {JobEnum.XENON_4.getJobId(), XENON_TIERS[0][0], XENON_TIERS[3][0]},
                {JobEnum.DEMON_SLAYER_4.getJobId(), DS_TIERS[0][0], DS_TIERS[3][0]},
                {JobEnum.DEMON_AVENGER_4.getJobId(), DA_TIERS[0][0], DA_TIERS[3][0]},
                {JobEnum.MIHILE_4.getJobId(), MIHILE_TIERS[0][0], MIHILE_TIERS[3][0]},
        };
        for (int[] c : cases) {
            Char chr = character(JobEnum.BEGINNER.getJobId(), 100);
            advanceAll(chr, c[0], 4);

            assertEquals("final job " + c[0] + " wears tier 4", c[2], wornSecondary(chr));
            assertEquals("starter secondary was not added over tier 4", 0, owned(chr, c[1]));
            assertEquals("one copy of tier 4 secondary", 1, owned(chr, c[2]));
        }
    }

    @Test
    public void rebornCharacterAtLevel100KeepsPreviousSecondaryAndWearsTier4() {
        for (int[] c : new int[][]{
                {JobEnum.KAISER_4.getJobId(), KAISER_TIERS[3][0]},
                {JobEnum.ANGELIC_BUSTER_4.getJobId(), AB_TIERS[3][0]},
                {JobEnum.XENON_4.getJobId(), XENON_TIERS[3][0]},
        }) {
            Char chr = character(JobEnum.BEGINNER.getJobId(), 100);
            Equip previous = wearSecondary(chr, OTHER_CLASS_SECONDARY);

            advanceAll(chr, c[0], 4);

            assertEquals("wears tier 4 secondary", c[1], wornSecondary(chr));
            assertTrue("previous life secondary moved to Equip tab, not destroyed",
                    chr.getEquipInventory().getItems().contains(previous));
        }
    }

    @Test
    public void xenonStorySkipReplacesTutorialControllerInPlace() {
        Char chr = character(JobEnum.XENON.getJobId(), 30);
        wearSecondary(chr, Xenon.DUAL_CORE_CONTROLLER);
        List<Integer> path = JobPathModule.getJobPath(JobEnum.XENON_4.getJobId());

        chr.getAvatarData().getCharacterStat().setJob(JobEnum.XENON_1.getJobId());
        JobPathModule.giveClassAdvancementItems(chr, path, 0);
        JobStarterKit.giveMissing(chr, JobEnum.XENON_4.getJobId());
        assertEquals(XENON_TIERS[0][0], wornSecondary(chr));
        assertEquals("tutorial 1353000 is not stranded in Equip tab", 0, owned(chr, Xenon.DUAL_CORE_CONTROLLER));

        chr.getAvatarData().getCharacterStat().setJob(JobEnum.XENON_2.getJobId());
        JobPathModule.giveClassAdvancementItems(chr, path, 1);
        assertEquals(XENON_TIERS[1][0], wornSecondary(chr));
        assertEquals(0, owned(chr, XENON_TIERS[0][0]));
    }

    @Test
    public void loginRepairUpgradesStuckSecondariesAndKeepsPotentials() {
        int[][] cases = {
                {JobEnum.KAISER_4.getJobId(), KAISER_TUTORIAL_ESSENCE, KAISER_TIERS[3][0]},
                {JobEnum.KAISER_4.getJobId(), KAISER_TIERS[0][0], KAISER_TIERS[3][0]},
                {JobEnum.KAISER_3.getJobId(), KAISER_TIERS[0][0], KAISER_TIERS[2][0]},
                {JobEnum.ANGELIC_BUSTER_4.getJobId(), AB_TUTORIAL_RING, AB_TIERS[3][0]},
                {JobEnum.ANGELIC_BUSTER_4.getJobId(), AB_TIERS[1][0], AB_TIERS[3][0]},
                {JobEnum.XENON_4.getJobId(), Xenon.DUAL_CORE_CONTROLLER, XENON_TIERS[3][0]},
                {JobEnum.XENON_4.getJobId(), XENON_TIERS[1][0], XENON_TIERS[3][0]},
                {JobEnum.MIHILE_4.getJobId(), MIHILE_TIERS[0][0], MIHILE_TIERS[3][0]},
                {JobEnum.XENON_3.getJobId(), XENON_TIERS[0][0], XENON_TIERS[2][0]},
                {JobEnum.ANGELIC_BUSTER_3.getJobId(), AB_TIERS[0][0], AB_TIERS[2][0]},
                {JobEnum.ANGELIC_BUSTER_1.getJobId(), AB_TUTORIAL_RING, AB_TIERS[0][0]},
                {JobEnum.DEMON_AVENGER_3.getJobId(), DA_TIERS[1][0], DA_TIERS[2][0]},
        };
        List<Integer> potentials = List.of(40051, 40052, 40053, 0, 0, 0, 0);
        for (int[] c : cases) {
            Char chr = character(c[0], 100);
            Equip stuck = wearSecondary(chr, c[1]);
            stuck.setOptions(new ArrayList<>(potentials));

            JobAdvanceGearModule.repairSecondary(chr);

            assertEquals("repaired job " + c[0] + " from " + c[1], c[2], wornSecondary(chr));
            Equip repaired = (Equip) chr.getEquippedItemByBodyPart(BodyPart.Shield);
            assertEquals("potentials carried over", potentials, repaired.getOptions());
            assertEquals("old locked piece removed", 0, owned(chr, c[1]));
        }
    }

    @Test
    public void advancementAndRepairNeverOverwriteSpecialOrHigherSecondaries() {
        int[][] cases = {
                {JobEnum.KAISER_4.getJobId(), KAISER_PNO},
                {JobEnum.ANGELIC_BUSTER_4.getJobId(), AB_FROZEN},
                {JobEnum.XENON_4.getJobId(), XENON_PNO},
                {JobEnum.KAISER_2.getJobId(), KAISER_TIERS[3][0]},
        };
        for (int[] c : cases) {
            Char chr = character(c[0], 140);
            Equip kept = wearSecondary(chr, c[1]);

            JobAdvanceGearModule.upgradeSecondaryOnAdvance(chr);
            JobAdvanceGearModule.repairSecondary(chr);

            assertSame("secondary " + c[1] + " stays untouched", kept, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        }
    }

    @Test
    public void theRightTierIsLeftOnAndABeginnerIsNeverUpgraded() {
        int[][] cases = {
                {JobEnum.ANGELIC_BUSTER_1.getJobId(), AB_TIERS[0][0]},
                {JobEnum.XENON_2.getJobId(), XENON_TIERS[1][0]},
                {JobEnum.ANGELIC_BUSTER.getJobId(), AB_TUTORIAL_RING},
                {JobEnum.XENON.getJobId(), Xenon.DUAL_CORE_CONTROLLER},
        };
        for (int[] c : cases) {
            Char chr = character(c[0], 30);
            Equip kept = wearSecondary(chr, c[1]);

            JobAdvanceGearModule.repairSecondary(chr);

            assertSame("job " + c[0] + " keeps " + c[1], kept, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        }
    }

    private static int abWanted(JobEnum job, int worn) {
        return JobAdvanceGearModule.secondaryToWear(character(job.getJobId(), 100), worn, true);
    }

    @Test
    public void firstJobKeepsThePinkRing() {
        assertEquals(0, abWanted(JobEnum.ANGELIC_BUSTER_1, AngelicBuster.PINK_SOUL_RING));
    }

    @Test
    public void pinkRingBecomesTheRingOfTheJobsTier() {
        assertEquals(AB_TIERS[1][0], abWanted(JobEnum.ANGELIC_BUSTER_2, AngelicBuster.PINK_SOUL_RING));
        assertEquals(AB_TIERS[2][0], abWanted(JobEnum.ANGELIC_BUSTER_3, AngelicBuster.PINK_SOUL_RING));
        assertEquals(AB_TIERS[3][0], abWanted(JobEnum.ANGELIC_BUSTER_4, AngelicBuster.PINK_SOUL_RING));
    }

    @Test
    public void aLowerTierRingCatchesUp() {
        assertEquals(AB_TIERS[3][0], abWanted(JobEnum.ANGELIC_BUSTER_4, AB_TIERS[1][0]));
        assertEquals(AB_TIERS[3][0], abWanted(JobEnum.ANGELIC_BUSTER_4, AB_TIERS[2][0]));
        assertEquals(AB_TIERS[2][0], abWanted(JobEnum.ANGELIC_BUSTER_3, AB_TIERS[1][0]));
    }

    @Test
    public void theRightOrAHigherRingStays() {
        assertEquals(0, abWanted(JobEnum.ANGELIC_BUSTER_4, AB_TIERS[3][0]));
        assertEquals(0, abWanted(JobEnum.ANGELIC_BUSTER_2, AB_TIERS[1][0]));
        assertEquals(0, abWanted(JobEnum.ANGELIC_BUSTER_2, AB_TIERS[3][0]));
    }

    @Test
    public void anotherSecondaryIsNeverTouched() {
        assertEquals(0, abWanted(JobEnum.ANGELIC_BUSTER_4, OTHER_CLASS_SECONDARY));
        assertEquals(0, abWanted(JobEnum.ANGELIC_BUSTER_1, 0));
    }

    @Test
    public void otherClassesAreNeverTouched() {
        assertEquals(0, abWanted(JobEnum.HERO, AngelicBuster.PINK_SOUL_RING));
    }

    @Test
    public void giveNewSecondaryIsIdempotentWhenAlreadyWearingTarget() {
        Char chr = character(JobEnum.ANGELIC_BUSTER_2.getJobId(), 30);
        Equip ring = wearSecondary(chr, AB_TIERS[1][0]);

        chr.giveNewSecondary(AB_TIERS[1][0]);

        assertSame("identical secondary is not replaced", ring, chr.getEquippedItemByBodyPart(BodyPart.Shield));
    }

    @Test
    public void missingSecondaryCheckEquipsCarriedUnchangeableKaiserAndXenonSecondaryAndUpgradesIt() {
        Char kaiser = character(JobEnum.KAISER_4.getJobId(), 100);
        kaiser.getEquipInventory().addItem(ItemData.getEquipDeepCopy(Kaiser.NOVAS_ESSENCE, false));
        JobStarterKit.giveMissingSecondary(kaiser);
        assertEquals(KAISER_TIERS[3][0], wornSecondary(kaiser));
        assertEquals(0, owned(kaiser, Kaiser.NOVAS_ESSENCE));

        Char xenon = character(JobEnum.XENON_4.getJobId(), 100);
        xenon.getEquipInventory().addItem(ItemData.getEquipDeepCopy(XENON_TIERS[0][0], false));
        JobStarterKit.giveMissingSecondary(xenon);
        assertEquals(XENON_TIERS[3][0], wornSecondary(xenon));
        assertEquals(0, owned(xenon, XENON_TIERS[0][0]));

        Char ab = character(JobEnum.ANGELIC_BUSTER_4.getJobId(), 100);
        ab.getEquipInventory().addItem(ItemData.getEquipDeepCopy(AngelicBuster.PINK_SOUL_RING, false));
        JobStarterKit.giveMissingSecondary(ab);
        assertEquals(AB_TIERS[3][0], wornSecondary(ab));
        assertEquals(0, owned(ab, AngelicBuster.PINK_SOUL_RING));
    }

    @Test
    public void scriptedJobAdvanceUpgradesKaiserAngelicBusterAndXenonSecondaries() {
        int[][] cases = {
                {JobEnum.KAISER_1.getJobId(), JobEnum.KAISER_2.getJobId(), KAISER_TIERS[0][0], KAISER_TIERS[1][0]},
                {JobEnum.ANGELIC_BUSTER_2.getJobId(), JobEnum.ANGELIC_BUSTER_3.getJobId(), AB_TIERS[1][0], AB_TIERS[2][0]},
                {JobEnum.XENON_3.getJobId(), JobEnum.XENON_4.getJobId(), XENON_TIERS[2][0], XENON_TIERS[3][0]},
        };
        for (int[] c : cases) {
            Char base = character(c[0], 100);
            Char chr = new Char() {
                @Override public int advanceJob(int id) {
                    getAvatarData().getCharacterStat().setJob(id);
                    return 0;
                }
            };
            chr.setAvatarData(base.getAvatarData());
            chr.setQuestManager(base.getQuestManager());
            chr.getInventories().forEach(inv -> inv.setChr(chr));
            chr.setAccount(base.getAccount());
            chr.setField(base.getField());
            chr.setPosition(base.getPosition());
            chr.setSkills(ConcurrentHashMap.newKeySet());
            wearSecondary(chr, c[2]);

            chr.getScriptManager().advanceJob(c[1]);

            assertEquals("scripted advance to " + c[1] + " upgrades secondary", c[3], wornSecondary(chr));
            assertEquals("old secondary removed", 0, owned(chr, c[2]));
        }
    }
}
