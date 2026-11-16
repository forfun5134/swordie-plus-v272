package net.swordie.ms.connection.db;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.orm.dao.ItemDao;
import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

public class UnitOfWorkTest {

    /** A store that only keeps what a connection committed, running the statements a character save sends. */
    private static final class FakeDb {
        final List<String> committed = new ArrayList<>();
        List<String> pending = new ArrayList<>();
        int opened;
        int closed;
        int commits;
        int rollbacks;
        long nextKey = 100;
        Predicate<String> failing = sql -> false;

        Connection open() {
            opened++;
            pending = new ArrayList<>(committed);
            return (Connection) proxy(Connection.class, (p, m, a) -> switch (m.getName()) {
                case "prepareStatement" -> statement((String) a[0]);
                case "commit" -> {
                    commits++;
                    committed.clear();
                    committed.addAll(pending);
                    yield null;
                }
                case "rollback" -> {
                    rollbacks++;
                    pending = new ArrayList<>(committed);
                    yield null;
                }
                case "close" -> {
                    closed++;
                    yield null;
                }
                default -> defaultValue(m.getReturnType());
            });
        }

        private PreparedStatement statement(String sql) {
            List<Object> args = new ArrayList<>();
            List<List<Object>> batch = new ArrayList<>();
            List<Long> keys = new ArrayList<>();
            return (PreparedStatement) proxy(PreparedStatement.class, (p, m, a) -> switch (m.getName()) {
                case "setObject" -> {
                    args.add(a[1]);
                    yield null;
                }
                case "addBatch" -> {
                    batch.add(new ArrayList<>(args));
                    args.clear();
                    yield null;
                }
                case "executeUpdate" -> {
                    run(sql, args, keys);
                    yield 1;
                }
                case "executeBatch" -> {
                    for (var row : batch) {
                        run(sql, row, keys);
                    }
                    yield new int[batch.size()];
                }
                case "getGeneratedKeys" -> keysOf(keys);
                default -> defaultValue(m.getReturnType());
            });
        }

        private void run(String sql, List<Object> args, List<Long> keys) throws SQLException {
            if (failing.test(sql)) {
                throw new SQLException("forced failure: " + sql);
            }
            if (sql.startsWith("INSERT INTO skills")) {
                long id = nextKey++;
                keys.add(id);
                pending.add("skills:" + id + ":" + args.get(0));
            } else if (sql.startsWith("UPDATE skills")) {
                pending.removeIf(r -> r.startsWith("skills:" + args.get(1) + ":"));
                pending.add("skills:" + args.get(1) + ":" + args.get(0));
            } else if (sql.startsWith("INSERT INTO characters")) {
                long id = nextKey++;
                keys.add(id);
                pending.add("characters:" + id);
            } else if (sql.startsWith("DELETE FROM cooltimes")) {
                pending.removeIf(r -> r.startsWith("cooltimes:"));
            } else if (sql.startsWith("INSERT INTO cooltimes")) {
                pending.add("cooltimes:" + args.get(0));
            }
        }

        private ResultSet keysOf(List<Long> keys) {
            int[] at = {0};
            return (ResultSet) proxy(ResultSet.class, (p, m, a) -> switch (m.getName()) {
                case "next" -> at[0]++ < keys.size();
                case "getLong" -> keys.get(at[0] - 1);
                default -> defaultValue(m.getReturnType());
            });
        }
    }

    private static Object proxy(Class<?> type, InvocationHandler handler) {
        return Proxy.newProxyInstance(UnitOfWorkTest.class.getClassLoader(), new Class<?>[]{type}, handler);
    }

