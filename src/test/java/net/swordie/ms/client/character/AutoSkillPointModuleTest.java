package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.jobs.shine.SiaAstelle;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.handlers.user.UserStatHandler;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.Account;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** SP Auto-Assign against GMS v272 (Lethe: gms-1111-v272-lethe-friend 1928 Channel 1, gms-1111-v272-1111-night). */
public class AutoSkillPointModuleTest {
    private static final int SKR = OutHeader.CHANGE_SKILL_RECORD_RESULT.getValue();
    private static final String FOREVER = "0080 05BB 46E6 1702";

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final List<OutPacket> sent = new ArrayList<>();
    private int changePoint;

    @Before
    public void data() {
        GameDataAssume.skills();
    }

    private Char lethe(int job, int level) {
        return character(job, level, 19200, 19210, 19211, 19212);
    }

    private Char character(int job, int level, int... jobs) {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, WorldType.Reboot);
        Char chr = new Char() {
            @Override
            public World getWorld() {
                return world;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public byte nextStatChangePoint() {
                return (byte) changePoint++;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.setAccount(new Account(201, world.getWorldId().getVal()));
        chr.setSkills(new HashSet<>());
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(job);
        cs.setLevel(level);
        for (int j : jobs) {
            if (j <= job) {
                for (Skill s : SkillData.getSkillsByJob((short) j)) {
                    s.setCurrentLevel(0);
                    chr.getSkills().add(s);
                }
            }
        }
        AutoSkillPointModule.setDefaultOn(chr);
        return chr;
    }

    private void addSp(Char chr, int jobLevel, int sp) {
        var esp = chr.getAvatarData().getCharacterStat().getExtendSP();
        esp.setSpToJobLevel(jobLevel, esp.getSpByJobLevel((byte) jobLevel) + sp);
    }

    private static void learn(Char chr, int skillId, int level) {
        chr.getSkill(skillId).setCurrentLevel(level);
    }

    private List<OutPacket> records() {
        List<OutPacket> out = new ArrayList<>();
        for (OutPacket p : sent) {
            if (p.getHeader() == SKR) {
                out.add(p);
            }
        }
        return out;
    }

    /** One level of auto-assign: the first CHANGE_SKILL_RECORD_RESULT's records as "id:level" in packet order. */
    private String level(Char chr, int jobLevel, int sp) {
        sent.clear();
        addSp(chr, jobLevel, sp);
        AutoSkillPointModule.onLevelUp(chr);
        List<OutPacket> skr = records();
        assertEquals(2, skr.size());
        assertEquals(String.format("A90000000000%02X", (changePoint - 1) & 0xff), PacketBytes.hex(skr.get(1)).replace(" ", ""));
        ByteBuffer b = ByteBuffer.wrap(skr.get(0).getData()).order(ByteOrder.LITTLE_ENDIAN);
        b.position(4);
        int n = b.getShort();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            int id = b.getInt();
            int lv = b.getInt();
            b.getInt();
            b.getLong();
            sb.append(i == 0 ? "" : " ").append(id).append(':').append(lv);
        }
        assertEquals("all SP spent", 0, chr.getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel((byte) jobLevel));
        return sb.toString();
    }

    private static String record(int id, int level, int master) {
        return String.format("%08X%08X%08X", Integer.reverseBytes(id), Integer.reverseBytes(level), Integer.reverseBytes(master)) + FOREVER;
    }

    @Test
    public void firstJobAdvanceSpendsTheFiveSpAsGms() {
        Char chr = lethe(19200, 10);
        changePoint = 0x28;
        addSp(chr, 1, 5);
        AutoSkillPointModule.onJobAdvance(chr);
        // 1928 Channel 1, 19:28:34.002
        PacketBytes.assertBytes("A900 0000 0400" + record(192001004, 2, 0) + record(192001005, 1, 0)
                + record(192001003, 1, 0) + record(192001000, 1, 0) + "28", records().get(0));
        assertEquals(chat("Beckon: Fel Level 1, Surfeit Level 1, Ascend Level 1, Teleport Level 2"), chatLines().get(0));
        PacketBytes.assertBytes("B500 3604 E8B3710B EBB3710B ECB3710B EDB3710B", newSkillMessage());
    }

    @Test
    public void firstAndSecondJobLevelUpsFollowTheGmsOrder() {
        Char chr = lethe(19200, 10);
        addSp(chr, 1, 5);
        AutoSkillPointModule.onJobAdvance(chr);
        // 1928 Channel 1, 19:28:34.002: levels 11 to 30, 3 SP each
        String[] firstJob = {
                "192000006:1 192001004:4", "192000006:4", "192000006:7", "192000006:10",
                "192001003:3 192000007:1", "192001003:6", "192001003:9", "192000007:3 192001003:10",
                "192000007:6", "192000007:9", "192000007:12", "192000007:15", "192000007:18",
                "192001000:2 192000007:20", "192001000:5", "192001000:8", "192001000:11", "192001000:14",
                "192001000:17", "192001000:20"};
        for (int i = 0; i < firstJob.length; i++) {
            assertEquals("level " + (11 + i), firstJob[i], level(chr, 1, 3));
        }
        chr.getAvatarData().getCharacterStat().setJob(19210);
        for (Skill s : SkillData.getSkillsByJob((short) 19210)) {
            s.setCurrentLevel(0);
            chr.getSkills().add(s);
        }
        assertEquals("192101003:1 192101005:1 192101004:1 192101000:1", level(chr, 2, 4));
        // 19:36:07.176, 19:37:14.261, 19:38:31.982: levels 31 to 60
        String[] secondJob = {
                "192100009:1 192100008:1 192100006:1", "192101005:4", "192101005:7", "192100006:2 192101005:9",
                "192100006:5", "192100006:8", "192100009:2 192100006:10", "192100009:5", "192100009:8",
                "192100009:11", "192100009:14", "192100009:17", "192100009:20", "192100007:3",
                "192100008:3 192100007:4", "192100008:6", "192100008:9", "192100008:12", "192100008:15",
                "192100008:18", "192101000:2 192100008:20", "192101000:5", "192101000:8", "192101000:11",
                "192101000:14", "192101000:17", "192101000:20", "192101004:4", "192101004:7", "192101004:10"};
        for (int i = 0; i < secondJob.length; i++) {
            assertEquals("level " + (31 + i), secondJob[i], level(chr, 2, 3));
        }
    }

    @Test
    public void savedUpSpIsSpentAtTheAdvancementAsGms() {
        Char chr = lethe(19200, 21);
        changePoint = 0x1f;
        addSp(chr, 1, 38);
        AutoSkillPointModule.onJobAdvance(chr);
        // 2234 Channel 1, 22:39:32.332
        PacketBytes.assertBytes("A900 0000 0600" + record(192000007, 12, 0) + record(192001003, 10, 0)
                + record(192000006, 10, 0) + record(192001004, 4, 0) + record(192001005, 1, 0)
                + record(192001000, 1, 0) + "1F", records().get(0));
        assertEquals(chat("Beckon: Fel Level 1, Ascend Level 1, Teleport Level 4, Celerity Level 10, Surfeit Level 10, ..."),
                chatLines().get(0));
    }

    @Test
    public void secondJobSavedUpSpAsGms() {
        Char chr = lethe(19210, 41);
        for (int[] s : new int[][]{{192001000, 20}, {192001003, 10}, {192001004, 4}, {192001005, 1},
                {192000006, 10}, {192000007, 20}}) {
            learn(chr, s[0], s[1]);
        }
        changePoint = 0x09;
        addSp(chr, 2, 37);
        AutoSkillPointModule.onJobAdvance(chr);
        // 2234 Channel 1, 22:47:16.340
        PacketBytes.assertBytes("A900 0000 0700" + record(192100009, 14, 0) + record(192100006, 10, 0)
                + record(192101005, 9, 0) + record(192100008, 1, 0) + record(192101003, 1, 0)
                + record(192101004, 1, 0) + record(192101000, 1, 0) + "09", records().get(0));
        PacketBytes.assertBytes("B500 3607" + "883A730B 8C3A730B 8D3A730B 8B3A730B A636730B A836730B A936730B",
                newSkillMessage());
    }

    @Test
    public void thirdJobFortifyGetsItsFirstPointBeforeLordlyWisdomGoesOn() {
        Char chr = lethe(19211, 61);
        learn(chr, 192001000, 20);
        learn(chr, 192001004, 4);
        addSp(chr, 3, 7);
        AutoSkillPointModule.onJobAdvance(chr);
        // 2234 Channel 1, 22:58:23.477 and 23:02:00.131
        assertEquals("192110010:1 192111012:1 192111006:1 192111008:1 192110007:1 192110001:1 192111000:1",
                decode(records().get(0)));
        assertEquals("192110010:3 192111009:1", level(chr, 3, 3));
    }

    @Test
    public void fourthJobSkillIsUnlockedByItsRequirementMidLevel() {
        Char chr = lethe(19212, 106);
        learn(chr, 192111000, 20);
        learn(chr, 192101000, 20);
        learn(chr, 192100006, 10);
        for (int id : new int[]{192120002, 192121006, 192120008, 192121010, 192121009, 192120011, 192120012, 192120013}) {
            learn(chr, id, 1);
        }
        learn(chr, 192120000, 19);
        changePoint = 0x0a;
        addSp(chr, 4, 3);
        AutoSkillPointModule.onLevelUp(chr);
        // 2234 Channel 1, 23:36:37.375
        PacketBytes.assertBytes("A900 0000 0300" + record(192120008, 2, 20) + record(192121004, 1, 30)
                + record(192120000, 20, 20) + "0A", records().get(0));
    }

    @Test
    public void turnedOffNothingIsSpent() {
        Char chr = lethe(19200, 10);
        AutoAbilityModule.set(chr, AutoSkillPointModule.QUEST_ID, AutoSkillPointModule.KEY, false);
        // GMS 2234 Channel 1, 22:42:42.178: the record is "instantsp=0", no closing ';'
        PacketBytes.assertBytes("B500 0DAF650000 0B00 696E7374616E747370 3D30", sent.get(0));
        sent.clear();
        addSp(chr, 1, 5);
        AutoSkillPointModule.onJobAdvance(chr);
        assertTrue(sent.isEmpty());
        assertEquals(5, chr.getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel((byte) 1));
    }

    @Test
    public void beginnersOnlyGetTheEmptyPair() {
        Char chr = lethe(19000, 5);
        changePoint = 0x12;
        AutoSkillPointModule.onLevelUp(chr);
        // 1927 Channel 1, 19:27:50.221
        PacketBytes.assertBytes("A900 0000 0000 12", records().get(0));
        PacketBytes.assertBytes("A900 0000 0000 13", records().get(1));
    }

    @Test
    public void lv140GetsTheFirstHyperActiveAndPassive() {
        GameDataAssume.wz(); // the Hyper Skills open at their Skill.wz reqLev
        Char chr = lethe(19212, 141);
        changePoint = 0x14;
        AutoSkillPointModule.onLevelUp(chr);
        // 2356 Channel 1, 00:02:42.619
        PacketBytes.assertBytes("A900 0000 0200" + record(192120031, 1, 1) + record(192121042, 1, 1) + "15",
                records().get(1));
        PacketBytes.assertBytes("B500 3602 D288730B DF84730B", newSkillMessage());
    }

    @Test
    public void lv190GetsTheLastHyperActiveAndPassive() {
        GameDataAssume.wz(); // the Hyper Skills open at their Skill.wz reqLev
        Char chr = lethe(19212, 191);
        for (int id : new int[]{192120031, 192120034, 192120037, 192120038, 192121042, 192121043}) {
            learn(chr, id, 1);
        }
        changePoint = 0x0e;
        AutoSkillPointModule.onLevelUp(chr);
        // 2356 Channel 1, 00:14:33.162
        PacketBytes.assertBytes("A900 0000 0200" + record(192120039, 1, 1) + record(192121041, 1, 1) + "0F",
                records().get(1));
    }

    @Test
    public void passivePointsFollowTheGmsTable() {
        Char chr = lethe(19212, 181);
        for (int id : new int[]{192120031, 192120034, 192121042, 192121043}) {
            learn(chr, id, 1);
        }
        AutoSkillPointModule.onLevelUp(chr);
        // 2356 Channel 1, 00:14:17.262: Lv. 165 and 180 give 192120037 and 192120038
        assertEquals("192120038:1 192120037:1", decode(records().get(1)));
    }

    private static String decode(OutPacket p) {
        ByteBuffer b = ByteBuffer.wrap(p.getData()).order(ByteOrder.LITTLE_ENDIAN);
        b.position(4);
        int n = b.getShort();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            int id = b.getInt();
            int lv = b.getInt();
            b.getInt();
            b.getLong();
            sb.append(i == 0 ? "" : " ").append(id).append(':').append(lv);
        }
        return sb.toString();
    }

