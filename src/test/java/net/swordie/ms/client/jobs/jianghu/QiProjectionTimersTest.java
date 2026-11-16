package net.swordie.ms.client.jobs.jianghu;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.handlers.executors.EventManager;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.concurrent.ScheduledFuture;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

public class QiProjectionTimersTest {

    private static final int PERIOD_MS = 1500;

    @Test
    public void theBaseAndTheHexaProjectionKeepTheirOwnTimers() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        SkillInfo si = mock(SkillInfo.class);
        when(si.getValue(eq(SkillStat.subTime), anyInt())).thenReturn(PERIOD_MS);
        try (MockedStatic<EventManager> events = mockStatic(EventManager.class)) {
            events.when(() -> EventManager.addFixedRateEvent(any(Runnable.class), anyLong(), anyLong()))
                    .thenAnswer(i -> mock(ScheduledFuture.class));
            MoXuan moXuan = new MoXuan(chr);
            moXuan.toggleQiProjection(tsm, MoXuan.SECRET_ART_QI_PROJECTION, si, 1);
            moXuan.toggleQiProjection(tsm, MoXuan.HEXA_SECRET_ART_QI_PROJECTION, si, 1);
            assertTrue(moXuan.isProjectingQi(MoXuan.SECRET_ART_QI_PROJECTION));
            assertTrue(moXuan.isProjectingQi(MoXuan.HEXA_SECRET_ART_QI_PROJECTION));

            when(tsm.hasStatBySkillId(MoXuan.HEXA_SECRET_ART_QI_PROJECTION)).thenReturn(true);
            moXuan.toggleQiProjection(tsm, MoXuan.HEXA_SECRET_ART_QI_PROJECTION, si, 1);
            assertTrue(moXuan.isProjectingQi(MoXuan.SECRET_ART_QI_PROJECTION));
            assertFalse(moXuan.isProjectingQi(MoXuan.HEXA_SECRET_ART_QI_PROJECTION));
        }
    }
}
