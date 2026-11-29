package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

/**
 * [Destiny Weapon] Battle of the Abyss (35881) is handed in to the Chouxian hidden in Npc.wz (3006347, shown by record
 * 38416 key 47 = h1), who stands where the Shangri-La Chouxian (3006187, hidden by key 87 = h0) does.
 */
public class QuestNpcVisibilityCoverTest {

    private static final int BATTLE_OF_THE_ABYSS = 35881;
    private static final int QUEST_CHOUXIAN = 3006347;
    private static final int TOWN_CHOUXIAN = 3006187;
    private static final int RECORD = 38416;
    private static final int FOUR_SEASONS_PAVILION = 410007025;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private Char chr;
    private QuestManager qm;

    @Before
    public void chouxiansInTheMap() {
        QuestInfo abyss = new QuestInfo();
        abyss.setQuestID(BATTLE_OF_THE_ABYSS);
        abyss.setEndNpc(QUEST_CHOUXIAN);
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.getQuestInfoById(BATTLE_OF_THE_ABYSS)).thenReturn(abyss);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
        Field field = new Field(FOUR_SEASONS_PAVILION);
        field.addLife(new Npc(TOWN_CHOUXIAN));
        field.addLife(new Npc(QUEST_CHOUXIAN));
        chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.setField(field);
        qm = new QuestManager(chr);
        chr.setQuestManager(qm);
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private String key(String key) {
        Quest record = qm.getQuestById(RECORD);
        return record == null ? null : record.getProperty(key);
    }

    @Test
    public void theQuestChouxianTakesTheTownOnesPlace() {
        qm.addRecord(new Quest(BATTLE_OF_THE_ABYSS, QuestStatus.Started));

        QuestNpcVisibility.refresh(chr);

        assertEquals("h1", key("47"));
        assertEquals("h0", key("87"));
    }

    @Test
    public void theTownChouxianComesBackOnceTheQuestIsDone() {
        Quest abyss = new Quest(BATTLE_OF_THE_ABYSS, QuestStatus.Started);
        qm.addRecord(abyss);
        QuestNpcVisibility.refresh(chr);

        abyss.setStatus(QuestStatus.Completed);
        QuestNpcVisibility.refresh(chr);

        assertEquals("h0", key("47"));
        assertEquals("h1", key("87"));
    }

    @Test
    public void aTownChouxianHiddenWithoutTheQuestIsShownAgain() {
        Quest record = new Quest(RECORD, QuestStatus.Started);
        record.setProperty("47", "h1");
        record.setProperty("87", "h0");
        qm.addRecord(record);

        QuestNpcVisibility.refresh(chr);

        assertEquals("h0", key("47"));
        assertEquals("h1", key("87"));
    }

    @Test
    public void theTownChouxianStaysWithoutTheQuest() {
        QuestNpcVisibility.refresh(chr);

        assertNull(key("47"));
        assertNull(key("87"));
    }
}
