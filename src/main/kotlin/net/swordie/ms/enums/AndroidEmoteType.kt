package net.swordie.ms.enums

enum class AndroidEmoteType(
    internal val id: Int
) {

    HIT(1),
    SMILE(2),
    TROUBLED(3),
    CRY(4),
    ANGRY(5),
    BEWILDERED(6),
    STUNNED(7),
    VOMIT(8),
    OOPS(9),
    CHEERS(10),
    CHU(11),
    WINK(12),
    PAIN(13),
    GLITTER(14),
    BLAZE(15),
    SHINE(16),
    LOVE(17),
    DESPAIR(18),
    HUM(19),
    BOWING(20),
    HOT(21),
    DAM(22),
    PANICKY(24),
    QBLUE(38),
    NOSEBLEED(39),
    DIZZY(40),
    AWKWARD(41),
    VILLAINOUS(42),
    AWESOME(43),
    TROLL(44),
    CHOCOLATE_OVERLAND(45),
    CHOCOLATE_EMISSIONS(46),
    HOOEEEH(47),
    UTTER_EMBARRASSMENT(48);

    fun getId(): Int = id

    companion object {
        @JvmStatic
        fun fromId(id: Int): AndroidEmoteType? = values().firstOrNull { it.id == id }
    }
}
