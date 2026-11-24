package net.swordie.ms.client.guild;

import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

/**
 * A guild's join settings in the recruitment list against GMS v272 (gms-1111-v272-lethe-friend, 2016 Channel 1,
 * 20:16:40.750 GUILD_SEARCH_RESULT, the guild "Inspectors": open, join type 2, Lv. 260).
 */
public class GuildSearchSettingsTest {

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static Guild guild(int joinType, boolean open) {
        Guild guild = new Guild(true);
        guild.setJoinType(joinType);
        guild.setAppliable(open);
        return guild;
    }

    @Test
    public void theListCarriesTheJoinTypeAndLevel() {
        Guild guild = guild(Guild.JOIN_AUTO, true);
        guild.setReqLevel(260);
        guild.setNotice("aiming for 15/15/15\r\nculv/flag much appreciated");
        OutPacket out = new OutPacket();

        guild.encodeSearchSettings(out);

        Assert.assertEquals("01022F0061696D696E6720666F722031352F31352F31350D0A63756C762F666C6167206D756368206170"
                + "7072656369617465640401000000", hex(out.getData()));
    }

    @Test
    public void joinTypesDecideRequestsAndAutoJoin() {
        Assert.assertTrue(guild(Guild.JOIN_REQUESTS, false).acceptsJoinRequests());
        Assert.assertFalse(guild(Guild.JOIN_REQUESTS, false).isAutoJoin());
        Assert.assertTrue(guild(Guild.JOIN_AUTO, false).acceptsJoinRequests());
        Assert.assertTrue(guild(Guild.JOIN_AUTO, false).isAutoJoin());
        Assert.assertFalse(guild(Guild.JOIN_DISALLOWED, true).acceptsJoinRequests());
        Assert.assertEquals(0, Guild.JOIN_DISALLOWED);
    }
}
