package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID
import net.swordie.ms.util.Position
import java.util.ArrayList

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class SummonedSequenceOnAndAttack(slv: Int) : FieldSkill(FieldSkillID.SummonedSequenceOnAndAttack, slv) {

    private val positionList: MutableList<Position> = ArrayList()

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(positionList.size)
        for (pos in positionList) {
            outPacket.encodePositionInt(pos)
        }
    }

    fun getPositionList(): MutableList<Position> = positionList
}
