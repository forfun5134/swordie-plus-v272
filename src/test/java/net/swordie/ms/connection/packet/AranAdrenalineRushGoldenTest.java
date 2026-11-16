package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.legend.Aran;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AdrenalinActivate;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AdrenalinBoost;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AdrenalinMaximum;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.DevilishPower;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** Aran's Adrenaline Rush packets as GMS sends them when Adrenaline Rush Activate starts the Rush. */
public class AranAdrenalineRushGoldenTest {

    private static final int RUSH_SECONDS = 20;
    private static final int RESET_COUNT_AT = 8;

    @Test
    public void rushBuffCarriesIceflowAndTheRush() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option boost = new Option(1, Aran.ADRENALINE_RUSH, RUSH_SECONDS);
        boost.cOption = 1;
        tsm.putCharacterStatValue(DevilishPower, new Option(1, Aran.ADRENALINE_OVERLOAD_ICEFLOW, RUSH_SECONDS), true);
        tsm.putCharacterStatValue(AdrenalinBoost, boost, true);
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000008000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000001000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000100EC474201204E00000100001D"
                + "4201204E000000000000000000000000"
                + "00000000000000000000000000000001"
                + "0101000000000014FFFFFFFF";
        PacketBytes.assertStatSet(expected, WvsContext.temporaryStatSet(tsm));
    }

    @Test
    public void rushOpensHuntersPreyAndAdrenalineSurgeOnce() {
        Map<Integer, Integer> uses = new LinkedHashMap<>();
        uses.put(Aran.FINISHER_HUNTER_PREY, 1);
        uses.put(Aran.FINISHER_HUNTER_PREY_ATTACK, 1);
        uses.put(Aran.ADRENALINE_SURGE, 1);
        PacketBytes.assertBytes("2E0201030000000548420101000000064842010100000088AFD71701000000",
                WvsContext.skillUseCount(true, uses));
    }

    private static String blankReset(String hex) {
        return hex.substring(0, RESET_COUNT_AT) + "XX" + hex.substring(RESET_COUNT_AT + 2);
    }

    private static String blankIndie(String hex, int skillId, int value) {
        String entry = PacketBytes.indieEntry(skillId, value);
        return hex.replaceAll(entry + "[0-9A-F]{16}", entry + "X".repeat(16));
    }

    @Test
    public void rushStartResetsActivateAndMaximumInOnePacket() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.getRemovedStats().put(AdrenalinActivate, new ArrayList<>(List.of(new Option(1, Aran.ADRENALINE_RUSH_ACTIVATE, 0))));
        tsm.getRemovedStats().put(AdrenalinMaximum, new ArrayList<>(List.of(new Option(0, 0, 0))));
        String expected = "A6000101140000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000020000000000000000"
                + "00200000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "000000000000FFFFFFFF"
;
        assertEquals(blankReset(expected), blankReset(PacketBytes.hex(WvsContext.temporaryStatReset(tsm, false)).replace(" ", "")));
    }

    @Test
    public void rushStartSetsAdrenalinMaximumIdle() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option idle = new Option(0, 0, -196043034);
        idle.setInMillis(true);
        tsm.putCharacterStatValue(AdrenalinMaximum, idle, true);
        String expected = "A5000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000200000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "0000000000000000E69E50F400000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000010100000000"
                + "0014FFFFFFFF"
;
        PacketBytes.assertStatSet(expected, WvsContext.temporaryStatSet(tsm));
    }

    @Test
    public void rushEndResetsDamageIceflowAndRushInOnePacket() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(IndieDamR, new Option(20, 80000004, 12), true);
        tsm.getRemovedStats().put(IndieDamR, new ArrayList<>(List.of(new Option(18, 80002770, 10))));
        tsm.getRemovedStats().put(DevilishPower, new ArrayList<>(List.of(new Option(1, Aran.ADRENALINE_OVERLOAD_ICEFLOW, 20))));
        tsm.getRemovedStats().put(AdrenalinBoost, new ArrayList<>(List.of(new Option(1, Aran.ADRENALINE_RUSH, 20))));
        String expected = "A60001011C0000000004000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000080000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000010000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "000000000000010000001A0000000100"
                + "000004B4C404140000003CACAF0BE314"
                + "0000E02E000000000000000000000000"
                + "000000000000FFFFFFFF"
;
        String actual = PacketBytes.hex(WvsContext.temporaryStatReset(tsm, false)).replace(" ", "");
        assertEquals(blankIndie(blankReset(expected), 80000004, 20), blankIndie(blankReset(actual), 80000004, 20));
    }
}
