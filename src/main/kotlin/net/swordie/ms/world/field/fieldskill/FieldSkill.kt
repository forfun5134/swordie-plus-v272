package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
open class FieldSkill(private var skillID: FieldSkillID?, private var slv: Int) : Encodable {

    fun getSkillID(): FieldSkillID? = skillID

    fun setSkillID(skillID: FieldSkillID?) {
        this.skillID = skillID
    }

    fun getSlv(): Int = slv

    fun setSlv(slv: Int) {
        this.slv = slv
    }

    override fun encode(outPacket: OutPacket) {
    }
}
