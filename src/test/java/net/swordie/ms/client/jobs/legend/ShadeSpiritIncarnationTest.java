package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Before;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.SkillStat.time;
import static net.swordie.ms.client.character.skills.SkillStat.x;
import static net.swordie.ms.client.character.skills.SkillStat.y;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.KeyDownEnable;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Spirit Incarnation: every whole x seconds of hold time left at the release take y seconds off its cooldown. */
public class ShadeSpiritIncarnationTest {

    private static final int SKILL_LEVEL = 1;
    private static final int MS = 1000;
    private static final long HELD_MS = 110;
    private static final int COOLDOWN_LEFT_MS = 119_900;
    private static final int GMS_CUT_MS = 35_000;

    @Before
    public void data() {
        GameDataAssume.skills();
    }

    private static Char holder(long heldMs, boolean cooling) {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getSkillLevel(Shade.SPIRIT_INCARNATION)).thenReturn(SKILL_LEVEL);
        when(chr.hasSkillOnCooldown(Shade.SPIRIT_INCARNATION)).thenReturn(cooling);
        when(chr.getRemainingCoolTime(Shade.SPIRIT_INCARNATION)).thenReturn((long) COOLDOWN_LEFT_MS);
        SkillInfo si = SkillData.getSkillInfoById(Shade.SPIRIT_INCARNATION);
        Option hold = new Option(1, Shade.SPIRIT_INCARNATION, si.getValue(time, SKILL_LEVEL));
        hold.tStartLong = System.currentTimeMillis() - heldMs;
        tsm.putCharacterStatValue(KeyDownEnable, hold);
        return chr;
    }

    @Test
    public void releaseRightAwayCutsTheWholeSecondsLeft() {
        Char chr = holder(HELD_MS, true);
        new Shade(chr).handleCancelKeyDownSkill(chr, Shade.SPIRIT_INCARNATION);
        SkillInfo si = SkillData.getSkillInfoById(Shade.SPIRIT_INCARNATION);
        long holdLeft = si.getValue(time, SKILL_LEVEL) * MS - HELD_MS;
        int cut = (int) (holdLeft / (si.getValue(x, SKILL_LEVEL) * MS)) * si.getValue(y, SKILL_LEVEL) * MS;
        assertEquals(GMS_CUT_MS, cut);
        verify(chr).addSkillCoolTime(Shade.SPIRIT_INCARNATION, COOLDOWN_LEFT_MS - cut);
    }

    @Test
    public void releaseAtTheEndOfTheHoldCutsNothing() {
        SkillInfo si = SkillData.getSkillInfoById(Shade.SPIRIT_INCARNATION);
        Char chr = holder(si.getValue(time, SKILL_LEVEL) * MS - HELD_MS, true);
        new Shade(chr).handleCancelKeyDownSkill(chr, Shade.SPIRIT_INCARNATION);
        verify(chr, never()).addSkillCoolTime(anyInt(), anyInt());
    }
}
