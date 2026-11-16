package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.loaders.SkillData;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieHitDamageInclHPR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.LW_Dike;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.NotDamaged;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AetherGuardEndTest {

    private static final int COOLTIME_SEC = 60;
    private MockedStatic<SkillData> skills;
    private Char chr;
    private TemporaryStatManager tsm;
    private Adele adele;

    @Before
    public void setUp() {
        SkillInfo si = mock(SkillInfo.class);
        when(si.getValue(eq(SkillStat.cooltime), anyInt())).thenReturn(COOLTIME_SEC);
        skills = mockStatic(SkillData.class);
        skills.when(() -> SkillData.getSkillInfoById(Adele.AETHER_GUARD)).thenReturn(si);
        chr = mock(Char.class);
        tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        adele = new Adele(chr);
    }

    @After
    public void tearDown() {
        skills.close();
    }

    @Test
    public void theGuardsTimeRunningOutEndsDikeAndStartsTheCooldown() {
        when(tsm.getOptByCTSAndSkill(LW_Dike, Adele.AETHER_GUARD)).thenReturn(new Option(1, Adele.AETHER_GUARD, 0));
        when(tsm.getRemainingTime(IndieHitDamageInclHPR, Adele.AETHER_GUARD)).thenReturn(0L);
        adele.endAetherGuard();
        verify(tsm).removeStatsBySkillExcept(Adele.AETHER_GUARD, NotDamaged);
        verify(chr).addSkillCoolTime(Adele.AETHER_GUARD, COOLTIME_SEC * 1000);
    }

    @Test
    public void aGuardAlreadyEndedIsLeftAlone() {
        adele.endAetherGuard();
        verify(tsm, never()).removeStatsBySkillExcept(Adele.AETHER_GUARD, NotDamaged);
        verify(chr, never()).addSkillCoolTime(eq(Adele.AETHER_GUARD), anyInt());
    }
}