    private static Object defaultValue(Class<?> type) {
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

    private static final class Skill extends TrackedObject {
        long id;
        int level;

        Skill(int level) {
            this.level = level;
        }

        @Override
        public long getId() {
            return id;
        }

        @Override
        public void setId(long id) {
            this.id = id;
        }

        @Override
        public int getTransactionalHash() {
            return Objects.hash(level);
        }
    }

    private static final class Character {
        long id;
        final List<Skill> skills = new ArrayList<>();
        final List<Integer> cooltimes = new ArrayList<>();
    }

    private static void saveParts(Character chr) {
        var steps = new SaveSteps("character " + chr.id);
        boolean needsId = chr.id == 0;
        steps.required("row", () -> {
            long id = DatabaseManager.executeQuery("INSERT INTO characters(id) VALUES (?)", chr.id);
            if (needsId) {
                chr.id = id;
                UnitOfWork.onRollback(() -> chr.id = 0);
            }
        });
        steps.run("skills", () -> {
            var batch = new BatchQueryHolder<Skill>();
            for (var skill : chr.skills) {
                if (skill.isClean()) {
                    batch.addQueryInfo(QueryHolder.clean());
                    continue;
                }
                boolean insert = skill.id == 0;
                var holder = new QueryHolder<>(skill, insert);
                holder.setQuery(insert ? "INSERT INTO skills(level) VALUES (?)" : "UPDATE skills SET level = ? WHERE id = ?");
                holder.setArgs(insert ? new Object[]{skill.level} : new Object[]{skill.level, skill.id});
                batch.addQueryInfo(holder);
            }
            DatabaseManager.executeBatchQuery(batch);
        });
        steps.run("cooltimes", () -> {
            DatabaseManager.executeQuery("DELETE FROM cooltimes WHERE charid = ?", chr.id);
            for (int c : chr.cooltimes) {
                DatabaseManager.executeQuery("INSERT INTO cooltimes(skill) VALUES (?)", c);
            }
        });
        steps.finish();
    }

    private static Character newCharacter() {
        var chr = new Character();
        chr.skills.add(new Skill(1));
        chr.skills.add(new Skill(2));
        chr.cooltimes.add(7);
        return chr;
    }

    @Test
    public void saveAndLoadRoundTripUsesOneConnectionAndOneCommit() {
        var db = new FakeDb();
        var chr = newCharacter();

        UnitOfWork.run(db::open, () -> saveParts(chr));

        Assert.assertEquals(1, db.opened);
        Assert.assertEquals(1, db.closed);
        Assert.assertEquals(1, db.commits);
        Assert.assertEquals(0, db.rollbacks);
        Assert.assertNotEquals(0, chr.id);
        Assert.assertTrue(db.committed.contains("characters:" + chr.id));
        Assert.assertTrue(db.committed.contains("skills:" + chr.skills.get(0).id + ":1"));
        Assert.assertTrue(db.committed.contains("skills:" + chr.skills.get(1).id + ":2"));
        Assert.assertTrue(db.committed.contains("cooltimes:7"));
        Assert.assertTrue(chr.skills.get(0).isClean());
        Assert.assertTrue(chr.skills.get(1).isClean());
    }

    @Test
    public void unchangedRowIsSkippedOnTheNextSaveAndChangedRowIsWritten() {
        var db = new FakeDb();
        var chr = newCharacter();
        UnitOfWork.run(db::open, () -> saveParts(chr));
        long unchangedId = chr.skills.get(0).id;
        db.committed.replaceAll(r -> r.equals("skills:" + unchangedId + ":1") ? "skills:" + unchangedId + ":marker" : r);
        chr.skills.get(1).level = 9;

        UnitOfWork.run(db::open, () -> saveParts(chr));

        Assert.assertTrue(db.committed.contains("skills:" + chr.skills.get(1).id + ":9"));
        Assert.assertTrue(db.committed.contains("skills:" + unchangedId + ":marker"));
        Assert.assertTrue(chr.skills.get(1).isClean());
    }

    @Test
    public void failureInTheMiddlePartLeavesTheDatabaseAsItWas() {
        var db = new FakeDb();
        var chr = newCharacter();
        UnitOfWork.run(db::open, () -> saveParts(chr));
        var before = new ArrayList<>(db.committed);
        chr.skills.get(0).level = 5;
        var fresh = new Skill(3);
        chr.skills.add(fresh);
        chr.cooltimes.add(8);
        db.failing = sql -> sql.startsWith("INSERT INTO skills");

        Assert.assertThrows(DatabaseException.class, () -> UnitOfWork.run(db::open, () -> saveParts(chr)));

        Assert.assertEquals(before, db.committed);
        Assert.assertEquals(1, db.rollbacks);
        Assert.assertEquals(db.opened, db.closed);
        Assert.assertEquals(0, fresh.id);
        Assert.assertFalse(chr.skills.get(0).isClean());
        Assert.assertFalse(UnitOfWork.active());
    }

    @Test
    public void deleteThenReinsertIsUndoneWhenTheInsertFails() {
        var db = new FakeDb();
        var chr = newCharacter();
        UnitOfWork.run(db::open, () -> saveParts(chr));
        chr.cooltimes.clear();
        chr.cooltimes.add(8);
        db.failing = sql -> sql.startsWith("INSERT INTO cooltimes");

        Assert.assertThrows(DatabaseException.class, () -> UnitOfWork.run(db::open, () -> saveParts(chr)));

        Assert.assertTrue(db.committed.contains("cooltimes:7"));
        Assert.assertFalse(db.committed.contains("cooltimes:8"));
    }

    @Test
    public void newCharacterThatFailsGetsNoIdAndTheRetryWritesEverything() {
        var db = new FakeDb();
        var chr = newCharacter();
        db.failing = sql -> sql.startsWith("INSERT INTO skills");
        var logged = new ArrayList<SaveRetry.Entry>();
        int[] attempts = {0};

        boolean ok = SaveRetry.run("Logout", "Tester", () -> {
            if (attempts[0]++ == 1) {
                db.failing = sql -> false;
            }
            Assert.assertEquals(0, chr.id);
            UnitOfWork.run(db::open, () -> saveParts(chr));
        }, 0, (entry, e) -> logged.add(entry));

        Assert.assertTrue(ok);
        Assert.assertEquals(2, attempts[0]);
        Assert.assertEquals(1, logged.size());
        Assert.assertEquals(1, db.commits);
        Assert.assertTrue(db.committed.contains("characters:" + chr.id));
        Assert.assertTrue(db.committed.contains("skills:" + chr.skills.get(0).id + ":1"));
        Assert.assertTrue(chr.skills.get(0).isClean());
    }

    @Test
    public void afterCommitWaitsForTheCommitAndRollbackActionsOnlyRunOnRollback() {
        var db = new FakeDb();
        List<String> events = new ArrayList<>();

        UnitOfWork.run(db::open, () -> {
            UnitOfWork.afterCommit(() -> events.add("after"));
            UnitOfWork.onRollback(() -> events.add("undo"));
            events.add("body");
        });
        Assert.assertEquals(List.of("body", "after"), events);

        events.clear();
        Assert.assertThrows(IllegalStateException.class, () -> UnitOfWork.run(db::open, () -> {
            UnitOfWork.afterCommit(() -> events.add("after"));
            UnitOfWork.onRollback(() -> events.add("undo"));
            throw new IllegalStateException("boom");
        }));
        Assert.assertEquals(List.of("undo"), events);
    }

    @Test
    public void outsideAUnitMarksAreImmediate() {
        var skill = new Skill(4);
        skill.setLastSavedHash();
        Assert.assertTrue(skill.isClean() || skill.getId() == 0);
        Assert.assertEquals(skill.getTransactionalHash(), skill.getLastSavedHash());
        List<String> events = new ArrayList<>();
        UnitOfWork.afterCommit(() -> events.add("now"));
        UnitOfWork.onRollback(() -> events.add("never"));
        Assert.assertEquals(List.of("now"), events);
    }

    @Test
    public void aNestedUnitJoinsTheRunningOne() {
        var db = new FakeDb();
        UnitOfWork.run(db::open, () -> UnitOfWork.run(db::open, () -> Assert.assertTrue(UnitOfWork.active())));
        Assert.assertEquals(1, db.opened);
        Assert.assertEquals(1, db.commits);
    }

    @Test
    public void theSettingIsOffByDefault() {
        Assert.assertEquals(Boolean.FALSE, ServerFeatures.get(ServerFeatures.Feature.ATOMIC_CHAR_SAVE));
    }

    private static Item savedItem(long id) {
        var item = new Item();
        item.setId(id);
        item.setInit(false);
        return item;
    }

    @Test
    public void aConnectionThatCannotSwitchOffAutoCommitIsClosedAndNoUnitStaysBound() {
        var db = new FakeDb();
        int[] closed = {0};
        UnitOfWork.ConnectionSource source = () -> {
            db.open();
            return (Connection) proxy(Connection.class, (p, m, a) -> switch (m.getName()) {
                case "setAutoCommit" -> throw new SQLException("autocommit refused");
                case "close" -> {
                    closed[0]++;
                    yield null;
                }
                default -> defaultValue(m.getReturnType());
            });
        };
        boolean[] ran = {false};

        Assert.assertThrows(DatabaseException.class, () -> UnitOfWork.run(source, () -> ran[0] = true));

        Assert.assertEquals(1, db.opened);
        Assert.assertEquals(1, closed[0]);
        Assert.assertFalse(ran[0]);
        Assert.assertFalse(UnitOfWork.active());
    }

    @Test
    public void aFailedItemDeleteInsideAUnitRollsTheUnitBackAndReportsFailure() {
        var db = new FakeDb();
        var chr = newCharacter();
        db.failing = sql -> sql.startsWith("DELETE FROM items");
        List<String> events = new ArrayList<>();
        var items = List.of(savedItem(5));

        Assert.assertThrows(DatabaseException.class, () -> UnitOfWork.run(db::open, () -> {
            UnitOfWork.onRollback(() -> events.add("undo"));
            saveParts(chr);
            new ItemDao().delete(items);
        }));

        Assert.assertEquals(List.of("undo"), events);
        Assert.assertEquals(1, db.rollbacks);
        Assert.assertEquals(0, db.commits);
        Assert.assertTrue(db.committed.isEmpty());
        Assert.assertEquals(db.opened, db.closed);
        Assert.assertFalse(UnitOfWork.active());
    }
}
