package net.swordie.ms.handlers.life

import net.swordie.ms.connection.InPacket

/**
 * One mob hitting another (In MOB_ATTACK_MOB, sender 0x143c0aaa0): 4 attacker, 4 controller char, 4 target, 1, 1 attack
 * index, 8 damage, then the facing, tick, hit point and a flag the server does not need.
 */
@JvmRecord
data class MobAttackMobRequest(val attackerId: Int, val targetId: Int, val damage: Long) {
    companion object {
        @JvmStatic
        fun decode(`in`: InPacket): MobAttackMobRequest {
            val attackerId = `in`.decodeInt()
            `in`.decodeInt()
            val targetId = `in`.decodeInt()
            `in`.decodeByte()
            `in`.decodeByte()
            val damage = `in`.decodeLong()
            return MobAttackMobRequest(attackerId, targetId, damage)
        }
    }
}