    private OutPacket newSkillMessage() {
        for (OutPacket p : sent) {
            if (p.getHeader() == OutHeader.MESSAGE.getValue() && p.getData()[2] == 0x36) {
                return p;
            }
        }
        throw new AssertionError("no new-skill message");
    }

    private static final String[] BOWMASTER = {
            "14:12:55 300 5 3001007:4 3001004:1",
            "14:15:46 300 3 3001007:7",
            "14:15:46 300 3 3001007:10",
            "14:15:46 300 3 3000002:3",
            "14:15:46 300 3 3000002:6",
            "14:15:46 300 3 3000002:9",
            "14:15:47 300 3 3000002:12",
            "14:15:47 300 3 3000002:15",
            "14:15:47 300 3 3000001:3",
            "14:15:47 300 3 3000001:6",
            "14:15:47 300 3 3000001:9",
            "14:15:49 300 3 3000001:12",
            "14:15:49 300 3 3000001:15",
            "14:15:49 300 3 3000001:18",
            "14:15:49 300 3 3001004:2 3000001:20",
            "14:15:49 300 3 3001004:5",
            "14:15:55 300 3 3001004:8",
            "14:15:55 300 3 3001004:11",
            "14:15:55 300 3 3001004:14",
            "14:15:55 300 3 3001004:17",
            "14:15:55 300 3 3001004:20",
            "14:41:17 310 49 3100006:5 3100011:10 3100001:20 3100000:10 3100002:1 3101008:1 3101014:1 3101005:1",
            "14:41:45 310 3 3100002:4",
            "14:41:45 310 3 3100002:7",
            "14:41:45 310 3 3100002:10",
            "14:41:45 310 3 3101005:4",
            "14:41:45 310 3 3101005:7",
            "14:42:03 310 3 3101005:10",
            "14:42:03 310 3 3101005:13",
            "14:42:03 310 3 3101005:16",
            "14:42:03 310 3 3101005:19",
            "14:42:03 310 3 3101014:3 3101005:20",
            "14:42:29 310 3 3101014:6",
            "14:42:29 310 3 3101014:9",
            "14:42:29 310 3 3101008:3 3101014:10",
            "14:42:29 310 3 3101008:6",
            "14:42:29 310 3 3101008:9",
            "14:48:27 311 4 3111017:1 3111013:1 3111005:1 3111015:1",
            "14:50:07 311 3 3110019:2 3111020:1",
            "14:50:07 311 3 3110019:5",
            "14:50:07 311 3 3110019:8",
            "14:50:07 311 3 3110014:1 3110019:10",
            "14:50:07 311 3 3110014:4",
            "14:50:07 311 3 3110014:7",
            "14:50:07 311 3 3110014:10",
            "14:50:07 311 3 3110001:3",
            "14:50:07 311 3 3110001:6",
            "14:50:07 311 3 3110001:9",
            "14:50:07 311 3 3110007:2 3110001:10",
            "14:50:07 311 3 3111013:2 3110007:4",
            "14:50:07 311 3 3111013:5",
            "14:50:07 311 3 3111013:8",
            "14:50:07 311 3 3111013:11",
            "14:50:07 311 3 3111013:14",
            "14:50:07 311 3 3111013:17",
            "14:50:07 311 3 3111013:20",
            "14:50:07 311 3 3111017:4",
            "14:50:07 311 3 3111017:7",
            "14:50:28 311 3 3111017:10",
            "14:50:28 311 3 3111005:4",
            "14:50:28 311 3 3111005:7",
            "14:50:28 311 3 3111005:10",
            "14:50:28 311 3 3111015:4",
            "14:50:32 311 3 3111015:7",
            "14:50:32 311 3 3111015:10",
            "14:50:32 311 3 3111015:13",
            "14:50:32 311 3 3111015:16",
            "14:50:32 311 3 3111015:19",
            "14:50:36 311 3 3110012:2 3111015:20",
            "14:50:36 311 3 3110012:5",
            "14:50:36 311 3 3110012:8",
            "14:50:36 311 3 3110012:11",
            "14:50:36 311 3 3110012:14",
            "14:50:39 311 3 3110012:17",
            "14:50:39 311 3 3110012:20",
            "14:50:39 311 3 3111020:4",
            "14:50:39 311 3 3111020:7",
            "14:50:39 311 3 3111020:10",
            "14:57:00 312 3 3121002:1 3121020:1 3121015:1",
            "14:58:06 312 3 3120022:1 3121000:1 3121009:1",
            "14:58:06 312 3 3120018:2 3120021:1",
            "14:58:06 312 6 3120018:8",
            "14:58:06 312 3 3120005:1 3120018:10",
            "14:58:06 312 3 3120005:4",
            "14:58:06 312 6 3120005:10",
            "14:58:06 312 3 3120005:13",
            "14:58:06 312 3 3120005:16",
            "14:58:06 312 6 3120005:22",
            "14:58:06 312 6 3120005:28",
            "14:58:06 312 4 3120022:3 3120005:30",
            "14:58:06 312 4 3120022:7",
            "14:58:06 312 8 3120007:5 3120022:10",
            "14:58:06 312 4 3120007:9",
            "14:58:06 312 4 3120007:13",
            "14:58:06 312 8 3120007:21",
            "14:58:06 312 4 3120007:25",
            "14:58:06 312 4 3120007:29",
            "14:58:06 312 8 3121000:8 3120007:30",
            "14:58:06 312 8 3121000:16",
            "14:58:17 312 5 3121000:21",
            "14:58:17 312 5 3121000:26",
            "14:58:17 312 10 3120008:6 3121000:30",
            "14:58:17 312 5 3120008:11",
            "14:58:17 312 5 3120008:16",
            "14:58:17 312 10 3120008:26",
            "14:58:17 312 5 3121002:2 3120008:30",
            "14:58:17 312 5 3121002:7",
            "14:58:17 312 10 3121002:17",
            "14:58:17 312 10 3121002:27",
            "14:58:17 312 6 3121015:4 3121002:30",
            "14:58:17 312 6 3121015:10",
            "14:58:17 312 12 3121015:22",
            "14:58:17 312 6 3121015:28",
            "14:58:17 312 6 3121020:5 3121015:30",
            "14:58:17 312 12 3121020:17",
            "14:58:17 312 6 3121020:23",
            "14:58:17 312 6 3121020:29",
            "14:58:17 312 12 3120021:12 3121020:30",
            "14:58:17 312 12 3121009:5 3120021:20"
    };

