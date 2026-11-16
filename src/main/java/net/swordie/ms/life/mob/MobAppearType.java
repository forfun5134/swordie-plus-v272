package net.swordie.ms.life.mob;

/**
 * How a mob enters the client's view (Mob.appearType, read by CMob::Init). 0 and up are summon effect ids; the
 * negative values below are the fixed types.
 */
public final class MobAppearType {

    /** Already standing there: no entrance effect. */
    public static final byte NORMAL = -1;
    /** Fades in, as a fresh spawn. */
    public static final byte REGEN = -2;
    /** Takes a dead mob's place; the option is the dead mob's object id. */
    public static final byte REVIVED = -3;
    /** The client reads an option for this type as well; what it shows needs a GMS source. */
    public static final byte WITH_OPTION = -6;

    private MobAppearType() {
    }

    /** Whether CMob::Init reads an option int after this appear type. */
    public static boolean hasOption(byte appearType) {
        return appearType >= 0 || appearType == REVIVED || appearType == WITH_OPTION;
    }
}
