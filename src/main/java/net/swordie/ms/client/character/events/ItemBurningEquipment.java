package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.HeroicItemReward;
import net.swordie.ms.client.character.events.BurningEventEnrollment.Enrollment;
import net.swordie.ms.client.character.events.ItemBurningProfile.EquipState;
import net.swordie.ms.client.character.events.ItemBurningProgress.Binding;
import net.swordie.ms.client.character.events.ItemBurningProgress.Kind;
import net.swordie.ms.client.character.events.ItemBurningProgress.Participation;
import net.swordie.ms.client.character.events.ItemBurningProgress.State;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.SetItemInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RewardChoice;
import net.swordie.ms.world.events.Track;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.ItemDao;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.LongFunction;
import java.util.function.Supplier;

/**
 * Item Burning Plus equipment: the Participate button's designation and Item Burning Box, the box's Challenger
 * equipment, each stage's upgrade of the whole set, and its expiry. Every piece is bound (run, character, body part)
 * to its item row, and Zero's Lapis and Lazuli carry the weapon's perks over their own values, which expiry gives
 * back. Every change of items, bindings and progress commits on one connection under the mutation lock, and the
 * character only sees it after the commit; a refusal writes nothing and can be tried again.
 */
public final class ItemBurningEquipment {
    private static final Logger log = LogManager.getLogger(ItemBurningEquipment.class);

    /** v271.5 set counting and Zero weapon tooltips read this quest-ex record as a decimal set id. */
    private static final int ZERO_SET_RECORD = 41907;

    /** Test hooks inside the transaction and at publication. */
    interface Faults {
        void at(String point) throws SQLException;
    }

    static final Faults NO_FAULTS = point -> {
    };
    /** after the rules passed and the items fit, before anything is written */
    static final String FAULT_CHECKED = "checked";
    /** after every row is written, before the receipt and the commit */
    static final String FAULT_WRITTEN = "written";
    /** after the commit, before the character sees it */
    static final String FAULT_PUBLISH = "publish";

    private static final String SCOPE_PREFIX = "burning-event:";
    private static final String PARTICIPATE = "participate:";
    private static final String REISSUE = "reissue:";
    private static final String OPEN = "open:";
    private static final String UPGRADE = "upgrade:";
    private static final String EXPIRE = "expire:";
    private static final String RELEASE = "release:";
    /** a job id / this is the class group the profile's JOB:<n> rows name */
    private static final int JOB_GROUP = 100;

    private static final ItemBurningEquipment SERVER = new ItemBurningEquipment(HikariCPDataSource::getConnection,
            NO_FAULTS, Instant::now, (LongFunction<BurningEventData>) runId -> BurningEventService.get().profile(runId));

    private final EconomicTransaction transactions;
    private final BurningEventEnrollment enrollment;
    private final Faults faults;
    private final Supplier<Instant> clock;
    /** the profile a run plays by, by its id */
    private final LongFunction<BurningEventData> profiles;

    /** A refusal inside a transaction: nothing is written. */
    static final class Refused extends RuntimeException {
        private final ActionResult result;

        Refused(ActionResult result, String reason) {
            super(reason, null, false, false);
            this.result = result;
        }

        ActionResult result() {
            return result;
        }
    }

    /** A piece the box issues: its body part and item. */
    record Piece(int slot, int itemId) {
    }

    /** What the box issues: the Challenger set and one piece per body part. */
    record Issue(int setId, List<Piece> pieces) {
    }

    /** A bound piece and what an upgrade makes of it. */
    private record Planned(Equip live, Equip planned, boolean unequip, int bodyPart) {
    }

    private record Committed(Participation participation, List<Binding> bindings, Enrollment enrollment,
                             List<HeroicItemReward> plans, List<Planned> pieces,
                             List<Item> removed, Extra extra) {
        Committed(Participation participation, List<Binding> bindings, Enrollment enrollment,
                  List<HeroicItemReward> plans, List<Planned> pieces, List<Item> removed) {
            this(participation, bindings, enrollment, plans, pieces, removed, Extra.NONE);
        }
    }

    /**
     * The rest of a stage claim (objectives, crests, keys): written in the upgrade's transaction after the upgrade's
     * own checks passed, so the stage, its cost and its rewards commit or fail together.
     */
    interface StageExtra {
        StageExtra NONE = (con, run, p, now) -> Extra.NONE;

        /** @throws Refused when the stage can't be claimed: nothing is written */
        Extra write(Connection con, BurningEventRun run, Participation p, Instant now) throws SQLException;
    }

    /** What a stage claim wrote besides the upgrade: items to publish, then what the character is told. */
    record Extra(List<HeroicItemReward> plans, Runnable publish) {
        static final Extra NONE = new Extra(List.of(), () -> {
        });
    }

    /** @param profiles the one profile every run plays by (tests) */
    ItemBurningEquipment(EconomicTransaction.Connections connections, Faults faults, Supplier<Instant> clock,
                         Supplier<BurningEventData> profiles) {
        this(connections, faults, clock, (LongFunction<BurningEventData>) runId -> profiles.get());
    }

    ItemBurningEquipment(EconomicTransaction.Connections connections, Faults faults, Supplier<Instant> clock,
                         LongFunction<BurningEventData> profiles) {
        this.transactions = new EconomicTransaction(connections);
        this.enrollment = new BurningEventEnrollment(connections, BurningEventEnrollment.NO_FAULTS, clock);
        this.faults = faults;
        this.clock = clock;
        this.profiles = profiles;
    }

    /**
     * @return the Item Burning Plus run the character took part in while its claims are open (one per character), else
     * its world's active run
     */
    public static Optional<EventContext> context(Char chr) {
        return BurningEventService.get().own(chr, Track.ITEM_BURNING_PLUS, Instant.now());
    }

    /** The Participate button: designates the character (once per login and run) and hands out the Item Burning Box. */
    public static ActionResult participate(Char chr, EventContext ctx) {
        return SERVER.participateNow(chr, ctx);
    }

    /**
     * Opens the character's Item Burning Box: uses it up and issues the Challenger equipment, bound to the character.
     *
     * @param itemSn the box's item row (never a template from the client)
     * @param choice the Challenger weapon, when the character may wear more than one ({@link #choices})
     */
    public static ActionResult openBox(Char chr, EventContext ctx, long itemSn, RewardChoice choice) {
        return SERVER.openBoxNow(chr, ctx, itemSn, choice);
    }

    /**
     * Raises the character's Challenger equipment to the stage: every piece is taken off and changed at once, in one
     * transaction with its bindings and progress, and the character sees it after the commit.
     */
    public static ActionResult issue(Char chr, EventContext ctx, int stage) {
        return SERVER.upgradeNow(chr, ctx, stage);
    }

    /** Ends the character's equipment whose time is over: the items go, Zero's weapons get their own values back. */
    public static void expire(Char chr, Instant now) {
        SERVER.expireNow(chr, now);
    }

