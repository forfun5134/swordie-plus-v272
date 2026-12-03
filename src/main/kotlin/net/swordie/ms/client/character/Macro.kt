package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.db.TrackedObject
import java.util.Arrays
import java.util.Objects

class Macro : TrackedObject {

    private var id: Long = 0L
    private var macroPos: Int = 0
    private var name: String? = null
    private var muted: Boolean = false
    private var skills: MutableList<Int>? = null

    constructor(init: Boolean) {
        if (init) {
            val s = ArrayList<Int>()
            s.add(0)
            s.add(0)
            s.add(0)
            skills = s
        }
    }

    fun getMacroPos(): Int = macroPos

    fun setMacroPos(macroPos: Int) {
        this.macroPos = macroPos
    }

    fun getName(): String? = name

    fun setName(name: String?) {
        this.name = name
    }

    /**
     * Three skills always come back: an empty list becomes a fixed-size list of zeroes, exactly as the Java's
     * `Arrays.asList(0, 0, 0)` did, so a caller cannot grow it and only [setSkillAtPos] writes into it.
     */
    fun getSkills(): MutableList<Int> {
        var s = skills
        if (s == null || s.isEmpty()) {
            s = Arrays.asList(0, 0, 0)
            skills = s
        }
        return s
    }

    fun setSkills(skills: MutableList<Int>?) {
        this.skills = skills
    }

    override fun getId(): Long = id

    override fun setId(id: Long) {
        this.id = id
    }

    fun isMuted(): Boolean = muted

    fun setMuted(muted: Boolean) {
        this.muted = muted
    }

    fun setSkillAtPos(pos: Int, skillID: Int) {
        if (pos >= 0 && pos < 3) {
            getSkills()[pos] = skillID
        }
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeString(getName())
        outPacket.encodeByte(isMuted())
        for (i in getSkills()) {
            outPacket.encodeInt(i)
        }
    }

    override fun getTransactionalHash(): Int {
        var result = Objects.hash(macroPos, name, muted)
        result = 31 * result + Arrays.hashCode(getSkills().toTypedArray())
        return result
    }
}
