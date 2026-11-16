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
import net.swordie.orm.util.ScriptRunner;
import org.junit.*;

import java.io.FileReader;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

import static org.junit.Assert.*;

public class AccountArtifactMergeIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    private static final String MIGRATION = "sql/migration/V282_Account_Wide_Legion_Artifact.sql";
    private static final int USER = 1900001;
    private static final int MERGED = 1900011, CRYSTALS_ONLY = 1900012, ALREADY_SHARED = 1900013;
    private static final String IDS = "(1900011,1900012,1900013)";
    private static final String CHARS = "(1900021,1900022,1900023,1900024,1900025)";

    @Before
    public void setup() throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        db.migrate("V254_Heroic_Economic_Transactions.sql", "V264_Account_Artifact_State.sql");
        String[] tables = {"heroic_artifact_receipts", "heroic_artifact_events", "heroic_artifact_progress", "heroic_artifact_crystals", "heroic_artifact_state"};
        for (String table : tables) {
            db.sql("DELETE FROM " + table + " WHERE account_id IN " + IDS);
        }
        db.sql("DELETE FROM heroic_economic_locks WHERE scope_key LIKE 'artifact:19000%'",
                "DELETE FROM union_artifacts WHERE accid IN " + IDS,
                "DELETE FROM quests WHERE questmanager_id IN " + CHARS,
                "SET FOREIGN_KEY_CHECKS=0",
                "DELETE FROM characters WHERE id IN " + CHARS + " OR id=1900099",
                "REPLACE INTO questmanagers(id) VALUES(1900021),(1900022),(1900023),(1900024),(1900025)",
                "REPLACE INTO accounts(id,userid,worldid) VALUES(" + MERGED + "," + USER + ",1),(" + CRYSTALS_ONLY + "," + USER + ",1),(" + ALREADY_SHARED + "," + USER + ",1)",
                "INSERT INTO characters(id,userid,accid,questmanager) VALUES(1900021," + USER + "," + MERGED + ",1900021),(1900022," + USER + "," + MERGED + ",1900022),"
                        + "(1900023," + USER + "," + MERGED + ",1900023),(1900024,1900002," + MERGED + ",1900024),(1900025," + USER + "," + ALREADY_SHARED + ",1900025)",
                "SET FOREIGN_KEY_CHECKS=1");
        var load = ArtifactData.class.getDeclaredMethod("loadFromWz", WzObject.class);
        load.setAccessible(true);
        load.invoke(null, new WzFile("src/test/resources/heroic-v271/artifact/Etc.wz").getChild("Artifact.img"));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-05T20:00:00Z"), ZoneOffset.UTC));
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private void record(int character, int id, String value) throws Exception {
        db.sql("INSERT INTO quests(questmanager_id,qrkey,qrvalue,status) VALUES(" + character + "," + id + ",'" + value + "',1)");
    }

    private void seed() throws Exception {
        record(1900021, 503392, "level=3;start=1;exp=200;point=900;");
        record(1900021, 503135, "missionState=" + "0".repeat(12) + "1" + "0".repeat(47) + "2;");
        record(1900021, 39392, "8800102=1;8500012=1;");
        record(1900022, 503392, "level=5;start=1;exp=10;point=300;");
        record(1900022, 503135, "missionState=" + "0".repeat(12) + "2;");
        record(1900022, 503383, "missionState=01;");
        record(1900023, 503392, "exp=99;point=5000;start=1;level=5");
        record(1900023, 503136, "missionState=0001");
        record(1900024, 503392, "level=40;start=1;exp=0;point=9999;");
        record(1900024, 503137, "missionState=2");
        record(1900025, 503392, "level=9;start=1;exp=0;point=0;");
        db.sql("INSERT INTO union_artifacts(accid,idx,level,skill1,skill2,skill3,expiration) VALUES"
                        + "(" + MERGED + ",0,2,80003516,80003517,80003518,'2026-12-01 00:00:00'),(" + MERGED + ",1,1,80003516,80003517,80003518,NULL),"
                        + "(" + CRYSTALS_ONLY + ",0,2,80003516,80003517,80003518,'2026-12-01 00:00:00'),(" + CRYSTALS_ONLY + ",1,2,80003516,80003517,80003518,'2026-12-01 00:00:00')",
                "INSERT INTO heroic_artifact_state(account_id,world_id,week_key,level,exp,points) VALUES(" + ALREADY_SHARED + ",1,'2026-11-05',7,5,70)");
    }

    private void migrate() throws Exception {
        try (var c = db.open(); var reader = new FileReader(MIGRATION)) {
            var runner = new ScriptRunner(c, false, true);
            runner.setLogWriter(new PrintWriter(new StringWriter()));
            runner.runScript(reader);
        }
    }

    private List<List<Object>> artifactRows() throws Exception {
        try (var c = db.open()) {
            var rows = new ArrayList<List<Object>>();
            rows.addAll(HeroicTestDatabase.rows(c, "SELECT * FROM heroic_artifact_state WHERE account_id IN " + IDS + " ORDER BY account_id"));
            rows.addAll(HeroicTestDatabase.rows(c, "SELECT * FROM heroic_artifact_crystals WHERE account_id IN " + IDS + " ORDER BY account_id,crystal_id"));
            rows.addAll(HeroicTestDatabase.rows(c, "SELECT * FROM heroic_artifact_progress WHERE account_id IN " + IDS + " ORDER BY account_id,kind,progress_key"));
            return rows;
        }
    }

    private Map<String, Long> progress(int account, String kind) throws Exception {
        Map<String, Long> values = new TreeMap<>();
        try (var c = db.open()) {
            for (var row : HeroicTestDatabase.rows(c, "SELECT progress_key,value FROM heroic_artifact_progress WHERE period_key='LIFETIME' AND kind='" + kind + "' AND account_id=" + account)) {
                values.put((String) row.get(0), ((Number) row.get(1)).longValue());
            }
        }
        return values;
    }

    @Test
    public void bestCharacterLevelMostPointsAndEveryMissionOnce() throws Exception {
        seed();
        migrate();
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM heroic_artifact_state WHERE account_id=" + MERGED));
        assertEquals(5, db.scalar("SELECT level FROM heroic_artifact_state WHERE account_id=" + MERGED));
        assertEquals(99, db.scalar("SELECT exp FROM heroic_artifact_state WHERE account_id=" + MERGED));
        assertEquals(5000, db.scalar("SELECT points FROM heroic_artifact_state WHERE account_id=" + MERGED));
        assertEquals(1, db.scalar("SELECT COUNT(*) FROM heroic_artifact_state WHERE account_id=" + MERGED + " AND week_key='' AND attendance=0 AND mob_count=0"));
        assertEquals(Map.of("12", 2L, "60", 2L, "103", 1L, "1001", 1L), progress(MERGED, "special"));
        assertEquals(Map.of("39392:8500012", 1L, "39392:8800102", 1L), progress(MERGED, "qrex"));
        assertEquals(2, db.scalar("SELECT COUNT(*) FROM heroic_artifact_crystals WHERE account_id=" + MERGED));
        assertEquals(2, db.scalar("SELECT level FROM heroic_artifact_crystals WHERE account_id=" + MERGED + " AND crystal_id=0"));
        assertEquals(0, db.scalar("SELECT expires_at FROM heroic_artifact_crystals WHERE account_id=" + MERGED + " AND crystal_id=1"));
    }

    @Test
    public void crystalsWithoutRecordsAndExistingAccountArtifacts() throws Exception {
        seed();
        migrate();
        assertEquals(1, db.scalar("SELECT level FROM heroic_artifact_state WHERE account_id=" + CRYSTALS_ONLY));
        assertEquals(0, db.scalar("SELECT points FROM heroic_artifact_state WHERE account_id=" + CRYSTALS_ONLY));
        assertEquals(2, db.scalar("SELECT COUNT(*) FROM heroic_artifact_crystals WHERE account_id=" + CRYSTALS_ONLY));
        assertEquals(7, db.scalar("SELECT level FROM heroic_artifact_state WHERE account_id=" + ALREADY_SHARED));
        assertEquals(70, db.scalar("SELECT points FROM heroic_artifact_state WHERE account_id=" + ALREADY_SHARED));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM heroic_artifact_state WHERE week_key='merged'"));
    }

    @Test
    public void runningAgainChangesNothing() throws Exception {
        seed();
        migrate();
        var first = artifactRows();
        migrate();
        assertEquals(first, artifactRows());
    }

    @Test
    public void interactiveCharactersShareTheMergedArtifact() throws Exception {
        seed();
        migrate();
        Char a = player(1900021, MERGED);
        Char b = player(1900022, MERGED);
        var state = AccountArtifactService.snapshot(a);
        assertEquals(5, state.level());
        assertEquals(state, AccountArtifactService.snapshot(b));
        AccountArtifactService.hydrate(b);
        assertEquals(5, b.getQuestManager().getQuestById(AccountArtifactService.ARTIFACT_RECORD).getIntProperty("level"));
        var missions = new StringBuilder("0".repeat(100));
        missions.setCharAt(12, '2');
        missions.setCharAt(60, '2');
        assertEquals("missionState=" + missions, b.getQuestManager().getQuestById(503135).getCustomQrValue());
        assertEquals(2, b.getAccount().getUnionArtifacts().get(0).getLevel());
    }

    @Test
    public void crystalLevelsTheMergedLevelCannotPayForGoBackToOne() throws Exception {
        seed();
        migrate();
        var state = AccountArtifactService.snapshot(player(1900099, CRYSTALS_ONLY));
        assertTrue(state.freeAp() >= 0);
        assertTrue(state.crystals().values().stream().allMatch(c -> c.level() == 1));
    }

    private Char player(int id, int account) throws Exception {
        var chr = db.player(id, account, USER, WorldType.Normal);
        chr.getAccount().setCompletedAccountQuests(new HashSet<>());
        chr.getQuestManager().getQuests().put(16013, new Quest(16013, QuestStatus.Completed));
        return chr;
    }
}
