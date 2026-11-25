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
import java.util.HexFormat;
import java.util.List;

/** A cast of Dominus: Eye of Eternity that the cooldown or the MP refuses leaves the vassals as they were (request: lethe 6.txt 21:34:01.216, gms-1112-v272-friend1112b). */
public class LetheEyeRefusedCastTest {
    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 280;
    private static final int COOLDOWN_MS = 60_000;
    private static final int PAST_MS = 3_000;
    private static final String EYE_REQUEST = "ee9be800ffffffffbcd8730b01000000614435c4bd5f4ce953e635e70100000000ffffffff000100000000000000000050070000004df3c60018005573657220437573746f6d20536b696c6c2053797374656d00000000ffffffff000002000000";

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

    private long leavesAt() {
        return vassals().stream().mapToLong(s -> s.getSpawnTime() + s.getSummonTerm()).sum();
    }

    private long empowers() {
        return sink.stream().filter(line -> line.split("\t")[1].equals(String.valueOf(OutHeader.SUMMONED_VASSAL_EMPOWER.getValue()))).count();
    }

    private void request() {
        SkillHandler.handleUserSkillUseRequest(chr.getClient(), new InPacket(HexFormat.of().parseHex(EYE_REQUEST)));
    }

    @Test
    public void anAcceptedCastEmpowersAndExtendsTheVassals() {
        long before = leavesAt();
        request();
        Assert.assertEquals(vassals().size(), empowers());
        Assert.assertTrue(leavesAt() > before);
    }

    @Test
    public void aCastOnCooldownLeavesTheVassalsAlone() {
        chr.addSkillCoolTime(Lethe.DOMINUS_EYE_OF_ETERNITY, COOLDOWN_MS);
        long before = leavesAt();
        long cooldown = chr.getSkillCooltimeBySkillId(Lethe.DOMINUS_EYE_OF_ETERNITY);
        request();
        Assert.assertEquals(0, empowers());
        Assert.assertEquals(before, leavesAt());
        Assert.assertEquals(cooldown, chr.getSkillCooltimeBySkillId(Lethe.DOMINUS_EYE_OF_ETERNITY));
    }

    @Test
    public void aCastWithoutTheMpLeavesTheVassalsAlone() {
        chr.getAvatarData().getCharacterStat().setMp(0);
        long before = leavesAt();
        request();
        Assert.assertEquals(0, empowers());
        Assert.assertEquals(before, leavesAt());
    }
}
