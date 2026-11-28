package net.swordie.ms.world.shop;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.ItemGrade;
import net.swordie.ms.util.FileTime;

import javax.persistence.*;

/**
 * Created on 3/27/2018.
 */
@Entity
@Table(name = "shopitems")
public class NpcShopItem {
    @Id
    @GeneratedValue
    private long id;
    private int shopID;
    @Transient
    private Item item;
    private int itemID;
    private long price;
    private int tokenItemID;
    private int tokenPrice;
    private int pointQuestID;
    private int pointPrice;
    private int starCoin;
    private int questExID;
    private String questExKey;
    private int questExValue;
    private int itemPeriod;
    private int levelLimited;
    private int showLevMin;
    private int showLevMax;
    private int questID;
    @Convert(converter = FileTimeConverter.class)
    private FileTime sellStart;
    @Convert(converter = FileTimeConverter.class)
    private FileTime sellEnd;
    private int tabIndex;
    private boolean worldBlock;
    private int potentialGrade;
    private int buyLimit;
    @Transient
    private BuyLimitInfo buyLimitInfo;
    private int quantity;
    private long unitPrice;
    private int maxPerSlot;
    private int discountPerc;
    @Transient
    private boolean isQuest;
    private static final int DEFAULT_MAX_PER_SLOT = 1000;

    @Transient
    private boolean isBuyBack;

    public NpcShopItem() {
        sellStart = FileTime.fromType(FileTime.Type.ZERO_TIME);
        sellEnd = FileTime.fromType(FileTime.Type.MAX_TIME);
        maxPerSlot = DEFAULT_MAX_PER_SLOT;
    }

    /**
     * v271 shop item (0x140dd7b70 inside the dialog loop 0x143fb5a70): the v265 layout plus one int before the flag
     * byte, quantity and slot max as ints, and the per-item tail reduced to 1, 1, 1 has-item [item] (the v265 quest
     * byte, four ints and 32-byte block are gone).
     */
    public void encode(OutPacket outPacket, int index) {
        encode(outPacket, index, 0);
    }

    /** @param bought how many of this row the character already bought: the first int is the stock left to them */
    public void encode(OutPacket outPacket, int index, long bought) {
        int limit = getBuyLimit() == 0 ? -1 : getBuyLimit(); // -1 = infinite
        outPacket.encodeInt(stockLeft(bought));
        outPacket.encodeInt(index);
        outPacket.encodeInt(getItemID());
        outPacket.encodeInt(getTabIndex());
        outPacket.encodeInt(limit);
        outPacket.encodeInt(getItemPeriod()); // minutes, 0 = no time limit
        outPacket.encodeFT(FileTime.fromType(FileTime.Type.ZERO_TIME));
        outPacket.encodeInt(0);
        outPacket.encodeLong(getPrice());
        outPacket.encodeInt(getTokenItemID());
        outPacket.encodeInt(getTokenPrice());
        outPacket.encodeInt(getPointQuestID());
        outPacket.encodeInt(0);
        outPacket.encodeInt(getPointPrice());
        outPacket.encodeInt(0); // new in v271 (+0x5c)
        outPacket.encodeByte(false);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        if (getBuyLimitInfo() != null) {
            getBuyLimitInfo().encode(outPacket);
        } else {
            new BuyLimitInfo().encode(outPacket);
        }
        outPacket.encodeInt(getShowLevMin());
        outPacket.encodeShort(getShowLevMin());
        outPacket.encodeShort(getShowLevMax());
        outPacket.encodeByte(false); // disabled
        outPacket.encodeFT(getSellStart());
        outPacket.encodeFT(getSellEnd());
        outPacket.encodeInt(0); // > 0 hides the item
        outPacket.encodeShort(1);
        outPacket.encodeByte(isWorldBlock());
        outPacket.encodeInt(getQuestExID());
        outPacket.encodeString(getQuestExKey() == null ? "" : getQuestExKey());

        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeString("");

        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeString("");

        outPacket.encodeInt(getQuestExValue());
        outPacket.encodeInt(0);
        outPacket.encodeByte(0);
        outPacket.encodeString("");

        outPacket.encodeString("");

        if (ItemConstants.isRechargable(getItemID())) {
            outPacket.encodeDouble(RechargePrices.unitPrice(getItemID()));
        } else {
            outPacket.encodeInt(getQuantity());
        }
        outPacket.encodeInt(getMaxPerSlot());
        outPacket.encodeString("");
        outPacket.encodeInt(0);
        outPacket.encodeString("");
        outPacket.encodeInt(0);
        outPacket.encodeByte(0);

        outPacket.encodeByte(0); // > 0 moves every item to the Recommended tab
        outPacket.encodeByte(0);
        boolean hasItem = isBuyBack() && item != null;
        outPacket.encodeByte(hasItem);
        if (hasItem) {
            item.encode(outPacket);
        }
    }

    public int getItemID() {
        return itemID;
    }


    /**
     * Sets the item id of this item.
     * @param itemID The id of this item
     */
    public void setItemID(int itemID) {
        this.itemID = itemID;
    }

    public long getPrice() {
        return price;
    }

    /**
     * Sets the price of this item, in mesos. If both this and token price are set, the item will not be displayed.
     * @param price The price of this item
     */
    public void setPrice(long price) {
        this.price = price;
    }

    public int getTokenItemID() {
        return tokenItemID;
    }

    /**
     * Sets the token id. Token ids start with 431. Items that aren't tokens won't get their token displayed.
     * @param tokenItemID The id of the token
     */
    public void setTokenItemID(int tokenItemID) {
        this.tokenItemID = tokenItemID;
    }

    public int getTokenPrice() {
        return tokenPrice;
    }

