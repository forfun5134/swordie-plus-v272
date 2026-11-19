package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.Util;

/**
 * Trigger state of a character's equipped special core: each event the game reports is checked against the
 * condition the core's data names, and the effect (its buff skill, a cooldown cut or a heal) is given when it is met.
 */
public class SpecialNode {

    private static final int PROB_SCALE = 1_000_000;

    private final SpecialNodeWindow window = new SpecialNodeWindow();
    private int trackedMobObjectId;

    // Heroic: the v271 conditions of V271SpecialNodes, which trigger at the threshold inside their window
    private long checkTime;
    private int killCount;
    private int attackCount;
    private int hitCount;
    private final java.util.Map<Integer, Integer> heroicMobCounts = new java.util.HashMap<>();
    private int applyingSkill;

    /** Heroic: whether this node is giving its effect now (SpecialNodeSkillHandler applies it only then). */
    public boolean isApplyingSkill(int skillId) {
        return applyingSkill == skillId;
    }

    /** Every attack counts, hit or not: GMS fires a cooltime core right after an attack that hit nothing. */
    public void onAttack(Char chr, AttackInfo attackInfo) {
        if (heroic(chr, "Count", attackInfo)) {
            return;
        }
        VCoreInfo node = chr.getActiveSpecialNode();
        SpecialNodeCondition condition = conditionOf(node);
        if (condition == null || chr.hasSkillOnCooldown(node.getSkillID())) {
            return;
        }
        switch (condition) {
            case COOLTIME -> giveEffect(chr, node);
            case ATTACK_COUNT -> count(chr, node, attackInfo.mobAttackInfo.size());
            case ATTACK_COUNT_MOB -> countSameMob(chr, node, attackInfo);
            case PROB -> {
                if (Util.succeedProp((int) Math.round(node.getProp() * PROB_SCALE), PROB_SCALE)) {
                    giveEffect(chr, node);
                }
            }
            default -> { }
        }
    }

    public void onKill(Char chr) {
        if (V271MatrixTransactions.heroic(chr)) {
            return; // Heroic counts kills from the attack that made them
        }
        trigger(chr, SpecialNodeCondition.KILL_COUNT, 1);
    }

    public void onHit(Char chr) {
        if (heroic(chr, "hitCount", null)) {
            return;
        }
        trigger(chr, SpecialNodeCondition.HIT_COUNT, 1);
    }

    public void onComboKill(Char chr) {
        if (heroic(chr, "combokill", null)) {
            return;
        }
        trigger(chr, SpecialNodeCondition.COMBO_KILL, 0);
    }

    public void onRune(Char chr) {
        if (heroic(chr, "rune", null)) {
            return;
        }
        trigger(chr, SpecialNodeCondition.RUNE, 0);
    }

    public void onDie(Char chr) {
        if (heroic(chr, "die", null)) {
            return;
        }
        trigger(chr, SpecialNodeCondition.DIE, 0);
    }

    private static SpecialNodeCondition conditionOf(VCoreInfo node) {
        return node == null ? null : SpecialNodeCondition.fromData(node.getType());
    }

    private void trigger(Char chr, SpecialNodeCondition event, int amount) {
        VCoreInfo node = chr.getActiveSpecialNode();
        if (conditionOf(node) != event || chr.hasSkillOnCooldown(node.getSkillID())) {
            return;
        }
        if (amount > 0) {
            count(chr, node, amount);
        } else {
            giveEffect(chr, node);
        }
    }

    private void count(Char chr, VCoreInfo node, int amount) {
        if (window.add(Util.getCurrentTimeLong(), amount, node.getCount(), node.getValidTime())) {
            giveEffect(chr, node);
        }
    }

    /** The hits count towards the mob the window opened on; hits on others don't. */
    private void countSameMob(Char chr, VCoreInfo node, AttackInfo attackInfo) {
        if (window.getCount() == 0) {
            trackedMobObjectId = attackInfo.mobAttackInfo.stream().filter(mai -> mai.mob != null)
                    .mapToInt(mai -> mai.mob.getObjectId()).findFirst().orElse(0);
        }
        int hits = attackInfo.mobAttackInfo.stream()
                .filter(mai -> mai.mob != null && mai.mob.getObjectId() == trackedMobObjectId)
                .mapToInt(mai -> mai.damages.length).sum();
        if (hits > 0) {
            count(chr, node, hits);
        }
    }

