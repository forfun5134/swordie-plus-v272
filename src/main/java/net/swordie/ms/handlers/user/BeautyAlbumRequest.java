package net.swordie.ms.handlers.user;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.beauty.BeautyAlbumMessage;

/**
 * One Beauty Album request (In USER_BEAUTY_DATA_REQUEST), decoded: int message key, then (except Refresh) a field
 * mask and its fields: Change 0x143e33170 [1: 4 code] [2: 4 normal look], Delete 0x143e33280 [1: 4 code],
 * Save 0x143e33380 [1: 4 code] [2: 4 the open tab] [4: 2 normal look].
 *
 * @param message the message, null when the key is unknown
 * @param code    the slot code (20000 + i face, 30000 + i hair, 40000 + i skin), -1 when not sent
 * @param main    the normal look, not the dress-up one (also when not sent)
 */
public record BeautyAlbumRequest(BeautyAlbumMessage message, int key, int code, boolean main) {

    private static final int FIELD_CODE = 0x1;
    private static final int CHANGE_MAIN = 0x2;
    private static final int SAVE_TAB = 0x2, SAVE_MAIN = 0x4;
    private static final int NO_CODE = -1;

    public static BeautyAlbumRequest decode(InPacket in) {
        int key = in.decodeInt();
        BeautyAlbumMessage message = BeautyAlbumMessage.getByKey(key);
        if (message == null || message == BeautyAlbumMessage.RefreshRequest) {
            return new BeautyAlbumRequest(message, key, NO_CODE, true);
        }
        int mask = in.getUnreadAmount() > 0 ? in.decodeUByte() : 0;
        int code = (mask & FIELD_CODE) != 0 ? in.decodeInt() : NO_CODE;
        boolean main = true;
        if (message == BeautyAlbumMessage.ChangeRequest) {
            main = (mask & CHANGE_MAIN) == 0 || in.decodeInt() != 0;
        } else if (message == BeautyAlbumMessage.SaveRequest) {
            if ((mask & SAVE_TAB) != 0) {
                in.decodeInt(); // the open tab (same type as the code)
            }
            main = (mask & SAVE_MAIN) == 0 || in.decodeShort() != 0;
        }
        return new BeautyAlbumRequest(message, key, code, main);
    }
}
