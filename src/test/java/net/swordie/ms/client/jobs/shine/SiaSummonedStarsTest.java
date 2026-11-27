package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Sia's summoned constellations: one Algol lizard at a time, and Sirius's howl standing where the wolf was. */
public class SiaSummonedStarsTest {

    private static final int SLV = 20;
    private static final int WOLF_X = 420;
    private static final int WOLF_Y = -85;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final Set<Summon> summons = new LinkedHashSet<>();
    private Field field;
    private Char chr;
    private SiaAstelle sia;

    @Before
    public void aSiaInAField() {
        GameDataAssume.skills();
        field = mock(Field.class);
        when(field.getSummons()).thenReturn(summons);
        doAnswer(i -> spawn(i.getArgument(0))).when(field).spawnSummon(any(Summon.class));
        doAnswer(i -> {
            Summon s = i.getArgument(0);
            summons.removeIf(old -> old.getChr() == s.getChr() && old.getSkillID() == s.getSkillID());
            return spawn(s);
        }).when(field).spawnSummonAndRemoveOld(any(Summon.class));
        doAnswer(i -> summons.remove((Summon) i.getArgument(0))).when(field).removeSummon(any(Summon.class));
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }

            @Override
            public Field getField() {
                return field;
            }

            @Override
            public Position getPosition() {
                return new Position(0, 0);
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(18212);
        chr.setAccount(new Account(18213, WorldId.Bera.getVal()));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.getAvatarData().getCharacterStat().setJob(18212);
        chr.getAvatarData().getCharacterStat().setLevel(260);
        sia = new SiaAstelle(chr);
        chr.setJobHandler(sia);
        learn(SiaAstelle.STELLAR_ALGOL);
        learn(SiaAstelle.STELLAR_XI_SIRIUS);
    }

    private Object spawn(Summon s) {
        s.setField(field);
        summons.add(s);
        return null;
    }

    private void learn(int skillId) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        skill.setCurrentLevel(SLV);
        chr.addSkill(skill);
    }

    private void cast(int skillId) {
        sia.handleSkill(chr, chr.getTemporaryStatManager(), skillId, SLV, null, new SkillUseInfo());
    }

    private List<Integer> summonSkills() {
        return summons.stream().map(Summon::getSkillID).toList();
    }

    @Test
    public void aFusionAlgolTakesThePlainOnesPlace() {
        cast(SiaAstelle.STELLAR_ALGOL);
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        Assert.assertEquals(List.of(SiaAstelle.STELLAR_ALGOL_FUSION), summonSkills());
        cast(SiaAstelle.STELLAR_ALGOL);
        Assert.assertEquals(List.of(SiaAstelle.STELLAR_ALGOL), summonSkills());
    }

    @Test
    public void endingAlgolsIconSendsTheFusionLizardAway() {
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        Assert.assertTrue(chr.getTemporaryStatManager().hasStatBySkillId(SiaAstelle.STELLAR_ALGOL));
        sia.handleSkillRemove(chr, SiaAstelle.STELLAR_ALGOL, new HashMap<>());
        Assert.assertTrue(summonSkills().isEmpty());
    }

    @Test
    public void theHowlStandsWhereTheWolfWasAndBuffs() {
        cast(SiaAstelle.STELLAR_XI_SIRIUS);
        Summon wolf = summons.iterator().next();
        wolf.setPosition(new Position(WOLF_X, WOLF_Y));
        summons.remove(wolf);
        sia.howl(wolf, SiaAstelle.SIRIUS_HOWL, SLV);
        Summon howl = summons.iterator().next();
        Assert.assertEquals(SiaAstelle.SIRIUS_HOWL, howl.getSkillID());
        Assert.assertEquals(WOLF_X, howl.getPosition().getX());
        Assert.assertEquals(WOLF_Y, howl.getPosition().getY());
        Assert.assertNotNull(chr.getTemporaryStatManager().getOptByCTSAndSkill(
                CharacterTemporaryStat.IndieIgnoreMobpdpR, SiaAstelle.SIRIUS_HOWL));
    }

    @Test
    public void noHowlSummonAfterAMapChange() {
        cast(SiaAstelle.STELLAR_XI_SIRIUS);
        Summon wolf = summons.iterator().next();
        summons.clear();
        wolf.setField(mock(Field.class));
        sia.howl(wolf, SiaAstelle.SIRIUS_HOWL, SLV);
        Assert.assertTrue(summonSkills().isEmpty());
    }
}
