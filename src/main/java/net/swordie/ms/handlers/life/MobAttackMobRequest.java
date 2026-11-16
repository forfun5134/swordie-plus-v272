package net.swordie.ms.handlers.life;

import net.swordie.ms.connection.InPacket;

/**
 * One mob hitting another (In MOB_ATTACK_MOB, sender 0x143c0aaa0): 4 attacker, 4 controller char, 4 target, 1, 1 attack
 * index, 8 damage, then the facing, tick, hit point and a flag the server does not need.
 */
public record MobAttackMobRequest(int attackerId, int targetId, long damage) {

    public static MobAttackMobRequest decode(InPacket in) {
        int attackerId = in.decodeInt();
        in.decodeInt();
        int targetId = in.decodeInt();
        in.decodeByte();
        in.decodeByte();
        long damage = in.decodeLong();
        return new MobAttackMobRequest(attackerId, targetId, damage);
    }
}
