package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.challenger.ChallengerPass.CashPurchaseOutcome;
import net.swordie.ms.client.character.challenger.ChallengerPass.CashPurchaseResult;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.loaders.containerclasses.PetInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.ItemDao;
import net.swordie.orm.dao.RewardPointWalletDao;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import static net.swordie.ms.client.character.EconomicTransaction.update;

/**
 * Heroic NX checkouts: the NX (NX Prepaid and NX Credit together), the Reward Point share when the player ticks
 * "RP (Partial)", the locker items with each offer's own duration (and a pet's own life) and the receipt commit in one
 * transaction, the way {@link RewardPointShop} does for Maple Rewards. A package gives every offer CashPackage.img lists
 * for it.
 */
public final class HeroicNxShop {
    private static final Logger log = LogManager.getLogger();
    private static final ItemDao ITEMS = new ItemDao();
    private static final RewardPointWalletDao WALLET = new RewardPointWalletDao();
    private static final EconomicTransaction TX = new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final int PERCENT = 100;
    private static final long DAY_MILLIS = 86_400_000L;

    public enum Result { PURCHASED, INVALID_OFFER, INSUFFICIENT_NX, INSUFFICIENT_POINTS, LIMIT_REACHED, NO_SPACE, RETRY }

    /** How the NX part is paid. */
    record NxSplit(int prepaid, int credit) {
    }

    private static final class Rejected extends RuntimeException {
        private final Result result;

        Rejected(Result result) {
            this.result = result;
        }
    }

    private HeroicNxShop() {
    }

    /**
     * The Reward Points that pay part of an offer when the player ticks "RP (Partial)": the offer's mileageRate share
     * of the price, all or nothing (the client greys the box out below it). 0 when the offer takes none.
     */
    public static int rewardPointShare(CommodityItem ci) {
        return ci == null || ci.getMileageRate() <= 0 ? 0 : (int) ((long) ci.getPrice() * ci.getMileageRate() / PERCENT);
    }

    /**
     * NX Prepaid first when the account's world has CASH_SHOP_PREFER_PREPAID on, else NX Credit first; the other
     * covers the rest.
     */
    static NxSplit split(Account account, int nx, boolean prepaidFirst) {
        int first = Math.min(nx, prepaidFirst ? account.getNxPrepaid() : account.getNxCredit());
        int second = nx - first;
        if (second > (prepaidFirst ? account.getNxCredit() : account.getNxPrepaid())) {
            return null;
        }
        return prepaidFirst ? new NxSplit(first, second) : new NxSplit(second, first);
    }

    /**
     * Offers only this checkout delivers as sold: a purchase limit, a Period or a pet's life. A gift or a Maple Points
     * buy would deliver them permanent and unlimited, so those routes refuse them.
     */
    public static boolean needsCheckout(CommodityItem ci) {
        return ci.getLimitMax() > 0 || ci.getPeriod() > 0 || ItemConstants.isPet(ci.getItemId());
    }

    public static Result buy(Char chr, CommodityItem ci, boolean useRewardPoints) {
        return buy(chr, ci, useRewardPoints, TX);
    }

    static Result buy(Char chr, CommodityItem ci, boolean useRewardPoints, EconomicTransaction transactions) {
        if (ci != null && ChallengerPass.isPassSn(ci.getSn())) {
            if (useRewardPoints || ChallengerPass.cashShopPrice(chr, ci) <= 0) {
                return Result.INVALID_OFFER;
            }
        }
        int points = useRewardPoints ? rewardPointShare(ci) : 0;
        if (useRewardPoints && points <= 0) {
            return Result.INVALID_OFFER;
        }
        return checkout(chr, ci, ci == null ? List.of() : List.of(ci), points, false, transactions);
    }

    /** A package: its price in NX for every offer CashPackage.img lists for its item. */
    public static Result buyPackage(Char chr, CommodityItem pack) {
        return buyPackage(chr, pack, TX);
    }

    static Result buyPackage(Char chr, CommodityItem pack, EconomicTransaction transactions) {
        if (pack == null || ChallengerPass.isPassSn(pack.getSn())) {
            return Result.INVALID_OFFER;
        }
        List<CommodityItem> contents = new ArrayList<>();
        for (int sn : EtcData.getCashPackage(pack.getItemId())) {
            CommodityItem content = EtcData.getCommodityItem(sn);
            if (content == null || ChallengerPass.isPassSn(content.getSn())) {
                log.warn("Package {} lists commodity {}, which is unavailable", pack.getSn(), sn);
                return Result.INVALID_OFFER;
            }
            contents.add(content);
        }
        return contents.isEmpty() ? Result.INVALID_OFFER : checkout(chr, pack, contents, 0, true, transactions);
    }

