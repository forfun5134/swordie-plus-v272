package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.jupiterthunder.JupiterThunder;
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The 272 client puts a request counter before the skill id (0x145997f00: counter, skill, value, 1, count, count x (x, y, range, 0)). */
public class JupiterThunderCreateRequestTest {

    private static final int REQUEST_ID = 37;
    private static final int VALUE = 120;
    private static final int ONE = 1;
    private static final int X = -415;
    private static final int Y = 212;
    private static final int RANGE = -350;
    private static final int HUGE_COUNT = 100000;
    private static final int LEARNED_OTHER_SKILL = IceLightning.FROST_ARK;

    private MockedStatic<SkillData> skillData;
    private Char chr;

    @Before
    public void setUp() {
        skillData = mockStatic(SkillData.class);
        skillData.when(() -> SkillData.getSkillInfoOrLog(anyInt(), anyString())).thenReturn(null);
        chr = mock(Char.class);
        when(chr.getSkillLevel(anyInt())).thenReturn(ONE);
        when(chr.getPosition()).thenReturn(new Position(X, Y));
    }

    @After
    public void tearDown() {
        skillData.close();
    }

    private static InPacket request(int skillId, int count, int entriesWritten) {
        OutPacket out = new OutPacket();
        out.encodeInt(REQUEST_ID);
        out.encodeInt(skillId);
        out.encodeInt(VALUE);
        out.encodeInt(ONE);
        out.encodeInt(count);
        for (int i = 0; i < entriesWritten; i++) {
            out.encodeInt(X);
            out.encodeInt(Y);
            out.encodeInt(RANGE);
            out.encodeInt(0);
        }
        return new InPacket(out.getData());
    }

    @Test
    public void skillIdFollowsTheCounter() {
        InPacket in = request(IceLightning.JUPITER_THUNDER, ONE, ONE);
        var decoded = JupiterThunderCreateRequest.decode(in);
        assertEquals(REQUEST_ID, decoded.requestId);
        assertEquals(IceLightning.JUPITER_THUNDER, decoded.skillId);
        assertEquals(VALUE, decoded.unk1);
        assertEquals(ONE, decoded.unk2);
        assertEquals(ONE, decoded.count);
        assertEquals(X, decoded.firstEntry.getLeft());
        assertEquals(Y, decoded.firstEntry.getTop());
        assertEquals(RANGE, decoded.firstEntry.getRight());
        assertEquals(0, decoded.firstEntry.getBottom());
        assertEquals(0, in.getUnreadAmount());
        assertTrue(decoded.isAccepted());
    }

    @Test
    public void noEntriesLeavesNoRect() {
        var decoded = JupiterThunderCreateRequest.decode(request(IceLightning.JUPITER_THUNDER, 0, 0));
        assertNull(decoded.firstEntry);
        assertFalse(decoded.isAccepted());
    }

    @Test
    public void validCastCreatesTheThunderWithTheServerEntryCount() {
        JobSkillHandler.handleJupiterThunderCreateRequest(chr, request(IceLightning.JUPITER_THUNDER, ONE, ONE));
        ArgumentCaptor<JupiterThunder> created = ArgumentCaptor.forClass(JupiterThunder.class);
        verify(chr).createJupiterThunder(created.capture());
        assertEquals(IceLightning.JUPITER_THUNDER, created.getValue().getSkillId());
        assertEquals(JupiterThunderCreateRequest.ENTRIES, created.getValue().getUnk3());
        verify(chr).setSkillCooldown(IceLightning.JUPITER_THUNDER, ONE);
    }

    @Test
    public void anotherLearnedSkillIsRefused() {
        JobSkillHandler.handleJupiterThunderCreateRequest(chr, request(LEARNED_OTHER_SKILL, ONE, ONE));
        verify(chr, never()).createJupiterThunder(any());
        verify(chr, never()).setSkillCooldown(anyInt(), anyInt());
    }

    @Test
    public void hugeCountIsRefusedNotEchoed() {
        JobSkillHandler.handleJupiterThunderCreateRequest(chr, request(IceLightning.JUPITER_THUNDER, HUGE_COUNT, ONE));
        verify(chr, never()).createJupiterThunder(any());
    }
}
