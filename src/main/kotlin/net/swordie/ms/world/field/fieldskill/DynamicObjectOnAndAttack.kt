package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID
import java.util.ArrayList

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class DynamicObjectOnAndAttack(slv: Int) : FieldSkill(FieldSkillID.DynamicObjectOnAndAttack, slv) {

    private val fieldSkillInfoList: MutableList<FieldSkillInfo> = ArrayList()

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(fieldSkillInfoList.size)
        for (fieldSkillInfo in fieldSkillInfoList) {
            outPacket.encodePositionInt(fieldSkillInfo.getPosition())
            outPacket.encodeString(fieldSkillInfo.getObjName())
            outPacket.encodeInt(0) // unk
        }
    }

    fun getFieldSkillInfoList(): MutableList<FieldSkillInfo> = fieldSkillInfoList
}
