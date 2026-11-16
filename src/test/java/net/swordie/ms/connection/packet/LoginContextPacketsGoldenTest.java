package net.swordie.ms.connection.packet;

import org.junit.Test;

import java.time.LocalDateTime;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The client-context records of a new character's login, byte for byte as GMS sent them (build 272, Channel 1 at 22:29:34). */
public class LoginContextPacketsGoldenTest {
    private static final int WORLD = 52;
    private static final int CHAR_ID = 13046446;
    private static final LocalDateTime LOGIN = LocalDateTime.of(2026, 11, 12, 6, 29, 34, 239_000_000);
    private static final long SERVER_TIME = 0x01DD726F2EC2D640L;
    private static final long LATER_TIME = 0x01DD726F2EC3C0A0L;
    private static final int SEED = 0x75E39165;
    private static final int CONTEXT_INT = 0xCBA943D1;
    private static final int HAEZEL = 3007110;
    private static final int SKILL_SLOT_BYTES = 600;

    @Test
    public void beforeSetFieldMatchesGms() {
        assertBytes("1D0600000000", LoginContextPackets.localInt1565());
        assertBytes("3B00", LoginContextPackets.empty59());
        assertBytes("76021E0035325F31333034363434365F32303236313131323036323933343233395F00000000",
                LoginContextPackets.sessionKey(WORLD, CHAR_ID, LOGIN));
        assertBytes("C10B000000", LoginContextPackets.ignored3009());
    }

    @Test
    public void afterSetFieldMatchesGms() {
        assertBytes("CD0200", LoginContextPackets.gender(0));
        assertBytes("C20001", LoginContextPackets.claimAvailable(true));
        assertBytes("E20203000000A8323F0C", LoginContextPackets.checkValue());
        assertBytes("5C026591E375", LoginContextPackets.reportSeed(SEED));
        assertBytes("CF02D143A9CB", LoginContextPackets.contextInt719(CONTEXT_INT));
        assertBytes("C00B64000000" + "0".repeat(SKILL_SLOT_BYTES * 2), LoginContextPackets.skillSlots());
        assertBytes("110286E22D0001", LoginContextPackets.npcFlag(HAEZEL, true));
        assertBytes("130240D6C22E6F72DD01", LoginContextPackets.serverFileTime(SERVER_TIME));
        assertBytes("1C02000000000000F03F", LoginContextPackets.contextRate());
        assertBytes("570200000000", LoginContextPackets.intList599());
        assertBytes("690200CA9A3B00000000", LoginContextPackets.limitMap617());
        assertBytes("7F021E0000000A000000050000000164000000" + "00000000", LoginContextPackets.globals639());
        assertBytes("9602", LoginContextPackets.empty662());
        assertBytes("B9020900", LoginContextPackets.mode697());
        assertBytes("DC0B00", LoginContextPackets.flag3036());
    }

    @Test
    public void afterClientLoadMatchesGms() {
        assertBytes("C3000F00000000000000", LoginContextPackets.claimCount(15, 0));
        assertBytes("2F010000", LoginContextPackets.string303());
        assertBytes("E50200", LoginContextPackets.timeWindowOff());
        assertBytes("6A006F72DD01A0C0C32E", LoginContextPackets.fileTime106(LATER_TIME));
        assertBytes("A80100000000", LoginContextPackets.int424());
        assertBytes("A70100000000000000000000000000", LoginContextPackets.leapWorlds423(List.of()));
        assertBytes("A70100" + "03000000" + "28000000" + "2D000000" + "46000000" + "00000000" + "00000000",
                LoginContextPackets.leapWorlds423(List.of(40, 45, 70)));
        assertBytes("AA020100000000", LoginContextPackets.flagList682());
        assertBytes("1B026600000000", LoginContextPackets.mode539());
        assertBytes("800600000000", LoginContextPackets.localInt1664());
    }
}
