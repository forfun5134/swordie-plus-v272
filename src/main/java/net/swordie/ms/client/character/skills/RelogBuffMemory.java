package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.ItemBuffs;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The item and skill buffs GMS keeps through a logout (resources/data/relog-buffs.tsv): each is saved with its own end
 * time in a server-only quest record and put back at the next login with what is left, so it never lasts longer than
 * it would have without the relog. One that ran out while offline is dropped.
 */
public final class RelogBuffMemory {
    private static final Logger log = LogManager.getLogger(RelogBuffMemory.class);

    public static final int RECORD = 89999911;
    /** quests.qrvalue is a TEXT column */
    static final int RECORD_MAX_LENGTH = 65_535;

    /** One kept stat: the buff's stat, its reason (-item id or skill id), its values and when it ends (epoch ms). */
    public record Kept(CharacterTemporaryStat stat, int reason, int value, int x, long end) {
    }

    private record Table(Set<Integer> items, Set<Integer> skills, Map<Integer, Integer> buffOfCashItem) {
    }

    private static final Supplier<Table> TABLE = DataTable.cached("relog-buffs", t -> {
        Set<Integer> items = new HashSet<>();
        Set<Integer> skills = new HashSet<>();
        Map<Integer, Integer> from = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            int id = r.i("id");
            if ("skill".equals(r.str("kind").trim())) {
                skills.add(id);
            } else {
                items.add(id);
                if (r.has("from")) {
                    from.put(r.i("from"), id);
                }
            }
        }
        return new Table(Collections.unmodifiableSet(items), Collections.unmodifiableSet(skills),
                Collections.unmodifiableMap(from));
    });

    private RelogBuffMemory() {
    }

    /** The buff item an item gives: a Cash item's info/stateChangeItem buff, else the item itself. */
    public static int buffItemOf(int itemId) {
        return TABLE.get().buffOfCashItem().getOrDefault(itemId, itemId);
    }

    /** Whether a buff with this reason (-item id, or a skill id) is kept through a relog. */
    public static boolean isKept(int reason) {
        Table table = TABLE.get();
        int item = ItemBuffs.itemOfReason(reason);
        return item > 0 ? table.items().contains(buffItemOf(item)) : table.skills().contains(reason);
    }

    /**
     * On logout and every save (Char#logout, AutoSave): the kept buffs on now replace the ones saved before. Not before
     * the login put the saved ones back.
     */
    public static void keep(Char chr) {
        if (chr == null || !chr.isInit() || chr.getQuestManager() == null || chr.getTemporaryStatManager() == null) {
            return;
        }
        String now = encode(snapshot(chr.getTemporaryStatManager(), System.currentTimeMillis()));
        String saved = chr.getQuestManager().getHiddenRecord(RECORD);
        if (!now.equals(saved == null ? "" : saved)) {
            chr.getQuestManager().setHiddenRecord(RECORD, now);
        }
    }

    /**
     * Called once on login, after SET_FIELD: the saved buffs that haven't run out go back on with the time they have
     * left, in one TEMPORARY_STAT_SET as GMS sends them right after the field.
     */
    public static List<Kept> onLogin(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getTemporaryStatManager() == null) {
            return List.of();
        }
        String record = chr.getQuestManager().getHiddenRecord(RECORD);
        if (record == null || record.isEmpty()) {
            return List.of();
        }
        List<Kept> restored = restore(chr.getTemporaryStatManager(), decode(record, chr.getId()), System.currentTimeMillis());
        if (!restored.isEmpty()) {
            chr.getTemporaryStatManager().sendSetStatPacket();
            log.info(String.format("Character %d: %d buff stats kept through the relog", chr.getId(), restored.size()));
        }
        return restored;
    }

    static List<Kept> snapshot(TemporaryStatManager tsm, long now) {
        List<Kept> kept = new ArrayList<>();
        synchronized (tsm.getStatLock()) {
            for (Map.Entry<CharacterTemporaryStat, List<Option>> e : tsm.getCurrentStats().entrySet()) {
                CharacterTemporaryStat stat = e.getKey();
                for (Option o : e.getValue()) {
                    if (o.tOption <= 0 || o.byMob || !isKept(o.rOption)
                            || (stat == CharacterTemporaryStat.IndieBuffIcon && o.rOption > 0)) {
                        continue; // a skill's icon comes back with its stat
                    }
                    long end = o.tStartLong + (o.isInMillis() ? o.tOption : o.tOption * 1000L);
                    if (end > now) {
                        int item = ItemBuffs.itemOfReason(o.rOption);
                        int reason = item > 0 ? ItemBuffs.reasonOf(buffItemOf(item)) : o.rOption;
                        kept.add(new Kept(stat, reason, o.nOption, o.xOption, end));
                    }
                }
            }
        }
        return kept;
    }

    static List<Kept> restore(TemporaryStatManager tsm, List<Kept> saved, long now) {
        List<Kept> restored = new ArrayList<>();
        for (Kept k : saved) {
            long left = k.end() - now;
            if (left <= 0 || !isKept(k.reason()) || tsm.getOptByCTSAndSkill(k.stat(), k.reason()) != null) {
                continue;
            }
            Option o = new Option(k.value(), k.reason(), (int) Math.min(left, Integer.MAX_VALUE));
            o.xOption = k.x();
            o.setInMillis(true);
            o.tStartLong = now;
            tsm.putCharacterStatValue(k.stat(), o, true);
            restored.add(k);
        }
        return restored;
    }

    static String encode(List<Kept> kept) {
        return encode(kept, RECORD_MAX_LENGTH);
    }

    /** Whole entries only, as many as fit in maxLength. */
    static String encode(List<Kept> kept, int maxLength) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kept.size(); i++) {
            Kept k = kept.get(i);
            String part = (i == 0 ? "" : ";") + k.stat().name() + "," + k.reason() + "," + k.value() + "," + k.x()
                    + "," + k.end();
            if (sb.length() + part.length() > maxLength) {
                log.warn(String.format("Relog buff record full after %d entries; %s of %d and later not kept", i,
                        k.stat(), k.reason()));
                break;
            }
            sb.append(part);
        }
        return sb.toString();
    }

    static List<Kept> decode(String record, int charId) {
        List<Kept> kept = new ArrayList<>();
        if (record == null || record.isEmpty()) {
            return kept;
        }
        for (String part : record.split(";")) {
            String[] f = part.split(",");
            try {
                kept.add(new Kept(CharacterTemporaryStat.valueOf(f[0].trim()), Integer.parseInt(f[1].trim()),
                        Integer.parseInt(f[2].trim()), Integer.parseInt(f[3].trim()), Long.parseLong(f[4].trim())));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException ex) {
                log.warn(String.format("Character %d: relog buff record part '%s' is not stat,reason,value,x,end, skipped",
                        charId, part));
            }
        }
        return kept;
    }
}
