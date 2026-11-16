package net.swordie.ms.enums;

/** The first byte of an In WHISPER / ITEM_LINKED_WHISPER request. */
public enum WhisperRequestType {
    Find(5), // the /find command
    Whisper(6),
    Unk68(68), // nothing is done for it
    ;

    private final int val;

    WhisperRequestType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    /** @return the type with this number, or null */
    public static WhisperRequestType getByVal(int val) {
        for (WhisperRequestType type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return null;
    }
}
