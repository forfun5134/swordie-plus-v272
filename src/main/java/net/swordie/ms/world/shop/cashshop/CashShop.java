package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.util.Util;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Created on 4/21/2018.
 */
public class CashShop {
    private static final long COMMODITY_PRICE = 0x4L;
    private static final long COMMODITY_ON_SALE = 0x400L;
    private static final long COMMODITY_TERM_START = 0x80000L;
    private static final long COMMODITY_TERM_END = 0x100000L;
    private static final long COMMODITY_GAME_WORLD = 0x1000000L;
    // 272 0x14067fa25: DecodeModifiedData sign-extends 0x80000000, so any flag >= bit 31 reads 1-byte mileageRate (+0xe0) before bit 33
    private static final long COMMODITY_MILEAGE_RATE_SIGN_BUG = 0xFFFF_FFFF_8000_0000L;
    // 272 0x14067fa41: CheckQuest (+0xe8) is bit 33 (4-byte int); bit 17 (0x20000L) is a 2-byte field at +0x58
    private static final long COMMODITY_CHECK_QUEST = 1L << 33;
    private static final int NO_CHECK_QUEST = 0;

    /** Server-side modified fields for a CS_COMMODITY entry carried in SET_CASH_SHOP. */
    public record CommodityOverride(int sn, Boolean onSale, Byte gameWorld, Integer price,
                                    LocalDateTime termStart, LocalDateTime termEnd, boolean clearCheckQuest) {

        public static CommodityOverride offSale(int sn) {
            return new CommodityOverride(sn, false, null, null, null, null, false);
        }

        public static CommodityOverride clearQuest(int sn) {
            return new CommodityOverride(sn, null, null, null, null, null, true);
        }

        public long mask() {
            long flags = 0L;
            if (price != null) {
                flags |= COMMODITY_PRICE;
            }
            if (onSale != null) {
                flags |= COMMODITY_ON_SALE;
            }
            if (termStart != null) {
                flags |= COMMODITY_TERM_START;
            }
            if (termEnd != null) {
                flags |= COMMODITY_TERM_END;
            }
            if (gameWorld != null) {
                flags |= COMMODITY_GAME_WORLD;
            }
            if (clearCheckQuest) {
                flags |= COMMODITY_CHECK_QUEST;
            }
            return flags;
        }

        private CommodityOverride merge(CommodityOverride extra) {
            return new CommodityOverride(
                    sn,
                    extra.onSale != null ? extra.onSale : onSale,
                    extra.gameWorld != null ? extra.gameWorld : gameWorld,
                    extra.price != null ? extra.price : price,
                    extra.termStart != null ? extra.termStart : termStart,
                    extra.termEnd != null ? extra.termEnd : termEnd,
                    clearCheckQuest || extra.clearCheckQuest);
        }
    }

    private Map<CashShopCategory, List<CashShopItem>> items;
    private List<CashShopCategory> categories;
    private List<Integer> saleItems;
    private boolean eventOn;
    private boolean lockerTransfer;
    private boolean refundAvailable;
    private boolean usingOTP;
    private boolean usingNewOTP;
    private boolean betaTest;
    /** The five flags GMS v272 opens the Cash Shop body with. */
    private static final boolean[] V272_FLAGS = {false, true, false, false, true};
    private final String BANNER_URL = "https://i.ytimg.com/vi/aXwf3CvmEC8/hqdefault.jpg";

    public CashShop() {
        items = new TreeMap<>(Comparator.comparingInt(CashShopCategory::getIdx));
        saleItems = new ArrayList<>();
    }

    public Map<CashShopCategory, List<CashShopItem>> getItems() {
        return items;
    }

    public List<Integer> getSaleItems() {
        return saleItems;
    }

