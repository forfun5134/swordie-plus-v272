package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.client.jobs.common.GuildSkillHandler;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;

import java.util.Arrays;

/** The packets a new guild's founder gets. */
public class GuildCreateGoldenTest {

    private static final int GUILD_ID = 0x1171;
    private static final int CHAR_ID = 0xFD429;

    private static final String CREATED =
            "E500070000001027000029D40F0071110000007111000009004775696C647465"
            + "737406004C6561646572FFFFFFFF07004F6666696365727F0600000700566574"
            + "6572616E0004000006004D656D626572000400000800496E6974696174650004"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000010029D40F000C005465737465724F6E6554776F74100000150100000100"
            + "000003000000506173B0274CDD0101506173B0274CDD01000000000000000000"
            + "40E0FD3B374F01000000000040E0FD3B374F0114000000000000000000000000"
            + "000000000000000100000000000000003B283501010040E0FD3B374F010040E0"
            + "FD3B374F010000000000000000000000000000FF000000000000000000000000"
            + "00000000C6000000000101010000000000000000000000030000000300000003"
            + "0000000300000003000000030000000300000003000000030000000300000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "008005BB46E61702008005BB46E617020040E0FD3B374F010000";

    private static final int[][] OPEN = {{166, 8}, {175, 8}, {191, 8}};
    /** The guild data up to its points: what follows is laid out by the client build, which this reference predates. */
    private static final int CHECKED_LENGTH = 232;

    private static Char founderChar() {
        Char chr = MockUtil.createChar();
        chr.setId(CHAR_ID);
        return chr;
    }

    private static Guild guild() {
        return guild(GUILD_ID, CHAR_ID);
    }

    private static Guild guild(int guildId, int charId) {
        Guild guild = new Guild(true);
        guild.setId(guildId);
        guild.setName("Guildtest");
        GuildMember member = new GuildMember(guild);
        member.setCharID(charId);
        member.setName("TesterOneTwo");
        member.setJob(4212);
        member.setLevel(277);
        member.setOnline(true);
        member.setLastOnline(FileTime.currentTime());
        member.setAllianceGrade(3);
        guild.getMembers().add(member);
        guild.setLeader(member);
        return guild;
    }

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

    private static void assertSame(String expectedHex, int[][] open, int length, OutPacket packet) {
        byte[] expected = bytes(expectedHex);
        byte[] actual = packet.getData();
        Assert.assertTrue(hex(actual), actual.length >= length && expected.length >= length);
        expected = Arrays.copyOf(expected, length);
        actual = Arrays.copyOf(actual, length);
        for (int[] range : open) {
            System.arraycopy(actual, range[0], expected, range[0], range[1]);
        }
        Assert.assertEquals(hex(expected), hex(actual));
    }

    private static final int GMS_GUILD_ID = 0xE218;
    private static final int GMS_CHAR_ID = 0x5F8A6;
    private static final int GMS_MARK_GUILD_ID = 0xDA15;
    /** The sample's world: its session (1622 Channel 1.txt) logged in with SELECT_WORLD 0x2D. */
    private static final int GMS_MARK_WORLD = 0x2D;
    private static final int GMS_CHECK_IN_DATE = 20261112;
    private static final int[] COMMITMENT_TIME = {22, 8};
    private static final int[] FIRST_INT = {6, 4};
    private static final String GMS_MARK =
            "89504E470D0A1A0A0000000D49484452000000110000001108060000003B6D47"
            + "FA0000009E494441547801B492510EC330084361D76B8E9B9C2FE36542D352B3"
            + "FD2C555C033506A979D81F9E5F2633662422D4A732598D734E4B44FBAA05DF8E"
            + "3299BD7703630C4B908370C02CE87D94895DD7B51470820231BC439A20DA1BF6"
            + "1C4DA23441E0EE90B9BF7825E2F5D544E865E9BC09BF97D1C9C40AE737515355"
            + "EDDC26DC5235B1AA979BD0B04319535326DE5AB30AD174BB79CA247486B002DF"
            + "3FF0040000FFFFD747204A00000006494441540300B63B4223C66D2CAC000000"
            + "0049454E44AE426082";

    private static Guild gmsGuild() {
        return guild(GMS_GUILD_ID, GMS_CHAR_ID);
    }

    private static void assertSame(String expectedHex, OutPacket packet, int[]... open) {
        assertSame(expectedHex, open, expectedHex.length() / 2, packet);
        Assert.assertEquals(expectedHex.length() / 2, packet.getData().length);
    }

    @Test
    @Ignore("needs v272 bytes")
    public void created() {
        assertSame(CREATED, OPEN, CHECKED_LENGTH, WvsContext.guildResult(GuildResult.createNewGuild(guild(), founderChar())));
    }

    @Test
    public void pointsAndLevelV272() {
        Guild guild = gmsGuild();
        guild.setPoints(860);
        guild.setGgp(258);
        PacketBytes.assertBytes("E5008000000018E200005C0300000100000002010000",
                WvsContext.guildResult(GuildResult.setPointAndLevel(guild)));
    }

    @Test
    public void memberCommitmentV272() {
        Guild guild = gmsGuild();
        GuildMember founder = guild.getGuildLeader();
        founder.setCommitment(860);
        founder.setDayCommitment(30);
        founder.setCommitmentIncTime(FileTime.currentTime());
        assertSame("E5006D00000018E20000A6F805005C0300001E000000D0A164F63B72DD01",
                WvsContext.guildResult(GuildResult.setMemberCommitment(guild, founder)), COMMITMENT_TIME);
    }

    @Test
    public void memberCheckInV272() {
        Guild guild = gmsGuild();
        GuildMember founder = guild.getGuildLeader();
        founder.setCheckInDate(GMS_CHECK_IN_DATE);
        PacketBytes.assertBytes("E5009C00000018E20000A6F80500F8283501",
                WvsContext.guildResult(GuildResult.setMemberCheckIn(guild, founder)));
    }

    @Test
    public void battleSkillOpenTypeV272() {
        assertSame("E5009E00000018E20000", WvsContext.guildResult(GuildResult.battleSkillOpen(gmsGuild())), FIRST_INT);
    }

    @Test
    public void customMarkV272() {
        Guild guild = guild(GMS_MARK_GUILD_ID, GMS_CHAR_ID);
        guild.setWorldID(GMS_MARK_WORLD);
        guild.setCustomMarkType(1);
        guild.setCustomMark(bytes(GMS_MARK));
        String expected = "E500A50000002D00000015DA000001E9000000" + GMS_MARK + "01000000";
        int[] version = {expected.length() / 2 - 4, 4};
        assertSame(expected, WvsContext.guildResult(GuildResult.customMark(guild)), version);
    }

    @Test
    @Ignore("needs v272 bytes")
    public void baseSkills() {
        Guild guild = guild();
        PacketBytes.assertBytes("E5007600000071110000" + "03000000CB8C6C05DA8C6C05DB8C6C05"
                        + "01000040E0FD3B374F01" + "00000000",
                WvsContext.guildResult(GuildResult.resetSkillDone(guild,
                        Arrays.stream(GuildSkillHandler.BASE_SKILLS).boxed().toList(),
                        GuildSkillHandler.BASE_SKILL_LEVEL)));
    }
}
