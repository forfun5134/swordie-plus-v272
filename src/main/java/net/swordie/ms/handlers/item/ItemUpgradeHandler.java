package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.ZeroWeaponModule;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.handlers.social.module.GuildModule;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.HeroicRules.Enhancement;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.ZeroPool;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.ChaosScrollRolls;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.enums.ChatType.SystemNotice;
import static net.swordie.ms.enums.EquipBaseStat.*;
import static net.swordie.ms.enums.InvType.*;

public class ItemUpgradeHandler {
    private static final int BLACK_REBIRTH_FLAME = 2048753;
    private static final Set<Integer> LEGENDARY_POTENTIAL_SCROLLS_UP_TO_UNIQUE = Set.of(2644100, 2644101, 2644103);
    private static final int ADVANCED_EQUIP_ENHANCEMENT_SCROLL = 2049023;
    private static final int ADVANCED_EQUIP_ENHANCEMENT_SCROLL_2 = 2049300;
    private static final int EQUIPMENT_ENHANCEMENT_SCROLL = 2049301;
    private static final int ADVANCED_EQUIP_ENHANCEMENT_SCROLL_3 = 2049303;
    private static final int ADVANCED_EQUIP_ENHANCEMENT_SCROLL_4 = 2049306;
    private static final int EQUIPMENT_ENHANCEMENT_SCROLL_2 = 2049307;
    private static final int PURE_EQUIP_ENHANCEMENT_SCROLL = 2049323;
    private static final int ADVANCED_EQUIP_ENHANCEMENT_SCROLL_5 = 2049325;

    private static final Logger log = LogManager.getLogger();
    private static final int DEFAULT_SCROLL_SUCCESS = 100;
    /** 272 0x140988910 reads info/success with this default, and the Enhance window shows it. */
    private static final int CLIENT_DEFAULT_SUCCESS = 50;
    /** The scroll request carries the Enhance window's chances in hundredths of a percent. */
    private static final int CLIENT_RATE_SCALE = 100;
    /** A failed info/successRates scroll keeps the item until GMS shows what a failure does. */
    static final boolean SUCCESS_RATES_FAILURE_KEEPS_ITEM = true;
    /** A stamp's window (Item.wz info/path) says which slot it adds: the bonus potential's or the potential's. */
    private static final String BONUS_STAMP_WINDOW = "UI/UIWindow2.img/AdditionalPotentialStamp/";
    private static final String POTENTIAL_STAMP_WINDOW = "UI/UIWindow2.img/PotentialStamp";

    static boolean isBonusPotentialStamp(ItemInfo info) {
        return info != null && info.getPath() != null && info.getPath().startsWith(BONUS_STAMP_WINDOW);
    }

    static boolean isPotentialStamp(ItemInfo info) {
        return info != null && POTENTIAL_STAMP_WINDOW.equals(info.getPath());
    }


    /** Flames that show the before/after window (as in GMS): Black, Abyssal and Burning Rebirth Flames. */
    public static boolean isChoiceFlame(int flameId) {
        return isChoiceFlameName(StringData.getItemStringById(flameId));
    }

    static boolean isChoiceFlameName(String name) {
        if (name == null) {
            return false;
        }
        name = name.toLowerCase();
        return name.contains("black") || name.contains("abyssal") || name.contains("burning");
    }

    /** info/createType 7 and up (Black, Abyssal) roll the Eternal tiers; 6 (Powerful, Burning) the Powerful ones. */
    static boolean isEternalFlame(Map<ScrollStat, Integer> flameStats) {
        return flameStats.getOrDefault(ScrollStat.createType, 6) >= 7;
    }

    /** The flame's info/createType: the row of GMS's tier odds it rolls (6 when it has none). */
    static int flameCreateType(Map<ScrollStat, Integer> flameStats) {
        return flameStats.getOrDefault(ScrollStat.createType, Equip.FLAME_TYPE_POWERFUL);
    }

