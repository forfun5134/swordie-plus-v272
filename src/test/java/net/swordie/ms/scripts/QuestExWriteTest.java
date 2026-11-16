package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

/**
 * Quest-ex key writes from scripts against GMS v272 (gms-1112-v272-friend1112c, Quanah World Start): a new record is
 * sent only as quest-ex, with no quest record first, and keys changed together go in one message.
 */
public class QuestExWriteTest {

    private static final int INSPECTOR = 506503;
    private static final int DIMENSIONAL_SKILLS = 506362;
    private static final int MISSION_INTRO = 69196;

    private final List<OutPacket> sent = new ArrayList<>();
    private final Char chr = spy(MockUtil.createChar());
    private final QuestManager qm = new QuestManager(chr);
    private final ScriptManagerImpl sm = new ScriptManagerImpl(chr);
    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    public QuestExWriteTest() {
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        doReturn(qm).when(chr).getQuestManager();
        QuestInfo missionIntro = new QuestInfo();
        missionIntro.setQuestID(MISSION_INTRO);
        questData.when(() -> QuestData.getQuestInfoById(anyInt()))
                .thenAnswer(call -> call.<Integer>getArgument(0) == MISSION_INTRO ? missionIntro : null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void restore() {
        questData.close();
    }

    /** 21:51:31.406 -> 21:56:07.417 and .450: the Inspector's exp and level in one message, then the skill point. */
    @Test
    public void keysChangedTogetherGoInOneMessage() {
        qm.getOrCreateExRecord(INSPECTOR).setQrValue("exp=4064;level=1;life=2");
        Map<String, String> values = new LinkedHashMap<>();
        values.put("exp", "0");
        values.put("level", "5");
        sm.setQuestEx(INSPECTOR, values);
        sm.setQuestEx(DIMENSIONAL_SKILLS, "sp", "1");
        assertEquals(2, sent.size());
        assertEquals("exp=0;level=5;life=2", sorted(qm.getQuestById(INSPECTOR).getQRValue()));
        assertBytes("B500 0D FAB90700 0400 73703D31", sent.get(1));
    }

    /** 21:56:07.450: a record with no Quest.wz quest is sent only as quest-ex, never as a started quest. */
    @Test
    public void aRecordThatIsNoQuestGetsNoQuestRecord() {
        sm.setQuestEx(DIMENSIONAL_SKILLS, "sp", "1");
        assertEquals(1, sent.size());
        assertBytes("B500 0D FAB90700 0400 73703D31", sent.get(0));
    }

    /** 21:50:32.057 (exp=72, then exp=144): a key write keeps the record's other keys, also as read from the database. */
    @Test
    public void aKeyWriteKeepsTheOtherKeys() {
        qm.getOrCreateExRecord(INSPECTOR).setQrValue("exp=72;level=1;life=2");
        sm.setQuestEx(INSPECTOR, "exp", "144");
        assertEquals(1, sent.size());
        assertEquals("exp=144;level=1;life=2", sorted(qm.getQuestById(INSPECTOR).getQRValue()));
    }

    /** 21:56:10.121 and 21:56:11.676: a Quest.wz quest not started yet gets only its keys, no quest record either. */
    @Test
    public void aQuestNotStartedGetsOnlyItsKeys() {
        sm.setQuestEx(MISSION_INTRO, "reward", "1");
        sm.setQuestEx(MISSION_INTRO, "chk", "0");
        assertEquals(2, sent.size());
        assertBytes("B500 0D 4C0E0100 0800 7265776172643D31", sent.get(0));
        assertEquals("chk=0;reward=1", sorted(qm.getQuestById(MISSION_INTRO).getQRValue()));
        assertEquals(QuestStatus.NotStarted, qm.getQuestById(MISSION_INTRO).getStatus());
    }

    private static String sorted(String value) {
        List<String> pairs = new ArrayList<>(List.of(value.split(";")));
        pairs.sort(null);
        return String.join(";", pairs);
    }
}
