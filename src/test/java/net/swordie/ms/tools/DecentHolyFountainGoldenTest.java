package net.swordie.ms.tools;

import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.V271LocalStatsReader;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/** Decent Holy Fountain's area and buff icon against the GMS v272 logs (friend v272 logs, gms-1112-v272-friend1112). */
public class DecentHolyFountainGoldenTest {

    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 260;
    private static final int SLV = 30;
    private static final int DELAY_AT = 15;
    private static final int DURATION_AT = 66;
    private static final int OPCODE_BYTES = 2;
    private static final int BUFF_ICON_INDEX = 48;

    /** Erel Light.txt 18:58:44.974; 272 End Bosses.txt 18:34:46.266 has the same delay and duration. */
    private static final String GMS_AREA = "490700000063D1D0004988D7171E0000001001000093FFFFFFA00200002E0000"
            + "0000000000D80110000000000000000000000000000014000000000000000000"
            + "000060EA0000000000000000000000010000000000";

    /** Erel Light.txt 18:58:44.974, the set after the area: the icon alone, 60 s. */
    private static final String GMS_ICON_SET = "A500000000000000010000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000100000030000000010000004988D71701"
            + "000000D691DE070000000060EA00000000000000000000000000000000000000"
            + "000000000101000000000027FFFFFFFF";
    private static final int GMS_ICON_MS = 60000;

    private final List<String> sink = new ArrayList<>();
    private Char chr;

    @Before
    public void aCharacterInAField() {
        GameDataAssume.skills();
        Field field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr = CastHarness.newChar(1, LEVEL, sink, "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.NIGHT_WALKER_4.getJobId());
        chr.initBaseStats();
        field.getChars().add(chr);
        sink.clear();
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), Job.DECENT_HOLY_FOUNTAIN, SLV, null,
                new SkillUseInfo());
    }

    private byte[] sent(OutHeader header) {
        for (String line : sink) {
            String[] f = line.split("\t", -1);
            if (Integer.parseInt(f[1]) == header.getValue()) {
                return HexFormat.of().parseHex(f[2]);
            }
        }
        throw new AssertionError(header + " not sent: " + sink);
    }

    private static ByteBuffer le(byte[] b) {
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
    }

    @Test
    public void theAreaHasNoDelayAndLastsItsTime() {
        byte[] gms = HexFormat.of().parseHex(GMS_AREA);
        byte[] ours = sent(OutHeader.AFFECTED_AREA_CREATED);
        assertEquals(gms.length, ours.length);
        assertEquals(le(gms).getShort(DELAY_AT), le(ours).getShort(DELAY_AT));
        assertEquals(le(gms).getInt(DURATION_AT), le(ours).getInt(DURATION_AT));
    }

    @Test
    public void theCastShowsTheFountainsIconAfterTheArea() {
        byte[] gms = HexFormat.of().parseHex(GMS_ICON_SET);
        byte[] gmsBody = Arrays.copyOfRange(gms, OPCODE_BYTES, gms.length);
        assertEquals(V271LocalStatsReader.indieSkills(gmsBody).get(BUFF_ICON_INDEX),
                V271LocalStatsReader.indieSkills(sent(OutHeader.TEMPORARY_STAT_SET)).get(BUFF_ICON_INDEX));
        Option icon = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieBuffIcon, Job.DECENT_HOLY_FOUNTAIN);
        assertNotNull(icon);
        assertEquals(GMS_ICON_MS, icon.tOption);
        List<Integer> ops = sink.stream().map(l -> Integer.parseInt(l.split("\t")[1])).toList();
        assertEquals(ops.indexOf((int) OutHeader.AFFECTED_AREA_CREATED.getValue()) + 1,
                ops.indexOf((int) OutHeader.TEMPORARY_STAT_SET.getValue()));
    }
    /** GMS: y presses heal, the last one turns the area into Vestige of Divinity, later presses get no reply. */
    @Test
    public void thePressesHealThenTheAreaBecomesTheVestige() {
        var field = chr.getField();
        var aa = (AffectedArea) field.getLifes().values().stream()
                .filter(l -> l instanceof AffectedArea).findFirst().orElseThrow();
        int presses = aa.getHealsLeft();
        assertEquals(SkillInfo.class,
                SkillData.getSkillInfoById(Job.DECENT_HOLY_FOUNTAIN).getClass());
        for (int i = 0; i < presses; i++) {
            JobSkillHandler.useDecentHolyFountain(chr, aa);
        }
        assertEquals(0, aa.getHealsLeft());
        boolean vestige = field.getLifes().values().stream().anyMatch(l -> l instanceof AffectedArea a
                && a.getSkillID() == SkillConstants.VESTIGE_OF_DIVINITY);
        assertEquals(true, vestige);
        assertEquals(null, field.getLifeByObjectID(aa.getObjectId()));
    }

    /** String.wz 400001097: the fountain "restores party members' HP": the owner and its party only. */
    @Test
    public void onlyTheOwnerAndItsPartyCanUseIt() {
        var field = chr.getField();
        var aa = (AffectedArea) field.getLifes().values().stream()
                .filter(l -> l instanceof AffectedArea).findFirst().orElseThrow();
        Char other = CastHarness.newChar(2, LEVEL, new ArrayList<>(), "OTHER");
        other.setField(field);
        other.setJob(JobConstants.JobEnum.NIGHT_WALKER_4.getJobId());
        other.initBaseStats();
        field.getChars().add(other);
        int left = aa.getHealsLeft();

        JobSkillHandler.useDecentHolyFountain(other, aa);
        assertEquals("not in the owner's party", left, aa.getHealsLeft());

        Party party = new Party();
        party.addPartyMember(chr);
        party.addPartyMember(other);
        JobSkillHandler.useDecentHolyFountain(other, aa);
        assertEquals("a party member", left - 1, aa.getHealsLeft());
        JobSkillHandler.useDecentHolyFountain(chr, aa);
        assertEquals("the owner", left - 2, aa.getHealsLeft());
    }
}