    @Handler(op = InHeader.USER_EX_ITEM_UPGRADE_ITEM_USE_REQUEST)
    public static void handleUserExItemUpgradeItemUseRequest(Client c, InPacket inPacket) {
        inPacket.decodeInt(); //tick
        int count = inPacket.decodeInt();
        short usePosition = 0;
        for (int i = 0; i < count && i < 100; i++) {
            short pos = inPacket.decodeShort();
            if (i == 0) {
                usePosition = pos;
            }
        }
        int flameId = inPacket.decodeInt();
        var eqpPosition = inPacket.decodeShort();
        inPacket.decodeByte(); // 1 = from the result window's retry
        int flameCount = inPacket.decodeByte();

        Char chr = c.getChr();
        if (flameId < 0) {
            Item eq = chr.getInventoryByType(eqpPosition < 0 ? EQUIPPED : EQUIP).getItemBySlot(eqpPosition);
            if (ItemRestrictions.refuse(chr, eq, ItemRestrictions.Operation.FLAME)) {
                chr.write(WvsContext.flameApplied());
                return;
            }
            mesoFlame(chr, eq instanceof Equip e ? e : null, flameId, flameCount);
            return;
        }
        Item flame = chr.getInventoryByType(InvType.CONSUME).getItemBySlot(usePosition);
        var invType = eqpPosition < 0 ? EQUIPPED : EQUIP;
        Item eqItem = chr.getInventoryByType(invType).getItemBySlot(eqpPosition);
        Equip equip = eqItem instanceof Equip e ? e : null;

        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.FLAME)) {
            chr.write(WvsContext.flameApplied());
            return;
        }
        if (flame == null || flame.getItemId() != flameId || equip == null || !ItemConstants.canEquipHaveFlame(equip)) {
            chr.chatMessage(SystemNotice, "Could not find flame or equip.");
            chr.write(WvsContext.flameApplied());
            chr.dispose();
            return;
        }

        if (!ItemConstants.isRebirthFlame(flame.getItemId())) {
            chr.chatMessage(SystemNotice, "This item is not a rebirth flame.");
            chr.write(WvsContext.flameApplied());
            chr.dispose();
            return;
        }

        ItemInfo flameInfo = ItemData.getItemInfoByID(flame.getItemId());
        if (flameInfo == null) {
            chr.write(WvsContext.flameApplied());
            chr.dispose();
            return;
        }
        Map<ScrollStat, Integer> vals = flameInfo.getScrollStats();
        if (vals.size() > 0) {
            int reqEquipLevelMax = vals.getOrDefault(ScrollStat.reqEquipLevelMax, 250);

            if (equip.getReqLevel() + equip.getiIncReq() > reqEquipLevelMax) {
                c.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage("Equipment level does not meet scroll requirements.")));
                chr.write(WvsContext.flameApplied());
                chr.dispose();
                return;
            }

            FeatureValues settings = ServerFeatures.forCharacter(chr);
            boolean success = GameConstants.rollScrollSuccess(vals.getOrDefault(ScrollStat.success, 100), settings);

            int flameType = flameCreateType(vals);
            if (success && isChoiceFlame(flame.getItemId())) {
                // the new stats wait on a copy until the player keeps them or the old ones
                Equip result = equip.deepCopy();
                result.randomizeFlameStats(flameType, settings);
                chr.setMemorialFlameInfo(new MemorialFlameInfo(equip, result, flame.getItemId()));
                chr.consumeItem(flame);
                chr.write(WvsContext.memorialFlameResult(equip, result, flameId, maxFlameTier(result)));
                chr.dispose();
                return;
            }
            if (success) {
                equip.randomizeFlameStats(flameType, settings); // Generate high stats if it's an eternal/RED flame only.
                applyFlame(chr, equip, equip);
            }

            c.write(FieldPacket.showItemUpgradeEffect(chr.getId(), success, false, flame.getItemId(), equip.getItemId(), false));
            equip.updateToChar(chr);
            chr.consumeItem(flame);
        }
        // the Enhance window waits for this after a flame without a choice (REBIRTH_FLAME_RESULT is gone)
        chr.write(WvsContext.flameApplied());
        chr.dispose();
    }

    /** Mesos per bonus-stat reset (client 0x14053f8a0: count x 3,000,000). */
    public static final long MESO_FLAME_COST = 3_000_000L;

    private static final Map<Stat, Integer> MESO_FLAME_TRAIT_EXP = Map.of(Stat.charismaEXP, 1, Stat.willEXP, 3, Stat.craftEXP, 5);

    /**
     * The flame a meso reset in the character's world rolls like (MESO_FLAME_ITEM); 0 = no meso reset. A Heroic-world
     * convenience on this Interactive server: setting enhance.heroic.mesoFlame. Explicit flame settings remain custom
     * in either world.
     */
    public static int mesoFlameItemId(Char chr) {
        if (!ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.HEROIC_MESO_FLAME)
                || !net.swordie.ms.ServerSettings.getBoolean("enhance.heroic.mesoFlame", true)) {
            return 0;
        }
        return net.swordie.ms.ServerSettings.getInt("enhance.mesoFlameItemId", BLACK_REBIRTH_FLAME);
    }

    public static long mesoFlameCost(Char chr) {
        return MESO_FLAME_COST;
    }

    /**
     * Bonus-stat reset for mesos (flame id = -MESO_FLAME_ITEM): rolls like that flame and opens the keep/replace
     * window; the window's retry sends the negative id again. The client sends count 1, or 3 for Reset x3 (client
     * 0x14120fa60): 3 results to pick from for 3x the mesos.
     */
    private static void mesoFlame(Char chr, Equip equip, int flameId, int count) {
        int itemId = -flameId;
        ItemInfo ii = ItemData.getItemInfoByID(itemId);
        if (itemId == 0 || itemId != mesoFlameItemId(chr) || ii == null || equip == null || !ItemConstants.canEquipHaveFlame(equip)
                || (count != 1 && count != 3)) {
            chr.write(WvsContext.flameApplied());
            chr.dispose();
            return;
        }
        Map<ScrollStat, Integer> vals = ii.getScrollStats();
        if (equip.getReqLevel() + equip.getiIncReq() > vals.getOrDefault(ScrollStat.reqEquipLevelMax, 250)) {
            chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage("Equipment level does not meet scroll requirements.")));
            chr.write(WvsContext.flameApplied());
            chr.dispose();
            return;
        }
        long cost = mesoFlameCost(chr) * count;
        if (chr.getMoney() < cost) {
            chr.chatMessage(SystemNotice, String.format("You need %,d mesos to reset the bonus stats.", cost));
            chr.write(WvsContext.flameApplied());
            chr.dispose();
            return;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        chr.deductMoney(cost, ProgressionLog.Sink.CUBES);
        Map<Stat, Integer> traitExp = new HashMap<>();
        MESO_FLAME_TRAIT_EXP.forEach((trait, exp) -> traitExp.put(trait, exp * count));
        chr.addTraitExp(traitExp);
        int flameType = flameCreateType(vals);
        java.util.List<Equip> results = new java.util.ArrayList<>();
        int tier = 0;
        for (int i = 0; i < count; i++) {
            Equip result = equip.deepCopy();
            result.randomizeFlameStats(flameType, settings);
            results.add(result);
            tier = Math.max(tier, maxFlameTier(result));
        }
        chr.setMemorialFlameInfo(new MemorialFlameInfo(equip, results, flameId));
        chr.write(WvsContext.memorialFlameResult(equip, results, flameId, tier));
        chr.dispose();
    }

    /** The highest line tier in a flame (exGradeOption: 3 decimal digits a line, the last one the tier). */
    private static int maxFlameTier(Equip equip) {
        int max = 0;
        for (long ex = equip.getExGradeOption(); ex > 0; ex /= 1000) {
            max = (int) Math.max(max, ex % 10);
        }
        return max;
    }

    /** Puts flame stats on an equip (and Zero's other weapon) and refreshes the stats it gives. */
    private static void applyFlame(Char chr, Equip equip, Equip from) {
        if (from != equip) {
            equip.copyFlameStatsFrom(from);
        }
        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())
                && chr.getEquippedInventory().getItems().contains(equip)) {
            int otherEquipPos = ZeroWeaponModule.otherWeaponSlot(equip.getBagIndex());
            Item other = chr.getEquippedInventory().getItemBySlot(otherEquipPos);
            if (other instanceof Equip otherEquip) {
                otherEquip.copyFlameStatsFrom(equip);
                otherEquip.updateToChar(chr);
                chr.write(ZeroPool.egoEquipComplete(true, true));
            }
        }
        equip.updateToChar(chr);
        if (chr.getEquippedInventory().getItems().contains(equip)) {
            chr.getEquippedInventory().recalcBaseStats(chr);
            chr.initBaseStats();
        }
    }

    /** The Black Rebirth Flame window's pick: a result index keeps the new stats, -1 keeps the old ones. */
    @Handler(op = InHeader.USER_MEMORIAL_EX_UPGRADE_ITEM_OPTION_REQUEST)
    public static void handleUserMemorialExUpgradeItemOptionRequest(Char chr, InPacket inPacket) {
        int pick = inPacket.decodeInt();
        MemorialFlameInfo mfi = chr.getMemorialFlameInfo();
        chr.setMemorialFlameInfo(null);
        if (mfi != null && mfi.getResult(pick) != null) {
            Equip equip = mfi.getEquip();
            boolean stillThere = chr.getEquippedInventory().getItems().contains(equip)
                    || chr.getEquipInventory().getItems().contains(equip);
            if (stillThere) {
                applyFlame(chr, equip, mfi.getResult(pick));
                chr.write(FieldPacket.showItemUpgradeEffect(chr.getId(), true, false, Math.abs(mfi.getFlameId()), equip.getItemId(), false));
            }
        }
        chr.write(WvsContext.memorialFlameClear());
        chr.dispose();
    }

    /** v265: int tick, int pick; a result index keeps the new potential, -1 keeps the old one. */
    @Handler(op = InHeader.USER_MEMORIAL_CUBE_OPTION_REQUEST)
    public static void handleUserMemorialCubeOptionRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        int pick = inPacket.decodeInt();
        applyMemorialCubePick(chr, pick);
    }

    /**
     * The cube before/after window's choice: pick = the AFTER card to keep (0..2), or -1 to keep BEFORE. Sent on
     * USER_MEMORIAL_CUBE_OPTION_REQUEST, or as the Enhance window's RPC call when the cube was used from there.
     *
     * @return false when there was no cube result waiting
     */
    public static boolean applyMemorialCubePick(Char chr, int pick) {
        MemorialCubeInfo mci = chr.getMemorialCubeInfo();
        chr.setMemorialCubeInfo(null);
        if (mci == null) {
            chr.dispose();
            return false;
        }
        Equip equip = mci.getEquip();
        boolean stillThere = chr.getEquippedInventory().getItems().contains(equip)
                || chr.getEquipInventory().getItems().contains(equip);
        int baseBefore = equip.getBaseGrade();
        int bonusBefore = equip.getBonusGrade();
        if (pick >= 0 && stillThere && mci.applyNewOptions(pick)) { // pick = index of the AFTER card (x3: 0..2)
            // keeping a higher grade starts the cube ceiling over
            if (equip.getBaseGrade() > baseBefore) {
                equip.setCubeCeiling(false, 0);
            }
            if (equip.getBonusGrade() > bonusBefore) {
                equip.setCubeCeiling(true, 0);
            }
            if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())
                    && chr.getEquippedInventory().getItems().contains(equip)) {
                int otherEquipPos = ZeroWeaponModule.otherWeaponSlot(equip.getBagIndex());
                if (chr.getEquippedInventory().getItemBySlot(otherEquipPos) instanceof Equip otherEquip) {
                    otherEquip.setOptions(new ArrayList<>(equip.getOptions()));
                    otherEquip.updateToChar(chr);
                }
            }
        }
        equip.updateToChar(chr);
        chr.write(WvsContext.memorialCubeClear());
        return true;
    }

    /** The Circulator window's pick: keep the new lines (1) or the old ones (0). */
    @Handler(op = InHeader.USER_MIRACLE_CIRCULATOR_OPTION_REQUEST)
    public static void handleUserMiracleCirculatorOptionRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        boolean keepNew = inPacket.decodeByte() == 1;
        inPacket.decodeInt(); // item
        int preset = inPacket.decodeByte();
        if (!chr.getPotentialMan().resolveCirculator(keepNew, preset)) {
            chr.dispose();
        }
    }

    @Handler(op = InHeader.GOLD_HAMMER_REQUEST)
    public static void handleGoldHammerRequest(Char chr, InPacket inPacket) {
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.HAMMER)) {
            chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Error, 1, 0));
            chr.dispose();
            return;
        }

        inPacket.decodeInt(); // tick
        int iPos = inPacket.decodeInt(); // hammer slot
        int hammerID = inPacket.decodeInt(); // hammer item id
        int eInvType = inPacket.decodeInt(); // use hammer? useless though
        int ePos = inPacket.decodeInt(); // equip slot

        InvType invType = InvType.getInvTypeByVal(eInvType);
        if (invType.equals(EQUIP) && ePos < 0) {
            invType = EQUIPPED;
        }

        Equip equip = (Equip) chr.getInventoryByType(invType).getItemBySlot((short) ePos);
        Item hammer = chr.getInventoryByType(CONSUME).getItemBySlot((short) iPos);
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Error, 1, 0));
            return;
        }
        short maxHammers = ItemConstants.MAX_HAMMER_SLOTS;

        if (ItemConstants.isRetiredGoldenHammer(hammerID)) {
            // retired in GMS v271: every equip already has the hammer slot; double-clicking it gives Spell Traces
            chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Error, 1, 0));
            chr.chatMessage("Golden Hammers are no longer used: every item already has that slot. Double-click the "
                    + "hammer to get Spell Traces for it.");
            return;
        }

        if (equip != null) {
            var defaultEquip = ItemData.getEquipInfoById(equip.getItemId());
            if (defaultEquip.isHasIUCMax()) {
                maxHammers = defaultEquip.getIucMax();
            }
        }

        if (equip == null || !ItemConstants.canEquipGoldHammer(equip) ||
                hammer == null || !ItemConstants.isGoldHammer(hammer) || hammerID != hammer.getItemId()) {
            chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Error, 1, 0));
            chr.getOffenseManager().addOffense(String.format("Character %d tried to use hammer (id %d) on an invalid equip (id %d)",
                    chr.getId(), hammer == null ? 0 : hammer.getItemId(), equip == null ? 0 : equip.getItemId()));
            return;
        }

        ItemInfo hammerInfo = ItemData.getItemInfoByID(hammer.getItemId());
        if (hammerInfo == null) {
            chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Error, 1, 0));
            return;
        }
        Map<ScrollStat, Integer> vals = hammerInfo.getScrollStats();

        if (vals.size() > 0) {
            if (equip.getIuc() >= maxHammers) {
                chr.getOffenseManager().addOffense(String.format("Character %d tried to use hammer (id %d) an invalid equip (id %d)",
                        chr.getId(), hammerID, equip.getItemId()));
                chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Error, 2, 0));
                return;
            }

            boolean success = GameConstants.rollScrollSuccess(vals.getOrDefault(ScrollStat.success, 100),
                    ServerFeatures.forCharacter(chr));

            if (success) {
                equip.addStat(iuc, 1); // +1 hammer used
                equip.addStat(tuc, 1); // +1 upgrades available
                equip.updateToChar(chr);

                if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
                    Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
                    otherEquip.copySecondaryStatsFrom(equip);
                    otherEquip.updateToChar(chr);

                    chr.write(ZeroPool.egoEquipComplete(true, true));
                }

                chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Success, 0, equip.getIuc()));
            } else {
                chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Fail, 1, equip.getIuc()));
            }

            chr.consumeItem(hammer.getItemId(), 1);
        }
    }

    @Handler(op = InHeader.GOLD_HAMMER_COMPLETE)
    public static void handleGoldHammerComplete(Char chr, InPacket inPacket) {
        int returnResult = inPacket.decodeInt();
        int result = inPacket.decodeInt();
        if (returnResult == GoldHammerResult.Success.getVal() || returnResult == GoldHammerResult.Fail.getVal()) {
            //I think its ok to just send back the result given.
            chr.write(WvsContext.goldHammerItemUpgradeResult(GoldHammerResult.Done, result, 0));
        } else {
            chr.getOffenseManager().addOffense(String.format("Character %d have invalid gold hammer complete returnResult %d",
                    chr.getId(), returnResult));
        }
    }

    @Handler(op = InHeader.USER_UPGRADE_ASSIST_ITEM_USE_REQUEST)
    public static void handleUserUpgradeAssistItemUseRequest(Client c, InPacket inPacket) {

        Char chr = c.getChr();
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.SLOT_SCROLL)) {
            chr.dispose();
            return;
        }
        inPacket.decodeInt(); //tick
        short uPos = inPacket.decodeShort(); //Use Position
        var invType = InvType.getInvTypeByVal(inPacket.decodeShort());
        short ePos = inPacket.decodeShort(); //Eqp Position
        byte bEnchantSkill = inPacket.decodeByte(); //no clue what this means exactly
