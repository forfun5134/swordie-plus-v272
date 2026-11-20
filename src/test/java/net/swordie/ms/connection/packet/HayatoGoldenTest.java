package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.sengoku.Hayato;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import org.junit.Ignore;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Hayato's Reactive Focus guard, Shogetsu Form, Bushido and Afterimage Slash packets as GMS sends them. Blanked on
 * both sides: the count of active stats, the third flag byte at the end, and the random key plus elapsed time of an
 * Indie entry.
 */
public class HayatoGoldenTest {

    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;
    private static final int OPCODE_CHARS = 4;
    private static final int FLAG_CHARS_FROM_END = 26;
    private static final int INDIE_CLOCK_CHARS = 16;
    private static final int CHAR_ID = 1087337;
    private static final int REACTIVE_FOCUS = 41111001;
    private static final int REACTIVE_FOCUS_COUNTER = 41111010;
    private static final int SHOGETSU_FORM = 400011026;
    private static final int NOTO = 41121001;
    private static final int BUSHIDO = 41121054;
    private static final int AFTERIMAGE_SLASH_RETURN = 41121003;
    private static final int AFTERIMAGE_SLASH_STRIKE = 41121013;
    private static final int WAILING_HEAVENS = 400011159;
    private static final int WAILING_GUARD_MS = 3000;

    private static Option seconds(int n, int skillId, int sec) {
        return new Option(n, skillId, sec);
    }

    private static Option millis(int n, int skillId, int ms) {
        Option o = new Option(n, skillId, ms);
        o.setInMillis(true);
        return o;
    }

    private static void put(TemporaryStatManager tsm, CharacterTemporaryStat stat, Option o) {
        tsm.putCharacterStatValue(stat, o, true);
    }

    private static String blankCount(String hex) {
        int end = hex.length() - TERMINATOR_CHARS;
        String blanked = hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
        int flag = blanked.length() - FLAG_CHARS_FROM_END;
        return blanked.substring(0, flag) + "XX" + blanked.substring(flag + 2);
    }

    private static String blankIndieClock(String hex, int... skillIds) {
        for (int skillId : skillIds) {
            String skill = String.format("%08X", Integer.reverseBytes(skillId));
            hex = hex.replaceAll(skill + "([0-9A-F]{8})[0-9A-F]{" + INDIE_CLOCK_CHARS + "}", skill + "$1XXXXXXXXXXXXXXXX");
        }
        return hex;
    }

    private static void assertSameStats(String expected, TemporaryStatManager tsm, int... skillIds) {
        assertSameStatPacket(expected, WvsContext.temporaryStatSet(tsm), skillIds);
    }

    private static void assertSameStatPacket(String expected, OutPacket packet, int... skillIds) {
        String actual = PacketBytes.hex(packet).replace(" ", "");
        assertEquals(blankCount(blankIndieClock(expected, skillIds)), blankCount(blankIndieClock(actual, skillIds)));
    }

    private static TemporaryStatManager newTsm() {
        return new TemporaryStatManager(mock(Char.class));
    }

