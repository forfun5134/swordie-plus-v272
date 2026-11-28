package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;

/** The Demon job path record (23206) the Mastema portals and the 3rd job advance set: "1" Demon Slayer, "2" Demon Avenger. */
public class DemonJobPathTest {

    private static final int DEMON_PATH_RECORD = 23206;

    private final List<OutPacket> sent = new ArrayList<>();
    private final Char chr = spy(MockUtil.createChar());
    private final QuestManager qm = new QuestManager(chr);
    private final ScriptManagerImpl sm = new ScriptManagerImpl(chr);
    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    public DemonJobPathTest() {
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        doReturn(qm).when(chr).getQuestManager();
        QuestInfo path = new QuestInfo();
        path.setQuestID(DEMON_PATH_RECORD);
        questData.when(() -> QuestData.getQuestInfoById(anyInt()))
                .thenAnswer(call -> call.<Integer>getArgument(0) == DEMON_PATH_RECORD ? path : null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void restore() {
        questData.close();
    }

    private String pathOf(int job) {
        chr.getAvatarData().getCharacterStat().setJob(job);
        sm.setDemonJobPath();
        return qm.getQuestById(DEMON_PATH_RECORD).getQRValue();
    }

    @Test
    public void aDemonSlayerGetsPathOne() {
        assertEquals("1", pathOf(3100));
        assertEquals("1", pathOf(3112));
    }

    @Test
    public void aDemonAvengerGetsPathTwo() {
        assertEquals("2", pathOf(3101));
        assertEquals("2", pathOf(3122));
    }

    @Test
    public void thePathIsSetNotAppended() {
        pathOf(3110);
        assertEquals("2", pathOf(3120));
    }
}
