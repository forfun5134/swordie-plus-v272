package net.swordie.ms.scripts

import net.swordie.ms.life.npc.NpcMessageType
import net.swordie.ms.life.npc.NpcScriptInfo

/**
 * @author Sjonnie
 * Created on 9/9/2018.
 */
class ScriptMemory {

    private val memory: MutableList<NpcScriptInfo> = ArrayList()

    private var position: Int = 0

    fun getMemory(): MutableList<NpcScriptInfo> = memory

    private fun getPosition(): Int = position

    private fun setPosition(position: Int) {
        this.position = position
    }

    /**
     * Returns the previous script info according to the current position (or null if we don't have it).
     * Automatically decrements the position.
     * @return previous script info
     */
    fun getPreviousScriptInfo(): NpcScriptInfo? {
        if (getPosition() <= 0) {
            return null
        }

        if (getPosition() > 1) {
            setPosition(getPosition() - 2)
        } else if (getPosition() == 1) {
            setPosition(0)
        }
        val nsi = if (isInMemory()) getMemory()[getPosition()] else null
        if (getPosition() < getMemory().size) {
            setPosition(getPosition() + 1)
        }
        return nsi
    }

    /**
     * Returns the previous script info according to the current position (or null if we don't have it).
     * Automatically decrements the position.
     * @return previous script info
     */
    fun getNextScriptInfo(): NpcScriptInfo? {
        val nsi = if (isInMemory()) getMemory()[getPosition()] else null
        if (getPosition() < getMemory().size) {
            setPosition(getPosition() + 1)
        }
        return nsi
    }

    /**
     * Checks if the current position corresponds to something in memory.
     * @return if we're in memory
     */
    fun isInMemory(): Boolean = getPosition() < getMemory().size

    /**
     * Adds a new entry to the memory. Automatically increments the position. Will clear the memory if it has no prev button.
     * @param nsi the info to add
     */
    fun addMemoryInfo(nsi: NpcScriptInfo) {
        // another script's dispose on this character can reset the info between the send and here
        val type: NpcMessageType? = nsi.getMessageType()
        if (type == null || !type.isPrevPossible()) {
            clear()
            return
        }

        if (getMemory().size > MAX_MEMORY) {
            getMemory().removeAt(0)
            setPosition(getPosition() - 1)
        }

        if (getPosition() < getMemory().size - 1) {
            // overwrite the old memory
            getMemory()[getPosition() + 1] = nsi.deepCopy()
        } else {
            getMemory().add(nsi.deepCopy())
        }
        setPosition(getPosition() + 1)
    }

    fun clear() {
        setPosition(0)
        getMemory().clear()
    }

    companion object {
        private const val MAX_MEMORY = 10
    }
}
