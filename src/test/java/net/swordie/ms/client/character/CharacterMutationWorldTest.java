package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Only Heroic worlds serialize character changes on CharacterMutation.LOCK; other worlds never wait on it. */
public class CharacterMutationWorldTest {
    private static final int WAIT_SECONDS = 5;

    @Rule public StandInDatabase db = new StandInDatabase();

    @Test
    public void onlyHeroicCharactersAreGuarded() {
        assertFalse(CharacterMutation.guards(WorldTestUtil.player(WorldType.Normal)));
        assertTrue(CharacterMutation.guards(WorldTestUtil.player(WorldType.Reboot)));
        assertFalse(CharacterMutation.guards((Char) null));
    }

    @Test
    public void anOrdinaryCharacterChangesWhileTheLockIsHeld() throws Exception {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        ExecutorService holder = Executors.newSingleThreadExecutor();
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try {
            holder.submit(() -> {
                CharacterMutation.LOCK.lock();
                try {
                    held.countDown();
                    release.await(WAIT_SECONDS, TimeUnit.SECONDS);
                } finally {
                    CharacterMutation.LOCK.unlock();
                }
                return null;
            });
            assertTrue(held.await(WAIT_SECONDS, TimeUnit.SECONDS));
            boolean locked = CharacterMutation.lockMutable(chr);
            CharacterMutation.unlock(locked);
            assertFalse(locked);
            assertFalse(CharacterMutation.LOCK.isHeldByCurrentThread());
            assertEquals(0, CharacterMutation.LOCK.getHoldCount());
        } finally {
            release.countDown();
            holder.shutdownNow();
        }
    }
}
