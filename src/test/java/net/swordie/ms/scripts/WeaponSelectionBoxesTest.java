package net.swordie.ms.scripts;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.client.character.items.SetBoxes;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.python.core.PyObject;
import org.python.util.PythonInterpreter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Every weapon selection box offers every class's final job (Zero and Pink Bean aside) a weapon of the box's set that
 * its own skills use (v272 Skill.wz weapon nodes): the scripted ones (Pieces of Destruction and Ruin, the AbsoLab and
 * Arcane Umbra Weapon Boxes) first in their menu, the item-set-boxes.tsv ones as what they give or offer.
 */
public class WeaponSelectionBoxesTest {

    private static final Pattern SKILL_WEAPON = Pattern.compile("name=\"weapon\" value=\"(\\d+)\"");
    private static final int FINAL_JOB_LEVEL = 4;
    private static final int DUAL_BLADE_FINAL_JOB_LEVEL = 6;
    private static final int FINAL_JOBS = 55;
    private static final int FAFNIR_LEVEL = 150;
    private static final int ABSOLAB_LEVEL = 160;
    private static final int ARCANE_UMBRA_LEVEL = 200;
    private static final int EMPRESS_LEVEL = 140;

    private static final int PIECE_OF_DESTRUCTION = 2434587;
    private static final int PIECE_OF_RUIN = 2434588;
    private static final int ABSOLAB_WEAPON_BOX = 2633912;
    private static final int ARCANE_UMBRA_WEAPON_BOX = 2633914;
    private static final int ABSOLAB_WEAPON_BOX_17_STAR = 2630291;
    private static final int ARCANE_UMBRA_WEAPON_BOX_15_STAR = 2631235;
    private static final int FAFNIR_WEAPON_SET_BOX = 2634981;

    private static final int LETHE_FAFNIR_EDICT = 1216019;
    private static final int LETHE_ABSOLAB_TREATISE = 1216021;

    @Rule public StandInDatabase db = new StandInDatabase();

    @Before
    public void loadItemNames() {
        GameDataAssume.dats();
        // other tests leave a few stand-in names behind, so look for a weapon's name, not for any name
        if (!StringData.getItemStrings().containsKey(LETHE_ABSOLAB_TREATISE)) {
            StringData.loadItemStrings();
        }
        org.junit.Assume.assumeTrue("the item names (strings/items.dat) aren't in this dat set",
                StringData.getItemStrings().containsKey(LETHE_ABSOLAB_TREATISE));
    }

    /** single = the box gives the one weapon it picks for the class (that one needs to be usable, not skill-matched) */
    private record Box(String name, int level, boolean single, Function<Char, List<Integer>> offered) {
    }

    private static Map<Integer, Box> boxes() {
        Map<Integer, Box> boxes = new LinkedHashMap<>();
        boxes.put(PIECE_OF_DESTRUCTION, new Box("Piece of Destruction", FAFNIR_LEVEL, false,
                chr -> scriptOffers(chr, PIECE_OF_DESTRUCTION)));
        boxes.put(PIECE_OF_RUIN, new Box("Piece of Ruin", EMPRESS_LEVEL, false, chr -> scriptOffers(chr, PIECE_OF_RUIN)));
        boxes.put(ABSOLAB_WEAPON_BOX, new Box("AbsoLab Weapon Box (choice)", ABSOLAB_LEVEL, false,
                chr -> scriptOffers(chr, ABSOLAB_WEAPON_BOX)));
        boxes.put(ARCANE_UMBRA_WEAPON_BOX, new Box("Arcane Umbra Weapon Box (choice)", ARCANE_UMBRA_LEVEL, false,
                chr -> scriptOffers(chr, ARCANE_UMBRA_WEAPON_BOX)));
        for (int id : new int[]{ABSOLAB_WEAPON_BOX_17_STAR, ARCANE_UMBRA_WEAPON_BOX_15_STAR, FAFNIR_WEAPON_SET_BOX}) {
            var setBox = SetBoxes.get(id);
            int level = id == ABSOLAB_WEAPON_BOX_17_STAR ? ABSOLAB_LEVEL
                    : id == ARCANE_UMBRA_WEAPON_BOX_15_STAR ? ARCANE_UMBRA_LEVEL : FAFNIR_LEVEL;
            boxes.put(id, new Box(setBox.name(), level, !setBox.isChoice(), chr -> SetBoxes.candidates(chr, setBox)));
        }
        return boxes;
    }

