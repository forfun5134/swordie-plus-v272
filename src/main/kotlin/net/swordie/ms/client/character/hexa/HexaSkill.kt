package net.swordie.ms.client.character.hexa

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.db.TrackedObject
import java.util.Objects

/** An activated HEXA Matrix core (skill, mastery, boost or common node) and its level. */
class HexaSkill : TrackedObject {

    private var id: Long = 0L
    private var coreId: Int = 0
    private var level: Int = 0
    private var enabled: Boolean = true
    private var disabled: Boolean = false

    constructor()

    constructor(coreId: Int, level: Int) {
        this.coreId = coreId
        this.level = level
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(coreId)
        outPacket.encodeInt(level)
        outPacket.encodeByte(enabled)
        outPacket.encodeByte(disabled)
    }

    override fun getTransactionalHash(): Int = Objects.hash(coreId, level, enabled, disabled)

    override fun getId(): Long = id

    override fun setId(id: Long) {
        this.id = id
    }

    fun getCoreId(): Int = coreId

    fun setCoreId(coreId: Int) {
        this.coreId = coreId
    }

    fun getLevel(): Int = level

    fun setLevel(level: Int) {
        this.level = level
    }

    fun isEnabled(): Boolean = enabled

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    fun isDisabled(): Boolean = disabled

    fun setDisabled(disabled: Boolean) {
        this.disabled = disabled
    }
}
