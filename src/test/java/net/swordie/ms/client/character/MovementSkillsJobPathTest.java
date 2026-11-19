package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Every class picked with @job (Auto-Assign on, as for a new character) holds its double jump, upward jump and teleport
 * skills as GMS gives them: the visible Skill.wz skills of the 1st job (and the 2nd job ones at Lv. 30). "id=level" is a
 * level a GMS log shows: Bowman gms-1115-v272-bowmaster 1355 Channel 1 14:12:55.492 (and the Double Jump Lv. 4 shot),
 * Lethe gms-1111-v272-lethe-friend 1928 Channel 1 19:28:34.002, Hayato 1117-evening Challenger World 4 Events
 * 18:14:45.083; the 271.5 grants Aran 2.txt 21:04:10.224, Demon Slayer 2.txt 18:50:37.207, Hoyoung 2.txt 18:59:06.814;
 * fixLevel skills at their Skill.wz fixLevel. "-id" is an invisible part the client casts at the visible skill's level
 * (gms-1115-v272-bowmaster casts 3000010 with no record of it), so the server gives it no record.
 */
public class MovementSkillsJobPathTest {
    private static final int FIRST_JOB_LEVEL = 10;
    private static final int SECOND_JOB_LEVEL = 30;
    private static final int EQUIP_TAB_SLOTS = 24;

    private static final Map<Integer, String> FIRST_JOB = new HashMap<>();
    private static final Map<Integer, String> SECOND_JOB = new HashMap<>();

    static {
        for (int job : new int[]{112, 122, 132}) {
            FIRST_JOB.put(job, "1001008 -1001011");
        }
        for (int job : new int[]{212, 222, 232}) {
            FIRST_JOB.put(job, "2001009 2001011 -2001012");
        }
        FIRST_JOB.put(312, "3001007=4 -3000008 -3000009 -3000010");
        FIRST_JOB.put(322, "3001007=4 -3000008 -3000009 -3000010");
        FIRST_JOB.put(332, "3011005 -3011006 -3011007 -3011008");
        for (int job : new int[]{412, 422, 434}) {
            FIRST_JOB.put(job, "4001014 4001011");
        }
        FIRST_JOB.put(512, "5001010");
        FIRST_JOB.put(522, "5001010");
        FIRST_JOB.put(532, "5011006 5011008");
        FIRST_JOB.put(1112, "11001028=1 -11001029");
        FIRST_JOB.put(1212, "12001028 -12001027");
        FIRST_JOB.put(1312, "13001024=1");
        FIRST_JOB.put(1412, "14001026=1 -14001032");
        FIRST_JOB.put(1512, "");
        FIRST_JOB.put(5112, "51001003 -51001015");
        FIRST_JOB.put(2112, "20001295=1");
        FIRST_JOB.put(2217, "22001011");
        FIRST_JOB.put(2312, "23001002 -23001005");
        FIRST_JOB.put(2412, "24001002");
        FIRST_JOB.put(2512, "25001204 -25001006");
        FIRST_JOB.put(2712, "27001002 -27001008");
        FIRST_JOB.put(3112, "30010110=1");
        FIRST_JOB.put(3122, "30010110=1");
        FIRST_JOB.put(3212, "32001002 -32001018");
        FIRST_JOB.put(3312, "33001002");
        FIRST_JOB.put(3512, "35001006");
        FIRST_JOB.put(3612, "36001001");
        FIRST_JOB.put(3712, "37001003");
        FIRST_JOB.put(6112, "61001002");
        FIRST_JOB.put(6312, "63001006");
        FIRST_JOB.put(6412, "64001003 -64001014");
        FIRST_JOB.put(6512, "65001001");
        FIRST_JOB.put(15112, "151001002");
        FIRST_JOB.put(15212, "152001004 -152001005");
        FIRST_JOB.put(15512, "155001104 -155001009");
        FIRST_JOB.put(15412, "154001001");
        FIRST_JOB.put(16412, "164001003 164001004=1");
        FIRST_JOB.put(16212, "162001001 -162001002");
        FIRST_JOB.put(16112, "161001001");
        FIRST_JOB.put(17512, "175001004 175001005");
        FIRST_JOB.put(17212, "172001002");
        FIRST_JOB.put(18212, "182001004 182001005");
        FIRST_JOB.put(18112, "181001001 -181001002");
        FIRST_JOB.put(19212, "192001004=2 192001005=1");
        FIRST_JOB.put(4112, "41001002=1 -41001003");
        FIRST_JOB.put(4212, "42001002 -42001010");
        FIRST_JOB.put(14212, "142001003 -142001004");

        SECOND_JOB.put(412, "4101016");
        SECOND_JOB.put(422, "4200015=1 -4201016");
        SECOND_JOB.put(434, "4300011=1 -4301010");
        SECOND_JOB.put(512, "5100021=1");
        SECOND_JOB.put(522, "5201011");
        SECOND_JOB.put(2217, "22110019");
        SECOND_JOB.put(17212, "172101005");
    }

