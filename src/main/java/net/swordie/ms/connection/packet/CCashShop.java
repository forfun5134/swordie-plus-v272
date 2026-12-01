package net.swordie.ms.connection.packet;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.RewardPointShop;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.CashItemType;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import net.swordie.ms.world.shop.cashshop.CashShopLists;
import net.swordie.ms.world.shop.cashshop.StyleCouponTable;
import net.swordie.ms.world.shop.cashshop.BeautyCatalog;

import java.util.List;

/**
 * Created on 4/23/2018.
 */
public class CCashShop {
    /** The period GMS v272 sends on every Cash Shop entry. */
    private static final long ENTRY_PERIOD_START = 0x01CE994A62878000L;
    private static final long ENTRY_PERIOD_END = 0x01D092DB5A0C6800L;

    /** STYLE_COUPON_TABLE byte: 0 = the whole table with its load time (client 0x1423cdce0). */
    private static final int STYLE_COUPON_TABLE_FULL = 0;

    /** CASH_SHOP_POPUP_NOTICE modes and results (client 0x1423cd750: mode 1/2 open CSPopup 4/5, result 0 = ok). */
    private static final int POPUP_MODE_NONE = 0;
    private static final int POPUP_RESULT_OK = 0;

    /** 272 0x145f6bf60: FILETIME start, FILETIME end, int n, n x (int, int n, n x int, int); GMS sends no entries. */
    public static OutPacket entryPeriod() {
        OutPacket out = new OutPacket(OutHeader.UNK_PERIOD_LIST_443);
        out.encodeLong(ENTRY_PERIOD_START);
        out.encodeLong(ENTRY_PERIOD_END);
        out.encodeInt(0);
        return out;
    }

    /** 272 0x1423cdce0: byte mode, FILETIME load time, the coupon rows (StyleCouponTable). */
    public static OutPacket styleCouponTable(FileTime loadedAt) {
        OutPacket out = new OutPacket(OutHeader.STYLE_COUPON_TABLE);
        out.encodeByte(STYLE_COUPON_TABLE_FULL);
        out.encodeFT(loadedAt);
        StyleCouponTable.encode(out);
        return out;
    }

    /** EVENT_LIST_SET type that replaces every event type at once (client 0x140d88150). */
    private static final int EVENT_TYPE_ALL = 28;

    /**
     * 272 0x145f65270: int type (one type replaces that type's events, 28 all of them), int n, n x the event record
     * (client 0x1413a3a40: name, 9 ints, flag, int, pair list, int, pair list, nested list, 2 ints, description,
     * 2 strings, 2 pair lists; GMS fills only the name, ints, flag and description).
     */
    public static OutPacket eventList() {
        List<CashShopLists.Event> events = CashShopLists.events();
        OutPacket out = new OutPacket(OutHeader.EVENT_LIST_SET);
        out.encodeInt(events.stream().mapToInt(CashShopLists.Event::type).distinct().count() == 1
                ? events.get(0).type() : EVENT_TYPE_ALL);
        out.encodeInt(events.size());
        for (CashShopLists.Event e : events) {
            out.encodeString(e.name());
            for (int v : e.ints()) {
                out.encodeInt(v);
            }
            out.encodeByte(e.flag());
            out.encodeInt(0);
            out.encodeInt(0);
            out.encodeInt(0);
            out.encodeInt(0);
            out.encodeInt(0);
            out.encodeInt(0);
            out.encodeInt(0);
            out.encodeString(e.description());
            out.encodeString("");
            out.encodeString("");
            out.encodeInt(0);
            out.encodeInt(0);
        }
        return out;
    }

    /** 272 0x1423cd750: int mode, int result, int n popup notices (0x1e0 bytes each); none to show. */
    public static OutPacket popupNotices() {
        OutPacket out = new OutPacket(OutHeader.CASH_SHOP_POPUP_NOTICE);
        out.encodeInt(POPUP_MODE_NONE);
        out.encodeInt(POPUP_RESULT_OK);
        out.encodeInt(0);
        return out;
    }

