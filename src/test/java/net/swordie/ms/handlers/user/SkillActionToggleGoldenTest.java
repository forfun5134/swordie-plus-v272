package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.field.Field;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The answer to a right-click toggle (SKILL_ACTION_TOGGLE) as GMS sends it: Double Jump and Erda Shower get only the
 * quest-ex 1544 record (gms-1115-v272-bowmaster 1355 Channel 1, 14:44:48.713 and 15:21:10.130), Mana Overload the
 * record and SKILL_ON_OFF_EFFECT (gms-1113-v272-lethe-skip-arcane 2046 Channel 1 (2), 20:50:47.894 and 20:50:49.271).
 */
public class SkillActionToggleGoldenTest {

    private static final int DOUBLE_JUMP = 3001007;
    private static final int ERDA_SHOWER = 400001036;
    private static final int MANA_OVERLOAD = 400021000;
    private static final int LETHE_CHAR_ID = 0x00C7BB89;
    private static final int COMBO_ATTACK = 1100013;
    private static final int BURNING_SOUL_BLADE = 400011001;

    @Rule public StandInDatabase database = new StandInDatabase();

    private MockedStatic<QuestData> questData;
    private Char chr;
    private Field field;
    private QuestManager qm;

    @Before
    public void setUp() {
        database.keepTables("questmanagers", "quests");
        questData = mockStatic(QuestData.class);
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
        chr = mock(Char.class);
        field = mock(Field.class);
        qm = new QuestManager();
        qm.setChr(chr);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getField()).thenReturn(field);
        when(chr.getId()).thenReturn(LETHE_CHAR_ID);
    }

    @After
    public void restore() {
        questData.close();
    }

    private static InPacket toggle(int skillId) {
        return new InPacket(ByteBuffer.allocate(Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).putInt(skillId).array());
    }

    private List<OutPacket> written(int count) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, times(count)).write(sent.capture());
        return sent.getAllValues();
    }

    @Test
    public void doubleJumpAndErdaShowerGetOnlyTheRecord() {
        JobSkillHandler.handleSkillActionToggle(chr, toggle(DOUBLE_JUMP));
        JobSkillHandler.handleSkillActionToggle(chr, toggle(ERDA_SHOWER));

        List<OutPacket> sent = written(2);
        assertBytes("B500 0D 08060000 0900 333030313030373D31", sent.get(0));
        assertBytes("B500 0D 08060000 1500 3430303030313033363D313B333030313030373D31", sent.get(1));
        verify(field, never()).broadcastPacket(any(OutPacket.class));
        Assert.assertEquals(QuestStatus.Started, qm.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2).getStatus());
    }

    @Test
    public void manaOverloadGetsTheRecordThenTheEffect() {
        JobSkillHandler.handleSkillActionToggle(chr, toggle(MANA_OVERLOAD));
        JobSkillHandler.handleSkillActionToggle(chr, toggle(MANA_OVERLOAD));

        List<OutPacket> sent = written(2);
        assertBytes("B500 0D 08060000 0B00 3430303032313030303D31", sent.get(0));
        assertBytes("B500 0D 08060000 0000", sent.get(1));
        ArgumentCaptor<OutPacket> effects = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, times(2)).broadcastPacket(effects.capture());
        assertBytes("3104 89BBC700 01 08D6D717", effects.getAllValues().get(0));
        assertBytes("3104 89BBC700 00 08D6D717", effects.getAllValues().get(1));
    }

    /** Turning one toggle off writes the record back without its key; turning the last one off leaves it empty. */
    @Test
    public void aToggleTurnedOffLeavesTheRecordWithoutIt() {
        JobSkillHandler.handleSkillActionToggle(chr, toggle(DOUBLE_JUMP));
        JobSkillHandler.handleSkillActionToggle(chr, toggle(ERDA_SHOWER));
        JobSkillHandler.handleSkillActionToggle(chr, toggle(DOUBLE_JUMP));
        JobSkillHandler.handleSkillActionToggle(chr, toggle(ERDA_SHOWER));

        List<OutPacket> sent = written(4);
        assertBytes("B500 0D 08060000 0B00 3430303030313033363D31", sent.get(2));
        assertBytes("B500 0D 08060000 0000", sent.get(3));
        verify(field, never()).broadcastPacket(any(OutPacket.class));
        Quest record = qm.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2);
        Assert.assertEquals("", record.getQRValue());
        Assert.assertFalse(record.hasProperty(String.valueOf(DOUBLE_JUMP)));
    }

    /** GMS logs in with Double Jump and Erda Shower on (15:26:13.383) and changes maps with Mana Overload on (20:51:53.403) without it. */
    @Test
    public void fieldEntryLeavesOutOnlyTheTogglesGmsSendsNoEffectFor() {
        Quest toggles = new Quest(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, QuestStatus.Started);
        toggles.setQrValue(ERDA_SHOWER + "=1;" + DOUBLE_JUMP + "=1;" + MANA_OVERLOAD + "=1;" + COMBO_ATTACK + "=1;"
                + BURNING_SOUL_BLADE + "=1");
        qm.getQuests().put(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, toggles);
        doCallRealMethod().when(chr).sendSkillActionToggles();

        chr.sendSkillActionToggles();

        List<OutPacket> sent = written(2);
        assertBytes("3104 89BBC700 01 EDC81000", sent.get(0));
        assertBytes("3104 89BBC700 01 F9AED717", sent.get(1));
    }

    /** GMS logs in with "400001036=1;3001007=1" and sends no SKILL_ON_OFF_EFFECT at all (15:26:13.383), none with skill 0. */
    @Test
    public void fieldEntryWithTheRecordSendsNoSkillZeroEffect() {
        Quest toggles = new Quest(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, QuestStatus.Started);
        toggles.setQrValue(DOUBLE_JUMP + "=1");
        qm.getQuests().put(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, toggles);
        doCallRealMethod().when(chr).showUserEffects();
        doCallRealMethod().when(chr).sendSkillActionToggles();
        doCallRealMethod().when(chr).showSkillOnOffEffect();
        doCallRealMethod().when(chr).showUserSoulEffect();

        chr.showUserEffects();

        verify(chr, never()).write(any(OutPacket.class));
        verify(field, never()).broadcastPacket(any(OutPacket.class));
    }

    private QuestManager relog(QuestManager saved) {
        QuestManagerDao dao = (QuestManagerDao) SworDaoFactory.getByClass(QuestManager.class);
        dao.saveOrUpdate(saved);
        QuestManager loaded = new QuestManager();
        loaded.setId(saved.getId());
        loaded.setChr(chr);
        when(chr.getQuestManager()).thenReturn(loaded);
        return loaded;
    }

    /** A character with no 1544 record turns Double Jump on, relogs, turns Erda Shower on and relogs: GMS logs in with 15:26:13.383's record. */
    @Test
    public void theToggleRecordKeepsItsKeysAndOrderThroughARelog() {
        Assert.assertNull(qm.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2));
        JobSkillHandler.handleSkillActionToggle(chr, toggle(DOUBLE_JUMP));

        QuestManager first = relog(qm);
        Quest record = first.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2);
        Assert.assertEquals(DOUBLE_JUMP + "=1", record.getQRValue());
        Assert.assertEquals(QuestStatus.Started, record.getStatus());
        Assert.assertFalse(record.keepsExBesideRecord());

        JobSkillHandler.handleSkillActionToggle(chr, toggle(ERDA_SHOWER));
        QuestManager second = relog(first);
        record = second.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2);
        Assert.assertEquals(ERDA_SHOWER + "=1;" + DOUBLE_JUMP + "=1", record.getQRValue());
        Assert.assertTrue(record.hasProperty(String.valueOf(DOUBLE_JUMP)));
        Assert.assertFalse(record.keepsExBesideRecord());
    }
}