    /** gms-1115-v272-bowmaster 1355 Channel 1, the SP Auto-Assign events 14:12:55 to 14:58:17: "time job sp records". */
    @Test
    public void bowmasterSpendsAsGms() {
        Char chr = character(312, 10, 300, 310, 311, 312);
        for (String line : BOWMASTER) {
            String[] f = line.split(" ", 4);
            int job = Integer.parseInt(f[1]);
            chr.getAvatarData().getCharacterStat().setJob(job);
            assertEquals(f[0], f[3], level(chr, JobConstants.getJobLevel(job), Integer.parseInt(f[2])));
        }
    }

    @Test
    public void bowmasterSecondJobAtLv45LearnsTheSkillsInTheGmsOrder() {
        Char chr = character(310, 45, 300, 310);
        level(chr, 2, 49);
        // 1355 Channel 1, 14:41:17.007
        PacketBytes.assertBytes("B500 3608 4D512F00 56512F00 6B4D2F00 50512F00 604D2F00 624D2F00 614D2F00 664D2F00",
                newSkillMessage());
    }

    /** Each step's Skill.wz req is met by the rows above it, or by the rows of the earlier job the req skill is of. */
    @Test
    public void everyStepsRequirementIsMetByTheRowsBeforeIt() {
        Map<Integer, List<int[]>> order = tableOrder();
        List<String> blocked = new ArrayList<>();
        for (Map.Entry<Integer, List<int[]>> job : order.entrySet()) {
            Map<Integer, Integer> reached = new HashMap<>();
            for (int[] step : job.getValue()) {
                SkillInfo si = SkillData.getSkillInfoById(step[0]);
                if (si == null) {
                    blocked.add(job.getKey() + " " + step[0] + ": not in Skill.wz");
                    continue;
                }
                if (si.getReqSkills() != null) {
                    for (Map.Entry<Integer, Integer> req : si.getReqSkills().entrySet()) {
                        int reqJob = SkillConstants.getSkillRootFromSkill(req.getKey());
                        int have = reqJob == job.getKey() ? reached.getOrDefault(req.getKey(), 0)
                                : highestLevel(order.get(reqJob), req.getKey());
                        if (have < req.getValue()) {
                            blocked.add(job.getKey() + " " + step[0] + "->" + step[1] + ": req " + req.getKey()
                                    + " Lv. " + req.getValue() + ", rows before give " + have);
                        }
                    }
                }
                reached.merge(step[0], Math.min(step[1], si.getMaxLevel()), Math::max);
            }
        }
        assertEquals("steps whose req the order doesn't meet", List.of(), blocked);
    }

