package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * A Phantom's hit runs each stolen job's own on-hit part, but the shared part (Damage Taken reduction, Magic Guard)
 * only once: before, every stolen handler ended in Job.handleHit and applied it again.
 */
public class PhantomStolenHitTest {

    private static final int HIT = 1000;
    private static final int SERVER_MADE = -1;
    private static final long DMG_REDUCE = 50;
    private static final int MAGIC_GUARD = 30;
    private static final int MP = 100000;

    private Char chr;
    private Client c;
    private final Map<BaseStat, Long> totals = new HashMap<>();

    @Before
    public void setUp() {
        chr = Mockito.mock(Char.class);
        c = Mockito.mock(Client.class);
        Mockito.when(c.getChr()).thenReturn(chr);
        Mockito.when(chr.getQuestManager()).thenReturn(Mockito.mock(QuestManager.class));
        Mockito.when(chr.getTemporaryStatManager()).thenReturn(Mockito.mock(TemporaryStatManager.class));
        Field field = Mockito.mock(Field.class);
        Mockito.when(field.getAffectedAreas()).thenAnswer(a -> new ArrayList<>());
        Mockito.when(chr.getField()).thenReturn(field);
        Mockito.when(chr.getJob()).thenReturn((short) JobEnum.PHANTOM_4.getJobId());
        Mockito.when(chr.getMaxHP()).thenReturn(HIT * 10);
        Mockito.when(chr.getMP()).thenReturn(MP);
        Mockito.when(chr.getStat(Stat.mp)).thenReturn(MP);
        Mockito.when(chr.getBaseStats()).thenReturn(new HashMap<>());
        Mockito.when(chr.getTotalStat(Mockito.any()))
                .thenAnswer(a -> totals.getOrDefault((BaseStat) a.getArgument(0), 0L).intValue());
    }

    private HitInfo hit() {
        try (MockedStatic<SkillData> ignored = Mockito.mockStatic(SkillData.class)) {
            Phantom phantom = new Phantom(chr);
            HitInfo hit = new HitInfo();
            hit.hpDamage = HIT;
            hit.clientHpDamage = SERVER_MADE;
            phantom.handleHit(c, new InPacket(new byte[0]), hit);
            return hit;
        }
    }

    @Test
    public void damageTakenReductionOnce() {
        totals.put(BaseStat.dmgReduce, DMG_REDUCE);
        HitInfo hit = hit();
        assertEquals(DamageCalc.damageTakenAfterReduce(HIT, DMG_REDUCE), hit.hpDamage);
        assertEquals(0, hit.mpDamage);
    }

    @Test
    public void magicGuardOnce() {
        totals.put(BaseStat.magicGuard, (long) MAGIC_GUARD);
        HitInfo hit = hit();
        int mpDamage = HIT * MAGIC_GUARD / 100;
        assertEquals(HIT - mpDamage, hit.hpDamage);
        assertEquals(mpDamage, hit.mpDamage);
    }
}
