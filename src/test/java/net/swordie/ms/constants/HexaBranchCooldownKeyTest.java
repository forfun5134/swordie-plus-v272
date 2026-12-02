package net.swordie.ms.constants;

import net.swordie.ms.client.character.skills.SkillCooldownStart;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.jobs.shine.ErelLight;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.client.jobs.flora.Adele;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** HEXA skills are on the cooldown of the skill they replace, as the client keeps it. */
public class HexaBranchCooldownKeyTest {

    /** HEXA branch skill and its base, as the 272 client maps them (0x14122a110). */
    private static final int[][] CLIENT_BASES = {
            {500001015, 400001010},
            {500001017, 400001010},
            {500001019, 400001010},
            {500001021, 400001021},
            {500001022, 400001021},
            {500001023, 400001021},
            {500001024, 400001012},
            {500001026, 400001012},
            {500001028, 400001012},
            {500001030, 400001023},
            {500001032, 400001023},
            {500001034, 400001023},
            {500001036, 400001017},
            {500001037, 400001017},
            {500001038, 400001017},
            {500001039, 400001018},
            {500001040, 400001018},
            {500001041, 400001018},
            {500001042, 400001018},
            {500001043, 400001018},
            {500001044, 400001018},
            {500001045, 400001024},
            {500001048, 400001024},
            {500001051, 400001024},
            {500001054, 400001024},
            {500001057, 400001024},
            {500001060, 400001024},
            {500001063, 400001019},
            {500001064, 400001019},
            {500001065, 400001019},
            {500001066, 400001019},
            {500001067, 400001019},
            {500001068, 400001013},
            {500001070, 400001013},
            {500001072, 400001014},
            {500001074, 400001014},
            {500001076, 400001014},
            {500001078, 400001014},
            {500001080, 400001066},
            {500001106, 400001065},
            {500001107, 400001037},
            {500001110, 400001037},
            {500001113, 400001037},
            {500001116, 400001037},
            {500001119, 400001061},
            {500001121, 400001061},
            {500001123, 400001061},
            {500001136, 400001101}
    };

    /** Job HEXA skill and the skill it replaces, as the 272 client maps them (0x141225450). */
    private static final int[][] CLIENT_JOB_BASES = {
            {Adele.HEXA_IMPALE, Adele.IMPALE},
            {Lethe.HEXA_EDICT_RAMPAGE, Lethe.EDICT_RAMPAGE},
            {Lethe.HEXA_EDICT_DREAD_ADVANCE, Lethe.EDICT_DREAD_ADVANCE}
    };

    /** HEXA skill and the skill whose changeSkill quickslot holds it, the client's fallback key (0x1411bef00). */
    private static final int[][] QUICKSLOT_CHANGE_BASES = {
            {Zero.HEXA_GIGA_CRASH, Zero.GIGA_CRASH},
            {Zero.HEXA_WIND_CUTTER, Zero.WIND_CUTTER},
            {Zero.HEXA_SPIN_DRIVER_STAGE, Zero.SPIN_DRIVER_STAGE},
            {Zero.HEXA_ROLLING_CROSS, Zero.ROLLING_CROSS},
            {Zero.HEXA_FLASH_CUT, Zero.FLASH_CUT},
            {Zero.HEXA_FLASH_ASSAULT, Zero.FLASH_ASSAULT},
            {ErelLight.SHINE_FURY_OF_ROAN_ONE, ErelLight.FURY_OF_ROAN},
            {ErelLight.SHINE_STING_OF_ROAN_ONE, ErelLight.STING_OF_ROAN}
    };

    @Test
    public void quickslotChangedSkillsUseTheBaseKey() {
        for (int[] pair : QUICKSLOT_CHANGE_BASES) {
            Assert.assertEquals("key of " + pair[0], pair[1], SkillConstants.getCorrectCooltimeSkillID(pair[0]));
        }
    }

    @Test
    public void everyClientPairUsesTheBaseKey() {
        for (int[][] table : new int[][][]{CLIENT_BASES, CLIENT_JOB_BASES}) {
            for (int[] pair : table) {
                Assert.assertEquals("key of " + pair[0], pair[1], SkillConstants.getCorrectCooltimeSkillID(pair[0]));
                Assert.assertEquals("base of " + pair[0], pair[1], SkillConstants.getHexaBranchBaseSkill(pair[0]));
            }
        }
    }

    @Test
    public void theCooldownTimeComesFromTheHexaSkill() {
        for (int[][] table : new int[][][]{CLIENT_BASES, CLIENT_JOB_BASES}) {
            for (int[] pair : table) {
                Assert.assertEquals(pair[0], SkillConstants.getCooltimeTimeSkillID(pair[0]));
            }
        }
        Assert.assertEquals(Job.CONVERSION_OVERDRIVE, SkillConstants.getCooltimeTimeSkillID(Job.CONVERSION_OVERDRIVE));
        Assert.assertEquals(Job.ERDA_SHOWER, SkillConstants.getCooltimeTimeSkillID(Job.ERDA_FOUNTAIN));
    }

    @Test
    public void hexaRingOfSamsaraIsOnPowerOfDestinysKey() {
        Assert.assertEquals(List.of(new SkillCooldownStart.Rule(SkillCooldownStart.Trigger.cast, Job.POWER_OF_DESTINY,
                Job.POWER_OF_DESTINY_MIGHT, 0)), SkillCooldownStart.started(Job.POWER_OF_DESTINY,
                SkillCooldownStart.Trigger.cast));
        for (int samsara : new int[]{Job.HEXA_RING_OF_SAMSARA, Job.HEXA_RING_OF_SAMSARA_2}) {
            Assert.assertEquals(Job.POWER_OF_DESTINY, SkillConstants.getCorrectCooltimeSkillID(samsara));
            Assert.assertEquals(samsara, SkillConstants.getCooltimeTimeSkillID(samsara));
            Assert.assertEquals(List.of(new SkillCooldownStart.Rule(SkillCooldownStart.Trigger.cast, Job.POWER_OF_DESTINY,
                    samsara, 0)), SkillCooldownStart.started(samsara, SkillCooldownStart.Trigger.cast));
        }
    }

    @Test
    public void solJanusDawnsKeepTheirOwnKeys() {
        for (int dawn : new int[]{HexaSkillHandler.SOL_JANUS_DAWN, HexaSkillHandler.SOL_JANUS_DAWN_2,
                HexaSkillHandler.SOL_JANUS_DAWN_3}) {
            Assert.assertEquals(dawn, SkillConstants.getCorrectCooltimeSkillID(dawn));
            Assert.assertFalse(SkillConstants.isHexaBranchSkill(dawn));
        }
    }
}
