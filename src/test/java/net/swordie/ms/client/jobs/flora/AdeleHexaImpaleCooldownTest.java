package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillCooldownStart;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.SkillData;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** HEXA Impale: the attack request starts nothing, its projectile starts Impale's 7 s cooldown (Impale's GMS start rule). */
public class AdeleHexaImpaleCooldownTest {

    private static final int IMPALE_COOLTIME_MS = 7000;
    /** Skill.wz v272 15110.img 151101001 and 15114.img 151141010: cooltime 7, a shootobj skill. */
    private static final String IMPALE_COOLTIME_S = "7";

    private final Map<Integer, SkillInfo> savedInfo = new HashMap<>();
    private Field offsets;
    private Object savedOffsets;
    private Char chr;

    @Before
    @SuppressWarnings("unchecked")
    public void anAdeleWithHexaImpale() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = SkillOffsets.real();
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        for (int id : new int[]{Adele.IMPALE, Adele.HEXA_IMPALE}) {
            testOffsets.put(id, 0);
            savedInfo.put(id, SkillData.getSkillInfos().get(id));
            SkillInfo si = new SkillInfo();
            si.setSkillId(id);
            si.setRootId(id / 10000);
            si.setMaxLevel(id == Adele.IMPALE ? 10 : 30);
            si.setShootObject(true);
            si.getSkillStatInfo().put(SkillStat.cooltime, IMPALE_COOLTIME_S);
            SkillData.getSkillInfos().put(id, si);
        }
        offsets.set(null, testOffsets);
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
        chr.setJobHandler(new Adele(chr));
        for (int id : new int[]{Adele.IMPALE, Adele.HEXA_IMPALE}) {
            Skill skill = SkillData.getSkillDeepCopyById(id);
            skill.setCurrentLevel(1);
            chr.getSkills().add(skill);
        }
    }

    @After
    public void restore() throws Exception {
        offsets.set(null, savedOffsets);
        savedInfo.forEach((id, si) -> {
            if (si == null) {
                SkillData.getSkillInfos().remove(id);
            } else {
                SkillData.getSkillInfos().put(id, si);
            }
        });
    }

    private boolean attack() {
        AttackInfo ai = new AttackInfo();
        ai.skillId = Adele.HEXA_IMPALE;
        ai.slv = 1;
        return chr.checkAndSetSkillCooltime(Adele.HEXA_IMPALE, ai, new SkillUseInfo(), SkillUseSource.AttackUseRequest);
    }

    private boolean shootObj() {
        SkillUseInfo sui = new SkillUseInfo();
        sui.skillID = Adele.HEXA_IMPALE;
        sui.slv = 1;
        return chr.checkAndSetSkillCooltime(Adele.HEXA_IMPALE, new AttackInfo(), sui, SkillUseSource.ShootObjCreateRequest);
    }

    @Test
    public void hexaImpaleInheritsImpalesShootObjStart() {
        List<SkillCooldownStart.Rule> rules = SkillCooldownStart.started(Adele.HEXA_IMPALE, SkillCooldownStart.Trigger.shootobj);
        Assert.assertEquals(1, rules.size());
        Assert.assertEquals(Adele.IMPALE, rules.get(0).key());
        Assert.assertEquals(Adele.HEXA_IMPALE, rules.get(0).timeSkill());
        Assert.assertTrue(SkillCooldownStart.started(Adele.HEXA_IMPALE, SkillCooldownStart.Trigger.attack).isEmpty());
    }

    @Test
    public void theAttackGoesThroughAndTheProjectileStartsSevenSeconds() {
        Assert.assertTrue(attack());
        Assert.assertFalse(chr.hasSkillOnCooldown(Adele.IMPALE));
        Assert.assertTrue(shootObj());
        long left = chr.getRemainingCoolTime(Adele.IMPALE);
        Assert.assertTrue("left " + left, left > IMPALE_COOLTIME_MS - 1000 && left <= IMPALE_COOLTIME_MS);
        Assert.assertFalse(chr.hasSkillOnCooldown(Adele.HEXA_IMPALE));
    }

    @Test
    public void aSecondProjectileWaitsForTheCooldown() {
        Assert.assertTrue(shootObj());
        Assert.assertFalse(shootObj());
    }
}
