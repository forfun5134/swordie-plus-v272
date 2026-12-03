package net.swordie.ms.enums

/**
 * Created on 1/25/2018.
 */
enum class EquipmentEnchantType(
    internal var v: Int
) {

    ScrollUpgradeRequest(0),
    HyperUpgradeResult(1),
    TransmissionResult(2),
    HyperUpgradeExtra(7),
    StarCoreTraceRestoration(9),
    ScrollUpgradeDisplay(50),
    ScrollTimerEffective(51),
    HyperUpgradeDisplay(52),
    MiniGameDisplay(53),
    HyperUpgradeDisplayRefresh(54),
    ShowScrollUpgradeResult(100),
    ShowScrollUseResult(101),
    ShowScrollVestigeCompensationResult(102),
    ShowHyperUpgradeResult(104),
    Unk(105),
    ShowUnknownFailResult(109),
    ShowTraceRestorationResult(111),
    ShowTraceRestorationFail(112);

    fun getVal(): Byte = v.toByte()

    companion object {
        @JvmStatic
        fun getByVal(value: Byte): EquipmentEnchantType? = values().firstOrNull { it.v == value.toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt() }
    }
}
