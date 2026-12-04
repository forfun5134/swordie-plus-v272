package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID

/**
 * Hundun's Dark Cloud (field skill 100028, client 0x142b85180): the key comes back in FIELD_SKILL_REQUEST; the boss
 * heads for (x, y) for the duration. Box and art come from FieldSkill.img/100028/level/slv.
 */
class HundunDarkCloud(
    slv: Int,
    private val key: Int,
    private val mobObjectId: Int,
    private val x: Int,
    private val y: Int,
    private val durationMs: Int,
) : FieldSkill(FieldSkillID.HundunDarkCloud, slv) {

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(key)
        outPacket.encodeInt(mobObjectId)
        outPacket.encodeInt(x)
        outPacket.encodeInt(y)
        outPacket.encodeInt(durationMs)
    }
}
