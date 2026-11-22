package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Phase 2 keeps the Frenzy's hidden attacker (the forms' MobSkill 268 multipleStrike refMobID) on the field, as phase 1
 * keeps the hidden Kalos beside the boss (GMS Ren.txt 20:12:54.987, both enter together): the 272 client strikes the
 * Frenzy as that mob, looked up in the field's mob pool (0x1431b2840 -> 0x1440d5d40), and without it no dome strike
 * plays while the form is gone.
 */
public class KalosFrenzyAttackerTest {

    private static final int NORMAL = 1;
    private static final int EXTREME = 3;
    private static final long BODY_HP = 1_000_000L;

    private final List<Integer> spawned = Collections.synchronizedList(new ArrayList<>());
    private final Set<Mob> mobs = ConcurrentHashMap.newKeySet();
    private final AtomicInteger objectIds = new AtomicInteger(1_000);
    private KalosInstanceHelper helper;

    private void phaseTwo(int mode) throws Exception {
        Field field = new Field(BossConstants.KALOS_P2_FIELDS[mode]) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public Set<Mob> getMobs() {
                return mobs;
            }

            @Override
            public Mob spawnMob(int id, int x, int y, boolean respawnable, long hp) {
                spawned.add(id);
                Mob mob = mock(Mob.class);
                when(mob.getTemplateId()).thenReturn(id);
                when(mob.getObjectId()).thenReturn(objectIds.incrementAndGet());
                when(mob.getMaxHp()).thenReturn(BODY_HP);
                when(mob.getHp()).thenReturn(BODY_HP);
                mobs.add(mob);
                return mob;
            }
        };
        Instance instance = mock(Instance.class);
        when(instance.getProperty(BossConstants.KALOS_MODE_KEY)).thenReturn(mode);
        when(instance.getField(anyInt())).thenReturn(field);
        helper = new KalosInstanceHelper();
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(helper, instance);
        java.lang.reflect.Field fieldId = KalosInstanceHelper.class.getDeclaredField("fieldId");
        fieldId.setAccessible(true);
        call("mode");
        fieldId.setInt(helper, BossConstants.KALOS_P2_FIELDS[mode]);
    }

    private void call(String name) throws Exception {
        Method m = KalosInstanceHelper.class.getDeclaredMethod(name);
        m.setAccessible(true);
        m.invoke(helper);
    }

    private long spawnedOf(int templateId) {
        return spawned.stream().filter(id -> id == templateId).count();
    }

    @Test
    public void phaseTwoEntersTheBodyTheAttackerAndTheFirstForm() throws Exception {
        phaseTwo(NORMAL);
        call("startPhase2");

        assertEquals(List.of(BossConstants.KALOS_P2_BODY[NORMAL], BossConstants.KALOS_P2_FRENZY_MOB[NORMAL],
                BossConstants.KALOS_P2_FIRST_FORM[NORMAL]), spawned);
        assertEquals(8880807, BossConstants.KALOS_P2_FRENZY_MOB[NORMAL]);
    }

    @Test
    public void extremeUsesTheAttackerItsFormsName() throws Exception {
        phaseTwo(EXTREME);
        call("startPhase2");

        assertEquals(1, spawnedOf(8880807));
        assertEquals(1, spawnedOf(BossConstants.KALOS_P2_BODY[EXTREME]));
    }

    @Test
    public void theAttackerIsNotDoubledWhileItIsThere() throws Exception {
        phaseTwo(NORMAL);
        call("startPhase2");
        call("spawnFrenzyAttacker");
        call("spawnFrenzyAttacker");

        assertEquals(1, spawnedOf(BossConstants.KALOS_P2_FRENZY_MOB[NORMAL]));
    }

    @Test
    public void aKilledAttackerIsBackForTheNextFrenzy() throws Exception {
        phaseTwo(NORMAL);
        call("startPhase2");
        for (Mob mob : mobs) {
            if (mob.getTemplateId() == BossConstants.KALOS_P2_FRENZY_MOB[NORMAL]) {
                when(mob.isDead()).thenReturn(true);
            }
        }
        call("spawnFrenzyAttacker");

        assertEquals(2, spawnedOf(BossConstants.KALOS_P2_FRENZY_MOB[NORMAL]));
        assertTrue(mobs.stream().anyMatch(m -> m.getTemplateId() == BossConstants.KALOS_P2_FRENZY_MOB[NORMAL]
                && !m.isDead()));
    }
}
