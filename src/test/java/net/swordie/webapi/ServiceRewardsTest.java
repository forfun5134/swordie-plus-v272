package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import net.swordie.webapi.ServiceRewards.Grant;
import net.swordie.webapi.ServiceRewards.Payout;
import net.swordie.webapi.ServiceRewards.Request;
import org.junit.Assert;
import org.junit.Test;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A reward is stored under its key before it is paid: a retry pays nothing, a reused key with another body is 409. */
public class ServiceRewardsTest {

    private static final int CAP = 100_000;

    /** The table's unique key: the first grant under a key wins. */
    public static class MemoryLedger implements ServiceRewards.Ledger {
        public final Map<String, Grant> grants = new ConcurrentHashMap<>();

        @Override
        public Grant find(String key) {
            return grants.get(key);
        }

        @Override
        public Grant storeThenPay(Grant grant, Payout payout) {
            Grant earlier = grants.putIfAbsent(grant.key(), grant);
            if (earlier != null) {
                return earlier;
            }
            try {
                payout.inTransaction(null);
            } catch (Exception e) {
                grants.remove(grant.key());
                throw new IllegalStateException(e);
            }
            return null;
        }
    }

    public static final class CountingPayouts implements ServiceRewards.Payouts {
        public final List<Request> paid = new ArrayList<>();
        public final List<Request> committed = new ArrayList<>();

        @Override
        public Payout prepare(Request request) {
            return new Payout() {
                @Override
                public Integer worldId() {
                    return request.type() == ServiceRewards.Type.NX_CREDIT ? 0 : null;
                }

                @Override
                public void inTransaction(Connection connection) {
                    paid.add(request);
                }

                @Override
                public void afterCommit() {
                    committed.add(request);
                }

                @Override
                public boolean guarded() {
                    return false;
                }
            };
        }
    }

    private final MemoryLedger ledger = new MemoryLedger();
    private final CountingPayouts payouts = new CountingPayouts();
    private final ServiceRewards rewards = new ServiceRewards(ledger, payouts, CAP, () -> 1_700_000_000_000L);

    public static String body(String key, int accountId, String type, Object amount, String reason) {
        return "{\"idempotencyKey\":\"" + key + "\",\"accountId\":" + accountId + ",\"type\":\"" + type
                + "\",\"amount\":" + amount + ",\"reason\":\"" + reason + "\"}";
    }

    @Test
    public void firstCallPaysAndARepeatReturnsTheFirstResult() {
        Map<String, Object> first = rewards.give(rewards.parse(body("vote-1", 7, "nxCredit", 5000, "vote")));
        Map<String, Object> again = rewards.give(rewards.parse(body("vote-1", 7, "nxCredit", 5000, "vote")));
        Assert.assertEquals(false, first.get("duplicate"));
        Assert.assertEquals(true, again.get("duplicate"));
        Assert.assertEquals(7, again.get("accountId"));
        Assert.assertEquals("nxCredit", again.get("type"));
        Assert.assertEquals(5000, again.get("amount"));
        Assert.assertEquals(0, again.get("worldId"));
        Assert.assertEquals("2023-11-14T22:13:20Z", again.get("time"));
        Assert.assertEquals(first.get("time"), again.get("time"));
        Assert.assertEquals(1, payouts.paid.size());
        Assert.assertEquals(1, payouts.committed.size());
    }

    @Test
    public void aRepeatThatLosesTheRaceAtTheTableIsAlsoADuplicate() {
        Request request = rewards.parse(body("vote-2", 7, "maplePoints", 100, "vote"));
        ledger.grants.put("vote-2", new Grant("vote-2", 7, ServiceRewards.Type.MAPLE_POINTS, 100, "vote", null, 1L));
        ServiceRewards racing = new ServiceRewards(new MemoryLedger() {
            @Override
            public Grant find(String key) {
                return null;
            }

            @Override
            public Grant storeThenPay(Grant grant, Payout payout) {
                return ledger.grants.get(grant.key());
            }
        }, payouts, CAP, () -> 2L);
        Assert.assertEquals(true, racing.give(request).get("duplicate"));
        Assert.assertTrue(payouts.paid.isEmpty());
        Assert.assertTrue(payouts.committed.isEmpty());
    }

