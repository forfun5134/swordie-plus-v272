package net.swordie.ms.life.mob;

/**
 * How a mob is tied to another mob's zone (mob enter pair list, MOB_REGISTER_REL_MOB_ZONE).
 */
public enum RelMobZoneType {
    SHADOW_ZONE(5);

    private final int val;

    RelMobZoneType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
