package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.orm.dao.QuestManagerDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Right-clicking Dual Combat sends the command-lock request with its id; the client keeps Forward Tag's state in
 * quest-ex 21770 under z1 (Burst Step and Burst Leap share z0).
 */
public class ZeroCommandLockTest {

    private static final short ZERO_JOB = (short) JobConstants.JobEnum.ZERO_4.getJobId();

    @Rule public StandInDatabase database = new StandInDatabase();

    private MockedStatic<QuestData> questData;
    private Char chr;
    private QuestManager qm;

    @Before
    public void setUp() {
        database.keepTables("questmanagers", "quests");
        questData = mockStatic(QuestData.class);
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
        chr = mock(Char.class);
        qm = new QuestManager();
        qm.setChr(chr);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getJob()).thenReturn(ZERO_JOB);
        ScriptManagerImpl scripts = mock(ScriptManagerImpl.class);
        when(scripts.getChr()).thenReturn(chr);
        doCallRealMethod().when(scripts).createQuestWithQRValue(anyInt(), anyString());
        doCallRealMethod().when(scripts).createQuestWithQRValue(any(Char.class), anyInt(), anyString(), anyBoolean());
        doCallRealMethod().when(scripts).updateQRValue(anyInt(), anyBoolean());
        when(chr.getScriptManager()).thenReturn(scripts);
    }

    @After
    public void restore() {
        questData.close();
    }

    private static InPacket rightClick(int skillId) {
        return new InPacket(ByteBuffer.allocate(Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).putInt(skillId).array());
    }

    private List<OutPacket> written(int count) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, times(count)).write(sent.capture());
        return sent.getAllValues();
    }

    @Test
    public void dualCombatTurnsForwardTagOnAndOff() {
        JobSkillHandler.handleSkillCommandLockAran(chr, rightClick(Zero.DUAL_COMBAT_2));
        JobSkillHandler.handleSkillCommandLockAran(chr, rightClick(Zero.DUAL_COMBAT_2));

        List<OutPacket> sent = written(2);
        assertBytes("B500 0D 0A550000 0400 7A313D31", sent.get(0));
        assertBytes("B500 0D 0A550000 0400 7A313D30", sent.get(1));
    }

    @Test
    public void burstStepAndBurstLeapShareTheirLock() {
        Assert.assertEquals(Zero.getCommandLockIndex(Zero.BURST_STEP), Zero.getCommandLockIndex(Zero.BURST_LEAP));
        Assert.assertNotEquals(Zero.getCommandLockIndex(Zero.BURST_STEP), Zero.getCommandLockIndex(Zero.DUAL_COMBAT_2));
        Assert.assertTrue(Zero.getCommandLockIndex(Zero.DUAL_COMBAT) < 0);
    }

    @Test
    public void forwardTagStaysOffThroughARelog() {
        JobSkillHandler.handleSkillCommandLockAran(chr, rightClick(Zero.DUAL_COMBAT_2));

        QuestManagerDao dao = (QuestManagerDao) SworDaoFactory.getByClass(QuestManager.class);
        dao.saveOrUpdate(qm);
        QuestManager loaded = new QuestManager();
        loaded.setId(qm.getId());
        loaded.setChr(chr);

        Quest record = loaded.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID);
        Assert.assertNotNull(record);
        Assert.assertEquals("z1=1", record.getQRValue());
    }
}
