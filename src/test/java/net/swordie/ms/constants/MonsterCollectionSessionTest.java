package net.swordie.ms.constants;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.MonsterCollectionResultType;
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class MonsterCollectionSessionTest {
    private static final int[] REGISTERED_SLOTS = {0, 10, 11, 12, 15, 16, 17, 18, 19, 20, 22};

    private static MonsterCollectionSession sessionWith(int... slots) {
        MonsterCollectionSession session = new MonsterCollectionSession();
        for (int slot : slots) {
            session.addMob(new MonsterCollectionMobInfo(1000 + slot, 0, 2, slot / 5, slot % 5, slot, 0));
        }
        return session;
    }

    @Test
    public void recordValueIsThreeBitsPerMobAsHex() {
        assertEquals("2=800000024804924820000000000000000000000000000000",
                sessionWith(REGISTERED_SLOTS).recordValue(2));
    }

    @Test
    public void omegaSectorsFirstGroupIsShownInSlots20To24() {
        MonsterCollectionSession session = new MonsterCollectionSession();
        session.addMob(new MonsterCollectionMobInfo(4230134, 4, 4, 1, 3, 3, 0));
        session.addMob(new MonsterCollectionMobInfo(2230104, 4, 4, 0, 0, 20, 0));
        assertEquals(sessionWith(3, 20).recordValue(4), session.recordValue(4));
    }

    @Test
    public void emptySessionIsAllZeros() {
        assertEquals("7=" + "0".repeat(48), new MonsterCollectionSession().recordValue(7));
    }

    @Test
    public void recordKeyIsRegionAndSession() {
        assertEquals(100303, MonsterCollectionSession.recordKey(3, 3));
        assertEquals(108000, MonsterCollectionSession.recordKey(80, 0));
    }

    @Test
    public void newMonsterNoticeBytes() {
        OutPacket packet = WvsContext.monsterCollectionResult(MonsterCollectionResultType.NewMonsterAdded, null, 9834368);
        assertArrayEquals(new byte[]{(byte) 0xEB, 0x01, 0x0D, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0,
                (byte) 0x80, 0x0F, (byte) 0x96, 0, 0}, packet.getData());
    }
}
