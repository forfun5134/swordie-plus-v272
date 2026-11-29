package net.swordie.ms.client.jobs.common;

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
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.archer.Archer;
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.adventurer.archer.Marksman;
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder;
import net.swordie.ms.client.jobs.adventurer.pirate.Buccaneer;
import net.swordie.ms.client.jobs.adventurer.pirate.Pirate;
import net.swordie.ms.client.jobs.adventurer.thief.NightLord;
import net.swordie.ms.client.jobs.adventurer.thief.Thief;
import net.swordie.ms.client.jobs.resistance.Blaster;
import net.swordie.ms.client.jobs.resistance.Mechanic;
import net.swordie.ms.client.jobs.resistance.WildHunter;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.jobs.resistance.demon.Demon;
import net.swordie.ms.client.jobs.resistance.demon.DemonAvenger;
import net.swordie.ms.client.jobs.resistance.demon.DemonSlayer;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.enums.LeaveType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.AffectedArea;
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
import java.util.function.Function;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * The HEXA forms of the branch 5th job skills (v272 Skill.wz 50000.img 500001xxx) cast as their base skills do, with
 * their own data: the summon or buff of the HEXA id, not only its cooldown.
 */
public class HexaBranchSkillsTest {

    private static final int SLV = 30;
    private static final int MOB_OBJ_ID = 1000;

