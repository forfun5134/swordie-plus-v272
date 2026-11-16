package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.HeroicPetLife;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.WorldType;
import java.util.*;

/** v271 Petite Luna combat restrictions; collection flags and pet equipment are independent. */
public final class HeroicPetRules {
    private HeroicPetRules() {}
    // Item.wz wonderGrade=6 -> SetItemInfo activeSkill -> padX/madX.
    // Includes Heroic-named variants, whose local skill data still contains combat bonuses.
    // Complete evidence: src/test/resources/heroic-v271/pet-effects.tsv.
    private static final Set<Integer> LUNA_COMBAT = Set.of(
            80000535,80000536,80000537,80000617,80000618,80000619,80000643,80000644,80000645,
            80000676,80000677,80000678,80000733,80000734,80000735,80000773,80000774,80000775,
            80000806,80000807,80000808,80000831,80000832,80000833,80000840,80000841,80000842,
            80000843,80000844,80000845,80000846,80000847,80000848,80000849,80000850,80000851,
            80000852,80000853,80000854,80000866,80000867,80000868,80000876,80000909,80000910,
            80000911,80000922,80000923,80000924,80000925,80000926,80000927,80010549);

    public static Set<Integer> allowedSetSkills(WorldType type, Set<Integer> candidates) {
        Set<Integer> result=new HashSet<>(candidates);
        if (type==WorldType.Reboot) result.removeAll(LUNA_COMBAT);
        return Set.copyOf(result);
    }

    /** At activation/deactivation, send changed records after rebuilding the complete cache. */
    public static void reconcile(Char chr) {
        if (HeroicRules.type(chr)!=WorldType.Reboot) return;
        List<Skill> changed=synchronizeSkills(chr);
        chr.initBaseStats();
        if (!changed.isEmpty()) chr.write(WvsContext.changeSkillRecordResult(changed));
    }

    /**
     * Before a stat rebuild / initial character packet. Persisted activeState is authoritative
     * even before the live Pet objects have been reconstructed. Only pet-set IDs are owned here.
     * The caller rebuilds the cache immediately, including after removing a legacy saved skill.
     */
    public static List<Skill> synchronizeSkills(Char chr) {
        if (HeroicRules.type(chr)!=WorldType.Reboot) return List.of();
        Set<Integer> owned=new HashSet<>(LUNA_COMBAT);
        Map<Integer,Integer> desired=new HashMap<>();
        List<PetItem> active=chr.getCashInventory().getItems().stream()
                .filter(PetItem.class::isInstance).map(PetItem.class::cast)
                .filter(p->p.getActiveState()>0 && p.getActiveState()<=3 && HeroicPetLife.canSummon(chr,p)).toList();
        for (var set:EtcData.getPetSetItemInfos()) {
            set.getEffectActiveSkills().values().forEach(m->owned.addAll(m.keySet()));
            int count=(int)active.stream().filter(p->set.getItemIds().contains(p.getItemId())).count();
            // Set tiers are cumulative, matching existing ordinary-pet activation.
            for (int tier=1;tier<=count;tier++) {
                var effects=set.getEffectActiveSkills().getOrDefault(tier,Map.of());
                for (int id:allowedSetSkills(WorldType.Reboot,effects.keySet()))
                    desired.merge(id,effects.get(id),Math::max);
            }
        }
        List<Skill> changed=new ArrayList<>();
        for (Skill skill:new ArrayList<>(chr.getSkills())) {
            if (owned.contains(skill.getSkillId()) && !desired.containsKey(skill.getSkillId())) {
                chr.removeSkill(skill.getSkillId());
                skill.setCurrentLevel(-1); skill.setMasterLevel(-1); changed.add(skill);
            }
        }
        for (var entry:desired.entrySet()) {
            Skill old=chr.getSkill(entry.getKey());
            if (old!=null && old.getCurrentLevel()==entry.getValue()) continue;
            Skill skill=SkillData.getSkillDeepCopyById(entry.getKey());
            if (skill==null) continue;
            skill.setCurrentLevel(entry.getValue()); skill.setMasterLevel(entry.getValue());
            chr.addSkill(skill); changed.add(skill);
        }
        return changed;
    }
}
