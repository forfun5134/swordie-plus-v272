package net.swordie.ms.client.character.familiar

/** Which parts of the familiar codex a codex update carries. */
enum class FamiliarCodexUpdateMask(private val v: Int) {
    SummonGauge(0x1),
    FamiliarSlots(0x2),
    FamiliarCount(0x4),
    Unk8(0x8),
    Unk10(0x10),
    ModifySetup(0x20),
    ModifyEquippedBadges(0x40),
    ModifyFamiliarPreset(0x80),
    ModifyBadgePreset(0x100),
    All(0xFFFF);

    fun getVal(): Int = v

    companion object {
        /** @return the mask with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): FamiliarCodexUpdateMask? = entries.firstOrNull { it.getVal() == `val` }
    }
}
