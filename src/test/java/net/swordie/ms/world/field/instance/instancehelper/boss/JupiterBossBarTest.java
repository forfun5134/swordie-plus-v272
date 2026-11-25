package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Jupiter's HP sits on an invisible holder (8882000) and its forms are HP-linked, so the boss bar only came
 * with a hit. A form that enters now brings the bar with it, named after the form, with the holder's HP (GMS v272
 * End Bosses 18:49:03.575, Baldrix: a tag right after each tagged form's MOB_ENTER_FIELD).
 */
public class JupiterBossBarTest {
    private static final int HOLDER = 8882000;
    private static final int JUPITER = 8882001;
    private static final int OPCODE_BYTES = 2;
    private static final long HP = 6_980_880_000_000_000L;

    private static Mob mob(int templateId, int tagColor) {
        MobInfo info = mock(MobInfo.class);
        when(info.isBoss()).thenReturn(true);
        when(info.getHpTagColor()).thenReturn(tagColor);
        when(info.getHpTagBgcolor()).thenReturn(5);
        Mob mob = spy(new Mob(templateId));
        doReturn(info).when(mob).getMobInfo();
        mob.setMaxHp(HP);
        mob.setHp(HP);
        return mob;
    }

    @Test
    public void aFormEnteringSendsTheBarNamedAfterIt() {
        Field field = mock(Field.class);
        Mob holder = mob(HOLDER, 1);
        Mob form = mob(JUPITER, 1);

        JupiterInstanceHelper.showBar(field, holder, form);

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field).broadcastPacket(sent.capture());
        ByteBuffer b = ByteBuffer.wrap(sent.getValue().getData()).order(ByteOrder.LITTLE_ENDIAN);
        b.position(OPCODE_BYTES);
        assertEquals(9, b.get()); // MobHPTag
        assertEquals(JUPITER, b.getInt());
        assertEquals(2_100_000_000L, b.getLong()); // full bar
        assertEquals(2_100_000_000L, b.getLong());
        assertEquals(1, b.get());
        assertEquals(5, b.get());
        assertEquals(JUPITER, holder.getHpTagFace().getTemplateId());
    }

    @Test
    public void aFormWithoutATagSendsNothing() {
        Field field = mock(Field.class);
        Mob holder = mob(HOLDER, 1);

        JupiterInstanceHelper.showBar(field, holder, mob(JUPITER, 0));

        verify(field, never()).broadcastPacket(any(OutPacket.class));
        assertEquals(HOLDER, holder.getHpTagFace().getTemplateId());
    }
}
