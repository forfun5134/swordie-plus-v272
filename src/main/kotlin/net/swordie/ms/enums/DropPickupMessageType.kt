package net.swordie.ms.enums

enum class DropPickupMessageType(private val v: Int) {

    Item(0),
    Mesos(1),
    UsedOnPickup(2),
    CommerciVoyage(8),
    Fail_NoSpace(-1),
    Fail_DamagedGameFiles(-3),
    PotionPot(-10);

    fun getVal(): Int = v
}
