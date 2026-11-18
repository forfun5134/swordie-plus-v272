package net.swordie.ms.world.field;

import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.Assert.*;

/**
 * A map's dynamic objects come from its own image of an XML export. Opening the whole Map.wz export first lists all of
 * it (24,000 files on v272): Limbo's first platform pattern request waited 48.7 s on the network thread for that.
 */
public class MapDynamicObjectsTest {

    private static final String LIMBO_IMAGE = "Map/Map4/410009100.img";
    private static final String LIMBO_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <imgdir name="410009100.img">
              <imgdir name="0"><imgdir name="obj">
                <imgdir name="0"><string name="name" value="limbo1_0"/><int name="dynamic" value="1"/>
                  <int name="x" value="-927"/><int name="y" value="5"/><int name="start" value="1"/><int name="piece" value="3"/></imgdir>
                <imgdir name="1"><string name="name" value="deco"/><int name="x" value="10"/></imgdir>
              </imgdir></imgdir>
              <imgdir name="2"><imgdir name="obj">
                <imgdir name="0"><string name="name" value="limbo1_1"/><int name="dynamic" value="1"/>
                  <int name="x" value="-697"/><int name="y" value="5"/></imgdir>
              </imgdir></imgdir>
            </imgdir>
            """;

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void readsTheMapImageWithoutListingTheRestOfTheExport() throws IOException {
        Path mapWz = tmp.newFolder("Map.wz").toPath();
        write(mapWz.resolve(LIMBO_IMAGE + ".xml"), LIMBO_XML);
        Path obj = Files.createDirectories(mapWz.resolve("Obj"));
        write(obj.resolve("BossLimbo.img.xml"), "<imgdir name=\"BossLimbo.img\"/>");
        Restore restore = denyListing(obj);
        Assume.assumeTrue("this file system lets the test list any folder", restore != null);
        try {
            assertThrows(IllegalStateException.class, () -> new WzFile(mapWz.toString()));
            List<MapDynamicObjects.DynamicObject> objects =
                    MapDynamicObjects.objectsOf(WzFile.image(mapWz.toString(), LIMBO_IMAGE));
            assertEquals(List.of(new MapDynamicObjects.DynamicObject("limbo1_0", 0, -927, 5, 1, 3),
                    new MapDynamicObjects.DynamicObject("limbo1_1", 2, -697, 5, 0, 0)), objects);
        } finally {
            restore.run();
        }
    }

    @Test
    public void findsImagesInDataPacksAndUnderEitherFileName() throws IOException {
        Path mobWz = tmp.newFolder("Mob.wz").toPath();
        write(mobWz.resolve("Mob_00000/8881302.xml"),
                "<imgdir name=\"8881302.img\"><imgdir name=\"info\"><int name=\"level\" value=\"285\"/></imgdir></imgdir>");
        write(mobWz.resolve("8881300.img.xml"),
                "<imgdir name=\"8881300.img\"><imgdir name=\"info\"><int name=\"level\" value=\"280\"/></imgdir></imgdir>");
        assertEquals(285, level(WzFile.image(mobWz.toString(), "8881302.img")));
        assertEquals(280, level(WzFile.image(mobWz.toString(), "8881300.img")));
        assertNull(WzFile.image(mobWz.toString(), "8881399.img"));
        assertNull(WzFile.image(mobWz.toString(), "Missing/8881302.img"));
    }

    @Test
    public void findsTheImageInALaterPackWhenEarlierFoldersOfTheSameNameLackIt() throws IOException {
        Path mapWz = tmp.newFolder("Map.wz").toPath();
        write(mapWz.resolve("Map/Map4/410009000.img.xml"), "<imgdir name=\"410009000.img\"/>");
        write(mapWz.resolve("Map_00000/Map/Map4/410009200.img.xml"), "<imgdir name=\"410009200.img\"/>");
        write(mapWz.resolve("Map_00001/Map/Map4_00000/Map4/410009100.img.xml"), LIMBO_XML);
        List<MapDynamicObjects.DynamicObject> objects =
                MapDynamicObjects.objectsOf(WzFile.image(mapWz.toString(), LIMBO_IMAGE));
        assertEquals(List.of("limbo1_0", "limbo1_1"),
                objects.stream().map(MapDynamicObjects.DynamicObject::name).toList());
        assertNotNull(WzFile.image(mapWz.toString(), "Map/Map4/410009200.img"));
        assertNull(WzFile.image(mapWz.toString(), "Map/Map4/410009300.img"));
    }

    private static int level(WzObject<?, ?> mob) {
        return ((WzProperty<?>) mob.getChildByPath("info/level")).getIntValue();
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private interface Restore {
        void run() throws IOException;
    }

    /** Takes the right to list the folder away; null if that can't be done here (e.g. running as root). */
    private static Restore denyListing(Path dir) throws IOException {
        Restore restore;
        PosixFileAttributeView posix = Files.getFileAttributeView(dir, PosixFileAttributeView.class);
        AclFileAttributeView acl = Files.getFileAttributeView(dir, AclFileAttributeView.class);
        if (posix != null) {
            Set<PosixFilePermission> before = posix.readAttributes().permissions();
            posix.setPermissions(EnumSet.noneOf(PosixFilePermission.class));
            restore = () -> posix.setPermissions(before);
        } else if (acl != null) {
            List<AclEntry> before = acl.getAcl();
            List<AclEntry> denied = new ArrayList<>(before);
            denied.add(0, AclEntry.newBuilder().setType(AclEntryType.DENY).setPrincipal(Files.getOwner(dir))
                    .setPermissions(AclEntryPermission.LIST_DIRECTORY).build());
            acl.setAcl(denied);
            restore = () -> acl.setAcl(before);
        } else {
            return null;
        }
        try (Stream<Path> list = Files.list(dir)) {
            list.count();
            restore.run();
            return null;
        } catch (IOException e) {
            return restore;
        }
    }
}
