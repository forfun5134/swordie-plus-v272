package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStats;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.util.HexFormat;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.Flying;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Zero's Soaring (100001026): the 272 client flies while Flying (mask 378) is on (0x14557a7d0); inferred, no GMS log. */
public class SoaringTest {

    private static final int ZERO_SOARING = 100001026;

    private static TemporaryStatManager tsm() {
        Char chr = mock(Char.class);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        return new TemporaryStatManager(chr);
    }

    @Test
    public void castTurnsFlyingOn() {
        TemporaryStatManager tsm = tsm();
        Job.castSoaring(tsm, ZERO_SOARING, true);
        Option o = tsm.getOptByCTSAndSkill(Flying, ZERO_SOARING);
        Assert.assertNotNull(o);
        Assert.assertEquals(1, o.nOption);
        Assert.assertEquals(378, V271LocalStats.getIndex(Flying));
        String hex = HexFormat.of().formatHex(WvsContext.temporaryStatSet(tsm).getData()).toUpperCase();
        Assert.assertTrue(hex, hex.contains("010002E5F50500000000"));
    }

    @Test
    public void secondCastLands() {
        TemporaryStatManager tsm = tsm();
        Job.castSoaring(tsm, ZERO_SOARING, true);
        Job.castSoaring(tsm, ZERO_SOARING, true);
        Assert.assertNull(tsm.getOptByCTSAndSkill(Flying, ZERO_SOARING));
    }

    @Test
    public void noTakeOffOnAMapWithoutFly() {
        TemporaryStatManager tsm = tsm();
        Job.castSoaring(tsm, ZERO_SOARING, false);
        Assert.assertNull(tsm.getOptByCTSAndSkill(Flying, ZERO_SOARING));
    }

    @Test
    public void landingWorksOnAnyMap() {
        TemporaryStatManager tsm = tsm();
        Job.castSoaring(tsm, ZERO_SOARING, true);
        Job.castSoaring(tsm, ZERO_SOARING, false);
        Assert.assertNull(tsm.getOptByCTSAndSkill(Flying, ZERO_SOARING));
    }

    @Test
    public void mapChangeEndsSoaringOnly() {
        TemporaryStatManager tsm = tsm();
        Job.castSoaring(tsm, ZERO_SOARING, true);
        Job.endSoaring(tsm);
        Assert.assertNull(tsm.getOptByCTSAndSkill(Flying, ZERO_SOARING));

        int blinkFloat = 400001052;
        tsm.putCharacterStatValue(Flying, new Option(1, blinkFloat, 5000), true);
        Job.endSoaring(tsm);
        Assert.assertNotNull(tsm.getOptByCTSAndSkill(Flying, blinkFloat));
    }

    @Test
    public void everyRaceSoaringIsTheSameSkill() {
        Assert.assertEquals(Job.SOARING, SkillConstants.getNoviceSkillFromRace(ZERO_SOARING));
        Assert.assertEquals(Job.SOARING, SkillConstants.getNoviceSkillFromRace(1026));
    }
}
