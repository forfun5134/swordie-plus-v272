package net.swordie.ms.client.character.info

/** The bits of a Zero's ZeroInfo; the client reads them in this order. */
enum class ZeroInfoFlag(private val v: Int) {
    BetaState(0x1),
    SubHP(0x2),
    SubMP(0x4),
    SubSkin(0x8),
    SubHair(0x10),
    SubFace(0x20),
    SubMHP(0x40),
    SubMMP(0x80),
    ZeroLinkCashPart(0x100),
    ZeroMixHair(0x200);

    fun getVal(): Short = v.toShort()

    companion object {
        /** GMS sets every bit in the character data's ZeroInfo; the client reads the ones up to ZeroLinkCashPart. */
        const val CHARACTER_DATA: Short = 0xFFFF.toShort()

        /** @return every flag's bits, up to ZeroMixHair */
        @JvmStatic
        fun all(): Short = entries.fold(0) { acc, f -> acc or f.getVal().toInt() }.toShort()
    }
}
