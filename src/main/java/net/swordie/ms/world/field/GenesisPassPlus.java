package net.swordie.ms.world.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.challenger.ChallengerSeason;
import net.swordie.ms.connection.packet.ShopDlg;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.instance.instancehelper.boss.BellonaData;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.world.shop.NpcShopItem;

import java.time.LocalDateTime;
import java.util.List;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.EventGifts;

/**
 * The Genesis Pass Plus (Event List tab 6, row 1, window 1792) and its Adversary Coin Shop (row 13 of window 100).
 *
 * <p>GMS opens the shop as npc 9063976, named 2026GenesisPassPlus, with its rows priced in record 600522 (the
 * character's Adversary Coins) at 25 coins each. The window reads the same
 * record: 600522 point, n1..n6, p1..p6, and 600521 canStart/b1..b6.
 */
public final class GenesisPassPlus {

    /** the shop GMS opened from the window's Shop button */
    public static final int SHOP_NPC = 9063976;
    /** Adversary Coins: the record the window shows and the shop charges */
    public static final int COIN_RECORD = 600522;
    static final String COIN_KEY = "point";
    private static final int REBIRTH_FLAME = 2536012;
    private static final int BRIGHT_CUBE = 2710085;
    private static final int PREMIUM_COINS = 1500;
    private static final int FIRST_PREMIUM_COINS = 2500;
    private static final int BELLONA_BASE_COINS = 500;
    /** GMS's rows: the two 25-coin offers of the window's shop */
    static final List<Stock> STOCK = List.of(
            new Stock(REBIRTH_FLAME, 25), // Adversary's Abyssal Rebirth Flame
            new Stock(BRIGHT_CUBE, 25)); // Adversary's Bright Cube
    /** a row limit of 1,000,000, which the client shows as no limit */
    private static final int ROW_LIMIT = 1_000_000;

    record Stock(int item, int coins) {
    }

    private GenesisPassPlus() {
    }

    /** The shop the window's Shop button opens, with the character's Adversary Coins charged per row. */
    public static void openShop(Char chr) {
        chr.setShop(shop());
        chr.write(ShopDlg.openShop(chr, 0, shop()));
    }

    static NpcShopDlg shop() {
        NpcShopDlg shop = new NpcShopDlg();
        shop.setShopID(SHOP_NPC);
        shop.setNpcTemplateID(SHOP_NPC);
        for (Stock stock : STOCK) {
            NpcShopItem item = new NpcShopItem();
            item.setItemID(stock.item());
            item.setPointQuestID(COIN_RECORD);
            item.setPointPrice(stock.coins());
            item.setQuantity(1);
            item.setBuyLimit(ROW_LIMIT);
            shop.addItem(item);
        }
        return shop;
    }

