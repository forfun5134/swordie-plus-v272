package net.swordie.ms.connection;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.connection.netty.ChannelHandler;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class IdleReaperTest {

    private static EmbeddedChannel channel(int idleSeconds) {
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast(new ChannelHandler(true));
        ChannelHandler.addIdleReaper(ch.pipeline(), idleSeconds);
        return ch;
    }

    private static void waitAndRun(EmbeddedChannel ch, long ms) throws InterruptedException {
        Thread.sleep(ms);
        ch.runScheduledPendingTasks();
    }

    @Test
    public void silentChannelIsClosed() throws Exception {
        EmbeddedChannel ch = channel(1);
        waitAndRun(ch, 1300);
        assertFalse(ch.isOpen());
    }

    @Test
    public void channelThatKeepsReadingStaysOpen() throws Exception {
        EmbeddedChannel ch = channel(1);
        for (int i = 0; i < 4; i++) {
            waitAndRun(ch, 400);
            ch.writeInbound(io.netty.buffer.Unpooled.EMPTY_BUFFER);
        }
        assertTrue(ch.isOpen());
    }

    @Test
    public void channelThatSpokeOnceAndThenWaitsStaysOpen() throws Exception {
        EmbeddedChannel ch = channel(1);
        ch.writeInbound(io.netty.buffer.Unpooled.EMPTY_BUFFER);
        assertTrue(ch.pipeline().first() instanceof ChannelHandler);
        waitAndRun(ch, 1300);
        waitAndRun(ch, 1300);
        assertTrue(ch.isOpen());
    }

    @Test
    public void zeroSecondsAddsNoReaper() {
        EmbeddedChannel ch = channel(0);
        assertTrue(ch.isOpen());
        assertTrue(ch.pipeline().first() instanceof ChannelHandler);
    }
}
