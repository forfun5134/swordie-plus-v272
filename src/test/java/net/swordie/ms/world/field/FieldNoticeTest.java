package net.swordie.ms.world.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.boss.lucid.LucidHardPhase3;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** A notice to a whole map: each character on it gets one system notice chat line. */
public class FieldNoticeTest {

    private static Char recording(List<String> sent) {
        Char chr = Mockito.mock(Char.class, Mockito.CALLS_REAL_METHODS);
        Mockito.doReturn(false).when(chr).isDebugMode();
        Mockito.doAnswer(a -> sent.add(Arrays.toString(((OutPacket) a.getArgument(0)).getData())))
                .when(chr).write(Mockito.any(OutPacket.class));
        return chr;
    }

    private static String notice(String msg) {
        return Arrays.toString(UserLocal.chatMsg(ChatType.SystemNotice, msg).getData());
    }

    @Test
    public void lucidsLastDreamIsAnnouncedToEveryoneOnTheMap() {
        Field field = new Field(450004450) {
            @Override
            public Mob spawnMob(int id, int x, int y, boolean respawnable, long hp) {
                return null;
            }
        };
        List<String> first = new ArrayList<>();
        List<String> second = new ArrayList<>();
        field.getChars().add(recording(first));
        field.getChars().add(recording(second));
        LucidHardPhase3.start(field);
        String expected = notice("Lucid sinks into her last dream! Defeat her within "
                + BossConstants.LUCID_HARD_PHASE_3_TIME + " seconds!");
        assertEquals(List.of(expected), first);
        assertEquals(List.of(expected), second);
    }
}
