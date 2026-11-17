package net.swordie.ms.world.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A fighter's personal boss reward falls for that fighter alone; the others on the map never see it. */
public class PersonalDropVisibilityTest {

    private static final int OWNER_ID = 1;
    private static final int OTHER_ID = 2;
    private static final int MESOS = 100;
    private static final FeatureValues NO_ITEM_SETTINGS = null;

    private Char owner;
    private Char other;
    private Field field;

    private static Char onMap(int id) {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(id);
        when(chr.wantsQuestDrop(anyInt(), any())).thenReturn(true);
        return chr;
    }

    @Before
    public void twoFightersOnTheMap() {
        owner = onMap(OWNER_ID);
        other = onMap(OTHER_ID);
        field = new Field(100000000) {
            @Override
            public Collection<Char> getCharsReadOnly() {
                return List.of(owner, other);
            }
        };
    }

    private void dropMesos(boolean personal) {
        DropInfo mesos = new DropInfo();
        mesos.setMoney(MESOS);
        Position at = new Position(0, 0);
        field.drop(mesos, at, at, OWNER_ID, false, null, false, NO_ITEM_SETTINGS, personal);
    }

    @Test
    public void aPersonalRewardFallsForItsOwnerOnly() {
        dropMesos(true);
        verify(owner, times(1)).write(any(OutPacket.class));
        verify(other, never()).write(any(OutPacket.class));
    }

    @Test
    public void aSharedDropFallsForEveryone() {
        dropMesos(false);
        verify(owner, times(1)).write(any(OutPacket.class));
        verify(other, times(1)).write(any(OutPacket.class));
    }

    private Drop expiredDrop(boolean personal) {
        Drop drop = new Drop(-1);
        drop.setOwnerID(OWNER_ID);
        drop.setInstanced(personal);
        drop.setExpireTime(FileTime.fromDate(LocalDateTime.now().minusMinutes(1)));
        field.addLife(drop);
        field.update();
        return drop;
    }

    @Test
    public void anExpiredPersonalDropStaysShownToAndPickableByItsOwnerOnly() {
        Drop drop = expiredDrop(true);
        assertTrue(drop.isShownTo(owner));
        assertFalse(drop.isShownTo(other));
        assertTrue(drop.canBePickedUpBy(owner));
        assertFalse(drop.canBePickedUpBy(other));
    }

    @Test
    public void anExpiredOrdinaryDropBecomesFreeForAll() {
        Drop drop = expiredDrop(false);
        assertTrue(drop.canBePickedUpBy(owner));
        assertTrue(drop.canBePickedUpBy(other));
    }

    @Test
    public void aPersonalDropIsShownToItsOwnerAlone() {
        Drop drop = new Drop(-1);
        drop.setOwnerID(OWNER_ID);
        drop.setInstanced(true);
        assertTrue(drop.isShownTo(owner));
        assertFalse(drop.isShownTo(other));
        drop.setInstanced(false);
        assertTrue(drop.isShownTo(other));
    }
}
