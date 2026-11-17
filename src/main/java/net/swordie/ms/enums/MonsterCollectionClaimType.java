package net.swordie.ms.enums;

import java.util.Arrays;

/** MONSTER_COLLECTION_COMPLETE_REWARD_REQ's kinds (v271 window 0x144972750 / 0x1449783d0 / 0x14497b0c0). */
public enum MonsterCollectionClaimType {
    Group(0),
    Page(1),
    Medal(3),
    Exploration(4);

    private final int val;

    MonsterCollectionClaimType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static MonsterCollectionClaimType getByVal(int val) {
        return Arrays.stream(values()).filter(t -> t.getVal() == val).findAny().orElse(null);
    }
}
