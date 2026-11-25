package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.enums.BossIntroSkipStage;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

/** A boss intro's Skip window against GMS v272: Guardian Angel Slime, gms-1121-friend-classes Ren 272.3 21:09:05.645-21:09:08.736. */
public class BossIntroSkipTest {

    private static final String WINDOW_SHOWN = "2D06 01000000";
    private static final String SCREEN_OVERLAY = "2F03 58 01000000";
    private static final String WINDOW_ARMED = "2D06 02000000";
    private static final String SKIPPED = "2605 25000000";
    private static final String TRANSITION = "2F03 51 0400 736B6970 3000"
            + " 55492F554957696E646F77382E696D672F446972656374696F6E536B69702F6566666563742F7472616E736974696F6E"
            + " 00 00000000 00000000 00000000 64000000 FFFFFFFF 0200 6363 01 00000000 01000000 00000000 FF000000 000000";
    private static final String SKIP_DELAY = "2605 02 DC050000";
    private static final String WINDOW_CLOSED = "2D06 03000000";
    private static final String SKIP_FADE = "2F03 19 01 FF00 0000 0000 0000 00000000 03000000";
    private static final String SCENE_END = "2605 1C BC020000";
    private static final int SLIME_INTRO = 160010000;
    private static final int DIRECTION_ANSWER = 1;
    private static final int RESPONSE_SECONDS = 5;
    private static final long INTRO_TIMER_MS = 60000;

    private Char chr;
    private ScriptManagerImpl sm;
    private ScriptInfo intro;

    @Before
    public void setUp() {
        chr = spy(MockUtil.createChar());
        doNothing().when(chr).dispose();
        doNothing().when(chr).write(any(OutPacket.class));
        doReturn(new Field(SLIME_INTRO)).when(chr).getField();
        doReturn(SLIME_INTRO).when(chr).getFieldID();
        sm = new ScriptManagerImpl(chr);
        doReturn(sm).when(chr).getScriptManager();
        intro = new ScriptInfo(ScriptType.Field, null, SLIME_INTRO, "slime_direction1");
        intro.setActive(true);
        sm.getScripts().put(ScriptType.Field, intro);
        sm.setLastActiveScriptType(ScriptType.Field);
        sm.lockInGameUI(true, false, false);
        Mockito.clearInvocations(chr);
    }

