package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieNotDamaged;

/** Server-run damage (a boss's fallback attack: Char.damage of a share of max HP) and instant kills under !god. */
public class GodModeDamageTest {

    private static final int MAX_HP = 26122;
    private static final int HP = 9427;
    private static final int FALLBACK_DAM_R = 80;
    private static final String[] GOD_COMMAND = {"!god"};
    private static final int SKILL_INVINCIBILITY_SECONDS = 60;
    /** Job.alterHeal's answer for a heal it leaves as it is. */
    private static final int UNCHANGED_HEAL = -1;

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private final Job job = Mockito.mock(Job.class);
    private final AtomicInteger deaths = new AtomicInteger();

    private Char character(boolean god) {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public int getMaxHP() {
                return MAX_HP;
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }

            @Override
            public Job getJobHandler() {
                return job;
            }

            @Override
            public void die() {
                deaths.incrementAndGet();
                if (isGodMode()) {
                    super.die();
                }
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setStat(Stat.mhp, MAX_HP);
        chr.setStat(Stat.hp, HP);
        chr.setInvincible(god);
        sent.clear();
        Mockito.clearInvocations(job);
        Mockito.when(job.alterHeal(Mockito.anyInt(), Mockito.anyInt(), Mockito.anyInt())).thenReturn(UNCHANGED_HEAL);
        return chr;
    }

    @Test
    public void aFallbackHitOnGodTakesNoHp() {
        Char chr = character(true);
        chr.damage(Math.max(1, chr.getHPPerc(FALLBACK_DAM_R)), true);
        Assert.assertEquals(HP, chr.getHP());
        Assert.assertTrue(sent.isEmpty());
        Mockito.verifyNoInteractions(job);
    }

    @Test
    public void aFallbackHitWithoutGodGoesToTheHit() {
        Char chr = character(false);
        int damage = Math.max(1, chr.getHPPerc(FALLBACK_DAM_R));
        chr.damage(damage, true);
        ArgumentCaptor<HitInfo> hit = ArgumentCaptor.forClass(HitInfo.class);
        Mockito.verify(job).handleHit(Mockito.<Client>isNull(), hit.capture());
        Assert.assertEquals(damage, hit.getValue().hpDamage);
        Assert.assertEquals(1, sent.size());
        Assert.assertEquals(OutHeader.EFFECT.getValue(), sent.get(0).getHeader());
    }

    @Test
    public void aKillingHitOnGodTakesNoHp() {
        Char chr = character(true);
        Assert.assertFalse(chr.takeHitDamage(MAX_HP));
        Assert.assertEquals(HP, chr.getHP());
        Assert.assertTrue(sent.isEmpty());
    }

    @Test
    public void aKillingHitWithoutGodStillKills() {
        Char chr = character(false);
        Assert.assertTrue(chr.takeHitDamage(MAX_HP));
        Assert.assertEquals(0, chr.getHP());
    }

    @Test
    public void aLethalHpCostOnGodLeavesHpAndNoDeath() {
        Char chr = character(true);
        chr.heal(-MAX_HP, false, false);
        Assert.assertEquals(1, chr.getHP());
        Assert.assertEquals(0, deaths.get());
    }

    @Test
    public void aLethalHpCostWithoutGodStillKills() {
        Char chr = character(false);
        chr.heal(-MAX_HP, false, false);
        Assert.assertEquals(0, chr.getHP());
        Assert.assertEquals(1, deaths.get());
    }

    @Test
    public void anInstantKillOnGodIsNoDeath() {
        Char chr = character(true);
        chr.die();
        Assert.assertEquals(HP, chr.getHP());
        Assert.assertTrue(sent.isEmpty());
    }

    @Test
    public void godGoesOnBesideASkillsInvincibilityAndOffWithoutTakingIt() {
        Char chr = character(false);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option skill = new Option(1, HexaSkillHandler.SOL_HECATE_CHARON, SKILL_INVINCIBILITY_SECONDS);
        tsm.putCharacterStatValue(IndieNotDamaged, skill, true);
        AdminCommands.Invincible.execute(chr, GOD_COMMAND);
        Assert.assertTrue(chr.isGodMode());
        AdminCommands.Invincible.execute(chr, GOD_COMMAND);
        Assert.assertFalse(chr.isGodMode());
        Assert.assertSame(skill, tsm.getOptByCTSAndSkill(IndieNotDamaged, HexaSkillHandler.SOL_HECATE_CHARON));
    }

    @Test
    public void godEndsWhenTheClientsBuffEndsSoBothSidesTakeHitsAgain() {
        Char chr = character(true);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.removeIndieStat(IndieNotDamaged, tsm.getOptByCTSAndSkill(IndieNotDamaged, Char.GOD_MODE_BUFF_ID));
        Assert.assertFalse(chr.isGodMode());
        Assert.assertFalse(chr.isInvincible());
        Assert.assertTrue(chr.takeHitDamage(MAX_HP));
        AdminCommands.Invincible.execute(chr, GOD_COMMAND);
        Assert.assertTrue("!god puts it back on instead of turning the stale flag off", chr.isGodMode());
    }
}
