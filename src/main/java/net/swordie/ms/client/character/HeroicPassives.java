package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.WorldType;
import java.util.*;

/** One lifecycle owner for Heroic world skills. No synthetic damage correction. */
public final class HeroicPassives {
    private static final int MARKER = 80000186;
    /** Heroic's stats by character level: GMS v272 keeps it at level 1 and the client reads it at the character's level. */
    public static final int LEVEL_SCALED = 80000187;
    private static final int STORED_LEVEL = 1;
    private static final int MAX_SCALED_LEVEL = 300;

    private HeroicPassives() {}
    static Map<Integer, Integer> requiredSkills(WorldType type, int level) {
        return type == WorldType.Reboot ? Map.of(MARKER, STORED_LEVEL, LEVEL_SCALED, STORED_LEVEL) : Map.of();
    }

    /** @return the level Heroic's stats count at for a character of this level */
    public static int statLevel(int characterLevel) {
        return Math.max(1, Math.min(MAX_SCALED_LEVEL, characterLevel));
    }

    /** Safe before SET_FIELD: the initial character packet carries these skills. */
    public static void sync(Char chr) {
        sync(chr, chr.getWorld() == null ? WorldType.Normal : chr.getWorld().getWorldType());
    }

    /** Creation has a world on the login client, before the character is attached to it. */
    public static void sync(Char chr, WorldType type) {
        synchronize(chr, type);
    }

    /** Only used after entering the field (e.g. level-up). */
    public static void syncAndSend(Char chr) {
        var changed = synchronize(chr, chr.getWorld() == null ? WorldType.Normal : chr.getWorld().getWorldType());
        if (!changed.isEmpty()) chr.write(WvsContext.changeSkillRecordResult(changed));
    }

    private static List<Skill> synchronize(Char chr, WorldType type) {
        List<Skill> changed = new ArrayList<>();
        for (var entry : requiredSkills(type, chr.getLevel()).entrySet()) {
            Skill current = chr.getSkill(entry.getKey());
            if (current != null && current.getCurrentLevel() == entry.getValue()) continue;
            Skill skill = SkillData.getSkillDeepCopyById(entry.getKey());
            if (skill == null) throw new IllegalStateException("Missing Heroic skill data: " + entry.getKey());
            skill.setCurrentLevel(entry.getValue());
            // addSkill replaces the previous passive cache contribution before adding this one.
            chr.addSkill(skill);
            changed.add(skill);
        }
        Skill scaled = chr.getSkill(LEVEL_SCALED);
        if (scaled != null) {
            chr.refreshLevelScaledPassive(scaled);
        }
        return changed;
    }
}