    /** At channel entry, before the equipment's stats count: expiry, then each piece set back to its stage. */
    public static void onEnter(Char chr) {
        SERVER.enter(chr);
    }

    /** @return the Challenger weapons the box lets the character choose from (empty for Zero) */
    public static List<Integer> choices(Char chr, EventContext ctx) {
        try {
            return weapons(chr, ItemBurningProfile.of(ctx.profile()));
        } catch (IllegalStateException e) {
            return List.of();
        }
    }

    /**
     * Fusion Anvil and Soul Enchanter: an issued piece refuses them; on a Zero weapon that carries the Challenger set
     * effect they end the set effect first (for good), then the use goes on.
     *
     * @return whether the item may be changed now
     */
    public static boolean allowSetEffect(Char chr, Equip equip) {
        return SERVER.setEffect(chr, equip);
    }

    /**
     * Zero's worn Lapis or Lazuli in a set-effect slot counts as a piece of its Challenger set while the equipment is
     * out (Zero's weapons get the set effect only, never stars, flames, scrolls or potential).
     *
     * @param setCount the worn pieces per set, which this adds to
     */
    public static void addSetPieces(Char chr, Map<Integer, Integer> setCount) {
        if (chr == null || chr.getId() <= 0 || !JobConstants.isZero(chr.getJob())) {
            return;
        }
        for (Participation p : chr.getItemBurning().participations()) {
            if (p.state() != State.ACTIVE) {
                continue;
            }
            for (Binding b : chr.getItemBurning().bindings(p.runId())) {
                if (b.kind() == Kind.OVERLAY && b.active() && zeroWeaponIn(chr, b.slot()) != null) {
                    setCount.merge(p.setId(), 1, Integer::sum);
                }
            }
        }
    }

    private static Equip zeroWeaponIn(Char chr, int slot) {
        Item worn = chr.getEquippedInventory().getItemBySlot(slot);
        return worn instanceof Equip e && ItemConstants.isLongOrBigSword(e.getItemId()) && !e.isVestige() ? e : null;
    }

    /** @return the active binding of an issued piece, or of the set-effect slot a Zero weapon is worn in */
    private static Binding activeBinding(Char chr, Equip equip) {
        if (chr == null || equip == null || chr.getId() <= 0) {
            return null;
        }
        for (Binding b : chr.getItemBurning().bindings()) {
            if (!b.active()) {
                continue;
            }
            if (b.kind() == Kind.ISSUED ? equip.getId() > 0 && b.itemSn() == equip.getId()
                    : zeroWeaponIn(chr, b.slot()) == equip) {
                return b;
            }
        }
        return null;
    }

    /** @return the character's issued pieces as that stage leaves them, for the window's stage display */
    public static List<Equip> preview(Char chr, Participation p, int stage) {
        return SERVER.previewNow(chr, p, stage);
    }

    List<Equip> previewNow(Char chr, Participation p, int stage) {
        ItemBurningProfile items;
        try {
            items = ItemBurningProfile.of(profiles.apply(p.runId()));
        } catch (IllegalStateException e) {
            return List.of();
        }
        boolean heroic = heroic(chr);
        List<Equip> res = new ArrayList<>();
        for (Binding b : chr.getItemBurning().bindings(p.runId())) {
            if (b.kind() != Kind.ISSUED) {
                continue;
            }
            Equip piece = template(b.itemTemplate());
            ItemBurningItems.issue(piece, template(b.itemTemplate()), items.state(Math.min(stage, items.stages()),
                    heroic, p.setId(), classProfile(chr), jobGroup(chr), b.slot()), classProfile(chr).magic());
            res.add(piece);
        }
        return res;
    }

    /** @return whether Item Burning Plus binds the item now (its character's committed bindings) */
    public static boolean isBound(Item item) {
        if (item == null || item.getId() <= 0) {
            return false;
        }
        Inventory inv = item.getInventory();
        Char chr = inv == null ? null : inv.getChr();
        return chr != null && chr.getId() > 0 && chr.getItemBurning().binds(item.getId());
    }

    public static String message(ActionResult result) {
        return switch (result) {
            case APPLIED -> "Item Burning Plus: done.";
            case ALREADY_APPLIED -> "Item Burning Plus: that's already done.";
            case INELIGIBLE -> "This character can't do that in Item Burning Plus.";
            case FULL_INVENTORY -> "Make room in your Equip inventory, then try again.";
            case RETRY -> "Item Burning Plus could not confirm that. Reconnect and try again.";
        };
    }

    /** @return the Challenger weapons the character can wear, over every set whose armor it can wear */
    static List<Integer> weapons(Char chr, ItemBurningProfile p) {
        if (JobConstants.isZero(chr.getJob())) {
            return List.of();
        }
        List<Integer> res = new ArrayList<>();
        for (var e : wearable(chr, p).entrySet()) {
            res.addAll(e.getValue().getOrDefault(ItemBurningProfile.WEAPON_SLOT, List.of()));
        }
        return res;
    }

    /** @return per set whose every issued body part the character can wear: the pieces by body part */
    private static Map<Integer, Map<Integer, List<Integer>>> wearable(Char chr, ItemBurningProfile p) {
        boolean zero = JobConstants.isZero(chr.getJob());
        List<Integer> slots = p.issuedSlots(zero);
        int gender = chr.getAvatarData().getCharacterStat().getGender();
        Map<Integer, Map<Integer, List<Integer>>> res = new LinkedHashMap<>();
        for (int setId : p.sets()) {
            SetItemInfo set = EtcData.getSetItemInfoById(setId);
            if (set == null) {
                throw new IllegalStateException("Challenger set " + setId + " isn't in the data");
            }
            Map<Integer, List<Integer>> bySlot = new TreeMap<>();
            for (int itemId : new TreeSet<>(set.getItemIds())) {
                int slot = ItemConstants.getBodyPartFromItem(itemId, gender);
                if (slots.contains(slot) && EquipDropFilter.isUsableBy(itemId, chr)) {
                    bySlot.computeIfAbsent(slot, s -> new ArrayList<>()).add(itemId);
                }
            }
            if (bySlot.keySet().containsAll(slots)) {
                res.put(setId, bySlot);
            }
        }
        return res;
    }

