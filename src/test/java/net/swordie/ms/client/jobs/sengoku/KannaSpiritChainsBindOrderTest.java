package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Spirit Chains in the GMS v271 casts (17 of them, e.g. Full Clear Lucid and Will Easy Mode.txt 16:04:40.037): the
 * packets after the attack are COOLTIME (0x056E), the HP indicator when the HP changed (0x06C4), MOB_BIND_REGISTER
 * (0x06DD), MOB_FREEZE_EFFECT (0x0722), MOB_STAT_SET (0x06BA), EFFECT (0x04D6). The server's HP indicator goes out
 * with the attack's damage, so the bind waits for afterAttackDamage. The bind register says 100000 ms (GMS: 9 of 19
 * registers; the others 102000-105000), where every other bind says 120000.
 */
public class KannaSpiritChainsBindOrderTest {

    private static final int MOB_OID = 0x0124C1B8;
    private Field field;
    private java.lang.reflect.Field offsets;
    private Object savedOffsets;
    private Kanna kanna;
    private Client client;
    private AttackInfo ai;

    @Before
    @SuppressWarnings("unchecked")
    public void cast() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = offsets.get(null);
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        testOffsets.put(Kanna.SPIRIT_CHAINS, 0);
        offsets.set(null, testOffsets);
        SkillInfo si = new SkillInfo();
        si.setSkillId(Kanna.SPIRIT_CHAINS);
        si.setRootId(Kanna.SPIRIT_CHAINS / 10000);
        si.setMaxLevel(10);
        si.getSkillStatInfo().put(SkillStat.time, "10");
        SkillData.getSkillInfos().put(Kanna.SPIRIT_CHAINS, si);
        Char chr = mock(Char.class);
        field = mock(Field.class);
        Mob mob = mock(Mob.class);
        when(mob.getHp()).thenReturn(0L); // dead: nothing to bind, the test only watches when the field is asked
        when(field.getLifeByObjectID(anyInt())).thenReturn(mob);
        when(chr.getField()).thenReturn(field);
        kanna = new Kanna(chr);
        client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        ai = new AttackInfo();
        ai.skillId = Kanna.SPIRIT_CHAINS;
        ai.slv = 10;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = MOB_OID;
        ai.mobAttackInfo.add(mai);
    }

    @After
    public void restore() throws Exception {
        offsets.set(null, savedOffsets);
        SkillData.getSkillInfos().remove(Kanna.SPIRIT_CHAINS);
    }

    @Test
    public void theBindWaitsForTheDamage() {
        kanna.handleAttack(client, ai);
        verify(field, never()).getLifeByObjectID(anyInt());
        kanna.afterAttackDamage(client, ai);
        verify(field).getLifeByObjectID(MOB_OID);
    }

    @Test
    public void otherSkillsAreNotBoundAfterTheDamage() {
        ai.skillId = Kanna.HEART_WRECK_TALISMAN_ATTACK;
        kanna.afterAttackDamage(client, ai);
        verify(field, never()).getLifeByObjectID(anyInt());
    }

    @Test
    public void theBindRegisterSays100000ForSpiritChains() throws Exception {
        var bindTime = MobTemporaryStat.class.getDeclaredMethod("bindTime", int.class, long.class);
        bindTime.setAccessible(true);
        Assert.assertEquals(100000L, bindTime.invoke(null, Kanna.SPIRIT_CHAINS, 0L));
        Assert.assertEquals(120000L, bindTime.invoke(null, 1001005, 0L));
        Assert.assertEquals(5000L, bindTime.invoke(null, Kanna.SPIRIT_CHAINS, 5000L));
    }
}
