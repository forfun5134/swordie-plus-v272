package net.swordie.ms.constants;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assume;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ClientSafeWeaponTest {

    @Test
    public void letheDominiumIsKeptAsIs() {
        assertTrue(ItemConstants.isWeaponKnownToClient(1216036));
        assertEquals(1216036, ItemConstants.getClientSafeItemId(1216036));
        assertEquals(1216000, ItemConstants.getClientSafeItemId(1216000));
    }

    @Test
    public void oldFanStillBecomesItsSpiritWalkerFan() {
        assertEquals(1254001, ItemConstants.getClientSafeItemId(1552000));
    }

    private static final int OLD_FAN_GROUP = 155;

    @Test
    public void everyWeaponInTheDataIsKnownToTheClient() throws IOException {
        GameDataAssume.wz();
        Path weapons = Path.of(ServerConstants.WZ_DIR, "Character.wz", "Weapon");
        Assume.assumeTrue("no weapon data in " + weapons, Files.isDirectory(weapons));
        List<Integer> unknown;
        try (Stream<Path> files = Files.list(weapons)) {
            unknown = files.map(f -> f.getFileName().toString())
                    .filter(n -> n.matches("[0-9]{8}[.]img[.]xml"))
                    .map(n -> Integer.parseInt(n.substring(0, 8)))
                    .filter(ItemConstants::isWeapon)
                    .filter(id -> id / 10000 != OLD_FAN_GROUP)
                    .filter(id -> !ItemConstants.isWeaponKnownToClient(id))
                    .sorted().toList();
        }
        assertTrue("weapons the client gate would swap: " + unknown, unknown.isEmpty());
    }
}
