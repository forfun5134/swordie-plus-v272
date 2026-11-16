package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class QuestNavigationTargetTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    @Before
    public void knowTheRecord() {
        QuestInfo qi = new QuestInfo();
        qi.setQuestID(QuestConstants.QUEST_NAVIGATION);
        QuestData.getBaseQuests().put(QuestConstants.QUEST_NAVIGATION, qi);
    }

    @After
    public void forgetTheRecord() {
        QuestData.getBaseQuests().remove(QuestConstants.QUEST_NAVIGATION);
    }

    private String record(Char chr) {
        return chr.getQuestManager().getQuestById(QuestConstants.QUEST_NAVIGATION).getQRValue();
    }

    @Test
    public void theFirstTargetIsRecordedAsSent() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(QuestConstants.QUEST_NAVIGATION, "");

        ClientRecordHandler.navigateTo(chr, 261000010, 3302);

        assertEquals("targetMapID=261000010;questID=3302", record(chr));
    }

    @Test
    public void aTargetInAnotherMapReplacesTheRecordedOne() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(QuestConstants.QUEST_NAVIGATION, "");
        ClientRecordHandler.navigateTo(chr, 261000010, 3302);

        ClientRecordHandler.navigateTo(chr, 261000020, 3304);

        assertEquals("targetMapID=261000020;questID=3304", record(chr));
    }

    /** The quest-ex values the character was sent for the navigation record. */
    private static List<String> sent(List<byte[]> packets) {
        List<String> values = new ArrayList<>();
        for (byte[] p : packets) {
            InPacket in = new InPacket(p);
            in.decodeShort();
            in.decodeByte();
            if (in.decodeInt() == QuestConstants.QUEST_NAVIGATION) {
                values.add(in.decodeString());
            }
        }
        return values;
    }

    private static Char recording(List<byte[]> packets) {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                packets.add(outPacket.getData());
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().setHiddenRecord(QuestConstants.QUEST_NAVIGATION, "");
        return chr;
    }

    @Test
    public void gmsSequences() {
        List<byte[]> packets = new ArrayList<>();
        Char chr = recording(packets);

        // gms-1111-v272-1111-night 2229 Channel 1 22:33:01.111: no quest recorded yet, the map goes out alone first
        ClientRecordHandler.navigateTo(chr, 301080002, 37215);
        assertEquals(List.of("targetMapID=301080002", "targetMapID=301080002;questID=37215"), sent(packets));

        // 22:33:11.252: the recorded target again, no answer
        packets.clear();
        ClientRecordHandler.navigateTo(chr, 301080002, 37215);
        assertEquals(List.of(), sent(packets));

        // 2234 Channel 1 22:37:14.373: only the map changed, one record
        packets.clear();
        ClientRecordHandler.navigateTo(chr, 100010000, 37215);
        assertEquals(List.of("targetMapID=100010000;questID=37215"), sent(packets));

        // 22:41:08.499 style: only the quest changed, one record
        packets.clear();
        ClientRecordHandler.navigateTo(chr, 100010000, 37217);
        assertEquals(List.of("targetMapID=100010000;questID=37217"), sent(packets));

        // 22:41:22.321: both changed, the recorded quest with the new map first
        packets.clear();
        ClientRecordHandler.navigateTo(chr, 100000201, 37218);
        assertEquals(List.of("targetMapID=100000201;questID=37217", "targetMapID=100000201;questID=37218"), sent(packets));

        // 2356 Channel 1 00:04:25.181 and 00:07:19.596: quest 0 is recorded and carried like any other
        packets.clear();
        ClientRecordHandler.navigateTo(chr, 310000000, 0);
        ClientRecordHandler.navigateTo(chr, 240090300, 31335);
        assertEquals(List.of("targetMapID=310000000;questID=37218", "targetMapID=310000000;questID=0",
                "targetMapID=240090300;questID=0", "targetMapID=240090300;questID=31335"), sent(packets));
    }
}
