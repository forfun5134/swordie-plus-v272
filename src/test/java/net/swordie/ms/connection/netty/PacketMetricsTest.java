package net.swordie.ms.connection.netty;

import jakarta.ws.rs.BadRequestException;
import net.swordie.webapi.routes.MetricsRoute;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;

public class PacketMetricsTest {

    private final PacketMetrics metrics = new PacketMetrics();

    @Before
    public void clear() {
        metrics.reset();
    }

    @Test
    public void countsTotalAndMax() {
        metrics.received("A", 2_000_000);
        metrics.received("A", 6_000_000);
        Map<String, Object> row = metrics.receivedRows(0).get(0);
        Assert.assertEquals(2L, row.get("count"));
        Assert.assertEquals(8.0, (double) row.get("totalMs"), 1e-9);
        Assert.assertEquals(6.0, (double) row.get("maxMs"), 1e-9);
        Assert.assertEquals(4.0, (double) row.get("avgMs"), 1e-9);
    }

    @Test
    public void sortedBySlowestAndTopLimits() {
        metrics.received("FAST", 1_000_000);
        metrics.received("SLOW", 9_000_000);
        metrics.received("MID", 5_000_000);
        List<Map<String, Object>> rows = metrics.receivedRows(2);
        Assert.assertEquals(2, rows.size());
        Assert.assertEquals("SLOW", rows.get(0).get("header"));
        Assert.assertEquals("MID", rows.get(1).get("header"));
    }

    @Test
    public void failureKeepsLastClassMessageAndTime() {
        metrics.received("A", 1);
        metrics.failed("A", new IllegalStateException("first"));
        metrics.failed("A", new IllegalArgumentException("second"));
        Map<String, Object> row = metrics.receivedRows(0).get(0);
        Assert.assertEquals(2L, row.get("failures"));
        @SuppressWarnings("unchecked")
        Map<String, Object> last = (Map<String, Object>) row.get("lastFailure");
        Assert.assertEquals("java.lang.IllegalArgumentException", last.get("type"));
        Assert.assertEquals("second", last.get("message"));
        Assert.assertTrue((long) last.get("time") > 0);
    }

    @Test
    public void sentCountsAndPrometheusText() {
        metrics.sent("X");
        metrics.sent("X");
        metrics.received("A", 1_000_000_000L);
        Assert.assertEquals(2L, metrics.sentRows(0).get(0).get("count"));
        String text = metrics.prometheus();
        Assert.assertTrue(text.contains("packet_out_total{header=\"X\"} 2"));
        Assert.assertTrue(text.contains("packet_in_seconds_total{header=\"A\"} 1.0"));
    }

    @Test(expected = BadRequestException.class)
    public void metricsRouteNeedsAToken() {
        new MetricsRoute().metrics(null, 0);
    }

    @Test(expected = BadRequestException.class)
    public void prometheusRouteNeedsAToken() {
        new MetricsRoute().prometheus(null);
    }
}