    public void encodeSaleInfo(OutPacket outPacket) {
        short size = 0;
//        outPacket.encodeShort(getSaleItems().size());
//        for(int i = 0; i < size; i++) {
//            outPacket.encodeInt(cii.getItemID());
//            cii.encode(outPacket);
//            cii.encode(outPacket);
//            // TODO
//        }
//        size = 0;
//        outPacket.encodeShort(size);
//        for (int i = 0; i < size; i++) {
//            outPacket.encodeInt(5160013);
//            outPacket.encodeString("ayy");
//        }
        size = 1;
        outPacket.encodeInt(size); // int per size
        for (int i = 0; i < size; i++) {
            outPacket.encodeInt(0);
        }
//        size = 1;
//        outPacket.encodeShort(size);
//        for (int i = 0; i < size; i++) {
//            outPacket.encodeInt(0);
//            outPacket.encodeString("");
//        }
        size = 1;
        outPacket.encodeInt(size); // randomItemCount
        for (int i = 0; i < size; i++) {
            outPacket.encodeArr(new byte[20]);
//            int itemID = 0;
//            outPacket.encodeInt(itemID); // itemID
//            if(itemID / 1000 == 5533) {
//                outPacket.encodeInt(0);
//            }

        }
//        outPacket.encodeInt(5160013);


    }

    public void encodeMainBest(OutPacket outPacket) {
        int size = 0;
        outPacket.encodeShort(size); // was int in kmst?
        for (int i = 0; i < size; i++) {
            outPacket.encodeByte(1); // nClass
            outPacket.encodeInt(5160013); // nQuestID?; hardcode-ok
        }
    }

    public void encodeCustomizedPackage(OutPacket outPacket) {
        int size = 0;
        outPacket.encodeInt(size);
        for (int i = 0; i < size; i++) {
            outPacket.encodeByte(2); // nClass
            outPacket.encodeInt(5160013); // nQuestID?; hardcode-ok
        }
    }

    public void encodeSearchHelper(OutPacket outPacket) {
        int size = 0;
        outPacket.encodeInt(size);
        for (int i = 0; i < size; i++) {
//            outPacket.encodeString("ayy"); // sKeyword
//            outPacket.encodeString("lmao"); // sMsg
            outPacket.encodeArr(new byte[10]);
        }
    }

    /**
     * v271 SET_CASH_SHOP body after the CharacterData (CCashShop ctor 0x14202d6e0 and 0x14203e140): 1 1 1 1, 1;
     * 2 n, 2 n, 4 n (0x145a60c60); 4 n {1 4} (0x14203cf60); 4 n (0x142045320); 2 n {B8} (0x14203d0c0);
     * 2 flag (0x14203d2b0). v265's (4, Str, Str) block after 0x142045320 is gone. The first five bytes retain
     * the v265 values. Native world IDs use the client commodity world eligibility unchanged. The first list overrides
     * commodities (0x1406307F0: int SN, long flags, one field per flag); here it only takes offers off sale.
     */
    public void encodeV271(OutPacket outPacket, List<Integer> offSale) {
        encodeV271(outPacket, offSale, List.of());
    }

    /**
     * v272 0x14067f710 CS_COMMODITY::DecodeModifiedData field order: bit 2 Price, bit 10 OnSale, bit 19 termStart,
     * bit 20 termEnd, bit 24 gameWorld, 1-byte mileageRate on any flag &gt;= bit 31, bit 33 CheckQuest.
     */
    public void encodeV271(OutPacket outPacket, List<Integer> offSale, List<CommodityOverride> overrides) {
        for (boolean flag : V272_FLAGS) {
            outPacket.encodeByte(flag);
        }
        Map<Integer, CommodityOverride> bySn = new LinkedHashMap<>();
        if (offSale != null) {
            for (int sn : offSale) {
                bySn.put(sn, CommodityOverride.offSale(sn));
            }
        }
        if (overrides != null) {
            for (CommodityOverride o : overrides) {
                if (o != null && o.mask() != 0L) {
                    bySn.merge(o.sn(), o, CommodityOverride::merge);
                }
            }
        }
        List<CommodityOverride> entries = bySn.values().stream().filter(o -> o.mask() != 0L).toList();
        outPacket.encodeShort(entries.size());
        for (CommodityOverride entry : entries) {
            encodeModifiedCommodity(outPacket, entry);
        }
        outPacket.encodeShort(0);
        CashShopLists.encodePackages(outPacket);
        CashShopLists.encodeBest(outPacket);
        CashShopLists.encodeLimits(outPacket);
        outPacket.encodeShort(0);
        CashShopLists.encodeGoods(outPacket);
    }

