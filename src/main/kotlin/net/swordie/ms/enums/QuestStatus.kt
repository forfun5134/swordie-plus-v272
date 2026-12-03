package net.swordie.ms.enums

/**
 * Created on 3/2/2018.
 */
enum class QuestStatus(private val v: Byte) {

    NotStarted(0),
    Started(1),
    Completed(2);

    fun getVal(): Byte = v
}
