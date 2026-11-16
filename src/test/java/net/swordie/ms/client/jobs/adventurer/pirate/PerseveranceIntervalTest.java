package net.swordie.ms.client.jobs.adventurer.pirate;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.SkillStat.w;
import static net.swordie.ms.client.character.skills.SkillStat.x;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

public class PerseveranceIntervalTest {
    @Test
    public void recoversOnceEveryWSeconds() {
        Char chr = mock(Char.class);
        when(chr.getSkill(Buccaneer.PERSEVERANCE)).thenReturn(mock(Skill.class));
        when(chr.getSkillStatValue(w, Buccaneer.PERSEVERANCE)).thenReturn(4);
        when(chr.getSkillStatValue(x, Buccaneer.PERSEVERANCE)).thenReturn(5);
        when(chr.getHPPerc(5)).thenReturn(500);
        Buccaneer job = new Buccaneer(chr);
        long start = 1_000_000L;
        job.applyPerseverance(start);
        job.applyPerseverance(start + 3_999);
        job.applyPerseverance(start + 4_000);
        verify(chr, times(2)).heal(500, true, false);
        verify(chr, times(2)).healMP(anyInt());
    }
}
