package net.swordie.ms.client.character.items;

import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.Assert.*;

public class ExpCouponBoxesTest {

    @Test
    public void everyBoxRowIsComplete() {
        Set<String> schedules = Set.of("ONCE", "DAILY", "WEEKLY");
        for (DataTable.Row r : DataTable.read("exp-coupon-boxes").rows()) {
            assertTrue("schedule on line " + r.line(), schedules.contains(r.str("schedule").trim()));
            assertTrue("reward on line " + r.line(), r.i("reward") > 0 && r.i("quantity") > 0);
            assertTrue("claims on line " + r.line(), r.i("claims") >= 1 && r.i("input") >= 1);
        }
    }

    @Test
    public void weeklyBoxesRefillMondayAtTen() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        long thisWeek = ExpCouponBoxes.claimPeriod(monday.atTime(10, 0), true);
        assertEquals(monday.toEpochDay(), thisWeek);
        assertEquals(thisWeek - 7, ExpCouponBoxes.claimPeriod(monday.atTime(9, 59), true));
        assertEquals(thisWeek, ExpCouponBoxes.claimPeriod(LocalDateTime.of(2026, 11, 29, 23, 59), true));
        assertEquals(monday.toEpochDay(), ExpCouponBoxes.claimPeriod(monday.atTime(0, 0), false));
    }
}
