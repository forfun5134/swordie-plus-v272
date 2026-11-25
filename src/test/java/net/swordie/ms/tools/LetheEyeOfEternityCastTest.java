package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.life.Summon;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Dominus: Eye of Eternity's cast (192141500) as GMS v272 answers it in all 11 logged casts: the MP change, the cooldown,
 * each vassal's empower, one icon set per Vargr and Dread Knight, then IndieNotDamaged, Holding and the Origin cooldown
 * buff each with its change point, and no unlock after them (lethe 6.txt 21:34:01.264, gms-1112-v272-friend1112b;
 * Quanah Lethe.txt 17:40:37.360, gms-1117-v272-quanah-lethe).
 */
public class LetheEyeOfEternityCastTest {
    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 260;
    private static final int PAST_MS = 3_000;
    private static final int OWN_STATS_SET = 3;
    private static final int OWNER_HEX = 8;
    private static final int TAIL_HEX_FROM = 16;
    private static final String EYE_REQUEST = "ee9be800ffffffffbcd8730b01000000614435c4bd5f4ce953e635e70100000000ffffffff000100000000000000000050070000004df3c60018005573657220437573746f6d20536b696c6c2053797374656d00000000ffffffff000002000000";
    /** lethe 6.txt 21:34:01.264: the empower GMS sent each vassal after the cast, from the applied flag on */
    private static final String GMS_EMPOWER = "4df3c6003e8e100001102700000000000000";

    private final List<String> sink = new ArrayList<>();
    private Char chr;
    private Field field;

    @Before
    public void aLetheWithVassalsOut() {
        GameDataAssume.skills();
        GameDataAssume.fields();
        field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr = CastHarness.newChar(0xc6f34d, LEVEL, sink, "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.LETHE_4.getJobId());
        AdminCommands.MaxSkills.execute(chr, new String[]{"maxskills"});
        chr.initBaseStats();
        field.getChars().add(chr);
        chr.getJobHandler().onWarp(null, field);
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), Lethe.BECKON_VARGR,
                chr.getSkillLevel(Lethe.BECKON_VARGR), null, new SkillUseInfo());
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), Lethe.BECKON_DREAD_KNIGHT,
                chr.getSkillLevel(Lethe.BECKON_DREAD_KNIGHT), null, new SkillUseInfo());
        Assert.assertFalse(vassals().isEmpty());
        for (Summon vassal : vassals()) {
            vassal.setSpawnTime(vassal.getSpawnTime() - PAST_MS);
        }
        sink.clear();
    }

    private List<Summon> vassals() {
        return field.getSummons().stream().filter(s -> s.getChr() == chr).toList();
    }

    private void request() {
        SkillHandler.handleUserSkillUseRequest(chr.getClient(), new InPacket(HexFormat.of().parseHex(EYE_REQUEST)));
    }

    private List<String> self() {
        return sink.stream().filter(line -> line.startsWith("SELF\t")).toList();
    }

    private static int op(String line) {
        return Integer.parseInt(line.split("\t")[1]);
    }

    @Test
    public void theCastIsAnsweredInGmsOrderWithNoUnlock() {
        request();
        int n = vassals().size();
        List<Integer> expected = new ArrayList<>();
        expected.add((int) OutHeader.STAT_CHANGED.getValue());
        expected.add((int) OutHeader.COOLTIME_SET_MS.getValue());
        expected.addAll(Collections.nCopies(n, (int) OutHeader.SUMMONED_VASSAL_EMPOWER.getValue()));
        expected.addAll(Collections.nCopies(n, (int) OutHeader.TEMPORARY_STAT_SET.getValue()));
        for (int i = 0; i < OWN_STATS_SET; i++) {
            expected.add((int) OutHeader.TEMPORARY_STAT_SET.getValue());
            expected.add((int) OutHeader.STAT_CHANGED.getValue());
        }
        Assert.assertEquals(expected, self().stream().map(LetheEyeOfEternityCastTest::op).toList());
        sink.stream().map(CastHarness::malformedStatSet).filter(Objects::nonNull).findFirst()
                .ifPresent(Assert::fail);
    }

    @Test
    public void eachVassalIsEmpoweredForGmsTime() {
        request();
        String tail = GMS_EMPOWER.substring(TAIL_HEX_FROM);
        List<String> empowers = self().stream().filter(line -> op(line) == OutHeader.SUMMONED_VASSAL_EMPOWER.getValue())
                .map(line -> line.split("\t")[2]).toList();
        Assert.assertEquals(vassals().size(), empowers.size());
        for (String e : empowers) {
            Assert.assertEquals(GMS_EMPOWER.substring(0, OWNER_HEX), e.substring(0, OWNER_HEX));
            Assert.assertEquals(tail, e.substring(TAIL_HEX_FROM));
        }
    }
}
