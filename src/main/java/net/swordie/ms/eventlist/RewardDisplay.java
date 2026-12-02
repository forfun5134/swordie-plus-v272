package net.swordie.ms.eventlist;

import net.swordie.ms.client.character.BurningGifts;
import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.RewardDisplayData;
import net.swordie.ms.loaders.RewardDisplayData.Anchor;
import net.swordie.ms.loaders.RewardDisplayData.DateNode;
import net.swordie.ms.loaders.RewardDisplayData.Slot;
import net.swordie.ms.loaders.RewardDisplayData.SlotKind;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.RunRewards.RewardValue;
import net.swordie.ms.world.events.Track;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What the client is told to draw in its event reward windows in place of its own UI.wz values: only where the run's
 * or the world's value differs from the client's. Dates are numbers on the client's clock ({@link DisplayClock}).
 */
public final class RewardDisplay {
    private static final Logger log = LogManager.getLogger(RewardDisplay.class);

    public enum EntryKind { NUMBER, TEXT }

    /** @param number the value of a NUMBER entry @param text the value of a TEXT entry, "" for a NUMBER */
    public record Entry(String path, EntryKind kind, long number, String text) {
        static Entry number(String path, long value) {
            return new Entry(path, EntryKind.NUMBER, value, "");
        }

        static Entry text(String path, String value) {
            return new Entry(path, EntryKind.TEXT, 0, value);
        }
    }

    /** @param revision a hash of the entries: equal lists have equal revisions */
    public record DisplayList(int revision, List<Entry> entries) {
    }

    static final String REWARD_ID = "rewardID", REWARD_STR = "rewardStr", ITEM_ID = "itemID", ITEM_COUNT = "itemCount",
            TOOLTIP_ITEM_ID = "tooltipItemID";
    private static final String ITEM_ID_REBOOT = "itemID_Reboot", ITEM_COUNT_REBOOT = "itemCount_Reboot";
    private static final String SEPARATOR = "/";
    /** a Hyper step's qrexKey is its gift's key base (a multiple of this) plus the slot */
    static final int HYPER_KEY_BLOCK = 50;
    /** a Beyond step's qrexKey ends with its slot */
    static final int BEYOND_KEY_BLOCK = 10;
    private static final int HASH_BASE = 31;
    private static final LocalTime FIRST_MINUTE = LocalTime.MIN, LAST_MINUTE = LocalTime.of(23, 59);
    private static final String WINDOW_ITEM_ELEVEN = "2606ItemBurningPlus";
    private static final String WINDOW_ITEM_EIGHT = "itemBurningPlus";
    private static final String ITEM_ELEVEN_LABELS = "UI/UIWindowEvent4.img/2606ItemBurningPlus/labels/";
    private static final List<String> ITEM_DATE_LABELS = List.of(
            ITEM_ELEVEN_LABELS + "label:levelDesc/text",
            ITEM_ELEVEN_LABELS + "label:bossDesc/text",
            ITEM_ELEVEN_LABELS + "label:crestDesc/text");
    private static final String ITEM_LABEL_DEFAULT = "2026 .02 .12 ~ 2026 .04 .15";
    private static final DateTimeFormatter ITEM_LABEL_DATE = DateTimeFormatter.ofPattern("yyyy .MM .dd", Locale.ROOT);
    private static final String ITEM_KEY_SLOT = "item:key";
    private static final String ITEM_KEY_ITEM_RULE = "item.key_item";
    private static final String ITEM_KEYS_PER_STAGE_RULE = "item.keys_per_stage";
    private static final int DEFAULT_KEY_ITEM = 2340001;
    private static final int DEFAULT_KEYS_PER_STAGE = 2;
    private static final String CHALLENGER_SLOT_PREFIX = "challenger:";
    private static final String CHALLENGER_KEY_SEPARATOR = ":";
    private static final String CHALLENGER_NORMAL = "normal";
    private static final String CHALLENGER_EXP = "exp";
    private static final String CHALLENGER_PREMIUM = "premium";
    private static final int CHALLENGER_HEROIC_CUBE_LEVEL = 29;
    private static final int CHALLENGER_HEROIC_CUBE_ITEM = 2710054;
    private static final String EXPRESS_SLOT_PREFIX = "express:";
    private static final String EXPRESS_GENERAL = "general";
    private static final String EXPRESS_SPECIAL = "special";
    private static final String SHINE_SLOT_PREFIX = "shine:";
    private static final String SHINE_NORMAL = "normal";
    private static final String SHINE_PREMIUM = "premium";
    private static final String SHINE_COMPLETE = "complete";
    private static final String SHINE_FASHION = "fashion";
    private static final String SHINE_TIME = "time";

