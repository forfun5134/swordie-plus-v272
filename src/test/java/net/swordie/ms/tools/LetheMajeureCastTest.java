package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.life.Summon;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Majeure's cast (192121003) as GMS answers it: the MP cost in a STAT_CHANGED first (exclusive byte 0, MP only), then
 * the vassals' empower and their icons as buff sets, with no buff reset (Lethe level 260.txt 20:34:43.620,
 * gms-1112-v272-friend1112b; with no vassals 2026-11-11 1928 Channel 1.txt 20:06:18.858, gms-1111-v272-lethe-friend).
 */
public class LetheMajeureCastTest {
    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 260;
    private static final int PAST_MS = 3_000;
    private static final int STAT_MASK_AT = 3;
    private static final int STAT_VALUE_AT = 11;
    private static final String MAJEURE_REQUEST = "f632b300ffffffffab88730b1e00000017edc2fef4a0225353e635e7010000000007000000011efeffffa2ffffff010000010033000000010000000000000000020000009861730bc084730b00000000ffffffff000100000000000000000001010000004df3c600160055736572204275666620536b696c6c2053797374656d00000000000000ffffffff000002000000";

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

    private void request() {
        SkillHandler.handleUserSkillUseRequest(chr.getClient(), new InPacket(HexFormat.of().parseHex(MAJEURE_REQUEST)));
    }

    private static int op(String line) {
        return Integer.parseInt(line.split("\t")[1]);
    }

    private static ByteBuffer body(String line) {
        return ByteBuffer.wrap(HexFormat.of().parseHex(line.split("\t")[2])).order(ByteOrder.LITTLE_ENDIAN);
    }

    private List<Integer> ops() {
        return sink.stream().filter(line -> line.startsWith("SELF\t")).map(LetheMajeureCastTest::op).toList();
    }

    @Test
    public void theMpCostComesFirstAsAnMpOnlyStatChange() {
        int mpBefore = chr.getStat(Stat.mp);
        request();
        String first = sink.stream().filter(line -> line.startsWith("SELF\t")).findFirst().orElseThrow();
        Assert.assertEquals(OutHeader.STAT_CHANGED.getValue(), op(first));
        ByteBuffer b = body(first);
        Assert.assertEquals(0, b.get(0));
        Assert.assertEquals(Stat.mp.getVal(), b.getLong(STAT_MASK_AT));
        Assert.assertEquals(chr.getStat(Stat.mp), b.getInt(STAT_VALUE_AT));
        Assert.assertTrue(chr.getStat(Stat.mp) < mpBefore);
    }

    @Test
    public void eachVassalGetsItsEmpowerAndAnIconSetWithoutAReset() {
        request();
        List<Integer> ops = ops();
        long empowers = ops.stream().filter(op -> op == OutHeader.SUMMONED_VASSAL_EMPOWER.getValue()).count();
        long sets = ops.stream().filter(op -> op == OutHeader.TEMPORARY_STAT_SET.getValue()).count();
        Assert.assertEquals(vassals().size(), empowers);
        Assert.assertEquals(vassals().size(), sets);
        Assert.assertFalse(ops.contains((int) OutHeader.TEMPORARY_STAT_RESET.getValue()));
        Assert.assertEquals(1, ops.stream().filter(op -> op == OutHeader.STAT_CHANGED.getValue()).count());
        Assert.assertTrue(ops.indexOf((int) OutHeader.STAT_CHANGED.getValue())
                < ops.indexOf((int) OutHeader.SUMMONED_VASSAL_EMPOWER.getValue()));
        sink.stream().map(CastHarness::malformedStatSet).filter(Objects::nonNull).findFirst()
                .ifPresent(Assert::fail);
    }

    @Test
    public void theRefreshedIconKeepsOneOptionPerBeckon() {
        request();
        long icons = chr.getTemporaryStatManager().getCurrentStats().get(CharacterTemporaryStat.IndieBuffIcon).stream()
                .filter(o -> o.rOption == Lethe.BECKON_DREAD_KNIGHT).count();
        Assert.assertEquals(1, icons);
    }
}
