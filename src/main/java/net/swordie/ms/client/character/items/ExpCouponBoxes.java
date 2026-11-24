package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.FileTime;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The EXP coupon boxes in resources/data/exp-coupon-boxes.tsv: Mitra's weekly boxes, the daily boxes and the single-use
 * packages and vouchers. A box keeps its claim week or day and its claim count on the item, so it refills on schedule
 * and is used up after the number of claims its description gives. From Kenny (FunStuff 14c08b76).
 */
public final class ExpCouponBoxes {
    private static final long DAY_MILLIS = 86_400_000L;
    /** The item's box state: the claim period above the low byte, the claim count in it. */
    private static final int CLAIM_BITS = 8;
    private static final long CLAIM_MASK = (1L << CLAIM_BITS) - 1;
    /** Weekly boxes refill on Monday at this game time. */
    private static final LocalTime WEEKLY_REFILL = LocalTime.of(10, 0);

    private enum Schedule { ONCE, DAILY, WEEKLY }

    private record Box(int reward, int quantity, Schedule schedule, int claims, int inputQuantity, int expiryDays) {
    }

    private static final Supplier<Map<Integer, Box>> BOXES = DataTable.cached("exp-coupon-boxes", t -> {
        Map<Integer, Box> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("item"), new Box(r.i("reward"), r.i("quantity"), Schedule.valueOf(r.str("schedule").trim()),
                    r.i("claims"), r.i("input"), r.i("expiry_days")));
        }
        return m;
    });

    private ExpCouponBoxes() {
    }

    /** Handles only the verified coupon packages. Returns true when the item belongs to this feature. */
    public static boolean use(Char chr, Item item) {
        Box box = BOXES.get().get(item.getItemId());
        if (box == null) {
            return false;
        }
        boolean locked = CharacterMutation.lockMutable(chr);
        try {
            chr.chatMessage(claim(chr, item, box, LocalDateTime.now(FileTime.clientZone())));
        } finally {
            CharacterMutation.unlock(locked);
        }
        chr.dispose();
        return true;
    }

    private static String claim(Char chr, Item item, Box box, LocalDateTime now) {
        if (chr.getInventoryByType(item.getInvType()).getItemBySlot(item.getBagIndex()) != item
                || item.getQuantity() < Math.max(1, box.inputQuantity())
                || item.getDateExpire() != null && item.getDateExpire().isExpired()) {
            return box.inputQuantity() > 1 ? "You need " + box.inputQuantity() + " vouchers in that stack." : "This box can't be opened.";
        }

        long previousState = item.getExpCouponBoxState();
        int claims = (int) (previousState & CLAIM_MASK);
        long period = claimPeriod(now, box.schedule() == Schedule.WEEKLY);
        if (box.schedule() != Schedule.ONCE && previousState != 0 && previousState >>> CLAIM_BITS >= period) {
            return box.schedule() == Schedule.WEEKLY
                    ? "This box refills Monday at 10 AM (game time)."
                    : "You've already opened this box today.";
        }
        if (box.schedule() != Schedule.ONCE && claims >= box.claims()) {
            return "This box has no claims left.";
        }

        Item reward = ItemData.getItemDeepCopy(box.reward());
        if (reward == null) {
            return "This box's reward is unavailable.";
        }
        if (box.expiryDays() > 0) {
            reward.setDateExpire(FileTime.fromEpochMillis(System.currentTimeMillis() + box.expiryDays() * DAY_MILLIS));
        }
        if (!chr.canHold(reward, box.quantity())) {
            return "Make room in your inventory before opening this box.";
        }

        if (box.schedule() == Schedule.ONCE) {
            chr.consumeItem(item, box.inputQuantity());
        } else if (claims + 1 >= box.claims()) {
            chr.consumeItem(item, 1);
        } else {
            item.setExpCouponBoxState((period << CLAIM_BITS) | (claims + 1));
        }
        reward.setQuantity(box.quantity());
        chr.addItemToInventory(reward);
        String name = StringData.getItemStringById(box.reward());
        return "Received " + box.quantity() + " x " + (name == null ? "EXP coupon reward" : name) + ".";
    }

    static long claimPeriod(LocalDateTime now, boolean weekly) {
        if (!weekly) {
            return now.toLocalDate().toEpochDay();
        }
        var monday = now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (now.isBefore(monday.atTime(WEEKLY_REFILL))) {
            monday = monday.minusWeeks(1);
        }
        return monday.toEpochDay();
    }
}
