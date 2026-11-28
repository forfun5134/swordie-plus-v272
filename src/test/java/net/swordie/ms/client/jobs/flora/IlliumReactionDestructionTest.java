package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.life.SummonedHandler;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Reaction - Destruction II as GMS 272 runs it: the client reports the
 * crystal's cast with the skill that set it off (In 769), GMS answers with the cooldown, the summon's cast (Out 1712:
 * skill, trigger, the byte) and the crystal attack reset, and sends no reset after the hit itself. Everyone else sees
 * the Reaction effect (type 4) and then the reset.
 */
public class IlliumReactionDestructionTest {

    private static final int CHR_ID = 0x0095E006;
    private static final int CRYSTAL_OID = 0x000663F1;
    private static final int SPIRIT_OID = 0x000663F2;
    private static final int SLV = 20;

    private MockedStatic<SkillData> skills;
    private Char chr;
    private Summon crystal;
    private final List<OutPacket> broadcast = new ArrayList<>();
    private final List<OutPacket> written = new ArrayList<>();
    private final List<OutPacket> others = new ArrayList<>();
    private final List<String> order = new ArrayList<>();
    private final Quest record = new Quest(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, QuestStatus.Started);
    private Field field;

    @Before
    public void setUp() {
        SkillInfo si = mock(SkillInfo.class);
        skills = mockStatic(SkillData.class);
        skills.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(si);
        chr = mock(Char.class);
        field = mock(Field.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2)).thenReturn(record);
        when(chr.getId()).thenReturn(CHR_ID);
        when(chr.getField()).thenReturn(field);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        for (int skillId : new int[]{Illium.REACTION_DESTRUCTION_II, Illium.HEXA_REACTION_DESTRUCTION,
                Illium.REACTION_DOMINATION_II}) {
            Skill skill = mock(Skill.class);
            when(skill.getSkillId()).thenReturn(skillId);
            when(skill.getCurrentLevel()).thenReturn(SLV);
            when(chr.hasSkill(skillId)).thenReturn(true);
            when(chr.getSkill(skillId)).thenReturn(skill);
        }
        doAnswer(i -> written.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
        doAnswer(i -> {
            broadcast.add(i.getArgument(0));
            return order.add("all " + hex(i.getArgument(0)));
        }).when(field).broadcastPacket(any(OutPacket.class));
        doAnswer(i -> {
            others.add(i.getArgument(0));
            return order.add("others " + hex(i.getArgument(0)));
        }).when(field).broadcastPacket(any(OutPacket.class), any(Char.class));
        crystal = new Summon(-1);
        crystal.setChr(chr);
        crystal.setObjectId(CRYSTAL_OID);
        crystal.setSkillID(Illium.DEPLOY_CRYSTAL);
        when(field.getLifeByObjectID(CRYSTAL_OID)).thenReturn(crystal);
        when(field.getSummons()).thenReturn(Set.of(crystal));
        Illium illium = new Illium(chr);
        when(chr.getJobHandler()).thenReturn(illium);
    }

    @After
    public void tearDown() {
        skills.close();
    }

    private static InPacket in(String hex) {
        return new InPacket(HexFormat.of().parseHex(hex.replace(" ", "")));
    }

    @Test
    public void destructionIiCastAnswersLikeGms() {
        // C>S 769: crystal, tick, Deploy Crystal, Reaction - Destruction II, Radiant Javelin II, 0
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 BEEF3808 88E01009 B1031109 C12A1109 00"));
        verify(chr).setSkillCooldown(Illium.REACTION_DESTRUCTION_II, SLV);
        Assert.assertEquals(1, written.size());
        assertBytes("B006 06E09500 F1630600 B1031109 C12A1109 00", written.get(0));
        Assert.assertEquals(1, broadcast.size());
        assertBytes("B106 06E09500 F1630600 03000000", broadcast.get(0));
        verify(chr, never()).chatMessage(anyString());
    }

    @Test
    public void othersSeeTheReactionEffectThenTheResetLikeGms() {
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 BEEF3808 88E01009 B1031109 C12A1109 00"));
        Assert.assertEquals(1, others.size());
        assertBytes("AF06 06E09500 F1630600 04000000 B1031109 00", others.get(0));
        Assert.assertEquals(2, order.size());
        Assert.assertTrue(order.get(0).startsWith("others "));
        Assert.assertTrue(order.get(1).startsWith("all "));
    }

    @Test
    public void essenceSetsTheImitationByte() {
        record.putRecordKeys(Map.of("400021150", Illium.CRYSTALLINE_ESSENCE));
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 BEEF3808 88E01009 B1031109 C12A1109 00"));
        assertBytes("B006 06E09500 F1630600 B1031109 C12A1109 01", written.get(0));
        assertBytes("AF06 06E09500 F1630600 04000000 B1031109 01", others.get(0));
    }

    @Test
    public void essenceCopyIsCastAndResetWithoutStartingTheCooldownAgain() {
        record.putRecordKeys(Map.of("400021150", Illium.CRYSTALLINE_ESSENCE));
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 BEEF3808 88E01009 B1031109 C12A1109 00"));
        // the copy's own report, with the last byte set
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 66F23808 88E01009 B1031109 C12A1109 01"));
        verify(chr, times(1)).setSkillCooldown(Illium.REACTION_DESTRUCTION_II, SLV);
        Assert.assertEquals(2, written.size());
        assertBytes("B006 06E09500 F1630600 B1031109 C12A1109 01", written.get(1));
        Assert.assertEquals(2, broadcast.size());
        assertBytes("B106 06E09500 F1630600 03000000", broadcast.get(1));
    }

