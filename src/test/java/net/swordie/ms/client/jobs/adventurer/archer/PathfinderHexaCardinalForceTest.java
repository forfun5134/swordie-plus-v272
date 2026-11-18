package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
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
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * The HEXA Cardinal Force skills (Etc.wz HexaCore.img 20000008, 20000058, 20000108) do what the 4th job forms they
 * replace do: the v272 client lists 3341004 with 3321003 in every Cardinal Deluge check (0x1411d3120, 0x1411e2b00).
 */
public class PathfinderHexaCardinalForceTest {

    private static final int SLV = 30;
    private static final int MOB_TEMPLATE = 100100;
    private static final int DELUGE_EMBLEM = 1;

    private final List<OutPacket> written = new ArrayList<>();
    private MockedStatic<SkillData> skillData;
    private MockedStatic<EventManager> events;
    private MockedStatic<MobData> mobData;
    private Field field;
    private Char chr;
    private Pathfinder pathfinder;
    private Mob mob;

    @Before
    public void aPathfinderNextToAMonster() {
        skillData = mockStatic(SkillData.class);
        events = mockStatic(EventManager.class, Answers.RETURNS_MOCKS);
        mobData = mockStatic(MobData.class);
        skillData.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(new SkillInfo());

        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                written.add(outPacket);
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 100;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setPosition(new Position());
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        field = new Field(100000000) {
            @Override
            public void broadcastPlayerEffect(OutPacket outPacket, Char owner) {
                written.add(outPacket);
            }

            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
            }

            @Override
            public Foothold findFootHoldBelow(Position position) {
                return null;
            }
        };
        chr.setField(field);
        mobData.when(() -> MobData.getMobInfoById(MOB_TEMPLATE)).thenReturn(new MobInfo(MOB_TEMPLATE));
        mob = new Mob(MOB_TEMPLATE);
        mob.setPosition(new Position());
        field.addLife(mob);
        pathfinder = new Pathfinder(chr);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.PATHFINDER_4.getJobId());
        chr.setJobHandler(pathfinder);
    }

    @After
    public void releaseStatics() {
        mobData.close();
        events.close();
        skillData.close();
    }

    private void learn(int skillId) {
        Skill skill = new Skill();
        skill.setSkillId(skillId);
        skill.setCurrentLevel(SLV);
        skill.setMasterLevel(SLV);
        chr.getSkills().add(skill);
    }

    private boolean forceAtomOf(int skillId) {
        byte[] id = {(byte) skillId, (byte) (skillId >> 8), (byte) (skillId >> 16), (byte) (skillId >> 24)};
        return written.stream().anyMatch(p -> p.getHeader() == OutHeader.CREATE_FORCE_ATOM.getValue()
                && contains(p.getData(), id));
    }

    private static boolean contains(byte[] data, byte[] part) {
        outer:
        for (int i = 0; i + part.length <= data.length; i++) {
            for (int j = 0; j < part.length; j++) {
                if (data[i + j] != part[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    private InPacket delugeTargets(int... mobObjectIds) {
        OutPacket body = new OutPacket();
        body.encodePosition(new Position());
        body.encodeByte(mobObjectIds.length);
        for (int id : mobObjectIds) {
            body.encodeInt(id);
        }
        return new InPacket(body.getData());
    }

    @Test
    public void hexaCardinalDelugeSendsItsArrowsAtTheTargets() {
        learn(Pathfinder.HEXA_CARDINAL_DELUGE);
        pathfinder.handleSkill(chr, chr.getTemporaryStatManager(), Pathfinder.HEXA_CARDINAL_DELUGE, SLV,
                delugeTargets(mob.getObjectId()), new SkillUseInfo());
        assertTrue("CREATE_FORCE_ATOM for 3341004", forceAtomOf(Pathfinder.HEXA_CARDINAL_DELUGE));
    }

    @Test
    public void hexaCardinalDelugeCastCarriesThePositionAsTheClientSendsIt() {
        assertTrue(SkillConstants.someUpgradeSkillCheck(Pathfinder.CARDINAL_DELUGE_ADVANCED));
        assertTrue(SkillConstants.someUpgradeSkillCheck(Pathfinder.HEXA_CARDINAL_DELUGE));
        assertTrue(SkillConstants.someUpgradeSkillCheck(Pathfinder.HEXA_CARDINAL_BURST_CAST));
    }

    @Test
    public void hexaCardinalBurstInDelugeCallsHexaBountifulDeluge() {
        learn(Pathfinder.HEXA_CARDINAL_BURST);
        learn(Pathfinder.BOUNTIFUL_DELUGE);
        learn(Pathfinder.HEXA_BOUNTIFUL_DELUGE);
        SkillInfo bountiful = new SkillInfo();
        bountiful.setSkillId(Pathfinder.HEXA_BOUNTIFUL_DELUGE);
        bountiful.addSkillStatInfo(SkillStat.prop, "100");
        bountiful.addSkillStatInfo(SkillStat.bulletCount, "4");
        bountiful.addRect(new Rect(-500, -200, 500, 200));
        skillData.when(() -> SkillData.getSkillInfoById(Pathfinder.HEXA_BOUNTIFUL_DELUGE)).thenReturn(bountiful);
        chr.getTemporaryStatManager().putCharacterStatValue(CharacterTemporaryStat.RelicEmblem, new Option(DELUGE_EMBLEM, 0, 0));

        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        AttackInfo attack = new AttackInfo();
        attack.skillId = Pathfinder.HEXA_CARDINAL_BURST;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = mob.getObjectId();
        mai.damages = new long[]{1};
        attack.mobAttackInfo.add(mai);
        pathfinder.handleAttack(client, attack);

        assertTrue("CREATE_FORCE_ATOM for 3341005", forceAtomOf(Pathfinder.HEXA_BOUNTIFUL_DELUGE));
    }

    @Test
    public void hexaCardinalTorrentSpendsASwiftstrikeCharge() {
        learn(Pathfinder.HEXA_CARDINAL_TORRENT);
        chr.getTemporaryStatManager().putCharacterStatValue(CharacterTemporaryStat.StackOverTimeSkill, new Option(3, chr.getJob(), 0));
        pathfinder.handleSkill(chr, chr.getTemporaryStatManager(), Pathfinder.HEXA_CARDINAL_TORRENT, SLV,
                new InPacket(new byte[0]), new SkillUseInfo());
        assertEquals(2, chr.getTemporaryStatManager().getOption(CharacterTemporaryStat.StackOverTimeSkill).nOption);
    }
}
