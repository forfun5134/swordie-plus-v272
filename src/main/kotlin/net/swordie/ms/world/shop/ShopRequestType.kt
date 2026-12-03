package net.swordie.ms.world.shop

/** What a shop request asks for. */
enum class ShopRequestType(private val v: Int) {
    Buy(0),
    Sell(1),
    Recharge(2),
    Close(3),
    SellMany(4);

    fun getVal(): Int = v

    companion object {
        /** @return the request with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Byte): ShopRequestType? = entries.firstOrNull { it.getVal() == `val`.toInt() }
    }
}
