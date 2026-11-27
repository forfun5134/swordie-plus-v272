package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieSummon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.WingsOfGlory;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Crystal Attunement's pick: the client sends the skill picked with the arrow keys (In 1164, 272 sender 0x142d9fef0)
 * and reads it back from quest-ex 1544 key 400021150 (0x1459b0c20, no value = Crystalline Spirit).
 */
public class IlliumCrystalAttunementTest {

    private static final int CRYSTAL_OID = 0x000663F1;
    private static final int SPIRIT_OID = 0x000663F2;

    private MockedStatic<SkillData> skills;
    private Char chr;
    private Field field;
    private TemporaryStatManager tsm;
    private Summon crystal;
    private Illium illium;
    private final Quest record = new Quest(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, QuestStatus.Started);
    private final Set<Summon> summons = new LinkedHashSet<>();
    private final List<OutPacket> written = new ArrayList<>();
    private final List<Option> indie = new ArrayList<>();

    @Before
    public void setUp() {
        skills = mockStatic(SkillData.class);
        skills.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(mock(SkillInfo.class));
        chr = mock(Char.class);
        field = mock(Field.class);
        tsm = mock(TemporaryStatManager.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.getPosition()).thenReturn(new Position(10, 20));
        when(chr.hasSkill(Illium.CRYSTALLINE_SPIRIT)).thenReturn(true);
        when(chr.getSkillLevel(Illium.CRYSTALLINE_SPIRIT)).thenReturn(30);
        when(qm.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2)).thenReturn(record);
        when(qm.putExKeys(eq(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2), any())).thenAnswer(i -> {
            record.putRecordKeys(i.getArgument(1));
            return record;
        });
        doAnswer(i -> written.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
        when(field.getSummons()).thenReturn(summons);
        doAnswer(i -> summons.remove(i.<Summon>getArgument(0))).when(field).removeSummon(any(Summon.class));
        when(tsm.getOptions(IndieSummon)).thenReturn(indie);
        doAnswer(i -> indie.remove(i.<Option>getArgument(1))).when(tsm).removeIndieStat(eq(IndieSummon), any(Option.class), eq(false));
        crystal = summon(CRYSTAL_OID, Illium.DEPLOY_CRYSTAL);
        crystal.setPosition(new Position(300, 40));
        illium = new Illium(chr);
        when(chr.getJobHandler()).thenReturn(illium);
    }

    @After
    public void tearDown() {
        skills.close();
    }

    private Summon summon(int objectId, int skillId) {
        Summon s = new Summon(-1);
        s.setChr(chr);
        s.setObjectId(objectId);
        s.setSkillID(skillId);
        summons.add(s);
        return s;
    }

    /** A spirit as its cast leaves it: on the field and held by its own summon stat */
    private Summon heldSpirit(int objectId) {
        Summon s = summon(objectId, Illium.CRYSTALLINE_SPIRIT);
        Option o = new Option();
        o.rOption = Illium.CRYSTALLINE_SPIRIT;
        o.nOption = 1;
        o.summon = s;
        indie.add(o);
        return s;
    }

    private boolean held(Summon s) {
        return indie.stream().anyMatch(o -> o.summon == s);
    }

    private static InPacket pick(String hex) {
        return new InPacket(HexFormat.of().parseHex(hex));
    }

    @Test
    public void opcodeIs1164() {
        Assert.assertEquals(1164, InHeader.CRYSTAL_ATTUNEMENT_SELECT_REQUEST.getValue());
    }

    @Test
    public void essencePickIsKeptInQuestEx1544AndSentToTheClient() {
        Assert.assertFalse(illium.isEssenceAttunement());
        JobSkillHandler.handleCrystalAttunementSelectRequest(chr, pick("9FD6D717"));
        Assert.assertEquals("400021151", record.getProperty("400021150"));
        Assert.assertTrue(illium.isEssenceAttunement());
        Assert.assertEquals(1, written.size());
        String sent = new String(written.get(0).getData(), StandardCharsets.ISO_8859_1);
        Assert.assertTrue(sent, sent.contains("400021150=400021151"));
    }

