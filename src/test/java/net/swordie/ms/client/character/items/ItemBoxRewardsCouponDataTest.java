package net.swordie.ms.client.character.items;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Every row of the v272 script-less coupon section of resources/item-box-rewards.tsv against the v272 WZ: the coupon
 * has no item script and no mount, its String.wz Consume.img description names each reward by its String.wz name,
 * a count above one and a duration stand in its name or description, a choice says so, nothing is random or
 * limited, and an (F) or (M) coupon gives an equip of that gender. A set the description names counts for its items
 * when the rewards are that Etc.wz SetItemInfo set (one item per part, both of a part worn by gender); a gender box
 * is such a set or says it gives the items for your gender; a symbol's level is the one its name says.
 */
public class ItemBoxRewardsCouponDataTest {

    private static final Path TABLE = Path.of("resources", "item-box-rewards.tsv");
    private static final String SECTION = "# v272 coupons with no item script";
    private static final String[] NAME_IMAGES = {"Consume.img", "Eqp.img", "Etc.img", "Ins.img", "Cash.img", "Pet.img"};
    private static final Pattern CHOICE = Pattern.compile("\\b(select|choose|one of the)\\b|(?<!gender )\\bof your choice\\b");
    private static final Pattern FOR_YOUR_GENDER = Pattern.compile(" your (character s )?gender ");
    private static final Pattern GENDER_CHOICE = Pattern.compile("gender of your choice|selected gender|desired gender");
    private static final Pattern GENDER_MARK = Pattern.compile("\\s*\\([MF]\\)$");
    private static final Pattern SYMBOL_LEVEL = Pattern.compile("\\bLv\\. (\\d+)\\b");
    private static final int MALE = 0;
    private static final int FEMALE = 1;

    /** One Etc.wz SetItemInfo part: its item, or the items it offers (worn by gender when byGender is set). */
    private record Part(List<Integer> items, boolean byGender) {
    }
    private static final Pattern NOT_A_PLAIN_GRANT = Pattern.compile("random|per account|per character|once per|"
            + "only be used|can only|usable only|only usable|only by|use limit|limited to|restricted|"
            + "up to \\d+ times|\\blevel\\b|\\blv\\.|skill|refund|within \\d+|only available|for the duration|"
            + "cannot be used|once a|per world|expir|\\bjobs?\\b|\\bclass\\b");

    private static List<Integer> sectionIds() throws IOException {
        List<Integer> ids = new ArrayList<>();
        Set<Integer> all = new HashSet<>();
        List<Integer> twice = new ArrayList<>();
        boolean in = false;
        for (String line : Files.readAllLines(TABLE, StandardCharsets.UTF_8)) {
            if (line.startsWith("#")) {
                in = line.startsWith(SECTION);
                continue;
            }
            if (line.isBlank()) {
                continue;
            }
            int id = Integer.parseInt(line.substring(0, line.indexOf('\t')));
            if (!all.add(id)) {
                twice.add(id);
            }
            if (in) {
                ids.add(id);
            }
        }
        assertTrue("items with two rows: " + twice, twice.isEmpty());
        return ids;
    }

    private static String text(WzObject<?, ?> node, String path) {
        WzObject<?, ?> child = node == null ? null : node.getChildByPath(path);
        return child instanceof WzProperty<?> p && p.getValue() != null ? String.valueOf(p.getValue()) : null;
    }

    private static void collectNames(WzObject<?, ?> node, Map<Integer, List<String>> names) {
        for (WzObject<?, ?> child : node) {
            String key = child.getName();
            if (key.chars().allMatch(Character::isDigit) && key.length() >= 7) {
                String name = text(child, "name");
                if (name != null) {
                    names.computeIfAbsent(Integer.parseInt(key), k -> new ArrayList<>()).add(name);
                }
            } else if (!"name".equals(key) && !"desc".equals(key)) {
                collectNames(child, names);
            }
        }
    }

    /** One spaced, lower-case line: the client's line breaks (also written as \r \n) and #c/# colour marks go. */
    private static String plain(String s) {
        String t = s.replace("\\r", " ").replace("\\n", " ").replace("#c", " ").replace("#", " ");
        return " " + t.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip() + " ";
    }

