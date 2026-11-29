package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Double Time as GMS sends SKILL_COOLTIME_REDUCE: 4000 ms off every Alpha and Beta combo skill on cooldown but the used
 * one's stage, once a use; the invisible follow-up hits (Shadow Strike's blade, Falling Star's second hit, the Wind
 * Cutter tornado) take nothing off, and Throwing Weapon's own cast counts.
 */
public class ZeroDoubleTimeTest {

    private static final int REDUCTION_MS = 4000;
    private static final int MOON_STRIKE = 101001200;
    private static final int SHADOW_STRIKE = 101000201;
    private static final int SHADOW_STRIKE_BLADE = 101000202;

    private static final int FLASH_ASSAULT = 101101200;
    private static final int ADV_BLADE_RING_BLADE = 101100202;
    private static final int SPIN_DRIVER = 101111100;
    private static final int ROLLING_CROSS = 101111200;
    private static final int ROLLING_ASSAULT = 101110202;
    private static final int ADV_ROLLING_ASSAULT_HIT = 101110204;
    private static final int FALLING_STAR_HIT = 101120101;
    private static final int GROUNDBREAKER_HIT = 101120103;
    private static final int WIND_CUTTER = 101121200;
    private static final int WIND_CUTTER_TORNADO = 101120200;
    private static final int STORM_BREAK = 101120202;

    private Char chr;
    private final Set<Integer> onCooldown = new HashSet<>();

    @Before
    public void setUp() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        when(chr.hasSkill(Zero.DOUBLE_TIME)).thenReturn(true);
        when(chr.hasSkillOnCooldown(anyInt())).thenAnswer(a -> onCooldown.contains((Integer) a.getArgument(0)));
    }

    @SuppressWarnings("unchecked")
    private Set<Integer> reduced() {
        ArgumentCaptor<List<Integer>> skills = ArgumentCaptor.forClass(List.class);
        verify(chr).reduceSkillCoolTime(skills.capture(), eq(REDUCTION_MS));
        return new HashSet<>(skills.getValue());
    }

    @Test
    public void aUseTakesTheTimeOffBothFormsSkills() {
        onCooldown.addAll(List.of(FLASH_ASSAULT, SPIN_DRIVER));
        Zero.doubleTime(chr, SHADOW_STRIKE);
        assertEquals(Set.of(FLASH_ASSAULT, SPIN_DRIVER), reduced());
    }

    @Test
    public void theUsedStageKeepsItsCooldown() {
        onCooldown.addAll(List.of(WIND_CUTTER, ROLLING_CROSS));
        Zero.doubleTime(chr, STORM_BREAK);
        assertEquals(Set.of(ROLLING_CROSS), reduced());
    }

    @Test
    public void rollingAssaultTakesItOffWindCutterOnce() {
        onCooldown.add(WIND_CUTTER);
        Zero.doubleTime(chr, ROLLING_ASSAULT);
        assertEquals(Set.of(WIND_CUTTER), reduced());
    }

    @Test
    public void theFollowUpHitsOfAUseTakeNothingOff() {
        onCooldown.addAll(List.of(WIND_CUTTER, FLASH_ASSAULT, SPIN_DRIVER, ROLLING_CROSS));
        for (int hit : List.of(SHADOW_STRIKE_BLADE, ADV_BLADE_RING_BLADE, ADV_ROLLING_ASSAULT_HIT, FALLING_STAR_HIT,
                GROUNDBREAKER_HIT, WIND_CUTTER_TORNADO)) {
            Zero.doubleTime(chr, hit);
        }
        verify(chr, never()).reduceSkillCoolTime(anyList(), anyInt());
    }

    @Test
    public void nothingWithoutDoubleTime() {
        when(chr.hasSkill(Zero.DOUBLE_TIME)).thenReturn(false);
        onCooldown.add(FLASH_ASSAULT);
        Zero.doubleTime(chr, MOON_STRIKE);
        verify(chr, never()).reduceSkillCoolTime(anyList(), anyInt());
    }

    @Test
    public void throwingWeaponsOwnCastCounts() {
        ZeroInfo beta = new ZeroInfo();
        beta.setZeroBetaState(true);
        when(chr.getZeroInfo()).thenReturn(beta);
        onCooldown.addAll(List.of(FLASH_ASSAULT, SPIN_DRIVER));
        Zero.doubleTimeOnCast(chr, Zero.THROWING_WEAPON);
        assertEquals(Set.of(FLASH_ASSAULT, SPIN_DRIVER), reduced());
    }

    @Test
    public void throwingWeaponAsAlphasAssistTakesNothingOff() {
        ZeroInfo alpha = new ZeroInfo();
        alpha.setZeroBetaState(false);
        when(chr.getZeroInfo()).thenReturn(alpha);
        onCooldown.add(FLASH_ASSAULT);
        Zero.doubleTimeOnCast(chr, Zero.THROWING_WEAPON);
        verify(chr, never()).reduceSkillCoolTime(anyList(), anyInt());
    }
}
