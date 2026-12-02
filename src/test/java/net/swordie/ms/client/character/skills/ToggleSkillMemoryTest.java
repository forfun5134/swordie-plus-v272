package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.constants.SkillConstants;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ToggleSkillMemoryTest {

    private static final int HASTY_AURA = 32001016;
    private static final int DARK_AURA = 32121017;
    private static final int HUMANOID_MECH = 35001002;
    private static final int QUIVER_CARTRIDGE = 3101009;
    private static final int CONCENTRATION = 3121054;
    private static final int SOL_JANUS = 500001000;
    private static final int UNKNOWN_SKILL = 1000;
    private static final int TIMED_MS = 60_000;
    private static final int BLOOD_ARROWS = 2;
    private static final int SILHOUETTE_MIRAGE = 400031053;
    private static final int HEXA_SILHOUETTE_MIRAGE = 500061016;

    private Char chr;
    private TemporaryStatManager tsm;
    private final List<Integer> casts = new ArrayList<>();

    @Before
    public void setUp() {
        chr = mock(Char.class);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
    }

    private final List<Integer> modes = new ArrayList<>();

    private final ToggleSkillMemory.Caster caster = (c, skillId, slv, keptMode) -> {
        casts.add(skillId);
        modes.add(keptMode);
        int handled = SkillConstants.getHexaBoostBaseSkill(skillId);
        if (handled == QUIVER_CARTRIDGE) {
            tsm.putCharacterStatValue(CharacterTemporaryStat.QuiverCatridge, new Option(keptMode, handled, 0));
        } else {
            tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamR, new Option(1, handled, 0), true);
        }
        return true;
    };

    @Test
    public void theTableReadsAndEveryModeRowNamesItsStat() {
        Map<Integer, ToggleSkillMemory.Row> rows = ToggleSkillMemory.rows();
        assertTrue(rows.size() > 0);
        for (ToggleSkillMemory.Row row : rows.values()) {
            if (row.kind() == ToggleSkillMemory.Kind.mode && row.store() == ToggleSkillMemory.Store.tsm) {
                assertTrue(row.skill() + " has no stat", row.stat() != null);
            }
        }
    }

    @Test
    public void theRecordReadsBackAsWritten() {
        Map<Integer, Integer> on = new LinkedHashMap<>();
        on.put(HASTY_AURA, 1);
        on.put(QUIVER_CARTRIDGE, BLOOD_ARROWS);
        assertEquals(on, ToggleSkillMemory.decode(ToggleSkillMemory.encode(on)));
        assertEquals(Map.of(), ToggleSkillMemory.decode(""));
        assertEquals(Map.of(), ToggleSkillMemory.decode(null));
        assertEquals(Map.of(HASTY_AURA, 1), ToggleSkillMemory.decode("x=1;" + HASTY_AURA + "=1;junk"));
    }

    @Test
    public void onlyListedTogglesWithNoDurationAreKeptWithTheirMode() {
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieSpeed, new Option(1, HASTY_AURA, 0), true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.QuiverCatridge, new Option(BLOOD_ARROWS, QUIVER_CARTRIDGE, 0));
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamR, new Option(1, DARK_AURA, TIMED_MS), true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndiePAD, new Option(1, CONCENTRATION, 0), true);

        Map<Integer, Integer> on = ToggleSkillMemory.activeToggles(tsm);

        assertEquals(Map.of(HASTY_AURA, 1, QUIVER_CARTRIDGE, BLOOD_ARROWS), on);
    }

    @Test
    public void logoutWritesTheTogglesOnNowAndATurnedOffOneIsGone() {
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieSpeed, new Option(1, HASTY_AURA, 0), true);
        ToggleSkillMemory.onLogout(chr);
        verify(qm).setHiddenRecord(ToggleSkillMemory.RECORD, HASTY_AURA + "=1");

        tsm.removeStatsBySkill(HASTY_AURA);
        ToggleSkillMemory.onLogout(chr);
        verify(qm).setHiddenRecord(ToggleSkillMemory.RECORD, "");
    }

    @Test
    public void loginCastsKeptTogglesThatAreStillLearned() {
        when(chr.getSkillLevel(HASTY_AURA)).thenReturn(1);
        when(chr.getSkillLevel(QUIVER_CARTRIDGE)).thenReturn(1);
        when(chr.getSkillLevel(SOL_JANUS)).thenReturn(1);
        Map<Integer, Integer> kept = new LinkedHashMap<>();
        kept.put(HASTY_AURA, 1);
        kept.put(QUIVER_CARTRIDGE, BLOOD_ARROWS);
        kept.put(HUMANOID_MECH, 1);
        kept.put(UNKNOWN_SKILL, 1);
        kept.put(SOL_JANUS, 1);

        List<Integer> restored = ToggleSkillMemory.restore(chr, kept, caster);

        assertEquals(List.of(HASTY_AURA, QUIVER_CARTRIDGE), restored);
        assertEquals(List.of(HASTY_AURA, QUIVER_CARTRIDGE), casts);
        assertEquals(List.of(1, BLOOD_ARROWS), modes);
        assertEquals(BLOOD_ARROWS,
                tsm.getOptByCTSAndSkill(CharacterTemporaryStat.QuiverCatridge, QUIVER_CARTRIDGE).nOption);
    }

    @Test
    public void aToggleAlreadyOnIsNotCastAgain() {
        when(chr.getSkillLevel(HASTY_AURA)).thenReturn(1);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieSpeed, new Option(1, HASTY_AURA, 0), true);

        assertEquals(List.of(), ToggleSkillMemory.restore(chr, Map.of(HASTY_AURA, 1), caster));
        assertEquals(List.of(), casts);
    }

    @Test
    public void aFailedCastLeavesTheOthersOn() {
        when(chr.getSkillLevel(HASTY_AURA)).thenReturn(1);
        when(chr.getSkillLevel(DARK_AURA)).thenReturn(1);
        Map<Integer, Integer> kept = new LinkedHashMap<>();
        kept.put(DARK_AURA, 1);
        kept.put(HASTY_AURA, 1);
        ToggleSkillMemory.Caster failsOnDark = (c, skillId, slv, keptMode) -> {
            if (skillId == DARK_AURA) {
                throw new IllegalStateException("cast failed");
            }
            return caster.cast(c, skillId, slv, keptMode);
        };

        assertEquals(List.of(HASTY_AURA), ToggleSkillMemory.restore(chr, kept, failsOnDark));
    }

    @Test
    public void aHexaBoostedToggleIsCastWithTheBoostAsItsKeyWould() {
        when(chr.hasSkill(HEXA_SILHOUETTE_MIRAGE)).thenReturn(true);
        when(chr.getSkillLevel(HEXA_SILHOUETTE_MIRAGE)).thenReturn(1);
        assertEquals(SILHOUETTE_MIRAGE, SkillConstants.getHexaBoostBaseSkill(HEXA_SILHOUETTE_MIRAGE));

        assertEquals(List.of(SILHOUETTE_MIRAGE), ToggleSkillMemory.restore(chr, Map.of(SILHOUETTE_MIRAGE, 1), caster));
        assertEquals(List.of(HEXA_SILHOUETTE_MIRAGE), casts);
    }

    @Test
    public void withoutTheBoostTheToggleIsCastAsItself() {
        when(chr.getSkillLevel(SILHOUETTE_MIRAGE)).thenReturn(1);

        assertEquals(List.of(SILHOUETTE_MIRAGE), ToggleSkillMemory.restore(chr, Map.of(SILHOUETTE_MIRAGE, 1), caster));
        assertEquals(List.of(SILHOUETTE_MIRAGE), casts);
    }

    @Test
    public void aFieldWithoutSkillsLeavesTheTogglesOff() {
        when(chr.getSkillLevel(QUIVER_CARTRIDGE)).thenReturn(1);
        ToggleSkillMemory.Caster noSkills = (c, skillId, slv, keptMode) -> {
            casts.add(skillId);
            return false;
        };

        assertEquals(List.of(), ToggleSkillMemory.restore(chr, Map.of(QUIVER_CARTRIDGE, BLOOD_ARROWS), noSkills));
        assertEquals(List.of(QUIVER_CARTRIDGE), casts);
    }

    @Test
    public void everyKeptToggleOnAtOnceFitsTheRecord() {
        Map<Integer, Integer> all = new LinkedHashMap<>();
        for (ToggleSkillMemory.Row row : ToggleSkillMemory.rows().values()) {
            if (row.store() == ToggleSkillMemory.Store.tsm) {
                all.put(row.skill(), Integer.MIN_VALUE);
            }
        }
        String record = ToggleSkillMemory.encode(all);

        assertTrue(record.length() <= ToggleSkillMemory.RECORD_MAX_LENGTH);
        assertEquals(all, ToggleSkillMemory.decode(record));
    }

    @Test
    public void aRecordTooLongKeepsWholeEntriesOnly() {
        Map<Integer, Integer> on = new LinkedHashMap<>();
        on.put(HASTY_AURA, 1);
        on.put(DARK_AURA, 1);
        String first = HASTY_AURA + "=1";

        assertEquals(first, ToggleSkillMemory.encode(on, first.length() + 1));
        assertEquals("", ToggleSkillMemory.encode(on, first.length() - 1));
    }
}
