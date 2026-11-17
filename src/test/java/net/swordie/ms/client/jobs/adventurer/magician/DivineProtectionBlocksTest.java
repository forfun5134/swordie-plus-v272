package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.AntiMagicShell;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

public class DivineProtectionBlocksTest {
    private Char chr;
    private TemporaryStatManager tsm;
    private static final int SHELL_MS = 60_000;
    private static final int ELAPSED_MS = 10_000;

    private void blockWith(int left) {
        blockWith(left, SHELL_MS);
    }

    private void blockWith(int left, int shellMs) {
        chr = mock(Char.class);
        tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.hasSkill(Bishop.DIVINE_PROTECTION)).thenReturn(true);
        when(chr.getSkillLevel(Bishop.DIVINE_PROTECTION)).thenReturn(20);
        Option shell = new Option(left, Bishop.DIVINE_PROTECTION, shellMs);
        shell.setInMillis(true);
        shell.tStartLong = System.currentTimeMillis() - ELAPSED_MS;
        shell.bOption = 1;
        when(tsm.getOptByCTSAndSkill(AntiMagicShell, Bishop.DIVINE_PROTECTION)).thenReturn(shell);
        new Magician(chr).handleMobDebuffSkill(chr);
    }

    @Test
    public void aBlockUsesOneOfTheShellsCharges() {
        blockWith(5);
        verify(tsm).putCharacterStatValue(eq(AntiMagicShell), argThat(o -> o.nOption == 4 && o.bOption == 1), anyBoolean());
        verify(tsm, never()).removeStatsBySkill(Bishop.DIVINE_PROTECTION);
        verify(tsm).removeAllDebuffs();
    }

    @Test
    public void theShellKeepsTheTimeItHadLeft() {
        blockWith(5);
        verify(tsm).putCharacterStatValue(eq(AntiMagicShell), argThat(o -> o.isInMillis()
                && o.tOption > SHELL_MS - ELAPSED_MS - 1_000 && o.tOption <= SHELL_MS - ELAPSED_MS
                && o.getRemainingTime() > SHELL_MS - ELAPSED_MS - 1_000), eq(true));
    }

    @Test
    public void aShellWithoutTimeStaysWithoutTime() {
        blockWith(5, 0);
        verify(tsm).putCharacterStatValue(eq(AntiMagicShell), argThat(o -> o.nOption == 4 && o.tOption == 0), eq(true));
    }

    @Test
    public void theLastBlockEndsTheShellAndStartsTheCooldown() {
        blockWith(1);
        verify(tsm).removeStatsBySkill(Bishop.DIVINE_PROTECTION);
        verify(chr).setSkillCooldown(Bishop.DIVINE_PROTECTION, 20);
        verify(tsm).removeAllDebuffs();
    }
}
