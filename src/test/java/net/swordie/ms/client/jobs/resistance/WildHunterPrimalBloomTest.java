package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Primal Bloom and Overbite as Wild Hunter.txt shows them: under the bloom the Assist cooldown is t (1500 ms, 19:21:38.217)
 * and the Command cooldowns are w% shorter (19:46:23.074: 16732 = 20000 less 11%, less the character's 6%), a Crossbow
 * hit bites every marked mob v2 times (19:21:38.769 on: two sequences a hit, two stacks gone); bites count toward
 * Overbite only on bosses and elite monsters (the log's 497 bite sequences on plain Dark Constructs never count).
 */
public class WildHunterPrimalBloomTest {

    private static final int NORMAL = 8644703;
    private static final int BOSS = 8644814;
    private static final int PLAIN_OID = 21;
    private static final int BOSS_OID = 22;
    private static final int ELITE_OID = 23;
    private static final int NOT_ELITE = -1;

    private final List<OutPacket> sent = new ArrayList<>();
    private Char chr;
    private WildHunter wildHunter;

    @Before
    public void aWildHunter() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(new HashSet<>());
        chr.setPotentials(new HashSet<>());
        for (int id : new int[]{WildHunter.PRIMAL_BLOOM, WildHunter.ANOTHER_BITE_MARK, WildHunter.OVERBITE,
                WildHunter.COMMAND_ALPHA_SURGE, WildHunter.ASSIST_RENDING_SWIPE}) {
            Skill skill = SkillData.getSkillDeepCopyById(id);
            skill.setCurrentLevel(1);
            chr.getSkills().add(skill);
        }
        Field field = new Field(450011450) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }
        };
        chr.setField(field);
        MobInfo normal = new MobInfo(NORMAL);
        MobData.addMob(normal);
        MobInfo boss = new MobInfo(BOSS);
        boss.setBoss(true);
        MobData.addMob(boss);
        field.addLife(mob(NORMAL, PLAIN_OID, NOT_ELITE));
        field.addLife(mob(BOSS, BOSS_OID, NOT_ELITE));
        field.addLife(mob(NORMAL, ELITE_OID, 0));
        wildHunter = new WildHunter(chr);
    }

    private static Mob mob(int template, int objectId, int eliteGrade) {
        Mob mob = new Mob(template);
        mob.setObjectId(objectId);
        mob.setEliteGrade(eliteGrade);
        return mob;
    }

    private void bloom() {
        int ms = SkillData.getSkillInfoById(WildHunter.PRIMAL_BLOOM).getValue(SkillStat.time, 1);
        chr.getTemporaryStatManager().putCharacterStatValue(CharacterTemporaryStat.IndiePMdR,
                new Option(0, WildHunter.PRIMAL_BLOOM, ms), true);
    }

    private int cooldown(int skillId, int slv) {
        return wildHunter.alterCooldownSkill(skillId, slv, new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.AttackUseRequest);
    }

    private long count(OutHeader header) {
        return sent.stream().filter(p -> p.getHeader() == header.getValue()).count();
    }

    private int overbite() {
        Option o = chr.getTemporaryStatManager().getOption(CharacterTemporaryStat.WHOverbite);
        return o == null ? 0 : o.nOption;
    }

    @Test
    public void bloomSetsTheAssistAndCommandCooldowns() {
        assertEquals(-1, cooldown(WildHunter.ASSIST_RENDING_SWIPE, 1));
        bloom();
        assertEquals(1500, cooldown(WildHunter.ASSIST_RENDING_SWIPE, 1));
        assertEquals(17800, cooldown(WildHunter.COMMAND_ALPHA_SURGE, 1));
    }

    @Test
    public void onlyBossAndEliteBitesCountTowardOverbite() {
        wildHunter.markMobs(List.of(PLAIN_OID), 2);
        wildHunter.bite(List.of(PLAIN_OID), WildHunter.WILD_ARROW_BLAST_APEX);
        assertEquals(0, overbite());
        wildHunter.markMobs(List.of(BOSS_OID, ELITE_OID), 2);
        wildHunter.bite(List.of(PLAIN_OID, BOSS_OID, ELITE_OID), WildHunter.WILD_ARROW_BLAST_APEX);
        assertEquals(2, overbite());
    }

    @Test
    public void underTheBloomEveryHitBitesTwice() {
        bloom();
        wildHunter.markMobs(List.of(PLAIN_OID), 30);
        sent.clear();
        wildHunter.bite(List.of(PLAIN_OID), WildHunter.WILD_ARROW_BLAST_APEX);
        assertEquals(1, count(OutHeader.SET_MOB_ADVENTURER_MARK));
        assertEquals(2, count(OutHeader.ATTACK_ADVENTURER_MARK));
    }
}
