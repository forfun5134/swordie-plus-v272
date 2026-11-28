package net.swordie.ms.world.eventlist;

import net.swordie.ms.client.character.BurningGifts;
import net.swordie.ms.client.character.Char;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

/** In 1176 (int 0, int 2, int 1, byte 1) reaches RunEntries before v272's own click. */
public class RunEntriesClickTest {

    @Test
    public void clickReachesRunEntries() {
        Char chr = mock(Char.class);
        try (var runs = mockStatic(RunEntries.class); var gifts = mockStatic(BurningGifts.class)) {
            runs.when(() -> RunEntries.onClick(chr, 2, 1, true)).thenReturn(true);
            EventListClicks.onEntry(chr, 2, 1, true);
            runs.verify(() -> RunEntries.onClick(chr, 2, 1, true), times(1));
            gifts.verify(() -> BurningGifts.onEventListEntry(chr), never());
        }
    }

    @Test
    public void anUnansweredClickFallsBackToV272() {
        Char chr = mock(Char.class);
        try (var runs = mockStatic(RunEntries.class); var gifts = mockStatic(BurningGifts.class)) {
            runs.when(() -> RunEntries.onClick(chr, 2, 1, true)).thenReturn(false);
            EventListClicks.onEntry(chr, 2, 1, true);
            gifts.verify(() -> BurningGifts.onEventListEntry(chr), times(1));
        }
    }
}
