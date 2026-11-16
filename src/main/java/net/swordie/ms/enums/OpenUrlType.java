package net.swordie.ms.enums;

/** OPEN_URL's type: without a url the client shows this type's notice instead (client 0x14548bcf0). */
public enum OpenUrlType {
    Broadcast(1),
    Guide(2);

    private final byte val;

    OpenUrlType(int val) {
        this.val = (byte) val;
    }

    public byte getVal() {
        return val;
    }
}
