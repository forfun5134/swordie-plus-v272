package net.swordie.ms.enums;

/**
 * Created on 5/17/2018.
 */
public enum ReviveType {
    NORMAL(0),
    PREMIUM(1),
    MAPLEPOINT(2),
    QUESTPOINT(3),
    UPGRADETOMB(4), // v271: what the revive request carries when the player takes the Respawn Token
    SOULSTONE(5),
    EVENT(6),

    RESPAWN_TOKEN(6), // v271 0x143033eb0: the Respawn Token's window (OK revives in place with one, Cancel in town)
    BOSS(3), // v265: instance with a death count (reference server; the client answers USER_IN_BOSS_REVIVE_REQUEST)
    ;

    private byte val;

    ReviveType(int val) {
        this.val = (byte) val;
    }

    public byte getVal() {
        return val;
    }
}
