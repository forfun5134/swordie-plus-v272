package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** CHARACTER_CREATE_TIME: the creation FILETIME on the client's clock, to the minute. */
public class CharacterCreateTimeGoldenTest {

    @After
    public void restoreClock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    @Test
    public void createTimeOnAUtcClock() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
        FileTime created = FileTime.fromEpochMillis(Instant.parse("2026-10-14T00:58:00Z").toEpochMilli());
        assertBytes("F701" + "005CE30E775BDD01", WvsContext.characterCreateTime(created));
    }

    @Test
    public void aNewCharacterGetsItsCreationTimeToTheMinute() {
        long before = System.currentTimeMillis();
        FileTime created = new CharacterStat("Tester", 0).getCreatedTime();
        Assert.assertNotNull(created);
        Assert.assertEquals(0, created.toMillis() % 60_000L);
        Assert.assertTrue(created.toMillis() > before - 60_000L && created.toMillis() <= before + 60_000L);
    }
}
