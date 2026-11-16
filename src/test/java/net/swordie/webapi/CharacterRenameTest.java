package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.core.Response;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.IntPredicate;

public class CharacterRenameTest {

    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long NOW = 1_700_000_000_000L;

    static final class MemoryStore implements CharacterRename.Store {
        final Map<Integer, CharacterRename.Target> chars = new HashMap<>();
        final Map<Integer, Integer> maplePoints = new HashMap<>();
        final List<String> renames = new ArrayList<>();

        @Override
        public CharacterRename.Target find(int charId) {
            return chars.get(charId);
        }

        @Override
        public boolean nameTaken(String name, int exceptCharId) {
            return chars.values().stream().anyMatch(c -> c.id() != exceptCharId && c.name().equalsIgnoreCase(name));
        }

        @Override
        public synchronized void rename(CharacterRename.Target chr, String name, long now, int cost,
                                        long renamedBefore, BooleanSupplier online) {
            Long last = chars.get(chr.id()).lastRename();
            if (last != null && last > renamedBefore) {
                throw new ClientErrorException(CharacterRename.RECENT, Response.Status.CONFLICT);
            }
            int points = maplePoints.getOrDefault(chr.userId(), 0);
            if (points < cost) {
                throw new ClientErrorException("Not enough Maple Points", Response.Status.CONFLICT);
            }
            if (online.getAsBoolean()) {
                throw new ClientErrorException("online", Response.Status.CONFLICT);
            }
            maplePoints.put(chr.userId(), points - cost);
            chars.put(chr.id(), new CharacterRename.Target(chr.id(), chr.userId(), name, now));
            renames.add(name);
        }
    }

    private final MemoryStore store = new MemoryStore();
    private final Set<Integer> online = ConcurrentHashMap.newKeySet();
    private IntPredicate onlineCheck = online::contains;

    private CharacterRename rename(int cooldownDays, int cost) {
        return new CharacterRename(store,
                new CharacterRename.Rules(cooldownDays, cost, n -> n.equalsIgnoreCase("Blocked")),
                () -> NOW, userId -> onlineCheck.test(userId));
    }

    private CharacterRename.Target add(int id, int userId, String name, Long lastRename) {
        CharacterRename.Target chr = new CharacterRename.Target(id, userId, name, lastRename);
        store.chars.put(id, chr);
        return chr;
    }

    private static int status(Runnable call) {
        ClientErrorException e = Assert.assertThrows(ClientErrorException.class, call::run);
        return e.getResponse().getStatus();
    }

    @Test
    public void renamesUnderTheGameNameRules() {
        CharacterRename.Target chr = add(1, 7, "OldName", null);
        Map<String, Object> res = rename(30, 0).rename(chr, " NewName1 ");
        Assert.assertEquals("NewName1", res.get("name"));
        Assert.assertEquals("OldName", res.get("oldName"));
        Assert.assertEquals("NewName1", store.chars.get(1).name());
        Assert.assertEquals(Long.valueOf(NOW), store.chars.get(1).lastRename());
    }

    @Test
    public void badNamesAreRefused() {
        CharacterRename.Target chr = add(1, 7, "OldName", null);
        for (Object name : new Object[]{"abc", "a".repeat(14), "has space", "dash-name", "", null, 42, "blocked",
                "OldName"}) {
            Assert.assertThrows(String.valueOf(name), BadRequestException.class,
                    () -> rename(30, 0).rename(chr, name));
        }
        Assert.assertTrue(store.renames.isEmpty());
    }

    @Test
    public void takenNamesAreRefusedWhateverTheCase() {
        add(2, 8, "Taken", null);
        CharacterRename.Target chr = add(1, 7, "OldName", null);
        Assert.assertEquals(409, status(() -> rename(30, 0).rename(chr, "tAKEN")));
        Assert.assertTrue(store.renames.isEmpty());
        Assert.assertEquals("OLDNAME", rename(30, 0).rename(chr, "OLDNAME").get("name"));
    }

    @Test
    public void theCooldownCountsFromTheLastRename() {
        CharacterRename.Target recent = add(1, 7, "OldName", NOW - 29 * DAY);
        Assert.assertEquals(409, status(() -> rename(30, 0).rename(recent, "NewName")));
        CharacterRename.Target due = add(2, 7, "Second", NOW - 30 * DAY);
        Assert.assertEquals("NewName", rename(30, 0).rename(due, "NewName").get("name"));
        CharacterRename.Target off = add(3, 7, "Third", NOW - 1);
        Assert.assertEquals("Fresh1", rename(0, 0).rename(off, "Fresh1").get("name"));
    }

    @Test
    public void theCostIsChargedOnlyWhenTheRenameHappens() {
        store.maplePoints.put(7, 250);
        add(2, 8, "Taken", null);
        CharacterRename.Target chr = add(1, 7, "OldName", null);
        Assert.assertEquals(409, status(() -> rename(30, 100).rename(chr, "Taken")));
        Assert.assertThrows(BadRequestException.class, () -> rename(30, 100).rename(chr, "x"));
        Assert.assertEquals(Integer.valueOf(250), store.maplePoints.get(7));
        Map<String, Object> res = rename(30, 100).rename(chr, "NewName");
        Assert.assertEquals(100, res.get("maplePointsCharged"));
        Assert.assertEquals(Integer.valueOf(150), store.maplePoints.get(7));
        CharacterRename.Target poor = add(3, 9, "PoorOne", null);
        Assert.assertEquals(409, status(() -> rename(30, 100).rename(poor, "Richer")));
        Assert.assertEquals("PoorOne", store.chars.get(3).name());
        Assert.assertNull(store.maplePoints.get(9));
        Assert.assertEquals(List.of("NewName"), store.renames);
    }

    @Test
    public void twoRenamesAtOnceGiveOneRenameAndOneCharge() throws Exception {
        store.maplePoints.put(7, 1000);
        CharacterRename.Target chr = add(1, 7, "OldName", null);
        CharacterRename renamer = rename(30, 100);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (String name : List.of("FirstName", "OtherName")) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        renamer.rename(chr, name);
                        return 200;
                    } catch (ClientErrorException e) {
                        return e.getResponse().getStatus();
                    }
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> f : results) {
                statuses.add(f.get(10, TimeUnit.SECONDS));
            }
            statuses.sort(Integer::compare);
            Assert.assertEquals(List.of(200, 409), statuses);
        } finally {
            pool.shutdownNow();
        }
        Assert.assertEquals(1, store.renames.size());
        Assert.assertEquals(Integer.valueOf(900), store.maplePoints.get(7));
    }

    @Test
    public void aLoginBeforeTheCommitStopsTheRenameAndTheCharge() {
        store.maplePoints.put(7, 1000);
        CharacterRename.Target chr = add(1, 7, "OldName", null);
        online.add(7);
        Assert.assertEquals(409, status(() -> rename(30, 100).rename(chr, "NewName")));
        online.clear();
        int[] checks = {0};
        onlineCheck = userId -> ++checks[0] > 1;
        Assert.assertEquals(409, status(() -> rename(30, 100).rename(chr, "NewName")));
        Assert.assertEquals(2, checks[0]);
        Assert.assertTrue(store.renames.isEmpty());
        Assert.assertEquals("OldName", store.chars.get(1).name());
        Assert.assertEquals(Integer.valueOf(1000), store.maplePoints.get(7));
    }
}
