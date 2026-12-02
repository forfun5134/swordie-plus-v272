package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.QuestConstants;
import org.junit.Assert;
import org.junit.Test;

import java.time.LocalDate;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A number key after Ring of Samsara keeps the pick in quest-ex 66948; the pick changes once a day (00:00 UTC). */
public class RingOfSamsaraPickTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 2);

    private static Char chr(String record) {
        Char chr = mock(Char.class);
        QuestManager qm = new QuestManager(chr);
        when(chr.getQuestManager()).thenReturn(qm);
        if (record != null) {
            qm.getOrCreateExRecord(QuestConstants.POWER_OF_DESTINY_PICK).setQrValue(record);
        }
        return chr;
    }

    @Test
    public void aFirstPickIsKeptWithTodaysDate() {
        Assert.assertEquals("date=20261202;id=400001095",
                Job.powerOfDestinyPickRecord(chr(null), Job.POWER_OF_DESTINY_BOON, DAY));
    }

    @Test
    public void anOldPickCanBeChanged() {
        Assert.assertEquals("date=20261202;id=400001094",
                Job.powerOfDestinyPickRecord(chr("date=20250417;id=400001093"), Job.POWER_OF_DESTINY_PERCEIVE, DAY));
    }

    @Test
    public void todaysPickStaysUntilTheReset() {
        Assert.assertNull(Job.powerOfDestinyPickRecord(chr("date=20261202;id=400001093"), Job.POWER_OF_DESTINY_JOURNEY, DAY));
    }

    @Test
    public void onlyThePowerOfDestinyEffectsArePicks() {
        Assert.assertNull(Job.powerOfDestinyPickRecord(chr(null), Job.POWER_OF_DESTINY, DAY));
    }
}
