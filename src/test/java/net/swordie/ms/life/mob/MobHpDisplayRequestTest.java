package net.swordie.ms.life.mob;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.MobPatternHandler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Method;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * In 1595: the client sends the object id of the boss it shows (4 bytes); GMS answers the sender with the MobHPTag field
 * effect and MOB_HP_INDICATOR of that mob (gms-1111-v272-lethe-friend 2026-11-11 2016 Channel 1.txt 20:28:24.248: 3E 69 40 00,
 * then FIELD_EFFECT MobHPTag and MOB_HP_INDICATOR 3E 69 40 00 60 00 00 00 00 00 36 ms later).
 */
public class MobHpDisplayRequestTest {
    @Test
    public void opcode1595IsTheRequestAndHasAHandler() throws Exception {
        assertEquals(InHeader.MOB_HP_DISPLAY_REQUEST, InHeader.getInHeaderByOp((short) 1595));
        Method m = MobPatternHandler.class.getMethod("handleMobHpDisplayRequest", Char.class, InPacket.class);
        assertEquals(InHeader.MOB_HP_DISPLAY_REQUEST, m.getAnnotation(Handler.class).op());
    }

    @Test
    public void indicatorBytesAreTheGmsOnes() {
        assertEquals("3E69400060000000" + "0000", HexFormat.of().withUpperCase().formatHex(
                MobPool.hpIndicator(0x40693E, 0x60).getData(), 2, 12));
    }

    @Test
    public void theSenderGetsTheTagAndTheIndicatorAtTheCurrentHp() {
        MobInfo info = mock(MobInfo.class);
        when(info.isBoss()).thenReturn(true);
        when(info.getHpTagColor()).thenReturn(1);
        when(info.getHpTagBgcolor()).thenReturn(5);
        Mob mob = spy(new Mob(8500011));
        doReturn(info).when(mob).getMobInfo();
        mob.setObjectId(0x40693E);
        mob.setMaxHp(1000);
        mob.setHp(960);
        Client client = mock(Client.class);
        Char chr = new Char();
        chr.setClient(client);

        mob.sendHpDisplayTo(chr);

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(client, times(2)).write(sent.capture());
        List<OutPacket> packets = sent.getAllValues();
        assertEquals(OutHeader.FIELD_EFFECT.getValue(), packets.get(0).getHeader());
        assertEquals(OutHeader.MOB_HP_INDICATOR.getValue(), packets.get(1).getHeader());
        assertEquals(96, packets.get(1).getData()[6]);
    }
}
