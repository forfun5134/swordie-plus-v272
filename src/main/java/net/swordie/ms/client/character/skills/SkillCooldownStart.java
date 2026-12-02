package net.swordie.ms.client.character.skills;

import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public final class SkillCooldownStart {
    public enum Trigger {
        cast, attack, prepare, release, shootobj, grenade, none
    }

    public record Rule(Trigger trigger, int key, int timeSkill, int fixedMs) {
    }

    private record Entry(List<Rule> rules, Set<Trigger> seen) {
    }

    private static final String FIXED = "fixed";
    private static final int MIN_SEEN = 3;

    private static final Supplier<Map<Integer, Entry>> TABLE = DataTable.cached("skill-cooldown-start", t -> {
        Map<Integer, Entry> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            Trigger trigger = triggerOf(r.str("trigger").trim());
            if (trigger == null) {
                continue;
            }
            int skill = r.i("skill");
            Entry e = m.computeIfAbsent(skill, k -> new Entry(new ArrayList<>(), EnumSet.noneOf(Trigger.class)));
            for (String kind : r.str("seen").split(",")) {
                String[] count = kind.trim().split("=");
                Trigger seen = triggerOf(count[0]);
                if (seen != null && count.length == 2 && Integer.parseInt(count[1]) >= MIN_SEEN) {
                    e.seen().add(seen);
                }
            }
            if (trigger == Trigger.none) {
                continue;
            }
            int key = r.i("key", skill);
            boolean fixed = FIXED.equals(r.str("ms_rule").trim()) && !r.has("wz_ms");
            e.rules().add(new Rule(trigger, key, r.i("from", key), fixed ? r.i("sent_ms", 0) : 0));
        }
        return m;
    });

    private SkillCooldownStart() {
    }

    private static Trigger triggerOf(String name) {
        for (Trigger t : Trigger.values()) {
            if (t.name().equals(name)) {
                return t;
            }
        }
        return null;
    }

    public static Trigger kindOf(SkillUseSource source) {
        return switch (source) {
            case AttackUseRequest -> Trigger.attack;
            case SkillUseRequest -> Trigger.cast;
            case ThrowGrenadeRequest -> Trigger.grenade;
            case ShootObjCreateRequest -> Trigger.shootobj;
        };
    }

    /** The skill's own row, else the row of the skill it replaces on the quickslot (a HEXA skill without its own). */
    private static Entry entryOf(int skillId) {
        Entry e = TABLE.get().get(skillId);
        int base = SkillConstants.getHexaBranchBaseSkill(skillId);
        return e != null || base == skillId ? e : TABLE.get().get(base);
    }

    public static List<Rule> started(int skillId, Trigger kind) {
        Entry e = entryOf(skillId);
        if (e == null) {
            return List.of();
        }
        boolean inherited = !TABLE.get().containsKey(skillId);
        List<Rule> out = new ArrayList<>();
        for (Rule r : e.rules()) {
            if (r.trigger() != kind) {
                continue;
            }
            // an inherited rule keeps the base's key and the HEXA skill's own cooltime, also where the base's time
            // comes from another skill (Power of Destiny's from its pick)
            out.add(inherited ? new Rule(r.trigger(), r.key(), skillId, r.fixedMs()) : r);
        }
        return out;
    }

    /**
     * The other skill ids GMS sends a skill's cooldown for, with the skill's own time: the weakened Dark Omen
     * (14121012, what the client casts while Shadow Bat is on) gets Dark Omen's cooldown, and the client checks that
     * id before it sends the cast.
     */
    public static List<Integer> sharedKeys(int skillId) {
        Entry e = TABLE.get().get(skillId);
        if (e == null) {
            return List.of();
        }
        List<Integer> out = new ArrayList<>();
        for (Rule r : e.rules()) {
            if (r.key() != skillId && r.timeSkill() == skillId && r.fixedMs() == 0 && !out.contains(r.key())) {
                out.add(r.key());
            }
        }
        return out;
    }

    public static boolean skips(int skillId, Trigger kind) {
        Entry e = entryOf(skillId);
        if (e == null || !e.seen().contains(kind)) {
            return false;
        }
        for (Rule r : e.rules()) {
            if (r.trigger() == kind) {
                return false;
            }
        }
        return true;
    }

    public static int size() {
        return TABLE.get().size();
    }
}
