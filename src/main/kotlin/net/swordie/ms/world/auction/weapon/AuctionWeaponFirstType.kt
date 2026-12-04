package net.swordie.ms.world.auction.weapon

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.world.auction.AuctionEnum

/**
 * @author Sjonnie
 * Created on 11/21/2018.
 */
enum class AuctionWeaponFirstType : AuctionEnum {
    All,
    OneHanded,
    TwoHanded,
    Secondary;

    override fun getSubByVal(`val`: Int): AuctionEnum? = when (this) {
        All -> All
        OneHanded -> AuctionOneHandedWeaponType.getByVal(`val`)
        TwoHanded -> AuctionTwoHandedWeaponType.getByVal(`val`)
        Secondary -> AuctionSecondaryType.getByVal(`val`)
    }

    // just takes the sub-matching one anyway
    override fun isMatching(item: Item?): Boolean = true

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): AuctionWeaponFirstType = AuctionWeaponFirstType.entries[`val`]
    }
}
