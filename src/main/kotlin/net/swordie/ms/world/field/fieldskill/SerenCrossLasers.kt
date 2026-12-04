package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID
import java.util.ArrayList

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class SerenCrossLasers(slv: Int) : FieldSkill(FieldSkillID.SerenCrossLasers, slv) {

    private val fieldSkillInfoList: MutableList<FieldSkillInfo> = ArrayList()

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(0)
        outPacket.encodeInt(0)
        outPacket.encodeInt(0)
        outPacket.encodeInt(0)
        outPacket.encodeInt(0) // grabs field top as start - this amount
        outPacket.encodeInt(0)
        outPacket.encodeInt(0)
        outPacket.encodeInt(0)

        outPacket.encodeInt(fieldSkillInfoList.size)
        for (fieldSkillInfo in fieldSkillInfoList) {
            outPacket.encodeInt(fieldSkillInfo.getStartX())
            outPacket.encodeInt(fieldSkillInfo.getHitX())
            outPacket.encodeInt(fieldSkillInfo.getAttackDelay())
        }
    }
}
