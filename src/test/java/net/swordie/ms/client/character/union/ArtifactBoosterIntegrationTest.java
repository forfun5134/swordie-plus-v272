package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Map;

import static net.swordie.ms.client.character.union.AccountArtifactService.Booster;
import static net.swordie.ms.client.character.union.AccountArtifactService.onLogin;
import static net.swordie.ms.client.character.union.AccountArtifactService.snapshot;
import static net.swordie.ms.client.character.union.AccountArtifactService.useBooster;
import static org.junit.Assert.assertEquals;

/** Artifact Booster 5681074, by its item text: 4 weekly resets per use, up to 52 weeks, below Artifact Level 60. */
public class ArtifactBoosterIntegrationTest {
    @Rule
    public HeroicTestDatabase db = new HeroicTestDatabase();
    private static final Instant THURSDAY_NOON = Instant.parse("2026-11-05T20:00:00Z");
    private static final Instant WEDNESDAY_LATE = Instant.parse("2026-11-12T07:40:00Z");

    @Before
    public void setup() throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        db.migrate("V254_Heroic_Economic_Transactions.sql", "V264_Account_Artifact_State.sql");
        db.sql("DELETE FROM heroic_artifact_receipts", "DELETE FROM heroic_artifact_events",
                "DELETE FROM heroic_artifact_progress", "DELETE FROM heroic_artifact_crystals",
                "DELETE FROM heroic_artifact_state",
                "DELETE FROM heroic_economic_receipts WHERE scope_key LIKE 'artifact:%'",
                "DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'artifact:%'");
        var load = ArtifactData.class.getDeclaredMethod("loadFromWz", WzObject.class);
        load.setAccessible(true);
        load.invoke(null, new WzFile("src/test/resources/heroic-v271/artifact/Etc.wz").getChild("Artifact.img"));
        at(THURSDAY_NOON);
    }

    @After
    public void restore() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        FeatureOverrides.clear();
    }

    private static void at(Instant when) {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(when, ZoneOffset.UTC));
    }

    private Char player(int id, boolean artifactQuest) throws Exception {
        var chr = db.player(id, 91001, 90010, WorldType.Reboot);
        chr.getAccount().setCompletedAccountQuests(new HashSet<>());
        chr.getQuestManager().getQuests().put(16013, new Quest(16013, QuestStatus.Completed));
        if (artifactQuest) {
            chr.getQuestManager().getQuests().put(AccountArtifactService.BOOSTER_QUEST,
                    new Quest(AccountArtifactService.BOOSTER_QUEST, QuestStatus.Completed));
        }
        return chr;
    }

    @Test
    public void theWeeksMissionsArePaidAgainWhenItsUsed() throws Exception {
        var chr = player(91001, true);
        onLogin(chr);
        int before = snapshot(chr).exp();
        assertEquals(Booster.APPLIED, useBooster(chr));
        assertEquals(before * 2, snapshot(chr).exp());
        assertEquals(Booster.APPLIED, useBooster(chr));
        assertEquals("an extension pays nothing again", before * 2, snapshot(chr).exp());
    }

    @Test
    public void itExtendsUpToFiftyTwoWeeks() throws Exception {
        var chr = player(91001, true);
        onLogin(chr);
        for (int i = 0; i < AccountArtifactService.BOOSTER_MAX_WEEKS / AccountArtifactService.BOOSTER_WEEKS; i++) {
            assertEquals("use " + (i + 1), Booster.APPLIED, useBooster(chr));
        }
        assertEquals(Booster.AT_MAXIMUM, useBooster(chr));
    }

    @Test
    public void itNeedsTheArtifactQuest() throws Exception {
        var chr = player(91001, false);
        onLogin(chr);
        assertEquals(Booster.NO_ARTIFACT, useBooster(chr));
    }

    @Test
    public void notInTheHalfHourBeforeTheWeeklyReset() throws Exception {
        var chr = player(91001, true);
        onLogin(chr);
        at(WEDNESDAY_LATE);
        assertEquals(Booster.RESET_TIME, useBooster(chr));
    }
}
