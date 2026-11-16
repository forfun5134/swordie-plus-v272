package net.swordie.ms.client.character;

import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/** Serializes gift publication with character saving and economic mutation.
 * Economic writes acquire this before inventory monitors. Packet dispatch must NOT retain it
 * across combat handlers, which can acquire mob monitors also held by scheduled damage.
 * Do not wait for client input while holding it.
 * Only Heroic worlds use it: a character, account or item of another world never takes it.
 * Calls into other systems that take their own locks (extension hooks) go through {@link #afterUnlock(Runnable)}. */
public final class CharacterMutation {
    private static final Logger log = LogManager.getLogger(CharacterMutation.class);
    public static final ReentrantLock LOCK = new MutationLock();
    private static final ThreadLocal<List<Runnable>> deferred = ThreadLocal.withInitial(ArrayList::new);
    private CharacterMutation() {}

    /** Runs {@code task} now, or once this thread has released the lock if it holds it. */
    public static void afterUnlock(Runnable task) {
        if (LOCK.isHeldByCurrentThread()) {
            deferred.get().add(task);
        } else {
            task.run();
        }
    }

    private static void runDeferred() {
        List<Runnable> tasks = deferred.get();
        while (!tasks.isEmpty()) {
            Runnable task = tasks.remove(0);
            try {
                task.run();
            } catch (RuntimeException e) {
                log.error("A task deferred past the character mutation lock failed", e);
            }
        }
    }

    private static final class MutationLock extends ReentrantLock {
        @Override
        public void unlock() {
            super.unlock();
            if (!isHeldByCurrentThread()) {
                runDeferred();
            }
        }
    }

    public static void quarantine(Char chr) { assertHeld(); chr.setGiftCommitUncertain(true); }
    public static boolean canSave(Char chr) { assertHeld(); return !chr.isGiftCommitUncertain(); }
    /** Reads the flag without the lock: it is volatile and only set under the lock. */
    public static boolean isQuarantined(Char chr) {
        return chr.isGiftCommitUncertain();
    }
    public static void requireMutable(Char chr) {
        assertHeld();
        if(chr.isGiftCommitUncertain()) throw new IllegalStateException("Gift commit is being reconciled; reconnect before changing this character");
    }
    private static void assertHeld() {
        if(!LOCK.isHeldByCurrentThread()) throw new IllegalStateException("Character mutation lock required");
    }

    /** @return whether the character is in a Heroic world (its client's world, else its account's) */
    public static boolean guards(Char chr) {
        if (chr == null) {
            return false;
        }
        World world = chr.getWorld();
        if (world != null) {
            return world.isReboot();
        }
        return guards(chr.getAccount());
    }

    /** @return whether the account is in a Heroic world (its logged-in character's, else the account's world) */
    public static boolean guards(Account account) {
        if (account == null) {
            return false;
        }
        Char current = account.getCurrentChr();
        if (current != null && current.getWorld() != null) {
            return current.getWorld().isReboot();
        }
        World world = Server.getInstance().getWorldById(account.getWorldId());
        return world != null && world.isReboot();
    }

    /**
     * @return whether the item's character is in a Heroic world; an item no character holds (storage, a deleted
     * item) counts as Heroic while the server runs a Heroic world
     */
    public static boolean guards(Item item) {
        Inventory inventory = item == null ? null : item.getInventory();
        if (inventory != null && inventory.getChr() != null) {
            return guards(inventory.getChr());
        }
        return anyHeroicWorld();
    }

    /** @return whether this server runs a Heroic world */
    public static boolean anyHeroicWorld() {
        for (World world : Server.getInstance().getWorlds()) {
            if (world.isReboot()) {
                return true;
            }
        }
        return false;
    }

    /** Takes the lock when guarded. @return whether it was taken, for {@link #unlock(boolean)} */
    public static boolean lock(boolean guarded) {
        if (guarded) {
            LOCK.lock();
        }
        return guarded;
    }

    /** Takes the lock for a Heroic character and checks it can change. @return whether it was taken */
    public static boolean lockMutable(Char chr) {
        if (!guards(chr)) {
            return false;
        }
        LOCK.lock();
        try {
            requireMutable(chr);
        } catch (RuntimeException e) {
            LOCK.unlock();
            throw e;
        }
        return true;
    }

    public static void unlock(boolean held) {
        if (held) {
            LOCK.unlock();
        }
    }
}
