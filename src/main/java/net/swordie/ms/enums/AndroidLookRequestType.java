package net.swordie.ms.enums;

import java.util.Arrays;

public enum AndroidLookRequestType {
    OtherLook(0);

    private final int value;

    AndroidLookRequestType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public static AndroidLookRequestType getByValue(int value) {
        return Arrays.stream(values()).filter(t -> t.value == value).findFirst().orElse(null);
    }
}
