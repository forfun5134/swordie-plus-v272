package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.KeyDownMoving;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class HomingBeaconAimTest {

    private static final int OTHER_SKILL = 1;

    private static TemporaryStatManager aiming(Integer skillId, Char chr) {
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        if (skillId != null) {
            when(tsm.hasStat(KeyDownMoving)).thenReturn(true);
            when(tsm.getOption(KeyDownMoving)).thenReturn(new Option(1, skillId, 0));
        }
        return tsm;
    }

    @Test
    public void aMapChangeEndsTheAim() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = aiming(Mechanic.ADV_HOMING_BEACON, chr);
        new Mechanic(chr).onWarp(null, null);
        verify(tsm).removeStatsBySkill(Mechanic.ADV_HOMING_BEACON);
    }

    @Test
    public void anotherSkillsMoveIsLeft() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = aiming(OTHER_SKILL, chr);
        new Mechanic(chr).onWarp(null, null);
        verify(tsm, never()).removeStatsBySkill(anyInt());
    }
}
