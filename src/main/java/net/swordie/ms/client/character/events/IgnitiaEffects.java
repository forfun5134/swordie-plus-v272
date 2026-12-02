package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.HeroicItemReward;
import net.swordie.ms.client.character.events.ItemBurningEquipment.Refused;
import net.swordie.ms.client.character.events.ItemBurningProgress.Participation;
import net.swordie.ms.client.character.events.ItemBurningProgress.State;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.Track;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.LongFunction;
import java.util.function.Supplier;

/**
 * Ignitia: a Challenger Key lights one body part for the run. While the character's Item Burning equipment is out, the
 * item worn there counts toward the Ignitia set in place of its own set (unless its own set is one the event excludes),
 * through the ordinary set-stat calculation. The client reads the same state from a quest-ex record (start, season,
 * one flag per body part, keyed by the slot table's row); the server's key ledger is the record and the quest-ex is
 * written from it. Zero's Lazuli and Lapis take no key from the inventory (the client refuses them): Zero lights its
 * weapon slot through an NPC, which the profile names ({@code item.ignitia_zero_npc}); without it Zero can't.
 */
public final class IgnitiaEffects {
    private static final Logger log = LogManager.getLogger(IgnitiaEffects.class);

    static final String RECORD_RULE = "item.ignitia_record";
    static final String SEASON_RULE = "item.ignitia_season";
    static final String FLAG_RULE = "item.ignitia_flag";
    static final String SET_RULE = "item.ignitia_set";
    static final String EXCLUDED_RULE = "item.ignitia_excluded_sets";
    static final String ZERO_NPC_RULE = "item.ignitia_zero_npc";
    static final String SLOTS_RULE = "item.slots";
    /** the record's keys the client checks before any slot flag (Etc.wz GL_ItemBurningChallenge quest) */
    static final String START_KEY = "start";
    static final String SEASON_KEY = "season";
    static final String ON = "1";

    private static final String SCOPE_PREFIX = "burning-event:";
    private static final String APPLY = "ignitia:";
    private static final String LIST_SEPARATOR = ";";

    private static final IgnitiaEffects SERVER = new IgnitiaEffects(HikariCPDataSource::getConnection,
            ItemBurningEquipment.NO_FAULTS, Instant::now,
            (LongFunction<BurningEventData>) runId -> BurningEventService.get().profile(runId));

    private final EconomicTransaction transactions;
    private final ItemBurningEquipment.Faults faults;
    private final Supplier<Instant> clock;
    /** the profile a run plays by, by its id */
    private final LongFunction<BurningEventData> profiles;

    /**
     * The profile's Ignitia data.
     *
     * @param slots    the body parts a key can light, in the slot table's order (the flag's number is the index)
     * @param excluded the sets whose items never count toward Ignitia
     * @param zeroNpc  the NPC through which Zero lights its weapon slot, 0: Zero can't
     */
    record Rules(int record, String season, String flag, int set, List<Integer> slots, Set<Integer> excluded,
                 int keyItem, int zeroNpc) {
        static Rules of(BurningEventData profile) {
            return new Rules(Integer.parseInt(profile.rule(RECORD_RULE)), profile.rule(SEASON_RULE),
                    profile.rule(FLAG_RULE), Integer.parseInt(profile.rule(SET_RULE)), numbers(profile.rule(SLOTS_RULE)),
                    Set.copyOf(numbers(profile.rule(EXCLUDED_RULE))),
                    Integer.parseInt(profile.rule(ItemBurningMissions.KEY_ITEM_RULE)),
                    profile.optionalRule(ZERO_NPC_RULE).map(Integer::parseInt).orElse(0));
        }

        /** @return the record key of a body part's flag, or null when no key can light it */
        String flagOf(int slot) {
            int index = slots.indexOf(slot);
            return index < 0 ? null : flag + index;
        }
    }

    private record Applied(Set<Integer> slots, List<HeroicItemReward> plans) {
    }

