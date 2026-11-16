package net.swordie.ms.loaders.containerclasses;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;

import java.time.LocalDateTime;
import java.util.Arrays;

public class CommodityItem {
    private static final int WHITE_TIGER = 5000012;
    private static final int WHITE_TIGER_2 = 5000101;

    private int sn;
    private int itemId;
    private int count;
    private int period;
    private int price;
    private int priority;
    private int originalPrice;
    private int mileageRate;
    private boolean credit;
    private boolean gift;
    private boolean point;
    private boolean prepaid;
    private boolean bonus;
    private boolean onSale;
    private int[] worlds = new int[0];
    private long saleStart;
    private long saleEnd;
    private int limitMax;
    private int limitType;

    public CashItemInfo toCashItemInfo(Account account, int quantity) {
        CashItemInfo cii = new CashItemInfo();

        cii.setAccountID(account.getId());

        var itemId = getItemId();
        if (getItemId() == WHITE_TIGER) {
            itemId = WHITE_TIGER_2; // white tiger has a wrong id in wz
        }

        Item item = ItemData.getItemDeepCopy(itemId);
        item.assignId();
        item.setQuantity((short) (getCount() == 0 ? 1 : getCount()));
        item.setQuantity(item.getQuantity() * quantity);
        cii.setItem(item);
        cii.setCommodityID(getSn());
        // everything bought in the cash shop is permanent on this server: the commodity's Period (days) is ignored
        // (the cash shop window still shows it, as it comes from the client's Etc.wz)
        item.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));

        return cii;
    }

    public void setSn(int sn) {
        this.sn = sn;
    }

    public int getSn() {
        return sn;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public int getItemId() {
        return itemId;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public int getCount() {
        return count;
    }

    public void setPeriod(int period) {
        this.period = period;
    }

    public int getPeriod() {
        return period;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public int getPrice() {
        return price;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public int getPriority() {
        return priority;
    }

    public void setOriginalPrice(int originalPrice) {
        this.originalPrice = originalPrice;
    }

    public int getOriginalPrice() {
        return originalPrice;
    }

    public void setMileageRate(int mileageRate) {
        this.mileageRate = mileageRate;
    }

    public int getMileageRate() {
        return mileageRate;
    }

    public void setCredit(boolean credit) {
        this.credit = credit;
    }

    public boolean isCredit() {
        return credit;
    }

    public void setGift(boolean gift) {
        this.gift = gift;
    }

    public boolean isGift() {
        return gift;
    }

    public void setPoint(boolean point) {
        this.point = point;
    }

    public boolean isPoint() {
        return point;
    }

    public void setPrepaid(boolean prepaid) {
        this.prepaid = prepaid;
    }

    public boolean isPrepaid() {
        return prepaid;
    }

    public void setBonus(boolean bonus) {
        this.bonus = bonus;
    }

    public boolean hasBonus() {
        return bonus;
    }

    public void setOnSale(boolean onSale) {
        this.onSale = onSale;
    }

    public boolean isOnSale() {
        return onSale;
    }

    public int[] getWorlds() {
        return worlds;
    }

    public void setWorlds(int[] worlds) {
        this.worlds = worlds;
    }

    public long getSaleStart() {
        return saleStart;
    }

    public void setSaleStart(long saleStart) {
        this.saleStart = saleStart;
    }

    public long getSaleEnd() {
        return saleEnd;
    }

    public void setSaleEnd(long saleEnd) {
        this.saleEnd = saleEnd;
    }

    /** LimitMax: how many a buyer may have of this offer, 0 for no limit. */
    public int getLimitMax() {
        return limitMax;
    }

    public void setLimitMax(int limitMax) {
        this.limitMax = limitMax;
    }

    /** Limit: the type the client sends when it asks how many were bought (Req_ExtraInfo). */
    public int getLimitType() {
        return limitType;
    }

    public void setLimitType(int limitType) {
        this.limitType = limitType;
    }

    /** Whether the client's data offers this row in the world at that time (gameWorld, termStart, termEnd). */
    public boolean isSoldIn(int worldId, long now) {
        return onSale && price > 0 && Arrays.stream(worlds).anyMatch(w -> w == worldId)
                && (saleStart == 0 || now >= saleStart) && (saleEnd == 0 || now < saleEnd);
    }
}
