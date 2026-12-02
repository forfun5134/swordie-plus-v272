package net.swordie.ms.world.events;

import net.swordie.ms.client.character.BurningRewards;
import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.events.BurningExpress;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.RewardDisplayData;
import net.swordie.ms.loaders.StringData;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The burning level rewards a run gives: the shipped rows (burning-level-rewards.tsv) with each slot the run's admin
 * changed replaced by its value. A slot is a kind, a level and the place in the level's menu, stored as
 * {@code <kind>:<level>:<slot>} with {@code {"item":2048768,"count":100,"symbolLevel":0}} (item 0 is Sol Erda).
 */
public final class RunRewards {

    /** @param item 0 for Sol Erda @param symbolLevel the level a symbol is given at, 0 for any other item */
    public record RewardValue(int item, int count, int symbolLevel) {
    }

    /** Metadata for any configurable reward slot across burning steps, item keys, and passes. */
    public record SlotSpec(String key, Track track, String group, int index, RewardValue shipped,
                           boolean requiresCountPicture, boolean checkDuplicateInStep) {
    }

    /** which check of a slot's new value it failed */
    public enum Problem {
        ITEM_UNKNOWN, COUNT_RANGE, SYMBOL_LEVEL_RANGE, SLOT_UNKNOWN, DUPLICATE_IN_STEP, COUNT_NOT_SHOWN, SYMBOL_NOT_GIVEN
    }

    public record Refusal(Problem code, String text) {
    }

    /** The kinds of slot that differ in which items they take. */
    public enum SlotKind {
        RUN, BEYOND, WINTER, PASS;

        public static SlotKind of(Kind burningKind) {
            return burningKind == Kind.BEYOND ? BEYOND : RUN;
        }
    }

    private static final int SOL_ERDA_ITEM = 0;
    private static final String LEVEL_TEXT = "Lv.";
    private static final Pattern NUMBER = Pattern.compile("[0-9]+");
    private static final String SEPARATOR = ":";
    private static final int KEY_PARTS = 3;
    private static final int FIRST_STEP_SLOT = 1;
    private static final int SINGLE = 1;
    private static final String ITEM = "item";
    private static final String COUNT = "count";
    private static final String SYMBOL_LEVEL = "symbolLevel";
    private static final String SOL_ERDA_NAME = "Sol Erda";
    private static final String ITEM_KEY_SLOT = "item:key";
    private static final String ITEM_KEY_GROUP = "Stage Key";
    private static final int CHALLENGER_KEY_ITEM = 2340001;
    private static final int CHALLENGER_KEY_COUNT = 2;
    private static final String CHALLENGER_SLOT_PREFIX = "challenger:";
    private static final String CHALLENGER_GROUP_NORMAL = "Normal";
    private static final String CHALLENGER_GROUP_EXP = "EXP Support";
    private static final String CHALLENGER_GROUP_PREMIUM = "Premium";
    private static final String EXPRESS_SLOT_PREFIX = "express:";
    private static final String EXPRESS_GROUP_NORMAL = "Normal";
    private static final String EXPRESS_GROUP_SPECIAL = "Flame Pass";
    private static final String SHINE_TABLE = "shine-pass-272";
    private static final String SHINE_GROUP_NORMAL = "Normal";
    private static final String SHINE_GROUP_PREMIUM = "Premium";
    private static final String SHINE_GROUP_COMPLETE = "Complete";
    private static final String SHINE_GROUP_FASHION = "Fashion";
    private static final String SHINE_GROUP_TIME = "Time Gift";
    private static final Map<String, SlotSpec> PASS_SLOTS = registerPassSlots();

