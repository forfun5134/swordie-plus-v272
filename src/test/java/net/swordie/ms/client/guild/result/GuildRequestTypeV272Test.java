package net.swordie.ms.client.guild.result;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The v272 type of a request is the one the handler maps back to it. */
public class GuildRequestTypeV272Test {

    @Test
    public void everyPairedRequestMapsBackToItself() {
        for (GuildRequestType type : GuildRequestType.values()) {
            int t = type.v272Type();
            if (t >= 0) {
                assertEquals(type, GuildRequestType.getByVal(GuildRequestType.fromV271(GuildRequestType.v271FromV272(t))));
            }
        }
    }

    @Test
    public void guildCreationIsTwoThenThree() {
        assertEquals(2, GuildRequestType.CheckGuildName.v272Type());
        assertEquals(3, GuildRequestType.CreateGuildAgree.v272Type());
        assertEquals(12, GuildRequestType.Withdraw.v272Type());
    }
}
