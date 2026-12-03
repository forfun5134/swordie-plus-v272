package net.swordie.ms.client.character.union

/**
 * Preset name errors the client shows for UNION_STAT_RESULT type 300 (reader 0x141a9eab0, string keys at 0x147c1d6b8).
 */
enum class UnionStatError(val code: Int) {
    NAME_EMPTY(133),
    NAME_TOO_LONG(134),
    NAME_SEMICOLON(135),
    NAME_FORBIDDEN(136),

    ;

    fun getCode(): Int = code
}
