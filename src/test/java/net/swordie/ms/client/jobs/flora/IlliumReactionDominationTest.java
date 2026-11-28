package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Reaction - Domination as GMS 272 runs it: the client fires it itself when a Radiant Orb reaches the crystal and
 * reports only the hit (In SUMMONED_ATTACK: the crystal, Elder Crystal, Reaction - Domination II). GMS answers with the
 * cooldown, an Umbral Brand stack and status effect on each monster hit, then the crystal's stage 3 reset, and sends
 * the summon no cast.
 */
public class IlliumReactionDominationTest {

    private static final int OPCODE_CHARS = 4;
    private static final int CHR_ID = 0x0095E006;
    private static final int CRYSTAL_OID = 0x000663F1;
    private static final int MOB_A = 0x007AD448;
    private static final int MOB_B = 0x007AD452;
    private static final int BRAND_LEVEL = 10;
    private static final int MAX_STACKS = 5; // Skill.wz 152120013 x
    private static final int COOLTIME_S = 4; // Skill.wz 152110002 cooltime 6-d(x/10) at level 20
    private static final String GMS_STAGE_3 = "06E09500" + "F1630600" + "03000000";

    private final List<OutPacket> broadcast = new ArrayList<>();
    private final List<String> events = new ArrayList<>();
    private Char chr;
    private Field field;
    private Illium illium;
    private Mob mobA;
    private Mob mobB;

    @Before
    public void anIlliumWithItsCrystalOut() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        field = mock(Field.class);
        when(chr.getId()).thenReturn(CHR_ID);
        when(chr.getField()).thenReturn(field);
        when(chr.hasSkill(Illium.UMBRAL_BRAND_III)).thenReturn(true);
        when(chr.getSkillLevel(Illium.UMBRAL_BRAND_III)).thenReturn(BRAND_LEVEL);
        when(chr.getSkillStatValue(SkillStat.cooltime, Illium.REACTION_DOMINATION_II)).thenReturn(COOLTIME_S);
        doAnswer(i -> {
            OutPacket p = i.getArgument(0);
            events.add(OutHeader.getOutHeaderByOp(p.getHeader()).name());
            return broadcast.add(p);
        }).when(field).broadcastPacket(any(OutPacket.class));
        doAnswer(i -> events.add("cooldown " + i.getArgument(0))).when(chr).addSkillCoolTime(anyInt(), anyInt());
        Summon crystal = new Summon(-1);
        crystal.setChr(chr);
        crystal.setObjectId(CRYSTAL_OID);
        crystal.setSkillID(Illium.DEPLOY_CRYSTAL);
        when(field.getSummons()).thenReturn(Set.of(crystal));
        mobA = mob(MOB_A);
        mobB = mob(MOB_B);
        illium = new Illium(chr);
    }

    private Mob mob(int oid) {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getObjectId()).thenReturn(oid);
        when(mob.getField()).thenReturn(field);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(field.getLifeByObjectID(Mob.class, oid)).thenReturn(mob);
        return mob;
    }

    private static AttackInfo domination(int... mobs) {
        AttackInfo ai = new AttackInfo();
        ai.skillId = Illium.DEPLOY_CRYSTAL;
        ai.summonSpecialSkillId = Illium.REACTION_DOMINATION_II;
        for (int oid : mobs) {
            MobAttackInfo mai = new MobAttackInfo();
            mai.mobId = oid;
            ai.mobAttackInfo.add(mai);
        }
        return ai;
    }

    private static int stacks(Mob mob) {
        MobTemporaryStat mts = mob.getTemporaryStat();
        return mts.hasCurrentMobStat(MobStat.UmbralBrand)
                ? mts.getCurrentOptionsByMobStat(MobStat.UmbralBrand).nOption : 0;
    }

    private static String body(OutPacket p) {
        return PacketBytes.hex(p).replace(" ", "").substring(OPCODE_CHARS);
    }

    @Test
    public void dominationHitAnswersLikeGms() {
        illium.onCrystalAttack(domination(MOB_A, MOB_B));

        verify(chr).addSkillCoolTime(Illium.REACTION_DOMINATION_II, COOLTIME_S * 1000);
        String brand = OutHeader.MOB_STAT_SET.name();
        String effect = OutHeader.MOB_STATUS_EFFECT_BY_SKILL.name();
        Assert.assertEquals(List.of("cooldown " + Illium.REACTION_DOMINATION_II, brand, effect, brand, effect,
                OutHeader.SUMMONED_UPGRADE_STAGE.name()), events);
        OutPacket reset = broadcast.get(4);
        Assert.assertEquals(OutHeader.SUMMONED_UPGRADE_STAGE.getValue(), reset.getHeader());
        Assert.assertEquals(GMS_STAGE_3, body(reset));
        Assert.assertEquals(1, stacks(mobA));
        Assert.assertEquals(1, stacks(mobB));
        // the client fired it: no cast for the crystal
        verify(chr, never()).write(any(OutPacket.class));
    }

    @Test
    public void eachDominationAddsAStackUpToFive() {
        for (int hit = 1; hit <= MAX_STACKS + 2; hit++) {
            illium.onCrystalAttack(domination(MOB_A));
            Assert.assertEquals("after hit " + hit, Math.min(hit, MAX_STACKS), stacks(mobA));
        }
        Assert.assertEquals(0, stacks(mobB));
    }

    @Test
    public void dominationWithoutABrandSkillStillCoolsDownAndResets() {
        when(chr.hasSkill(Illium.UMBRAL_BRAND_III)).thenReturn(false);
        illium.onCrystalAttack(domination(MOB_A));
        verify(chr).addSkillCoolTime(eq(Illium.REACTION_DOMINATION_II), anyInt());
        Assert.assertEquals(0, stacks(mobA));
        Assert.assertEquals(1, broadcast.size());
        Assert.assertEquals(GMS_STAGE_3, body(broadcast.get(0)));
    }
}
