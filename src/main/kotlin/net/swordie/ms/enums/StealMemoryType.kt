package net.swordie.ms.enums

/**
 * Created by Asura on 5-5-2018.
 */
enum class StealMemoryType(private val v: Byte) {

    STEAL_SKILL(0),
    NO_TARGETS(1),
    FAILED_UNK_REASON(2),
    REMOVE_STEAL_MEMORY(3),
    REMOVE_MEMORY_ALL_SLOT(4),
    REMOVE_ALL_MEMORY(5);

    fun getVal(): Byte = v

    fun getByVal(`val`: Byte): StealMemoryType? = values().firstOrNull { it.getVal().toInt() == `val`.toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt() }
}
