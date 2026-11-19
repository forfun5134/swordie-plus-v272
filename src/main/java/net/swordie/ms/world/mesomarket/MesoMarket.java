package net.swordie.ms.world.mesomarket;

import net.swordie.ms.Server;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.MenuModule;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.connection.packet.MesoMarketPacket;
import net.swordie.ms.connection.packet.MesoMarketPacket.Result;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * GMS's Meso Market, the newer window (UI/UIGlobalMesoMarket.img, UI 1615): players trade mesos for Maple Points in
 * units of 100M mesos. A buy listing deposits units x price Maple Points, a sell listing units x 100M mesos. New
 * listings fill against older opposite listings of the world at the older listing's price, as on GMS. With
 * {@code mesoMarket.serverFill} on (off by default, as GMS), listings nobody fills are filled by the server after
 * {@code mesoMarket.serverFillMinutes}, but only when they're priced at least as
 * well as {@code mesoMarket.serverPrice} (a sell at or below it, a buy at or above it), so the server never overpays.
 * What a listing earned, and what's left of a cancelled or expired one, is collected with Receive.
 * <p>
 * Client (272), the window 0x14241d620 (OnCreate 0x14241dd10, buttons 0x14241e040):
 * <ul>
 * <li>request GLOBAL_MESO_MARKET_REQUEST 482 (0x14241fd40): 4 type, the order record (0x1405de6b0), str, 1.
 * Types: 1 buy, 2 sell, 3 cancel, 4 receive, 5 market, 6 buyout cost of record+92 units (record+32 1 buy / 2 sell),
 * 7 / 8 refresh, 9 auth. Request Correction is the client's own cancel, receive and new listing.</li>
 * <li>result GLOBAL_MESO_MARKET_RESULT 877 (0x14242e8f0): 4 type; 1-4 / 8 / 11: 4 request type, 4 status, record
 * (status 3 listed, 5 cancelled, 1 received; 502 daily limit, 503 price, 504 amount, other failures 15);
 * 5: 4 status, market (0x1405de3a0: 3 x 1, 8 x 4 of which [1] is the average, buy side {3 x 1 Unit1/10/100 open,
 * 3 x 4 their price per 100M}, sell side the same), 16 SYSTEMTIME; 6: 4 6, 4 status 1, record (+92 asked, +96
 * units there, +100 their points).</li>
 * <li>the listing is read from WorldShareRecords 536 (state 0 none / 2 trading / 3 cancelled / 4 completed, req and
 * type 1 buy / 2 sell, mp price, rcount, fcount traded, tcount left, accMP the points traded (a sale: what it earned, after the fee), dMP points a buy gets
 * back, taxR, csn, wid / cid owner, aid) and 538 (what was already received: rMS rMP rdMP tax tMS tMP tdMP paidTax);
 * the daily count from WorldShareRecord 2 "date=yyyyMMdd;count=n" (100 a day).
 * The 272 client also knows the keys receiveState, sentState, regState, reqMP, reqDMP, reqTax, UUID and lap; none
 * is sent.</li>
 * </ul>
 */
public final class MesoMarket {
    private static final Logger log = LogManager.getLogger(MesoMarket.class);

    public static final int UI = 1615;
    public static final long UNIT = 100_000_000L;
    public static final int MIN_PRICE = 100, MAX_PRICE = 50_000, MAX_UNITS = 1000, DAILY_LIMIT = 100;
    private static final int DAILY_RECORD = 2, LISTING_RECORD = 536, RECEIVED_RECORD = 538;

    // record 536 "state"
    private static final int NO_LISTING = 0, TRADING = 2, CLOSED = 3, COMPLETED = 4;

    private static final String PENDING = "CMP", CANCELLED = "CNL", EXPIRED = "EXP", DONE = "DON";
    public static final String MIGRATION = "V310_Meso_Market.sql";
    /** Npc.wz script of Miss Richfield (9062008) and the other Meso Market NPCs: talking to one opens this window */
    public static final String NPC_SCRIPT = "mesoMarket";
    static final String ORDERS = "meso_market_orders", TRADES = "meso_market_trades";
    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;

    private static volatile boolean started;

    private MesoMarket() {
    }

    // ------------------------------------------------------------------------------------------------ settings

    public static int minLevel() {
        return ServerSettings.getInt("mesoMarket.minLevel", 61);
    }

    static boolean levelAllowed(int level) {
        return level >= minLevel();
    }