//        short idk = inPacket.decodeShort(); //No clue what this is, stayed  00 00  throughout different tests
        Item scroll = chr.getInventoryByType(InvType.CONSUME).getItemBySlot(uPos);
        invType = ePos < 0 ? EQUIPPED : invType;
        Equip equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);
        if (scroll == null || equip == null) {
            chr.chatMessage(SystemNotice, "Could not find scroll or equip.");
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return;
        }
        int scrollID = scroll.getItemId();
        if (!ItemHandlerModule.applyAssistScroll(chr, scrollID, equip)) {
            chr.dispose();
            return;
        }
        c.write(FieldPacket.showItemUpgradeEffect(chr.getId(), true, false, scrollID, equip.getItemId(), false));

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
            otherEquip.copyAttributesFrom(equip);
            otherEquip.updateToChar(chr);

            chr.write(ZeroPool.egoEquipComplete(true, true));
        }

        equip.updateToChar(chr);
        chr.consumeItem(scroll);
    }

    @Handler(op = InHeader.USER_SET_CONVERSION_ITEM_USE_REQUEST)
    public static void handleUserSetConversionItemUseRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        int scrollSlot = inPacket.decodeInt();
        int scrollId = inPacket.decodeInt();
        int equipSlot = inPacket.decodeInt();
        inPacket.decodeByte();
        SetConversionScroll.use(chr, scrollSlot, scrollId, equipSlot);
    }

    @Handler(op = InHeader.USER_HYPER_UPGRADE_ITEM_USE_REQUEST)
    public static void handleUserHyperUpgradeItemUseRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        var usePos = inPacket.decodeShort();
        var equipPos = inPacket.decodeShort();

        var scroll = chr.getConsumeInventory().getItemBySlot(usePos);
        var equip = equipPos < 0
                ? chr.getEquippedInventory().getItemBySlot(Math.abs(equipPos))
                : chr.getEquipInventory().getItemBySlot(equipPos);

        if (scroll == null || !(equip instanceof Equip)) {
            chr.chatMessage("Could not find the scroll or the equip.");
            chr.dispose();
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return;
        }

        ItemInfo scrollInfo = ItemData.getItemInfoByID(scroll.getItemId());
        int forceStars = scrollInfo == null ? 0 : scrollInfo.getScrollStats().getOrDefault(ScrollStat.forceUpgrade, 0);
        if (forceStars > 0) {
            String why = forceUpgrade(chr, (Equip) equip, forceStars);
            if (why != null) {
                chr.chatMessage(SystemNotice, why);
            } else {
                chr.consumeItem(scroll);
            }
            chr.dispose();
            return;
        }

        boolean advanced = false;
        boolean safeguard = false;

        switch (scroll.getItemId()) {
            case EQUIPMENT_ENHANCEMENT_SCROLL: // Normal EE
            case EQUIPMENT_ENHANCEMENT_SCROLL_2:
                break;
            case ADVANCED_EQUIP_ENHANCEMENT_SCROLL: // AEE
            case ADVANCED_EQUIP_ENHANCEMENT_SCROLL_2:
            case ADVANCED_EQUIP_ENHANCEMENT_SCROLL_3:
            case ADVANCED_EQUIP_ENHANCEMENT_SCROLL_4:
            case PURE_EQUIP_ENHANCEMENT_SCROLL:
                advanced = true;
                break;
            case ADVANCED_EQUIP_ENHANCEMENT_SCROLL_5: // Noboom AEE
                advanced = true;
                safeguard = true;
                break;
            default:
                if (!ItemConstants.isEnhancementScroll(scroll.getItemId())) {
                    // only Equip Enhancement Scrolls
                    chr.dispose();
                    return;
                }
        }

        boolean success = ItemHandlerModule.enhanceItem(chr, (Equip) equip, advanced, safeguard);
        if (!success) {
            chr.dispose();
        } else {
            chr.consumeItem(scroll);
        }
    }

    /**
     * Star Force N-Star Enhancement (Item.wz info/forceUpgrade = N): sets the item to N stars, always succeeds, no
     * mesos. Only on items below N stars that can reach N; not on superior items (info/noSuperior), and like any
     * Star Force only once the upgrade slots are used up.
     * @return why it can't be used, or null when the stars were set
     */
    public static String forceUpgrade(Char chr, Equip equip, int stars) {
        if (!ItemConstants.isUpgradable(equip.getItemId()) || equip.hasSpecialAttribute(EquipSpecialAttribute.Vestige)
                || equip.getInfo() == null) {
            return "This item can't be enhanced.";
        }
        if (equip.getInfo().isSuperiorEqp()) {
            return "This scroll can't be used on superior equipment.";
        }
        if (equip.getBaseStat(tuc) != 0 && !chr.getWorld().isReboot()) {
            return "Use up the item's upgrade slots first.";
        }
        int max = GameConstants.getMaxStars(equip);
        if (max < stars) {
            return String.format("This item can only reach %d stars.", max);
        }
        if (equip.getChuc() >= stars) {
            return String.format("This item already has %d stars.", equip.getChuc());
        }
        equip.setChuc((short) stars);
        equip.setDropStreak(0);
        equip.updateToChar(chr);
        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            Equip other = ZeroWeaponModule.equipInOtherSlot(chr, equip.getBagIndex());
            if (other != null) {
                other.copyChucFrom(equip);
                other.updateToChar(chr);
            }
        }
        chr.chatMessage(String.format("Your item now has %d stars.", stars));
        return null;
    }

    @Handler(op = InHeader.USER_UPGRADE_ITEM_USE_REQUEST)
    public static void handleUserUpgradeItemUseRequest(Client c, InPacket inPacket) {
        try {
            useUpgradeScroll(c, inPacket);
        } catch (RuntimeException e) {
            // the client keeps its exclusive request until a reply comes, so a thrown handler freezes its UI
            log.error("Scroll use failed", e);
            c.getChr().dispose();
        }
    }

    private static void useUpgradeScroll(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.SLOT_SCROLL)) {
            chr.dispose();
            return;
        }
        inPacket.decodeInt(); //tick
        short uPos = inPacket.decodeShort(); //Use Position
        short second = inPacket.decodeShort(); // the reference server reads a count here (1)
        var invType = second == InvType.DEC.getVal() ? InvType.DEC : InvType.EQUIP;
        short ePos = inPacket.decodeShort(); //Eqp Position
        inPacket.decodeShort();
        byte bEnchantSkill = inPacket.decodeByte(); //no clue what this means exactly
        // 272 0x145f22df0: only a scroll used from the Enhance window sends the chances it showed
        int shownSuccess = -1, shownDestroy = -1;
        if (inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() != 0) {
            shownSuccess = inPacket.decodeInt();
            shownDestroy = inPacket.decodeInt();
        }

        Item scroll = chr.getInventoryByType(InvType.CONSUME).getItemBySlot(uPos);
        var ii = scroll == null ? null : ItemData.getItemInfoByID(scroll.getItemId());
        if (ii == null) {
            chr.chatMessage(SystemNotice, "Could not find the scroll.");
            chr.dispose();
            return;
        }
        int scrollID = scroll.getItemId();

        invType = ePos < 0 ? EQUIPPED : invType;
        Equip equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);

        if (equip == null || equip.hasSpecialAttribute(EquipSpecialAttribute.Vestige)) {
            chr.chatMessage(SystemNotice, "Could not find scroll or equip.");
            chr.dispose();
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return;
        }

        if (ItemConstants.isSymbol(equip.getItemId()) || !ii.canBeUsedOnItem(equip)) {
            chr.chatMessage("Invalid item to use this item on.");
            chr.dispose();
            return;
        }

        Map<ScrollStat, Integer> vals = ii.getScrollStats();
        if (vals.size() <= 0) {
            chr.chatMessage("Could not find scroll data.");
            chr.dispose();
            return;
        }
        boolean recover = vals.getOrDefault(ScrollStat.recover, 0) != 0;
        boolean reset = vals.getOrDefault(ScrollStat.reset, 0) + vals.getOrDefault(ScrollStat.perfectReset, 0) != 0;
        boolean petEquip = ItemConstants.isPetWear(equip.getItemId())
                && ItemData.getEquipDeepCopy(equip.getItemId(), false).getTuc() <= 0;
        if (equip.getBaseStat(tuc) <= 0 && (!recover && !reset) && !petEquip) {
            chr.chatMessage("This item cannot be scrolled.");
            chr.dispose();
            return;
        }
        boolean useTuc = !recover && !reset && !petEquip;
        // the guild's Enhancement Mastery / Item Salvation / Upgrade Salvation (regular scrolls, not Chaos scrolls)
        boolean guildBonus = useTuc && !vals.containsKey(ScrollStat.randStat);
        int successChance = scrollSuccessChance(chr, equip, ii, guildBonus);
        int curse = SUCCESS_RATES_FAILURE_KEEPS_ITEM && !ii.getSuccessRates().isEmpty()
                ? 0 : vals.getOrDefault(ScrollStat.cursed, 0);
        if (shownSuccess >= 0 && shownSuccess != successChance * CLIENT_RATE_SCALE) {
            log.info("[Scroll] {}: scroll {} on {} (upgrades {}) showed {}/{} in 10000, the server rolls {}%",
                    chr.getName(), scrollID, equip.getItemId(), equip.getCuc(), shownSuccess, shownDestroy,
                    successChance);
        }

        boolean success = GameConstants.rollScrollSuccess(successChance, ServerFeatures.forCharacter(chr));
        boolean boom = false;
        boolean shielded = false; // a Protection Scroll kept the item from being destroyed
        // Return Scroll: the stats from before a successful stat scroll, for the keep/return choice
        Equip returnBefore = success && !recover && !reset && equip.hasAttribute(EquipAttribute.ReturnScroll)
                ? equip.deepCopy() : null;
        if (success) {
            applyScrollSuccess(chr, equip, ePos, scrollID, vals, recover, reset, useTuc);
        } else {
            ScrollFailure failure = applyScrollFailure(chr, equip, curse, guildBonus, useTuc);
            boom = failure.boom();
            shielded = failure.shielded();
        }
        // Guardian Scroll: a failed scroll isn't used up
        boolean scrollKept = !success && !boom && equip.hasAttribute(EquipAttribute.ScrollProtection);
        equip.removeAttribute(EquipAttribute.ProtectionScroll);
        equip.removeAttribute(EquipAttribute.LuckyDay);
        equip.removeAttribute(EquipAttribute.ScrollProtection);
        if (useTuc) {
            equip.removeAttribute(EquipAttribute.UpgradeCountProtection);
        }
        if (!success) {
            equip.removeAttribute(EquipAttribute.ReturnScroll); // a failed scroll ends it too
        }
        c.write(FieldPacket.showItemUpgradeEffect(chr.getId(), success, false, scrollID, equip.getItemId(), boom));
        if (!boom) {
            equip.recalcEnchantmentStats();
            equip.updateToChar(chr);

            if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
                Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
                otherEquip.copySecondaryStatsFrom(equip);
                otherEquip.updateToChar(chr);
            }
            if (returnBefore != null) {
                ReturnScrollModule.offer(chr, equip, returnBefore, scrollID);
            }
        }
        // the Enhance window's Scroll tab stays locked until this (ignored when the scroll wasn't used from it);
        // sent while the scroll is still in its slot
        c.write(FieldPacket.showScrollUseResult(uPos, scrollID, success ? 1 : boom ? 2 : 0,
                shielded || scrollKept));
        if (scrollKept) {
            chr.chatMessage("The Guardian Scroll kept your scroll from being used up.");
            chr.dispose();
        } else {
            chr.consumeItem(scroll);
        }
    }

    /** The scroll's chance with the character's extra chance (Lucky Day included) and the guild's Enhancement Mastery. */
    private static int scrollSuccessChance(Char chr, Equip equip, ItemInfo scroll, boolean guildBonus) {
        return baseScrollChance(scroll)
                + chr.getAvatarData().getCharacterStat().getExtraScrollChance(equip)
                + (guildBonus ? GuildModule.skillValue(chr, GuildModule.ENHANCEMENT_MASTERY,
                SkillStat.itemUpgradeBonusR) : 0);
    }

    /**
     * The scroll's own chance as the Enhance window shows it, whatever the equip's upgrades: info/success, or for a
     * scroll with info/successRates and no success the client's default (the window doesn't use successRates).
     */
    public static int baseScrollChance(ItemInfo scroll) {
        int fallback = scroll.getSuccessRates().isEmpty() ? DEFAULT_SCROLL_SUCCESS : CLIENT_DEFAULT_SUCCESS;
        return scroll.getScrollStats().getOrDefault(ScrollStat.success, fallback);
    }

    private static void applyScrollSuccess(Char chr, Equip equip, short ePos, int scrollID,
                                           Map<ScrollStat, Integer> vals, boolean recover, boolean reset,
                                           boolean useTuc) {
        boolean chaos = vals.containsKey(ScrollStat.randStat);
        if (chaos) {
            boolean noNegative = vals.containsKey(ScrollStat.noNegative);
            boolean incredible = vals.containsKey(ScrollStat.incRandVol);
            for (EquipBaseStat ebs : ScrollStat.getRandStats()) {
                int cur = (int) equip.getBaseStat(ebs);
                if (cur == 0) {
                    continue;
                }
                equip.addStat(ebs, ChaosScrollRolls.roll(ebs, incredible, noNegative));
            }
        }
        if (recover) {
            Equip fullTucEquip = ItemData.getEquipDeepCopy(equip.getItemId(), false);
            int maxTuc = fullTucEquip.getTuc() + equip.getIuc();
            if (equip.getTuc() + equip.getCuc() >= maxTuc) {
                chr.chatMessage("This item has no open slots to recover.");
            } else {
                equip.addStat(tuc, 1);
            }
        } else if (reset) {
            equip.resetStats();

            if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
                Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
                otherEquip.resetStats();
            }

        } else {
            for (Map.Entry<ScrollStat, Integer> entry : vals.entrySet()) {
                ScrollStat ss = entry.getKey();
                int val = entry.getValue();
                if (ss.getEquipStat() != null) {
                    equip.addStat(ss.getEquipStat(), val);
                }
            }
            for (RangeScrolls.Range range : RangeScrolls.getRanges(scrollID)) {
                equip.addStat(range.stat(), RangeScrolls.roll(range, Util.random::nextInt));
            }
        }
        if (useTuc) {
            equip.addStat(tuc, -1);
            equip.addStat(cuc, 1);
        }

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            chr.write(ZeroPool.egoEquipComplete(true, true));
        }
    }

    /** What a failed scroll did: destroyed the item (boom), or would have but a Protection Scroll kept it. */
    private record ScrollFailure(boolean boom, boolean shielded) {
    }

    private static ScrollFailure applyScrollFailure(Char chr, Equip equip, int curse, boolean guildBonus,
                                                    boolean useTuc) {
        boolean boom = false;
        boolean shielded = false;
        if (curse > 0) {
            boom = Util.succeedProp(curse);
            if (boom && guildBonus && Util.succeedProp(GuildModule.skillValue(chr, GuildModule.ITEM_SALVATION,
                    SkillStat.itemCursedProtectR))) {
                boom = false;
                chr.chatMessage("The guild's Item Salvation kept your item from being destroyed.");
            }
            if (boom && !equip.hasAttribute(EquipAttribute.ProtectionScroll)) {
                chr.consumeItem(equip);
            } else {
                shielded = boom;
                boom = false;
            }
        }
        boolean tucSaved = guildBonus && !boom && Util.succeedProp(GuildModule.skillValue(chr,
                GuildModule.UPGRADE_SALVATION, SkillStat.itemTUCProtectR));
        if (tucSaved && !equip.hasAttribute(EquipAttribute.UpgradeCountProtection)) {
            chr.chatMessage("The guild's Upgrade Salvation kept your upgrade slot.");
        }
        if (useTuc && !tucSaved && !equip.hasAttribute(EquipAttribute.UpgradeCountProtection)) {
            equip.addStat(tuc, -1);
        }

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            chr.write(ZeroPool.egoEquipComplete(false, true));
        }
        return new ScrollFailure(boom, shielded);
    }

    /**
     * Potential scrolls by name: {1 = bonus potential, hidden grade given, highest hidden grade it accepts (0 = none),
     * third line chance}, or null (Potential Stamps are retired: their data only runs a script now).
     */
    static int[] potentialScrollInfo(int scrollId) {
        if (LEGENDARY_POTENTIAL_SCROLLS_UP_TO_UNIQUE.contains(scrollId)) {
            return new int[]{0, ItemGrade.HiddenLegendary.getVal(), ItemGrade.HiddenUnique.getVal(),
                    ItemConstants.getThirdLineChance()};
        }
        String name = net.swordie.ms.loaders.StringData.getItemStringById(scrollId);
        if (name == null || !name.contains("Potential Scroll")) {
            return null;
        }
        boolean bonus = name.contains("Bonus");
        int line = name.contains("Special") ? 100 : ItemConstants.getThirdLineChance();
        int b = bonus ? 1 : 0;
        if (name.contains("Legendary")) {
            return new int[]{b, ItemGrade.HiddenLegendary.getVal(), 2, line};
        } else if (name.contains("Unique")) {
            return new int[]{b, ItemGrade.HiddenUnique.getVal(), 2, line};
        } else if (name.contains("Epic")) {
            return new int[]{b, ItemGrade.HiddenEpic.getVal(), 1, line};
        }
        return new int[]{b, ItemGrade.HiddenRare.getVal(), 0, line};
    }

    /** 0 none, 1 rare .. 4 legendary, shown or hidden. */
    private static int currentHiddenGrade(Equip equip, boolean bonus) {
        int g = bonus ? equip.getBonusGrade() : equip.getBaseGrade();
        if (g >= ItemGrade.Rare.getVal() && g <= ItemGrade.Legendary.getVal()) {
            return g - ItemGrade.Rare.getVal() + 1;
        }
        int hidden = -equip.getOption(0, bonus);
        return hidden >= 1 && hidden <= 4 ? hidden : 0;
    }

    @Handler(op = InHeader.USER_ITEM_OPTION_UPGRADE_ITEM_USE_REQUEST)
    public static void handleUserItemOptionUpgradeItemUseRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        inPacket.decodeInt(); //tick
        short uPos = inPacket.decodeShort();
        short ePos = inPacket.decodeShort();
        byte bEnchantSkill = inPacket.decodeByte(); // bool or byte?
        Item scroll = chr.getInventoryByType(InvType.CONSUME).getItemBySlot(uPos);
        var invType = ePos < 0 ? EQUIPPED : EQUIP;
        Equip equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);
        if (scroll == null || equip == null) {
            chr.chatMessage(SystemNotice, "Could not find scroll or equip.");
            chr.dispose();
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return;
        }
        int scrollID = scroll.getItemId();
        ItemInfo scrollInfo = ItemData.getItemInfoByID(scrollID);
        if (!ItemConstants.canEquipHavePotential(equip) || scrollInfo == null || !scrollInfo.canBeUsedOnItem(equip)) {
            chr.chatMessage(SystemNotice, "This item's Potential cannot be set.");
            chr.dispose();
            return;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        int[] ps = potentialScrollInfo(scrollID);
        boolean bonusScroll = ps != null && ps[0] == 1;
        if (bonusScroll && !HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.BONUS_POTENTIAL)) {
            chr.dispose();
            return;
        }
        if (ps == null || currentHiddenGrade(equip, bonusScroll) > ps[2]
                || (bonusScroll && currentHiddenGrade(equip, false) == 0)) {
            chr.chatMessage(SystemNotice, "This scroll can't be used on that item.");
            chr.dispose();
            return;
        }
        Map<ScrollStat, Integer> vals = scrollInfo.getScrollStats();
        int chance = vals.getOrDefault(ScrollStat.success, 100);
        boolean success = GameConstants.rollScrollSuccess(chance, settings);
        if (success) {
            if (bonusScroll) {
                equip.setHiddenOptionBonus((short) ps[1], ps[3]);
            } else {
                equip.setHiddenOptionBase((short) ps[1], ps[3]);
            }
            equip.releaseOptions(bonusScroll, settings);

            if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
                Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
                otherEquip.copyItemOptionsFrom(equip);
                otherEquip.updateToChar(chr);

                chr.write(ZeroPool.egoEquipComplete(true, true));
            }
        }

        c.write(FieldPacket.showItemUpgradeEffect(chr.getId(), success, false, scrollID, equip.getItemId(), false));
        if (success && invType == EQUIPPED) {
            chr.getInventoryByType(invType).recalcBaseStats(chr);
        }
        equip.updateToChar(chr);
        chr.consumeItem(scroll);
        chr.write(net.swordie.ms.connection.packet.UserLocal.scrollResultNotice(success, scrollID, equip.getItemId()));
    }

    private static void refuseSlotExtendItem(Char chr, int itemId) {
        log.warn(String.format("Character %d used %d as a slot extend item, which is not a stamp for that slot.",
                chr.getId(), itemId));
        chr.chatMessage(SystemNotice, ItemHandler.ITEM_CANNOT_BE_USED);
        chr.dispose();
    }

    @Handler(op = InHeader.USER_ADDITIONAL_SLOT_EXTEND_ITEM_USE_REQUEST)
    public static void handleUserAdditionalSlotExtendItemUseRequest(Char chr, InPacket inPacket) {
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.BONUS_POTENTIAL)) {
            chr.dispose();
            return;
        }
        inPacket.decodeInt(); // tick
        short uPos = inPacket.decodeShort();
        short ePos = inPacket.decodeShort();
        Item item = chr.getConsumeInventory().getItemBySlot(uPos);
        var invType = ePos < 0 ? EQUIPPED : EQUIP;
        Item equipItem = chr.getInventoryByType(invType).getItemBySlot(ePos);

        if (item == null || equipItem == null) {
            chr.chatMessage("Could not find either the use item or the equip.");
            return;
        }

        int itemID = item.getItemId();
        Equip equip = (Equip) equipItem;
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return;
        }

        if (((Equip) equipItem).getOptionBonus(2) != 0) {
            chr.chatMessage("This item already has 3 bonus potentials.");
            chr.dispose();
            return;
        }
        ItemInfo scrollInfo = ItemData.getItemInfoByID(itemID);
        if (!isBonusPotentialStamp(scrollInfo)) {
            refuseSlotExtendItem(chr, itemID);
            return;
        }

        int successChance = scrollInfo.getScrollStats().getOrDefault(ScrollStat.success, 100);
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        boolean success = GameConstants.rollScrollSuccess(successChance, settings);
        if (success) {
            equip.setOption(2, equip.getRandomOption(true, 2, settings), true);
            equip.updateToChar(chr);

            if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
                Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
                otherEquip.copyItemOptionsFrom(equip);
                otherEquip.updateToChar(chr);

                chr.write(ZeroPool.egoEquipComplete(true, true));
            }
        }
        chr.consumeItem(item);
        chr.write(FieldPacket.showItemUpgradeEffect(chr.getId(), success, false, itemID, equip.getItemId(), false));
    }

    @Handler(op = InHeader.USER_ITEM_SLOT_EXTEND_ITEM_USE_REQUEST)
    public static void handleUserItemSlotExtendItemUseRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        short uPos = inPacket.decodeShort();
        short ePos = inPacket.decodeShort();
        Item item = chr.getConsumeInventory().getItemBySlot(uPos);
        var invType = ePos < 0 ? EQUIPPED : EQUIP;
        Item equipItem = chr.getInventoryByType(invType).getItemBySlot(ePos);

        if (item == null || equipItem == null) {
            chr.chatMessage("Could not find either the use item or the equip.");
            chr.dispose();
            return;
        }

        int itemID = item.getItemId();
        Equip equip = (Equip) equipItem;
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return;
        }

        if (((Equip) equipItem).getOptionBase(2) != 0) {
            chr.chatMessage("This item already has 3 potentials.");
            chr.dispose();
            return;
        }
        ItemInfo scrollInfo = ItemData.getItemInfoByID(itemID);
        if (!isPotentialStamp(scrollInfo)) {
            refuseSlotExtendItem(chr, itemID);
            return;
        }

        int successChance = scrollInfo.getScrollStats().getOrDefault(ScrollStat.success, 100);
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        boolean success = GameConstants.rollScrollSuccess(successChance, settings);
        if (success) {
            equip.setOption(2, equip.getRandomOption(false, 2, settings), false);
            equip.updateToChar(chr);

            if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
                Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
                otherEquip.copyItemOptionsFrom(equip);
                otherEquip.updateToChar(chr);

                chr.write(ZeroPool.egoEquipComplete(true, true));
            }
        }
        chr.consumeItem(item);
        chr.write(FieldPacket.showItemUpgradeEffect(chr.getId(), success, false, itemID, equip.getItemId(), false));
    }

    @Handler(op = InHeader.USER_ADDITIONAL_OPT_UPGRADE_ITEM_USE_REQUEST)
    public static void handleUserAdditionalOptUpgradeItemUseRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.BONUS_POTENTIAL)) {
            chr.dispose();
            return;
        }
        inPacket.decodeInt(); //tick
        short uPos = inPacket.decodeShort();
        short ePos = inPacket.decodeShort();
        byte bEnchantSkill = inPacket.decodeByte();
        Item scroll = chr.getInventoryByType(InvType.CONSUME).getItemBySlot(uPos);
        var invType = ePos < 0 ? EQUIPPED : EQUIP;
        Equip equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);
        if (scroll == null || equip == null) {
            chr.chatMessage(SystemNotice, "Could not find scroll or equip.");
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return;
        }
        int scrollID = scroll.getItemId();
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        int[] ps = potentialScrollInfo(scrollID);
        boolean bonusScroll = ps != null && ps[0] == 1;
        if (bonusScroll && !HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.BONUS_POTENTIAL)) {
            chr.dispose();
            return;
        }
        if (ps == null || currentHiddenGrade(equip, bonusScroll) > ps[2]
                || (bonusScroll && currentHiddenGrade(equip, false) == 0)) {
            chr.chatMessage(SystemNotice, "This scroll can't be used on that item.");
            chr.dispose();
            return;
        }
        ItemInfo scrollInfo = ItemData.getItemInfoByID(scrollID);
        if (!ItemConstants.canEquipHavePotential(equip) || scrollInfo == null || !scrollInfo.canBeUsedOnItem(equip)) {
            chr.chatMessage(SystemNotice, "This item's Potential cannot be set.");
            chr.dispose();
            return;
        }
        Map<ScrollStat, Integer> vals = scrollInfo.getScrollStats();
        int chance = vals.getOrDefault(ScrollStat.success, 100);
        boolean success = GameConstants.rollScrollSuccess(chance, settings);
        if (success) {
            if (bonusScroll) {
                equip.setHiddenOptionBonus((short) ps[1], ps[3]);
            } else {
                equip.setHiddenOptionBase((short) ps[1], ps[3]);
            }
            equip.releaseOptions(bonusScroll, settings);

            if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
                Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
                otherEquip.copyItemOptionsFrom(equip);
                otherEquip.updateToChar(chr);

                chr.write(ZeroPool.egoEquipComplete(true, true));
            }
        }
        c.write(FieldPacket.showItemUpgradeEffect(chr.getId(), success, false, scrollID, equip.getItemId(), false));
        if (success && invType == EQUIPPED) {
            chr.getInventoryByType(invType).recalcBaseStats(chr);
        }
        equip.updateToChar(chr);
        chr.consumeItem(scroll);
    }

    @Handler(op = InHeader.USER_ITEM_RELEASE_REQUEST)
    public static void handleUserItemReleaseRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        inPacket.decodeInt(); //tick
        short uPos = inPacket.decodeShort();
        short ePos = inPacket.decodeShort();
        Item item = chr.getInventoryByType(InvType.CONSUME).getItemBySlot(uPos); // old system with magnifying glasses
        var invType = ePos < 0 ? EQUIPPED : EQUIP;
        Equip equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);
        if (equip == null) {
            chr.chatMessage(SystemNotice, "Could not find equip.");
            return;
        }
        boolean base = equip.getOptionBase(0) < 0;
        boolean bonus = equip.getOptionBonus(0) < 0;
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        if (base && bonus) {
            // reveal both the potential and the bonus potential
            equip.releaseOptions(false, settings);
            equip.releaseOptions(true, settings);
        } else {
            equip.releaseOptions(bonus, settings);
        }

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
            otherEquip.copyItemOptionsFrom(equip);
            otherEquip.updateToChar(chr);

            chr.write(ZeroPool.egoEquipComplete(true, true));
        }

        c.write(FieldPacket.showItemReleaseEffect(chr.getId(), ePos, bonus));
        if (invType.equals(EQUIPPED)) {
            chr.getInventoryByType(invType).recalcBaseStats(chr);
        }
        equip.updateToChar(chr);
    }

    @Handler(op = InHeader.USER_TOADS_HAMMER_REQUEST)
    public static void handleUserToadsHammerRequest(Char chr, InPacket inPacket) {
        int type = inPacket.decodeShort();
        if (type != 1) {
            chr.dispose();
            return;
        }
        short fromPos = inPacket.decodeShort();
        short toPos = inPacket.decodeShort();
        Item fromRaw = chr.getEquipInventory().getItemBySlot(fromPos);
        if (fromRaw == null) fromRaw = chr.getEquippedInventory().getItemBySlot(fromPos);
        Item toRaw = chr.getEquipInventory().getItemBySlot(toPos);
        if (toRaw == null) toRaw = chr.getEquippedInventory().getItemBySlot(toPos);
        if (!(fromRaw instanceof Equip fromEquip) || !(toRaw instanceof Equip toEquip)) {
            chr.chatMessage("Could not find the equipment.");
            chr.dispose();
            return;
        }
        if (ItemRestrictions.refuse(chr, fromEquip, ItemRestrictions.Operation.TRANSFER)
                || ItemRestrictions.refuse(chr, toEquip, ItemRestrictions.Operation.TRANSFER)) {
            return;
        }
        if (!ItemConstants.isSameBodyPart(fromEquip.getItemId(), toEquip.getItemId())) {
            chr.chatMessage("Both items must be the same equipment type.");
            chr.dispose();
            return;
        }
        if (fromEquip.getChuc() < 1) {
            chr.chatMessage("The source item needs at least 1 Star Force.");
            chr.dispose();
            return;
        }
        // Equipment Transfer rules: no traces or superior items, target at most 10 levels higher (20 from Lv.119 and below)
        if (fromEquip == toEquip
                || fromEquip.hasSpecialAttribute(EquipSpecialAttribute.Vestige)
                || toEquip.hasSpecialAttribute(EquipSpecialAttribute.Vestige)
                || fromEquip.getInfo() == null || toEquip.getInfo() == null
                || fromEquip.getInfo().isSuperiorEqp() || toEquip.getInfo().isSuperiorEqp()) {
            chr.chatMessage("These items cannot be used for Equipment Transfer.");
            chr.dispose();
            return;
        }
        int fromLevel = fromEquip.getReqLevel();
        int toLevel = toEquip.getReqLevel();
        int maxGap = fromLevel <= 119 ? 20 : 10;
        if (toLevel < fromLevel || toLevel - fromLevel > maxGap) {
            chr.chatMessage("The target item must be the same level or up to " + maxGap + " levels higher.");
            chr.dispose();
            return;
        }
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.BONUS_POTENTIAL)
                && (fromEquip.getOption(0, true) != 0 || fromEquip.getOption(1, true) != 0
                    || fromEquip.getOption(2, true) != 0)) {
            chr.chatMessage("Bonus Potential cannot be transferred in a Heroic world.");
            chr.dispose();
            return;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        int stars = Math.min(fromEquip.getChuc() - 1, GameConstants.getMaxStars(toEquip));
        toEquip.setChuc((short) stars, true);
        toEquip.setOptions(new ArrayList<>(fromEquip.getOptions()));
        // potential above Epic comes over as Epic
        if (aboveEpic(toEquip.getBaseGrade())) {
            toEquip.setHiddenOptionBase(ItemGrade.HiddenEpic.getVal(), 100);
            toEquip.releaseOptions(false, settings);
        }
        if (aboveEpic(toEquip.getBonusGrade())) {
            toEquip.setHiddenOptionBonus(ItemGrade.HiddenEpic.getVal(), 100);
            toEquip.releaseOptions(true, settings);
        }
        toEquip.setSoulOptionId(fromEquip.getSoulOptionId());
        toEquip.setSoulSocketId(fromEquip.getSoulSocketId());
        toEquip.setSoulOption(fromEquip.getSoulOption());
        toEquip.updateToChar(chr);
        chr.consumeItem(fromRaw);
        chr.write(WvsContext.receiveToadsHammerRequestResult(type, fromRaw, toRaw));
    }

    private static boolean aboveEpic(int grade) {
        return grade == ItemGrade.Unique.getVal() || grade == ItemGrade.Legendary.getVal()
                || grade == ItemGrade.HiddenUnique.getVal() || grade == ItemGrade.HiddenLegendary.getVal();
    }

    @Handler(op = InHeader.USER_TOADS_HAMMER_HELP_REQUEST)
    public static void handleUserToadsHammerHelpRequest(Char chr, InPacket inPacket) {
        chr.dispose();
    }

    // Polish Special Skill Ring: int ring slot, then the chosen row as the client sent it (0x140365dd0)
    @Handler(op = InHeader.EQUIP_POLISH_REQUEST)
    public static void handleEquipPolishRequest(Char chr, InPacket inPacket) {
        int slot = inPacket.decodeInt();
        RingPolish.polish(chr, slot, decodePolishRow(inPacket));
    }

    public static RingPolish.Row decodePolishRow(InPacket in) {
        return new RingPolish.Row(in.decodeInt(), in.decodeInt(), in.decodeInt(), in.decodeLong(), in.decodeInt(),
                in.decodeInt(), in.decodeInt(), in.decodeInt());
    }
}
