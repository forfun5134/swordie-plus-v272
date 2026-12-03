package net.swordie.ms.client.character.union

/**
 * UNION_STAT_RESULT sub-types (client 0x141a9eab0).
 */
enum class UnionStatResultType(val `val`: Int) {
    SAVE(100),
    RESET(101),
    CHANGE_PRESET(102),
    OPEN_WINDOW(103),
    INFO(200),
    MEMBER_UPDATE(201),
    ERROR(300),

    ;

    fun getVal(): Int = `val`
}