    /** @return the pieces the box issues; refused when the choice doesn't fit the character */
    static Issue issue(Char chr, ItemBurningProfile p, RewardChoice choice) {
        Map<Integer, Map<Integer, List<Integer>>> sets = wearable(chr, p);
        int setId;
        int weapon = 0;
        if (JobConstants.isZero(chr.getJob())) {
            if (sets.size() != 1 || !choice.isNone()) {
                throw new Refused(ActionResult.INELIGIBLE, "Zero's Challenger set isn't one set (" + sets.keySet()
                        + ") or a choice was sent");
            }
            setId = sets.keySet().iterator().next();
        } else {
            List<Integer> weapons = weapons(chr, p);
            if (choice.isNone() && weapons.size() == 1) {
                weapon = weapons.get(0);
            } else if (!choice.isNone() && weapons.contains(choice.itemId())) {
                weapon = choice.itemId();
            } else {
                throw new Refused(ActionResult.INELIGIBLE, "the weapon " + choice.itemId() + " isn't one of "
                        + weapons);
            }
            int chosen = weapon;
            setId = sets.entrySet().stream().filter(e -> e.getValue().get(ItemBurningProfile.WEAPON_SLOT)
                    .contains(chosen)).findFirst().orElseThrow().getKey();
        }
        List<Piece> pieces = new ArrayList<>();
        for (int slot : p.issuedSlots(JobConstants.isZero(chr.getJob()))) {
            if (slot == ItemBurningProfile.WEAPON_SLOT) {
                pieces.add(new Piece(slot, weapon));
                continue;
            }
            List<Integer> ids = sets.get(setId).get(slot);
            if (ids.size() != 1) {
                throw new Refused(ActionResult.INELIGIBLE, "set " + setId + " has " + ids + " for body part " + slot);
            }
            pieces.add(new Piece(slot, ids.get(0)));
        }
        return new Issue(setId, pieces);
    }

    private static boolean heroic(Char chr) {
        return CharacterMutation.guards(chr);
    }

    private static int jobGroup(Char chr) {
        return chr.getJob() / JOB_GROUP;
    }

    private static boolean ownContext(Char chr, EventContext ctx) {
        return chr != null && ctx != null && ctx.track() == Track.ITEM_BURNING_PLUS && chr.getAvatarData() != null
                && chr.getAccount() != null && chr.getUserId() > 0 && ctx.characterId() == chr.getId()
                && ctx.userId() == chr.getUserId() && ctx.worldId() == chr.getAccount().getWorldId();
    }

    private interface Writer {
        Committed write(Connection con) throws SQLException;
    }

    private interface Publisher {
        void publish(Committed committed) throws SQLException;
    }

