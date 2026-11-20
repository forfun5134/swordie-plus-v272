package net.swordie.ms.connection.packet;

import net.swordie.ms.client.jobs.adventurer.archer.AdventurerMark;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Wild Hunter's assist request and Another Bite marks as GMS sends them. */
public class WildHunterGoldenTest {

    private static final int GUIDED_ARROW = 400031000;
    private static final int ANOTHER_BITE = 33110010;
    private static final int TRAP_SEED = 33111004;
    private static final int WILD_ARROW_BLAST_APEX = 33121000;
    private static final int ASSIST_RENDING_SWIPE = 33100002;
    private static final int MARK_TIME_MS = 90000;
    private static final int MOB_A = 0x16B55210;
    private static final int MOB_B = 0x16B52C45;
    private static final int MOB_C = 0x16B52C4E;

    @Test
    public void assistRequestAimsAtTheMobFromTheCharacter() {
        assertBytes("8305 E2 10 F9 01 01 00 00 00 01 00 00 00 00 00 00 00 00 4E 2C B5 16 00 00 00 00",
                UserLocal.userBonusAttackRequestOnChar(ASSIST_RENDING_SWIPE, List.of(MOB_C)));
    }

    /** Wild Hunter.txt 19:21:38.217, under Primal Bloom: the three assists of one Crossbow hit, s (180) ms apart. */
    @Test
    public void primalBloomAssistsComeTogetherOneStepApart() {
        int mob = 0x16B52C40;
        int stepMs = 180;
        assertBytes("8305 E2 10 F9 01 01 00 00 00 01 00 00 00 00 00 00 00 00 40 2C B5 16 00 00 00 00",
                UserLocal.userBonusAttackRequestOnChar(ASSIST_RENDING_SWIPE, List.of(mob), 0));
        assertBytes("8305 E2 10 F9 01 01 00 00 00 01 B4 00 00 00 00 00 00 00 40 2C B5 16 00 00 00 00",
                UserLocal.userBonusAttackRequestOnChar(ASSIST_RENDING_SWIPE, List.of(mob), stepMs));
        assertBytes("8305 E2 10 F9 01 01 00 00 00 01 68 01 00 00 00 00 00 00 40 2C B5 16 00 00 00 00",
                UserLocal.userBonusAttackRequestOnChar(ASSIST_RENDING_SWIPE, List.of(mob), 2 * stepMs));
    }

    @Test
    public void firstStackOnOneMob() {
        assertBytes("0B06 FA 37 F9 01 01 01 00 00 00 10 52 B5 16 01 00 00 00 00 00 00 00 90 5F 01 00 00 00 00 00 01 00 00 00 00",
                UserLocal.setStackedMobAdvMark(ANOTHER_BITE, List.of(new AdventurerMark.Stacked(MOB_A, 1, 0)), MARK_TIME_MS));
    }

    @Test
    public void stackSpentAfterTheBite() {
        assertBytes("0B06 FA 37 F9 01 01 01 00 00 00 10 52 B5 16 00 00 00 00 45 00 00 00 90 5F 01 00 00 00 00 00 01 00 00 00 00",
                UserLocal.setStackedMobAdvMark(ANOTHER_BITE, List.of(new AdventurerMark.Stacked(MOB_A, 0, 69)), MARK_TIME_MS));
    }

    @Test
    public void twoMobsInOnePacket() {
        assertBytes("0B06 FA 37 F9 01 01 02 00 00 00"
                        + " 45 2C B5 16 00 00 00 00 F8 00 00 00 90 5F 01 00 00 00 00 00 01 00 00 00 00"
                        + " 4E 2C B5 16 00 00 00 00 F8 00 00 00 90 5F 01 00 00 00 00 00 01 00 00 00 00",
                UserLocal.setStackedMobAdvMark(ANOTHER_BITE, List.of(
                        new AdventurerMark.Stacked(MOB_B, 0, 248), new AdventurerMark.Stacked(MOB_C, 0, 248)), MARK_TIME_MS));
    }

    @Test
    public void biteOnOneMob() {
        assertBytes("0C06 FA 37 F9 01 E8 62 F9 01 00 00 00 00 01 00 00 00 10 52 B5 16 00 00 00 00",
                UserLocal.attackAdvMarkSequence(ANOTHER_BITE, WILD_ARROW_BLAST_APEX, List.of(new AdventurerMark.Hit(MOB_A, 0))));
    }

