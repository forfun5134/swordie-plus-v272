package net.swordie.ms.client.guild;

import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.orm.dao.GuildDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/** The Noblesse SP pool and the settled week (with its SP and GP) reach the guilds row and come back from it. */
public class GuildNoblesseDaoTest {

    private static final int WORLD = 45;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    @Before
    public void keep() {
        db.keepTables("guilds");
    }

    private static GuildDao dao() {
        return (GuildDao) SworDaoFactory.getByClass(Guild.class);
    }

    private static Guild reload(int id) {
        return dao().listByWorld(WORLD).stream().filter(g -> g.getId() == id).findFirst().orElseThrow();
    }

    private static Guild newGuild() {
        Guild guild = new Guild(true);
        guild.setName("Guildtest1");
        guild.setWorldID(WORLD);
        return guild;
    }

    @Test
    public void theSpPoolSurvivesAnInsertAndAnUpdate() {
        Guild guild = newGuild();
        guild.setNoblesseSp(37);
        dao().saveOrUpdate(guild);
        assertEquals(37, reload(guild.getId()).getNoblesseSp());

        guild.setNoblesseSp(48);
        dao().saveOrUpdate(guild);
        assertEquals(48, reload(guild.getId()).getNoblesseSp());
    }

    @Test
    public void aSettledWeekIsSavedWithTheSpItBrought() {
        Guild guild = newGuild();
        dao().saveOrUpdate(guild);
        for (int charId = 1; charId <= GuildMission.GUILD_WEEK_GOAL / GuildMission.MEMBER_WEEK_CAP; charId++) {
            GuildMember member = new GuildMember(guild);
            member.setCharID(charId);
            member.setMissionWeek(GuildContents.dateInt(GuildContents.weekStartDate().minusWeeks(1)));
            member.setMissionHunt(GuildMission.MEMBER_WEEK_CAP);
            guild.getMembers().add(member);
        }

        GuildMission.settle(guild);

        List<Map<String, Object>> rows = db.rows("guilds");
        assertEquals(1, rows.size());
        assertEquals(GuildContents.currentWeekStart(), ((Number) rows.get(0).get("missioncheckedweek")).intValue());
        assertEquals(10, ((Number) rows.get(0).get("noblessesp")).intValue());
        assertEquals(guild.getGgp(), ((Number) rows.get(0).get("ggp")).intValue());
        Guild reloaded = reload(guild.getId());
        assertEquals(10, reloaded.getNoblesseSp());
        assertEquals(GuildContents.currentWeekStart(), reloaded.getMissionCheckedWeek());
    }
}
