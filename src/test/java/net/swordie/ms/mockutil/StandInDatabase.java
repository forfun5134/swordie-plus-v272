package net.swordie.ms.mockutil;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.swordie.orm.connection.HikariCPDataSource;
import org.junit.rules.ExternalResource;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Puts the real pool, with autoCommit off as HikariCPDataSource.init does, over a stand-in database, so a case can show
 * that a write outlives its connection without a database. The stand-in keeps a written row only when it's committed,
 * as InnoDB does: a rollback drops it, and DDL commits on its own. It doesn't run SQL: reads get the rows given to
 * {@link #answer}, their columns named as the query's SELECT list names them (DatabaseManager.queryRows reads them by
 * label). Tables named to {@link #keepTables} are the exception: their simple statements are run (see there).
 */
public final class StandInDatabase extends ExternalResource {

    /** The rows written and committed, each as its parameters in order. */
    public final List<List<Object>> saved = Collections.synchronizedList(new ArrayList<>());
    /** What the database saw, for a failing case's message. Other threads (a save the level-up starts) write here too. */
    public final List<String> events = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, List<List<Object>>> answers = new LinkedHashMap<>();
    private final List<String> failing = new ArrayList<>();
    private final List<String> failingReads = new ArrayList<>();
    /** Kept tables' committed rows, by table, each row by lower-case column. */
    private final Map<String, List<Map<String, Object>>> tables = new LinkedHashMap<>();
    private HikariDataSource pool;

    /** A read whose SQL contains this text gets these rows; a read nothing matches gets none. */
    @SafeVarargs
    public final void answer(String sqlPart, List<Object>... rows) {
        answers.put(sqlPart, List.of(rows));
    }

    /** A write whose SQL contains this text fails, as a lost connection or a full disk would. */
    public void failOn(String sqlPart) {
        failing.add(sqlPart);
    }

    /** A read whose SQL contains this text fails, until {@link #recover()}. */
    public void failReadOn(String sqlPart) {
        failingReads.add(sqlPart);
    }

    /** Reads and writes stop failing. */
    public void recover() {
        failing.clear();
        failingReads.clear();
    }

    /**
     * Keeps these tables' rows as the database would: INSERT, UPDATE and DELETE change them (the affected-row count is
     * real, and an insert with id 0 gets the next id as its generated key), a rollback undoes the connection's changes,
     * and a SELECT * of one of them reads them back, each column labelled alias.column. WHERE takes "col = ?",
     * "col IS NULL" and "col IN (literal, ...)" joined by AND.
     */
    public void keepTables(String... names) {
        for (String name : names) {
            tables.put(name.toLowerCase(Locale.ROOT), new ArrayList<>());
        }
    }

    /** A kept table's committed rows. */
    public List<Map<String, Object>> rows(String table) {
        return tables.get(table.toLowerCase(Locale.ROOT));
    }

    private void failIfAsked(String sql) throws SQLException {
        for (String part : failing) {
            if (sql.contains(part)) {
                events.add("failed");
                throw new SQLException("stand-in failure: " + part);
            }
        }
    }

    @Override
    protected void before() throws Exception {
        HikariConfig config = new HikariConfig();
        config.setDataSource(dataSource());
        config.setAutoCommit(false);
        config.setMaximumPoolSize(2); // DojoRanking.settle reads on a second connection while it holds the first
        pool = new HikariDataSource(config);
        poolField().set(null, pool);
    }

    @Override
    protected void after() {
        try {
            poolField().set(null, null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        pool.close();
    }

    private static Field poolField() throws NoSuchFieldException {
        Field field = HikariCPDataSource.class.getDeclaredField("ds");
        field.setAccessible(true);
        return field;
    }

    private DataSource dataSource() {
        return proxy(DataSource.class, (self, method, args) ->
                method.getName().equals("getConnection") ? connection() : nothing(method));
    }

    private Connection connection() {
        List<List<Object>> uncommitted = new ArrayList<>();
        Working working = new Working();
        return proxy(Connection.class, (self, method, args) -> switch (method.getName()) {
            case "commit" -> {
                events.add("commit");
                commit(uncommitted);
                working.commit();
                yield null;
            }
            case "rollback" -> {
                events.add("rollback");
                uncommitted.clear();
                working.copy = null;
                yield null;
            }
            case "createStatement" -> ddlStatement(uncommitted);
            case "prepareStatement" -> preparedStatement((String) args[0], uncommitted, working);
            case "isValid" -> true;
            case "getTransactionIsolation" -> Connection.TRANSACTION_REPEATABLE_READ;
            default -> nothing(method);
        });
    }

    private void commit(List<List<Object>> uncommitted) {
        saved.addAll(uncommitted);
        uncommitted.clear();
    }

    private Statement ddlStatement(List<List<Object>> uncommitted) {
        return proxy(Statement.class, (self, method, args) -> {
            if (method.getName().equals("executeQuery")) {
                return resultSet(answerTo((String) args[0]), labelsOf((String) args[0]));
            }
            if (method.getName().equals("execute")) {
                events.add("ddl");
                commit(uncommitted);
                return false;
            }
            return nothing(method);
        });
    }

    private PreparedStatement preparedStatement(String sql, List<List<Object>> uncommitted, Working working) {
        String verb = sql.trim().split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        TreeMap<Integer, Object> params = new TreeMap<>();
        List<List<Object>> batch = new ArrayList<>();
        List<List<Object>> keys = new ArrayList<>();
        String table = keptTable(sql);
        return proxy(PreparedStatement.class, (self, method, args) -> switch (method.getName()) {
            case "setString", "setInt", "setObject" -> {
                params.put((Integer) args[0], args[1]);
                yield null;
            }
            case "executeQuery" -> {
                for (String part : failingReads) {
                    if (sql.contains(part)) {
                        events.add("failed read");
                        throw new SQLException("stand-in read failure: " + part);
                    }
                }
                List<List<Object>> answer = answerTo(sql);
                if (answer.isEmpty() && table != null && verb.equals("select")) {
                    yield select(working.read(table), sql, new ArrayList<>(params.values()));
                }
                yield resultSet(answer, labelsOf(sql));
            }
            // JDBC returns a ResultSet even when no generated key is available; only a kept table's insert with id 0
            // has one here
            case "getGeneratedKeys" -> resultSet(new ArrayList<>(keys), List.of("id"));
            case "executeUpdate" -> {
                failIfAsked(sql);
                events.add(verb);
                List<Object> values = new ArrayList<>(params.values());
                uncommitted.add(values);
                keys.clear();
                yield table == null ? 1 : write(working.edit(table), sql, values, keys);
            }
            case "addBatch" -> {
                batch.add(new ArrayList<>(params.values()));
                yield null;
            }
            case "executeBatch" -> {
                failIfAsked(sql);
                events.add(verb + " batch");
                int[] counts = new int[batch.size()];
                keys.clear();
                if (table != null) {
                    for (int i = 0; i < batch.size(); i++) {
                        counts[i] = write(working.edit(table), sql, batch.get(i), keys);
                    }
                }
                uncommitted.addAll(batch);
                batch.clear();
                yield counts;
            }
            default -> nothing(method);
        });
    }

    private List<List<Object>> answerTo(String sql) {
        for (Map.Entry<String, List<List<Object>>> answer : answers.entrySet()) {
            if (sql.contains(answer.getKey())) {
                return answer.getValue();
            }
        }
        return List.of();
    }

    /** One connection's view of the kept tables: its own copy once it writes, the committed rows until then. */
    private final class Working {
        Map<String, List<Map<String, Object>>> copy;

        List<Map<String, Object>> read(String table) {
            return copy != null ? copy.get(table) : tables.get(table);
        }

        List<Map<String, Object>> edit(String table) {
            if (copy == null) {
                copy = new LinkedHashMap<>();
                tables.forEach((name, rows) -> {
                    List<Map<String, Object>> copied = new ArrayList<>();
                    rows.forEach(row -> copied.add(new LinkedHashMap<>(row)));
                    copy.put(name, copied);
                });
            }
            return copy.get(table);
        }

        void commit() {
            if (copy != null) {
                copy.forEach((name, rows) -> {
                    tables.get(name).clear();
                    tables.get(name).addAll(rows);
                });
                copy = null;
            }
        }
    }

    private static final Pattern TABLE = Pattern.compile(
            "(?is)^\\s*(?:insert\\s+(?:ignore\\s+)?into|update|delete\\s+from|select\\s+\\*\\s+from)\\s+`?(\\w+)`?");
    private static final Pattern INSERT = Pattern.compile(
            "(?is)^\\s*insert\\s+(?:ignore\\s+)?into\\s+`?\\w+`?\\s*\\((.*?)\\)\\s*values");
    private static final Pattern UPDATE = Pattern.compile("(?is)^\\s*update\\s+`?\\w+`?\\s+set\\s+(.*?)\\s+where\\s+(.*)$");
    private static final Pattern DELETE = Pattern.compile(
            "(?is)^\\s*delete\\s+from\\s+`?\\w+`?(?:\\s+(?!where\\b)\\w+)?\\s+where\\s+(.*)$");
    private static final Pattern SELECT = Pattern.compile(
            "(?is)^\\s*select\\s+\\*\\s+from\\s+`?\\w+`?\\s+(?!where\\b)\\w+\\s+where\\s+(.*)$");
    private static final Pattern EQUALS = Pattern.compile("(?is)^(?:\\w+\\.)?`?(\\w+)`?\\s*=\\s*\\?$");
    private static final Pattern IS_NULL = Pattern.compile("(?is)^(?:\\w+\\.)?`?(\\w+)`?\\s+is\\s+null$");
    private static final Pattern IN = Pattern.compile("(?is)^(?:\\w+\\.)?`?(\\w+)`?\\s+in\\s*\\((.*)\\)$");

    private String keptTable(String sql) {
        Matcher m = TABLE.matcher(sql);
        if (!m.find()) {
            return null;
        }
        String name = m.group(1).toLowerCase(Locale.ROOT);
        return tables.containsKey(name) ? name : null;
    }

    /** Runs a write on a kept table's rows. @return the rows it affected */
    private static int write(List<Map<String, Object>> rows, String sql, List<Object> values, List<List<Object>> keys) {
        Matcher m;
        if ((m = INSERT.matcher(sql)).find()) {
            String[] columns = m.group(1).split(",");
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 0; i < columns.length; i++) {
                row.put(column(columns[i]), values.get(i));
            }
            Object id = row.get("id");
            if (id == null || ((Number) id).longValue() == 0) {
                long next = 1;
                for (Map<String, Object> other : rows) {
                    next = Math.max(next, ((Number) other.get("id")).longValue() + 1);
                }
                row.put("id", next);
                keys.add(List.of(next));
            }
            rows.add(row);
            return 1;
        }
        if ((m = UPDATE.matcher(sql)).find()) {
            String[] sets = m.group(1).split(",");
            List<Object> whereValues = values.subList(sets.length, values.size());
            int affected = 0;
            for (Map<String, Object> row : rows) {
                if (matches(row, m.group(2), whereValues)) {
                    for (int i = 0; i < sets.length; i++) {
                        row.put(column(sets[i].split("=")[0]), values.get(i));
                    }
                    affected++;
                }
            }
            return affected;
        }
        if ((m = DELETE.matcher(sql)).find()) {
            String where = m.group(1);
            int before = rows.size();
            rows.removeIf(row -> matches(row, where, values));
            return before - rows.size();
        }
        throw new IllegalStateException("the stand-in can't run this on a kept table: " + sql);
    }

    private ResultSet select(List<Map<String, Object>> rows, String sql, List<Object> values) {
        Matcher m = SELECT.matcher(sql);
        if (!m.find()) {
            throw new IllegalStateException("the stand-in can't read this from a kept table: " + sql);
        }
        List<Map<String, Object>> found = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (matches(row, m.group(1), values)) {
                found.add(new LinkedHashMap<>(row));
            }
        }
        return rowsResultSet(found);
    }

    private static boolean matches(Map<String, Object> row, String where, List<Object> values) {
        int next = 0;
        for (String term : where.trim().split("(?i)\\s+and\\s+")) {
            String t = term.trim();
            Matcher m;
            if ((m = EQUALS.matcher(t)).find()) {
                if (!same(row.get(column(m.group(1))), values.get(next++))) {
                    return false;
                }
            } else if ((m = IS_NULL.matcher(t)).find()) {
                if (row.get(column(m.group(1))) != null) {
                    return false;
                }
            } else if ((m = IN.matcher(t)).find()) {
                Object value = row.get(column(m.group(1)));
                boolean any = false;
                for (String literal : m.group(2).split(",")) {
                    any |= same(value, Long.parseLong(literal.trim()));
                }
                if (!any) {
                    return false;
                }
            } else {
                throw new IllegalStateException("the stand-in can't match: " + t);
            }
        }
        return true;
    }

    private static boolean same(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) {
            return x.longValue() == y.longValue();
        }
        return a == null ? b == null : a.equals(b);
    }

    private static String column(String name) {
        return name.trim().replace("`", "").toLowerCase(Locale.ROOT);
    }

    /** A kept table's rows, read by label (alias.column, any case) as the DAOs read them; a missing column is NULL. */
    private ResultSet rowsResultSet(List<Map<String, Object>> rows) {
        Iterator<Map<String, Object>> remaining = rows.iterator();
        List<Map<String, Object>> current = new ArrayList<>(List.of(Map.of()));
        Object[] last = {null};
        return proxy(ResultSet.class, (self, method, args) -> {
            String name = method.getName();
            if (name.equals("next")) {
                boolean more = remaining.hasNext();
                if (more) {
                    current.set(0, remaining.next());
                }
                return more;
            }
            if (name.equals("wasNull")) {
                return last[0] == null;
            }
            if (!name.startsWith("get") || args == null || !(args[0] instanceof String label)) {
                return nothing(method);
            }
            Object v = current.get(0).get(column(label.substring(label.lastIndexOf('.') + 1)));
            last[0] = v;
            return switch (name) {
                case "getObject" -> v;
                case "getString" -> v == null ? null : v.toString();
                case "getTimestamp" -> v instanceof Timestamp ts ? ts : null;
                case "getBoolean" -> v instanceof Boolean b ? b : v instanceof Number n && n.longValue() != 0;
                case "getLong" -> v == null ? 0L : ((Number) v).longValue();
                case "getInt" -> v == null ? 0 : ((Number) v).intValue();
                case "getShort" -> v == null ? (short) 0 : ((Number) v).shortValue();
                case "getByte" -> v == null ? (byte) 0 : ((Number) v).byteValue();
                case "getDouble" -> v == null ? 0d : ((Number) v).doubleValue();
                case "getFloat" -> v == null ? 0f : ((Number) v).floatValue();
                default -> nothing(method);
            };
        });
    }

    /** The column labels of a SELECT list: each item's AS name, else its last name part. */
    static List<String> labelsOf(String sql) {
        String lower = sql.toLowerCase(Locale.ROOT);
        int select = lower.indexOf("select ");
        int from = lower.indexOf(" from ");
        if (select < 0 || from < select) {
            return List.of();
        }
        List<String> labels = new ArrayList<>();
        int depth = 0;
        StringBuilder item = new StringBuilder();
        for (char c : sql.substring(select + "select ".length(), from).toCharArray()) {
            depth += c == '(' ? 1 : c == ')' ? -1 : 0;
            if (c == ',' && depth == 0) {
                labels.add(label(item.toString()));
                item.setLength(0);
            } else {
                item.append(c);
            }
        }
        labels.add(label(item.toString()));
        return labels;
    }

    private static String label(String item) {
        String trimmed = item.trim();
        int as = trimmed.toLowerCase(Locale.ROOT).lastIndexOf(" as ");
        String name = as >= 0 ? trimmed.substring(as + 4).trim() : trimmed.substring(trimmed.lastIndexOf('.') + 1);
        return name.replace("`", "");
    }

    private ResultSet resultSet(List<List<Object>> rows, List<String> labels) {
        Iterator<List<Object>> remaining = rows.iterator();
        List<List<Object>> current = new ArrayList<>(List.of(List.of()));
        ResultSetMetaData meta = proxy(ResultSetMetaData.class, (self, method, args) -> switch (method.getName()) {
            case "getColumnCount" -> labels.size();
            case "getColumnLabel", "getColumnName" -> labels.get((Integer) args[0] - 1);
            default -> nothing(method);
        });
        return proxy(ResultSet.class, (self, method, args) -> switch (method.getName()) {
            case "next" -> {
                boolean more = remaining.hasNext();
                if (more) {
                    current.set(0, remaining.next());
                }
                yield more;
            }
            case "getMetaData" -> meta;
            case "getObject" -> args[0] instanceof Integer i ? current.get(0).get(i - 1)
                    : current.get(0).get(labels.indexOf((String) args[0]));
            case "getInt", "getString" -> current.get(0).get((Integer) args[0] - 1);
            case "getLong" -> ((Number)current.get(0).get((Integer)args[0] - 1)).longValue();
            default -> nothing(method);
        });
    }

    /** What a method does when it doesn't matter here: void, or its type's empty value. */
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
