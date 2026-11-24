package net.swordie.ms.life.mob.boss.papulatus;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The seal time's clock face, seals and end, against what GMS v272 Chaos did (2016 Channel 1 and 4.txt). */
public class PapulatusSealTimeTest {

    private static final long MAX_HP = 2_100_000_000L;

    private Field field;
    private Mob clock;
    private ScriptManagerImpl scripts;

    private PapulatusSealTime sealTime() {
        field = mock(Field.class);
        clock = mock(Mob.class);
        scripts = mock(ScriptManagerImpl.class);
        when(field.getScriptManager()).thenReturn(scripts);
        when(field.getMobs()).thenReturn(new HashSet<>(Set.of(clock)));
        when(clock.getTemporaryStat()).thenReturn(mock(MobTemporaryStat.class));
        when(clock.getMaxHp()).thenReturn(MAX_HP);
        when(clock.getHp()).thenReturn(MAX_HP / 50);
        return new PapulatusSealTime(field, clock, 11, 57, new int[]{3, 1, 3, 2, 2, 1});
    }

    @Test
    public void pieceIsTwoHoursOfTheFace() {
        assertEquals(5, PapulatusSealTime.pieceAt(11 * 60 + 57)); // the start
        assertEquals(0, PapulatusSealTime.pieceAt(11 * 60 + 57 + 30)); // past 12:00
        assertEquals(1, PapulatusSealTime.pieceAt(2 * 60));
        assertEquals(3, PapulatusSealTime.pieceAt(12 * 60 + 7 * 60));
    }

    @Test
    public void aPieceSealsOnceAndClosesTheNextCrack() {
        var sealTime = sealTime();
        assertTrue(sealTime.sealPiece());
        assertFalse(sealTime.sealPiece());
        assertEquals(1, sealTime.cracksClosed());
        sealTime.move(0, 30);
        assertEquals(0, sealTime.piece());
        assertTrue(sealTime.sealPiece());
        assertEquals(2, sealTime.cracksClosed());
        assertArrayEquals(new boolean[]{true, false, false, false, false, true}, sealTime.sealed());
    }

    @Test
    public void lostSealTimeHealsTheClock() {
        var sealTime = sealTime();
        sealTime.sealPiece();
        sealTime.end(true);
        assertTrue(sealTime.isOver());
        assertFalse(sealTime.sealPiece());
        verify(clock).setHp(MAX_HP);
        verify(scripts).resumePapulatusCycles();
    }

    @Test
    public void fiveSealsWinWithoutAHeal() {
        var sealTime = sealTime();
        // 4.txt sealed pieces 5, 3, 4, 2 and 0
        int[][] moves = {{6, 10}, {2, 0}, {9, 0}, {7, 0}};
        int[] pieces = {3, 4, 2, 0};
        assertTrue(sealTime.sealPiece());
        for (int i = 0; i < moves.length; i++) {
            sealTime.move(moves[i][0], moves[i][1]);
            assertEquals(pieces[i], sealTime.piece());
            assertTrue(sealTime.sealPiece());
        }
        assertEquals(5, sealTime.cracksClosed());
        sealTime.end(true);
        verify(clock, never()).setHp(MAX_HP);
    }

    @Test
    public void clockFallingEndsItWithoutAHeal() {
        var sealTime = sealTime();
        when(field.getProperty("PapulatusSealTime")).thenReturn(sealTime);
        PapulatusSealTime.onMobDeath(field, clock);
        assertTrue(sealTime.isOver());
        verify(clock, never()).setHp(MAX_HP);
    }
}
