package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.mob.ForcedMobStat;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** GMS 272 (2026-11-11 2234 Channel 1, 22:50:56.010): the Combo Kill orb lies where the dying monster was, (-143, 5), not under the player at y 245. */
public class ComboKillOrbPositionTest {

    @Test
    public void orbDropsAtTheMonsterThatMadeTheCombo() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        Mob mob = mock(Mob.class);
        Position mobPosition = new Position(-143, 5);
        when(chr.getField()).thenReturn(field);
        when(chr.getPosition()).thenReturn(new Position(-400, 245));
        when(chr.getSpecialNode()).thenReturn(mock(SpecialNode.class));
        when(chr.getComboCounter()).thenReturn(50);
        when(mob.getPosition()).thenReturn(mobPosition);
        when(mob.getForcedMobStat()).thenReturn(new ForcedMobStat());
        doCallRealMethod().when(chr).spawnExpOrb(mob);
        try (var items = mockStatic(ItemData.class)) {
            items.when(() -> ItemData.getItemDeepCopy(anyInt())).thenReturn(mock(Item.class));
            chr.spawnExpOrb(mob);
        }
        ArgumentCaptor<Position> at = ArgumentCaptor.forClass(Position.class);
        verify(field).drop(any(Drop.class), at.capture());
        assertEquals(mobPosition, at.getValue());
        assertNotSame(mobPosition, at.getValue());
    }
}
