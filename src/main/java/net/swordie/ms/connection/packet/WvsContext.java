package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.home.HomeActors;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.client.LinkSkill;
import net.swordie.ms.client.alliance.AllianceResult;
import net.swordie.ms.client.blacklist.BlackListEntry;
import net.swordie.ms.client.blacklist.BlackListResult;
import net.swordie.ms.client.blacklist.BlackListTabType;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.commerce.vessel.Vessel;
import net.swordie.ms.client.character.commerce.voyage.VoyageInfoType;
import net.swordie.ms.client.character.emoticons.EmoticonResult;
import net.swordie.ms.client.character.hyperstats.HyperStatsManager;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.ItemCoolTimes;
import net.swordie.ms.client.character.items.MemorialCubeInfo;
import net.swordie.ms.client.character.items.PowerCrystal;
import net.swordie.ms.client.character.modules.CustomTitleModule;
import net.swordie.ms.client.character.modules.LinkSkillsModule;
import net.swordie.ms.client.character.potential.CharacterPotential;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.TownPortal;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStats;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.client.character.skills.vmatrix.MatrixSlot;
import net.swordie.ms.client.character.union.UnionBoard;
import net.swordie.ms.client.friend.result.FriendResult;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.bbs.GuildBBSPacket;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.client.jobs.resistance.WildHunterInfo;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.client.party.PartyResult;
import net.swordie.ms.client.rankings.RankingResult;
import net.swordie.ms.client.soulcollection.SoulCollectionEntry;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MasterPieceReward;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.RandomPortal;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.AntiMacro;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.container.Tuple;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static net.swordie.ms.enums.InvType.EQUIPPED;
import java.util.Collection;
import java.util.List;

/**
 * Created on 12/22/2017.
 */
public class WvsContext {
    private static final long ITEM_COOL_TIME_NO_SERIAL = 0;
    /** 272 0x141944330 applies a title change only with mode 0. */
    private static final int NICK_ITEM_CHANGE_APPLIED = 0;
    /** The byte the client keeps with each party in the search list (0x14230D080), before the member count. */
    private static final int PARTY_SEARCH_FLAG = 0;

    private static final Logger log = LogManager.getRootLogger();

    /** The int GMS v272 sends with EXCL_REQUEST: -1. */
    private static final int EXCL_REQUEST_VALUE = -1;

    public static OutPacket exclRequest() {
        OutPacket outPacket = new OutPacket(OutHeader.EXCL_REQUEST);
        outPacket.encodeInt(EXCL_REQUEST_VALUE);
        return outPacket;
    }

    public static OutPacket exclRequest2() {
        return new OutPacket(OutHeader.EXCL_REQUEST_2);
    }

    /**
     * Where a box was opened from. The reveal window keeps it, and its own Use 1 / Use All buttons send the next
     * request for that place (the field's cash item use, or the Cash Shop's request).
     */
    public enum GachaponWindowMode {
        FIELD(false, false), CASH_SHOP(true, false), CASH_INVENTORY(true, true);

        private final boolean inCashShop;
        private final boolean fromCashInventory;

        GachaponWindowMode(boolean inCashShop, boolean fromCashInventory) {
            this.inCashShop = inCashShop;
            this.fromCashInventory = fromCashInventory;
        }

        public void encode(OutPacket outPacket) {
            outPacket.encodeByte(inCashShop);
            outPacket.encodeByte(fromCashInventory);
        }
    }

    /**
     * Answer to a (Special) Luna Crystal use: the open window plays the fusion with the new pet, or shows the failure
     * notice, and lets go of the window either way.
     */
    public static OutPacket masterPieceReward(MasterPieceReward reward) {
        OutPacket outPacket = new OutPacket(OutHeader.MASTER_PIECE_REWARD);
        reward.encode(outPacket);
        return outPacket;
    }

