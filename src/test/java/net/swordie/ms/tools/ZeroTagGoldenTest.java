package net.swordie.ms.tools;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Tagging as GMS answers it: the Dual Combat cooldown first, the other form's snapshot carrying the client's Time Force, then only the changed stats. */
public class ZeroTagGoldenTest {

    private static final int ZERO_JOB = 10112;
    private static final int LEVEL = 100;
    private static final int CHAR_ID = 1000001;
    private static final int HP = 21503;
    private static final int OTHER_FORM_HP = 6485;
    private static final int MP = 100;
    private static final String TAG_REQUEST = "6400000057000000ffffffff";
    private static final String OUT_OF_RANGE_REQUEST = "64000000ff000000ffffffff";
    private static final String FORM_INFO_SERVER_TIME_FORCE = "c70001ff53000064000000ff53000064000000";
    private static final String COOLDOWN = "01000000f6e5f505b80b000000000000";
    private static final String FORM_INFO = "c70001ff53000057000000ff53000064000000";
    private static final String HP_MASK_AND_VALUE = "0004000000000000" + "55190000";

    private static String body(String line) {
        return line.split("\t")[2];
    }

    private static int opcode(String line) {
        return Integer.parseInt(line.split("\t")[1]);
    }

    @Test
    public void tagAnswersLikeGms() {
        GameDataAssume.skills();
        List<String> sink = new ArrayList<>();
        Char chr = CastHarness.newChar(CHAR_ID, LEVEL, sink, "SELF");
        Field field = new Field(100000000);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr.setField(field);
        field.getChars().add(chr);
        chr.setJob(ZERO_JOB);
        chr.getAvatarData().getCharacterStat().setHp(HP);
        chr.getAvatarData().getCharacterStat().setMaxHp(HP);
        chr.getAvatarData().getCharacterStat().setMp(MP);
        chr.getAvatarData().getCharacterStat().setMaxMp(MP);
        ZeroInfo info = new ZeroInfo();
        info.setSubHP(OTHER_FORM_HP);
        info.setSubMHP(HP);
        info.setSubMP(MP);
        info.setSubMMP(MP);
        chr.setZeroInfo(info);
        sink.clear();

        JobSkillHandler.handleZeroTag(chr.getClient(), new InPacket(HexFormat.of().parseHex(TAG_REQUEST)));

        assertEquals(OutHeader.COOLTIME_SET_MS.getValue(), opcode(sink.get(0)));
        assertEquals(COOLDOWN, body(sink.get(0)));
        assertEquals(OutHeader.ZERO_INFO.getValue(), opcode(sink.get(1)));
        assertEquals(FORM_INFO, body(sink.get(1)));
        assertEquals(OutHeader.STAT_CHANGED.getValue(), opcode(sink.get(2)));
        assertTrue(body(sink.get(2)).contains(HP_MASK_AND_VALUE));
    }

    @Test
    public void tagIgnoresATimeForceAboveTheMaximum() {
        GameDataAssume.skills();
        List<String> sink = new ArrayList<>();
        Char chr = CastHarness.newChar(CHAR_ID, LEVEL, sink, "SELF");
        Field field = new Field(100000000);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr.setField(field);
        field.getChars().add(chr);
        chr.setJob(ZERO_JOB);
        chr.getAvatarData().getCharacterStat().setHp(HP);
        chr.getAvatarData().getCharacterStat().setMaxHp(HP);
        chr.getAvatarData().getCharacterStat().setMp(MP);
        chr.getAvatarData().getCharacterStat().setMaxMp(MP);
        ZeroInfo info = new ZeroInfo();
        info.setSubHP(OTHER_FORM_HP);
        info.setSubMHP(HP);
        info.setSubMP(MP);
        info.setSubMMP(MP);
        chr.setZeroInfo(info);
        sink.clear();

        JobSkillHandler.handleZeroTag(chr.getClient(), new InPacket(HexFormat.of().parseHex(OUT_OF_RANGE_REQUEST)));

        assertEquals(FORM_INFO_SERVER_TIME_FORCE, body(sink.get(1)));
    }
}
