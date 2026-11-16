package net.swordie.ms.client.character;

import net.swordie.ms.util.FileTime;
import org.junit.Test;

import java.time.LocalDateTime;

import static org.junit.Assert.*;

/** Fame once a day: a character that never gave fame can give it, and the day's wait applies only after giving. */
public class CharacterStatFameTest {

    @Test
    public void aNewCharacterCanGiveFame() {
        assertTrue(new CharacterStat(true).canGiveFame());
    }

    @Test
    public void theNeverSetTimeOfOlderSavesStillAllowsFame() {
        var cs = new CharacterStat(true);
        cs.setNextAvailableFameTime(FileTime.fromType(FileTime.Type.MAX_TIME));
        assertTrue(cs.canGiveFame());
    }

    @Test
    public void fameWaitsUntilTheNextAvailableTime() {
        var cs = new CharacterStat(true);
        cs.setNextAvailableFameTime(FileTime.fromDate(LocalDateTime.now().plusHours(24)));
        assertFalse(cs.canGiveFame());
        cs.setNextAvailableFameTime(FileTime.fromDate(LocalDateTime.now().minusMinutes(1)));
        assertTrue(cs.canGiveFame());
    }
}
