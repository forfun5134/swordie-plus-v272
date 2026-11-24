package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import org.junit.Test;
import org.mockito.Mockito;

import java.time.Instant;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertNull;

/** Login.quickLogin's head (name, level, job, Combat Power) carries the Combat Power the owner's own window shows. */
public class QuickLoginCombatPowerGoldenTest {

    /** GMS 272 1111-night 2026-11-11 2226 Login.txt 22:26:51.691 QUICK_LOGIN: Rennyzy, level 155, job 16112, CP 15261 */
    private static final String GMS_HEAD = "CE0B" + "01" + "0700" + "52656E6E797A79" + "9B000000" + "F03E" + "9D3B000000000000";

    @Test
    public void theHeadMatchesGmsWithTheShownCombatPower() {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getName()).thenReturn("Rennyzy");
        Mockito.when(chr.getLevel()).thenReturn((short) 155);
        Mockito.when(chr.getJob()).thenReturn((short) 16112);
        Mockito.when(chr.getShownCombatPower()).thenReturn(15_261L);
        Mockito.when(chr.getCombatPower()).thenReturn(31_000L);
        Mockito.when(chr.getAvatarData()).thenReturn(Mockito.mock(AvatarData.class));
        assertBytes(GMS_HEAD, Login.quickLogin(chr));
    }

    /** A burn no event run holds shows the character's own Burning levels in the entry: a stale run display is cleared. */
    @Test
    public void aBurnOutsideARunShowsItsOwnLevels() {
        CharacterStat cs = new CharacterStat(true);
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);
        cs.setBurningRunDisplay(new BurningModule.RunDisplay(10, 260, 2, Instant.EPOCH, Instant.EPOCH));
        AvatarData avatar = Mockito.mock(AvatarData.class);
        Mockito.when(avatar.getCharacterStat()).thenReturn(cs);
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getName()).thenReturn("Rennyzy");
        Mockito.when(chr.getLevel()).thenReturn((short) 155);
        Mockito.when(chr.getJob()).thenReturn((short) 16112);
        Mockito.when(chr.getShownCombatPower()).thenReturn(15_261L);
        Mockito.when(chr.getAvatarData()).thenReturn(avatar);

        assertBytes(GMS_HEAD, Login.quickLogin(chr));
        assertNull(cs.getBurningRunDisplay());
    }
}
