package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.ClientReportHandler;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The client's own Combat Power (COMBAT_POWER_REPORT) is what others and the login screen see; it is taken only as the
 * answer to a request, and nothing with a gameplay effect reads it.
 */
public class CombatPowerReportTest {

    /** GMS 272 1117-evening Hayato Leveling.txt 18:06:54.801, OUT 0x07F0: 08 47 80 00 00 00 00 00 */
    private static final byte[] GMS_REPORT = {0x08, 0x47, (byte) 0x80, 0, 0, 0, 0, 0};
    private static final long GMS_REPORTED = 0x804708L;
    private static final long ESTIMATE = 1_234_567;

    private static Char chr(CharacterStat cs) {
        AvatarData avatar = mock(AvatarData.class);
        when(avatar.getCharacterStat()).thenReturn(cs);
        Char chr = mock(Char.class);
        when(chr.getAvatarData()).thenReturn(avatar);
        when(chr.getClient()).thenReturn(mock(Client.class));
        when(chr.getId()).thenReturn(7);
        when(chr.getCombatPower()).thenCallRealMethod();
        when(chr.getShownCombatPower()).thenCallRealMethod();
        return chr;
    }

    private static CharacterStat estimated() {
        CharacterStat cs = new CharacterStat(false);
        cs.setCombatPower(ESTIMATE, System.currentTimeMillis());
        return cs;
    }

    private static void report(Char chr, byte[] body) {
        Client c = mock(Client.class);
        when(c.getChr()).thenReturn(chr);
        ClientReportHandler.handleCombatPowerReport(c, new InPacket(body));
    }

    @Test
    public void theServerEstimateUntilTheClientReports() {
        CharacterStat cs = estimated();
        Char chr = chr(cs);
        assertEquals(ESTIMATE, chr.getShownCombatPower());
        assertEquals(ESTIMATE, cs.getShownCombatPower());
    }

    @Test
    public void theAnswerToARequestIsShownToOthersAndOnTheLoginScreen() {
        CharacterStat cs = estimated();
        Char chr = chr(cs);
        CombatPower.askClient(chr);
        report(chr, GMS_REPORT);
        assertEquals(GMS_REPORTED, cs.getReportedCombatPower());
        assertEquals(GMS_REPORTED, chr.getShownCombatPower());

        OutPacket login = new OutPacket();
        cs.encodeAvatarExtra(login);
        InPacket in = new InPacket(login.getData());
        in.decodeArr(4 + 4 + 8 + 4 + 4 + 1 + 1);
        in.decodeString();
        in.decodeByte();
        in.decodeString();
        assertEquals(GMS_REPORTED, in.decodeLong());
    }

    @Test
    public void gameplayReadsTheServerEstimate() {
        CharacterStat cs = estimated();
        Char chr = chr(cs);
        CombatPower.askClient(chr);
        report(chr, GMS_REPORT);
        assertEquals(ESTIMATE, chr.getCombatPower());
    }

    @Test
    public void anUnaskedReportIsDropped() {
        CharacterStat cs = estimated();
        Char chr = chr(cs);
        report(chr, GMS_REPORT);
        assertEquals(0, cs.getReportedCombatPower());
        assertEquals(ESTIMATE, chr.getShownCombatPower());
    }

    @Test
    public void oneRequestTakesOneReport() {
        CharacterStat cs = estimated();
        Char chr = chr(cs);
        CombatPower.askClient(chr);
        report(chr, GMS_REPORT);
        report(chr, new byte[]{1, 0, 0, 0, 0, 0, 0, 0});
        assertEquals(GMS_REPORTED, cs.getReportedCombatPower());
    }

    @Test
    public void aZeroOrShortReportKeepsTheLastOne() {
        CharacterStat cs = new CharacterStat(false);
        Char chr = chr(cs);
        CombatPower.askClient(chr);
        report(chr, GMS_REPORT);
        CombatPower.askClient(chr);
        report(chr, new byte[8]);
        CombatPower.askClient(chr);
        report(chr, new byte[]{1, 2, 3});
        assertEquals(GMS_REPORTED, cs.getReportedCombatPower());
    }

    @Test
    public void aMapEntryReplacesTheWaitingRequestAndLogoutDropsIt() {
        Char chr = chr(new CharacterStat(false));
        CombatPower.askClientAfterEntry(chr);
        assertTrue(CombatPower.isAsking(chr));
        CombatPower.askClientAfterEntry(chr);
        assertTrue(CombatPower.isAsking(chr));
        CombatPower.stopAsking(chr);
        assertFalse(CombatPower.isAsking(chr));
    }

    @Test
    public void theRequestIsEmpty() {
        assertEquals(2, WvsContext.combatPowerRequest().getData().length);
    }
}
