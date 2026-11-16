package net.swordie.ms.world;

public enum WorldType {
    PcBang,
    Normal,
    Reboot,
    Burning,
    Lab,
    ; // Probably

    public boolean isDropRestricted() {
        return this == Reboot || this == Lab;
    }

    /** @return whether a world of this type is a Heroic world (world.type=heroic) */
    public boolean isHeroic() {
        return this == Reboot;
    }
}
