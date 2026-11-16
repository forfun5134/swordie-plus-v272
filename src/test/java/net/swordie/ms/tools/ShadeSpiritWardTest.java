package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.SpiritGuard;

public class ShadeSpiritWardTest {
    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 200;

    private final List<String> sink = new ArrayList<>();
    private Char chr;

    @Before
    public void aShadeWithEverySkill() {
        GameDataAssume.skills();
        Field field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr = CastHarness.newChar(1, LEVEL, sink, "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.SHADE_4.getJobId());
        AdminCommands.MaxSkills.execute(chr, new String[]{"maxskills"});
        chr.initBaseStats();
        field.getChars().add(chr);
        sink.clear();
    }

    @Test
    public void theWardIsSetBeforeItsEffect() {
        int skillId = Shade.SPIRIT_WARD_V271;
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), skillId, chr.getSkillLevel(skillId),
                new InPacket(new byte[0]), new SkillUseInfo());
        Assert.assertNotNull(chr.getTemporaryStatManager().getOptByCTSAndSkill(SpiritGuard, Shade.SPIRIT_WARD));
        List<Integer> ops = sink.stream().map(l -> Integer.parseInt(l.split("\t")[1])).toList();
        int set = ops.indexOf((int) OutHeader.TEMPORARY_STAT_SET.getValue());
        int effect = ops.indexOf((int) OutHeader.EFFECT.getValue());
        Assert.assertTrue(ops.toString(), set >= 0 && effect > set);
    }
}
