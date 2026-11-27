package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.union.UnionAssignType;
import net.swordie.ms.client.character.union.UnionBoard;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.client.character.union.UnionRaid;
import net.swordie.ms.client.character.union.UnionStatCheck;
import net.swordie.ms.client.character.union.UnionStatError;
import net.swordie.ms.client.character.union.UnionStatPreset;
import net.swordie.ms.client.character.union.UnionStatRequestType;
import net.swordie.ms.client.character.union.UnionStatResult;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.CUIHandler;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.QuestData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class UnionHandler {
    private static final int DRAGONS_DOMAIN_FIELD = 921172100;
    private static final int LEGION_RAID_EXIT_FIELD = 921172200;
    private static final int LEGION_RAID_EXIT_FIELD_2 = 921172201;

    private static final Logger log = LogManager.getLogger();


    @Handler(op = InHeader.UNION_REQUEST)
    public static void handleUnionRequest(Char chr, InPacket inPacket) {
        String closed = ChallengerWorld.blocked(chr, ChallengerWorld.Content.LEGION);
        if (closed != null) {
            chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(closed)));
            return;
        }
        Union union = chr.getUnion();
        if (chr.getHP() <= 0) {
            chr.write(CUIHandler.unionRequestFail(3));
            return;
        }
        chr.getUnionRaid().updateTotalDamageDone(chr, true);
        // only take lv 60+ 3rd job characters
        var eligibleChars = union.getEligibleUnionChars();
        UnionBoard activeBoard = union.getBoardByPreset(chr.getActiveUnionPreset());
        if (activeBoard != null) {
            syncSynergyRecord(chr, activeBoard.getSynergyGrid());
        }
        chr.getUnionRaid().setWindowOpened(true);
        chr.getUnionRaid().sendCoinState(chr, false);
        chr.write(CUIHandler.unionResult(chr.getUnionRaid().getUnclaimedCoins(), union.getUnionRank(), eligibleChars, activeBoard,
                null, null, null)); // todo: decide how u want to handle mobile/lab members
        chr.write(CUIHandler.unionPresets(union));
    }

    @Handler(op = InHeader.UNION_ASSIGN_REQUEST)
    public static void handleUnionAssignRequest(Char chr, InPacket inPacket) {
        Union union = chr.getUnion();
        chr.getUnionRaid().updateTotalDamageDone(chr, true);
        // v265 (0x143d97d70 + 0x141200db0): int type, int preset (0-based, "presetNo"),
        // byte has board, [8 ints synergy grid, int n, n members]
        UnionAssignType type = UnionAssignType.getByVal(inPacket.decodeInt());
        int preset = inPacket.decodeInt();
        if (!union.hasPresetUnlocked(preset)) {
            chr.getOffenseManager().addOffense("Adding union preset they do not have (" + preset + ", max preset " + union.getPresets() + ")");
            chr.dispose();
            return;
        }
        UnionBoard ub = union.getBoardByPreset(preset);
        boolean hasBoard = inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() != 0;
        if (!hasBoard || inPacket.getUnreadAmount() < 4 * Union.MAX_STATS + 4) {
            syncSynergyRecord(chr, ub.getSynergyGrid());
            chr.setActiveUnionPreset(preset);
            union.updateUnionBonuses(chr);
            chr.write(CUIHandler.unionAssignResult(union.getUnionRank(), union.getEligibleUnionChars(),
                    union.getBoardByPreset(chr.getActiveUnionPreset()), null, null, null));
            return;
        }

        List<Integer> synGrid = new ArrayList<>();
        for (int i = 0; i < Union.MAX_STATS; i++) {
            int syn = inPacket.decodeInt();
            if (syn < 0 || syn >= Union.MAX_STATS || synGrid.contains(syn)) {
                chr.getOffenseManager().addOffense("Added invalid or duplicate union stat (expected 0~7, got " +
                        syn + ", grid up til this point = " + synGrid + ")");
                chr.dispose();
                return;
            }
            synGrid.add(syn);
        }
        ub.setSynergyGrid(synGrid);

        int count = inPacket.decodeInt();
        Account account = chr.getAccount();
        ub.clearActiveMembers();
        // member record (client 0x1411fef70): 8 ints, a long, a string, and a second string when the first int is 2
        try {
            for (int i = 0; i < count && inPacket.getUnreadAmount() > 0; i++) {
                UnionMember.setCharGridPos(inPacket, preset, account);
            }
        } catch (RuntimeException e) {
            log.warn("Union assign: member list misread (" + count + " members): " + e);
        }

        if (type == UnionAssignType.Save && preset != chr.getActiveUnionPreset()) {
            chr.write(WvsContext.unionPresetInfoResult(preset, true, ub));
            return;
        }
        syncSynergyRecord(chr, synGrid);
        chr.setActiveUnionPreset(preset);
        union.updateUnionBonuses(chr);

        chr.write(WvsContext.unionPresetInfoResult(preset, true, ub));
        chr.write(CUIHandler.unionAssignResult(union.getUnionRank(), union.getEligibleUnionChars(), ub,
                null, null, null));
    }

    /** The Legion window draws its stat grid from this record (client 0x1443c9580), one message per changed slot. */
    private static void syncSynergyRecord(Char chr, List<Integer> grid) {
        Quest quest = chr.getQuestManager().getOrCreateQuestById(QuestConstants.UNION_SYNERGY_BOARD);
        for (String value : synergyRecordSteps(quest.getQRValue(), grid)) {
            quest.setQrValue(value);
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }
    }

    /** The record values on the way from the current one to the grid: one per slot that changes. */
    static List<String> synergyRecordSteps(String current, List<Integer> grid) {
        Map<String, String> slots = new LinkedHashMap<>();
        if (current != null) {
            for (String pair : current.split(";")) {
                String[] keyValue = pair.split("=");
                if (keyValue.length == 2) {
                    slots.put(keyValue[0], keyValue[1]);
                }
            }
        }
        List<String> steps = new ArrayList<>();
        for (int slot = 0; slot < grid.size(); slot++) {
            String value = String.valueOf(grid.get(slot));
            if (!value.equals(slots.put(String.valueOf(slot), value))) {
                steps.add(slots.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue())
                        .collect(Collectors.joining(";")));
            }
        }
        return steps;
    }

    @Handler(op = InHeader.UNION_STAT_REQUEST)
    public static void handleUnionStatRequest(Char chr, InPacket inPacket) {
        int typeVal = inPacket.decodeInt();
        inPacket.decodeInt(); // account id
        inPacket.decodeInt(); // character id
        UnionStatRequestType type = UnionStatRequestType.getByVal(typeVal);
        if (type == null) {
            log.warn("Unknown Legion stat request " + typeVal + " from " + chr.getName());
            return;
        }
        switch (type) {
            case SAVE -> {
                int preset = inPacket.decodeInt();
                List<Integer> levelList = new ArrayList<>();
                for (int stat = 0; stat < UnionStatPreset.STAT_COUNT; stat++) {
                    levelList.add(inPacket.decodeByte() & 0xFF);
                }
                UnionStatPreset levels = new UnionStatPreset();
                levels.setLevelList(levelList);
                saveStatPreset(chr, preset, levels);
            }
            case RESET -> resetStatPreset(chr, inPacket.decodeInt());
            case CHANGE_PRESET -> {
                inPacket.decodeInt(); // the preset the window had
                changeStatPreset(chr, inPacket.decodeInt());
            }
            case OPEN_WINDOW -> openStatWindow(chr, inPacket.decodeByte() != 0);
            case RENAME -> {
                int count = inPacket.decodeInt();
                List<String> names = new ArrayList<>();
                for (int i = 0; i < count && inPacket.getUnreadAmount() > 0; i++) {
                    names.add(inPacket.decodeString());
                }
                renameStatPresets(chr, names);
            }
            case AFTER_LOGIN -> markStatNoticeSeen(chr);
            case FLAGS -> {
            }
        }
    }

    private static void markStatNoticeSeen(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (!qm.hasQuestCompleted(QuestConstants.UNION_START_QUEST)) {
            return;
        }
        Quest rankRecord = qm.getQuestById(QuestConstants.UNION_RANK);
        if (rankRecord == null) {
            rankRecord = QuestData.createQuestFromId(QuestConstants.UNION_RANK);
            Union.markStatNoticeSeen(rankRecord);
            qm.addRecord(rankRecord);
            return;
        }
        Union.markStatNoticeSeen(rankRecord);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(rankRecord)));
    }

    private static void saveStatPreset(Char chr, int preset, UnionStatPreset levels) {
        Union union = chr.getUnion();
        if (!union.hasStatPreset(preset)) {
            chr.getOffenseManager().addOffense("Legion stat preset " + preset + " does not exist");
            return;
        }
        UnionStatCheck check = union.saveStatPreset(preset, levels);
        if (check != UnionStatCheck.Ok) {
            log.warn("Legion stat preset " + preset + " of " + chr.getName() + " refused: " + check);
        } else if (preset == union.getActivePreset()) {
            union.updateUnionBonuses(chr);
            chr.write(WvsContext.statChangePoint(chr, chr.nextStatChangePoint()));
        }
        chr.write(CUIHandler.unionStatResult(UnionStatResult.save(preset, union.getStatPreset(preset))));
    }

    private static void resetStatPreset(Char chr, int preset) {
        Union union = chr.getUnion();
        if (!union.hasStatPreset(preset)) {
            chr.getOffenseManager().addOffense("Legion stat preset " + preset + " does not exist");
            return;
        }
        union.resetStatPreset(preset);
        if (preset == union.getActivePreset()) {
            union.updateUnionBonuses(chr);
        }
        chr.write(CUIHandler.unionStatResult(UnionStatResult.reset(preset)));
    }

    private static void changeStatPreset(Char chr, int preset) {
        Union union = chr.getUnion();
        if (!union.hasStatPreset(preset)) {
            chr.getOffenseManager().addOffense("Legion stat preset " + preset + " does not exist");
            return;
        }
        chr.setActiveUnionPreset(preset);
        union.updateUnionBonuses(chr);
        chr.write(CUIHandler.unionStatResult(UnionStatResult.changePreset(preset)));
    }

    private static void renameStatPresets(Char chr, List<String> names) {
        UnionStatError error = Union.checkPresetNames(names);
        if (error != null) {
            chr.write(CUIHandler.unionStatResult(UnionStatResult.error(error)));
            return;
        }
        chr.getUnion().setStatPresetNames(names);
        chr.sendUnionPresetRecord();
    }

    /** GMS: the character's own member record, the raid and coin records, UNION_COIN, the window, UNION_COIN again. */
    private static void openStatWindow(Char chr, boolean artifactTab) {
        String closed = ChallengerWorld.blocked(chr, ChallengerWorld.Content.LEGION);
        if (closed != null) {
            chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(closed)));
            return;
        }
        Union union = chr.getUnion();
        UnionRaid raid = chr.getUnionRaid();
        if (union.isEligibleUnionChar(chr)) {
            chr.write(CUIHandler.unionStatResult(UnionStatResult.memberUpdate(chr)));
        }
        raid.updateTotalDamageDone(chr, true);
        raid.sendCoinState(chr, true);
        chr.write(CUIHandler.unionStatResult(UnionStatResult.openWindow(artifactTab, raid.getUnclaimedCoins())));
        chr.write(CUIHandler.unionCoin(raid.secondsUntilFull(chr), UnionRaid.getUnclaimedCoinCap(chr)));
        raid.setWindowOpened(true);
    }

    @Handler(op = InHeader.UNION_RAID_RETREAT)
    public static void handleUnionRaidRetreat(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tRequestTime if i had to guess

        if (chr.getUnionRaid() != null) {
            chr.getUnionRaid().retreat(chr);
        }

/*        if (chr.getFieldID() == 921172000) {
            chr.getScriptManager().warpInstanceOut(LEGION_RAID_EXIT_FIELD);
        } else if (chr.getFieldID() == DRAGONS_DOMAIN_FIELD) {
            chr.getScriptManager().warpInstanceOut(LEGION_RAID_EXIT_FIELD_2);
        }*/
    }
}
