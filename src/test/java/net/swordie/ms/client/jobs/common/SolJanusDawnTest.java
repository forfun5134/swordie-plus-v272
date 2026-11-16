package net.swordie.ms.client.jobs.common;

import net.swordie.ms.constants.SkillConstants;
import org.junit.Assert;
import org.junit.Test;

/**
 * Sol Janus: Dawn's three skills (500001002-500001004) each wait out their own cooldown: the client casts the next one
 * while the first is on cooldown, so sharing one cooldown refused the 2nd and 3rd spirit.
 */
public class SolJanusDawnTest {

    @Test
    public void eachDawnHasItsOwnCooldown() {
        for (int dawn : new int[]{HexaSkillHandler.SOL_JANUS_DAWN, HexaSkillHandler.SOL_JANUS_DAWN_2,
                HexaSkillHandler.SOL_JANUS_DAWN_3}) {
            Assert.assertEquals(dawn, SkillConstants.getCorrectCooltimeSkillID(dawn));
        }
    }
}
