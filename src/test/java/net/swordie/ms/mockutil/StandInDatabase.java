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
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Puts the real pool, with autoCommit off as HikariCPDataSource.init does, over a stand-in database, so a case can show
 * that a write outlives its connection without a database. The stand-in keeps a written row only when it's committed,
 * as InnoDB does: a rollback drops it, and DDL commits on its own. It doesn't run SQL: reads get the rows given to
 * {@link #answer}, their columns named as the query's SELECT list names them (DatabaseManager.queryRows reads them by
 * label).
 */
public final class StandInDatabase extends ExternalResource {

    /** The rows written and committed, each as its parameters in order. */
    public final List<List<Object>> saved = new ArrayList<>();
    /** What the database saw, for a failing case's message. */
    public final List<String> events = new ArrayList<>();
    private final Map<String, List<List<Object>>> answers = new LinkedHashMap<>();
    private HikariDataSource pool;

    /** A read whose SQL contains this text gets these rows; a read nothing matches gets none. */
    @SafeVarargs
    public final void answer(String sqlPart, List<Object>... rows) {
        answers.put(sqlPart, List.of(rows));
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
        return proxy(Connection.class, (self, method, args) -> switch (method.getName()) {
            case "commit" -> {
                events.add("commit");
                commit(uncommitted);
                yield null;
            }
            case "rollback" -> {
                events.add("rollback");
                uncommitted.clear();
                yield null;
            }
            case "createStatement" -> ddlStatement(uncommitted);
            case "prepareStatement" -> preparedStatement((String) args[0], uncommitted);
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

    private PreparedStatement preparedStatement(String sql, List<List<Object>> uncommitted) {
        String verb = sql.split(" ", 2)[0].toLowerCase(Locale.ROOT);
        TreeMap<Integer, Object> params = new TreeMap<>();
        List<List<Object>> batch = new ArrayList<>();
        return proxy(PreparedStatement.class, (self, method, args) -> switch (method.getName()) {
            case "setString", "setInt", "setObject" -> {
                params.put((Integer) args[0], args[1]);
                yield null;
            }
            case "executeQuery" -> resultSet(answerTo(sql), labelsOf(sql));
            // JDBC returns a ResultSet even when no generated key is available.
            // This fixture does not model database-generated identities.
            case "getGeneratedKeys" -> resultSet(List.of(), List.of());
            case "executeUpdate" -> {
                events.add(verb);
                uncommitted.add(new ArrayList<>(params.values()));
                yield 1;
            }
            case "addBatch" -> {
                batch.add(new ArrayList<>(params.values()));
                yield null;
            }
            case "executeBatch" -> {
                events.add(verb + " batch");
                int[] counts = new int[batch.size()];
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
