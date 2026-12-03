package net.swordie.ms.world.shop

/** The shop's tabs, as the client numbers them. */
enum class ShopTabIndex(private val v: Int) {
    NONE(-1),
    EMPTY(0),
    EQUIP(1),
    USE(2),
    SETUP(3),
    ETC(4),
    RECIPE(5),
    SCROLL(6),
    SPECIAL(7),
    EIGHTH_YEAR(8),
    BUTTON(9),
    TICKET(10),
    MATERIAL(11),
    MAPLE(12),
    HOMECOMING(13),
    CORE(14),
    CORE_2(15);

    fun getVal(): Int = v
}
