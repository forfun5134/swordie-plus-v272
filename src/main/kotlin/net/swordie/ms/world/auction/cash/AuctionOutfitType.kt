package net.swordie.ms.world.auction.cash

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.world.auction.AuctionEnum

/**
 * @author Sjonnie
 * Created on 1/18/2019.
 */
enum class AuctionOutfitType : AuctionEnum {
    All,
    Coupon,
    Weapons,
    Hat,
    Cape,
    Outfit,
    Top,
    Bottom,
    Shoes,
    Gloves,
    FaceAcc,
    Earrings,
    Ring,
    EyeAcc,
    Effect;

    override fun getSubByVal(`val`: Int): AuctionEnum? = null

    override fun isMatching(item: Item?): Boolean = false

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): AuctionEnum = if (`val` >= 0 && `val` < AuctionOutfitType.entries.size) AuctionOutfitType.entries[`val`] else All
    }
}
