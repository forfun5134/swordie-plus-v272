package net.swordie.ms.handlers.social;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.GuildMember;
import net.swordie.ms.client.guild.result.GuildRequestType;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.social.module.GuildModule;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * The check-in gave 30 (GMS 60: gms-1111-v272-1111-night 2234 Channel 1 23:51:59.838 and 23:52:14.577,
 * member commitment 60/60, guild points +60, GGP +18 = 60 * 0.3) and the Attendance window's request 1 was logged as
 * unhandled (no GMS log of it, so no answer).
 */
public class GuildCheckInV272Test {
    @Rule public StandInDatabase db = new StandInDatabase();

    @Test public void aCheckInIsWorthSixtyContribution() {
        assertEquals(60, GuildModule.CHECK_IN_CONTRIBUTION);
    }

    @Test public void theCheckInGivesTheMemberSixtyAndTheGuildSixtyPointsAndEighteenGgp() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        List<Packet> sent = new ArrayList<>();
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) { sent.add(packet); }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.getAvatarData().getCharacterStat().setHp(100);
        Guild guild = new Guild(true);
        guild.setId(0xE5);
        guild.setLevel(2);
        GuildMember gm = new GuildMember(guild);
        gm.setCharID(chr.getId());
        guild.addMember(gm);
        int points = guild.getPoints();
        int ggp = guild.getGgp();

        GuildModule.handleCheckIn(chr, guild, gm);

        GuildMember member = guild.getMemberByCharID(chr.getId());
        assertNotNull(member);
        assertEquals(60, member.getCommitment());
        assertEquals(60, member.getDayCommitment());
        assertEquals(points + 60, guild.getPoints());
        assertEquals(ggp + 18, guild.getGgp());
    }

    @Test public void requestOneIsTakenSilently() {
        Char chr = mock(Char.class);
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        // the logged request: 01 00 00 00 03 00 00 00 26 01 00 00 2A 01 00 00 14 02 00 00
        byte[] logged = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(1).putInt(3).putInt(0x126).putInt(0x12A).putInt(0x214).array();

        GuildHandler.handleGuildRequest(client, new InPacket(logged));

        verify(client, never()).write(any(Packet.class));
        verify(chr, never()).write(any(OutPacket.class));
        assertEquals(1, GuildRequestType.V272_CHARACTER_LIST);
        assertEquals("not mapped to a v271 request", -1, GuildRequestType.v271FromV272(GuildRequestType.V272_CHARACTER_LIST));
    }
}
