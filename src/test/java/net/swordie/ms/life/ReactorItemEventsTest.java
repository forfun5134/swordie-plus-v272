package net.swordie.ms.life;

import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.jwzlib.WzFile;
import org.junit.Test;

import java.awt.Point;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.*;

public class ReactorItemEventsTest {
    private static WzProperty<?> node(String name, WzProperty<?>... children) {
        WzProperty<?> node = new WzProperty<>(name, null, WzProperty.Type.SUB_PROPERTY, true);
        for (WzProperty<?> child : children) {
            node.addChild(child);
        }
        return node;
    }

    private static WzProperty<Integer> integer(String name, int value) {
        return new WzProperty<>(name, value, WzProperty.Type.COMPRESSED_INTEGER);
    }

    private static WzProperty<?> image(int id, WzProperty<?>... children) {
        return node(id + ".img", children);
    }

    private static WzProperty<?> bottle(int next) {
        return node("0", integer("type", 100), integer("0", 4000601), integer("1", 1),
                integer("state", next), new WzProperty<>("lt", new Point(-60, -100), WzProperty.Type.VECTOR),
                new WzProperty<>("rb", new Point(60, 5), WzProperty.Type.VECTOR));
    }

    @Test
    public void extractsAllTenBottleTransitionsAndDrainState() {
        WzProperty<?> root = node("Reactor.wz");
        WzProperty<?> tank = image(3109000);
        for (int state = 0; state < 10; state++) {
            tank.addChild(node("" + state, integer("timeOut", 8000), node("event", bottle(state + 1),
                    node("1", integer("type", 101), integer("state", Math.max(0, state - 1))))));
        }
        // Timeout-only states must be retained: the runtime consults the state entered, not the state left.
        tank.addChild(node("10", integer("timeOut", 3000),
                node("event", node("0", integer("type", 101), integer("state", 9)))));
        root.addChild(tank);
        List<ReactorItemEvents.Ev> rows = ReactorItemEvents.readWz(root).get(3109000);
        assertEquals(11, rows.size());
        for (int state = 0; state < 10; state++) {
            var row = rows.get(state);
            assertEquals(state, row.state());
            assertEquals(state + 1, row.next());
            assertEquals(4000601, row.item());
            assertEquals(1, row.count());
            assertEquals(-60, row.ltX());
            assertEquals(-100, row.ltY());
            assertEquals(60, row.rbX());
            assertEquals(5, row.rbY());
            assertEquals(8000, row.timeoutMs());
            assertEquals(Math.max(0, state - 1), row.back());
        }
        assertEquals(0, rows.get(10).item());
        assertEquals(3000, rows.get(10).timeoutMs());
        assertEquals(9, rows.get(10).back());
    }

    @Test
    public void resolvesLinkChainsAndDoesNotLoopOnCycles() {
        WzProperty<?> root = node("Reactor.wz");
        root.addChild(image(3109000, node("info", integer("link", 3109001))));
        root.addChild(image(3109001, node("info", integer("link", 3109002))));
        root.addChild(image(3109002, node("0", node("event", bottle(1)))));
        root.addChild(image(1000000, node("info", integer("link", 1000001))));
        root.addChild(image(1000001, node("info", integer("link", 1000000))));
        var rows = ReactorItemEvents.readWz(root);
        assertEquals(rows.get(3109002), rows.get(3109000));
        assertEquals(rows.get(3109002), rows.get(3109001));
        assertFalse(rows.containsKey(1000000));
        assertFalse(rows.containsKey(1000001));
    }

    @Test
    public void ignoresHitEventsAndIncompleteItemEvents() {
        WzProperty<?> root = node("Reactor.wz");
        root.addChild(image(1, node("0", node("event",
                node("0", integer("type", 0), integer("state", 1)),
                node("1", integer("type", 100), integer("state", 1)),
                node("2", integer("type", 100), integer("0", 4000601))))));
        assertTrue(ReactorItemEvents.readWz(root).isEmpty());
    }

    @Test
    public void readsAnXmlExportThroughTheServersWzReader() throws Exception {
        var dir = Files.createTempDirectory("reactor-wz");
        var xml = dir.resolve("3109000.img.xml");
        try {
            Files.writeString(xml, """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <imgdir name="3109000.img">
                      <imgdir name="0"><imgdir name="event">
                       <int name="timeOut" value="7000"/>
                       <imgdir name="1"><int name="type" value="101"/><int name="state" value="0"/></imgdir>
                       <imgdir name="0">
                        <int name="type" value="100"/>
                        <int name="0" value="4000601"/>
                        <int name="1" value="1"/>
                        <int name="state" value="1"/>
                        <vector name="lt" x="-60" y="-100"/>
                        <vector name="rb" x="60" y="5"/>
                      </imgdir></imgdir></imgdir>
                    </imgdir>
                    """);
            WzFile file = new WzFile(dir.toString());
            try {
                var rows = ReactorItemEvents.readWz(file).get(3109000);
                assertNotNull(rows);
                assertEquals(1, rows.size());
                assertEquals(4000601, rows.get(0).item());
                assertEquals(-100, rows.get(0).ltY());
                assertEquals(1, rows.get(0).next());
                assertEquals(7000, rows.get(0).timeoutMs());
                assertEquals(0, rows.get(0).back());
            } finally {
                file.clear();
            }
        } finally {
            Files.deleteIfExists(xml);
            Files.deleteIfExists(dir);
        }
    }

    @Test
    public void writesTheExistingElevenColumnCacheFormat() throws Exception {
        WzProperty<?> root = node("Reactor.wz");
        root.addChild(image(3109000, node("0", node("event", bottle(1)))));
        var dir = Files.createTempDirectory("reactor-item-events");
        var path = dir.resolve("dat/reactorItemEvents.tsv");
        try {
            ReactorItemEvents.saveTable(path, ReactorItemEvents.readWz(root));
            var lines = Files.readAllLines(path);
            assertEquals(2, lines.size());
            assertEquals("3109000\t0\t4000601\t1\t1\t-60\t-100\t60\t5\t0\t-1", lines.get(1));
            assertEquals(11, lines.get(1).split("\t").length);
        } finally {
            Files.deleteIfExists(path);
            Files.deleteIfExists(path.getParent());
            Files.deleteIfExists(dir);
        }
    }

    @Test
    public void thePapulatusPortalTakesThePieceAsLateAsGms() {
        assertEquals(3500, ReactorItemEvents.takeDelayMs(2201004));
        assertEquals(1200, ReactorItemEvents.takeDelayMs(2292008));
    }
}