    @Test
    public void essenceLetsTheSpiritsGo() {
        Summon spirit = summon(SPIRIT_OID, Illium.CRYSTALLINE_SPIRIT);
        JobSkillHandler.handleCrystalAttunementSelectRequest(chr, pick("9FD6D717"));
        verify(field).removeSummon(spirit);
        verify(field, never()).removeSummon(crystal);
    }

    @Test
    public void essenceTakesTheSpiritsSummonStatsToo() {
        Summon first = heldSpirit(SPIRIT_OID);
        Summon second = heldSpirit(SPIRIT_OID + 1);
        Option crystalStat = new Option();
        crystalStat.rOption = Illium.DEPLOY_CRYSTAL;
        crystalStat.summon = crystal;
        indie.add(crystalStat);
        JobSkillHandler.handleCrystalAttunementSelectRequest(chr, pick("9FD6D717"));
        Assert.assertFalse(held(first));
        Assert.assertFalse(held(second));
        Assert.assertEquals(List.of(crystalStat), indie);
        Assert.assertEquals(Set.of(crystal), summons);
    }

    @Test
    public void spiritPickKeepsTheSpiritsAndTheirStats() {
        Summon spirit = heldSpirit(SPIRIT_OID);
        JobSkillHandler.handleCrystalAttunementSelectRequest(chr, pick("4CD6D717"));
        Assert.assertTrue(held(spirit));
        Assert.assertTrue(summons.contains(spirit));
    }

    @Test
    public void wingsOfGloryTakesTheSpiritsSummonStatsToo() {
        Summon first = heldSpirit(SPIRIT_OID);
        Summon second = heldSpirit(SPIRIT_OID + 1);
        when(chr.getSkill(Illium.WINGS_OF_GLORY)).thenReturn(mock(Skill.class));
        illium.handleSkill(chr, tsm, Illium.WINGS_OF_GLORY, 1, null, null);
        Assert.assertFalse(held(first));
        Assert.assertFalse(held(second));
        Assert.assertFalse(summons.contains(first) || summons.contains(second));
    }

    @Test
    public void spiritPickIsKeptButFormsNoSpirit() {
        JobSkillHandler.handleCrystalAttunementSelectRequest(chr, pick("4CD6D717"));
        Assert.assertEquals("400021068", record.getProperty("400021150"));
        Assert.assertFalse(illium.isEssenceAttunement());
        verify(field, never()).spawnSummon(any(Summon.class));
    }

    @Test
    public void theSpiritCastFormsASpiritAtTheCrystal() {
        illium.spawnCrystallineSpirit(30);
        ArgumentCaptor<Summon> spawned = ArgumentCaptor.forClass(Summon.class);
        verify(field).spawnSummon(spawned.capture());
        Assert.assertEquals(Illium.CRYSTALLINE_SPIRIT, spawned.getValue().getSkillID());
        Assert.assertEquals(300, spawned.getValue().getPosition().getX());
    }

    @Test
    public void noSpiritWhileWingsOfGloryIsOn() {
        when(tsm.hasStat(WingsOfGlory)).thenReturn(true);
        illium.spawnCrystallineSpirit(30);
        verify(field, never()).spawnSummon(any(Summon.class));
    }

    @Test
    public void aThirdSpiritTakesTheOldestsPlace() {
        Summon oldest = heldSpirit(SPIRIT_OID);
        Summon newer = heldSpirit(SPIRIT_OID + 1);
        illium.spawnCrystallineSpirit(30);
        verify(field).removeSummon(oldest);
        verify(field).spawnSummon(any(Summon.class));
        Assert.assertFalse(held(oldest));
        Assert.assertTrue(held(newer));
    }

    @Test
    public void otherSkillsAreIgnored() {
        JobSkillHandler.handleCrystalAttunementSelectRequest(chr, pick("9ED6D717"));
        Assert.assertNull(record.getProperty("400021150"));
        Assert.assertTrue(written.isEmpty());
    }

    @Test
    public void storedPickUsesTheRecordKeys() {
        record.putRecordKeys(Map.of("400021150", Illium.CRYSTALLINE_ESSENCE));
        Assert.assertTrue(illium.isEssenceAttunement());
    }
}
