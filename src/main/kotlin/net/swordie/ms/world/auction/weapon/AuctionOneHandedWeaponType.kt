package net.swordie.ms.world.auction.weapon

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.enums.WeaponType
import net.swordie.ms.world.auction.AuctionEnum

/**
 * @author Sjonnie
 * Created on 11/21/2018.
 */
enum class AuctionOneHandedWeaponType : AuctionEnum {
    All,
    ShiningRod,
    SoulShooter,
    Desperado,
    WhipBlade,
    Sword,
    Axe,
    Blunt,
    Dagger,
    Katara,
    Cane,
    Wand,
    Staff,
    PsyLimiter,
    Chain,
    LucentGauntlet,
    RitualFan,
    Bladecaster,
    Scepter;

    override fun getSubByVal(`val`: Int): AuctionEnum? = null

    override fun isMatching(item: Item?): Boolean {
        val itemId = item!!.getItemId()
        val prefix = itemId / 10000
        return when (this) {
            // GMS's All list leaves RitualFan and Bladecaster out even though both have their own entry below.
            All -> prefix == WeaponType.ShiningRod.getVal() ||
                    prefix == WeaponType.SoulShooter.getVal() ||
                    prefix == WeaponType.Desperado.getVal() ||
                    prefix == WeaponType.ChainSword.getVal() ||
                    prefix == WeaponType.OneHandedSword.getVal() ||
                    prefix == WeaponType.OneHandedAxe.getVal() ||
                    prefix == WeaponType.OneHandedMace.getVal() ||
                    prefix == WeaponType.Dagger.getVal() ||
                    prefix == WeaponType.Katara.getVal() ||
                    prefix == WeaponType.Cane.getVal() ||
                    prefix == WeaponType.Wand.getVal() ||
                    prefix == WeaponType.Staff.getVal() ||
                    prefix == WeaponType.PsyLimiter.getVal() ||
                    prefix == WeaponType.Chain.getVal() ||
                    prefix == WeaponType.Gauntlet.getVal() ||
                    prefix == WeaponType.Scepter.getVal()
            ShiningRod -> prefix == WeaponType.ShiningRod.getVal()
            SoulShooter -> prefix == WeaponType.SoulShooter.getVal()
            Desperado -> prefix == WeaponType.Desperado.getVal()
            WhipBlade -> prefix == WeaponType.ChainSword.getVal()
            Sword -> prefix == WeaponType.OneHandedSword.getVal()
            Axe -> prefix == WeaponType.OneHandedAxe.getVal()
            Blunt -> prefix == WeaponType.OneHandedMace.getVal()
            Dagger -> prefix == WeaponType.Dagger.getVal()
            Katara -> prefix == WeaponType.Katara.getVal()
            Cane -> prefix == WeaponType.Cane.getVal()
            Wand -> prefix == WeaponType.Wand.getVal()
            Staff -> prefix == WeaponType.Staff.getVal()
            PsyLimiter -> prefix == WeaponType.PsyLimiter.getVal()
            Chain -> prefix == WeaponType.Chain.getVal()
            LucentGauntlet -> prefix == WeaponType.Gauntlet.getVal()
            RitualFan -> prefix == WeaponType.RitualFan.getVal()
            Bladecaster -> prefix == WeaponType.Bladecaster.getVal()
            Scepter -> prefix == WeaponType.Scepter.getVal()
        }
    }

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): AuctionOneHandedWeaponType = AuctionOneHandedWeaponType.entries[`val`]
    }
}
