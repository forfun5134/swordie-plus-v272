package net.swordie.ms.enums

enum class FirstEnterRewardType(private val v: Int) {

    GameItem(1),
    CashItem(2),
    MaplePoints(3),
    Meso(4),
    Exp(5);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): FirstEnterRewardType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
