package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import net.swordie.ms.ServerPropertyTable.Setting;
import net.swordie.ms.ServerPropertyTable.Type;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** The server.properties save takes only table keys, with values that fit their type. */
public class ServerPropertiesRouteTest {

    private static final Map<String, Setting> TABLE = Map.of(
            "web.registration", new Setting("web.registration", Type.BOOL, List.of(), "Accounts and admin", true, true,
                    "Open sign-ups", "Lets new players make an account."),
            "mob.spawnBatch", new Setting("mob.spawnBatch", Type.INT, List.of(), "Gameplay", false, true, "Batch",
                    "Monsters at a time."));

    private static Map<String, Object> body(String key, Object value) {
        Map<String, Object> changes = new HashMap<>();
        changes.put(key, value);
        return Map.of("changes", changes);
    }

    @Test
    public void tableKeysAreNormalized() {
        assertEquals(Map.of("web.registration", "false"),
                ServerPropertiesRoute.validate(body("web.registration", "False"), TABLE));
        assertEquals(Map.of("mob.spawnBatch", "5"), ServerPropertiesRoute.validate(body("mob.spawnBatch", 5), TABLE));
        Map<String, String> removed = ServerPropertiesRoute.validate(body("mob.spawnBatch", null), TABLE);
        assertTrue(removed.containsKey("mob.spawnBatch"));
        assertNull(removed.get("mob.spawnBatch"));
    }

    @Test
    public void otherKeysAndBadValuesAreRefusedByName() {
        BadRequestException other = assertThrows(BadRequestException.class,
                () -> ServerPropertiesRoute.validate(body("web.serviceKey", "x"), TABLE));
        assertTrue(other.getMessage().contains("web.serviceKey"));
        BadRequestException bad = assertThrows(BadRequestException.class,
                () -> ServerPropertiesRoute.validate(body("mob.spawnBatch", "lots"), TABLE));
        assertTrue(bad.getMessage().contains("mob.spawnBatch"));
        assertThrows(BadRequestException.class, () -> ServerPropertiesRoute.validate(Map.of(), TABLE));
        assertThrows(BadRequestException.class,
                () -> ServerPropertiesRoute.validate(body("web.registration", List.of("true")), TABLE));
    }
}
