package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

public final class ServiceRewards {

    private static final Logger log = LogManager.getLogger();
    public static final int MAX_KEY_LENGTH = 128;
    public static final int MAX_REASON_LENGTH = 255;
    public static final String TABLE = "service_rewards";

    public enum Type {
        MAPLE_POINTS("maplePoints"),
        NX_CREDIT("nxCredit");

        private final String json;

        Type(String json) {
            this.json = json;
        }

        public String json() {
            return json;
        }

        static Type fromJson(String value) {
            for (Type type : values()) {
                if (type.json.equals(value)) {
                    return type;
                }
            }
            return null;
        }
    }

    public record Request(String key, int accountId, Type type, int amount, String reason, Integer worldId) {
        boolean sameAs(Grant grant) {
            return key.equals(grant.key()) && accountId == grant.accountId() && type == grant.type() && amount == grant.amount()
                    && reason.equals(grant.reason()) && (worldId == null || worldId.equals(grant.worldId()));
        }
    }

    public record Grant(String key, int accountId, Type type, int amount, String reason, Integer worldId, long time) {
        Map<String, Object> toJson(boolean duplicate) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("duplicate", duplicate);
            res.put("idempotencyKey", key);
            res.put("accountId", accountId);
            res.put("type", type.json());
            res.put("amount", amount);
            res.put("worldId", worldId);
            res.put("reason", reason);
            res.put("time", Instant.ofEpochMilli(time).toString());
            return res;
        }
    }

    public interface Ledger {
        Grant find(String key);

        Grant storeThenPay(Grant grant, Payout payout);
    }

    public interface Payout {
        Integer worldId();

        void inTransaction(Connection connection) throws SQLException;

        void afterCommit();

        boolean guarded();
    }

    public interface Payouts {
        Payout prepare(Request request);
    }

    private final Ledger ledger;
    private final Payouts payouts;
    private final int maxAmount;
    private final LongSupplier clock;

    public ServiceRewards(Ledger ledger, Payouts payouts, int maxAmount, LongSupplier clock) {
        this.ledger = ledger;
        this.payouts = payouts;
        this.maxAmount = maxAmount;
        this.clock = clock;
    }

    public static ServiceRewards live() {
        return new ServiceRewards(new DbLedger(), new LivePayouts(), ServerConstants.WEB_REWARD_MAX_AMOUNT,
                System::currentTimeMillis);
    }

    public Request parse(String body) {
        JSONObject json;
        try {
            json = new JSONObject(body == null ? "" : body);
        } catch (JSONException e) {
            throw new BadRequestException("The body must be a JSON object.");
        }
        Long accountId = wholeNumber(json.opt("accountId"));
        if (accountId == null || accountId <= 0 || accountId > Integer.MAX_VALUE) {
            throw new BadRequestException("accountId must be a login's id.");
        }
        Type type = json.opt("type") instanceof String s ? Type.fromJson(s) : null;
        if (type == null) {
            throw new BadRequestException("type must be maplePoints or nxCredit.");
        }
        Long amount = wholeNumber(json.opt("amount"));
        if (amount == null || amount <= 0 || amount > maxAmount) {
            throw new BadRequestException("amount must be a whole number from 1 to " + maxAmount + ".");
        }
        String reason = json.opt("reason") instanceof String s ? s.trim() : "";
        if (reason.isEmpty() || reason.length() > MAX_REASON_LENGTH) {
            throw new BadRequestException("reason is needed, up to " + MAX_REASON_LENGTH + " characters.");
        }
        String key = json.opt("idempotencyKey") instanceof String s ? s.trim() : "";
        if (key.isEmpty() || key.length() > MAX_KEY_LENGTH) {
            throw new BadRequestException("idempotencyKey is needed, up to " + MAX_KEY_LENGTH + " characters.");
        }
        Integer worldId = null;
        if (type == Type.NX_CREDIT && json.has("worldId") && !json.isNull("worldId")) {
            Long world = wholeNumber(json.opt("worldId"));
            if (world == null || world < 0 || world > Integer.MAX_VALUE) {
                throw new BadRequestException("worldId must be a world's number.");
            }
            worldId = world.intValue();
        }
        return new Request(key, accountId.intValue(), type, amount.intValue(), reason, worldId);
    }

    private static Long wholeNumber(Object value) {
        return value instanceof Integer || value instanceof Long ? ((Number) value).longValue() : null;
    }

    public Map<String, Object> give(Request request) {
        Grant earlier = ledger.find(request.key());
        if (earlier != null) {
            return repeat(request, earlier);
        }
        Payout payout = payouts.prepare(request);
        Grant grant = new Grant(request.key(), request.accountId(), request.type(), request.amount(),
                request.reason(), payout.worldId(), clock.getAsLong());
        Grant stored;
        boolean held = CharacterMutation.lock(payout.guarded());
        try {
            stored = ledger.storeThenPay(grant, payout);
            if (stored == null) {
                payout.afterCommit();
            }
        } finally {
            CharacterMutation.unlock(held);
        }
        if (stored != null) {
            return repeat(request, stored);
        }
        log.info(String.format("[ServiceReward] account %d got %,d %s%s for \"%s\" (key %s)", grant.accountId(),
                grant.amount(), grant.type().json(), grant.worldId() == null ? "" : " in world " + grant.worldId(),
                printable(grant.reason()), printable(grant.key())));
        return grant.toJson(false);
    }

    private static Map<String, Object> repeat(Request request, Grant earlier) {
        if (!request.sameAs(earlier)) {
            throw new ClientErrorException("That idempotencyKey was already used for a different reward.",
                    Response.Status.CONFLICT);
        }
        log.info(String.format("[ServiceReward] repeat of key %s for account %d, nothing paid", printable(earlier.key()),
                earlier.accountId()));
        return earlier.toJson(true);
    }

    private static String printable(String text) {
        return text.replaceAll("\\p{Cntrl}", " ");
    }

    static final class DbLedger implements Ledger {

        @Override
        public Grant find(String key) {
            var rows = DatabaseManager.queryRows("SELECT idempotency_key AS k, account_id AS accountId, type, amount, "
                    + "reason, world_id AS worldId, created_at AS time FROM " + TABLE + " WHERE idempotency_key = ?",
                    key);
            if (rows.isEmpty()) {
                return null;
            }
            var row = rows.get(0);
            return new Grant(String.valueOf(row.get("k")), ((Number) row.get("accountId")).intValue(),
                    Type.fromJson(String.valueOf(row.get("type"))), ((Number) row.get("amount")).intValue(),
                    String.valueOf(row.get("reason")),
                    row.get("worldId") instanceof Number n ? n.intValue() : null,
                    ((Number) row.get("time")).longValue());
        }

        @Override
        public Grant storeThenPay(Grant grant, Payout payout) {
            try (Connection c = HikariCPDataSource.getConnection()) {
                c.setAutoCommit(false);
                try {
                    EconomicTransaction.update(c, "INSERT INTO " + TABLE + " (idempotency_key, account_id, type, "
                            + "amount, reason, world_id, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)", grant.key(),
                            grant.accountId(), grant.type().json(), grant.amount(), grant.reason(), grant.worldId(),
                            grant.time());
                } catch (SQLIntegrityConstraintViolationException e) {
                    c.rollback();
                    Grant earlier = find(grant.key());
                    if (earlier == null) {
                        throw new IllegalStateException("Service reward key taken but not readable", e);
                    }
                    return earlier;
                }
                try {
                    payout.inTransaction(c);
                    c.commit();
                    return null;
                } catch (SQLException | RuntimeException e) {
                    c.rollback();
                    throw e;
                }
            } catch (SQLException e) {
                throw new IllegalStateException("Could not store or pay the service reward for account "
                        + grant.accountId(), e);
            }
        }
    }

    static final class LivePayouts implements Payouts {

        @Override
        public Payout prepare(Request request) {
            Balances.Kind kind = request.type() == Type.MAPLE_POINTS ? Balances.Kind.MAPLE_POINTS
                    : Balances.Kind.NX_CREDIT;
            return Balances.change(Balances.target(request.accountId(), kind, request.worldId()), Balances.Mode.ADD,
                    request.amount(), Balances.Overflow.REFUSE);
        }
    }
}
