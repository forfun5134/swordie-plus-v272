package net.swordie.ms.enums

/**
 * Created by Asura on 31-7-2018.
 * Can be found in Effect.wz/BasicEff.img/ObtacleAtom
 */
enum class ObstacleAtomEnum(
    internal var type: Int,
    internal var hitBox: Int
) {

    GreenMeteor(5, 20),
    BlueMeteor(6, 40),
    PurpleMeteor(8, 60),
    SmallPumpkin(12, 10),
    LargePumpkin(13, 20),
    PigTotem(18, 15),
    PepeTotem(19, 15),
    VonBonPurpleClock(22, 60),
    VonBonBlueClock(23, 40),
    VonBonGreenClock(24, 20),
    SmallPurpleMeteor(30, 25),
    RedStirge(34, 15),
    HekatonRedOrb(35, 35),
    HekatonLightOrd(36, 30),
    Icicle(38, 10),
    LargeFallingSnow(39, 20),
    MediumFallingSnow(40, 15),
    LittleFallingSnow(41, 10),
    SmallDorothyMeteor(42, 27),
    MediumDorothyMeteor(43, 30),
    LargeDorothyMeteor(44, 30),
    LargeMushroom(45, 20),
    MediumMushroom(46, 18),
    SmallMushroom(47, 13),
    LotusBlueDebris(48, 25),
    LotusYellowDebris(49, 35),
    LotusPurpleDebris(50, 55),
    LotusRobotDebris(51, 85),
    LotusCrusherDebris(52, 80),
    IceSpike(53, 10),
    FlameOrb(54, 18),
    IceRockFalling(55, 15),
    IceRockFalling_2(56, 12),
    IceRockFalling_3(57, 10),
    DemianYellowOrb(58, 44),
    DemianRedOrb(59, 20),
    PapulatusPurpleKey(60, 25),
    PapulatusYellowKey(61, 40),
    Ursus(62, 25),
    WillTriggerTestDangerous(63, 25),
    WillTriggerTestSafe(64, 20),
    GloomBlind(65, 30),
    GloomStun(66, 30),
    GloomUndead(67, 30),
    BlackMageStraight(75, 30),
    BlackMageStraightBig(75, 50),
    BlackMageAngled(77, 20);

    fun getType(): Int = type
    fun setType(type: Int) {
    this.type = type
    }
    fun getHitBox(): Int = hitBox
    fun setHitBox(hitBox: Int) {
    this.hitBox = hitBox
    }
}
