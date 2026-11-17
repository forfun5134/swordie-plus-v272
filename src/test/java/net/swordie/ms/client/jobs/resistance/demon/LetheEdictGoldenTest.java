package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The extra skill an Edict registers for each vassal and the vassal empower packet, against the bytes GMS v272 sent (2026-11-11). */
public class LetheEdictGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final int EDICT_VALUE = 3;

    private static String built(int edict, int attack, int x, int y, int vassalObjectId) {
        byte[] data = FieldPacket.registerExtraSkill(edict, new ExtraSkillInfo(attack, new Position(x, y), false, 0,
                EDICT_VALUE).withoutFacing().bySummon(vassalObjectId)).getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    private static String empower(int vassalObjectId, boolean applied, int millis) {
        return empower(vassalObjectId, applied, millis, 0);
    }

    private static String empower(int vassalObjectId, boolean applied, int millis, int auraMillis) {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0xc6f34d);
        Summon vassal = new Summon(-1);
        vassal.setChr(owner);
        vassal.setObjectId(vassalObjectId);
        byte[] data = Summoned.vassalEmpower(vassal, applied, millis, auraMillis).getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void majeureEmpowersAVassalForEightSeconds() {
        assertEquals("4df3c6005649030001401f00000000000000", empower(0x34956, true, 8000));
    }

    /** Lethe up to 250.txt 20:21:38.979: HEXA Majeure with Oath Incarnate off cooldown gives a Dread Knight its 18 s aura. */
    @Test
    public void hexaMajeureGivesAVassalOathIncarnatesAura() {
        assertEquals("4df3c60053f7100001401f00000150460000", empower(0x10f753, true, 8000, 18000));
    }

    /** lethe 6.txt 21:34:01.264 (the cast) and 21:34:02.576 (after its first attacks). */
    @Test
    public void eyeOfEternityEmpowersForTenSecondsAndItsAttacksResendNotApplied() {
        assertEquals("4df3c6003e8e100001102700000000000000", empower(0x108e3e, true, 10000));
        assertEquals("4df3c6003e8e100000102700000000000000", empower(0x108e3e, false, 10000));
    }

    @Test
    public void dreadAdvanceNamesTheDreadKnight() {
        assertEquals("ac88730b010000000000ad88730b91ffffff0200000000000000000003000000ffffffff000000000000000000000000"
                        + "0000000000000000001a030000000000000000000000000000",
                built(Lethe.EDICT_DREAD_ADVANCE, Lethe.EDICT_DREAD_ADVANCE_2, -111, 2, 0x31a00));
    }

    @Test
    public void rampageNamesTheVargr() {
        assertEquals("ae88730b010000000000af88730b52feffff0200000000000000000003000000ffffffff000000000000000000000000"
                        + "0000000000000000fd19030000000000000000000000000000",
                built(Lethe.EDICT_RAMPAGE, Lethe.EDICT_RAMPAGE_2, -430, 2, 0x319fd));
    }
}
