package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.Skill;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The skill record Ren's 4th job advancement sends: each learnable 4th job skill at level 0 with its master level. */
public class RenFourthJobGoldenTest {

    private static final int[][] SKILLS = {
            {161120013, 20}, {161120012, 30}, {161120011, 30}, {161121010, 5}, {161121009, 30}, {161120003, 30},
            {161120006, 20}, {161120001, 30}, {161121007, 10}, {161121005, 20}, {161121000, 30}};

    @Test
    public void skillRecordMatchesGms() {
        List<Skill> skills = new ArrayList<>();
        for (int[] s : SKILLS) {
            Skill skill = new Skill();
            skill.setSkillId(s[0]);
            skill.setCurrentLevel(0);
            skill.setMasterLevel(s[1]);
            skills.add(skill);
        }
        StringBuilder expected = new StringBuilder("A90000000B00");
        for (int[] s : SKILLS) {
            expected.append(String.format("%08X", Integer.reverseBytes(s[0])))
                    .append("00000000")
                    .append(String.format("%08X", Integer.reverseBytes(s[1])))
                    .append("008005BB46E61702");
        }
        expected.append("00");
        assertBytes(expected.toString(), WvsContext.changeSkillRecordResult(skills, false, false, false, false));
    }
}
