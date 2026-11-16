package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.TSIndex;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.mockito.Mockito.mock;

/** The flag after the buff packets' three fixed bytes is set for gauge and stack stats only, not for moving stats. */
public class V271LocalStatsTest {

    private static final int BONUS_SKILL = 33001001;
    private static final int MOUNT_ITEM = 1932982;
    /** The sixth flag byte of a set packet is followed by the int and the count byte. */
    private static final int TERMINATOR_BYTES = 4;
    /** The sixth flag byte of a set packet is followed by the int, the count byte and the terminator. */
    private static final int SET_TAIL_AFTER_FLAG = 4 + 1 + TERMINATOR_BYTES;

    private static final int PEACOCK_PLUMAGE = 42101004;
    private static final int INDIE_VALUE = 12;
    private static final int INDIE_KEY = 0x2425be4a;
    private static final int INDIE_TERM = 200000;
    private static final int INDIE_ENTRY_BYTES = 36;
    /** The bytes after the last Indie entry: the closing flags of a set packet. */
    private static final int SET_TAIL_BYTES = 13 + TERMINATOR_BYTES;

    private static TemporaryStatManager tsm() {
        return new TemporaryStatManager(mock(Char.class));
    }

    private static int sixthFlag(OutPacket packet, boolean extraByte) {
        byte[] data = packet.getData();
        return data[data.length - SET_TAIL_AFTER_FLAG - (extraByte ? 1 : 0) - 1];
    }

    @Test
    public void silentStatsAreTheGaugeStats() {
        Assert.assertTrue(V271LocalStats.isSilent(List.of(SoulMP)));
        Assert.assertTrue(V271LocalStats.isSilent(List.of(IndieDamR, KeyDownMoving)));
        Assert.assertFalse(V271LocalStats.isSilent(List.of(RideVehicle, Jaguar, Stun)));
    }

    @Test
    public void rideVehicleIsNotSilent() {
        TemporaryStatManager tsm = tsm();
        TemporaryStatBase tsb = tsm.getTSBByTSIndex(TSIndex.RideVehicle);
        tsm.putCharacterStatValue(Jaguar, new Option(1, BONUS_SKILL, 0));
        tsb.setNOption(MOUNT_ITEM);
        tsb.setROption(BONUS_SKILL);
        tsm.putCharacterStatValue(RideVehicle, tsb.getOption());
        Assert.assertEquals(0, sixthFlag(WvsContext.temporaryStatSet(tsm), true));
    }

    @Test
    public void soulGaugeIsSilent() {
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(SoulMP, new Option(1, BONUS_SKILL, 0));
        Assert.assertEquals(1, sixthFlag(WvsContext.temporaryStatSet(tsm), false));
    }

    /** An Indie option is 9 ints on the wire: reason, value, key, elapsed, term and four zero ints. */
    @Test
    public void indieEntryIsThirtySixBytes() {
        TemporaryStatManager tsm = tsm();
        Option o = new Option();
        o.rOption = PEACOCK_PLUMAGE;
        o.nOption = INDIE_VALUE;
        o.tStart = INDIE_KEY;
        o.tOption = INDIE_TERM;
        o.setInMillis(true);
        tsm.putCharacterStatValue(IndieDamR, o, true);
        byte[] data = WvsContext.temporaryStatSet(tsm).getData();
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(data).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        int at = -1;
        for (int i = 0; i + 8 <= data.length; i++) {
            if (b.getInt(i) == PEACOCK_PLUMAGE && b.getInt(i + 4) == INDIE_VALUE) {
                at = i;
                break;
            }
        }
        Assert.assertTrue(at > 0);
        Assert.assertEquals(INDIE_KEY, b.getInt(at + 8));
        Assert.assertEquals(INDIE_TERM, b.getInt(at + 16));
        for (int i = at + 20; i < at + INDIE_ENTRY_BYTES; i++) {
            Assert.assertEquals(0, data[i]);
        }
        Assert.assertEquals(INDIE_ENTRY_BYTES + SET_TAIL_BYTES, data.length - at);
    }

    /** A resend after the client lost its buffs counts each timed option down from what is left, not from its full term. */
    @Test
    public void resendCutsTimedOptionsToTheTimeLeft() {
        final int term = 60000;
        final int away = 20000;
        final int slack = 1500;
        TemporaryStatManager tsm = tsm();
        Option o = new Option();
        o.rOption = PEACOCK_PLUMAGE;
        o.nOption = 1;
        o.tOption = term;
        o.setInMillis(true);
        tsm.getCurrentStats().put(Stun, new ArrayList<>(List.of(o)));
        o.tStartLong -= away;
        Option sent = tsm.statsWithRemainingTimes().get(Stun).get(0);
        Assert.assertEquals(term - away, sent.tOption, slack);
        Assert.assertEquals(term, o.tOption);
        Assert.assertEquals(o.nKey, sent.nKey);
    }

    private static final int OPCODE_BYTES = 2;
    private static final int RUNE_COOLDOWN_SKILL = 80002282;
    private static final int RUNE_COOLDOWN_TERM = 519000;
    private static final String GMS_RUNE_COOLDOWN_ENTRY = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000002000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000100eabcc40458eb0700000000000000000000000000000000000000000000000101000000000001ffffffff";

    /** The buff a character keeps through a map entry (the Rune cooldown), as the server sends it right after the field is loaded. */
    @Test
    public void entryResendOfTheRuneCooldownMatchesTheBytes() {
        TemporaryStatManager tsm = tsm();
        Option o = new Option();
        o.nOption = 1;
        o.rOption = RUNE_COOLDOWN_SKILL;
        o.tOption = RUNE_COOLDOWN_TERM;
        o.setInMillis(true);
        tsm.getNewStats().put(SealedRuneCooltime, new ArrayList<>(List.of(o)));
        tsm.getCurrentStats().put(SealedRuneCooltime, new ArrayList<>(List.of(o)));
        byte[] data = WvsContext.temporaryStatSet(tsm).getData();
        byte[] body = Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
        Assert.assertEquals(GMS_RUNE_COOLDOWN_ENTRY, bytesToHex(body));
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
