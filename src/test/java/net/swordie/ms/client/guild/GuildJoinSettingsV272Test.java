package net.swordie.ms.client.guild;

import net.swordie.ms.client.guild.result.GuildRequestType;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Assert;
import org.junit.Test;

/**
 * v272 join settings: request 24 (0x1434e5f50) and the reply, GUILD_RESULT 123 (0x1460a8fa0 label 0x48 -> 0x1408d5e90).
 * The guild data carries the same settings after the open flag (GMS: join type 2, level 101, GuildDataV272GoldenTest).
 */
public class GuildJoinSettingsV272Test {

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void theReplyCarriesTheNewSettings() {
        Guild guild = new Guild(true);
        guild.setId(0xE5);
        guild.setJoinType(2);
        guild.setReqLevel(101);
        guild.setNotice("Hi");
        guild.setAppliable(true);
        GuildMember gm = new GuildMember(guild);
        gm.setCharID(0xC71368);

        String actual = hex(WvsContext.guildResult(GuildResult.joinSettingsDone(guild, gm)).getData());

        Assert.assertEquals("E500" + "7B000000" + "E5000000" + "6813C700" + "02" + "65000000" + "0200" + "4869" + "01",
                actual);
    }

    @Test
    public void requestTwentyFourIsTheJoinSettings() {
        Assert.assertEquals(24, GuildRequestType.V272_JOIN_SETTINGS);
    }
}
