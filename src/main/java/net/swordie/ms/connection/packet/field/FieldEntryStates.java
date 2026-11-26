package net.swordie.ms.connection.packet.field;

import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.jobs.ExtraSystemGauge;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MapLoadable;
import net.swordie.ms.connection.packet.NpcPool;
import net.swordie.ms.connection.packet.UserPool;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.HolidayEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** The event and bonus EXP states the client is told are off every time it enters a field. */
public final class FieldEntryStates {

    private static final int[] BONUS_EXP_RATE_TYPES = {0x11, 0x41, 0x31};
    private static final int[] BONUS_EXP_RATE_TYPES_EXTENDED = {0x0C, 0x0D, 0x0F, 0x10};
    private static final int[] EVENT_SWITCH_IDS = {0x49E, 0x76C, 0x507, 0x48E, 0x52A, 0x493, 0x497};
    private static final int[] ZODIAC_EVENT_IDS = {0, 1, 3};

    private static final Supplier<Set<Integer>> RELAY_BLOCKED_FIELDS = DataTable.cached("maple-relay-blocked-272",
            t -> t.rows().stream().map(r -> r.i("field")).collect(Collectors.toUnmodifiableSet()));
    /** GMS sends MAPLE_RELAY_BLOCK_FIELD twice after the SET_FIELD of every field change (867 on GMS v272). */
    private static final int RELAY_BLOCK_REPEATS = 2;

    private static final Supplier<int[]> KEPT_BUFF_SKILLS = DataTable.cached("kept-buff-skills",
            t -> t.rows().stream().mapToInt(r -> r.i("skill")).toArray());

    private static final Supplier<Map<Integer, int[]>> NPC_TEMPLATE_LISTS = DataTable.cached("npc-template-list-272",
            t -> t.rows().stream().collect(Collectors.toUnmodifiableMap(r -> r.i("field"), r -> r.ints("npcs"))));

    private static final Supplier<Set<Integer>> EVENT_TAG_FIELDS = DataTable.cached("field-event-tags-272",
            t -> t.rows().stream().map(r -> r.i("field")).collect(Collectors.toUnmodifiableSet()));

    private FieldEntryStates() {
    }

    /** Sent between FORCED_STAT_RESET and SET_QUICK_MOVE_INFO (resources/data/npc-template-list-272.tsv). */
    public static List<OutPacket> npcTemplateList(int fieldId) {
        int[] npcs = NPC_TEMPLATE_LISTS.get().get(fieldId);
        return npcs == null ? List.of() : List.of(NpcPool.npcTemplateList(npcs));
    }

    /** Sent right after SET_QUICK_MOVE_INFO (resources/data/field-event-tags-272.tsv). */
    public static List<OutPacket> eventTags(int fieldId) {
        if (!EVENT_TAG_FIELDS.get().contains(fieldId)) {
            return List.of();
        }
        List<OutPacket> packets = new ArrayList<>();
        for (String tag : MapLoadable.HIDDEN_EVENT_TAGS) {
            packets.add(MapLoadable.tagFade(tag, false, 0));
        }
        packets.add(MapLoadable.eventTagStateInit());
        packets.add(MapLoadable.tagGroups(MapLoadable.HIDDEN_EVENT_TAGS, MapLoadable.HIDDEN_EVENT_TAGS));
        return packets;
    }

    /** Quest.wz 7707 (normalAutoStart, dayByDay): GMS announces it on every field entry until it is done for the day. */
    private static final int MIDNIGHT_REST_QUEST = 7707;

    public static void sendQuestsArrived(Char chr) {
        if (!HolidayEvents.doneToday(chr, MIDNIGHT_REST_QUEST)) {
            chr.write(WvsContext.questArrivedEffect(MIDNIGHT_REST_QUEST));
        }
        sendNotifierQuests(chr);
    }

