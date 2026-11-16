package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.world.World;
import net.swordie.orm.connection.HikariCPDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Balances {

    public static final String TOO_MUCH = "That balance can't take that much more.";
    public static final String BELOW_ZERO = "That would take the balance below 0.";

    public enum Kind {
        MAPLE_POINTS("maplePoints"),
        NX_CREDIT("nxCredit"),
        NX_PREPAID("nxPrepaid");

        private final String json;

        Kind(String json) {
            this.json = json;
        }

        public String json() {
            return json;
        }

        public boolean perWorld() {
            return this != MAPLE_POINTS;
        }

        public static Kind fromJson(Object value) {
            for (Kind kind : values()) {
                if (kind.json.equals(value)) {
                    return kind;
                }
            }
            return null;
        }
    }

    public enum Mode {
        SET, ADD
    }

    public enum Overflow {
        CAP, REFUSE
    }

    public record Result(Kind kind, Integer worldId, int before, int after, boolean capped) {
        public Map<String, Object> toJson() {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("type", kind.json());
            res.put("worldId", worldId);
            res.put("before", before);
            res.put("after", after);
            res.put("capped", capped);
            return res;
        }
    }

    public record Edit(Kind kind, Integer worldId, Mode mode, long amount, String reason) {
    }

    public record Target(int userId, Kind kind, Integer accountRow, Integer worldId, boolean guarded) {
    }

    private Balances() {
    }

    public static Result next(Kind kind, Integer worldId, int current, Mode mode, long amount, Overflow overflow) {
        long target = mode == Mode.SET ? amount : (long) current + amount;
        if (target < 0) {
            throw new ClientErrorException(BELOW_ZERO, Response.Status.CONFLICT);
        }
        boolean capped = target > Integer.MAX_VALUE;
        if (capped && overflow == Overflow.REFUSE) {
            throw new ClientErrorException(TOO_MUCH, Response.Status.CONFLICT);
        }
        return new Result(kind, worldId, current, (int) Math.min(target, Integer.MAX_VALUE), capped);
    }

    public static Edit parse(Map<String, Object> body, int maxReasonLength) {
        if (body == null) {
            throw new BadRequestException("Send the change as JSON.");
        }
        Kind kind = Kind.fromJson(body.get("type"));
        if (kind == null) {
            throw new BadRequestException("type must be maplePoints, nxCredit or nxPrepaid.");
        }
        Mode mode = "set".equals(body.get("mode")) ? Mode.SET : "add".equals(body.get("mode")) ? Mode.ADD : null;
        if (mode == null) {
            throw new BadRequestException("mode must be set or add.");
        }
        Long amount = wholeNumber(body.get("amount"));
        long min = mode == Mode.SET ? 0 : -(long) Integer.MAX_VALUE;
        if (amount == null || amount < min || amount > Integer.MAX_VALUE) {
            throw new BadRequestException("amount must be a whole number from " + min + " to " + Integer.MAX_VALUE
                    + ".");
        }
        String reason = body.get("reason") instanceof String s ? s.trim() : "";
        if (reason.isEmpty() || reason.length() > maxReasonLength) {
            throw new BadRequestException("reason is needed, up to " + maxReasonLength + " characters.");
        }
        Integer worldId = null;
        if (kind.perWorld() && body.get("worldId") != null) {
            Long world = wholeNumber(body.get("worldId"));
            if (world == null || world < 0 || world > Integer.MAX_VALUE) {
                throw new BadRequestException("worldId must be a world's number.");
            }
            worldId = world.intValue();
        }
        return new Edit(kind, worldId, mode, amount, reason);
    }

    private static Long wholeNumber(Object value) {
        if (value instanceof Integer || value instanceof Long || value instanceof Short) {
            return ((Number) value).longValue();
        }
        if (value instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())
                && Math.abs(n.doubleValue()) < 1e15) {
            return n.longValue();
        }
        return null;
    }

    public static Target target(int userId, Kind kind, Integer worldId) {
        if (DatabaseManager.count("SELECT COUNT(*) FROM users WHERE id = ?", userId) == 0) {
            throw new NotFoundException("No login with that id.");
        }
        if (!kind.perWorld()) {
            return new Target(userId, kind, null, null, false);
        }
        int[] account = worldAccount(userId, worldId);
        World world = Server.getInstance().getWorldById(account[1]);
        return new Target(userId, kind, account[0], account[1], world != null && world.isReboot());
    }

    private static int[] worldAccount(int userId, Integer worldId) {
        List<int[]> accounts = new ArrayList<>();
        for (var row : DatabaseManager.queryRows("SELECT id, worldid FROM accounts WHERE userid = ?", userId)) {
            accounts.add(new int[]{((Number) row.get("id")).intValue(), ((Number) row.get("worldid")).intValue()});
        }
        if (worldId != null) {
            for (int[] account : accounts) {
                if (account[1] == worldId) {
                    return account;
                }
            }
            throw new BadRequestException("That login has no account in world " + worldId
                    + " yet: it needs a character there first.");
        }
        if (accounts.size() == 1) {
            return accounts.get(0);
        }
        throw new BadRequestException(accounts.isEmpty()
                ? "That login has no world account yet: it needs a character first."
                : "That login plays in more than one world: send worldId.");
    }

    public static Change change(Target target, Mode mode, long amount, Overflow overflow) {
        return new Change(target, mode, amount, overflow);
    }

    public static Result apply(Target target, Mode mode, long amount, Overflow overflow) {
        Change change = change(target, mode, amount, overflow);
        boolean held = CharacterMutation.lock(target.guarded());
        try (Connection c = HikariCPDataSource.getConnection()) {
            c.setAutoCommit(false);
            try {
                change.inTransaction(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
            change.afterCommit();
            return change.result();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not change the balance of login " + target.userId(), e);
        } finally {
            CharacterMutation.unlock(held);
        }
    }

    public static final class Change implements ServiceRewards.Payout {

        private final Target target;
        private final Mode mode;
        private final long amount;
        private final Overflow overflow;
        private Result result;
        private boolean wasLive;

        private Change(Target target, Mode mode, long amount, Overflow overflow) {
            this.target = target;
            this.mode = mode;
            this.amount = amount;
            this.overflow = overflow;
        }

        public Result result() {
            return result;
        }

        @Override
        public Integer worldId() {
            return target.worldId();
        }

        @Override
        public boolean guarded() {
            return target.guarded();
        }

        @Override
        public void inTransaction(Connection c) throws SQLException {
            User live = liveUser(target.userId());
            Integer current = null;
            if (live != null) {
                synchronized (live) {
                    current = liveValue(live, target);
                }
            }
            wasLive = current != null;
            if (current == null) {
                current = stored(c, target);
            }
            result = next(target.kind(), target.worldId(), current, mode, amount, overflow);
            if (target.kind() == Kind.MAPLE_POINTS) {
                EconomicTransaction.update(c, "UPDATE users SET maplePoints = ? WHERE id = ?", result.after(),
                        target.userId());
            } else {
                EconomicTransaction.update(c, "UPDATE accounts SET " + target.kind().json() + " = ? WHERE id = ? "
                        + "AND userid = ?", result.after(), target.accountRow(), target.userId());
            }
        }

        @Override
        public void afterCommit() {
            User live = liveUser(target.userId());
            if (live == null) {
                return;
            }
            synchronized (live) {
                Integer now = liveValue(live, target);
                if (now == null || (!wasLive && now == result.after())) {
                    return;
                }
                long value = mode == Mode.SET ? result.after() : (long) now + result.after() - result.before();
                setLiveValue(live, target, (int) Math.max(0, Math.min(Integer.MAX_VALUE, value)));
            }
            showBalance(live);
        }
    }

    private static int stored(Connection c, Target target) throws SQLException {
        String sql = target.kind() == Kind.MAPLE_POINTS
                ? "SELECT COALESCE(maplePoints, 0) FROM users WHERE id = ? FOR UPDATE"
                : "SELECT COALESCE(" + target.kind().json() + ", 0) FROM accounts WHERE id = ? AND userid = ? "
                + "FOR UPDATE";
        try (var s = c.prepareStatement(sql)) {
            if (target.kind() == Kind.MAPLE_POINTS) {
                s.setInt(1, target.userId());
            } else {
                s.setInt(1, target.accountRow());
                s.setInt(2, target.userId());
            }
            try (var r = s.executeQuery()) {
                if (!r.next()) {
                    throw new NotFoundException("No login with that id.");
                }
                return r.getInt(1);
            }
        }
    }

    private static Integer liveValue(User user, Target target) {
        if (target.kind() == Kind.MAPLE_POINTS) {
            return user.getMaplePoints();
        }
        Account account = user.getAccountByWorldId(target.worldId());
        if (account == null) {
            return null;
        }
        return target.kind() == Kind.NX_CREDIT ? account.getNxCredit() : account.getNxPrepaid();
    }

    private static void setLiveValue(User user, Target target, int value) {
        if (target.kind() == Kind.MAPLE_POINTS) {
            user.setMaplePoints(value);
            return;
        }
        Account account = user.getAccountByWorldId(target.worldId());
        if (account == null) {
            return;
        }
        if (target.kind() == Kind.NX_CREDIT) {
            account.setNxCredit(value);
        } else {
            account.setNxPrepaid(value);
        }
    }

    public static User liveUser(int userId) {
        User user = Server.getInstance().getUserById(userId);
        return user != null ? user : Server.getInstance().getUserFromTransfer(userId);
    }

    private static void showBalance(User user) {
        Char chr = user.getCurrentChr();
        if (chr != null && chr.isInCashShop()) {
            chr.write(CCashShop.queryCashResult(chr));
        }
    }

    public static Map<String, Object> read(int userId) {
        User live = liveUser(userId);
        Map<String, Object> res = new LinkedHashMap<>();
        List<Map<String, Object>> worlds = new ArrayList<>();
        if (live != null) {
            synchronized (live) {
                res.put("maplePoints", live.getMaplePoints());
                List<Account> accounts = new ArrayList<>(live.getAccounts());
                accounts.sort(Comparator.comparingInt(Account::getWorldId));
                for (Account account : accounts) {
                    worlds.add(world(account.getWorldId(), account.getNxPrepaid(), account.getNxCredit()));
                }
            }
        } else {
            var users = DatabaseManager.queryRows("SELECT COALESCE(maplePoints, 0) AS mp FROM users WHERE id = ?",
                    userId);
            if (users.isEmpty()) {
                throw new NotFoundException("No login with that id.");
            }
            res.put("maplePoints", number(users.get(0).get("mp")));
            for (var row : DatabaseManager.queryRows("SELECT worldid, COALESCE(nxPrepaid, 0) AS prepaid, "
                    + "COALESCE(nxCredit, 0) AS credit FROM accounts WHERE userid = ? ORDER BY worldid", userId)) {
                worlds.add(world(number(row.get("worldid")), number(row.get("prepaid")), number(row.get("credit"))));
            }
        }
        res.put("worlds", worlds);
        res.put("online", live != null);
        return res;
    }

    private static Map<String, Object> world(int worldId, int prepaid, int credit) {
        World world = Server.getInstance().getWorldById(worldId);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("worldId", worldId);
        res.put("world", world == null ? null : world.getName());
        res.put("nxPrepaid", prepaid);
        res.put("nxCredit", credit);
        return res;
    }

    private static int number(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }
}
