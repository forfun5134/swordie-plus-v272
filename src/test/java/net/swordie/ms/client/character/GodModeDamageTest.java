package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/** Server-run damage (a boss's fallback attack: Char.damage of a share of max HP) and instant kills under !god. */
public class GodModeDamageTest {

    private static final int MAX_HP = 26122;
    private static final int HP = 9427;
    private static final int FALLBACK_DAM_R = 80;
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
}
