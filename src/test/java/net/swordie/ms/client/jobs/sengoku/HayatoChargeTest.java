package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class HayatoChargeTest {

    private static final int GRAZING_CUT_MAX = 5;
    private static final int GRAZING_CUT_INTERVAL_MS = 1000;

    private int sent;
    private Char chr;
    private TemporaryStatManager tsm;
    private Hayato hayato;

    @Before
    public void setUp() {
        chr = mock(Char.class);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getJob()).thenReturn((short) 4100);
        when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
        when(chr.getSkillLevel(Hayato.GRAZING_CUT)).thenReturn(5);
        doAnswer(i -> sent++).when(chr).write(any(OutPacket.class));
        hayato = new Hayato(chr);
    }

    private int charges() {
        var o = tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieAutoChargeStack, Hayato.GRAZING_CUT);
        return o == null ? -1 : o.nOption;
    }

    private void ageRequest() throws Exception {
        java.lang.reflect.Field f = Hayato.class.getDeclaredField("chargeAt");
        f.setAccessible(true);
        long[] at = (long[]) f.get(hayato);
        at[0] -= GRAZING_CUT_INTERVAL_MS;
    }

    @Test
    public void firstRequestShowsZeroThenEachRequestAddsOne() throws Exception {
        Assert.assertTrue(hayato.addCharge(Hayato.GRAZING_CUT));
        Assert.assertEquals(0, charges());
        for (int n = 1; n <= GRAZING_CUT_MAX; n++) {
            ageRequest();
            hayato.addCharge(Hayato.GRAZING_CUT);
            Assert.assertEquals(n, charges());
        }
        ageRequest();
        hayato.addCharge(Hayato.GRAZING_CUT);
        Assert.assertEquals(GRAZING_CUT_MAX, charges());
    }

    @Test
    public void aRequestBeforeTheIntervalAddsNothing() {
        hayato.addCharge(Hayato.GRAZING_CUT);
        hayato.addCharge(Hayato.GRAZING_CUT);
        Assert.assertEquals(0, charges());
    }

    @Test
    public void unlearnedSkillAndOtherSkillsAreLeftAlone() {
        when(chr.getSkillLevel(Hayato.GRAZING_CUT)).thenReturn(0);
        Assert.assertTrue(hayato.addCharge(Hayato.GRAZING_CUT));
        Assert.assertEquals(-1, charges());
        Assert.assertFalse(hayato.addCharge(Hayato.MIST_SLASH));
    }

    private void chargeTo(int n) throws Exception {
        hayato.addCharge(Hayato.GRAZING_CUT);
        for (int k = 1; k <= n; k++) {
            ageRequest();
            hayato.addCharge(Hayato.GRAZING_CUT);
        }
    }

    @Test
    public void aJobChangeKeepsTheChargesAndTheNextRequestAddsOne() throws Exception {
        chargeTo(2);
        int before = sent;
        hayato.onJobChanged();
        Assert.assertTrue(sent > before);
        Assert.assertEquals(2, charges());
        ageRequest();
        hayato.addCharge(Hayato.GRAZING_CUT);
        Assert.assertEquals(3, charges());
    }

    @Test
    public void aRequestAtFullChargesIsAnsweredWithTheCount() throws Exception {
        chargeTo(GRAZING_CUT_MAX);
        int before = sent;
        ageRequest();
        hayato.addCharge(Hayato.GRAZING_CUT);
        Assert.assertTrue(sent > before);
        Assert.assertEquals(GRAZING_CUT_MAX, charges());
    }

    @Test
    public void aBuffWipeStartsTheCountOverAtTheNextRequest() throws Exception {
        chargeTo(GRAZING_CUT_MAX);
        tsm.removeStatsBySkill(Hayato.GRAZING_CUT);
        Assert.assertEquals(-1, charges());
        hayato.addCharge(Hayato.GRAZING_CUT);
        Assert.assertEquals(0, charges());
        ageRequest();
        hayato.addCharge(Hayato.GRAZING_CUT);
        Assert.assertEquals(1, charges());
    }
}
