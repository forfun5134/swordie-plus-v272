package net.swordie.ms.client.character.union

/**
 * UNION_STAT_REQUEST sub-types (client senders 0x141a9ec50, 0x141a9ee10, 0x141a9ef00, 0x141a9f100, 0x141aa07f0).
 */
enum class UnionStatRequestType(val `val`: Int) {
    SAVE(100),
    RESET(101),
    CHANGE_PRESET(102),
    OPEN_WINDOW(103),
    AFTER_LOGIN(104),
    RENAME(105),
    FLAGS(150),

    ;

    fun getVal(): Int = `val`

    companion object {
        @JvmStatic
        fun getByVal(value: Int): UnionStatRequestType? = entries.firstOrNull { it.getVal() == value }
    }
}
