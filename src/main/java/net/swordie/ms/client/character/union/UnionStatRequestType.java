package net.swordie.ms.client.character.union;

import java.util.Arrays;

/** UNION_STAT_REQUEST sub-types (client senders 0x141a9ec50, 0x141a9ee10, 0x141a9ef00, 0x141a9f100, 0x141aa07f0). */
public enum UnionStatRequestType {
    SAVE(100),
    RESET(101),
    CHANGE_PRESET(102),
    OPEN_WINDOW(103),
    AFTER_LOGIN(104),
    RENAME(105),
    FLAGS(150),
    ;

    private final int val;

    UnionStatRequestType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static UnionStatRequestType getByVal(int val) {
        return Arrays.stream(values()).filter(type -> type.getVal() == val).findAny().orElse(null);
    }
}
