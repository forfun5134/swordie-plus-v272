package net.swordie.ms.client.character.familiar;

import java.util.Arrays;

public enum FamiliarModifiedType {
    // Both Request & Result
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
    MysticFrontier(15),
    ;
    private byte val;

    FamiliarModifiedType(int val) {
        this.val = (byte) val;
    }

    public byte getVal() {
        return val;
    }

    /**
     * Whether the client sends this type in FAMILIAR_EDIT_REQUEST: 272 senders write 0-5 (0x146a100d0, 0x146a154b0,
     * 0x1469d70b0, 0x146a175f0, 0x146a672e0, 0x146a13640) and 12-15 (0x146a0fa50, 0x146a127c0, 0x146a1a240,
     * 0x146a0f410); 7, 10 and 11 only come back in results.
     */
    public boolean isRequest() {
        return this != RankIncreased && this != MaxLvIncreased && this != FamiliarSlotExpanded;
    }

    public static FamiliarModifiedType byVal(byte val) {
        return Arrays.stream(values()).filter(fmt -> fmt.getVal() == val).findFirst().orElse(null);
    }
}