    private RewardDisplay() {
    }

    /** @return the list for the character: its run's rewards and its world's Winter Countdown when that is on */
    public static DisplayList forCharacter(Char chr) {
        Optional<EventContext> hyperRun = BurningGifts.run(chr);
        Optional<EventContext> beyondRun = beyondRun(chr);
        Optional<EventContext> itemRun = itemRun(chr);
        Optional<EventContext> challengerRun = challengerRun(chr);
        Optional<EventContext> expressRun = expressRun(chr);
        Optional<EventContext> shineRun = shineRun(chr);
        boolean heroic = CharacterMutation.guards(chr);
        WinterCountdown.Settings settings = chr.getAccount() == null ? null : WinterCountdown.settingsOf(chr);
        boolean winterOn = settings != null && settings.on() && settings.schedule() != null;
        Map<Integer, RewardValue> winter = Map.of();
        if (winterOn) {
            try {
                winter = WinterCountdown.rewards(chr.getAccount().getWorldId());
            } catch (SQLException e) {
                log.error("the Winter Countdown rewards of world " + chr.getAccount().getWorldId()
                        + " couldn't be read, so the client keeps its own", e);
                winterOn = false;
            }
        }
        return build(hyperRun, beyondRun, itemRun, challengerRun, expressRun, shineRun, heroic, winter,
                winterOn ? settings.schedule() : null, winterOn);
    }

    /** @return the Beyond run that governs the character's world, else one still taking its claims */
    private static Optional<EventContext> beyondRun(Char chr) {
        if (chr.getAccount() == null) {
            return Optional.empty();
        }
        Instant now = BurningModule.now();
        Optional<EventContext> governing = RunBurns.governing(chr, Track.BEYOND, now);
        return governing.isPresent() ? governing
                : BurningEventService.get().held(chr, Track.BEYOND, now).stream().findFirst();
    }

    private static Optional<EventContext> itemRun(Char chr) {
        if (chr.getAccount() == null) {
            return Optional.empty();
        }
        int worldId = chr.getAccount().getWorldId();
        Instant now = BurningModule.now();
        BurningEventService service = BurningEventService.get();
        return service.itemRunIn(worldId, now)
                .filter(r -> EventSettings.worldScope(service.profile(r)) == EventSettings.WorldScope.ANY
                        || ChallengerWorld.isChallenger(chr))
                .map(r -> new EventContext(r, service.profile(r), Track.ITEM_BURNING_PLUS, chr.getUserId(),
                        chr.getId(), worldId, now));
    }

    private static Optional<EventContext> challengerRun(Char chr) {
        if (chr.getAccount() == null) {
            return Optional.empty();
        }
        int worldId = chr.getAccount().getWorldId();
        Instant now = BurningModule.now();
        BurningEventService service = BurningEventService.get();
        return service.openIn(worldId, Track.CHALLENGER_PASS, now)
                .filter(r -> EventSettings.challengerWorldScope(service.profile(r)) == EventSettings.WorldScope.ANY
                        || ChallengerWorld.isChallenger(chr))
                .map(r -> new EventContext(r, service.profile(r), Track.CHALLENGER_PASS, chr.getUserId(),
                        chr.getId(), worldId, now));
    }