    private static boolean names(String desc, String name) {
        return Pattern.compile(Pattern.quote(plain(name).stripTrailing()) + "(e?s)? ").matcher(desc).find();
    }

    private static boolean saysNumber(String text, String number) {
        return Pattern.compile("(?<![\\d.])" + number + "(?!\\d)").matcher(text.replace(",", "")).find();
    }

    private static Map<String, List<List<Part>>> setsByName() {
        Map<String, List<List<Part>>> sets = new HashMap<>();
        for (WzObject<?, ?> set : WzFile.image(ServerConstants.WZ_DIR + "/Etc.wz", "SetItemInfo.img")) {
            String name = text(set, "setItemName");
            WzObject<?, ?> ids = set.getChildByPath("ItemID");
            if (name == null || ids == null) {
                continue;
            }
            List<Part> parts = new ArrayList<>();
            for (WzObject<?, ?> part : ids) {
                List<Integer> items = new ArrayList<>();
                if (part instanceof WzProperty<?> p && p.getValue() != null) {
                    items.add(Integer.parseInt(String.valueOf(p.getValue())));
                } else {
                    for (WzObject<?, ?> item : part) {
                        if (item instanceof WzProperty<?> i && item.getName().chars().allMatch(Character::isDigit)) {
                            items.add(Integer.parseInt(String.valueOf(i.getValue())));
                        }
                    }
                }
                parts.add(new Part(items, "1".equals(text(part, "byGender"))));
            }
            sets.computeIfAbsent(name, k -> new ArrayList<>()).add(parts);
        }
        return sets;
    }

    /** The parts of a set the description names whose items are exactly these rewards, else null. */
    private static List<Part> namedSet(String desc, Set<Integer> rewards, Map<String, List<List<Part>>> sets) {
        for (var e : sets.entrySet()) {
            if (!names(desc, e.getKey())) {
                continue;
            }
            for (List<Part> parts : e.getValue()) {
                Set<Integer> items = new HashSet<>();
                boolean whole = true;
                for (Part part : parts) {
                    whole &= part.items().size() == 1 || part.byGender();
                    items.addAll(part.items());
                }
                if (whole && items.equals(rewards)) {
                    return parts;
                }
            }
        }
        return null;
    }