    private List<OutPacket> sent() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
        Mockito.clearInvocations(chr);
        return sent.getAllValues();
    }

    private static void assertSent(List<OutPacket> sent, String... expected) {
        assertEquals(expected.length, sent.size());
        for (int i = 0; i < expected.length; i++) {
            assertBytes(expected[i], sent.get(i));
        }
    }

    @Test
    public void theWindowsThreeStagesMatchGms() {
        assertBytes(WINDOW_SHOWN, UserLocal.bossIntroSkipButton(BossIntroSkipStage.SHOW));
        assertBytes(WINDOW_ARMED, UserLocal.bossIntroSkipButton(BossIntroSkipStage.ARMED));
        assertBytes(WINDOW_CLOSED, UserLocal.bossIntroSkipButton(BossIntroSkipStage.CLOSE));
    }

    @Test
    public void theWindowShowsAndEachPressIsAnsweredAsOnGms() {
        sm.showBossIntroSkip();
        assertSent(sent(), WINDOW_SHOWN);
        sm.skipBossIntro();
        assertSent(sent(), SCREEN_OVERLAY, WINDOW_ARMED);
        assertFalse("the first press leaves the intro playing", sm.isSceneSkipping());
        sm.skipBossIntro();
        assertSent(sent(), SKIPPED, TRANSITION, SKIP_DELAY, WINDOW_CLOSED);
        assertTrue(sm.isSceneSkipping());
        intro.addResponse(DIRECTION_ANSWER);
        assertTrue(sm.finishBossIntroSkip());
        assertSent(sent(), SKIP_FADE);
        assertFalse("the boss guides after a skip show as after the whole intro", sm.isSceneSkipping());
        sm.lockInGameUI(false);
        List<OutPacket> end = sent();
        assertBytes(SCENE_END, end.get(0));
    }

    @Test
    public void theSecondPressCutsTheIntrosDelayShort() throws Exception {
        sm.showBossIntroSkip();
        ExecutorService lines = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> delay = lines.submit(() -> sm.sendDelay(5000));
            for (int i = 0; i < 500 && !intro.isWaiting(); i++) {
                Thread.sleep(10);
            }
            assertTrue("the intro waits on its delay", intro.isWaiting());
            sm.skipBossIntro();
            assertTrue("one press doesn't end the delay", intro.isWaiting());
            sm.skipBossIntro();
            assertEquals(DIRECTION_ANSWER, (int) delay.get(RESPONSE_SECONDS, TimeUnit.SECONDS));
            assertEquals("the rest of the intro's delays pass at once", 1, sm.sendDelay(5000));
        } finally {
            lines.shutdownNow();
        }
    }

    @Test
    public void theSkipStopsTheIntrosTimersOnly() {
        ScheduledFuture<?> before = sm.invokeAfterDelay(INTRO_TIMER_MS, "playSound", "Sound/Etc.img/a", 100);
        sm.showBossIntroSkip();
        ScheduledFuture<?> during = sm.invokeAfterDelay(INTRO_TIMER_MS, "playSound", "Sound/Etc.img/b", 100);
        try {
            sm.skipBossIntro();
            sm.skipBossIntro();
            assertTrue(during.isCancelled());
            assertFalse(before.isCancelled());
        } finally {
            before.cancel(false);
            during.cancel(false);
        }
    }

    @Test
    public void anIntroPlayedToItsEndIsNotFaded() {
        sm.showBossIntroSkip();
        sm.skipBossIntro();
        sent();
        assertFalse(sm.finishBossIntroSkip());
        assertTrue(sent().isEmpty());
    }

    @Test
    public void pressesOutsideTheWindowSendNothing() {
        sm.skipBossIntro();
        assertTrue("no window yet", sent().isEmpty());
        sm.showBossIntroSkip();
        sm.finishBossIntroSkip();
        sent();
        sm.skipBossIntro();
        assertTrue("the intro's scene is over", sent().isEmpty());
    }

    @Test
    public void theWindowEndsWithTheIntrosMap() {
        sm.showBossIntroSkip();
        sm.endSceneOnFieldLeave(SLIME_INTRO);
        sent();
        sm.skipBossIntro();
        assertTrue(sent().isEmpty());
    }

    /** A party member in the intro's map, running the same intro with its own script manager. */
    private static final class Member {
        final Char chr;
        final ScriptManagerImpl sm;
        final ScriptInfo intro;

        Member(int id) {
            chr = spy(MockUtil.createChar());
            chr.setId(id);
            doNothing().when(chr).dispose();
            doNothing().when(chr).write(any(OutPacket.class));
            doReturn(new Field(SLIME_INTRO)).when(chr).getField();
            doReturn(SLIME_INTRO).when(chr).getFieldID();
            sm = new ScriptManagerImpl(chr);
            doReturn(sm).when(chr).getScriptManager();
            intro = new ScriptInfo(ScriptType.Field, null, SLIME_INTRO, "slime_direction1");
            intro.setActive(true);
            sm.getScripts().put(ScriptType.Field, intro);
            sm.setLastActiveScriptType(ScriptType.Field);
            sm.lockInGameUI(true, false, false);
            Mockito.clearInvocations(chr);
        }

        List<OutPacket> sent() {
            ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
            Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
            Mockito.clearInvocations(chr);
            return sent.getAllValues();
        }
    }

    private static Party partyOf(Member... members) {
        Party party = new Party();
        for (Member m : members) {
            party.addPartyMember(m.chr);
        }
        return party;
    }

    @Test
    public void inAPartyOnlyTheLeaderGetsTheWindow() {
        Member leader = new Member(1);
        Member other = new Member(2);
        partyOf(leader, other);
        other.sm.showBossIntroSkip();
        leader.sm.showBossIntroSkip();
        assertSent(leader.sent(), WINDOW_SHOWN);
        List<OutPacket> otherSent = other.sent();
        assertEquals("the member's window, if it opened first, closes", 2, otherSent.size());
        assertBytes(WINDOW_SHOWN, otherSent.get(0));
        assertBytes(WINDOW_CLOSED, otherSent.get(1));
    }

    @Test
    public void theLeadersSkipMovesTheWholeParty() {
        Member leader = new Member(1);
        Member other = new Member(2);
        partyOf(leader, other);
        leader.sm.showBossIntroSkip();
        other.sm.showBossIntroSkip();
        leader.sent();
        other.sent();
        leader.sm.skipBossIntro();
        assertSent(leader.sent(), SCREEN_OVERLAY, WINDOW_ARMED);
        assertTrue("the first press leaves the others' intros playing", other.sent().isEmpty());
        leader.sm.skipBossIntro();
        assertSent(leader.sent(), SKIPPED, TRANSITION, SKIP_DELAY, WINDOW_CLOSED);
        assertSent(other.sent(), SKIPPED, TRANSITION, SKIP_DELAY);
        assertTrue(leader.sm.isSceneSkipping());
        assertTrue(other.sm.isSceneSkipping());
        other.intro.addResponse(DIRECTION_ANSWER);
        assertTrue(other.sm.finishBossIntroSkip());
        assertSent(other.sent(), SKIP_FADE);
    }

    @Test
    public void aMembersPressIsIgnored() {
        Member leader = new Member(1);
        Member other = new Member(2);
        partyOf(leader, other);
        leader.sm.showBossIntroSkip();
        other.sm.showBossIntroSkip();
        leader.sent();
        other.sent();
        other.sm.skipBossIntro();
        other.sm.skipBossIntro();
        assertTrue(other.sent().isEmpty());
        assertTrue(leader.sent().isEmpty());
        assertFalse(other.sm.isSceneSkipping());
        assertFalse(leader.sm.isSceneSkipping());
    }

    @Test
    public void withTheLeaderAwayTheFirstMemberInTheMapSkips() {
        Member leader = new Member(1);
        Member first = new Member(2);
        Member second = new Member(3);
        partyOf(leader, first, second);
        doReturn(160020000).when(leader.chr).getFieldID();
        first.sm.showBossIntroSkip();
        second.sm.showBossIntroSkip();
        assertSent(first.sent(), WINDOW_SHOWN);
        assertTrue(second.sent().isEmpty());
        second.sm.skipBossIntro();
        assertTrue("only the appointed member's press counts", second.sent().isEmpty());
        first.sm.skipBossIntro();
        first.sm.skipBossIntro();
        assertSent(first.sent(), SCREEN_OVERLAY, WINDOW_ARMED, SKIPPED, TRANSITION, SKIP_DELAY, WINDOW_CLOSED);
        assertSent(second.sent(), SKIPPED, TRANSITION, SKIP_DELAY);
        assertFalse("the absent leader's intro is not touched", leader.sm.isSceneSkipping());
    }

    @Test
    public void theWindowPassesOnWhenTheLeaderLeaves() {
        Member leader = new Member(1);
        Member other = new Member(2);
        partyOf(leader, other);
        leader.sm.showBossIntroSkip();
        other.sm.showBossIntroSkip();
        leader.sent();
        other.sent();
        leader.sm.endSceneOnFieldLeave(SLIME_INTRO);
        assertSent(other.sent(), WINDOW_SHOWN);
        other.sm.skipBossIntro();
        other.sm.skipBossIntro();
        assertTrue(other.sm.isSceneSkipping());
    }

    @Test
    public void aPlayerAloneInAPartyStillSkipsOwnIntro() {
        Member leader = new Member(1);
        partyOf(leader);
        leader.sm.showBossIntroSkip();
        assertSent(leader.sent(), WINDOW_SHOWN);
        leader.sm.skipBossIntro();
        leader.sm.skipBossIntro();
        assertTrue(leader.sm.isSceneSkipping());
    }
}
