package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

/**
 * Sia's SHINE Algol and Fomalhaut and the Bellatrix and Fomalhaut fusions had no cooldown: their casts were keyed on
 * ids the client never checks. The client keeps a changeSkill replacement and a fusion on the base skill's key.
 */
public class SiaCooldownKeyTest {
    private static final int ALGOL = 182101001;
    private static final int BELLATRIX = 182111003;
    private static final int FOMALHAUT = 182111005;

    @Test
    public void shineAlgolAndItsFusionShareAlgolsCooldown() {
        Assert.assertEquals(ALGOL, SkillConstants.getCorrectCooltimeSkillID(182101002));
        Assert.assertEquals(ALGOL, SkillConstants.getCorrectCooltimeSkillID(182141004));
        Assert.assertEquals(ALGOL, SkillConstants.getCorrectCooltimeSkillID(182141005));
        Assert.assertEquals(ALGOL, SkillConstants.getCooltimeTimeSkillID(182141005));
    }

    @Test
    public void shineFomalhautAndBothFusionsShareFomalhautsCooldown() {
        Assert.assertEquals(FOMALHAUT, SkillConstants.getCorrectCooltimeSkillID(182111006));
        Assert.assertEquals(FOMALHAUT, SkillConstants.getCorrectCooltimeSkillID(182141008));
        Assert.assertEquals(FOMALHAUT, SkillConstants.getCorrectCooltimeSkillID(182141009));
    }

    @Test
    public void bellatrixFusionSharesBellatrixsCooldown() {
        Assert.assertEquals(BELLATRIX, SkillConstants.getCorrectCooltimeSkillID(182111004));
    }
}