    @Test
    public void reactiveFocusGuardStatMatchesGms() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, RoyalGuardPrepare, millis(1, REACTIVE_FOCUS, 1100));
        assertSameStats("A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000010000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000100D94D73024C04000000000000"
                + "00000000000000000000000000000000"
                + "00000101000000000008FFFFFFFF",
                tsm, REACTIVE_FOCUS);
    }

    @Test
    public void reactiveFocusIconAndLoopMatchGms() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieFloating, millis(1, REACTIVE_FOCUS, 600));
        put(tsm, IndieLoopEffect, millis(1, REACTIVE_FOCUS, 600));
        assertSameStats("A5000000000000000000010010000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000002"
                + "0000004000000001000000D94D730201"
                + "0000006681A80B000000005802000000"
                + "00000000000000000000000000000054"
                + "00000001000000D94D73020100000066"
                + "81A80B00000000580200000000000000"
                + "00000000000000000000000000000000"
                + "0101000000000008FFFFFFFF",
                tsm, REACTIVE_FOCUS);
    }

    @Test
    public void reactiveFocusCounterShieldMatchesGms() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieNotDamaged, seconds(1, REACTIVE_FOCUS_COUNTER, 2));
        assertSameStats("A5000000000000000400000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000001"
                + "0000003200000001000000E24D730201"
                + "000000BD81A80B00000000D007000000"
                + "00000000000000000000000000000000"
                + "000000000101000000000009FFFFFFFF",
                tsm, REACTIVE_FOCUS_COUNTER);
    }

    @Test
    public void royalGuardAttackMatchesGms() {
        assertBytes("960500",
                UserLocal.royalGuardAttack(false));
    }

    @Test
    public void reactiveFocusEffectMatchesGms() {
        assertBytes("EF045969971000FFFFFFFF",
                UserPacket.effect(Effect.reactiveFocus(CHAR_ID)));
    }

    @Test
    public void shogetsuFormMatchesGms() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieIgnoreMobpdpR, seconds(21, SHOGETSU_FORM, 30));
        put(tsm, IndiePMdR, seconds(71, SHOGETSU_FORM, 30));
        put(tsm, IndieNoKnockBack, seconds(1, SHOGETSU_FORM, 30));
        put(tsm, IndieFloating, seconds(1, SHOGETSU_FORM, 30));
        put(tsm, IndieFloating, seconds(1, NOTO, 20));
        put(tsm, IndieLoopEffect, seconds(CHAR_ID, SHOGETSU_FORM, 30));
        assertSameStats("A5000000000040100001010010000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000005"
                + "000000260000000100000012AFD71715"
                + "000000F69DA80B000000003075000000"
                + "0000000000000000000000000000002C"
                + "0000000100000012AFD71747000000F6"
                + "9DA80B00000000307500000000000000"
                + "00000000000000000000003800000001"
                + "00000012AFD71701000000F69DA80B00"
                + "00000030750000000000000000000000"
                + "00000000000000400000000200000012"
                + "AFD71701000000F69DA80B0000000030"
                + "75000000000000000000000000000000"
                + "000000E974730201000000F69DA80B00"
                + "000000204E0000000000000000000000"
                + "00000000000000540000000100000012"
                + "AFD71769971000F69DA80B0000000030"
                + "75000000000000000000000000000000"
                + "0000000000000000010100000000000B"
                + "FFFFFFFF",
                tsm, SHOGETSU_FORM, NOTO);
    }

    @Test
    public void bushidoStatsMatchGms() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndiePAD, seconds(50, BUSHIDO, 30));
        put(tsm, IndieAsrR, seconds(50, BUSHIDO, 30));
        put(tsm, IndieTerR, seconds(50, BUSHIDO, 30));
        put(tsm, IndieCrDmg, seconds(15, BUSHIDO, 30));
        put(tsm, IndieBDR, seconds(20, BUSHIDO, 30));
        assertSameStats("A500010000600A000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000005"
                + "00000000000000010000001E75730232"
                + "000000A6A8AE0B000000003075000000"
                + "0000000000000000000000000000001D"
                + "000000010000001E75730232000000A6"
                + "A8AE0B00000000307500000000000000"
                + "00000000000000000000001E00000001"
                + "0000001E75730232000000A6A8AE0B00"
                + "00000030750000000000000000000000"
                + "0000000000000021000000010000001E"
                + "7573020F000000A6A8AE0B0000000030"
                + "75000000000000000000000000000000"
                + "00000023000000010000001E75730214"
                + "000000A6A8AE0B000000003075000000"
                + "00000000000000000000000000000000"
                + "000000010101000000000020FFFFFFFF",
                tsm, BUSHIDO);
    }

    @Test
    @Ignore("needs v272 bytes")
    public void afterimageStrikeFacingRightMatchesGms() {
        assertBytes("A205EB747302010000000000F5747302"
                        + "63FCFFFF880000000100000000000100"
                        + "0000FFFFFFFF00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(AFTERIMAGE_SLASH_RETURN,
                        new ExtraSkillInfo(AFTERIMAGE_SLASH_STRIKE, new Position(-925, 136), false, 0, 1)));
    }

    @Test
    @Ignore("needs v272 bytes")
    public void afterimageStrikeFacingLeftMatchesGms() {
        assertBytes("A205EB747302010000000000F5747302"
                        + "A5FDFFFF6A000000FFFF000000000100"
                        + "0000FFFFFFFF00000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000",
                FieldPacket.registerExtraSkill(AFTERIMAGE_SLASH_RETURN,
                        new ExtraSkillInfo(AFTERIMAGE_SLASH_STRIKE, new Position(-603, 106), true, 0, 1)));
    }

    @Test
    public void wailingHeavensSlashRenewsTheGuard() {
        TemporaryStatManager tsm = newTsm();
        put(tsm, IndieNotDamaged, millis(1, WAILING_HEAVENS, WAILING_GUARD_MS));
        assertSameStats("A5000000000000000400000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000001"
                + "000000320000000100000097AFD71701"
                + "000000370AA90B00000000B80B000000"
                + "00000000000000000000000000000000"
                + "00000000010100000000000DFFFFFFFF",
                tsm, WAILING_HEAVENS);
    }

    /** Hayato Skills.txt 12:48:08.660 Wailing Heavens drawn in Shogetsu Form; the stance reply at 12:48:08.706. */
    @Test
    public void aDrawInShogetsuFormGetsTheShogetsuStanceAsGms() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        List<OutPacket> sent = new ArrayList<>();
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getJob()).thenReturn((short) 4112);
        when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
        when(chr.getSkillLevel(anyInt())).thenReturn(1);
        when(chr.applyMpCon(anyInt(), anyInt(), any(), any(), any())).thenReturn(true);
        doAnswer(i -> sent.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
        Hayato hayato = new Hayato(chr);
        put(tsm, IndiePMdR, seconds(71, SHOGETSU_FORM, 30));
        tsm.sendSetStatPacket();

        hayato.handleSkillPrepareStart(chr, WAILING_HEAVENS, new SkillUseInfo());

        OutPacket stance = sent.stream().filter(p -> p.getHeader() == OutHeader.TEMPORARY_STAT_SET.getValue())
                .reduce((a, b) -> b).orElseThrow();
        assertSameStatPacket("A5000000000000000100000400000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000002"
                + "000000300000000100000097AFD717EA"
                + "2273029A05A90B00000000D007000000"
                + "0000000000000000000000000000004A"
                + "0000000100000097AFD717010000009A"
                + "05A90B00000000D00700000000000000"
                + "00000000000000000000000000000000"
                + "010100000000000DFFFFFFFF",
                stance, WAILING_HEAVENS);
    }
}
