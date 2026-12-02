package net.swordie.ms.handlers;

import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.world.field.GenesisPass;
import net.swordie.ms.client.character.items.WonderPets;
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.AccountCash;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.BossMileage;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.HeroicUtilityShop;
import net.swordie.ms.client.character.HeroicNxShop;
import net.swordie.ms.client.character.RewardPointShop;
import net.swordie.ms.client.character.cashshop.IterativeBuyInfo;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.friend.FriendshipRingService;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.SSBConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.CashItemType;
import net.swordie.ms.enums.CashShopActionType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import net.swordie.ms.world.shop.cashshop.CashShop;
import net.swordie.ms.world.shop.cashshop.CashShop.CommodityOverride;
import net.swordie.ms.world.shop.cashshop.HeroicCatalog;
import net.swordie.ms.world.shop.cashshop.StyleBoxRates;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.function.IntPredicate;

/**
 * Created on 4/23/2018.
 */
public class CashShopHandler {
    private static final Logger log = LogManager.getLogger();
    /** payment method values the client sends (purchase dialog 0x142039a90) */
    private static final int PAY_NX_CREDIT = 1;
    private static final int PAY_MAPLE_POINTS = 2;
    private static final int PAY_NX_PREPAID = 0x20;
    private static final int PAY_REWARD_POINTS = 8;
    private static final int USE_REWARD_POINTS = 1;
    private static final int PACKAGE_REQUEST_SIZE = 13;
    /** v271 meso checkout request type; the legacy CashItemType names this value CashItemGachapon */
    private static final byte MESO_CHECKOUT_REQUEST = 0x40;
    private static final int PACKAGE_ITEM_DIVISOR = 1_000_000;
    private static final int PACKAGE_ITEM_PREFIX = 9;

    @Handler(op = InHeader.CASH_SHOP_QUERY_CASH_REQUEST)
    public static void handleCashShopQueryCashRequest(Client c, InPacket inPacket) {
        BossMileage.expire(c.getChr());
        c.write(CCashShop.queryCashResult(c.getChr()));
    }