    /**
     * What came out of boxes opened with Use 1 / Use All (Surprise Style Box and the like): the client plays the box's
     * UIGachapon window, lists the items and releases the exclusive request.
     */
    public static OutPacket cashGachaponResult(GachaponWindowMode mode, int boxItemId, List<Item> items) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_GACHAPON_RESULT);
        mode.encode(outPacket);
        outPacket.encodeInt(boxItemId);
        outPacket.encodeInt(items.size());
        for (Item item : items) {
            outPacket.encode(item);
            outPacket.encodeInt(0); // unknown, GMS sends 0
        }
        return outPacket;
    }

    public static OutPacket statChanged(Char chr, Map<Stat, Object> stats) {
        return statChanged(chr, stats, 0);
    }

    public static OutPacket statChanged(Char chr, Map<Stat, Object> stats, boolean exclRequest) {
        return statChanged(stats, exclRequest, chr.getClientStatCount(), null, (short) 0);
    }

    public static OutPacket statChanged(Char chr, Map<Stat, Object> stats, int subJob) {
        return statChanged(stats, false, chr.getClientStatCount(), null, (short) subJob);
    }

    /** Changed stats that also carry the character's next stat change point (Char.nextStatChangePoint). */
    public static OutPacket statChanged(Char chr, Map<Stat, Object> stats, boolean exclRequest, byte statChangePoint) {
        return statChanged(stats, exclRequest, chr.getClientStatCount(), statChangePoint, (short) 0);
    }

    /** No stat, only the stat change point: GMS sends it after an equip and after every buff set or reset that isn't silent. */
    public static OutPacket statChangePoint(Char chr, byte statChangePoint) {
        return statChanged(chr, Collections.emptyMap(), false, statChangePoint);
    }

    /** clientStatCount: the last buff set/reset's count byte; 272 0x145fef260 stores it at ctx+0x51f4 as those do, GMS repeats it. */
    public static OutPacket statChanged(Map<Stat, Object> stats, boolean exclRequestSent, byte clientStatCount,
                                        Byte statChangePoint, short subJob) {
        OutPacket outPacket = new OutPacket(OutHeader.STAT_CHANGED);

        outPacket.encodeByte(exclRequestSent);
        outPacket.encodeByte(false); // ?
        outPacket.encodeByte(clientStatCount);
        // GW_CharacterStat::DecodeChangeStat
        long mask = 0;
        for (Stat stat : stats.keySet()) {
            mask |= stat.getVal();
        }
        outPacket.encodeLong(mask);
        Comparator statComper = Comparator.comparingLong(o -> ((Stat) o).getVal());
        TreeMap<Stat, Object> sortedStats = new TreeMap<>(statComper);
        sortedStats.putAll(stats);
        for (Map.Entry<Stat, Object> entry : sortedStats.entrySet()) {
            Stat stat = entry.getKey();
            Object value = entry.getValue();
            switch (stat) {
                case skin:
                    outPacket.encodeByte((Byte) value);
                    outPacket.encodeInt(0); // unknown, GMS sends 0
                    break;
                case face:
                case hair:
                case hp:
                case mhp:
                case mp:
                case mmp:
                case pop:
                case charismaEXP:
                case insightEXP:
                case willEXP:
                case craftEXP:
                case senseEXP:
                case charmEXP:
                case eventPoints:
                case level:
                    outPacket.encodeInt((Integer) value);
                    break;
                case str:
                case dex:
                case inte:
                case luk:
                case ap:
                case fatigue:
                    outPacket.encodeShort((Short) value);
                    break;
                case sp:
                    if (value instanceof ExtendSP) {
                        ((ExtendSP) value).encode(outPacket);
                    } else {
                        outPacket.encodeShort((Short) value);
                    }
                    break;
                case exp:
                    outPacket.encodeLong((Long) value);
                    break;
                case money:
                    break; // v271: after all the other stats (below)
                case dayLimit:
                    ((NonCombatStatDayLimit) value).encode(outPacket);
                    break;
                case characterCard:
                    break;
                case pvp2:
                    outPacket.encodeByte(2);
                    outPacket.encodeByte(2);
                    break;
                case job:
                    outPacket.encodeShort((Short) value);
                    outPacket.encodeShort(subJob);
                    break;
            }
        }

        // v271: the client reads money (bit 18) after the core stat decoder 0x140783230, in its wrapper 0x145a6ded0, so
        // it comes after every other selected stat (v265 read it in mask order)
        if (sortedStats.containsKey(Stat.money)) {
            outPacket.encodeLong((Long) sortedStats.get(Stat.money));
        }

        outPacket.encodeByte(statChangePoint != null);
        if (statChangePoint != null) {
            outPacket.encodeByte(statChangePoint);
        }

        outPacket.encodeByte(false);
        return outPacket;
    }

    public static OutPacket inventoryOperation(boolean exclRequest, boolean notRemoveAddInfo, InventoryOperation type, short oldPos, short newPos,
                                               int bagPos, Item item) {
        // ignoreExcl if a pet picks up an item
        List<ItemOperation> operations = new ArrayList<>();

        ItemOperation io = new ItemOperation();
        io.item = item;
        io.pos = oldPos;
        io.newPos = newPos;
        io.type = type;
        operations.add(io);

        return inventoryOperation(exclRequest, notRemoveAddInfo, operations);
    }

    /** The slot's item taken out and put back in one update, as the client gets it after an enhancement. */
    public static OutPacket inventoryReplace(short pos, Item item, byte statChangePoint) {
        List<ItemOperation> operations = new ArrayList<>();
        operations.add(new ItemOperation(InventoryOperation.Remove, item, pos, (short) 0));
        operations.add(new ItemOperation(InventoryOperation.Add, item, pos, (short) 0));
        return inventoryOperation(true, false, operations, statChangePoint);
    }

    /** An item sent again in its slot (removed, then added) with no request to answer, as GMS refreshes a fed pet. */
    public static OutPacket inventoryRefresh(short pos, Item item) {
        List<ItemOperation> operations = new ArrayList<>();
        operations.add(new ItemOperation(InventoryOperation.Remove, item, pos, (short) 0));
        operations.add(new ItemOperation(InventoryOperation.Add, item, pos, (short) 0));
        return inventoryOperation(false, false, operations);
    }

    /** One item moved into or out of an equipped slot, with the character's next stat change point. */
    public static OutPacket inventoryOperation(InventoryOperation type, short oldPos, short newPos, Item item,
                                               byte statChangePoint) {
        ItemOperation io = new ItemOperation(type, item, oldPos, newPos);
        return inventoryOperation(true, false, new ArrayList<>(List.of(io)), statChangePoint);
    }

    public static OutPacket inventoryOperation(boolean exclResult, boolean notAddRemoveInfo, List<ItemOperation> itemOperations) {
        return inventoryOperation(exclResult, notAddRemoveInfo, itemOperations, null);
    }

    /**
     * An equip put on or taken off by the player, as GMS v272 answers it: every moved item whose state the move changed
     * sent again at its old slot, then the moves, in one update.
     */
    public static OutPacket equipMove(List<ItemOperation> itemOperations, byte statChangePoint) {
        return inventoryOperation(true, false, itemOperations, statChangePoint);
    }

    /** An item as the client gets it, to tell whether something changed it */
    public static String encodedItem(Item item) {
        OutPacket out = new OutPacket();
        item.encode(out);
        return HexFormat.of().formatHex(out.getData());
    }

    /**
     * An equip a script puts on, as GMS v272 sends it: the worn one moved to its Equip slot and the new one added in
     * one update, with no request to answer and the move flag off.
     *
     * @param statChangePoint the character's next stat change point when an equip was moved, else null
     */
    public static OutPacket scriptEquip(List<ItemOperation> itemOperations, Byte statChangePoint) {
        return inventoryOperation(false, false, itemOperations, statChangePoint, false);
    }

    private static OutPacket inventoryOperation(boolean exclResult, boolean notAddRemoveInfo, List<ItemOperation> itemOperations,
                                                Byte statChangePoint) {
        return inventoryOperation(exclResult, notAddRemoveInfo, itemOperations, statChangePoint,
                itemOperations.stream().anyMatch(op -> op.type == InventoryOperation.Move && isEquippedSlotOperation(op)));
    }

    /** @param statChangePoint sent after an equipped slot's operations in place of their fixed 1 or 2 when not null */
    private static OutPacket inventoryOperation(boolean exclResult, boolean notAddRemoveInfo, List<ItemOperation> itemOperations,
                                                Byte statChangePoint, boolean equipMoved) {
        OutPacket outPacket = new OutPacket(OutHeader.INVENTORY_OPERATION);

        outPacket.encodeByte(exclResult);
        outPacket.encodeByte(equipMoved);
        outPacket.encodeInt(itemOperations.size());
        outPacket.encodeByte(notAddRemoveInfo);

        byte addMovementInfo = 0;
        for (ItemOperation itemOperation : itemOperations) {
            Item item = itemOperation.item;
            InvType invType = wireInvType(itemOperation);
            boolean isEquippedItem = isEquippedSlotOperation(itemOperation);

            outPacket.encodeByte(itemOperation.type.getVal());
            outPacket.encodeByte(invType.getVal());
            outPacket.encodeShort(itemOperation.pos);

            switch (itemOperation.type) {
                case Add:
                    outPacket.encode(item);
                    break;
                case UpdateQuantity:
                    outPacket.encodeInt(item.getQuantity()); // v271: 4 bytes
                    break;
                case Move:
                    outPacket.encodeShort(itemOperation.newPos);
                    if (isEquippedItem) {
                        addMovementInfo = 1;
                    }
                    break;
                case Remove:
                    if (isEquippedItem) {
                        addMovementInfo = 2;
                    }
                    break;
                case ItemExp:
                    outPacket.encodeLong(((Equip) item).getExp());
                    break;
                case Refresh:
                    outPacket.encode(item);
                    break;
                case UpdateBagPos:
                    outPacket.encodeInt(itemOperation.newPos);
                    break;
                case UpdateBagQuantity:
                    outPacket.encodeInt(item.getQuantity()); // v271: 4 bytes
                    break;
                case BagRemove:
                    break;
                case BagToBag:
                    outPacket.encodeShort(itemOperation.newPos);
                    break;
                case BagNewItem:
                    outPacket.encode(item);
                    break;
                case BagRemoveSlot:
                    break;
            }
        }
        if (addMovementInfo != 0) {
            outPacket.encodeByte(statChangePoint != null ? statChangePoint : addMovementInfo);
        }

        return outPacket;
    }

    private static InvType wireInvType(ItemOperation itemOperation) {
        InvType invType = itemOperation.item.getInvType();
        if ((itemOperation.pos > 0 && itemOperation.newPos < 0 && invType == EQUIPPED) || (invType == EQUIPPED && itemOperation.pos < 0)) {
            invType = itemOperation.item.isCash() ? InvType.DEC : InvType.EQUIP;
        }
        return invType;
    }

    private static boolean isEquippedSlotOperation(ItemOperation itemOperation) {
        InvType invType = wireInvType(itemOperation);
        return invType == EQUIPPED || (invType.isEquipType() && (itemOperation.pos < 0 || itemOperation.newPos < 0));
    }

    /** The tag slot of a colour that has none selected */
    private static final int NO_NAME_TAG = -1;

    public static OutPacket updateEventNameTag(int[] tags) {
        OutPacket outPacket = new OutPacket(OutHeader.EVENT_NAME_TAG);

        for (int i = 0; i < 5; i++) {
            outPacket.encodeString(""); // owned tags of this colour, one digit each (none)
            if (i >= tags.length) {
                outPacket.encodeByte(NO_NAME_TAG);
            } else {
                outPacket.encodeByte(tags[i]);
            }
        }

        return outPacket;
    }

    public static OutPacket changeSkillRecordResult(Skill skill) {
        List<Skill> skills = new ArrayList<>();
        skills.add(skill);
        return changeSkillRecordResult(skills, true, false, false, false);
    }

    public static OutPacket changeSkillRecordResult(Collection<Skill> skills) {
        return changeSkillRecordResult(skills, true, false, false, false);
    }

    public static OutPacket changeSkillRecordResult(Collection<Skill> skills, boolean exclRequestSent, boolean showResult,
                                                    boolean removeLinkSkill, boolean sn) {
        return changeSkillRecordResult(skills, exclRequestSent, showResult, (byte) (sn ? 1 : 0));
    }

    /** Skills the server changed by itself (auto-assigned SP): the last byte is the character's next stat change point. */
    public static OutPacket changeSkillRecordResult(Collection<Skill> skills, byte statChangePoint) {
        return changeSkillRecordResult(skills, false, false, statChangePoint);
    }

    private static OutPacket changeSkillRecordResult(Collection<Skill> skills, boolean exclRequestSent,
                                                     boolean showResult, byte statChangePoint) {
        OutPacket outPacket = new OutPacket(OutHeader.CHANGE_SKILL_RECORD_RESULT);
        List<Skill> listed = skills.stream().filter(s -> !SkillData.isLeftOutOfSkillRecords(s.getSkillId())).toList();

        outPacket.encodeByte(exclRequestSent);
        outPacket.encodeByte(showResult);
        // v265 has no remove-link-skill byte here (reference server: byte, byte, short count, ...)
        outPacket.encodeShort(listed.size());
        for (Skill skill : listed) {
            outPacket.encodeInt(skill.getSkillId());
            outPacket.encodeInt(skill.getCurrentLevel());
            // GMS 272.3 sends 0 for a skill without a master level (Reactive Focus, Identify Weakness): a master
            // level there makes the client stop one point short of the skill's max (it sends a 0-point skill up)
            outPacket.encodeInt(CharEncoder.needsMasterLevelV271(skill.getSkillId())
                    ? skill.getMasterLevel() : 0);
            outPacket.encodeFT(FileTime.MAX_TIME());
        }
        outPacket.encodeByte(statChangePoint);

        return outPacket;
    }

    public static OutPacket temporaryStatSet(TemporaryStatManager tsm) {
        OutPacket outPacket = new OutPacket(OutHeader.TEMPORARY_STAT_SET);

        boolean withoutEffect = V271LocalStats.isWithoutEffect(tsm, tsm.getNewStats());
        // v271 layout (V271LocalStats); the extra byte follows the client's moving-stat mask. Encoding flushes new stats.
        var sent = V271LocalStats.encodeSet(outPacket, tsm, tsm.getNewStats());
        tsm.clearNewStats();
        boolean hasMovingAffectingStat = V271LocalStats.hasMoving(sent);

        outPacket.encodeShort(tsm.takeSetDelay()); // delay
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(false); // hide buff
        outPacket.encodeByte(withoutEffect);
        outPacket.encodeByte(true);
        outPacket.encodeByte(true);
        outPacket.encodeByte(tsm.isSilentSet() || V271LocalStats.isSilent(sent));
        if (hasMovingAffectingStat) {
            outPacket.encodeByte(V271LocalStats.nextStatChangePoint(tsm));
        }
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(clientStatCount(tsm));
        outPacket.encodeInt(STAT_PACKET_TERMINATOR);

        return outPacket;
    }

    private static final int STAT_PACKET_TERMINATOR = -1;

    /** The count byte a buff set or reset carries; the client keeps it at ctx+0x51f4 and STAT_CHANGED repeats it. */
    private static byte clientStatCount(TemporaryStatManager tsm) {
        byte count = (byte) V271LocalStats.getSentCount(tsm);
        tsm.setClientStatCount(count);
        return count;
    }

    public static OutPacket temporaryStatReset(TemporaryStatManager tsm, boolean demount) {
        OutPacket outPacket = new OutPacket(OutHeader.TEMPORARY_STAT_RESET);

        // v271: 4 bytes (the last is the silent flag), mask, [Indie section], [moving], [pose], [mount groups' byte] (V271LocalStats)
        outPacket.encodeByte(true);
        outPacket.encodeByte(true);
        outPacket.encodeByte(clientStatCount(tsm));
        outPacket.encodeByte(V271LocalStats.isSilent(tsm.getRemovedStats().keySet()));
        V271LocalStats.encodeReset(outPacket, tsm, tsm.getRemovedStats());
        outPacket.encodeInt(STAT_PACKET_TERMINATOR);

        return outPacket;
    }

    private static final int SKILL_USE_RESULT_NO_TARGET = -1;

    public static OutPacket skillUseResult(boolean stillGoing, int skillId) {
        OutPacket outPacket = new OutPacket(OutHeader.SKILL_USE_RESULT);
        // 2221011 - Frozen Breath
        outPacket.encodeByte(stillGoing);
        outPacket.encodeInt(skillId);
        outPacket.encodeInt(SKILL_USE_RESULT_NO_TARGET);

        return outPacket;
    }

    private static final int BONUS_EXP_RATE_NO_SOURCE = 0;
    private static final int BONUS_EXP_RATE_NONE = 0;
    private static final long BONUS_EXP_RATE_NO_MINUTES = 0;

    /** Clears one bonus EXP rate entry (the extended table holds the later entries the client remaps to 0x42-0x45). */
    public static OutPacket bonusExpRateCleared(int rateType, boolean extendedTable) {
        var outPacket = new OutPacket(OutHeader.BONUS_EXP_RATE_CHANGED);

        outPacket.encodeInt(rateType);
        outPacket.encodeInt(BONUS_EXP_RATE_NO_SOURCE);
        outPacket.encodeInt(BONUS_EXP_RATE_NONE);
        outPacket.encodeLong(BONUS_EXP_RATE_NO_MINUTES);
        outPacket.encodeByte(true);
        outPacket.encodeByte(extendedTable);

        return outPacket;
    }

    public static OutPacket questArrivedEffect(int... questIds) {
        var outPacket = new OutPacket(OutHeader.QUEST_ARRIVED_EFFECT);

        outPacket.encodeFT(FileTime.currentTime());
        outPacket.encodeInt(questIds.length);
        for (int questId : questIds) {
            outPacket.encodeInt(questId);
        }

        return outPacket;
    }

    /** @param duration 0 or less closes the client's timer (GMS: 0 at every job advancement) */
    public static OutPacket timer520(int duration) {
        var outPacket = new OutPacket(OutHeader.UNK_TIMER_520);
        outPacket.encodeInt(duration);
        return outPacket;
    }

    public static OutPacket inventoryGrow(InvType type, int slots) {
        var outPacket = new OutPacket(OutHeader.INVENTORY_GROW);

        outPacket.encodeByte(type.getVal());
        outPacket.encodeByte(slots);

        return outPacket;
    }

    public static OutPacket trunkSlotIncResult(TrunkSlotIncResult result, int slotsAdded) {
        var outPacket = new OutPacket(OutHeader.TRUNK_SLOT_INC_RESULT);

        outPacket.encodeInt(result.getVal());
        outPacket.encodeByte(true);
        outPacket.encodeInt(slotsAdded);

        return outPacket;
    }

    /** The answer to a character slot coupon, with the client's message for the result. */
    public static OutPacket charSlotIncResult(CharSlotIncResult result) {
        var outPacket = new OutPacket(OutHeader.CHAR_SLOT_INC_RESULT);

        outPacket.encodeInt(result.getVal());
        outPacket.encodeInt(0);

        return outPacket;
    }

    public static OutPacket message(MessagePacket messagePacket) {
        var outPacket = new OutPacket(OutHeader.MESSAGE);

        messagePacket.encode(outPacket);

        return outPacket;
    }

    public static OutPacket flipTheCoinEnabled(byte enabled) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_FLIP_THE_COIN_ENABLED);

        outPacket.encodeByte(enabled);

        return outPacket;
    }

    public static OutPacket modComboResponse(int combo, boolean show) {
        OutPacket outPacket = new OutPacket(OutHeader.MOD_COMBO_RESPONSE);

        // v271 0x14546ad20 reads only the count (GMS: 4 bytes)
        outPacket.encodeInt(combo);

        return outPacket;
    }

    public static OutPacket wildHunterInfo(WildHunterInfo whi) {
        OutPacket outPacket = new OutPacket(OutHeader.WILD_HUNTER_INFO);

        whi.encode(outPacket);

        return outPacket;
    }

    public static OutPacket zeroInfo(ZeroInfo currentInfo, short mask) {
        OutPacket outPacket = new OutPacket(OutHeader.ZERO_INFO);

        currentInfo.encode(mask, outPacket);

        return outPacket;
    }

    public static OutPacket zeroInfo(ZeroInfo currentInfo) {
        OutPacket outPacket = new OutPacket(OutHeader.ZERO_INFO);

        currentInfo.encode(outPacket);

        return outPacket;
    }

    public static OutPacket zeroWp(int wpCoin) {
        OutPacket outPacket = new OutPacket(OutHeader.ZERO_WP);

        outPacket.encodeInt(wpCoin);

        return outPacket;
    }

    public static OutPacket gatherItemResult(byte type) {
        OutPacket outPacket = new OutPacket(OutHeader.GATHER_ITEM_RESULT);

        outPacket.encodeByte(true);
        outPacket.encodeByte(type);

        return outPacket;
    }

    public static OutPacket sortItemResult(byte type) {
        OutPacket outPacket = new OutPacket(OutHeader.SORT_ITEM_RESULT);

        outPacket.encodeByte(true);
        outPacket.encodeByte(type);

        return outPacket;
    }

    /** Whether the item in that slot keeps its position, the client's read order (272 0x14602b580). */
    public static OutPacket itemPositionLockResult(InvType invType, int slot, boolean locked) {
        OutPacket outPacket = new OutPacket(OutHeader.ITEM_POSITION_LOCK_RESULT);

        outPacket.encodeInt(invType.getVal());
        outPacket.encodeInt(slot);
        outPacket.encodeByte(locked);

        return outPacket;
    }

    public static OutPacket clearAnnouncedQuest() {
        return new OutPacket(OutHeader.CLEAR_ANNOUNCED_QUEST);
    }

    public static OutPacket partyResult(PartyResult pri) {
        OutPacket outPacket = new OutPacket(OutHeader.PARTY_RESULT);

        outPacket.encode(pri);

        return outPacket;
    }

    public static OutPacket partyMemberCandidateResult(Set<Char> chars) {
        OutPacket outPacket = new OutPacket(OutHeader.PARTY_MEMBER_CANDIDATE_RESULT);

        outPacket.encodeByte(chars.size());
        for (Char chr : chars) {
            outPacket.encodeInt(chr.getId());
            outPacket.encodeString(chr.getName());
            outPacket.encodeShort(chr.getJob());
            outPacket.encodeShort(chr.getAvatarData().getCharacterStat().getSubJob());
            outPacket.encodeInt(chr.getLevel());
            outPacket.encodeLong(0); // v271: an 8-byte value per entry (GMS: small numbers, meaning unknown)
        }

        return outPacket;
    }

    public static OutPacket partyCandidateResult(Set<Party> parties) {
        OutPacket outPacket = new OutPacket(OutHeader.PARTY_CANDIDATE_RESULT);

        outPacket.encodeByte(parties.size());
        for (Party party : parties) {
            Char leader = party.getPartyLeader().getChr();

            outPacket.encodeInt(party.getId());
            outPacket.encodeString(leader.getName());
            outPacket.encodeInt(party.getAvgLevel());
            outPacket.encodeByte(party.getMembers().size());
            outPacket.encodeString(party.getName());
            outPacket.encodeLong(0); // v271: 8 bytes after the party name
            outPacket.encodeByte(PARTY_SEARCH_FLAG);
            outPacket.encodeByte(party.getMembers().size());

            for (PartyMember pm : party.getMembers()) {
                outPacket.encodeInt(pm.getCharID());
                outPacket.encodeString(pm.getCharName());
                outPacket.encodeShort(pm.getJob());
                outPacket.encodeShort(pm.getSubSob());
                outPacket.encodeInt(pm.getLevel());
                outPacket.encodeByte(pm.equals(party.getPartyLeader()));
                outPacket.encodeByte(0); // new 200
                outPacket.encodeLong(0); // v271: 8 bytes per member, as in 213
            }
        }

        return outPacket;
    }

    public static OutPacket guildResult(GuildResult gri) {
        OutPacket outPacket = new OutPacket(OutHeader.GUILD_RESULT);

        gri.encode(outPacket);

        return outPacket;
    }

    public static final int GUILD_ATTEND_MAP_INFO_VERSION = 1;

    /**
     * The maps where the automatic guild check-in is refused: single maps, then [lo, hi] ranges, then the list's
     * version. Until the client has a list it shows "checking your current location" and never checks in.
     * Empty lists: every map allows it.
     */
    public static OutPacket guildAttendMapInfo() {
        OutPacket outPacket = new OutPacket(OutHeader.GUILD_ATTEND_MAP_INFO);
        outPacket.encodeInt(0); // refused single maps: none
        outPacket.encodeInt(0); // refused map ranges: none
        outPacket.encodeInt(GUILD_ATTEND_MAP_INFO_VERSION);
        return outPacket;
    }

    /**
     * The guild search window: the request's own header echoed back (type, mode, text, filters), then two lists.
     * The client shows the second; on type 4 (the window's recommendations) the first holds up to 5 featured guilds.
     * A guild is read as 272 0x1408d5cc0 reads it. The 271 time and three admission ints are gone; the admission
     * part is the same byte, byte, int as in the guild's own window (Guild.encode), so both send the same values.
     */
    public static OutPacket guildSearchResult(byte[] requestHeader, Collection<Guild> featured, Collection<Guild> guilds) {
        OutPacket outPacket = new OutPacket(OutHeader.GUILD_SEARCH_RESULT);
        outPacket.encodeArr(requestHeader);
        for (Collection<Guild> list : List.of(featured, guilds)) {
            outPacket.encodeInt(list.size());
            for (Guild g : list) {
                outPacket.encodeInt(g.getId());
                outPacket.encodeByte(g.getLevel());
                outPacket.encodeString(g.getName());
                outPacket.encodeString(g.getGuildLeader() == null ? "" : g.getGuildLeader().getName());
                outPacket.encodeShort(g.getMembers().size());
                outPacket.encodeShort(g.getMembers().isEmpty() ? 0 : g.getAverageMemberLevel());
                g.encodeSearchSettings(outPacket);
            }
        }
        return outPacket;
    }


    public static OutPacket allianceResult(AllianceResult ar) {
        OutPacket outPacket = new OutPacket(OutHeader.ALLIANCE_RESULT);

        outPacket.encode(ar);

        return outPacket;
    }

    public static OutPacket guildBBSResult(GuildBBSPacket gbp) {
        OutPacket outPacket = new OutPacket(OutHeader.GUILD_BBS_RESULT);

        outPacket.encode(gbp);

        return outPacket;
    }

    public static OutPacket flameWizardFlameWalkEffect(Char chr) {
        OutPacket outPacket = new OutPacket(OutHeader.FLAME_WIZARD_FLAME_WALK_EFFECT);

        outPacket.encodeInt(chr.getId());

        return outPacket;
    }

    public static OutPacket flameWizardFlareBlink(Char chr, Position newPosition, boolean used) {
        OutPacket outPacket = new OutPacket(OutHeader.FLAME_WIZARD_FLARE_BLINK);

        outPacket.encodeInt(chr.getId()); //chr
        outPacket.encodeByte(used); //used

        if (used) {

            //Blink - Clear + Teleport
            chr.write(FieldPacket.teleport(newPosition, chr));

        } else {

            //Blink - Set Position
            outPacket.encodeByte(used);
            outPacket.encodeShort(1);
            outPacket.encodePosition(newPosition); //2x encode Short (x/y)
            outPacket.encodePosition(new Position()); //2x encode Short (x/y)
        }

        return outPacket;
    }

    public static OutPacket friendResult(FriendResult friendResult) {
        OutPacket outPacket = new OutPacket(OutHeader.FRIEND_RESULT);

        friendResult.encode(outPacket);

        return outPacket;
    }


    // removed v188?