    /** The character's Adversary Coins as the window shows them. */
    public static int coins(Char chr) {
        var qm = chr.getQuestManager();
        if (qm == null) {
            return 0;
        }
        var record = qm.getQuestById(COIN_RECORD);
        String value = record == null ? null : record.getProperty(COIN_KEY);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** One of the six weekly boss missions of the window, with the rewards it pays (GMS v272 event page). */
    record Mission(int index, String boss, LocalDateTime unlock, int baseItem, int baseCount, int baseCoins,
                   int premiumCoins) {
    }

    /**
     * The six challenges in the window's order. The first is open from the start; each later one opens at 00:00 UTC
     * on its date. The base reward is an item, except Bellona's, which pays coins.
     */
    static final List<Mission> MISSIONS = List.of(
            new Mission(1, "Black Mage", LocalDateTime.parse("2026-11-12T00:00"), REBIRTH_FLAME, 20, 0,
                    FIRST_PREMIUM_COINS),
            new Mission(2, "Chosen Seren", LocalDateTime.parse("2026-12-17T00:00"), BRIGHT_CUBE, 10, 0, PREMIUM_COINS),
            new Mission(3, "Kalos the Guardian", LocalDateTime.parse("2026-12-24T00:00"), BRIGHT_CUBE, 10, 0,
                    PREMIUM_COINS),
            new Mission(4, "First Adversary", LocalDateTime.parse("2026-12-31T00:00"), BRIGHT_CUBE, 10, 0,
                    PREMIUM_COINS),
            new Mission(5, "Kaling", LocalDateTime.parse("2027-01-07T00:00"), BRIGHT_CUBE, 10, 0, PREMIUM_COINS),
            new Mission(6, "Bellona", LocalDateTime.parse("2027-01-14T00:00"), 0, 0, BELLONA_BASE_COINS,
                    PREMIUM_COINS));

    /** What a claim attempt did. */
    public enum Claim {
        GIVEN, NOT_APPLIED, LOCKED, NOT_CLEARED, ALREADY_CLAIMED, NO_PREMIUM
    }

    /** Record 600521: b1..b6 mark the bosses the challenge character has defeated. */
    static final int CLEAR_RECORD = 600521;
    /** 600522 premium=1 once the Premium Rewards Ticket was bought. */
    static final String PREMIUM_KEY = "premium";

    static Mission mission(int index) {
        return MISSIONS.stream().filter(m -> m.index() == index).findFirst().orElse(null);
    }

    /** @return whether the mission is open at {@code now} */
    static boolean unlocked(Mission mission, LocalDateTime now) {
        return now != null && !now.isBefore(mission.unlock());
    }

    /**
     * The challenge character defeated the mission's boss: record 600521 b<i>, which the window reads as cleared.
     * Nothing is written when the pass is not applied or the mission has not opened yet.
     */
    public static void onBossKilled(Char chr, int index) {
        Mission mission = mission(index);
        if (mission == null || chr.getQuestManager() == null || !GenesisPass.applied(chr)
                || !unlocked(mission, ChallengerSeason.nowUtc())) {
            return;
        }
        chr.getScriptManager().setQRValue(CLEAR_RECORD, "b" + index, "1");
    }

    /** The Premium Rewards Ticket, GMS's 5681479, sold for 30,000 NX; using it unlocks the premium rows. */
    public static final int PREMIUM_ITEM = 5681479;
    /** GMS: "For 30,000 NX, purchase the Genesis Pass Plus Premium Rewards Ticket". */
    static final int PREMIUM_COST = 30_000;

    /** Window 1792's buttons, from UI.wz UIWindowEvent4.img/2606GenesisPassPlus. */
    private static final int BUTTON_BUY_PREMIUM = 2000;
    private static final int BUTTON_RECEIVE_NORMAL_1 = 2101;
    private static final int BUTTON_RECEIVE_PREMIUM_1 = 2111;
    private static final int BUTTON_SHOP = 3000;

    /**
     * The window's clicks: Purchase (2000), the six base rows (2101-2106), the six premium rows (2111-2116) and
     * Shop (3000). Anything else the window sends is ignored.
     */
    public static void onButton(Char chr, int ui, int button) {
        if (ui != GenesisPass.PLUS_WINDOW) {
            return;
        }
        if (button == BUTTON_BUY_PREMIUM) {
            chr.getScriptManager().startScript(0, "genesisPassPlus2606_buyPremium",
                    ScriptType.Npc);
            return;
        }
        if (button == BUTTON_SHOP) {
            openShop(chr);
            return;
        }
        if (button >= BUTTON_RECEIVE_NORMAL_1 && button < BUTTON_RECEIVE_NORMAL_1 + MISSIONS.size()) {
            chr.chatMessage(claimed(claimBase(chr, button - BUTTON_RECEIVE_NORMAL_1 + 1)));
            return;
        }
        if (button >= BUTTON_RECEIVE_PREMIUM_1 && button < BUTTON_RECEIVE_PREMIUM_1 + MISSIONS.size()) {
            chr.chatMessage(claimed(claimPremium(chr, button - BUTTON_RECEIVE_PREMIUM_1 + 1)));
        }
    }

    /** The line a claim's outcome gets. */
    private static String claimed(Claim claim) {
        return switch (claim) {
            case GIVEN -> "You received the Genesis Pass Plus reward.";
            case NOT_APPLIED -> "Apply the Genesis Pass first.";
            case LOCKED -> "This boss mission has not opened yet.";
            case NOT_CLEARED -> "Defeat this week's boss first.";
            case ALREADY_CLAIMED -> "You already claimed this reward.";
            case NO_PREMIUM -> "The Premium Rewards Ticket is required.";
        };
    }

    /**
     * Charges 30,000 Cash for the Premium Rewards Ticket and unlocks the premium rows.
     *
     * @return the line to show the player, whether it worked or not
     */
    public static String buyPremium(Char chr) {
        if (!GenesisPass.applied(chr)) {
            return "Apply the Genesis Pass first.";
        }
        if (isPremium(chr)) {
            return "The Genesis Pass Plus Premium Rewards are already unlocked.";
        }
        var account = chr.getAccount();
        if (account == null) {
            return "Try again.";
        }
        long have = (long) Math.max(0, account.getNxPrepaid()) + Math.max(0, account.getNxCredit());
        if (have < PREMIUM_COST) {
            return String.format("The Premium Rewards Ticket costs %,d Cash. You have %,d.", PREMIUM_COST, have);
        }
        boolean prepaidFirst = ServerFeatures.forAccount(account)
                .on(ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID);
        int prepaid = Math.max(0, account.getNxPrepaid());
        int credit = Math.max(0, account.getNxCredit());
        int fromPrepaid = prepaidFirst ? Math.min(PREMIUM_COST, prepaid)
                : Math.max(0, PREMIUM_COST - credit);
        int fromCredit = PREMIUM_COST - fromPrepaid;
        if (fromPrepaid > prepaid || fromCredit > credit) {
            return "Not enough Cash.";
        }
        account.setNxPrepaid(prepaid - fromPrepaid);
        account.setNxCredit(credit - fromCredit);
        if (chr.getClient() != null) {
            chr.write(CCashShop.queryCashResult(chr));
        }
        chr.getScriptManager().setQRValue(COIN_RECORD, PREMIUM_KEY, "1");
        return "Genesis Pass Plus Premium Rewards unlocked.";
    }

    /** Uses the Premium Rewards Ticket: needs the pass first, and unlocks the premium row once. */
    public static void usePremiumTicket(Char chr, Item item) {
        if (item == null) {
            chr.dispose();
            return;
        }
        if (!GenesisPass.applied(chr)) {
            chr.chatMessage("Use the Genesis Pass first.");
            chr.dispose();
            return;
        }
        if (isPremium(chr)) {
            chr.chatMessage("The Genesis Pass Plus Premium Rewards are already unlocked.");
            chr.dispose();
            return;
        }
        chr.consumeItem(item, 1);
        chr.getScriptManager().setQRValue(COIN_RECORD, PREMIUM_KEY, "1");
        chr.write(WvsContext.message(
                MessagePacket.systemMessage(
                        "Genesis Pass Plus Premium Rewards unlocked.")));
        chr.dispose();
    }

    /** @return whether record 600522 says the Premium Rewards Ticket was used */
    public static boolean isPremium(Char chr) {
        return "1".equals(chr.getScriptManager().getQRValue(COIN_RECORD, PREMIUM_KEY));
    }

    /** A boss's clear mob died: every credited character clears the mission that boss belongs to. */
    public static void onMobKilled(Mob mob) {
        if (mob == null) {
            return;
        }
        int index = missionOf(mob.getTemplateId());
        if (index == 0) {
            return;
        }
        for (Char chr : SwordieCoinRewards.creditedInField(mob)) {
            onBossKilled(chr, index);
        }
    }

    /** @return the mission a boss clear mob ends, or 0 for anything else */
    static int missionOf(int mobId) {
        // the Black Mage's clear is its phase 4 body (and the Genesis Crux of a cleared mode); BossCooldown has no
        // template ids for it
        if (mobId == BossConstants.BLACK_MAGE_P4
                || mobId == BossConstants.BLACK_MAGE_GENESIS_CRUX) {
            return 1;
        }
        BossCooldown cooldown = BossCooldown.byTemplateId(mobId);
        if (cooldown != null) {
            switch (cooldown) {
                case BlackMage:
                    return 1;
                case Seren:
                case SerenHard:
                case SerenExtreme:
                    return 2;
                case Kalos:
                    return 3;
                case FirstAdversary:
                    return 4;
                case Kaling:
                    return 5;
                default:
                    break;
            }
        }
        return isBellonaChest(mobId) ? 6 : 0;
    }

    private static boolean isBellonaChest(int mobId) {
        for (int difficulty : BellonaData.modes().keySet()) {
            if (BellonaData.fieldSet().mob(BellonaData.MOB_REWARD, difficulty) == mobId) {
                return true;
            }
        }
        return false;
    }

    /** Claims the base reward of a cleared mission once: its item, or (Bellona) its coins. */
    public static Claim claimBase(Char chr, int index) {
        Mission mission = mission(index);
        if (mission == null) {
            return Claim.NOT_CLEARED;
        }
        if (!GenesisPass.applied(chr)) {
            return Claim.NOT_APPLIED;
        }
        if (!unlocked(mission, ChallengerSeason.nowUtc())) {
            return Claim.LOCKED;
        }
        if (!"1".equals(chr.getScriptManager().getQRValue(CLEAR_RECORD, "b" + index))) {
            return Claim.NOT_CLEARED;
        }
        if ("1".equals(chr.getScriptManager().getQRValue(COIN_RECORD, "n" + index))) {
            return Claim.ALREADY_CLAIMED;
        }
        // the marker first: a gift that fails to save must not leave the reward claimable again
        chr.getScriptManager().setQRValue(COIN_RECORD, "n" + index, "1");
        if (mission.baseCoins() > 0) {
            addCoins(chr, mission.baseCoins());
        } else {
            EventGifts.give(chr, mission.baseItem(), mission.baseCount(),
                    String.format("Genesis Pass Plus %s base reward", mission.boss()));
        }
        return Claim.GIVEN;
    }

    /** Claims a mission's premium coins, once the Premium Rewards Ticket is owned. */
    public static Claim claimPremium(Char chr, int index) {
        Mission mission = mission(index);
        if (mission == null) {
            return Claim.NOT_CLEARED;
        }
        if (!GenesisPass.applied(chr)) {
            return Claim.NOT_APPLIED;
        }
        if (!unlocked(mission, ChallengerSeason.nowUtc())) {
            return Claim.LOCKED;
        }
        if (!"1".equals(chr.getScriptManager().getQRValue(COIN_RECORD, PREMIUM_KEY))) {
            return Claim.NO_PREMIUM;
        }
        if (!"1".equals(chr.getScriptManager().getQRValue(CLEAR_RECORD, "b" + index))) {
            return Claim.NOT_CLEARED;
        }
        if ("1".equals(chr.getScriptManager().getQRValue(COIN_RECORD, "p" + index))) {
            return Claim.ALREADY_CLAIMED;
        }
        chr.getScriptManager().setQRValue(COIN_RECORD, "p" + index, "1");
        addCoins(chr, mission.premiumCoins());
        return Claim.GIVEN;
    }

    /** Adds Adversary Coins to record 600522 and re-sends it, so the window's counter follows. */
    public static void addCoins(Char chr, int amount) {
        if (amount <= 0 || chr.getQuestManager() == null) {
            return;
        }
        chr.getScriptManager().setQRValue(COIN_RECORD, COIN_KEY, String.valueOf(coins(chr) + amount));
    }
}
