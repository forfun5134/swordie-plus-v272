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

    /** A lookup walking a stat's Indie options (no lock) while one of them runs out and another is put. */
    @Test
    public void indieOptionsCanBeReadWhileTheyChange() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option first = new Option(10, -1, 60000);
        first.setInMillis(true);
        Option second = new Option(20, -2, 60000);
        second.setInMillis(true);
        tsm.putCharacterStatValue(IndieMHP, first, true);
        tsm.putCharacterStatValue(IndieMHP, second, true);

        int seen = 0;
        for (Option o : tsm.getOptions(IndieMHP)) {
            seen++;
            if (seen == 1) {
                tsm.removeIndieStat(IndieMHP, first);
                Option third = new Option(30, -3, 60000);
                third.setInMillis(true);
                tsm.putCharacterStatValue(IndieMHP, third, true);
            }
        }

        Assert.assertEquals("the walk saw the options as they were", 2, seen);
        Assert.assertNull(tsm.getOptByCTSAndSkill(IndieMHP, -1));
        Assert.assertNotNull(tsm.getOptByCTSAndSkill(IndieMHP, -2));
        Assert.assertNotNull(tsm.getOptByCTSAndSkill(IndieMHP, -3));
    }
}
