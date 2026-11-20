package net.swordie.ms.client.character.damage;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.jobs.adventurer.archer.Marksman;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;

/**
 * Surge Bolt's data says 12 hits a monster, but the v272 client sends 13 on every cast, so the attack check flagged
 * every real Surge Bolt and lowered the player's trust. Other skills keep their data's count.
 */
public class SurgeBoltAttackCountTest {

    private static final int SLV = 30;
    private static final int DATA_HITS = 12;

    private DamageCalc damageCalc;

    @Before
    public void aMarksman() {
        Char chr = MockUtil.createChar();
        chr.setSkills(new HashSet<>());
        damageCalc = new DamageCalc(chr, 0, 0, 0);
        chr.setDamageCalc(damageCalc);
    }

    @Test
    public void surgeBoltAllowsTheThirteenHitsTheClientSends() {
        Assert.assertEquals(DATA_HITS + 1, allowedHits(Marksman.SURGE_BOLT));
    }

    @Test
    public void anotherSkillKeepsItsDataCount() {
        Assert.assertEquals(DATA_HITS, allowedHits(Marksman.SNIPE));
    }

    private int allowedHits(int skillId) {
        SkillInfo si = new SkillInfo();
        si.setSkillId(skillId);
        si.addSkillStatInfo(SkillStat.attackCount, String.valueOf(DATA_HITS));
        AttackInfo attackInfo = new AttackInfo();
        attackInfo.skillId = skillId;
        attackInfo.slv = SLV;
        return damageCalc.getAttackCount(SLV, si, attackInfo);
    }
}