    private static Map<String, SlotSpec> registerPassSlots() {
        Map<String, SlotSpec> map = new LinkedHashMap<>();
        register(map, new SlotSpec(ITEM_KEY_SLOT, Track.ITEM_BURNING_PLUS, ITEM_KEY_GROUP, 1,
                new RewardValue(CHALLENGER_KEY_ITEM, CHALLENGER_KEY_COUNT, 0), false, false));
        for (ChallengerPass.Reward reward : ChallengerPass.shippedRewards()) {
            String group = switch (reward.track()) {
                case "exp" -> CHALLENGER_GROUP_EXP;
                case "premium" -> CHALLENGER_GROUP_PREMIUM;
                default -> CHALLENGER_GROUP_NORMAL;
            };
            register(map, new SlotSpec(CHALLENGER_SLOT_PREFIX + reward.track() + SEPARATOR + reward.level(),
                    Track.CHALLENGER_PASS, group, reward.level(),
                    new RewardValue(reward.item(), reward.count(), 0), false, false));
        }
        for (BurningExpress.Reward reward : BurningExpress.shippedRewards()) {
            String group = "special".equals(reward.track()) ? EXPRESS_GROUP_SPECIAL : EXPRESS_GROUP_NORMAL;
            register(map, new SlotSpec(EXPRESS_SLOT_PREFIX + reward.track() + SEPARATOR + reward.day(),
                    Track.BURNING_EXPRESS, group, reward.day(),
                    new RewardValue(reward.item(), reward.count(), 0), false, false));
        }
        for (DataTable.Row row : DataTable.read(SHINE_TABLE).rows()) {
            String group = switch (row.str("group").trim()) {
                case "premium" -> SHINE_GROUP_PREMIUM;
                case "complete" -> SHINE_GROUP_COMPLETE;
                case "fashion" -> SHINE_GROUP_FASHION;
                case "time" -> SHINE_GROUP_TIME;
                default -> SHINE_GROUP_NORMAL;
            };
            register(map, new SlotSpec(row.str("slot_key").trim(), Track.SHINE_PASS, group, row.i("index"),
                    new RewardValue(row.i("item_id"), row.i("count"), 0), false, false));
        }
        return Collections.unmodifiableMap(map);
    }

    private static void register(Map<String, SlotSpec> map, SlotSpec spec) {
        map.put(spec.key(), spec);
    }

    private RunRewards() {
    }

    /** @return the key a slot's override is stored under */
    public static String key(Kind kind, int level, int slot) {
        return kind.name().toLowerCase(Locale.ROOT) + SEPARATOR + level + SEPARATOR + slot;
    }

    /** @return every shipped reward, each slot the run changed with the run's value; the shipped ones with no run */
    public static List<Reward> all(Optional<EventContext> run) {
        return run.isEmpty() ? BurningRewards.all() : all(run.get().profile());
    }

    public static List<Reward> all(BurningEventData profile) {
        return resolve(profile.overrides().rewards());
    }

    /** @return every shipped reward with the given slots replaced, by {@link #key(Kind, int, int)} */
    public static List<Reward> resolve(Map<String, RewardValue> overrides) {
        List<Reward> res = new ArrayList<>();
        for (Reward shipped : BurningRewards.all()) {
            RewardValue value = overrides.get(key(shipped.kind(), shipped.level(), shipped.slot()));
            res.add(value == null ? shipped : apply(shipped, value));
        }
        return List.copyOf(res);
    }

    /** @return whether another slot of the slot's level gives the same item once the overrides are applied */
    public static boolean sharesItem(Map<String, RewardValue> overrides, String key) {
        Optional<SlotSpec> spec = specOf(key);
        if (spec.isEmpty() || !spec.get().checkDuplicateInStep()) {
            return false;
        }
        Optional<Reward> burning = slotOf(key);
        if (burning.isEmpty()) {
            return false;
        }
        Reward slot = burning.get();
        List<Reward> level = resolve(overrides).stream()
                .filter(r -> r.kind() == slot.kind() && r.level() == slot.level()).toList();
        int item = level.stream().filter(r -> r.slot() == slot.slot()).findFirst().orElseThrow().item();
        return level.stream().filter(r -> r.item() == item).count() > 1;
    }

