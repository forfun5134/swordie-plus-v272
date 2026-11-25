package net.swordie.ms.loaders;

import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.util.Rect;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The frame box of a mob (Mob.wz lt/rb of frame 0): stand first, then move, then fly. GMS's Erda Shower orbs take it
 * (2026-11-13 2046 Channel 1 (2).txt 20:50:33.252: 87x107 = Mob.wz 8641000 stand/0 lt(-39,-107) rb(48,0)).
 */
public class MobFrameBoxTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private static String frame(String action, int l, int t, int r, int b) {
        return "<imgdir name=\"" + action + "\"><canvas name=\"0\" width=\"1\" height=\"1\"><vector name=\"lt\" x=\"" + l
                + "\" y=\"" + t + "\"/><vector name=\"rb\" x=\"" + r + "\" y=\"" + b + "\"/></canvas></imgdir>";
    }

    private Rect boxOf(String actions) throws IOException {
        File dir = folder.newFolder();
        File mobWz = new File(dir, "Mob.wz");
        Assert.assertTrue(mobWz.mkdir());
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><imgdir name=\"1234567.img\">"
                + "<imgdir name=\"info\"><int name=\"level\" value=\"1\"/></imgdir>" + actions + "</imgdir>";
        Files.write(new File(mobWz, "1234567.img.xml").toPath(), xml.getBytes(StandardCharsets.UTF_8));
        for (WzObject<?, ?> node : new WzFile(mobWz.getPath())) {
            return MobData.frameBox(node);
        }
        throw new AssertionError("no mob node");
    }

    private static void assertBox(int l, int t, int r, int b, Rect box) {
        Assert.assertNotNull(box);
        Assert.assertArrayEquals(new int[]{l, t, r, b}, new int[]{box.getLeft(), box.getTop(), box.getRight(), box.getBottom()});
    }

    @Test
    public void standIsTakenFirst() throws IOException {
        Rect box = boxOf(frame("stand", -39, -107, 48, 0) + frame("move", -1, -2, 3, 4));
        assertBox(-39, -107, 48, 0, box);
    }

    @Test
    public void moveThenFlyWhenThereIsNoStandBox() throws IOException {
        assertBox(-1, -2, 3, 4,
                boxOf("<imgdir name=\"stand\"><canvas name=\"0\" width=\"1\" height=\"1\"/></imgdir>" + frame("move", -1, -2, 3, 4)));
        assertBox(-5, -6, 7, 8, boxOf(frame("fly", -5, -6, 7, 8)));
    }

    @Test
    public void aLeafFrameIsSkipped() throws IOException {
        // some Mob.wz stand/0 nodes are a link or a value with no children
        assertBox(-1, -2, 3, 4, boxOf("<imgdir name=\"stand\"><uol name=\"0\" value=\"../move/0\"/></imgdir>" + frame("move", -1, -2, 3, 4)));
        Assert.assertNull(boxOf("<imgdir name=\"stand\"><string name=\"0\" value=\"x\"/></imgdir>"));
        Assert.assertNull(boxOf("<imgdir name=\"stand\"><canvas name=\"0\" width=\"1\" height=\"1\"><string name=\"lt\" value=\"x\"/>"
                + "<vector name=\"rb\" x=\"1\" y=\"1\"/></canvas></imgdir>"));
    }

    @Test
    public void aSkeletonMobHasNoBox() throws IOException {
        Assert.assertNull(boxOf("<imgdir name=\"stand\"><string name=\"aniName\" value=\"x\"/></imgdir>"));
    }
}
