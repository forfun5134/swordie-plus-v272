package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.mockito.Mockito.mock;

/** A self-cast buff set as GMS 271.5 sends it: the same bytes from the same options. */
public class V271LocalStatsGmsEntryTest {

    private static final int OPCODE_BYTES = 2;
    private static final int COUNT_BYTE_FROM_END = 5;
    private static final int MASK_BYTES = 160;

    private static String maskAt(int index) {
        byte[] mask = new byte[MASK_BYTES];
        mask[index >> 3] = (byte) (1 << (index & 7));
        return hex(mask);
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static byte[] encode(CharacterTemporaryStat stat, int n, int r, int t) {
        return encode(stat, n, r, t, 0, 0);
    }

    private static byte[] encode(CharacterTemporaryStat stat, int n, int r, int t, int x, int y) {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option();
        o.nOption = n;
        o.rOption = r;
        o.tOption = t;
        o.xOption = x;
        o.yOption = y;
        o.setInMillis(true);
        tsm.getNewStats().put(stat, new ArrayList<>(List.of(o)));
        tsm.getCurrentStats().put(stat, new ArrayList<>(List.of(o)));
        byte[] data = WvsContext.temporaryStatSet(tsm).getData();
        return Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
    }

    private static void assertSameButCount(String expected, byte[] actual) {
        byte[] exp = new byte[expected.length() / 2];
        for (int i = 0; i < exp.length; i++) {
            exp[i] = (byte) Integer.parseInt(expected.substring(i * 2, i * 2 + 2), 16);
        }
        exp[exp.length - COUNT_BYTE_FROM_END] = 0;
        byte[] act = actual.clone();
        act[act.length - COUNT_BYTE_FROM_END] = 0;
        Assert.assertEquals(hex(exp), hex(act));
    }

    @Test
    public void boosterMatchesTheBytes() {
        String rest = "feffcd349a09400d0300000000000000000000000000000000000000000000000101000000000001ffffffff";
        assertSameButCount(maskAt(309) + rest, encode(Booster, -2, 0x099A34CD, 200000));
    }

    @Test
    public void originCooldownAccelerationMatchesTheBytes() {
        String rest = "cc15000032c4c404983a0000" + "00".repeat(22) + "0101" + "0000000000" + "0f" + "ffffffff";
        assertSameButCount(maskAt(1030) + rest, encode(OriginSkillCooltimeBuff, 5580, 80004146, 15000));
    }

    private static final int EFFECT_FLAG_FROM_END = 13;

    @Test
    public void spiritWardCastMatchesTheBytes() {
        String rest = "0300b9517f01dc9b000000000000000000000001000000000000000000000000000000010101000000000001ffffffff";
        byte[] actual = encode(SpiritGuard, 3, 25121209, 39900);
        actual[actual.length - EFFECT_FLAG_FROM_END] = 1;
        assertSameButCount(maskAt(608) + rest, actual);
    }

    @Test
    public void summonOtherSpiritMatchesTheBytes() {
        String rest = "c201a92a7f0100000000000000000000000000000000000000000000000000010101000000000017ffffffff";
        assertSameButCount(maskAt(476) + rest, encode(ReviveOnce, 450, 25111209, 0));
    }

    @Test
    public void spiritIncarnationStatsAreTheOnesGmsSends() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        for (CharacterTemporaryStat stat : List.of(IndieNotDamaged, KeyDownEnable)) {
            Option o = new Option();
            o.nOption = 1;
            o.rOption = 25121030;
            o.tOption = 8000;
            o.setInMillis(true);
            tsm.getNewStats().put(stat, new ArrayList<>(List.of(o)));
            tsm.getCurrentStats().put(stat, new ArrayList<>(List.of(o)));
        }
        byte[] data = WvsContext.temporaryStatSet(tsm).getData();
        String hex = hex(Arrays.copyOfRange(data, OPCODE_BYTES, data.length));
        String generic = "010006517f01";
        Assert.assertTrue(hex.startsWith(maskOf(50, 844) + generic));
    }

    private static String maskOf(int... indices) {
        byte[] mask = new byte[MASK_BYTES];
        for (int index : indices) {
            mask[index >> 3] |= (byte) (1 << (index & 7));
        }
        return hex(mask);
    }

    private static final int ELAPSED_OFFSET = 20;
    private static final int ELAPSED_BYTES = 4;

    @Test
    public void focusHealDotEntryMatchesTheBytes() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option();
        o.nOption = 734;
        o.rOption = 172001001;
        o.tOption = 40000;
        o.tStart = 222853481;
        o.setInMillis(true);
        o.indieValues2.put(0, o.tStart + o.tOption);
        o.indieValues2.put(1, 40);
        o.indieValues2.put(1000, 1000001);
        tsm.getNewStats().put(IndieDotHealHP, new ArrayList<>(List.of(o)));
        tsm.getCurrentStats().put(IndieDotHealHP, new ArrayList<>(List.of(o)));
        String hex = hex(WvsContext.temporaryStatSet(tsm).getData());
        String entry = "4100000001000000e986400ade0200006979480d00000000409c0000000000000000000003000000"
                + "00000000a915490d0100000028000000e803000041420f0000000000";
        int at = hex.indexOf(entry.substring(0, 16));
        Assert.assertTrue(at > 0);
        String sent = hex.substring(at, at + entry.length());
        int elapsed = ELAPSED_OFFSET * 2;
        Assert.assertEquals(entry.substring(0, elapsed) + entry.substring(elapsed + ELAPSED_BYTES * 2),
                sent.substring(0, elapsed) + sent.substring(elapsed + ELAPSED_BYTES * 2));
    }

    @Test
    public void heldBuffTimeEntryMatchesTheBytes() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option();
        o.nOption = 40000;
        o.rOption = 41100005;
        o.tOption = 40000;
        o.tStart = 0x0BA90A37;
        o.setInMillis(true);
        tsm.getNewStats().put(IndieBuffTimeHold, new ArrayList<>(List.of(o)));
        tsm.getCurrentStats().put(IndieBuffTimeHold, new ArrayList<>(List.of(o)));
        String hex = hex(WvsContext.temporaryStatSet(tsm).getData());
        String entry = "5900000001000000e5227302409c0000370aa90b00000000409c0000" + "00".repeat(16);
        Assert.assertTrue(hex.substring(OPCODE_BYTES * 2).startsWith(maskAt(89)));
        int at = hex.indexOf(entry.substring(0, 16));
        Assert.assertTrue(at > 0);
        String sent = hex.substring(at, at + entry.length());
        int elapsed = ELAPSED_OFFSET * 2;
        Assert.assertEquals(entry.substring(0, elapsed) + entry.substring(elapsed + ELAPSED_BYTES * 2),
                sent.substring(0, elapsed) + sent.substring(elapsed + ELAPSED_BYTES * 2));
    }

    @Test
    public void foxMarbleFusionMatchesTheBytes() {
        String rest = "01006b517f01204e0000000000000000000000010000000200000000000000000000000000000001010100000000001affffffff";
        assertSameButCount(maskAt(609) + rest, encode(HiddenHyperLinkMaximization, 1, 25121131, 20000, 1, 2));
    }
}
