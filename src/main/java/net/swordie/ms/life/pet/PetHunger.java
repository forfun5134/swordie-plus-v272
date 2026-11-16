package net.swordie.ms.life.pet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.util.Util;

import java.util.ArrayList;

/** Pets that are out lose 1 fullness each on their own 30-90 s timer; at 1 the next loss sets 5 and costs 1 closeness. */
public final class PetHunger {

    private static final long TICK_MS = 5_000;
    private static final int MIN_PERIOD_TICKS = 6;
    private static final int MAX_PERIOD_TICKS = 18;
    private static final int LOWEST_FULLNESS = 1;
    private static final int FULLNESS_AFTER_STARVING = 5;
    private static final int CLOSENESS_LOST_STARVING = 1;

    private PetHunger() {
    }

    public static void tick(Char chr, long now) {
        if (chr.getField() == null) {
            return;
        }
        for (Pet pet : new ArrayList<>(chr.getPets())) {
            PetItem item = pet.getItem();
            if (item == null) {
                continue;
            }
            if (pet.getNextHungerAt() == 0) {
                pet.setNextHungerAt(now + nextPeriod());
            } else if (now >= pet.getNextHungerAt()) {
                pet.setNextHungerAt(now + nextPeriod());
                getHungry(item);
                chr.write(WvsContext.inventoryRefresh((short) item.getBagIndex(), item));
            }
        }
    }

    static void getHungry(PetItem item) {
        if (item.getRepleteness() > LOWEST_FULLNESS) {
            item.setRepleteness((byte) (item.getRepleteness() - 1));
        } else {
            item.setRepleteness((byte) FULLNESS_AFTER_STARVING);
            item.setTameness((short) Math.max(0, item.getTameness() - CLOSENESS_LOST_STARVING));
        }
    }

    private static long nextPeriod() {
        return TICK_MS * Util.getRandomInclUpperBound(MIN_PERIOD_TICKS, MAX_PERIOD_TICKS);
    }
}
