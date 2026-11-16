package net.swordie.ms.client.character.damage;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.jobs.legend.Phantom;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;

/**
 * Ace in the Hole's cards are force atoms with one hit each. The client sends the cards of one collision as a single
 * attack, a hit per card, so three cards hitting one monster together arrive as one attack with three hits.
 */
public class ForceAtomAttackCountTest {

    private static final int CARD_LEVEL = 1;
    private static final int HITS_PER_CARD = 1;

    private DamageCalc damageCalc;
    private SkillInfo card;

    @Before
    public void aPhantomWithAceInTheHole() {
        Char chr = MockUtil.createChar();
        chr.setSkills(new HashSet<>());
        damageCalc = new DamageCalc(chr, 0, 0, 0);
        chr.setDamageCalc(damageCalc);
        card = new SkillInfo();
        card.setSkillId(Phantom.ACE_IN_THE_HOLE_ATOM);
        card.addSkillStatInfo(SkillStat.attackCount, String.valueOf(HITS_PER_CARD));
    }

    @Test
    public void cardsThatHitTogetherCountOneHitEach() {
        damageCalc.onForceAtomCollision(Phantom.ACE_IN_THE_HOLE_ATOM, 3);

        Assert.assertEquals(3 * HITS_PER_CARD, allowedHits());
    }

    @Test
    public void oneCardAllowsOneCardsHits() {
        damageCalc.onForceAtomCollision(Phantom.ACE_IN_THE_HOLE_ATOM, 1);

        Assert.assertEquals(HITS_PER_CARD, allowedHits());
    }

    @Test
    public void aCollisionCoversOneAttackOnly() {
        damageCalc.onForceAtomCollision(Phantom.ACE_IN_THE_HOLE_ATOM, 3);
        allowedHits();

        Assert.assertEquals(HITS_PER_CARD, allowedHits());
    }

    @Test
    public void aCollisionOfAnotherSkillDoesNotCount() {
        damageCalc.onForceAtomCollision(Phantom.CARTE_BLANCHE, 3);

        Assert.assertEquals(HITS_PER_CARD, allowedHits());
    }

    private int allowedHits() {
        AttackInfo attackInfo = new AttackInfo();
        attackInfo.skillId = Phantom.ACE_IN_THE_HOLE_ATOM;
        attackInfo.slv = CARD_LEVEL;
        return damageCalc.getAttackCount(CARD_LEVEL, card, attackInfo);
    }
}
