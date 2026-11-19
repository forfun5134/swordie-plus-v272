package net.swordie.ms.scripts;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Every mount coupon script (one that runs _mount_coupon.py or _mount_coupon_body.py), for every Item.wz item whose
 * spec/script names it: the mount it gives (info/ridingSkillID, else resources/mountsFromItem.txt) is a Skill.wz skill
 * with a String Skill.img name.
 */
public class MountCouponDataTest {

    private static final List<String> BODIES = List.of("execfile(\"scripts/item/_mount_coupon.py\")",
            "execfile(\"scripts/item/_mount_coupon_body.py\")");
    private static final String[] ITEM_DIRS = {"Consume", "Cash"};
    private static final Pattern COUPON_ID = Pattern.compile("consume_(\\d+)");
    // Item.wz 02431352 (Black Wyvern) names no ridingSkillID and mountsFromItem.txt has no row for it
    private static final Set<Integer> NO_MOUNT = Set.of(2431352);

    private record Coupon(int itemId, String script, int ridingSkillId) {
    }

    private static Set<String> mountScripts() throws IOException {
        Set<String> scripts = new TreeSet<>();
        try (Stream<Path> files = Files.list(Path.of("scripts", "item"))) {
            for (Path p : files.toList()) {
                String name = p.getFileName().toString();
                if (name.endsWith(".py") && !name.startsWith("_")
                        && Files.readAllLines(p).stream().map(String::strip).anyMatch(BODIES::contains)) {
                    scripts.add(name.substring(0, name.length() - 3));
                }
            }
        }
        return scripts;
    }

    private static Map<Integer, Coupon> itemsRunning(Set<String> scripts) {
        Map<Integer, Coupon> coupons = new TreeMap<>();
        WzFile item = new WzFile(ServerConstants.WZ_DIR + "/Item.wz");
        for (String dir : ITEM_DIRS) {
            for (WzObject<?, ?> img : item.getChild(dir)) {
                for (WzObject<?, ?> idNode : img) {
                    WzObject<?, ?> script = idNode.getChildByPath("spec/script");
                    if (script instanceof WzProperty<?> p && scripts.contains(String.valueOf(p.getValue()))) {
                        WzObject<?, ?> riding = idNode.getChildByPath("info/ridingSkillID");
                        int ridingSkillId = riding instanceof WzProperty<?> r ? r.getIntValue() : 0;
                        int id = Integer.parseInt(idNode.getName());
                        coupons.put(id, new Coupon(id, String.valueOf(p.getValue()), ridingSkillId));
                    }
                }
            }
        }
        return coupons;
    }

    private static WzObject<?, ?> skillNode(int skillId) {
        for (int image : new int[]{skillId / 100, skillId / 10000}) {
            WzObject<?, ?> img = WzFile.image(ServerConstants.WZ_DIR + "/Skill.wz", image + ".img");
            WzObject<?, ?> node = img == null ? null : img.getChildByPath("skill/" + skillId);
            if (node != null) {
                return node;
            }
        }
        return null;
    }

    @Test
    public void everyMountCouponGivesASkillTheClientHas() throws IOException {
        GameDataAssume.wz();
        ItemData.loadMountItemsFromFile();
        Set<String> scripts = mountScripts();
        Map<Integer, Coupon> coupons = itemsRunning(scripts);
        WzObject<?, ?> skillStrings = WzFile.image(ServerConstants.WZ_DIR + "/String.wz", "Skill.img");

        Set<String> runByNoItem = new TreeSet<>(scripts);
        coupons.values().forEach(c -> runByNoItem.remove(c.script()));
        for (String script : runByNoItem) {
            Matcher m = COUPON_ID.matcher(script);
            int id = m.matches() ? Integer.parseInt(m.group(1)) : 0;
            coupons.putIfAbsent(id, new Coupon(id, script, 0));
        }

        Set<Integer> noMount = new TreeSet<>();
        List<String> wrong = new ArrayList<>();
        int fromWz = 0;
        for (Coupon c : coupons.values()) {
            int mount = c.ridingSkillId() > 0 ? c.ridingSkillId() : ItemData.getSkillIdByItemId(c.itemId());
            if (mount == 0) {
                noMount.add(c.itemId());
                continue;
            }
            fromWz += c.ridingSkillId() > 0 ? 1 : 0;
            WzObject<?, ?> name = skillStrings.getChildByPath(mount + "/name");
            if (skillNode(mount) == null || name == null) {
                wrong.add(c.itemId() + " (" + c.script() + ") -> " + mount);
            }
        }
        System.out.printf("mount coupons: %d items over %d scripts, %d from ridingSkillID, %d from mountsFromItem.txt;"
                        + " scripts no Item.wz item runs: %s%n", coupons.size(), scripts.size(), fromWz,
                coupons.size() - fromWz - noMount.size(), runByNoItem);
        assertTrue("mounts missing from Skill.wz or String: " + wrong, wrong.isEmpty());
        assertEquals("coupons with no mount", NO_MOUNT, noMount);
    }
}
