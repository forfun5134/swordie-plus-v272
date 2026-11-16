package net.swordie.ms.enums;

/** The int that starts LINKED_SKILL_INFO: what happened to the link skills. */
public enum LinkedSkillInfoType {
    SetPreset(0),
    ApplyPreset(1),
    Add(2),
    Remove(3),
    /** The character's own link changed (level up, job change). */
    Own(4),
    ;

    private final int val;

    LinkedSkillInfoType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static LinkedSkillInfoType getByVal(int val) {
        for (LinkedSkillInfoType type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return null;
    }
}
