package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The local buff set block against the client's read order: GMS packets read to their exact end with the test's
 * reader, and so does every stat the server can send, alone and all together. A stat added to the table without its
 * explicit field, or with the field in the wrong place, fails here before a client misreads the packet.
 */
public class V271LocalStatsClientOrderTest {

    private static final Path GMS_SETS = Path.of("src/test/resources/v271-local-stat-sets-gms.tsv");
    private static final Path GMS_RESETS = Path.of("src/test/resources/v271-local-stat-resets-gms.tsv");
    private static final int OPCODE_BYTES = 2;
    private static final int SKILL = 1001003;
    private static final int VALUE = 3;
    private static final int TERM = 30000;

    private static TemporaryStatManager tsm() {
        Char chr = mock(Char.class);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        return new TemporaryStatManager(chr);
    }

    private static Option option() {
        Option o = new Option();
        o.nOption = VALUE;
        o.rOption = SKILL;
        o.tOption = TERM;
        return o;
    }

    private static List<CharacterTemporaryStat> sendable() {
        List<CharacterTemporaryStat> res = new ArrayList<>();
        for (CharacterTemporaryStat cts : CharacterTemporaryStat.values()) {
            if (V271LocalStats.isSent(cts)) {
                res.add(cts);
            }
        }
        return res;
    }

    private static byte[] setBlock(Map<CharacterTemporaryStat, List<Option>> stats) {
        OutPacket out = new OutPacket(OutHeader.TEMPORARY_STAT_SET);
        V271LocalStats.encodeSet(out, tsm(), stats);
        byte[] data = out.getData();
        return Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
    }

    private static int checkGmsRows(Path file, Consumer<byte[]> check) throws IOException {
        int rows = 0;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] p = line.split("\t");
            try {
                check.accept(HexFormat.of().parseHex(p[1]));
            } catch (V271LocalStatsReader.Malformed e) {
                Assert.fail(p[0] + ": " + e.getMessage());
            }
            rows++;
        }
        return rows;
    }

    @Test
    public void gmsSetPacketsReadToTheirExactEnd() throws IOException {
        int rows = checkGmsRows(GMS_SETS, V271LocalStatsReader::checkSetPacket);
        Assert.assertTrue("GMS rows: " + rows, rows > 100);
    }

    @Test
    public void gmsResetPacketsReadToTheirExactEnd() throws IOException {
        int rows = checkGmsRows(GMS_RESETS, V271LocalStatsReader::checkResetPacket);
        Assert.assertTrue("GMS rows: " + rows, rows >= 10);
    }

    @Test
    public void everySendableStatsResetReadsToTheEnd() {
        List<String> bad = new ArrayList<>();
        for (CharacterTemporaryStat cts : sendable()) {
            Map<CharacterTemporaryStat, List<Option>> removed = new EnumMap<>(CharacterTemporaryStat.class);
            removed.put(cts, List.of(option()));
            OutPacket out = new OutPacket(OutHeader.TEMPORARY_STAT_RESET);
            out.encodeArr(new byte[V271LocalStatsReader.RESET_HEAD_BYTES]);
            V271LocalStats.encodeReset(out, tsm(), removed);
            out.encodeInt(0);
            byte[] data = out.getData();
            try {
                V271LocalStatsReader.checkResetPacket(Arrays.copyOfRange(data, OPCODE_BYTES, data.length));
            } catch (V271LocalStatsReader.Malformed e) {
                bad.add(cts + " (index " + V271LocalStats.getIndex(cts) + "): " + e.getMessage());
            }
        }
        Assert.assertTrue(String.join("\n", bad), bad.isEmpty());
    }

    @Test
    public void writerFieldListsFollowTheClientOrder() {
        assertSubsequence("early", V271LocalStats.EXTRAS_EARLY);
        assertSubsequence("late", V271LocalStats.EXTRAS_LATE);
    }

    private static void assertSubsequence(String part, CharacterTemporaryStat[] ours) {
        List<Integer> client = V271LocalStatsReader.fields().stream().filter(f -> f.part().equals(part))
                .map(V271LocalStatsReader.Fields::index).toList();
        int at = -1;
        for (CharacterTemporaryStat cts : ours) {
            int pos = client.indexOf(V271LocalStats.getIndex(cts));
            Assert.assertTrue(cts + " has no " + part + " field in the client", pos >= 0);
            Assert.assertTrue(cts + " is read before the stat listed ahead of it", pos >= at);
            at = pos;
        }
    }

    @Test
    public void everySendableStatAloneReadsToTheEnd() {
        List<String> bad = new ArrayList<>();
        for (CharacterTemporaryStat cts : sendable()) {
            Map<CharacterTemporaryStat, List<Option>> stats = new EnumMap<>(CharacterTemporaryStat.class);
            stats.put(cts, List.of(option()));
            byte[] block = setBlock(stats);
            try {
                int read = V271LocalStatsReader.readSetBlock(block);
                if (read != block.length) {
                    bad.add(cts + " (index " + V271LocalStats.getIndex(cts) + "): wrote " + block.length
                            + " bytes, the client reads " + read);
                }
            } catch (V271LocalStatsReader.Malformed e) {
                bad.add(cts + " (index " + V271LocalStats.getIndex(cts) + "): " + e.getMessage());
            }
        }
        Assert.assertTrue(String.join("\n", bad), bad.isEmpty());
    }

    @Test
    public void allSendableStatsTogetherReadToTheEnd() {
        Map<CharacterTemporaryStat, List<Option>> stats = new EnumMap<>(CharacterTemporaryStat.class);
        for (CharacterTemporaryStat cts : sendable()) {
            stats.put(cts, List.of(option()));
        }
        byte[] block = setBlock(stats);
        Assert.assertEquals(block.length, V271LocalStatsReader.readSetBlock(block));
    }
}
