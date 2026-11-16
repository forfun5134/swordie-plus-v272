package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.resistance.demon.DemonSlayer;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.mockito.Mockito.mock;

/** Demon Slayer buff packets as GMS sends them. */
public class DemonSlayerGoldenTest {

    private static final int FORM_MS = 203400;
    private static final int FORM_DAMAGE = 35;
    private static final int SKILL_LEVEL = 30;

    private static Option millis(int n, int skillId, int ms) {
        Option o = new Option(n, skillId, ms);
        o.setInMillis(true);
        return o;
    }

    @Test
    public void darkMetamorphosisFormComesWithoutItsInvincibility() {
        int skill = DemonSlayer.DARK_METAMORPHOSIS;
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(IndieDamR, millis(FORM_DAMAGE, skill, FORM_MS), true);
        tsm.putCharacterStatValue(DamR, millis(0, skill, FORM_MS), true);
        tsm.putCharacterStatValue(DevilishPower, millis(SKILL_LEVEL, skill, FORM_MS), true);
        String expected = "A5000000000400000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000080000000008000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "00000000000000000000000000000000"
                + "000000006DDEDA01881A03001E006DDE"
                + "DA01881A030000000000000000000000"
                + "000000010000001A000000010000006D"
                + "DEDA0123000000D37D2E5A0000000088"
                + "1A030000000000000000000000000000"
                + "00000000000000010101000000000002"
                + "FFFFFFFF";
        PacketBytes.assertStatSet(expected, WvsContext.temporaryStatSet(tsm), PacketBytes.indieEntry(skill, FORM_DAMAGE));
    }
}
