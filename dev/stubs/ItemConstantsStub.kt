// Signature-only stand-in for net.swordie.ms.constants.ItemConstants.
//
// The real file reads the item database as it loads, which drags in the loader tree; the items package only asks it
// five predicate questions, so only those are declared. A signature that drifts shows up at the call site.
package net.swordie.ms.constants

object ItemConstants {
    const val MOB_CARD_BASE_ID: Int = 2380000

    fun isArcaneSymbol(itemId: Int): Boolean = false

    fun isAuthenticForceSymbol(itemId: Int): Boolean = false

    fun isGrandSymbol(itemId: Int): Boolean = false

    fun isFriendshipRing(itemID: Int): Boolean = false

    fun isCoupleRing(itemID: Int): Boolean = false

    fun isBagItem(itemId: Int): Boolean = false

    fun isThrowingStar(itemID: Int): Boolean = false

    fun isBullet(itemID: Int): Boolean = false

    fun isFamiliar(itemID: Int): Boolean = false

    fun isIntensePowerCrystal(itemId: Int): Boolean = false

    fun isRechargable(itemID: Int): Boolean = false

    fun isPet(itemID: Int): Boolean = false

    fun isCashEffect(itemID: Int): Boolean = false

    fun isCube(id: Int): Boolean = false

    fun isCirculatorItem(id: Int): Boolean = false
}