    private static Optional<EventContext> expressRun(Char chr) {
        if (chr.getAccount() == null) {
            return Optional.empty();
        }
        int worldId = chr.getAccount().getWorldId();
        Instant now = BurningModule.now();
        BurningEventService service = BurningEventService.get();
        return service.openIn(worldId, Track.BURNING_EXPRESS, now)
                .map(r -> new EventContext(r, service.profile(r), Track.BURNING_EXPRESS, chr.getUserId(),
                        chr.getId(), worldId, now));
    }

    private static Optional<EventContext> shineRun(Char chr) {
        if (chr.getAccount() == null) {
            return Optional.empty();
        }
        int worldId = chr.getAccount().getWorldId();
        Instant now = BurningModule.now();
        BurningEventService service = BurningEventService.get();
        return service.openIn(worldId, Track.SHINE_PASS, now)
                .map(r -> new EventContext(r, service.profile(r), Track.SHINE_PASS, chr.getUserId(),
                        chr.getId(), worldId, now));
    }

    /** One run that offers any subset of Hyper, Beyond, Item Burning Plus, Challenger Pass, Burning Express, and Shine Pass. */
    public static DisplayList build(Optional<EventContext> run, Map<Integer, RewardValue> winter,
                                    WinterSchedule worldDates, boolean winterOn) {
        return build(run, run, run.filter(c -> c.run().offers(Track.ITEM_BURNING_PLUS)),
                run.filter(c -> c.run().offers(Track.CHALLENGER_PASS)),
                run.filter(c -> c.run().offers(Track.BURNING_EXPRESS)),
                run.filter(c -> c.run().offers(Track.SHINE_PASS)), false, winter, worldDates, winterOn);
    }

    /** The Hyper windows follow the Hyper track's run and the Beyond window the Beyond track's. */
    public static DisplayList build(Optional<EventContext> hyperRun, Optional<EventContext> beyondRun,
                                    Map<Integer, RewardValue> winter, WinterSchedule worldDates, boolean winterOn) {
        return build(hyperRun, beyondRun, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                false, winter, worldDates, winterOn);
    }

    /** Hyper, Beyond, and Item Burning Plus windows each follow their respective open run in the world. */
    public static DisplayList build(Optional<EventContext> hyperRun, Optional<EventContext> beyondRun,
                                    Optional<EventContext> itemRun, Map<Integer, RewardValue> winter,
                                    WinterSchedule worldDates, boolean winterOn) {
        return build(hyperRun, beyondRun, itemRun, Optional.empty(), Optional.empty(), Optional.empty(), false,
                winter, worldDates, winterOn);
    }

    /** Hyper, Beyond, Item Burning Plus, and Challenger Pass windows each follow their respective open run in the world. */
    public static DisplayList build(Optional<EventContext> hyperRun, Optional<EventContext> beyondRun,
                                    Optional<EventContext> itemRun, Optional<EventContext> challengerRun,
                                    boolean heroic, Map<Integer, RewardValue> winter,
                                    WinterSchedule worldDates, boolean winterOn) {
        return build(hyperRun, beyondRun, itemRun, challengerRun, Optional.empty(), Optional.empty(), heroic, winter,
                worldDates, winterOn);
    }

    /** Hyper, Beyond, Item Burning Plus, Challenger Pass, and Burning Express windows each follow their open run. */
    public static DisplayList build(Optional<EventContext> hyperRun, Optional<EventContext> beyondRun,
                                    Optional<EventContext> itemRun, Optional<EventContext> challengerRun,
                                    Optional<EventContext> expressRun, boolean heroic, Map<Integer, RewardValue> winter,
                                    WinterSchedule worldDates, boolean winterOn) {
        return build(hyperRun, beyondRun, itemRun, challengerRun, expressRun, Optional.empty(), heroic, winter,
                worldDates, winterOn);
    }

    /** Hyper, Beyond, Item Burning Plus, Challenger Pass, Burning Express, and Shine Pass windows each follow their open run. */
    public static DisplayList build(Optional<EventContext> hyperRun, Optional<EventContext> beyondRun,
                                    Optional<EventContext> itemRun, Optional<EventContext> challengerRun,
                                    Optional<EventContext> expressRun, Optional<EventContext> shineRun,
                                    boolean heroic, Map<Integer, RewardValue> winter,
                                    WinterSchedule worldDates, boolean winterOn) {
        return build(RewardDisplayData.slots(), RewardDisplayData.dates(), hyperRun, beyondRun, itemRun,
                challengerRun, expressRun, shineRun, heroic, winter, worldDates, winterOn);
    }

