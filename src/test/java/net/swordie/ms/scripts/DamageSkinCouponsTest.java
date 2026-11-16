package net.swordie.ms.scripts;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * The damage skin coupons that run _damage_skin_coupon.py give the coupon's own item and name it in the chat line as
 * String.wz does (resources/Use.txt, Cash.txt); items String.wz names only in Korean keep their English name.
 */
public class DamageSkinCouponsTest {

    private static final Path ITEM_SCRIPTS = Path.of("scripts", "item");
    private static final String CALL = "execfile(\"scripts/item/_damage_skin_coupon.py\")";
    private static final Pattern SKIN = Pattern.compile("(?m)^SKIN = (\\d+)\\s*$");
    private static final Pattern USED_ITEM = Pattern.compile("(?m)^SKIN = parentID\\s*$");
    private static final Pattern SKIN_NAME = Pattern.compile("(?m)^SKIN_NAME = \"(.*)\"\\s*$");
    private static final Pattern HANGUL = Pattern.compile("\\p{IsHangul}");

    static List<Path> coupons() throws IOException {
        List<Path> coupons = new ArrayList<>();
        try (Stream<Path> files = Files.list(ITEM_SCRIPTS)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".py")).sorted().toList()) {
                if (Files.readString(p).contains(CALL)) {
                    coupons.add(p);
                }
            }
        }
        return coupons;
    }

    /** The skin item a coupon gives: its SKIN, or the coupon itself when SKIN is the item used (parentID). */
    static int skin(Path script, String text) {
        if (USED_ITEM.matcher(text).find()) {
            return ownItem(script);
        }
        Matcher m = SKIN.matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    static int ownItem(Path script) {
        return Integer.parseInt(script.getFileName().toString().replaceAll("\\D", ""));
    }

    static Map<Integer, String> itemNames() throws IOException {
        Map<Integer, String> names = new HashMap<>();
        for (String list : List.of("Use.txt", "Cash.txt")) {
            for (String line : Files.readAllLines(Path.of("resources", list))) {
                int at = line.indexOf(" - ");
                if (at > 0 && line.substring(0, at).chars().allMatch(Character::isDigit)) {
                    names.put(Integer.parseInt(line.substring(0, at)), line.substring(at + " - ".length()));
                }
            }
        }
        return names;
    }

    static String skinName(String text) {
        Matcher m = SKIN_NAME.matcher(text);
        return m.find() ? m.group(1) : null;
    }

    @Test
    public void eachCouponNamesItsSkinAsTheItemIsNamed() throws IOException {
        Map<Integer, String> names = itemNames();
        for (Path p : coupons()) {
            String text = Files.readString(p);
            String name = names.get(skin(p, text));
            if (name != null && !HANGUL.matcher(name).find()) {
                assertEquals(p.toString(), name, skinName(text));
            }
        }
    }

    @Test
    public void eachCouponGivesItsOwnSkinItem() throws IOException {
        List<Path> coupons = coupons();
        assertFalse(coupons.isEmpty());
        for (Path p : coupons) {
            assertEquals(p.toString(), ownItem(p), skin(p, Files.readString(p)));
        }
    }
}
