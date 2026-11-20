package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Util;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class SkillCastAnswerTest {
    private static final int TELEPORT = 192001004;
    private static final int QUIVER_BARRAGE = 400031029;
    private static final int RAINING_BLOSSOMS = 161141008;
    private static final int WAR_LEAP = 1001008;
    /** Lethe level 260.txt 20:34:42.960, after a Teleport cast. */
    private static final String GMS_UNLOCK = "A4 00 01 00 01 00 00 00 00 00 00 00 00 00 00";

    private static List<OutPacket> written(Char chr) {
        ArgumentCaptor<OutPacket> packets = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(packets.capture());
        return packets.getAllValues();
    }

    private static List<OutPacket> answer(int skillId, boolean cast) {
        Char chr = spy(new Char());
        SkillHandler.answerCast(chr, skillId, cast);
        return written(chr);
    }

    @Test
    public void castGmsNeverUnlocksSendsNothing() {
        assertFalse(SkillUseUnlock.unlocksAfterCast(QUIVER_BARRAGE));
        assertTrue(answer(QUIVER_BARRAGE, true).isEmpty());
        assertTrue(answer(RAINING_BLOSSOMS, true).isEmpty());
    }

    @Test
    public void pendingItemUseIsAnsweredAfterACastGmsNeverUnlocks() {
        Char chr = spy(new Char());
        chr.awaitItemUseAnswer();
        SkillHandler.answerCast(chr, QUIVER_BARRAGE, true);
        List<OutPacket> packets = written(chr);
        assertEquals(2, packets.size());
        assertArrayEquals(Util.getByteArrayByString(GMS_UNLOCK), packets.get(0).getData());
        assertEquals((int) OutHeader.ITEM_USE_UNLOCK.getValue(), packets.get(1).getHeader());
        assertFalse(chr.answerPendingItemUse());
    }

    @Test
    public void teleportGetsTheGmsUnlock() {
        List<OutPacket> packets = answer(TELEPORT, true);
        assertEquals(1, packets.size());
        assertArrayEquals(Util.getByteArrayByString(GMS_UNLOCK), packets.get(0).getData());
    }

    @Test
    public void skillInNoLogGetsTheUnlock() {
        assertTrue(SkillUseUnlock.unlocksAfterCast(WAR_LEAP));
        List<OutPacket> packets = answer(WAR_LEAP, true);
        assertEquals(1, packets.size());
        assertArrayEquals(Util.getByteArrayByString(GMS_UNLOCK), packets.get(0).getData());
    }

    @Test
    public void refusedCastStillUnlocks() {
        Char chr = mock(Char.class);
        when(chr.payForSkill(eq(QUIVER_BARRAGE), eq(1), any(), any(), eq(SkillUseSource.SkillUseRequest))).thenReturn(false);
        assertFalse(SkillHandler.useSkill(mock(Client.class), chr, null, QUIVER_BARRAGE, 1, new SkillUseInfo()));

        List<OutPacket> packets = answer(QUIVER_BARRAGE, false);
        assertEquals(1, packets.size());
        assertEquals((int) OutHeader.EXCL_REQUEST.getValue(), packets.get(0).getHeader());
    }
}
