package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.events.BurningEventEnrollment.Candidate;
import net.swordie.ms.client.character.events.ItemBurningProfile.ClassProfile;
import net.swordie.ms.client.character.events.ItemBurningProfile.EquipState;
import net.swordie.ms.client.character.events.ItemBurningProfile.Stat;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.BurningEventTestProfile;
import net.swordie.ms.world.events.Track;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

import static net.swordie.ms.world.events.BurningEventTestProfile.*;
import static org.junit.Assert.*;

/**
 * Item Burning Plus from the rule profile alone (no database, no game data): who may join, which body parts the box
 * fills, what every stage sets on each piece, and that the shipped profile keeps the track closed.
 */
public class ItemBurningEquipmentTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int HERO = JobEnum.HERO.getJobId();
    private static final int ZERO = JobEnum.ZERO.getJobId();
    private static final int WARRIOR_GROUP = HERO / 100;
    private static final int MAGICIAN_GROUP = 2;
    private static final int HAT = 1;
    private static final int WEAPON = ItemBurningProfile.WEAPON_SLOT;
    private static final IntPredicate PREREQUISITE_DONE = q -> q == ITEM_PREREQUISITE_QUEST;
    private static final IntPredicate NO_QUESTS = q -> false;

    private BurningEventData profile;
    private ItemBurningProfile items;

    @Before
    public void setUp() throws Exception {
        profile = BurningEventTestProfile.writeForItem(folder.newFolder("item").toPath());
        items = ItemBurningProfile.of(profile);
    }

    private String blocker(int level, int job, int legacyType, IntPredicate quests) {
        return blocker(level, job, legacyType, quests, CreationEvidence.NEW);
    }

    private String blocker(int level, int job, int legacyType, IntPredicate quests, CreationEvidence evidence) {
        return BurningEventEnrollment.blocker(Track.ITEM_BURNING_PLUS, new Candidate(level, job,
                legacyType != BurningModule.TYPE_NONE, true, quests, evidence), profile);
    }

    @Test
    public void itemBurningNeedsANewCharacterLevel200AndItsQuests() {
        assertNotNull(blocker(199, HERO, BurningModule.TYPE_NONE, PREREQUISITE_DONE));
        assertNotNull(blocker(250, HERO, BurningModule.TYPE_NONE, NO_QUESTS));
        assertNotNull("made before the run", blocker(250, HERO, BurningModule.TYPE_NONE, PREREQUISITE_DONE,
                CreationEvidence.EXISTING));
        assertNotNull("no creation record", blocker(250, HERO, BurningModule.TYPE_NONE, PREREQUISITE_DONE,
                CreationEvidence.UNKNOWN));
        // a reborn character in another burn: that doesn't matter here
        assertNull(blocker(200, HERO, BurningModule.TYPE_HYPER_MAX, PREREQUISITE_DONE));
        assertNotNull("Zero needs its story", blocker(200, ZERO, BurningModule.TYPE_NONE, PREREQUISITE_DONE));
        assertNull(blocker(200, ZERO, BurningModule.TYPE_NONE,
                q -> q == ITEM_PREREQUISITE_QUEST || q == ZERO_PREREQUISITE_QUEST));
        assertNotNull("Hyper still needs Zero's story", BurningEventEnrollment.blocker(Track.HYPER_MAX,
                new Candidate(200, ZERO, false, false, PREREQUISITE_DONE, CreationEvidence.EXISTING), profile));
    }

    @Test
    public void theBoxFillsEightBodyPartsAndZeroGetsSevenAndKeepsItsWeapons() {
        assertEquals(ITEM_BOX, items.box());
        assertEquals(List.of(9, 1, 5, 8, 7, 6, 51, WEAPON), items.issuedSlots(false));
        assertEquals(List.of(9, 1, 5, 8, 7, 6, 51), items.issuedSlots(true));
        assertEquals(List.of(WEAPON), List.copyOf(items.zeroOverlay()));
        assertEquals(List.of(1015, 1016, 1017, 1018, 1019), items.sets());
        assertEquals(ITEM_STAGES, items.stages());
    }

    @Test
    public void theIssuedStateDiffersByWorldTypeAndClass() {
        EquipState heroic = items.state(0, true, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, HAT);
        assertEquals(Integer.valueOf(ISSUED_STARS), heroic.starForce());
        assertEquals(List.of(30041, 30041, 20041), ItemBurningProfile.list(heroic.potential()));
        assertNull(heroic.bonusPotential());
        assertEquals(Map.of(Stat.STR, HEROIC_STR, Stat.ATT, 5), heroic.bonusStats());
        assertTrue(heroic.scrollStats().isEmpty());

        EquipState interactive = items.state(0, false, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, HAT);
        assertEquals(Map.of(Stat.STR, INTERACTIVE_STR, Stat.ATT, 6), interactive.bonusStats());

        EquipState magician = items.state(0, true, MAGICIAN_SET, ClassProfile.INT, MAGICIAN_GROUP, HAT);
        assertEquals(Map.of(Stat.STR, HEROIC_STR, Stat.ATT, 5, Stat.INT, MAGICIAN_INT), magician.bonusStats());

        EquipState weapon = items.state(0, true, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, WEAPON);
        assertNull("the issued potential is the armor's", weapon.potential());
        assertEquals(Integer.valueOf(ISSUED_STARS), weapon.starForce());
    }

    @Test
    public void aStageKeepsEveryEarlierStageAndReplacesWhatItSets() {
        EquipState armor2 = items.state(2, false, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, HAT);
        assertEquals(Integer.valueOf(WEAPON_STARS_AT_2), armor2.starForce());
        assertEquals(Map.of(Stat.STR, INTERACTIVE_STAGE_1_SCROLL_STR), armor2.scrollStats());
        assertNull(armor2.bonusPotential());

        EquipState weapon2 = items.state(2, true, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, WEAPON);
        assertEquals(List.of(20041, 20041, 20041), ItemBurningProfile.list(weapon2.bonusPotential()));
        assertTrue("Interactive scroll stats stay out of Heroic", weapon2.scrollStats().isEmpty());

        EquipState armor8 = items.state(ITEM_STAGES, false, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, HAT);
        EquipState weapon8 = items.state(ITEM_STAGES, false, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, WEAPON);
        assertEquals(Integer.valueOf(ISSUED_STARS + ITEM_STAGES), armor8.starForce());
        assertEquals("later stages raise only the armor", Integer.valueOf(WEAPON_STARS_AT_2), weapon8.starForce());
        assertEquals(Map.of(Stat.STR, INTERACTIVE_STAGE_1_SCROLL_STR), armor8.scrollStats());
        assertThrows(IllegalArgumentException.class, () -> items.state(ITEM_STAGES + 1, true, WARRIOR_SET,
                ClassProfile.STR, WARRIOR_GROUP, HAT));
    }

    /** @return a fresh test profile with one more equipment row */
    private BurningEventData withRow(String row) throws Exception {
        Path dir = folder.newFolder().toPath();
        BurningEventTestProfile.writeForItem(dir);
        Path file = dir.resolve(BurningEventData.PROFILE_ID + "-equipment.tsv");
        Files.writeString(file, Files.readString(file) + row + "\n", StandardCharsets.UTF_8);
        return BurningEventData.read(dir, BurningEventData.PROFILE_ID);
    }

    @Test
    public void aRowNothingCanApplyKeepsTheTrackFromRunning() throws Exception {
        for (String bad : List.of("1\tREGULAR\tALL\tALL\tSCROLL_VALUE\t5\tRESOLVED\tI-20",
                "1\tREGULAR\tALL\tALL\tSCROLL_STATS\tBOSS:5\tRESOLVED\tI-20",
                "1\tREGULAR\tALL\tALL\tPOTENTIAL\t30041,30041\tRESOLVED\tI-20",
                "9\tREGULAR\tALL\tALL\tSTAR_FORCE\t23\tRESOLVED\tI-27",
                "1\tSOMEWHERE\tALL\tALL\tSTAR_FORCE\t16\tRESOLVED\tI-20",
                "1\tREGULAR\tALL\tALL\tSTAR_FORCE\t-\tRESOLVED\tI-20")) {
            BurningEventData data = withRow(bad);
            assertTrue(bad, data.available(Track.ITEM_BURNING_PLUS));
            assertThrows(bad, IllegalStateException.class, () -> ItemBurningProfile.of(data));
        }
    }

    @Test
    public void anUnresolvedEquipmentRowClosesTheTrack() throws Exception {
        BurningEventData data = withRow("1\tREGULAR\tALL\tALL\tBONUS_STATS\t-\tPARTIAL\tI-20");
        assertFalse(data.available(Track.ITEM_BURNING_PLUS));
        assertThrows(IllegalStateException.class, () -> ItemBurningProfile.of(data));
    }

    @Test
    public void theShippedProfileOpensItemBurningWithItsCrests() {
        BurningEventData shipped = BurningEventData.load();
        assertEquals(List.of(), shipped.blockers(Track.ITEM_BURNING_PLUS));
        assertTrue(shipped.available(Track.ITEM_BURNING_PLUS));
        assertEquals(8, ItemBurningProfile.of(shipped).stages());
    }

    private static final int SHOULDER = 51;
    private static final int GLOVES = 8;

    /** @return the shipped profile with its two open rows closed for the test (the box resolved, one crest row) */
    private ItemBurningProfile shippedOpened() throws Exception {
        Path dir = folder.newFolder("shipped").toPath();
        for (String table : List.of("rules", "rewards", "tera", "stages", "equipment")) {
            String name = BurningEventData.PROFILE_ID + "-" + table + ".tsv";
            String text = Files.readString(BurningEventData.DIR.resolve(name), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve(name), text.replace("\tAMBIGUOUS\tI-10", "\tRESOLVED\tI-10"),
                    StandardCharsets.UTF_8);
        }
        Files.writeString(dir.resolve(BurningEventData.PROFILE_ID + "-crests.tsv"),
                "boss\tdifficulty\tcrest\tstatus\tmanifest\nZakum\tChaos\t1\tRESOLVED\tI-40\n", StandardCharsets.UTF_8);
        return ItemBurningProfile.of(BurningEventData.read(dir, BurningEventData.PROFILE_ID));
    }

    private static Map<Stat, Integer> stats(Object... kv) {
        Map<Stat, Integer> res = new EnumMap<>(Stat.class);
        for (int i = 0; i < kv.length; i += 2) {
            res.put((Stat) kv[i], (Integer) kv[i + 1]);
        }
        return res;
    }

    @Test
    public void theShippedPresetsGiveTheOwnersNumbers() throws Exception {
        ItemBurningProfile shipped = shippedOpened();
        // a Magician's Lv150 hat with its first improved flames (a GMS screenshot: INT +48, LUK +16, MATT +4,
        // All Stats +4%), no scrolls or bonus potential in a Heroic world
        EquipState hat = shipped.state(1, true, MAGICIAN_SET, ClassProfile.INT, MAGICIAN_GROUP, HAT);
        assertEquals(stats(Stat.INT, 48, Stat.LUK, 16, Stat.MATT, 4, Stat.ALL_STAT, 4), hat.bonusStats());
        assertTrue(hat.scrollStats().isEmpty());
        assertNull(hat.bonusPotential());
        assertEquals(List.of(20043, 10043, 10043), ItemBurningProfile.list(hat.potential()));
        // the KMS Ren weapon (base ATT 205): attack flame 46, nine 70% traces ATT +45 and STR +18, Epic potential
        EquipState ren = shipped.state(0, false, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, WEAPON);
        assertEquals(Integer.valueOf(46), ren.weaponFlame().get(205));
        assertEquals(stats(Stat.ATT, 45, Stat.STR, 18), ren.scrollStats());
        assertEquals(stats(Stat.ALL_STAT, 3, Stat.DAMAGE, 3, Stat.BOSS, 6), ren.bonusStats());
        assertEquals(List.of(20291, 10051, 10051), ItemBurningProfile.list(ren.potential()));
        assertEquals(Integer.valueOf(15), ren.starForce());
        // finished: armor 22 stars with two Unique lines of 9% or 10% in Heroic; the weapon 18 stars and Legendary
        EquipState armor8 = shipped.state(ITEM_STAGES, true, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, HAT);
        assertEquals(Integer.valueOf(22), armor8.starForce());
        assertEquals(List.of(30041, 30041, 0), ItemBurningProfile.list(armor8.potential()));
        assertEquals(stats(Stat.STR, 60, Stat.DEX, 20, Stat.ATT, 5, Stat.ALL_STAT, 5), armor8.bonusStats());
        EquipState weapon8 = shipped.state(ITEM_STAGES, true, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, WEAPON);
        assertEquals(Integer.valueOf(18), weapon8.starForce());
        assertEquals(List.of(40603, 30291, 30051), ItemBurningProfile.list(weapon8.potential()));
        // Interactive keeps its own Unique armor lines and adds the bonus potential; the scrolls end at 15%
        EquipState interactive8 = shipped.state(ITEM_STAGES, false, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, HAT);
        assertEquals(List.of(30041, 20041, 0), ItemBurningProfile.list(interactive8.potential()));
        assertEquals(List.of(22041, 12011, 0), ItemBurningProfile.list(interactive8.bonusPotential()));
        assertEquals(stats(Stat.STR, 120, Stat.HP, 2040, Stat.DEF, 180, Stat.ATT, 1), interactive8.scrollStats());
        // the shoulder never gets flames; gloves scroll attack only
        for (int stage = 0; stage <= ITEM_STAGES; stage++) {
            assertTrue(shipped.state(stage, false, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, SHOULDER).bonusStats()
                    .isEmpty());
        }
        assertEquals(stats(Stat.ATT, 16), shipped.state(0, false, WARRIOR_SET, ClassProfile.STR, WARRIOR_GROUP, GLOVES)
                .scrollStats());
    }

    @Test
    public void aStagesPresetReplacesTheEarlierOne() throws Exception {
        ItemBurningProfile shipped = shippedOpened();
        int thiefSet = 1018;
        int xenonGroup = 36;
        EquipState first = shipped.state(0, false, thiefSet, ClassProfile.XENON, xenonGroup, HAT);
        EquipState second = shipped.state(1, false, thiefSet, ClassProfile.XENON, xenonGroup, HAT);
        assertEquals(stats(Stat.LUK, 48, Stat.HP, 840, Stat.DEF, 60, Stat.ATT, 1), first.scrollStats());
        assertEquals("the LUK scrolls are replaced, not kept", stats(Stat.ALL, 36, Stat.HP, 1440, Stat.DEF, 120,
                Stat.ATT, 1), second.scrollStats());
        assertEquals(List.of(20086, 20086, 0), ItemBurningProfile.list(first.potential()));
        EquipState demon = shipped.state(0, false, WARRIOR_SET, ClassProfile.DA, 31, WEAPON);
        assertEquals(stats(Stat.HP, 1440, Stat.DAMAGE, 3, Stat.BOSS, 6), demon.bonusStats());
        assertEquals(stats(Stat.ATT, 45, Stat.HP, 900), demon.scrollStats());
    }
}
