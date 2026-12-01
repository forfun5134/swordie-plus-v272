package net.swordie.ms.handlers.user;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Spell Trace extraction is an optional server house rule with a stable reward formula. */
public class EquipExtractionProfessionTest {

    @Test
    public void normalEquipmentUsesItsLevelBracket() {
        assertEquals(1, EquipExtraction.spellTraces(1, 0));
        assertEquals(10, EquipExtraction.spellTraces(100, 0));
        assertEquals(20, EquipExtraction.spellTraces(200, 0));
    }

    @Test
    public void potentialGradeIncreasesTheReward() {
        assertEquals(50, EquipExtraction.spellTraces(100, 4));
        assertEquals(20, EquipExtraction.spellTraces(100, 17));
        assertEquals(40, EquipExtraction.spellTraces(100, 19));
    }
}
