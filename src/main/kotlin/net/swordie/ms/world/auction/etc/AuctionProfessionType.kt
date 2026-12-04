package net.swordie.ms.world.auction.etc

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.world.auction.AuctionEnum

/**
 * @author Sjonnie
 * Created on 1/18/2019.
 */
enum class AuctionProfessionType : AuctionEnum {
    All;

    override fun getSubByVal(`val`: Int): AuctionEnum? = this

    override fun isMatching(item: Item?): Boolean = true

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): AuctionEnum = if (`val` >= 0 && `val` < AuctionProfessionType.entries.size) AuctionProfessionType.entries[`val`] else All
    }
}
