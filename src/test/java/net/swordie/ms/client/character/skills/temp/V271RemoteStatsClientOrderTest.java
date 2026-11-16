package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;

/**
 * Another player's buff block against the client's read order: GMS packets read to their exact end with the test's
 * reader, and so does every stat the server shows to other players, alone and all together, in the buff packet and in
 * the block of the enter packet. A misread here closes the game of everyone else in the map.
 */
public class V271RemoteStatsClientOrderTest {

    private static final Path GMS_SETS = Path.of("src/test/resources/v271-remote-stat-sets-gms.tsv");
    private static final int OPCODE_BYTES = 2;
    private static final int SKILL = 1001003;
    private static final int VALUE = 3;
    private static final int TERM = 30000;

    private static TemporaryStatManager tsm() {
        return new TemporaryStatManager(mock(Char.class));
    }

    private static Option option() {
        Option o = new Option();
        o.nOption = VALUE;
        o.rOption = SKILL;
        o.tOption = TERM;
        return o;
    }

    private static List<CharacterTemporaryStat> shown() {
        List<CharacterTemporaryStat> res = new ArrayList<>();
        for (CharacterTemporaryStat cts : CharacterTemporaryStat.values()) {
            if (V271RemoteStats.isSent(cts) || V271LocalStats.isGroup(cts) || V271RemoteStats.isShownIndie(cts)) {
                res.add(cts);
            }
        }
        return res;
    }

    private static byte[] block(Map<CharacterTemporaryStat, List<Option>> stats, boolean enter) {
        OutPacket out = new OutPacket(OutHeader.REMOTE_SET_TEMPORARY_STAT);
        if (enter) {
            V271RemoteStats.encodeEnter(out, tsm(), stats);
        } else {
            V271RemoteStats.encode(out, tsm(), stats);
        }
        byte[] data = out.getData();
        return Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
    }

    private static String misread(Map<CharacterTemporaryStat, List<Option>> stats, boolean enter) {
        byte[] block = block(stats, enter);
        try {
            int read = V271RemoteStatsReader.readSetBlock(block);
            return read == block.length ? null : "wrote " + block.length + " bytes, the client reads " + read;
        } catch (V271LocalStatsReader.Malformed e) {
            return e.getMessage();
        }
    }

    @Test
    public void gmsSetPacketsReadToTheirExactEnd() throws IOException {
        int rows = 0;
        for (String[] p : V271LocalStatsReader.rows(GMS_SETS)) {
            try {
                V271RemoteStatsReader.checkSetPacket(HexFormat.of().parseHex(p[1]));
            } catch (V271LocalStatsReader.Malformed e) {
                Assert.fail(p[0] + ": " + e.getMessage());
            }
            rows++;
        }
        Assert.assertTrue("GMS rows: " + rows, rows >= 20);
    }

    @Test
    public void everyShownStatAloneReadsToTheEnd() {
        List<String> bad = new ArrayList<>();
        for (CharacterTemporaryStat cts : shown()) {
            Map<CharacterTemporaryStat, List<Option>> stats = new EnumMap<>(CharacterTemporaryStat.class);
            stats.put(cts, List.of(option()));
            for (boolean enter : new boolean[]{false, true}) {
                String why = misread(stats, enter);
                if (why != null) {
                    bad.add(cts + (enter ? " (enter)" : "") + ": " + why);
                }
            }
        }
        Assert.assertTrue(String.join("\n", bad), bad.isEmpty());
    }

    @Test
    public void allShownStatsTogetherReadToTheEnd() {
        Map<CharacterTemporaryStat, List<Option>> stats = new EnumMap<>(CharacterTemporaryStat.class);
        for (CharacterTemporaryStat cts : shown()) {
            stats.put(cts, List.of(option()));
        }
        Assert.assertNull(misread(stats, false));
        Assert.assertNull(misread(stats, true));
    }

    @Test
    public void anEnterBlockWithNoBuffsReadsToTheEnd() {
        Assert.assertNull(misread(new EnumMap<>(CharacterTemporaryStat.class), true));
    }
}
