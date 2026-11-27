package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.AstraInfusion;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;

/** Astra Infusion's key (Demon's Astra Force Shield): switches its buff on or off. */
public class AstraInfusionHandler implements ICommonSkillHandler {

    public AstraInfusionHandler(Char chr) {
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        if (skillId == AstraInfusion.SKILL) {
            AstraInfusion.toggle(chr, tsm, slv);
        }
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
    }

    @Override
    public void handleHit(Client c, HitInfo hitInfo) {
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
