package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 7/7/2018.
 */
enum class CashShopActionType(
    internal var v: Int
) {

    ShowCategory(11),
    ShowCategory2(13),
    Res_14(14),
    Res_16(16),
    ShowFavorites(18),
    Res_19(19),
    Res_20(20),
    Res_21(21),
    Res_22(22),
    Req_OpenCategory(101),
    Req_Leave(102),
    Req_Favorite(103);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(value: Int): CashShopActionType? = values().firstOrNull { it.v == value }
    }
}