    /** With enough SP every job of the table ends with each skill that takes SP at its max: no SP is left unspent. */
    @Test
    public void everyTableJobMaxesAllItsSkills() {
        Map<Integer, List<int[]>> order = tableOrder();
        List<String> belowMax = new ArrayList<>();
        for (int job : order.keySet()) {
            int[] path = order.keySet().stream().filter(j -> j <= job && SkillConstants.isMatching(j, job))
                    .mapToInt(Integer::intValue).toArray();
            Char chr = character(job, 200, path);
            int jobLevels = JobConstants.getJobLevel(job);
            for (int jobLevel = 1; jobLevel <= jobLevels; jobLevel++) {
                addSp(chr, jobLevel, 1000);
            }
            AutoSkillPointModule.onLevelUp(chr);
            for (Skill s : chr.getSpSkillsForJobLevel(jobLevels)) {
                Skill data = SkillData.getSkillDeepCopyById(s.getSkillId());
                int max = data == null ? s.getMaxLevel() : UserStatHandler.spMaxLevel(data, s);
                if (s.getCurrentLevel() < max) {
                    belowMax.add(job + " " + s.getSkillId() + " " + s.getCurrentLevel() + "/" + max);
                }
            }
        }
        assertEquals("skills Auto-Assign leaves below their max", List.of(), belowMax);
    }