    /** @return the rewards of that kind, as {@link #all(Optional)} */
    public static List<Reward> of(Optional<EventContext> run, Kind kind) {
        return all(run).stream().filter(r -> r.kind() == kind).toList();
    }

    public static List<Reward> of(BurningEventData profile, Kind kind) {
        return all(profile).stream().filter(r -> r.kind() == kind).toList();
    }

    /** @return the event a reward belongs to */
    public static Track track(Reward reward) {
        return reward.kind() == Kind.BEYOND ? Track.BEYOND : Track.HYPER_MAX;
    }

    /** @return the event a reward slot key belongs to, or empty when unknown */
    public static Optional<Track> track(String key) {
        return specOf(key).map(SlotSpec::track);
    }

    /** @return the metadata of any configurable reward slot (Hyper, Beyond, item key, or pass), or empty */
    public static Optional<SlotSpec> specOf(String key) {
        if (key == null) {
            return Optional.empty();
        }
        SlotSpec pass = PASS_SLOTS.get(key);
        if (pass != null) {
            return Optional.of(pass);
        }
        return slotOf(key).map(RunRewards::toSpec);
    }

    /** @return every configurable reward slot of that event, in display order */
    public static List<SlotSpec> specsFor(Track track) {
        if (track == null) {
            return List.of();
        }
        List<SlotSpec> res = new ArrayList<>();
        if (track == Track.HYPER_MAX || track == Track.BEYOND) {
            Kind kind = track == Track.BEYOND ? Kind.BEYOND : Kind.HYPER;
            BurningRewards.all().stream()
                    .filter(r -> r.kind() == kind && slotOf(key(kind, r.level(), r.slot())).isPresent())
                    .sorted(Comparator.comparingInt(Reward::level).thenComparingInt(Reward::slot))
                    .map(RunRewards::toSpec)
                    .forEach(res::add);
        }
        PASS_SLOTS.values().stream()
                .filter(s -> s.track() == track)
                .forEach(res::add);
        return List.copyOf(res);
    }

    private static SlotSpec toSpec(Reward reward) {
        return new SlotSpec(key(reward.kind(), reward.level(), reward.slot()), track(reward),
                LEVEL_TEXT + " " + reward.level(), reward.slot(), valueOf(reward), true, true);
    }

    /** @return the shipped reward in that slot */
    public static Optional<Reward> shipped(Kind kind, int level, int slot) {
        return BurningRewards.all().stream()
                .filter(r -> r.kind() == kind && r.level() == level && r.slot() == slot).findFirst();
    }

    /** @return the value as a slot's override stores it */
    public static String json(RewardValue value) {
        return new JSONObject().put(ITEM, value.item()).put(COUNT, value.count())
                .put(SYMBOL_LEVEL, value.symbolLevel()).toString();
    }

    /** @return the value a slot ships with */
    public static RewardValue valueOf(Reward reward) {
        return new RewardValue(reward.item(), reward.count(), reward.symbolLevel());
    }

    /** @throws IllegalArgumentException the text isn't a reward value */
    public static RewardValue parse(String json) {
        try {
            JSONObject o = new JSONObject(json);
            return new RewardValue(o.getInt(ITEM), o.getInt(COUNT), o.optInt(SYMBOL_LEVEL, 0));
        } catch (JSONException e) {
            throw new IllegalArgumentException("A reward needs an item, a count and a symbol level.");
        }
    }

