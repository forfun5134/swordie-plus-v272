package net.swordie.ms.connection.packet;

import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Dark Shock's streak start and end reach other players for the base skill and its HEXA skill (272 0x14559d820 reads both). */
public class DarkShockEffectTest {

    private static final Position ORIGIN = new Position(120, -55);
    private static final Position DEST = new Position(-300, 34);
    private static final String STREAK = "0A000000" + "00000000" + "78000000" + "C9FFFFFF" + "D4FEFFFF" + "22000000" + "FFFFFFFF";

    @Test
    public void darkShockStreakCarriesStartAndEnd() {
        assertBytes("EF04" + "0A" + "A8F9E901" + STREAK,
                UserPacket.effect(Effect.showDarkShockSkill(BattleMage.DARK_SHOCK, 10, ORIGIN, DEST)));
    }

    @Test
    public void hexaDarkShockStreakCarriesStartAndEnd() {
        assertBytes("EF04" + "0A" + "CD6EEA01" + STREAK,
                UserPacket.effect(Effect.showDarkShockSkill(BattleMage.HEXA_DARK_SHOCK, 10, ORIGIN, DEST)));
    }

    @Test
    public void bothSkillsCountAsDarkShock() {
        assertTrue(BattleMage.isDarkShock(BattleMage.DARK_SHOCK));
        assertTrue(BattleMage.isDarkShock(BattleMage.HEXA_DARK_SHOCK));
        assertFalse(BattleMage.isDarkShock(BattleMage.DARK_SHOCK_EXPLOSION));
    }
}
