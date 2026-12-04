package net.swordie.ms.enums

/**
 * What a FUNC_KEY_MAPPED_MODIFIED request changes (its first byte).
 */
enum class FuncKeyRequestType(private val v: Int) {

    KeyList(0),
    PetHpPotion(1),
    PetMpPotion(2),
    PresetSelect(3),
    CustomSave(5),
    PetCurePotion(6);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): FuncKeyRequestType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
