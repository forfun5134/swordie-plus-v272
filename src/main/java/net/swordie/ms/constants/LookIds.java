package net.swordie.ms.constants;

/** Face and hair id ranges, as Character.wz/Face and Character.wz/Hair hold them. */
public final class LookIds {

    private static final int RANGE = 10_000;

    private LookIds() {
    }

    public static boolean isFace(int itemId) {
        int range = itemId / RANGE;
        return range == 2 || range == 5 || range == 8;
    }

    public static boolean isHair(int itemId) {
        int range = itemId / RANGE;
        return range == 3 || range == 4 || range == 6 || range == 7;
    }
}
