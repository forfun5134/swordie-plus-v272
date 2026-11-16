package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Assert;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicReference;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieMHP;
import static org.mockito.Mockito.mock;

/** Buffs added and removed on one thread while another encodes them. */
public class TemporaryStatManagerLockTest {

    @Test(timeout = 30000)
    public void encodingWhileStatsChangeNeverFailsAndEndsEmpty() throws Exception {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread writer = new Thread(() -> {
            try {
                for (int i = 1; i <= 500; i++) {
                    Option o = new Option(10, -i, 60000);
                    o.setInMillis(true);
                    tsm.putCharacterStatValue(IndieMHP, o, true);
                    tsm.removeIndieStat(IndieMHP, o);
                }
            } catch (Throwable t) {
                failure.compareAndSet(null, t);
            }
        });
        Thread reader = new Thread(() -> {
            try {
                while (writer.isAlive()) {
                    synchronized (tsm.getStatLock()) {
                        V271RemoteStats.encode(new OutPacket(), tsm, tsm.getCurrentStats());
                    }
                    Thread.yield();
                }
            } catch (Throwable t) {
                failure.compareAndSet(null, t);
            }
        });
        writer.start();
        reader.start();
        writer.join();
        reader.join();
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        Assert.assertFalse(tsm.hasStat(IndieMHP));
        Assert.assertNotNull(WvsContext.temporaryStatSet(tsm));
    }
}
