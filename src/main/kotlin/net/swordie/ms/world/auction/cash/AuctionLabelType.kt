package net.swordie.ms.world.auction.cash

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.world.auction.AuctionEnum

/**
 * @author Sjonnie
 * Created on 1/18/2019.
 */
enum class AuctionLabelType : AuctionEnum {
    // Third dropdown in cash items
    Special,
    Red,
    Black,
    Master
    ;

    override fun getSubByVal(`val`: Int): AuctionEnum? = null

    override fun isMatching(item: Item?): Boolean = false
}
