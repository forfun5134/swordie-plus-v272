package net.swordie.ms.client.character.keys;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.orm.dao.QuestDao;
import net.swordie.orm.dao.SworDaoFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * World-share records the client reads account settings from (character data flag 19). The key window's Custom
 * layout: 532 = the keys ("<key 0-88>" = value, the client works out the type; 0x14057FB60, read by 0x143814980
 * from table 0x147755E00, which also lists 533-535), 537 = its quick slots ("<slot 0-31>" = key code; 0x14057FC40,
 * read by 0x143814BD0). One layout for the whole account: a save goes to every character of it. Contributed by irohn
 * (from GitLab).
 */
public final class CustomKeyRecords {

    public static final int FIRST_KEY_RECORD = 532;
    public static final int QUICKSLOT_RECORD = 537;
    public static final int KEYS = 89;
    private static final int[] IDS = {532, 533, 534, 535, QUICKSLOT_RECORD};
    private static final QuestDao questDao = (QuestDao) SworDaoFactory.getByClass(Quest.class);
    /** The key records in the order the client reads them (0x1439c90f0, ids from 0x1477628a0). */
    public static final int[] KEY_RECORD_IDS = {532, 533, 534, 535};
    /**
     * The key setting that means Custom in CREATE_NEW_CHARACTER (the client's own number for it, as Reset > Custom
     * 0x1438145e0 type 6; 0-3 are its built-in layouts, 0x14057f0f0).
     */
    public static final int CUSTOM_KEY_SETTING = 6;

    private CustomKeyRecords() {
    }

    /**
     * The account's Custom layout for the login screen: records 532-535 and 537 (id -> QR value) of the first
     * character that has them. Empty without a Custom quick slot record, which the client also needs before it
     * offers Custom (0x1438177a0).
     */
    public static Map<Integer, String> ofAccount(Account account) {
        if (account == null) {
            return Map.of();
        }
        for (Char chr : account.getCharacters()) {
            QuestManager qm = chr.getQuestManager();
            Quest slots = qm == null ? null : qm.getQuestById(QUICKSLOT_RECORD);
            if (slots == null || slots.getQRValue().isEmpty()) {
                continue;
            }
            Map<Integer, String> records = new HashMap<>();
            records.put(FIRST_KEY_RECORD, keyRecordValue(qm));
            for (int id : KEY_RECORD_IDS) {
                records.putIfAbsent(id, "");
            }
            records.put(QUICKSLOT_RECORD, slots.getQRValue());
            return records;
        }
        return Map.of();
    }

    /** A key map from the Custom layout's records, as Reset > Custom builds it (empty keys stay empty). */
    public static FuncKeyMap toFuncKeyMap(Map<Integer, String> records) {
        FuncKeyMap fkm = new FuncKeyMap(true);
        for (int id : KEY_RECORD_IDS) {
            parse(records.getOrDefault(id, "")).forEach((index, value) -> {
                byte type = FuncKeyRules.customLayoutTypeOf(value);
                if (index >= 0 && index < KEYS && type != FuncKeyRules.TYPE_NONE) {
                    fkm.putKeyBinding(index, type, value);
                }
            });
        }
        return fkm;
    }

    /** The quick slot keys: the Custom record's slots over {@code defaults}. */
    public static List<Integer> quickslots(Map<Integer, String> records, List<Integer> defaults) {
        List<Integer> keys = new ArrayList<>(defaults);
        parse(records.getOrDefault(QUICKSLOT_RECORD, "")).forEach((slot, key) -> {
            if (slot >= 0 && slot < keys.size()) {
                keys.set(slot, key);
            }
        });
        return keys;
    }

    /** "k=v;k=v;" with int keys and values; anything else is skipped. */
    private static Map<Integer, Integer> parse(String qrValue) {
        Map<Integer, Integer> out = new TreeMap<>();
        for (String prop : qrValue.split(";")) {
            String[] kv = prop.split("=");
            if (kv.length == 2) {
                try {
                    out.put(Integer.parseInt(kv[0].trim()), Integer.parseInt(kv[1].trim()));
                } catch (NumberFormatException ignored) {
                    // not a key of the layout
                }
            }
        }
        return out;
    }

    /** The keys of every key record as one record's value (older layouts split them over 532-535). */
    static String keyRecordValue(QuestManager qm) {
        StringBuilder sb = new StringBuilder();
        for (int id : KEY_RECORD_IDS) {
            Quest q = qm.getQuestById(id);
            if (q != null && !q.getQRValue().isEmpty()) {
                if (sb.length() > 0 && sb.charAt(sb.length() - 1) != ';') {
                    sb.append(';');
                }
                sb.append(q.getQRValue());
            }
        }
        return sb.toString();
    }

    /** Moves keys an older layout kept in 533-535 into 532, which is where they all go. */
    private static void mergeKeyRecords(QuestManager qm, Map<Integer, Quest> changed) {
        boolean split = false;
        for (int i = 1; i < KEY_RECORD_IDS.length; i++) {
            Quest q = qm.getQuestById(KEY_RECORD_IDS[i]);
            split |= q != null && !q.getQRValue().isEmpty();
        }
        if (!split) {
            return;
        }
        Quest keys = qm.getOrCreateQuestById(FIRST_KEY_RECORD);
        if (keys == null) {
            return;
        }
        keys.setQrValue(keyRecordValue(qm));
        for (int i = 1; i < KEY_RECORD_IDS.length; i++) {
            Quest q = qm.getQuestById(KEY_RECORD_IDS[i]);
            if (q != null && !q.getQRValue().isEmpty()) {
                q.setQrValue("");
                changed.put(q.getQRKey(), q);
            }
        }
    }

