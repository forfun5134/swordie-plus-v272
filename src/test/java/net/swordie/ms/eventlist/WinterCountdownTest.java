package net.swordie.ms.eventlist;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.eventlist.EventList;
import net.swordie.ms.scripts.ScriptManagerImpl;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Winter Countdown's switch: every entry point does nothing unless its Event List entry is enabled, the character's
 * world has it on and is inside its dates, and the character has the level. No database is reached: the account
 * store is a mock that must stay untouched.
 */
public class WinterCountdownTest {
    private static final int ON_WORLD = 1, OFF_WORLD = 17;
    private static final ZoneId ZONE = ZoneId.systemDefault();
    private static final int[] BUTTONS = {WinterCountdown.BUTTON_HELP, WinterCountdown.BUTTON_PARTICIPATE,
            WinterCountdown.BUTTON_PASS, WinterCountdown.BUTTON_COUNTDOWN_GIFT, WinterCountdown.BUTTON_COUNTDOWN_ALL,
            WinterCountdown.BUTTON_WINTER_GIFT, WinterCountdown.BUTTON_WINTER_ALL, WinterCountdown.BUTTON_COLLECT,
            WinterCountdown.BUTTON_COUPON_3X, WinterCountdown.BUTTON_COUPON_4X, WinterCountdown.BUTTON_SPECIAL_GIFT};

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private WinterAccounts accounts;
    private WinterCountdown.Display display;

    @Before
    public void worlds() throws Exception {
        FeatureOverrides.setWorld(ON_WORLD, Map.of());
        FeatureOverrides.setWorld(OFF_WORLD, Map.of(Feature.WINTER_COUNTDOWN, false));
        accounts = mock(WinterAccounts.class);
        display = mock(WinterCountdown.Display.class);
        at(LocalDateTime.of(2026, 10, 20, 12, 0));
    }

    @After
    public void forget() {
        WinterCountdown.use(null);
        FeatureOverrides.clear();
    }

    private void at(LocalDateTime now) {
        WinterCountdown.use(new WinterCountdown.Hooks(Clock.fixed(now.atZone(ZONE).toInstant(), ZONE), accounts,
                mock(WinterCountdown.Giver.class), display));
    }

    private static Char character(int world, int level) {
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) level);
        when(chr.getAccount()).thenReturn(new Account(4242, world));
        return chr;
    }

    /** Opens the window, presses every button, starts every dialog and kills a monster: none of it does anything. */
    private void assertNothingHappens(Char chr) {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Mob mob = mock(Mob.class, RETURNS_DEEP_STUBS);

        assertFalse(WinterCountdown.running(chr));
        WinterCountdown.open(chr);
        for (int button : BUTTONS) {
            WinterCountdown.onButton(chr, WinterCountdown.WINDOW, button);
        }
        for (int button : new int[]{WinterCountdown.JOIN, WinterCountdown.BUTTON_HELP,
                WinterCountdown.BUTTON_PARTICIPATE, WinterCountdown.BUTTON_PASS}) {
            WinterCountdown.talk(sm, chr, button);
        }
        WinterCountdown.onMobKilled(chr, mob);
        WinterCountdown.onEnter(chr);

        verify(chr, atLeastOnce()).getAccount(); // every entry point reached the switch
        verify(mob, never()).isBoss();
        verify(chr, never()).write(any());
        verify(chr, never()).getScriptManager();
        verify(chr, never()).getQuestManager();
        verify(chr, never()).getUser();
        verifyNoInteractions(sm, accounts, display);
    }

    @Test
    public void offInOneWorldAndOnInAnother() {
        assertNothingHappens(character(OFF_WORLD, 200));
        assertNull("not listed where it is off", WinterCountdown.listEntry(character(OFF_WORLD, 200)));
        assertTrue(WinterCountdown.running(character(ON_WORLD, 200)));
        EventList.Entry listed = WinterCountdown.listEntry(character(ON_WORLD, 200));
        assertNotNull(listed);
        assertEquals("the world's dates", "202610070000", listed.start());
        assertEquals("202611242359", listed.end());
    }

    @Test
    public void outsideTheWorldsDatesNothingHappens() {
        FeatureOverrides.setWorld(ON_WORLD, Map.of(Feature.WINTER_START, 20271201, Feature.WINTER_DDAY, 20271215,
                Feature.WINTER_END, 20271231));
        assertNothingHappens(character(ON_WORLD, 200));
        at(LocalDateTime.of(2027, 12, 2, 0, 0));
        assertTrue("its own dates open it", WinterCountdown.running(character(ON_WORLD, 200)));
        at(LocalDateTime.of(2028, 1, 1, 0, 0));
        assertNothingHappens(character(ON_WORLD, 200));
    }

    @Test
    public void aWindowOtherThanTheCountdownsIsNotItsButton() {
        Char chr = character(ON_WORLD, 200);
        for (int button : BUTTONS) {
            WinterCountdown.onButton(chr, WinterCountdown.WINDOW + 1, button);
        }
        verify(chr, never()).getScriptManager();
        verify(chr, never()).write(any());
        verifyNoInteractions(accounts, display);
    }

    @Test
    public void theEntryIsV272sCountdownRowAndTheWorldsDatesReplaceItsOwn() {
        EventList.Entry own = WinterCountdown.entry();
        assertNotNull(own);
        assertEquals(WinterCountdown.WINDOW, own.ui());
        assertEquals(WinterCountdown.MIN_LEVEL, WinterCountdown.minLevel());
        FeatureOverrides.setWorld(ON_WORLD, Map.of(Feature.WINTER_START, 20261001, Feature.WINTER_DDAY, 20261110,
                Feature.WINTER_END, 20261130));
        EventList.Entry listed = WinterCountdown.listEntry(character(ON_WORLD, 200));
        assertEquals("202610010000", listed.start());
        assertEquals("202611302359", listed.end());
        assertEquals("Until 11/30/2026 (Mon) 11:59 PM", listed.period());
        assertEquals(own.title(), listed.title());
    }

    @Test
    public void theStateForEventsListFollowsTheWorld() {
        assertEquals("ON", WinterCountdown.state(character(ON_WORLD, 200)));
        assertEquals("OFF", WinterCountdown.state(character(OFF_WORLD, 200)));
        at(LocalDateTime.of(2026, 10, 1, 12, 0));
        assertEquals("SET", WinterCountdown.state(character(ON_WORLD, 200)));
        at(LocalDateTime.of(2026, 11, 25, 0, 0));
        assertEquals("ENDED", WinterCountdown.state(character(ON_WORLD, 200)));
    }

    @Test
    public void belowTheLevelNothingHappens() {
        assertNothingHappens(character(ON_WORLD, WinterCountdown.MIN_LEVEL - 1));
        assertTrue(WinterCountdown.running(character(ON_WORLD, WinterCountdown.MIN_LEVEL)));
    }

    @Test
    public void withoutAnAccountNothingHappens() {
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) 200);
        assertFalse(WinterCountdown.running(chr));
        assertFalse(WinterCountdown.running(null));
    }
}
