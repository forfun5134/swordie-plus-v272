package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * Limbo's second and third client phases (Specter C, then Specter D) fight for the holder 8881335. The client drops a
 * boss bar whose Mob.wz template has no hpTagColor / hpTagBgcolor, and Specters C (8881313) and D (8881315) have none,
 * so the bar goes out under the holder (tag color 1 / 5); UI.wz MobGage has no icon for 8881335, so the client draws
 * its stock icon there, as it does for every tagged Limbo phase 2 mob.
 */
public class LimboBossBarTest {
    private static final int NORMAL = 0;
    private static final int SPECTER_C_STAGE = 1;
    private static final int SPECTER_D_STAGE = 2;
    private static final int SPECTER_A = 8881300;
    private static final int TEST_SUBJECT_AB = 8881306;
    private static final int SPECTER_C = 8881313;
    private static final int SPECTER_D = 8881315;
    private static final int TEST_SUBJECT_CD = 8881335;
    private static final int TAG_COLOR = 1;
    private static final int TAG_BG_COLOR = 5;
    private static final long FULL_BAR = 2_100_000_000L;

    private final Set<Mob> mobs = ConcurrentHashMap.newKeySet();
    private Field field;
    private LimboInstanceHelper helper;

    @Before
    public void setUp() throws Exception {
        field = mock(Field.class);
        when(field.getMobs()).thenReturn(mobs);
        Instance instance = mock(Instance.class);
        when(instance.getProperty(BossConstants.LIMBO_MODE_KEY)).thenReturn(NORMAL);
        when(instance.getField(anyInt())).thenReturn(field);
        helper = new LimboInstanceHelper();
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(helper, instance);
    }

    private static Mob mob(int templateId, int tagColor, long hp) {
        MobInfo info = mock(MobInfo.class);
        when(info.isBoss()).thenReturn(true);
        when(info.getHpTagColor()).thenReturn(tagColor);
        when(info.getHpTagBgcolor()).thenReturn(tagColor == 0 ? 0 : TAG_BG_COLOR);
        Mob mob = spy(new Mob(templateId));
        doReturn(info).when(mob).getMobInfo();
        mob.setMaxHp(hp);
        mob.setHp(hp);
        return mob;
    }

    /** Starts a stage with the given holder and form ids as the field's mobs, and returns the holder. */
    private Mob startStage(int index, int holderId, int formId, int formTagColor) throws Exception {
        StagedBossHelper.Stage s = helper.stages()[index];
        when(field.getId()).thenReturn(s.fieldId());
        var stage = StagedBossHelper.class.getDeclaredField("stage");
        stage.setAccessible(true);
        stage.setInt(helper, index);
        Mob holder = mob(holderId, TAG_COLOR, s.hp());
        Mob form = mob(formId, formTagColor, s.hp());
        doAnswer(inv -> {
            mobs.add(holder);
            return holder;
        }).when(field).spawnMob(eq(holderId), anyInt(), anyInt(), anyBoolean(), anyLong(), anyInt(), anyInt(),
                anyBoolean());
        doAnswer(inv -> {
            mobs.add(form);
            return form;
        }).when(field).spawnMob(eq(formId), anyInt(), anyInt(), anyBoolean(), anyLong());
        helper.spawnStage(index);
        return holder;
    }

    @Test
    public void specterCsBarIsTheHoldersWithItsColorsAndHp() throws Exception {
        Mob holder = startStage(SPECTER_C_STAGE, TEST_SUBJECT_CD, SPECTER_C, 0);
        holder.setHp(holder.getMaxHp() / 2);

        List<FieldEffect> tags = holder.hpTags();

        assertEquals(1, tags.size());
        assertEquals(TEST_SUBJECT_CD, tags.get(0).getArg1());
        assertEquals(FULL_BAR / 2, tags.get(0).getArg7(), 1);
        assertEquals(FULL_BAR, tags.get(0).getArg8());
        assertEquals(TAG_COLOR, tags.get(0).getArg4());
        assertEquals(TAG_BG_COLOR, tags.get(0).getArg5());
    }

    @Test
    public void specterDsBarIsTheHolders() throws Exception {
        Mob holder = startStage(SPECTER_D_STAGE, TEST_SUBJECT_CD, SPECTER_D, 0);

        List<FieldEffect> tags = holder.hpTags();

        assertEquals(1, tags.size());
        assertEquals(TEST_SUBJECT_CD, tags.get(0).getArg1());
        assertEquals(TAG_COLOR, tags.get(0).getArg4());
    }

    /**
     * The bar goes out on an HP change, as GMS sends its first Limbo tag right after the first hit, not at the spawn:
     * a hit on Specter C goes to the holder through HpLinkMob, and the holder stays the bar's face.
     */
    @Test
    public void aHitOnSpecterCIsTaggedUnderTheHolder() throws Exception {
        Mob holder = startStage(SPECTER_C_STAGE, TEST_SUBJECT_CD, SPECTER_C, 0);
        Mob form = mobs.stream().filter(m -> m.getTemplateId() == SPECTER_C).findFirst().orElseThrow();

        assertSame(holder, form.getHpLinkMob());
        assertSame(holder, holder.getHpTagFace());
    }

    /** Phase 1 is unchanged: Specter A has its own tag color, so the bar shows Specter A. */
    @Test
    public void aTaggedFormStillNamesTheBarItself() throws Exception {
        Mob holder = startStage(0, TEST_SUBJECT_AB, SPECTER_A, TAG_COLOR);

        assertEquals(SPECTER_A, holder.getHpTagFace().getTemplateId());
        assertEquals(SPECTER_A, FieldEffect.mobHPTagFieldEffect(holder).getArg1());
    }
}
