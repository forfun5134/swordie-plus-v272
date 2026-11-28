package net.swordie.ms.handlers.life;

import net.swordie.ms.client.anticheat.Offense;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.PowerCrystalSales;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.challenger.ChallengerMissions;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.ItemRestrictions;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.ShopDlg;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.BossLootConstants;
import net.swordie.ms.constants.CustomConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.DailyEntry;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.handlers.social.module.GuildModule;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.world.shop.NpcShopItem;
import net.swordie.ms.world.shop.RechargePrices;
import net.swordie.ms.world.shop.ShopPurchases;
import net.swordie.ms.world.shop.result.ShopResult;
import net.swordie.ms.world.shop.result.ShopResultType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ShopModule {

    private static final Logger log = LogManager.getLogger();
    /** A sell-all entry: slot (2), item id (4), quantity (4). */
    private static final int SELL_ENTRY_BYTES = 10;

    /** The price a regular shop's Collector pays for an Intense Power Crystal in the character's world. */
    public static long getPowerCrystalCollectorPrice(Char chr, Item item) {
        if (item == null || item.getPowerCrystalInfo() == null) {
            return 0;
        }
        long price = item.getPowerCrystalInfo().getPrice();
        if (price <= 0) { // made before its boss had a price (Normal/Hard Lucid)
            price = BossLootConstants.getPowerCrystalMesoByCrystalBossId(item.getPowerCrystalInfo().getBossId());
        }
        return BossLootConstants.getPowerCrystalSellPrice(
                chr.getWorld() == null ? WorldType.Normal : chr.getWorld().getWorldType(), price,
                ServerFeatures.forCharacter(chr));
    }

    /** GMS: 180 crystal sales a week per account, and 14 of them per character */
    public static final int POWER_CRYSTAL_CHAR_WEEKLY = 14;
    private static final int POWER_CRYSTAL_CHAR_QR = 89999998; // server-only record: week, sold

    /**
     * The GMS Collector accounting (PowerCrystalSales: 14 weekly crystals per character, 180 sales per account, daily and
     * monthly crystals only against the 180) runs in every world. Set false to give the other worlds the older
     * per-character counter again.
     */
    public static final boolean GMS_CRYSTAL_RULES_EVERY_WORLD = true;

    public static boolean gmsCrystalRules(Char chr) {
        return GMS_CRYSTAL_RULES_EVERY_WORLD || HeroicRules.type(chr).isHeroic();
    }

    /** Remaining weekly crystal sales, shared by NPC shops and @sell. */
    public static int getPowerCrystalSaleLimit(Char chr) {
        if (gmsCrystalRules(chr)) {
            return Math.min(PowerCrystalSales.remainingWorld(chr), PowerCrystalSales.remainingWeekly(chr));
        }
        return Math.max(0, Math.min(chr.getAccount().getRemainingEntries(DailyEntry.PowerCrystal),
                POWER_CRYSTAL_CHAR_WEEKLY - charCrystalsSold(chr)));
    }

    /** Item-aware allowance: a Heroic world also counts daily/monthly sales and higher-value weekly replacements. */
    public static int getPowerCrystalSaleLimit(Char chr, Item item) {
        if (!gmsCrystalRules(chr)) {
            return getPowerCrystalSaleLimit(chr);
        }
        return PowerCrystalSales.quote(chr, item).allowed() ? 1 : 0;
    }

    private static String crystalWeek() {
        return net.swordie.ms.util.ResetClock.weekStart(java.time.DayOfWeek.THURSDAY).toString();
    }

    private static int charCrystalsSold(Char chr) {
        var qm = chr.getQuestManager();
        if (qm.getHiddenRecord(POWER_CRYSTAL_CHAR_QR) == null) {
            return 0;
        }
        var q = qm.getQuestById(POWER_CRYSTAL_CHAR_QR);
        if (!crystalWeek().equals(q.getProperty("week"))) {
            return 0;
        }
        String n = q.getProperty("sold");
        return Util.isNumber(n) ? Integer.parseInt(n) : 0;
    }

    private static void countCharCrystalSale(Char chr) {
        int sold = charCrystalsSold(chr) + 1;
        chr.getQuestManager().setHiddenRecord(POWER_CRYSTAL_CHAR_QR, "week=" + crystalWeek() + ";sold=" + sold);
    }

    /** This character's crystal sales left this week. */
    public static int getCharCrystalSalesLeft(Char chr) {
        return Math.max(0, POWER_CRYSTAL_CHAR_WEEKLY - charCrystalsSold(chr));
    }

    /**
     * The Crystal Collector's weekly sale status as the client reads it (QuestConstants.POWER_CRYSTAL_QUEST and
     * POWER_CRYSTAL_CHAR_QUEST): at login, after each sale and at the weekly reset.
     */
    public static void sendPowerCrystalLimits(Char chr) {
        if (gmsCrystalRules(chr)) {
            PowerCrystalSales.sync(chr);
            return;
        }
        var qm = chr.getQuestManager();
        var world = qm.getOrCreateQuestById(QuestConstants.POWER_CRYSTAL_QUEST);
        world.setQrValue(crystalWorldRecord(chr.getAccount().getRemainingEntries(DailyEntry.PowerCrystal)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(world)));
        var character = qm.getOrCreateQuestById(QuestConstants.POWER_CRYSTAL_CHAR_QUEST);
        character.setQrValue(crystalCharRecord(getCharCrystalSalesLeft(chr)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(character)));
    }

    static String crystalWorldRecord(int salesLeft) {
        return "count=" + salesLeft + ";max=" + QuestConstants.POWER_CRYSTAL_WEEKLY_COUNT + ";type=2";
    }

    static String crystalCharRecord(int salesLeft) {
        return "max=" + salesLeft;
    }

    /** Sells one unstacked Intense Power Crystal at the same price and account limit as the Collector. */
    public static boolean sellPowerCrystalToCollector(Char chr, Item item) {
        if (gmsCrystalRules(chr)) {
            var result = PowerCrystalSales.sell(chr, item);
            return result == PowerCrystalSales.Result.SOLD || result == PowerCrystalSales.Result.REPLACED;
        }
        if (item == null || item.getPowerCrystalInfo() == null || item.getQuantity() != 1
                || !chr.hasItemCount(item.getItemId(), 1) || getPowerCrystalSaleLimit(chr) <= 0) {
            return false;
        }
        long price = getPowerCrystalCollectorPrice(chr, item);
        if (price <= 0 || !chr.canAddMoney(price)) {
            return false;
        }
        chr.getAccount().reduceDailyEntry(DailyEntry.PowerCrystal);
        countCharCrystalSale(chr);
        sendPowerCrystalLimits(chr);
        chr.consumeItem(item, 1);
        chr.addMoney(price);
        return true;
    }

    /** Past the meso cap the rest goes into Golden Maple Leaves; with no room for them the sale is refused. */
    private static boolean canTakeMesos(Char chr, long mesos) {
        if (chr.canAddMoney(mesos)) {
            return true;
        }
        chr.chatMessage(ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.GOLDEN_LEAVES)
                ? "You can't carry that many mesos. Make room in your Etc inventory for Golden Maple Leaves."
                : "You can't carry that many mesos.");
        chr.dispose();
        return false;
    }

    public static void handleShopSell(Char chr, InPacket inPacket, NpcShopDlg nsd) {
        if (sellItem(chr, nsd, inPacket)) {
            chr.write(ShopDlg.shopResult(ShopResult.update(chr, nsd)));
        }
    }

    /** The Crystal Collector's sell-all: a count, then one sale per entry and a single list refresh after them. */
    public static void handleShopSellMany(Char chr, InPacket inPacket, NpcShopDlg nsd) {
        int count = inPacket.decodeInt();
        if (count <= 0 || inPacket.getUnreadAmount() < count * SELL_ENTRY_BYTES) {
            chr.getOffenseManager().addOffense(Offense.Type.Editing,
                    String.format("Shop sell-all with %d entries and %d bytes", count, inPacket.getUnreadAmount()));
            chr.dispose();
            return;
        }
        boolean sold = false;
        for (int i = 0; i < count; i++) {
            sold |= sellItem(chr, nsd, inPacket);
        }
        if (sold) {
            chr.write(ShopDlg.shopResult(ShopResult.update(chr, nsd)));
        }
    }

    /** One sale; true when the shop list has to be sent again. */
    private static boolean sellItem(Char chr, NpcShopDlg nsd, InPacket inPacket) {
        var slot = inPacket.decodeShort();
        var itemId = inPacket.decodeInt();
        int quantity = inPacket.decodeInt();
        InvType it = ItemConstants.getInvTypeByItemID(itemId);
        var item = chr.getInventoryByType(it).getItemBySlot(slot);

        if (item == null || item.getItemId() != itemId || item.getQuantity() < quantity) {
            chr.chatMessage("Could not find that item.");
            return false;
        }

        if (quantity <= 0) {
            // 0 would pay the full price of an equip while consuming nothing
            chr.getOffenseManager().addOffense(Offense.Type.Editing,
                    "User tried selling a zero or negative quantity to NPC shop");
            chr.dispose();
            return false;
        }
        if (gmsCrystalRules(chr)
                && (ItemConstants.isIntensePowerCrystal(itemId) || item.getPowerCrystalInfo() != null)) {
            var result = PowerCrystalSales.sell(chr, item);
            PowerCrystalSales.tell(chr, result);
            return true;
        }
        if (ItemRestrictions.refuse(chr, item, ItemRestrictions.Operation.SELL)) {
            return false;
        }
        if (ItemConstants.isEquip(itemId)) {
            quantity = 1;
        }
        var sellInfo = ItemConstants.isEquip(itemId) ? null : ItemData.getItemInfoByID(itemId);
        if (sellInfo != null && sellInfo.isNotSale()) {
            // Item.wz notSale: the client doesn't offer these for sale
            chr.getOffenseManager().addOffense(Offense.Type.Editing,
                    String.format("Possible hack: User tried to sell item %d that can't be sold", itemId));
            chr.dispose();
            return false;
        }

        if (!chr.hasItemCount(itemId, quantity)) {
            chr.getOffenseManager().addOffense(Offense.Type.Editing,
                    String.format("Possible hack: User tried to sell %d amount of item %d while owning less",
                            quantity, itemId));
            chr.dispose();
            return false;
        }

        boolean isBundle = ItemConstants.isRechargable(itemId);

        long cost;
        boolean equip = ItemConstants.isEquip(itemId);
        EquipItemInfo equipInfo = equip ? ((Equip) item).getInfo() : null;
        ItemInfo info = equip ? null : ItemData.getItemInfoByID(itemId);
        if (equipInfo == null && info == null) {
            chr.dispose(); // no item data to price it
            return false;
        }
        if (equip) {
            cost = HeroicRules.sellPrice(HeroicRules.type(chr), itemId, equipInfo.getPrice());
        } else if (isBundle) {
            quantity = item.getQuantity();
            cost = HeroicRules.sellPrice(HeroicRules.type(chr), itemId, info.getPrice());
        } else {
            cost = HeroicRules.sellPrice(HeroicRules.type(chr), itemId, info.getPrice()) * quantity;
        }
        if (item.getPowerCrystalInfo() != null) {
            cost = getPowerCrystalCollectorPrice(chr, item);
            if (!canTakeMesos(chr, cost)) {
                return false;
            }

            //Reduce available Power Crystals
            // The client also enforces the weekly limit, but reject over-limit sales server-side too.
            if (getPowerCrystalSaleLimit(chr) <= 0) {
                chr.getOffenseManager().addOffense(Offense.Type.Editing,
                        "Possible hack: User tried to sell an Intense Power Crystal past the weekly limit");
                chr.dispose();
                return false;
            }
            chr.getAccount().reduceDailyEntry(DailyEntry.PowerCrystal);
            countCharCrystalSale(chr);
            sendPowerCrystalLimits(chr);
        }

        if (item.getPowerCrystalInfo() == null) {
            // The guild's Merchandising (not for what a shop here sells back cheaply)
            var shopItem = nsd.getItems().stream().filter(i -> i.getItemID() == itemId && i.getTokenItemID() == 0
                    && i.getPointQuestID() == 0).findFirst().orElse(null);
            long shopUnit = shopItem == null ? 0 : shopItem.getPrice() / (long) Math.max(1, shopItem.getQuantity());
            long resellUnit = GuildModule.getResellPrice(itemId);
            cost = GuildModule.applyMerchandising(chr, cost, shopUnit, resellUnit,
                    false);
        }
        if (!canTakeMesos(chr, cost)) {
            return false;
        }

        listForBuyBack(chr, item, quantity, cost); // copied before consumeItem changes the stack
        chr.consumeItem(item, quantity, false);
        chr.addMoney(cost);
        return true;
    }

    // Contributed by Arixal (from GitLab).
    /** A copy of what was sold, for buy-back at what the sale paid (the guild's Merchandising raises a sale). */
    static void listForBuyBack(Char chr, Item sold, int quantity, long paid) {
        Item buyBackItem = sold.deepCopy();
        buyBackItem.setQuantity(quantity);
        chr.addItemToBuyBack(buyBackItem, paid);
    }

    /** Skills whose y adds charges to a stack of throwing stars (String.wz h: "Throwing Stars: +#y"). */
    private static final int[] STAR_CHARGE_SKILLS = {4100000, 14100000, 14100023}; // Claw Mastery, Night Walker's Claw Mastery, Throwing Mastery
    /** Skills whose y adds charges to a stack of bullets (String.wz h: "Ammo: +#y"). */
    private static final int[] BULLET_CHARGE_SKILLS = {5200000}; // Gun Mastery

    /** A full stack of stars or bullets for this character: the item's slotMax plus its mastery skill's y. */
    public static int chargeMax(Char chr, int itemId, ItemInfo ii) {
        int[] skills = ItemConstants.isThrowingStar(itemId) ? STAR_CHARGE_SKILLS
                : ItemConstants.isBullet(itemId) ? BULLET_CHARGE_SKILLS : new int[0];
        int bonus = 0;
        for (int skillId : skills) {
            int slv = chr.getSkillLevel(skillId);
            SkillInfo si = slv > 0 ? SkillData.getSkillInfoById(skillId) : null;
            if (si != null) {
                bonus = Math.max(bonus, si.getValue(SkillStat.y, slv));
            }
        }
        return ii.getSlotMax() + bonus;
    }

    public static void handleShopRecharge(Char chr, InPacket inPacket) {
        short slot = inPacket.decodeShort();
        var item = chr.getConsumeInventory().getItemBySlot(slot);
        if (item == null || !ItemConstants.isRechargable(item.getItemId())) {
            chr.chatMessage(String.format("Was not able to find a rechargable item at position %d.", slot));
            return;
        }
        ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
        int max = ii == null ? 0 : chargeMax(chr, item.getItemId(), ii);
        if (ii == null || item.getQuantity() >= max) {
            // already full: the cost would be 0 or negative (which would give mesos)
            chr.write(ShopDlg.shopResult(ShopResult.msg(ShopResultType.Success)));
            return;
        }
        long cost = RechargePrices.cost(item.getItemId(), max - item.getQuantity());
        if (chr.getMoney() < cost) {
            chr.write(ShopDlg.shopResult(ShopResult.msg(ShopResultType.NotEnoughMesosMsg)));
            return;
        }
        chr.deductMoney(cost, ProgressionLog.Sink.SHOPS);
        item.setQuantity(max);
        chr.write(WvsContext.inventoryOperation(true, false,
                InventoryOperation.UpdateQuantity, slot, (short) 0, 0, item));
        chr.write(ShopDlg.shopResult(ShopResult.msg(ShopResultType.Success)));
    }

    public static void handleShopBuy(Char chr, InPacket inPacket, NpcShopDlg nsd) {
        short itemIndex = inPacket.decodeShort();
        int itemId = inPacket.decodeInt();
        int quantity = inPacket.decodeInt();
        NpcShopItem nsi = nsd.getItemByIndex(itemIndex, chr.getBuyBack());

        if (nsi == null) {
            itemIndex -= nsd.getItems().size();
            nsi = chr.getBuyBackItemBySlot(itemIndex);
        }

        if (nsi == null || nsi.getItemID() != itemId) {
            chr.chatMessage("The server's item at that position was different than the client's.");
            log.warn(String.format("Possible hack: expected shop itemID %d, got %d (chr %d)",
                    nsi == null ? -1 : nsi.getItemID(), itemId, chr.getId()));
            return;
        }
        int nsiQuant = nsi.getQuantity();

        if (chr.getWorld() != null && chr.getWorld().isReboot() && nsi.isBuyBack()
                && (ItemConstants.isIntensePowerCrystal(itemId)
                    || nsi.getItem() != null && nsi.getItem().getPowerCrystalInfo() != null)) {
            chr.chatMessage("Collector crystal sales cannot be bought back.");
            chr.dispose();
            return;
        }

        if ((nsi.isBuyBack() || ItemConstants.isEquip(itemId)) && quantity != 1) {
            // equips can't stack, and a buyback entry is the whole stack that was sold: both are bought one at a time
            log.warn(String.format("Possible hack: shop buy of %d x%d (buyback %b), chr %d", itemId, quantity,
                    nsi.isBuyBack(), chr.getId()));
            chr.dispose();
            return;
        }

        long wanted = (long) quantity * Math.max(1, nsiQuant);
        if (quantity <= 0 || nsiQuant < 0 || wanted > Integer.MAX_VALUE || !chr.canHold(itemId, (int) wanted)) {
            // a quantity of 0 would give the item (or a full stack of stars) for free
            chr.write(ShopDlg.shopResult(ShopResult.msg(ShopResultType.FullInvMsg)));
            return;
        }

        long bought = Math.max(0, ShopPurchases.bought(chr.getId(), nsd.getShopID(), nsi));
        int stock = nsi.stockLeft(bought);
        if (stock >= 0 && quantity > stock) {
            log.warn(String.format("Shop %d buy of %d x%d with %d in stock (chr %d)", nsd.getShopID(), itemId,
                    quantity, stock, chr.getId()));
            chr.write(ShopDlg.shopResult(ShopResult.intMsg(ShopResultType.NotEnoughInStockMsg, itemId)));
            return;
        }

        // made before paying: a shop row for an item missing from the data is refused, not charged
        Item fresh = nsi.isBuyBack() ? null : ItemData.getItemDeepCopy(itemId);
        if (!nsi.isBuyBack() && fresh == null) {
            log.warn("Shop {} sells item {} that has no item data", nsd.getShopID(), itemId);
            chr.dispose();
            return;
        }

        if (nsi.getTokenItemID() != 0) {
            long cost = (long) nsi.getTokenPrice() * quantity;
            if (cost <= Integer.MAX_VALUE && chr.hasItemCount(nsi.getTokenItemID(), (int) cost)) {
                chr.consumeItem(nsi.getTokenItemID(), (int) cost);
            } else {
                chr.write(ShopDlg.shopResult(ShopResult.msg(ShopResultType.NotEnoughMesosMsg)));
                return;
            }
        } else if (nsi.getPointQuestID() != 0) {
            long pointCost = (long) nsi.getPointPrice() * quantity;
            if (ChallengerMissions.isCoinRecord(nsi.getPointQuestID())) {
                // the Challenger World's coins are account-wide: the buying character's own record may be older
                var coins = ChallengerMissions
                        .coinBalance(chr, nsi.getPointQuestID());
                if (coins < pointCost) {
                    chr.chatMessage("Not enough points to buy this item.");
                    return;
                }
                if (ChallengerMissions
                        .spendCoin(chr, nsi.getPointQuestID(), (int) pointCost) < 0) {
                    chr.chatMessage("The points could not be spent. Please try again.");
                    return;
                }
            } else {
                var qm = chr.getQuestManager();
                var quest = nsi.getPointQuestID() == QuestConstants.UNION_COIN && chr.getUnion() != null
                        ? qm.getOrCreateQuestById(QuestConstants.UNION_COIN) // the coins live on the Legion
                        : qm.getQuestById(nsi.getPointQuestID());
                if (quest == null) {
                    chr.chatMessage("Not enough points to buy this item.");
                    return;
                }
                var pointsStr = quest.getProperty("point");
                int points = 0;
                if (Util.isNumber(pointsStr)) {
                    points = Integer.parseInt(pointsStr);
                }
                // Legion Coins live on the Legion (shared by the account's characters); the quest is only the client's
                // display copy and can be out of date on another character, so it must not decide the price or the rest
                if (quest.getQRKey() == QuestConstants.UNION_COIN && chr.getUnion() != null) {
                    points = chr.getUnion().getUnionCoin();
                }
                if (points >= pointCost) {
                    int left = (int) Math.max(0, points - pointCost);
                    quest.setProperty("point", left);
                    // the client reads a shop's currency from the quest-ex copy: keep it in step with the stored record
                    quest.convertQRExValueToPropertiesEx();
                    quest.setPropertyEx("point", String.valueOf(left));

                    if (quest.getQRKey() == QuestConstants.UNION_COIN) {
                        chr.getUnion().setUnionCoin(left);
                    }
                    chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
                    if (!QuestConstants.EX_ONLY_RECORDS.contains(quest.getQRKey())) {
                        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
                    }
                } else {
                    chr.chatMessage("Not enough points to buy this item.");
                    return;
                }
            }
        } else {
            long cost = nsi.getPrice() * (long)quantity;
            if (!nsi.isBuyBack()) { // the guild's Merchandising
                long unit = nsi.getPrice() / (long) Math.max(1, nsi.getQuantity());
                cost = GuildModule.applyMerchandising(chr, cost, unit,
                        GuildModule.getResellPrice(itemId), true);
            }
            if (chr.getMoney() < cost) {
                chr.write(ShopDlg.shopResult(ShopResult.msg(ShopResultType.NotEnoughMesosMsg)));
                return;
            }
            chr.deductMoney(cost, ProgressionLog.Sink.SHOPS);
            net.swordie.ms.client.character.achievement.MapleAchievements.onShopBuy(chr, cost);
        }

        ShopPurchases.record(chr.getId(), nsd.getShopID(), nsi, quantity);

        Item item;
        int buyBackIndex = chr.getBuyBack().indexOf(nsi);
        if (nsi.isBuyBack()) {
            item = nsi.getItem(); // exactly what was sold (its quantity, and a part-used stack of stars stays so)
            chr.removeBuyBackItem(nsi);
        } else {
            item = fresh;
            item.setQuantity(quantity);
            if (nsi.getQuantity() > 1) {
                item.setQuantity(nsi.getQuantity() * quantity);
            }
            if (ItemConstants.isRechargable(itemId)) {
                item.setQuantity(chargeMax(chr, itemId, ItemData.getItemInfoByID(itemId)));
            }
        }
        chr.addItemToInventory(item.getInvType(), item, false, true);

        if (nsi.isBuyBack()) {
            chr.write(ShopDlg.shopResult(ShopResult.buyBack(buyBackIndex)));
        } else {
            // GMS answers a purchase with the Buy result; the full refresh makes the client jump to the buyback tab
            chr.write(ShopDlg.shopResult(ShopResult.buy(itemId, nsi.stockLeft(bought + quantity))));
        }
    }
}
