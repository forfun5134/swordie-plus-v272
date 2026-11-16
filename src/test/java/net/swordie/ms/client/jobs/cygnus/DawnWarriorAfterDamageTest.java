package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.BuckShot;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.GlimmeringTime;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieNotDamaged;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.PoseType;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Equinox Cycle's stance change and Luster Charge / Blazing Assault's invincibility go out after the attack's damage
 * and kills: on GMS every stance change of a Solar/Luna attack that hit follows its last MOB_HP_INDICATOR (16 of 16,
 * e.g. Dawn Warrior Skills.txt 13:59:23.942 Luna Divide: 3 kills, then TSR and TSS PoseType 2 r=11001025), and so
 * does IndieNotDamaged t=1800 (4 of 4, 14:02:02.390 Luster Charge, 14:03:38.216 Blazing Assault).
 */
public class DawnWarriorAfterDamageTest {

    private static final int LUNA_DIVIDE = 11120117;
    private static final int FALLING_MOON_POSE = 1;
    private static final int RISING_SUN_POSE = 2;
    private static final int RUSH_INVINCIBLE_MS = 1800;
    private static final int MOON_BUCKSHOT = 10;

    private Char chr;
    private TemporaryStatManager tsm;
    private DawnWarrior dawnWarrior;

    @Before
    public void aDawnWarriorInFallingMoonWithEquinoxCycle() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getSkillLevel(DawnWarrior.BLAZING_ASSAULT)).thenReturn(1);
        tsm = new TemporaryStatManager(chr);
        tsm.putCharacterStatValue(PoseType, new Option(FALLING_MOON_POSE, DawnWarrior.FALLING_MOON, 0), true);
        tsm.putCharacterStatValue(BuckShot, new Option(MOON_BUCKSHOT, DawnWarrior.FALLING_MOON, 0), true);
        tsm.putCharacterStatValue(GlimmeringTime, new Option(1, DawnWarrior.EQUINOX_CYCLE, 0), true);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        tsm.sendSetStatPacket();
        dawnWarrior = new DawnWarrior(chr);
        when(chr.getJobHandler()).thenReturn(dawnWarrior);
        clearInvocations(chr);
    }

    private static AttackInfo hitting(int skillId) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = skillId;
        attack.mobAttackInfo = new ArrayList<>(List.of(new MobAttackInfo()));
        return attack;
    }

    private List<Integer> sentHeaders() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        return sent.getAllValues().stream().map(OutPacket::getHeader).toList();
    }

    @Test
    public void aLunaHitTurnsTheStanceToRisingSunAfterTheDamage() {
        dawnWarrior.afterAttackDamage(null, hitting(LUNA_DIVIDE));
        Assert.assertEquals(RISING_SUN_POSE, tsm.getOption(PoseType).nOption);
        Assert.assertEquals(DawnWarrior.RISING_SUN, tsm.getOption(PoseType).rOption);
        Assert.assertFalse(tsm.hasStat(BuckShot));
        List<Integer> headers = sentHeaders();
        int reset = headers.indexOf((int) OutHeader.TEMPORARY_STAT_RESET.getValue());
        int set = headers.indexOf((int) OutHeader.TEMPORARY_STAT_SET.getValue());
        Assert.assertTrue(reset >= 0 && set > reset);
    }

    @Test
    public void blazingAssaultGivesItsInvincibilityAfterTheDamage() {
        dawnWarrior.afterAttackDamage(null, hitting(DawnWarrior.BLAZING_ASSAULT));
        Option invincible = tsm.getOptByCTSAndSkill(IndieNotDamaged, DawnWarrior.BLAZING_ASSAULT);
        Assert.assertNotNull(invincible);
        Assert.assertEquals(RUSH_INVINCIBLE_MS, invincible.tOption);
        Assert.assertEquals(FALLING_MOON_POSE, tsm.getOption(PoseType).nOption);
    }
}
