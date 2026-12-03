package net.swordie.ms.enums

/**
 * Created on 16/9/2018.
 */
enum class ItemOptionType(private val v: Int) {

    AnyEquip(0),
    Weapon(10),
    AnyExceptWeapon(11),
    ArmorExceptGlove(20),
    Accessory(40),
    Hat(51),
    Top(52),
    Bottom(53),
    Glove(54),
    Shoes(55);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): ItemOptionType? = values().firstOrNull { it.getVal() == `val` }
    }
}
