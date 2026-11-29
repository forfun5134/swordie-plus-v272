package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.potential.CharacterPotential;
import net.swordie.ms.enums.CharPotGrade;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * "Obtain one of the following Legendary Abilities" (row 2, quest 506016) reads 600539's {@code abil}: 1 when the
 * active Inner Ability preset holds one of the six listed lines at Legendary grade. Without it the row sat at 0.00%
 * and could never complete.
 */
public class ChallengerGoalsAbilityLineTest {

    private final List<CharacterPotential> lines = new ArrayList<>();

    private void line(int skillId, CharPotGrade grade) {
        CharacterPotential cp = new CharacterPotential();
        cp.setSkillID(skillId);
        cp.setSlv(1);
        cp.setGrade((byte) grade.ordinal());
        lines.add(cp);
    }

    @Test
    public void aListedLineAtLegendaryCounts() {
        line(70000035, CharPotGrade.Legendary); // Boss Monster Damage Increase

        assertTrue(ChallengerGoals.hasLegendaryLine(lines));
    }

    @Test
    public void aListedLineBelowLegendaryDoesNotCount() {
        line(70000035, CharPotGrade.Unique);

        assertFalse(ChallengerGoals.hasLegendaryLine(lines));
    }

    @Test
    public void aLineOutsideTheListDoesNotCount() {
        line(70000000, CharPotGrade.Legendary); // STR Increase, not one of the six

        assertFalse(ChallengerGoals.hasLegendaryLine(lines));
    }
}
