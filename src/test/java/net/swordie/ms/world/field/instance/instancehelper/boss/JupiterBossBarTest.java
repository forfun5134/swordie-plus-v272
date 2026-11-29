package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Jupiter's HP sits on an invisible holder (8882000) and its forms are HP-linked, so the boss bar only came
 * with a hit. A form that enters now brings the bar with it, named after the form, with the holder's HP (GMS v272
 * Baldrix: a tag right after each tagged form's MOB_ENTER_FIELD).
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
        verify(field, times(2)).broadcastPacket(sent.capture());
        assertTag(sent.getAllValues().get(0), JUPITER, 2_100_000_000L); // full bar
        assertTag(sent.getAllValues().get(1), HOLDER, 2_100_000_000L);
        assertEquals(JUPITER, holder.getHpTagFace().getTemplateId());
    }

    /**
     * Tagging only 8882001 (at the split and on every hit) leaves the client without a bar.
     * GMS v272 Limbo follows the form's tag (8881300) with its spawned holder's (8881306);
     * a hit on Jupiter now does the same, form first.
     */
    @Test
    public void aHitAfterTheFormEnteredTagsTheFormThenTheHolder() {
        Mob holder = mob(HOLDER, 1);
        Mob form = mob(JUPITER, 1);
        JupiterInstanceHelper.showBar(mock(Field.class), holder, form);
        holder.setHp(HP / 2);

        List<FieldEffect> tags = holder.hpTags();

        assertEquals(2, tags.size());
        assertEquals(JUPITER, tags.get(0).getArg1());
        assertEquals(HOLDER, tags.get(1).getArg1());
        assertEquals(1_050_000_000L, tags.get(1).getArg7(), 1);
        assertEquals(tags.get(0).getArg7(), tags.get(1).getArg7());
        assertEquals(1, tags.get(1).getArg4());
        assertEquals(5, tags.get(1).getArg5());
    }

    /** Holders that never asked for it (Baldrix phase 2's stand-in, Seren) keep the one tag under the form's id. */
    @Test
    public void aHolderNotMarkedKeepsOneTag() {
        Mob holder = mob(HOLDER, 1);
        holder.setHpTagFace(mob(JUPITER, 1));

        List<FieldEffect> tags = holder.hpTags();

        assertEquals(1, tags.size());
        assertEquals(JUPITER, tags.get(0).getArg1());
    }

    private static void assertTag(OutPacket packet, int templateId, long hp) {
        ByteBuffer b = ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);
        b.position(OPCODE_BYTES);
        assertEquals(9, b.get()); // MobHPTag
        assertEquals(templateId, b.getInt());
        assertEquals(hp, b.getLong());
        assertEquals(2_100_000_000L, b.getLong());
        assertEquals(1, b.get());
        assertEquals(5, b.get());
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