    private static void encodeModifiedCommodity(OutPacket outPacket, CommodityOverride entry) {
        long flags = entry.mask();
        outPacket.encodeInt(entry.sn());
        outPacket.encodeLong(flags);
        if ((flags & COMMODITY_PRICE) != 0L) {
            outPacket.encodeInt(entry.price());
        }
        if ((flags & COMMODITY_ON_SALE) != 0L) {
            outPacket.encodeByte(entry.onSale());
        }
        if ((flags & COMMODITY_TERM_START) != 0L) {
            encodeTerm(outPacket, entry.termStart());
        }
        if ((flags & COMMODITY_TERM_END) != 0L) {
            encodeTerm(outPacket, entry.termEnd());
        }
        if ((flags & COMMODITY_GAME_WORLD) != 0L) {
            outPacket.encodeByte(entry.gameWorld());
        }
        if ((flags & COMMODITY_MILEAGE_RATE_SIGN_BUG) != 0L) {
            CommodityItem ci = EtcData.getCommodityItem(entry.sn());
            outPacket.encodeByte(ci == null ? 0 : (byte) ci.getMileageRate());
        }
        if ((flags & COMMODITY_CHECK_QUEST) != 0L) {
            outPacket.encodeInt(NO_CHECK_QUEST);
        }
    }

    private static void encodeTerm(OutPacket outPacket, LocalDateTime time) {
        outPacket.encodeShort(time.getYear());
        outPacket.encodeShort(time.getMonthValue());
        outPacket.encodeShort(time.getDayOfMonth());
        outPacket.encodeShort(time.getHour());
        outPacket.encodeShort(time.getMinute());
        outPacket.encodeShort(time.getSecond());
    }

    public void encode(OutPacket outPacket) {
//        outPacket.encodeArr(new byte[1 + 4 + 4 + 2 + 4 /*nox*/ + 1080 + 1 + 1 + 1 + 4 + 1 + 1 + 1 + 8 + 1 + 1 + 4 + 1 + 1 + /*extra*/2]);
        // CCashShop::LoadData
        outPacket.encodeByte(!isBetaTest());
        encodeSaleInfo(outPacket);
        encodeMainBest(outPacket);
        encodeCustomizedPackage(outPacket);
//        encodeSearchHelper(outPacket); // not in gms?
//        // buffer aBest, 3 inner loops (int (category) + int (gender) + int (sn))
        outPacket.encodeArr(new byte[1080]);
        short size = 0;
//        outPacket.encodeShort(size + 1);
//        for (int i = 0; i < size; i++) {
//            outPacket.encodeInt(0); // nSN
//            outPacket.encodeInt(0); // nStockState: CS_StockState IDA
//        }
//        outPacket.encodeShort(size);
//        for (int i = 0; i < size; i++) {
//            // CS_LIMITGOODS, size 116
//            outPacket.encodeInt(0);
//            for (int j = 0; j < 10; j++) {
//                outPacket.encodeInt(0); // nSN
//            }
//            outPacket.encodeInt(0); // CS_LimitGoodsState
//            outPacket.encodeInt(0); // nOriginCount
//            outPacket.encodeInt(0); // nRemainCount
//            outPacket.encodeInt(0); // dwConditionFlag
//            outPacket.encodeInt(0); // nDateStart
//            outPacket.encodeInt(0); // nDateEnd
//            outPacket.encodeInt(0); // nHourStart
//            outPacket.encodeInt(0); // nHourEnd
//            for (int j = 0; j < 7; j++) {
//                outPacket.encodeByte(0); // abWeek
//            }
//            outPacket.encodeByte(0); // nBackgrndType
//            outPacket.encodeString(""); // sNoticeMsg
//            outPacket.encodeInt(0); // nRepeatMin
//            // TODO Incomplete
//        }
        // END CCashShop::LoadData

        outPacket.encodeShort(0); // not in idb?
        // self
        outPacket.encodeByte(true);
        outPacket.encodeByte(true);
        outPacket.encodeByte(true);

        outPacket.encodeInt(0);

        outPacket.encodeByte(0);
        outPacket.encodeByte(0);
        outPacket.encodeByte(0);

        outPacket.encodeLong(0);


        outPacket.encodeByte(0);
        boolean someBool = false;
        outPacket.encodeByte(someBool);
        if(someBool) { // ^
            outPacket.encodeString("ayy");
        }
        outPacket.encodeInt(0);
        someBool = false;
        outPacket.encodeByte(someBool);
        if(someBool) { // ^
            outPacket.encodeLong(0);
        }
        outPacket.encodeByte(0);


        // kmst
//        outPacket.encodeByte(isEventOn());
//        outPacket.encodeByte(isLockerTransfer());
//        outPacket.encodeByte(isRefundAvailable());
//        outPacket.encodeByte(isUsingOTP());
//        outPacket.encodeByte(isUsingNewOTP());
    }

