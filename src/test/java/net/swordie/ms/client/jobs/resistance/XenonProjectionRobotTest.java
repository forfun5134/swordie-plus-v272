package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * HEXA Beam Dance's Projection Robot (v272 Skill.wz 3614.img 36140016, time 10; 36141014 w 10, w3 10): an attack
 * skill puts it out, the server creates it, and its SUMMONED_CREATED is the one GMS sends.
 */
public class XenonProjectionRobotTest {

    private static final int HEXA_SLV = 2;
    private static final int GMS_CHAR_LEVEL = 264;

    private final List<OutPacket> broadcast = new ArrayList<>();
    private MockedStatic<SkillData> skillData;
    private MockedStatic<EventManager> events;
    private Field field;
    private Char chr;
    private Client client;

    private static SkillInfo info(int skillId, boolean summon, String... statValues) {
        SkillInfo si = new SkillInfo();
        si.setSkillId(skillId);
        si.setSummon(summon);
        for (int i = 0; i < statValues.length; i += 2) {
            si.addSkillStatInfo(SkillStat.valueOf(statValues[i]), statValues[i + 1]);
        }
        return si;
    }

    private void data(SkillInfo si) {
        skillData.when(() -> SkillData.getSkillInfoById(si.getSkillId())).thenReturn(si);
    }

    @Before
    public void aXenonOnAMap() {
        skillData = mockStatic(SkillData.class);
        events = mockStatic(EventManager.class, Answers.RETURNS_MOCKS);
        skillData.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(new SkillInfo());
        data(info(Xenon.HEXA_BEAM_DANCE, false, "w", "10", "w2", "10", "w3", "10", "s", "3"));
        data(info(Xenon.HEXA_PROJECTION_ROBOT, true, "time", "10", "x", "80", "y", "175"));

        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return stat == BaseStat.summonTimeR ? 100 : 0;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setPosition(new Position(-459, 71));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        field = new Field(100000000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                broadcast.add(outPacket);
            }

            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
                broadcast.add(outPacket);
            }

            @Override
            public void spawnLife(Life life, Char onlyChar, EnterType enterType) {
                addLife(life);
                life.broadcastSpawnPacket(onlyChar, enterType);
            }

            @Override
            public Foothold findFootHoldBelow(Position position) {
                return null;
            }
        };
        chr.setField(field);
        chr.setJobHandler(new Xenon(chr));
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.XENON_4.getJobId());
        client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
    }

    @After
    public void releaseStatics() {
        events.close();
        skillData.close();
    }

    private void learn(int skillId, int slv) {
        Skill skill = new Skill();
        skill.setSkillId(skillId);
        skill.setCurrentLevel(slv);
        skill.setMasterLevel(slv);
        chr.getSkills().add(skill);
    }

    private void attack(int skillId) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = skillId;
        chr.getJobHandler().handleAttack(client, attack);
    }

    private List<Summon> robots() {
        return field.getSummons().stream().filter(s -> s.getSkillID() == Xenon.HEXA_PROJECTION_ROBOT).toList();
    }

    private long robotsCreated() {
        return broadcast.stream().filter(p -> p.getHeader() == OutHeader.SUMMONED_CREATED.getValue()).count();
    }

    @Test
    public void anAttackSkillPutsOutTheRobotOncePerCooldown() {
        learn(Xenon.BEAM_DANCE, 30);
        learn(Xenon.HEXA_BEAM_DANCE, HEXA_SLV);
        attack(Xenon.HEXA_BEAM_DANCE);
        assertEquals(1, robots().size());
        assertEquals(1, robotsCreated());
        Summon robot = robots().get(0);
        assertEquals(HEXA_SLV, robot.getSlv());
        assertEquals(10_000, robot.getSummonTerm());
        assertEquals(MoveAbility.Walk, robot.getMoveAbility());
        assertEquals(AssistType.None, robot.getAssistType());

        attack(Xenon.HEXA_BEAM_DANCE);
        attack(Xenon.BEAM_DANCE);
        assertEquals("w3 sec between robots", 1, robotsCreated());
    }

    @Test
    public void noRobotWithoutHexaBeamDance() {
        learn(Xenon.BEAM_DANCE, 30);
        attack(Xenon.BEAM_DANCE);
        assertEquals(0, robotsCreated());
    }

    @Test
    public void theRobotsOwnMemoryDanceAndPlainHitsPutOutNoRobot() {
        learn(Xenon.HEXA_BEAM_DANCE, HEXA_SLV);
        attack(Xenon.HEXA_MEMORY_DANCE);
        attack(0);
        assertEquals(0, robotsCreated());
    }

    @Test
    public void theRobotMatchesGms() {
        // Quanah Lethe.txt (gms-1117-v272-quanah-lethe) 17:56:49.491 SUMMONED_CREATED 85 bytes, another Xenon's robot
        learn(Xenon.HEXA_BEAM_DANCE, HEXA_SLV);
        attack(Xenon.HEXA_BEAM_DANCE);
        Summon robot = robots().get(0);
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0xC6AFD4);
        robot.setChr(owner);
        robot.setObjectId(0x46D189);
        robot.setFlip(true);
        robot.setCharLevel(GMS_CHAR_LEVEL);
        String actual = PacketBytes.hex(Summoned.summonedCreated(robot, EnterType.ChangeField)).replace(" ", "");
        assertEquals("8E06D4AFC60089D14600F07327020801"
                + "00000200000035FE4700040000010002"
                + "00000000000100000000000000000010"
                + "27000001000000000000000000000000"
                + "00000000000000000000000000FFFFFF"
                + "FF000000000000", actual.toUpperCase());
    }
}
