package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.world.field.Field;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Shows hidden story NPCs when the player's quests need them.
 * <p>
 * Many quest NPCs are hidden in Npc.wz (info/hide) and only appear when a quest record key says so: e.g. Rasol in
 * Subway Tunnel 4 (3004609) needs key "09" = "h1" on record 37600 (conditionN in Npc.wz). On live servers the quest
 * scripts set those keys. When a player enters a map, or starts or finishes a quest, every such NPC in the map that
 * ends one of the player's quests in progress, or starts a quest the player can take now, gets its "show" key set.
 * A key is only changed while the NPC is hidden (unset or a hiding value), so a pose or state a script chose for a
 * visible NPC is kept. NPCs that appear by quest state are handled by the client itself.
 * <p>
 * Some story NPCs stand on the spot of a look-alike that is visible by default (Chouxian in Shangri-La): the look-alike
 * has its own record key whose value hides it (Npc.wz conditionN with hide), and it gets that value while the story NPC
 * is needed, so the player clicks the one with the quest. Once no quest needs the story NPC, the two swap back.
 * <p>
 * Records that are real quests (e.g. Purrfect Rangers, whose NPCs key on their own quest) are left out: creating
 * them would start the quest.
 * <p>
 * The table (resources/data/quest-npc-visibility.tsv) was generated from Npc.wz and Quest.wz (v232, then v265:
 * start quests redone without the retired ones, and the hidden NPCs of the v265 questlines added): Arcane River,
 * Cernium, Hotel Arcus, Odium, Partem, Sellas, Elodin, Mushroom Shrine, Korean Folk Town, Detective Rave, Purrfect
 * Rangers, ...
 */
public class QuestNpcVisibility {

    /** a record key that shows the NPC: show = the value that shows it, hide = the values that hide it (a,b) */
    private record KeyShow(int record, String key, String show, String hide) {
    }

    /** the look-alike's record key standing where the NPC shows: show = the value that shows it, hide = hides it */
    private record Cover(int record, String key, String show, String hide) {
    }

    /** the whole value of a record that isn't a quest (Mushroom Shrine, Korean Folk Town, Afterlands, ...) */
    private record ValueShow(int record, String show, String hide) {
    }

    /**
     * Hidden quest NPC template id -> the quests (not auto-start) it hands out, its key or value record, and its own
     * quest whose record key "hide" = "off" shows it (Purrfect Rangers).
     */
    private record Tables(Map<Integer, int[]> startQuests, Map<Integer, KeyShow> keyShow,
                          Map<Integer, ValueShow> valueShow, Map<Integer, Integer> ownQuestShow,
                          Map<Integer, Cover> covers, Set<Integer> showRecords) {
    }

