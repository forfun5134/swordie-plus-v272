package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.guild.result.GuildRequestType;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.client.guild.result.GuildType;
import net.swordie.ms.client.jobs.common.GuildSkillHandler;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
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

    @Test
    public void skillResetFollowsThe272ClientReadOrder() {
        String entry = "0100 0040E0FD3B374F01 0000 0000";
        PacketBytes.assertBytes("E500 87000000 E5000000 02000000 CB8C6C05" + entry + "DA8C6C05" + entry,
                WvsContext.guildResult(GuildResult.resetSkillDone(guild(),
                        List.of(GuildSkillHandler.BASE_SKILLS[0], GuildSkillHandler.BASE_SKILLS[1]),
                        GuildSkillHandler.BASE_SKILL_LEVEL)));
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

    private static GuildRequestType requestType(int v272) {
        return GuildRequestType.getByVal(GuildRequestType.fromV271(GuildRequestType.v271FromV272(v272)));
    }
}
