package net.swordie.ms.world.auction.weapon

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.world.auction.AuctionEnum

/**
 * @author Sjonnie
 * Created on 11/21/2018.
 */
enum class AuctionSecondaryType : AuctionEnum {
    All,
    Medal,
    Rosary,
    IronChain,
    Spellbook,
    ArrowFletcing,
    BowThimble,
    DaggerScabbard,
    Charm,
    WristBand,
    FarSight,
    PowderKeg,
    Jewel,
    Ballast,
    Document,
    Orb,
    MagicArrow,
    Card,
    FoxMarble,
    MagicMarble,
    Arrowhead,
    Controller,
    Magnum,
    NovaEssence,
    SoulRing,
    ChessPiece,
    Charge,
    WarpForge,
    LucentWings,
    Wakizashi,
    Whisper,
    Fist,
    Pass,
    FanTassel;

    override fun getSubByVal(`val`: Int): AuctionEnum? = null

    override fun isMatching(item: Item?): Boolean {
        val itemId = item!!.getItemId()
        return when (this) {
            // TODO add everything from below
            All -> true
            Medal -> ItemConstants.isHeroMedal(itemId)
            Rosary -> ItemConstants.isPaladinRosario(itemId)
            IronChain -> ItemConstants.isDarkKnightChain(itemId)
            Spellbook -> ItemConstants.isIlBook(itemId) || ItemConstants.isFpBook(itemId) ||
                    ItemConstants.isClericBook(itemId)
            ArrowFletcing -> ItemConstants.isBowmasterFeather(itemId)
            BowThimble -> ItemConstants.isCrossbowMasterThimble(itemId)
            DaggerScabbard -> ItemConstants.isShadowerSheath(itemId)
            Charm -> ItemConstants.isNightlordPouch(itemId)
            WristBand -> ItemConstants.isViperWristband(itemId)
            FarSight -> ItemConstants.isCaptainSight(itemId)
            PowderKeg -> ItemConstants.isCannonGunpowder(itemId)
            FanTassel -> ItemConstants.isFanTassel(itemId)
            Jewel -> ItemConstants.isJewel(itemId)
            Ballast -> ItemConstants.isBallast(itemId)
            // TODO
            Document, Orb, MagicArrow, Card, FoxMarble, MagicMarble, Arrowhead, Controller, Magnum,
            NovaEssence, SoulRing, ChessPiece, Charge, WarpForge, LucentWings, Wakizashi, Whisper,
            Fist, Pass -> false
        }
    }

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): AuctionEnum = AuctionSecondaryType.entries[`val`]
    }
}
