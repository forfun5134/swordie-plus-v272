package net.swordie.ms.world.mesomarket;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.avatar.AvatarData;
import org.junit.Before;
import org.junit.Test;
import org.mockito.stubbing.Answer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Meso Market's deposits and payouts reach the database in the same commit as the listing they belong to, so a
 * crash after that commit can't keep a listing without its deposit or a received listing without its payout.
 */
public class MesoMarketWalletTest {
    private static final int CHAR = 11, USER = 5, STAT = 77;
    private static final long ORDER = 42;

    private final List<List<String>> commits = new ArrayList<>();
    private final List<String> pending = new ArrayList<>();
    private Map<String, Object> listing;
    private String failOn;

    private User user;
    private Char chr;
    private Connection con;

    @Before
    public void setUp() throws Exception {
        user = new User();
        user.setId(USER);
        user.setMaplePoints(5_000);
        AvatarData avatar = new AvatarData();
        CharacterStat stat = new CharacterStat(true);
        stat.setId(STAT);
        avatar.setCharacterStat(stat);
        chr = mock(Char.class);
        when(chr.getId()).thenReturn(CHAR);
        when(chr.getUser()).thenReturn(user);
        when(chr.getAvatarData()).thenReturn(avatar);
        when(chr.getMoney()).thenReturn(10 * MesoMarket.UNIT);
        when(chr.canAddMoney(anyLong())).thenReturn(true);
        con = connection();
    }

    @Test
    public void aBuyListingCommitsWithItsPointDeposit() throws Exception {
        assertEquals(MesoMarketStatus.LISTED, MesoMarket.place(con, chr, true, 1000, 3));

        assertEquals(2_000, user.getMaplePoints());
        List<String> listed = commits.get(0);
        assertTrue(listed.toString(), listed.get(0).startsWith("INSERT INTO " + MesoMarket.ORDERS));
        assertTrue(listed.toString(), listed.contains("UPDATE users SET maplePoints = ? WHERE id = ? [2000, 5]"));
        assertEquals(1, commits.size());
    }

    @Test
    public void aSellListingCommitsWithItsMesoDeposit() throws Exception {
        assertEquals(MesoMarketStatus.LISTED, MesoMarket.place(con, chr, false, 1000, 3));

        verify(chr).deductMoney(3 * MesoMarket.UNIT, ProgressionLog.Sink.TRANSFER);
        List<String> listed = commits.get(0);
        assertTrue(listed.toString(), listed.get(0).startsWith("INSERT INTO " + MesoMarket.ORDERS));
        assertTrue(listed.toString(), listed.contains("UPDATE characterstats SET money = ? WHERE id = ? ["
                + 7 * MesoMarket.UNIT + ", 77]"));
        assertEquals(5_000, user.getMaplePoints());
    }

    @Test
    public void aListingWhoseDepositCantBeWrittenIsNeitherListedNorPaid() throws Exception {
        failOn = "UPDATE users";
        try {
            MesoMarket.place(con, chr, true, 1000, 3);
            fail("the failed write must reach the request");
        } catch (SQLException expected) {
        }

        assertTrue(commits.isEmpty());
        assertEquals(5_000, user.getMaplePoints());
    }

    @Test
    public void aBuyWithoutThePointsWritesNothing() throws Exception {
        assertEquals(MesoMarketStatus.FAILED, MesoMarket.place(con, chr, true, 1000, 6));

        assertTrue(commits.isEmpty());
        assertEquals(5_000, user.getMaplePoints());
    }

    @Test
    public void receivingCommitsThePayoutWithTheClosedListing() throws Exception {
        // 3 units bought at 1000 filled for 2400 in all: 300M mesos and 600 points back
        listing = order(true, 1000, 3, 3, 2_400, "CMP");

        assertEquals(MesoMarketStatus.OK, MesoMarket.receive(con, chr));

        assertEquals(5_600, user.getMaplePoints());
        verify(chr).addMoney(3 * MesoMarket.UNIT);
        assertEquals(List.of(List.of("UPDATE " + MesoMarket.ORDERS + " SET state = ? WHERE id = ? [DON, 42]",
                "UPDATE users SET maplePoints = ? WHERE id = ? [5600, 5]",
                "UPDATE characterstats SET money = ? WHERE id = ? [" + 13 * MesoMarket.UNIT + ", 77]")), commits);
    }