    private void giveEffect(Char chr, VCoreInfo node) {
        window.reset();
        chr.addSkillCoolTime(node.getSkillID(), node.getCooltime());
        switch (node.getEffectType()) {
            case "selfbuff" -> {
                var sui = new SkillUseInfo();
                sui.skillID = node.getSkillID();
                sui.slv = node.getSlv();
                int previous = applyingSkill;
                applyingSkill = node.getSkillID();
                try {
                    chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), node.getSkillID(), node.getSlv(), null, sui);
                } finally {
                    applyingSkill = previous;
                }
            }
            case "reduceCooltime" -> {
                for (var skillId : chr.getSkillCoolTimes().keySet()) {
                    if (skillId != node.getSkillID() && !SkillConstants.isNoCooltimeReductionAppliedSkill(skillId)) {
                        int decrease = (int) ((node.getReduceR() * chr.getRemainingCoolTime(skillId)) / 100D);
                        chr.reduceSkillCoolTime(skillId, decrease);
                    }
                }
            }
            case "heal" -> chr.heal(chr.getHPPerc(node.getHealR()));
            default -> { }
        }
        chr.write(UserPacket.effect(Effect.avatarOriented("Effect/CharacterEff.img/VMatrixSP")));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.avatarOriented("Effect/CharacterEff.img/VMatrixSP")));
    }

    /** Heroic: the event under its V271SpecialNodes name ("Count" for an attack); true when the world is Heroic. */
    private boolean heroic(Char chr, String event, AttackInfo attack) {
        if (!V271MatrixTransactions.heroic(chr)) {
            return false;
        }
        VCoreInfo node = chr.getActiveSpecialNode();
        if (node != null && !chr.hasSkillOnCooldown(node.getSkillID())
                && heroicConditionMet(node, event, attack, chr.getComboCounter(), ResetClock.millis())) {
            applyingSkill = node.getSkillID();
            try {
                giveEffect(chr, node);
            } finally {
                applyingSkill = 0;
            }
        }
        return true;
    }

    /** v271 conditions trigger at the threshold inside their window, not after the window expires. */
    boolean heroicConditionMet(VCoreInfo core,String event,AttackInfo attack,int combo,long now){
        String type=core.getType();boolean attacking="Count".equals(event) && attack!=null && !attack.mobAttackInfo.isEmpty();
        if(type.equals("prob"))return attacking && Util.succeedProp((int)Math.round(core.getProp()*PROB_SCALE),PROB_SCALE);
        if(type.equals("cooltime"))return "Count".equals(event) && attack!=null;
        if(type.equals("rune") || type.equals("die"))return type.equals(event);
        if(type.equals("combokill"))return type.equals(event) && core.getCount()>0 && combo>0 && combo%core.getCount()==0;
        if(type.equals("hitCount") ? !type.equals(event) : !attacking)return false;
        if(checkTime==0 || now>=checkTime){
            killCount=attackCount=hitCount=0;heroicMobCounts.clear();checkTime=now+core.getValidTime();
        }
        boolean met=false;
        switch(type){
            case "killCount" -> {killCount+=(int)attack.mobAttackInfo.stream().filter(m->m.mobDies).count();met=killCount>=core.getCount();}
            case "attackCount" -> {attackCount+=attack.mobAttackInfo.size();met=attackCount>=core.getCount();}
            case "hitCount" -> {hitCount++;met=hitCount>=core.getCount();}
            case "attackCountMob" -> {
                for(int id:attack.mobAttackInfo.stream().mapToInt(m->m.mob!=null?m.mob.getObjectId():m.mobId).distinct().toArray())
                    if(heroicMobCounts.merge(id,1,Integer::sum)>=core.getCount())met=true;
            }
        }
        if(met){killCount=attackCount=hitCount=0;heroicMobCounts.clear();checkTime=0;}
        return met;
    }
}
