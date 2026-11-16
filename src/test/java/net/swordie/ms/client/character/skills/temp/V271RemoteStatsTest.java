package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.Util;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Another player's buff block: the enter packet byte for byte as GMS sends it for a player with no buffs, a set with only
 * its own stats, the speed byte at the end (100 + speed, held between 100 and 255) and the reset mask's trailing byte.
 */
public class V271RemoteStatsTest {

    /**
     * A player with no buffs on GMS (271.4 night halloween map.txt 20:35:42.332): the block from the mask to the int
     * after the speed byte.
     */
    private static final String GMS_ENTER_BLOCK =
            "0000000000402D06E005180000000000000000000000000000FF01000000000000000000000000000000000000000000"
            + "000004000000000000004000000000000000000000000000000000000000000000002C04000010040200000000004000"
            + "000000000011000004000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000FFFFFFFF00000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000009000000000000000000000000000000"
            + "018402000000000100000000000000000000000184020000000002000000000000000000000001840200000300000000"
            + "0000000000000001840200000161F6873600000400000000000000000000000184020000000000000000000000000000"
            + "000000000500000000000000000000000184020000000006000000000000000000000001840200000000070000000000"
            + "00000000000001840200000800000000000000000000000184020000000000000000000000000000000000000E000000"
            + "2E0000000000000030000000000000003200000000000000330000000000000035000000000000003900000000000000"
            + "3A0000000000000045000000000000004600000000000000470000000000000048000000000000004A00000000000000"
            + "530000000000000054000000000000006400000000";
    /** Where that block has the group times (ms since the last change; the one at 349 is a clock). */
    private static final int[] GROUP_TIME_OFFSETS = {289, 308, 327, 344, 349, 368, 401, 420, 439, 456};

    @Test
    public void noBonusIsBaseSpeed() {
        Assert.assertEquals(100, V271RemoteStats.speedByte(0));
    }

    @Test
    public void speedBonusAddsToTheBase() {
        Assert.assertEquals(140, V271RemoteStats.speedByte(40));
    }

    @Test
    public void speedStaysInByteRange() {
        Assert.assertEquals(100, V271RemoteStats.speedByte(-30));
        Assert.assertEquals(255, V271RemoteStats.speedByte(300));
    }

    @Test
    public void resetIsTheMaskAndTheTrailingByte() {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(tsm.getRemovedStats()).thenReturn(new EnumMap<>(Map.of(CharacterTemporaryStat.MobZoneState, List.of(new Option()))));
        OutPacket out = new OutPacket(0);
        V271RemoteStats.encodeReset(out, tsm);
        byte[] bytes = out.getData();
        Assert.assertEquals(V271LocalStats.MASK_INTS * 4 + 3, bytes.length);
        Assert.assertEquals(1, bytes[bytes.length - 1]);
    }

    @Test
    public void enterBlockIsWhatGmsSendsForAPlayerWithNoBuffs() {
        OutPacket out = new OutPacket(0);
        V271RemoteStats.encodeEnter(out, mock(TemporaryStatManager.class), new EnumMap<>(CharacterTemporaryStat.class));
        byte[] ours = Arrays.copyOfRange(out.getData(), 2, out.getData().length);
        byte[] gms = Util.getByteArrayByString(GMS_ENTER_BLOCK);
        for (int at : GROUP_TIME_OFFSETS) {
            Arrays.fill(ours, at, at + 4, (byte) 0);
            Arrays.fill(gms, at, at + 4, (byte) 0);
        }
        Assert.assertEquals(Util.readableByteArray(gms), Util.readableByteArray(ours));
    }

    @Test
    public void aSetCarriesOnlyItsOwnStats() {
        OutPacket out = new OutPacket(0);
        V271RemoteStats.encode(out, mock(TemporaryStatManager.class), new EnumMap<>(CharacterTemporaryStat.class));
        byte[] bytes = out.getData();
        for (int i = 2; i < 2 + V271LocalStats.MASK_INTS * 4; i++) {
            Assert.assertEquals(0, bytes[i]);
        }
        Assert.assertEquals(2 + V271LocalStats.MASK_INTS * 4 + 3 + 4 + 16 + 4 + 4 + 1, bytes.length);
    }
}