    @Test
    public void aSaleStillTradingPaysItsEarningsWithTheReset() throws Exception {
        // 2 of 5 units sold at 1200: 2400 points, less the 1% fee
        listing = order(false, 1200, 5, 2, 2_400, "CMP");
        long earned = 2_400 - 2_400L * MesoMarket.sellFee() / 100;

        assertEquals(MesoMarketStatus.OK, MesoMarket.receive(con, chr));

        assertEquals(5_000 + earned, user.getMaplePoints());
        verify(chr, never()).addMoney(anyLong());
        assertEquals(List.of(List.of("UPDATE " + MesoMarket.ORDERS
                        + " SET units = units - traded, traded = 0, paid = 0 WHERE id = ? [42]",
                "UPDATE users SET maplePoints = ? WHERE id = ? [" + (5_000 + earned) + ", 5]")), commits);
    }

    @Test
    public void aPayoutThatCantBeWrittenLeavesTheListingToReceive() throws Exception {
        listing = order(true, 1000, 3, 3, 2_400, "CMP");
        failOn = "UPDATE characterstats";
        try {
            MesoMarket.receive(con, chr);
            fail("the failed write must reach the request");
        } catch (SQLException expected) {
        }

        assertTrue(commits.isEmpty());
        assertEquals(5_000, user.getMaplePoints());
        verify(chr, never()).addMoney(anyLong());
    }

    private static Map<String, Object> order(boolean buy, int price, int units, int traded, long paid, String state) {
        Map<String, Object> row = new TreeMap<>();
        row.put("id", ORDER);
        row.put("char_id", CHAR);
        row.put("user_id", USER);
        row.put("world_id", 0);
        row.put("buy", buy);
        row.put("price", price);
        row.put("units", units);
        row.put("traded", traded);
        row.put("paid", paid);
        row.put("state", state);
        row.put("created", 0L);
        return row;
    }

    /** A connection that keeps each write until commit, as InnoDB with autocommit off does. */
    private Connection connection() throws SQLException {
        Connection c = mock(Connection.class);
        when(c.prepareStatement(anyString())).thenAnswer(a -> statement(a.getArgument(0)));
        when(c.prepareStatement(anyString(), anyInt())).thenAnswer(a -> statement(a.getArgument(0)));
        doAnswer(a -> {
            if (!pending.isEmpty()) {
                commits.add(new ArrayList<>(pending));
            }
            pending.clear();
            return null;
        }).when(c).commit();
        doAnswer(a -> {
            pending.clear();
            return null;
        }).when(c).rollback();
        return c;
    }

    private PreparedStatement statement(String sql) throws SQLException {
        PreparedStatement ps = mock(PreparedStatement.class);
        Map<Integer, Object> params = new TreeMap<>();
        Answer<Void> set = a -> {
            params.put(a.getArgument(0), a.getArgument(1));
            return null;
        };
        doAnswer(set).when(ps).setInt(anyInt(), anyInt());
        doAnswer(set).when(ps).setLong(anyInt(), anyLong());
        doAnswer(set).when(ps).setString(anyInt(), anyString());
        doAnswer(set).when(ps).setBoolean(anyInt(), anyBoolean());
        doAnswer(set).when(ps).setObject(anyInt(), any());
        when(ps.executeUpdate()).thenAnswer(a -> {
            if (failOn != null && sql.contains(failOn)) {
                throw new SQLException("stand-in failure: " + failOn);
            }
            pending.add(sql + " " + params.values());
            return 1;
        });
        when(ps.executeQuery()).thenAnswer(a -> {
            if (sql.startsWith("SELECT COUNT(*)")) {
                return rows(List.of(Map.of("1", 0)));
            }
            if (sql.contains("WHERE char_id = ?") && listing != null) {
                return rows(List.of(listing));
            }
            return rows(List.of());
        });
        when(ps.getGeneratedKeys()).thenAnswer(a -> rows(List.of(Map.of("1", ORDER))));
        return ps;
    }

    private static ResultSet rows(List<Map<String, Object>> rows) throws SQLException {
        ResultSet rs = mock(ResultSet.class);
        int[] at = {-1};
        when(rs.next()).thenAnswer(a -> ++at[0] < rows.size());
        when(rs.getLong(anyString())).thenAnswer(a -> ((Number) rows.get(at[0]).get(a.<String>getArgument(0))).longValue());
        when(rs.getInt(anyString())).thenAnswer(a -> ((Number) rows.get(at[0]).get(a.<String>getArgument(0))).intValue());
        when(rs.getBoolean(anyString())).thenAnswer(a -> rows.get(at[0]).get(a.<String>getArgument(0)));
        when(rs.getString(anyString())).thenAnswer(a -> rows.get(at[0]).get(a.<String>getArgument(0)));
        when(rs.getLong(anyInt())).thenAnswer(a -> ((Number) rows.get(at[0]).get("1")).longValue());
        when(rs.getInt(anyInt())).thenAnswer(a -> ((Number) rows.get(at[0]).get("1")).intValue());
        return rs;
    }
}
