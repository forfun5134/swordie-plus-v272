package net.swordie.ms.enums;

/**
 * @author Sjonnie
 * Created on 7/21/2018.
 */
public enum GroupMessageType {
    Buddy,
    Party,
    Guild,
    Alliance,
    None4,
    None5,
    Expedition;

    /** @return the type the client numbers so (its place in this list), or null */
    public static GroupMessageType getByVal(int val) {
        return val >= 0 && val < values().length ? values()[val] : null;
    }
}
