package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStatsReader;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.HexFormat;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** The buff packets GMS answers the first two Tide of Battle stack requests with (link level 2: 3% a stack, 10 s). */
public class TideOfBattleStackGoldenTest {

    private static final int MAX_STACKS = 4;
    private static final int DAMAGE_PER_STACK = 3;
    private static final int SECONDS = 10;
    private static final int OPCODE_BYTES = 2;
    private static final int INDIE_DAM_R = 26;
    private static final int STACK_STAT = 490;
    /** The damage entry's key and elapsed time: the server's clock when it was set. */
    private static final int ENTRY_CLOCK_AT = 43;
    private static final int ENTRY_CLOCK_BYTES = 8;
    /** The count of the character's buffs, five bytes from the end. */
    private static final int BUFF_COUNT_FROM_END = 5;

    private static final String FIRST = "01000cb5c4041027000000000000000000000000000000010000001a000000010000000cb5c404"
            + "03000000081a665000000000102700000000000000000000000000000000000000000000000101000000000007ffffffff";
    private static final String SECOND = "02000cb5c4041027000000000000000000000000000000010000001a000000010000000cb5c404"
            + "06000000601e665000000000102700000000000000000000000000000000000000000000000101000000000008ffffffff";

    private static byte[] request(TemporaryStatManager tsm, Char chr, int sends) {
        JobSkillHandler.addTideOfBattleStack(tsm, Job.TIDE_OF_BATTLE, MAX_STACKS, DAMAGE_PER_STACK, SECONDS);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        int seen = 0;
        for (OutPacket packet : sent.getAllValues()) {
            byte[] data = packet.getData();
            int op = (data[0] & 0xff) | ((data[1] & 0xff) << 8);
            if (op == OutHeader.TEMPORARY_STAT_SET.getValue() && ++seen == sends) {
                return Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
            }
        }
        throw new AssertionError("no buff packet for request " + sends);
    }

    private static String comparable(byte[] afterMask) {
        byte[] b = afterMask.clone();
        Arrays.fill(b, ENTRY_CLOCK_AT, ENTRY_CLOCK_AT + ENTRY_CLOCK_BYTES, (byte) 0);
        b[b.length - BUFF_COUNT_FROM_END] = 0;
        return HexFormat.of().formatHex(b);
    }

    private static void assertAnswer(String gms, byte[] body) {
        V271LocalStatsReader.checkSetPacket(body);
        var mask = V271LocalStatsReader.mask(body);
        Assert.assertEquals(2, mask.cardinality());
        Assert.assertTrue(mask.get(INDIE_DAM_R) && mask.get(STACK_STAT));
        byte[] afterMask = Arrays.copyOfRange(body, V271LocalStatsReader.MASK_BYTES, body.length);
        Assert.assertEquals(comparable(HexFormat.of().parseHex(gms)), comparable(afterMask));
    }

    @Test
    public void eachRequestAddsAStackAsGms() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        assertAnswer(FIRST, request(tsm, chr, 1));
        assertAnswer(SECOND, request(tsm, chr, 2));
    }

    @Test
    public void stacksStopAtTheSkillsMost() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        byte[] last = null;
        for (int i = 1; i <= MAX_STACKS + 2; i++) {
            last = request(tsm, chr, i);
        }
        byte[] afterMask = Arrays.copyOfRange(last, V271LocalStatsReader.MASK_BYTES, last.length);
        Assert.assertEquals(MAX_STACKS, afterMask[0]);
    }
}
