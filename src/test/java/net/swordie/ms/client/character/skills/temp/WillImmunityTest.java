package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.constants.SkillConstants;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.Stun;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A Will skill keeps monster debuffs off for its seconds without a buff icon (GMS sends no stat for it). */
public class WillImmunityTest {

    private static final int STUN_MOB_SKILL = 123;

    @Test
    public void willImmunityStartsWithNoIcon() {
        Char chr = new Char();
        assertFalse(chr.isWillImmune());

        chr.startWillImmunity(SkillConstants.HERO_WILL_IMMUNE_SECONDS);

        assertTrue(chr.isWillImmune());
        assertFalse(chr.getTemporaryStatManager().hasStat(IndieBuffIcon));
    }

    @Test
    public void aWillImmuneCharacterTakesNoMonsterDebuff() {
        Char chr = mock(Char.class);
        when(chr.isWillImmune()).thenReturn(true);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);

        tsm.putCharacterStatValueFromMobSkill(Stun, new Option(1, STUN_MOB_SKILL, 3));

        assertFalse(tsm.hasStat(Stun));
    }
}