    public static OutPacket beautyApplyMessage(String message) {
        // 2713 opens a URL in the OS browser; use the global in-game popup instead.
        return WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(message));
    }

    public static OutPacket beautyStatsChanged(int face, int hair) {
        // 0x14203b7a0 calls 0x145a6dee0 / 0x140783230 directly, NOT the normal STAT_CHANGED handler.
        // It reads only the 8-byte mask and selected stat values: no three-byte prefix or two-byte suffix.
        var packet = new OutPacket(OutHeader.CASH_SHOP_CHAR_STAT_CHANGED);
        packet.encodeLong(Stat.face.getVal() | Stat.hair.getVal());
        packet.encodeInt(face);
        packet.encodeInt(hair);
        return packet;
    }

    public static OutPacket beautyCatalog(BeautyCatalog catalog, boolean refresh) {
        var packet = new OutPacket(OutHeader.CASH_SHOP_BEAUTY_CATALOG_RESULT);
        packet.encodeByte(refresh);
        packet.encodeLong(catalog.version());
        var entries = catalog.entries();
        packet.encodeInt(entries.size());
        for (var entry : entries) entry.encode(packet);
        return packet;
    }

    public static OutPacket beautyData(BeautyCatalog catalog, int couponId) {
        var packet = new OutPacket(OutHeader.CASH_SHOP_BEAUTY_DATA_RESULT);
        packet.encodeInt(couponId);
        var entry = catalog.find(couponId);
        packet.encodeByte(entry != null);
        if (entry != null) entry.encode(packet);
        return packet;
    }

    /** v271 14205DD70: count followed by 8-byte highlight records. Inventory changes arrive separately. */
    public static OutPacket buyNormalDone() {
        var packet=new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);
        packet.encodeByte(CashItemType.Res_BuyNormal_Done.getVal());packet.encodeInt(0);return packet;
    }

    /** v271 14205DFB0: reason byte; reasons 31/32 also consume an int. */
    public static OutPacket buyNormalFailed(CashItemType reason) {
        var packet=new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);
        int code=switch(reason){case FailReason_NoRemainMeso->34;case FailReason_NoEmptyPos->26;case FailReason_PurchaseLimitOver->100;default->reason.getVal();};
        packet.encodeByte(CashItemType.Res_BuyNormal_Failed.getVal());packet.encodeByte(code);
        if(code==31 || code==32)packet.encodeInt(0);return packet;
    }

    public static OutPacket queryCashResult(Char chr) {
        User user = chr.getUser();
        Account account = chr.getAccount();

        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_QUERY_CASH_RESULT);

        // v271 (0x142058710): NX (one balance: Prepaid + Credit, both spendable), Maple Points, Reward Points;
        // a negative value makes the client ignore the whole packet
        long nx = (long) Math.max(0, account.getNxPrepaid()) + Math.max(0, account.getNxCredit());
        outPacket.encodeInt((int) Math.min(Integer.MAX_VALUE, nx));
        outPacket.encodeInt(Math.max(0, user.getMaplePoints()));
        outPacket.encodeInt(RewardPointWallet.snapshot(chr).spendable());

        return outPacket;
    }

    public static OutPacket cashItemResBuyDone(CashItemInfo cashItemInfo, FileTime registerDate, CashItemInfo receiveBonus) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_Buy_Done.getVal());

        cashItemInfo.encode(outPacket);

        boolean hasRegisterDate = registerDate != null;
        outPacket.encodeInt(hasRegisterDate ? 1 : 0);
        if (hasRegisterDate) {
            outPacket.encodeFT(registerDate);
        }

        boolean hasReceiveBonus = receiveBonus != null;
        outPacket.encodeByte(hasReceiveBonus);
        if (receiveBonus != null) {
            receiveBonus.encode(outPacket);
        }

        return outPacket;
    }

    /**
     * Package done (sub-type 80, v271 0x14205a2c0): 1 count, the cash item records, 2 bonus Maple Points (0 shows the
     * plain notice), 4 (0: no register date), 1 (no bonus item).
     */
    public static OutPacket buyPackageDone(List<CashItemInfo> items) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);
        outPacket.encodeByte(CashItemType.Res_BuyPackage_Done.getVal());
        outPacket.encodeByte(items.size());
        for (CashItemInfo item : items) {
            item.encode(outPacket);
        }
        outPacket.encodeShort(0);
        outPacket.encodeInt(0);
        outPacket.encodeByte(false);
        return outPacket;
    }

    public static OutPacket error() {
        return message(CashItemType.FailReason_DBQueryFailed);
    }

    public static OutPacket resMoveLtoSDone(Item item) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_MoveLtoS_Done.getVal());

        outPacket.encodeByte(true); // bExclRequestSent
        outPacket.encodeShort(item.getBagIndex());
        item.encode(outPacket);

        int size = 0;
        outPacket.encodeInt(size);
        for (int i = 0; i < size; i++) {
            outPacket.encodeLong(0); // sn
        }

        boolean bool = false;
        outPacket.encodeByte(bool);
        if (bool) {
            new CashItemInfo().encode(outPacket); // bonus cash item
        }
        outPacket.encodeByte(false);

        return outPacket;
    }

    public static OutPacket resMoveStoLDone(CashItemInfo cii, Item extraMovedItem) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_MoveStoL_Done.getVal());

        boolean extraItem = extraMovedItem != null;
        outPacket.encodeByte(extraItem);
        if (extraItem) {
            outPacket.encodeLong(extraMovedItem.getId());
            outPacket.encodeInt(extraMovedItem.getItemId());
            outPacket.encodeInt(extraMovedItem.getBagIndex());
        }
        outPacket.encode(cii);
        // the v272.2 client reads one more byte here and ignores it (result 0x27 at 0x1423CB7EF)
        outPacket.encodeByte(0);

        return outPacket;
    }

    public static OutPacket loadLockerDone(Account account) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_LoadLocker_Done.getVal());

        // v265: trunk slots, character slots, int, then the locker list (no over-max part, no trailing shorts)
        Trunk trunk = account.getTrunk();
        List<CashItemInfo> locker = visibleLocker(trunk.getLocker());

        outPacket.encodeShort(trunk.getSlotCount());
        outPacket.encodeShort(account.getUser().getCharacterSlots());
        outPacket.encodeInt(0);
        outPacket.encodeShort(locker.size());
        for (CashItemInfo cii : locker) {
            cii.encode(outPacket);
        }

        return outPacket;
    }

    /**
     * modernms: the client gets at most cashShop.lockerLimit locker entries. Past that, upstream sent the oldest ones, so a
     * box stack and the items just rolled from it dropped out of view. Keep box stacks, then the newest items; the
     * hidden (oldest) ones stay saved and come back into view as room is made. Locker order is kept.
     */
    private static List<CashItemInfo> visibleLocker(List<CashItemInfo> locker) {
        int max = GameConstants.lockerLimit();
        if (locker.size() <= max) {
            return locker;
        }
        boolean[] keep = new boolean[locker.size()];
        int kept = 0;
        for (int i = 0; i < locker.size() && kept < max; i++) {
            if (isBox(locker.get(i))) {
                keep[i] = true;
                kept++;
            }
        }
        for (int i = locker.size() - 1; i >= 0 && kept < max; i--) {
            if (!keep[i]) {
                keep[i] = true;
                kept++;
            }
        }
        List<CashItemInfo> visible = new java.util.ArrayList<>(max);
        for (int i = 0; i < locker.size(); i++) {
            if (keep[i]) {
                visible.add(locker.get(i));
            }
        }
        return visible;
    }

    private static boolean isBox(CashItemInfo cii) {
        Item item = cii.getItem();
        if (item == null) {
            return false;
        }
        int id = item.getItemId();
        return id == net.swordie.ms.constants.ItemConstants.SURPRISE_STYLE_BOX
                || net.swordie.ms.client.character.items.WonderPets.isWonderberry(id);
    }

    public static OutPacket rebateDone(CashItemInfo deletedItem) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_Rebate_Done.getVal());
        outPacket.encodeLong(deletedItem.getCashItemSN());

        // either extra deleted items or overflow items that are now seeable
        int size = 0;
        outPacket.encodeInt(size);
        for (int i = 0; i < size; i++) {
            outPacket.encodeLong(0); // liSN
        }

        return outPacket;
    }

    /**
     * Failure notice as Buy_Failed (15, 0x142059f50): unlocks the window and shows the reason's text. Sub-type 5 (the
     * old choice) shows the text and then sends the player out of the Cash Shop (empty 252), on v265 too.
     */
    public static OutPacket message(CashItemType failReason) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_Buy_Failed.getVal());
        outPacket.encodeByte(failReason.getVal());

        return outPacket;
    }

    /** v271 142061520: current client failure table, independent of legacy enum numbering. */
    public static OutPacket rewardPointPurchaseFailed(RewardPointShop.Result result) {
        var packet=new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);packet.encodeByte(CashItemType.Res_Buy_Failed.getVal());
        packet.encodeByte(switch(result){case INSUFFICIENT_POINTS->77;case LIMIT_REACHED->101;case NO_SPACE->63;case INVALID_OFFER->42;default->64;});return packet;
    }

    /** v265 coupon done (sub-type 16, client 0x141c639c0): 1 n, n x locker item, 4 Maple Points, 4 m, m x (4 item,
     *  4 count), 4 mesos. */
    public static OutPacket couponDone(List<CashItemInfo> lockerItems, int maplePoints, List<int[]> items, long mesos) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(16);
        outPacket.encodeByte(lockerItems.size());
        for (CashItemInfo cii : lockerItems) {
            cii.encode(outPacket);
        }
        outPacket.encodeInt(maplePoints);
        outPacket.encodeInt(items.size());
        for (int[] item : items) {
            outPacket.encodeInt(item[0]);
            outPacket.encodeInt(item[1]);
        }
        outPacket.encodeInt((int) Math.min(Integer.MAX_VALUE, mesos));

        return outPacket;
    }

    /** v265 coupon failed (sub-type 18): 1 reason (14 wrong number, 16 not now, 17 expired, 18 already used). */
    public static OutPacket couponFailed(int reason) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(18);
        outPacket.encodeByte(reason);

        return outPacket;
    }

    /** Gift done (sub-type 23, v271 0x14205c410): S recipient, 4 item, 4 count (v265: 2 count). */
    public static OutPacket giftDone(String recipient, int itemId, int count) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_Gift_Done.getVal());
        outPacket.encodeString(recipient);
        outPacket.encodeInt(itemId);
        outPacket.encodeInt(count);

        return outPacket;
    }

    /** Gift failed (sub-type 24, 0x14205c5a0): 1 reason (an int follows only for reasons 0x1f / 0x20; reasons below 3
     *  send the player out of the Cash Shop). */
    public static OutPacket giftFailed(CashItemType reason) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_Gift_Failed.getVal());
        outPacket.encodeByte(reason.getVal());

        return outPacket;
    }

    /** The answer to the v272 shop's limit request for every limited item it shows: none bought, as GMS answers. */
    public static OutPacket cashItemLimitList(int request, int type, List<Integer> sns) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_ITEM_LIMIT_LIST_RESULT);

        outPacket.encodeInt(request);
        outPacket.encodeInt(type);
        outPacket.encodeInt(sns.size());
        for (int sn : sns) {
            outPacket.encodeInt(sn);
            outPacket.encodeInt(0);
            outPacket.encodeFT(FileTime.MIN_TIME());
        }

        return outPacket;
    }

    public static OutPacket fullInventoryMsg() {
        return message(CashItemType.FailReason_ItemLockerIsFull);
    }

    /** How many of a limited item were bought in its limit period; the client shows its limit minus this. */
    public static OutPacket cashItemLimit(int sn, int type, int bought, FileTime resetAt) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_ITEM_LIMIT_RESULT);

        outPacket.encodeInt(sn);
        outPacket.encodeInt(type);
        outPacket.encodeInt(bought);
        outPacket.encodeFT(resetAt);

        return outPacket;
    }

    public static OutPacket extraInfoResult(int sn, int info) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(107);
        outPacket.encodeInt(sn);
        outPacket.encodeInt(info);

        return outPacket;
    }

    public static OutPacket unk3() {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeInt(0);

        return outPacket;
    }


    public static OutPacket unk6() {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_Unk6.getVal());
        int size = 0;
        outPacket.encodeShort(size);
        for (int i = 0; i < size; i++) {
            outPacket.encodeArr(new byte[70]); // unsure what this struct is
        }

        return outPacket;
    }

    public static OutPacket incSlotCountDone(int invType, int slotCount) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_IncSlotCount_Done.getVal());

        outPacket.encodeByte(invType);
        outPacket.encodeShort(slotCount);

        return outPacket;
    }

    public static OutPacket incSlotCountFailed(CashItemType failReason) {
        return message(failReason);
    }

    public static OutPacket incTrunkCountDone(Trunk trunk) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_IncTrunkCount_Done.getVal());
        outPacket.encodeShort(trunk.getSlotCount());

        return outPacket;
    }

    public static OutPacket incCharSlotCountDone(int newCharCount) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_IncCharSlotCount_Done.getVal());
        outPacket.encodeShort(newCharCount);

        return outPacket;
    }

    public static OutPacket incCharSlotCountFailed(CashItemType reason) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);

        outPacket.encodeByte(CashItemType.Res_IncCharSlotCount_Failed.getVal());
        outPacket.encodeByte(reason.getVal()); // the client reads one byte

        return outPacket;
    }

    public static final int WISH_LOAD_DONE = 8, WISH_SET_DONE = 12;

    /** v271 2703 sub-types 8 (load) / 12 (set done, unlocks the window): 12 commodity SNs (0 = empty slot). */
    public static OutPacket wishList(int type, int[] sns) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_CASH_ITEM_RESULT);
        outPacket.encodeByte(type);
        for (int i = 0; i < 12; i++) {
            outPacket.encodeInt(sns != null && i < sns.length ? sns[i] : 0);
        }
        return outPacket;
    }

    private static final int REQUEST_LOCK_ONLY = 4; // outside the sub-window modes 1-3
    // CASH_SHOP_SURPRISE_ITEM_RESULT sub types, 272 0x1423ad670 (271.5 0x14203f340 had 0xb8 / 0xb9)
    static final int SURPRISE_DONE = 0xc4, SURPRISE_FAILED = 0xc5;

    /** Releases the Cash Shop window's request lock (set by requests such as Use 1 / Use All) without other effects. */
    public static OutPacket releaseRequestLock() {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_REQUEST_LOCK_RESULT);
        outPacket.encodeByte(REQUEST_LOCK_ONLY);
        return outPacket;
    }

    /** One box opened through the old open request: updates the box stack and shows the reveal. */
    public static OutPacket surpriseItemOpened(CashItemInfo box, CashItemInfo got, int boxesLeft) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_SURPRISE_ITEM_RESULT);
        outPacket.encodeByte(SURPRISE_DONE);
        outPacket.encodeLong(box.getCashItemSN());
        outPacket.encodeInt(boxesLeft); // 0 drops the box from the locker
        outPacket.encodeInt(box.getItemId()); // matched only when the SN is -1
        outPacket.encode(got);
        outPacket.encodeInt(got.getItemId());
        outPacket.encodeByte(got.getQuantity());
        outPacket.encodeByte(0); // 0 = red text
        return outPacket;
    }

    /** @param reason BuyFailed_TooManyCashItems shows the too many Cash Items text, null the unknown error. */
    public static OutPacket surpriseItemFailed(CashItemType reason) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_SURPRISE_ITEM_RESULT);
        outPacket.encodeByte(SURPRISE_FAILED);
        outPacket.encodeByte(reason == null ? 0 : reason.getVal());
        return outPacket;
    }
}


