package net.swordie.ms.enums

enum class FirstEnterRewardPacketType(private val v: Int) {

    Load_Items(9),
    Nx_Claimed(11),
    Item_Claimed(12),
    Cash_Item_Claimed(13),
    Meso_Claimed(14),
    Exp_Claimed(15),
    Error(21),
    Error2(22),
    Meso_Error(23),
    Exp_Error(24),
    Time_Expired(27);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): FirstEnterRewardPacketType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
