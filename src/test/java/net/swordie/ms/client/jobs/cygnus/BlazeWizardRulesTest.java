package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillCooldownStart;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ElementFlameBuff;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieNotDamaged;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.OrbitalExplosion;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Orbital Explosion on GMS (Cygnus Knight Skills.txt 13:53:38.242 to 13:53:39.672): every landing Orbital Flame attack
 * sends, after its damage, TSS ElementFlameBuff and then TSS OrbitalExplosion with n one higher (n=2 .. n=11); the next
 * landing one sends USER_BONUS_ATTACK_REQUEST 12101030 and n=1 (5 of 5 explosions in the log). The explosion's own hit
 * (12101030) neither counts nor refreshes the Flame Elemental buff (0 of 3).
 */
public class BlazeWizardRulesTest {

    private static final int LEVEL = 10;
    private static final int HITS_BEFORE_EXPLOSION = 10;
    private static final int CATACLYSM_INVINCIBLE_MS = 5000;

    private Char chr;
    private TemporaryStatManager tsm;
    private BlazeWizard blazeWizard;

    @Before
    public void aBlazeWizardWithOrbitalExplosion() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        learn(BlazeWizard.IGNITION);
        learn(BlazeWizard.FINAL_FLAME_ELEMENT);
        when(chr.getField()).thenReturn(mock(Field.class));
        tsm = spy(new TemporaryStatManager(chr));
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        blazeWizard = new BlazeWizard(chr);
        when(chr.getJobHandler()).thenReturn(blazeWizard);
    }

    private void learn(int skillId) {
        Skill skill = new Skill();
        skill.setSkillId(skillId);
        skill.setCurrentLevel(LEVEL);
        when(chr.getSkill(skillId)).thenReturn(skill);
        when(chr.hasSkill(skillId)).thenReturn(true);
        when(chr.getSkillLevel(skillId)).thenReturn(LEVEL);
    }

    private AttackInfo hitting(int skillId) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = skillId;
        attack.mobAttackInfo = new ArrayList<>();
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = 9354787;
        attack.mobAttackInfo.add(mai);
        return attack;
    }

    private int count() {
        Option o = tsm.getOptByCTSAndSkill(OrbitalExplosion, BlazeWizard.IGNITION);
        return o == null ? 0 : o.nOption;
    }

    private long bonusRequests() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        return sent.getAllValues().stream()
                .filter(p -> p.getHeader() == OutHeader.USER_BONUS_ATTACK_REQUEST.getValue()).count();
    }

    @Test
    public void theHitAfterTenLandedOnesExplodesAndStartsAgainAtOne() {
        for (int hit = 1; hit <= HITS_BEFORE_EXPLOSION; hit++) {
            blazeWizard.afterAttackDamage(null, hitting(BlazeWizard.FINAL_ORBITAL_FLAME_ATOM));
            Assert.assertEquals(hit + 1, count());
        }
        Assert.assertEquals(0, bonusRequests());
        blazeWizard.afterAttackDamage(null, hitting(BlazeWizard.FINAL_ORBITAL_FLAME_ATOM_2));
        Assert.assertEquals(1, bonusRequests());
        Assert.assertEquals(1, count());
        blazeWizard.afterAttackDamage(null, hitting(BlazeWizard.FINAL_ORBITAL_FLAME_ATOM));
        Assert.assertEquals(2, count());
    }

    @Test
    public void theFlameElementalBuffGoesOutBeforeTheCount() {
        blazeWizard.afterAttackDamage(null, hitting(BlazeWizard.FINAL_ORBITAL_FLAME_ATOM));
        InOrder order = inOrder(tsm);
        order.verify(tsm).putCharacterStatValue(eq(ElementFlameBuff), any(Option.class), anyBoolean());
        order.verify(tsm).putCharacterStatValue(eq(OrbitalExplosion), any(Option.class), anyBoolean());
    }

    @Test
    public void theExplosionHitNeitherCountsNorRefreshesTheElemental() {
        blazeWizard.afterAttackDamage(null, hitting(BlazeWizard.ORBITAL_EXPLOSION_BONUS));
        verify(tsm, never()).putCharacterStatValue(eq(ElementFlameBuff), any(Option.class), anyBoolean());
        Assert.assertEquals(0, count());
    }

    @Test
    public void aDirectAttackRefreshesTheElementalWithoutCounting() {
        blazeWizard.afterAttackDamage(null, hitting(BlazeWizard.TOWERING_INFERNO));
        verify(tsm).putCharacterStatValue(eq(ElementFlameBuff), any(Option.class), anyBoolean());
        Assert.assertEquals(0, count());
    }

    /** Cygnus Knight Skills.txt 13:55:48.259: kills, TSS ElementFlameBuff, then TSS IndieNotDamaged 12121052 t=5000. */
    @Test
    public void cataclysmIsInvincibleAfterTheElementalRefresh() {
        blazeWizard.afterAttackDamage(null, hitting(BlazeWizard.CATACLYSM));
        InOrder order = inOrder(tsm);
        order.verify(tsm).putCharacterStatValue(eq(ElementFlameBuff), any(Option.class), anyBoolean());
        order.verify(tsm).putCharacterStatValue(eq(IndieNotDamaged), any(Option.class), anyBoolean());
        Assert.assertEquals(CATACLYSM_INVINCIBLE_MS,
                tsm.getOptByCTSAndSkill(IndieNotDamaged, BlazeWizard.CATACLYSM).tOption);
    }

    /**
     * Blazing Extinction's throw starts the Flame Fox sphere's cooldown too (COOLTIME 12121025 30000 after 12121001; 2 of
     * 2): the cooldown table starts it with the throw, and the skill handler doesn't start it a second time.
     */
    @Test
    public void blazingExtinctionStartsTheFoxSphereCooldown() {
        Assert.assertTrue(SkillCooldownStart.started(BlazeWizard.BLAZING_EXTINCTION, SkillCooldownStart.Trigger.grenade)
                .stream().anyMatch(rule -> rule.key() == BlazeWizard.BLAZING_EXTINCTION_FOX));
        when(chr.getSpecialNode()).thenReturn(mock(SpecialNode.class));
        blazeWizard.handleSkill(chr, tsm, BlazeWizard.BLAZING_EXTINCTION, LEVEL, null, new SkillUseInfo());
        verify(chr, never()).setSkillCooldown(eq(BlazeWizard.BLAZING_EXTINCTION_FOX), anyInt());
    }

    @Test
    public void aFlameThatMissesChangesNothing() {
        AttackInfo miss = hitting(BlazeWizard.FINAL_ORBITAL_FLAME_ATOM);
        miss.mobAttackInfo.clear();
        blazeWizard.afterAttackDamage(null, miss);
        verify(tsm, never()).putCharacterStatValue(any(), any(Option.class), anyBoolean());
    }

    /** Blaze Wizard.txt 18:55:01.668: Towering Inferno in a field without monsters, TSS ElementFlameBuff all the same. */
    @Test
    public void aDirectAttackThatHitsNothingStillRefreshesTheElemental() {
        AttackInfo miss = hitting(BlazeWizard.TOWERING_INFERNO);
        miss.mobAttackInfo.clear();
        blazeWizard.afterAttackDamage(null, miss);
        verify(tsm).putCharacterStatValue(eq(ElementFlameBuff), any(Option.class), anyBoolean());
    }
}