    /**
     * Chase's Stellar Detectives chain (npc 9400031), 59700 to 59757: Quest.wz quests offered through the quest notifier
     * (autoStart + normalAutoStart). The client does not list these by itself: the server registers each one
     * (TryRegisterAutoStartQuest), and only then does it show in the quest notifier and the Available tab.
     */
    private static final int FIRST_NOTIFIER_QUEST = 59700;
    private static final int LAST_NOTIFIER_QUEST = 59757;
    static final int[] NOTIFIER_QUESTS =
            java.util.stream.IntStream.rangeClosed(FIRST_NOTIFIER_QUEST, LAST_NOTIFIER_QUEST).toArray();

    /** @return whether completing this quest can make the next notifier quest available */
    public static boolean isNotifierQuest(int questId) {
        return questId >= FIRST_NOTIFIER_QUEST && questId <= LAST_NOTIFIER_QUEST;
    }

    /** Registers every notifier quest this character can start now, hasn't taken, and that has a start script here. */
    public static void sendNotifierQuests(Char chr) {
        var qm = chr.getQuestManager();
        var sm = chr.getScriptManager();
        if (qm == null || sm == null) {
            return;
        }
        for (int questId : NOTIFIER_QUESTS) {
            if (qm.getQuestById(questId) != null || !qm.canStartQuestQuietly(questId)) {
                continue;
            }
            QuestInfo qi = QuestData.getQuestInfoById(questId);
            String script = qi == null || qi.getStartScript() == null || qi.getStartScript().isEmpty()
                    ? questId + "s" : qi.getStartScript();
            if (sm.hasScript(script, ScriptType.Quest)) {
                chr.write(WvsContext.broadcastMsg(BroadcastMsg.tryRegisterAutoStartQuest(questId)));
            }
        }
    }

    /** Maple Relay blocked in the fields GMS v272 blocks it in (resources/data/maple-relay-blocked-272.tsv). */
    public static void sendMapleRelay(Char chr, int fieldId) {
        boolean blocked = relayBlocked(fieldId);
        for (int i = 0; i < RELAY_BLOCK_REPEATS; i++) {
            chr.write(FieldPacket.mapleRelayBlockField(blocked));
        }
    }

    static boolean relayBlocked(int fieldId) {
        return RELAY_BLOCKED_FIELDS.get().contains(fieldId);
    }

    public static void send(Char chr) {
        for (int type : BONUS_EXP_RATE_TYPES) {
            chr.write(WvsContext.bonusExpRateCleared(type, false));
        }
        for (int type : BONUS_EXP_RATE_TYPES_EXTENDED) {
            chr.write(WvsContext.bonusExpRateCleared(type, true));
        }
        for (int id : EVENT_SWITCH_IDS) {
            chr.write(FieldPacket.eventSwitchOff(id));
        }
        for (int id : ZODIAC_EVENT_IDS) {
            chr.write(FieldPacket.zodiacEventOff(id));
        }
    }

    /** GMS resets these two on every field change, held or not, right before UNK_LOCAL_INT_1486 and SET_FIELD (370 on GMS v272). */
    private static final CharacterTemporaryStat[] FIELD_CHANGE_RESETS = {
            CharacterTemporaryStat.IncMobRateDummy, CharacterTemporaryStat.MobZoneState};

    public static void sendBeforeSetField(Char chr) {
        for (var cts : FIELD_CHANGE_RESETS) {
            chr.getTemporaryStatManager().resetOnClient(cts);
        }
        chr.write(FieldPacket.unkLocalInt1486());
    }

    public static OutPacket keptBuffSkillSet() {
        return WvsContext.keptBuffSkillSet(KEPT_BUFF_SKILLS.get());
    }

    /** The states GMS sends after the field's users and NPCs: the kept buff skills, the 2748 flag off, four empty field lists and the cleared gauge slots. */
    public static void sendAfterUsers(Char chr) {
        chr.write(keptBuffSkillSet());
        chr.write(FieldPacket.fieldFlag2748Off());
        chr.write(FieldPacket.unk915Off());
        chr.write(FieldPacket.unk916());
        chr.write(FieldPacket.fieldRecords2723None());
        chr.write(UserPool.userPairList(List.of()));
        ExtraSystemGauge.sendCleared(chr);
    }
}
