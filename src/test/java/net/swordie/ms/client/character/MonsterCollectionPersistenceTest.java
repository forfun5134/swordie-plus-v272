package net.swordie.ms.client.character;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.swordie.ms.loaders.MonsterCollectionData;
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.MonsterCollectionDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** A relog reads back the mobs, claimed rewards and explorations an account wrote, from the tables' own columns. */
public class MonsterCollectionPersistenceTest {

    private static final int MOB = 100100;
    private static final int REGION = 1, SESSION = 0, GROUP = 0;
    private static final int COLLECTION_KEY = REGION * 10000 + SESSION * 100 + GROUP;
    private static final int FIRST_EXPLORATION_SLOT = 20;

    private final Tables db = new Tables();
    private HikariDataSource pool;
    private Object previousPool;
    private Map<Integer, List<MonsterCollectionMobInfo>> slots;

    @Before
    public void fakeDatabaseAndCollectionData() throws Exception {
        HikariConfig config = new HikariConfig();
        config.setDataSource(db.dataSource());
        config.setAutoCommit(false);
        config.setMaximumPoolSize(1);
        pool = new HikariDataSource(config);
        Field ds = poolField();
        previousPool = ds.get(null);
        ds.set(null, pool);
        slots = monsterInfo();
        slots.put(MOB, List.of(new MonsterCollectionMobInfo(MOB, REGION, SESSION, GROUP, 0, 0, 0)));
    }

    @After
    public void restore() throws Exception {
        slots.remove(MOB);
        poolField().set(null, previousPool);
        pool.close();
    }

