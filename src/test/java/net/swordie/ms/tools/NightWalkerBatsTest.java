package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.cygnus.NightWalker;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.Summon;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class NightWalkerBatsTest {
    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 200;
    private static final int ENHANCED_EVERY = 5;
    private static final int HEXA_NODE_MAX_LEVEL = 30;

    private final List<String> sink = new ArrayList<>();
    private Char chr;
    private Field field;

    @Before
    public void aNightWalkerWithBothBatToggles() {
        GameDataAssume.skills();
        GameDataAssume.fields();
        GameDataAssume.mobs();
        field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr = CastHarness.newChar(1, LEVEL, sink, "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.NIGHT_WALKER_4.getJobId());
        AdminCommands.MaxSkills.execute(chr, new String[]{"maxskills"});
        chr.initBaseStats();
        field.getChars().add(chr);
        chr.getJobHandler().onWarp(null, field);
        sink.clear();
    }

    private void cast(int skillId) {
        Skill skill = chr.getSkill(skillId, true);
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), skillId, skill.getCurrentLevel(), null,
                new SkillUseInfo());
    }

    private List<Integer> spawnedSkills() {
        return field.getSummons().stream().map(Summon::getSkillID).collect(Collectors.toList());
    }

    @Test
    public void everyFifthBatIsTheEnhancedOne() {
        cast(NightWalker.SHADOW_BAT);
        for (int i = 0; i < ENHANCED_EVERY; i++) {
            cast(NightWalker.SHADOW_BAT_SKILL);
        }
        List<Integer> skills = spawnedSkills();
        Assert.assertEquals(ENHANCED_EVERY, skills.size());
        Assert.assertEquals(ENHANCED_EVERY - 1, skills.stream().filter(NightWalker::isShadowBatSummon).count());
        Assert.assertEquals(1, skills.stream().filter(id -> id == NightWalker.ENHANCED_BAT).count());
    }

    @Test
    public void everyNewBatIsFollowedByTheBatToggleSet() {
        cast(NightWalker.SHADOW_BAT);
        sink.clear();
        cast(NightWalker.SHADOW_BAT_SKILL);
        List<Integer> ops = sink.stream().map(l -> Integer.parseInt(l.split("\t")[1])).collect(Collectors.toList());
        int created = ops.indexOf((int) OutHeader.SUMMONED_CREATED.getValue());
        Assert.assertTrue(created >= 0);
        Assert.assertEquals((int) OutHeader.TEMPORARY_STAT_SET.getValue(),
                (int) ops.get(created + 1));
    }

    @Test
    public void theEnhancedBatsExplosionIsRegisteredAsGmsSendsIt() {
        ExtraSkillInfo explosion = new ExtraSkillInfo(NightWalker.ENHANCED_BAT_EXPLOSION, new Position(324, -42), false, 0, 1)
                .withoutFacing();
        explosion.targetMobIds = List.of(0x01D3D2D5);
        explosion.sequence = 1;
        PacketBytes.assertBytes("A205524DD7000100000000003C51D700"
                        + "44010000D6FFFFFF0000000000000100"
                        + "0000FFFFFFFF0000000001000000D5D2"
                        + "D3010000000000000000010000000000"
                        + "000000000000000000000000000000",
                FieldPacket.registerExtraSkill(NightWalker.ENHANCED_BAT_ATOM, explosion));
    }

    @Test
    public void theEnhancedBatBouncesWithTheFromMobSkillId() throws ReflectiveOperationException {
        final int template = 100100;
        for (int oid : new int[]{1001, 1002}) {
            CastHarness.cacheNoDrops(template);
            Mob mob = MobData.getMobDeepCopyById(template);
            mob.setPosition(new Position(oid, 0));
            mob.setField(field);
            mob.setObjectId(oid);
            field.addLife(mob);
        }
        ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), ForceAtomEnum.NIGHT_WALKER_BAT_ENHANCED.getInc(),
                1, 5, 0, 500, 0, 0, 0, new Position());
        ForceAtom fa = new ForceAtom(false, 0, chr.getId(), ForceAtomEnum.NIGHT_WALKER_BAT_ENHANCED, true, 1001,
                NightWalker.ENHANCED_BAT_ATOM, fai, new Rect(), 0, 0, new Position(), 0, new Position(), 0);
        chr.createForceAtom(fa);
        ForceAtom bounced = fa.recreate(fai.getKey(), chr, 1001, new Position(1001, 0));
        Assert.assertNotNull(bounced);
        Assert.assertEquals(NightWalker.ENHANCED_BAT_FROM_MOB_ATOM, bounced.getSkillId());
    }

    @Test
    public void aMarkOfDarknessIsOnlyTheStatSet() throws ReflectiveOperationException {
        final int template = 100100;
        CastHarness.cacheNoDrops(template);
        Mob mob = MobData.getMobDeepCopyById(template);
        mob.setPosition(new Position(0, 0));
        mob.setField(field);
        mob.setObjectId(1001);
        field.addLife(mob);
        Option mark = new Option();
        mark.nOption = 1;
        mark.rOption = NightWalker.DARK_ELEMENTAL;
        mark.tOption = 1;
        sink.clear();
        mob.getTemporaryStat().addStatOptionsAndBroadcast(chr, MobStat.ElementDarkness, mark);
        List<Integer> ops = sink.stream().map(l -> Integer.parseInt(l.split("	")[1])).collect(Collectors.toList());
        Assert.assertEquals(List.of((int) OutHeader.MOB_STAT_SET.getValue()), ops);
    }

    @Test
    public void eachHexaToggleSpawnsItsHexaBat() {
        // what the HEXA node gives (Etc.wz HexaCore.img coreData/20000069 connectSkill): only the two toggles
        chr.addSkill(NightWalker.HEXA_SHADOW_BAT, 1, HEXA_NODE_MAX_LEVEL);
        chr.addSkill(NightWalker.HEXA_RAVENOUS_BAT, 1, HEXA_NODE_MAX_LEVEL);
        int[][] toggleAndBat = {
                {NightWalker.HEXA_SHADOW_BAT, NightWalker.HEXA_SHADOW_BAT_SKILL},
                {NightWalker.SHADOW_BAT, NightWalker.HEXA_SHADOW_BAT_SKILL},
                {NightWalker.HEXA_RAVENOUS_BAT, NightWalker.HEXA_RAVENOUS_BAT_SKILL},
                {NightWalker.RAVENOUS_BAT, NightWalker.HEXA_RAVENOUS_BAT_SKILL},
        };
        for (int[] pair : toggleAndBat) {
            cast(pair[0]);
            cast(NightWalker.SHADOW_BAT_SKILL);
            Assert.assertEquals("toggle " + pair[0], List.of(pair[1]), spawnedSkills());
            cast(pair[0]);
            Assert.assertTrue("toggle " + pair[0] + " off", spawnedSkills().isEmpty());
        }
    }
}
