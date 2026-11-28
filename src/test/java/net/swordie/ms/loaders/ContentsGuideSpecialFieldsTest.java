package net.swordie.ms.loaders;

import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assume;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

public class ContentsGuideSpecialFieldsTest {

    private static final int CONFERENCE_PAVILION = 913050010;
    private static final int ASURA_CRISIS = 807000000;
    private static final int BLACK_HEAVEN_CARD_NPC = 9010064;

    @Test
    public void theConferencePavilionStoryCardMovesFromLevel75() {
        GameDataAssume.wz();
        Map<Integer, Integer> fields = EtcData.getContentsGuideSpecialFields();
        Assume.assumeFalse(fields.isEmpty());
        assertEquals(Integer.valueOf(75), fields.get(CONFERENCE_PAVILION));
    }

    @Test
    public void aCardWithAMoveLevelUsesItOverItsBeginLevel() {
        GameDataAssume.wz();
        Map<Integer, Integer> fields = EtcData.getContentsGuideSpecialFields();
        Assume.assumeFalse(fields.isEmpty());
        assertEquals(Integer.valueOf(101), fields.get(ASURA_CRISIS));
    }

    @Test
    public void cardsWithoutAFieldAreLeftOut() {
        GameDataAssume.wz();
        Map<Integer, Integer> fields = EtcData.getContentsGuideSpecialFields();
        assertFalse(fields.containsKey(BLACK_HEAVEN_CARD_NPC));
        assertFalse(fields.containsKey(0));
    }

    @Test
    public void theSharedMoveRuleAcceptsAStoryCardAtItsLevelAndRefusesBelow() {
        Map<Integer, Integer> growth = Map.of(100000000, 10);
        Map<Integer, Integer> special = Map.of(CONFERENCE_PAVILION, 75);
        Integer lv = EtcData.contentsGuideMoveLevel(CONFERENCE_PAVILION, growth, special);
        assertEquals(Integer.valueOf(75), lv);
        assertFalse(lv > 125);
        assertFalse(lv <= 74);
        assertEquals(Integer.valueOf(10), EtcData.contentsGuideMoveLevel(100000000, growth, special));
        assertNull(EtcData.contentsGuideMoveLevel(123, growth, special));
    }
}
