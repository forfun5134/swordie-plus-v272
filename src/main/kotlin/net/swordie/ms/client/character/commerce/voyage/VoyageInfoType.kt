package net.swordie.ms.client.character.commerce.voyage

/** The commerce voyage window's info updates. */
enum class VoyageInfoType(private val v: Int) {
    Unk9(9),
    UpdateInventoryInfo(10),
    UpdateVesselInfo(11),
    UpdateVesselInfo_2(12),
    UnlockVoyageRoute(13),
    Unk14(14),
    Unk15(15),
    Unk16(16),
    Unk17(17);

    fun getVal(): Int = v
}
