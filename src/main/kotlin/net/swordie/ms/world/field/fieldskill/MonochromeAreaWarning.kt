package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID
import java.util.ArrayList

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class MonochromeAreaWarning(skillID: FieldSkillID, slv: Int) : FieldSkill(skillID, slv) {

    private val fieldSkillInfoList: MutableList<FieldSkillInfo> = ArrayList()

    // Used for  Monochrome_AreaWarning  and  Monochrome_AreaWarning2
    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(fieldSkillInfoList.size)
        outPacket.encodeInt(0)
        outPacket.encodeByte(0)
        for (fieldSkillInfo in fieldSkillInfoList) {
            outPacket.encodeRectInt(fieldSkillInfo.getRect()!!)
            outPacket.encodePositionInt(fieldSkillInfo.getPosition())
        }
    }

    fun getFieldSkillInfoList(): MutableList<FieldSkillInfo> = fieldSkillInfoList
}