    private static Map<Integer, List<int[]>> tableOrder() {
        Map<Integer, List<int[]>> order = new TreeMap<>();
        for (DataTable.Row r : DataTable.read("auto-sp-order").rows()) {
            order.computeIfAbsent(r.i("job"), j -> new ArrayList<>()).add(new int[]{r.i("skill"), r.i("level")});
        }
        assertTrue(!order.isEmpty());
        return order;
    }

    private static int highestLevel(List<int[]> rows, int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int max = si == null ? 0 : si.getMaxLevel();
        if (rows == null) {
            return max;
        }
        int level = 0;
        for (int[] step : rows) {
            if (step[0] == skillId) {
                level = Math.max(level, Math.min(step[1], max));
            }
        }
        return level;
    }

    /** 1117-evening Challenger World 4 Events 18:14:45.083: Hayato's 1st job SP, "sp records" per Auto-Assign event. */
    private static final String[] HAYATO = {
            "8 41001000:5 41000004:1 41001002:1 41001001:1",
            "3 41001000:8", "3 41001000:11", "3 41001000:14", "3 41001000:17", "3 41001000:20",
            "3 41001001:4", "3 41001001:7", "3 41001001:10", "3 41001001:13", "3 41001001:16", "3 41001001:19",
            "3 41001002:3 41001001:20",
            "3 41000004:2 41001002:5",
            "3 41000004:5", "3 41000004:8", "3 41000004:11", "3 41000004:14", "3 41000004:17", "3 41000004:20"
    };

