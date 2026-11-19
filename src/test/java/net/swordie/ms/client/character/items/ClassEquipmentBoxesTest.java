package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.WeaponType;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ClassEquipmentBoxesTest {
    private static final int LV30_BOX = 2435742;
    private static final int STEEL_POLEARM = 1442080;
    private static final int SCIMITAR = 1402002;
    private static final int LARIMAR_MEMORIAL_STAFF = 1252002;
    private static final int PEARL_MAPLE_WAND = 1372180;
    private static final int RIDGE_CUTTER = 1242002;
    private static final int BROWN_DORONESS_ROBE = 1051003;
    private static final int RED_HWARANG_SHIRT = 1040021;
    private static final int DARK_BROWN_STEALER = 1040057;
    private static final int MALE = 0;
    private static final int FEMALE = 1;
    /** The armor sets' required jobs, in the table's set order (Item.wz reqJob: warrior, magician, bowman, thief, pirate). */
    private static final int[] SET_REQ_JOBS = {1, 1, 2, 2, 4, 4, 8, 8, 16};
    private static final Set<String> EXPLORER_FINAL_JOBS = Set.of("HERO", "PALADIN", "DARK_KNIGHT", "FP_ARCHMAGE",
            "IL_ARCHMAGE", "BISHOP", "BOWMASTER", "MARKSMAN", "NIGHT_LORD", "SHADOWER", "BLADE_MASTER", "BUCCANEER",
            "CORSAIR", "CANNON_MASTER");

    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();

    @Before
    public void seed() {
        int set = 0;
        for (DataTable.Row r : DataTable.read("class-equipment-boxes").rows()) {
            boolean armor = r.str("part").trim().equals("armor");
            for (int id : r.ints("items")) {
                saved.putIfAbsent(id, ItemData.getEquips().get(id));
                var info = new EquipItemInfo();
                info.setItemId(id);
                info.setrLevel((short) 30);
                info.setrJob((short) (armor ? SET_REQ_JOBS[set] : 0));
                ItemData.getEquips().put(id, info);
            }
            if (armor) {
                set++;
            }
        }
    }

    @After
    public void restore() {
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    private static Char chr(JobEnum job, int gender, WeaponType held) {
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(chr.getJob()).thenReturn((short) job.getJobId());
        when(chr.getAvatarData().getCharacterStat().getGender()).thenReturn(gender);
        when(chr.getWeaponType()).thenReturn(held);
        when(chr.getQuestManager()).thenReturn(new QuestManager(chr));
        return chr;
    }

    private static List<Integer> weapons(List<Integer> items) {
        return items.stream().filter(ItemConstants::isWeapon).toList();
    }

    @Test
    public void aDarkKnightGetsThePolearmAndTheWarriorSet() {
        List<Integer> items = ClassEquipmentBoxes.contents(chr(JobEnum.DARK_KNIGHT, MALE, null), LV30_BOX);
        assertEquals(List.of(STEEL_POLEARM), weapons(items));
        assertTrue(items.contains(RED_HWARANG_SHIRT));
        assertEquals(6, items.size());
    }

    @Test
    public void theWeaponTypeHeldComesFirst() {
        List<Integer> items = ClassEquipmentBoxes.contents(chr(JobEnum.HERO, MALE, WeaponType.TwoHandedSword), LV30_BOX);
        assertEquals(List.of(SCIMITAR), weapons(items));
    }

    @Test
    public void lynnGetsAScepterAndTheMagicianSetForHerGender() {
        List<Integer> items = ClassEquipmentBoxes.contents(chr(JobEnum.LYNN_4, FEMALE, null), LV30_BOX);
        assertEquals(List.of(LARIMAR_MEMORIAL_STAFF), weapons(items));
        assertTrue(items.contains(BROWN_DORONESS_ROBE));
    }

    @Test
    public void laraGetsAWand() {
        assertEquals(List.of(PEARL_MAPLE_WAND),
                weapons(ClassEquipmentBoxes.contents(chr(JobEnum.LARA_4, FEMALE, null), LV30_BOX)));
    }

    @Test
    public void xenonGetsItsEnergySwordAndOneArmorSet() {
        List<Integer> items = ClassEquipmentBoxes.contents(chr(JobEnum.XENON_4, MALE, null), LV30_BOX);
        assertEquals(List.of(RIDGE_CUTTER), weapons(items));
        assertTrue(items.contains(DARK_BROWN_STEALER));
        assertEquals(6, items.size());
    }

    @Test
    public void zeroKeepsItsOwnWeaponsAndGetsTheArmorOnly() {
        List<Integer> items = ClassEquipmentBoxes.contents(chr(JobEnum.ZERO_4, MALE, WeaponType.LongSword), LV30_BOX);
        assertTrue(weapons(items).isEmpty());
        assertEquals(5, items.size());
    }

    @Test
    public void everyOtherClassGetsAWeaponAndAWholeSet() {
        for (JobEnum job : JobEnum.values()) {
            boolean last = job.name().endsWith("_4") || EXPLORER_FINAL_JOBS.contains(job.name());
            if (!last || job == JobEnum.ZERO_4 || job.name().startsWith("PINK_BEAN")) {
                continue;
            }
            for (int gender : new int[]{MALE, FEMALE}) {
                List<Integer> items = ClassEquipmentBoxes.contents(chr(job, gender, null), LV30_BOX);
                assertEquals(job + " weapon", 1, weapons(items).size());
                assertTrue(job + " armor", items.size() >= 5);
            }
        }
    }

    @Test
    public void anotherBoxGivesNothing() {
        assertFalse(ClassEquipmentBoxes.contents(chr(JobEnum.HERO, MALE, null), 2433956).iterator().hasNext());
    }
}
