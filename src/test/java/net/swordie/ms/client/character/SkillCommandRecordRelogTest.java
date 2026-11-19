package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.orm.dao.QuestManagerDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** The skill command records a HEXA window sets (21770, 1544) are saved, loaded and sent in the login's quest-ex list. */
public class SkillCommandRecordRelogTest {

    private static final int PACTUM = QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID;
    private static final int TOGGLES = QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2;
    private static final int CARD = 24141004;

    @Rule public StandInDatabase database = new StandInDatabase();

    private MockedStatic<QuestData> questData;

    @Before
    public void setUp() {
        database.keepTables("questmanagers", "quests");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        questData = mockStatic(QuestData.class);
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void restore() {
        questData.close();
        FeatureOverrides.clear();
    }

    private static QuestManagerDao dao() {
        return (QuestManagerDao) SworDaoFactory.getByClass(QuestManager.class);
    }

    private static Char player(QuestManager qm) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(qm);
        qm.setChr(chr);
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("RecordTest");
        chr.setAccount(new Account(201, WorldId.Bera.getVal()));
        return chr;
    }

    private static Char sixthJob(QuestManager qm) {
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(chr.hasSkill(anyInt())).thenReturn(true);
        when(chr.getQuestManager()).thenReturn(qm);
        return chr;
    }

    private static InPacket ints(int... values) {
        ByteBuffer buffer = ByteBuffer.allocate(values.length * Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        for (int value : values) {
            buffer.putInt(value);
        }
        return new InPacket(buffer.array());
    }

    private static QuestManager saveAndLoad(QuestManager qm) {
        dao().saveOrUpdate(qm);
        QuestManager loaded = new QuestManager();
        loaded.setId(qm.getId());
        player(loaded);
        return loaded;
    }

    private static Map<Integer, String> loginQuestEx(QuestManager qm) {
        OutPacket out = new OutPacket();
        CharEncoder.encodeQuestExV271(qm.getChr(), out);
        ByteBuffer data = ByteBuffer.wrap(out.getData()).order(ByteOrder.LITTLE_ENDIAN);
        Map<Integer, String> records = new HashMap<>();
        for (int i = data.getShort(); i > 0; i--) {
            int id = data.getInt();
            byte[] value = new byte[data.getShort()];
            data.get(value);
            records.put(id, new String(value, StandardCharsets.US_ASCII));
        }
        assertEquals("the list is read to its end", 0, data.remaining());
        return records;
    }

    private static Set<String> pairs(String record) {
        return new HashSet<>(Arrays.asList(record.split(";")));
    }

    private void bindBothSlotsThenRelog(QuestStatus expectedStatus) {
        QuestManager qm = new QuestManager();
        player(qm);
        HexaSkillHandler.handleSolHecatePactumRequest(sixthJob(qm), ints(42001003, 1));
        HexaSkillHandler.handleSolHecatePactumRequest(sixthJob(qm), ints(181121042, 2));
        assertEquals(expectedStatus, qm.getQuestById(PACTUM).getStatus());

        QuestManager loaded = saveAndLoad(qm);

        assertEquals(expectedStatus, loaded.getQuestById(PACTUM).getStatus());
        Set<String> record = pairs(loginQuestEx(loaded).get(PACTUM));
        assertTrue(record.toString(), record.contains("500001009_1=42001003"));
        assertTrue(record.toString(), record.contains("500001009_2=181121042"));
    }

    @Test
    public void pactumSlotsComeBackInTheLoginQuestEx() {
        bindBothSlotsThenRelog(QuestStatus.Started);
    }

    @Test
    public void pactumSlotsComeBackAlsoOnANotStartedRecordOfAQuestWzQuest() {
        questData.when(() -> QuestData.getQuestInfoById(PACTUM)).thenReturn(mock(QuestInfo.class));
        bindBothSlotsThenRelog(QuestStatus.NotStarted);
    }

    @Test
    public void fateShuffleKeepsAStartedTogglesRecordAndItsOtherKeys() {
        QuestManager first = new QuestManager();
        player(first);
        Quest toggles = new Quest(TOGGLES, QuestStatus.Started);
        toggles.setQrValue("3001007=1;21111030=1;");
        first.getQuests().put(TOGGLES, toggles);
        QuestManager qm = saveAndLoad(first);

        HexaSkillHandler.handleFateShuffleRequest(sixthJob(qm), ints(CARD));

        Quest kept = qm.getQuestById(TOGGLES);
        assertEquals(QuestStatus.Started, kept.getStatus());
        Set<String> expected = Set.of("3001007=1", "21111030=1", HexaSkillHandler.PHANTOM_FATE_SHUFFLE + "=" + CARD);
        assertEquals(expected, pairs(kept.getQRValue()));

        QuestManager loaded = saveAndLoad(qm);
        Quest reloaded = loaded.getQuestById(TOGGLES);
        assertEquals(QuestStatus.Started, reloaded.getStatus());
        assertTrue(reloaded.hasProperty("3001007"));
        assertTrue(reloaded.hasProperty("21111030"));
        assertEquals(expected, pairs(loginQuestEx(loaded).get(TOGGLES)));
    }
}
