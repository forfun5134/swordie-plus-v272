package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * Freezing Crush stacks go out as ArcMage2Stack (bit 18) n next to the Speed slow: the 272 client draws Skill.wz
 * 2200011/mob/(n - 1) and tints the mob by that n (0x143ffe400, 0x144005d50) when Speed's r is an ice skill
 * (0x1411305b0 lists 2201008).
 */
public class FreezingCrushStatSetTest {

    private static final int TEST_MOB = 9999990;
    private static final int OBJECT_ID = 7;
    private static final int MASK_AT = Short.BYTES + Integer.BYTES;
    private static final int STATS_AT = MASK_AT + MobStat.LENGTH * Integer.BYTES;
    private static final int NRT_SIZE = 2 * Integer.BYTES + Short.BYTES;
    private static final int SPEED_AND_STACK_MASK = MobStat.Speed.getVal() | MobStat.ArcMage2Stack.getVal();
    private static final int COLD_BEAM_FREEZE_HALF_SECONDS = 16;

    private final List<OutPacket> broadcast = new ArrayList<>();
    private IceLightning iceLightning;
    private Mob mob;
    private Char chr;

    @Before
    public void anIceLightningWithFreezingCrush() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(new HashSet<>());
        for (int id : new int[]{IceLightning.FREEZING_CRUSH, IceLightning.COLD_BEAM, IceLightning.GLACIAL_FURY}) {
            Skill skill = SkillData.getSkillDeepCopyById(id);
            skill.setCurrentLevel(skill.getMaxLevel());
            chr.getSkills().add(skill);
        }
        MobData.addMob(new MobInfo(TEST_MOB));
        mob = new Mob(TEST_MOB);
        mob.setObjectId(OBJECT_ID);
        mob.setMaxHp(1000);
        mob.setHp(1000);
        Field field = new Field(100020000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                broadcast.add(outPacket);
            }

            @Override
            public Life getLifeByObjectID(int objectId) {
                return objectId == OBJECT_ID ? mob : null;
            }
        };
        mob.setField(field);
        chr.setField(field);
        iceLightning = new IceLightning(chr);
    }

    private void coldBeam() {
        AttackInfo ai = new AttackInfo();
        ai.skillId = IceLightning.COLD_BEAM;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mob = mob;
        mai.mobId = OBJECT_ID;
        ai.mobAttackInfo.add(mai);
        iceLightning.applyFreezingCrushOnMob(ai, IceLightning.COLD_BEAM);
    }

    private byte[] lastStatSet() {
        List<OutPacket> sets = broadcast.stream()
                .filter(p -> p.getHeader() == OutHeader.MOB_STAT_SET.getValue()).toList();
        return sets.get(sets.size() - 1).getData();
    }

    private static int intAt(byte[] b, int at) {
        return (b[at] & 0xff) | (b[at + 1] & 0xff) << 8 | (b[at + 2] & 0xff) << 16 | (b[at + 3] & 0xff) << 24;
    }

    private static int shortAt(byte[] b, int at) {
        return (short) ((b[at] & 0xff) | (b[at + 1] & 0xff) << 8);
    }

    private static void assertStacks(byte[] b, int stacks) {
        assertEquals(OBJECT_ID, intAt(b, Short.BYTES));
        assertEquals(SPEED_AND_STACK_MASK, intAt(b, MASK_AT));
        int speed = STATS_AT;
        assertEquals(-15 * stacks, intAt(b, speed));
        assertEquals(IceLightning.COLD_BEAM, intAt(b, speed + Integer.BYTES));
        assertEquals(COLD_BEAM_FREEZE_HALF_SECONDS, shortAt(b, speed + 2 * Integer.BYTES));
        int stack = speed + NRT_SIZE;
        assertEquals(stacks, intAt(b, stack));
        assertEquals(IceLightning.FREEZING_CRUSH, intAt(b, stack + Integer.BYTES));
        assertEquals(COLD_BEAM_FREEZE_HALF_SECONDS, shortAt(b, stack + 2 * Integer.BYTES));
        assertEquals(stacks, intAt(b, stack + NRT_SIZE));
    }

    @Test
    public void eachColdBeamHitSendsTheStackCountAsArcMage2Stack() {
        coldBeam();
        assertStacks(lastStatSet(), 1);
        coldBeam();
        assertStacks(lastStatSet(), 2);
        assertEquals(2, mob.getTemporaryStat().getCurrentOptionsByMobStat(MobStat.ArcMage2Stack).nOption);
    }

    @Test
    public void theStacksStopAtFive() {
        for (int i = 0; i < 7; i++) {
            coldBeam();
        }
        assertStacks(lastStatSet(), 5);
    }

    @Test
    public void glacialFuryCastLetsTheStacksReachEight() {
        // what the Glacial Fury cast puts (IceLightning#handleSkill): n = Skill.wz x
        int x = SkillData.getSkillInfoById(IceLightning.GLACIAL_FURY).getValue(SkillStat.x, 1);
        chr.getTemporaryStatManager().putCharacterStatValue(CharacterTemporaryStat.GlacialFury,
                new Option(x, IceLightning.GLACIAL_FURY, 20), true);
        for (int i = 0; i < 10; i++) {
            coldBeam();
        }
        assertStacks(lastStatSet(), 8);
    }

    @Test
    public void aLightningHitOnTheLastStackClearsBoth() {
        coldBeam();
        AttackInfo ai = new AttackInfo();
        ai.skillId = 2201005;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mob = mob;
        mai.mobId = OBJECT_ID;
        ai.mobAttackInfo.add(mai);
        iceLightning.applyFreezingCrushOnMob(ai, 2201005);
        assertFalse(mob.getTemporaryStat().hasCurrentMobStat(MobStat.ArcMage2Stack));
        assertFalse(mob.getTemporaryStat().hasCurrentMobStat(MobStat.Speed));
    }
}
