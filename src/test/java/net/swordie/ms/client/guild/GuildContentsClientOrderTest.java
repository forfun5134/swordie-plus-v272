package net.swordie.ms.client.guild;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

/** The v272 guild contents packets read in the client's order: GMS bytes and our writers through the same readers. */
public class GuildContentsClientOrderTest {

    /** Ranking a guild settles its weekly mission, which saves the guild. */
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int GUILD_ID = 0xE218;
    private static final int CHAR_ID = 0xD3D53B;
    private static final int WEEKLY_HONOR_SCORE = 30;

    private static final String CONTENTS_TABLE =
            "0A000000030000000000000002000000004029CF3521D8010000000000000000"
            + "0A000000102700000A0000002823000009000000401F000008000000581B0000"
            + "0700000070170000060000008813000005000000A00F000004000000B80B0000"
            + "03000000D007000002000000E803000001000000102700000040E0FD3B374F01"
            + "0A00000001000000140000000200000011000000030000000F00000004000000"
            + "0D000000050000000D000000060000000D000000070000000D00000008000000"
            + "0D000000090000000D0000000A0000000D0000000A0000000A0000000B000000"
            + "14000000090000001E0000000700000028000000050000003200000004000000"
            + "3C00000003000000460000000200000050000000010000005A00000000000000"
            + "640000000000000000000000000000000200000002000000004029CF3521D801"
            + "0A00000001000000280000000200000026000000030000002400000004000000"
            + "2200000005000000220000000600000020000000070000002000000008000000"
            + "2000000009000000200000000A0000002000000009000000050000001D000000"
            + "0A0000001B0000000F0000001900000014000000170000001900000015000000"
            + "1E0000001300000028000000110000003C0000000F000000500000000D000000"
            + "0800000060EA000019000000409C000017000000204E00001500000010270000"
            + "130000008813000011000000B80B00000F000000DC0500000D000000F4010000"
            + "0A00000060EA00000040E0FD3B374F010A000000010000001400000002000000"
            + "120000000300000010000000040000000F000000050000000F00000006000000"
            + "0F000000070000000F000000080000000F000000090000000F0000000A000000"
            + "0F0000000A0000000A0000000E000000140000000C0000001E0000000C000000"
            + "280000000A000000320000000A0000003C0000000A0000004600000005000000"
            + "50000000050000005A0000000000000064000000000000000000000000000000"
            + "03000000010000000040E0FD3B374F0100000000000000000A000000C8000000"
            + "0A000000B400000009000000A0000000080000008C0000000700000078000000"
            + "06000000640000000500000050000000040000003C0000000300000028000000"
            + "020000001400000001000000C80000000400000000000000F049020001000000"
            + "E86E030002000000DC05000003000000102700001E0000000F00000004000000"
            + "0F000000320000001E000000640000003C000000E803000064000000D0070000"
            + "00000000983A000060EA0000580F020080A90300D8B80500603D080018370B00"
            + "00A60E00188A120060E31600D8B11B0080F5200058AE260060DC2C00987F3300"
            + "00983A009825420060284A0058A05200808D5B00D8EF640060C76E0018147900"
            + "00D683008029BF00602F150118EB910112C84602B40119040080620811B9D001"
            + "0080844F12E5D001E803000080D1F0081027000080D1F008B888000006000000";

    private static final String OWN_RANKING =
            "050040A0C23872DD01008084EBB877DD0118E20000000118E20000070053776F"
            + "506C75731E000000D0A164F63B72DD0100000000850600000101000000A6F805"
            + "001E000000D0A164F63B72DD013BD5D30061000000000000";

    private static final String OWN_RANKING_NO_GUILD_ENTRY = "050040A0C23872DD01008084EBB877DD0118E200000000000000";

    private static InPacket packet(String hex) {
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return new InPacket(bytes);
    }

    private static InPacket body(OutPacket out) {
        InPacket in = new InPacket(out.getData());
        in.decodeShort();
        return in;
    }

    private static void scoreRecord(InPacket in) {
        in.decodeInt();
        in.decodeLong();
        in.decodeInt();
    }

    private static void pairs(InPacket in) {
        int n = in.decodeInt();
        for (int i = 0; i < n; i++) {
            in.decodeInt();
            in.decodeInt();
        }
    }

    private static void readContentsTable(InPacket in) {
        in.decodeInt();
        int lists = in.decodeInt();
        for (int i = 0; i < lists; i++) {
            in.decodeInt();
            int rows = in.decodeInt();
            for (int row = 0; row < rows; row++) {
                in.decodeLong();
                pairs(in);
                pairs(in);
                pairs(in);
                in.decodeInt();
            }
        }
        pairs(in);
        in.decodeInt();
        in.decodeInt();
        pairs(in);
        for (int i = 0; i < 30; i++) {
            in.decodeInt();
        }
        in.decodeLong();
        in.decodeLong();
        for (int i = 0; i < 6; i++) {
            in.decodeInt();
        }
    }

    private static void readOwnRanking(InPacket in) {
        Assert.assertEquals(5, in.decodeByte());
        in.decodeLong();
        in.decodeLong();
        in.decodeInt();
        for (int list = 0; list < 4; list++) {
            if (in.decodeByte() == 0) {
                continue;
            }
            in.decodeInt();
            in.decodeString();
            scoreRecord(in);
            in.decodeInt();
            if (in.decodeByte() != 0) {
                int members = in.decodeInt();
                for (int i = 0; i < members; i++) {
                    in.decodeInt();
                    scoreRecord(in);
                }
            }
            in.decodeInt();
        }
        if (in.decodeByte() != 0) {
            in.decodeInt();
            int rows = in.decodeInt();
            for (int i = 0; i < rows; i++) {
                in.decodeByte();
                in.decodeInt();
                in.decodeInt();
                in.decodeByte();
                in.decodeByte();
                in.decodeByte();
                int members = in.decodeInt();
                for (int member = 0; member < members; member++) {
                    in.decodeInt();
                    scoreRecord(in);
                }
            }
        }
    }

    private static Guild guild() {
        Guild guild = new Guild(true);
        guild.setId(GUILD_ID);
        guild.setName("SwoPlus");
        GuildMember member = new GuildMember(guild);
        member.setCharID(CHAR_ID);
        member.setName("Rennyzy");
        member.applyCommitment(WEEKLY_HONOR_SCORE);
        guild.getMembers().add(member);
        guild.setLeader(member);
        return guild;
    }

    @Test
    public void contentsTableIsReadToTheEndInTheClientOrder() {
        InPacket gms = packet(CONTENTS_TABLE);
        readContentsTable(gms);
        Assert.assertEquals(0, gms.getUnreadAmount());
        InPacket ours = body(GuildContents.contentsTable());
        readContentsTable(ours);
        Assert.assertEquals(0, ours.getUnreadAmount());
    }

    @Test
    public void ownRankingScoreRecordsEndWithAnIntInTheClientOrder() {
        InPacket gms = packet(OWN_RANKING);
        readOwnRanking(gms);
        Assert.assertEquals(0, gms.getUnreadAmount());
        Guild guild = guild();
        InPacket ours = body(GuildContents.ownRanking(List.of(guild), guild));
        readOwnRanking(ours);
        Assert.assertEquals(0, ours.getUnreadAmount());
    }

    @Test
    public void ownRankingWithNoGuildEntryIsReadToTheEnd() {
        InPacket gms = packet(OWN_RANKING_NO_GUILD_ENTRY);
        readOwnRanking(gms);
        Assert.assertEquals(0, gms.getUnreadAmount());
    }
}
