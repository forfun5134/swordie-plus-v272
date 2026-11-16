package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.UserSkillUseInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.life.Summon;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Halt, Sally, Fortify, Proscribe and Surfeit against the bytes GMS v272 sent (2026-11-11 night, 2234 Channel 1). */
public class LetheCommandGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final CharacterTemporaryStat[] HELD_BEFORE = {CharacterTemporaryStat.RabbitStack,
            CharacterTemporaryStat.Translucence, CharacterTemporaryStat.Stun, CharacterTemporaryStat.Weakness};

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    private static String set(CharacterTemporaryStat stat, Option option, int heldBefore) {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        for (int i = 0; i < heldBefore; i++) {
            tsm.getCurrentStats().put(HELD_BEFORE[i], new ArrayList<>(List.of(new Option())));
        }
        tsm.putCharacterStatValue(stat, option, true);
        return body(WvsContext.temporaryStatSet(tsm));
    }

    private static Summon vassal(int ownerId, int objectId) {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(ownerId);
        Summon vassal = new Summon(-1);
        vassal.setChr(owner);
        vassal.setObjectId(objectId);
        return vassal;
    }

    @Test
    public void haltSetsTheAttackStopStat() {
        assertEquals(HALT_SET, set(CharacterTemporaryStat.DemonMageSummonAttackStop, new Option(1, Lethe.HALT, 0), 2));
    }

    @Test
    public void sallySetsTheScatterStat() {
        assertEquals(SALLY_SET, set(CharacterTemporaryStat.DemonMageScatter, new Option(1, Lethe.SALLY, 0), 4));
    }

    @Test
    public void fortifyCountsDownItsShield() {
        assertEquals(FORTIFY_BLOCK, set(CharacterTemporaryStat.AntiMagicShell, Lethe.fortifyShield(9), 2));
    }

    @Test
    public void proscribeMarksTheMob() {
        assertEquals("9e61730b0101000000b5198d00010000000000000000000000000000000100000000",
                body(UserLocal.setTimedMobAdvMark(Lethe.PROSCRIBE, 0x8d19b5, 0)));
        assertEquals("9e61730b00", body(UserLocal.clearMobAdvMarks(Lethe.PROSCRIBE)));
    }

    @Test
    public void proscribeNamesTheMobToAVassal() {
        assertEquals("6813c7007c930c00b5198d00", body(Summoned.vassalTarget(vassal(0xc71368, 0xc937c), 0x8d19b5)));
    }

    @Test
    public void sallyClearsAVassalsTarget() {
        assertEquals("6813c70000b30d0000000000", body(Summoned.vassalTarget(vassal(0xc71368, 0xdb300), 0)));
    }

    @Test
    public void surfeitShowsOnEachVassal() {
        assertEquals("0aebb3710be8b3710bffffffff", body(UserPacket.effect(Effect.surfeitOnVassal(Lethe.BECKON_FEL))));
    }

    @Test
    public void fortifyShowsABlockedStatus() {
        assertEquals("0aa161730bffffffff", body(UserPacket.effect(Effect.skillSpecial(Lethe.FORTIFY))));
    }

    @Test
    public void surfeitRequestListsTheVassals() {
        String request = "53e635e701000000000700000001b1000000c4000000010000010033000000010000000000000000"
                + "07000000883a730b893a730b8a3a730b9861730b9b61730bc084730bc184730b00000000ffffffff0001";
        byte[] data = new byte[request.length() / 2];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) Integer.parseInt(request.substring(2 * i, 2 * i + 2), 16);
        }
        InPacket inPacket = new InPacket(data);
        SkillUseInfo info = new SkillUseInfo();
        info.skillID = Lethe.SURFEIT;
        new UserSkillUseInfo(info).decode(inPacket);
        assertEquals(List.of(Lethe.BECKON_VARGR, Lethe.BECKON_VARGR_2, Lethe.BECKON_VARGR_3, Lethe.BECKON_DREAD_KNIGHT,
                Lethe.ASSIZE_3, Lethe.BECKON_DREAD_KNIGHT_II, Lethe.BECKON_DREAD_KNIGHT_II_2), info.summonSkillIds);
        assertEquals(1, inPacket.getUnreadAmount());
    }

    private static final String HALT_SET = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000080000000000000000000000000000"
            + "0000000000000000000000000000000001008b3a730b0000000000000000000000000000000000000000000000000000"
            + "000000000000000000010101000000000003ffffffff";

    private static final String SALLY_SET = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000004000000000000000000000000"
            + "000000000000000000000000000000000100a461730b0000000000000000000000000000000000000000000000000001"
            + "0101000000000005ffffffff";

    private static final String FORTIFY_BLOCK = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000010000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000900a161730b0000000000000000000000000001000000000000000000000000"
            + "00000000000101000000000003ffffffff";
}
