package net.swordie.ms.enums

/**
 * Created on 05/06/2021.
 *
 * @author Asura
 */
enum class RolePlayingType(
    internal var v: Int
) {

    Hayato(0),
    Kanna(1),
    Ayame(2),
    Mercedes(3),
    Aran(4),
    Phantom(5),
    Luminous(6),
    Evan(7),
    Shade(8),
    Evan2(9),
    Evan3(10),
    FancyMercedes(11),
    FancyPhantom(12),
    FancyMercedesWithWeapon(13),
    FancyPhantomWithWeapon(14),
    FancyLuminousWithWeapon(15);

    fun getVal(): Int = v
}
