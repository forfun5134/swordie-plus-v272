package net.swordie.ms.scripts;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;
import org.python.core.PyObject;
import org.python.util.PythonInterpreter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Every Level 140 Empress weapon in resources/Eqp.txt can be picked from Piece of Ruin, and every class's final job
 * is offered first an Empress weapon of a type its own skills require.
 */
public class PieceOfRuinWeaponsTest {

    private static final Path SCRIPT = Path.of("scripts", "item", "consume_2434588.py");
    private static final Pattern EMPRESS = Pattern.compile(
            "^(1[2-5]\\d{5}) - (?:Lionheart|Dragon Tail|Falcon Wing|Raven Horn|Shark Tooth) (?!Special)\\S.*$");
    private static final Pattern MASTER = Pattern.compile("\\{\"ItemID\": (\\d+)\\}");
    private static final Pattern SKILL_WEAPON = Pattern.compile("name=\"weapon\" value=\"(\\d+)\"");
    private static final int EXPECTED_WEAPONS = 43;
    private static final int FINAL_JOB_LEVEL = 4;
    private static final int DUAL_BLADE_FINAL_JOB_LEVEL = 6;
    private static final int FINAL_JOBS = 55;

    @Rule public StandInDatabase db = new StandInDatabase();

    private static Set<Integer> masterList() throws IOException {
        String text = Files.readString(SCRIPT);
        text = text.substring(text.indexOf("masterList = ["), text.indexOf("]", text.indexOf("masterList = [")));
        Set<Integer> ids = new TreeSet<>();
        Matcher m = MASTER.matcher(text);
        while (m.find()) {
            ids.add(Integer.parseInt(m.group(1)));
        }
        return ids;
    }

    /** @return the weapons the script recommends first to a character of the given job */
    private static List<Integer> recommended(int job) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(job);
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
            py.set("parentID", 2434588);
            py.execfile(SCRIPT.toString());
            List<Integer> res = new ArrayList<>();
            for (PyObject id : py.get("recList").asIterable()) {
                res.add(id.asInt());
                assertTrue(job + ": " + id + " is not in the first menu",
                        py.eval("sm.first").toString().contains("#i" + id.asInt() + "#"));
            }
            return res;
        }
    }

    private static void assertOffered(JobEnum job, int empressWeapon) {
        GameDataAssume.dats();
        List<Integer> offered = recommended(job.getJobId());
        assertTrue(job + " is not offered " + empressWeapon + " first: " + offered, offered.contains(empressWeapon));
    }

    @Test
    public void everyEmpressWeaponIsOffered() throws IOException {
        Set<Integer> expected = new TreeSet<>();
        for (String line : Files.readAllLines(Path.of("resources", "Eqp.txt"))) {
            Matcher m = EMPRESS.matcher(line);
            if (m.matches()) {
                expected.add(Integer.parseInt(m.group(1)));
            }
        }
        assertEquals(EXPECTED_WEAPONS, expected.size());
        Set<Integer> missing = new TreeSet<>(expected);
        missing.removeAll(masterList());
        assertTrue("not in masterList: " + missing, missing.isEmpty());
    }

    @Test
    public void renGetsTheDreamSword() {
        assertOffered(JobEnum.REN_4, 1215017);
    }

    @Test
    public void khaliGetsTheChakram() {
        assertOffered(JobEnum.KHALI_4, 1404015);
    }

    @Test
    public void lynnGetsTheMemorialStaff() {
        assertOffered(JobEnum.LYNN_4, 1252014);
    }

    @Test
    public void moXuanGetsTheMartialBrace() {
        assertOffered(JobEnum.MO_XUAN_4, 1403015);
    }

    @Test
    public void erelLightGetsTheGram() {
        assertOffered(JobEnum.EREL_LIGHT_4, 1433017);
    }

    @Test
    public void siaAstelleGetsTheCelestialLight() {
        assertOffered(JobEnum.SIA_ASTELLE_4, 1253015);
    }

    @Test
    public void letheGetsTheDecree() {
        assertOffered(JobEnum.LETHE_4, 1216017);
    }

    @Test
    public void kannaGetsBothFans() {
        GameDataAssume.dats();
        List<Integer> offered = recommended(JobEnum.KANNA_4.getJobId());
        assertTrue(offered.toString(), offered.contains(1254021) && offered.contains(1552015));
    }

    @Test
    public void everyFourthJobHasItsWeaponFirst() throws IOException {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Set<Integer> master = masterList();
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
            List<Integer> offered = recommended(id);
            assertTrue(master.containsAll(offered));
            boolean fits = offered.stream().map(EquipDropFilter::getWeaponType)
                    .anyMatch(t -> t != null && types.contains(t.getVal()));
            if (!fits) {
                wrong.add(job + "=" + id + " needs " + types + ", offered " + offered);
            }
        }
        assertEquals("final jobs checked", FINAL_JOBS, checked);
        assertTrue("final jobs offered no weapon their skills use: " + wrong, wrong.isEmpty());
    }
}
