package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A held skill's cooldown goes out once: on the release, unless an attack of the hold already started it. */
public class KeyDownCooldownTest {

    private static final int FINAL_CUT = 4341002;
    private static final int SHADOW_STITCH = 14121004;
    private static final int SKILL_LEVEL = 30;

    private static Char holder(int skillId, boolean cooling) {
        Char chr = mock(Char.class);
        when(chr.getTemporaryStatManager()).thenReturn(new TemporaryStatManager(chr));
        when(chr.getSkillLevel(skillId)).thenReturn(SKILL_LEVEL);
        when(chr.hasSkillOnCooldown(skillId)).thenReturn(cooling);
        return chr;
    }

    private static Job job(Char chr) {
        return new Job(chr) {
            @Override
            public boolean isHandlerOfJob(short id) {
                return true;
            }
        };
    }

    @Test
    public void releaseStartsTheCooldown() {
        Char chr = holder(SHADOW_STITCH, false);
        job(chr).handleCancelKeyDownSkill(chr, SHADOW_STITCH);
        verify(chr, times(1)).setSkillCooldown(SHADOW_STITCH, SKILL_LEVEL);
    }

    @Test
    public void releaseAfterTheAttackStartedItSendsNoSecondCooldown() {
        Char chr = holder(FINAL_CUT, true);
        job(chr).handleCancelKeyDownSkill(chr, FINAL_CUT);
        verify(chr, never()).setSkillCooldown(anyInt(), anyInt());
    }
}
