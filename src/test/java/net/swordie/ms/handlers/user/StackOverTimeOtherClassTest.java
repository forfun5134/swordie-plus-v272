package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * A class change keeps the old class's skills, and the client keeps its stack timers for them; the server leaves
 * those requests unanswered so the client stops asking (console-20261118-213107: 41001001 every ~2 s after the
 * Hayato became an Angelic Buster).
 */
public class StackOverTimeOtherClassTest {

    private static final int GRAZING_CUT = 41001001;
    private static final int HAYATO_1 = 4100;
    private static final int HAYATO_2 = 4110;
    private static final int HAYATO_4 = 4112;
    private static final int ANGELIC_BUSTER_1 = 6500;
    private static final int PHANTOM_4 = 2412;

    private final List<OutPacket> sent = new ArrayList<>();

    private Char charOfJob(int job) {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(job);
        return chr;
    }

    private static InPacket request(int skillId) {
        return new InPacket(ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(skillId).putInt(0).putInt(-1).array());
    }

    private int resultsSent() {
        return (int) sent.stream().filter(p -> p.getHeader() == OutHeader.STACK_OVER_TIME_SKILL_RESULT.getValue()).count();
    }

    @Test
    public void anotherClassesStackSkillGetsNoAnswer() {
        JobSkillHandler.handleStackOverTimeSkillIncreaseRequest(charOfJob(ANGELIC_BUSTER_1), request(GRAZING_CUT));
        Assert.assertEquals(0, resultsSent());
    }

    @Test
    public void ownClassStackSkillIsAnsweredAtEveryTier() {
        for (int job : new int[]{HAYATO_1, HAYATO_2, HAYATO_4}) {
            JobSkillHandler.handleStackOverTimeSkillIncreaseRequest(charOfJob(job), request(GRAZING_CUT));
        }
        Assert.assertEquals(3, resultsSent());
    }

    @Test
    public void classLineCoversEveryTierOfTheBranchOnly() {
        Assert.assertTrue(JobPathModule.isOnClassLine(HAYATO_1, HAYATO_4));
        Assert.assertTrue(JobPathModule.isOnClassLine(HAYATO_4, HAYATO_1));
        Assert.assertFalse(JobPathModule.isOnClassLine(HAYATO_1, ANGELIC_BUSTER_1));
        Assert.assertFalse(JobPathModule.isOnClassLine(120, 112)); // a Paladin root for a Hero
        Assert.assertFalse(JobPathModule.isOnClassLine(420, 434)); // a Bandit root for a Dual Blade
        Assert.assertTrue(JobPathModule.isOnClassLine(400, 434));
    }

    @Test
    public void keysPhantomsAndSharedSkillsAreNoOtherClasses() {
        Assert.assertFalse(JobPathModule.isOtherClassSkill(ANGELIC_BUSTER_1, -7));
        Assert.assertFalse(JobPathModule.isOtherClassSkill(PHANTOM_4, GRAZING_CUT));
        Assert.assertFalse(JobPathModule.isOtherClassSkill(ANGELIC_BUSTER_1, 80000000)); // a link skill root
        Assert.assertFalse(JobPathModule.isOtherClassSkill(ANGELIC_BUSTER_1, 40011001)); // Hayato's beginner root 4001
        Assert.assertTrue(JobPathModule.isOtherClassSkill(ANGELIC_BUSTER_1, GRAZING_CUT));
    }
}
