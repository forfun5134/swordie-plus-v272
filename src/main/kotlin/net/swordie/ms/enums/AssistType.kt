package net.swordie.ms.enums

/**
 * Created on 1/6/2018.
 */
enum class AssistType(
    internal var v: Int
) {

    None(0),
    Attack(1),
    Heal(2),
    AttackEx(3),
    AttackEx2(4),
    Seeking(5),
    Summon(6),
    AttackCounter(7),
    CreateArea(8),
    Bodyguard(9),
    Jaguar(10),
    AttackJaguar(11),
    CreateB2BodyRequests(12),
    CreateForceAtom(13),
    TeleportToMobs(14),
    MultiSkills(15),
    CreateShootObj(16),
    SequenceAttack(17),
    ExplosionAttack(18),
    GroupAttack(19),
    WalkAttack(20);

    fun getVal(): Byte = v.toByte()

    companion object {
        @JvmStatic
        fun getByVal(value: Int): AssistType? = values().firstOrNull { it.v == value }
    }
}
