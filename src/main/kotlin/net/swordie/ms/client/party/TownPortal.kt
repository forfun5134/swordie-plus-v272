package net.swordie.ms.client.party

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.Position

/**
 * Created on 3/19/2018.
 */
class TownPortal {

    private var townID: Int = 0
    private var fieldID: Int = 0
    private var skillID: Int = 0
    private var fieldPortal: Position? = Position()

    fun getTownID(): Int = townID

    fun setTownID(townID: Int) {
        this.townID = townID
    }

    fun getFieldID(): Int = fieldID

    fun setFieldID(fieldID: Int) {
        this.fieldID = fieldID
    }

    fun getSkillID(): Int = skillID

    fun setSkillID(skillID: Int) {
        this.skillID = skillID
    }

    fun getFieldPortal(): Position? = fieldPortal

    fun setFieldPortal(fieldPortal: Position?) {
        this.fieldPortal = fieldPortal
    }

    fun encode(outPacket: OutPacket, shortPos: Boolean) {
        outPacket.encodeInt(getTownID())
        outPacket.encodeInt(getFieldID())
        outPacket.encodeInt(getSkillID())
        if (shortPos) {
            outPacket.encodePosition(getFieldPortal())
        } else {
            outPacket.encodePositionInt(getFieldPortal())
        }
    }
}
