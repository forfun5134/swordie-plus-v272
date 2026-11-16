package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Arcane Seal's Participate against GMS v272 (gms-1115-v272-bowmaster 1355 Channel 1 15:09:02.725-15:09:02.852). */
public class ArcaneSealTest {

    private static final int CHARACTER = 13104878;
    private static final long NOV_15_2026_2309_UTC = 1_794_784_140_000L;
    private MockedStatic<ChallengerWorld> world;

    @Before
    public void setUp() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.ofEpochMilli(NOV_15_2026_2309_UTC), ZoneOffset.UTC));
        world = mockStatic(ChallengerWorld.class);
        world.when(() -> ChallengerWorld.isChallenger(any(Char.class))).thenReturn(true);
    }

    @After
    public void tearDown() {
        world.close();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static Char character(int level, boolean done) {
        Char chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.hasQuestCompleted(ArcaneSeal.QUEST)).thenReturn(done);
        when(chr.getScriptManager()).thenReturn(mock(ScriptManagerImpl.class));
        when(chr.getLevel()).thenReturn((short) level);
        when(chr.getId()).thenReturn(CHARACTER);
        return chr;
    }

    /** 15:09:02.768: QuestEx 600548 grows key by key to enchant=0;equip=0;ldate=261115;start=1;CID=...;rod=3 and the rest. */
    @Test
    public void theSealRecord() {
        Char chr = character(200, false);
        assertEquals(List.of("CID", "e", "enchant", "energy", "equip", "l", "ldate", "n", "r", "rod", "start", "u"),
                List.copyOf(ArcaneSeal.startRecord(chr).keySet()));
        assertEquals("261115", ArcaneSeal.startRecord(chr).get("ldate"));
        assertEquals("13104878", ArcaneSeal.startRecord(chr).get("CID"));
    }

    /** Participate completes the quest, sets its type and the record, then opens the window and plays the effect. */
    @Test
    public void participateStartsTheSeal() {
        Char chr = character(200, false);
        ArcaneSeal.start(chr);
        ScriptManagerImpl sm = chr.getScriptManager();
        InOrder order = inOrder(sm);
        order.verify(sm).completeQuestNoRewards(ArcaneSeal.QUEST);
        order.verify(sm).setQRValue(ArcaneSeal.QUEST, "type", "2");
        order.verify(sm).setQRValue(ArcaneSeal.RECORD, "rod", "3");
        verify(sm, times(13)).setQRValue(anyInt(), anyString(), anyString());
        verify(chr, times(2)).write(any(OutPacket.class));
    }

    /** Once started, the entry only opens the window. */
    @Test
    public void afterwardsItOnlyOpens() {
        Char chr = character(200, true);
        ArcaneSeal.start(chr);
        verify(chr.getScriptManager(), never()).completeQuestNoRewards(anyInt());
        verify(chr, times(1)).write(any(OutPacket.class));
    }
}
