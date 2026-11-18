package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Toggle skills that were on at logout are on again at the next login (resources/data/toggle-skills.tsv, setting
 * toggle_skills_kept). Kept in a server-only quest record as "skill=value;..."; a login casts each one again the way
 * the skill key does.
 */
public final class ToggleSkillMemory {
    private static final Logger log = LogManager.getLogger(ToggleSkillMemory.class);

    public static final int RECORD = 89999910;
    /** quests.qrvalue is a TEXT column */
    static final int RECORD_MAX_LENGTH = 65_535;
    static final int MODE_CASTS_MAX = 3;
    private static final int ON = 1;

    public enum Kind {
        onoff, mode
    }

    public enum Store {
        tsm, questex, none
    }

    public record Row(int skill, Kind kind, Store store, CharacterTemporaryStat stat) {
    }

    /** Casts a skill on the character as its skill key would, without the cost or the cooldown; false if it can't. */
    public interface Caster {
        boolean cast(Char chr, int skillId, int slv);
    }

    private static final Supplier<Map<Integer, Row>> TABLE = DataTable.cached("toggle-skills", t -> {
        Map<Integer, Row> m = new LinkedHashMap<>();
        for (DataTable.Row r : t.rows()) {
            CharacterTemporaryStat stat = r.has("stat") ? CharacterTemporaryStat.valueOf(r.str("stat").trim()) : null;
            m.put(r.i("skill"), new Row(r.i("skill"), Kind.valueOf(r.str("kind").trim()),
                    Store.valueOf(r.str("store").trim()), stat));
        }
        return Collections.unmodifiableMap(m);
    });

    private ToggleSkillMemory() {
    }

    public static Map<Integer, Row> rows() {
        return TABLE.get();
    }

    /** Called first on logout (Char#logout): the toggles on now replace the ones kept before. */
    public static void onLogout(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getTemporaryStatManager() == null) {
            return;
        }
        chr.getQuestManager().setHiddenRecord(RECORD, encode(activeToggles(chr.getTemporaryStatManager())));
    }

    /** Called once on login, after the job handler and the skills are in: casts the kept toggles again. */
    public static List<Integer> onLogin(Char chr, Caster caster) {
        if (chr == null || chr.getQuestManager() == null
                || !ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.TOGGLE_SKILLS_KEPT)) {
            return List.of();
        }
        return restore(chr, decode(chr.getQuestManager().getHiddenRecord(RECORD), chr.getId()), caster);
    }

    static Map<Integer, Integer> activeToggles(TemporaryStatManager tsm) {
        List<Option> options = new ArrayList<>();
        synchronized (tsm.getStatLock()) {
            for (Map.Entry<CharacterTemporaryStat, List<Option>> e : tsm.getCurrentStats().entrySet()) {
                options.addAll(e.getValue());
            }
        }
        Map<Integer, Integer> on = new LinkedHashMap<>();
        for (Row row : rows().values()) {
            if (row.store() == Store.tsm && hasUnlimited(options, row.skill())) {
                on.put(row.skill(), row.kind() == Kind.mode ? modeOf(tsm, row) : ON);
            }
        }
        return on;
    }

    static List<Integer> restore(Char chr, Map<Integer, Integer> kept, Caster caster) {
        List<Integer> restored = new ArrayList<>();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        for (Map.Entry<Integer, Integer> e : kept.entrySet()) {
            int skillId = e.getKey();
            Row row = rows().get(skillId);
            if (row == null || row.store() != Store.tsm || tsm.hasStatBySkillId(skillId)) {
                continue;
            }
            int keySkill = SkillConstants.getHexaBoostKeySkill(skillId, chr::hasSkill);
            int slv = chr.getSkillLevel(keySkill);
            if (slv <= 0) {
                continue;
            }
            try {
                int casts = 0;
                do {
                    if (!caster.cast(chr, keySkill, slv)) {
                        log.info(String.format("Character %d: field %d allows no skills, toggle skill %d stays off",
                                chr.getId(), chr.getFieldID(), skillId));
                        break;
                    }
                    casts++;
                } while (row.kind() == Kind.mode && casts < MODE_CASTS_MAX && tsm.hasStatBySkillId(skillId)
                        && modeOf(tsm, row) != e.getValue());
                if (tsm.hasStatBySkillId(skillId)) {
                    restored.add(skillId);
                }
            } catch (RuntimeException ex) {
                log.warn(String.format("Character %d: toggle skill %d not restored at login", chr.getId(), skillId), ex);
            }
        }
        if (!restored.isEmpty()) {
            log.info(String.format("Character %d: toggle skills on again after login %s", chr.getId(), restored));
        }
        return restored;
    }

    private static boolean hasUnlimited(List<Option> options, int skillId) {
        for (Option o : options) {
            if (o.rOption == skillId && o.tOption <= 0) {
                return true;
            }
        }
        return false;
    }

    private static int modeOf(TemporaryStatManager tsm, Row row) {
        Option o = row.stat() == null ? null : tsm.getOptByCTSAndSkill(row.stat(), row.skill());
        return o == null ? ON : o.nOption;
    }

    static String encode(Map<Integer, Integer> on) {
        return encode(on, RECORD_MAX_LENGTH);
    }

    /** Whole entries only, as many as fit in maxLength. */
    static String encode(Map<Integer, Integer> on, int maxLength) {
        StringBuilder sb = new StringBuilder();
        int kept = 0;
        for (Map.Entry<Integer, Integer> e : on.entrySet()) {
            String part = (kept == 0 ? "" : ";") + e.getKey() + "=" + e.getValue();
            if (sb.length() + part.length() > maxLength) {
                log.warn(String.format("Toggle skill record full after %d entries; %d and later not kept", kept, e.getKey()));
                break;
            }
            sb.append(part);
            kept++;
        }
        return sb.toString();
    }

    static Map<Integer, Integer> decode(String record) {
        return decode(record, 0);
    }

    static Map<Integer, Integer> decode(String record, int charId) {
        Map<Integer, Integer> kept = new LinkedHashMap<>();
        if (record == null || record.isEmpty()) {
            return kept;
        }
        for (String part : record.split(";")) {
            int eq = part.indexOf('=');
            try {
                kept.put(Integer.parseInt(part.substring(0, Math.max(eq, 0)).trim()),
                        Integer.parseInt(part.substring(eq + 1).trim()));
            } catch (NumberFormatException ex) {
                log.warn(String.format("Character %d: toggle skill record part '%s' is not skill=value, skipped", charId, part));
            }
        }
        return kept;
    }
}
