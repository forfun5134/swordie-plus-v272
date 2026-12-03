package net.swordie.ms.client.character.familiar

/** What a familiar edit request or its result does. The value is a byte on the wire. */
enum class FamiliarModifiedType(v: Int) {
    // Both request and result
    Extract(0),
    Fuse(1),
    Upgrade(2),
    ToggleLock(3),
    Rename(4),
    ReleaseOption(5),

    // Result
    RankIncreased(7),
    MaxLvIncreased(10),
    FamiliarSlotExpanded(11),

    // Request (presets and the Mystic Frontier board)
    SelectPreset(12),
    SetPresetFamiliars(13),
    SetBadge(14),

    /** Both: the request's sub-type comes back with a success byte. */
    MysticFrontier(15);

    private val v: Byte = v.toByte()

    fun getVal(): Byte = v

    /**
     * Whether the client sends this type in FAMILIAR_EDIT_REQUEST: 272 senders write 0-5 (0x146a100d0, 0x146a154b0,
     * 0x1469d70b0, 0x146a175f0, 0x146a672e0, 0x146a13640) and 12-15 (0x146a0fa50, 0x146a127c0, 0x146a1a240,
     * 0x146a0f410); 7, 10 and 11 only come back in results.
     */
    fun isRequest(): Boolean = this != RankIncreased && this != MaxLvIncreased && this != FamiliarSlotExpanded

    companion object {
        /** @return the type with this value, or null */
        @JvmStatic
        fun byVal(`val`: Byte): FamiliarModifiedType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
