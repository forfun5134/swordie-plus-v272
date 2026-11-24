package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.guild.result.GuildRequestType;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.social.module.GuildModule;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import org.mockito.Mockito;

import static org.mockito.Mockito.mock;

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

    private static InPacket settings(int joinType, int reqLevel, String notice) {
        byte[] text = notice.getBytes(StandardCharsets.US_ASCII);
        ByteBuffer body = ByteBuffer.allocate(1 + 4 + 2 + text.length + 1).order(ByteOrder.LITTLE_ENDIAN);
        body.put((byte) joinType).putInt(reqLevel).putShort((short) text.length).put(text).put((byte) 1);
        return new InPacket(body.array());
    }

    private static Guild guildOf(GuildMember[] master) {
        Guild guild = new Guild(true);
        GuildMember gm = new GuildMember(guild);
        gm.setCharID(7);
        guild.addMember(gm);
        master[0] = gm;
        return guild;
    }

    @Test
    public void aJoinTypeTheWindowDoesNotHaveIsRefused() {
        Char chr = mock(Char.class);
        Mockito.when(chr.getId()).thenReturn(7);
        GuildMember[] master = new GuildMember[1];
        Guild guild = guildOf(master);
        guild.setJoinType(Guild.JOIN_REQUESTS);

        GuildModule.handleJoinSettings(settings(Guild.JOIN_AUTO + 1, 10, "Hi"), chr, guild);
        Assert.assertEquals(Guild.JOIN_REQUESTS, guild.getJoinType());
        GuildModule.handleJoinSettings(settings(-1, 10, "Hi"), chr, guild);
        Assert.assertEquals(Guild.JOIN_REQUESTS, guild.getJoinType());
        GuildModule.handleJoinSettings(settings(Guild.JOIN_AUTO, 10, "Hi"), chr, guild);
        Assert.assertEquals("the master's own change is kept", Guild.JOIN_AUTO, guild.getJoinType());
    }
}