    @Test
    public void everyCouponRowIsWhatItsDescriptionSays() throws IOException {
        GameDataAssume.wz();
        List<Integer> ids = sectionIds();
        WzObject<?, ?> consumeStrings = WzFile.image(ServerConstants.WZ_DIR + "/String.wz", "Consume.img");
        Map<Integer, List<String>> names = new HashMap<>();
        for (String image : NAME_IMAGES) {
            collectNames(WzFile.image(ServerConstants.WZ_DIR + "/String.wz", image), names);
        }
        Map<Integer, WzObject<?, ?>> itemImages = new HashMap<>();
        Map<String, List<List<Part>>> sets = setsByName();

        List<String> wrong = new ArrayList<>();
        for (int id : ids) {
            WzObject<?, ?> img = itemImages.computeIfAbsent(id / 10000, k -> WzFile.image(
                    ServerConstants.WZ_DIR + "/Item.wz", String.format("Consume/%04d.img", k)));
            WzObject<?, ?> item = img == null ? null : img.getChildByPath(String.format("%08d", id));
            String descRaw = text(consumeStrings, id + "/desc");
            String nameRaw = text(consumeStrings, id + "/name");
            if (item == null || descRaw == null || nameRaw == null) {
                wrong.add(id + " not in Item.wz Consume or String.wz Consume.img");
                continue;
            }
            for (String script : new String[]{text(item, "spec/script"), text(item, "info/script"), String.valueOf(id)}) {
                if (script != null && Files.exists(Path.of("scripts", "item", script + ".py"))) {
                    wrong.add(id + " has the item script " + script);
                }
            }
            if (text(item, "info/ridingSkillID") != null) {
                wrong.add(id + " is a mount coupon");
            }
            String desc = plain(descRaw);
            String descAndName = descRaw.toLowerCase(Locale.ROOT) + " " + nameRaw.toLowerCase(Locale.ROOT);
            if (NOT_A_PLAIN_GRANT.matcher(desc).find()) {
                wrong.add(id + " is more than a plain grant: " + descRaw);
            }
            ItemBoxRewards.Box box = ItemBoxRewards.get(id);
            boolean byGender = "gender".equals(box.mode());
            if (!"all".equals(box.mode()) && !box.isChoice() && !byGender) {
                wrong.add(id + " mode " + box.mode());
            }
            if (box.isChoice() != CHOICE.matcher(desc).find()) {
                wrong.add(id + " mode " + box.mode() + " against: " + descRaw);
            }
            if (!box.isChoice() && GENDER_CHOICE.matcher(desc).find()) {
                wrong.add(id + " lets the player pick the gender, mode " + box.mode() + ": " + descRaw);
            }
            Set<Integer> rewardIds = new HashSet<>();
            box.rewards().forEach(r -> rewardIds.add(r.itemId()));
            List<Part> set = box.isChoice() ? null : namedSet(desc, rewardIds, sets);
            if (set != null && set.stream().anyMatch(Part::byGender) != byGender) {
                wrong.add(id + " mode " + box.mode() + " against the parts of its set");
            }
            if (byGender) {
                if (set == null && !FOR_YOUR_GENDER.matcher(desc).find()) {
                    wrong.add(id + " gender box that doesn't say it gives your gender's items: " + descRaw);
                }
                Set<Integer> genders = new HashSet<>();
                for (int rewardId : rewardIds) {
                    genders.add(ItemBoxRewards.genderOf(rewardId,
                            names.getOrDefault(rewardId, List.of("")).get(0)));
                }
                if (!genders.contains(MALE) || !genders.contains(FEMALE)) {
                    wrong.add(id + " gender box without both a male and a female item");
                }
                for (Part part : set == null ? List.<Part>of() : set) {
                    Set<Integer> partGenders = new HashSet<>();
                    part.items().forEach(i -> partGenders.add(ItemBoxRewards.genderOf(i,
                            names.getOrDefault(i, List.of("")).get(0))));
                    if (part.byGender() && !partGenders.equals(Set.of(MALE, FEMALE))) {
                        wrong.add(id + " set part " + part.items() + " is worn by gender, but its items aren't M and F");
                    }
                }
            }
            Matcher symbolLevel = SYMBOL_LEVEL.matcher(nameRaw);
            int namedLevel = symbolLevel.find() ? Integer.parseInt(symbolLevel.group(1)) : 0;
            for (ItemBoxRewards.Reward r : box.rewards()) {
                List<String> rewardNames = names.getOrDefault(r.itemId(), List.of());
                boolean named = rewardNames.stream().anyMatch(n -> names(desc, n)
                        || byGender && names(desc, GENDER_MARK.matcher(n).replaceAll("")))
                        || set != null && set.stream().anyMatch(p -> p.items().contains(r.itemId()));
                if (ItemConstants.isSymbol(r.itemId()) && (r.stars() != namedLevel
                        || r.stars() > ItemConstants.getMaxSymbolLevel(r.itemId()))) {
                    wrong.add(id + " symbol level " + r.stars() + " against: " + nameRaw);
                }
                if (!"item".equals(r.kind()) || !named) {
                    wrong.add(id + " reward " + r.itemId() + " " + rewardNames + " not named in: " + descRaw);
                }
                int gender = r.itemId() / 1000000 == 1 ? r.itemId() / 1000 % 10 : -1;
                if (gender == 0 && nameRaw.contains("(F)") || gender == 1 && nameRaw.contains("(M)")) {
                    wrong.add(id + " " + nameRaw + " gives " + r.itemId() + " of the other gender");
                }
                if (r.count() > 1 &&!saysNumber(descAndName, String.valueOf(r.count()))) {
                    wrong.add(id + " count " + r.count() + " not in: " + nameRaw + " / " + descRaw);
                }
                if (r.days() > 0 && !Pattern.compile("(?<!\\d)" + r.days() + "[- ]?days?\\b").matcher(descAndName).find()) {
                    wrong.add(id + " days " + r.days() + " not in: " + nameRaw + " / " + descRaw);
                }
            }
        }
        System.out.printf("v272 script-less coupon rows checked against the WZ: %d%n", ids.size());
        assertTrue("rows the WZ doesn't back:\n" + String.join("\n", wrong), wrong.isEmpty());
        // 841: the v272 section plus the Operation Ultima selector row 2831743, which has no item script
        assertEquals(841, ids.size());
    }
}
