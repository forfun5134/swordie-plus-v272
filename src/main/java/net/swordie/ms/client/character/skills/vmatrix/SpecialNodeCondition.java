package net.swordie.ms.client.character.skills.vmatrix;

import java.util.Arrays;

/** The condition types a special core's data (VCore.img spCoreOption/cond/type) names. */
public enum SpecialNodeCondition {
    KILL_COUNT("killCount"),
    ATTACK_COUNT("attackCount"),
    ATTACK_COUNT_MOB("attackCountMob"),
    HIT_COUNT("hitCount"),
    COMBO_KILL("combokill"),
    PROB("prob"),
    COOLTIME("cooltime"),
    RUNE("rune"),
    DIE("die");

    private final String dataName;

    SpecialNodeCondition(String dataName) {
        this.dataName = dataName;
    }

    /** @return the condition of a data type name, null if the name is not known */
    public static SpecialNodeCondition fromData(String name) {
        return Arrays.stream(values()).filter(c -> c.dataName.equals(name)).findFirst().orElse(null);
    }
}
