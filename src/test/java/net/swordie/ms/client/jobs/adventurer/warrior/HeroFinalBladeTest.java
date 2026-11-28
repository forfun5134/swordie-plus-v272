package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.HeroAuraBladeAdv;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.HeroAuraBladeStack;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * HEXA Beam Blade (v272 Skill.wz 114.img 1141003: w 2 charges, s 2 s window) opens the Final Blade (1141004) window.
 * A cast is one shoot object request and one attack request per blade that hits; the charge goes with the request.
 * The v272 client casts Beam Blade as Final Blade while HeroAuraBladeAdv's n is above 0 (0x144504deb) and swaps the
 * icon only when its r is Final Blade (0x145b70fb2); the charge count it shows is HeroAuraBladeStack's n (0x143c3152f).
 */
public class HeroFinalBladeTest {

    private static final int LEVEL = 30;
    private static final short SIXTH_JOB_CHARACTER_LEVEL = 270;
    private static final int CHARGES = 2;
    private static final int WINDOW_SECONDS = 2;
    // One shoot object request (952) and five attack requests (272) for one cast
    private static final int BLADE_HITS = 5;

    private Char chr;
    private Hero hero;
    private Client client;
    private SkillInfo savedInfo;
    private java.lang.reflect.Field offsets;
    private Object savedOffsets;
    private final List<OutPacket> sent = new ArrayList<>();

    @SuppressWarnings("unchecked")
    @Before
    public void aHeroWithHexaBeamBlade() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = SkillOffsets.real();
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        testOffsets.put(Hero.HEXA_BEAM_BLADE, 0);
        offsets.set(null, testOffsets);
        savedInfo = SkillData.getSkillInfos().get(Hero.HEXA_BEAM_BLADE);
        SkillInfo si = new SkillInfo();
        si.setSkillId(Hero.HEXA_BEAM_BLADE);
        si.setMaxLevel(LEVEL);
        si.getSkillStatInfo().put(SkillStat.w, String.valueOf(CHARGES));
        si.getSkillStatInfo().put(SkillStat.s, String.valueOf(WINDOW_SECONDS));
        SkillData.getSkillInfos().put(Hero.HEXA_BEAM_BLADE, si);

        chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        hero = new Hero(chr);
        chr.setJobHandler(hero);
        // after the handler: a Hero-job handler starts its timers when made
        chr.getAvatarData().getCharacterStat().setJob(JobConstants.JobEnum.HERO.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(SIXTH_JOB_CHARACTER_LEVEL);
        Skill beamBlade = new Skill();
        beamBlade.setSkillId(Hero.HEXA_BEAM_BLADE);
        beamBlade.setCurrentLevel(LEVEL);
        chr.getSkills().add(beamBlade);
        chr.setField(new Field(100000000));
        chr.setPosition(new Position(0, 0));
        client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
    }

    @After
    public void restore() throws Exception {
        offsets.set(null, savedOffsets);
        if (savedInfo == null) {
            SkillData.getSkillInfos().remove(Hero.HEXA_BEAM_BLADE);
        } else {
            SkillData.getSkillInfos().put(Hero.HEXA_BEAM_BLADE, savedInfo);
        }
    }

    private TemporaryStatManager tsm() {
        return chr.getTemporaryStatManager();
    }

    private int charges() {
        return tsm().hasStat(HeroAuraBladeStack) ? tsm().getOption(HeroAuraBladeStack).nOption : 0;
    }

    private void attack(int skillId) {
        AttackInfo ai = new AttackInfo();
        ai.skillId = skillId;
        ai.slv = LEVEL;
        hero.handleAttack(client, ai);
    }

    /** A cast as the 272 client sends it: one SHOOT_OBJECT_CREATE_REQUEST, then one USER_MELEE_ATTACK per blade that hits */
    private void castBeamBlade() {
        ShootObjectSkillInfo sosi = new ShootObjectSkillInfo(chr);
        sosi.setSkillId(Hero.HEXA_BEAM_BLADE);
        sosi.setSlv(LEVEL);
        hero.handleShootObj(chr, sosi);
        for (int hit = 0; hit < BLADE_HITS; hit++) {
            attack(Hero.HEXA_BEAM_BLADE);
        }
    }

    private boolean finalBladeAccepted() {
        return chr.payForSkill(Hero.FINAL_BLADE, LEVEL, new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.AttackUseRequest);
    }

