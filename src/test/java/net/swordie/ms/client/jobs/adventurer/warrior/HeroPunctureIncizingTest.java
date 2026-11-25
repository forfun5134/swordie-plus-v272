package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import org.junit.Assert;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Puncture also puts Incizing on the mob: the boss HP bar swaps the Puncture id for Incizing's skill id. */
public class HeroPunctureIncizingTest {

    private static final int OID = 0x01020304;

    @Test
    public void incizingCarriesTheDebuffValuesThenZeroUZero() {
        Option puncture = new Option(12, Hero.PUNCTURE, 45);
        Option incizing = Hero.incizingOption(puncture, 5);
        Assert.assertEquals(12, incizing.nOption);
        Assert.assertEquals(Hero.PUNCTURE, incizing.rOption);
        Assert.assertEquals(45, incizing.tOption);
        Assert.assertEquals(0, incizing.wOption);
        Assert.assertEquals(5, incizing.uOption);
        Assert.assertEquals(0, incizing.pOption);
    }

    @Test
    public void incizingIsEncodedAsNrtThenWupAfterTheMask() {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(OID);
        mts.addStatOptions(MobStat.Incizing, Hero.incizingOption(new Option(12, Hero.HEXA_PUNCTURE, 45), 5));
        String hex = PacketBytes.hex(MobPool.statSet(mob, (short) 0)).replace(" ", "");
        // n=12, r=1141008 (0x116910), t as a short (the Option constructor stores 45 as 90), then w=0, u=5, p=0
        String body = "0C000000" + "10691100" + "5A00" + "00000000" + "05000000" + "00000000";
        Assert.assertTrue(hex, hex.toUpperCase().contains(body));
    }
}
