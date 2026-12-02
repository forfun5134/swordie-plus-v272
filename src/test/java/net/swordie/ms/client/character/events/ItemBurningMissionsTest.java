package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.challenger.IgnitiaSet;
import net.swordie.ms.client.character.events.EventBossEncounters.Difficulty;
import net.swordie.ms.client.character.events.EventBossEncounters.Encounter;
import net.swordie.ms.client.character.events.ItemBurningMissions.Target;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import org.junit.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Item Burning Plus missions without a database: the shipped stage objectives against the independent stage table,
 * the boss fights the event recognises, higher-difficulty substitution, the crest week and the difference rule.
 */
public class ItemBurningMissionsTest {

    private static List<Map<String, String>> fixture(String name) {
        var rows = new ArrayList<Map<String, String>>();
        var stream = ItemBurningMissionsTest.class.getResourceAsStream("/burning-events/" + name);
        assertNotNull(name, stream);
        try (var in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String[] header = null;
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] cells = line.split("\t", -1);
                if (header == null) {
                    header = cells;
                    continue;
                }
                var row = new HashMap<String, String>();
                for (int i = 0; i < header.length; i++) {
                    row.put(header[i], cells[i]);
                }
                rows.add(row);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return rows;
    }

    @Test
    public void theShippedStagesAreTheEightObjectivesOfTheIndependentTable() {
        List<Target> targets = ItemBurningMissions.targets(BurningEventData.load());
        var rows = fixture("item-burning-stages.tsv");

        assertEquals(8, rows.size());
        assertEquals(rows.size(), targets.size());
        for (var row : rows) {
            Target t = targets.get(Integer.parseInt(row.get("stage")) - 1);
            String stage = "stage " + row.get("stage");
            assertEquals(stage, Integer.parseInt(row.get("level")), t.level());
            assertEquals(stage, row.get("boss"), t.boss());
            assertEquals(stage, Difficulty.named(row.get("difficulty")), t.difficulty());
            assertEquals(stage, Integer.parseInt(row.get("crest")), t.crests());
        }
    }

    @Test
    public void everyStageBossAndEveryCrestBossEndsWithAMonsterTheServerKills() {
        BurningEventData shipped = BurningEventData.load();
        Set<Encounter> known = Set.copyOf(EventBossEncounters.all().values());
        for (Target t : ItemBurningMissions.targets(shipped)) {
            assertTrue(t.boss() + " " + t.difficulty(), known.contains(new Encounter(t.boss(), t.difficulty())));
        }
        List<ItemBurningMissions.CrestValue> crests = ItemBurningMissions.crestTable(shipped);
        assertEquals(fixture("challenge-crests.tsv").size(), crests.size());
        for (var v : crests) {
            assertTrue(v.boss() + " " + v.difficulty(), known.contains(new Encounter(v.boss(), v.difficulty())));
        }
    }

    @Test
    public void theShippedCrestTableIsTheIndependentOne() {
        Map<String, Integer> shipped = new HashMap<>();
        for (var v : ItemBurningMissions.crestTable(BurningEventData.load())) {
            shipped.put(v.boss() + "/" + v.difficulty().label(), v.crests());
        }
        Map<String, Integer> official = new HashMap<>();
        for (var row : fixture("challenge-crests.tsv")) {
            official.put(row.get("boss") + "/" + row.get("difficulty"), Integer.parseInt(row.get("crest")));
        }
        assertEquals(official, shipped);
    }

    @Test
    public void sharedCooldownBossesAreToldApartByTheirChests() {
        for (int mode = 0; mode < BossConstants.KALOS_CHEST.length; mode++) {
            assertEquals(new Encounter(EventBossEncounters.KALOS, Difficulty.named(BossConstants.KALOS_MODE_NAMES[mode])),
                    EventBossEncounters.of(BossConstants.KALOS_CHEST[mode]));
        }
        int[] adversary = BossConstants.chestsOf(BossConstants.ADVERSARY_BASE, 15);
        assertEquals(Set.of(adversary[0], adversary[1], adversary[2], adversary[3]),
                BossCooldown.FirstAdversary.getTemplateIds());
        assertEquals(new Encounter(EventBossEncounters.FIRST_ADVERSARY, Difficulty.EASY),
                EventBossEncounters.of(adversary[0]));
        assertEquals(new Encounter(EventBossEncounters.FIRST_ADVERSARY, Difficulty.NORMAL),
                EventBossEncounters.of(adversary[1]));
        assertEquals(new Encounter(EventBossEncounters.KALING, Difficulty.EASY),
                EventBossEncounters.of(BossConstants.getKalingChests()[0]));
        assertEquals(new Encounter(EventBossEncounters.SEREN, Difficulty.NORMAL),
                EventBossEncounters.of(BossConstants.serenMob(0, BossConstants.SEREN_TREASURE_CHEST)));
        assertEquals(new Encounter(EventBossEncounters.LOTUS, Difficulty.NORMAL),
                EventBossEncounters.of(BossConstants.lotusV265Core(0)));
        assertEquals(new Encounter(EventBossEncounters.VERUS_HILLA, Difficulty.HARD),
                EventBossEncounters.of(BossConstants.VERUS_HILLA_HARD));
        assertNull("the season boss counts for nothing", EventBossEncounters.of(
                BossConstants.chestsOf(BossConstants.KAI_BASE, BossConstants.KAI_CHEST)[0]));
    }