    /** @return the shipped reward a stored key names, empty when the key isn't a step slot's: the support gift (slot 0) and any slot several rows share are not */
    public static Optional<Reward> slotOf(String key) {
        String[] parts = key == null ? new String[0] : key.split(SEPARATOR, -1);
        if (parts.length != KEY_PARTS) {
            return Optional.empty();
        }
        try {
            Kind kind = Kind.valueOf(parts[0].toUpperCase(Locale.ROOT));
            int level = Integer.parseInt(parts[1]);
            int slot = Integer.parseInt(parts[2]);
            long rows = BurningRewards.all().stream()
                    .filter(r -> r.kind() == kind && r.level() == level && r.slot() == slot).count();
            return slot < FIRST_STEP_SLOT || rows != 1 ? Optional.empty() : shipped(kind, level, slot);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * @return why a stored value can't be the slot's, or null: what a run keeps paying by. The checks of
     * {@link #checkForSave} that only decide what a new value may be (a stack's limit, the client's pictures) are not
     * made, so a row saved before them goes on giving what its admin chose.
     */
    public static String problem(String key, String value) {
        Refusal refusal = check(key, value);
        return refusal == null ? null : refusal.text();
    }

    /** @return why the value can't be the slot's, or null */
    public static Refusal check(String key, String value) {
        Optional<SlotSpec> spec = specOf(key);
        if (spec.isEmpty()) {
            return new Refusal(Problem.SLOT_UNKNOWN, key + " isn't a reward slot.");
        }
        RewardValue v;
        try {
            v = parse(value);
        } catch (IllegalArgumentException e) {
            return new Refusal(Problem.ITEM_UNKNOWN, e.getMessage());
        }
        int item = v.item();
        if (item < 0) {
            return new Refusal(Problem.ITEM_UNKNOWN, "A reward needs an item (0 for Sol Erda).");
        }
        if (v.count() < SINGLE) {
            return new Refusal(Problem.COUNT_RANGE, "A reward needs at least 1 of the item.");
        }
        if (v.symbolLevel() < 0) {
            return new Refusal(Problem.SYMBOL_LEVEL_RANGE, "A symbol level can't be negative.");
        }
        SlotKind slotKind = slotOf(key).map(r -> SlotKind.of(r.kind())).orElse(SlotKind.PASS);
        Refusal itemRefusal = itemRefusal(item, slotKind);
        if (itemRefusal != null) {
            return itemRefusal;
        }
        boolean symbol = ItemConstants.isSymbol(item);
        if (symbol && v.symbolLevel() < SINGLE) {
            return new Refusal(Problem.SYMBOL_LEVEL_RANGE, "A symbol needs the level it is given at.");
        }
        if (symbol && v.symbolLevel() > ItemConstants.getMaxSymbolLevel(item)) {
            return new Refusal(Problem.SYMBOL_LEVEL_RANGE,
                    "That symbol only goes to level " + ItemConstants.getMaxSymbolLevel(item) + ".");
        }
        if (item != SOL_ERDA_ITEM && ItemConstants.isEquip(item) && v.count() > SINGLE) {
            return new Refusal(Problem.COUNT_RANGE, "An equip is given one at a time.");
        }
        return null;
    }

    /**
     * @return why the value can't be put into the slot now, or null: {@link #check}, the most a stack holds and the
     * count's picture in every window of the event. A value the slot ships with always passes, so a slot the data
     * gives something these refuse can still be left as it is.
     */
    public static Refusal checkForSave(String key, String value) {
        Optional<SlotSpec> spec = specOf(key);
        if (spec.isPresent()) {
            try {
                if (parse(value).equals(spec.get().shipped())) {
                    return null;
                }
            } catch (IllegalArgumentException e) {
                return check(key, value);
            }
        }
        Refusal refusal = check(key, value);
        if (refusal != null) {
            return refusal;
        }
        RewardValue v = parse(value);
        if (v.count() > maxCount(v.item())) {
            return new Refusal(Problem.COUNT_RANGE, "That item is given in a count from 1 to " + maxCount(v.item())
                    + ".");
        }
        if (spec.orElseThrow().requiresCountPicture()
                && !shownCounts(slotOf(key).orElseThrow().kind()).contains(countText(v))) {
            return new Refusal(Problem.COUNT_NOT_SHOWN, "The client has no picture for " + countText(v)
                    + " in that event's window.");
        }
        return null;
    }

    /** @return whether the id is Sol Erda or an item a step can give: an equip or a stack, not a pet, a face or a hair, or anything the item data has no entry for */
    public static boolean isRewardItem(int item) {
        if (item == SOL_ERDA_ITEM) {
            return true;
        }
        boolean given = !ItemConstants.isPet(item) && !ItemConstants.isFace(item) && !ItemConstants.isHair(item);
        return given && (ItemConstants.isEquip(item) || ItemData.hasItemInfo(item))
                && ItemData.getItemDeepCopy(item) != null
                && (ItemConstants.isEquip(item) || ItemData.getItemInfoByID(item) != null);
    }

    /** @return why a kind of slot can't give the item at all, or null: what the item is, not how much of it */
    public static Refusal itemRefusal(int item, SlotKind kind) {
        if (item == SOL_ERDA_ITEM && kind == SlotKind.RUN) {
            return new Refusal(Problem.ITEM_UNKNOWN, "Only a Beyond step can give Sol Erda.");
        }
        if (item < SOL_ERDA_ITEM || (item == SOL_ERDA_ITEM && (kind == SlotKind.WINTER || kind == SlotKind.PASS))
                || !isRewardItem(item)) {
            return new Refusal(Problem.ITEM_UNKNOWN, "No item has the id " + item + ".");
        }
        if (kind == SlotKind.BEYOND && ItemConstants.isSymbol(item)) {
            return new Refusal(Problem.SYMBOL_NOT_GIVEN, "A Burning Beyond step can't give a symbol. Use its coupon.");
        }
        return null;
    }

    /** @return the most of the item a slot can give: one for an equip or a symbol, else what a stack holds */
    public static int maxCount(int item) {
        if (item == SOL_ERDA_ITEM) {
            return HexaCoreData.getSolErdaSlotMax(Integer.MAX_VALUE);
        }
        if (ItemConstants.isEquip(item) || ItemConstants.isSymbol(item)) {
            return SINGLE;
        }
        var info = ItemData.getItemInfoByID(item);
        return info == null ? SINGLE : info.getSlotMax();
    }

    /** @return what the client's window writes for the value: its count, or {@code Lv.<n>} for a symbol */
    public static String countText(RewardValue value) {
        return value.symbolLevel() > 0 ? LEVEL_TEXT + value.symbolLevel() : String.valueOf(value.count());
    }

    /** @return the count names the windows of the kind's event all draw, numbers first */
    public static List<String> shownCounts(Kind kind) {
        List<String> res = new ArrayList<>(RewardDisplayData.sharedCounts(kind == Kind.BEYOND
                ? RewardDisplayData.SlotKind.BEYOND : RewardDisplayData.SlotKind.HYPER));
        res.sort((a, b) -> {
            boolean numberA = NUMBER.matcher(a).matches();
            boolean numberB = NUMBER.matcher(b).matches();
            if (numberA && numberB) {
                return new BigInteger(a).compareTo(new BigInteger(b));
            }
            return numberA != numberB ? (numberA ? -1 : 1) : a.compareTo(b);
        });
        return List.copyOf(res);
    }

    /** @return what a reward is called: the item's name, or Sol Erda for item 0 */
    public static String name(int item) {
        return item == SOL_ERDA_ITEM ? SOL_ERDA_NAME : StringData.getItemStrings().getOrDefault(item,
                String.valueOf(item));
    }

    /** The slot keeps its quest gate while it stays a symbol (or stays no symbol). */
    private static Reward apply(Reward shipped, RewardValue value) {
        boolean sameItem = value.item() == shipped.item();
        boolean symbolKept = (value.symbolLevel() > 0) == (shipped.symbolLevel() > 0);
        return new Reward(shipped.kind(), shipped.level(), value.item(), value.count(), shipped.slot(),
                symbolKept ? shipped.needsQuest() : 0, value.symbolLevel(),
                sameItem ? shipped.note() : name(value.item()));
    }
}