    public boolean isEventOn() {
        return eventOn;
    }

    public void setEventOn(boolean eventOn) {
        this.eventOn = eventOn;
    }

    public boolean isLockerTransfer() {
        return lockerTransfer;
    }

    public void setLockerTransfer(boolean lockerTransfer) {
        this.lockerTransfer = lockerTransfer;
    }

    public boolean isRefundAvailable() {
        return refundAvailable;
    }

    public void setRefundAvailable(boolean refundAvailable) {
        this.refundAvailable = refundAvailable;
    }

    public boolean isUsingOTP() {
        return usingOTP;
    }

    public void setUsingOTP(boolean usingOTP) {
        this.usingOTP = usingOTP;
    }

    public boolean isUsingNewOTP() {
        return usingNewOTP;
    }

    public void setUsingNewOTP(boolean usingNewOTP) {
        this.usingNewOTP = usingNewOTP;
    }

    public boolean isBetaTest() {
        return betaTest;
    }

    public void setBetaTest(boolean betaTest) {
        this.betaTest = betaTest;
    }

    public String getBannerUrl() {
        return BANNER_URL;
    }

    public List<CashShopCategory> getCategories() {
        return categories;
    }

    public CashShopCategory getCategoryByIdx(int idx) {
        return Util.findWithPred(getCategories(), csi -> csi.getIdx() == idx);
    }

    public void setCategories(List<CashShopCategory> categories) {
        this.categories = categories;
    }

    public void addItem(CashShopItem csi) {
        CashShopCategory csc = Util.findWithPred(getCategories(), cat -> cat.getName().equalsIgnoreCase(csi.getCategory()));
        csi.setCashShopCategory(csc);

        if (!getItems().containsKey(csc)) {
            getItems().put(csc, new ArrayList<>());
        }
        int newSize = getItems().size() + 1;
        int page = newSize / GameConstants.MAX_CS_ITEMS_PER_PAGE;
        csi.setSubCategory(4010000 + 10000 * page); // hardcode-ok
        csi.setParent(1000000 + 70000 + page * 100 + newSize % GameConstants.MAX_CS_ITEMS_PER_PAGE); // hardcode-ok
        getItems().get(csc).add(csi);
    }

    public List<CashShopItem> getItemsByCategoryIdx(int categoryIdx) {
        CashShopCategory csc = getCategoryByIdx(categoryIdx);
        return getItems().getOrDefault(csc, null);
    }

    public CashShopItem getItemByPosition(int itemPos) {
        for (Map.Entry<CashShopCategory, List<CashShopItem>> entry : getItems().entrySet()) {
            List<CashShopItem> items = entry.getValue();
            if (items.size() <= itemPos) {
                itemPos -= items.size();
            } else {
                return items.get(itemPos);
            }
        }
        return null;
    }
}
