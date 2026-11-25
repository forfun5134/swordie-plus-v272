package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.jobs.adventurer.Kinesis;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Kinesis's attack procs as GMS 271.5 runs them: Ultimate: Pressure opens only on an attack that lands (40 trigger
 * attacks that hit nothing opened none, 150 of 151 openings followed an attack that hit), Kinetic Combo only while a
 * monster the attack hit still stands (436 attacks that killed every monster they hit made no bombs), Concentration
 * absorbs 5% of Max MP with its level-1 effect (Kinesis Skills.txt 12:30:00.864, mp 13874 to 15177 of 26075).
 */
public class KinesisAttackProcsTest {
    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 200;
    private static final int SNAIL = 100100;
    private static final int MOB_HP = 1_000_000;
    private static final int TRIES = 60;

    private final List<String> sink = new ArrayList<>();
    private Char chr;
    private Field field;
    private int nextMobId = 1001;

    @Before
    public void aFourthJobKinesis() {
        GameDataAssume.skills();
        GameDataAssume.mobs();
        field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr = CastHarness.newChar(1, LEVEL, sink, "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.KINESIS_4.getJobId());
        AdminCommands.MaxSkills.execute(chr, new String[]{"maxskills"});
        chr.initBaseStats();
        field.getChars().add(chr);
        sink.clear();
    }

    private Mob mob() throws ReflectiveOperationException {
        CastHarness.cacheNoDrops(SNAIL);
        Mob mob = MobData.getMobDeepCopyById(SNAIL);
        mob.setPosition(new Position(50, 0));
        mob.setField(field);
        mob.setObjectId(nextMobId++);
        mob.setMaxHp(MOB_HP);
        mob.setHp(MOB_HP);
        field.addLife(mob);
        return mob;
    }

    private static MobAttackInfo hit(Mob mob, boolean dies) {
        MobAttackInfo mai = new MobAttackInfo();
        mai.mob = mob;
        mai.mobId = mob.getObjectId();
        mai.totalDamage = dies ? mob.getHp() : 1;
        mai.mobDies = dies;
        return mai;
    }

    private void attack(int skillId, MobAttackInfo... hits) {
        AttackInfo ai = new AttackInfo();
        ai.skillId = skillId;
        ai.slv = (byte) chr.getSkillLevel(skillId);
        ai.mobAttackInfo.addAll(List.of(hits));
        chr.getJobHandler().handleAttack(chr.getClient(), ai);
    }

    private long count(OutHeader header) {
        return sink.stream().filter(l -> Integer.parseInt(l.split("\t")[1]) == header.getValue()).count();
    }

    @Test
    public void pressureOpensOnlyOnAnAttackThatLands() throws ReflectiveOperationException {
        mob();
        attack(Kinesis.PSYCHIC_SPRINT);
        Assert.assertEquals(0, count(OutHeader.REGISTER_EXTRA_SKILL));
        Assert.assertFalse(chr.hasSkillOnCooldown(Kinesis.ULTIMATE_PRESSURE));

        attack(Kinesis.PSYCHIC_SPRINT, hit(mob(), false));
        Assert.assertEquals(1, count(OutHeader.REGISTER_EXTRA_SKILL));
        Assert.assertTrue(chr.hasSkillOnCooldown(Kinesis.ULTIMATE_PRESSURE));
    }

    @Test
    public void kineticComboNeedsAHitMonsterThatStillStands() throws ReflectiveOperationException {
        for (int i = 0; i < TRIES; i++) {
            mob();
            attack(Kinesis.PSYCHIC_FALL, hit(mob(), true));
        }
        Assert.assertEquals(0, count(OutHeader.CREATE_MULTIPLE_SECOND_ATOMS));

        Mob standing = mob();
        for (int i = 0; i < TRIES; i++) {
            attack(Kinesis.PSYCHIC_FALL, hit(standing, false));
        }
        Assert.assertTrue(count(OutHeader.CREATE_MULTIPLE_SECOND_ATOMS) > 0);
    }

    @Test
    public void kineticComboIgnoresSkillsOutsideItsLists() throws ReflectiveOperationException {
        Mob standing = mob();
        for (int i = 0; i < TRIES; i++) {
            attack(Kinesis.PSYCHIC_ATTACK, hit(standing, false));
        }
        Assert.assertEquals(0, count(OutHeader.CREATE_MULTIPLE_SECOND_ATOMS));
    }

    @Test
    public void concentrationAbsorbsFivePercentOfMaxMpWithItsLevelOneEffect() throws ReflectiveOperationException {
        Mob standing = mob();
        int maxMp = chr.getMaxMP();
        int rate = SkillData.getSkillInfoById(Kinesis.CONCENTRATION).getValue(SkillStat.x,
                chr.getSkillLevel(Kinesis.CONCENTRATION));
        byte[] data = UserPacket.effect(Effect.skillUse(Kinesis.CONCENTRATION, LEVEL, 1, 0)).getData();
        String effect = HexFormat.of().formatHex(data, Short.BYTES, data.length);
        for (int i = 0; i < TRIES * 2 && sink.stream().noneMatch(l -> l.endsWith("\t" + effect)); i++) {
            chr.setStat(Stat.mp, 0);
            attack(Kinesis.PSYCHIC_ATTACK, hit(standing, false));
        }
        Assert.assertTrue(sink.stream().anyMatch(l -> l.endsWith("\t" + effect)));
        Assert.assertEquals((long) maxMp * rate / 100, chr.getMP());
    }

    @Test
    public void breakthroughGivesCheckmateItsOwnUnleashCooldown() {
        Skill breakthrough = chr.getSkill(Kinesis.BREAKTHROUGH, true);
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), Kinesis.BREAKTHROUGH,
                breakthrough.getCurrentLevel(), null, new SkillUseInfo());
        Assert.assertEquals(5000, chr.getJobHandler().alterCooldownSkill(Kinesis.ULTIMATE_CHECKMATE, 1, new AttackInfo(),
                new SkillUseInfo(), SkillUseSource.AttackUseRequest));
        Assert.assertEquals(10000, chr.getJobHandler().alterCooldownSkill(Kinesis.ULTIMATE_CHECK, 1, new AttackInfo(),
                new SkillUseInfo(), SkillUseSource.AttackUseRequest));
        Assert.assertEquals(2000, chr.getJobHandler().alterCooldownSkill(Kinesis.ULTIMATE_PRESSURE, 1, new AttackInfo(),
                new SkillUseInfo(), SkillUseSource.AttackUseRequest));
    }
}
