package net.swordie.ms.client.character.quest.reward;

import net.swordie.ms.client.character.Char;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class QuestSkillRewardTest {

    private static final int MONSTER_RIDER = 1004;

    @Test
    public void skillMissingFromSkillWzTeachesNothing() {
        Char chr = mock(Char.class);
        new QuestSkillReward(1, MONSTER_RIDER, 1, 1, false).giveReward(chr);
        verify(chr, never()).addSkill(anyInt(), anyInt(), anyInt());
    }
}
