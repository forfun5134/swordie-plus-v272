package net.swordie.ms.life.mob.skill;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStats;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * GMS 271 "Lucid Easy Phase 2 did not complete" 22:18:07.613 (and five more bombs that fight): Lucid's bomb is
 * Contagion (mask index 523) with n 1, mob skill 238 level 12 and 5355 ms left.
 */
public class LucidBombStatTest {

    private static final int OPCODE_BYTES = 2;
    private static final int LUCID_BOMB_SKILL = 238;
    private static final int LUCID_BOMB_LEVEL = 12;
    private static final int GMS_BOMB_MS = 5355;

    @Test
    public void bombIsContagionWithTheGmsCountdown() {
        Char chr = mock(Char.class);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        Option o = new Option(1, LUCID_BOMB_SKILL | LUCID_BOMB_LEVEL << 16, GMS_BOMB_MS);
        o.setInMillis(true);
        o.byMob = true;
        OutPacket out = new OutPacket(OutHeader.TEMPORARY_STAT_SET);
        V271LocalStats.encodeSet(out, new TemporaryStatManager(chr),
                Map.of(CharacterTemporaryStat.Contagion, List.of(o)));
        String block = HexFormat.of().withUpperCase().formatHex(out.getData()).substring(OPCODE_BYTES * 2);
        int maskHex = V271LocalStats.MASK_INTS * Integer.BYTES * 2;
        assertEquals("00".repeat(65) + "08" + "00".repeat(94), block.substring(0, maskHex));
        assertEquals("0100" + "EE000C00" + "EB140000", block.substring(maskHex, maskHex + 20));
    }
}
