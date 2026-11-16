package net.swordie.ms.connection.packet.beauty;

/**
 * The Beauty Album messages (In USER_BEAUTY_DATA_REQUEST, Out USER_BEAUTY_DATA_RESULT). Each starts with an int key:
 * the RS hash of the message's MSVC type name ("class GMS::BeautyAlbum::InterClientGame::RefreshResponse" etc.).
 */
public enum BeautyAlbumMessage {
    RefreshRequest,
    ChangeRequest,
    DeleteRequest,
    SaveRequest,
    RefreshResponse,
    ChangeResponse,
    SaveResponse,
    ExtendResponse,
    ;

    private static final String NAMESPACE = "class GMS::BeautyAlbum::InterClientGame::";
    private static final int HASH_A = 63689;
    private static final int HASH_B = 378551;

    private final int key = hash(NAMESPACE + name());

    public int getKey() {
        return key;
    }

    /** @return the message with this key, or null */
    public static BeautyAlbumMessage getByKey(int key) {
        for (BeautyAlbumMessage message : values()) {
            if (message.key == key) {
                return message;
            }
        }
        return null;
    }

    private static int hash(String s) {
        int h = 0, a = HASH_A;
        for (int i = 0; i < s.length(); i++) {
            h = h * a + (byte) s.charAt(i);
            a *= HASH_B;
        }
        return h;
    }
}
