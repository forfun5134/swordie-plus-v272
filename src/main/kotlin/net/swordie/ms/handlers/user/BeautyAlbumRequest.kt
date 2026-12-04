package net.swordie.ms.handlers.user

import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.packet.beauty.BeautyAlbumMessage

/**
 * One Beauty Album request (In USER_BEAUTY_DATA_REQUEST), decoded: int message key, then (except Refresh) a field
 * mask and its fields: Change 0x143e33170 [1: 4 code] [2: 4 normal look], Delete 0x143e33280 [1: 4 code],
 * Save 0x143e33380 [1: 4 code] [2: 4 the open tab] [4: 2 normal look].
 *
 * @param message the message, null when the key is unknown
 * @param code    the slot code (20000 + i face, 30000 + i hair, 40000 + i skin), -1 when not sent
 * @param main    the normal look, not the dress-up one (also when not sent)
 */
@JvmRecord
data class BeautyAlbumRequest(
    val message: BeautyAlbumMessage?,
    val key: Int,
    val code: Int,
    val main: Boolean,
) {
    companion object {
        private const val FIELD_CODE = 0x1
        private const val CHANGE_MAIN = 0x2
        private const val SAVE_TAB = 0x2
        private const val SAVE_MAIN = 0x4
        private const val NO_CODE = -1

        @JvmStatic
        fun decode(`in`: InPacket): BeautyAlbumRequest {
            val key = `in`.decodeInt()
            val message = BeautyAlbumMessage.getByKey(key)
            if (message == null || message === BeautyAlbumMessage.RefreshRequest) {
                return BeautyAlbumRequest(message, key, NO_CODE, true)
            }
            val mask = if (`in`.getUnreadAmount() > 0) `in`.decodeUByte() else 0
            val code = if (mask and FIELD_CODE != 0) `in`.decodeInt() else NO_CODE
            var main = true
            if (message === BeautyAlbumMessage.ChangeRequest) {
                main = mask and CHANGE_MAIN == 0 || `in`.decodeInt() != 0
            } else if (message === BeautyAlbumMessage.SaveRequest) {
                if (mask and SAVE_TAB != 0) {
                    `in`.decodeInt() // the open tab (same type as the code)
                }
                main = mask and SAVE_MAIN == 0 || `in`.decodeShort().toInt() != 0
            }
            return BeautyAlbumRequest(message, key, code, main)
        }
    }
}
