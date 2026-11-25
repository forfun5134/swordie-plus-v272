package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.NotDamaged;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RoyalGuardPrepare;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RoyalGuardState;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Royal Guard's cast against GMS (Mihile Skills.txt 14:11:15.255: RoyalGuardPrepare r=51001006 t=920) and the counter
 * while the character is invincible (inferred from the Discord reports; no GMS log of a guard success exists).
 */
public class MihileRoyalGuardTest {

    private static final int OPCODE_BYTES = 2;
    private static final int GUARD_WINDOW_MS = 920;
    /** GMS TEMPORARY_STAT_SET of the cast (Mihile Skills.txt 14:11:15.320, 204 bytes: the 160-byte mask, then the stat). */
    private static final String GMS_PREPARE = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000100000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000100ae360a0398030000000000000000000000000000000000000000000000000101000000000004ffffffff";

    private Char chr;
    private TemporaryStatManager tsm;
    private Mihile mihile;

    @Before
    public void aMihileWithRoyalGuard() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        when(chr.getField()).thenReturn(mock(Field.class));
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        mihile = new Mihile(chr);
    }

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    private void cast() throws Exception {
        Method m = Mihile.class.getDeclaredMethod("doRoyalGuard");
        m.setAccessible(true);
        m.invoke(mihile);
    }

    @Test
    public void theCastOpensTheGuardWindowFor920Ms() throws Exception {
        cast();
        assertEquals(GUARD_WINDOW_MS, tsm.getOption(RoyalGuardPrepare).tOption);
        assertEquals(Mihile.ROYAL_GUARD, tsm.getOption(RoyalGuardPrepare).rOption);
    }

    private void castAtStack(int stack) throws Exception {
        Option state = new Option();
        state.xOption = stack;
        state.rOption = Mihile.ROYAL_GUARD;
        state.tOption = 60000;
        tsm.putCharacterStatValue(RoyalGuardState, state, true);
        cast();
    }

    @Test
    public void eachStackStageSendsItsOwnSkillAndXPlus500() throws Exception {
        int[] x = {420, 380, 340, 290, 240};
        for (int stack = 0; stack <= 6; stack++) {
            castAtStack(stack);
            int stage = Math.min(stack, 4);
            assertEquals("stack " + stack, Mihile.ROYAL_GUARD + stage, tsm.getOption(RoyalGuardPrepare).rOption);
            assertEquals("stack " + stack, x[stage] + 500, tsm.getOption(RoyalGuardPrepare).tOption);
        }
    }

    @Test
    public void hexaRoyalGuardUsesTheHexaStageSkills() throws Exception {
        when(chr.hasSkill(Mihile.HEXA_ROYAL_GUARD)).thenReturn(true);
        castAtStack(4);
        assertEquals(Mihile.HEXA_ROYAL_GUARD + 4, tsm.getOption(RoyalGuardPrepare).rOption);
        assertEquals(240 + 500, tsm.getOption(RoyalGuardPrepare).tOption);
    }

    @Test
    public void theGuardWindowGoesOutAsOnGms() {
        tsm.putCharacterStatValue(RoyalGuardPrepare, prepareOption(), true);
        String ours = body(WvsContext.temporaryStatSet(tsm));
        assertEquals(GMS_PREPARE.length(), ours.length());
        assertEquals(GMS_PREPARE.substring(0, GMS_PREPARE.length() - 12), ours.substring(0, ours.length() - 12));
    }

    private static Option prepareOption() {
        var o = new Option();
        o.nOption = 1;
        o.rOption = Mihile.ROYAL_GUARD;
        o.tOption = GUARD_WINDOW_MS;
        o.setInMillis(true);
        return o;
    }

    @Test
    public void aHitWhileInvincibleStillCountersAndRenewsTheInvincibility() throws Exception {
        cast();
        when(chr.isGodMode()).thenReturn(false);
        mihile.handleHitWhileInvincible();
        assertFalse(tsm.hasStat(RoyalGuardPrepare));
        assertTrue(tsm.hasStat(NotDamaged));
    }

    @Test
    public void withoutTheGuardWindowAnInvincibleHitDoesNothing() {
        mihile.handleHitWhileInvincible();
        assertFalse(tsm.hasStat(NotDamaged));
    }

    @Test
    public void godModeNeverCounters() throws Exception {
        cast();
        when(chr.isGodMode()).thenReturn(true);
        mihile.handleHitWhileInvincible();
        assertTrue(tsm.hasStat(RoyalGuardPrepare));
    }
}
