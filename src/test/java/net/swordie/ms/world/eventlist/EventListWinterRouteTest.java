package net.swordie.ms.world.eventlist;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.eventlist.WinterCountdown;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** The Winter Countdown row's click and its Participate open the window through the event's own gate. */
public class EventListWinterRouteTest {

    private static final int CATEGORY = 3, ENTRY = 7;

    private void click(boolean participate) {
        Char chr = mock(Char.class);
        try (var winter = mockStatic(WinterCountdown.class)) {
            EventListClicks.onEntry(chr, CATEGORY, ENTRY, participate);
            winter.verify(() -> WinterCountdown.open(chr), times(1));
        }
        verify(chr, never()).write(any(OutPacket.class));
    }

    @Test
    public void theRowReachesWinterCountdownOpen() {
        click(false);
    }

    @Test
    public void participateReachesWinterCountdownOpen() {
        click(true);
    }
}
