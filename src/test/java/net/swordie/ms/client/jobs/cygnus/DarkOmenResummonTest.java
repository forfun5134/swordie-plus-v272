package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.life.Summon;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * GMS v267 patch notes (Night Walker, Dark Omen and HEXA Dark Omen): the bats can be summoned again while Dark Omen is
 * active; String.wz 14121003: "Use the skill again with the down arrow key to re-summon the swarm of bats, Re-summon
 * Cooldown: 0.5 sec." The cast was refused by Dark Omen's own 60 s cooldown.
 */
public class DarkOmenResummonTest {
    private static final long COOLDOWN_MS = 60_000;

    private Char chr;
    private NightWalker nightWalker;
    private Field field;

    @Before
    public void aNightWalkerWhoseDarkOmenIsOnCooldown() {
        chr = new Char();
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(1412);
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(new HashSet<>());
        nightWalker = new NightWalker(chr);
        chr.setJobHandler(nightWalker);
        field = mock(Field.class);
        when(field.getSummons()).thenReturn(Set.of());
        chr.setField(field);
        chr.getSkillCoolTimes().put(NightWalker.DARK_OMEN, System.currentTimeMillis() + COOLDOWN_MS);
        chr.getSkillCoolTimes().put(NightWalker.HEXA_DARK_OMEN, System.currentTimeMillis() + COOLDOWN_MS);
    }

    private void batsOut(Char owner, int skillId) {
        Summon bats = mock(Summon.class);
        when(bats.getChr()).thenReturn(owner);
        when(bats.getSkillID()).thenReturn(skillId);
        when(field.getSummons()).thenReturn(Set.of(bats));
    }

    private boolean cast(int skillId) {
        return chr.checkAndSetSkillCooltime(skillId, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest);
    }

    @Test
    public void theBatsAreResummonedDuringTheCooldown() {
        batsOut(chr, NightWalker.DARK_OMEN);
        assertTrue(cast(NightWalker.DARK_OMEN));
        assertTrue(chr.hasSkillOnCooldown(NightWalker.DARK_OMEN));
    }

    @Test
    public void hexaDarkOmenIsResummonedToo() {
        batsOut(chr, NightWalker.HEXA_DARK_OMEN_WEAKENED);
        assertTrue(cast(NightWalker.HEXA_DARK_OMEN));
    }

    @Test
    public void aResummonWaitsHalfASecond() {
        batsOut(chr, NightWalker.DARK_OMEN);
        nightWalker.darkOmenSummoned();
        assertFalse(cast(NightWalker.DARK_OMEN));
    }

    @Test
    public void withoutBatsOutTheCooldownHolds() {
        assertFalse(cast(NightWalker.DARK_OMEN));
        batsOut(new Char(), NightWalker.DARK_OMEN);
        assertFalse(cast(NightWalker.DARK_OMEN));
    }

    @Test
    public void aCastAfterTheCooldownEndsGoesThroughTheNormalCheck() {
        chr.getSkillCoolTimes().put(NightWalker.DARK_OMEN, System.currentTimeMillis() - 1);
        batsOut(chr, NightWalker.DARK_OMEN);
        assertEquals(BypassCooldownCheckType.Check, nightWalker.canBypassCooldownCheck(NightWalker.DARK_OMEN,
                new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest));
    }
}
