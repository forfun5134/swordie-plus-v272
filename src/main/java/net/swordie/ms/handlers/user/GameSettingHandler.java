package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.QuickMenuLayout;
import net.swordie.ms.client.character.SkillSequences;
import net.swordie.ms.client.character.SkillAlarms;
import net.swordie.ms.client.character.keys.CustomKeyRecords;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Game settings window: the client sends changed options as key/value pairs and reads them back from quest-ex
 * records at login, the Settings window's from the world-share records. Key table: resources/data/game-settings.tsv
 * (the v271 client's key order). Keeping the Settings window across restarts was contributed by irohn (from GitLab).
 */
public class GameSettingHandler {

    private static final Logger log = LogManager.getLogger();

    private record Target(int questId, String key) {
    }

    // In 1106 entry: 4 skill, 4 slot, 1 enabled, 4 sequence key
    private static final int SKILL_ALARM_ENTRY_BYTES = Integer.BYTES * 3 + 1;

    private static final String GAME_TABLE = "game";
    private static final String QUICK_TABLE = "quick";

    // table ("game" for the Settings window, "quick" for the rest) -> key -> record and name
    private static final Supplier<Map<String, Map<Integer, Target>>> TABLES = DataTable.cached("game-settings", t -> {
        Map<String, Map<Integer, Target>> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.computeIfAbsent(r.str("table"), k -> new HashMap<>())
                    .put(r.i("key"), new Target(r.i("record"), r.str("name")));
        }
        return m;
    });

    // record -> setting name -> the highest value the client can save (the table's max column)
    private static final Supplier<Map<Integer, Map<String, Integer>>> LIMITS = DataTable.cached("game-settings", t -> {
        Map<Integer, Map<String, Integer>> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            if (r.has("max")) {
                m.computeIfAbsent(r.i("record"), k -> new HashMap<>()).put(r.str("name"), r.i("max"));
            }
        }
        return m;
    });

    @Handler(op = InHeader.USER_QUICK_SLOT_MODIFIED)
    public static void handleUserQuickSlotModified(Char chr, InPacket inPacket) {
        // int type, byte count, count x (int key, int value)
        int type = inPacket.decodeInt();
        if (inPacket.getUnreadAmount() < 1) {
            return; // type 3 comes alone
        }
        int count = inPacket.decodeByte() & 0xFF;
        Map<Integer, Target> table = TABLES.get().getOrDefault(type == 0 ? GAME_TABLE : QUICK_TABLE, Map.of());
        Map<Integer, Quest> changed = new HashMap<>();
        for (int i = 0; i < count && inPacket.getUnreadAmount() >= 8; i++) {
            int key = inPacket.decodeInt();
            int value = inPacket.decodeInt();
            Target target = table.get(key);
            if (target == null) {
                continue;
            }
            int recordId = type == 0 ? readRecord(chr, target) : target.questId();
            Quest q = changed.computeIfAbsent(recordId, id -> getRecord(chr, id));
            if (q != null) {
                q.setProperty(target.key(), value);
            }
        }
        for (Quest q : changed.values()) {
            if (q != null) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
            }
        }
        if (type == 0) {
            CustomKeyRecords.send(chr, changed.values());
        }
    }

    // Contributed by Twoal (from the Discord).
    @Handler(op = InHeader.USER_QUICK_MENU_LAYOUT)
    public static void handleQuickMenuLayout(Char chr, InPacket inPacket) {
        // byte applyToAll, int count (always 9), count x int icon kind
        boolean applyToAll = inPacket.decodeByte() != 0;
        int count = inPacket.decodeInt();
        if (count != QuickMenuLayout.SLOTS || inPacket.getUnreadAmount() < count * Integer.BYTES) {
            log.warn(String.format("Quick Menu layout from character %d refused: %d slots, %d bytes", chr.getId(),
                    count, inPacket.getUnreadAmount()));
            return;
        }
        List<Integer> kinds = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            kinds.add(inPacket.decodeInt());
        }
        Quest q = QuickMenuLayout.save(chr, new QuickMenuLayout.Request(applyToAll, kinds));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    @Handler(op = InHeader.USER_SKILL_ALARM_REQUEST)
    public static void handleSkillAlarm(Char chr, InPacket inPacket) {
        int size = inPacket.getUnreadAmount();
        decodeSkillAlarm(inPacket).ifPresentOrElse(request -> SkillAlarms.handle(chr, request),
                () -> log.warn("Skill Alarm request from character {} refused: {} bytes", chr.getId(), size));
    }

    /** @return the request, or empty when the packet doesn't fit the client's layout */
    public static Optional<SkillAlarms.Request> decodeSkillAlarm(InPacket in) {
        if (in.getUnreadAmount() < Integer.BYTES) {
            return Optional.empty();
        }
        SkillAlarms.RequestType type = SkillAlarms.RequestType.getByVal(in.decodeInt());
        if (type == null) {
            return Optional.empty();
        }
        boolean remove = type == SkillAlarms.RequestType.REMOVE;
        int count = type == SkillAlarms.RequestType.MOVE ? SkillAlarms.MOVE_ENTRIES : 1;
        if (in.getUnreadAmount() != (remove ? Integer.BYTES : count * SKILL_ALARM_ENTRY_BYTES)) {
            return Optional.empty();
        }
        List<SkillAlarms.Change> changes = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int skillId = remove ? 0 : in.decodeInt();
            int index = in.decodeInt();
            int enabled = remove ? 0 : in.decodeByte() & 0xFF;
            int sequenceKey = remove ? SkillAlarms.NO_SEQUENCE : in.decodeInt();
            SkillAlarms.Slot slot = new SkillAlarms.Slot(skillId, enabled != 0, sequenceKey);
            if (index < 0 || index >= SkillAlarms.SLOTS || enabled > 1 || !slot.valid()) {
                return Optional.empty();
            }
            changes.add(new SkillAlarms.Change(index, slot));
        }
        if (count == SkillAlarms.MOVE_ENTRIES && changes.get(0).index() == changes.get(1).index()) {
            return Optional.empty();
        }
        return Optional.of(new SkillAlarms.Request(type, changes));
    }

    @Handler(op = InHeader.USER_SKILL_SEQUENCE_SKILLS)
    public static void handleSkillSequences(Char chr, InPacket inPacket) {
        int size = inPacket.getUnreadAmount();
        SkillSequences.decode(inPacket).ifPresentOrElse(store -> SkillSequences.save(chr, store),
                () -> log.warn(String.format("Skill sequences from character %d refused: %d bytes", chr.getId(), size)));
    }

    @Handler(op = InHeader.USER_SKILL_SEQUENCE_RUN)
    public static void handleSkillSequenceRun(Char chr, InPacket inPacket) {
        int size = inPacket.getUnreadAmount();
        if (decodeSkillSequenceRun(inPacket).isEmpty()) {
            log.warn(String.format("Skill sequence run from character %d refused: %d bytes", chr.getId(), size));
        }
    }

    /** In 443: 1 byte 0 (stop), or 1 byte 1, 4 tab, 4 row (start); see SkillSequences.run. */
    public static Optional<SkillSequences.Run> decodeSkillSequenceRun(InPacket inPacket) {
        int size = inPacket.getUnreadAmount();
        if (size < 1) {
            return Optional.empty();
        }
        int flag = inPacket.decodeByte();
        boolean start = size == SkillSequences.RUN_START_BYTES;
        int tab = start ? inPacket.decodeInt() : 0;
        int row = start ? inPacket.decodeInt() : 0;
        return SkillSequences.run(size, flag, tab, row);
    }

    /**
     * The Settings window's world-share records in the order the client reads them (table 0x1472C9990, used by
     * 0x140CC4A90 through 0x140771150): it takes a setting from the first of these that has it, so a setting already in
     * an earlier record than its table one (e.g. vM1 in 370 instead of 481) is written there.
     */
    public static final int[] SETTINGS_RECORDS = {368, 369, 370, 481};

    private static int readRecord(Char chr, Target target) {
        var qm = chr.getQuestManager();
        for (int id : SETTINGS_RECORDS) {
            Quest q = qm.getQuestById(id);
            if (q != null && !q.getQRValue().isEmpty() && q.getProperty(target.key()) != null) {
                return id;
            }
        }
        return target.questId();
    }

    /**
     * Record 101563 holds the social and quick settings the client loads at login (0x143213150). A character without
     * it gets the GMS defaults. A value the client can't save (outside 0..max in game-settings.tsv) goes back to its
     * default, or is dropped for the client's own when there is none: a client that couldn't open its registry key
     * sends its never-loaded memory on the Settings window's Confirm. Stored without a packet: it goes out with the
     * character data.
     */
    public static void ensureOverallSettings(Char chr) {
        var qm = chr.getQuestManager();
        Quest q = qm.getQuestById(QuestConstants.OVERAL_SETTING);
        if (q == null) {
            qm.setHiddenRecord(QuestConstants.OVERAL_SETTING, QuestConstants.OVERAL_SETTING_DEFAULT);
            return;
        }
        q.convertQRValueToProperties();
        Map<String, String> saved = q.getProperties();
        Map<String, String> kept = new LinkedHashMap<>(saved);
        Quest defaults = new Quest();
        defaults.setQrValue(QuestConstants.OVERAL_SETTING_DEFAULT);
        List<String> reset = new ArrayList<>();
        LIMITS.get().getOrDefault(QuestConstants.OVERAL_SETTING, Map.of()).forEach((name, max) -> {
            String value = saved.get(name);
            if (value == null || canSave(value, max)) {
                return;
            }
            reset.add(name + "=" + value);
            kept.remove(name);
            String def = defaults.getProperty(name);
            if (def != null) {
                kept.put(name, def);
            }
        });
        if (!reset.isEmpty()) {
            q.replaceProperties(kept);
            log.info(String.format("Settings character %d can't have saved were reset: %s", chr.getId(),
                    String.join(";", reset)));
        }
    }

    private static boolean canSave(String value, int max) {
        return value.matches("\\d{1,9}") && Integer.parseInt(value) <= max;
    }

    private static Quest getRecord(Char chr, int questId) {
        var qm = chr.getQuestManager();
        boolean isNew = qm.getQuestById(questId) == null;
        Quest q = qm.getOrCreateQuestById(questId);
        if (q == null) {
            return null;
        }
        if (isNew) {
            if (questId == QuestConstants.OVERAL_SETTING) {
                q.setQrValue(QuestConstants.OVERAL_SETTING_DEFAULT);
            } else if (questId == QuestConstants.QUICK_SLOT_SETTING) {
                q.setQrValue(QuestConstants.QUICK_SLOT_SETTING_DEFAULT);
            }
        }
        // setProperty rebuilds the value from the property map, so load what's stored first
        q.convertQRValueToProperties();
        return q;
    }
}
