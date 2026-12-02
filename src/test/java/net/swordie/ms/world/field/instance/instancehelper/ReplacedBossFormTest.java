package net.swordie.ms.world.field.instance.instancehelper;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.DeathType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.*;

public class ReplacedBossFormTest {
    private static final int OBJECT_ID = 1000002;

    @Test
    public void replacedFormEmptiesItsBarAndStopsItsTimers() {
        Field field = mock(Field.class);
        Mob form = mock(Mob.class);
        MobTemporaryStat stats = mock(MobTemporaryStat.class);
        when(form.getObjectId()).thenReturn(OBJECT_ID);
        when(form.getHpTagFace()).thenReturn(form);
        when(form.getMobInfo()).thenReturn(mock(MobInfo.class));
        when(form.getTemporaryStat()).thenReturn(stats);

        InstanceHelper.removeReplacedForm(field, form, DeathType.STAY);

        InOrder order = inOrder(field, form, stats);
        order.verify(field).removeLife(OBJECT_ID);
        order.verify(form).setHp(0);
        order.verify(stats).removeAllMobStats(false);
        order.verify(form).clear();
        var sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, times(2)).broadcastPacket(sent.capture());
        List<OutPacket> packets = sent.getAllValues();
        assertEquals(OutHeader.FIELD_EFFECT.getValue(), packets.get(0).getHeader());
        assertEquals(OutHeader.MOB_LEAVE_FIELD.getValue(), packets.get(1).getHeader());
    }
}
