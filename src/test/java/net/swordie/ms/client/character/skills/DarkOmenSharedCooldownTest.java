package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.jobs.cygnus.NightWalker;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * GMS sends Dark Omen's cooldown for Dark Omen and for the weakened Dark Omen the client casts while Shadow Bat is on;
 * the client checks the weakened id, so without it the key never shows a cooldown.
 */
public class DarkOmenSharedCooldownTest {

    @Test
    public void darkOmensCooldownAlsoGoesOnTheWeakenedOne() {
        assertEquals(List.of(NightWalker.DARK_OMEN_WEAKENED), SkillCooldownStart.sharedKeys(NightWalker.DARK_OMEN));
    }

    @Test
    public void aSkillWithOnlyItsOwnKeySharesNothing() {
        assertEquals(List.of(), SkillCooldownStart.sharedKeys(14121004));
    }
}