    private static volatile BurningEventData cachedProfile;
    private static volatile Rules cachedRules;

    /** @param profiles the one profile every run plays by (tests) */
    IgnitiaEffects(EconomicTransaction.Connections connections, ItemBurningEquipment.Faults faults,
                   Supplier<Instant> clock, Supplier<BurningEventData> profiles) {
        this(connections, faults, clock, (LongFunction<BurningEventData>) runId -> profiles.get());
    }

    IgnitiaEffects(EconomicTransaction.Connections connections, ItemBurningEquipment.Faults faults,
                   Supplier<Instant> clock, LongFunction<BurningEventData> profiles) {
        this.transactions = new EconomicTransaction(connections);
        this.faults = faults;
        this.clock = clock;
        this.profiles = profiles;
    }

    /**
     * Uses one Challenger Key on the body part the target is worn in.
     *
     * @param keyItemSn    the key's item row (in the Use inventory)
     * @param targetItemSn the worn item whose body part the key lights
     */
    public static ActionResult apply(Char chr, EventContext ctx, long keyItemSn, long targetItemSn) {
        return SERVER.applyNow(chr, ctx, keyItemSn, targetItemSn, 0);
    }

    /** @return the character's 8-stage Item Burning Plus context while claims are open, empty for 11-stage or none */
    public static Optional<EventContext> eightStageContext(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return Optional.empty();
        }
        return ItemBurningEquipment.context(chr)
                .filter(ctx -> EventSettings.stageProfile(ctx.profile()) == EventSettings.StageProfile.EIGHT
                        && ItemBurningWindow.eightStages(ctx.profile()));
    }

    /** Zero's NPC: uses one of the character's Challenger Keys on the weapon slot (the worn Lazuli). */
    public static ActionResult applyZero(Char chr, EventContext ctx, int npcId) {
        return SERVER.applyZeroNow(chr, ctx, npcId);
    }

    ActionResult applyZeroNow(Char chr, EventContext ctx, int npcId) {
        Rules rules = ctx == null ? null : rules(ctx.profile());
        if (chr == null || rules == null || rules.zeroNpc() == 0 || npcId != rules.zeroNpc()) {
            return ActionResult.INELIGIBLE;
        }
        Item key = chr.getConsumeInventory().getItemByItemID(rules.keyItem());
        Equip lazuli = zeroWeapon(chr);
        if (key == null || lazuli == null) {
            return ActionResult.INELIGIBLE;
        }
        return applyNow(chr, ctx, key.getId(), lazuli.getId(), npcId);
    }

    /** What Zero's NPC offers a character. */
    public enum ZeroOffer {
        NONE,
        /** light the weapon slot with one of the character's keys */
        APPLY,
        /** write the lit slot's record again (after a scroll) */
        RESTORE
    }

    /**
     * @return APPLY to a Zero whose Challenger equipment is out in the run, who wears its Lazuli, holds a key and whose
     * weapon slot isn't lit; RESTORE once it is lit; NONE to everyone else and at any other NPC
     */
    public static ZeroOffer zeroOffer(Char chr, EventContext ctx, int npcId) {
        return SERVER.zeroOfferNow(chr, ctx, npcId);
    }

    ZeroOffer zeroOfferNow(Char chr, EventContext ctx, int npcId) {
        if (chr == null || ctx == null || !JobConstants.isZero(chr.getJob())) {
            return ZeroOffer.NONE;
        }
        Rules rules = rules(ctx.profile());
        if (rules == null || rules.zeroNpc() == 0 || npcId != rules.zeroNpc() || zeroWeapon(chr) == null) {
            return ZeroOffer.NONE;
        }
        Instant now = clock.get();
        boolean out = chr.getItemBurning().participation(ctx.run().id())
                .filter(p -> p.state() == State.ACTIVE && now.isBefore(p.expiresAt())).isPresent();
        if (!out) {
            return ZeroOffer.NONE;
        }
        if (chr.getItemBurning().ignitia(ctx.run().id()).contains(ItemBurningProfile.WEAPON_SLOT)) {
            return ZeroOffer.RESTORE;
        }
        return chr.getConsumeInventory().getItemByItemID(rules.keyItem()) != null ? ZeroOffer.APPLY : ZeroOffer.NONE;
    }

    /** Writes the client's record again from the key ledger and recounts the sets (Zero's NPC, or a stale record). */
    public static void restore(Char chr) {
        if (chr == null || chr.getId() <= 0) {
            return;
        }
        chr.getItemBurning().forget();
        Optional<Participation> p = chr.getItemBurning().current();
        if (p.isEmpty()) {
            return;
        }
        project(chr, SERVER.profiles.apply(p.get().runId()), true);
        chr.getEquippedInventory().recalcBaseStats(chr);
    }

    /**
     * The ordinary set-stat count asks which set a worn equip counts toward.
     *
     * @param ownSet the item's own set (0: none)
     * @return the Ignitia set when the item's body part is lit and its own set isn't excluded, else its own set
     */
    public static int setFor(Char chr, Equip equip, int ownSet) {
        if (chr == null || equip == null || chr.getId() <= 0 || !chr.getItemBurning().isLoaded()) {
            return ownSet;
        }
        Optional<Participation> p = chr.getItemBurning().current();
        if (p.isEmpty() || !Instant.now().isBefore(p.get().expiresAt())) {
            return ownSet;
        }
        Set<Integer> lit = chr.getItemBurning().ignitia(p.get().runId());
        if (lit.isEmpty() || !lit.contains(Math.abs((int) equip.getBagIndex()))) {
            return ownSet;
        }
        Rules rules = rules(BurningEventService.get().profile(p.get().runId()));
        return rules == null || rules.excluded().contains(ownSet) ? ownSet : rules.set();
    }

    /** @return the profile's Ignitia data, null while Item Burning Plus is unavailable */
    static Rules rules(BurningEventData profile) {
        if (profile == cachedProfile) {
            return cachedRules;
        }
        Rules res = null;
        if (profile.available(Track.ITEM_BURNING_PLUS)) {
            try {
                res = Rules.of(profile);
            } catch (RuntimeException e) {
                log.error("[Burning events] The Ignitia rules can't be read", e);
            }
        }
        cachedRules = res;
        cachedProfile = profile;
        return res;
    }

    ActionResult applyNow(Char chr, EventContext ctx, long keyItemSn, long targetItemSn, int npcId) {
        if (chr == null || ctx == null || ctx.track() != Track.ITEM_BURNING_PLUS || ctx.characterId() != chr.getId()
                || ctx.userId() != chr.getUserId() || chr.getAccount() == null
                || ctx.worldId() != chr.getAccount().getWorldId()) {
            return ActionResult.INELIGIBLE;
        }
        Instant now = clock.get();
        CharacterMutation.LOCK.lock();
        try {
            if (CharacterMutation.isQuarantined(chr)) {
                return ActionResult.RETRY;
            }
            Applied[] applied = {null};
            EventContext.QuotaKey quota = ctx.quotaKey();
            EconomicTransaction.Outcome outcome;
            try {
                outcome = transactions.execute(SCOPE_PREFIX + quota.runId() + ":" + quota.userId() + ":"
                                + quota.track().name(), APPLY + chr.getId() + ":" + keyItemSn + ":" + targetItemSn,
                        con -> applied[0] = write(con, chr, ctx, keyItemSn, targetItemSn, npcId, now));
            } catch (Refused r) {
                log.info(String.format("[Burning events] %s (%d) Ignitia key %d on %d refused: %s", chr.getName(),
                        chr.getId(), keyItemSn, targetItemSn, r.getMessage()));
                return r.result();
            } catch (RuntimeException e) {
                log.error("[Burning events] Ignitia key of " + chr.getId() + " failed", e);
                return ActionResult.RETRY;
            }
            return switch (outcome) {
                case COMMITTED -> {
                    try {
                        faults.at(ItemBurningEquipment.FAULT_PUBLISH);
                        for (HeroicItemReward plan : applied[0].plans()) {
                            plan.publish();
                        }
                        chr.getItemBurning().publishIgnitia(quota.runId(), applied[0].slots());
                        project(chr, ctx.profile(), true);
                        chr.getEquippedInventory().recalcBaseStats(chr);
                        if (chr.isOnline() && chr.getClient() != null && chr.getField() != null) {
                            chr.chatMessage(ChatType.Notice2, "The Ignitia set effect now lights that slot.");
                        }
                        yield ActionResult.APPLIED;
                    } catch (SQLException | RuntimeException e) {
                        log.error("[Burning events] Ignitia key of " + chr.getId() + " is committed but could not "
                                + "reach the character", e);
                        quarantine(chr);
                        yield ActionResult.RETRY;
                    }
                }
                case ALREADY_COMMITTED -> {
                    chr.getItemBurning().forget();
                    yield ActionResult.ALREADY_APPLIED;
                }
                case ROLLED_BACK -> ActionResult.RETRY;
                case UNKNOWN -> {
                    quarantine(chr);
                    yield ActionResult.RETRY;
                }
            };
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    private Applied write(Connection con, Char chr, EventContext ctx, long keyItemSn, long targetItemSn, int npcId,
                          Instant now) throws SQLException {
        Rules rules = rules(ctx.profile());
        if (rules == null) {
            throw new Refused(ActionResult.INELIGIBLE, "Item Burning Plus is unavailable");
        }
        BurningEventRun run = BurningEventStore.lock(con, ctx.run().id());
        if (run == null || !run.config().profileId().equals(ctx.profile().id()) || !run.offers(Track.ITEM_BURNING_PLUS)
                || !run.includes(ctx.worldId()) || !run.phase(now).claimsOpen()) {
            throw new Refused(ActionResult.INELIGIBLE, "the run isn't open");
        }
        Participation p = ItemBurningEquipment.lockProgress(con, run.id(), chr.getId());
        if (p == null || p.state() != State.ACTIVE || !now.isBefore(p.expiresAt())) {
            throw new Refused(ActionResult.INELIGIBLE, "no Challenger equipment out in this run");
        }
        Item key = held(chr, keyItemSn);
        if (key == null || key.getItemId() != rules.keyItem()) {
            throw new Refused(ActionResult.INELIGIBLE, "the key " + keyItemSn + " isn't in the Use inventory");
        }
        Equip target = wornItem(chr, targetItemSn);
        if (target == null) {
            throw new Refused(ActionResult.INELIGIBLE, "the target " + targetItemSn + " isn't worn");
        }
        int slot = Math.abs((int) target.getBagIndex());
        if (rules.flagOf(slot) == null) {
            throw new Refused(ActionResult.INELIGIBLE, "body part " + slot + " takes no key");
        }
        boolean zeroWeapon = ItemConstants.isLongOrBigSword(target.getItemId());
        if (zeroWeapon && (rules.zeroNpc() == 0 || npcId != rules.zeroNpc())) {
            throw new Refused(ActionResult.INELIGIBLE, "Zero's weapons take Ignitia only through its NPC");
        }
        if (!zeroWeapon && npcId != 0) {
            throw new Refused(ActionResult.INELIGIBLE, "the NPC lights only Zero's weapon slot");
        }
        int ownSet = target.getInfo() == null ? 0 : target.getInfo().getSetItemID();
        if (rules.excluded().contains(ownSet)) {
            throw new Refused(ActionResult.INELIGIBLE, "set " + ownSet + " takes no Ignitia");
        }
        Set<Integer> lit = litSlots(con, run.id(), chr.getId());
        if (lit.contains(slot)) {
            throw new Refused(ActionResult.ALREADY_APPLIED, "body part " + slot + " is lit already");
        }
        List<HeroicItemReward> plans;
        try {
            plans = HeroicItemReward.prepareExchange(chr, List.of(), Map.of(key, 1), false);
        } catch (IllegalArgumentException e) {
            throw new Refused(ActionResult.INELIGIBLE, "the key can't be used: " + e.getMessage());
        }
        faults.at(ItemBurningEquipment.FAULT_CHECKED);
        for (HeroicItemReward plan : plans) {
            plan.write(con);
        }
        EconomicTransaction.update(con, "INSERT INTO " + ItemBurningProgress.KEYS_TABLE + " (run_id, character_id, "
                        + "slot, key_item_sn, target_item_sn, applied_at_ms) VALUES (?, ?, ?, ?, ?, ?)", run.id(),
                chr.getId(), slot, keyItemSn, targetItemSn, now.toEpochMilli());
        faults.at(ItemBurningEquipment.FAULT_WRITTEN);
        Set<Integer> res = new TreeSet<>(lit);
        res.add(slot);
        return new Applied(res, plans);
    }

    private static Set<Integer> litSlots(Connection con, long runId, int characterId) throws SQLException {
        Set<Integer> res = new HashSet<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT slot FROM " + ItemBurningProgress.KEYS_TABLE
                + " WHERE run_id = ? AND character_id = ? FOR UPDATE")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(rs.getInt(1));
                }
            }
        }
        return res;
    }

    private static Item held(Char chr, long sn) {
        for (Item item : chr.getConsumeInventory().getItems()) {
            if (item.getId() == sn && sn > 0) {
                return item;
            }
        }
        return null;
    }

    private static Equip wornItem(Char chr, long sn) {
        for (Item item : chr.getEquippedInventory().getItems()) {
            if (item.getId() == sn && sn > 0 && item instanceof Equip e) {
                return e;
            }
        }
        return null;
    }

    private static Equip zeroWeapon(Char chr) {
        Item worn = chr.getEquippedInventory().getItemBySlot(ItemBurningProfile.WEAPON_SLOT);
        return worn instanceof Equip e && ItemConstants.isLongOrBigSword(e.getItemId()) ? e : null;
    }

    private static void quarantine(Char chr) {
        CharacterMutation.quarantine(chr);
        chr.getItemBurning().forget();
        if (chr.getClient() != null) {
            chr.getClient().close();
        }
    }

    /**
     * Writes the lit body parts into the client's record: start and season while the equipment is out, a flag per lit
     * part; once it is over, the flags and the start go.
     *
     * @param send whether to tell the client now (at channel entry the record goes out with the character data)
     */
    static void project(Char chr, BurningEventData profile, boolean send) {
        Rules rules = chr == null ? null : rules(profile);
        if (rules == null) {
            return;
        }
        Optional<Participation> p = chr.getItemBurning().current();
        boolean active = p.isPresent() && p.get().state() == State.ACTIVE
                && Instant.now().isBefore(p.get().expiresAt());
        Set<Integer> lit = active ? chr.getItemBurning().ignitia(p.get().runId()) : Set.of();
        Map<String, String> put = new HashMap<>();
        Set<String> remove = new HashSet<>();
        for (int slot : rules.slots()) {
            if (lit.contains(slot)) {
                put.put(rules.flagOf(slot), ON);
            } else {
                remove.add(rules.flagOf(slot));
            }
        }
        if (!active) {
            if (chr.getQuestManager().getQuestById(rules.record()) == null) {
                return;
            }
            remove.add(START_KEY);
        } else {
            put.put(START_KEY, ON);
            put.put(SEASON_KEY, rules.season());
        }
        ItemBurningMissions.record(chr, rules.record(), put, remove, send);
    }

    private static List<Integer> numbers(String text) {
        return Arrays.stream(text.split(LIST_SEPARATOR)).map(String::trim).filter(s -> !s.isEmpty())
                .map(Integer::parseInt).toList();
    }
}
