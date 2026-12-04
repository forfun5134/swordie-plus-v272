package net.swordie.ms.world.field.fieldskill

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.FieldSkillID
import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect
import net.swordie.ms.util.Util
import java.util.ArrayList

/**
 * Created on 02/08/2021.
 *
 * @author Asura
 */
class GloomTentacle(slv: Int) : FieldSkill(FieldSkillID.GloomTentacle, slv) {

    private var fieldSkillInfoList: MutableList<FieldSkillInfo>? = null
    private var index: Int = 0
    private var totalDuration: Int = 1501

    fun setIndex(index: Int) {
        this.index = index
    }

    fun setTotalDuration(totalDuration: Int) {
        this.totalDuration = totalDuration
    }

    fun getFieldSkillInfoList(): MutableList<FieldSkillInfo>? = fieldSkillInfoList

    fun setFieldSkillInfoList(fieldSkillInfoList: MutableList<FieldSkillInfo>?) {
        this.fieldSkillInfoList = fieldSkillInfoList
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(index) // the big tentacles' pattern turn
        outPacket.encodeInt(totalDuration)

        for (fieldSkillInfo in fieldSkillInfoList!!) {
            outPacket.encodeByte(1) // doEncode check

            outPacket.encodeInt(fieldSkillInfo.getDuration())
            outPacket.encodeInt(fieldSkillInfo.getInterval())
            outPacket.encodeInt(fieldSkillInfo.getAngleMin())
            outPacket.encodeInt(fieldSkillInfo.getAngleMax())
            outPacket.encodeInt(fieldSkillInfo.getAttackDelay())
            outPacket.encodeInt(fieldSkillInfo.getZ())
            outPacket.encodeInt(fieldSkillInfo.getSet())

            outPacket.encodeString(fieldSkillInfo.getObjName()) // foothold name
            outPacket.encodeString(fieldSkillInfo.getObjName2())

            outPacket.encodeInt(fieldSkillInfo.getRect()!!.top)
            outPacket.encodeInt(fieldSkillInfo.getRect()!!.bottom)
            outPacket.encodeInt(fieldSkillInfo.getRect()!!.left)
            outPacket.encodeInt(fieldSkillInfo.getRect()!!.right)
            outPacket.encodePositionInt(fieldSkillInfo.getPosition())

            outPacket.encodeByte(fieldSkillInfo.isFlip()) // 0=Left | 1=Right
        }
        outPacket.encodeByte(0) // stop List encode
    }

    companion object {

        @JvmStatic
        fun getByInfo(slv: Int): GloomTentacle {
            val gloomTentacle = GloomTentacle(slv)
            val infos: MutableList<FieldSkillInfo> = ArrayList()
            for (i in 0 until 1) {
                val info = FieldSkillInfo()
                info.setAngleMin(35)
                info.setAngleMax(75)
                info.setAttackDelay(1020)
                info.setDuration(1500)
                info.setInterval(1)
                info.setRect(Rect(-120, -2185, 120, 300))
                info.setPosition(Position(583, -157))
                info.setZ(6)
                info.setFlip(Util.randBoolean())
                infos.add(info)
            }
            gloomTentacle.setFieldSkillInfoList(infos)

            return gloomTentacle
        }
    }
}
