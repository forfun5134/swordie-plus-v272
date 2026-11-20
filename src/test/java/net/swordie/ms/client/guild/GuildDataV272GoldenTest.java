package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.guild.result.GuildRequestType;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.client.guild.result.GuildType;
import net.swordie.ms.client.jobs.common.GuildSkillHandler;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** The guild window's data and the member packets against GMS v272 packets. */
public class GuildDataV272GoldenTest {

    private static final int GUILD_ID = 0xE5;
    private static final int CHAR_ID = 0xC71368;
    private static final int LETHE_JOB = 19212;

    private static final String JOINED =
            "E50024000000E5000000000000002824000005000000030000000000000000000000000000000040E0FD3B374F010040E0FD3B"
            + "374F0140E36CB27A72DD01010000006813C700016813C70009005465737465724F6E650C4B00007E000000010040E0FD3B37"
            + "4F0140E36CB27A72DD01";
    private static final int[] JOINED_MEMBER_ID = {14, 4};
    private static final int[] JOINED_MEMBER_SINCE = {54, 8};
    private static final int[] JOINED_CHARACTER_SINCE = {103, 8};

    private static final String LOAD_HEAD =
            "E5000E0000006813C700E500000000E50000000A004775696C64746573743106004C6561646572FFFFFFFF07004F6666696365"
            + "727F06000007005665746572616E0004000006004D656D626572000400000800496E69746961746500040000000000000000"
            + "00000000000000000000000000000000000000000000000000000000";
    private static final String DATA_TAIL =
            "140000000000000000000000F843000000000000026414000000000000F72835010102650000000040E0FD3B374F010040E0FD"
            + "3B374F010300CB8C6C0501000040E0FD3B374F0100000000DA8C6C0501000040E0FD3B374F0100000000DB8C6C0501000040"
            + "E0FD3B374F0100000000FF00000000000000000000000000000000C600000000";
    private static final int[][] DATA_TAIL_OPEN = {{29, 4}, {34, 1}, {35, 4}, {39, 8}, {47, 8}, {111, 1}};
    private static final String LOAD_END = "E50000002824000000";
    private static final int[] LOAD_END_MEMBER_ID = {4, 4};
    private static final int MEMBER_ENTRY_LENGTH = 4 + 109 - 12;