    @Test
    public void hayatoGetsBattoujutsuDashAsGms() {
        Char chr = character(4100, 10, 4100);
        for (String line : HAYATO) {
            String[] f = line.split(" ", 2);
            assertEquals(line, f[1], level(chr, 1, Integer.parseInt(f[0])));
        }
    }

    /** The GMS line; without the String data loaded (unit tests) the names read as skill ids, as the module writes them. */
    private static String chat(String gms) {
        String line = AutoSkillPointModule.CHAT_PREFIX + gms;
        if (StringData.getSkillStringById(192001000) != null) {
            return line;
        }
        String[][] names = {{"Beckon: Fel", "192001000"}, {"Surfeit", "192001003"}, {"Ascend", "192001005"},
                {"Teleport", "192001004"}, {"Celerity", "192000006"}};
        for (String[] n : names) {
            line = line.replace(n[0] + " Level", n[1] + " Level");
        }
        return line;
    }

    private List<String> chatLines() {
        List<String> lines = new ArrayList<>();
        for (OutPacket p : sent) {
            String text = new String(p.getData(), StandardCharsets.ISO_8859_1);
            int i = text.indexOf(AutoSkillPointModule.CHAT_PREFIX);
            if (i >= 0) {
                lines.add(text.substring(i).replaceAll("[\\x00-\\x1f].*$", ""));
            }
        }
        return lines;
    }

