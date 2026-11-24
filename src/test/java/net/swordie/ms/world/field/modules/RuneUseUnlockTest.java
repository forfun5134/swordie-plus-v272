package net.swordie.ms.world.field.modules;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.RuneType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** GMS v272 answers a used rune's RUNE_STONE_SKILL_ACK with an empty STAT_CHANGED that releases the client's lock. */
public class RuneUseUnlockTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int[] RECORDS = {QuestConstants.RUNE_COUNT, QuestConstants.RUNE_STATE};

    @Before
    public void knowTheRecords() {
        for (int id : RECORDS) {
            QuestInfo qi = new QuestInfo();
            qi.setQuestID(id);
            QuestData.getBaseQuests().put(id, qi);
        }
    }

    @After
    public void forgetTheRecords() {
        for (int id : RECORDS) {
            QuestData.getBaseQuests().remove(id);
        }
    }

    @Test
    public void theSkillAckIsFollowedByTheUnlock() {
        List<OutPacket> sent = new ArrayList<>();
        Field field = new Field(100000000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
            }
        };
        Char chr = new Char() {
            @Override
            public Field getField() {
                return field;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(101);
        for (int id : RECORDS) {
            chr.getQuestManager().setHiddenRecord(id, "");
        }
        RuneStone rune = new RuneStone();
        rune.setEventType(RuneStone.EventType.None);
        rune.setRuneType(RuneType.Purification);
        rune.setPosition(new Position(268, -877));
        field.setRuneStone(rune);

        RuneStoneFieldModule.useRuneStone(chr, field, rune);

        int ack = -1;
        for (int i = 0; i < sent.size(); i++) {
            if (sent.get(i).getHeader() == OutHeader.RUNE_STONE_SKILL_ACK.getValue()) {
                ack = i;
            }
        }
        assertTrue("no RUNE_STONE_SKILL_ACK", ack >= 0 && ack + 1 < sent.size());
        // gms-1111-v272-1111-night 2234 Channel 1 23:01:53.086: SKILL_ACK 05 00000000, then STAT_CHANGED 01 00 01 ...
        assertBytes("6B050500000000", sent.get(ack));
        assertBytes("A40001000100000000000000000000", sent.get(ack + 1));
        assertEquals(OutHeader.STAT_CHANGED.getValue(), sent.get(ack + 1).getHeader());
    }

    @Test
    public void theUseEndReleasesTheLockOnlyForThePotion() {
        // gms-1112-v272-friend1112b lethe 6 20:34:50.792 after a rune: 01 00; a Rune of Might's potion: 01 01
        assertBytes("26060100", FieldPacket.runeStoneUseEnd(false));
        assertBytes("26060101", FieldPacket.runeStoneUseEnd(true));
    }
}
