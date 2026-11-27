package net.swordie.ms.scripts;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.*;

/** Every damage skin storage item the Random Damage Skin Box gives does something when used. */
public class RandomDamageSkinBoxTest {
    private static final Pattern NAMED = Pattern.compile("^([0-9]+) - (.*)$");
    private static final Pattern UNHANDLED = Pattern.compile("Damage Skin (Storage Scroll|Extraction Coupon)");
    private static final String SLOT_COUPON = "Damage Skin Slot Expansion Coupon";

    private static List<Integer> inBox() throws IOException {
        List<Integer> res = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of("scripts/item/consume_2435163.py"), StandardCharsets.UTF_8)) {
            String id = line.trim().replace(",", "");
            if (id.matches("[0-9]{7}")) {
                res.add(Integer.parseInt(id));
            }
        }
        return res;
    }

    @Test public void theBoxHoldsNoStorageItemWithoutAUse() throws IOException {
        Set<Integer> unhandled = new HashSet<>(), slotCoupons = new HashSet<>();
        for (String line : Files.readAllLines(Path.of("resources/Use.txt"), StandardCharsets.UTF_8)) {
            Matcher m = NAMED.matcher(line.trim());
            if (!m.matches()) {
                continue;
            }
            int id = Integer.parseInt(m.group(1));
            if (UNHANDLED.matcher(m.group(2)).find()) {
                unhandled.add(id);
            } else if (m.group(2).contains(SLOT_COUPON)) {
                slotCoupons.add(id);
            }
        }
        assertTrue(slotCoupons.contains(2435513));
        List<Integer> box = inBox();
        assertTrue("the box still lists its skins", box.size() > 1000);

        assertEquals("unhandled storage items in the box", List.of(), box.stream().filter(unhandled::contains).toList());
        List<Integer> couponsInBox = box.stream().filter(slotCoupons::contains).toList();
        assertTrue("the slot coupons are in the box", couponsInBox.contains(2435513));
        for (int id : couponsInBox) {
            Path script = Path.of("scripts/item/consume_" + id + ".py");
            assertTrue(id + " has a use script", Files.exists(script));
            assertTrue(id + " adds a slot", Files.readString(script).contains("chr.expandDamageSkinSlots(parentID)"));
        }
    }
}
