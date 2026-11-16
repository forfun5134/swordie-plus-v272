package net.swordie.ms.client.character.skills.temp;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * Reads another player's buff block the way the v271 client does (decoder 0x1413ff7b0) and fails on the first field
 * that does not fit: mask, the early per-stat fields, 1 1 1 4, part a, the stop-force-atom record, the group list, the
 * Indie section, part b, the speed byte, part c. The per-stat fields come from v271-remote-stat-fields.tsv.
 */
public final class V271RemoteStatsReader {

    /** delay and the flag byte after the block of REMOTE_SET_TEMPORARY_STAT. */
    public static final int SET_TAIL_BYTES = 2 + 1;
    private static final Path FIELDS = Path.of("src/test/resources/v271-remote-stat-fields.tsv");
    private static final int INDIE_LAST = 90;
    private static final int ATOM_HEAD_BYTES = 3 * Integer.BYTES;

    private record Fields(int index, String part, int bytes) {
    }

    private static final List<Fields> FIELD_ROWS = loadFields();

    private V271RemoteStatsReader() {
    }

    private static List<Fields> loadFields() {
        List<Fields> res = new ArrayList<>();
        for (String[] p : V271LocalStatsReader.rows(FIELDS)) {
            int bytes = 0;
            for (String width : p[2].isBlank() ? new String[0] : p[2].split(" ")) {
                bytes += Integer.parseInt(width);
            }
            res.add(new Fields(Integer.parseInt(p[0]), p[1], bytes));
        }
        return res;
    }

    private static void readPart(ByteBuffer in, BitSet mask, String part) {
        for (Fields f : FIELD_ROWS) {
            if (f.part.equals(part) && mask.get(f.index)) {
                V271LocalStatsReader.skip(in, f.bytes);
            }
        }
    }

    /** @return the bytes the client reads for the block (mask to the last field) */
    public static int readSetBlock(byte[] block) {
        BitSet mask = V271LocalStatsReader.mask(block);
        ByteBuffer in = ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN);
        in.position(V271LocalStatsReader.MASK_BYTES);
        try {
            readPart(in, mask, "early");
            V271LocalStatsReader.skip(in, 1 + 1 + 1 + Integer.BYTES);
            readPart(in, mask, "a");
            V271LocalStatsReader.skip(in, ATOM_HEAD_BYTES);
            V271LocalStatsReader.skip(in, V271LocalStatsReader.count(in, "stop force atom angle") * Integer.BYTES);
            V271LocalStatsReader.readGroups(in);
            int indie = in.getInt();
            if (indie < 0 || indie > INDIE_LAST + 1) {
                throw new V271LocalStatsReader.Malformed("Indie count " + indie);
            }
            for (int i = 0; i < indie; i++) {
                V271LocalStatsReader.skip(in, Integer.BYTES);
                V271LocalStatsReader.readIndieOptions(in);
            }
            readPart(in, mask, "b");
            V271LocalStatsReader.skip(in, 1);
            readPart(in, mask, "c");
        } catch (BufferUnderflowException | IllegalArgumentException e) {
            throw new V271LocalStatsReader.Malformed("the client reads past the end at " + in.position() + " of "
                    + block.length);
        }
        return in.position();
    }

    /** Checks a REMOTE_SET_TEMPORARY_STAT body after its character id: the block, then exactly the closing fields. */
    public static void checkSetPacket(byte[] afterCharacterId) {
        int read = readSetBlock(afterCharacterId);
        if (afterCharacterId.length - read != SET_TAIL_BYTES) {
            throw new V271LocalStatsReader.Malformed((afterCharacterId.length - read)
                    + " bytes follow the block, the client reads " + SET_TAIL_BYTES);
        }
    }
}
