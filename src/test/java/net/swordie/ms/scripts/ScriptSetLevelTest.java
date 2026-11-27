package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ScriptSetLevelTest {

    private static final int LEVEL = 10;

    @Test
    public void settingTheLevelOfAFreshCharacterRunsTheLevelUpWithoutALoginHandler() {
        Char chr = mock(Char.class);
        Job handler = mock(Job.class);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getJobHandler()).thenReturn(null);
        when(chr.getOrCreateJobHandler()).thenReturn(handler);

        new ScriptManagerImpl(chr).setLevel(LEVEL);

        verify(handler).handleLevelUp();
    }
}
