package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.OutPacket;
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
import java.util.HashSet;
import java.util.List;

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
        for (int j : new int[]{19200, 19210, 19211, 19212}) {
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
}