    private ActionResult run(Char chr, EventContext ctx, String operation, Writer writer, Publisher publisher) {
        if (!ownContext(chr, ctx)) {
            log.info(String.format("[Burning events] Item Burning %s refused: the context isn't character %s's",
                    operation, chr == null ? "-" : chr.getId()));
            return ActionResult.INELIGIBLE;
        }
        CharacterMutation.LOCK.lock();
        try {
            if (CharacterMutation.isQuarantined(chr)) {
                return ActionResult.RETRY;
            }
            EventContext.QuotaKey quota = ctx.quotaKey();
            Committed[] committed = {null};
            EconomicTransaction.Outcome outcome;
            try {
                outcome = transactions.execute(SCOPE_PREFIX + quota.runId() + ":" + quota.userId() + ":"
                        + quota.track().name(), operation, con -> committed[0] = writer.write(con));
            } catch (Refused r) {
                log.info(String.format("[Burning events] %s (%d) Item Burning %s of run %d refused: %s", chr.getName(),
                        chr.getId(), operation, quota.runId(), r.getMessage()));
                return r.result();
            } catch (RuntimeException e) {
                log.error(String.format("[Burning events] Item Burning %s of run %d by %d failed", operation,
                        quota.runId(), chr.getId()), e);
                return ActionResult.RETRY;
            }
            return switch (outcome) {
                case COMMITTED -> {
                    try {
                        faults.at(FAULT_PUBLISH);
                        publisher.publish(committed[0]);
                        log.info(String.format("[Burning events] %s (%d) of login %d: Item Burning %s of run %d",
                                chr.getName(), chr.getId(), quota.userId(), operation, quota.runId()));
                        yield ActionResult.APPLIED;
                    } catch (SQLException | RuntimeException e) {
                        log.error(String.format("[Burning events] Item Burning %s of run %d by %d is committed but "
                                + "could not reach the character; it reloads at the next login", operation,
                                quota.runId(), chr.getId()), e);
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
                    log.error(String.format("[Burning events] Item Burning %s of run %d by %s (%d) has an unknown "
                            + "outcome; the character reloads it at its next login", operation, quota.runId(),
                            chr.getName(), chr.getId()));
                    quarantine(chr);
                    yield ActionResult.RETRY;
                }
            };
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    /** The committed state is the authority: the stale character object must not be saved or changed. */
    private static void quarantine(Char chr) {
        CharacterMutation.quarantine(chr);
        chr.getItemBurning().forget();
        chr.getBurningEvents().forget();
        if (chr.getClient() != null) {
            chr.getClient().close();
        }
    }

    private static void tell(Char chr, String text) {
        if (chr.isOnline() && chr.getClient() != null && chr.getField() != null) {
            chr.chatMessage(ChatType.Notice2, text);
        }
    }

    /**
     * Participates, or hands out the box again when the character's unopened box is gone (the box is untradable but
     * droppable, as its data has it, and a dropped one vanishes). Only the participation's current box opens, so an
     * old box that turns up again opens nothing.
     */
    ActionResult participateNow(Char chr, EventContext ctx) {
        Instant now = clock.get();
        Participation mine = chr == null ? null : chr.getItemBurning().participation(ctx.run().id()).orElse(null);
        if (mine != null) {
            return reissueNow(chr, ctx, mine, now);
        }
        return run(chr, ctx, PARTICIPATE + (chr == null ? 0 : chr.getId()), con -> {
            BurningEventRun run = lockRun(con, ctx, now, true);
            ItemBurningProfile items = profile(ctx);
            if (lockProgress(con, run.id(), chr.getId()) != null) {
                throw new Refused(ActionResult.ALREADY_APPLIED, "the box was handed out already");
            }
            if (tookPart(con, chr.getId())) {
                throw new Refused(ActionResult.INELIGIBLE, "the character took part in an earlier Item Burning run");
            }
            Enrollment designation = null;
            try {
                designation = enrollment.write(con, chr, ctx, now);
            } catch (BurningEventEnrollment.Refused r) {
                // the character holds the login's designation already (made elsewhere): it still gets its box
                if (r.result() != ActionResult.ALREADY_APPLIED) {
                    throw new Refused(r.result(), r.getMessage());
                }
            }
            Instant expires = run.config().equipmentExpiry();
            List<HeroicItemReward> plans = HeroicItemReward.prepareGrants(chr, List.of(new HeroicItemReward.Grant(
                    items.box(), 1, 0, expires.toEpochMilli(), null)), false);
            if (plans == null) {
                throw new Refused(ActionResult.FULL_INVENTORY, "the box doesn't fit");
            }
            Item box = plans.get(0).added().get(0);
            faults.at(FAULT_CHECKED);
            Participation p = new Participation(run.id(), chr.getId(), ctx.userId(), ctx.worldId(), State.BOX, 0,
                    box.getId(), 0, expires);
            insertProgress(con, p, now);
            for (HeroicItemReward plan : plans) {
                plan.write(con);
            }
            faults.at(FAULT_WRITTEN);
            return new Committed(p, List.of(), designation, plans, List.of(), List.of());
        }, c -> {
            if (c.enrollment() != null) {
                chr.getBurningEvents().publish(c.enrollment());
            }
            for (HeroicItemReward plan : c.plans()) {
                plan.publish();
            }
            chr.getItemBurning().publish(c.participation(), List.of());
            HeroicItemReward.receipt(chr, profile(ctx).box(), 1);
            tell(chr, "You've joined Item Burning Plus. Open the Item Burning Box to get your Challenger equipment.");
        });
    }

    /** @return whether the character holds the box its participation can open: none to hand out again */
    static boolean holdsBox(Char chr, Participation p) {
        return held(chr.getConsumeInventory(), p.boxItemSn()) != null;
    }

    private ActionResult reissueNow(Char chr, EventContext ctx, Participation mine, Instant now) {
        if (mine.state() != State.BOX || holdsBox(chr, mine)) {
            return ActionResult.ALREADY_APPLIED;
        }
        return run(chr, ctx, REISSUE + chr.getId() + ":" + mine.boxItemSn(), con -> {
            BurningEventRun run = lockRun(con, ctx, now, false);
            ItemBurningProfile items = profile(ctx);
            Participation p = lockProgress(con, run.id(), chr.getId());
            if (p == null || p.state() != State.BOX || p.boxItemSn() != mine.boxItemSn()) {
                throw new Refused(ActionResult.ALREADY_APPLIED, "the box changed in the meantime");
            }
            if (!now.isBefore(p.expiresAt())) {
                throw new Refused(ActionResult.INELIGIBLE, "the box expired");
            }
            List<HeroicItemReward> plans = HeroicItemReward.prepareGrants(chr, List.of(new HeroicItemReward.Grant(
                    items.box(), 1, 0, p.expiresAt().toEpochMilli(), null)), false);
            if (plans == null) {
                throw new Refused(ActionResult.FULL_INVENTORY, "the box doesn't fit");
            }
            Item box = plans.get(0).added().get(0);
            faults.at(FAULT_CHECKED);
            if (EconomicTransaction.update(con, "UPDATE " + ItemBurningProgress.PROGRESS_TABLE + " SET box_item_sn = ?, "
                            + "updated_at_ms = ? WHERE run_id = ? AND character_id = ? AND state = ? AND box_item_sn = ?",
                    box.getId(), now.toEpochMilli(), p.runId(), p.characterId(), State.BOX.name(),
                    p.boxItemSn()) != 1) {
                throw new SQLException("The Item Burning progress changed");
            }
            for (HeroicItemReward plan : plans) {
                plan.write(con);
            }
            faults.at(FAULT_WRITTEN);
            Participation again = new Participation(p.runId(), p.characterId(), p.userId(), p.worldId(), State.BOX,
                    0, box.getId(), 0, p.expiresAt());
            return new Committed(again, List.of(), null, plans, List.of(), List.of());
        }, c -> {
            for (HeroicItemReward plan : c.plans()) {
                plan.publish();
            }
            chr.getItemBurning().publish(c.participation(), List.of());
            HeroicItemReward.receipt(chr, profile(ctx).box(), 1);
            log.info(String.format("[Burning events] %s (%d) got the Item Burning Box of run %d again (box %d was "
                    + "gone)", chr.getName(), chr.getId(), mine.runId(), mine.boxItemSn()));
            tell(chr, "Your Item Burning Box is in your Use inventory again.");
        });
    }

    ActionResult openBoxNow(Char chr, EventContext ctx, long itemSn, RewardChoice choice) {
        Instant now = clock.get();
        if (choice == null) {
            return ActionResult.INELIGIBLE;
        }
        return run(chr, ctx, OPEN + (chr == null ? 0 : chr.getId()), con -> {
            BurningEventRun run = lockRun(con, ctx, now, false);
            ItemBurningProfile items = profile(ctx);
            owner(con, chr, ctx);
            Participation p = lockProgress(con, run.id(), chr.getId());
            if (p == null) {
                throw new Refused(ActionResult.INELIGIBLE, "not in this run's Item Burning Plus");
            }
            if (p.state() != State.BOX) {
                throw new Refused(ActionResult.ALREADY_APPLIED, "the box was opened already");
            }
            if (p.boxItemSn() != itemSn || !now.isBefore(p.expiresAt())) {
                throw new Refused(ActionResult.INELIGIBLE, "not the box the character was given, or it expired");
            }
            Item box = held(chr.getConsumeInventory(), itemSn);
            if (box == null || box.getItemId() != items.box()) {
                throw new Refused(ActionResult.INELIGIBLE, "the box " + itemSn + " isn't in the Use inventory");
            }
            Issue issue = issue(chr, items, choice);
            boolean heroic = heroic(chr);
            List<HeroicItemReward.Grant> grants = new ArrayList<>();
            for (Piece piece : issue.pieces()) {
                EquipState state = items.state(0, heroic, issue.setId(), classProfile(chr), jobGroup(chr),
                        piece.slot());
                boolean magic = classProfile(chr).magic();
                Equip template = template(piece.itemId());
                int base = magic ? template.getiMad() : template.getiPad();
                if (!state.weaponFlame().isEmpty() && !state.weaponFlame().containsKey(base)) {
                    // checked before anything is used up: the box stays for a fixed profile
                    throw new Refused(ActionResult.INELIGIBLE, "no attack flame for weapon " + piece.itemId()
                            + " (base attack " + base + ")");
                }
                grants.add(new HeroicItemReward.Grant(piece.itemId(), 1, 0, p.expiresAt().toEpochMilli(),
                        item -> ItemBurningItems.issue((Equip) item, template(piece.itemId()), state, magic)));
            }
            List<HeroicItemReward> plans;
            try {
                plans = HeroicItemReward.prepareExchange(chr, grants, Map.of(box, 1), false);
            } catch (IllegalArgumentException | IllegalStateException e) {
                throw new Refused(ActionResult.INELIGIBLE, "the equipment can't be made: " + e.getMessage());
            }
            if (plans == null) {
                throw new Refused(ActionResult.FULL_INVENTORY, "the equipment doesn't fit");
            }
            faults.at(FAULT_CHECKED);
            List<Binding> bindings = new ArrayList<>();
            Map<Integer, Integer> slotOf = new LinkedHashMap<>();
            for (Piece piece : issue.pieces()) {
                slotOf.put(piece.itemId(), piece.slot());
            }
            for (HeroicItemReward plan : plans) {
                for (Item item : plan.added()) {
                    bindings.add(new Binding(run.id(), chr.getId(), slotOf.get(item.getItemId()), Kind.ISSUED,
                            item.getId(), item.getItemId(), 0, State.ACTIVE, null, p.expiresAt()));
                }
            }
            bindings.addAll(setEffectSlots(chr, items, run, p.expiresAt()));
            for (Binding b : bindings) {
                insertBinding(con, b, now);
            }
            Participation opened = new Participation(p.runId(), p.characterId(), p.userId(), p.worldId(),
                    State.ACTIVE, 0, p.boxItemSn(), issue.setId(), p.expiresAt());
            updateProgress(con, opened, State.BOX, now);
            for (HeroicItemReward plan : plans) {
                plan.write(con);
            }
            faults.at(FAULT_WRITTEN);
            return new Committed(opened, bindings, null, plans, List.of(), List.of());
        }, c -> {
            // bound before the pieces are shown, so they carry the event's Star Force stats (ChallengerStarForce)
            chr.getItemBurning().publish(c.participation(), c.bindings());
            for (HeroicItemReward plan : c.plans()) {
                for (Item item : plan.added()) {
                    if (item instanceof Equip piece) {
                        piece.recalcEnchantmentStats();
                    }
                }
                plan.publish();
            }
            projectZeroSet(chr, true);
            IgnitiaEffects.project(chr, profiles.apply(ctx.run().id()), true);
            chr.getEquippedInventory().recalcBaseStats(chr);
            for (HeroicItemReward plan : c.plans()) {
                for (Item item : plan.added()) {
                    HeroicItemReward.receipt(chr, item.getItemId(), 1);
                }
            }
            tell(chr, "Your Challenger equipment is in your Equip inventory.");
        });
    }

    ActionResult upgradeNow(Char chr, EventContext ctx, int stage) {
        return upgradeNow(chr, ctx, stage, StageExtra.NONE);
    }

    /** Raises the whole set to the stage (every piece is taken off and changed at once), with the claim's extra. */
    ActionResult upgradeNow(Char chr, EventContext ctx, int stage, StageExtra extra) {
        Instant now = clock.get();
        return run(chr, ctx, UPGRADE + (chr == null ? 0 : chr.getId()) + ":" + stage, con -> {
            BurningEventRun run = lockRun(con, ctx, now, false);
            ItemBurningProfile items = profile(ctx);
            owner(con, chr, ctx);
            Participation p = lockProgress(con, run.id(), chr.getId());
            if (p == null || p.state() != State.ACTIVE) {
                throw new Refused(ActionResult.INELIGIBLE, "no Challenger equipment out in this run");
            }
            if (p.stage() >= stage) {
                throw new Refused(ActionResult.ALREADY_APPLIED, "stage " + stage + " is done already");
            }
            if (stage != p.stage() + 1 || stage > items.stages() || !now.isBefore(p.expiresAt())) {
                throw new Refused(ActionResult.INELIGIBLE, "stage " + stage + " doesn't follow " + p.stage()
                        + " of " + items.stages() + ", or the equipment expired");
            }
            List<Binding> bound = lockBindings(con, run.id(), chr.getId());
            boolean heroic = heroic(chr);
            Inventory equipInv = chr.getEquipInventory();
            List<Integer> free = freeSlots(equipInv);
            int next = 0;
            List<Planned> pieces = new ArrayList<>();
            List<Binding> bindings = new ArrayList<>();
            for (Binding b : bound) {
                if (b.kind() == Kind.OVERLAY) {
                    bindings.add(withStage(b, stage));
                    continue;
                }
                Equip live = worn(chr, b.itemSn());
                boolean equipped = live != null;
                if (live == null) {
                    live = held(equipInv, b.itemSn()) instanceof Equip e ? e : null;
                }
                if (live == null || live.getItemId() != b.itemTemplate()) {
                    log.error(String.format("[Burning events] Character %d's Challenger piece %d (%d) for body part %d "
                            + "is missing: stage %d can't be applied", chr.getId(), b.itemSn(), b.itemTemplate(),
                            b.slot(), stage));
                    throw new Refused(ActionResult.INELIGIBLE, "a Challenger piece is missing");
                }
                Equip planned = copyOf(live);
                if (equipped) {
                    if (next >= free.size()) {
                        throw new Refused(ActionResult.FULL_INVENTORY, "the worn pieces don't fit in the Equip "
                                + "inventory");
                    }
                    planned.setInventory(equipInv);
                    planned.setInvType(equipInv.getType());
                    planned.setBagIndex(free.get(next++));
                }
                ItemBurningItems.issue(planned, template(live.getItemId()),
                        items.state(stage, heroic, p.setId(), classProfile(chr), jobGroup(chr), b.slot()),
                        classProfile(chr).magic());
                pieces.add(new Planned(live, planned, equipped, Math.abs(live.getBagIndex())));
                bindings.add(withStage(b, stage));
            }
            Extra claimed = extra.write(con, run, p, now);
            faults.at(FAULT_CHECKED);
            for (HeroicItemReward plan : claimed.plans()) {
                plan.write(con);
            }
            for (Planned piece : pieces) {
                writeItem(con, chr, piece.planned());
            }
            for (Binding b : bindings) {
                updateBinding(con, b, now);
            }
            Participation raised = new Participation(p.runId(), p.characterId(), p.userId(), p.worldId(),
                    State.ACTIVE, stage, p.boxItemSn(), p.setId(), p.expiresAt());
            updateProgress(con, raised, State.ACTIVE, now);
            faults.at(FAULT_WRITTEN);
            return new Committed(raised, bindings, null, claimed.plans(), pieces, List.of(), claimed);
        }, c -> {
            for (Planned piece : c.pieces()) {
                Equip live = piece.live();
                if (piece.unequip()) {
                    chr.unequip(live);
                    live.setBagIndex(piece.planned().getBagIndex());
                    chr.write(WvsContext.inventoryOperation(true, false, InventoryOperation.Move,
                            (short) -piece.bodyPart(), (short) live.getBagIndex(), 0, live));
                }
                ItemBurningItems.copy(piece.planned(), live);
                live.sendToChar(chr);
            }
            chr.getItemBurning().publish(c.participation(), c.bindings());
            for (HeroicItemReward plan : c.plans()) {
                plan.publish();
            }
            chr.getEquippedInventory().recalcBaseStats(chr);
            c.extra().publish().run();
            tell(chr, "Your Challenger equipment reached stage " + stage + ". Equip it again to use it.");
            chr.dispose();
        });
    }

    private static Binding withStage(Binding b, int stage) {
        return new Binding(b.runId(), b.characterId(), b.slot(), b.kind(), b.itemSn(), b.itemTemplate(), stage,
                b.state(), b.snapshot(), b.expiresAt());
    }

    /** @return for Zero, the set-effect slots its worn Lapis or Lazuli count in; empty for other classes */
    private static List<Binding> setEffectSlots(Char chr, ItemBurningProfile items, BurningEventRun run,
                                                Instant expires) {
        if (!JobConstants.isZero(chr.getJob())) {
            return List.of();
        }
        List<Binding> res = new ArrayList<>();
        for (int slot : items.zeroOverlay()) {
            Equip worn = zeroWeaponIn(chr, slot);
            res.add(new Binding(run.id(), chr.getId(), slot, Kind.OVERLAY, worn == null ? 0 : worn.getId(),
                    worn == null ? 0 : worn.getItemId(), 0, State.ACTIVE, zeroSetRecord(chr), expires));
        }
        return res;
    }

    /** @return the character's class profile for the presets */
    static ItemBurningProfile.ClassProfile classProfile(Char chr) {
        int job = chr.getJob();
        if (JobConstants.isXenon(job)) {
            return ItemBurningProfile.ClassProfile.XENON;
        }
        BaseStat main = JobConstants.getMainStatByJob(job);
        if (main == null) {
            return ItemBurningProfile.ClassProfile.STR;
        }
        return switch (main) {
            case mhp -> ItemBurningProfile.ClassProfile.DA;
            case dex -> ItemBurningProfile.ClassProfile.DEX;
            case inte -> ItemBurningProfile.ClassProfile.INT;
            case luk -> ItemBurningProfile.ClassProfile.LUK;
            default -> ItemBurningProfile.ClassProfile.STR;
        };
    }

    void expireNow(Char chr, Instant now) {
        if (chr == null || chr.getId() <= 0) {
            return;
        }
        for (Participation p : chr.getItemBurning().participations()) {
            if (p.state() == State.EXPIRED || now.isBefore(p.expiresAt())) {
                continue;
            }
            expireRun(chr, p, now);
        }
    }

    private void expireRun(Char chr, Participation p, Instant now) {
        CharacterMutation.LOCK.lock();
        try {
            if (CharacterMutation.isQuarantined(chr)) {
                return;
            }
            Committed[] committed = {null};
            EconomicTransaction.Outcome outcome;
            try {
                outcome = transactions.execute(SCOPE_PREFIX + p.runId() + ":" + p.userId() + ":"
                        + Track.ITEM_BURNING_PLUS.name(), EXPIRE + chr.getId(), con -> {
                    Participation locked = lockProgress(con, p.runId(), chr.getId());
                    if (locked == null || locked.state() == State.EXPIRED || now.isBefore(locked.expiresAt())) {
                        throw new Refused(ActionResult.ALREADY_APPLIED, "nothing to expire");
                    }
                    List<Item> removed = new ArrayList<>();
                    List<Binding> bindings = new ArrayList<>();
                    if (locked.state() == State.BOX) {
                        Item box = held(chr.getConsumeInventory(), locked.boxItemSn());
                        deleteItem(con, chr, locked.boxItemSn());
                        if (box != null) {
                            removed.add(box);
                        }
                    }
                    for (Binding b : lockBindings(con, p.runId(), chr.getId())) {
                        if (b.kind() == Kind.ISSUED) {
                            deleteItem(con, chr, b.itemSn());
                            Item live = worn(chr, b.itemSn());
                            if (live == null) {
                                live = held(chr.getEquipInventory(), b.itemSn());
                            }
                            if (live != null) {
                                removed.add(live);
                            }
                        }
                        Binding ended = new Binding(b.runId(), b.characterId(), b.slot(), b.kind(), b.itemSn(),
                                b.itemTemplate(), b.stage(), State.EXPIRED, b.snapshot(), b.expiresAt());
                        updateBinding(con, ended, now);
                        bindings.add(ended);
                    }
                    Participation ended = new Participation(locked.runId(), locked.characterId(), locked.userId(),
                            locked.worldId(), State.EXPIRED, locked.stage(), locked.boxItemSn(), locked.setId(),
                            locked.expiresAt());
                    updateProgress(con, ended, locked.state(), now);
                    faults.at(FAULT_WRITTEN);
                    committed[0] = new Committed(ended, bindings, null, List.of(), List.of(), removed);
                });
            } catch (Refused r) {
                log.info(String.format("[Burning events] %s (%d) Item Burning expiry of run %d refused: %s",
                        chr.getName(), chr.getId(), p.runId(), r.getMessage()));
                return;
            } catch (RuntimeException e) {
                log.error("[Burning events] Item Burning expiry of character " + chr.getId() + " failed", e);
                return;
            }
            if (outcome == EconomicTransaction.Outcome.COMMITTED) {
                Committed c = committed[0];
                boolean worn = false;
                for (Item item : c.removed()) {
                    worn |= item.getInvType() == InvType.EQUIPPED;
                    chr.consumeItemFull(item, true, chr.isOnline() && chr.getClient() != null);
                }
                chr.getItemBurning().publish(c.participation(), c.bindings());
                projectZeroSet(chr, true);
                boolean lit = !chr.getItemBurning().ignitia(p.runId()).isEmpty();
                IgnitiaEffects.project(chr, profiles.apply(p.runId()), chr.isOnline() && chr.getClient() != null);
                if (worn || lit || JobConstants.isZero(chr.getJob())) {
                    chr.getEquippedInventory().recalcBaseStats(chr);
                }
                log.info(String.format("[Burning events] %s (%d): Item Burning equipment of run %d expired",
                        chr.getName(), chr.getId(), p.runId()));
            } else if (outcome == EconomicTransaction.Outcome.ALREADY_COMMITTED
                    || outcome == EconomicTransaction.Outcome.UNKNOWN) {
                chr.getItemBurning().forget();
            }
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    boolean setEffect(Char chr, Equip equip) {
        Binding bound = activeBinding(chr, equip);
        if (bound == null) {
            return true;
        }
        if (bound.kind() == Kind.ISSUED) {
            chr.chatMessage("Item Burning equipment can't be changed in appearance or soul.");
            chr.dispose();
            return false;
        }
        Participation p = chr.getItemBurning().participation(bound.runId()).orElse(null);
        if (p == null || !releaseOverlay(chr, p)) {
            chr.chatMessage(message(ActionResult.RETRY));
            chr.dispose();
            return false;
        }
        tell(chr, "Your Lapis and Lazuli no longer carry the Challenger set effect.");
        return true;
    }

    /** Ends the Challenger set effect of Zero's weapons for good. @return whether it committed */
    private boolean releaseOverlay(Char chr, Participation p) {
        Instant now = clock.get();
        CharacterMutation.LOCK.lock();
        try {
            if (CharacterMutation.isQuarantined(chr)) {
                return false;
            }
            Committed[] committed = {null};
            EconomicTransaction.Outcome outcome;
            try {
                outcome = transactions.execute(SCOPE_PREFIX + p.runId() + ":" + p.userId() + ":"
                        + Track.ITEM_BURNING_PLUS.name(), RELEASE + chr.getId(), con -> {
                    List<Binding> bindings = new ArrayList<>();
                    for (Binding b : lockBindings(con, p.runId(), chr.getId())) {
                        if (b.kind() != Kind.OVERLAY) {
                            continue;
                        }
                        Binding ended = new Binding(b.runId(), b.characterId(), b.slot(), b.kind(), b.itemSn(),
                                b.itemTemplate(), b.stage(), State.RELEASED, b.snapshot(), b.expiresAt());
                        updateBinding(con, ended, now);
                        bindings.add(ended);
                    }
                    if (bindings.isEmpty()) {
                        throw new Refused(ActionResult.ALREADY_APPLIED, "no set effect to end");
                    }
                    faults.at(FAULT_WRITTEN);
                    committed[0] = new Committed(p, bindings, null, List.of(), List.of(), List.of());
                });
            } catch (Refused r) {
                return r.result() == ActionResult.ALREADY_APPLIED;
            } catch (RuntimeException e) {
                log.error("[Burning events] Releasing the Zero weapons of character " + chr.getId() + " failed", e);
                return false;
            }
            if (outcome != EconomicTransaction.Outcome.COMMITTED) {
                if (outcome == EconomicTransaction.Outcome.UNKNOWN) {
                    quarantine(chr);
                }
                return false;
            }
            Committed c = committed[0];
            List<Binding> all = new ArrayList<>(chr.getItemBurning().bindings(p.runId()).stream()
                    .filter(b -> c.bindings().stream().noneMatch(r -> r.slot() == b.slot())).toList());
            all.addAll(c.bindings());
            chr.getItemBurning().publish(p, all);
            projectZeroSet(chr, true);
            chr.getEquippedInventory().recalcBaseStats(chr);
            log.info(String.format("[Burning events] %s (%d) ended the Challenger set effect of Zero's weapons in run %d",
                    chr.getName(), chr.getId(), p.runId()));
            return true;
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    void enter(Char chr) {
        if (chr == null || chr.getId() <= 0) {
            return;
        }
        expireNow(chr, clock.get());
        boolean heroic = heroic(chr);
        BurningEventData last = null;
        for (Participation p : chr.getItemBurning().participations()) {
            last = profiles.apply(p.runId());
            if (p.state() == State.BOX) {
                lengthen(chr, held(chr.getConsumeInventory(), p.boxItemSn()), p.expiresAt());
            }
            if (p.state() != State.ACTIVE) {
                continue;
            }
            ItemBurningProfile items;
            try {
                items = ItemBurningProfile.of(last);
            } catch (IllegalStateException e) {
                continue;
            }
            for (Binding b : chr.getItemBurning().bindings(p.runId())) {
                if (!b.active() || b.kind() != Kind.ISSUED) {
                    continue;
                }
                Equip live = worn(chr, b.itemSn());
                if (live == null && held(chr.getEquipInventory(), b.itemSn()) instanceof Equip e) {
                    live = e;
                }
                if (live == null) {
                    continue;
                }
                lengthen(chr, live, b.expiresAt());
                EquipState state = items.state(Math.min(b.stage(), items.stages()), heroic, p.setId(),
                        classProfile(chr), jobGroup(chr), b.slot());
                Equip expected = copyOf(live);
                ItemBurningItems.issue(expected, template(live.getItemId()), state, classProfile(chr).magic());
                if (!ItemBurningItems.same(expected, live)) {
                    log.warn(String.format("[Burning events] Character %d's Item Burning item %d didn't hold stage %d: "
                            + "set back", chr.getId(), b.itemSn(), b.stage()));
                    ItemBurningItems.copy(expected, live);
                    live.setForceSaveNextFlush(true);
                }
            }
        }
        // the records the client reads go out with the character data: no packet here
        projectZeroSet(chr, false);
        if (last != null) {
            ItemBurningMissions.project(chr, last, false);
            IgnitiaEffects.project(chr, last, false);
        }
    }

    /** An item a save stored with its old expiry after the host gave the run more time takes the run's expiry. */
    private static void lengthen(Char chr, Item item, Instant expiresAt) {
        if (item != null && item.getDateExpire().toMillis() < expiresAt.toEpochMilli()) {
            log.warn(String.format("[Burning events] Character %d's Item Burning item %d was stored with an "
                    + "earlier expiry than its run's %s: lengthened", chr.getId(), item.getId(), expiresAt));
            item.setDateExpire(FileTime.fromEpochMillis(expiresAt.toEpochMilli()));
            item.setForceSaveNextFlush(true);
        }
    }

    private static String zeroSetRecord(Char chr) {
        Quest q = chr.getQuestManager().getQuestById(ZERO_SET_RECORD);
        return q == null || q.getQRValue().isEmpty() ? "0" : q.getQRValue();
    }

    /**
     * Project the committed overlay into the client's set record. Zero's equipment is never edited. Keep the old
     * record in the binding so an expired/released overlay can restore it after a restart; older bindings without
     * a snapshot restore the client's default (no set). Do not erase a later, unrelated set record on entry.
     */
    private static void projectZeroSet(Char chr, boolean send) {
        if (!JobConstants.isZero(chr.getJob())) {
            return;
        }
        for (Participation p : chr.getItemBurning().participations()) {
            for (Binding b : chr.getItemBurning().bindings(p.runId())) {
                if (b.kind() != Kind.OVERLAY) {
                    continue;
                }
                String current = zeroSetRecord(chr);
                String set = Integer.toString(p.setId());
                boolean active = p.state() == State.ACTIVE && b.active();
                if (!active && !current.equals(set)) {
                    continue;
                }
                String value = active ? set : b.snapshot() == null ? "0" : b.snapshot();
                Quest q = chr.getQuestManager().getQuestById(ZERO_SET_RECORD);
                // the client reads the set from an ordinary started record, so one stored unstarted is put right
                boolean started = q != null && q.getStatus() == QuestStatus.Started;
                if (value.equals(current) && (started || !active)) {
                    continue;
                }
                if (q == null) {
                    q = new Quest(ZERO_SET_RECORD, QuestStatus.Started);
                    chr.getQuestManager().getQuests().put(ZERO_SET_RECORD, q);
                }
                q.setStatus(QuestStatus.Started);
                q.setQrValue(value);
                if (send && chr.isOnline() && chr.getClient() != null) {
                    chr.write(WvsContext.message(MessagePacket.questRecordMessage(q)));
                }
            }
        }
    }

    private ItemBurningProfile profile(EventContext ctx) {
        try {
            return ItemBurningProfile.of(ctx.profile());
        } catch (IllegalStateException e) {
            throw new Refused(ActionResult.INELIGIBLE, e.getMessage());
        }
    }

    /** @param progression whether the run must be open for progression (else: before the claim deadline) */
    private static BurningEventRun lockRun(Connection con, EventContext ctx, Instant now, boolean progression)
            throws SQLException {
        BurningEventData profile = ctx.profile();
        Track track = Track.ITEM_BURNING_PLUS;
        BurningEventRun run = BurningEventStore.lock(con, ctx.run().id());
        if (run == null || !run.config().profileId().equals(profile.id()) || !profile.available(track)) {
            throw new Refused(ActionResult.INELIGIBLE, "the run or its rules are gone");
        }
        if (!run.offers(track) || !run.includes(ctx.worldId())) {
            throw new Refused(ActionResult.INELIGIBLE, "the run doesn't hold Item Burning Plus in world "
                    + ctx.worldId());
        }
        boolean open = progression ? run.phase(now).progressionOpen() : run.phase(now).claimsOpen();
        if (!open) {
            throw new Refused(ActionResult.INELIGIBLE, "the run is " + run.phase(now));
        }
        return run;
    }

    private static void owner(Connection con, Char chr, EventContext ctx) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT ch.id FROM characters ch JOIN accounts a ON a.id = "
                + "ch.accid WHERE ch.id = ? AND ch.userid = ? AND ch.accid = ? AND a.userid = ? AND a.worldid = ? "
                + "FOR UPDATE")) {
            ps.setInt(1, chr.getId());
            ps.setInt(2, ctx.userId());
            ps.setInt(3, chr.getAccount().getId());
            ps.setInt(4, ctx.userId());
            ps.setInt(5, ctx.worldId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new Refused(ActionResult.INELIGIBLE, "the login doesn't own the character in world "
                            + ctx.worldId());
                }
            }
        }
    }

    private static Equip template(int itemId) {
        Equip template = ItemData.getEquipDeepCopy(itemId, false);
        if (template == null) {
            throw new IllegalStateException("No equip " + itemId + " in the data");
        }
        return template;
    }

    /** @return a copy of the live item with its row id, to plan a change on before it is written */
    private static Equip copyOf(Equip live) {
        Equip copy = live.deepCopy();
        copy.setId(live.getId());
        copy.setInit(live.isInit());
        copy.setInventory(live.getInventory());
        copy.setInvType(live.getInvType());
        copy.setBagIndex(live.getBagIndex());
        copy.setForceSaveNextFlush(true);
        return copy;
    }

    private static Equip worn(Char chr, long itemSn) {
        return held(chr.getEquippedInventory(), itemSn) instanceof Equip e ? e : null;
    }

    private static Item held(Inventory inv, long itemSn) {
        for (Item item : inv.getItems()) {
            if (item.getId() == itemSn) {
                return item;
            }
        }
        return null;
    }

    /** @return the inventory's free slots, lowest first, as {@link Inventory#getFirstOpenSlot()} fills them */
    private static List<Integer> freeSlots(Inventory inv) {
        Set<Integer> used = new HashSet<>();
        for (Item item : inv.getItems()) {
            if (item.isNotInBag()) {
                used.add(item.getBagIndex());
            }
        }
        List<Integer> res = new ArrayList<>();
        for (int slot = 1; slot <= inv.getSlots(); slot++) {
            if (!used.contains(slot)) {
                res.add(slot);
            }
        }
        return res;
    }

    /** Writes a changed item row of the character's equipped or Equip inventory; refused when it was never stored. */
    private static void writeItem(Connection con, Char chr, Equip planned) throws SQLException {
        if (planned.isInit() || planned.getId() <= 0) {
            throw new Refused(ActionResult.RETRY, "item " + planned.getItemId() + " isn't stored yet");
        }
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM items WHERE id = ? AND inventoryid IN (?, ?) "
                + "FOR UPDATE")) {
            ps.setLong(1, planned.getId());
            ps.setLong(2, chr.getEquippedInventory().getId());
            ps.setLong(3, chr.getEquipInventory().getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Item " + planned.getId() + " isn't stored in character " + chr.getId()
                            + "'s equipment");
                }
            }
        }
        var q = new ItemDao().snapshotForTransaction(planned);
        if (q.isClean() || EconomicTransaction.update(con, q.getQuery(), q.getArgs()) != 1) {
            throw new SQLException("Item " + planned.getId() + " could not be written");
        }
    }

    private static void deleteItem(Connection con, Char chr, long itemSn) throws SQLException {
        EconomicTransaction.update(con, "DELETE FROM items WHERE id = ? AND inventoryid IN (?, ?, ?)", itemSn,
                chr.getEquippedInventory().getId(), chr.getEquipInventory().getId(),
                chr.getConsumeInventory().getId());
    }

    static Participation lockProgress(Connection con, long runId, int characterId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT run_id, character_id, user_id, world_id, state, stage, "
                + "box_item_sn, set_id, expires_at_ms FROM " + ItemBurningProgress.PROGRESS_TABLE
                + " WHERE run_id = ? AND character_id = ? FOR UPDATE")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? ItemBurningProgress.participation(rs) : null;
            }
        }
    }

    /** @return whether the character has an Item Burning participation of any run (one per character, ever) */
    private static boolean tookPart(Connection con, int characterId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM " + ItemBurningProgress.PROGRESS_TABLE
                + " WHERE character_id = ? LIMIT 1 FOR SHARE")) {
            ps.setInt(1, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static List<Binding> lockBindings(Connection con, long runId, int characterId) throws SQLException {
        List<Binding> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT run_id, character_id, slot, kind, item_sn, "
                + "item_template, stage, state, snapshot, expires_at_ms FROM " + ItemBurningProgress.BINDINGS_TABLE
                + " WHERE run_id = ? AND character_id = ? AND state = ? ORDER BY slot FOR UPDATE")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            ps.setString(3, State.ACTIVE.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(ItemBurningProgress.binding(rs));
                }
            }
        }
        return res;
    }

    private static void insertProgress(Connection con, Participation p, Instant now) throws SQLException {
        EconomicTransaction.update(con, "INSERT INTO " + ItemBurningProgress.PROGRESS_TABLE + " (run_id, character_id, "
                        + "user_id, world_id, state, stage, box_item_sn, set_id, expires_at_ms, granted_at_ms, "
                        + "updated_at_ms) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", p.runId(), p.characterId(),
                p.userId(), p.worldId(), p.state().name(), p.stage(), p.boxItemSn(), p.setId(),
                p.expiresAt().toEpochMilli(), now.toEpochMilli(), now.toEpochMilli());
    }

    private static void updateProgress(Connection con, Participation p, State from, Instant now) throws SQLException {
        if (EconomicTransaction.update(con, "UPDATE " + ItemBurningProgress.PROGRESS_TABLE + " SET state = ?, stage = ?, "
                        + "set_id = ?, updated_at_ms = ? WHERE run_id = ? AND character_id = ? AND state = ?",
                p.state().name(), p.stage(), p.setId(), now.toEpochMilli(), p.runId(), p.characterId(),
                from.name()) != 1) {
            throw new SQLException("The Item Burning progress changed");
        }
    }

    private static void insertBinding(Connection con, Binding b, Instant now) throws SQLException {
        EconomicTransaction.update(con, "INSERT INTO " + ItemBurningProgress.BINDINGS_TABLE + " (run_id, character_id, "
                        + "slot, kind, item_sn, item_template, stage, state, snapshot, expires_at_ms, updated_at_ms) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", b.runId(), b.characterId(), b.slot(),
                b.kind().name(), b.itemSn(), b.itemTemplate(), b.stage(), b.state().name(), b.snapshot(),
                b.expiresAt().toEpochMilli(), now.toEpochMilli());
    }

    private static void updateBinding(Connection con, Binding b, Instant now) throws SQLException {
        if (EconomicTransaction.update(con, "UPDATE " + ItemBurningProgress.BINDINGS_TABLE + " SET stage = ?, state = ?, "
                        + "snapshot = ?, item_sn = ?, updated_at_ms = ? WHERE run_id = ? AND character_id = ? "
                        + "AND slot = ?", b.stage(), b.state().name(), b.snapshot(), b.itemSn(), now.toEpochMilli(),
                b.runId(), b.characterId(), b.slot()) != 1) {
            throw new SQLException("The Item Burning binding changed");
        }
    }
}
