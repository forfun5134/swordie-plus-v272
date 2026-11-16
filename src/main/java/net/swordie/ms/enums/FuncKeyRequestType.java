package net.swordie.ms.enums;

import java.util.Arrays;

/** What a FUNC_KEY_MAPPED_MODIFIED request changes (its first byte). */
public enum FuncKeyRequestType {
    KeyList(0),
    PetHpPotion(1),
    PetMpPotion(2),
    PresetSelect(3),
    CustomSave(5),
    PetCurePotion(6),
    ;

    private int val;

    FuncKeyRequestType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static FuncKeyRequestType getByVal(int val) {
        return Arrays.stream(values()).filter(v -> v.getVal() == val).findFirst().orElse(null);
    }
}
