package net.swordie.ms.world.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.drop.Drop;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;

/**
 * A drop leaving the field is announced once. removeDrop sent its own DROP_LEAVE_FIELD, then removeLife sent the
 * drop's Fade leave as well, so every pickup and every expired drop cost the clients two packets.
 */
public class DropLeaveOnceTest {

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private Field field;

    @Before
    public void aFieldThatRecordsBroadcasts() {
        field = new Field(100_000_000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
    }

    private Drop dropOnField() {
        Drop drop = new Drop(0, 100);
        field.addLife(drop);
        sent.clear();
        return drop;
    }

    private long leaves() {
        return sent.stream().filter(p -> p.getHeader() == OutHeader.DROP_LEAVE_FIELD.getValue()).count();
    }

    @Test
    public void anExpiredDropFadesOnce() {
        Drop drop = dropOnField();
        field.removeDrop(drop.getObjectId(), 0, true, 0);
        assertEquals(1, leaves());
    }

    @Test
    public void aPetPickupIsAnnouncedOnce() {
        Drop drop = dropOnField();
        field.removeDrop(drop.getObjectId(), 7, false, 0);
        assertEquals(1, leaves());
    }

    @Test
    public void aSilentDropSendsNothing() {
        Drop drop = dropOnField();
        drop.setSilent(true);
        field.removeDrop(drop.getObjectId(), 7, false, -1);
        assertEquals(0, leaves());
    }

    @Test
    public void theDropIsGoneAfterwards() {
        Drop drop = dropOnField();
        field.removeDrop(drop.getObjectId(), 0, true, 0);
        assertEquals(null, field.getLifeByObjectID(drop.getObjectId()));
    }
}
