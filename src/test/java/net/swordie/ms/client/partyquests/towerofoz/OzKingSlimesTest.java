package net.swordie.ms.client.partyquests.towerofoz;

import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.OzConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.MobGen;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/** 6F's first King Slime: there as the floor is entered, at a spawn point, with the blue line after it appears. */
public class OzKingSlimesTest {

    @Test
    public void theFirstKingSlimeComesWithTheBlueLine() {
        Field field = Mockito.mock(Field.class);
        Instance instance = Mockito.mock(Instance.class);
        Map<String, Object> props = new HashMap<>();
        Mockito.when(instance.getProperty(Mockito.anyString())).thenAnswer(a -> props.get((String) a.getArgument(0)));
        Mockito.doAnswer(a -> props.put(a.getArgument(0), a.getArgument(1))).when(instance)
                .addProperty(Mockito.anyString(), Mockito.any());
        MobGen gen = Mockito.mock(MobGen.class);
        Mockito.when(gen.getX()).thenReturn(134);
        Mockito.when(gen.getCy()).thenReturn(-562);
        Mockito.when(field.getMobGens()).thenReturn(Set.of(gen));
        Mockito.when(field.getChars()).thenReturn(List.of(Mockito.mock(Char.class)));
        Mob king = Mockito.mock(Mob.class);
        Mockito.when(field.spawnMob(OzConstants.KING_SLIME, 134, -562, false, 0)).thenReturn(king);

        ArgumentCaptor<Runnable> tick = ArgumentCaptor.forClass(Runnable.class);
        try (MockedStatic<EventManager> events = Mockito.mockStatic(EventManager.class)) {
            events.when(() -> EventManager.addFixedRateEvent(tick.capture(), Mockito.anyLong(), Mockito.anyLong()))
                    .thenReturn(Mockito.mock(ScheduledFuture.class));
            OzKingSlimes.start(instance, field);
            OzKingSlimes.start(instance, field);
            events.verify(() -> EventManager.addFixedRateEvent(Mockito.any(), Mockito.anyLong(), Mockito.anyLong()));
        }
        tick.getValue().run();

        var order = Mockito.inOrder(field);
        order.verify(field).spawnMob(OzConstants.KING_SLIME, 134, -562, false, 0);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        order.verify(field).broadcastPacket(sent.capture());
        assertEquals(1, sent.getAllValues().size());
        assertArrayEquals(WvsContext.broadcastMsg(BroadcastMsg.blueChat(OzConstants.KING_SLIME_LINE)).getData(),
                sent.getValue().getData());
    }
}
