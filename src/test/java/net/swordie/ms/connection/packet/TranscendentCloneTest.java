package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Assert;
import org.junit.Test;

/** Transcendent: Time is a clone summon: the client draws it from the avatar look in SUMMONED_CREATED. */
public class TranscendentCloneTest {

    private static Summon summonOf(Char chr, int skillId) {
        Summon summon = new Summon(skillId);
        summon.setChr(chr);
        summon.setSkillID(skillId);
        summon.setMoveAbility(MoveAbility.Walk);
        summon.setAssistType(AssistType.Attack);
        return summon;
    }

    @Test
    public void cloneSummonsCarryTheOwnersLook() {
        Char chr = MockUtil.createChar();
        AvatarLook look = new AvatarLook(true);
        chr.getAvatarData().setAvatarLook(look);
        for (int skillId : new int[]{Job.TRANSCENDENT_TIME, Job.HEXA_TRANSCENDENT_TIME}) {
            Summon summon = summonOf(chr, skillId);
            Job.giveCloneLook(summon, chr);
            Assert.assertSame(look, summon.getAvatarLook());
        }
    }
}