    @Test
    public void aHigherDifficultyMeetsTheObjectiveButALowerOneOrAnotherBossDoesNot() {
        Target lucidEasy = ItemBurningMissions.target("level:250;boss:Lucid/Easy");
        Target kalosEasy = ItemBurningMissions.target("level:275;boss:Kalos the Guardian/Easy;crest:1000");

        assertTrue(ItemBurningMissions.meetsBoss(lucidEasy, List.of(new Encounter("Lucid", Difficulty.HARD))));
        assertTrue(ItemBurningMissions.meetsBoss(lucidEasy, List.of(new Encounter("Lucid", Difficulty.EASY))));
        assertFalse(ItemBurningMissions.meetsBoss(lucidEasy, List.of(new Encounter("Will", Difficulty.HARD))));
        assertTrue(ItemBurningMissions.meetsBoss(kalosEasy, List.of(new Encounter("Kalos the Guardian",
                Difficulty.CHAOS))));
        Target verusHard = ItemBurningMissions.target("level:265;boss:Verus Hilla/Hard;crest:600");
        assertFalse("Normal is below Hard", ItemBurningMissions.meetsBoss(verusHard,
                List.of(new Encounter("Verus Hilla", Difficulty.NORMAL))));
        assertEquals(1000, kalosEasy.crests());
        assertEquals(0, lucidEasy.crests());
    }

    @Test
    public void crestWeeksStartThursdayMidnightUtc() {
        var week = ItemBurningMissions.weekStart("THURSDAY 00:00 UTC");

        assertEquals(Instant.parse("2026-11-12T00:00:00Z"), week.of(Instant.parse("2026-11-12T00:00:00Z")));
        assertEquals(Instant.parse("2026-11-12T00:00:00Z"), week.of(Instant.parse("2026-11-18T23:59:59Z")));
        assertEquals(Instant.parse("2026-11-19T00:00:00Z"), week.of(Instant.parse("2026-11-19T00:00:00Z")));
        assertEquals(Instant.parse("2026-11-05T00:00:00Z"), week.of(Instant.parse("2026-11-11T23:59:59.999Z")));
    }

    @Test
    public void aClearPaysOnlyThePartAboveWhatTheWeekCredited() {
        assertEquals("low first", 100, ItemBurningMissions.award(0, 100));
        assertEquals("then high: the difference", 200, ItemBurningMissions.award(100, 300));
        assertEquals("then low again: nothing", 0, ItemBurningMissions.award(300, 100));
        assertEquals("high first", 1500, ItemBurningMissions.award(0, 1500));
        assertEquals("the same boss again", 0, ItemBurningMissions.award(1500, 1500));
    }

    @Test
    public void aFightIsSoloOnlyWhenNobodyElseWasEverAdmitted() {
        Encounter zakum = new Encounter("Zakum", Difficulty.CHAOS);
        Instant at = Instant.parse("2026-11-14T00:00:00Z");

        assertTrue(new EventBossClear(1, "e", at, 0, zakum, Set.of(7), 7, false).solo());
        assertFalse("the helper left before the kill", new EventBossClear(1, "e", at, 0, zakum, Set.of(7, 8), 7,
                false).solo());
        assertFalse(new EventBossClear(1, "e", at, 0, zakum, Set.of(8), 7, false).solo());
    }

    @Test
    public void theShippedProfileNamesTheCrestRecordTheClientReads() {
        BurningEventData shipped = BurningEventData.load();
        assertEquals("102706", shipped.optionalRule(ItemBurningMissions.CREST_RECORD_RULE).orElseThrow());
        assertEquals("crest", shipped.optionalRule(ItemBurningMissions.CREST_KEY_RULE).orElseThrow());
    }

    @Test
    public void badTargetsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ItemBurningMissions.target("level:200;boss:Zakum"));
        assertThrows(IllegalArgumentException.class, () -> ItemBurningMissions.target("boss:Zakum/Chaos"));
        assertThrows(IllegalArgumentException.class, () -> ItemBurningMissions.target("level:200;boss:Zakum/Insane"));
        assertTrue(BurningEventData.load().available(Track.ITEM_BURNING_PLUS));
    }

    @Test
    public void itemKeyOverrideReplacesEightStageKeyRewardAndExpiryRule() {
        BurningEventData shipped = BurningEventData.load();
        Instant expiry = Instant.parse("2027-04-01T00:00:00Z");

        assertEquals(new ItemBurningMissions.KeyGrant(IgnitiaSet.KEY_ITEM, 2, expiry.toEpochMilli()),
                ItemBurningMissions.keyGrant(shipped, 1, expiry));
        assertTrue(ItemBurningMissions.keyGrant(shipped, 5, expiry).isEmpty());

        BurningEventData potionOverride = shipped.with(RunOverrides.of(
                Map.of(), Map.of(), null,
                Map.of(ItemBurningMissions.ITEM_KEY_SLOT, new RunRewards.RewardValue(2000005, 5, 0))));
        assertEquals(new ItemBurningMissions.KeyGrant(2000005, 5, 0L),
                ItemBurningMissions.keyGrant(potionOverride, 1, expiry));
        assertTrue(ItemBurningMissions.keyGrant(potionOverride, 5, expiry).isEmpty());

        BurningEventData keyCountOverride = shipped.with(RunOverrides.of(
                Map.of(), Map.of(), null,
                Map.of(ItemBurningMissions.ITEM_KEY_SLOT, new RunRewards.RewardValue(IgnitiaSet.KEY_ITEM, 4, 0))));
        assertEquals(new ItemBurningMissions.KeyGrant(IgnitiaSet.KEY_ITEM, 4, expiry.toEpochMilli()),
                ItemBurningMissions.keyGrant(keyCountOverride, 4, expiry));
    }
}
