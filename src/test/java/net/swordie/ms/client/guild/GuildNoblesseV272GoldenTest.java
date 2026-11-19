package net.swordie.ms.client.guild;

import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;

/** Noblesse skills and Noblesse SP against GMS v272 packets and the v272 client's reads. */
public class GuildNoblesseV272GoldenTest {

    private static final int GUILD_ID = 0x13;
    private static final int BOSS_SLAYERS = 91001022;
    private static final int BUYER_ID = 0xC71368;
    private static final String BUYER = "TesterOne1";

    /**
     * 2234 Channel 1.txt 23:49:40.438 (GUILD_RESULT 3, another guild's data): Boss Slayers at 5, no expiry, the
     * buyer's name and an empty extender. The buyer's name is replaced by one of the same length.
     */
    private static final String GMS_NOBLESSE_ENTRY = "BE906C05" + "0500" + "0040E0FD3B374F01" + "0A00"
            + "5465737465724F6E6531" + "0000";

    /** Erel Light.txt 18:52:48.326 (GUILD_CONTENT_RANK_RESULT 5): 49 Noblesse SP, then the weekly mission line. */
    private static final String GMS_SP_HEAD = "0131000000";
    private static final String GMS_MISSION_LINE = "03" + "76050000" + "16000000" + "00" + "00" + "0A" + "98000000";
    private static final int[][] MISSION_LINE_OPEN = {{5, 4}, {9, 1}, {12, 4}};

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static byte[] bytes(String hex) {
        byte[] b = new byte[hex.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    private static Guild guild() {
        Guild guild = new Guild(true);
        guild.setId(GUILD_ID);
        guild.setName("Guildtest1");
        return guild;
    }

    private static GuildSkill bossSlayers(int level) {
        GuildSkill skill = new GuildSkill();
        skill.setSkillID(BOSS_SLAYERS);
        skill.setLevel(level);
        skill.setExpireDate(FileTime.MIN_TIME());
        skill.setBuyCharacterName(BUYER);
        skill.setExtendCharacterName("");
        return skill;
    }

    @Test
    public void aBoughtSkillInTheGuildDataNamesItsBuyerAsGms() {
        OutPacket out = new OutPacket();
        out.encodeInt(BOSS_SLAYERS);
        bossSlayers(5).encode(out);
        Assert.assertEquals(GMS_NOBLESSE_ENTRY, hex(out.getData()));
    }

    /** 272 0x1460a8fa0 type 133 -> case 0x50: guild id, skill id, the buyer's id, then the entry. */
    @Test
    public void aPurchaseFollowsThe272ClientReadOrder() {
        PacketBytes.assertBytes("E500 85000000 13000000 BE906C05 6813C700 " + GMS_NOBLESSE_ENTRY.substring(8),
                WvsContext.guildResult(GuildResult.setSkill(guild(), bossSlayers(5), BUYER_ID)));
    }

    /** 272 type 134 -> case 0x51 reads a byte: non-zero is "Failed to level up." (0x365e). */
    @Test
    public void aRefusedPurchaseSaysTheLevelUpFailed() {
        PacketBytes.assertBytes("E500 86000000 01", WvsContext.guildResult(GuildResult.levelUpFailed()));
    }

    /** 2356 Channel 1.txt 23:56:04.830: a guild without last week's results gets no block. */
    @Test
    public void aGuildWithoutResultsGetsNoSpBlockAsGms() {
        OutPacket out = new OutPacket();
        GuildContents.encodeMissionBlock(out, guild());
        Assert.assertEquals("00", hex(out.getData()));
    }

    @Test
    public void theSpPoolLeadsTheBlockAndTheMissionLineCarriesItsSp() {
        Guild guild = guild();
        guild.setNoblesseSp(49);
        guild.setMissionLastPoints(1398);
        OutPacket out = new OutPacket();
        GuildContents.encodeMissionBlock(out, guild);
        String actual = hex(out.getData());
        Assert.assertEquals(GMS_SP_HEAD + "01000000", actual.substring(0, 18));
        byte[] line = Arrays.copyOfRange(out.getData(), 9, out.getData().length);
        byte[] expected = bytes(GMS_MISSION_LINE);
        Assert.assertEquals(actual, expected.length, line.length);
        for (int[] open : MISSION_LINE_OPEN) {
            System.arraycopy(line, open[0], expected, open[0], open[1]);
        }
        Assert.assertEquals(hex(expected), hex(line));
    }
}
