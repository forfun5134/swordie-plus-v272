package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 3/19/2019.
 */
enum class WorldId(
    internal var v: Int
) {

    Scania(0),
    Bera(1),
    Broa(2),
    LunaKR(3),
    ZenithKR(4),
    CroaKR(5),
    Mardia(6),
    Kradia(7),
    Yellonde(8),
    Demethos(9),
    UnionKR(10),
    ElNido(11),
    Zenith(12),
    Arcania(13),
    Chaos(14),
    Nova(15),
    ElysiumKR(16),
    Aurora(17),
    Elysium(18),
    Scania2(19),
    EnosisKR(29),
    LunaEU(30),
    Elysium2(31),
    Quanah(40),
    RedKR(43),
    AuroraKR(44),
    Kronos(45),
    Euboot(46),
    YetiPinkBeanKR(47),
    Burning(48),
    BurningEU(49),
    ArcaneKR(50),
    NovaKR(51),
    Challenger(52),
    YetiPinkBeanKR2(53),
    Hyperion(70),
    Tespia(100);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun fromConfig(name: String): WorldId = if ("Reboot".equals(name)) Kronos else valueOf(name)
        @JvmStatic
        fun fromVal(value: Int): WorldId {
        var world = values().firstOrNull { it.v == value }
        if (world == null) {
            throw IllegalArgumentException("No world is numbered " + value)
        }
        return world
        }
    }
}
