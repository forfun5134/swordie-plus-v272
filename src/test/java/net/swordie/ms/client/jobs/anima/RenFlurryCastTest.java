package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RenPlumSwordEx;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** Every Thousand Blossom Flurry cast resets the Flurry buff before the new one is set, held or not (272 End Bosses.txt 18:36:19.649). */
public class RenFlurryCastTest {

    private static final String ZEROS = "00000000000000000000000000000000";
    private static final String GMS_RESET = "A6000101" + "%s" + "01" + "00000000000000000000" + ZEROS.repeat(7)
            + "00000000040000000000000000000000" + ZEROS + "000000000000FFFFFFFF";
    private static final String NO_STATS_SENT = "00";

    private static List<OutPacket> castOnto(boolean held) {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        if (held) {
            tsm.putCharacterStatValue(RenPlumSwordEx, new Option(5, Ren.THOUSAND_BLOSSOM_FLURRY_EX, 30000), true);
            tsm.sendSetStatPacket();
            org.mockito.Mockito.clearInvocations(chr);
        }
        new Ren(chr).resetFlurryBuff(tsm);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        return sent.getAllValues();
    }

    private static void assertResetOfFlurry(OutPacket packet) {
        Assert.assertEquals(OutHeader.TEMPORARY_STAT_RESET.getValue(), packet.getHeader());
        Assert.assertEquals(String.format(GMS_RESET, NO_STATS_SENT), PacketBytes.hex(packet).replace(" ", ""));
    }

    @Test
    public void aCastWithNoBuffHeldStillResetsIt() {
        assertResetOfFlurry(castOnto(false).get(0));
    }

    @Test
    public void aCastWhileTheBuffIsHeldResetsIt() {
        assertResetOfFlurry(castOnto(true).get(0));
    }
}
