package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 2/20/2019.
 */
enum class TabIndex(
    internal var v: Int
) {

    Blank(0),
    Equip(1),
    Use(2),
    Setup(3),
    Etc(4),
    Recipe(5),
    Scroll(6),
    Special(7),
    EighthYear(8),
    Button(9),
    Ticket(10),
    Material(11),
    Maple(12),
    Homecoming(13),
    Core(14),
    Core2(15),
    Korean(20),
    MainWeapon(21),
    SecondaryWeapon(22),
    Armor(23),
    Accessory(24),
    FirstToFifth(25),
    SixthToSeventh(26),
    Eighth(27),
    Ninth(28),
    Korean2(29);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(value: Int): TabIndex? = values().firstOrNull { it.v == value }
    }
}
