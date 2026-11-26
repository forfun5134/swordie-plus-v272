package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.loaders.DataTable;

import java.util.List;
import java.util.function.Supplier;

/**
 * The Operation Ultima Ultima Archive (window 1797; UI.wz UIWindowEvent3.img/2606UltimaArchive): the twelve archive
 * records (buttons 2000..2011) and the six rewards they unlock (buttons 6001..6006).
 *
 * <p>Everything the window draws comes from one record, {@code 600530}, read back by its own conditions:
 * <ul>
 *   <li>{@code viewCnt}: how many records were viewed. The twelve status dots light at {@code viewCnt >= 1..12}.</li>
 *   <li>{@code now}: the row whose description is on screen, 1..12 (the description windows switch on
 *       {@code 600530:now == 1..12}); written whenever a row is viewed.</li>
 *   <li>{@code v0..v11}: each row's state. 0 is locked (button 3000+n's showBy, helpBox "Claim from the Supply Report
 *       #c5N# #ctimes to view#"), 1 is clickable (2000+n), 2 is viewed (4000+n).</li>
 *   <li>{@code r0..r5}: each reward's state. 1 draws the claim button (6001+k's showBy), 2 draws the cover over it
 *       (rewardCovers/layer:cover{k}'s showBy).</li>
 * </ul>
 *
 * <p>A row unlocks every fifth Supply Report claim ({@link UltimaReport#claimedSteps}); viewing it advances
 * {@code viewCnt}. Reward k unlocks at 2k views: the twelve status dots stand in six pairs, each pair over one reward
 * slot and lighting at {@code viewCnt >= 2k-1} and {@code >= 2k}. The rows themselves pay nothing; only the six reward
 * buttons give items.
 *
 * <p>The six rewards are resources/data/ultima-archive-272.tsv, read from the six itemslots under the reward buttons.
 */
public final class UltimaArchive {

    public static final int WINDOW = UltimaEvent.ARCHIVE;

    /** 600530, shared with the Supply Report's own claim counter: viewCnt, now, v0..v11 and r0..r5. */
    static final int RECORD = UltimaReport.VIEW_COUNT_RECORD;
    private static final String VIEW_COUNT_KEY = "viewCnt";
    /** The row whose description the window shows, 1..12 (capture 12:45:42 bundle: {@code viewCnt=1;v0=2;now=1}). */
    private static final String NOW_KEY = "now";

    /** The twelve rows: 2000..2011 clickable, 3000..3011 locked, 4000..4011 viewed. */
    private static final int FIRST_ROW = 2000;
    private static final int FIRST_LOCKED_ROW = 3000;
    private static final int FIRST_VIEWED_ROW = 4000;
    private static final int ROWS = 12;
    /** The six rewards: getReward1..6. */
    private static final int FIRST_REWARD = 6001;
    private static final int REWARDS = 6;

    /** The locked row's helpBox: row n opens on the Supply Report's 5n-th claim (5, 10, ... 60). */
    static final int CLAIMS_PER_ROW = 5;
    /** Dot 2k-1 and dot 2k sit over reward k, so tier k opens at 2k views (2, 4, ... 12). */
    static final int VIEWS_PER_REWARD = 2;

    /** The row/reward states the window's showBy conditions read. */
    private static final int LOCKED = 0;
    private static final int CLAIMABLE = 1;
    private static final int DONE = 2;

    /**
     * One reward: its claim button is 6000 + tier and it opens at {@link #VIEWS_PER_REWARD} x tier views. {@code inven}
     * and {@code expire} are the envelope the server table carries for the icon: tier 2's item sits in SETUP and has no
     * expireDate, the other five are USE items with the event's expiry.
     */
    record Reward(int tier, int item, int count, int inven, String expire) {

        int views() {
            return tier * VIEWS_PER_REWARD;
        }
    }

    /** The tab and expiry a row uses when the table leaves its inven/expire cells empty (the five USE rows). */
    static final int DEFAULT_INVEN = 2;

    private static final Supplier<List<Reward>> REWARDS_TABLE = DataTable.cached("ultima-archive-272",
            t -> t.rows().stream().map(r -> new Reward(r.i("tier"), r.i("item"), r.i("count"),
                    r.i("inven", DEFAULT_INVEN), r.str("expire").trim())).toList());

    private UltimaArchive() {
    }

    static List<Reward> rewards() {
        return REWARDS_TABLE.get();
    }

    /** A click in the archive: view a record, or claim one of the six rewards. */
    public static void onButton(Char chr, int ui, int button) {
        if (ui != WINDOW) {
            return;
        }
        if (!eligible(chr)) {
            chr.chatMessage("The Operation Ultima Ultima Archive is not available to you.");
            return;
        }
        refresh(chr);
        if (button >= FIRST_ROW && button <= FIRST_ROW + ROWS - 1) {
            view(chr, button - FIRST_ROW + 1);
            return;
        }
        if (button >= FIRST_LOCKED_ROW && button <= FIRST_LOCKED_ROW + ROWS - 1) {
            // the window draws these instead of the row while it is locked, so it is not a claim either
            chr.chatMessage(String.format("Claim from the Supply Report %d times to view this archive record.",
                    (button - FIRST_LOCKED_ROW + 1) * CLAIMS_PER_ROW));
            return;
        }
        if (button >= FIRST_VIEWED_ROW && button <= FIRST_VIEWED_ROW + ROWS - 1) {
            chr.chatMessage(String.format("Archive record %d has already been claimed.",
                    button - FIRST_VIEWED_ROW + 1));
            return;
        }
        if (button >= FIRST_REWARD && button <= FIRST_REWARD + REWARDS - 1) {
            claim(chr, button - FIRST_REWARD + 1);
        }
    }

