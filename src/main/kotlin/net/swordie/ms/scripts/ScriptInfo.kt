package net.swordie.ms.scripts

import net.swordie.ms.enums.InGameDirectionAsk
import net.swordie.ms.life.mob.Mob
import java.util.LinkedList
import java.util.Queue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import javax.script.Bindings
import javax.script.Invocable

/**
 * Created on 2/19/2018.
 */
class ScriptInfo {

    private var scriptType: ScriptType? = null
    private var bindings: Bindings? = null
    private var parentID: Int = 0
    private var scriptName: String = ""
    private var invocable: Invocable? = null
    private val lock = java.lang.Object()
    private var responses: Queue<Any?> = LinkedList()
    private var objectID: Int = 0
    private var fileDir: String? = null
    private var isActive: Boolean = false

    constructor(scriptType: ScriptType?, bindings: Bindings?, parentID: Int, scriptName: String) {
        this.scriptType = scriptType
        this.parentID = parentID
        this.scriptName = scriptName
        this.bindings = bindings
    }

    constructor(
        scriptType: ScriptType?,
        bindings: Bindings?,
        parentID: Int,
        scriptName: String,
        invocable: Invocable?,
    ) {
        this.scriptType = scriptType
        this.bindings = bindings
        this.parentID = parentID
        this.scriptName = scriptName
        this.invocable = invocable
    }

    fun getScriptType(): ScriptType? = scriptType

    fun setScriptType(scriptType: ScriptType?) {
        this.scriptType = scriptType
    }

    fun getBindings(): Bindings? = bindings

    fun setBindings(bindings: Bindings?) {
        this.bindings = bindings
    }

    fun getParentID(): Int = parentID

    fun setParentID(parentID: Int) {
        this.parentID = parentID
    }

    fun getScriptName(): String = scriptName

    fun setScriptName(scriptName: String) {
        this.scriptName = scriptName
    }

    fun getInvocable(): Invocable? = invocable

    fun setInvocable(invocable: Invocable?) {
        this.invocable = invocable
    }

    fun isActive(): Boolean = isActive

    fun setActive(active: Boolean) {
        isActive = active
    }

    fun reset() {
        watchingMobs = false
        mobDeaths.clear()
        addResponse(null)
        setParentID(0)
        setScriptName("")
        setInvocable(null)
        setActive(false)
    }

    fun getObjectID(): Int = objectID

    fun setObjectID(objectID: Int) {
        this.objectID = objectID
    }

    private val mobDeaths = LinkedBlockingQueue<Mob>()

    @Volatile
    private var watchingMobs: Boolean = false

    /** Queues a mob death; ignored unless the script has called waitForMobDeath. */
    fun addResponseMob(mob: Mob?) {
        if (watchingMobs && mobDeaths.size < 1000) {
            mobDeaths.offer(mob)
        }
    }

    fun awaitResponseMob(timeoutMs: Long): Mob? {
        watchingMobs = true
        return try {
            mobDeaths.poll(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (e: InterruptedException) {
            null
        }
    }

    fun addResponse(response: Any?) {
        synchronized(lock) {
            if (response == null || responses.size > 1000) {
                responses.clear()
            }
            responses.add(response)
            lock.notifyAll()
        }
    }

    /** Whether the script is waiting for the player to answer a dialog right now. */
    @Volatile
    private var waiting: Boolean = false

    // An acknowledged direction command is owned by this script invocation.
    private var expectedDirection: InGameDirectionAsk? = null
    private var directionDelivered: Boolean = false

    fun expectDirection(expected: InGameDirectionAsk?) {
        synchronized(lock) {
            expectedDirection = expected
            directionDelivered = false
        }
    }

    fun acceptDirection(type: InGameDirectionAsk?, success: Boolean): Boolean {
        synchronized(lock) {
            if (expectedDirection == null) {
                return false
            }
            if (type == expectedDirection && success && !directionDelivered) {
                directionDelivered = true
                addResponse(type)
            }
            return true
        }
    }

    fun isWaiting(): Boolean = waiting

    /** How many times the script has waited for an answer (automated runs answer each wait once). */
    @Volatile
    private var waits: Int = 0

    fun getWaitCount(): Int = waits

    fun awaitResponse(): Any? = awaitResponse(RESPONSE_WAIT_TIME.toLong())

    /** Waits at most the given time for an answer; null if none came (a scene's skip button answers early). */
    fun awaitResponse(timeoutMs: Long): Any? {
        waits++ // only the script's own thread waits
        waiting = true
        return try {
            awaitResponse0(timeoutMs)
        } finally {
            waiting = false
        }
    }

    private fun awaitResponse0(timeoutMs: Long): Any? {
        synchronized(lock) {
            val end = System.currentTimeMillis() + timeoutMs
            while (responses.isEmpty()) {
                val left = end - System.currentTimeMillis()
                if (left <= 0) {
                    break
                }
                try {
                    lock.wait(left)
                } catch (e: InterruptedException) {
                    // intended
                    break
                }
            }
            return responses.poll()
        }
    }

    fun setFileDir(fileDir: String?) {
        this.fileDir = fileDir
    }

    fun getFileDir(): String? = fileDir

    companion object {
        private const val RESPONSE_WAIT_TIME = 1000 * 60 * 10 // 10 minutes
    }
}
