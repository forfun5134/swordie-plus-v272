package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The seasonal Challenger missions' conditions (challenger-missions.tsv kind seasonal). */
public class ChallengerGoalsTest {

    private static final int ARCANE_SYMBOL = 1712001;
    private static final int SACRED_SYMBOL = 1713000;

    private static void wear(Char chr, int itemId, int symbolLevel) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(itemId);
        equip.setSymbolLevel((short) symbolLevel);
        chr.getEquippedInventory().getItems().add(equip);
    }

    @Test
    public void everySeasonalMissionIsReadOrWaitsForItsSystem() {
        Set<String> waiting = Set.of("ability_line", "genesis");
        int seasonal = 0;
        for (ChallengerMissions.Mission m : ChallengerMissions.missions()) {
            if (m.kind() == ChallengerMissions.Kind.SEASONAL) {
                seasonal++;
                assertTrue(m.key(), ChallengerGoals.TRACKED.contains(m.key()) || waiting.contains(m.key()));
            }
        }
        assertEquals(34, seasonal);
    }

    @Test
    public void symbolTotalsCountTheWornSymbolsOfTheirKind() {
        Char chr = new Char();
        for (int i = 0; i < 3; i++) {
            wear(chr, ARCANE_SYMBOL + i, 20);
        }
        wear(chr, SACRED_SYMBOL, 11);
        assertTrue(ChallengerGoals.reached(chr, "arcane_total", "60"));
        assertFalse(ChallengerGoals.reached(chr, "arcane_total", "80"));
        assertFalse(ChallengerGoals.reached(chr, "sacred_total", "20"));
        wear(chr, SACRED_SYMBOL + 1, 9);
        assertTrue(ChallengerGoals.reached(chr, "sacred_total", "20"));
        assertFalse(ChallengerGoals.reached(chr, "genesis", "1"));
    }

    @Test
    public void combatPowerGoalsReadTheServerEstimateNotTheClientReport() {
        CharacterStat cs = new CharacterStat(false);
        AvatarData avatar = Mockito.mock(AvatarData.class);
        Mockito.when(avatar.getCharacterStat()).thenReturn(cs);
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getAvatarData()).thenReturn(avatar);
        Mockito.when(chr.getCombatPower()).thenCallRealMethod();
        cs.setCombatPower(2_000, System.currentTimeMillis());
        cs.setReportedCombatPower(1_000_000_000_000L);
        assertTrue(ChallengerGoals.reached(chr, "combat_power", "2000"));
        assertFalse(ChallengerGoals.reached(chr, "combat_power", "2001"));
    }
}