    @Test
    public void biteOnSeveralMobsOneAfterAnother() {
        assertBytes("0C06 FA 37 F9 01 E8 62 F9 01 00 00 00 00 02 00 00 00"
                        + " 4E 2C B5 16 00 00 00 00 45 2C B5 16 46 00 00 00",
                UserLocal.attackAdvMarkSequence(ANOTHER_BITE, WILD_ARROW_BLAST_APEX, List.of(
                        new AdventurerMark.Hit(MOB_C, 0), new AdventurerMark.Hit(MOB_B, 70))));
    }

    @Test
    public void trapSeedsPlaced() {
        assertBytes("3606 53 00 00 00 01 00 00 00 A4 01 00 00 02 00 00 00"
                        + " 85 FB FF FF 22 00 00 00 EF FA FF FF 22 00 00 00",
                UserLocal.trapSeedPlaced(0x53, 1, 420, List.of(new Position(-1147, 34), new Position(-1297, 34))));
    }

    @Test
    public void trapSeedsTriggered() {
        assertBytes("3706 01 00 00 00 01 00 00 00 01 06 00 00 00 02 00 00 00 04 00 00 00 05 00 00 00 08 00 00 00 09 00 00 00 0B 00 00 00",
                UserLocal.trapSeedTriggered(1, 1, true, List.of(2, 4, 5, 8, 9, 11)));
    }

    private static AffectedArea trapSeedArea(int objectId) {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(0xCC0E55);
        AffectedArea aa = new AffectedArea(TRAP_SEED);
        aa.setObjectId(objectId);
        aa.setOwner(chr);
        aa.setSkillID(TRAP_SEED);
        aa.setSlv(20);
        aa.setDelay((short) 2);
        aa.setRect(new Rect(-205, 60, 455, 590));
        aa.setPosition(new Position(125, 240));
        aa.setOption(12);
        aa.setDuration(60000);
        return aa;
    }

    @Test
    public void trapSeedAreaCreated() {
        assertBytes("8207 53 00 00 00 00 55 0E CC 00 DC 3B F9 01 14 00 02 00 33 FF FF FF 3C 00 00 00 C7 01 00 00 4E 02 00 00"
                        + " 00 00 00 00 7D 00 F0 00 00 00 00 00 0C 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"
                        + " 60 EA 00 00 00 00 00 00 00 00 00 00 00 01 00 00 00 00 00",
                FieldPacket.affectedAreaCreated(trapSeedArea(0x53)));
    }

    private static final int PREDATORS_POUNCE_LEAP = 33001006;
    private static final int TERMINATOR_CHARS = 8;
    private static final int COUNT_CHARS = 2;
    private static final int OPCODE_CHARS = 4;
    private static final int FLAG_CHARS_FROM_END = 26;

    private static String blankCount(String hex) {
        int end = hex.length() - TERMINATOR_CHARS;
        String blanked = hex.substring(0, end - COUNT_CHARS) + "XX" + hex.substring(end);
        int flag = blanked.length() - FLAG_CHARS_FROM_END;
        return blanked.substring(0, flag) + "XX" + blanked.substring(flag + 2);
    }

    private static String body(TemporaryStatManager tsm) {
        return PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "").substring(OPCODE_CHARS);
    }

    @Test
    public void predatorsLeapHasNoEnd() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(PredatorsLeap, new Option(1, PREDATORS_POUNCE_LEAP, 0), true);
        String expected = "0000000000000000000000000000000000000000000000000000000000000000" + 
                "0000000000000000000000000000000000000000000000000000000000000000" + 
                "0000000000000000000000000000000000000000000000000000000000000000" + 
                "0000000000000000000000000000000000000000000000000000000000000000" + 
                "0400000000000000000000000000000000000000000000000000000000000000" + 
                "01002E8EF7010000000000000000000000000000000000000000000000000000" + 
                "0101000000000008FFFFFFFF";
        assertEquals(blankCount(expected), blankCount(body(tsm)));
    }

    @Test
    public void apexPressHoldsMoving() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option held = new Option(1, WILD_ARROW_BLAST_APEX, 0);
        held.xOption = 1;
        tsm.putCharacterStatValue(KeyDownMoving, held);
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000010000"
                + "00000000000000000000000000000000".repeat(6)
                + "00000100E862F9010000000000000000"
                + "00000000000100000000000000000000"
                + "000000000000010101";
        String actual = PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");
        assertEquals(expected, actual.substring(0, expected.length()));
    }

    @Test
    public void guidedArrowToggleHasNoEnd() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option on = new Option(1, GUIDED_ARROW, 0);
        on.xOption = 2;
        tsm.putCharacterStatValue(GuidedArrow, on);
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000002000"
                + "00000000000000000000000000000000".repeat(6)
                + "0000010018FDD7170000000000000000"
                + "00000000000000000000000000000000";
        String actual = PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");
        assertEquals(expected, actual.substring(0, expected.length()));
    }
}