    private final List<OutPacket> written = new ArrayList<>();
    private final List<OutPacket> broadcast = new ArrayList<>();
    private final List<AffectedArea> areas = new ArrayList<>();
    private MockedStatic<SkillData> skillData;
    private MockedStatic<EventManager> events;
    private Field field;
    private Char chr;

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
    public void aCharacterOnAMap() {
        skillData = mockStatic(SkillData.class);
        events = mockStatic(EventManager.class, Answers.RETURNS_MOCKS);
        skillData.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(new SkillInfo());
        // 50000.img
        data(info(Archer.HEXA_FURY_OF_THE_WILD_BOW, true, "time", "40", "attackDelay", "3000", "cooltime", "120"));
        data(info(Archer.HEXA_FURY_OF_THE_WILD_XBOW, true, "time", "40", "attackDelay", "3000", "cooltime", "120"));
        data(info(Archer.HEXA_FURY_OF_THE_WILD_ANCIENT_BOW, true, "time", "40", "attackDelay", "3000", "cooltime", "120"));
        data(info(Archer.FURY_OF_THE_WILD, true, "time", "40", "attackDelay", "3000", "cooltime", "120-d(x/2)"));
        data(info(BowMaster.PHOENIX, true, "time", "220"));
        data(info(Marksman.FREEZER, true, "time", "220"));
        data(info(Pathfinder.RAVEN, true, "time", "220"));
        for (int id : new int[]{Thief.HEXA_SHADOW_WALKER_NL, Thief.HEXA_SHADOW_WALKER_SHAD, Thief.HEXA_SHADOW_WALKER_DB}) {
            data(info(id, false, "time", "20", "x", "1", "s", "20", "t", "0.3", "w", "5"));
        }
        data(info(Pirate.HEXA_PIRATES_BANNER, false, "time", "60", "w", "25", "w2", "25", "s", "25+x", "s2", "25", "x", "4+2*d(x/10)"));
        for (int id : new int[]{Job.HEXA_RESISTANCE_INFANTRY_BLASTER, Job.HEXA_RESISTANCE_INFANTRY_BATTLE_MAGE,
                Job.HEXA_RESISTANCE_INFANTRY_WILD_HUNTER, Job.HEXA_RESISTANCE_INFANTRY_XENON,
                Job.HEXA_RESISTANCE_INFANTRY_MECHANIC}) {
            data(info(id, true, "time", "15", "cooltime", "60", "x", "10"));
        }
        data(info(Demon.HEXA_DEFENDER_OF_THE_DEMON_DS, true, "time", "60", "cooltime", "120"));
        data(info(Demon.HEXA_DEFENDER_OF_THE_DEMON_DA, true, "time", "60", "cooltime", "120"));
        data(info(Demon.HEXA_MASTEMAS_MARK_DS, false, "x", "12", "y", "25"));
        data(info(Demon.HEXA_MASTEMAS_MARK_DA, false, "x", "12", "y", "25"));

        chr = newChar();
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
            public void spawnAffectedArea(AffectedArea aa) {
                areas.add(aa);
            }

            @Override
            public Foothold findFootHoldBelow(Position position) {
                return null;
            }
        };
        chr.setField(field);
    }

    private Char newChar() {
        Char c = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                written.add(outPacket);
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 100;
            }
        };
        c.setAvatarData(new AvatarData());
        c.getAvatarData().setCharacterStat(new CharacterStat(true));
        c.setQuestManager(new QuestManager(c));
        c.setPosition(new Position());
        c.setSkills(new HashSet<>());
        c.setSkillCoolTimes(new HashMap<>());
        return c;
    }

    @After
    public void releaseStatics() {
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

    private void cast(Function<Char, Job> handler, JobEnum job, int skillId) {
        learn(skillId);
        Job jobHandler = handler.apply(chr);
        chr.getAvatarData().getCharacterStat().setJob(job.getJobId());
        chr.setJobHandler(jobHandler);
        jobHandler.handleSkill(chr, chr.getTemporaryStatManager(), skillId, SLV, new InPacket(new byte[0]),
                new SkillUseInfo());
    }

    private Summon summonOf(int skillId) {
        return field.getSummons().stream().filter(s -> s.getSkillID() == skillId).findFirst().orElse(null);
    }

    private boolean sent(List<OutPacket> packets, OutHeader header, int skillId) {
        byte[] id = {(byte) skillId, (byte) (skillId >> 8), (byte) (skillId >> 16), (byte) (skillId >> 24)};
        return packets.stream().anyMatch(p -> p.getHeader() == header.getValue() && contains(p.getData(), id));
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

    private void assertSummoned(int skillId) {
        Summon summon = summonOf(skillId);
        assertNotNull("summon " + skillId, summon);
        assertTrue("SUMMONED_CREATED " + skillId, sent(broadcast, OutHeader.SUMMONED_CREATED, skillId));
    }

    private void birdOut(int birdId) {
        learn(birdId);
        Summon bird = Summon.getSummonByNoCTS(chr, birdId, SLV);
        field.spawnSummonAndRemoveOld(bird);
    }

    private void assertFuryReplacesTheBird(Function<Char, Job> handler, JobEnum job, int birdId, int furyId) {
        birdOut(birdId);
        cast(handler, job, furyId);
        assertSummoned(furyId);
        assertEquals(null, summonOf(birdId));
        Summon fury = summonOf(furyId);
        assertEquals(MoveAbility.Fly, fury.getMoveAbility());
        assertEquals(AssistType.AttackCounter, fury.getAssistType());
    }

    @Test
    public void hexaFuryOfTheWildTakesPhoenixsPlace() {
        assertFuryReplacesTheBird(BowMaster::new, JobEnum.BOWMASTER, BowMaster.PHOENIX, Archer.HEXA_FURY_OF_THE_WILD_BOW);
    }

    @Test
    public void furyOfTheWildFliesAsGmsSendsIt() {
        // GMS v272: SUMMONED_CREATED 400001012 moveAbility 3 assist 7
        assertFuryReplacesTheBird(BowMaster::new, JobEnum.BOWMASTER, BowMaster.PHOENIX, Archer.FURY_OF_THE_WILD);
    }

    @Test
    public void hexaFuryOfTheWildTakesFrostpreysPlace() {
        assertFuryReplacesTheBird(Marksman::new, JobEnum.MARKSMAN, Marksman.FREEZER, Archer.HEXA_FURY_OF_THE_WILD_XBOW);
    }

    @Test
    public void hexaFuryOfTheWildTakesRavensPlace() {
        assertFuryReplacesTheBird(Pathfinder::new, JobEnum.PATHFINDER_4, Pathfinder.RAVEN,
                Archer.HEXA_FURY_OF_THE_WILD_ANCIENT_BOW);
    }

    private int leaveTypeOf(Summon summon) {
        byte[] oid = {(byte) summon.getObjectId(), (byte) (summon.getObjectId() >> 8),
                (byte) (summon.getObjectId() >> 16), (byte) (summon.getObjectId() >> 24)};
        return broadcast.stream()
                .filter(p -> p.getHeader() == OutHeader.SUMMONED_REMOVED.getValue() && contains(p.getData(), oid))
                .mapToInt(p -> p.getData()[p.getData().length - 1]).findFirst().orElse(-1);
    }

    @Test
    public void furyOfTheWildTakesTheBirdOffAsReplacedAndLeavesWithoutAnimation() {
        birdOut(BowMaster.PHOENIX);
        Summon phoenix = summonOf(BowMaster.PHOENIX);
        cast(BowMaster::new, JobEnum.BOWMASTER, Archer.FURY_OF_THE_WILD);
        // GMS v272: SUMMONED_REMOVED Phoenix leave type 18 on the cast, the Fury leave type 0 when it ends
        assertEquals(LeaveType.REPLACED.getVal(), leaveTypeOf(phoenix));
        Summon fury = summonOf(Archer.FURY_OF_THE_WILD);
        field.removeLife(fury.getObjectId(), true);
        assertEquals(LeaveType.NO_ANIMATION.getVal(), leaveTypeOf(fury));
        assertNotNull("the Phoenix comes back", summonOf(BowMaster.PHOENIX));
    }

    @Test
    public void hexaFuryOfTheWildLeavesItsFlamesToTheClient() {
        // the client plays the sweep itself (SUMMONED_AREA_NOTICE 500001025, 4000 ms) and drops on a server-made one
        int[][] cases = {{Archer.HEXA_FURY_OF_THE_WILD_BOW, BowMaster.PHOENIX, 500001025},
                {Archer.HEXA_FURY_OF_THE_WILD_XBOW, Marksman.FREEZER, 500001027}};
        for (int[] c : cases) {
            data(info(c[2], true, "time", "4"));
            birdOut(c[1]);
            cast(c[1] == BowMaster.PHOENIX ? BowMaster::new : Marksman::new,
                    c[1] == BowMaster.PHOENIX ? JobEnum.BOWMASTER : JobEnum.MARKSMAN, c[0]);
            assertSummoned(c[0]);
            assertEquals(null, summonOf(c[2]));
            assertFalse(sent(broadcast, OutHeader.SUMMONED_CREATED, c[2]));
        }
    }

    @Test
    public void theEndOfHexaFuryOfTheWildBringsBackHexaPhoenix() {
        data(info(BowMaster.HEXA_PHOENIX, true, "time", "600", "attackDelay", "3000"));
        learn(BowMaster.PHOENIX);
        birdOut(BowMaster.HEXA_PHOENIX);
        cast(BowMaster::new, JobEnum.BOWMASTER, Archer.HEXA_FURY_OF_THE_WILD_BOW);
        Summon fury = summonOf(Archer.HEXA_FURY_OF_THE_WILD_BOW);
        field.removeLife(fury.getObjectId(), true);
        assertNotNull(summonOf(BowMaster.HEXA_PHOENIX));
        assertEquals(null, summonOf(BowMaster.PHOENIX));
    }

    @Test
    public void hexaShadowWalkerHidesAndSpendsAFragmentPerLandedSkill() {
        cast(NightLord::new, JobEnum.NIGHT_LORD, Thief.HEXA_SHADOW_WALKER_NL);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option darkSight = tsm.getOption(CharacterTemporaryStat.DarkSight);
        assertEquals(Thief.HEXA_SHADOW_WALKER_NL, darkSight.rOption);
        assertTrue(sent(written, OutHeader.TEMPORARY_STAT_SET, Thief.HEXA_SHADOW_WALKER_NL));

        written.clear();
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        chr.getJobHandler().handleAttack(client, landedAttack(NightLord.QUAD_STAR));
        int fragment = Thief.HEXA_SHADOW_WALKER_NL + 1;
        assertTrue(sent(written, OutHeader.USER_BONUS_ATTACK_REQUEST, fragment));
        written.clear();
        chr.getJobHandler().handleAttack(client, landedAttack(NightLord.QUAD_STAR));
        assertFalse("one fragment per 0.3 sec", sent(written, OutHeader.USER_BONUS_ATTACK_REQUEST, fragment));
        assertEquals(Thief.HEXA_SHADOW_WALKER_NL, tsm.getOption(CharacterTemporaryStat.DarkSight).rOption);
    }

    private static AttackInfo landedAttack(int skillId) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = skillId;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = MOB_OBJ_ID;
        mai.damages = new long[]{1};
        attack.mobAttackInfo.add(mai);
        return attack;
    }

    @Test
    public void hexaPiratesBannerBuffsTheCasterAndThePartyInTheArea() {
        cast(Buccaneer::new, JobEnum.BUCCANEER, Pirate.HEXA_PIRATES_BANNER);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        assertEquals(1, areas.size());
        assertEquals(25 + SLV, tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieStatR, Pirate.HEXA_PIRATES_BANNER).nOption);
        assertEquals(25, tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieIgnoreMobpdpR, Pirate.HEXA_PIRATES_BANNER).nOption);
        assertEquals(4 + 2 * 3, tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndiePAD, Pirate.HEXA_PIRATES_BANNER).nOption);
        assertTrue(sent(written, OutHeader.TEMPORARY_STAT_SET, Pirate.HEXA_PIRATES_BANNER));

        AffectedArea banner = areas.get(0);
        banner.handleCharInside(chr);
        assertFalse("the caster's buff keeps its time out of the area",
                chr.getTemporaryStatManager().hasAffectedArea(banner));
        Char member = newChar();
        member.setField(field);
        banner.handleCharInside(member);
        TemporaryStatManager memberStats = member.getTemporaryStatManager();
        assertEquals(25, memberStats.getOptByCTSAndSkill(CharacterTemporaryStat.IndieStatR, Pirate.HEXA_PIRATES_BANNER).nOption);
        assertEquals(25, memberStats.getOptByCTSAndSkill(CharacterTemporaryStat.IndieIgnoreMobpdpR, Pirate.HEXA_PIRATES_BANNER).nOption);
    }

    @Test
    public void hexaResistanceInfantrySummonsTheSquadForEveryClass() {
        cast(Blaster::new, JobEnum.BLASTER_4, Job.HEXA_RESISTANCE_INFANTRY_BLASTER);
        cast(BattleMage::new, JobEnum.BATTLE_MAGE_4, Job.HEXA_RESISTANCE_INFANTRY_BATTLE_MAGE);
        cast(WildHunter::new, JobEnum.WILD_HUNTER_4, Job.HEXA_RESISTANCE_INFANTRY_WILD_HUNTER);
        cast(Xenon::new, JobEnum.XENON_4, Job.HEXA_RESISTANCE_INFANTRY_XENON);
        cast(Mechanic::new, JobEnum.MECHANIC_4, Job.HEXA_RESISTANCE_INFANTRY_MECHANIC);
        for (int id : new int[]{Job.HEXA_RESISTANCE_INFANTRY_BLASTER, Job.HEXA_RESISTANCE_INFANTRY_BATTLE_MAGE,
                Job.HEXA_RESISTANCE_INFANTRY_WILD_HUNTER, Job.HEXA_RESISTANCE_INFANTRY_XENON,
                Job.HEXA_RESISTANCE_INFANTRY_MECHANIC}) {
            assertSummoned(id);
            assertEquals(MoveAbility.Stop, summonOf(id).getMoveAbility());
            assertEquals(15_000, summonOf(id).getSummonTerm());
        }
    }

    private void assertMastemaMarks(Function<Char, Job> handler, JobEnum job, int defenderId, int markId) {
        cast(handler, job, defenderId);
        assertSummoned(defenderId);
        Summon mastema = summonOf(defenderId);
        mastema.onSkillUse(0, null);
        Option mark = chr.getTemporaryStatManager().getOption(CharacterTemporaryStat.MastemasMark);
        assertEquals(markId, mark.rOption);
        assertEquals(12, mark.xOption);
        assertTrue(sent(written, OutHeader.TEMPORARY_STAT_SET, markId));
    }

    @Test
    public void hexaDefenderOfTheDemonSummonsMastemaForTheDemonSlayer() {
        assertMastemaMarks(DemonSlayer::new, JobEnum.DEMON_SLAYER_4, Demon.HEXA_DEFENDER_OF_THE_DEMON_DS,
                Demon.HEXA_MASTEMAS_MARK_DS);
    }

    @Test
    public void hexaDefenderOfTheDemonSummonsMastemaForTheDemonAvenger() {
        assertMastemaMarks(DemonAvenger::new, JobEnum.DEMON_AVENGER_4, Demon.HEXA_DEFENDER_OF_THE_DEMON_DA,
                Demon.HEXA_MASTEMAS_MARK_DA);
    }
}
