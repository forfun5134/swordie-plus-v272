package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.t;
import static net.swordie.ms.client.character.skills.SkillStat.w;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.BowMasterConcentration;
import static org.mockito.Mockito.*;

public class BowMasterFuryQuiverTest {
    @Test
    public void anAbnormalStatusResetsFocusedFuryWithoutCleansingIt() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.hasSkill(BowMaster.FOCUSED_FURY)).thenReturn(true);
        when(tsm.hasStat(BowMasterConcentration)).thenReturn(true);
        new BowMaster(chr).handleMobDebuffSkill(chr);
        verify(tsm).removeStatsBySkill(BowMaster.FOCUSED_FURY);
        verify(tsm, never()).removeAllDebuffs();
    }

    @Test
    public void bloodArrowsHealEnchantedQuiversT() {
        Char chr = mock(Char.class);
        when(chr.hasSkill(BowMaster.ENCHANTED_QUIVER)).thenReturn(true);
        when(chr.getMaxHP()).thenReturn(100_000);
        SkillInfo quiver = new SkillInfo();
        quiver.setSkillStatInfo(Map.of(w, "100", t, "1.8"));
        new BowMaster(chr).bloodArrowEffect(quiver, 10);
        verify(chr).heal(1800);
    }
}
