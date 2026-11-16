package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.SmashStack;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** Kaiser's morph gauge as GMS sends it: the gauge alone, with no reason id and no stage buffs. */
public class KaiserGaugeGoldenTest {

    private static final String GMS_GAUGE_206 = "A5000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00080000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "0000CE00000000000000000000000000"
            + "000000000001000000000000003EBC03"
            + "F4000000000000000000000000000101"
            + "000000000028FFFFFFFF";

    private static final String GMS_GAUGE_KEPT_IN_FINAL_FORM = "A5000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00080000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "0000BC02089EA4030000000000000000"
            + "00000000000200000000000000B83701"
            + "00000000000000000000000000000101"
            + "000000000015FFFFFFFF";

    private static final int FINAL_FORM = 61120008;

    private static final int CLOCK_CHAR = GMS_GAUGE_206.indexOf("3EBC03F4");
    private static final int CLOCK_CHARS = 8;

    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;

    private static String blankClock(String hex, int clockChar) {
        int count = hex.length() - TERMINATOR_CHARS - COUNT_CHARS;
        return hex.substring(0, clockChar) + "XXXXXXXX" + hex.substring(clockChar + CLOCK_CHARS, count) + "XX"
                + hex.substring(count + COUNT_CHARS);
    }

    @Test
    public void gaugeIsOnlyTheSmashStackStat() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option();
        o.nOption = 206;
        o.xOption = 1;
        tsm.putCharacterStatValue(SmashStack, o);

        String ours = PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");

        assertEquals(blankClock(GMS_GAUGE_206, CLOCK_CHAR), blankClock(ours, CLOCK_CHAR));
    }

    @Test
    public void gaugeIsKeptUnderTheFinalFormSkillId() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option();
        o.nOption = 700;
        o.xOption = 2;
        o.rOption = FINAL_FORM;
        tsm.putCharacterStatValue(SmashStack, o);

        String ours = PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");

        int clock = GMS_GAUGE_KEPT_IN_FINAL_FORM.indexOf("B8370100");
        assertEquals(blankClock(GMS_GAUGE_KEPT_IN_FINAL_FORM, clock), blankClock(ours, clock));
    }
}
