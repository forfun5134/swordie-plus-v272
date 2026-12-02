package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.ArcaneRewards;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.DailyHuntQuest;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.MaplePlannerRequest;
import net.swordie.ms.enums.MaplePlannerRowType;
import net.swordie.ms.enums.MaplePlannerTab;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.RewardPointHandler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.script.QuestHandler;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.loaders.containerclasses.SchedulerContent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * The Maple Planner. Save keeps a tab's checked rows in its quest-ex record (MaplePlannerTab). Start, Complete and
 * Accept All work on the quest rows of Etc.wz MapleScheduler.img/contents: they run the row's quest the
 * way its NPC does (its start script, or the mission's end script once the mission is done), with the checks of a
 * quest request. Only quests listed in the planner can be started or completed this way.
 * <p>
 * Based on a fix contributed by Twoal (from the Discord).
 */
public class MaplePlannerHandler {

    private static final Logger log = LogManager.getLogger();

    private static final int INT_SIZE = 4;
    private static final int NO_NPC = 0;
    private static final int NO_QUEST = -1;
    /** A Complete All entry after its quest id: int, int row, four check bytes. */
    private static final int COMPLETE_ALL_ENTRY_REST = 2 * INT_SIZE + 4;
    /** The checks after EXP: unused, symbol, symbol auto-use. */
    private static final int COMPLETE_ALL_OTHER_CHECKS = 3;
    private static final char CHECKED = '1';
    private static final char UNCHECKED = '0';
    private static final String SCHEDULED_KEY = "scheduled";
    private static final String TYPE_ORDER_KEY = "typeOrder";
    private static final String RECORD_SEPARATOR = ";";
    private static final String KEY_VALUE_SEPARATOR = "=";
    private static final String TYPE_SEPARATOR = ",";
    private static final String ACCEPTED_ALL = "%d Daily Quest(s) accepted.";

    /** What a row's Start or Complete did. */
    private enum Outcome {
        NOTHING, DONE, DIALOG
    }

    @Handler(op = InHeader.MAPLE_PLANNER_MODIFIED)
    public static void handleMaplePlannerModified(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < INT_SIZE) {
            return;
        }
        int requestVal = inPacket.decodeInt();
        if (requestVal == RewardPointHandler.CLAIM) {
            // the Boss Reward Points window's claim (Heroic): int count, count quest ids, no tab
            RewardPointHandler.claim(chr, inPacket);
            chr.write(UserLocal.maplePlannerUpdate(requestVal));
            return;
        }
        MaplePlannerRequest request = MaplePlannerRequest.getByVal(requestVal);
        MaplePlannerTab tab = request != null && request.hasTab() && inPacket.getUnreadAmount() >= INT_SIZE
                ? MaplePlannerTab.getByVal(inPacket.decodeInt()) : null;
        if (request == null) {
            log.debug("Unknown Maple Planner request {} ({} bytes left)", requestVal, inPacket.getUnreadAmount());
        } else {
            switch (request) {
                case Start -> {
                    if (inPacket.getUnreadAmount() >= INT_SIZE) {
                        advance(chr, content(tab, inPacket.decodeInt()));
                    }
                }
                case Complete -> {
                    // the row and the quest it wants closed, or only the quest
                    int row = inPacket.getUnreadAmount() >= 2 * INT_SIZE ? inPacket.decodeInt() : -1;
                    int questId = inPacket.getUnreadAmount() >= INT_SIZE ? inPacket.decodeInt() : 0;
                    complete(chr, tab, row, questId);
                }
                case Move -> move(chr, tab, inPacket);
                case StartAll -> startAll(chr);
                case CompleteAll -> completeAll(chr, inPacket);
                case Save -> save(chr, tab, inPacket);
                case TypeOrder -> saveTypeOrder(chr, tab, inPacket);
                case CompleteAllClosed -> {
                }
            }
        }
        chr.write(UserLocal.maplePlannerUpdate(requestVal));
    }

    private static void move(Char chr, MaplePlannerTab tab, InPacket inPacket) {
        if (tab == null || inPacket.getUnreadAmount() < INT_SIZE) {
            return;
        }
        SchedulerContent content = tab.getSchedulerTab() == null ? null
                : EtcData.getSchedulerContents(tab.getSchedulerTab()).get(inPacket.decodeInt());
        if (content == null || chr.getInstance() != null || content.field() <= 0 || chr.getLevel() < content.level()
                || chr.getField().getId() == content.field()) {
            return;
        }
        chr.warp(content.field());
    }

    /** Save: the tab's row flags, as long as its highest checked row (GMS "scheduled=001111111111" for rows 2 to 11). */
    private static void save(Char chr, MaplePlannerTab tab, InPacket inPacket) {
        List<Integer> values = decodeList(tab, inPacket);
        if (values == null) {
            return;
        }
        Map<Integer, SchedulerContent> rows = EtcData.getSchedulerContents(tab.getRowsTab());
        TreeSet<Integer> checked = values.stream().filter(rows::containsKey)
                .collect(Collectors.toCollection(TreeSet::new));
        char[] flags = new char[checked.isEmpty() ? 0 : checked.last() + 1];
        Arrays.fill(flags, UNCHECKED);
        checked.forEach(row -> flags[row] = CHECKED);
        setRecordKey(chr, tab, SCHEDULED_KEY, new String(flags));
    }

    /** The row types the tab shows, by name in the order sent (GMS "typeOrder=bossDaily,bossWeekly" for 4, 5). */
    private static void saveTypeOrder(Char chr, MaplePlannerTab tab, InPacket inPacket) {
        List<Integer> values = decodeList(tab, inPacket);
        if (values == null) {
            return;
        }
        List<String> names = new ArrayList<>();
        for (int value : values) {
            MaplePlannerRowType type = MaplePlannerRowType.getByVal(value);
            if (type == null) {
                log.debug("Maple Planner: unknown row type {} in tab {}", value, tab);
            } else {
                names.add(type.getName());
            }
        }
        setRecordKey(chr, tab, TYPE_ORDER_KEY, String.join(TYPE_SEPARATOR, names));
    }

    /** int n, n ints; null when the tab is unknown or the list is cut short. */
    private static List<Integer> decodeList(MaplePlannerTab tab, InPacket inPacket) {
        int count = inPacket.getUnreadAmount() >= INT_SIZE ? inPacket.decodeInt() : -1;
        if (tab == null || count < 0 || inPacket.getUnreadAmount() < (long) count * INT_SIZE) {
            return null;
        }
        List<Integer> values = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            values.add(inPacket.decodeInt());
        }
        return values;
    }

    /** Sets one key of the tab's record, keeping the others in their order; sent only when the value changes. */
    private static void setRecordKey(Char chr, MaplePlannerTab tab, String key, String value) {
        Quest record = chr.getQuestManager().getQuestById(tab.getRecordId());
        String current = record == null ? "" : record.getQRValue();
        Map<String, String> keys = new LinkedHashMap<>();
        for (String pair : current.split(RECORD_SEPARATOR)) {
            String[] keyValue = pair.split(KEY_VALUE_SEPARATOR, 2);
            if (keyValue.length == 2) {
                keys.put(keyValue[0], keyValue[1]);
            }
        }
        keys.put(key, value);
        String updated = keys.entrySet().stream().map(e -> e.getKey() + KEY_VALUE_SEPARATOR + e.getValue())
                .collect(Collectors.joining(RECORD_SEPARATOR));
        if (!updated.equals(current)) {
            ClientRecordHandler.setQuestEx(chr, tab.getRecordId(), updated);
        }
    }

    /** A row's Start: completes the mission when it's done, starts the row's quest otherwise. */
    private static void advance(Char chr, SchedulerContent content) {
        if (content != null && completeReady(chr, content) == Outcome.NOTHING) {
            start(chr, content);
        }
    }

    /** A row's Complete, for the quest the client names when it's one of the row's quests. */
    private static void complete(Char chr, MaplePlannerTab tab, int row, int questId) {
        SchedulerContent content = row >= 0 ? content(tab, row) : null;
        if (content == null && questId > 0) {
            content = contentByQuest(tab, questId);
        }
        if (content == null) {
            return;
        }
        if (!content.quests().contains(questId) || finish(chr, questId) == Outcome.NOTHING) {
            completeReady(chr, content);
        }
    }

    /** Accept all checked Daily hunts without opening quest dialogs. */
    private static void startAll(Char chr) {
        Quest record = chr.getQuestManager().getQuestById(MaplePlannerTab.Daily.getRecordId());
        String flags = record == null ? null : record.getProperty(SCHEDULED_KEY);
        int accepted = 0;
        for (int row = 0; flags != null && row < flags.length(); row++) {
            SchedulerContent content = flags.charAt(row) == CHECKED ? content(MaplePlannerTab.Daily, row) : null;
            if (content == null) {
                continue;
            }
            int questId = content.quest();
            boolean started = DailyHuntQuest.hasAssignment(questId) ? DailyHuntQuest.accept(chr, questId) > 0
                    : start(chr, content, false) == Outcome.DONE;
            if (started) {
                accepted++;
            }
        }
        chr.write(WvsContext.message(MessagePacket.systemMessage(String.format(ACCEPTED_ALL, accepted))));
    }

    /**
     * Complete All's Yes: int n, then n entries, each -1 (a row with nothing done) or a done quest (0x142F18870): int
     * quest, int, int row, then the row's checks: EXP, unused, symbol, symbol auto-use. Quests whose reward runs a
     * dialog can't be batched: the first of them opens, as its row's Complete does.
     */
    private static void completeAll(Char chr, InPacket inPacket) {
        int count = inPacket.getUnreadAmount() >= INT_SIZE ? inPacket.decodeInt() : 0;
        QuestInfo dialog = null;
        for (int i = 0; i < count && inPacket.getUnreadAmount() >= INT_SIZE; i++) {
            int questId = inPacket.decodeInt();
            if (questId == NO_QUEST) {
                continue;
            }
            if (inPacket.getUnreadAmount() < COMPLETE_ALL_ENTRY_REST) {
                break;
            }
            inPacket.decodeInt();
            int row = inPacket.decodeInt();
            boolean exp = inPacket.decodeByte() != 0;
            inPacket.decodeArr(COMPLETE_ALL_OTHER_CHECKS);
            SchedulerContent content = content(MaplePlannerTab.Daily, row);
            if (content == null || !content.quests().contains(questId)) {
                continue;
            }
            QuestInfo waiting = finishQuietly(chr, questId, exp);
            if (dialog == null) {
                dialog = waiting;
            }
        }
        if (dialog != null) {
            QuestHandler.openQuestScript(chr, dialog, false, NO_NPC);
        }
    }

    /** Completes a done quest without a dialog. @return the quest when its reward needs its dialog, else null */
    private static QuestInfo finishQuietly(Char chr, int questId, boolean exp) {
        QuestManager qm = chr.getQuestManager();
        QuestInfo qi = QuestData.getQuestInfoById(questId);
        if (qi == null || !qm.isComplete(questId) || !qm.meetsCompleteRequirements(questId)) {
            return null;
        }
        if (ArcaneRewards.handles(chr, questId)) {
            ArcaneRewards.claimDaily(chr, questId, exp);
            return null;
        }
        if (hasScript(qi.getEndScript())) {
            return qi;
        }
        qm.completeQuest(questId, true);
        return null;
    }

    /** Completes the first of the row's quests that is in progress and done. */
    private static Outcome completeReady(Char chr, SchedulerContent content) {
        for (int questId : content.quests()) {
            Outcome outcome = finish(chr, questId);
            if (outcome != Outcome.NOTHING) {
                return outcome;
            }
        }
        return Outcome.NOTHING;
    }

    private static Outcome finish(Char chr, int questId) {
        QuestManager qm = chr.getQuestManager();
        QuestInfo qi = QuestData.getQuestInfoById(questId);
        if (qi == null || !qm.isComplete(questId) || !qm.meetsCompleteRequirements(questId)) {
            return Outcome.NOTHING;
        }
        if (hasScript(qi.getEndScript())) {
            QuestHandler.openQuestScript(chr, qi, false, NO_NPC);
            return Outcome.DIALOG;
        }
        return qm.completeQuest(questId, true) ? Outcome.DONE : Outcome.NOTHING;
    }

    private static Outcome start(Char chr, SchedulerContent content) {
        return start(chr, content, true);
    }

    private static Outcome start(Char chr, SchedulerContent content, boolean allowDialog) {
        QuestManager qm = chr.getQuestManager();
        QuestInfo qi = QuestData.getQuestInfoById(content.quest());
        if (qi == null || !qm.canStartQuest(content.quest())) {
            return Outcome.NOTHING;
        }
        if (hasScript(qi.getStartScript())) {
            if (!allowDialog) {
                return Outcome.NOTHING;
            }
            // the script picks the mission (linkQuest) as the NPC does
            QuestHandler.openQuestScript(chr, qi, true, NO_NPC);
            return Outcome.DIALOG;
        }
        qm.addQuest(QuestData.createQuestFromId(content.quest()));
        return Outcome.DONE;
    }

    private static boolean hasScript(String script) {
        return script != null && !script.isEmpty();
    }

    /** @return the tab's quest row, or null for other rows (field contents can't be started from the planner) */
    private static SchedulerContent content(MaplePlannerTab tab, int row) {
        if (tab == null || tab.getSchedulerTab() == null) {
            return null;
        }
        SchedulerContent content = EtcData.getSchedulerContents(tab.getSchedulerTab()).get(row);
        return content != null && content.isQuest() ? content : null;
    }

    private static SchedulerContent contentByQuest(MaplePlannerTab tab, int questId) {
        if (tab == null || tab.getSchedulerTab() == null) {
            return null;
        }
        return EtcData.getSchedulerContents(tab.getSchedulerTab()).values().stream()
                .filter(c -> c.isQuest() && c.quests().contains(questId)).findAny().orElse(null);
    }
}
