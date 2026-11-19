package net.swordie.ms.world.gach.result;

import java.util.Arrays;

/** The first byte of GACHAPON_REQUEST. */
public enum GachaponRequestType {
    SPIN(0),
    CLOSE(1),
    OPEN_FROM_TICKET(3);

    private final int value;

    GachaponRequestType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public static GachaponRequestType getByValue(int value) {
        return Arrays.stream(values()).filter(t -> t.value == value).findFirst().orElse(null);
    }
}
