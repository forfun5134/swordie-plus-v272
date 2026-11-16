package net.swordie.ms.client.character;

import org.junit.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

/** Real InnoDB transactions in an explicitly supplied disposable schema. */
public class EconomicTransactionIntegrationTest {
    private String url;
    private Properties credentials;
    private Connection open() throws SQLException { return DriverManager.getConnection(url, credentials); }
    @Before public void setup() throws Exception {
        url=System.getenv("HEROIC_TEST_JDBC_URL");
        Assume.assumeTrue("Isolated JDBC required",url!=null);
        assertTrue(url.matches("jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):[0-9]+/swordie_heroic_test_[a-zA-Z0-9_]+(?:\\?.*)?"));
        credentials=new Properties();
        credentials.setProperty("user",System.getenv("HEROIC_TEST_JDBC_USER"));
        credentials.setProperty("password",System.getenv("HEROIC_TEST_JDBC_PASSWORD"));
        credentials.setProperty("allowPublicKeyRetrieval","true");
        credentials.setProperty("useSSL","false");
        try(var c=open(); var s=c.createStatement()) {
            for(String sql:Files.readString(Path.of("sql/migration/V254_Heroic_Economic_Transactions.sql")).split(";"))
                if(!sql.isBlank())s.execute(sql);
            s.execute("CREATE TABLE IF NOT EXISTS economic_it_wallet (id INT PRIMARY KEY, money BIGINT NOT NULL, items INT NOT NULL) ENGINE=InnoDB");
            s.executeUpdate("DELETE FROM heroic_economic_receipts");
            s.executeUpdate("DELETE FROM heroic_economic_locks");
            s.executeUpdate("DELETE FROM economic_it_wallet");
            s.executeUpdate("INSERT INTO economic_it_wallet VALUES(1,100,0)");
        }
    }
    private long value(String column) throws SQLException {
        try(var c=open();var s=c.createStatement();var r=s.executeQuery("SELECT "+column+" FROM economic_it_wallet WHERE id=1")) {
            assertTrue(r.next());return r.getLong(1);
        }
    }
    private void purchase(Connection c) throws SQLException {
        EconomicTransaction.update(c,"UPDATE economic_it_wallet SET money=money-20 WHERE id=1");
        EconomicTransaction.update(c,"UPDATE economic_it_wallet SET items=items+1 WHERE id=1");
    }
    @Test public void commitsCurrencyAndRewardOnceAcrossReplay() throws Exception {
        var tx=new EconomicTransaction(this::open);
        assertEquals(EconomicTransaction.Outcome.COMMITTED,tx.execute("character:1","purchase:1",this::purchase));
        assertEquals(EconomicTransaction.Outcome.ALREADY_COMMITTED,tx.execute("character:1","purchase:1",this::purchase));
        assertEquals(80,value("money"));assertEquals(1,value("items"));
    }
    @Test public void failureAfterDebitRollsBackAllWritesAndReceipt() throws Exception {
        var tx=new EconomicTransaction(this::open);
        assertEquals(EconomicTransaction.Outcome.ROLLED_BACK,tx.execute("character:1","purchase:1",c->{
            EconomicTransaction.update(c,"UPDATE economic_it_wallet SET money=0 WHERE id=1");
            throw new SQLException("Injected write failure");
        }));
        assertEquals(100,value("money"));assertEquals(0,value("items"));
        assertEquals(EconomicTransaction.Outcome.COMMITTED,tx.execute("character:1","purchase:1",this::purchase));
    }
    @Test public void lostCommitAcknowledgmentIsReconciledWithoutRepeatingPayment() throws Exception {
        EconomicTransaction.Connections connections=()->{
            Connection actual=open();
            return (Connection)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Connection.class},(proxy,method,args)->{
                try {
                    Object result=method.invoke(actual,args);
                    if(method.getName().equals("commit"))throw new SQLException("Lost acknowledgment after durable commit");
                    return result;
                }catch(InvocationTargetException e){throw e.getCause();}
            });
        };
        assertEquals(EconomicTransaction.Outcome.COMMITTED,new EconomicTransaction(connections).execute("character:1","purchase:1",this::purchase));
        assertEquals(80,value("money"));assertEquals(1,value("items"));
    }
    @Test public void concurrentSameReceiptHasOneWinner() throws Exception {
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try {
            List<Future<EconomicTransaction.Outcome>> futures=new ArrayList<>();
            for(int i=0;i<2;i++)futures.add(pool.submit(()->{start.await();return new EconomicTransaction(this::open).execute("world:1","reward:1",this::purchase);}));
            start.countDown();Set<EconomicTransaction.Outcome> results=new HashSet<>();
            for(var f:futures)results.add(f.get(10,TimeUnit.SECONDS));
            assertEquals(Set.of(EconomicTransaction.Outcome.COMMITTED,EconomicTransaction.Outcome.ALREADY_COMMITTED),results);
            assertEquals(80,value("money"));assertEquals(1,value("items"));
        }finally{pool.shutdownNow();}
    }
    @Test public void differentOwnersDoNotShareReceipts() throws Exception {
        var tx=new EconomicTransaction(this::open);
        assertEquals(EconomicTransaction.Outcome.COMMITTED,tx.execute("character:1","daily:1",this::purchase));
        assertEquals(EconomicTransaction.Outcome.COMMITTED,tx.execute("character:2","daily:1",this::purchase));
        assertEquals(60,value("money"));assertEquals(2,value("items"));
    }
}