    /** How many of a limited offer this user bought, for the client's Can Buy count, or null for anything else. */
    public static OutPacket limitInfo(Char chr, int sn, int type) {
        if (!RewardPointWallet.heroic(chr) || chr.getUserId() <= 0) {
            return null;
        }
        if (ChallengerPass.isPassSn(sn)) {
            return ChallengerPass.limitInfo(chr, sn, type);
        }
        CommodityItem ci = EtcData.getCommodityItem(sn);
        if (ci == null || ci.getLimitMax() <= 0 || type != ci.getLimitType()) {
            return null;
        }
        try (var c = HikariCPDataSource.getConnection()) {
            int bought = (int) WALLET.scalar(c, "SELECT COUNT(*) FROM heroic_cash_purchases WHERE user_id=? "
                    + "AND commodity_sn=?", chr.getUserId(), sn);
            return CCashShop.cashItemLimit(sn, type, bought, FileTime.MAX_TIME());
        } catch (SQLException e) {
            log.error("Purchase limit of commodity {} for user {} could not be read", sn, chr.getUserId(), e);
            return null;
        }
    }

    private static Result mapPassOutcome(CashPurchaseOutcome outcome) {
        return outcome == CashPurchaseOutcome.ALREADY_BOUGHT ? Result.LIMIT_REACHED : Result.INVALID_OFFER;
    }

