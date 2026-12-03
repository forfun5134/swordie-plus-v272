package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 1/18/2019.
 */
enum class AuctionResultCode(private val v: Int) {

    // Etc/AuctionData.img/ErrorMsg/%d
    None(0),
    UnkError(1),
    MesoMarketCannotBeUsed(100),
    RequestCannotBeProcessed(101),
    NotExist(102),
    InsufficientSlots(103),
    CannotPurchaseYourItem(104),
    CannotPartialPurchase(105),
    InsufficientFundsForDeposit(106),
    InvalidListingAmount(108),
    CannotBeListed(109),
    InsufficientSlots2(116),
    Load(1000);

    fun getVal(): Int = v
}
