package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import org.junit.Assume;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;

/** The game data's XML export for tests (WZ_XML, otherwise data.wzDir); a test without its file is skipped. */
public final class WzXml {

    private WzXml() {
    }

    private static Path dir() {
        String dir = System.getenv("WZ_XML");
        return Path.of(dir == null || dir.isBlank() ? ServerConstants.WZ_DIR : dir);
    }

    public static Path file(String relative) {
        Path p = dir().resolve(relative);
        Assume.assumeTrue("no " + p + " (no XML export with it: WZ_XML=<folder>)", Files.exists(p));
        return p;
    }

    public static Element root(String relative) {
        Path file = file(relative);
        try {
            return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile())
                    .getDocumentElement();
        } catch (Exception e) {
            throw new IllegalStateException("Could not read " + relative, e);
        }
    }

    /** @return the child named by each step of a path like "Event/0/maxLevel", or null */
    public static Element at(Element from, String path) {
        Element cur = from;
        for (String step : path.split("/")) {
            Element next = null;
            NodeList kids = cur.getChildNodes();
            for (int i = 0; i < kids.getLength() && next == null; i++) {
                Node n = kids.item(i);
                if (n instanceof Element e && step.equals(e.getAttribute("name"))) {
                    next = e;
                }
            }
            if (next == null) {
                return null;
            }
            cur = next;
        }
        return cur;
    }

    /** @return the first element below from (depth first) with this name, or null */
    public static Element find(Element from, String name) {
        NodeList kids = from.getChildNodes();
        for (int i = 0; i < kids.getLength(); i++) {
            if (kids.item(i) instanceof Element e) {
                if (name.equals(e.getAttribute("name"))) {
                    return e;
                }
                Element below = find(e, name);
                if (below != null) {
                    return below;
                }
            }
        }
        return null;
    }

    public static String value(Element from, String path) {
        Element e = at(from, path);
        return e == null ? null : e.getAttribute("value");
    }

    public static int intValue(Element from, String path) {
        return Integer.parseInt(value(from, path));
    }
}