    @Test
    public void sameKeyWithAnotherBodyIsAConflict() {
        rewards.give(rewards.parse(body("vote-3", 7, "nxCredit", 5000, "vote")));
        for (String other : List.of(body("vote-3", 7, "nxCredit", 6000, "vote"),
                body("vote-3", 8, "nxCredit", 5000, "vote"),
                body("vote-3", 7, "maplePoints", 5000, "vote"),
                body("vote-3", 7, "nxCredit", 5000, "other site"))) {
            ClientErrorException e = Assert.assertThrows(ClientErrorException.class,
                    () -> rewards.give(rewards.parse(other)));
            Assert.assertEquals(409, e.getResponse().getStatus());
        }
        Assert.assertEquals(1, payouts.paid.size());
    }

    @Test
    public void amountIsCapped() {
        Assert.assertEquals(CAP, rewards.parse(body("k", 7, "nxCredit", CAP, "vote")).amount());
        for (Object amount : List.of(CAP + 1, 0, -5, 1.5, "\"100\"", 10_000_000_000L)) {
            BadRequestException e = Assert.assertThrows(BadRequestException.class,
                    () -> rewards.parse(body("k", 7, "nxCredit", amount, "vote")));
            Assert.assertEquals("amount must be a whole number from 1 to " + CAP + ".", e.getMessage());
        }
        Assert.assertTrue(payouts.paid.isEmpty());
    }

    @Test
    public void typeMustBeOneOfTheTwo() {
        for (String type : List.of("nx", "NXCREDIT", "mesos", "")) {
            BadRequestException e = Assert.assertThrows(BadRequestException.class,
                    () -> rewards.parse(body("k", 7, type, 10, "vote")));
            Assert.assertEquals("type must be maplePoints or nxCredit.", e.getMessage());
        }
    }

    @Test
    public void reasonAndKeyAreNeeded() {
        Assert.assertThrows(BadRequestException.class, () -> rewards.parse(body("k", 7, "nxCredit", 10, " ")));
        Assert.assertThrows(BadRequestException.class, () -> rewards.parse(body("", 7, "nxCredit", 10, "vote")));
        Assert.assertThrows(BadRequestException.class, () -> rewards.parse(body("   ", 7, "nxCredit", 10, "vote")));
        Assert.assertEquals("k", rewards.parse(body(" k ", 7, "nxCredit", 10, "vote")).key());
        Assert.assertThrows(BadRequestException.class,
                () -> rewards.parse(body("k".repeat(ServiceRewards.MAX_KEY_LENGTH + 1), 7, "nxCredit", 10, "vote")));
        Assert.assertEquals(ServiceRewards.MAX_KEY_LENGTH, rewards.parse(body("k".repeat(ServiceRewards.MAX_KEY_LENGTH),
                7, "nxCredit", 10, "vote")).key().length());
        Assert.assertThrows(BadRequestException.class,
                () -> rewards.parse("{\"accountId\":7,\"type\":\"nxCredit\",\"amount\":10,\"reason\":\"vote\"}"));
        Assert.assertThrows(BadRequestException.class, () -> rewards.parse("not json"));
        Assert.assertThrows(BadRequestException.class, () -> rewards.parse(body("k", 0, "nxCredit", 10, "vote")));
    }

    @Test
    public void worldIdOnlyCountsForNxCredit() {
        String nx = "{\"idempotencyKey\":\"k\",\"accountId\":7,\"type\":\"nxCredit\",\"amount\":10,\"reason\":\"v\","
                + "\"worldId\":45}";
        Assert.assertEquals(Integer.valueOf(45), rewards.parse(nx).worldId());
        Assert.assertNull(rewards.parse(nx.replace("nxCredit", "maplePoints")).worldId());
        Assert.assertThrows(BadRequestException.class, () -> rewards.parse(nx.replace("45", "-1")));
    }
}