    /** @return the weapons a box script puts in its first menu */
    private static List<Integer> scriptOffers(Char chr, int boxId) {
        try (var py = new PythonInterpreter()) {
            py.exec("class Menus:\n"
                    + "    def __init__(self):\n"
                    + "        self.first = None\n"
                    + "    def join(self, parts): return ''.join(parts)\n"
                    + "    def formatInlineItem(self, item): return '#i%d#' % item\n"
                    + "    def sendNext(self, text):\n"
                    + "        if self.first is None: self.first = text\n"
                    + "        return 0\n"
                    + "    def selectionString(self, fmt, items): return ''\n"
                    + "    def hasItem(self, item, count): return False\n"
                    + "    def __getattr__(self, name):\n"
                    + "        return lambda *args: None\n"
                    + "sm = Menus()\n");
            py.set("chr", chr);
            py.set("parentID", boxId);
            py.execfile(Path.of("scripts", "item", "consume_" + boxId + ".py").toString());
            List<Integer> res = new ArrayList<>();
            for (PyObject id : py.get("recList").asIterable()) {
                assertTrue(boxId + ": " + id + " is not in the first menu",
                        py.eval("sm.first").toString().contains("#i" + id.asInt() + "#"));
                assertTrue(boxId + ": " + id + " is recommended but no weapon", ItemConstants.isEquip(id.asInt()));
                res.add(id.asInt());
            }
            return res;
        }
    }

    private static Char player(int job) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    @Test
    public void everyFinalJobGetsAWeaponItsSkillsUseFromEveryBox() throws IOException {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Map<Integer, Box> boxes = boxes();
        Set<String> wrong = new TreeSet<>();
        int checked = 0;
        for (JobEnum job : JobEnum.values()) {
            int id = job.getJobId();
            int finalLevel = JobConstants.isDualBlade(id) ? DUAL_BLADE_FINAL_JOB_LEVEL : FINAL_JOB_LEVEL;
            if (JobConstants.isBeginnerJob(id) || JobConstants.getJobLevel(id) != finalLevel
                    || JobConstants.isZero(id) || JobConstants.isPinkBean(id)) {
                continue;
            }
            Path skills = Path.of(ServerConstants.WZ_DIR, "Skill.wz", id + ".img.xml");
            if (!Files.isRegularFile(skills)) {
                continue;
            }
            Set<Integer> types = new TreeSet<>();
            Matcher m = SKILL_WEAPON.matcher(Files.readString(skills));
            while (m.find()) {
                types.add(Integer.parseInt(m.group(1)));
            }
            if (types.isEmpty()) {
                continue;
            }
            checked++;
            for (Box box : boxes.values()) {
                Char chr = player(id);
                List<Integer> offered = box.offered().apply(chr);
                boolean fits = box.single()
                        ? offered.size() == 1 && ItemData.getEquipInfoById(offered.get(0)).getrLevel() == box.level()
                                && EquipDropFilter.isUsableBy(offered.get(0), chr)
                        : offered.stream()
                                .filter(w -> ItemData.getEquipInfoById(w).getrLevel() == box.level())
                                .map(EquipDropFilter::getWeaponType)
                                .anyMatch(t -> t != null && types.contains(t.getVal()));
                if (!fits) {
                    wrong.add(box.name() + ": " + job + "=" + id + " needs " + types + ", offered " + offered);
                }
            }
        }
        assertEquals("final jobs checked", FINAL_JOBS, checked);
        assertTrue("classes offered no weapon of the set their skills use: " + wrong, wrong.isEmpty());
    }

    @Test
    public void letheIsOfferedTheFafnirEdictAndTheAbsoLabTreatise() {
        GameDataAssume.dats();
        assertTrue(scriptOffers(player(JobEnum.LETHE_4.getJobId()), PIECE_OF_DESTRUCTION).contains(LETHE_FAFNIR_EDICT));
        assertTrue(scriptOffers(player(JobEnum.LETHE_4.getJobId()), ABSOLAB_WEAPON_BOX)
                .contains(LETHE_ABSOLAB_TREATISE));
    }

    @Test
    public void aSetListsOnePlainWeaponPerKind() {
        GameDataAssume.dats();
        List<Integer> absoLab = SetBoxes.setWeapons("AbsoLab");
        assertTrue(absoLab.contains(LETHE_ABSOLAB_TREATISE));
        for (int id : absoLab) {
            assertTrue(id + " is time-limited", !ItemData.getEquipInfoById(id).isTimeLimited());
            assertEquals(id + " level", ABSOLAB_LEVEL, ItemData.getEquipInfoById(id).getrLevel());
        }
        assertEquals("one per kind", absoLab.size(), absoLab.stream()
                .map(id -> id / 1000 + "/" + ItemData.getEquipInfoById(id).getrJob()).distinct().count());
    }
}
