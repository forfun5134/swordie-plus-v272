package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.ItemBuffs;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.util.Util;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collections;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.Morph;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Cancelling a morph potion on GMS v272 (use-items.txt 12:23:14.425): the request names the buff by
 * -itemId, GMS answers with TEMPORARY_STAT_RESET of Morph then STAT_CHANGED (12:23:14.468, 12:23:14.511).
 */
public class ItemBuffCancelGoldenTest {

    /** Item.wz Consume/0221.img/02213045/spec: morph 146, time 600000. */
    private static final int MORPH_POTION = 2213045;
    private static final int MORPH_POTION_MORPH = 146;
    private static final int MORPH_POTION_TIME = 600000;
    private static final String GMS_CANCEL_REQUEST = "4B 3B DE FF";
    private static final String GMS_RESET = "A6 00 " +
            "01 01 03 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 " +
            "00 00 00 00 00 10 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 " +
            "00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 " +
            "00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 " +
            "00 00 00 00 10 FF FF FF FF";
    private static final String GMS_STAT_CHANGED = "A4 00 00 00 03 00 00 00 00 00 00 00 00 01 11 00";
    /** The count byte of TEMPORARY_STAT_RESET and STAT_CHANGED: GMS repeats the reset's (03) in the STAT_CHANGED after it. */
    private static final int COUNT_BYTE = 4;
    private static final byte GMS_CLIENT_STAT_COUNT = 3;
    /** The stat change points GMS used: the Morph reset's moving byte, then STAT_CHANGED. */
    private static final byte RESET_POINT = 0x10;
    private static final byte STAT_CHANGED_POINT = 0x11;

    private static String blank(String hex, int index) {
        return with(hex, index, "..");
    }

    private static String with(String hex, int index, String value) {
        String[] b = hex.trim().split(" ");
        b[index] = value;
        return String.join(" ", b);
    }

    private static String at(String hex, int index) {
        return hex.trim().split(" ")[index];
    }

    @Test
    public void theGmsCancelRemovesTheMorphAndResetsIt() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getClientStatCount()).thenAnswer(i -> tsm.getClientStatCount());
        Option morph = new Option(ItemBuffs.reasonOf(MORPH_POTION), MORPH_POTION_TIME);
        morph.nOption = MORPH_POTION_MORPH;
        tsm.putCharacterStatValue(Morph, morph);
        tsm.sendSetStatPacket();
        clearInvocations(chr);
        when(chr.nextStatChangePoint()).thenReturn(RESET_POINT, STAT_CHANGED_POINT);

        ItemHandler.handleUserStatChangeItemCancelRequest(chr, new InPacket(Util.getByteArrayByString(GMS_CANCEL_REQUEST)));

        Assert.assertFalse(tsm.hasStat(Morph));
        ArgumentCaptor<OutPacket> captor = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(captor.capture());
        List<OutPacket> sent = captor.getAllValues();
        Assert.assertEquals(2, sent.size());
        String reset = PacketBytes.hex(sent.get(0));
        Assert.assertEquals(blank(GMS_RESET, COUNT_BYTE), blank(reset, COUNT_BYTE));
        Assert.assertEquals(at(GMS_RESET, COUNT_BYTE), at(GMS_STAT_CHANGED, COUNT_BYTE));
        Assert.assertEquals(with(GMS_STAT_CHANGED, COUNT_BYTE, at(reset, COUNT_BYTE)), PacketBytes.hex(sent.get(1)));
        Assert.assertEquals(at(reset, COUNT_BYTE), String.format("%02X", tsm.getClientStatCount()));
    }

    @Test
    public void theStatChangedAfterTheResetMatchesGms() {
        Assert.assertEquals(GMS_STAT_CHANGED, PacketBytes.hex(WvsContext.statChanged(
                Collections.emptyMap(), false, GMS_CLIENT_STAT_COUNT, STAT_CHANGED_POINT, (short) 0)));
    }
}
