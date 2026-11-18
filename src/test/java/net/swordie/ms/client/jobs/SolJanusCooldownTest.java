package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Sol Janus: Dawn casts against the learned Sol Janus level: free while a spirit slot is open, the spirit sets the cooldown. */
public class SolJanusCooldownTest {
    private static final int[] DAWNS = {HexaSkillHandler.SOL_JANUS_DAWN, HexaSkillHandler.SOL_JANUS_DAWN_2,
            HexaSkillHandler.SOL_JANUS_DAWN_3};
    private static final long COOLING_MS = 60_000L;

    private Char chr;

    @Before
    public void aCharacterWhoLearnedSolJanus() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setJobHandler(new Ren(chr));
        Skill skill = SkillData.getSkillDeepCopyById(HexaSkillHandler.SOL_JANUS);
        skill.setCurrentLevel(1);
        chr.getSkills().add(skill);
    }

    private boolean cast(int skillId) {
        return chr.checkAndSetSkillCooltime(skillId, new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.SkillUseRequest);
    }

    @Test
    public void eachDawnCastGoesAheadWhileASpiritSlotIsFreeAndLeavesTheCooldownToItsSpirit() {
        for (int dawn : DAWNS) {
            chr.setSkillCoolTimes(new HashMap<>());
            Assert.assertTrue(HexaSkillHandler.isDawnCastWithFreeSlot(chr, dawn));
            Assert.assertTrue(cast(dawn));
            Assert.assertEquals("Dawn " + dawn + " waits for its spirit to set the cooldown",
                    0L, chr.getRemainingCoolTime(dawn));
            Assert.assertTrue(cast(dawn));
        }
    }

    @Test
    public void aDawnStillCoolingDownIsCastWhileASpiritSlotIsFree() {
        chr.getSkillCoolTimes().put(HexaSkillHandler.SOL_JANUS_DAWN_2, System.currentTimeMillis() + COOLING_MS);
        Assert.assertTrue(cast(HexaSkillHandler.SOL_JANUS_DAWN_2));
        Assert.assertTrue(chr.getRemainingCoolTime(HexaSkillHandler.SOL_JANUS_DAWN_2) > 0);
        Assert.assertEquals(0L, chr.getRemainingCoolTime(HexaSkillHandler.SOL_JANUS_DAWN));
    }

    @Test
    public void withoutSolJanusLearnedNoDawnCastIsFree() {
        chr.setSkills(new HashSet<>());
        for (int dawn : DAWNS) {
            Assert.assertFalse(HexaSkillHandler.isDawnCastWithFreeSlot(chr, dawn));
        }
    }

    private Set<Summon> ringsAfterCastingEveryDawnAt(int solJanusLevel) {
        chr.getSkills().iterator().next().setCurrentLevel(solJanusLevel);
        Set<Summon> out = new LinkedHashSet<>();
        Field field = mock(Field.class);
        when(field.getSummons()).thenReturn(out);
        doAnswer(call -> out.add(call.getArgument(0))).when(field).spawnSummon(any(Summon.class));
        doAnswer(call -> out.remove(call.getArgument(0))).when(field).removeSummon(any(Summon.class));
        chr.setField(field);
        chr.setPosition(new Position(0, 0));
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        chr.setTemporaryStatManager(tsm);
        HexaSkillHandler handler = new HexaSkillHandler(chr);
        for (int dawn : DAWNS) {
            handler.handleSkill(chr, tsm, dawn, solJanusLevel, null, null);
        }
        return out;
    }

    @Test
    public void theLevelCapsTheRingsOutAndTheOldestGoesFirst() {
        Assert.assertEquals(1, ringsAfterCastingEveryDawnAt(9).size());
        Set<Summon> atTen = ringsAfterCastingEveryDawnAt(10);
        Assert.assertEquals(2, atTen.size());
        Assert.assertTrue(atTen.stream().noneMatch(ring -> ring.getSkillID() == HexaSkillHandler.SOL_JANUS_DAWN));
        Assert.assertEquals(3, ringsAfterCastingEveryDawnAt(20).size());
    }
}