    /**
     * Writes the states the Supply Report's claims have opened: row n at 5n claims. Called when the window opens, on
     * every click, after every supply claim and at login, so the client's row buttons follow the ladder.
     */
    public static void refresh(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getScriptManager() == null) {
            return;
        }
        int claims = UltimaReport.claimedSteps(chr);
        for (int row = 1; row <= ROWS; row++) {
            if (claims >= row * CLAIMS_PER_ROW) {
                unlock(chr, rowKey(row));
            }
        }
        int views = viewed(chr);
        for (Reward reward : rewards()) {
            if (views >= reward.views()) {
                unlock(chr, rewardKey(reward.tier()));
            }
        }
        if (views > 0) {
            set(chr, VIEW_COUNT_KEY, views);
        }
    }

    /** Creates the record and re-sends it at login and on a channel change, as the neighbouring events do. */
    public static void sync(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getScriptManager() == null) {
            return;
        }
        refresh(chr);
        resend(chr);
    }

    /** @return how many of the twelve records were viewed, what the window's label and dots read */
    static int views(Char chr) {
        return viewed(chr);
    }

    /** @return the state the window reads for a row: 0 locked, 1 clickable, 2 viewed */
    static int rowState(Char chr, int row) {
        return state(chr, rowKey(row));
    }

    /** @return the state the window reads for a reward: 0 locked, 1 claimable, 2 claimed */
    static int rewardState(Char chr, int tier) {
        return state(chr, rewardKey(tier));
    }

    /**
     * The 2000..2011 click: one viewed record. The marker is written first, so a view that fails to save cannot be
     * taken twice, and viewing is what opens the reward tiers.
     */
    static void view(Char chr, int row) {
        if (row < 1 || row > ROWS) {
            return;
        }
        String key = rowKey(row);
        if (state(chr, key) == DONE) {
            chr.chatMessage(String.format("Archive record %d has already been claimed.", row));
            return;
        }
        int claims = UltimaReport.claimedSteps(chr);
        int required = row * CLAIMS_PER_ROW;
        if (claims < required) {
            chr.chatMessage(String.format(
                    "Claim from the Supply Report %d times to view archive record %d. You have %d.",
                    required, row, claims));
            return;
        }
        if (state(chr, key) != CLAIMABLE) {
            chr.chatMessage("This archive record is not available.");
            return;
        }
        set(chr, key, DONE);
        // the row the window shows, 1..12, so a reopen lands on the record that was just viewed
        set(chr, NOW_KEY, row);
        int views = viewed(chr);
        set(chr, VIEW_COUNT_KEY, views);
        // the tiers this view opens; their cover comes off the moment their r key is 1
        refresh(chr);
        chr.chatMessage(String.format("Archive record %d viewed (%d/%d).", row, views, ROWS));
    }

    /**
     * The 6001..6006 click: one reward. The marker is written before the item is given, so a gift box that fails to
     * save cannot leave the reward claimable twice.
     */
    static void claim(Char chr, int tier) {
        Reward reward = reward(tier);
        if (reward == null) {
            // no row in ultima-archive-272.tsv for this tier: the item cannot be read from the client, so nothing is
            // given rather than a guessed id
            chr.chatMessage("That Ultima Archive reward is not available.");
            return;
        }
        String key = rewardKey(tier);
        if (state(chr, key) == DONE) {
            chr.chatMessage(String.format("Ultima Archive reward %d has already been claimed.", tier));
            return;
        }
        if (state(chr, key) != CLAIMABLE) {
            chr.chatMessage(String.format("View %d archive records to claim Ultima Archive reward %d.",
                    reward.views(), tier));
            return;
        }
        set(chr, key, DONE);
        EventGifts.give(chr, reward.item(), reward.count(),
                String.format("Operation Ultima Ultima Archive reward %d", tier));
    }

    static Reward reward(int tier) {
        return rewards().stream().filter(r -> r.tier() == tier).findFirst().orElse(null);
    }

    private static int viewed(Char chr) {
        int views = 0;
        for (int row = 1; row <= ROWS; row++) {
            if (state(chr, rowKey(row)) == DONE) {
                views++;
            }
        }
        return views;
    }

    /** Moves a locked state to claimable; a viewed/claimed state is never moved back. */
    private static void unlock(Char chr, String key) {
        if (state(chr, key) == LOCKED) {
            set(chr, key, CLAIMABLE);
        }
    }

    private static String rowKey(int row) {
        return "v" + (row - 1);
    }

    private static String rewardKey(int tier) {
        return "r" + (tier - 1);
    }

    private static int state(Char chr, String key) {
        String value = chr.getScriptManager().getQRValue(RECORD, key);
        try {
            return value == null || value.isEmpty() ? LOCKED : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return LOCKED;
        }
    }

    private static void set(Char chr, String key, int value) {
        if (state(chr, key) != value) {
            chr.getScriptManager().setQRValue(RECORD, key, String.valueOf(value));
        }
    }

    private static void resend(Char chr) {
        String value = chr.getScriptManager().getQRValue(RECORD);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(RECORD, value, true);
        }
    }

    private static boolean eligible(Char chr) {
        return chr != null && chr.getQuestManager() != null && chr.getScriptManager() != null
                && UltimaEvent.started(chr) && chr.getLevel() >= UltimaEvent.MIN_LEVEL && UltimaEvent.inPeriod();
    }
}