    static DisplayList build(List<Slot> slots, List<DateNode> dates, Optional<EventContext> hyperRun,
                             Optional<EventContext> beyondRun, Map<Integer, RewardValue> winter,
                             WinterSchedule worldDates, boolean winterOn) {
        return build(slots, dates, hyperRun, beyondRun, Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), false, winter, worldDates, winterOn);
    }

    static DisplayList build(List<Slot> slots, List<DateNode> dates, Optional<EventContext> hyperRun,
                             Optional<EventContext> beyondRun, Optional<EventContext> itemRun,
                             Optional<EventContext> challengerRun, Optional<EventContext> expressRun,
                             Optional<EventContext> shineRun, boolean heroic, Map<Integer, RewardValue> winter,
                             WinterSchedule worldDates, boolean winterOn) {
        List<Entry> entries = new ArrayList<>();
        List<Reward> hyperRewards = RunRewards.all(hyperRun);
        List<Reward> beyondRewards = RunRewards.all(beyondRun);
        Set<String> beyondWindows = new HashSet<>();
        for (Slot slot : slots) {
            if (slot.kind() == SlotKind.BEYOND) {
                beyondWindows.add(slot.window());
            }
        }
        for (Slot slot : slots) {
            switch (slot.kind()) {
                case HYPER -> stepEntries(entries, slot, hyperRewards);
                case BEYOND -> stepEntries(entries, slot, beyondRewards);
                case WINTER, WINTER_TOOLTIP -> {
                    if (winterOn) {
                        winterEntries(entries, slot, winter.get(slot.level()));
                    }
                }
                case ITEM_KEY -> itemKeyEntries(entries, slot, itemRun);
                case CHALLENGER_NORMAL, CHALLENGER_EXP, CHALLENGER_PREMIUM ->
                        challengerEntries(entries, slot, challengerRun, heroic);
                case EXPRESS_GENERAL, EXPRESS_SPECIAL ->
                        expressEntries(entries, slot, expressRun);
                case SHINE_NORMAL, SHINE_PREMIUM, SHINE_COMPLETE, SHINE_FASHION, SHINE_TIME ->
                        shineEntries(entries, slot, shineRun);
                case ICON -> {
                }
            }
        }
        for (DateNode node : dates) {
            dateEntry(node, beyondWindows.contains(node.window()) ? beyondRun : hyperRun, worldDates, winterOn)
                    .ifPresent(entries::add);
        }
        itemDateLabels(entries, itemRun);
        return new DisplayList(revision(entries), List.copyOf(entries));
    }

    /** @return the shipped or run-changed reward a step slot of the client's window shows, null when it has none */
    static Reward rewardOf(List<Reward> rewards, Slot slot) {
        if (slot.qrexKey() == RewardDisplayData.NO_KEY) {
            return null;
        }
        boolean beyond = slot.kind() == SlotKind.BEYOND;
        Kind kind = beyond ? Kind.BEYOND : Kind.HYPER;
        int number = slot.qrexKey() % (beyond ? BEYOND_KEY_BLOCK : HYPER_KEY_BLOCK);
        for (Reward r : rewards) {
            if (r.kind() == kind && r.level() == slot.level() && r.slot() == number) {
                return r;
            }
        }
        return null;
    }

    private static void stepEntries(List<Entry> entries, Slot slot, List<Reward> rewards) {
        Reward reward = rewardOf(rewards, slot);
        if (reward == null) {
            return;
        }
        int item = reward.isSolErda() ? RewardDisplayData.solErdaIcon() : reward.item();
        String text = RunRewards.countText(RunRewards.valueOf(reward));
        if (item != slot.clientItem()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + REWARD_ID, item));
        }
        if (!text.equals(slot.clientText())) {
            entries.add(Entry.text(slot.path() + SEPARATOR + REWARD_STR, text));
        }
    }

    private static void winterEntries(List<Entry> entries, Slot slot, RewardValue value) {
        if (value == null) {
            return;
        }
        if (slot.kind() == SlotKind.WINTER_TOOLTIP) {
            if (value.item() != slot.clientItem()) {
                entries.add(Entry.number(slot.path() + SEPARATOR + TOOLTIP_ITEM_ID, value.item()));
            }
            return;
        }
        if (value.item() != slot.clientItem()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_ID, value.item()));
        }
        if (slot.countShown() && !String.valueOf(value.count()).equals(slot.clientText())) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_COUNT, value.count()));
        }
    }

    private static void itemKeyEntries(List<Entry> entries, Slot slot, Optional<EventContext> itemRun) {
        if (itemRun.isEmpty()) {
            return;
        }
        boolean eightStages = EventSettings.stageProfile(itemRun.get().profile()) == EventSettings.StageProfile.EIGHT;
        String targetWindow = eightStages ? WINDOW_ITEM_EIGHT : WINDOW_ITEM_ELEVEN;
        if (!slot.window().equals(targetWindow)) {
            return;
        }
        RewardValue key = effectiveItemKey(itemRun.get().profile());
        if (key.item() != slot.clientItem()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_ID, key.item()));
        }
        int clientCount = slot.clientText().isEmpty() ? 0 : Integer.parseInt(slot.clientText());
        if (slot.countShown() && key.count() != clientCount) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_COUNT, key.count()));
        }
    }

    private static void challengerEntries(List<Entry> entries, Slot slot, Optional<EventContext> challengerRun,
                                          boolean heroic) {
        if (challengerRun.isEmpty()) {
            return;
        }
        String track = switch (slot.kind()) {
            case CHALLENGER_EXP -> CHALLENGER_EXP;
            case CHALLENGER_PREMIUM -> CHALLENGER_PREMIUM;
            default -> CHALLENGER_NORMAL;
        };
        String key = CHALLENGER_SLOT_PREFIX + track + CHALLENGER_KEY_SEPARATOR + slot.level();
        RewardValue override = challengerRun.get().profile().overrides().rewards().get(key);
        if (override == null) {
            return;
        }
        int clientCount = overrideItemEntries(entries, slot, override);
        if (heroic && slot.kind() == SlotKind.CHALLENGER_PREMIUM && slot.level() == CHALLENGER_HEROIC_CUBE_LEVEL) {
            if (override.item() != CHALLENGER_HEROIC_CUBE_ITEM) {
                entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_ID_REBOOT, override.item()));
            }
            if (slot.countShown() && override.count() != clientCount) {
                entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_COUNT_REBOOT, override.count()));
            }
        }
    }

    private static void expressEntries(List<Entry> entries, Slot slot, Optional<EventContext> expressRun) {
        if (expressRun.isEmpty()) {
            return;
        }
        String track = slot.kind() == SlotKind.EXPRESS_SPECIAL ? EXPRESS_SPECIAL : EXPRESS_GENERAL;
        String key = EXPRESS_SLOT_PREFIX + track + CHALLENGER_KEY_SEPARATOR + slot.level();
        RewardValue override = expressRun.get().profile().overrides().rewards().get(key);
        if (override != null) {
            overrideItemEntries(entries, slot, override);
        }
    }

    private static void shineEntries(List<Entry> entries, Slot slot, Optional<EventContext> shineRun) {
        if (shineRun.isEmpty()) {
            return;
        }
        String track = switch (slot.kind()) {
            case SHINE_PREMIUM -> SHINE_PREMIUM;
            case SHINE_COMPLETE -> SHINE_COMPLETE;
            case SHINE_FASHION -> SHINE_FASHION;
            case SHINE_TIME -> SHINE_TIME;
            default -> SHINE_NORMAL;
        };
        String key = SHINE_SLOT_PREFIX + track + CHALLENGER_KEY_SEPARATOR + slot.level();
        RewardValue override = shineRun.get().profile().overrides().rewards().get(key);
        if (override != null) {
            overrideItemEntries(entries, slot, override);
        }
    }

    private static int overrideItemEntries(List<Entry> entries, Slot slot, RewardValue override) {
        int clientCount = slot.clientText().isEmpty() ? 0 : Integer.parseInt(slot.clientText());
        if (override.item() != slot.clientItem()) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_ID, override.item()));
        }
        if (slot.countShown() && override.count() != clientCount) {
            entries.add(Entry.number(slot.path() + SEPARATOR + ITEM_COUNT, override.count()));
        }
        return clientCount;
    }

    private static RewardValue effectiveItemKey(BurningEventData profile) {
        Optional<RewardValue> override = profile.overrides().reward(ITEM_KEY_SLOT);
        if (override.isPresent()) {
            return override.get();
        }
        int itemId = ruleInt(profile, ITEM_KEY_ITEM_RULE, DEFAULT_KEY_ITEM);
        int count = ruleInt(profile, ITEM_KEYS_PER_STAGE_RULE, DEFAULT_KEYS_PER_STAGE);
        return new RewardValue(itemId, count, 0);
    }

    private static int ruleInt(BurningEventData profile, String key, int fallback) {
        if (profile == null) {
            return fallback;
        }
        Optional<String> raw = profile.overrides().rule(key);
        if (raw.isEmpty()) {
            try {
                raw = profile.optionalRule(key);
            } catch (IllegalStateException e) {
                return fallback;
            }
        }
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.get().trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void itemDateLabels(List<Entry> entries, Optional<EventContext> itemRun) {
        if (itemRun.isEmpty() || EventSettings.stageProfile(itemRun.get().profile()) == EventSettings.StageProfile.EIGHT) {
            return;
        }
        DateTimeFormatter fmt = ITEM_LABEL_DATE.withZone(FileTime.clientZone());
        String range = fmt.format(itemRun.get().run().config().start()) + " ~ "
                + fmt.format(itemRun.get().run().progressionEnd());
        if (range.equals(ITEM_LABEL_DEFAULT)) {
            return;
        }
        for (String path : ITEM_DATE_LABELS) {
            entries.add(Entry.text(path, range));
        }
    }

    private static Optional<Entry> dateEntry(DateNode node, Optional<EventContext> run, WinterSchedule world,
                                             boolean winterOn) {
        Anchor anchor = node.anchor();
        long value;
        if (anchor == Anchor.RUN_END_START || anchor == Anchor.RUN_END_END) {
            if (run.isEmpty()) {
                return Optional.empty();
            }
            Instant end = run.get().run().progressionEnd();
            LocalDate lastDay = LocalDateTime.ofInstant(end, FileTime.clientZone()).toLocalDate();
            value = DisplayClock.toClient(lastDay.atTime(anchor == Anchor.RUN_END_START ? FIRST_MINUTE : LAST_MINUTE));
        } else {
            if (!winterOn || world == null) {
                return Optional.empty();
            }
            LocalDate from = winterDay(WinterSchedule.CLIENT, anchor), to = winterDay(world, anchor);
            value = DisplayClock.toClient(DisplayClock.wall(node.clientValue())
                    .plusDays(ChronoUnit.DAYS.between(from, to)));
        }
        return value == node.clientValue() ? Optional.empty() : Optional.of(Entry.number(node.path(), value));
    }

    private static LocalDate winterDay(WinterSchedule schedule, Anchor anchor) {
        return switch (anchor) {
            case WINTER_START -> schedule.start();
            case WINTER_DDAY -> schedule.dday();
            case WINTER_END -> schedule.end();
            default -> throw new IllegalArgumentException(anchor + " isn't a Winter date");
        };
    }

    /** @return a hash of the entries that doesn't change from one run of the server to the next */
    private static int revision(List<Entry> entries) {
        int hash = 1;
        for (Entry e : entries) {
            hash = HASH_BASE * hash + Objects.hash(e.path(), e.kind().name(), e.number(), e.text());
        }
        return hash;
    }
}
