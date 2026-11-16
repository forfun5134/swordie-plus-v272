package net.swordie.ms.enums;

public enum AndroidLookResultType {
    OtherLook(1);

    private final int value;

    AndroidLookResultType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }
}
