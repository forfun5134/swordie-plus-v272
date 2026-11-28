package net.swordie.ms.world.field.instance.instancehelper.quests;

import java.util.function.LongSupplier;

/** Resi_23127_: survive the Park Corner, then hand the quest in normally. */
public class ProtectSurlInstanceHelper extends HoldFieldInstanceHelper {
    public static final int PARK_CORNER = 931000441;
    static final int NEGLECTED_PARK = 931000440;
    static final int QUEST = 23127;
    static final int HOLD_SECONDS = 70;

    public ProtectSurlInstanceHelper() {
        this(System::nanoTime);
    }

    ProtectSurlInstanceHelper(LongSupplier nanoTime) {
        super(PARK_CORNER, NEGLECTED_PARK, QUEST, HOLD_SECONDS, 0, nanoTime);
    }
}
