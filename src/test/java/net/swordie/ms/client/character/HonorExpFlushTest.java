package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Medals of Honor picked up in a burst: the first update goes out at once, the rest once the 10 s are up. */
public class HonorExpFlushTest {
    private static final int MEDAL_HONOR_EXP = 10;
    private static final long UPDATE_MS = 10_000;

    @Test
    public void theTailOfABurstIsSentWithoutAnotherPickup() throws InterruptedException {
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));

        chr.addHonorExpQuietly(MEDAL_HONOR_EXP);
        chr.addHonorExpQuietly(MEDAL_HONOR_EXP);
        verify(chr, times(1)).write(any(OutPacket.class));

        Thread.sleep(UPDATE_MS + 1_000);

        verify(chr, times(2)).write(any(OutPacket.class));
        assertEquals(2 * MEDAL_HONOR_EXP, chr.getHonorExp());
    }
}