    /** the price per 100M mesos the server fills unmatched listings at or better than */
    public static int serverPrice() {
        return clampPrice(ServerSettings.getInt("mesoMarket.serverPrice", 1000));
    }

    private static int serverFillMinutes() {
        return ServerSettings.getInt("mesoMarket.serverFillMinutes", 30);
    }

    private static int expireDays() {
        return ServerSettings.getInt("mesoMarket.expireDays", 7);
    }

    /** % of the Maple Points a sale earns that the market keeps */
    public static int sellFee() {
        return Math.max(0, Math.min(100, ServerSettings.getInt("mesoMarket.sellFeePercent", 1)));
    }

    /** GMS's market is player to player only, so the server's fills are off unless the setting turns them on */
    private static boolean serverFill() {
        return ServerSettings.getBoolean("mesoMarket.serverFill", false);
    }

    private static int clampPrice(int price) {
        return Math.max(MIN_PRICE, Math.min(MAX_PRICE, price));
    }

    // ------------------------------------------------------------------------------------------------ the order

    /** One character's listing. {@code paid} is what its traded units went for in total (Maple Points). */
    private record Order(long id, int charId, int userId, int world, boolean buy, int price, int units, int traded,
                         long paid, String state, long created) {
        int left() {
            return units - traded;
        }

        boolean pending() {
            return PENDING.equals(state);
        }

        /** record 536's state */
        int windowState() {
            return !pending() ? CLOSED : left() > 0 ? TRADING : COMPLETED;
        }

        /** a buy: Maple Points back (better prices, and what's left of a closed one); a sale: what it earned */
        long points() {
            if (buy) {
                return (long) traded * price - paid + (pending() ? 0 : (long) left() * price);
            }
            return paid - paid * sellFee() / 100;
        }

        /** mesos to receive, in 100M units: a buy's traded units, a closed sale's untraded ones */
        int mesoUnits() {
            return buy ? traded : pending() ? 0 : left();
        }
    }

    private static Order read(ResultSet rs) throws Exception {
        return new Order(rs.getLong("id"), rs.getInt("char_id"), rs.getInt("user_id"), rs.getInt("world_id"),
                rs.getBoolean("buy"), rs.getInt("price"), rs.getInt("units"), rs.getInt("traded"), rs.getLong("paid"),
                rs.getString("state"), rs.getLong("created"));
    }

    private static Connection connection() throws Exception {
        return HikariCPDataSource.getConnection();
    }