    private static Field poolField() throws NoSuchFieldException {
        Field field = HikariCPDataSource.class.getDeclaredField("ds");
        field.setAccessible(true);
        return field;
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, List<MonsterCollectionMobInfo>> monsterInfo() throws Exception {
        Field field = MonsterCollectionData.class.getDeclaredField("monsterInfo");
        field.setAccessible(true);
        return (Map<Integer, List<MonsterCollectionMobInfo>>) field.get(null);
    }

    private static MonsterCollectionDao dao() {
        return (MonsterCollectionDao) SworDaoFactory.getByClass(MonsterCollection.class);
    }

    private static MonsterCollection reloaded(int id) {
        MonsterCollection mc = new MonsterCollection();
        mc.setId(id);
        return mc;
    }

    private static MonsterCollectionExploration exploration() {
        var mce = new MonsterCollectionExploration(null, COLLECTION_KEY,
                FileTime.fromDate(LocalDateTime.of(2026, 11, 15, 9, 30)));
        mce.setMonsterKey(String.format("%d:%d:%d:0", REGION, SESSION, GROUP));
        mce.setPosition(FIRST_EXPLORATION_SLOT);
        return mce;
    }

    @Test
    public void relogKeepsMobsClaimsAndExplorations() {
        MonsterCollection mc = new MonsterCollection();
        mc.setMobs(new HashSet<>());
        dao().saveOrUpdate(mc);
        int id = mc.getId();
        assertNotEquals(0, id);

        mc.addMob(MOB);
        assertTrue(mc.claimReward(REGION, SESSION, GROUP));
        assertFalse("claimed twice in one session", mc.claimReward(REGION, SESSION, GROUP));
        assertEquals("the claim is written before the account save", 1, db.rows("monster_collection_rewards").size());

        MonsterCollectionExploration started = exploration();
        mc.addExploration(started);
        assertNotEquals("the exploration is written when it starts", 0, started.getId());
        assertEquals(id, db.rows("monster_collection_explorations").get(0).get("collectionid"));

        dao().saveOrUpdate(mc);

        MonsterCollection relog = reloaded(id);
        assertEquals(Set.of(MOB), relog.getMobs());
        assertEquals(mc.claimedValue(REGION, SESSION), relog.claimedValue(REGION, SESSION));
        assertEquals("G:1:0:0:0=1", relog.claimedValue(REGION, SESSION));
        assertTrue(relog.getGroup(REGION, SESSION, GROUP).isRewardClaimed());
        assertFalse("claimed again after a relog", relog.claimReward(REGION, SESSION, GROUP));
        assertEquals(1, db.rows("monster_collection_rewards").size());

        MonsterCollectionExploration loaded = relog.getExploration(REGION, SESSION, GROUP);
        assertEquals(started.getId(), loaded.getId());
        assertEquals(started.getPosition(), loaded.getPosition());
        assertEquals(started.getMonsterKey(), loaded.getMonsterKey());
        assertEquals(started.getValue(true), loaded.getValue(true));
        assertEquals(1, relog.getMonsterCollectionExplorations().size());

        relog.removeExploration(loaded);
        assertTrue(db.rows("monster_collection_explorations").isEmpty());
        assertTrue(reloaded(id).getMonsterCollectionExplorations().isEmpty());
    }

    @Test
    public void anotherSessionOfTheAccountCannotClaimWhatTheDatabaseHas() {
        MonsterCollection first = new MonsterCollection();
        first.setMobs(new HashSet<>(Set.of(MOB)));
        dao().saveOrUpdate(first);
        MonsterCollection second = reloaded(first.getId());
        second.getMobs();
        second.getMonsterCollectionRewards();

        assertTrue(first.claimReward(REGION, SESSION, GROUP));
        assertFalse(second.claimReward(REGION, SESSION, GROUP));
    }

    @Test
    public void claimsOfAnotherCollectionAreItsOwn() {
        MonsterCollection a = new MonsterCollection();
        a.setMobs(new HashSet<>(Set.of(MOB)));
        dao().saveOrUpdate(a);
        MonsterCollection b = new MonsterCollection();
        b.setMobs(new HashSet<>(Set.of(MOB)));
        dao().saveOrUpdate(b);

        assertTrue(a.claimReward(REGION, SESSION, GROUP));
        assertTrue(b.claimReward(REGION, SESSION, GROUP));
        assertEquals(2, db.rows("monster_collection_rewards").size());
        assertFalse(reloaded(b.getId()).claimReward(REGION, SESSION, GROUP));
    }

    @Test
    public void workBeforeTheFirstSaveIsWrittenByIt() {
        MonsterCollection mc = new MonsterCollection();
        mc.setMobs(new HashSet<>(Set.of(MOB)));
        assertTrue(mc.claimReward(REGION, SESSION, GROUP));
        mc.addExploration(exploration());
        assertTrue(db.rows("monster_collection_rewards").isEmpty());

        dao().saveOrUpdate(mc);

        MonsterCollection relog = reloaded(mc.getId());
        assertFalse(relog.claimReward(REGION, SESSION, GROUP));
        assertEquals(1, relog.getMonsterCollectionExplorations().size());
    }

    /**
     * The few statement shapes the collection's DAOs send, over in-memory tables: INSERT [IGNORE] with a column list,
     * UPDATE ... SET ... WHERE, DELETE ... WHERE and SELECT * ... WHERE, each WHERE a list of "col = ?" joined by AND.
     */
    private static final class Tables {
        private static final Map<String, List<String>> KEYS = Map.of(
                "monster_collection_rewards", List.of("collectionid", "region", "session", "groupid"));
        private static final Pattern INSERT = Pattern.compile("insert (ignore )?into (\\w+)\\s*\\(([^)]*)\\)");
        private static final Pattern UPDATE = Pattern.compile("update (\\w+) set (.*) where (.*)");
        private static final Pattern DELETE = Pattern.compile("delete from (\\w+) where (.*)");
        private static final Pattern SELECT = Pattern.compile("select \\* from (\\w+) \\w+ where (.*)");

        private final Map<String, List<Map<String, Object>>> tables = new HashMap<>();
        private long nextId = 1;

        List<Map<String, Object>> rows(String table) {
            return tables.computeIfAbsent(table, t -> new ArrayList<>());
        }

        DataSource dataSource() {
            return proxy(DataSource.class, (self, method, args) ->
                    method.getName().equals("getConnection") ? connection() : nothing(method));
        }

        private Connection connection() {
            return proxy(Connection.class, (self, method, args) -> switch (method.getName()) {
                case "prepareStatement" -> statement((String) args[0]);
                case "isValid" -> true;
                case "getTransactionIsolation" -> Connection.TRANSACTION_REPEATABLE_READ;
                default -> nothing(method);
            });
        }

        private PreparedStatement statement(String sql) {
            String query = sql.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
            TreeMap<Integer, Object> params = new TreeMap<>();
            long[] generated = {0};
            return proxy(PreparedStatement.class, (self, method, args) -> switch (method.getName()) {
                case "setObject", "setInt", "setLong", "setString", "setTimestamp" -> {
                    params.put((Integer) args[0], args[1]);
                    yield null;
                }
                case "executeUpdate" -> write(query, new ArrayList<>(params.values()), generated);
                case "executeQuery" -> resultSet(select(query, new ArrayList<>(params.values())));
                case "getGeneratedKeys" -> resultSet(generated[0] == 0 ? List.of() : List.of(Map.of("1", generated[0])));
                default -> nothing(method);
            });
        }

        private int write(String query, List<Object> params, long[] generated) throws SQLException {
            Matcher m;
            if ((m = INSERT.matcher(query)).find()) {
                List<Map<String, Object>> rows = rows(m.group(2));
                Map<String, Object> row = new LinkedHashMap<>();
                String[] columns = m.group(3).split(",");
                for (int i = 0; i < columns.length; i++) {
                    row.put(columns[i].trim(), params.get(i));
                }
                List<String> key = KEYS.get(m.group(2));
                if (key == null) {
                    Object id = row.get("id");
                    if (id == null || ((Number) id).longValue() == 0) {
                        generated[0] = nextId++;
                        row.put("id", generated[0]);
                    }
                } else if (rows.stream().anyMatch(r -> key.stream().allMatch(c -> r.get(c).equals(row.get(c))))) {
                    if (m.group(1) != null) {
                        return 0;
                    }
                    throw new SQLIntegrityConstraintViolationException("Duplicate entry for " + key);
                }
                rows.add(row);
                return 1;
            }
            if ((m = UPDATE.matcher(query)).find()) {
                List<String> sets = columns(m.group(2), ",");
                List<String> where = columns(m.group(3), " and ");
                int changed = 0;
                for (Map<String, Object> row : matching(m.group(1), where, params.subList(sets.size(), params.size()))) {
                    for (int i = 0; i < sets.size(); i++) {
                        row.put(sets.get(i), params.get(i));
                    }
                    changed++;
                }
                return changed;
            }
            if ((m = DELETE.matcher(query)).find()) {
                List<Map<String, Object>> gone = matching(m.group(1), columns(m.group(2), " and "), params);
                rows(m.group(1)).removeAll(gone);
                return gone.size();
            }
            throw new SQLException("Not modelled: " + query);
        }

        private List<Map<String, Object>> select(String query, List<Object> params) throws SQLException {
            Matcher m = SELECT.matcher(query);
            if (!m.find()) {
                throw new SQLException("Not modelled: " + query);
            }
            return matching(m.group(1), columns(m.group(2), " and "), params);
        }

        private List<Map<String, Object>> matching(String table, List<String> where, List<Object> params) {
            List<Map<String, Object>> found = new ArrayList<>();
            for (Map<String, Object> row : rows(table)) {
                boolean match = true;
                for (int i = 0; i < where.size(); i++) {
                    Object value = row.get(where.get(i));
                    match &= value != null && ((Number) value).longValue() == ((Number) params.get(i)).longValue();
                }
                if (match) {
                    found.add(row);
                }
            }
            return found;
        }

        private static List<String> columns(String clause, String separator) {
            List<String> names = new ArrayList<>();
            for (String part : clause.split(separator)) {
                names.add(part.split("=")[0].trim());
            }
            return names;
        }

        private static ResultSet resultSet(List<Map<String, Object>> rows) {
            Iterator<Map<String, Object>> remaining = new ArrayList<>(rows).iterator();
            List<Map<String, Object>> current = new ArrayList<>();
            current.add(Map.of());
            return proxy(ResultSet.class, (self, method, args) -> {
                if (method.getName().equals("next")) {
                    boolean more = remaining.hasNext();
                    if (more) {
                        current.set(0, remaining.next());
                    }
                    return more;
                }
                if (!method.getName().startsWith("get") || args == null || args.length != 1) {
                    return nothing(method);
                }
                String label = String.valueOf(args[0]).toLowerCase(Locale.ROOT);
                Object value = current.get(0).get(label.substring(label.indexOf('.') + 1));
                return switch (method.getName()) {
                    case "getInt" -> value == null ? 0 : ((Number) value).intValue();
                    case "getLong" -> value == null ? 0L : ((Number) value).longValue();
                    case "getString", "getTimestamp", "getObject" -> value;
                    default -> nothing(method);
                };
            });
        }

        private static Object nothing(Method method) {
            Class<?> type = method.getReturnType();
            if (type == boolean.class) {
                return false;
            }
            if (type == int.class) {
                return 0;
            }
            if (type == long.class) {
                return 0L;
            }
            return null;
        }

        private static <T> T proxy(Class<T> type, InvocationHandler handler) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
        }
    }
}