    private static byte[] bytes(String hex) {
        byte[] b = new byte[hex.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static void assertSame(String expectedHex, byte[] actual, int[]... open) {
        byte[] expected = bytes(expectedHex);
        Assert.assertEquals(hex(actual), expected.length, actual.length);
        for (int[] range : open) {
            System.arraycopy(actual, range[0], expected, range[0], range[1]);
        }
        Assert.assertEquals(hex(expected), hex(actual));
    }

    private static Guild guild() {
        Guild guild = new Guild(true);
        guild.setId(GUILD_ID);
        guild.setName("Guildtest1");
        return guild;
    }

    private static GuildMember member(Guild guild) {
        GuildMember member = new GuildMember(guild);
        member.setCharID(CHAR_ID);
        member.setName("TesterOne");
        member.setJob(LETHE_JOB);
        member.setLevel(126);
        member.setGrade(5);
        member.setAllianceGrade(3);
        member.setOnline(true);
        member.setLastOnline(FileTime.MIN_TIME());
        member.setCommitmentIncTime(FileTime.MIN_TIME());
        return member;
    }

    @Test
    public void memberJoinedMatchesGms() {
        Guild guild = guild();
        assertSame(JOINED, WvsContext.guildResult(GuildResult.joinGuild(guild, member(guild))).getData(),
                JOINED_MEMBER_ID, JOINED_MEMBER_SINCE, JOINED_CHARACTER_SINCE);
    }

    @Test
    public void joinedGuildDataMatchesGmsAroundTheMemberList() {
        Guild guild = guild();
        guild.getMembers().add(member(guild));
        guild.setPoints(17400);
        guild.setLevel(2);
        guild.setGgp(5220);
        for (int id : GuildSkillHandler.BASE_SKILLS) {
            GuildSkill skill = new GuildSkill();
            skill.setSkillID(id);
            skill.setLevel(GuildSkillHandler.BASE_SKILL_LEVEL);
            skill.setExpireDate(FileTime.MIN_TIME());
            skill.setBuyCharacterName("");
            skill.setExtendCharacterName("");
            guild.addGuildSkill(skill);
        }
        Char chr = MockUtil.createChar();
        chr.setId(CHAR_ID);
        byte[] actual = WvsContext.guildResult(
                GuildResult.loadGuild(GuildType.Res_JoinGuild_DoneSelf, guild, chr)).getData();

        byte[] head = bytes(LOAD_HEAD);
        int memberCount = head.length;
        int tail = memberCount + 4 + MEMBER_ENTRY_LENGTH;
        int flag = tail + DATA_TAIL.length() / 2;
        int end = flag + 1;
        Assert.assertEquals(hex(actual), end + LOAD_END.length() / 2, actual.length);
        assertSame(LOAD_HEAD, Arrays.copyOf(actual, memberCount));
        Assert.assertEquals("01000000", hex(Arrays.copyOfRange(actual, memberCount, memberCount + 4)));
        assertSame(DATA_TAIL, Arrays.copyOfRange(actual, tail, flag), DATA_TAIL_OPEN);
        Assert.assertEquals(0, actual[flag]);
        assertSame(LOAD_END, Arrays.copyOfRange(actual, end, actual.length), LOAD_END_MEMBER_ID);
    }

    @Test
    public void leavingFollowsThe272ClientReadOrder() {
        Guild guild = guild();
        PacketBytes.assertBytes("E500 38000000 E5000000 6813C700",
                WvsContext.guildResult(GuildResult.leaveGuild(guild, CHAR_ID, "TesterOne", false)));
        PacketBytes.assertBytes("E500 3C000000 E5000000 6813C700",
                WvsContext.guildResult(GuildResult.leaveGuild(guild, CHAR_ID, "TesterOne", true)));
    }

    /**
     * lethe 2.txt 19:28:55.647, the guild 0x86 reaching level 10: the ids first, then one entry for all of them
     * (client 0x1460a8fa0 reads the ids into a set, then one entry).
     */
    @Test
    public void skillResetFollowsThe272ClientReadOrder() {
        Guild guild = new Guild(true);
        guild.setId(0x86);
        PacketBytes.assertBytes("E500 87000000 86000000 02000000 C88C6C05 DD8C6C05 0100 0040E0FD3B374F01 0000 0000",
                WvsContext.guildResult(GuildResult.resetSkillDone(guild,
                        List.of(GuildSkillHandler.MERCHANDISING, GuildSkillHandler.GUILD_ON_FIRE_II), 1)));
    }

    /** 2026-11-11 2234 Channel 1.txt 22:48:42.171: another user in the map in guild 0xE1 "300ByDawn". */
    @Test
    public void remoteGuildUpdateMatchesGms() {
        Char chr = MockUtil.createChar();
        chr.setId(0xC6D6C5);
        Guild guild = new Guild(true);
        guild.setId(0xE1);
        guild.setName("300ByDawn");
        chr.setGuild(guild);
        PacketBytes.assertBytes("B804 C5D6C600 E1000000 0900 33303042794461776E 000000000000 00000000 00000000 00000000"
                + " C6000000 00", UserRemote.guildUpdated(chr));
    }

    /** 2026-11-11 2234 Channel 1.txt 22:34:37.230: another user in the map leaving their guild. */
    @Test
    public void remoteGuildLeaveMatchesGms() {
        Char chr = MockUtil.createChar();
        chr.setId(0xC712EF);
        chr.setGuild(null);
        PacketBytes.assertBytes("B804 EF12C700 00000000 0000 000000000000 00000000 00000000 00000000 C6000000 00",
                UserRemote.guildUpdated(chr));
    }

    @Test
    public void requestTypesGmsSends() {
        Assert.assertEquals(GuildRequestType.JoinRequest, requestType(4));
        Assert.assertEquals(GuildRequestType.JoinGuild, requestType(32));
        Assert.assertEquals(GuildRequestType.LoadGuild, requestType(33));
        Assert.assertEquals(GuildRequestType.CheckIn, requestType(35));
        Assert.assertEquals(GuildRequestType.Search, requestType(45));
        Assert.assertEquals(GuildRequestType.Withdraw, requestType(12));
        Assert.assertEquals(GuildRequestType.NoticeRead, requestType(38));
        Assert.assertNull(requestType(1));
    }

    /** Types the v272 client's senders write, paired with the 271.5 senders (GuildRequestType.v271FromV272). */
    @Test
    public void requestTypesOfTheV272Senders() {
        Assert.assertEquals(GuildRequestType.CheckGuildName, requestType(2));
        Assert.assertEquals(GuildRequestType.CreateGuildAgree, requestType(3));
        Assert.assertEquals(GuildRequestType.JoinCancelRequest, requestType(5));
        Assert.assertEquals(GuildRequestType.AcceptRequestors, requestType(7));
        Assert.assertEquals(GuildRequestType.RejectRequestors, requestType(8));
        Assert.assertEquals(GuildRequestType.Kick, requestType(13));
        Assert.assertEquals(GuildRequestType.SetMemberGrade, requestType(16));
        Assert.assertEquals(GuildRequestType.SetGradeNameAndPermission, requestType(18));
        Assert.assertEquals(GuildRequestType.AddGrade, requestType(19));
        Assert.assertEquals(GuildRequestType.DeleteGrade, requestType(20));
        Assert.assertEquals(GuildRequestType.SetEveryoneMemberGrade, requestType(21));
        Assert.assertEquals(GuildRequestType.SetMark, requestType(22));
        Assert.assertEquals(GuildRequestType.SetNotice, requestType(23));
        Assert.assertEquals(GuildRequestType.ResetSkills, requestType(30));
        Assert.assertEquals(GuildRequestType.ChangeMaster, requestType(31));
        Assert.assertEquals(GuildRequestType.Invite, requestType(34));
        Assert.assertEquals(GuildRequestType.BoardAlarm, requestType(37));
        Assert.assertEquals(GuildRequestType.SkillLevelSetUp, requestType(39));
        Assert.assertEquals(GuildRequestType.InputGuildName, requestType(40));
        Assert.assertEquals(GuildRequestType.ShowGuild, requestType(41));
        Assert.assertEquals(GuildRequestType.UseActiveSkill, requestType(42));
        Assert.assertEquals(GuildRequestType.AllianceWithdraw, requestType(47));
        Assert.assertEquals(GuildRequestType.AllianceInviteGuild, requestType(48));
        Assert.assertEquals(GuildRequestType.AllianceSetGradeName, requestType(53));
        Assert.assertEquals(GuildRequestType.AllianceSetMemberGrade, requestType(54));
        Assert.assertEquals(GuildRequestType.RenameClose, requestType(97));
        Assert.assertNull(requestType(GuildRequestType.V272_ACCEPT_WITH_GUILD));
        Assert.assertNull(requestType(GuildRequestType.V272_WITHDRAW_CHARACTER));
    }

    /** MoveToQuanahWorld.txt 21:43:35.853: the quitting member's own answer to type 12 (guild 0x86, char 0x3B42). */
    @Test
    public void quittingMemberGetsTheSecondWithdrawType() {
        Guild guild = new Guild(true);
        guild.setId(0x86);
        PacketBytes.assertBytes("E500 39000000 86000000 423B0000",
                WvsContext.guildResult(GuildResult.leftGuild(guild, 0x3B42)));
        PacketBytes.assertBytes("E500 83000000 0000", WvsContext.guildResult(GuildResult.contentToken("")));
    }

    /** A 17x17 PNG custom emblem as GMS v272 relays it (1622 Channel 1.txt, GUILD_RESULT 165). */
    private static final String PNG_MARK =
            "89504E470D0A1A0A0000000D49484452000000110000001108060000003B6D47"
            + "FA0000009E494441547801B492510EC330084361D76B8E9B9C2FE36542D352B3"
            + "FD2C555C033506A979D81F9E5F2633662422D4A732598D734E4B44FBAA05DF8E"
            + "3299BD7703630C4B908370C02CE87D94895DD7B51470820231BC439A20DA1BF6"
            + "1C4DA23441E0EE90B9BF7825E2F5D544E865E9BC09BF97D1C9C40AE737515355"
            + "EDDC26DC5235B1AA979BD0B04319535326DE5AB30AD174BB79CA247486B002DF"
            + "3FF0040000FFFFD747204A00000006494441540300B63B4223C66D2CAC000000"
            + "0049454E44AE426082";

    private static String le(int value) {
        return String.format("%02X%02X%02X%02X", value & 0xFF, value >> 8 & 0xFF, value >> 16 & 0xFF, value >>> 24);
    }

    private static Guild markedGuild() {
        Guild guild = new Guild(true);
        guild.setId(GUILD_ID);
        guild.setMarkBg(1002);
        guild.setMarkBgColor(4);
        guild.setMark(9003);
        guild.setMarkColor(3);
        return guild;
    }

    /** 272 0x145c143b0 (user router case 0x28): the mark follows the character id, no world int. */
    @Test
    public void remoteMarkChangedFollowsTheClientReader() {
        Char chr = MockUtil.createChar();
        chr.setId(CHAR_ID);
        chr.setGuild(markedGuild());
        PacketBytes.assertBytes("BA04 6813C700 EA03 04 2B23 03 00000000", UserRemote.guildMarkChanged(chr));
    }

    @Test
    public void remoteCustomMarkChangedFollowsTheClientReader() {
        Guild guild = markedGuild();
        guild.setCustomMarkType(1);
        guild.setCustomMark(bytes(PNG_MARK));
        Char chr = MockUtil.createChar();
        chr.setId(CHAR_ID);
        chr.setGuild(guild);
        PacketBytes.assertBytes("BA04 6813C700 EA03 04 2B23 03 " + le(guild.getCustomMarkVersion()) + " E5000000 01 "
                + le(PNG_MARK.length() / 2) + " " + PNG_MARK, UserRemote.guildMarkChanged(chr));
    }

    /** 272 0x1460a8fa0 type 111 (case 0x3f): guild, char, byte, mark, byte type, int len + bytes, int version. */
    @Test
    public void customMarkSetFollowsTheClientReader() {
        Guild guild = markedGuild();
        guild.setCustomMarkType(1);
        guild.setCustomMark(bytes(PNG_MARK));
        GuildMember member = new GuildMember(guild);
        member.setCharID(CHAR_ID);
        PacketBytes.assertBytes("E500 6F000000 E5000000 6813C700 01 EA03 04 2B23 03 01 " + le(PNG_MARK.length() / 2)
                        + " " + PNG_MARK + " " + le(guild.getCustomMarkVersion()),
                WvsContext.guildResult(GuildResult.setMark(guild, member)));
    }

    @Test
    public void customMarkRequestTypeGmsSends() {
        Assert.assertEquals(GuildRequestType.CustomMarkRequest, requestType(43));
    }

    private static GuildRequestType requestType(int v272) {
        return GuildRequestType.getByVal(GuildRequestType.fromV271(GuildRequestType.v271FromV272(v272)));
    }
}
