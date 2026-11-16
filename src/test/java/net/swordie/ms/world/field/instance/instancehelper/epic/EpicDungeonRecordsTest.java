package net.swordie.ms.world.field.instance.instancehelper.epic;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.enums.MessageType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/** The client starts its NX records over at every channel entry, and Selazar's window reads the cleared stages there. */
public class EpicDungeonRecordsTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static List<String> nxRecords(List<Packet> sent) {
        List<String> result = new ArrayList<>();
        for (Packet packet : sent) {
            var in = new InPacket(packet.getData());
            if (in.decodeShort() != OutHeader.MESSAGE.getValue()
                    || in.decodeByte() != MessageType.NX_RECORD_MESSAGE.getVal()) {
                continue;
            }
            int key = in.decodeInt();
            result.add(key + ":" + in.decodeString());
        }
        return result;
    }

    @Test
    public void everyEntrySendsTheRecordsOfDungeonsClearedThisWeek() {
        GameDataAssume.wz();
        Char chr = WorldTestUtil.player(WorldType.Normal);
        List<Packet> sent = new ArrayList<>();
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
        EpicDungeon.setClearedStages(chr, EpicDungeon.Dungeon.HIGH_MOUNTAIN, 3);
        List<String> afterClear = nxRecords(sent);
        sent.clear();

        EpicDungeon.sendRecords(chr);

        assertEquals(1, afterClear.size());
        assertTrue(afterClear.get(0).startsWith(EpicDungeon.HM_NX_RECORD + ":clearStage=3;"));
        assertEquals(afterClear, nxRecords(sent));
    }
}
