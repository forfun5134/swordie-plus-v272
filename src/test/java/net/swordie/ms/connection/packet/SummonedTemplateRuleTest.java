package net.swordie.ms.connection.packet;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SummonedTemplateRuleTest {

    @Test
    public void shadowBatIsDrawnFromTheTemplateId() {
        assertTrue(Summoned.drawnFromTemplate(14000027));
    }

    @Test
    public void flameElementalsAndOtherSummonsAreNot() {
        assertFalse(Summoned.drawnFromTemplate(12000022));
        assertFalse(Summoned.drawnFromTemplate(12100026));
        assertFalse(Summoned.drawnFromTemplate(12110024));
        assertFalse(Summoned.drawnFromTemplate(12120007));
        assertFalse(Summoned.drawnFromTemplate(1));
    }
}
