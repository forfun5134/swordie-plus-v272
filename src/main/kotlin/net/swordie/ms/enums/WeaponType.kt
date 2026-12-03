package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 8/30/2018.
 */
enum class WeaponType(
    internal var v: Int
) {

    None(0),
    ShiningRod(21),
    SoulShooter(22),
    Desperado(23),
    ChainSword(24),
    Scepter(25),
    PsyLimiter(26),
    Chain(27),
    Gauntlet(28),
    RitualFan(29),
    OneHandedSword(30),
    OneHandedAxe(31),
    OneHandedMace(32),
    Dagger(33),
    Katara(34),
    Secondary(35),
    Cane(36),
    Wand(37),
    Staff(38),
    Barehand(39),
    TwoHandedSword(40),
    TwoHandedAxe(41),
    TwoHandedMace(42),
    Spear(43),
    Polearm(44),
    Bow(45),
    Crossbow(46),
    Claw(47),
    Knuckle(48),
    Gun(49),
    DualBowgun(52),
    HandCannon(53),
    Katana(54),
    Fan(55),
    BigSword(56),
    LongSword(57),
    ArmCannon(58),
    AncientBow(59),
    Bladecaster(213),
    Whispershot(214),
    RenSword(215),
    Dominium(216),
    CelestialLight(253),
    SpiritWalkerFan(254),
    MartialBrace(403),
    Chakram(404),
    Gram(433);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(value: Int): WeaponType? = values().firstOrNull { it.v == value }
    }
}
