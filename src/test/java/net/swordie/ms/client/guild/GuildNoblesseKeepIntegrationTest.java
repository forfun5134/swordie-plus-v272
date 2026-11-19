package net.swordie.ms.client.guild;

import net.swordie.ms.mockutil.HeroicTestDatabase;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;

/**
 * A guild from before Noblesse SP (its Noblesse levels followed the guild level on every start) keeps those levels
 * through V304 and V307, with as much SP as they take, whatever of them guildskill held.
 */
public class GuildNoblesseKeepIntegrationTest {
    private static final String V304 = "V304_Guild_Noblesse_Sp.sql";
    private static final String V307 = "V307_Guild_Noblesse_Keep_Level_Given.sql";
    private static final int FIRST = 990001, LAST = 990006;

    @Rule
    public HeroicTestDatabase db = new HeroicTestDatabase();

    @Before
    public void schema() throws Exception {
        if (db.scalar("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() "
                + "AND table_name = 'guilds' AND column_name = 'noblesseSp'") == 0) {
            db.migrate(V304);
        }
        clean();
    }

    @After
    public void clean() throws Exception {
        db.sql("DELETE FROM guildskill WHERE guildid BETWEEN " + FIRST + " AND " + LAST,
                "DELETE FROM guilds WHERE id BETWEEN " + FIRST + " AND " + LAST);
    }

    /** V304's pool step (its column is already there): the SP the saved Noblesse levels take. */
    private void v304Pool() throws Exception {
        for (String sql : Files.readString(Path.of("sql/migration", V304)).replaceAll("(?m)^\\s*--[^\\r\\n]*", "")
                .split(";")) {
            if (sql.strip().startsWith("UPDATE")) {
                db.sql(sql);
            }
        }
    }

    private void guild(int id, int level, int sp) throws Exception {
        db.sql("INSERT INTO guilds (id, name, `level`, noblesseSp) VALUES (" + id + ", 'keep" + id + "', " + level
                + ", " + sp + ")");
    }

    private void skill(int guild, int skill, int level) throws Exception {
        db.sql("INSERT INTO guildskill (guildid, skillid, level, buycharactername, extendcharactername) VALUES ("
                + guild + ", " + skill + ", " + level + ", '', '')");
    }

    private long level(int guild, int skill) throws Exception {
        return db.scalar("SELECT COALESCE(MAX(level), 0) FROM guildskill WHERE guildid = " + guild + " AND skillid = "
                + skill);
    }

    private long sp(int guild) throws Exception {
        return db.scalar("SELECT noblesseSp FROM guilds WHERE id = " + guild);
    }

    private long spLeft(int guild) throws Exception {
        return sp(guild) - db.scalar("SELECT COALESCE(SUM(level), 0) FROM guildskill WHERE guildid = " + guild
                + " AND skillid BETWEEN 91001022 AND 91001025");
    }

    private void levels(int guild, int a, int b, int c, int d) throws Exception {
        assertEquals(a, level(guild, 91001022));
        assertEquals(b, level(guild, 91001023));
        assertEquals(c, level(guild, 91001024));
        assertEquals(d, level(guild, 91001025));
    }

    @Test
    public void anOldGuildKeepsItsLevelGivenNoblesseLevelsWithNoSpLeftToSpend() throws Exception {
        guild(990001, 30, 0);
        for (int id = 91001022; id <= 91001025; id++) {
            skill(990001, id, 15);
        }
        guild(990002, 20, 0);
        guild(990003, 1, 0);
        skill(990003, 91001022, 1);
        guild(990004, 12, 0);
        skill(990004, 91001022, 9);
        skill(990004, 91001023, 9);
        v304Pool();
        assertEquals(60, sp(990001));
        assertEquals(0, sp(990002));
        db.migrate(V307);
        levels(990001, 15, 15, 15, 15);
        assertEquals(60, sp(990001));
        levels(990002, 15, 15, 5, 5);
        assertEquals(40, sp(990002));
        levels(990003, 1, 1, 0, 0);
        assertEquals(2, sp(990003));
        levels(990004, 12, 12, 0, 0);
        assertEquals(24, sp(990004));
        for (int id = 990001; id <= 990004; id++) {
            assertEquals(0, spLeft(id));
        }
    }

    @Test
    public void spEarnedAndLevelsBoughtSinceStayAndASecondRunChangesNothing() throws Exception {
        guild(990005, 20, 17);
        skill(990005, 91001022, 2);
        skill(990005, 91001024, 10);
        guild(990006, 0, 0);
        db.migrate(V307);
        levels(990005, 15, 15, 10, 5);
        assertEquals(17 + 13 + 15 + 5, sp(990005));
        assertEquals(5, spLeft(990005));
        levels(990006, 0, 0, 0, 0);
        assertEquals(0, sp(990006));
        db.migrate(V307);
        levels(990005, 15, 15, 10, 5);
        assertEquals(50, sp(990005));
        assertEquals(0, db.scalar("SELECT COUNT(*) FROM guildskill WHERE guildid = 990006"));
    }
}
