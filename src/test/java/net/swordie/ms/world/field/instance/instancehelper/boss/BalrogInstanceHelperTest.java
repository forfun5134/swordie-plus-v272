package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GMS v272 Easy Balrog: hits in the first three minutes leave every part at 100%, the sealed arm 8830013 leaves
 * as 8830008 enters 180 s after the spawn, and the HP tag 8830010 (maxHP 4787520 = 2400000 + 1152000 + 1235520)
 * falls with the body and arms.
 */
public class BalrogInstanceHelperTest {

    private static Mob mob(Field field, int templateId) {
        Mob mob = Mockito.mock(Mob.class);
        when(mob.getTemplateId()).thenReturn(templateId);
        when(mob.getField()).thenReturn(field);
        return mob;
    }

    private static Field field(Set<Mob> mobs) {
        Field field = Mockito.mock(Field.class);
        when(field.getMobs()).thenReturn(mobs);
        return field;
    }

    @Test
    public void nothingTakesDamageWhileTheSealStands() {
        Set<Mob> mobs = new HashSet<>();
        Field field = field(mobs);
        mobs.add(mob(field, BossConstants.EASY_BALROG_SEAL));
        BalrogInstanceHelper helper = new BalrogInstanceHelper();
        for (int id : new int[]{8830007, 8830009, BossConstants.EASY_BALROG_SEAL, BossConstants.EASY_BALROG_HP_TAG}) {
            assertEquals(0, helper.onMobHit(mob(field, id), null, 1000));
        }
    }

    @Test
    public void hitsLandOnceTheSealIsGone() {
        Field field = field(new HashSet<>());
        assertEquals(1000, new BalrogInstanceHelper().onMobHit(mob(field, 8830008), null, 1000));
    }

    @Test
    public void aPartsHitAlsoComesOffTheHpTag() {
        Set<Mob> mobs = new HashSet<>();
        Field field = field(mobs);
        Mob tag = mob(field, BossConstants.EASY_BALROG_HP_TAG);
        Mob body = mob(field, 8830007);
        mobs.add(tag);
        mobs.add(body);
        Char dealer = Mockito.mock(Char.class);
        BalrogInstanceHelper helper = new BalrogInstanceHelper();
        helper.onMobDamaged(body, dealer, 500);
        verify(tag).damage(dealer, 500);
        helper.onMobDamaged(mob(field, 8830011), dealer, 500);
        verify(tag, Mockito.times(1)).damage(any(), anyLong());
    }

    @Test
    public void theLastPartTakesTheHpTagWithIt() {
        Set<Mob> mobs = new HashSet<>();
        Field field = field(mobs);
        Mob tag = mob(field, BossConstants.EASY_BALROG_HP_TAG);
        when(tag.getHp()).thenReturn(7L);
        mobs.add(tag);
        Mob arm = mob(field, 8830009);
        mobs.add(arm);
        Mob body = mob(field, 8830007);
        Char dealer = Mockito.mock(Char.class);
        when(body.getMostDamageChar()).thenReturn(dealer);
        BalrogInstanceHelper helper = new BalrogInstanceHelper();
        helper.onMobDeath(field, body);
        verify(tag, never()).damage(any(), anyLong());
        mobs.remove(arm);
        helper.onMobDeath(field, body);
        verify(tag).damage(dealer, 7L);
    }

    @Test
    public void theSealFallsIntoTheLeftArm() {
        Set<Mob> mobs = new HashSet<>();
        Field field = field(mobs);
        Mob seal = mob(field, BossConstants.NORMAL_BALROG_SEAL);
        mobs.add(seal);
        BalrogInstanceHelper.breakSeal(field, seal);
        verify(seal).die(false);
        assertEquals(180, BalrogInstanceHelper.SEAL_SECONDS);
        assertTrue(BalrogInstanceHelper.isField(BossConstants.EASY_BALROG_FIELD));
    }
}
