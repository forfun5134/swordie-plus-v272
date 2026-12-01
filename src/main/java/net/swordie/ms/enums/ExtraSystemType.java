package net.swordie.ms.enums;

/** The short after the key in EXTRA_SYSTEM_RESULT. */
public enum ExtraSystemType {
    /**
     * The Home furnishing storage (client 0x14617e430, kept at +0x5b68): varint length and a serialized struct
     * (0x1467522a0: property handles ended by u16 0, then a u16 sub-block count; 00 00 00 00 = empty). Furnishing Storage reads it and crashes without it.
     */
    HousingStorage(14), // v272.3 (GMS capture 2026-11-21: the storage blob comes as type 14; v271.5 13)
    /** A building customization unlocked: int item id (appended to the storage's UnlockInventory, +0x178). */
    HousingUnlock(15), // v272.3 (GMS capture 2026-11-23, a house pack used; v271.5 14)
    /** Add a furniture to the storage: long FurnitureSN, int item id (16-byte elements at storage +0x160). */
    HousingStorageAdd(16), // v272.3 (GMS capture: type 16 = long SN, int 2672015 when the armchair goes in; v271.5 15)
    /** Remove a furniture from the storage by FurnitureSN. */
    HousingStorageRemove(17), // v272.3: unverified (+1 as its neighbours; v271.5 16)
    HousingShoppingComplete(19),
    /**
     * Sitting on a Home furnishing: int item id. GMS 272.3 sends it right before the chair's TELEPORT (captures
     * recording-sitting, sitting-gms: 2672015 and 2672020); without it the client drew the character on the seat but
     * never sat it down.
     */
    HousingSit(20),
    /** GMS sends it right before SET_FIELD. */
    Init(35),
    /** GMS sends it right after clearing the gauge slots on each field entry. */
    GaugesCleared(48),
    /** A gauge slot (Mo Xuan's Tian/Di/Divine and other classes). */
    Gauge(49),
    ;

    private final int val;

    ExtraSystemType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static ExtraSystemType getByVal(int val) {
        for (ExtraSystemType type : values()) {
            if (type.val == val) {
                return type;
            }
        }
        return null;
    }
}