    private static Result checkout(Char chr, CommodityItem offer, List<CommodityItem> contents, int points,
                                   boolean isPackage, EconomicTransaction transactions) {
        CharacterMutation.LOCK.lock();
        try {
            Account account = chr.getAccount();
            boolean passSn = offer != null && ChallengerPass.isPassSn(offer.getSn());
            if (passSn && (isPackage || points != 0)) {
                return Result.INVALID_OFFER;
            }
            int effectivePrice = offer == null ? 0
                    : (passSn ? ChallengerPass.cashShopPrice(chr, offer) : offer.getPrice());
            if (!RewardPointWallet.heroic(chr) || account == null || chr.getUserId() <= 0 || offer == null
                    || effectivePrice <= 0 || contents.isEmpty()
                    || account.getWorldId() != chr.getWorld().getWorldId().getVal()) {
                return Result.INVALID_OFFER;
            }
            if (passSn) {
                CashPurchaseOutcome precheck = ChallengerPass.precheckCashShop(chr, offer.getSn());
                if (precheck != CashPurchaseOutcome.PURCHASED) {
                    return mapPassOutcome(precheck);
                }
            }
            // the buyer's world decides which NX is spent first; read once, before anything is charged
            boolean prepaidFirst = ServerFeatures.forAccount(account)
                    .on(ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID);
            CharacterMutation.requireMutable(chr);
            Trunk trunk = account.getTrunk();
            if (trunk == null || trunk.getId() <= 0) {
                return Result.RETRY;
            }
            NxSplit paid = split(account, effectivePrice - points, prepaidFirst);
            if (paid == null) {
                return Result.INSUFFICIENT_NX;
            }
            long now = ResetClock.millis();
            String request = UUID.randomUUID().toString();
            List<CashItemInfo> added = new ArrayList<>();
            for (CommodityItem content : contents) {
                CashItemInfo cii = content.toCashItemInfo(account, 1);
                Item item = cii.getItem();
                if (cii.getId() <= 0 || item == null) {
                    return Result.RETRY;
                }
                item.setCash(true);
                item.setCashItemSerialNumber(item.getId());
                item.setDateExpire(content.getPeriod() > 0
                        ? FileTime.fromEpochMillis(Math.addExact(now, content.getPeriod() * DAY_MILLIS))
                        : FileTime.MAX_TIME());
                if (item instanceof PetItem pet) {
                    PetInfo info = ItemData.getPetInfoByID(pet.getItemId());
                    if (info != null && info.getLife() > 0) {
                        pet.setDateDead(FileTime.fromEpochMillis(Math.addExact(now, info.getLife() * DAY_MILLIS)));
                    }
                }
                cii.setCharacterID(chr.getId());
                cii.setBuyCharacterID("");
                cii.setRefundable(false);
                added.add(cii);
            }
            int prepaidLeft = account.getNxPrepaid() - paid.prepaid();
            int creditLeft = account.getNxCredit() - paid.credit();
            CashPurchaseResult[] passResult = {null};
            var outcome = transactions.execute("rp:" + chr.getUserId(), request, c -> {
                var balance = RewardPointWallet.lockWallet(c, chr);
                if (WALLET.scalar(c, "SELECT COUNT(*) FROM accounts a JOIN trunks t ON t.id=a.trunkid WHERE a.id=? "
                        + "AND a.userid=? AND a.worldid=? AND t.id=? FOR UPDATE", account.getId(), chr.getUserId(),
                        account.getWorldId(), trunk.getId()) != 1) {
                    throw new Rejected(Result.INVALID_OFFER);
                }
                if (!passSn && offer.getLimitMax() > 0 && WALLET.scalar(c, "SELECT COUNT(*) FROM heroic_cash_purchases "
                        + "WHERE user_id=? AND commodity_sn=?", chr.getUserId(), offer.getSn()) >= offer.getLimitMax()) {
                    throw new Rejected(Result.LIMIT_REACHED);
                }
                if (points > 0 && balance.spendable() < points) {
                    throw new Rejected(Result.INSUFFICIENT_POINTS);
                }
                long slots = WALLET.scalar(c, "SELECT COUNT(*) FROM cashiteminfos WHERE trunkid=?", trunk.getId())
                        + trunk.getLocker().stream().filter(CashItemInfo::isInit).count();
                if (slots + added.size() > GameConstants.MAX_LOCKER_SIZE) {
                    throw new Rejected(Result.NO_SPACE);
                }
                if (passSn) {
                    CashPurchaseResult res = ChallengerPass.purchaseInCashShop(c, chr, offer.getSn(), now);
                    if (!res.ok()) {
                        throw new Rejected(mapPassOutcome(res.outcome()));
                    }
                    passResult[0] = res;
                }
                for (CashItemInfo cii : added) {
                    var query = ITEMS.snapshotForTransaction(cii.getItem());
                    if (query.isClean() || update(c, query.getQuery(), query.getArgs()) != 1) {
                        throw new SQLException("Heroic NX item insert failed");
                    }
                    if (update(c, "INSERT INTO cashiteminfos(id,accountID,characterID,commodityID,buyCharacterID,"
                            + "paybackRate,discount,orderNo,productNo,refundable,sourceFlag,storeBank,position,itemid,"
                            + "trunkid) VALUES(?,?,?,?,?,0,0,0,0,FALSE,0,FALSE,0,?,?)", cii.getId(), account.getId(),
                            chr.getId(), cii.getCommodityID(), "", cii.getItem().getId(), trunk.getId()) != 1) {
                        throw new SQLException("Heroic NX locker insert failed");
                    }
                }
                // the account object's balances are the current ones (the row above is locked and is this account)
                update(c, "UPDATE accounts SET nxPrepaid=?, nxCredit=? WHERE id=?", prepaidLeft, creditLeft,
                        account.getId());
                if (points > 0 && !RewardPointWallet.debit(c, chr, points)) {
                    throw new Rejected(Result.INSUFFICIENT_POINTS);
                }
                update(c, "INSERT INTO heroic_cash_purchases(request_id,user_id,world_id,character_id,commodity_sn,"
                        + "paid_nx_prepaid,paid_nx_credit,paid_points,purchased_at) VALUES(?,?,?,?,?,?,?,?,?)",
                        request, chr.getUserId(), account.getWorldId(), chr.getId(), offer.getSn(), paid.prepaid(),
                        paid.credit(), points, now);
                for (CashItemInfo cii : added) {
                    update(c, "INSERT INTO heroic_cash_purchase_items(item_id,request_id) VALUES(?,?)",
                            cii.getItem().getId(), request);
                }
            });
            if (outcome == EconomicTransaction.Outcome.UNKNOWN) {
                quarantine(chr);
                return Result.RETRY;
            }
            if (outcome != EconomicTransaction.Outcome.COMMITTED) {
                return Result.RETRY;
            }
            account.setNxPrepaid(prepaidLeft);
            account.setNxCredit(creditLeft);
            if (passSn && passResult[0] != null) {
                ChallengerPass.afterCashShopPurchase(chr, offer.getSn(), passResult[0].state());
            }
            for (CashItemInfo cii : added) {
                cii.getItem().setInit(false);
                cii.getItem().setLastSavedHash();
                cii.setInit(false);
                cii.setLastSavedHash();
                trunk.addCashItem(cii);
            }
            chr.write(isPackage ? CCashShop.buyPackageDone(added) : CCashShop.cashItemResBuyDone(added.get(0), null,
                    null));
            chr.write(CCashShop.queryCashResult(chr));
            receipt(chr, offer, contents, paid, points);
            return Result.PURCHASED;
        } catch (Rejected e) {
            return e.result;
        } catch (ArithmeticException e) {
            return Result.INVALID_OFFER;
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    /** The committed amounts, shown when the character is back in a field (the Cash Shop has no chat). */
    private static void receipt(Char chr, CommodityItem offer, List<CommodityItem> contents, NxSplit paid,
                                int points) {
        int nx = paid.prepaid() + paid.credit();
        if (nx > 0) {
            chr.chatMessageWhenInField(ChatType.GameDesc, String.format(Locale.ROOT, "You've spent NX: %,d.", nx));
        }
        if (points > 0) {
            chr.chatMessageWhenInField(ChatType.GameDesc,
                    String.format(Locale.ROOT, "You've spent Reward Points: %,d.", points));
        }
        for (CommodityItem content : contents) {
            String name = Objects.toString(StringData.getItemStringById(content.getItemId()),
                    "Item " + content.getItemId());
            chr.chatMessageWhenInField(ChatType.GameDesc, String.format(Locale.ROOT, "You've gained items: %s. (%d)",
                    name, Math.max(1, content.getCount())));
        }
        log.info("Character {} bought commodity {} for {} NX Prepaid, {} NX Credit and {} Reward Points", chr.getId(),
                offer.getSn(), paid.prepaid(), paid.credit(), points);
    }

    private static void quarantine(Char chr) {
        CharacterMutation.quarantine(chr);
        if (chr.getClient() != null) {
            chr.getClient().close();
        }
    }
}