    /** Empowered Ray and Enhanced Boom take no SP; auto-assign never spends on them, whatever the SP. */
    @Test
    public void siaAutoAssignLeavesEmpoweredRayAndEnhancedBoomAlone() {
        Char chr = character(18212, 150, 18200, 18210, 18211, 18212);
        learn(chr, 182110000, 10); // Skill.wz req of Stellar Enhancement II: a skill below its req takes no auto-assign SP
        learn(chr, SiaAstelle.STELLAR_ENHANCEMENT_II, 20);
        addSp(chr, 4, 200);
        int before = chr.getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel((byte) 4);
        int levelsBefore = chr.getSpSkillsForJobLevel(4).stream().mapToInt(Skill::getCurrentLevel).sum();
        AutoSkillPointModule.onLevelUp(chr);
        int spent = before - chr.getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel((byte) 4);
        int levelsAfter = chr.getSpSkillsForJobLevel(4).stream().mapToInt(Skill::getCurrentLevel).sum();
        assertEquals("every SP spent went into a skill that takes SP", levelsAfter - levelsBefore, spent);
        int stellar = chr.getSkill(SiaAstelle.STELLAR_ENHANCEMENT_II).getCurrentLevel();
        assertTrue("auto-assign raised Stellar Enhancement II, so the two follow it", stellar > 20);
        assertEquals(stellar, chr.getSkill(SiaAstelle.EMPOWERED_RAY).getCurrentLevel());
        assertEquals(stellar, chr.getSkill(SiaAstelle.ENHANCED_BOOM).getCurrentLevel());
    }

    /** Sia's fusion, wings and conch skills take the plain skill's level: SP put into them was wasted. */
    @Test
    public void siaSpendsNothingOnFusionAndWingsSkills() {
        Char chr = character(18212, 260, 18200, 18210, 18211, 18212);
        int[] noSp = {182121002, 182121004, 182121005, 182121006};
        for (int id : noSp) {
            assertTrue(id + " is in Sia's skills", chr.getSkill(id) != null);
        }
        for (int jobLevel = 1; jobLevel <= 4; jobLevel++) {
            addSp(chr, jobLevel, 10);
        }
        AutoSkillPointModule.onLevelUp(chr);
        for (int id : noSp) {
            assertEquals(id + " got SP", 0, chr.getSkill(id).getCurrentLevel());
        }
        assertTrue("the plain Vega got its SP", chr.getSkill(182121003).getCurrentLevel() > 0);
    }
}
