package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AranDrain;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Drain heals its percent of the maximum HP for every monster a hit lands on, with one Drain effect each, after the
 * attack's damage (Aran Skills.txt 12:52:22.273: 2 monsters, hp 18373 to 18999 = 2 x 313, 2 effects; 313 of 313
 * single-monster hits heal 313, 7 of 7 two-monster hits 626).
 */
public class AranDrainTest {

    private static final int MAX_HP = 31300;
    private static final int DRAIN_LEVEL = 10;
    private static final int DRAIN_PERCENT = 1;

    private Char chr;
    private Aran aran;

    @Before
    public void anAranWithDrainOn() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        Skill drain = new Skill();
        drain.setSkillId(Aran.DRAIN);
        drain.setCurrentLevel(DRAIN_LEVEL);
        when(chr.getSkill(Aran.DRAIN)).thenReturn(drain);
        when(chr.getMaxHP()).thenReturn(MAX_HP);
        when(chr.getField()).thenReturn(mock(Field.class));
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        tsm.putCharacterStatValue(AranDrain, new Option(1, Aran.DRAIN, 0), true);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        aran = new Aran(chr);
        when(chr.getJobHandler()).thenReturn(aran);
    }

    private AttackInfo hitting(int skillId, int mobs) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = skillId;
        attack.mobAttackInfo = new ArrayList<>();
        for (int i = 0; i < mobs; i++) {
            attack.mobAttackInfo.add(new MobAttackInfo());
        }
        return attack;
    }

    @Test
    public void everyHitMonsterHealsAndShowsTheEffect() {
        aran.afterAttackDamage(null, hitting(Aran.SMASH_SWING_1, 2));
        verify(chr).heal(MAX_HP * DRAIN_PERCENT / 100 * 2);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        List<Integer> effects = sent.getAllValues().stream().map(OutPacket::getHeader)
                .filter(h -> h == OutHeader.EFFECT.getValue()).toList();
        Assert.assertEquals(2, effects.size());
    }

    @Test
    public void iceflowAndAMissDrainNothing() {
        aran.afterAttackDamage(null, hitting(Aran.ADRENALINE_OVERLOAD_ICEFLOW, 2));
        aran.afterAttackDamage(null, hitting(Aran.SMASH_SWING_1, 0));
        verify(chr, never()).heal(anyInt());
    }
}
