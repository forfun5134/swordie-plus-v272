package net.swordie.ms.client.character;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.world.World;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Code holding the character mutation lock never waits on a lock whose holders take the mutation lock. */
public class CharacterMutationLockOrderTest {

    private static Thread start(Runnable r) {
        Thread t = new Thread(r);
        t.setDaemon(true);
        t.start();
        return t;
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    public void mesosSpentHookRunsAfterTheLockSoAnOppositeOrderHolderGoesOn() throws Exception {
        Object roster = new Object();
        Char spender = new Char();
        AtomicBoolean hookUnderLock = new AtomicBoolean();
        CountDownLatch hookRan = new CountDownLatch(1);
        ServerHooks.register(new ServerHooks.Hooks() {
            @Override
            public void onMesosSpent(Char chr, long amount, String sink) {
                if (chr != spender) {
                    return;
                }
                hookUnderLock.set(CharacterMutation.LOCK.isHeldByCurrentThread());
                synchronized (roster) {
                    hookRan.countDown();
                }
            }
        });
        CountDownLatch mutationHeld = new CountDownLatch(1);
        CountDownLatch rosterHeld = new CountDownLatch(1);
        Thread questReward = start(() -> {
            CharacterMutation.LOCK.lock();
            try {
                mutationHeld.countDown();
                await(rosterHeld);
                ProgressionLog.spending(ProgressionLog.Sink.TRANSFER, () -> ProgressionLog.onMesosSpent(spender, 5));
            } finally {
                CharacterMutation.LOCK.unlock();
            }
        });
        AtomicBoolean botMakerLocked = new AtomicBoolean();
        Thread botMaker = start(() -> {
            synchronized (roster) {
                rosterHeld.countDown();
                await(mutationHeld);
                try {
                    if (CharacterMutation.LOCK.tryLock(3, TimeUnit.SECONDS)) {
                        botMakerLocked.set(true);
                        CharacterMutation.LOCK.unlock();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        botMaker.join(10_000);
        questReward.join(10_000);
        assertTrue("deadlock: the roster holder never got the mutation lock", botMakerLocked.get());
        assertTrue(hookRan.await(1, TimeUnit.SECONDS));
        assertFalse(hookUnderLock.get());
    }

    @Test
    public void deferredTasksRunInOrderOnceTheOutermostHoldEnds() {
        List<Integer> ran = new ArrayList<>();
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.LOCK.lock();
            try {
                CharacterMutation.afterUnlock(() -> ran.add(1));
            } finally {
                CharacterMutation.LOCK.unlock();
            }
            CharacterMutation.afterUnlock(() -> ran.add(2));
            assertTrue(ran.isEmpty());
        } finally {
            CharacterMutation.LOCK.unlock();
        }
        assertEquals(List.of(1, 2), ran);
        CharacterMutation.afterUnlock(() -> ran.add(3));
        assertEquals(List.of(1, 2, 3), ran);
    }

    @Test
    public void aNewItemNoOneHoldsChangesWhileAnotherThreadHoldsTheLock() throws Exception {
        World heroic = mock(World.class);
        when(heroic.isReboot()).thenReturn(true);
        Server.getInstance().getWorlds().add(heroic);
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Thread holder = start(() -> {
            CharacterMutation.LOCK.lock();
            try {
                held.countDown();
                release.await(30, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                CharacterMutation.LOCK.unlock();
            }
        });
        try {
            await(held);
            CountDownLatch made = new CountDownLatch(1);
            start(() -> {
                Item item = new Item();
                item.setQuantity(3);
                item.setBagIndex(1);
                made.countDown();
            });
            assertTrue("a new item waited on the mutation lock", made.await(3, TimeUnit.SECONDS));
        } finally {
            release.countDown();
            holder.join(5000);
            Server.getInstance().getWorlds().remove(heroic);
        }
    }
}
