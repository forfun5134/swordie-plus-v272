package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.V271MatrixTransactions;
import net.swordie.ms.client.character.skills.vmatrix.V271SpecialNodes;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import java.util.LinkedHashMap;
import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 09/07/2021.
 *
 * @author Asura
 */
public class SpecialNodeSkillHandler implements ICommonSkillHandler {

    private static final Map<SkillStat, CharacterTemporaryStat> NODE_STATS = new LinkedHashMap<>();

    static {
        NODE_STATS.put(indieDamR, IndieDamR);
        NODE_STATS.put(indieCr, IndieCr);
        NODE_STATS.put(indieCD, IndieCrDmg);
        NODE_STATS.put(indieIgnoreMobpdpR, IndieIgnoreMobpdpR);
        NODE_STATS.put(indieBDR, IndieBDR);
        NODE_STATS.put(indieExp, IndieEXP);
        NODE_STATS.put(indieNotDamaged, IndieNotDamaged);
    }

    public SpecialNodeSkillHandler(Char chr) {
    }

    /** The buff skill of the character's equipped special core: every stat its data gives is put on the character for its time. */
    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        if(V271MatrixTransactions.heroic(chr)
                && V271SpecialNodes.isEffect(skillId)){
            // These passive skills appear in Buff Favorites, but only the server's condition trigger can apply them.
            if(!chr.getSpecialNode().isApplyingSkill(skillId))return;
            var info=SkillData.getSkillInfoById(skillId);if(info==null)return;
            var stats=java.util.Map.of(indieDamR,IndieDamR,indieCr,IndieCr,indieIgnoreMobpdpR,IndieIgnoreMobpdpR,
                    indieCD,IndieCrDmg,indieNotDamaged,IndieNotDamaged,indieExp,IndieEXP,indieBDR,IndieBDR);
            stats.forEach((stat,temporary)->{
                int value=info.getValue(stat,slv);if(value==0)return;
                var option=new Option();option.nOption=value;option.rOption=skillId;option.tOption=info.getValue(time,slv);
                tsm.putCharacterStatValue(temporary,option,true);
            });
            tsm.sendSetStatPacket();return;
        }
        VCoreInfo node = chr.getActiveSpecialNode();
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (node == null || node.getSkillID() != skillId || !"selfbuff".equals(node.getEffectType()) || si == null) {
            return;
        }
        if (!chr.getSpecialNode().isApplyingSkill(skillId)) {
            return;
        }
        for (var entry : NODE_STATS.entrySet()) {
            if (si.getSkillStatInfo().containsKey(entry.getKey())) {
                Option o = new Option();
                o.nOption = si.getValue(entry.getKey(), slv);
                o.rOption = skillId;
                o.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(entry.getValue(), o, entry.getValue() == IndieNotDamaged);
            }
        }
        tsm.sendSetStatPacket();
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {

    }

    @Override
    public void handleHit(Client c, HitInfo hitInfo) {
        // Job.handleHit reports the hit to the Special Node (Heroic included)
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {

    }

    @Override
    public void handleChangeHP(int curHP, int newHP) {

    }

    @Override
    public void handleChangeMP(int curMP, int newMP) {

    }
}
