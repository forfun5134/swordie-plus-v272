package net.swordie.ms.client.guild;

import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Test;

import java.util.List;

/**
 * The guild search window's first opening (type 4, no text) with one recruiting guild, laid out as the 272 client
 * reads it. The guild is the first one in GMS's answer; the 272 reader takes all 150 of that answer's guilds in this
 * layout and ends on its last byte. A guild in the 271 layout (with its time and three ints) crashed the client as
 * soon as a guild existed on the server.
 */
public class GuildSearchResultV272GoldenTest {

    private static final String WINDOW_OPENING_REQUEST = "04" + "00" + "0000" + "00" + "00" + "01" + "00";
    private static final int GMS_GUILD_ID = 0x2A;
    private static final int GMS_GUILD_LEVEL = 10;
    private static final int GMS_MEMBERS = 96;
    private static final int GMS_MEMBER_LEVEL = 261;
    private static final int GMS_MASTER_ID = 1;
    private static final String GMS_NOTICE =
            "9/9/0/15 GSkills\r\nSweats and Gamers\r\nCULV Required!!!\r\nDiscord in Bulletin Board";

    private static Guild recruitingGuild() {
        Guild guild = new Guild(true);
        guild.setId(GMS_GUILD_ID);
        guild.setName("Rebirth");
        guild.setLevel(GMS_GUILD_LEVEL);
        guild.setNotice(GMS_NOTICE);
        guild.setAppliable(true);
        for (int i = 0; i < GMS_MEMBERS; i++) {
            GuildMember member = new GuildMember(guild);
            member.setCharID(GMS_MASTER_ID + i);
            member.setName(i == 0 ? "Erjungus" : "Member" + i);
            member.setLevel(GMS_MEMBER_LEVEL);
            guild.getMembers().add(member);
            if (i == 0) {
                guild.setLeader(member);
            }
        }
        return guild;
    }

    private static byte[] bytes(String hex) {
        byte[] b = new byte[hex.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    @Test
    public void aRecruitingGuildInTheWindowsFirstList() {
        String expected = "6C01" + WINDOW_OPENING_REQUEST
                + "00000000" // featured
                + "01000000"
                + "2A000000" + "0A" + "0700" + "52656269727468" + "0800" + "45726A756E677573"
                + "6000" + "0501" + "01"
                + "00" // GMS: 01, the same byte as the guild's own window, which we send as 0 there too
                + "5000" + "392F392F302F31352047536B696C6C730D0A53776561747320616E642047616D6572730D0A"
                + "43554C562052657175697265642121210D0A446973636F726420696E2042756C6C6574696E20426F617264"
                + "00000000" // GMS: 08010000, the same int as the guild's own window, which we send as 0 there too
                + "00";
        PacketBytes.assertBytes(expected, WvsContext.guildSearchResult(bytes(WINDOW_OPENING_REQUEST), List.of(),
                List.of(recruitingGuild())));
    }
}
