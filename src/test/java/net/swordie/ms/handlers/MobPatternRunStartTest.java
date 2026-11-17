package net.swordie.ms.handlers;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.PatternHotfixHandler.CooldownChange;
import net.swordie.ms.handlers.PatternHotfixHandler.PatternInfo;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobPatternDriver;
import net.swordie.ms.life.mob.MobPatternDriver.SelectorState;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;

public class MobPatternRunStartTest {

    private static String hex(OutPacket p) {
        return HexFormat.of().withUpperCase().formatHex(p.getData());
    }

    @Test
    public void useReplyCarriesEveryPatternsCooltimeAndSharedDelayLeft() {
        OutPacket p = new OutPacket(OutHeader.MOB_REQUEST_RESULT);
        MobPatternHandler.encodeSelectorStates(p, List.of(
                new SelectorState(106900000, -7797, 3000),
                new SelectorState(106900001, -7797, 3000),
                new SelectorState(106900002, -7797, 3000),
                new SelectorState(106900003, 47556, 3000),
                new SelectorState(106900004, -7797, 3000),
                new SelectorState(106900005, 20000, 3000),
                new SelectorState(106900006, 30203, 3000),
                new SelectorState(106900007, 124203, 3000)));
        assertEquals("4407" + "08000000"
                + "202A5F06" + "8BE1FFFF" + "B80B0000" + "212A5F06" + "8BE1FFFF" + "B80B0000"
                + "222A5F06" + "8BE1FFFF" + "B80B0000" + "232A5F06" + "C4B90000" + "B80B0000"
                + "242A5F06" + "8BE1FFFF" + "B80B0000" + "252A5F06" + "204E0000" + "B80B0000"
                + "262A5F06" + "FB750000" + "B80B0000" + "272A5F06" + "2BE50100" + "B80B0000", hex(p));
    }

    @Test
    public void runEndAnswerRepeatsTheMobRunAndState() {
        assertEquals("D003" + "E8C21000" + "00000000" + "00000000" + "00",
                hex(MobPatternDriver.runEnd(0x0010C2E8, 0, 0, (byte) 0)));
        assertEquals("D003" + "EAC21000" + "03000000" + "01000000" + "00",
                hex(MobPatternDriver.runEnd(0x0010C2EA, 3, 1, (byte) 0)));
    }

    @Test
    public void lotusPhaseOneStartMatchesGms() {
        Mob lotus = new Mob(8881100);
        lotus.setObjectId(0x0010C2E8);
        lotus.setPosition(new Position(0, -16));
        byte[] where = HexFormat.of().parseHex("00000000F0FFFFFF0173000000F0FFFFFF");
        OutPacket p = MobPatternHandler.startPattern(lotus, 1000, 0, 100000005, 0, where, 0, 0, List.of(),
                List.of(), MobPatternHandler.RunObjects.NONE, List.of());
        assertEquals("4407" + "E8C210000E000000E80300000000000005E1F50500000000F0FFFFFF0000000000000000F0FFFFFF"
                + "0173000000F0FFFFFF" + "00".repeat(176), hex(p));
        assertEquals(p.getData().length - 2, MobPatternHandler.startPatternLength(0, 0, 0, 0, List.of(), 0));
    }

    @Test
    public void limboPlatformRunCarriesThePlatformNameAndStamp() {
        OutPacket p = new OutPacket(OutHeader.MOB_REQUEST_RESULT);
        MobPatternHandler.encodeRunData(p, 0, 0, List.of(), List.of(),
                new MobPatternHandler.RunObjects(List.of("limbo1_5"), 0x07D2BBDE));
        assertEquals("4407" + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000100000008006C696D626F315F35DEBBD20700000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000", hex(p));
        assertEquals(p.getData().length - 2, MobPatternHandler.runDataLength(0, 0, 0, 0, List.of("limbo1_5")));
    }

    @Test
    public void startHandlersMoveOtherPatternsCooltimes() throws Exception {
        Path blob = Path.of("resources/data/boss-patterns.bin");
        assumeTrue(Files.isRegularFile(blob));
        Map<Integer, List<PatternInfo>> index = PatternHotfixHandler.buildIndex(Files.readAllBytes(blob));
        Map<Integer, PatternInfo> first = new HashMap<>();
        for (PatternInfo p : index.get(106900)) {
            first.put(p.id(), p);
        }
        assertEquals(List.of(new CooldownChange(1069, 6, 8000)), first.get(106900003).cooldownChanges());
        assertEquals(List.of(new CooldownChange(1069, 3, 8000)), first.get(106900006).cooldownChanges());
        assertEquals(List.of(), first.get(106900005).cooldownChanges());
        assertEquals(5000, first.get(106900007).allMobsGlobalCooltimeMs());
        assertEquals(0, first.get(106900003).allMobsGlobalCooltimeMs());
    }
}
