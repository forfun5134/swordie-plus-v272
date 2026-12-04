package net.swordie.ms.client.character

import net.swordie.ms.Server
import net.swordie.ms.client.Account
import net.swordie.ms.client.character.items.Inventory
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.world.World
import org.apache.logging.log4j.LogManager
import java.util.concurrent.locks.ReentrantLock

/** Serializes gift publication with character saving and economic mutation.
 * Economic writes acquire this before inventory monitors. Packet dispatch must NOT retain it
 * across combat handlers, which can acquire mob monitors also held by scheduled damage.
 * Do not wait for client input while holding it.
 * Only Heroic worlds use it: a character, account or item of another world never takes it.
 * Calls into other systems that take their own locks (extension hooks) go through [afterUnlock]. */
object CharacterMutation {

    private val log = LogManager.getLogger(CharacterMutation::class.java)

    @JvmField
    val LOCK: ReentrantLock = MutationLock()

    private val deferred: ThreadLocal<MutableList<Runnable>> = ThreadLocal.withInitial { ArrayList() }

    /** Runs [task] now, or once this thread has released the lock if it holds it. */
    @JvmStatic
    fun afterUnlock(task: Runnable) {
        if (LOCK.isHeldByCurrentThread) {
            deferred.get().add(task)
        } else {
            task.run()
        }
    }

    private fun runDeferred() {
        val tasks = deferred.get()
        while (tasks.isNotEmpty()) {
            val task = tasks.removeAt(0)
            try {
                task.run()
            } catch (e: RuntimeException) {
                log.error("A task deferred past the character mutation lock failed", e)
            }
        }
    }

    private class MutationLock : ReentrantLock() {
        override fun unlock() {
            super.unlock()
            if (!isHeldByCurrentThread) {
                runDeferred()
            }
        }
    }

    @JvmStatic
    fun quarantine(chr: Char) {
        assertHeld()
        chr.setGiftCommitUncertain(true)
    }

    @JvmStatic
    fun canSave(chr: Char): Boolean {
        assertHeld()
        return !chr.isGiftCommitUncertain()
    }

    /** Reads the flag without the lock: it is volatile and only set under the lock. */
    @JvmStatic
    fun isQuarantined(chr: Char): Boolean {
        return chr.isGiftCommitUncertain()
    }

    @JvmStatic
    fun requireMutable(chr: Char) {
        assertHeld()
        if (chr.isGiftCommitUncertain()) throw IllegalStateException("Gift commit is being reconciled; reconnect before changing this character")
    }

    private fun assertHeld() {
        if (!LOCK.isHeldByCurrentThread) throw IllegalStateException("Character mutation lock required")
    }

    /** @return whether the character is in a Heroic world (its client's world, else its account's) */
    @JvmStatic
    fun guards(chr: Char?): Boolean {
        if (chr == null) {
            return false
        }
        val world = chr.world
        if (world != null) {
            return world.isReboot
        }
        return guards(chr.account)
    }

    /** @return whether the account is in a Heroic world (its logged-in character's, else the account's world) */
    @JvmStatic
    fun guards(account: Account?): Boolean {
        if (account == null) {
            return false
        }
        val current = account.currentChr
        if (current != null && current.world != null) {
            return current.world!!.isReboot
        }
        val world = Server.getInstance().getWorldById(account.worldId)
        return world != null && world.isReboot
    }

    /**
     * @return whether the item's character is in a Heroic world; an item no character holds (storage, a deleted
     * item) counts as Heroic while the server runs a Heroic world
     */
    @JvmStatic
    fun guards(item: Item?): Boolean {
        val inventory: Inventory? = item?.getInventory()
        if (inventory != null && inventory.chr != null) {
            return guards(inventory.chr)
        }
        return anyHeroicWorld()
    }

    /** @return whether this server runs a Heroic world */
    @JvmStatic
    fun anyHeroicWorld(): Boolean {
        for (world in Server.getInstance().getWorlds()) {
            if (world.isReboot) {
                return true
            }
        }
        return false
    }

    /** Takes the lock when guarded. @return whether it was taken, for [unlock] */
    @JvmStatic
    fun lock(guarded: Boolean): Boolean {
        if (guarded) {
            LOCK.lock()
        }
        return guarded
    }

    /** Takes the lock for a Heroic character and checks it can change. @return whether it was taken */
    @JvmStatic
    fun lockMutable(chr: Char): Boolean {
        if (!guards(chr)) {
            return false
        }
        LOCK.lock()
        try {
            requireMutable(chr)
        } catch (e: RuntimeException) {
            LOCK.unlock()
            throw e
        }
        return true
    }

    @JvmStatic
    fun unlock(held: Boolean) {
        if (held) {
            LOCK.unlock()
        }
    }
}