    @Rule public StandInDatabase db = new StandInDatabase();

    @Before public void world() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private static Char beginner(int level) {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setPosition(new Position(0, 0));
        var look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        chr.getEquipInventory().setSlots(EQUIP_TAB_SLOTS);
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        var union = new Union();
        union.setPresets(3);
        union.setUnionBoards(new ArrayList<>());
        union.setAccount(chr.getAccount());
        chr.getAccount().setUnion(union);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(0);
        cs.setLevel(level);
        cs.setHp(100);
        cs.setMaxHp(100);
        chr.setJobHandler(JobManager.getJobById((short) 0, chr));
        AutoSkillPointModule.setDefaultOn(chr);
        return chr;
    }

    private static void check(String name, Char chr, String expected) {
        for (String part : expected.split(" ")) {
            if (part.isEmpty()) {
                continue;
            }
            if (part.startsWith("-")) {
                int hidden = Integer.parseInt(part.substring(1));
                assertNull(name + ": hidden part " + hidden + " has a record", chr.getSkill(hidden));
                continue;
            }
            String[] f = part.split("=");
            int id = Integer.parseInt(f[0]);
            Skill skill = chr.getSkill(id);
            assertNotNull(name + ": " + id + " missing", skill);
            if (f.length > 1) {
                assertEquals(name + ": " + id, Integer.parseInt(f[1]), skill.getCurrentLevel());
            }
        }
    }

    private static List<JobPathModule.ClassChoice> choices() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        return JobPathModule.getAllChoices();
    }

    @Test public void everyClassHasItsFirstJobMovementSkills() {
        int checked = 0;
        for (var choice : choices()) {
            String expected = FIRST_JOB.get(choice.getFinalJob());
            assertNotNull(choice.getName() + " (" + choice.getFinalJob() + ") is in the table", expected);
            Char chr = beginner(FIRST_JOB_LEVEL);
            String result = JobPathModule.choosePath(chr, choice.getFinalJob());
            assertTrue(choice.getName() + ": " + result, result.startsWith("You are now"));
            check(choice.getName(), chr, expected);
            checked++;
        }
        assertEquals(FIRST_JOB.size(), checked);
    }

    @Test public void secondJobUpwardJumpsAreHeldAtTheSecondJob() {
        for (var choice : choices()) {
            String expected = SECOND_JOB.get(choice.getFinalJob());
            if (expected == null) {
                continue;
            }
            Char chr = beginner(SECOND_JOB_LEVEL);
            JobPathModule.choosePath(chr, choice.getFinalJob());
            check(choice.getName(), chr, FIRST_JOB.get(choice.getFinalJob()) + " " + expected);
        }
    }

    @Test public void theJobPathSpendsTheSpAtOnceWithAutoAssignOn() {
        choices();
        Char chr = beginner(FIRST_JOB_LEVEL);
        JobPathModule.choosePath(chr, 312);
        assertEquals(0, chr.getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel((byte) 1));
    }

    @Test public void aBeginnerAranLeavesCombatStepToTheTutorial() {
        choices();
        Char chr = beginner(1);
        chr.getAvatarData().getCharacterStat().setJob(2000);
        chr.setJobHandler(JobManager.getJobById((short) 2000, chr));
        assertNull(chr.getSkill(20001295));
    }
}
