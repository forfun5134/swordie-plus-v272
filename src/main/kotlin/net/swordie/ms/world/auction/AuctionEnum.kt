package net.swordie.ms.world.auction

import net.swordie.ms.client.character.items.Item

/**
 * @author Sjonnie
 * Created on 11/21/2018.
 */
interface AuctionEnum {
    fun getSubByVal(`val`: Int): AuctionEnum?

    fun isMatching(item: Item?): Boolean
}
