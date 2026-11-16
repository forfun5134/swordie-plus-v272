package net.swordie.ms.client.character.union;

import java.util.Arrays;

/** What a Legion board request (In UNION_ASSIGN_REQUEST) does with the preset it names. */
public enum UnionAssignType {
    Save(0),
    Apply(2),
    ;

    private final int val;

    UnionAssignType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static UnionAssignType getByVal(int val) {
        return Arrays.stream(values()).filter(type -> type.getVal() == val).findAny().orElse(null);
    }
}
