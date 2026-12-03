package net.swordie.ms.world.auction

/** AUCTION types: what the window asks for, and what the answer carries. */
enum class AuctionType(private val v: Int) {
    Initialize(0),
    ItemList_2(1),
    AuctionCancel_2(2),
    Purchase_2(3),
    Bid(4),
    PurchaseReq(5),
    ReqSuccess(6),
    SearchSuccess(7),
    UnkError(8),
    UnkError_2(9),
    ListItem(10),
    ItemListAgain(11),
    AuctionCancel(12),
    UnkError_3(13),

    PurchaseSingle(20), // PurchaseSuccess
    PurchaseMultiple(21), // PurchaseSuccess

    Collect(30),
    Reclaim(31),
    ItemDeleted(32),

    SearchItems(40),
    SearchMarketPlace(41),

    WishListAdd(45), // WishlistSuccess
    WishList(46),
    WishListRemove(47),

    LoadSellItems(50),
    LoadSoldItems(51),
    LoadItemExpire(52),

    ViewAvgPrice(60),

    SellItemAdd(70), // sellItem
    SoldItemAdd(71),
    WishlistAdd(72), // wishlist
    Unk73(73);

    fun getVal(): Int = v

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun getType(`val`: Int): AuctionType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
