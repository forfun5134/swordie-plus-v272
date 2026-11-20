package net.swordie.ms.life.mob;

import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** KB1960: the boss bar of a stage whose HP lives in an HpLinkMob holder names the form that was hit. */
public class MobHpTagFaceTest {
    private static final int HOLDER = 8881614;
    private static final int FORM = 8881615;

    private static MobInfo tagged() {
        MobInfo info = mock(MobInfo.class);
        when(info.isBoss()).thenReturn(true);
        when(info.getHpTagColor()).thenReturn(1);
        when(info.getHpTagBgcolor()).thenReturn(5);
        return info;
    }

    private static Mob mob(int templateId) {
        Mob mob = spy(new Mob(templateId));
        doReturn(tagged()).when(mob).getMobInfo();
        return mob;
    }

    @Test
    public void aHolderWithoutAFormIsItsOwnBar() {
        Mob holder = mob(HOLDER);
        holder.setMaxHp(2_531_000_000_000_000L);
        holder.setHp(2_531_000_000_000_000L);
        assertEquals(HOLDER, FieldEffect.mobHPTagFieldEffect(holder).getArg1());
    }

    @Test
    public void aHitOnTheFormNamesTheFormWithTheHoldersHp() {
        Mob holder = mob(HOLDER);
        holder.setMaxHp(2_000_000_000_000_000L);
        holder.setHp(1_000_000_000_000_000L);
        doNothing().when(holder).damage(any(), anyLong());
        Mob form = mob(FORM);
        form.setMaxHp(2_000_000_000_000_000L);
        form.setHp(2_000_000_000_000_000L);
        form.setHpLinkMob(holder);

        form.damage(null, 1_000L);

        verify(holder).damage(null, 1_000L);
        FieldEffect tag = FieldEffect.mobHPTagFieldEffect(holder);
        assertEquals(FORM, tag.getArg1());
        assertEquals(1_050_000_000L, tag.getArg7(), 1); // half the bar (the scale rounds up)
        assertEquals(2_100_000_000L, tag.getArg8());
        assertEquals(1, tag.getArg4());
        assertEquals(5, tag.getArg5());
    }

    /** KB1052: Seren's phase 2 forms have no hpTagColor; the bar names their Mob.wz HpLinkMob (+2), never spawned. */
    @Test
    public void aFormWithoutATagShowsItsHoldersBar() {
        Mob midday = spy(new Mob(8880637));
        MobInfo untagged = mock(MobInfo.class);
        when(untagged.isBoss()).thenReturn(true);
        doReturn(untagged).when(midday).getMobInfo();
        midday.setMaxHp(4_000_000_000_000L);
        midday.setHp(1_000_000_000_000L);
        assertEquals(false, midday.getHpTagFace().hasHpTag());

        midday.setHpTagFace(mob(8880632));

        assertEquals(true, midday.getHpTagFace().hasHpTag());
        FieldEffect tag = FieldEffect.mobHPTagFieldEffect(midday);
        assertEquals(8880632, tag.getArg1());
        assertEquals(525_000_000L, tag.getArg7(), 1);
        assertEquals(2_100_000_000L, tag.getArg8());
    }
}
