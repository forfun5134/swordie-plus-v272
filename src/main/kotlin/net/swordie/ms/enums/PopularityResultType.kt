package net.swordie.ms.enums

/**
 * Created by Asura on 8-9-2018.
 */
enum class PopularityResultType(private val v: Byte) {

    Success(0),
    InvalidCharacterId(1),
    LevelLow(2),
    AlreadyDoneToday(3),
    AlreadyDoneTarget(4),
    Notify(5);

    fun getVal(): Byte = v
}
