package net.swordie.ms.eventlist;

import java.util.Collections;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.EventListData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.events.RunRewards.RewardValue;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Winter Countdown's progress per account, on the disposable database: the account's row decides, two characters of
 * it share it, a claim is recorded once before anything is given, and the world's numbers apply.
 */
public class WinterCountdownAccountsIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static final int WORLD = 1;
    private static final int ACCOUNT = 970_001, OTHER_ACCOUNT = 970_002;
    private static final ZoneId ZONE = ZoneId.systemDefault();
    private static final int BIG_STACK = 2638500;

    /** a claim's items as the database holds them, which is what a character loads at login */
    private static final String SAVED = "winter_countdown_test_saved";

    /**
     * Writes a claim's items into {@link #SAVED} in the claim's own transaction, then shows them in a list; holds
     * everything while room is on, and fails to show them while broken is on.
     */
    private static final class Gifts implements WinterCountdown.Giver {
        final List<RewardValue> given = Collections.synchronizedList(new ArrayList<>());
        final List<List<RewardValue>> checked = Collections.synchronizedList(new ArrayList<>());
        final AtomicBoolean room = new AtomicBoolean(true);
        final AtomicBoolean broken = new AtomicBoolean(false);

        @Override
        public WinterCountdown.Delivery prepare(Char chr, List<RewardValue> items) {
            checked.add(List.copyOf(items));
            if (!room.get()) {
                return null;
            }
            return new WinterCountdown.Delivery() {
                @Override
                public void write(Connection con) throws SQLException {
                    try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + SAVED
                            + " (account_id, item_id, quantity) VALUES (?, ?, ?)")) {
                        for (RewardValue item : items) {
                            ps.setInt(1, chr.getAccount().getId());
                            ps.setInt(2, item.item());
                            ps.setInt(3, item.count());
                            ps.executeUpdate();
                        }
                    }
                }

                @Override
                public void publish() {
                    if (broken.get()) {
                        throw new IllegalStateException("the client went away");
                    }
                    given.addAll(items);
                }
            };
        }
    }

    private final Gifts gifts = new Gifts();

    @Before
    public void setUp() throws Exception {
        db.sql("DROP TABLE IF EXISTS " + WinterCountdownStore.TABLE); // an earlier build of the table
        db.migrate(WinterCountdownStore.MIGRATION);
        db.sql("DROP TABLE IF EXISTS " + WinterRewardStore.TABLE, "DROP TABLE IF EXISTS "
                + WinterRewardStore.REVISION_TABLE);
        db.migrate(WinterRewardStore.MIGRATION);
        db.sql("CREATE TABLE IF NOT EXISTS " + SAVED + " (account_id INT NOT NULL, item_id INT NOT NULL, "
                + "quantity INT NOT NULL)");
        clearRows();
        FeatureOverrides.setWorld(WORLD, Map.of());
        Map<Integer, List<RewardValue>> rewards = new HashMap<>();
        for (int i = 1; i <= WinterCountdown.REWARD_SPECIAL_GIFT; i++) {
            rewards.put(i, List.of(new RewardValue(2000000 + i, 1, 0)));
        }
        rewards.put(3, List.of(new RewardValue(2000003, 1, 0), new RewardValue(BIG_STACK, 1000, 0)));
        WinterCountdown.useRewards(rewards);
        at(LocalDateTime.of(2026, 10, 10, 12, 0));
    }

    @After
    public void tearDown() throws Exception {
        clearRows();
        WinterCountdown.use(null);
        WinterCountdown.useRewards(null);
        FeatureOverrides.clear();
    }

    private void clearRows() throws Exception {
        db.sql("DELETE FROM " + WinterCountdownStore.TABLE + " WHERE account_id IN (" + ACCOUNT + ", " + OTHER_ACCOUNT
                + ")", "DELETE FROM " + SAVED);
    }

    private long saved(int itemId) throws Exception {
        return db.scalar("SELECT COUNT(*) FROM " + SAVED + " WHERE account_id = " + ACCOUNT + " AND item_id = " + itemId);
    }

    private void at(LocalDateTime now) {
        WinterCountdown.use(new WinterCountdown.Hooks(Clock.fixed(now.atZone(ZONE).toInstant(), ZONE),
                new WinterAccounts(db::open), gifts, mock(WinterCountdown.Display.class)));
    }

    /** the quarantine flag a character mock keeps, as Char does */
    private static final String QUARANTINED = "GiftCommitUncertain";

    private static Char character(int account, String name) {
        AtomicBoolean quarantined = new AtomicBoolean();
        Char chr = mock(Char.class, invocation -> {
            String method = invocation.getMethod().getName();
            if (method.equals("set" + QUARANTINED)) {
                quarantined.set(invocation.getArgument(0));
                return null;
            }
            if (method.equals("is" + QUARANTINED)) {
                return quarantined.get();
            }
            return RETURNS_DEFAULTS.answer(invocation);
        });
        when(chr.getLevel()).thenReturn((short) 200);
        when(chr.getAccount()).thenReturn(new Account(account, WORLD));
        when(chr.getName()).thenReturn(name);
        User user = new User();
        user.setMaplePoints(10_000);
        when(chr.getUser()).thenReturn(user);
        return chr;
    }

    private static WinterCountdown.Ctx ctx(Char chr) {
        WinterCountdown.Ctx c = WinterCountdown.context(chr);
        assertNotNull("the event runs for " + chr.getName(), c);
        return c;
    }

    private WinterProgress row(int account) throws Exception {
        try (var con = db.open()) {
            return WinterCountdownStore.read(con, account, false);
        }
    }

    private static final int POTION = 2000005;
    private static final int WORLD_ONE_POTIONS = 3;
    private static final int OTHER_WORLD = 45;
    private static final int CLIENT_SLOT_ONE_ITEM = 2450163;

    private void saveReward(int world, int slot, RewardValue value) throws Exception {
        try (Connection con = db.open()) {
            con.setAutoCommit(false);
            WinterRewardStore.save(con, world, WinterRewardStore.revision(con, world),
                    Map.of(slot, Optional.of(value)), "admin", 1L);
            con.commit();
        }
    }

    @Test
    public void claimGivesTheWorldsReward() throws Exception {
        WinterCountdown.useRewards(null);
        saveReward(WORLD, 1, new RewardValue(POTION, WORLD_ONE_POTIONS, 0));
        saveReward(OTHER_WORLD, 1, new RewardValue(2000006, 1, 0));
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.participate(ctx(chr));

        assertNull(WinterCountdown.claimGifts(ctx(chr), true, List.of(1)));

        assertEquals(List.of(new RewardValue(POTION, WORLD_ONE_POTIONS, 0)), gifts.given);
        assertEquals(1, saved(POTION));
        assertEquals(WinterProgress.CLAIMED, row(ACCOUNT).gift(true, 1));
    }

    @Test
    public void aClaimWithoutAWorldEditGivesTheClientsSlot() throws Exception {
        WinterCountdown.useRewards(null);
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.participate(ctx(chr));

        assertNull(WinterCountdown.claimGifts(ctx(chr), true, List.of(1)));

        assertEquals(List.of(new RewardValue(CLIENT_SLOT_ONE_ITEM, 5, 0)), gifts.given);
    }

    @Test
    public void twoCharactersOfOneAccountShareProgressAndAGiftIsClaimedOnce() throws Exception {
        Char first = character(ACCOUNT, "First"), second = character(ACCOUNT, "Second");
        assertNotNull(WinterCountdown.join(ctx(first)));
        assertNotNull("joining again keeps the row", WinterCountdown.join(ctx(second)));

        assertTrue(WinterCountdown.participate(ctx(first)).startsWith("You've checked-in"));
        assertEquals("the account checked in today", "You completed today's countdown.",
                WinterCountdown.participate(ctx(second)));
        assertEquals(1, row(ACCOUNT).countdownDays());

        assertNull(WinterCountdown.claimGifts(ctx(first), true, List.of(1)));
        assertNull(WinterCountdown.claimGifts(ctx(second), true, List.of(1)));
        assertEquals("one gift for the account", List.of(new RewardValue(2000001, 1, 0)), gifts.given);
        assertEquals(WinterProgress.CLAIMED, row(ACCOUNT).gift(true, 1));

        Char stranger = character(OTHER_ACCOUNT, "Stranger");
        WinterCountdown.join(ctx(stranger));
        assertEquals("another account has its own", 0, row(OTHER_ACCOUNT).countdownDays());
    }

    @Test
    public void twoSimultaneousClaimsGiveOneGift() throws Exception {
        Char first = character(ACCOUNT, "First"), second = character(ACCOUNT, "Second");
        WinterCountdown.join(ctx(first));
        WinterCountdown.participate(ctx(first));
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> claims = new ArrayList<>();
            for (Char chr : List.of(first, second)) {
                WinterCountdown.Ctx c = ctx(chr);
                claims.add(pool.submit(() -> {
                    go.await();
                    return WinterCountdown.claimGifts(c, true, List.of(1));
                }));
            }
            go.countDown();
            for (Future<String> claim : claims) {
                claim.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, gifts.given.size());
    }

    @Test
    public void movedDatesMoveTheCheckInAndTheGiftDays() throws Exception {
        FeatureOverrides.setWorld(WORLD, Map.of(Feature.WINTER_START, 20271201, Feature.WINTER_DDAY, 20271215,
                Feature.WINTER_END, 20271231));
        Char chr = character(ACCOUNT, "First");
        assertNull("not running on the client's dates", WinterCountdown.context(chr));
        at(LocalDateTime.of(2027, 12, 3, 9, 0));
        WinterCountdown.join(ctx(chr));
        WinterProgress p = row(ACCOUNT);
        WinterCountdown.View v = WinterCountdown.view(p, ctx(chr));
        assertEquals("days to the world's D-day", 12, v.dDay());
        assertEquals("two missed days since the world's start", 2, v.passCount());
        WinterCountdown.participate(ctx(chr));
        assertEquals(1, row(ACCOUNT).countdownDays());
        assertEquals("The Winter Gifts can be claimed from 12/15.", WinterCountdown.claimGifts(ctx(chr), false,
                List.of(1)));

        at(LocalDateTime.of(2027, 12, 17, 9, 0));
        assertTrue(WinterCountdown.participate(ctx(chr)).contains("Winter Gift 3"));
        assertEquals(WinterProgress.CAN_CLAIM, row(ACCOUNT).gift(false, 3));
        assertNull(WinterCountdown.claimGifts(ctx(chr), false, List.of(3)));
        assertEquals(WinterProgress.CLAIMED, row(ACCOUNT).gift(false, 3));
    }

    @Test
    public void theWinterPassCostsTheWorldsPriceAndUnlocksNothingWithoutIt() throws Exception {
        FeatureOverrides.setWorld(WORLD, Map.of(Feature.WINTER_PASS_PRICE, 1234));
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.Pass pass = WinterCountdown.usePass(ctx(chr), 2, 1234);
        assertNull(pass.refusal());
        assertEquals(List.of(1, 2), pass.gifts());
        assertEquals(10_000 - 2 * 1234, chr.getUser().getMaplePoints());
        assertEquals(2, row(ACCOUNT).countdownDays());

        chr.getUser().setMaplePoints(1000);
        pass = WinterCountdown.usePass(ctx(chr), 1, 1234);
        assertNotNull(pass.refusal());
        assertEquals("nothing taken", 1000, chr.getUser().getMaplePoints());
        assertEquals("nothing unlocked", 2, row(ACCOUNT).countdownDays());

        chr.getUser().setMaplePoints(10_000);
        pass = WinterCountdown.usePass(ctx(chr), 1, 3000);
        assertTrue("the price shown isn't the world's any more", pass.refusal().contains("price just changed"));
        assertEquals(10_000, chr.getUser().getMaplePoints());
        assertEquals(2, row(ACCOUNT).countdownDays());
    }

    @Test
    public void aFillNeedsTheWorldsKillsAndStopsAtItsWeeklyLimit() throws Exception {
        FeatureOverrides.setWorld(WORLD, Map.of(Feature.WINTER_KILLS_PER_FILL, 3, Feature.WINTER_FILLS_PER_WEEK, 2));
        Char first = character(ACCOUNT, "First"), second = character(ACCOUNT, "Second");
        WinterCountdown.join(ctx(first));
        Field field = mock(Field.class, RETURNS_DEEP_STUBS);
        when(first.getField()).thenReturn(field);
        when(second.getField()).thenReturn(field);

        kill(first, field, 2);
        assertNotNull("two kills aren't a fill", WinterCountdown.collect(ctx(first)));
        kill(second, field, 1);
        assertNull("any character of the account counts", WinterCountdown.collect(ctx(first)));
        kill(first, field, 3);
        assertNull(WinterCountdown.collect(ctx(second)));
        kill(first, field, 3);
        WinterProgress p = row(ACCOUNT);
        assertEquals("kills stop at the week's limit", 6, p.weekKills());
        assertEquals(2, p.weekFills());
        assertNotNull("no third fill this week", WinterCountdown.collect(ctx(first)));
        assertEquals("the first fill gives a 3x coupon, the week's last a 4x one", 1, row(ACCOUNT).coupons3x());
        assertEquals(1, row(ACCOUNT).coupons4x());

        at(LocalDateTime.of(2026, 10, 15, 12, 0)); // the next Thursday
        kill(first, field, 3);
        assertNull("a new week fills again", WinterCountdown.collect(ctx(first)));
        assertEquals(3, row(ACCOUNT).totalFills());
    }

    private static void kill(Char chr, Field field, int n) {
        for (int i = 0; i < n; i++) {
            Mob mob = mock(Mob.class);
            when(mob.getField()).thenReturn(field);
            when(mob.getLevel()).thenReturn(200);
            WinterCountdown.onMobKilled(chr, mob);
        }
    }

    @Test
    public void aClaimWithoutRoomIsNotRecordedAndTheRoomCheckCoversEveryStack() throws Exception {
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.usePass(ctx(chr), 2, 3000);
        WinterCountdown.participate(ctx(chr));
        gifts.room.set(false);
        WinterCountdown.claimGifts(ctx(chr), true, List.of(1, 2, 3));
        assertEquals("nothing given", List.of(), gifts.given);
        assertEquals("one check for the whole claim, the 1,000-piece line included",
                List.of(List.of(new RewardValue(2000001, 1, 0), new RewardValue(2000002, 1, 0),
                        new RewardValue(2000003, 1, 0), new RewardValue(BIG_STACK, 1000, 0))),
                gifts.checked);
        assertEquals("nothing recorded", WinterProgress.CAN_CLAIM, row(ACCOUNT).gift(true, 3));

        gifts.room.set(true);
        WinterCountdown.claimGifts(ctx(chr), true, List.of(1, 2, 3));
        WinterCountdown.claimGifts(ctx(chr), true, List.of(1, 2, 3));
        assertEquals("given once", 4, gifts.given.size());
    }

    @Test
    public void aStepWithNoRewardsIsRefusedAndStaysClaimable() throws Exception {
        Map<Integer, List<RewardValue>> rewards = new HashMap<>();
        rewards.put(1, List.of());
        WinterCountdown.useRewards(rewards);
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.participate(ctx(chr));
        WinterCountdown.claimGifts(ctx(chr), true, List.of(1));
        verify(chr).boxMessage(WinterCountdown.NO_REWARD);
        assertEquals(WinterProgress.CAN_CLAIM, row(ACCOUNT).gift(true, 1));
        assertEquals(List.of(), gifts.given);
    }

    @Test
    public void aDisplayThatFailsAfterTheCommitStillGivesAndKeepsThePoints() throws Exception {
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.Display broken = mock(WinterCountdown.Display.class);
        doThrow(new IllegalStateException("the client went away")).when(broken).show(any(), any(), any());
        WinterCountdown.use(new WinterCountdown.Hooks(Clock.fixed(LocalDateTime.of(2026, 10, 10, 12, 0)
                .atZone(ZONE).toInstant(), ZONE), new WinterAccounts(db::open), gifts, broken));
        WinterCountdown.Pass pass = WinterCountdown.usePass(ctx(chr), 1, 3000);
        assertNull(pass.refusal());
        assertEquals("taken once, not refunded", 7000, chr.getUser().getMaplePoints());
        assertEquals(1, row(ACCOUNT).countdownDays());
        assertNull(WinterCountdown.claimGifts(ctx(chr), true, List.of(1)));
        assertEquals("given although the records couldn't be shown", 1, gifts.given.size());
        assertEquals(WinterProgress.CLAIMED, row(ACCOUNT).gift(true, 1));
    }

    @Test
    public void itemsThatCantReachTheCharacterAreSavedWithTheClaimAndTheCharacterReloadsThem() throws Exception {
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        assertTrue(WinterCountdown.participate(ctx(chr)).startsWith("You've checked-in"));
        gifts.broken.set(true);

        assertNull(WinterCountdown.claimGifts(ctx(chr), true, List.of(1)));

        assertEquals(WinterProgress.CLAIMED, row(ACCOUNT).gift(true, 1));
        assertEquals("written in the claim's transaction, so the next login loads it", 1, saved(2000001));
        assertEquals("not shown to the stale character", List.of(), gifts.given);
        assertTrue("the stale character waits for its reload", CharacterMutation.isQuarantined(chr));

        gifts.broken.set(false);
        Char reloaded = character(ACCOUNT, "First");
        assertNull(WinterCountdown.claimGifts(ctx(reloaded), true, List.of(1)));
        assertEquals("the reloaded character isn't given it again", 1, saved(2000001));
        assertEquals(List.of(), gifts.given);
    }

    @Test
    public void aCharacterWaitingForItsReloadClaimsNothing() throws Exception {
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        assertTrue(WinterCountdown.participate(ctx(chr)).startsWith("You've checked-in"));
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.quarantine(chr);
        } finally {
            CharacterMutation.LOCK.unlock();
        }

        assertNull(WinterCountdown.claimGifts(ctx(chr), true, List.of(1)));

        assertEquals(WinterProgress.CAN_CLAIM, row(ACCOUNT).gift(true, 1));
        assertEquals(0, saved(2000001));
        assertEquals(List.of(), gifts.given);
    }

    @Test
    public void claimAllWithNothingSaysSoEvenWhenKillsAreWrittenWithIt() throws Exception {
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        Field field = mock(Field.class, RETURNS_DEEP_STUBS);
        when(chr.getField()).thenReturn(field);
        kill(chr, field, 1);
        assertEquals("There are no gifts to claim right now.", WinterCountdown.claimGifts(ctx(chr), true,
                List.of(1, 2, 3)));
        assertEquals("the pending kill went with it", 1, row(ACCOUNT).weekKills());
        assertEquals(List.of(), gifts.given);
    }

    @Test
    public void movingTheStartOrTheDdayStartsTheAccountOverButMovingTheEndDoesNot() throws Exception {
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.usePass(ctx(chr), 3, 3000);
        WinterCountdown.claimGifts(ctx(chr), true, List.of(1, 2, 3));
        assertEquals(3, row(ACCOUNT).countdownDays());

        FeatureOverrides.setWorld(WORLD, Map.of(Feature.WINTER_END, 20261231));
        WinterCountdown.onEnter(chr);
        assertEquals("a later end keeps the run", 3, row(ACCOUNT).countdownDays());

        FeatureOverrides.setWorld(WORLD, Map.of(Feature.WINTER_START, 20261008, Feature.WINTER_END, 20261231));
        WinterCountdown.onEnter(chr);
        WinterProgress p = row(ACCOUNT);
        assertEquals("another run: the account starts over", 0, p.countdownDays());
        assertEquals(WinterProgress.LOCKED, p.gift(true, 1));
        assertEquals("what was given stays given", 4, gifts.given.size());
        assertTrue(WinterCountdown.participate(ctx(chr)).startsWith("You've checked-in"));
        assertEquals(1, row(ACCOUNT).countdownDays());
    }

    private List<Object> snapshot(int account) throws Exception {
        try (var con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT * FROM " + WinterCountdownStore.TABLE + " WHERE account_id = "
                    + account).get(0);
        }
    }

    @Test
    public void aWorldWhoseDatesCantBeReadLeavesTheRowAsItIs() throws Exception {
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.usePass(ctx(chr), 2, 3000);
        Field field = mock(Field.class, RETURNS_DEEP_STUBS);
        when(chr.getField()).thenReturn(field);
        kill(chr, field, 1); // a kill waiting in memory
        List<Object> before = snapshot(ACCOUNT);
        List<Runnable> broken = List.of(
                // an end date out of order, as an edit in the database leaves it
                () -> FeatureOverrides.setWorld(WORLD, Map.of(Feature.WINTER_END, 20261101)),
                // a world whose settings state can't be read: only another world is installed
                () -> {
                    FeatureOverrides.clear();
                    FeatureOverrides.setWorld(WORLD + 16, Map.of());
                });
        for (Runnable breakIt : broken) {
            breakIt.run();
            assertNull(WinterCountdown.context(chr));
            assertNull(WinterCountdown.gmContext(chr));
            WinterCountdown.flushKills(chr);
            WinterCountdown.checkReset(chr);
            assertEquals("the row is exactly as it was", before, snapshot(ACCOUNT));
        }
    }

    @Test
    public void joiningOverARowOfAnotherRunStartsItOverBeforeItIsShown() throws Exception {
        db.sql("INSERT INTO " + WinterCountdownStore.TABLE + " (account_id, joined_at_ms, schedule_stamp, "
                + "countdown_days, winter_gifts, updated_at_ms) VALUES (" + ACCOUNT + ", 1, 2025100720251111, 9, "
                + "'222222222222222', 1)");
        Char chr = character(ACCOUNT, "First");
        WinterProgress p = WinterCountdown.join(ctx(chr));
        assertEquals(0, p.countdownDays());
        assertEquals(WinterProgress.LOCKED, p.gift(false, 1));
        assertEquals(0, row(ACCOUNT).countdownDays());
    }

    @Test
    public void aRestartForgetsTheAccount() throws Exception {
        Char chr = character(ACCOUNT, "First");
        WinterCountdown.join(ctx(chr));
        WinterCountdown.participate(ctx(chr));
        when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
        WinterCountdown.restart(chr);
        assertNull(row(ACCOUNT));
    }
}
