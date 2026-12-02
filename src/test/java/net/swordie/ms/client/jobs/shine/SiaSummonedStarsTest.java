package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.character.skills.SkillStat;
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
import net.swordie.ms.enums.MoveAbility;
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
    private static final int SUMMON_TIME_R = 110; // the base 100% and a 10% summon time bonus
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
                return stat == BaseStat.summonTimeR ? SUMMON_TIME_R : 0;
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
        Summon plain = summons.iterator().next();
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        Assert.assertEquals(1, summons.size());
        Summon fusion = summons.iterator().next();
        Assert.assertNotSame(plain, fusion);
        Assert.assertEquals(132_000, fusion.getSummonTerm());
        cast(SiaAstelle.STELLAR_ALGOL);
        Assert.assertEquals(1, summons.size());
        Assert.assertEquals(66_000, summons.iterator().next().getSummonTerm());
    }

    @Test
    public void theReplacedLizardLeavesTheCharactersSummonsAndStats() {
        var tsm = chr.getTemporaryStatManager();
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        cast(SiaAstelle.STELLAR_ALGOL);
        Assert.assertNull(tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieSummon, SiaAstelle.STELLAR_ALGOL_FUSION));
        Assert.assertEquals(Set.copyOf(summons), chr.getSummons());
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        Assert.assertEquals(1, tsm.getOptions(CharacterTemporaryStat.IndieSummon).size());
        Assert.assertEquals(Set.copyOf(summons), chr.getSummons());
    }

    /** A stat left by a lizard that is gone (an earlier build's fusion lizard) goes with the next cast. */
    @Test
    public void aLeftoverFusionSummonStatGoesWithTheNextLizard() {
        var tsm = chr.getTemporaryStatManager();
        Summon old = Summon.getSummonBy(chr, SiaAstelle.STELLAR_ALGOL_FUSION, SLV);
        spawn(old);
        cast(SiaAstelle.STELLAR_ALGOL);
        Assert.assertNull(tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieSummon, SiaAstelle.STELLAR_ALGOL_FUSION));
        Assert.assertEquals(Set.copyOf(summons), chr.getSummons());
    }

    @Test
    public void theUpgradedFusionSummonsTheUpgradedLizard() {
        Assert.assertEquals(SiaAstelle.HEXA_ALGOL, SiaAstelle.lizardOf(SiaAstelle.HEXA_ALGOL_FUSION));
        Assert.assertEquals(SiaAstelle.STELLAR_ALGOL, SiaAstelle.lizardOf(SiaAstelle.STELLAR_ALGOL_FUSION));
        Assert.assertEquals(SiaAstelle.HEXA_ALGOL, SiaAstelle.lizardOf(SiaAstelle.HEXA_ALGOL));
    }

    @Test
    public void recastingTheSameLizardKeepsOneSummonStat() {
        var tsm = chr.getTemporaryStatManager();
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        Assert.assertEquals(1, tsm.getOptions(CharacterTemporaryStat.IndieSummon).size());
        Assert.assertSame(summons.iterator().next(), chr.getSummons().iterator().next());
    }

    @Test
    public void endingAlgolsIconTakesTheFusionLizardsSummonStatToo() {
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        sia.handleSkillRemove(chr, SiaAstelle.STELLAR_ALGOL, new HashMap<>());
        Assert.assertTrue(chr.getSummons().isEmpty());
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

    /** Skill.wz footholdInstallSummoned: the wolf and its howl stay where they were summoned, both forms. */
    @Test
    public void theWolfAndItsHowlStayWhereSummoned() {
        for (int wolfId : new int[]{SiaAstelle.STELLAR_XI_SIRIUS, SiaAstelle.STELLAR_XI_SIRIUS_FUSION}) {
            summons.clear();
            cast(wolfId);
            Summon wolf = summons.iterator().next();
            Assert.assertEquals(MoveAbility.Stop, wolf.getMoveAbility());
            summons.remove(wolf);
            sia.howl(wolf, SiaAstelle.SIRIUS_HOWL, SLV);
            Assert.assertEquals(MoveAbility.Stop, summons.iterator().next().getMoveAbility());
        }
    }

    /** The fusion's Ignore Defense holds for the wolf's time plus the howl's x, under the visible Sirius id. */
    @Test
    public void theFusionHowlBuffShowsUnderSiriusForTheWolfAndTheHowl() {
        cast(SiaAstelle.STELLAR_XI_SIRIUS_FUSION);
        var tsm = chr.getTemporaryStatManager();
        Assert.assertNull(tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieIgnoreMobpdpR,
                SiaAstelle.STELLAR_XI_SIRIUS_FUSION));
        var opt = tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieIgnoreMobpdpR, SiaAstelle.STELLAR_XI_SIRIUS);
        Assert.assertNotNull(opt);
        var fusion = SkillData.getSkillInfoById(SiaAstelle.STELLAR_XI_SIRIUS_FUSION);
        var sirius = SkillData.getSkillInfoById(SiaAstelle.STELLAR_XI_SIRIUS);
        Assert.assertEquals(fusion.getValue(SkillStat.indieIgnoreMobpdpR, SLV), opt.nOption);
        Assert.assertEquals((fusion.getValue(SkillStat.time, SLV) + sirius.getValue(SkillStat.x, SLV)) * 1000, opt.tOption);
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

    /** Skill.wz: the wolf's extra skill is its howl, so its hits register none; any other skill keeps the data's. */
    @Test
    public void theWolfsHitsDoNotRegisterTheHowl() {
        Assert.assertEquals(SiaAstelle.SIRIUS_HOWL, (int) SkillData.getSkillInfoById(SiaAstelle.STELLAR_XI_SIRIUS)
                .getExtraSkillInfo().get(0).keySet().iterator().next());
        Assert.assertEquals(SiaAstelle.SIRIUS_HOWL_FUSION, (int) SkillData.getSkillInfoById(SiaAstelle.STELLAR_XI_SIRIUS_FUSION)
                .getExtraSkillInfo().get(0).keySet().iterator().next());
        Assert.assertTrue(sia.registersExtraSkills(SiaAstelle.STELLAR_XI_SIRIUS));
        Assert.assertTrue(sia.registersExtraSkills(SiaAstelle.STELLAR_XI_SIRIUS_FUSION));
        Assert.assertFalse(sia.registersExtraSkills(SiaAstelle.STELLAR_ALGOL));
    }

    @Test
    public void onlyTheHowlsOwnRequestIsRefused() {
        Assert.assertTrue(sia.refusesSkillUse(SiaAstelle.SIRIUS_HOWL));
        Assert.assertTrue(sia.refusesSkillUse(SiaAstelle.SIRIUS_HOWL_FUSION));
        Assert.assertFalse(sia.refusesSkillUse(SiaAstelle.STELLAR_XI_SIRIUS));
        Assert.assertFalse(sia.refusesSkillUse(SiaAstelle.STELLAR_XI_SIRIUS_FUSION));
        Assert.assertFalse(sia.refusesSkillUse(SiaAstelle.STELLAR_ALGOL_FUSION));
    }

    /** The Fusion lizard is Algol's lizard (walks on its own, shoot-object assist), for the Fusion's 120 s and the summon time bonus. */
    @Test
    public void theFusionLizardSpawnsLikeAlgolsForItsOwnTime() {
        cast(SiaAstelle.STELLAR_ALGOL);
        Summon plain = summons.iterator().next();
        cast(SiaAstelle.STELLAR_ALGOL_FUSION);
        Summon fusion = summons.iterator().next();
        Assert.assertEquals(SiaAstelle.STELLAR_ALGOL, fusion.getSkillID());
        Assert.assertEquals(plain.getMoveAbility(), fusion.getMoveAbility());
        Assert.assertEquals(plain.getAssistType(), fusion.getAssistType());
        Assert.assertEquals(SLV, fusion.getSlv());
        Assert.assertEquals(132_000, fusion.getSummonTerm());
    }
}