    @Test
    public void oneCastSpendsOneChargeHoweverManyBladesHit() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        castBeamBlade();
        assertEquals(CHARGES - 1, charges());
        castBeamBlade();
        assertEquals(0, charges());
    }

    @Test
    public void beamBladeAttackRequestsAloneSpendNothing() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        attack(Hero.HEXA_BEAM_BLADE);
        assertEquals(CHARGES, charges());
        assertFalse(tsm().hasStat(HeroAuraBladeAdv));
    }

    @Test
    public void finalBladeIsRefusedWithoutTheWindow() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        assertEquals(CHARGES, charges());
        assertFalse(finalBladeAccepted());
    }

    @Test
    public void beamBladeSpendsAChargeAndOpensTheWindowNamingFinalBlade() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        castBeamBlade();
        assertEquals(CHARGES - 1, charges());
        Option window = tsm().getOption(HeroAuraBladeAdv);
        assertTrue(tsm().hasStat(HeroAuraBladeAdv));
        assertEquals(1, window.nOption);
        assertEquals(Hero.FINAL_BLADE, window.rOption);
        assertEquals(WINDOW_SECONDS * 1000, window.tOption);
    }

    @Test
    public void finalBladeSpendsAChargeAndClosesTheWindow() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        castBeamBlade();
        assertTrue(finalBladeAccepted());
        attack(Hero.FINAL_BLADE);
        assertEquals(0, charges());
        assertFalse(tsm().hasStat(HeroAuraBladeAdv));
    }

    @Test
    public void finalBladeCannotBeCastAgainAtOneCharge() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        castBeamBlade();
        assertEquals(1, charges());
        int cast = 0;
        for (int tries = 0; tries < 3; tries++) {
            if (finalBladeAccepted()) {
                attack(Hero.FINAL_BLADE);
                cast++;
            }
        }
        assertEquals(1, cast);
        assertEquals(0, charges());
        assertFalse(finalBladeAccepted());
    }

    @Test
    public void theLastChargeOpensNoWindow() {
        hero.increaseBeamBlade();
        castBeamBlade();
        assertEquals(0, charges());
        assertFalse(tsm().hasStat(HeroAuraBladeAdv));
        assertFalse(finalBladeAccepted());
    }

    @Test
    public void aFinalBladeArrivingJustAfterTheWindowStillCounts() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        castBeamBlade();
        long end = hero.finalBladeWindowEnd();
        assertTrue(hero.finalBladeOpenAt(end));
        assertTrue(hero.finalBladeOpenAt(end + Hero.FINAL_BLADE_LATE_MS));
    }

    @Test
    public void theWindowExpiresAfterTheGrace() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        castBeamBlade();
        assertFalse(hero.finalBladeOpenAt(hero.finalBladeWindowEnd() + Hero.FINAL_BLADE_LATE_MS + 1));
    }

    @Test
    public void aNewBeamBladeOpensANewWindowAfterOneExpired() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        castBeamBlade();
        long expired = hero.finalBladeWindowEnd() + Hero.FINAL_BLADE_LATE_MS + 1;
        assertFalse(hero.finalBladeOpenAt(expired));
        hero.increaseBeamBlade();
        castBeamBlade();
        assertEquals(CHARGES - 1, charges());
        assertTrue(tsm().hasStat(HeroAuraBladeAdv));
        assertTrue(finalBladeAccepted());
        attack(Hero.FINAL_BLADE);
        assertEquals(0, charges());
        assertFalse(finalBladeAccepted());
    }

    private long sentWith(OutHeader header) {
        return sent.stream().filter(p -> p.getHeader() == header.getValue()).count();
    }

    /** STACK_OVER_TIME_SKILL_INCREASE_REQUEST as the 272 client sends it: 4 skill, 4, 4 -1 */
    private static InPacket stackRequest(int skillId) {
        return new InPacket(ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(skillId).putInt(0).putInt(-1).array());
    }

    @Test
    public void aChargeRequestGetsOneStackResultAsOnGms() {
        JobSkillHandler.handleStackOverTimeSkillIncreaseRequest(chr, stackRequest(Hero.HEXA_BEAM_BLADE));
        assertEquals(1, charges());
        assertEquals(1, sentWith(OutHeader.STACK_OVER_TIME_SKILL_RESULT));
    }

    @Test
    public void chargingAndCastingSendNoPacketTheClientLacks() {
        hero.increaseBeamBlade();
        hero.increaseBeamBlade();
        castBeamBlade();
        attack(Hero.FINAL_BLADE);
        hero.fillStacksOnWaitingRoomEntry();
        assertEquals(0, sentWith(OutHeader.STACK_SKILL_REQUEST_RESULT));
    }
}
