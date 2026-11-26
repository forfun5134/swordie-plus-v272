package net.swordie.ms.world.field.instance.instancehelper.quests;

import net.swordie.ms.client.character.Char;

import java.util.function.LongSupplier;

/**
 * elinia_2778_, Francois's Project (2778): look after Francois's Summoned Pigmy (9100019) in the Pygmy Grass Field
 * (910100150) for 3 minutes while the Curious Lupins prowl, then hand the quest in to Francois in Ellinia.
 * The Pigmy dying fails the attempt; the quest is then abandoned and started again, as its stop text says.
 */
public class PygmyGrassInstanceHelper extends HoldFieldInstanceHelper {
    public static final int PYGMY_GRASS_FIELD = 910100150;
    static final int ELLINIA = 101000000;
    static final int QUEST = 2778;
    static final int HOLD_SECONDS = 180; // fieldsetkeeptime 3 (minutes)
    static final int SUMMONED_PIGMY = 9100019;

    public PygmyGrassInstanceHelper() {
        this(System::nanoTime);
    }

    PygmyGrassInstanceHelper(LongSupplier nanoTime) {
        super(PYGMY_GRASS_FIELD, ELLINIA, QUEST, HOLD_SECONDS, SUMMONED_PIGMY, nanoTime);
    }

    @Override
    protected void onProtectedMobLost(Char chr) {
        if (chr != null) {
            chr.chatMessage("The Pigmy was hurt. Give up the quest and ask Francois again to try once more.");
        }
    }
}
