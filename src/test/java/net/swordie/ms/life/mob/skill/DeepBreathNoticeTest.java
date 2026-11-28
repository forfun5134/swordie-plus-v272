package net.swordie.ms.life.mob.skill;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GMS shows "Vellum is taking a deep breath." once a breath, with the level 3 area; the level 5 and 6 areas that
 * follow come without it.
 */
public class DeepBreathNoticeTest {

    private static final int CHAOS_VELLUM_CAVE = 105200810;

    @Test
    public void onlyTheFirstAreaOfTheBreathShowsTheNotice() {
        Field field = mock(Field.class);
        FieldInfo info = mock(FieldInfo.class);
        when(field.getId()).thenReturn(CHAOS_VELLUM_CAVE);
        when(field.getInfo()).thenReturn(info);
        when(field.getChars()).thenReturn(List.of());
        when(info.getFootholds()).thenReturn(Map.of());
        Mob vellum = mock(Mob.class);
        when(vellum.getTemplateId()).thenReturn(BossConstants.VELLUM_CHAOS);
        when(vellum.getPosition()).thenReturn(new Position(965, 443));

        for (int slv : new int[]{3, 5, 6}) {
            MobSkillInfo msi = new MobSkillInfo();
            msi.setSkillId((short) MobSkillID.AreaForce.getVal());
            msi.setLevel((short) slv);
            MobSkillModule.createAffectedArea(vellum, (short) MobSkillID.AreaForce.getVal(), (short) slv, msi,
                    MobSkillID.AreaForce, field);
        }
        verify(field, times(1)).broadcastPacket(any(OutPacket.class));
        verify(field, times(3)).spawnAffectedArea(any());
    }
}