//    public static OutPacket loadAccountIDOfCharacterFriendResult(Set<Friend> friends) {
//        OutPacket outPacket = new OutPacket(OutHeader.LOAD_ACCOUNT_ID_OF_CHARACTER_FRIEND_RESULT);
//
//        outPacket.encodeInt(friends.size());
//        for(Friend fr : friends) {
//            outPacket.encodeInt(fr.getFriendID());
//            outPacket.encodeInt(fr.getFriendAccountID());
//        }
//
//        return outPacket;
//    }

    public static OutPacket skillSequenceSkills(SkillSequences.Store store) {
        OutPacket outPacket = new OutPacket(OutHeader.SKILL_SEQUENCE_SKILLS);
        store.encode(outPacket);
        return outPacket;
    }

    public static OutPacket macroSysDataInit(List<Macro> macros) {
        OutPacket outPacket = new OutPacket(OutHeader.MACRO_SYS_DATA_INIT);

        outPacket.encodeByte(macros.size());
        for (Macro macro : macros.stream().sorted(Comparator.comparingInt(Macro::getMacroPos)).collect(Collectors.toList())) {
            macro.encode(outPacket);
        }
        return outPacket;
    }

    /** Cards of the id owned after this one; the book only tracks that it is owned */
    private static final int MONSTER_BOOK_FIRST_CARD = 1;

    public static OutPacket monsterBookSetCard(int id) {
//        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_LIFE_INVITE_ITEM_RESULT);
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_BOOK_SET_CARD);

        outPacket.encodeByte(id > 0); // false -> already added msg
        if (id > 0) {
            outPacket.encodeInt(id);
            outPacket.encodeInt(MONSTER_BOOK_FIRST_CARD); // the client plays the first-card effect at count 1
        }

        return outPacket;
    }

    /** The active Inner Ability preset (every line) */
    public static OutPacket characterPotentialSet(Char chr) {
        return characterPotentialSet(chr, chr.getPotentialMan().getActivePreset());
    }

    /** v265: byte exclRequest, byte preset (0-2, the list it replaces), short count, lines */
    public static OutPacket characterPotentialSet(Char chr, int preset) {
        return characterPotentialSet(chr, preset, true);
    }

    /** exclRequest false answers a Circulator window pick (GMS sends 0 there) */
    public static OutPacket characterPotentialSet(Char chr, int preset, boolean exclRequest) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_POTENTIAL_SET);

        outPacket.encodeByte(exclRequest);
        outPacket.encodeByte(preset);
        encodePotentialList(outPacket, chr.getPotentialMan().getPotentials(preset));

        return outPacket;
    }

    /** Every preset's lines (the same block as the character data's) */
    public static OutPacket characterPotentialReset(Char chr) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_POTENTIAL_RESET);

        encodePotentialPresets(outPacket, chr);

        return outPacket;
    }

    public static void encodePotentialPresets(OutPacket outPacket, Char chr) {
        var cpm = chr.getPotentialMan();
        for (int p = 0; p < net.swordie.ms.client.character.potential.CharacterPotentialMan.PRESETS; p++) {
            encodePotentialList(outPacket, cpm.getPotentials(p));
        }
    }

    private static void encodePotentialList(OutPacket outPacket, List<CharacterPotential> lines) {
        outPacket.encodeShort(lines.size());
        for (CharacterPotential cp : lines) {
            cp.encode(outPacket);
        }
    }

    public static OutPacket characterPotentialChangePreset(int preset) {
        return characterPotentialChangePreset(preset, true);
    }

    /** The active Inner Ability preset; at login (exclRequest false) the client shows preset 1 until it gets this. */
    public static OutPacket characterPotentialChangePreset(int preset, boolean exclRequest) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_POTENTIAL_CHANGE_PRESET);

        outPacket.encodeByte(exclRequest);
        outPacket.encodeByte(preset);

        return outPacket;
    }

    private static OutHeader symbolResultHeader(int symbolId) {
        if (ItemConstants.isArcaneSymbol(symbolId)) {
            return OutHeader.ARCANE_SYMBOL_ENHANCE;
        }
        return ItemConstants.isGrandSymbol(symbolId) ? OutHeader.GRAND_SYMBOL_ENHANCE_RESULT
                : OutHeader.SACRED_SYMBOL_ENHANCE_RESULT;
    }

    /** The first int of SKIN_EQUIP_MESSAGE: 1 in every reply the skin window answers to */
    private static final int SKIN_MESSAGE_LEAD = 1;

    /**
     * A Sol Hecate skin worn or unlocked (272 0x1417063f0): 4 1, 4 mode, 4 family id. The client names the skin by
     * looking the id up in the family list (Etc/SolHekateSkin.img skin/n/name), so it takes the family, not a skin id.
     *
     * @param mode {@link net.swordie.ms.client.character.SolHecateSkins#SHOW_EQUIPPED},
     *             {@link net.swordie.ms.client.character.SolHecateSkins#SHOW_ENABLED} or
     *             {@link net.swordie.ms.client.character.SolHecateSkins#SHOW_OBTAINED}
     */
    public static OutPacket skinEquipMessage(int mode, int familyId) {
        OutPacket outPacket = new OutPacket(OutHeader.SKIN_EQUIP_MESSAGE);

        outPacket.encodeInt(SKIN_MESSAGE_LEAD);
        outPacket.encodeInt(mode);
        outPacket.encodeInt(familyId);

        return outPacket;
    }

    /** The Sol Hecate skin rows as a CharacterData of F80 alone: the skin window's lists change without a warp. */
    public static OutPacket solHecateSkinsUpdate(Char chr, List<SolHecateSkins.Entry> rows) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_DATA_UPDATE);
        CharEncoder.encodeV271SolHecateSkins(chr, outPacket, rows);
        return outPacket;
    }

    /** Ends a symbol merge or combine, after which the symbol window takes requests again. */
    public static OutPacket symbolResult(int symbolId, SymbolEnhanceMode mode) {
        OutPacket outPacket = new OutPacket(symbolResultHeader(symbolId));

        outPacket.encodeInt(mode.getVal());
        outPacket.encodeInt(0);

        return outPacket;
    }

    /** Tells the symbol window which worn symbol just levelled up. */
    public static OutPacket symbolLevelUpResult(int symbolId, int wornSlot) {
        OutPacket outPacket = new OutPacket(symbolResultHeader(symbolId));

        outPacket.encodeInt(SymbolEnhanceMode.LevelUp.getVal());
        outPacket.encodeInt(0);
        outPacket.encodeInt(wornSlot);

        return outPacket;
    }

    /**
     * The Circulator's before/after window: int count, {int skill, byte slv, byte key, byte grade}, int item,
     * FT, byte 1, byte preset, int. The player answers with USER_MIRACLE_CIRCULATOR_OPTION_REQUEST.
     */
    public static OutPacket miracleCirculatorResult(List<CharacterPotential> lines, int itemId, int preset) {
        OutPacket outPacket = new OutPacket(OutHeader.MIRACLE_CIRCULATOR_RESULT);

        outPacket.encodeInt(lines.size());
        for (CharacterPotential cp : lines) {
            outPacket.encodeInt(cp.getSkillID());
            outPacket.encodeByte(cp.getSlv());
            outPacket.encodeByte(cp.getKey());
            outPacket.encodeByte(cp.getGrade());
        }
        outPacket.encodeInt(itemId);
        outPacket.encodeFT(FileTime.currentTime());
        outPacket.encodeByte(true); // unknown, GMS sends 1
        outPacket.encodeByte(preset);
        outPacket.encodeInt(4);

        return outPacket;
    }

    /**
     * Black Rebirth Flame before/after window (type 1): byte 1, long SN, short pos, int flame, short tier,
     * byte n, n x long exGradeOption, then the new item. The player answers with
     * USER_MEMORIAL_EX_UPGRADE_ITEM_OPTION_REQUEST.
     */
    public static OutPacket memorialFlameResult(Equip equip, Equip result, int flameId, int tier) {
        return memorialFlameResult(equip, java.util.List.of(result), flameId, tier);
    }

    /** One result per reset; the window's pick is the result's index. */
    public static OutPacket memorialFlameResult(Equip equip, java.util.List<Equip> results, int flameId, int tier) {
        OutPacket outPacket = memorialFlame(MemorialFlameType.Window);

        outPacket.encodeByte(true); // unknown, GMS sends 1
        outPacket.encodeLong(equip.getId());
        outPacket.encodeShort(equip.getBagIndexWithEquipped());
        outPacket.encodeInt(flameId);
        outPacket.encodeShort(tier);
        outPacket.encodeByte(results.size());
        for (Equip result : results) {
            outPacket.encodeLong(result.getExGradeOption());
        }
        outPacket.encodeInt(0); // window type 0 (client 0x141a58bd0): the flame window
        outPacket.encodeByte(results.size());
        for (Equip result : results) {
            result.encode(outPacket);
        }

        return outPacket;
    }

    /** The flame a bonus-stat reset for mesos rolls like (v271; 0 = no meso reset). */
    public static OutPacket mesoFlameItem(int flameItemId) {
        OutPacket outPacket = new OutPacket(OutHeader.MESO_FLAME_ITEM);

        outPacket.encodeInt(flameItemId);

        return outPacket;
    }

    /**
     * Type 0: a flame was used without a keep/replace choice. Ends the Enhance window's Bonus Stats step (client
     * 0x145b20e20 -> event 0x20 -> 0x1422194e0); the window waits for it after a flame from the window.
     */
    public static OutPacket flameApplied() {
        return memorialFlame(MemorialFlameType.Applied);
    }

    /** Closes the Black Rebirth Flame window (type 2) */
    public static OutPacket memorialFlameClear() {
        return memorialFlame(MemorialFlameType.Clear);
    }

    /** Every BLACK_FLAME_OF_RESURRECTION_MODIFIED starts with its type; only Window has a body. */
    private static OutPacket memorialFlame(MemorialFlameType type) {
        OutPacket outPacket = new OutPacket(OutHeader.BLACK_FLAME_OF_RESURRECTION_MODIFIED);

        outPacket.encodeInt(type.getVal());

        return outPacket;
    }

    private static final int HONOR_ITEM_USE_SUCCESS = 0;

    public static OutPacket honorItemUseResult(int exp) {
        OutPacket out = new OutPacket(OutHeader.HONOR_ITEM_USE_RESULT);
        out.encodeInt(HONOR_ITEM_USE_SUCCESS);
        out.encodeInt(exp);
        return out;
    }

    public static OutPacket characterHonorExp(int exp) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_HONOR_EXP);

        outPacket.encodeInt(exp);

        return outPacket;
    }

    public static OutPacket cashPetPickUpOnOffResult(boolean on, boolean success) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_PET_PICK_UP_ON_OFF_RESULT);

        outPacket.encodeByte(on);
        outPacket.encodeByte(success);

        return outPacket;
    }

    /** GMS answers every title change with check false, whether a title was put on or taken off; true is its periodic title check. */
    public static OutPacket nickSkillExpired(boolean check) {
        OutPacket outPacket = new OutPacket(OutHeader.NICK_SKILL_EXPIRED);

        outPacket.encodeInt(check ? 1 : 0);

        return outPacket;
    }

    /** 272: the worn title changed; the client draws the new one (GMS: 0, previous title, title, after NICK_SKILL_EXPIRED). */
    public static OutPacket nickItemChanged(int previous, int nickItem) {
        OutPacket outPacket = new OutPacket(OutHeader.UNK_INTS_678);

        outPacket.encodeInt(NICK_ITEM_CHANGE_APPLIED);
        outPacket.encodeInt(previous);
        outPacket.encodeInt(nickItem);

        return outPacket;
    }

    public static OutPacket setSonOfLinkedSkillResult(LinkedSkillResultType lsrt, int sonID, String sonName,
                                                      int originalSkillID, String existingParentName) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_SON_OF_LINKED_SKILL_RESULT);

        outPacket.encodeInt(lsrt.getVal());
        outPacket.encodeInt(originalSkillID);
        switch (lsrt) {
            case SetSonOfLinkedSkillResult_Success:
                outPacket.encodeInt(sonID);
                outPacket.encodeString(sonName);
                break;
            case SetSonOfLinkedSkillResult_Fail_ParentAlreadyExist:
                outPacket.encodeString(existingParentName);
                outPacket.encodeString(sonName);
                break;
            case SetSonOfLinkedSkillResult_Fail_Unknown:
                break;
            case SetSonOfLinkedSkillResult_Fail_MaxCount:
                outPacket.encodeString(existingParentName);
                break;
            case SetSonOfLinkedSkillResult_Fail_DBRequestFail:
                break;
        }

        return outPacket;
    }

    public static OutPacket memorialCubeResult(Equip equip, MemorialCubeInfo mci) {
        OutPacket outPacket = new OutPacket(OutHeader.MEMORIAL_CUBE_RESULT);

        outPacket.encodeLong(equip.getSerialNumber());
        mci.encode(outPacket);
        outPacket.encodeInt(0); // v265

        return outPacket;
    }

    public static OutPacket rebirthFlameResult(int flameItemId, int equipPos, int b1) {
        OutPacket outPacket = new OutPacket(OutHeader.REBIRTH_FLAME_RESULT);

        outPacket.encodeInt(flameItemId);
        outPacket.encodeInt(equipPos);
        outPacket.encodeByte(b1);

        return outPacket;
    }

    public static OutPacket blackCubeResult(Equip equip, int cubeIndex, int remainingCount, MemorialCubeInfo mci) {
        return memorialCubeWindow(mci, 1);
    }

    public static OutPacket whiteCubeResult(Equip equip, int cubeIndex, MemorialCubeInfo mci) {
        return memorialCubeWindow(mci, 2);
    }

    /**
     * Before/after window (0x14552f2c0): memorial info (0x1406501e0), then int window type (1 potential,
     * 2 bonus potential) and that window's body (0x1416eea40): short, byte, 3 ints, byte n, n typed items (the
     * after state). The before state is the client's own copy of the equip. Answered with 382.
     * v271 (0x14062c930): the short is the BEFORE tier (1 rare .. 4 legendary). An AFTER card above it counts as a
     * rank-up (0x141a4e080), which disables Reset and warns when keeping BEFORE; 0 made every roll a rank-up.
     */
    public static OutPacket memorialCubeWindow(MemorialCubeInfo mci, int windowType) {
        OutPacket outPacket = new OutPacket(OutHeader.BLACK_CUBE_RESULT);

        mci.encode(outPacket);
        outPacket.encodeInt(windowType);
        Equip before = mci.getEquip();
        int grade = before == null ? 0 : windowType == 2 ? before.getBonusGrade() : before.getBaseGrade();
        outPacket.encodeShort(grade > 0 ? grade & 0xF : 0);
        outPacket.encodeByte(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(mci.getResultCount());
        for (int i = 0; i < mci.getResultCount(); i++) {
            mci.getResult(i).encode(outPacket);
        }

        return outPacket;
    }

    /** Closes the before/after window and clears the client's memorial info (0x14552f3c0, no body). */
    public static OutPacket memorialCubeClear() {
        return new OutPacket(OutHeader.MEMORIAL_CUBE_MODIFIED);
    }

    public static OutPacket broadcastMsg(BroadcastMsg broadcastMsg) {
        OutPacket outPacket = new OutPacket(OutHeader.BROADCAST_MSG);

        broadcastMsg.encode(outPacket);

        return outPacket;
    }

    public static OutPacket setAvatarMegaphone(Char chr, int megaItemId, List<String> lineList, boolean whisperIcon) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_AVATAR_MEGAPHONE);

        outPacket.encodeInt(megaItemId); // Avatar Megaphone Item ID
        outPacket.encodeString(chr.getName());

        for (String line : lineList) {
            outPacket.encodeString(line);
        }
        chr.encodeChatInfo(outPacket, lineList.toString().replace("[", "").replace("]", "").replace(",", "\r\n"));

        outPacket.encodeInt(chr.getChannel() - 1);
        outPacket.encodeByte(whisperIcon);

        chr.getAvatarData().getAvatarLook().encode(outPacket); // encode AvatarLook
        outPacket.encodeByte(0); // unknown, GMS sends 0

        return outPacket;
    }

    public static OutPacket receiveHyperStatSkillResetResult(int charID, boolean exclRequest, boolean success) {
        OutPacket outPacket = new OutPacket(OutHeader.RECEIVE_HYPER_STAT_SKILL_RESET_RESULT);

        outPacket.encodeByte(exclRequest);
        outPacket.encodeInt(charID);
        outPacket.encodeByte(success);

        return outPacket;
    }

    public static OutPacket mapTransferResult(MapTransferType mapTransferType, byte itemType, List<Integer> hyperrockfields) {
        OutPacket outPacket = new OutPacket(OutHeader.MAP_TRANSFER_RESULT);

        outPacket.encodeByte(mapTransferType.getVal()); // Map Transfer Type
        outPacket.encodeByte(itemType); // Item Type (5 = Cash)
        if (mapTransferType == MapTransferType.DeleteListSend || mapTransferType == MapTransferType.RegisterListSend) {
            for (int fieldid : hyperrockfields) {
                outPacket.encodeInt(fieldid); // Target Field ID
            }
        }

        return outPacket;
    }

    /**
     * A result lists (int, int) pairs when it names items or a full tab: each item a claim gave (one for a group,
     * every item of an exploration); NewMonsterAdded lists the mobs.
     */
    public static OutPacket monsterCollectionResult(MonsterCollectionResultType mcrt, List<Tuple<Integer, Integer>> pairs,
                                                    int... newMobIds) {
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_COLLECTION_RESULT);

        outPacket.encodeInt(mcrt.getVal());
        if (pairs != null && !pairs.isEmpty()) {
            outPacket.encodeInt(pairs.size());
            for (Tuple<Integer, Integer> pair : pairs) {
                outPacket.encodeInt(pair.getLeft());
                outPacket.encodeInt(pair.getRight());
            }
            return outPacket;
        }
        outPacket.encodeInt(0);
        int listed = mcrt == MonsterCollectionResultType.NewMonsterAdded ? newMobIds.length : 0;
        outPacket.encodeInt(listed);
        for (int i = 0; i < listed; i++) {
            outPacket.encodeInt(newMobIds[i]);
            outPacket.encodeByte(false);
        }

        return outPacket;
    }

    public static OutPacket weatherEffectNotice(WeatherEffNoticeType type, String text, int duration) {
        return weatherEffectNotice(type.getVal(), text, duration);
    }

    /** type from data (boss pattern files) */
    public static OutPacket weatherEffectNotice(int type, String text, int duration) {
        return weatherEffectNotice(type, text, duration, WeatherEffNoticeType.isForced(type));
    }

    /** forced: 272 0x145f43b10 opens the notice window for it; unforced shows only while one is already up */
    public static OutPacket weatherEffectNotice(WeatherEffNoticeType type, String text, int duration, boolean forced) {
        return weatherEffectNotice(type.getVal(), text, duration, forced);
    }

    private static OutPacket weatherEffectNotice(int type, String text, int duration, boolean forced) {
        OutPacket outPacket = new OutPacket(OutHeader.WEATHER_EFFECT_NOTICE);

        outPacket.encodeString(text); // Text
        outPacket.encodeInt(type); // Weather Notice Type
        outPacket.encodeInt(duration); // Duration in ms
        outPacket.encodeByte(forced);

        return outPacket;
    }

    public static OutPacket resultInstanceTable(String name, int type, int subType, boolean rightResult, int value) {
        OutPacket outPacket = new OutPacket(OutHeader.RESULT_INSTANCE_TABLE.getValue());

        outPacket.encodeString(name);
        outPacket.encodeInt(type); // nCount
        outPacket.encodeInt(subType);
        outPacket.encodeByte(rightResult);
        outPacket.encodeInt(value);

        return outPacket;
    }

    /**
     * Creates a packet to indicate the golden hammer is finished.
     *
     * @param returnResult See below
     * @param result       when returnResult is:
     *                     0 or 1:
     *                     Anything: Golden hammer refinement applied
     *                     2:
     *                     0: Increased available upgrade by 1
     *                     1: Refining using golden hammer failed
     *                     3:
     *                     1: Item is not upgradable
     *                     2: 2 upgrade increases have been used already
     *                     3: You can't vicious hammer non-horntail necklace
     * @param upgradesLeft amount of upgrades left. NOTE: ((v9 >> 8) & 0xFF) - v9 + 2) (where v9 = upgradesLeft)
     * @return the created packet
     */
    public static OutPacket goldHammerItemUpgradeResult(GoldHammerResult returnResult, int result, int upgradesLeft) {
        OutPacket outPacket = new OutPacket(OutHeader.GOLD_HAMMER_ITEM_UPGRADE_RESULT);

        outPacket.encodeByte(true);
        outPacket.encodeByte(returnResult.getVal());
        outPacket.encodeInt(result);
        if (returnResult == GoldHammerResult.Success) {
            outPacket.encodeInt(upgradesLeft);
        }

        return outPacket;
    }

    public static OutPacket returnToCharacterSelect() {
        return new OutPacket(OutHeader.RETURN_TO_CHARACTER_SELECT);
    }

    public static OutPacket returnToTitle() {
        return new OutPacket(OutHeader.RETURN_TO_TITLE);
    }

    public static OutPacket keptBuffSkillSet(int[] skillIds) {
        OutPacket outPacket = new OutPacket(OutHeader.KEPT_BUFF_SKILL_SET);
        outPacket.encodeInt(skillIds.length);
        for (int skillId : skillIds) {
            outPacket.encodeInt(skillId);
        }
        return outPacket;
    }

    public static OutPacket characterCreateTime(FileTime createdTime) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_CREATE_TIME);
        outPacket.encodeFT(createdTime);
        return outPacket;
    }

    /** Sets the client's clock, as SET_FIELD's first FILETIME does (same client setter). */
    public static OutPacket serverTime() {
        return serverTime(FileTime.currentTime());
    }

    public static OutPacket serverTime(FileTime now) {
        OutPacket outPacket = new OutPacket(OutHeader.GET_SERVER_TIME);
        outPacket.encodeFT(now);
        return outPacket;
    }

    public static OutPacket townPortal(TownPortal townPortal) {
        OutPacket outPacket = new OutPacket(OutHeader.TOWN_PORTAL); // As a response to Enter_TP_Request, creates the Door in the TownField

        if (townPortal == null) { // no door
            outPacket.encodeInt(GameConstants.NO_MAP_ID);
            outPacket.encodeInt(GameConstants.NO_MAP_ID);
            return outPacket;
        }
        outPacket.encodeInt(townPortal.getTownFieldId()); // townFieldId
        outPacket.encodeInt(townPortal.getFieldFieldId()); // field FieldId
        // the client reads the rest only when both field ids are real
        if (townPortal.getTownFieldId() != GameConstants.NO_MAP_ID && townPortal.getFieldFieldId() != GameConstants.NO_MAP_ID) {
            outPacket.encodeInt(townPortal.getSkillid()); // Skill Id
            // where the door stands in the field: the town twin sends the player back there
            Position fieldPos = townPortal.getFieldPosition();
            outPacket.encodePosition(fieldPos != null ? fieldPos : new Position());
        }

        return outPacket;
    }

    public static OutPacket screenMessage(String text) {
        OutPacket outPacket = new OutPacket(OutHeader.SCREEN_MSG);
        outPacket.encodeString(text);
        return outPacket;
    }

    public static OutPacket givePopularityResult(PopularityResultType prType, Char targetChr, int newFame, boolean inc) {
        OutPacket outPacket = new OutPacket(OutHeader.GIVE_POPULARITY_RESULT);

        outPacket.encodeByte(prType.getVal());

        switch (prType) {
            case Success:
                outPacket.encodeString(targetChr.getName());
                outPacket.encodeByte(inc); // true = fame  |  false = defame
                outPacket.encodeInt(newFame);
                break;

            case InvalidCharacterId:
            case LevelLow:
            case AlreadyDoneToday:
            case AlreadyDoneTarget:
                break;

            case Notify:
                outPacket.encodeString(targetChr.getName());
                outPacket.encodeByte(inc); // true = fame  |  false = defame
                break;
        }

        return outPacket;
    }

    public static OutPacket randomPortalNotice(RandomPortal randomPortal) {
        OutPacket outPacket = new OutPacket(OutHeader.RANDOM_PORTAL_NOTICE);

        outPacket.encodeByte(randomPortal.getAppearType().getVal());
        outPacket.encodeInt(randomPortal.getField().getId());

        return outPacket;
    }

    /** The client closes both Surprise Mission windows (v271 0x145abad40 reads more only for types 1 and 3). */
    public static OutPacket randomMissionClose() {
        OutPacket outPacket = new OutPacket(OutHeader.RANDOM_MISSION_RESULT);
        outPacket.encodeInt(RandomMissionType.Close.getVal());
        return outPacket;
    }

    public static OutPacket matrixUpdate(Char chr, boolean update, int type, int typeArg) {
        if (net.swordie.ms.ServerSettings.getBoolean("test.v271Matrix", true)) {
            return net.swordie.ms.client.character.skills.vmatrix.V271Matrix.update(chr); // v271 core map
        }
        OutPacket outPacket = new OutPacket(OutHeader.MATRIX_UPDATE);

        List<MatrixRecord> matrixRecords = chr.getSortedMatrixRecords();
        outPacket.encodeInt(matrixRecords.size());
        for (MatrixRecord mr : matrixRecords) {
            outPacket.encode(mr);
        }

        outPacket.encodeInt(GameConstants.MAX_NODE_SLOTS);
        for (int i = 0; i < GameConstants.MAX_NODE_SLOTS; i++) {
            MatrixRecord mr = chr.getMatrixRecordByPosition(i);
            MatrixSlot ms = chr.getMatrixSlotByPosition(i);
            outPacket.encodeInt(mr != null ? matrixRecords.indexOf(mr) : -1); // nodeID
            outPacket.encodeInt(i); // matrix Slot position
            outPacket.encodeInt(ms.getEnhancementLv()); // slot enhancement level
            outPacket.encodeByte(ms.isUnlockedByPurchase()); // bShow Unlocked Symbol
        }

        outPacket.encodeByte(update);
        if (update) {
            outPacket.encodeInt(type);
            if (type == MatrixUpdateRequest.Activate.getVal()) {
                outPacket.encodeInt(typeArg);
            }
        }

        return outPacket;
    }

    /** The level a node starts at (the bulk result sends each node's own level in the same place) */
    private static final int NEW_NODE_LEVEL = 1;

    public static OutPacket nodestoneOpenResult(MatrixRecord mr) {
        OutPacket outPacket = new OutPacket(OutHeader.NODE_STONE_OPEN_RESULT);

        outPacket.encodeInt(mr.getIconID());
        outPacket.encodeInt(NEW_NODE_LEVEL);
        outPacket.encodeInt(mr.getSkillID1());
        outPacket.encodeInt(mr.getSkillID2());
        outPacket.encodeInt(mr.getSkillID3());
        outPacket.encodeInt(0); // ?

        return outPacket;
    }

    public static OutPacket nodestoneBulkResult(java.util.List<MatrixRecord> records) {
        OutPacket outPacket = new OutPacket(OutHeader.NODESTONE_RESULT_BULK);

        outPacket.encodeInt(records.size()); // number shown in the result window (0 = none)
        outPacket.encodeInt(records.size());
        for (MatrixRecord mr : records) {
            outPacket.encodeInt(mr.getIconID());
            outPacket.encodeInt(mr.getSlv());
            outPacket.encodeInt(mr.getSkillID1());
            outPacket.encodeInt(mr.getSkillID2());
            outPacket.encodeInt(mr.getSkillID3());
        }

        return outPacket;
    }

    public static OutPacket nodeEnhanceResult(int pos, int expGained, int oldSlv, int newSlv) {
        OutPacket outPacket = new OutPacket(OutHeader.NODE_ENHANCE_RESULT);

        outPacket.encodeInt(pos);
        outPacket.encodeInt(expGained);
        outPacket.encodeInt(oldSlv);
        outPacket.encodeInt(newSlv);

        return outPacket;
    }

    public static OutPacket nodeDisassembleResult(int shardsGained) {
        OutPacket outPacket = new OutPacket(OutHeader.NODE_DISASSEMBLE_RESULT);

        outPacket.encodeInt(shardsGained);

        return outPacket;
    }

    public static OutPacket nodeCraftResult(MatrixRecord mr, int quantity) {
        OutPacket outPacket = new OutPacket(OutHeader.NODE_CRAFT_RESULT);

        outPacket.encodeInt(mr.getIconID());
        outPacket.encodeInt(NEW_NODE_LEVEL);
        outPacket.encodeInt(mr.getSkillID1());
        outPacket.encodeInt(mr.getSkillID2());
        outPacket.encodeInt(mr.getSkillID3());
        outPacket.encodeInt(quantity);

        return outPacket;
    }

    private static final AtomicInteger ANTI_MACRO_TEST_ID = new AtomicInteger();

    public static OutPacket antiMacroResult(final byte[] image,
                                            AntiMacro.AntiMacroResultType notificationType,
                                            AntiMacro.AntiMacroType antiMacroType,
                                            int subType) {
        return antiMacroResult(image, notificationType, antiMacroType.getVal(), subType, "",
                ANTI_MACRO_TEST_ID.incrementAndGet(), Util.getRandom(Integer.MAX_VALUE - 1),
                Util.getRandom(Integer.MAX_VALUE - 1));
    }

    /**
     * The Lie Detector window (result 8, with the image) or a result line (pass, fail, ...), as on GMS: no signature
     * blocks, then the secure buffer with the result, the test type, the sub type and a character name; the window adds
     * the image and a second secure buffer with the test id. A result packet ends after the first secure buffer.
     */
    public static OutPacket antiMacroResult(byte[] image, AntiMacro.AntiMacroResultType notificationType,
                                            int antiMacroType, int subType, String name,
                                            int testId, int key, int testIdKey) {
        OutPacket outPacket = new OutPacket(OutHeader.ANTI_MACRO_RESULT);
        outPacket.encodeByte(false); // non-zero: two 128-byte blocks the client checks before the rest

        var secureOutPacket = new OutPacket();
        secureOutPacket.encodeInt(notificationType.getVal());
        secureOutPacket.encodeInt(antiMacroType);
        secureOutPacket.encodeInt(subType);
        secureOutPacket.encodeString(name);
        outPacket.encodeSecureBuffer(key, secureOutPacket.getData());

        if (notificationType == AntiMacro.AntiMacroResultType.AntiMacroRes) {
            outPacket.encodeByte(false); // 0 as on GMS
            outPacket.encodeInt(image.length);
            outPacket.encodeArr(image);
            var idOutPacket = new OutPacket();
            idOutPacket.encodeInt(testId);
            outPacket.encodeSecureBuffer(testIdKey, idOutPacket.getData());
        }
        return outPacket;
    }

    public static OutPacket setPassenserRequest(int requestorChrId) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_PASSENGER_REQUEST);

        outPacket.encodeInt(requestorChrId);

        return outPacket;
    }

    public static OutPacket platformarEnterResult(boolean wrap) {
        OutPacket outPacket = new OutPacket(OutHeader.PLATFORMAR_ENTER_RESULT);

        outPacket.encodeByte(wrap);

        return outPacket;
    }

    public static OutPacket platformarOxyzen(int oxyzen) {
        OutPacket outPacket = new OutPacket(OutHeader.PLATFORMAR_OXYZEN);

        outPacket.encodeInt(oxyzen); // casted to long in client side

        return outPacket;
    }

    public static OutPacket dragonBallUpdate() {
        OutPacket outPacket = new OutPacket(OutHeader.DRAGON_BALL_UPDATE);

        outPacket.encodeInt(0);
        outPacket.encodeByte(0);
        outPacket.encodeByte(0);
        outPacket.encodeByte(0);
        outPacket.encodeInt(0);

        return outPacket;
    }

    public static OutPacket scrollUpgradeFeverTime(int state) {
        OutPacket outPacket = new OutPacket(OutHeader.SCROLL_UPGRADE_FEVER_TIME);

        outPacket.encodeInt(state);

        return outPacket;
    }

    /** The cooldown of an item id (no serial: the client keys it by the id and draws it from the world's PotionCooltime). */
    public static OutPacket setItemCoolTime(ItemCoolTimes.Mode mode, int itemId) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_ITEM_COOL_TIME);
        outPacket.encodeByte(mode.getVal());
        outPacket.encodeInt(itemId);
        outPacket.encodeLong(ITEM_COOL_TIME_NO_SERIAL);
        return outPacket;
    }

    /** 272: empty; the client keeps no handler for it (see OutHeader). */
    public static OutPacket channelTenMinuteTick() {
        return new OutPacket(OutHeader.CHANNEL_TEN_MINUTE_TICK);
    }

    /** 272: empty; the client clears two of its tables and restarts their timer (see OutHeader). */
    public static OutPacket cacheResetTick() {
        return new OutPacket(OutHeader.CACHE_RESET_TICK);
    }

    /** Empty; the client answers In CLIENT_STATE_CHECK_REPLY. */
    public static OutPacket clientStateCheck() {
        return new OutPacket(OutHeader.CLIENT_STATE_CHECK);
    }

    public static OutPacket setMaplePoints(int maplePoints) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_MAPLE_POINT);

        outPacket.encodeByte(true); // v271: true = the balance the UI shows (false sets a second, hidden one)
        outPacket.encodeInt(maplePoints);

        return outPacket;
    }

    public static OutPacket linkSkillResult(int skillID, LinkSkillResult lsr) {
        OutPacket outPacket = new OutPacket(OutHeader.LINK_SKILL_RESULT);

        // v265 reads one int message code (0x141e07690): 0 none, 1 error, 2 no more skills, 3 same skill,
        // 4 preset applied, 5 cannot change, 6 not right now, 7 not here
        int code = switch (lsr) {
            case Unlink_Success, Link_Success -> 0;
            case SkillLimitHit -> 2;
            case AlreadyTransferred -> 3;
            case UnableToActivate -> 6;
            case InvalidRequest -> 7;
            default -> 1;
        };
        outPacket.encodeInt(code);

        return outPacket;
    }

    public static OutPacket unlinkedSkillInfo(LinkSkill linkSkill) {
        return unlinkedSkillInfo(Collections.singleton(linkSkill));
    }

    public static OutPacket unlinkedSkillInfo(Set<LinkSkill> linkSkills) {
        OutPacket outPacket = new OutPacket(OutHeader.UNLINKED_SKILL_INFO);

        outPacket.encodeInt(linkSkills.size());
        for (LinkSkill ls : linkSkills) {
            outPacket.encodeInt(ls.getLinkSkillID());
            outPacket.encodeInt(ls.getOriginID());
        }

        return outPacket;
    }

    public static OutPacket linkedSkillInfo(Char chr, LinkSkill linkSkill) {
        // v265 link skills are presets (LinkedSkillInfoType), then a byte preset, ...
        return linkedSkillPreset(LinkedSkillInfoType.Add, LinkSkillsModule.appliedPreset(chr),
                Collections.singletonList(linkSkill.getLinkSkillID()));
    }

    /** Own link changed (level up, job change): (char id, origin skill, level, its link id). */
    public static OutPacket linkedSkillOwnInfo(int charId, int originSkillId, int level, int removeFromPresets) {
        OutPacket outPacket = startLinkedSkillInfo(LinkedSkillInfoType.Own);

        outPacket.encodeInt(charId);
        outPacket.encodeInt(originSkillId);
        outPacket.encodeInt(level);
        outPacket.encodeInt(removeFromPresets);

        return outPacket;
    }

    public static OutPacket linkedSkillPreset(int type, int preset, List<Integer> skillIds) {
        return linkedSkillPreset(LinkedSkillInfoType.getByVal(type), preset, skillIds);
    }

    /** Every LINKED_SKILL_INFO starts with its type. */
    private static OutPacket startLinkedSkillInfo(LinkedSkillInfoType type) {
        OutPacket outPacket = new OutPacket(OutHeader.LINKED_SKILL_INFO);

        outPacket.encodeInt(type.getVal());

        return outPacket;
    }

    public static OutPacket linkedSkillPreset(LinkedSkillInfoType type, int preset, List<Integer> skillIds) {
        OutPacket outPacket = startLinkedSkillInfo(type);

        outPacket.encodeByte(preset);
        if (type == LinkedSkillInfoType.SetPreset) {
            outPacket.encodeInt(skillIds == null ? 0 : skillIds.size());
            if (skillIds != null) {
                for (int id : skillIds) {
                    outPacket.encodeInt(id);
                }
            }
        } else if (type == LinkedSkillInfoType.Add || type == LinkedSkillInfoType.Remove) {
            outPacket.encodeInt(skillIds == null || skillIds.isEmpty() ? 0 : skillIds.get(0));
        }

        return outPacket;
    }

    public static OutPacket towerChairSettingResult() {
        OutPacket outPacket = new OutPacket(OutHeader.TOWER_CHAIR_SETTING_RESULT);

        return outPacket;
    }

    public static OutPacket unionPresetInfoResult(int preset, boolean unlocked, UnionBoard ub) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_PRESET_INFO_RESULT);

        outPacket.encodeInt(preset);
        outPacket.encodeByte(unlocked);
        if (unlocked) {
            outPacket.encode(ub);
        }

        return outPacket;
    }

    /** Empty boss reward storage (inventory Boss Rewards panel): 5 item groups and the record list, all count 0. */
    public static OutPacket emptyBossRewardStorage() {
        return bossRewardStorage(List.of());
    }

    /** The reward storage's item groups in the client's order (272 0x1407d6a30: 5 lists, then the records). */
    private static final List<InvType> REWARD_STORAGE_GROUPS = Arrays.asList(InvType.EQUIPPED, InvType.EQUIP,
            InvType.CONSUME, InvType.ETC, InvType.INSTALL);
    /** An item's kind byte (272 0x1407ea030: 1 is a flag of its own, 2 and 3 kinds); 2 for the Battlesim's items */
    public static final byte TRAINING_GROUND_ITEM = 2;

    public static boolean fitsRewardStorage(Item item) {
        return item.getInvType() != InvType.EQUIPPED && REWARD_STORAGE_GROUPS.contains(item.getInvType());
    }

    /** The reward storage, each item in its tab's group, with no records. */
    public static OutPacket bossRewardStorage(List<Item> items) {
        OutPacket outPacket = new OutPacket(OutHeader.BOSS_REWARD_STORAGE);
        for (InvType group : REWARD_STORAGE_GROUPS) {
            List<Item> inGroup = items.stream().filter(item -> item.getInvType() == group).toList();
            outPacket.encodeInt(inGroup.size());
            for (Item item : inGroup) {
                outPacket.encodeByte(TRAINING_GROUND_ITEM);
                outPacket.encodeByte(true);
                outPacket.encode(item);
            }
        }
        outPacket.encodeInt(0);
        return outPacket;
    }

    public static OutPacket powerCrystalInfo(List<Item> powerCrystals) {
        OutPacket outPacket = new OutPacket(OutHeader.POWER_CRYSTAL_INFO);
        outPacket.encodeInt(powerCrystals.size());
        for(Item item : powerCrystals) {
            PowerCrystal powerCrystal = item.getPowerCrystalInfo();
            outPacket.encodeLong(item.getId());
            outPacket.encodeInt(powerCrystal.getBossId());
            outPacket.encodeInt(powerCrystal.getPlayerCount());
            outPacket.encodeLong(powerCrystal.getPrice());
            outPacket.encodeLong(0); // unknown, GMS sends 0
            outPacket.encodeFT(powerCrystal.getObtainedDate());
        }
        return outPacket;
    }

    /** The error code both error answers send */
    private static final int FIRST_ENTER_ERROR_TYPE = 101;

    /** The gift list sends each gift with its four dates (bit 1) and its description (bit 8) */
    private static final int GIFT_LIST_MASK = 9;

    /**
     * The gift box: the list (Load_Items), the answer to a claim (claimed: the gift, which the client takes off its
     * list; the point answer finds it by its index, the others by the key the list sent last in each gift, the gift's
     * id here) or an error. The client clears its list on each Load_Items and then reads every gift.
     */
    public static OutPacket firstEnterReward(Set<FirstEnterReward> firstEnterRewards, FirstEnterRewardPacketType type,
                                             FirstEnterReward claimed) {
        OutPacket outPacket = new OutPacket(OutHeader.FIRST_ENTER_REWARD);
        outPacket.encodeByte((byte)type.getVal());
        int id = claimed == null ? 0 : (int) claimed.getId();
        int amount = claimed == null ? 0 : claimed.getQuantity();
        switch (type) {
            case Load_Items:
                outPacket.encodeLong(0); // unknown, the client keeps it with the list
                outPacket.encodeInt(firstEnterRewards.size());
                for (FirstEnterReward firstEnterReward : firstEnterRewards) {
                    encodeGift(outPacket, firstEnterReward, GIFT_LIST_MASK);
                }
                break;
            case Nx_Claimed:
                outPacket.encodeInt(id);
                outPacket.encodeInt(amount); // the points, in the notice
                break;
            case Item_Claimed:
            case Cash_Item_Claimed:
                outPacket.encodeInt(id);
                outPacket.encodeInt(id); // key
                break;
            case Meso_Claimed:
            case Exp_Claimed:
                outPacket.encodeInt(id);
                outPacket.encodeLong(amount); // the mesos or EXP, in the notice
                outPacket.encodeInt(id); // key
                break;
            case Error:
                outPacket.encodeByte(FIRST_ENTER_ERROR_TYPE); // 102, 103 and 104 have their own notice, others the general one
                break;
            case Error2:
                outPacket.encodeByte(FIRST_ENTER_ERROR_TYPE); // 0, 33 and 164 have their own notice, others the general one
                break;
            case Meso_Error:
            case Exp_Error:
            case Time_Expired:
                break;
        }
        return outPacket;
    }

    /**
     * One gift, as the client reads it in the list (mask 9) and sends it back with a claim (mask 0). Bit 2 (six ints
     * and three strings) and bit 4 (a long text) are not used by the list.
     */
    static void encodeGift(OutPacket outPacket, FirstEnterReward gift, int mask) {
        FirstEnterRewardType type = gift.getRewardType();
        outPacket.encodeInt((int) gift.getId());
        if ((mask & 1) != 0) {
            for (int i = 0; i < 4; i++) {
                outPacket.encodeFT(gift.getExpireTime());
            }
        }
        boolean item = type == FirstEnterRewardType.CashItem || type == FirstEnterRewardType.GameItem;
        outPacket.encodeInt(type.getVal());
        outPacket.encodeInt(item ? gift.getItemId() : 0);
        outPacket.encodeInt(item ? gift.getQuantity() : 0);
        outPacket.encodeInt(0); // unknown
        outPacket.encodeFT(gift.getExpireTime());
        outPacket.encodeInt(0); // Cash Shop item number: for a cash gift the client takes its count from that item
        outPacket.encodeInt(type == FirstEnterRewardType.MaplePoints ? gift.getQuantity() : 0);
        outPacket.encodeLong(type == FirstEnterRewardType.Meso ? gift.getQuantity() : 0);
        outPacket.encodeLong(type == FirstEnterRewardType.Exp ? gift.getQuantity() : 0);
        outPacket.encodeInt(0); // unknown
        outPacket.encodeInt(0); // unknown
        outPacket.encodeString(""); // up to 100 characters
        outPacket.encodeString(""); // up to 50 characters
        outPacket.encodeString(""); // up to 50 characters
        if ((mask & 8) != 0) {
            outPacket.encodeString(gift.getDescription());
        }
        outPacket.encodeInt(0); // 0 = can be claimed (as in older clients)
        outPacket.encodeInt((int) gift.getId()); // key the claim answers name
    }

    public static OutPacket emoticonResult(EmoticonResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.EMOTICON_RESULT);
        result.encode(outPacket);
        return outPacket;
    }

    public static OutPacket updateDBChar(Char chr, DBChar mask) {
        OutPacket outPacket = new OutPacket(OutHeader.UPDATE_DBCHAR);

        var bool = true;
        outPacket.encodeByte(bool);
        if (bool) {
            CharEncoder.encode(chr, outPacket, mask);
        }

        return outPacket;
    }

    private static final int DIRE_WOLF_CURSE_DURATION = 10000;

    public static OutPacket aranDireWolfCurse(Map<Mob, Integer> mobs) {
        OutPacket outPacket = new OutPacket(OutHeader.ARAN_DIRE_WOLF_CURSE);

        outPacket.encodeInt(mobs.size());
        for (var entry : mobs.entrySet()) {
            var mob = entry.getKey();
            var direWolfCurseCount = entry.getValue();

            outPacket.encodeInt(mob.getObjectId());
            outPacket.encodeInt(direWolfCurseCount);
            outPacket.encodeInt(DIRE_WOLF_CURSE_DURATION);
        }

        return outPacket;
    }

    /** The uses a boss run gives each 6th job Ascent skill (its Skill.wz 6thCount); the client counts them down. */
    public static OutPacket sixthSkillCount(Map<Integer, Integer> counts) {
        return sixthSkillCount(OutHeader.SIXTH_SKILL_COUNT, counts);
    }

    /** The client's second use-count map (skills with another count than 6thCount); GMS sends it empty. */
    public static OutPacket sixthSkillCountOther(Map<Integer, Integer> counts) {
        return sixthSkillCount(OutHeader.SIXTH_SKILL_COUNT_OTHER, counts);
    }

    /**
     * The block the client reads after a field change: 0 outside boss runs; in a boss run's maps 1 and the boss field
     * block. Its third flag lets the client count Ascent uses down and show what's left; only that flag is set (GMS
     * also sets the others with the boss record keys).
     */
    public static OutPacket bossFieldInfo(boolean bossRun, int fieldId) {
        OutPacket outPacket = new OutPacket(OutHeader.ACHIEVEMENT_UPDATE);
        outPacket.encodeByte(bossRun);
        if (!bossRun) {
            return outPacket;
        }
        outPacket.encodeString(""); // boss record key
        outPacket.encodeString(""); // its prefix
        outPacket.encodeByte(false); // unknown flag, GMS sends 0
        outPacket.encodeByte(false); // record window (on with a record key)
        outPacket.encodeByte(true); // Ascent use counter
        outPacket.encodeByte(false); // unknown flag, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown flag, GMS sends 0
        outPacket.encodeByte(false); // unknown flag, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // int list count
        outPacket.encodeInt(0); // int map count
        outPacket.encodeInt(fieldId);
        outPacket.encodeString(""); // run id
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown flag, GMS sends 0
        return outPacket;
    }

    private static OutPacket sixthSkillCount(OutHeader header, Map<Integer, Integer> counts) {
        OutPacket outPacket = new OutPacket(header.getValue());

        outPacket.encodeInt(counts.size());
        for (var entry : counts.entrySet()) {
            outPacket.encodeInt(entry.getKey());
            outPacket.encodeInt(entry.getValue());
        }

        return outPacket;
    }

    // uses left per skill, for skills limited to n uses per Adrenaline Rush / Adrenal Awakening
    public static OutPacket skillUseCount(boolean reset, Map<Integer, Integer> counts) {
        OutPacket outPacket = new OutPacket(OutHeader.SKILL_USE_COUNT);

        outPacket.encodeByte(reset);
        outPacket.encodeInt(counts.size());
        for (var entry : counts.entrySet()) {
            outPacket.encodeInt(entry.getKey());
            outPacket.encodeInt(entry.getValue());
        }

        return outPacket;
    }

    private static final int EMPTY_ITEM_LIST = 0;

    public static OutPacket updateVoyageInfo(VoyageInfoType type, Vessel vessel) {
        return updateVoyageInfo(type, vessel, false, 0);
    }

    public static OutPacket updateVoyageInfo(VoyageInfoType type, int routeId) {
        return updateVoyageInfo(type, null, false, routeId);
    }

    public static OutPacket updateVoyageInfo(VoyageInfoType type, Vessel vessel, boolean isInParty, int routeId) {
        return updateVoyageInfo(type, vessel, isInParty, routeId, FileTime.currentTime());
    }

    public static OutPacket updateVoyageInfo(VoyageInfoType type, Vessel vessel, boolean isInParty, int routeId,
                                             FileTime vesselTime) {
        OutPacket outPacket = new OutPacket(OutHeader.UPDATE_VOYAGE_INFO);

        outPacket.encodeByte(type.getVal());
        switch (type) {
            // More unknown/unhandled VoyageInfoTypes
            case UpdateInventoryInfo:
                // the client reader (272.3 0x145f90760) reads the party byte, one more byte and then an item list;
                // nothing sends this yet, so the list goes out empty (a 0 count)
                outPacket.encodeByte(isInParty);
                outPacket.encodeByte(true);
                outPacket.encodeInt(EMPTY_ITEM_LIST);
                break;
            case UpdateVesselInfo:
            case UpdateVesselInfo_2:
                var encodeVesselInfo = true;
                outPacket.encodeByte(encodeVesselInfo);
                if (encodeVesselInfo) {
                    vessel.encode(outPacket, vesselTime);
                }
                break;
            case UnlockVoyageRoute:
                outPacket.encodeByte(true);
                outPacket.encodeByte(routeId);
                break;
        }

        return outPacket;
    }

    // Used to unlock Ayame skills
    public static OutPacket setRolePlayingCharacterInfo(RolePlayingType type, boolean transferField) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_ROLE_PLAYING_CHARACTER_INFO);

        outPacket.encodeInt(type.getVal());
        outPacket.encodeByte(transferField);

        return outPacket;
    }

    public static OutPacket blackList(BlackListTabType tab, BlackListResult result, BlackListEntry entry, List<BlackListEntry> entries) {
        OutPacket outPacket = new OutPacket(OutHeader.BLACK_LIST);

        outPacket.encodeByte(tab.ordinal()); // Individual = 0 | Guild = 1
        outPacket.encodeByte(result.getVal()); // BlackListResult Type

        switch (result) {
            case BlackListInsertRequestDone: // BlackListInsertRequestDone
            case BlackListDeleteRequestDone: // BlackListDeleteRequestDone
                outPacket.encodeString(entry.getTargetName()); // Target IGN
                if (tab.equals(BlackListTabType.Individual)) {
                    outPacket.encodeString(entry.getNickName()); // Target Nickname (?)
                    outPacket.encodeInt(entry.getChrId()); // Target Chr Id
                    outPacket.encodeInt(entry.getChrId()); // the client finds the entry by this int to remove it
                    outPacket.encodeString(""); // unknown
                } else if (tab.equals(BlackListTabType.Guild)) {
                    outPacket.encodeInt(entry.getGuildId()); // Guild Id
                }
                break;
            case EncodeBlackListView:
                if (tab.equals(BlackListTabType.Individual)) {
                    outPacket.encodeShort(entries.size());

                    for (var e : entries) {
                        outPacket.encodeString(e.getTargetName());
                        outPacket.encodeString(e.getNickName());
                        outPacket.encodeInt(e.getChrId());
                        outPacket.encodeInt(e.getChrId()); // the client finds the entry by this int to remove it
                        outPacket.encodeString(""); // unknown
                    }
                } else if (tab.equals(BlackListTabType.Guild)) {
                    // 272 0x141399770: id before name, unlike the add and remove replies
                    outPacket.encodeShort(entries.size());
                    for (var e : entries) {
                        outPacket.encodeInt(e.getGuildId());
                        outPacket.encodeString(e.getTargetName());
                    }
                }
                break;
            case FailedRequest: // Failed to make the request. Please try again later.
                break;
            case CharacterNotInList: // This character isn't on the list yet.
                break;
            case CannotAddAdminCharacter: // You cannot add the Administrator character as your friend.
            case CannotAddSelf:
                break;
            case IsAlreadyRegistered: // {0} already has their {1} registered.
                outPacket.encodeString(entry.getTargetName());
                outPacket.encodeString(entry.getNickName());
                break;
            case IsAlreadyBeingUsed: // {1} is already being used.
                outPacket.encodeString(entry.getTargetName());
                outPacket.encodeString(entry.getNickName());
                break;
            case IsInFriendList: // {0} is already on your friends list. Remove them and try again.
            case IsInFriendList2: // {0} is already on your friends list. Remove them and try again.
                outPacket.encodeString(entry.getTargetName()); // Target IGN
                outPacket.encodeString(entry.getNickName()); // Target Nickname (?)
                outPacket.encodeInt(entry.getChrId()); // Target Chr Id
                outPacket.encodeInt(0); // ? Target Account Id (??)
                break;
        }

        return outPacket;
    }

    public static OutPacket fieldSetVariable(String key, String value) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_SET_VARIABLE);

        outPacket.encodeString(key);
        outPacket.encodeString(value);

        return outPacket;
    }

    public static OutPacket cashShopPreviewInfo(Map<Integer, Collection<Integer>> items) {
        OutPacket outPacket = new OutPacket(OutHeader.CASH_SHOP_PREVIEW_INFO);

        outPacket.encodeByte(0); // v265: first section (byte n, n x {1, [4, 1 n, ...]}), none
        // v271 (0x1459dd310): per box 4 item, 1, 2 n {4 male}, 2 n {4 female}; v265 had a leading 1 and (4 4) pairs
        outPacket.encodeByte(items.size());
        items.forEach((cashItem, itemList) -> {
            outPacket.encodeInt(cashItem);
            outPacket.encodeByte(0); // ?

            outPacket.encodeShort(itemList.size());
            for (var item : itemList) {
                outPacket.encodeInt(item);
            }
            outPacket.encodeShort(itemList.size());
            for (var item : itemList) {
                outPacket.encodeInt(item);
            }
        });

        outPacket.encodeByte(0); // second box list, same shape: none
        outPacket.encodeInt(0); // third list (item, two longs, nested lists): none

        return outPacket;
    }

    /** The pages a register request changed and the souls it took; no souls makes the client say nothing went in. */
    public static OutPacket changeSoulCollectionResult(List<SoulCollectionEntry> changed, List<Integer> soulItemIds) {
        OutPacket outPacket = new OutPacket(OutHeader.CHANGE_SOUL_COLLECTION_RESULT);

        outPacket.encodeByte(true); // true names the registered souls in the chat log
        outPacket.encodeInt(changed.size());
        changed.forEach(outPacket::encode);
        outPacket.encodeInt(soulItemIds.size());
        soulItemIds.forEach(outPacket::encodeInt);

        return outPacket;
    }

    public static OutPacket towerResultUIOpen(int floor, int timeSeconds, int ozPoints, int exp, int itemId, int quantity) {
        OutPacket outPacket = new OutPacket(OutHeader.TOWER_RESULT_UI_OPEN);

        outPacket.encodeInt(floor);
        outPacket.encodeInt(timeSeconds);
        outPacket.encodeInt(ozPoints);
        outPacket.encodeInt(exp);
        outPacket.encodeInt(itemId);
        outPacket.encodeInt(quantity);

        return outPacket;
    }

    public static OutPacket partyQuestRankingResult(List<RankingResult> rankingResults, boolean needsTime) {
        OutPacket outPacket = new OutPacket(OutHeader.PARTY_QUEST_RANKING_RESULT);

        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(needsTime ? 0 : -1); // type  0,1,2  0=time, 1=monsters, 2=items, -1=block, -2=brown crown, -3=silver crown, -4=gold crown

        outPacket.encodeInt(rankingResults.size());
        for (var rankingResult : rankingResults) {
            outPacket.encodeInt(rankingResult.getRankingTime()); // time
            outPacket.encodeInt(rankingResult.getChrNames().size());
            for (var chrName : rankingResult.getChrNames()) {
                outPacket.encodeString(chrName);
            }
        }

        return outPacket;
    }

    public static OutPacket deathPenalty(boolean firstSet, int totalTime, int remainTime, int expR, int dropR) {
        return deathPenalty(firstSet ? DeathPenaltyType.Set : DeathPenaltyType.Update, totalTime, remainTime, expR, dropR);
    }

    /** What a Clear sends instead of the numbers: 1 when a Safety Charm clears it (GMS) */
    private static final int PENALTY_CLEARED_BY_CHARM = 1;

    public static OutPacket deathPenalty(DeathPenaltyType type, int totalTime, int remainTime, int expR, int dropR) {
        OutPacket outPacket = new OutPacket(OutHeader.DEATH_PENALTY);

        outPacket.encodeShort(type.getVal());
        if (type == DeathPenaltyType.Clear) {
            outPacket.encodeInt(PENALTY_CLEARED_BY_CHARM);
        } else {
            outPacket.encodeInt(totalTime);
            outPacket.encodeInt(remainTime);
            outPacket.encodeInt(expR);
            outPacket.encodeInt(dropR);
        }

        return outPacket;
    }

    /** Stat window action: type 2 opens it with the named tutorial bubble (GMS "apInstantTutorial"). */
    public static OutPacket statWindowGuide(int type, String name) {
        OutPacket outPacket = new OutPacket(OutHeader.STAT_WINDOW_GUIDE);

        outPacket.encodeInt(type);
        outPacket.encodeString(name);

        return outPacket;
    }

    /** Penalty removed. */
    public static OutPacket deathPenaltyCleared() {
        return deathPenalty(DeathPenaltyType.Clear, 0, 0, 0, 0);
    }

    public static OutPacket hyperStatSkillUpdateResult(HyperStatsManager hsm, boolean encodeSkills) {
        OutPacket outPacket = new OutPacket(OutHeader.HYPER_STAT_SKILL_UPDATE_RESULT);

        outPacket.encodeByte(hsm.getCurrentPreset());
        outPacket.encodeByte(encodeSkills);

        if (encodeSkills) {
            hsm.encode(outPacket);
        }

        return outPacket;
    }

    public static OutPacket setUserCustomTitle(int lookTitle, int statTitle, String name, FileTime expire) {
        return customTitleResult(CustomTitleResult.Set, outPacket -> {
            outPacket.encodeInt(lookTitle);
            outPacket.encodeInt(statTitle);
            outPacket.encodeString(name);
            outPacket.encodeFT(expire);
        }, null);
    }

    /** The title record, then the result; a refusal carries its reason (and the minutes left for TooSoon). */
    private static OutPacket customTitleResult(CustomTitleResult result, Consumer<OutPacket> record, CustomTitleFailReason reason) {
        var outPacket = new OutPacket(OutHeader.SET_USER_CUSTOM_TITLE);

        record.accept(outPacket);
        outPacket.encodeInt(result.getVal());
        if (result == CustomTitleResult.Refused) {
            outPacket.encodeInt(reason.getVal());
            if (reason == CustomTitleFailReason.TooSoon) {
                outPacket.encodeInt(0);
            }
        }

        return outPacket;
    }

    /** Custom title refused: the current record, then 1 and the reason. */
    public static OutPacket setUserCustomTitleFail(Char chr, CustomTitleFailReason reason) {
        return customTitleResult(CustomTitleResult.Refused, outPacket -> CustomTitleModule.encodeCustomTitle(chr, outPacket), reason);
    }

    public static OutPacket updateUserCustomTitle(int lookTitle, int statTitle, String name, FileTime expire) {
        var outPacket = new OutPacket(OutHeader.UPDATE_USER_CUSTOM_TITLE);

        outPacket.encodeInt(lookTitle);
        outPacket.encodeInt(statTitle);
        outPacket.encodeString(name);
        outPacket.encodeFT(expire);

        return outPacket;
    }

    public static OutPacket rewardMobListResult(short groupCount, List<List<Integer>> groups) {
        var outPacket = new OutPacket(OutHeader.REWARD_MOB_LIST_RESULT);

        outPacket.encodeShort(groupCount);
        for (List<Integer> groupList : groups) {
            outPacket.encodeShort((short) groupList.size());
            groupList.forEach(val -> outPacket.encodeInt(val));
        }

        return outPacket;
    }
    private static final int SKILL_CHAIN_STEP = 0;
    private static final int SKILL_CHAIN_RESET = 1;

    // Contributed by Arixal (from GitLab).
    /** The server's answer to a step of a chained skill key: the client holds the next step until it comes. */
    public static OutPacket skillChainResult(int skillId, boolean ok) {
        return skillChain(SKILL_CHAIN_STEP, skillId, ok);
    }

    /** Starts a skill chain over: the client forgets how far it got from the root skill. */
    public static OutPacket skillChainReset(int rootSkillId) {
        return skillChain(SKILL_CHAIN_RESET, rootSkillId, false);
    }

    private static OutPacket skillChain(int type, int skillId, boolean ok) {
        var outPacket = new OutPacket(OutHeader.SKILL_CHAIN_RESULT);

        outPacket.encodeInt(type);
        if (type == SKILL_CHAIN_STEP) {
            outPacket.encodeByte(ok);
        }
        outPacket.encodeInt(skillId);

        return outPacket;
    }

    /** A skill's stack count (T STACK_SKILL_REQUEST_RESULT); -2 is the V-skill stack shown by StackOverTimeSkill.
     * Unused on 272: the opcode does not exist there, the client's answer is UserLocal.stackOverTimeSkillResult. */
    public static OutPacket stackSkillRequestResult(int skillId, int stack) {
        var outPacket = new OutPacket(OutHeader.STACK_SKILL_REQUEST_RESULT);

        outPacket.encodeInt(skillId);
        outPacket.encodeByte(stack);
        outPacket.encodeInt(-1);

        return outPacket;
    }

    // EXTRA_SYSTEM_RESULT: int key (wire B3 24 7D 3F; the client drops the packet otherwise), short type, body
    private static final int EXTRA_SYSTEM_KEY = 0x3f7d24b3;

    /** Every EXTRA_SYSTEM_RESULT starts with the key and its type. */
    private static OutPacket startExtraSystem(ExtraSystemType type) {
        var outPacket = new OutPacket(OutHeader.EXTRA_SYSTEM_RESULT);

        outPacket.encodeInt(EXTRA_SYSTEM_KEY);
        outPacket.encodeShort(type.getVal());

        return outPacket;
    }

    /**
     * Type 49, a gauge slot (Mo Xuan's Tian/Di/Divine; other classes use it too): byte slot, int value, int duration
     * ms, int on, then 1 + short reply opcode + 4 bytes the client sends back on that opcode (In 1919) with an int.
     * GMS: an art stage with its 3000 ms and on 1 while it runs; the end is on 0 with the stage's low digit.
     */
    public static OutPacket extraSystemGauge(int slot, int value, int duration, boolean on, int seq) {
        var outPacket = startExtraSystem(ExtraSystemType.Gauge);

        outPacket.encodeByte(slot);
        outPacket.encodeInt(value);
        outPacket.encodeInt(duration);
        outPacket.encodeInt(on ? 1 : 0);
        outPacket.encodeByte(true); // an ack follows
        outPacket.encodeShort(InHeader.EXTRA_SYSTEM_ACK.getValue());
        outPacket.encodeByte(slot);
        outPacket.encodeByte(0); // unknown, GMS sends 0
        outPacket.encodeByte(0); // unknown, GMS sends 0
        outPacket.encodeByte(seq);

        return outPacket;
    }

    /** Type 14, owner state on entry to the Home. Stored furniture follows in type 16 updates. */
    public static OutPacket extraSystemHousingStorageOwner(int userId, long homeId) {
        return extraSystemHousingStorageOwner(userId, homeId, 12);
    }

    /** As above with the visitor permissions (property 22, AuthorityFlag: 12 all ... 8 none). */
    public static OutPacket extraSystemHousingStorageOwner(int userId, long homeId, long authorityFlag) {
        return extraSystemHousingStorageOwner(userId, homeId, authorityFlag, List.of());
    }

    /**
     * An int list property of the storage, as GMS 272.3 lays them out (GMS 272.3, the storage blob):
     * the key, the element count (zigzag), each element's index (1-based short) and value, then a 0 short.
     */
    public static void encodeHousingIntList(OutPacket out, int key, Collection<Integer> values) {
        out.encodeShort(key);
        out.encodeCompactInt(values.size());
        int index = 1;
        for (int value : values) {
            out.encodeShort(index++);
            out.encodeInt(value);
        }
        out.encodeShort(HomeActors.PROPERTY_LIST_END);
    }

    public static final int HOUSING_PROPERTY_USER_ID = 1;
    public static final int HOUSING_PROPERTY_ACQUIRED = 2;
    public static final int HOUSING_PROPERTY_NAME = 3;
    public static final int HOUSING_PROPERTY_HOME_ID = 6;
    public static final int HOUSING_PROPERTY_UNLOCK_INVENTORY = 10;
    public static final int HOUSING_PROPERTY_AUTHORITY = 22;
    private static final int HOUSING_ACQUIRED = 1;

    /** Property 10 is UnlockInventory, shared by blueprint keys and Construction part item IDs. */
    public static OutPacket extraSystemHousingStorageOwner(int userId, long homeId, long authorityFlag,
                                                          Collection<Integer> unlockInventory) {
        var storage = new OutPacket();
        storage.encodeShort(HOUSING_PROPERTY_USER_ID);
        storage.encodeInt(userId); // same account ID as the Home actors' NetOwnerID
        storage.encodeShort(HOUSING_PROPERTY_ACQUIRED);
        storage.encodeInt(HOUSING_ACQUIRED); // 0 before acquiring the house, 1 afterwards in GMS
        storage.encodeShort(HOUSING_PROPERTY_HOME_ID);
        storage.encodeLong(homeId); // ModernMS keys each persistent house by character ID
        if (!unlockInventory.isEmpty()) {
            encodeHousingIntList(storage, HOUSING_PROPERTY_UNLOCK_INVENTORY, unlockInventory);
        }
        storage.encodeShort(HOUSING_PROPERTY_AUTHORITY);
        storage.encodeLong(authorityFlag); // visitor permissions: 12 all visitors (GMS, before and after the tutorial)
        storage.encodeShort(0); // end of properties
        storage.encodeShort(0); // no sub-blocks

        byte[] data = storage.getData();
        var outPacket = startExtraSystem(ExtraSystemType.HousingStorage);
        outPacket.encodeCompactInt(data.length);
        outPacket.encodeArr(data);
        return outPacket;
    }

    /** Type 14 with some storage properties (already laid out: short key, value, ..., then 0 0), as GMS sends a change. */
    public static OutPacket extraSystemHousingStorageData(byte[] data) {
        var outPacket = startExtraSystem(ExtraSystemType.HousingStorage);
        outPacket.encodeCompactInt(data.length);
        outPacket.encodeArr(data);
        return outPacket;
    }

    /** Type 15 (v272.3, GMS run; v271.5 14): a building customization (Construction part item) unlocked (int item id; storage +0x178). */
    public static OutPacket extraSystemHousingUnlock(int itemId) {
        var outPacket = startExtraSystem(ExtraSystemType.HousingUnlock);

        outPacket.encodeInt(itemId);

        return outPacket;
    }

    /** Type 16 (v272.3; v271.5 15): a furniture put into the Home furnishing storage (long FurnitureSN, int item id; 0x14617e9d0). */
    public static OutPacket extraSystemHousingStorageAdd(long sn, int itemId) {
        var outPacket = startExtraSystem(ExtraSystemType.HousingStorageAdd);

        outPacket.encodeLong(sn);
        outPacket.encodeInt(itemId);

        return outPacket;
    }

    /** Type 17 (v272.3, unverified; v271.5 16): a furniture taken out of the Home furnishing storage (long FurnitureSN; 0x14617ec80). */
    public static OutPacket extraSystemHousingStorageRemove(long sn) {
        var outPacket = startExtraSystem(ExtraSystemType.HousingStorageRemove);

        outPacket.encodeLong(sn);

        return outPacket;
    }

    /** GMS v272.3 sends subtype 19 without arguments when the caretaker has finished shopping. */
    public static OutPacket extraSystemHousingShoppingComplete() {
        return startExtraSystem(ExtraSystemType.HousingShoppingComplete);
    }

    /** Type 20: the Home furnishing a character sits on (int item id), sent before the chair's TELEPORT. */
    public static OutPacket extraSystemHousingSit(int itemId) {
        var outPacket = startExtraSystem(ExtraSystemType.HousingSit);
        outPacket.encodeInt(itemId);
        return outPacket;
    }

    /** Type 48, no body: GMS sends it after the three gauge slot clears of each field entry. */
    public static OutPacket extraSystemGaugesCleared() {
        return startExtraSystem(ExtraSystemType.GaugesCleared);
    }

    /** Type 35 with 0: GMS sends it as the character leaves a field, before the SET_FIELD of the next. */
    public static OutPacket extraSystemInit() {
        var outPacket = startExtraSystem(ExtraSystemType.Init);

        outPacket.encodeInt(0); // unknown, GMS sends 0

        return outPacket;
    }

    /** SKILL_RESET_ITEM_RESULT (reader 0x1454a63e0: 1 success, 4 char, 1): "The SP Reset Scroll has reset your SP!" */
    public static OutPacket skillResetItemResult(int characterID) {
        OutPacket outPacket = new OutPacket(OutHeader.SKILL_RESET_ITEM_RESULT);
        outPacket.encodeByte(true); // success
        outPacket.encodeInt(characterID);
        outPacket.encodeByte(true); // unknown, GMS sends 1
        return outPacket;
    }

    public static OutPacket abilityResetItemResult(int characterID) {
        OutPacket outPacket = new OutPacket(OutHeader.ABILITY_RESET_ITEM_RESULT);
        outPacket.encodeByte(true); // success
        outPacket.encodeInt(characterID);
        outPacket.encodeByte(true); // unknown, GMS sends 1
        return outPacket;
    }

    public static OutPacket receiveToadsHammerRequestResult(int type, Item fromItem, Item toItem) {
        OutPacket outPacket = new OutPacket(OutHeader.RECEIVE_TOADS_HAMMER_REQUEST_RESULT);
        outPacket.encodeShort(type);
        if (type == 1) {
            fromItem.encode(outPacket);
            outPacket.encodeShort(toItem.getBagIndex());
        } else {
            toItem.encode(outPacket);
        }
        return outPacket;
    }

    /** 272: empty; the client sends its own Combat Power back (COMBAT_POWER_REPORT, 0x145a11c10) */
    public static OutPacket combatPowerRequest() {
        return new OutPacket(OutHeader.COMBAT_POWER_REQUEST);
    }

    /**
     * CHARACTER_INFO_LOCAL as a script sends it: the Character Info window opens on a page (GMS v272 Hyper Blink
     * missions: 1 the stats, 2 with the Ability Point panel, 3 the Ability; 0 before closing it).
     */
    public static OutPacket characterInfoLocal(int page) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_INFO_LOCAL);
        outPacket.encodeByte(0);
        outPacket.encodeInt(0);
        outPacket.encodeInt(page);
        outPacket.encodeByte(false);
        return outPacket;
    }

    /**
     * CHARACTER_INFO_LOCAL, the answer to USER_CHARACTER_INFO_SELF_REQUEST: byte, int, int, byte 1 (meaning not
     * mapped; the reference server's answer).
     */
    public static OutPacket characterInfoLocal() {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_INFO_LOCAL);
        outPacket.encodeByte(0); // meaning not mapped
        outPacket.encodeInt(0); // meaning not mapped
        outPacket.encodeInt(0); // meaning not mapped
        outPacket.encodeByte(true); // meaning not mapped
        return outPacket;
    }

    /** REQUEST_STATUS_CHECK's answer: the request's id (the client matches it) and its action byte. */
    public static OutPacket requestStatusCheck(int requestId, boolean action) {
        OutPacket outPacket = new OutPacket(OutHeader.REQUEST_STATUS_CHECK);
        outPacket.encodeInt(requestId);
        outPacket.encodeByte(action);
        return outPacket;
    }
}
