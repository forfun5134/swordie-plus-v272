package net.swordie.ms.client.character.commands;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.FlashSlashStack;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/** !cd fills every stack skill the way a boss waiting room does, and keeps them full while it is on. */
public class CooldownBypassStacksTest {

    private static final int HEROS_ASCENT = 1141502; // v272 Skill.wz 114.img 6thCount 3

    private Char chr;
    private final List<OutPacket> sent = new ArrayList<>();

    @Before
    public void aHeroWithFlashBlade() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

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
        chr.setField(new Field(100000000));
        learn(Hero.FLASH_BLADE);
        chr.setJobHandler(new Hero(chr));
    }

    private void learn(int skillId) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        skill.setCurrentLevel(skill.getMaxLevel());
        chr.getSkills().add(skill);
    }

    private TemporaryStatManager tsm() {
        return chr.getTemporaryStatManager();
    }

    private int flashBlades() {
        return tsm().hasStat(FlashSlashStack) ? tsm().getOption(FlashSlashStack).nOption : 0;
    }

    private int flashBladeMax() {
        return Math.max(1, chr.getSkillStatValue(SkillStat.w, Hero.FLASH_BLADE));
    }

    private void spendFlashBlades() {
        tsm().putCharacterStatValue(FlashSlashStack, new Option(0, Hero.FLASH_BLADE, 0));
    }

    private void cd() {
        AdminCommands.BypassSkillCD.execute(chr, new String[]{"cd"});
    }

    private long sentWith(OutHeader header) {
        return sent.stream().filter(p -> p.getHeader() == header.getValue()).count();
    }

    @Test
    public void turningItOnFillsTheStacks() {
        spendFlashBlades();
        cd();
        assertTrue(chr.hasSkillCDBypass());
        assertEquals(flashBladeMax(), flashBlades());
    }

    @Test
    public void whileOnASpentStackComesStraightBack() {
        cd();
        spendFlashBlades();
        chr.keepStacksFullOnCdBypass(Hero.FLASH_BLADE);
        assertEquals(flashBladeMax(), flashBlades());
    }

    @Test
    public void whileOffNothingIsRefilled() {
        cd();
        cd();
        spendFlashBlades();
        chr.keepStacksFullOnCdBypass(Hero.FLASH_BLADE);
        assertEquals(0, flashBlades());
    }

    @Test
    public void inABossRunTheAscentUsesAreSentFull() {
        GameDataAssume.wz();
        assertTrue("Hero's Ascent has 6thCount uses", SkillData.getSixthCount(HEROS_ASCENT) > 0);
        learn(HEROS_ASCENT);
        chr.setInstance(mock(Instance.class));
        cd();
        assertEquals(1, sentWith(OutHeader.SIXTH_SKILL_COUNT));
    }
}
