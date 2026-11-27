package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

/** Lotus's alert gauge moved by pattern hits on Lotus and on players, as on GMS v272. */
public class LotusGaugeHitTest {

    private static final int NORMAL_P1_LASER = 100100000, NORMAL_P1_ARM = 100100001;
    private static final int NORMAL_P3_LASER = 100500000, NORMAL_P3_MISSILE = 100500001, NORMAL_P3_ARM = 100500002;
    private static final int HARD_P2_LASER = 100301000, HARD_P2_ARM = 100301001, HARD_P3_MISSILE = 100501001;
    private static final int EXTREME_P1_LASER = 100102000, EXTREME_P1_ARM = 100102001;

    private final List<OutPacket> sent = new ArrayList<>();
    private Field field;

    @Before
    public void fieldWithPlayer() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        field = new Field(350066100);
        Char chr = spy(MockUtil.createChar());
        doReturn(false).when(chr).isHidden();
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        field.getChars().add(chr);
    }

    private static int delta(int key, int index, boolean onPlayer) {
        return LotusV265InstanceHelper.gaugeDelta(PatternHotfixHandler.pattern(key), index, onPlayer);
    }

    private List<String> sentHex() {
        List<String> out = new ArrayList<>();
        for (OutPacket p : sent) {
            out.add(HexFormat.of().withUpperCase().formatHex(p.getData()));
        }
        return out;
    }

    @Test
    public void hitsOnAPlayerRaiseTheGaugeByThePatternData() {
        assertEquals(30, delta(NORMAL_P1_ARM, 0, true));
        assertEquals(180, delta(HARD_P2_LASER, 0, true));
        assertEquals(200, delta(EXTREME_P1_LASER, 0, true));
        assertEquals(50, delta(EXTREME_P1_ARM, 0, true));
        assertEquals(250, delta(EXTREME_P1_ARM, 1, true));
    }

    @Test
    public void hitsOnLotusLowerTheGaugeByThePatternData() {
        assertEquals(-200, delta(NORMAL_P1_LASER, 0, false));
        assertEquals(-70, delta(NORMAL_P1_LASER, 1, false));
        assertEquals(-30, delta(NORMAL_P1_ARM, 0, false));
        assertEquals(-70, delta(HARD_P2_LASER, 1, false));
        assertEquals(-20, delta(HARD_P2_ARM, 0, false));
        assertEquals(-150, delta(EXTREME_P1_LASER, 0, false));
        assertEquals(-60, delta(EXTREME_P1_LASER, 1, false));
        assertEquals(-160, delta(EXTREME_P1_ARM, 1, false));
    }

    @Test
    public void phaseThreeRunsTheOtherWay() {
        assertEquals(200, delta(NORMAL_P3_LASER, 0, false));
        assertEquals(60, delta(NORMAL_P3_LASER, 1, false));
        assertEquals(40, delta(NORMAL_P3_MISSILE, 0, false));
        assertEquals(-40, delta(NORMAL_P3_MISSILE, 0, true));
        assertEquals(60, delta(NORMAL_P3_ARM, 0, false));
        assertEquals(-60, delta(NORMAL_P3_ARM, 0, true));
        assertEquals(25, delta(HARD_P3_MISSILE, 0, false));
    }

    @Test
    public void phaseOneArmOnThePlayerThenOnLotus() {
        LotusV265InstanceHelper lotus = new LotusV265InstanceHelper();
        lotus.gaugeTick(field, 0);
        sent.clear();
        lotus.onPlayerHit(NORMAL_P1_ARM, 0);
        lotus.onPatternHit(NORMAL_P1_ARM, 0);
        assertEquals(List.of("EE08" + "01000000" + "1E000000" + "A167F705" + "01",
                "EE08" + "01000000" + "00000000" + "A167F705" + "00"), sentHex());
    }

    @Test
    public void phaseThreeHitsOnThePlayerLowerTheGaugeAndSendNothingAtZero() {
        LotusV265InstanceHelper lotus = new LotusV265InstanceHelper();
        lotus.gaugeTick(field, 2);
        sent.clear();
        lotus.onPlayerHit(NORMAL_P3_MISSILE, 0);
        assertTrue(sent.isEmpty());
        lotus.onPatternHit(NORMAL_P3_LASER, 1);
        lotus.onPlayerHit(NORMAL_P3_MISSILE, 0);
        assertEquals(List.of("EE08" + "02000000" + "3C000000" + "2082FD05" + "00",
                "EE08" + "02000000" + "14000000" + "2182FD05" + "01"), sentHex());
    }
}
