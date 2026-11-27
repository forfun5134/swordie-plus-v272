package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.jobs.adventurer.archer.Archer;
import net.swordie.ms.client.jobs.anima.HoYoung;
import net.swordie.ms.client.jobs.anima.Lara;
import net.swordie.ms.client.jobs.cygnus.Mihile;
import net.swordie.ms.client.jobs.flora.Adele;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.client.jobs.nova.Cadena;
import net.swordie.ms.client.jobs.nova.Kain;
import net.swordie.ms.constants.JobConstants.JobEnum;
import org.junit.Test;

import java.util.function.Function;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A character without a job path advances through its job quests: reaching a level never changes its job by itself. */
public class LevelUpWithoutJobPathTest {

    private static void noAdvancement(Function<Char, Job> handler, JobEnum job, int... levels) {
        for (int level : levels) {
            Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
            when(chr.getLevel()).thenReturn((short) level);
            when(chr.getJob()).thenReturn((short) job.getJobId());
            when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
            handler.apply(chr).handleLevelUp();
            verify(chr, never()).advanceJob(anyInt());
            verify(chr, never()).advanceJob(anyInt(), anyBoolean());
            verify(chr, never()).setJob(anyInt());
        }
    }

    @Test
    public void anEvanAtThirtyStaysInFirstJob() {
        noAdvancement(Evan::new, JobEnum.EVAN_1, 30);
    }

    @Test
    public void classesThatUsedToAdvanceThemselvesWaitForTheirQuests() {
        noAdvancement(Evan::new, JobEnum.EVAN_1, 60, 100);
        noAdvancement(Lara::new, JobEnum.LARA_1, 30, 60, 100);
        noAdvancement(Kain::new, JobEnum.KAIN_1, 30, 60, 100);
        noAdvancement(Adele::new, JobEnum.ADELE_1, 30, 60, 100);
        noAdvancement(HoYoung::new, JobEnum.HO_YOUNG_1, 30, 60, 100);
        noAdvancement(Mihile::new, JobEnum.MIHILE_1, 30, 60, 100);
        noAdvancement(Cadena::new, JobEnum.CADENA_2, 60, 100);
        noAdvancement(Archer::new, JobEnum.PATHFINDER_1, 30, 60, 100);
        noAdvancement(Shade::new, JobEnum.SHADE_1, 30, 60, 100);
    }
}
