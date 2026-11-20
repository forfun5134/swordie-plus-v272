package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.jobs.adventurer.thief.BladeMaster;
import net.swordie.ms.client.jobs.cygnus.NightWalker;
import net.swordie.ms.client.jobs.cygnus.ThunderBreaker;
import net.swordie.ms.client.jobs.flora.Adele;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;

/**
 * These HEXA attacks periodically come out enhanced. A character learns the normal form, which stays free to spam; the
 * enhanced form is a hidden skill nobody learns and holds the 6 second cooldown. It goes through each class's own
 * handler, as several of them decide for themselves what skips a cooldown.
 */
@RunWith(Parameterized.class)
public class HiddenEnhancedAttackCooldownTest {

    private static final int COOLDOWN_MS = 6_000;

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> skills() {
        return Arrays.asList(new Object[][]{
                {"HEXA Big Bang", 2341002, 2341003, (Function<Char, Job>) Bishop::new},
                {"HEXA Arrow Stream", 3141002, 3141003, (Function<Char, Job>) BowMaster::new},
                {"HEXA Quintuple Star", 14141000, 14141002, (Function<Char, Job>) NightWalker::new},
                {"HEXA Thunderbolt", 15141003, 15141004, (Function<Char, Job>) ThunderBreaker::new},
                {"HEXA Cleave", 151141000, 151141001, (Function<Char, Job>) Adele::new},
                {"HEXA Blade Fury", 4361003, 4361004, (Function<Char, Job>) BladeMaster::new},
        });
    }

    @Parameterized.Parameter
    public String name;
    @Parameterized.Parameter(1)
    public int learned;
    @Parameterized.Parameter(2)
    public int enhanced;
    @Parameterized.Parameter(3)
    public Function<Char, Job> handler;

    private Char chr;
    private final List<OutPacket> sent = new ArrayList<>();

    @Before
    public void aCharacterWhoLearnedTheNormalForm() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public int getTotalStat(BaseStat stat) {
                return 0; // no cooldown reductions from gear, Union or the like
            }

            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setJobHandler(handler.apply(chr));
        Skill skill = SkillData.getSkillDeepCopyById(learned);
        skill.setCurrentLevel(1);
        chr.getSkills().add(skill);
    }

    private boolean attackWith(int skillId) {
        return chr.checkAndSetSkillCooltime(skillId, new AttackInfo(), new SkillUseInfo(), SkillUseSource.AttackUseRequest);
    }

    @Test
    public void theEnhancedFormStartsItsCooldownAndTheNextIsRefused() {
        Assert.assertTrue(attackWith(enhanced));
        long left = chr.getRemainingCoolTime(enhanced);
        Assert.assertTrue("remaining " + left, left > COOLDOWN_MS - 2_000 && left <= COOLDOWN_MS);
        Assert.assertFalse(attackWith(enhanced));
    }

    @Test
    public void theEnhancedFormSendsItsCooldownInMillisecondsOnItsOwnId() {
        Assert.assertTrue(attackWith(enhanced));
        Assert.assertFalse(attackWith(enhanced));
        Assert.assertEquals(1, sent.size());
        ByteBuffer packet = ByteBuffer.wrap(sent.get(0).getData()).order(ByteOrder.LITTLE_ENDIAN);
        Assert.assertEquals(OutHeader.COOLTIME_SET_MS.getValue(), packet.getShort());
        Assert.assertEquals(1, packet.getInt());
        Assert.assertEquals(enhanced, packet.getInt());
        int ms = packet.getInt();
        Assert.assertTrue("sent " + ms, ms > COOLDOWN_MS - 2_000 && ms <= COOLDOWN_MS);
    }

    @Test
    public void theNormalFormStaysFreeToUseDuringTheCooldown() {
        Assert.assertTrue(attackWith(enhanced));
        Assert.assertTrue(attackWith(learned));
        Assert.assertTrue(attackWith(learned));
    }

    @Test
    public void theNormalFormStartsNoCooldown() {
        Assert.assertTrue(attackWith(learned));
        Assert.assertEquals(0, chr.getRemainingCoolTime(enhanced));
        Assert.assertEquals(0, chr.getRemainingCoolTime(learned));
    }

    @Test
    public void aCharacterWhoHasNotLearnedItGetsNoCooldownFromIt() {
        chr.getSkills().clear();
        Assert.assertTrue(attackWith(enhanced));
        Assert.assertEquals(0, chr.getRemainingCoolTime(enhanced));
    }
}
