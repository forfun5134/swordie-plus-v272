package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class GuildSkillHandlerTest {

    private static final int NIGHT_WALKER_HEXA_SHADOW_BAT = 14141004;
    private static final int INTERACTIVE_ONLY_GUILD_SKILL = 91000012;

    private static Char onWorld(WorldType type) {
        Char chr = mock(Char.class);
        World world = mock(World.class);
        when(world.getWorldType()).thenReturn(type);
        when(chr.getWorld()).thenReturn(world);
        return chr;
    }

    @Test
    public void aClassSkillOnAHeroicWorldIsNotUnlocked() {
        Char chr = onWorld(WorldType.Reboot);
        new GuildSkillHandler(chr).handleSkill(chr, mock(TemporaryStatManager.class), NIGHT_WALKER_HEXA_SHADOW_BAT, 1,
                null, null);
        verify(chr, never()).dispose();
    }

    @Test
    public void aGuildSkillTheHeroicWorldLacksIsRefused() {
        Char chr = onWorld(WorldType.Reboot);
        new GuildSkillHandler(chr).handleSkill(chr, mock(TemporaryStatManager.class), INTERACTIVE_ONLY_GUILD_SKILL, 1,
                null, null);
        verify(chr).dispose();
    }
}
