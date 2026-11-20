package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/**
 * The Grandis weekly bosses' waiting rooms hold the GMS v272 fight clock themselves, 1200 s, so the fight gets it even
 * before the weekly cap: 272 End Bosses CLOCK 02 B0040000 after the fight SET_FIELD at 18:36:10.455 (First Adversary
 * Easy), 18:38:50.883 (Kaling Easy), 18:40:11.434 (Malefic Star Normal), 18:43:52.141 (Limbo Normal), 18:48:05.348
 * (Baldrix Normal); the v272 patch notes set every weekly and monthly boss to 20 minutes.
 */
public class GrandisBossFightClockTest {

    private static final String GMS_FIGHT_CLOCK = "3D03 02 B0040000";
    /** waiting room, fight map (GMS v272, 272 End Bosses) */
    private static final int[][] LOGGED = {
            {410031500, 410020000},
            {410030700, 410008000},
            {410031900, 410025000},
            {410031100, 410009000},
            {410031300, 410014000},
    };
    /** Chosen Seren, Kaling, First Adversary, Limbo, Baldrix and Malefic Star waiting rooms, every difficulty */
    private static final int[] GRANDIS_ROOMS = {410030000, 410030100, 410030200, 410030700, 410030800, 410030900,
            410031000, 410031500, 410031600, 410031700, 410031800, 410031100, 410031200, 410031300, 410031400,
            410031900, 410032000};

    private Instance instance;

    @After
    public void stopTimer() {
        if (instance != null) {
            EventManager.stopTimer(instance.getWarpOutTimer());
        }
    }

    @Test
    public void theRoomsClockIsTheGmsFightClockWithoutTheWeeklyCap() {
        for (int[] logged : LOGGED) {
            Char chr = elsewhere();
            instance = new Instance(chr);
            instance.setEnterFieldId(logged[0]);
            instance.getChars().add(chr);
            instance.moveToFight(logged[0], logged[1], ScriptManagerImpl.waitingRoomFightClock(logged[0], false));
            List<OutPacket> sent = sent(chr);
            assertEquals("room " + logged[0], 1, sent.size());
            assertBytes(GMS_FIGHT_CLOCK, sent.get(0));
            EventManager.stopTimer(instance.getWarpOutTimer());
        }
    }

    @Test
    public void everyGrandisRoomRunsTwentyMinutes() {
        for (int room : GRANDIS_ROOMS) {
            assertEquals("room " + room, BossCooldown.Limit.WEEKLY_FIGHT_SECONDS,
                    ScriptManagerImpl.waitingRoomFightClock(room, false));
            assertEquals("room " + room, BossCooldown.Limit.WEEKLY_FIGHT_SECONDS,
                    ScriptManagerImpl.waitingRoomFightClock(room, true));
        }
    }

    /** A member outside the waiting room: moveToFight sends it only the new clock. */
    private static Char elsewhere() {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getAccount()).thenReturn(Mockito.mock(Account.class));
        Mockito.when(chr.getId()).thenReturn(1);
        Mockito.doCallRealMethod().when(chr).sendInstanceClock(Mockito.any());
        return chr;
    }

    private static List<OutPacket> sent(Char chr) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
        return sent.getAllValues();
    }
}