    /** the character's listing (not received yet), or null */
    private static Order orderOf(Connection con, int charId) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM " + ORDERS
                + " WHERE char_id = ? AND state <> ? ORDER BY id DESC LIMIT 1")) {
            ps.setInt(1, charId);
            ps.setString(2, DONE);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    private static int today() {
        return Integer.parseInt(ResetClock.today().format(DAY));
    }

    private static int usedToday(Connection con, int charId) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM " + ORDERS
                + " WHERE char_id = ? AND day = ?")) {
            ps.setInt(1, charId);
            ps.setInt(2, today());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ records

    /** Sends the character's listing (records 536 / 538) and today's count (record 2), as the window reads them. */
    private static void sendRecords(Connection con, Char chr) throws Exception {
        Order o = orderOf(con, chr.getId());
        String listing;
        if (o == null) {
            listing = "state=" + NO_LISTING + ";req=0;type=0;mp=0;rcount=0;fcount=0;tcount=0;accMP=0;dMP=0;taxR=0";
        } else {
            int type = (o.buy() ? MesoMarketType.BUY : MesoMarketType.SELL).getVal();
            listing = "state=" + o.windowState() + ";req=" + type + ";type=" + type + ";mp=" + o.price()
                    + ";rcount=" + o.units() + ";fcount=" + o.traded() + ";tcount=" + o.left()
                    + ";accMP=" + (o.buy() ? o.paid() : o.points()) + ";dMP=" + (o.buy() ? (long) o.traded() * o.price() - o.paid() : 0)
                    + ";taxR=0;csn=" + o.id();
        }
        // wid is the login's id (the client compares it with the id CheckPasswordResult gave it, 0x145f10df0): a
        // listing of another login's id disables the window's listing buttons (271.5 0x1420b1c80)
        listing += ";wid=" + chr.getUserId() + ";cid=" + chr.getId() + ";aid=" + chr.getUserId();
        chr.write(WvsContext.message(MessagePacket.worldShareRecordMessage(LISTING_RECORD, listing)));
        chr.write(WvsContext.message(MessagePacket.worldShareRecordMessage(RECEIVED_RECORD,
                "rMS=0;rMP=0;rdMP=0;tax=0;tMS=0;tMP=0;tdMP=0;paidTax=0")));
        chr.write(WvsContext.message(MessagePacket.worldShareRecordMessage(DAILY_RECORD,
                "date=" + today() + ";count=" + usedToday(con, chr.getId()))));
    }

    // ------------------------------------------------------------------------------------------------ requests

    /** Quick Move's Meso Market: the listing records, then the window (it asks for the market itself). */
    public static void open(Char chr) {
        if (MenuModule.isBusy(chr)) {
            chr.dispose();
            return;
        }
        start();
        if (chr.getWorld() != null && chr.getWorld().isReboot()) {
            chr.chatMessage("The Meso Market cannot be used in this world.");
            chr.dispose();
            return;
        }
        if (!levelAllowed(chr.getLevel())) {
            chr.chatMessage(String.format("Characters under Level %d cannot use the Meso Market.", minLevel()));
            chr.dispose();
            return;
        }
        synchronized (MesoMarket.class) {
            try (Connection con = connection()) {
                sendRecords(con, chr);
            } catch (Exception e) {
                log.error("[Meso Market] could not open", e);
                chr.dispose();
                return;
            }
        }
        // the window shows and checks the client's Maple Points (SET_MAPLE_POINT), which the field otherwise uses for NX
        if (chr.getUser() != null) {
            chr.write(WvsContext.setMaplePoints(chr.getUser().getMaplePoints()));
        }
        chr.write(FieldPacket.openUI(UI));
        chr.dispose();
    }

    /** GLOBAL_MESO_MARKET_REQUEST, decoded: the type and the window's order record. */
    public static synchronized void handle(Char chr, MesoMarketType type, MesoMarketRecord rec) {
        if (MenuModule.isBusy(chr) || chr.getWorld() != null && chr.getWorld().isReboot()
                || !levelAllowed(chr.getLevel())) {
            chr.write(MesoMarketPacket.result(Result.request(type, MesoMarketStatus.FAILED, rec)));
            chr.dispose();
            return;
        }
        start();
        try (Connection con = connection()) {
            switch (type) {
                case MARKET -> chr.write(MesoMarketPacket.result(Result.market(view(con, chr))));
                case QUERY -> chr.write(MesoMarketPacket.result(Result.query(quote(con, chr, rec))));
                case BUY, SELL -> {
                    MesoMarketStatus status = place(con, chr, type == MesoMarketType.BUY,
                            rec.a(MesoMarketRecord.PRICE), rec.a(MesoMarketRecord.AMOUNT));
                    sendRecords(con, chr);
                    chr.write(MesoMarketPacket.result(Result.request(type, status, rec)));
                }
                case CANCEL -> {
                    MesoMarketStatus status = cancel(con, chr);
                    sendRecords(con, chr);
                    chr.write(MesoMarketPacket.result(Result.request(type, status, rec)));
                }
                case RECEIVE -> {
                    MesoMarketStatus status = receive(con, chr);
                    sendRecords(con, chr);
                    chr.write(MesoMarketPacket.result(Result.request(type, status, rec)));
                }
                case REFRESH -> sendRecords(con, chr);
                case CHECK -> {
                    sendRecords(con, chr);
                    chr.write(MesoMarketPacket.result(Result.request(type, MesoMarketStatus.CHECKED, rec)));
                }
                case AUTH -> {
                }
            }
        } catch (Exception e) {
            log.error("[Meso Market] request " + type + " of character " + chr.getId() + " failed", e);
            chr.write(MesoMarketPacket.result(Result.request(type, MesoMarketStatus.FAILED, rec)));
        }
        chr.dispose();
    }

    private static MesoMarketView view(Connection con, Char chr) throws Exception {
        int world = worldOf(chr);
        int n = MesoMarketView.QUOTES.length;
        boolean[] buyOpen = new boolean[n], sellOpen = new boolean[n];
        int[] buyPrice = new int[n], sellPrice = new int[n];
        for (int i = 0; i < n; i++) {
            int units = MesoMarketView.QUOTES[i];
            long[] buy = cost(con, world, true, units), sell = cost(con, world, false, units);
            buyOpen[i] = buy[0] >= units;
            buyPrice[i] = perUnit(buy);
            sellOpen[i] = sell[0] >= units;
            sellPrice[i] = perUnit(sell);
        }
        return new MesoMarketView(average(con, world), buyOpen, buyPrice, sellOpen, sellPrice,
                ResetClock.now().toLocalDateTime());
    }

    /** the price per 100M mesos of {units, points}, rounded up */
    private static int perUnit(long[] cost) {
        return cost[0] <= 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, (cost[1] + cost[0] - 1) / cost[0]);
    }

    /**
     * What buying (or selling) n units now costs (or earns): the other players' listings, best price first, then the
     * server at its price for the rest.
     *
     * @return {units there, their points}
     */
    private static long[] cost(Connection con, int world, boolean buying, int n) throws Exception {
        long units = 0, points = 0;
        try (PreparedStatement ps = con.prepareStatement("SELECT price, units - traded FROM " + ORDERS
                + " WHERE world_id = ? AND state = ? AND buy = ? AND units > traded ORDER BY price "
                + (buying ? "ASC" : "DESC") + ", id ASC")) {
            ps.setInt(1, world);
            ps.setString(2, PENDING);
            ps.setBoolean(3, !buying);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next() && units < n) {
                    int take = (int) Math.min(n - units, rs.getInt(2));
                    units += take;
                    points += (long) take * rs.getInt(1);
                }
            }
        }
        if (units < n && serverFill()) {
            points += (n - units) * (long) serverPrice();
            units = n;
        }
        return new long[]{units, points};
    }

    /** a buyout quote: the units there and their points, written into the request's record */
    private static MesoMarketRecord quote(Connection con, Char chr, MesoMarketRecord rec) throws Exception {
        int n = Math.max(1, Math.min(MAX_UNITS, rec.b(MesoMarketRecord.ASKED)));
        long[] c = cost(con, worldOf(chr), rec.side() != MesoMarketType.SELL.getVal(), n);
        rec.setB(MesoMarketRecord.THERE, (int) c[0]);
        rec.setB(MesoMarketRecord.THEIR_POINTS, (int) Math.min(Integer.MAX_VALUE, c[1]));
        return rec;
    }

    /** @return why a listing of this price and size is refused, or null when it may be placed */
    static MesoMarketStatus refusal(int price, int units) {
        if (price < MIN_PRICE || price > MAX_PRICE) {
            return MesoMarketStatus.BAD_PRICE;
        }
        if (units < 1 || units > MAX_UNITS) {
            return MesoMarketStatus.BAD_AMOUNT;
        }
        return null;
    }

    static MesoMarketStatus place(Connection con, Char chr, boolean buy, int price, int units) throws Exception {
        User user = chr.getUser();
        if (user == null) {
            return MesoMarketStatus.FAILED;
        }
        MesoMarketStatus refusal = refusal(price, units);
        if (refusal != null) {
            return refusal;
        }
        Order open = orderOf(con, chr.getId());
        if (open != null) {
            if (open.pending()) {
                return MesoMarketStatus.FAILED; // one listing at a time
            }
            if (receive(con, chr) != MesoMarketStatus.OK) { // what a closed listing left is received first
                return MesoMarketStatus.FAILED;
            }
        }
        if (usedToday(con, chr.getId()) >= DAILY_LIMIT) {
            return MesoMarketStatus.DAILY_LIMIT;
        }
        long cost = buy ? (long) units * price : 0, mesos = buy ? 0 : units * UNIT;
        long id;
        // the login's save lock: the deposit commits with the listing and no save writes in between
        synchronized (user) {
            if (user.getMaplePoints() < cost || chr.getMoney() < mesos) {
                return MesoMarketStatus.FAILED;
            }
            try {
                id = insert(con, chr, user, buy, price, units);
                if (buy) {
                    writePoints(con, user, user.getMaplePoints() - cost);
                } else {
                    writeMesos(con, chr, chr.getMoney() - mesos);
                }
                con.commit();
            } catch (Exception e) {
                rollback(con, e);
                throw e;
            }
            if (buy) {
                user.takeMaplePoints(cost);
            } else {
                chr.deductMoney(mesos, ProgressionLog.Sink.TRANSFER);
            }
        }
        if (buy) {
            chr.write(WvsContext.setMaplePoints(user.getMaplePoints()));
        }
        log.info("[Meso Market] {} {} {} x 100M mesos at {} points", chr.getName(), buy ? "buys" : "sells", units, price);
        match(con, id);
        return MesoMarketStatus.LISTED;
    }

    private static long insert(Connection con, Char chr, User user, boolean buy, int price, int units) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + ORDERS
                + " (char_id, user_id, world_id, buy, price, units, state, created, day) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, chr.getId());
            ps.setInt(2, user.getId());
            ps.setInt(3, worldOf(chr));
            ps.setBoolean(4, buy);
            ps.setInt(5, price);
            ps.setInt(6, units);
            ps.setString(7, PENDING);
            ps.setLong(8, System.currentTimeMillis());
            ps.setInt(9, today());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) {
                    throw new SQLException("no id for the listing of character " + chr.getId());
                }
                return rs.getLong(1);
            }
        }
    }

    /** The login's Maple Points as they stand after the change, written in the listing's transaction. */
    private static void writePoints(Connection con, User user, long points) throws SQLException {
        if (EconomicTransaction.update(con, "UPDATE users SET maplePoints = ? WHERE id = ?", (int) points,
                user.getId()) != 1) {
            throw new SQLException("no users row " + user.getId());
        }
    }

    /** The character's mesos as they stand after the change, written in the listing's transaction. */
    private static void writeMesos(Connection con, Char chr, long money) throws SQLException {
        int stat = chr.getAvatarData().getCharacterStat().getId();
        if (EconomicTransaction.update(con, "UPDATE characterstats SET money = ? WHERE id = ?", money, stat) != 1) {
            throw new SQLException("no characterstats row " + stat + " of character " + chr.getId());
        }
    }

    private static void rollback(Connection con, Exception cause) {
        try {
            con.rollback();
        } catch (SQLException e) {
            cause.addSuppressed(e);
        }
    }

    private static MesoMarketStatus cancel(Connection con, Char chr) throws Exception {
        Order o = orderOf(con, chr.getId());
        if (o == null || !o.pending() || o.left() <= 0) {
            return MesoMarketStatus.FAILED;
        }
        setState(con, o.id(), CANCELLED);
        con.commit();
        return MesoMarketStatus.CANCELLED;
    }

    /** Pays what the listing earned (and what's left of a closed one); a trading listing keeps its untraded units. */
    static MesoMarketStatus receive(Connection con, Char chr) throws Exception {
        Order o = orderOf(con, chr.getId());
        User user = chr.getUser();
        if (o == null || user == null || (o.pending() && o.traded() == 0)) {
            return MesoMarketStatus.FAILED;
        }
        long mesos = o.mesoUnits() * UNIT, points = o.points();
        // the payout commits with the listing's change, under the login's save lock
        synchronized (user) {
            if (mesos > 0 && !chr.canAddMoney(mesos) || (long) user.getMaplePoints() + points > Integer.MAX_VALUE) {
                return MesoMarketStatus.FAILED;
            }
            try {
                if (!o.pending() || o.left() <= 0) {
                    setState(con, o.id(), DONE);
                } else {
                    try (PreparedStatement ps = con.prepareStatement("UPDATE " + ORDERS
                            + " SET units = units - traded, traded = 0, paid = 0 WHERE id = ?")) {
                        ps.setLong(1, o.id());
                        ps.executeUpdate();
                    }
                }
                if (points > 0) {
                    writePoints(con, user, user.getMaplePoints() + points);
                }
                if (mesos > 0) {
                    // written before Golden Maple Leaf banking, which only the in-memory add does
                    writeMesos(con, chr, Math.min(GameConstants.MAX_MONEY, chr.getMoney() + mesos));
                }
                con.commit();
            } catch (Exception e) {
                rollback(con, e);
                throw e;
            }
            if (mesos > 0) {
                chr.addMoney(mesos);
            }
            if (points > 0) {
                user.returnMaplePoints(points);
            }
        }
        if (points > 0) {
            chr.write(WvsContext.setMaplePoints(user.getMaplePoints()));
        }
        log.info("[Meso Market] {} received {} mesos and {} points", chr.getName(), mesos, points);
        return MesoMarketStatus.OK;
    }

    // ------------------------------------------------------------------------------------------------ matching

    /** Fills a new listing against the older opposite listings of its world, best price first, at their price. */
    private static void match(Connection con, long id) throws Exception {
        Order taker = byId(con, id);
        if (taker == null || !taker.pending()) {
            return;
        }
        String sql = "SELECT * FROM " + ORDERS + " WHERE world_id = ? AND state = ? AND buy = ? AND units > traded"
                + " AND char_id <> ? AND price " + (taker.buy() ? "<= ? ORDER BY price ASC" : ">= ? ORDER BY price DESC")
                + ", id ASC";
        List<Order> book = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, taker.world());
            ps.setString(2, PENDING);
            ps.setBoolean(3, !taker.buy());
            ps.setInt(4, taker.charId());
            ps.setInt(5, taker.price());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    book.add(read(rs));
                }
            }
        }
        int left = taker.left();
        for (Order maker : book) {
            if (left <= 0) {
                break;
            }
            int n = Math.min(left, maker.left());
            fill(con, maker.id(), n, maker.price());
            fill(con, taker.id(), n, maker.price());
            trade(con, taker.world(), maker.price(), n, false);
            left -= n;
            notify(maker.charId(), n);
        }
        con.commit();
    }

    private static Order byId(Connection con, long id) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM " + ORDERS + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    private static void fill(Connection con, long id, int units, int price) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + ORDERS
                + " SET traded = traded + ?, paid = paid + ? WHERE id = ?")) {
            ps.setInt(1, units);
            ps.setLong(2, (long) units * price);
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    private static void trade(Connection con, int world, int price, int units, boolean byServer) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + TRADES
                + " (world_id, price, units, by_server, at) VALUES (?, ?, ?, ?, ?)")) {
            ps.setInt(1, world);
            ps.setInt(2, price);
            ps.setInt(3, units);
            ps.setBoolean(4, byServer);
            ps.setLong(5, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }

    private static void setState(Connection con, long id, String state) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + ORDERS + " SET state = ? WHERE id = ?")) {
            ps.setString(1, state);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /** the average price of the last day's trades, else the server's price */
    private static int average(Connection con, int world) throws Exception {
        try (PreparedStatement ps = con.prepareStatement("SELECT SUM(price * units), SUM(units) FROM " + TRADES
                + " WHERE world_id = ? AND at >= ?")) {
            ps.setInt(1, world);
            ps.setLong(2, System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getLong(2) > 0) {
                    return clampPrice((int) (rs.getLong(1) / rs.getLong(2)));
                }
            }
        }
        return serverPrice();
    }

    // ------------------------------------------------------------------------------------------------ the server

    /** Starts the minute check: the server's fills and expired listings. */
    public static void start() {
        if (started) {
            return;
        }
        synchronized (MesoMarket.class) {
            if (started) {
                return;
            }
            started = true;
            EventManager.addFixedRateEvent(MesoMarket::tick, 1, 1, TimeUnit.MINUTES);
        }
    }

    private static synchronized void tick() {
        try (Connection con = connection()) {
            long now = System.currentTimeMillis();
            List<Order> waiting = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement("SELECT * FROM " + ORDERS
                    + " WHERE state = ? AND units > traded")) {
                ps.setString(1, PENDING);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        waiting.add(read(rs));
                    }
                }
            }
            int ref = serverPrice();
            long fillAfter = TimeUnit.MINUTES.toMillis(serverFillMinutes());
            long expireAfter = TimeUnit.DAYS.toMillis(expireDays());
            for (Order o : waiting) {
                long age = now - o.created();
                boolean fair = o.buy() ? o.price() >= ref : o.price() <= ref;
                if (serverFill() && fair && age >= fillAfter) {
                    fill(con, o.id(), o.left(), o.price());
                    trade(con, o.world(), o.price(), o.left(), true);
                    notify(o.charId(), o.left());
                } else if (age >= expireAfter) {
                    setState(con, o.id(), EXPIRED);
                }
            }
            con.commit();
        } catch (Exception e) {
            log.error("[Meso Market] the minute check failed", e);
        }
    }

    /** Tells an online character its listing traded. */
    private static void notify(int charId, int units) {
        for (World w : Server.getInstance().getWorlds()) {
            Char chr = w.getCharByID(charId);
            if (chr != null) {
                chr.chatMessage(String.format("[Meso Market] %d x 100M mesos traded. Open the Meso Market and press "
                        + "Receive to collect your mesos or Maple Points.", units));
                return;
            }
        }
    }

    private static int worldOf(Char chr) {
        return chr.getWorld() == null ? 0 : chr.getWorld().getWorldId().getVal();
    }
}