    /** quest-npc-visibility.tsv: kind (start/key/value/own/covers), npc, record, key, show, hide, quests */
    private static final Supplier<Tables> TABLES = DataTable.cached("quest-npc-visibility", t -> {
        Map<Integer, int[]> start = new HashMap<>();
        Map<Integer, KeyShow> key = new HashMap<>();
        Map<Integer, ValueShow> value = new HashMap<>();
        Map<Integer, Integer> own = new HashMap<>();
        Map<Integer, Cover> covers = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            int npc = r.i("npc");
            switch (r.str("kind").trim()) {
                case "start" -> start.put(npc, r.ints("quests"));
                case "key" -> key.put(npc, new KeyShow(r.i("record"), r.str("key"), r.str("show"), r.str("hide")));
                case "value" -> value.put(npc, new ValueShow(r.i("record"), r.str("show"), r.str("hide")));
                case "own" -> own.put(npc, r.i("quests"));
                case "covers" -> covers.put(npc, new Cover(r.i("record"), r.str("key"), r.str("show"),
                        r.str("hide")));
                default -> throw new IllegalArgumentException("quest-npc-visibility.tsv line " + r.line()
                        + ": unknown kind " + r.str("kind"));
            }
        }
        Set<Integer> records = new HashSet<>();
        key.values().forEach(k -> records.add(k.record()));
        value.values().forEach(v -> records.add(v.record()));
        covers.values().forEach(c -> records.add(c.record()));
        return new Tables(Map.copyOf(start), Map.copyOf(key), Map.copyOf(value), Map.copyOf(own), Map.copyOf(covers),
                Set.copyOf(records));
    });

    /** Whether a hidden NPC shows by this record (a key or the whole value), so the client needs it at login too. */
    public static boolean isShowRecord(int recordId) {
        return TABLES.get().showRecords().contains(recordId);
    }

    /**
     * Shows the hidden NPCs in the player's map that their quests need right now.
     */
    public static void refresh(Char chr) {
        Field field = chr == null ? null : chr.getField();
        if (field == null) {
            return;
        }
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Tables tables = TABLES.get();
        Set<Integer> endNpcs = null;
        for (Npc npc : field.getNpcs()) {
            int templateId = npc.getTemplateId();
            KeyShow flag = tables.keyShow().get(templateId);
            ValueShow valueFlag = tables.valueShow().get(templateId);
            Integer ownQuest = tables.ownQuestShow().get(templateId);
            if (flag == null && valueFlag == null && ownQuest == null) {
                continue;
            }
            if (endNpcs == null) {
                endNpcs = new HashSet<>();
                for (Quest quest : qm.getQuestsInProgress()) {
                    QuestInfo qi = QuestData.getQuestInfoById(quest.getQRKey());
                    if (qi != null && qi.getEndNpc() != 0) {
                        endNpcs.add(qi.getEndNpc());
                    }
                }
            }
            Cover cover = tables.covers().get(templateId);
            if (!endNpcs.contains(templateId) && !canStartAQuest(qm, templateId)) {
                if (cover != null && flag != null) {
                    swapBack(chr, qm, flag, cover);
                }
                continue;
            }
            if (flag != null) {
                setShowFlag(chr, qm, flag.record(), flag.key(), flag.show(), flag.hide());
            }
            if (cover != null) {
                hideLookAlike(chr, qm, cover);
            }
            if (valueFlag != null) {
                setShowValue(chr, qm, valueFlag.record(), valueFlag.show(), valueFlag.hide());
            }
            if (ownQuest != null) {
                showWithOwnQuest(chr, qm, ownQuest);
            }
        }
    }

    /**
     * Sets the quest record key that makes the client show a hidden NPC (what the live scripts do), unless the NPC
     * is already shown in some state.
     */
    private static void setShowFlag(Char chr, QuestManager qm, int recordId, String key, String value,
                                    String hideValues) {
        Quest record = qm.getQuestById(recordId);
        String current = record == null ? null : record.getProperty(key);
        if (current != null && !current.isEmpty() && !("," + hideValues + ",").contains("," + current + ",")) {
            return; // already visible (this or another visible state)
        }
        if (record == null) {
            record = QuestData.createQuestFromId(recordId);
            qm.addCustomQuest(record);
        }
        record.setProperty(key, value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    /** Gives the look-alike's record key the value that hides it, unless it has it already. */
    private static void hideLookAlike(Char chr, QuestManager qm, Cover cover) {
        Quest record = qm.getQuestById(cover.record());
        if (record != null && cover.hide().equals(record.getProperty(cover.key()))) {
            return;
        }
        if (record == null) {
            record = QuestData.createQuestFromId(cover.record());
            qm.addCustomQuest(record);
        }
        record.setProperty(cover.key(), cover.hide());
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    /** The story NPC no longer needed: it hides again and the look-alike it stood over shows again. */
    private static void swapBack(Char chr, QuestManager qm, KeyShow flag, Cover cover) {
        boolean changed = setIfIs(qm, flag.record(), flag.key(), flag.show(), flag.hide().split(",")[0]);
        changed |= setIfIs(qm, cover.record(), cover.key(), cover.hide(), cover.show());
        if (changed) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(qm.getQuestById(cover.record()))));
            if (flag.record() != cover.record()) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(qm.getQuestById(flag.record()))));
            }
        }
    }

    private static boolean setIfIs(QuestManager qm, int recordId, String key, String from, String to) {
        Quest record = qm.getQuestById(recordId);
        if (record == null || !from.equals(record.getProperty(key))) {
            return false;
        }
        record.setProperty(key, to);
        return true;
    }

    /**
     * Sets the whole value of a (non-quest) record that makes the client show a hidden NPC, unless it's already shown.
     */
    private static void setShowValue(Char chr, QuestManager qm, int recordId, String value, String hideValues) {
        Quest record = qm.getQuestById(recordId);
        String current = record == null ? null : record.getCustomQrValue();
        if (current != null && !current.isEmpty() && !("," + hideValues + ",").contains("," + current + ",")) {
            return;
        }
        if (record == null) {
            record = QuestData.createQuestFromId(recordId);
            qm.addCustomQuest(record);
        }
        record.setQrValue(value);
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(record)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    /**
     * Purrfect Rangers NPCs show when their own quest's record has hide=off. Never starts the quest: in progress, the
     * key is saved on the quest; otherwise it's only sent to the client.
     */
    private static void showWithOwnQuest(Char chr, QuestManager qm, int questId) {
        Quest quest = qm.getQuestById(questId);
        if (quest != null && quest.getStatus() == QuestStatus.Started) {
            if (!"off".equals(quest.getProperty("hide"))) {
                quest.setProperty("hide", "off");
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
            }
        } else if (quest == null) {
            Quest view = new Quest();
            view.setQRKey(questId);
            view.setQrValue("hide=off");
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(view)));
        }
    }

    private static boolean canStartAQuest(QuestManager qm, int npcTemplateId) {
        int[] quests = TABLES.get().startQuests().get(npcTemplateId);
        if (quests == null) {
            return false;
        }
        for (int questId : quests) {
            if (!qm.hasQuestInProgress(questId) && !qm.hasQuestCompleted(questId) && qm.canStartQuestQuietly(questId)) {
                return true;
            }
        }
        return false;
    }
}
