package net.swordie.ms.connection.packet.beauty;

/** The modes of the v271 BEAUTY_ALBUM_RESULT (client 0x145b05db0). */
public enum BeautyAlbumMode {
    Album(1),
    Save(2),
    Delete(3),
    Change(4),
    SlotCount(5),
    ;

    private final int val;

    BeautyAlbumMode(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    /** @return the mode with this value, or null */
    public static BeautyAlbumMode getByVal(int val) {
        for (BeautyAlbumMode mode : values()) {
            if (mode.val == val) {
                return mode;
            }
        }
        return null;
    }
}
