package net.swordie.ms.handlers.user;

import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A failed or cancelled rune's end notice unlocks the client with EXCL_REQUEST; a used one ends with RUNE_STONE_USE_END. */
public class RuneEndNoticeUnlockTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int[] RECORDS = {QuestConstants.RUNE_COUNT, QuestConstants.RUNE_STATE};
    private static final int[] ARROWS = {0, 1, 2, 3};

    private final List<OutPacket> sent = new ArrayList<>();
    private Char chr;

    @Before
    public void setUp() {
        for (int id : RECORDS) {
            QuestInfo qi = new QuestInfo();
            qi.setQuestID(id);
            QuestData.getBaseQuests().put(id, qi);
        }
        Field field = new Field(100000000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
            }
        };
        OffenseManager offenseManager = new OffenseManager(false);
        chr = new Char() {
            @Override
            public Field getField() {
                return field;
            }

            @Override
            public OffenseManager getOffenseManager() {
                return offenseManager;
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
    }

    @After
    public void tearDown() {
        for (int id : RECORDS) {
            QuestData.getBaseQuests().remove(id);
        }
    }

    private void endNotice(boolean started, boolean success) {
        if (started) {
            chr.getOffenseManager().setRandArrows(ARROWS);
        }
        UserHandler.handleRuneStoneEndNotice(chr, new InPacket(new byte[]{(byte) (success ? 1 : 0)}));
    }

    private boolean sent(OutHeader header) {
        return sent.stream().anyMatch(p -> p.getHeader() == header.getValue());
    }

    @Test
    public void aFailedRuneUnlocksTheClient() {
        endNotice(true, false);
        assertTrue(sent(OutHeader.EXCL_REQUEST));
        assertFalse(sent(OutHeader.RUNE_STONE_USE_END));
    }

    @Test
    public void anEndNoticeWithoutArrowsUnlocksTheClient() {
        endNotice(false, true);
        assertEquals(1, sent.size());
        assertTrue(sent(OutHeader.EXCL_REQUEST));
    }
}
