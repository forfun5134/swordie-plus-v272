package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Shapeshift steps through three looks in QuestEx 7786, as GMS does for three casts in a row: fl=1;sw=1, fl=2;sw=0,
 * fl=0;sw=1, each with the fl record, the sw record and HO_YOUNG_SHAPESHIFT_RESULT carrying sw.
 */
public class RenShapeshiftTest {

    private List<OutPacket> sent;
    private Char chr;
    private Ren ren;

    @Before
    public void aRen() {
        sent = new ArrayList<>();
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(QuestConstants.HO_YOUNG_SHAPESHIFT_QUEST_ID, new Quest(QuestConstants.HO_YOUNG_SHAPESHIFT_QUEST_ID, QuestStatus.Started));
        chr.setField(new Field(100000000));
        ren = new Ren(chr);
    }

    @Test
    public void threeCastsGoThroughTheThreeLooksAndBack() {
        int[][] flAndSw = {{1, 1}, {2, 0}, {0, 1}};
        for (int[] expected : flAndSw) {
            sent.clear();
            ren.shapeshift();
            Quest q = chr.getQuestManager().getQuestById(QuestConstants.HO_YOUNG_SHAPESHIFT_QUEST_ID);
            Assert.assertEquals(expected[0], q.getIntProperty("fl"));
            Assert.assertEquals(expected[1], q.getIntProperty("sw"));
            Assert.assertEquals(2, sent.stream().filter(p -> p.getHeader() == OutHeader.MESSAGE.getValue()).count());
        }
    }
}
