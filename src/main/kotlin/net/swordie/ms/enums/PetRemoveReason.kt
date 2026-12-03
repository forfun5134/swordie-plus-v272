package net.swordie.ms.enums

/**
 * Created on 4/19/2018.
 */
enum class PetRemoveReason(private val v: Int) {

    MANUALLY_DISABLED(0),
    LOST_SIGHT(1),
    MAGIC_ENDED(2);

    fun getVal(): Int = v
}
