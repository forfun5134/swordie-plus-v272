package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.HeroicItemReward;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.Track;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The step gifts of Hyper Burning MAX (BurningGifts) while a run governs the track: each gift is the login's once per
 * run and track, across every world of the run, and the claim rows are the run's own, apart from the account ledger the
 * gifts use when no run governs.
 * <p>
 * The claim rows, the receipt and every item row commit together on one connection, and the character only gets the
 * items after that commit. One call can take several gifts (the window's take-all): the room is checked for the whole
 * set and every gift is recorded in that one transaction.
 */
public final class BurningEventClaims {
    private static final Logger log = LogManager.getLogger(BurningEventClaims.class);

    /** Test hooks inside the transaction, at publication and before a read of the claims. */
    public interface Faults {
        void at(String point) throws SQLException;
    }

    public static final Faults NO_FAULTS = point -> {
    };
    /** before the claims are read for a window or a menu */
    public static final String FAULT_READ = "read";
    private static volatile Faults readFaults = NO_FAULTS;
    /** after the rules passed and the items fit, before anything is written */
    static final String FAULT_CHECKED = "checked";
    /** after the claim rows and the items are written, before the receipt and the commit */
    static final String FAULT_WRITTEN = "written";
    /** after the commit, before the items reach the character */
    static final String FAULT_PUBLISH = "publish";

    /** the enrollment's scope too, so a claim and a change of the login's designation of the track serialize */
    private static final String SCOPE_PREFIX = "burning-event:";
    private static final String OPERATION_PREFIX = "gift:";
    public static final String GIFT_PREFIX = "gift:";
    private static final String APPLIED = "APPLIED";
    /** the claim_key column's width */
    private static final int KEY_WIDTH = 64;
    private static final int OPERATION_DIGEST_CHARS = 32;

    private static final BurningEventClaims SERVER = new BurningEventClaims(HikariCPDataSource::getConnection,
            NO_FAULTS, Instant::now);

    private final EconomicTransaction transactions;
    private final Faults faults;
    private final Supplier<Instant> clock;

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

    BurningEventClaims(EconomicTransaction.Connections connections, Faults faults, Supplier<Instant> clock) {
        this.transactions = new EconomicTransaction(connections);
        this.faults = faults;
        this.clock = clock;
    }

    /**
     * Gives one step gift of the run to the character, at the server's clock. A refused or failed claim writes nothing
     * and can be tried again.
     *
     * @param giftKey the gift's key as the gift table names it (one per level and item)
     * @param gift    what the gift gives, as the window would give it
     * @return APPLIED; ALREADY_APPLIED (the login took it in this run); INELIGIBLE (the run doesn't hold the track
     * here or isn't open, or the login doesn't own the character); FULL_INVENTORY; RETRY (the commit failed, or its
     * outcome is unknown and the character was disconnected to reload it)
     */
    public static ActionResult claimGift(Char chr, EventContext ctx, String giftKey, List<Item> gift) {
        return claimGifts(chr, ctx, List.of(giftKey), gift);
    }

    /** {@link #claimGift} for several gifts at once: all of them or none, in one transaction. */
    public static ActionResult claimGifts(Char chr, EventContext ctx, List<String> giftKeys, List<Item> gift) {
        return SERVER.apply(chr, ctx, giftKeys, gift);
    }

    /**
     * @return the gift keys the login has taken in the context's run and track, across the run's worlds; empty when
     * they could not be read, which is no answer: nothing may be given on it
     */
    public static Optional<Set<String>> claimedGifts(EventContext ctx) {
        return SERVER.read(ctx);
    }

    /**
     * @return the gift keys the login took in any run of the track that covered the world, whatever its phase now;
     * empty when they could not be read, so the account's ledger must not decide alone
     */
    public static Optional<Set<String>> claimedGiftsInWorld(int userId, int worldId, Track track) {
        return SERVER.readWorld(userId, worldId, track);
    }

    /** Swaps the hook run before each read of the claims (tests). @return the previous hook */
    public static Faults useReadFaults(Faults faults) {
        Faults old = readFaults;
        readFaults = faults == null ? NO_FAULTS : faults;
        return old;
    }

    private static boolean ownContext(Char chr, EventContext ctx) {
        return chr != null && ctx != null && chr.getAvatarData() != null && chr.getAccount() != null
                && chr.getUserId() > 0 && ctx.characterId() == chr.getId() && ctx.userId() == chr.getUserId()
                && ctx.worldId() == chr.getAccount().getWorldId();
    }

    Optional<Set<String>> read(EventContext ctx) {
        try (Connection con = HikariCPDataSource.getConnection()) {
            readFaults.at(FAULT_READ);
            Set<String> keys = new HashSet<>();
            for (String claimKey : claimed(con, ctx.quotaKey(), false)) {
                if (claimKey.startsWith(GIFT_PREFIX)) {
                    keys.add(claimKey.substring(GIFT_PREFIX.length()));
                }
            }
            con.rollback();
            return Optional.of(keys);
        } catch (SQLException e) {
            log.error("[Burning events] Could not read the gift claims of run " + ctx.run().id(), e);
            return Optional.empty();
        }
    }

    Optional<Set<String>> readWorld(int userId, int worldId, Track track) {
        Set<String> keys = new HashSet<>();
        try (Connection con = HikariCPDataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT DISTINCT c.claim_key FROM "
                     + BurningEventStore.CLAIMS_TABLE + " c JOIN " + BurningEventStore.WORLDS_TABLE
                     + " w ON w.run_id = c.run_id WHERE c.user_id = ? AND c.track = ? AND w.world_id = ?")) {
            readFaults.at(FAULT_READ);
            ps.setInt(1, userId);
            ps.setString(2, track.name());
            ps.setInt(3, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String claimKey = rs.getString(1);
                    if (claimKey.startsWith(GIFT_PREFIX)) {
                        keys.add(claimKey.substring(GIFT_PREFIX.length()));
                    }
                }
            }
            con.rollback();
        } catch (SQLException e) {
            log.error("[Burning events] Could not read the gift claims of login " + userId, e);
            return Optional.empty();
        }
        return Optional.of(keys);
    }

    ActionResult apply(Char chr, EventContext ctx, List<String> giftKeys, List<Item> gift) {
        if (!ownContext(chr, ctx) || giftKeys == null || giftKeys.isEmpty() || gift == null
                || new HashSet<>(giftKeys).size() != giftKeys.size()
                || giftKeys.stream().anyMatch(k -> k == null || k.isBlank() || (GIFT_PREFIX + k).length() > KEY_WIDTH)) {
            log.info(String.format("[Burning events] Gift claim %s refused: the context isn't character %s's",
                    giftKeys, chr == null ? "-" : chr.getId()));
            return ActionResult.INELIGIBLE;
        }
        CharacterMutation.LOCK.lock();
        try {
            if (CharacterMutation.isQuarantined(chr)) {
                return ActionResult.RETRY;
            }
            return run(chr, ctx, giftKeys, gift);
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    private ActionResult run(Char chr, EventContext ctx, List<String> giftKeys, List<Item> gift) {
        Instant now = clock.get();
        EventContext.QuotaKey quota = ctx.quotaKey();
        String operation = operation(giftKeys);
        List<HeroicItemReward>[] prepared = newHolder();
        EconomicTransaction.Outcome outcome;
        try {
            outcome = transactions.execute(SCOPE_PREFIX + quota.runId() + ":" + quota.userId() + ":"
                            + quota.track().name(), operation,
                    con -> prepared[0] = write(con, chr, ctx, giftKeys, gift, now, operation));
        } catch (Refused r) {
            log.info(String.format("[Burning events] %s (%d) not given %s of run %d: %s", chr.getName(), chr.getId(),
                    giftKeys, quota.runId(), r.getMessage()));
            return r.result();
        } catch (RuntimeException e) {
            log.error(String.format("[Burning events] Gift claim %s of run %d by %d failed", giftKeys, quota.runId(),
                    chr.getId()), e);
            return ActionResult.RETRY;
        }
        return switch (outcome) {
            case COMMITTED -> publish(chr, giftKeys, gift, quota, prepared[0]);
            case ALREADY_COMMITTED -> ActionResult.ALREADY_APPLIED;
            case ROLLED_BACK -> ActionResult.RETRY;
            case UNKNOWN -> {
                log.error(String.format("[Burning events] Gift claim %s of run %d by %s (%d) has an unknown outcome; "
                        + "the character reloads it at its next login", giftKeys, quota.runId(), chr.getName(),
                        chr.getId()));
                quarantine(chr);
                yield ActionResult.RETRY;
            }
        };
    }

    @SuppressWarnings("unchecked")
    private static List<HeroicItemReward>[] newHolder() {
        return new List[1];
    }

    /** the receipt key of a set of gifts: short enough for its column, the same for the same set */
    private static String operation(List<String> giftKeys) {
        List<String> sorted = new ArrayList<>(giftKeys);
        sorted.sort(null);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(String.join("|", sorted).getBytes(StandardCharsets.UTF_8));
            return OPERATION_PREFIX + HexFormat.of().formatHex(digest).substring(0, OPERATION_DIGEST_CHARS);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private List<HeroicItemReward> write(Connection con, Char chr, EventContext ctx, List<String> giftKeys,
                                         List<Item> gift, Instant now, String operation) throws SQLException {
        BurningEventRun run = BurningEventStore.lock(con, ctx.run().id());
        if (run == null || !run.config().profileId().equals(ctx.profile().id())) {
            throw new Refused(ActionResult.INELIGIBLE, "the run or its rules are gone");
        }
        if (!run.offers(ctx.track()) || !run.includes(ctx.worldId())) {
            throw new Refused(ActionResult.INELIGIBLE, "the run doesn't hold that track in world " + ctx.worldId());
        }
        if (!run.phase(now).claimsOpen()) {
            throw new Refused(ActionResult.INELIGIBLE, "the run is " + run.phase(now));
        }
        owner(con, chr, ctx);
        EventContext.QuotaKey quota = ctx.quotaKey();
        Set<String> claimed = claimed(con, quota, true);
        for (String key : giftKeys) {
            if (claimed.contains(GIFT_PREFIX + key)) {
                throw new Refused(ActionResult.ALREADY_APPLIED, key + " is already claimed");
            }
        }
        List<HeroicItemReward> plans = prepare(chr, gift);
        faults.at(FAULT_CHECKED);
        for (String key : giftKeys) {
            insertClaim(con, quota, GIFT_PREFIX + key, chr.getId(), ctx.worldId(), now, operation);
        }
        for (HeroicItemReward plan : plans) {
            plan.write(con);
        }
        faults.at(FAULT_WRITTEN);
        return plans;
    }

    /** @return the detached items, before anything is written; refused when they don't fit or can't be made */
    static List<HeroicItemReward> prepare(Char chr, List<Item> gift) {
        Map<Integer, Integer> counts = new HashMap<>();
        List<HeroicItemReward.Grant> grants = new ArrayList<>();
        for (Item item : gift) {
            counts.merge(item.getItemId(), item.getQuantity(), Integer::sum);
            long expiresAt = item.getDateExpire() == null || item.getDateExpire().isMaxTime() ? 0
                    : item.getDateExpire().toLong();
            grants.add(new HeroicItemReward.Grant(item.getItemId(), item.getQuantity(), 0, expiresAt,
                    symbolOf(item, chr.getJob())));
        }
        for (Map.Entry<Integer, Integer> held : counts.entrySet()) {
            if (chr.isOneOfAKindBlocked(held.getKey(), held.getValue())) {
                throw new Refused(ActionResult.FULL_INVENTORY, "the character can't hold " + held.getKey());
            }
        }
        List<HeroicItemReward> plans;
        try {
            // a character no save lock guards gets new rows only, so a save can't write an old stack over the gift
            plans = HeroicItemReward.prepareGrants(chr, grants, CharacterMutation.guards(chr));
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.error("[Burning events] A gift item can't be made", e);
            throw new Refused(ActionResult.INELIGIBLE, "a gift item can't be made: " + e.getMessage());
        }
        if (plans == null) {
            throw new Refused(ActionResult.FULL_INVENTORY, "the items don't fit");
        }
        return plans;
    }

    /** @return what makes a new symbol as the gift item is, null for any other item */
    private static Consumer<Item> symbolOf(Item gift, short job) {
        if (!(gift instanceof Equip symbolGift) || !ItemConstants.isSymbol(gift.getItemId())) {
            return null;
        }
        int level = symbolGift.getSymbolLevel();
        int exp = symbolGift.getSymbolExp();
        return item -> {
            if (!(item instanceof Equip symbol)) {
                throw new IllegalStateException(item.getItemId() + " is no symbol equip");
            }
            symbol.initSymbolStats(level, exp, job);
        };
    }

    private ActionResult publish(Char chr, List<String> giftKeys, List<Item> gift, EventContext.QuotaKey quota,
                                 List<HeroicItemReward> plans) {
        try {
            faults.at(FAULT_PUBLISH);
            for (HeroicItemReward plan : plans) {
                plan.publish();
            }
            for (Item item : gift) {
                HeroicItemReward.receipt(chr, item.getItemId(), item.getQuantity());
            }
            log.info(String.format("[Burning events] %s (%d) of login %d took %s of run %d", chr.getName(),
                    chr.getId(), quota.userId(), giftKeys, quota.runId()));
            return ActionResult.APPLIED;
        } catch (SQLException | RuntimeException e) {
            log.error(String.format("[Burning events] Gift claim %s of run %d by %d is committed but could not reach "
                    + "the character; it reloads at the next login", giftKeys, quota.runId(), chr.getId()), e);
            quarantine(chr);
            return ActionResult.RETRY;
        }
    }

    /** The committed claim is the authority: the stale character object must not be saved or changed. */
    private static void quarantine(Char chr) {
        CharacterMutation.quarantine(chr);
        if (chr.getClient() != null) {
            chr.getClient().close();
        }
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

    private static Set<String> claimed(Connection con, EventContext.QuotaKey quota, boolean lock) throws SQLException {
        Set<String> res = new HashSet<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT claim_key FROM " + BurningEventStore.CLAIMS_TABLE
                + " WHERE run_id = ? AND user_id = ? AND track = ?" + (lock ? " FOR UPDATE" : ""))) {
            quota(ps, quota);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(rs.getString(1));
                }
            }
        }
        return res;
    }

    private static void insertClaim(Connection con, EventContext.QuotaKey quota, String claimKey, int characterId,
                                    int worldId, Instant now, String receipt) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + BurningEventStore.CLAIMS_TABLE + " (run_id, "
                + "user_id, track, claim_key, character_id, world_id, state, created_at_ms, applied_at_ms, receipt) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            quota(ps, quota);
            ps.setString(4, claimKey);
            ps.setInt(5, characterId);
            ps.setInt(6, worldId);
            ps.setString(7, APPLIED);
            ps.setLong(8, now.toEpochMilli());
            ps.setLong(9, now.toEpochMilli());
            ps.setString(10, receipt);
            ps.executeUpdate();
        }
    }

    private static void quota(PreparedStatement ps, EventContext.QuotaKey quota) throws SQLException {
        ps.setLong(1, quota.runId());
        ps.setInt(2, quota.userId());
        ps.setString(3, quota.track().name());
    }
}
