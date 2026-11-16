package net.swordie.ms.client.character.familiar;

/** Who a familiar's passive skill item affects (the item's familiarPassiveSkillTarget spec). */
public enum FamiliarSkillTarget {
    Self(0),
    /** The party members in the map, and the user. */
    Party(1),
    /** Everyone near the familiar. */
    Nearby(2),
    ;

    private final int val;

    FamiliarSkillTarget(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    /** @return the target with this number, or null */
    public static FamiliarSkillTarget getByVal(int val) {
        for (FamiliarSkillTarget target : values()) {
            if (target.val == val) {
                return target;
            }
        }
        return null;
    }
}