    private static Quest record(Char chr, Map<Integer, Quest> changed, int id) {
        return changed.computeIfAbsent(id, k -> {
            Quest q = chr.getQuestManager().getOrCreateQuestById(k);
            if (q != null) {
                q.convertQRValueToProperties();
            }
            return q;
        });
    }

    /**
     * Puts one key in the records. The records hold only the value; the client works out the type from it
     * (0x14057F6A0: values 0-300 are a menu, action or emotion; nothing else is kept, 0x14057F870), and a key without a
     * property is empty (0x143814980 starts from 89 empty keys). So an emptied key has to be taken out: a value of 0
     * would read back as the Equipment menu, and Reset > Custom would put Equipment on every emptied key.
     */
    public static void setKey(Char chr, Map<Integer, Quest> changed, int index, int type, int value) {
        if (index < 0 || index >= KEYS) {
            return;
        }
        if (!changed.containsKey(FIRST_KEY_RECORD)) {
            mergeKeyRecords(chr.getQuestManager(), changed);
        }
        Quest q = record(chr, changed, FIRST_KEY_RECORD);
        if (q == null) {
            return;
        }
        if (FuncKeyRules.isCustomLayoutType(type)) {
            q.setProperty(String.valueOf(index), value);
        } else if (q.getProperties().remove(String.valueOf(index)) != null) {
            q.setQRValueToProperties();
        }
    }

    public static void setQuickslots(Char chr, Map<Integer, Quest> changed, List<Integer> keys) {
        Quest q = record(chr, changed, QUICKSLOT_RECORD);
        if (q != null) {
            for (int i = 0; i < keys.size(); i++) {
                q.setProperty(String.valueOf(i), keys.get(i));
            }
        }
    }

    /**
     * Custom is one layout for the whole account: the saved records go to every other character of it, in memory and
     * in the database, so each of them logs in with this layout and the creation screen offers it.
     */
    public static void shareWithAccount(Char chr) {
        Account account = chr.getAccount();
        QuestManager own = chr.getQuestManager();
        if (account == null || own == null) {
            return;
        }
        for (Char other : account.getCharacters()) {
            QuestManager oqm = other.getId() == chr.getId() ? null : other.getQuestManager();
            if (oqm == null) {
                continue;
            }
            List<Quest> copied = copy(own, oqm);
            if (!copied.isEmpty()) {
                questDao.saveOrUpdate(oqm, copied);
            }
        }
    }

    /** Copies the Custom records that differ from {@code from} into {@code to}; returns the records it changed. */
    static List<Quest> copy(QuestManager from, QuestManager to) {
        List<Quest> changed = new ArrayList<>();
        for (int id : IDS) {
            Quest src = from.getQuestById(id);
            String value = src == null ? "" : src.getQRValue();
            Quest dst = to.getQuestById(id);
            if (dst == null && value.isEmpty() || dst != null && dst.getQRValue().equals(value)) {
                continue;
            }
            dst = dst == null ? to.getOrCreateQuestById(id) : dst;
            if (dst != null) {
                dst.setQrValue(value);
                changed.add(dst);
            }
        }
        return changed;
    }

    public static void send(Char chr, Iterable<Quest> records) {
        for (Quest q : records) {
            if (q != null) {
                chr.write(WvsContext.message(MessagePacket.worldShareRecordMessage(q)));
            }
        }
    }

    /** The Custom layout's records for the world-share list. */
    public static List<Quest> forWorldShare(Char chr) {
        List<Quest> records = forWorldShare(chr, IDS);
        QuestManager qm = chr.getQuestManager();
        if (qm != null && records.stream().anyMatch(q -> q.getQRKey() != FIRST_KEY_RECORD && q.getQRKey() != QUICKSLOT_RECORD)) {
            mergeKeyRecords(qm, new HashMap<>());
            records = forWorldShare(chr, IDS);
        }
        return records;
    }

    /** The character's records of these ids for the world-share list; with none, the account's first copy. */
    public static List<Quest> forWorldShare(Char chr, int[] ids) {
        List<Quest> out = new ArrayList<>();
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return out;
        }
        if (!hasAny(qm, ids)) {
            copyFromAccount(chr, qm, ids);
        }
        for (int id : ids) {
            Quest q = qm.getQuestById(id);
            if (q != null && !q.getQRValue().isEmpty()) {
                out.add(q);
            }
        }
        return out;
    }

    private static boolean hasAny(QuestManager qm, int[] ids) {
        for (int id : ids) {
            Quest q = qm.getQuestById(id);
            if (q != null && !q.getQRValue().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static void copyFromAccount(Char chr, QuestManager qm, int[] ids) {
        Account account = chr.getAccount();
        if (account == null) {
            return;
        }
        for (Char other : account.getCharacters()) {
            QuestManager oqm = other.getId() == chr.getId() ? null : other.getQuestManager();
            if (oqm == null || !hasAny(oqm, ids)) {
                continue;
            }
            for (int id : ids) {
                Quest from = oqm.getQuestById(id);
                if (from != null && !from.getQRValue().isEmpty()) {
                    Quest q = qm.getOrCreateQuestById(id);
                    if (q != null) {
                        q.setQrValue(from.getQRValue());
                    }
                }
            }
            return;
        }
    }
}