    /**
     * Sets the token price of this item. If both this and mesos price are set, the item will not be displayed.
     * @param tokenPrice The token price of this item.
     */
    public void setTokenPrice(int tokenPrice) {
        this.tokenPrice = tokenPrice;
    }

    public int getPointQuestID() {
        return pointQuestID;
    }

    public void setPointQuestID(int pointQuestID) {
        this.pointQuestID = pointQuestID;
    }

    public int getPointPrice() {
        return pointPrice;
    }

    public void setPointPrice(int pointPrice) {
        this.pointPrice = pointPrice;
    }

    public int getStarCoin() {
        return starCoin;
    }

    public void setStarCoin(int starCoin) {
        this.starCoin = starCoin;
    }

    public int getQuestExID() {
        return questExID;
    }

    public void setQuestExID(int questExID) {
        this.questExID = questExID;
    }

    public String getQuestExKey() {
        return questExKey != null ? questExKey : "";
    }

    public void setQuestExKey(String questExKey) {
        this.questExKey = questExKey;
    }

    public int getQuestExValue() {
        return questExValue;
    }

    public void setQuestExValue(int questExValue) {
        this.questExValue = questExValue;
    }

    public int getItemPeriod() {
        return itemPeriod;
    }

    public void setItemPeriod(int itemPeriod) {
        this.itemPeriod = itemPeriod;
    }

    public int getLevelLimited() {
        return levelLimited;
    }

    public void setLevelLimited(int levelLimited) {
        this.levelLimited = levelLimited;
    }

    public int getShowLevMin() {
        return showLevMin;
    }

    public void setShowLevMin(int showLevMin) {
        this.showLevMin = showLevMin;
    }

    public int getShowLevMax() {
        return showLevMax;
    }

    public void setShowLevMax(int showLevMax) {
        this.showLevMax = showLevMax;
    }

    public int getQuestID() {
        return questID;
    }

    public void setQuestID(int questID) {
        this.questID = questID;
    }

    public FileTime getSellStart() {
        if (sellStart == null) {
            return FileTime.fromType(FileTime.Type.ZERO_TIME);
        }
        return sellStart;
    }

    public void setSellStart(FileTime sellStart) {
        this.sellStart = sellStart;
    }

    public FileTime getSellEnd() {
        if (sellStart == null) {
            return FileTime.fromType(FileTime.Type.MAX_TIME);
        }
        return sellEnd;
    }

    public void setSellEnd(FileTime sellEnd) {
        this.sellEnd = sellEnd;
    }

    public int getTabIndex() {
        return tabIndex;
    }

    /**
     * Sets the tab index of this item.
     * @param tabIndex the tab index of this item.
     */
    public void setTabIndex(int tabIndex) {
        this.tabIndex = tabIndex;
    }

    public boolean isWorldBlock() {
        return worldBlock;
    }

    /**
     * Sets whether or not this item should be displayed on this world.
     * @param worldBlock whether or not this item should be displayed on this world.
     */
    public void setWorldBlock(boolean worldBlock) {
        this.worldBlock = worldBlock;
    }

    public int getPotentialGrade() {
        return potentialGrade;
    }

    /**
     * Sets the potential grade of this item (see {@link ItemGrade}). Will do nothing if this item is not an equip.
     * @param potentialGrade The potential grade of this item
     */
    public void setPotentialGrade(int potentialGrade) {
        this.potentialGrade = potentialGrade;
    }

    public int getBuyLimit() {
        return buyLimit;
    }

    /** The stock the purchase answer reports: the listed stock less what was bought, -1 for a row listed without one. */
    public int stockAfterBuy(int quantity) {
        return stockLeft(quantity);
    }

    /** The stock left to a character who bought this many of the row, -1 for a row listed without one. */
    public int stockLeft(long bought) {
        return getBuyLimit() <= 0 ? -1 : (int) Math.max(0, getBuyLimit() - bought);
    }

    /**
     * Sets the buy limit of this item.
     * @param buyLimit The buy limit of this item.
     */
    public void setBuyLimit(int buyLimit) {
        this.buyLimit = buyLimit;
    }

    public BuyLimitInfo getBuyLimitInfo() {
        return buyLimitInfo;
    }

    public void setBuyLimitInfo(BuyLimitInfo buyLimitInfo) {
        this.buyLimitInfo = buyLimitInfo;
    }

    public int getQuantity() {
        return quantity;
    }

    /**
     * Sets the quantity this item should be given with.
     * @param quantity The quantity of this item
     */
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public long getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(long unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getMaxPerSlot() {
        // a row saved with 0 (Roro's Familiar shop) tells the client nothing can be bought: use the default slot size
        return maxPerSlot > 0 ? maxPerSlot : DEFAULT_MAX_PER_SLOT;
    }

    /**
     * Sets the maximum amount of items the user can buy of these at once.
     * @param maxPerSlot
     */
    public void setMaxPerSlot(int maxPerSlot) {
        this.maxPerSlot = maxPerSlot;
    }

    public Item getItem() {
        return item;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    public int getDiscountPerc() {
        return discountPerc;
    }

    /**
     * Sets the discount percentage of this item, from 0 to 100.
     * @param discountPerc The discount percentage of this item
     */
    public void setDiscountPerc(int discountPerc) {
        this.discountPerc = discountPerc;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public int getShopID() {
        return shopID;
    }

    public void setShopID(int shopID) {
        this.shopID = shopID;
    }

    public boolean isQuest() {
        return isQuest;
    }

    public void setQuest(boolean quest) {
        isQuest = quest;
    }

    public boolean isBuyBack() {
        return isBuyBack;
    }

    public void setBuyBack(boolean buyBack) {
        isBuyBack = buyBack;
    }
}