    /** v265 coupon box (client 0x141c41220 / 0x142c6e0e0): 1 0, S code, 1 from another window. */
    @Handler(op = InHeader.CASH_SHOP_CHECK_COUPON_REQUEST)
    public static void handleCashShopCheckCouponRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (chr == null) {
            return;
        }
        inPacket.decodeByte();
        String code = inPacket.decodeString();
        net.swordie.ms.client.character.cashshop.CouponModule.useCoupon(chr, code);
    }

    /** v272: the shop asks for the limits of every limited item it shows at once: 4, 4 limit type, 4 n, n x 4 sn. */
    private static final byte LIMIT_LIST_REQUEST = 53;
    private static final int LIMIT_LIST_MAX = 1000;

    private static void handleLimitList(Client c, InPacket inPacket, Char chr) {
        int request = inPacket.decodeInt();
        int limitType = inPacket.decodeInt();
        int count = inPacket.decodeInt();
        if (count < 0 || count > LIMIT_LIST_MAX || inPacket.getUnreadAmount() < count * Integer.BYTES) {
            c.write(CCashShop.error());
            return;
        }
        List<Integer> sns = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            sns.add(inPacket.decodeInt());
        }
        c.write(CCashShop.cashItemLimitList(request, limitType, sns));
        boolean heroic = chr.getWorld().isReboot();
        for (int sn : sns) {
            OutPacket limit = heroic ? RewardPointShop.limitInfo(chr, sn, limitType) : null;
            if (limit == null) {
                limit = heroic ? HeroicNxShop.limitInfo(chr, sn, limitType)
                        : ChallengerPass.limitInfo(chr, sn, limitType);
            }
            if (limit != null) {
                c.write(limit);
            }
        }
    }

    @Handler(op = InHeader.CASH_SHOP_CASH_ITEM_REQUEST)
    public static void handleCashShopCashItemRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (chr == null || inPacket.getUnreadAmount() < 1) {
            c.write(CCashShop.error());
            return;
        }
        User user = chr.getUser();
        Account account = chr.getAccount();
        Trunk trunk = account.getTrunk();
        byte v272Type = inPacket.decodeByte();
        if (v272Type == LIMIT_LIST_REQUEST) {
            handleLimitList(c, inPacket, chr);
            return;
        }
        byte type = CashItemType.v271FromV272(v272Type);
        // v271 meso checkout (142035ca6 / 14203a2ef): 1 type, 4 commodity SN
        if (type == MESO_CHECKOUT_REQUEST && chr.getWorld().isReboot()) {
            handleBuyNormal(c, inPacket, chr);
            return;
        }
        CashItemType cit = CashItemType.getRequestTypeByVal(type);
        if (cit == null) {
            log.warn("Unknown cash shop cash item request {}", type);
            c.write(CCashShop.error());
            return;
        }

        if (cit == CashItemType.Req_IncTrunkCount || cit == CashItemType.Req_IncCharSlotCount
                || cit == CashItemType.Req_IncBuyCharCount) {
            String closed = ChallengerWorld.blocked(chr, ChallengerWorld.Content.SLOT_EXPANSION);
            if (closed != null) {
                c.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(closed)));
                c.write(CCashShop.error());
                return;
            }
        }
        switch (cit) {
            case Req_Buy -> handleBuy(c, inPacket, chr, user, account, trunk);
            case Req_BuyNormal -> {
                if (chr.getWorld().isReboot()) {
                    handleBuyNormal(c, inPacket, chr);
                } else {
                    c.write(CCashShop.error());
                }
            }
            case Req_Gift -> handleGift(c, inPacket, chr, user, account);
            case Req_FriendShip, Req_Couple -> handleRingPair(c, inPacket, chr, user, account, trunk, cit);
            case Req_MoveLtoS -> handleMoveLtoS(c, inPacket, chr, trunk);
            case Req_MoveStoL -> handleMoveStoL(c, inPacket, chr, trunk);
            case Req_SetWish -> handleSetWish(chr, inPacket);
            case Req_IncSlotCount -> handleIncSlotCount(c, inPacket, chr, user, account, trunk);
            case Req_IncTrunkCount -> handleIncTrunkCount(c, inPacket, user, account, trunk);
            case Req_IncCharSlotCount -> handleIncCharSlotCount(c, inPacket, user, account);
            case Req_IncBuyCharCount -> handleBuyCharCount(c, inPacket, user, account, chr);
            case Req_Rebate -> handleRebate(chr, inPacket, trunk);
            case Req_BuyPackage -> handleBuyPackage(c, inPacket, user, account, chr);
            case Req_GiftPackage -> refusePackage(c);
            case Req_UseLockerItems -> handleUseLockerItems(c, inPacket, chr, trunk);
            case Req_ExtraInfo -> {
                // the client asks for every item it shows (4 sn, 4 3); GMS answers only items with a sale period,
                // with Out 362 (4 sn, 4 3, 4 1, FT end). This shop has none, so no answer, as GMS for most items
                int sn = inPacket.decodeInt();
                if (inPacket.getUnreadAmount() >= Integer.BYTES) {
                    // Heroic's limited Maple Rewards offers and Challenger Passes: without an answer Can Buy shows 0
                    int limitType = inPacket.decodeInt();
                    OutPacket limit = null;
                    if (chr.getWorld().isReboot()) {
                        limit = RewardPointShop.limitInfo(chr, sn, limitType);
                        if (limit == null) {
                            limit = HeroicNxShop.limitInfo(chr, sn, limitType);
                        }
                    } else {
                        limit = ChallengerPass.limitInfo(chr, sn, limitType);
                    }
                    if (limit != null) {
                        c.write(limit);
                    }
                }
            }
            default -> {
                c.write(CCashShop.error());
                log.warn("Unhandled cash shop cash item request {}", cit);
                chr.dispose();
            }
        }
    }

    /** v271 meso checkout64 and legacy request38: one int commodity SN, one catalog pack paid with mesos. */
    static void handleBuyNormal(Client c, InPacket packet, Char chr) {
        if (packet.getUnreadAmount()!=4) {
            c.write(CCashShop.buyNormalFailed(CashItemType.FailReason_WrongCommoditySN));
        } else {
            var result=HeroicUtilityShop.buy(chr,packet.decodeInt(),1);
            if (result==HeroicUtilityShop.Result.PURCHASED) c.write(CCashShop.buyNormalDone());
            else c.write(CCashShop.buyNormalFailed(switch(result) {
                case INVALID_OFFER -> CashItemType.FailReason_WrongCommoditySN;
                case INSUFFICIENT_FUNDS -> CashItemType.FailReason_NoRemainMeso;
                case LIMIT_REACHED -> CashItemType.FailReason_PurchaseLimitOver;
                case NO_SPACE -> CashItemType.FailReason_NoEmptyPos;
                default -> CashItemType.FailReason_DBQueryFailed;
            }));
        }
        // the v272 client buys several Monster Park tickets one checkout at a time with Exit locked (0x1423A5660)
        // and sends the next one only on a balance result (0x1423C8460), so every checkout reply is followed by one
        c.write(CCashShop.queryCashResult(chr));
    }

    /**
     * A package (v271: 1 Maple Points, 4 payment, 4 SN, 4 how many offers it holds). Heroic worlds sell them for NX
     * (HeroicNxShop); elsewhere packages aren't sold and nothing is charged.
     */
    private static void handleBuyPackage(Client c, InPacket inPacket, User user, Account account, Char chr) {
        if (!chr.getWorld().isReboot() || inPacket.getUnreadAmount() != PACKAGE_REQUEST_SIZE) {
            refusePackage(c);
            return;
        }
        int mp = inPacket.decodeByte();
        int payment = inPacket.decodeInt();
        int sn = inPacket.decodeInt();
        int offers = inPacket.decodeInt();
        CommodityItem pack = EtcData.getCommodityItem(sn);
        if (mp != 0 || payment != PAY_NX_CREDIT && payment != PAY_NX_PREPAID || pack == null
                || offers != EtcData.getCashPackage(pack.getItemId()).length) {
            c.write(CCashShop.error());
            return;
        }
        if (!validCommodity(c, pack, id -> id / 1000000 == 9)) { // hardcode-ok
            return;
        }
        writeHeroicNxFailure(c, HeroicNxShop.buyPackage(chr, pack));
    }

    /** An offer only the Heroic NX checkout delivers as sold (HeroicNxShop.needsCheckout): nothing is charged. */
    private static void refuseOutsideCheckout(Client c, String why) {
        c.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(why)));
        c.write(CCashShop.error());
    }

    /** Packages aren't sold outside Heroic worlds, nor gifted: nothing is charged and the player is told. */
    private static void refusePackage(Client c) {
        c.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage("Packages aren't sold on this server. "
                + "Please buy the items one by one.")));
        c.write(CCashShop.error());
    }

    private static void handleBuyCharCount(Client c, InPacket inPacket, User user, Account account, Char chr) {
        var slotType = inPacket.decodeByte();
        var paymentMethod = inPacket.decodeInt();
        var commoditySn = inPacket.decodeInt();

        var comItem = EtcData.getCommodityItem(commoditySn);

        if (comItem == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }
        if (!validCommodity(c, comItem, id -> id / 10000 == 543)) {
            return;
        }

        var itemId = comItem.getItemId();
        var itemInfo = ItemData.getItemInfoByID(itemId);

        if (itemInfo == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }

        // the limit is checked before charging (the NX used to be taken anyway)
        if (user.getCharacterSlots() >= ServerConstants.MAX_CHARACTERS) {
            c.write(CCashShop.incCharSlotCountFailed(CashItemType.FailReason_LimitOverCharacter));
            return;
        }

        if (!applyCost(c, user, account, paymentMethod, comItem, 1)) return;

        user.setCharacterSlots(user.getCharacterSlots() + 1);

        c.write(CCashShop.incCharSlotCountDone(user.getCharacterSlots()));
    }

    private static void handleIncCharSlotCount(Client c, InPacket inPacket, User user, Account account) {
        var slotType = inPacket.decodeByte();
        var paymentMethod = inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeByte();
        var commoditySn = inPacket.decodeInt();

        var comItem = EtcData.getCommodityItem(commoditySn);

        if (comItem == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }
        if (!validCommodity(c, comItem, id -> id / 10000 == 543)) {
            return;
        }

        var itemId = comItem.getItemId();
        var itemInfo = ItemData.getItemInfoByID(itemId);

        if (itemInfo == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }

        if (user.getCharacterSlots() >= ServerConstants.MAX_CHARACTERS) {
            c.write(CCashShop.incCharSlotCountFailed(CashItemType.FailReason_LimitOverCharacter));
            return;
        }

        if (!applyCost(c, user, account, paymentMethod, comItem, 1)) return;

        // this used to charge and give nothing
        user.setCharacterSlots(user.getCharacterSlots() + 1);
        c.write(CCashShop.incCharSlotCountDone(user.getCharacterSlots()));
    }

    /**
     * Gift (client: S second password, 1 0, 4 commodity sn, S recipient, S message, 1). Only to a character online in
     * this world on another account; paid like a buy with NX.
     */
    private static void handleGift(Client c, InPacket inPacket, Char chr, User user, Account account) {
        inPacket.decodeString();
        inPacket.decodeByte();
        int commoditySn = inPacket.decodeInt();
        String name = inPacket.decodeString();
        inPacket.decodeString();

        CommodityItem comItem = EtcData.getCommodityItem(commoditySn);
        if (comItem == null) {
            c.write(CCashShop.error());
            return;
        }
        if (ChallengerPass.isPassSn(commoditySn)) {
            refuseOutsideCheckout(c, "Challenger Passes can't be sent as a gift.");
            return;
        }
        if (!validCommodity(c, comItem, id -> id / PACKAGE_ITEM_DIVISOR != PACKAGE_ITEM_PREFIX)) {
            return;
        }
        if (chr.getWorld().isReboot() && HeroicNxShop.needsCheckout(comItem)) {
            refuseOutsideCheckout(c, "This item can't be sent as a gift here.");
            return;
        }
        Char other = chr.getWorld() == null ? null : chr.getWorld().getCharByName(name);
        if (other == null || other.getAccount() == null) {
            c.write(CCashShop.giftFailed(CashItemType.FailReason_GiftUnknownRecipient));
            return;
        }
        if (other.getAccount().getId() == account.getId()) {
            c.write(CCashShop.giftFailed(CashItemType.FailReason_GiftSameAccount));
            return;
        }
        Trunk otherTrunk = other.getAccount().getTrunk();
        if (otherTrunk.isFullLocker()) {
            c.write(CCashShop.giftFailed(CashItemType.FailReason_GiftRecipientLockerFull));
            return;
        }
        if (!applyCost(c, user, account, 0x20, comItem, 1)) return;

        CashItemInfo cii = comItem.toCashItemInfo(other.getAccount(), 1);
        cii.setBuyCharacterID(chr.getName());
        otherTrunk.addCashItem(cii);
        log.info(String.format("Cash shop: %s gifted commodity %d (item %d) to %s.", chr.getName(), commoditySn,
                comItem.getItemId(), other.getName()));
        c.write(CCashShop.giftDone(other.getName(), comItem.getItemId(), cii.getQuantity()));
        c.write(CCashShop.queryCashResult(chr));
        if (other.isInCashShop()) {
            other.write(CCashShop.loadLockerDone(other.getAccount()));
        }
    }

    /**
     * A Friendship or Couple Ring bought for a friend (S second password, 1 flag, 4 payment, 4 sn, S partner,
     * S message): one ring in each locker, linked so both show the ring's effect. The partner must be online in the
     * same world, as for a gift. Off unless cashShop.friendshipRings / cashShop.coupleRings is on.
     * Contributed by sn00py (from the Discord).
     */
    private static void handleRingPair(Client c, InPacket inPacket, Char chr, User user, Account account, Trunk trunk,
                                       CashItemType request) {
        boolean couple = request == CashItemType.Req_Couple;
        if (!ServerSettings.getBoolean(couple ? "cashShop.coupleRings" : "cashShop.friendshipRings", false)) {
            c.write(CCashShop.error());
            log.warn("Unhandled cash shop cash item request {}", request);
            chr.dispose();
            return;
        }
        inPacket.decodeString();
        inPacket.decodeByte();
        int paymentMethod = inPacket.decodeInt();
        int commoditySn = inPacket.decodeInt();
        String name = inPacket.decodeString();
        inPacket.decodeString();

        CommodityItem comItem = EtcData.getCommodityItem(commoditySn);
        if (comItem == null) {
            c.write(CCashShop.error());
            return;
        }
        if (!validCommodity(c, comItem, id -> couple ? ItemConstants.isCoupleRing(id)
                : ItemConstants.isFriendshipRing(id))) {
            return;
        }
        Char partner = chr.getWorld() == null ? null : chr.getWorld().getCharByName(name);
        if (partner == null || partner.getAccount() == null) {
            c.write(CCashShop.giftFailed(CashItemType.FailReason_GiftUnknownRecipient));
            return;
        }
        if (partner.getAccount().getId() == account.getId()) {
            c.write(CCashShop.giftFailed(CashItemType.FailReason_GiftSameAccount));
            return;
        }
        Trunk partnerTrunk = partner.getAccount().getTrunk();
        if (partnerTrunk.isFullLocker()) {
            c.write(CCashShop.giftFailed(CashItemType.FailReason_GiftRecipientLockerFull));
            return;
        }
        if (trunk.isFullLocker()) {
            c.write(CCashShop.fullInventoryMsg());
            return;
        }
        if (!applyCost(c, user, account, paymentMethod, comItem, 1)) {
            return;
        }

        CashItemInfo own = comItem.toCashItemInfo(account, 1);
        CashItemInfo partners = comItem.toCashItemInfo(partner.getAccount(), 1);
        partners.setBuyCharacterID(chr.getName());
        trunk.addCashItem(own);
        partnerTrunk.addCashItem(partners);
        if (!FriendshipRingService.link(chr, own, partner, partners)) {
            chr.chatMessage("The rings were bought but couldn't be linked. Please tell a GM.");
        }
        log.info(String.format("Cash shop: %s bought ring pair %d (item %d) with %s.", chr.getName(), commoditySn,
                comItem.getItemId(), partner.getName()));
        c.write(CCashShop.cashItemResBuyDone(own, null, null));
        c.write(CCashShop.queryCashResult(chr));
        partner.chatMessage(String.format("%s sent you a %s Ring. It's in your Cash Shop inventory.", chr.getName(),
                couple ? "Couple" : "Friendship"));
        if (partner.isInCashShop()) {
            partner.write(CCashShop.loadLockerDone(partner.getAccount()));
        }
    }

    /**
     * @return how many bytes of a delete (rebate) request come before the item sn (its last 8), or -1 if too short.
     * Contributed by Dapsy (from the Discord).
     */
    static int rebateSnOffset(int length) {
        return length < 3 + 8 ? -1 : length - 8;
    }

    private static void handleRebate(Char chr, InPacket inPacket, Trunk trunk) {
        long itemSn;
        CashItemInfo cii;
        // v271 puts a short string before the sn (v265: 3 bytes, then the sn); the sn is always the last 8 bytes
        int before = rebateSnOffset(inPacket.getUnreadAmount());
        if (before < 0) {
            chr.write(CCashShop.error());
            return;
        }
        inPacket.decodeArr(before);

        itemSn = inPacket.decodeLong();
        cii = trunk.getLockerItemBySn(itemSn);

        if (cii == null) {
            // already gone on the server (the client hadn't caught up): resync the client instead of an error
            chr.write(CCashShop.loadLockerDone(chr.getAccount()));
            chr.write(CCashShop.releaseRequestLock());
            chr.write(CCashShop.queryCashResult(chr));
            return;
        }

        trunk.deleteCashItem(cii);
        chr.write(CCashShop.rebateDone(cii));
        // the v271 client didn't drop the item on rebateDone (its result code is v265's), so the item stayed
        // until the Cash Shop was re-entered; resend the locker like box opening does
        chr.write(CCashShop.loadLockerDone(chr.getAccount()));
        chr.write(CCashShop.releaseRequestLock());
        chr.write(CCashShop.queryCashResult(chr));
    }

    private static void handleIncTrunkCount(Client c, InPacket inPacket, User user, Account account, Trunk trunk) {
        var slotType = inPacket.decodeByte();
        var paymentMethod = inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeByte();
        var commoditySn = inPacket.decodeInt();

        var comItem = EtcData.getCommodityItem(commoditySn);

        if (comItem == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }
        if (!validCommodity(c, comItem, id -> id / 1000 == 9110)) {
            return;
        }

        var itemId = comItem.getItemId();
        var itemInfo = ItemData.getItemInfoByID(itemId);

        if (itemInfo == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }

        if (trunk.getSlotCount() >= GameConstants.MAX_TRUNK_SIZE) {
            // already at the maximum: don't take the NX for nothing
            c.write(CCashShop.error());
            return;
        }

        if (!applyCost(c, user, account, paymentMethod, comItem, 1)) return;

        int delta = itemInfo.getDelta();
        trunk.setSlotCount(Math.min(GameConstants.MAX_TRUNK_SIZE, trunk.getSlotCount() + delta));

        c.write(CCashShop.incTrunkCountDone(trunk));
        c.write(CCashShop.queryCashResult(c.getChr()));
    }

    private static void handleIncSlotCount(Client c, InPacket inPacket, Char chr, User user, Account account, Trunk trunk) {
        byte paymentMethod;
        int commoditySn;
        CommodityItem comItem;
        var slotType = inPacket.decodeByte();
        paymentMethod = inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeByte();
        commoditySn = inPacket.decodeInt();

        comItem = EtcData.getCommodityItem(commoditySn);

        if (comItem == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }
        if (!validCommodity(c, comItem, id -> id / 10000 == 911)) {
            return;
        }

        var itemId = comItem.getItemId();
        var itemInfo = ItemData.getItemInfoByID(itemId);

        if (itemInfo == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }

        int invTypeVal = (itemId / 1000) % 10;
        int delta = itemInfo.getDelta();
        int slots = 0;
        Map<InvType, Integer> toExpand = new HashMap<>();

        boolean expandTrunk = false;
        switch (invTypeVal) {
            case 0 -> {
                // storage: only expanded once paid (the slots used to be added before the cost check)
                if (trunk.getSlotCount() >= GameConstants.MAX_TRUNK_SIZE) {
                    c.write(CCashShop.error());
                    return;
                }
                expandTrunk = true;
            }
            case 6 -> {
                // "all tabs to the maximum"
                for (InvType t : new InvType[]{InvType.EQUIP, InvType.CONSUME, InvType.INSTALL, InvType.ETC}) {
                    toExpand.put(t, Inventory.MAX_SLOTS);
                }
                slots = Inventory.MAX_SLOTS;
            }
            default -> toExpand.put(InvType.getInvTypeByVal(invTypeVal), delta);
        }

        // inventories already at the maximum can't grow: refuse before charging (the NX/points used to be lost)
        if (!toExpand.isEmpty()) {
            boolean canExpand = false;
            for (var invType : toExpand.keySet()) {
                var inventory = invType == null ? null : chr.getInventoryByType(invType);
                if (inventory != null && inventory.getSlots() < Inventory.MAX_SLOTS) {
                    canExpand = true;
                }
            }
            if (!canExpand) {
                c.write(CCashShop.error());
                return;
            }
        }

        if (!applyCost(c, user, account, paymentMethod, comItem, 1)) return;

        if (expandTrunk) {
            trunk.addSlotCount(delta);
            slots = trunk.getSlotCount();
        }

        boolean showMessage = true;

        for (var entry : toExpand.entrySet()) {
            var invType = entry.getKey();
            var increaseCount = entry.getValue();
            var inventory = chr.getInventoryByType(invType);

            if (inventory.getSlots() == Inventory.MAX_SLOTS) {
                showMessage = false;
                continue;
            }

            inventory.increaseSlots(increaseCount);
            slots = inventory.getSlots();
        }

        if (showMessage) {
            c.write(CCashShop.incSlotCountDone(invTypeVal, slots));
        }
        c.write(CCashShop.queryCashResult(chr));
    }

    private static void handleMoveStoL(Client c, InPacket inPacket, Char chr, Trunk trunk) {
        var itemSn = inPacket.decodeLong();
        var transfer=RewardPointShop.transfer(chr,itemSn,false);
        if(transfer!=RewardPointShop.TransferResult.NOT_MANAGED){if(transfer!=RewardPointShop.TransferResult.TRANSFERRED)c.write(CCashShop.error());return;}
        var item = chr.getItemBySn(itemSn);

        if (item == null || trunk.isFullLocker()) {
            c.write(CCashShop.fullInventoryMsg());
            return;
        }

        if (!HeroicRules.allowsCashStorage(HeroicRules.type(chr), item)) {
            c.write(CCashShop.error());
            chr.dispose();
            return;
        }
        var quant = item.getQuantity();

        var cii = CashItemInfo.fromItem(chr, item);
        c.write(CCashShop.resMoveStoLDone(cii, null));
        chr.consumeItemFull(item, false, true);

        item.setQuantity(quant);
        item.setInventory(null);
        item.setTrunk(null);
        trunk.addCashItem(cii);
        c.write(CCashShop.queryCashResult(chr));
    }

    private static void handleMoveLtoS(Client c, InPacket inPacket, Char chr, Trunk trunk) {
        CashItemInfo cii;
        long itemSn = inPacket.decodeLong();
        var transfer=RewardPointShop.transfer(chr,itemSn,true);
        if(transfer!=RewardPointShop.TransferResult.NOT_MANAGED){if(transfer!=RewardPointShop.TransferResult.TRANSFERRED)c.write(CCashShop.error());return;}
        cii = trunk.getLockerItemBySn(itemSn);
        if (cii == null) {
            c.write(CCashShop.fullInventoryMsg());
            return;
        }
        Item item = cii.getItem();
        if (!HeroicRules.allowsCashStorage(HeroicRules.type(chr), item)) {
            c.write(CCashShop.error());
            chr.dispose();
            return;
        }

        if (!chr.canHold(item)) {
            c.write(CCashShop.fullInventoryMsg());
            return;
        }

        Inventory inv = chr.getInventoryByType(item.getInvType());
        Item stack = inv == null ? null : inv.getItemByItemIDAndStackable(item.getItemId());
        trunk.removeCashItem(cii);
        chr.addItemToInventory(item);
        // the client puts the result item into its slot: when the item went onto an existing stack, that's the stack
        boolean ownSlot = inv == null || inv.getItems().stream().anyMatch(i -> i == item);
        c.write(CCashShop.resMoveLtoSDone(ownSlot || stack == null ? item : stack));
    }

    /** A Heroic NX checkout, with the offer's Reward Point share when "RP (Partial)" is ticked (HeroicNxShop). */
    private static void handleHeroicNxBuy(Client c, Char chr, int sn, boolean useRewardPoints) {
        CommodityItem ci = EtcData.getCommodityItem(sn);
        if (ci != null && ChallengerPass.isPassSn(sn)) {
            if (useRewardPoints) {
                refuseOutsideCheckout(c, "Challenger Passes can only be bought with NX Cash.");
                return;
            }
            String passRefusal = ChallengerPass.cashShopRefusal(chr, sn);
            if (passRefusal != null) {
                refuseOutsideCheckout(c, passRefusal);
                return;
            }
        }
        if (!validCommodity(c, ci, id -> id / PACKAGE_ITEM_DIVISOR != PACKAGE_ITEM_PREFIX)) {
            return;
        }
        String genesisRefusal = GenesisPass.cashShopRefusal(chr, sn);
        if (genesisRefusal != null) {
            c.write(WvsContext.message(MessagePacket.systemMessage(genesisRefusal)));
            c.write(CCashShop.error());
            return;
        }
        var result = HeroicNxShop.buy(chr, ci, useRewardPoints);
        writeHeroicNxFailure(c, result);
    }

    private static void writeHeroicNxFailure(Client c, HeroicNxShop.Result result) {
        if (result != HeroicNxShop.Result.PURCHASED) {
            c.write(CCashShop.message(heroicNxFailReason(result)));
        }
    }

    static CashItemType heroicNxFailReason(HeroicNxShop.Result result) {
        return switch (result) {
            case INSUFFICIENT_NX -> CashItemType.FailReason_NoRemainCash;
            case INSUFFICIENT_POINTS -> CashItemType.BuyFailed_NotEnoughRewardPoints;
            case LIMIT_REACHED -> CashItemType.BuyFailed_PurchaseLimitExceeded;
            case NO_SPACE -> CashItemType.BuyFailed_TooManyCashItems;
            default -> CashItemType.FailReason_DBQueryFailed;
        };
    }

    private static void handleBuy(Client c, InPacket inPacket, Char chr, User user, Account account, Trunk trunk) {
        if (chr.getWorld().isReboot()) {
            // v271 14203A4F3: byte MP, int payment, two flags, int SN, int batch count.
            if (inPacket.getUnreadAmount()!=15) { c.write(CCashShop.error());return; }
            int mp=inPacket.decodeByte(),payment=inPacket.decodeInt(),flag=inPacket.decodeByte(),flag2=inPacket.decodeByte();
            int sn=inPacket.decodeInt(),batch=inPacket.decodeInt();
            boolean rewardPointItem=RewardPointShop.isRewardPointSerial(sn);
            // the 271.5 checkout of a Maple Rewards item sends NX credit with the use-Reward-Points flag
            boolean rewardPoints=rewardPointItem && (payment==PAY_REWARD_POINTS && flag==0
                    || payment==PAY_NX_CREDIT && flag==USE_REWARD_POINTS);
            boolean nx=payment==PAY_NX_CREDIT || payment==PAY_NX_PREPAID;
            // an ordinary offer checked out with "RP (Partial)" ticked: NX plus the offer's Reward Point share
            boolean mixed=!rewardPointItem && nx && flag==USE_REWARD_POINTS;
            if (mp!=(payment==PAY_MAPLE_POINTS?1:0) || flag!=0 && !rewardPoints && !mixed || flag2!=0 || batch<0
                    || batch>GameConstants.MAX_LOCKER_BATCH_SIZE) { c.write(CCashShop.error());return; }
            if (rewardPoints) {
                // Each request purchases one pack; batch count describes UI acknowledgments, not quantity.
                var result=RewardPointShop.buy(chr,sn,1);
                if (result!=RewardPointShop.Result.PURCHASED) c.write(CCashShop.rewardPointPurchaseFailed(result));
                return;
            }
            if (payment!=PAY_NX_CREDIT && payment!=PAY_MAPLE_POINTS && payment!=PAY_NX_PREPAID || rewardPointItem) { c.write(CCashShop.error());return; }
            if (nx) {
                handleHeroicNxBuy(c, chr, sn, mixed);
                return;
            }
            CommodityItem offer = EtcData.getCommodityItem(sn);
            if (offer != null && (HeroicNxShop.needsCheckout(offer) || ChallengerPass.isPassSn(sn))) {
                refuseOutsideCheckout(c, "Maple Points can't pay for this item here. Please buy it with NX.");
                return;
            }
            // Maple Points keep the ordinary path after validating all payment bytes.
            var bytes=java.nio.ByteBuffer.allocate(15).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                    .put((byte)mp).putInt(payment).put((byte)0).put((byte)0).putInt(sn).putInt(batch).array();
            inPacket=new InPacket(bytes);
        }
        // v271 (cart send 0x14203a0d0): 1 Maple Points, 4 payment, 1 use Reward Points, 1, 4 sn, 4 batch count
        int maplePointsFlag = inPacket.decodeByte();
        int paymentMethod = inPacket.decodeInt();
        boolean useRewardPoints = inPacket.decodeByte() != 0;
        inPacket.decodeByte();
        int commoditySn = inPacket.decodeInt();
        var totalBuyCount = inPacket.decodeInt();

        // save iterative buy info if we get a new batch (a count of 0 with no batch going is a single buy)
        if (totalBuyCount > 0 || chr.getIterativeBuyInfo() == null) {
            if (chr.getIterativeBuyInfo() != null) {
                chr.getIterativeBuyInfo().encodeItems(chr);
            }

            chr.setIterativeBuyInfo(new IterativeBuyInfo(Math.max(1, totalBuyCount)));
        }

        CommodityItem comItem = EtcData.getCommodityItem(commoditySn);

        if (comItem == null) {
            c.write(CCashShop.error());
            log.warn("Requested item could not be found.");
            return;
        }
        boolean passSn = ChallengerPass.isPassSn(commoditySn);
        if (passSn) {
            boolean nxCashOnly = maplePointsFlag == 0 && !useRewardPoints
                    && (paymentMethod == PAY_NX_CREDIT || paymentMethod == PAY_NX_PREPAID);
            if (!nxCashOnly) {
                refuseOutsideCheckout(c, "Challenger Passes can only be bought with NX Cash.");
                return;
            }
            String passRefusal = ChallengerPass.cashShopRefusal(chr, commoditySn);
            if (passRefusal != null) {
                refuseOutsideCheckout(c, passRefusal);
                return;
            }
        }
        if (!validCommodity(c, comItem, id -> id / PACKAGE_ITEM_DIVISOR != PACKAGE_ITEM_PREFIX)) {
            return;
        }
        String genesisRefusal = GenesisPass.cashShopRefusal(chr, commoditySn);
        if (genesisRefusal != null) {
            c.write(WvsContext.message(MessagePacket.systemMessage(genesisRefusal)));
            c.write(CCashShop.error());
            return;
        }

        CashItemInfo cii = comItem.toCashItemInfo(account, 1);
        var similarItem = trunk.getSimilarEndDateItem(cii);
        if (similarItem == null && trunk.isFullLocker()) {
            c.write(CCashShop.fullInventoryMsg());
            return;
        }

        if (passSn) {
            int unitPrice = ChallengerPass.cashShopPrice(chr, comItem);
            if (unitPrice <= 0) {
                c.write(CCashShop.error());
                return;
            }
            synchronized (account) {
                int prepaidBefore = account.getNxPrepaid();
                int creditBefore = account.getNxCredit();
                if (!applyCost(c, user, account, paymentMethod, unitPrice, comItem.getItemId(), 1, 0)) {
                    return;
                }
                AccountCash.Deduction spent = new AccountCash.Deduction(
                        prepaidBefore - account.getNxPrepaid(),
                        creditBefore - account.getNxCredit());
                String purchaseRefusal;
                try {
                    purchaseRefusal = ChallengerPass.purchaseCashPass(chr, commoditySn);
                } catch (RuntimeException e) {
                    AccountCash.refund(account, spent);
                    throw e;
                }
                if (purchaseRefusal != null) {
                    AccountCash.refund(account, spent);
                    refuseOutsideCheckout(c, purchaseRefusal);
                    return;
                }
            }
        } else if (!applyCostWithRewardPoints(c, chr, user, account, paymentMethod, comItem, useRewardPoints)) {
            return;
        }

        if (similarItem != null) {
            similarItem.addQuantity(cii.getQuantity());
            cii = similarItem;
        } else {
            trunk.addCashItem(cii);
        }

        var iterativeBuyInfo = chr.getIterativeBuyInfo();
        if (iterativeBuyInfo != null) {
            iterativeBuyInfo.addCashItemInfo(cii);

            // write packet only when our iterative buy info is done
            if (iterativeBuyInfo.isDone()) {
                iterativeBuyInfo.encodeItems(chr);
                chr.setIterativeBuyInfo(null);
            }
            chr.write(CCashShop.queryCashResult(chr));
        }
    }

    /**
     * Only commodities that are on sale (Etc.wz Commodity.img OnSale), cost something, and are the kind of item the
     * request is for can be bought: the client only offers those, but a crafted packet could name any SN (thousands
     * are off sale with price 0).
     */
    /** On sale in the client's data but not working here yet (plans/features/pulled-items.tsv) */
    private static final java.util.Set<Integer> PULLED_ITEMS = java.util.Set.of(
            ItemConstants.VIOLET_CUBE
    );

    private static boolean validCommodity(Client c, CommodityItem ci, IntPredicate itemIdOk) {
        if (ci != null && c.getChr() != null && ChallengerWorld.blocksCashItem(c.getChr(), ci.getItemId())) {
            c.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage("This item can't be bought in a Challenger World.")));
            c.write(CCashShop.error());
            return false;
        }
        if (ci != null && c.getWorld().isReboot() && c.getChr() != null && !HeroicCatalog.offered(c.getChr(), ci)) {
            log.warn("Cash shop: refused commodity {} for chr {}: the client doesn't offer it in this world now.",
                    ci.getSn(), c.getChr().getId());
            c.write(CCashShop.error());
            return false;
        }
        if (ci!=null && c.getWorld().isReboot() && RewardPointShop.isRewardPointSerial(ci.getSn())) {
            c.write(CCashShop.error());return false;
        }
        // A meso offer cannot be routed through NX, Maple Points, gifting or package purchase.
        if (ci != null && c.getWorld().isReboot() && HeroicUtilityShop.offer(ci.getSn()) != null) {
            c.write(CCashShop.error());return false;
        }
        if (ci != null && !HeroicRules.allowsNxPurchase(c.getWorld().getWorldType(),ci.getItemId())) {
            c.write(CCashShop.error());
            return false;
        }
        CommodityOverride passOverride = ci != null && c.getChr() != null
                ? ChallengerPass.cashShopOverride(c.getChr(), ci.getSn()) : null;
        boolean onSale = passOverride != null && passOverride.onSale() != null
                ? passOverride.onSale() : ci != null && ci.isOnSale();
        int effectivePrice = ci == null ? 0
                : (c.getChr() != null ? ChallengerPass.cashShopPrice(c.getChr(), ci) : ci.getPrice());
        if (ci == null || !onSale || effectivePrice <= 0 || !itemIdOk.test(ci.getItemId())
                || PULLED_ITEMS.contains(ci.getItemId())) {
            log.warn(String.format("Cash shop: refused commodity %s (item %d, on sale %b, price %d) for chr %s.",
                    ci == null ? "?" : String.valueOf(ci.getSn()), ci == null ? 0 : ci.getItemId(),
                    onSale, effectivePrice,
                    c.getChr() == null ? "?" : String.valueOf(c.getChr().getId())));
            c.write(CCashShop.error());
            return false;
        }
        return true;
    }

    /**
     * NX purchases with the client's Reward Points box ticked: the points pay up to the item's mileageRate percent
     * (the client offers NX when NX plus those points cover the price), NX the rest.
     */
    private static boolean applyCostWithRewardPoints(Client c, Char chr, User user, Account account, int paymentMethod,
                                                     CommodityItem comItem, boolean useRewardPoints) {
        boolean nx = paymentMethod == PAY_NX_CREDIT || paymentMethod == PAY_NX_PREPAID;
        BossMileage.expire(chr);
        int points = useRewardPoints && nx ? BossMileage.usable(chr, comItem, comItem.getPrice()) : 0;
        if (!BossMileage.spend(chr, points)) {
            c.write(CCashShop.message(CashItemType.FailReason_NoRemainCashMileage));
            return false;
        }
        if (!applyCost(c, user, account, paymentMethod, comItem, 1, points)) {
            BossMileage.refund(chr, points);
            return false;
        }
        if (points > 0) {
            log.info("Character {} paid {} Reward Points for commodity {}", chr.getId(), points, comItem.getSn());
        }
        return true;
    }

    private static boolean applyCost(Client c, User user, Account account, int paymentMethod, CommodityItem comItem, int quantity) {
        return applyCost(c, user, account, paymentMethod, comItem, quantity, 0);
    }

    private static boolean applyCost(Client c, User user, Account account, int paymentMethod, CommodityItem comItem,
                                     int quantity, int paidWithPoints) {
        return applyCost(c, user, account, paymentMethod, comItem.getPrice(), comItem.getItemId(), quantity,
                paidWithPoints);
    }

    private static boolean applyCost(Client c, User user, Account account, int paymentMethod, int unitPrice, int itemId,
                                     int quantity, int paidWithPoints) {
        if (!HeroicRules.allowsNxPurchase(c.getWorld().getWorldType(), itemId)) {
            c.write(CCashShop.error());
            return false;
        }
        long cost = unitPrice;
        cost *= quantity;
        cost -= paidWithPoints;

        if (cost > Integer.MAX_VALUE) {
            c.write(CCashShop.message(CashItemType.FailReason_NotEnoughMaplePoint));
            log.warn("Character does not have enough to pay for this item (Paying with " + paymentMethod + ")");
            return false;
        }

        boolean notEnoughMoney = true;
        // NX Credit and NX Prepaid are both "NX": whichever one the client has selected, spend NX Prepaid first
        // (that's what monsters drop) and only use NX Credit when Prepaid can't cover the item.
        if (ServerFeatures.forAccount(account)
                .on(ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID)
                && (paymentMethod == PAY_NX_CREDIT || paymentMethod == PAY_NX_PREPAID)) {
            if (account.getNxPrepaid() >= cost) {
                account.deductNXPrepaid((int) cost);
                return true;
            }
            if (account.getNxCredit() >= cost) {
                account.deductNXCredit((int) cost);
                return true;
            }
        }
        switch (paymentMethod) {
            case PAY_NX_CREDIT -> {
                // the v271 client shows one NX balance and checks out with NX Credit, so NX Prepaid covers the rest
                if (account.getNxCredit() >= cost) {
                    account.deductNXCredit((int) cost);
                    notEnoughMoney = false;
                } else if (account.getNxPrepaid() >= cost) {
                    account.deductNXPrepaid((int) cost);
                    notEnoughMoney = false;
                }
            }
            case PAY_MAPLE_POINTS -> {
                if (user.takeMaplePoints(cost)) {
                    notEnoughMoney = false;
                }
            }
            case PAY_NX_PREPAID -> {
                if (account.getNxPrepaid() >= cost) {
                    account.deductNXPrepaid((int) cost);
                    notEnoughMoney = false;
                }
            }
        }
        if (notEnoughMoney) {
            c.write(CCashShop.message(CashItemType.FailReason_NotEnoughMaplePoint));
            log.warn("Character does not have enough to pay for this item (Paying with " + paymentMethod + ")");
            return false;
        }
        return true;
    }

    @Handler(op = InHeader.CASH_SHOP_ACTION)
    public static void handleCashShopAction(Char chr, InPacket inPacket) {
        CashShop cashShop = Server.getInstance().getCashShop();
        byte type = inPacket.decodeByte();
        CashShopActionType csat = CashShopActionType.getByVal(type);
        if (csat == null) {
            log.warn("Unhandled cash shop cash action request {}", type);
            chr.write(CCashShop.error());
            return;
        }
        switch (csat) {
            case Req_OpenCategory -> {
                int categoryIdx = inPacket.decodeInt();
//                chr.write(CCashShop.openCategoryResult(cashShop, categoryIdx));
            }
            case Req_Favorite, Req_Leave -> {
            }
            default -> {
                chr.write(CCashShop.error());
                log.warn("Unhandled cash shop cash action request {}", csat);
                chr.dispose();
            }
        }
    }

    @Handler(op = InHeader.CASH_SHOP_TUTORIAL_DONE)
    public static void handleCashShopTutorialDone(Char chr, InPacket inPacket) {
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm.getOrCreateQuestById(QuestConstants.CASH_SHOP_TUTORIAL);
        quest.setProperty("c", 1);
        quest.setStatus(QuestStatus.Completed);
        qm.addQuest(quest);
    }

    public static final int WISH_QR = 89999961; // hidden record: the 12 wish-list SNs, comma separated

    public static int[] wishList(Char chr) {
        int[] sns = new int[12];
        String raw = chr.getQuestManager().getHiddenRecord(WISH_QR);
        if (raw != null && !raw.isEmpty()) {
            String[] parts = raw.split(",");
            for (int i = 0; i < parts.length && i < sns.length; i++) {
                try {
                    sns[i] = Integer.parseInt(parts[i].trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return sns;
    }

    /** v271 senders 0x1420385c0 / 0x142038980: 1 add (0) / remove (1), 4 sn, then the whole list (12 SNs). */
    private static void handleSetWish(Char chr, InPacket inPacket) {
        inPacket.decodeByte();
        inPacket.decodeInt();
        int[] sns = new int[12];
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sns.length && inPacket.getUnreadAmount() >= 4; i++) {
            int sn = inPacket.decodeInt();
            sns[i] = sn != 0 && EtcData.getCommodityItem(sn) != null ? sn : 0;
            sb.append(i == 0 ? "" : ",").append(sns[i]);
        }
        chr.getQuestManager().setHiddenRecord(WISH_QR, sb.toString());
        chr.write(CCashShop.wishList(CCashShop.WISH_SET_DONE, sns));
    }

    /** Not served (meaning unknown): the balance refresh clears the window's request lock. */
    @Handler(op = InHeader.CASH_SHOP_SN_TEXT_REQUEST)
    public static void handleCashShopSnTextRequest(Char chr, InPacket inPacket) {
        log.info("[Cash] request 1872 not served: {}", inPacket);
        chr.write(CCashShop.queryCashResult(chr));
    }

    @Handler(op = InHeader.CASH_SHOP_LOOK_REQUEST)
    public static void handleCashShopLookRequest(Char chr, InPacket inPacket) {
        log.info("[Cash] request 1874 not served: {}", inPacket);
        chr.write(CCashShop.queryCashResult(chr));
    }

    @Handler(op = InHeader.CASH_SHOP_SURPRISE_ITEM_OPEN)
    public static void handleCashShopSurpriseItemOpen(Char chr, InPacket inPacket) {
        var id = inPacket.decodeLong();

        var trunk = chr.getAccount().getTrunk();
        var item = trunk.getLockerItemBySn(id);

        boolean noRoom = opensInLocker(item) && item.getQuantity() > 1 && trunk.isFullLocker();
        CashItemInfo got = opensInLocker(item) && !noRoom ? rollSurpriseItem(chr, item) : null;
        if (got == null) {
            log.info("[Cash] {} could not open locker item {} ({}{})", chr.getName(), id,
                    item == null ? "not in the locker" : item.getItemId() + " x " + item.getQuantity(),
                    noRoom ? ", the locker is full" : "");
            chr.write(CCashShop.surpriseItemFailed(noRoom ? CashItemType.BuyFailed_TooManyCashItems : null));
            chr.write(CCashShop.releaseRequestLock());
            return;
        }
        int left = item.getQuantity() - 1;
        trunk.removeQuantity(item, 1);
        trunk.addCashItem(got);
        chr.write(CCashShop.surpriseItemOpened(item, got, left));
    }

    private static boolean opensInLocker(CashItemInfo box) {
        return box != null && box.getQuantity() > 0
                && (box.getItem().getDateExpire() == null || !box.getItem().getDateExpire().isExpired());
    }

    /** A new item from the box's pool (Surprise Style Box, Wonderberry), or null for other items or an empty pool. */
    private static CashItemInfo rollSurpriseItem(Char chr, CashItemInfo box) {
        if (WonderPets.isWonderberry(box.getItemId())) {
            int petId = WonderPets.rollWonderberryPet();
            return petId == 0 ? null : CashItemInfo.fromNewItem(chr, petId, 1);
        }
        if (StyleBoxRates.has(box.getItemId())) {
            int rewardId = StyleBoxRates.roll(box.getItemId());
            if (rewardId == 0 || ItemData.getItemDeepCopy(rewardId) == null) {
                log.warn("Style box {} rolled an item the data doesn't have: {}", box.getItemId(), rewardId);
                return null;
            }
            return tradableUntilUsed(CashItemInfo.fromNewItem(chr, rewardId, 1));
        }
        if (box.getItemId() != ItemConstants.SURPRISE_STYLE_BOX) {
            return null;
        }
        Set<DropInfo> dropInfos = SSBConstants.getCurrentSSBInfo();
        // ssb.noDuplicates (off by default, GMS rolls the whole pool) skips items the account already has in the Cash Inventory or the
        // character has (equipped, Equip or Cash tab); with everything owned it rolls the whole pool as before
        if (dropInfos != null && ServerSettings.getBoolean("ssb.noDuplicates", false)) {
            Set<Integer> owned = ownedItemIds(chr);
            Set<DropInfo> fresh = new HashSet<>();
            for (DropInfo di : dropInfos) {
                if (!owned.contains(di.getItemID())) {
                    fresh.add(di);
                }
            }
            if (!fresh.isEmpty()) {
                dropInfos = fresh;
            }
        }
        var drop = dropInfos == null ? null : Util.getRandomDropInfoByChance(dropInfos);
        return drop == null ? null : tradableUntilUsed(CashItemInfo.fromNewItem(chr, drop.getItemID(), 1));
    }

    /** Style box rewards come tradeable until used (worn), as on GMS. */
    private static CashItemInfo tradableUntilUsed(CashItemInfo cii) {
        if (cii.getItem() instanceof Equip equip) {
            equip.makeTradableUntilUsed();
        }
        return cii;
    }

    /** item ids the account's Cash Inventory or the character (equipped, Equip and Cash tabs) has. */
    private static Set<Integer> ownedItemIds(Char chr) {
        Set<Integer> owned = new HashSet<>();
        for (CashItemInfo cii : chr.getAccount().getTrunk().getLocker()) {
            if (cii.getItem() != null) {
                owned.add(cii.getItem().getItemId());
            }
        }
        for (Inventory inv : List.of(chr.getEquippedInventory(), chr.getEquipInventory(), chr.getCashInventory())) {
            for (Item item : inv.getItems()) {
                owned.add(item.getItemId());
            }
        }
        return owned;
    }

    /** Use 1 / Use All on a Cash Inventory box: opens up to the asked count from each locker stack. */
    private static void handleUseLockerItems(Client c, InPacket inPacket, Char chr, Trunk trunk) {
        boolean fromCashInventory = inPacket.decodeByte() != 0;
        int boxId = inPacket.decodeInt();
        int n = inPacket.decodeInt();
        var mode = fromCashInventory ? WvsContext.GachaponWindowMode.CASH_INVENTORY
                : WvsContext.GachaponWindowMode.CASH_SHOP;
        List<CashItemInfo> got = new ArrayList<>();
        boolean noRoom = false;
        for (int i = 0; i < n && inPacket.getUnreadAmount() >= 16; i++) {
            long sn = inPacket.decodeLong();
            inPacket.decodeInt();
            int count = inPacket.decodeInt();
            CashItemInfo box = trunk.getLockerItemBySn(sn);
            if (!opensInLocker(box) || count <= 0 || box.getItemId() != boxId) {
                continue;
            }
            int open = Math.min(count, box.getQuantity());
            int free = Math.max(0, GameConstants.MAX_LOCKER_SIZE - trunk.getLocker().size());
            if (open != box.getQuantity() || open > free + 1) {
                open = Math.min(open, free);
            }
            noRoom |= open == 0;
            List<CashItemInfo> rolled = new ArrayList<>();
            for (int j = 0; j < open; j++) {
                CashItemInfo item = rollSurpriseItem(chr, box);
                if (item == null) {
                    break;
                }
                rolled.add(item);
            }
            if (!rolled.isEmpty()) {
                if (rolled.size() > free && rolled.size() != box.getQuantity()) {
                    rolled.removeLast(); // a failed roll kept the stack's locker slot occupied
                }
                if (!rolled.isEmpty()) {
                    trunk.removeQuantity(box, rolled.size());
                    rolled.forEach(trunk::addCashItem);
                    got.addAll(rolled);
                }
            }
        }
        log.debug("[Cash] {} used {} x {} ({}): opened {}{}", chr.getName(), n, boxId, mode, got.size(),
                got.isEmpty() && noRoom ? ", the locker is full (" + trunk.getLocker().size() + ")" : "");
        // 272 0x14608b810: only this result closes the reveal window the click opened, also with no items
        c.write(CCashShop.loadLockerDone(chr.getAccount()));
        c.write(CCashShop.releaseRequestLock());
        c.write(WvsContext.cashGachaponResult(mode, boxId, got.stream().map(CashItemInfo::getItem).toList()));
        if (got.isEmpty() && noRoom) {
            c.write(CCashShop.message(CashItemType.BuyFailed_TooManyCashItems));
        }
    }

}


