package net.swordie.ms.world.auction.weapon

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.enums.WeaponType
import net.swordie.ms.world.auction.AuctionEnum

/**
 * @author Sjonnie
 * Created on 11/21/2018.
 */
enum class AuctionTwoHandedWeaponType : AuctionEnum {
    All,
    Sword,
    Axe,
    Blunt,
    Spear,
    Polearm,
    Bow,
    Crossbow,
    Claw,
    Knuckle,
    Gun,
    DualBowgun,
    HandCannon,
    ArmCannon,
    Katana,
    Fan;

    override fun getSubByVal(`val`: Int): AuctionEnum? = null

    override fun isMatching(item: Item?): Boolean {
        val itemId = item!!.getItemId()
        val prefix = itemId / 10000
        return when (this) {
            All -> prefix == WeaponType.TwoHandedSword.getVal() ||
                    prefix == WeaponType.TwoHandedAxe.getVal() ||
                    prefix == WeaponType.TwoHandedMace.getVal() ||
                    prefix == WeaponType.Spear.getVal() ||
                    prefix == WeaponType.Polearm.getVal() ||
                    prefix == WeaponType.Bow.getVal() ||
                    prefix == WeaponType.Crossbow.getVal() ||
                    prefix == WeaponType.Claw.getVal() ||
                    prefix == WeaponType.Knuckle.getVal() ||
                    prefix == WeaponType.Gun.getVal() ||
                    prefix == WeaponType.DualBowgun.getVal() ||
                    prefix == WeaponType.HandCannon.getVal() ||
                    prefix == WeaponType.ArmCannon.getVal() ||
                    prefix == WeaponType.Katana.getVal() ||
                    prefix == WeaponType.Fan.getVal()
            Sword -> prefix == WeaponType.TwoHandedSword.getVal()
            Axe -> prefix == WeaponType.TwoHandedAxe.getVal()
            Blunt -> prefix == WeaponType.TwoHandedMace.getVal()
            Spear -> prefix == WeaponType.Spear.getVal()
            Polearm -> prefix == WeaponType.Polearm.getVal()
            Bow -> prefix == WeaponType.Bow.getVal()
            Crossbow -> prefix == WeaponType.Crossbow.getVal()
            Claw -> prefix == WeaponType.Claw.getVal()
            Knuckle -> prefix == WeaponType.Knuckle.getVal()
            Gun -> prefix == WeaponType.Gun.getVal()
            DualBowgun -> prefix == WeaponType.DualBowgun.getVal()
            HandCannon -> prefix == WeaponType.HandCannon.getVal()
            ArmCannon -> prefix == WeaponType.ArmCannon.getVal()
            Katana -> prefix == WeaponType.Katana.getVal()
            Fan -> prefix == WeaponType.Fan.getVal()
        }
    }

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): AuctionTwoHandedWeaponType = AuctionTwoHandedWeaponType.entries[`val`]
    }
}
