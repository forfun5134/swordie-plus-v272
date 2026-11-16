package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.resistance.Mechanic;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.Dice;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.KeyDownMoving;

public class MechanicSkillsTest {
    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 200;
    // Mechanic Skills.txt 13:23:52.434 USER_SKILL_USE_REQUEST, the part after the option: 2 locked-on enemies
    private static final String TWO_TARGETS = "02"
            + "24668D00C039830001000000010000000000000038000000" + "14FFFFFF3700000014FFFFFF000000000000000000000000"
            + "22668D00C039830001000000010000000100000041000000" + "14FFFFFF4100000014FFFFFF000000000100000000000000"
            + "5301000014FFFFFF01000000FFFFFFFF";

    private final List<String> sink = new ArrayList<>();
    private Char chr;

    @Before
    public void aMechanicWithEverySkill() {
        GameDataAssume.skills();
        Field field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr = CastHarness.newChar(1, LEVEL, sink, "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.MECHANIC_4.getJobId());
        AdminCommands.MaxSkills.execute(chr, new String[]{"maxskills"});
        chr.initBaseStats();
        chr.setPosition(new Position(305, -236));
        field.getChars().add(chr);
        sink.clear();
    }

    private List<Integer> opcodes() {
        return sink.stream().map(l -> Integer.parseInt(l.split("\t")[1])).toList();
    }

    @Test
    public void aimingHoldsMovingUntilTheKeyIsLetGo() {
        chr.getJobHandler().handleSkillPrepareStart(chr, Mechanic.ADV_HOMING_BEACON, new SkillUseInfo());
        Option held = chr.getTemporaryStatManager().getOptByCTSAndSkill(KeyDownMoving, Mechanic.ADV_HOMING_BEACON);
        Assert.assertNotNull(held);
        Assert.assertEquals(1, held.nOption);
        Assert.assertEquals(1, held.xOption);
        Assert.assertEquals(List.of((int) OutHeader.TEMPORARY_STAT_SET.getValue()), opcodes());
        sink.clear();
        chr.getJobHandler().handleSkillPrepareStop(chr, Mechanic.ADV_HOMING_BEACON, new SkillUseInfo());
        Assert.assertFalse(chr.getTemporaryStatManager().hasStat(KeyDownMoving));
        Assert.assertEquals(List.of((int) OutHeader.TEMPORARY_STAT_RESET.getValue()), opcodes());
    }

    @Test
    public void theCastFiresOneForceAtomAtTheLockedOnEnemies() {
        int skillId = Mechanic.ADV_HOMING_BEACON;
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), skillId, chr.getSkillLevel(skillId),
                new InPacket(HexFormat.of().parseHex(TWO_TARGETS)), new SkillUseInfo());
        Assert.assertEquals(1, opcodes().stream().filter(op -> op == OutHeader.CREATE_FORCE_ATOM.getValue()).count());
        ForceAtom fa = ((Mechanic) chr.getJobHandler()).homingBeaconForceAtom(skillId, List.of(0x8D6624, 0x8D6622));
        Assert.assertEquals(List.of(0x8D6624, 0x8D6622), fa.getTargetIdList());
        Assert.assertEquals(skillId, fa.getSkillId());
        Assert.assertEquals(new Position(305, -236), fa.getPosition());
        Assert.assertFalse(fa.getFaiList().isEmpty());
        for (ForceAtomInfo rocket : fa.getFaiList()) {
            Assert.assertEquals(50, rocket.getFirstImpact());
            Assert.assertEquals(500, rocket.getStartDelay());
            Assert.assertEquals(0, rocket.getMaxHitCount());
            Assert.assertTrue(rocket.getSecondImpact() >= 10 && rocket.getSecondImpact() <= 14);
            Assert.assertTrue(rocket.getAngle() >= 0 && rocket.getAngle() <= 49);
        }
    }

    private void cast(int skillId, String request) {
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), skillId, chr.getSkillLevel(skillId),
                new InPacket(HexFormat.of().parseHex(request)), new SkillUseInfo());
    }

    @Test
    public void aDiceRollSendsTheSetBeforeItsEffect() {
        for (int i = 0; i < 50 && !chr.getTemporaryStatManager().hasStat(Dice); i++) {
            sink.clear();
            cast(Mechanic.ROLL_OF_THE_DICE, "");
        }
        Assert.assertTrue(chr.getTemporaryStatManager().hasStat(Dice));
        List<Integer> ops = opcodes();
        int set = ops.indexOf((int) OutHeader.TEMPORARY_STAT_SET.getValue());
        int effect = ops.indexOf((int) OutHeader.EFFECT.getValue());
        Assert.assertTrue(set >= 0 && effect > set);
    }

    @Test
    public void theSecondGateSendsThePortalIconAgainWithItsTimeLeft() {
        cast(Mechanic.OPEN_PORTAL_GX9, "0A000A00");
        Option first = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieBuffIcon, Mechanic.OPEN_PORTAL_GX9);
        Assert.assertNotNull(first);
        long firstEnd = System.currentTimeMillis() + first.getRemainingTime();
        sink.clear();
        cast(Mechanic.OPEN_PORTAL_GX9, "64000A00");
        Assert.assertTrue(opcodes().contains((int) OutHeader.TEMPORARY_STAT_SET.getValue()));
        Option second = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieBuffIcon, Mechanic.OPEN_PORTAL_GX9);
        long secondEnd = System.currentTimeMillis() + second.getRemainingTime();
        Assert.assertTrue(Math.abs(secondEnd - firstEnd) < 1000);
    }
}
