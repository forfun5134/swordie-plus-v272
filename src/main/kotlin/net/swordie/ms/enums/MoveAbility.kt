package net.swordie.ms.enums

/**
 * Created on 1/6/2018.
 */
enum class MoveAbility(
    internal var v: Int
) {

    Stop(0),
    Walk(1),
    WalkRandom(2),
    Fly(3),
    FlyRandom(4),
    Smart(5),
    FixVMove(6),
    WalkSmart(7),
    WalkClone(8),
    FlyClone(9),
    WalkHang(10),
    Jaguar(11),
    FlyJaguar(12),
    FlyRandomAroundPos(13),
    Crystal(14),
    MoveAbility15(15),
    SmartFollow(16),
    FlyAroundPos(17),
    WalkAcrossFootHold(18),
    MoveAbility19(19);

    fun getVal(): Byte = v.toByte()
    fun changeFieldWithOwner(): Boolean = this != Stop
}
