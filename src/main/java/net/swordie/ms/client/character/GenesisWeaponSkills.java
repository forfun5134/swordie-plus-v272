package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The weapon skills a Genesis or Destiny weapon gives (genesis-weapon-skills.tsv). Neither weapon has a skill in its
 * Character.wz node or its quest rewards. A GMS skill list with a Genesis Sword worn carries Tanadian Ruin and Aeonian
 * Rise at level 1, and the logs show no skill-record change at equip time. The skills are held while such a weapon is
 * worn and dropped when the last one comes off. Zero wears two weapons, so every worn item counts.
 */
public final class GenesisWeaponSkills {
    private static final int[] NONE = new int[0];
    private static final Supplier<Map<Integer, int[]>> TABLE = DataTable.cached("genesis-weapon-skills", t -> {
        Map<Integer, int[]> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("item"), new int[]{r.i("skill_a"), r.i("skill_b")});
        }
        return m;
    });

    private GenesisWeaponSkills() {
    }

    /** The skills this weapon gives, none for any other item. */
    public static int[] skillsOf(int itemId) {
        return TABLE.get().getOrDefault(itemId, NONE);
    }

    /** The skills the worn weapons give together. */
    public static Set<Integer> wantedSkills(Iterable<? extends Item> worn) {
        Set<Integer> wanted = new LinkedHashSet<>();
        for (Item item : worn) {
            for (int skillId : skillsOf(item.getItemId())) {
                wanted.add(skillId);
            }
        }
        return wanted;
    }

    /**
     * Gives the skills of the worn weapons and takes those of weapons no longer worn, in one skill update. Call it after
     * an equip, after an unequip and on field entry (weapons worn before this existed, and a relog).
     */
    public static void sync(Char chr) {
        Set<Integer> wanted = wantedSkills(new ArrayList<Item>(chr.getEquippedInventory().getItems()));
        Set<Integer> all = new LinkedHashSet<>();
        for (int[] skills : TABLE.get().values()) {
            for (int skillId : skills) {
                all.add(skillId);
            }
        }
        List<Skill> changed = new ArrayList<>();
        for (int skillId : all) {
            Skill have = chr.getSkill(skillId);
            if (wanted.contains(skillId)) {
                if (have == null || have.getCurrentLevel() != 1) {
                    Skill skill = SkillData.getSkillDeepCopyById(skillId);
                    if (skill != null) {
                        skill.setCurrentLevel(1);
                        chr.addSkill(skill);
                        changed.add(skill);
                    }
                }
            } else if (have != null) {
                chr.removeSkill(skillId);
                have.setCurrentLevel(-1); // the client drops it from its window without a channel change
                changed.add(have);
                chr.getTemporaryStatManager().removeStatsBySkill(skillId);
            }
        }
        if (!changed.isEmpty()) {
            chr.write(WvsContext.changeSkillRecordResult(changed, true, false, false, false));
        }
    }
}