    @Test
    public void onlyOneCopyPerReaction() {
        record.putRecordKeys(Map.of("400021150", Illium.CRYSTALLINE_ESSENCE));
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 BEEF3808 88E01009 B1031109 C12A1109 00"));
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 66F23808 88E01009 B1031109 C12A1109 01"));
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 90F23808 88E01009 B1031109 C12A1109 01"));
        verify(chr, times(2)).setSkillCooldown(Illium.REACTION_DESTRUCTION_II, SLV);
    }

    @Test
    public void aCopyNoCastAskedForStartsTheCooldownLikeAReaction() {
        record.putRecordKeys(Map.of("400021150", Illium.CRYSTALLINE_SPIRIT));
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 66F23808 88E01009 B1031109 C12A1109 01"));
        verify(chr).setSkillCooldown(Illium.REACTION_DESTRUCTION_II, SLV);
    }

    @Test
    public void spiritPickLeavesTheImitationByteOff() {
        record.putRecordKeys(Map.of("400021150", Illium.CRYSTALLINE_SPIRIT));
        ((Illium) chr.getJobHandler()).handleCrystalSkillRequest(Illium.HEXA_RADIANT_JAVELIN);
        assertBytes("B006 06E09500 F1630600 CF7C1109 C87C1109 00", written.get(0));
    }

    @Test
    public void essenceSetsTheImitationByteOnAJavelinCast() {
        record.putRecordKeys(Map.of("400021150", Illium.CRYSTALLINE_ESSENCE));
        ((Illium) chr.getJobHandler()).handleCrystalSkillRequest(Illium.HEXA_RADIANT_JAVELIN);
        assertBytes("B006 06E09500 F1630600 CF7C1109 C87C1109 01", written.get(0));
    }

    @Test
    public void spiritReactionKeepsItsOwnCooldownAndIsReset() {
        Summon spirit = new Summon(-1);
        spirit.setChr(chr);
        spirit.setObjectId(SPIRIT_OID);
        spirit.setSkillID(Illium.CRYSTALLINE_SPIRIT);
        when(field.getLifeByObjectID(SPIRIT_OID)).thenReturn(spirit);
        when(chr.getSkillStatValue(SkillStat.cooltime, Illium.REACTION_DOMINATION_II)).thenReturn(4);
        // In 769: spirit, tick, Crystalline Spirit, Reaction - Domination II, no trigger, 0
        SummonedHandler.handleSummonedSkillAttack(chr, in("F2630600 BEEF3808 4CD6D717 B2031109 00000000 00"));
        verify(chr, never()).setSkillCooldown(anyInt(), anyInt());
        Assert.assertEquals(1, written.size());
        assertBytes("B106 06E09500 F2630600 06000000 B2031109 A00F0000", written.get(0));
        Assert.assertEquals(1, broadcast.size());
        assertBytes("B106 06E09500 F2630600 03000000", broadcast.get(0));
        Assert.assertTrue(others.isEmpty());
        verify(chr, never()).chatMessage(anyString());
    }

    @Test
    public void hexaDestructionCastAnswersTheSameWay() {
        SummonedHandler.handleSummonedSkillAttack(chr, in("F1630600 BEEF3808 88E01009 CF7C1109 C12A1109 00"));
        verify(chr).setSkillCooldown(Illium.HEXA_REACTION_DESTRUCTION, SLV);
        assertBytes("B006 06E09500 F1630600 CF7C1109 C12A1109 00", written.get(0));
        assertBytes("B106 06E09500 F1630600 03000000", broadcast.get(0));
        verify(chr, never()).chatMessage(anyString());
    }

    @Test
    public void hexaJavelinSetsOffDestructionWithTheWholeCastPacket() {
        // the older crystal skill request: the cast packet now carries the trigger and the byte the client reads
        Illium illium = (Illium) chr.getJobHandler();
        illium.handleCrystalSkillRequest(Illium.HEXA_RADIANT_JAVELIN);
        Assert.assertEquals(1, written.size());
        assertBytes("B006 06E09500 F1630600 CF7C1109 C87C1109 00", written.get(0));
    }

    @Test
    public void hexaLonginusSpearSetsOffDestructionWithTheWholeCastPacket() {
        Illium illium = (Illium) chr.getJobHandler();
        illium.handleCrystalSkillRequest(Illium.HEXA_LONGINUS_SPEAR);
        assertBytes("B006 06E09500 F1630600 CF7C1109 D67C1109 00", written.get(0));
    }

    @Test
    public void castPacketMatchesGms() {
        // S>C 1712: Reaction - Destruction II set off by Radiant Javelin II
        assertBytes("B006 06E09500 F1630600 B1031109 C12A1109 00",
                Summoned.summonUseSpecifiedSkill(crystal, Illium.REACTION_DESTRUCTION_II, 152120001, (byte) 0));
    }
}
