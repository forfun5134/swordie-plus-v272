package net.swordie.ms.world.events;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.SunnySundayMode;
import net.swordie.ms.world.events.SunnySunday.Perk;
import org.junit.Test;

import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Sunny Sunday: on Sundays unless the world forces it, and the perks of sunny-sunday.tsv. */
public class SunnySundayTest {
    private static final LocalDate SUNDAY = LocalDate.of(2026, 11, 15);
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 16);
    private static final LocalDate SATURDAY = LocalDate.of(2026, 11, 28);

    private static FeatureValues mode(String mode) {
        return FeatureOverrides.worldValues(Map.of(Feature.SUNNY_SUNDAY, mode));
    }

    @Test
    public void byDefaultItIsOnOnSundaysOnly() {
        FeatureValues defaults = FeatureOverrides.worldValues(Map.of());
        assertEquals(SunnySundayMode.SUNDAYS, defaults.choice(Feature.SUNNY_SUNDAY));
        assertTrue(SunnySunday.isOn(defaults, SUNDAY));
        assertTrue(SunnySunday.isOn(defaults, SUNDAY.plusWeeks(2)));
        assertFalse(SunnySunday.isOn(defaults, MONDAY));
        assertFalse(SunnySunday.isOn(defaults, SATURDAY));
    }

    @Test
    public void theSettingForcesItOnOrOffWhateverTheDay() {
        assertTrue(SunnySunday.isOn(mode(SunnySundayMode.ON), MONDAY));
        assertTrue(SunnySunday.isOn(mode(SunnySundayMode.ON), SUNDAY));
        assertFalse(SunnySunday.isOn(mode(SunnySundayMode.OFF), SUNDAY));
        assertFalse(SunnySunday.isOn(mode(SunnySundayMode.OFF), MONDAY));
    }

    @Test
    public void theTableListsTheGmsPerksInTheWindowsOrder() {
        List<Perk> perks = SunnySunday.lines().stream().map(SunnySunday.Line::perk).toList();
        assertEquals(List.of(Perk.TREASURE_HUNTER_EXP, Perk.RUNE_MINUTES, Perk.RUNE_EXP_BUFF, Perk.COMBO_ORB_EXP,
                Perk.MONSTER_PARK_CLEAR_EXP, Perk.SOL_ERDA_HUNTING), perks);
    }

    @Test
    public void runesComeBackAndCoolDownInTenMinutes() {
        assertEquals(10, SunnySunday.runeMinutes(mode(SunnySundayMode.ON), 15));
        assertEquals(15, SunnySunday.runeMinutes(mode(SunnySundayMode.OFF), 15));
    }

    @Test
    public void theRuneExpBuffGetsAHundredPercentMore() {
        assertEquals(200, SunnySunday.runeExpBuff(mode(SunnySundayMode.ON), 100));
        assertEquals(400, SunnySunday.runeExpBuff(mode(SunnySundayMode.ON), 200));
        assertEquals(100, SunnySunday.runeExpBuff(mode(SunnySundayMode.OFF), 100));
    }

    @Test
    public void comboKillOrbsGiveThreeHundredPercentMore() {
        assertEquals(400, SunnySunday.comboOrbExpRate(mode(SunnySundayMode.ON), 100));
        assertEquals(100, SunnySunday.comboOrbExpRate(mode(SunnySundayMode.OFF), 100));
    }

    @Test
    public void aMonsterParkClearGivesTwoHundredFiftyPercent() {
        assertEquals(250_000, SunnySunday.monsterParkClearExp(mode(SunnySundayMode.ON), 100_000));
        assertEquals(-1, SunnySunday.monsterParkClearExp(mode(SunnySundayMode.OFF), 100_000));
    }

    @Test
    public void huntingDropsSolErdaEnergyTwiceAsOften() {
        assertEquals(1_000, SunnySunday.solErdaHuntingChance(mode(SunnySundayMode.ON), 500));
        assertEquals(500, SunnySunday.solErdaHuntingChance(mode(SunnySundayMode.OFF), 500));
    }

    @Test
    public void offTheWindowIsOneZeroByte() {
        OutPacket out = new OutPacket();
        SunnySunday.encodeWindow(out, false, MONDAY, SunnySunday.lines());
        assertEquals("00", HexFormat.of().formatHex(out.getData()));
    }
}
