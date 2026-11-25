package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharState;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.Field;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Map.wz illuminantCluster launchers (Sellas and the event maps): Up arrow on an object sends
 * ILLUMINANT_CLUSTER_REQUEST (272 0x1438e3d70: 4 char id, S object name); the client moves nobody until the server
 * answers ILLUMINANT_CLUSTER_RESULT (0x1438e3de0 -> 0x1431f39f0). GMS answers every request 50 ms later with result 0, to
 * the whole map, the launcher's own id in it (gms-1112-v272-friend1112 6.txt: requests 18:26:24.129, 18:27:56.893 ... each
 * answered at +50 ms; the 1111 logs hold other players' launches with their ids). The logs hold no -9999 and every map's cooldown
 * is 0, so the cooldown refusal is inferred from the client: -9999 shows the cooldown notice (StringPool 0x319f), sent to
 * the requester only.
 */
public class IlluminantClusterHandler {
    public static final int RESULT_LAUNCH = 0;
    public static final int RESULT_COOLDOWN = -9999;

    /** one launcher of a map */
    public record Cluster(int cooldownMs) {
    }

    /** map id to object name to its Map.wz data (resources/data/illuminant-clusters.tsv) */
    private static final Supplier<Map<Integer, Map<String, Cluster>>> CLUSTERS = DataTable.cached("illuminant-clusters", t -> {
        Map<Integer, Map<String, Cluster>> res = new HashMap<>();
        for (var r : t.rows()) {
            res.computeIfAbsent(r.i("map"), k -> new HashMap<>()).put(r.str("object"), new Cluster(r.i("cooldown", 0)));
        }
        return res;
    });

    /** char id's last launch (ms) per object name */
    private static final CharState.Key<Map<String, Long>> LAST_LAUNCH = CharState.key();

    /** The launcher's object in this map, or null. */
    public static Cluster cluster(int fieldId, String objectName) {
        Map<String, Cluster> objects = CLUSTERS.get().get(fieldId);
        return objects == null ? null : objects.get(objectName);
    }

    @Handler(op = InHeader.ILLUMINANT_CLUSTER_REQUEST)
    public static void handleRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        if (field == null || inPacket.getUnreadAmount() < 6) {
            return;
        }
        int charId = inPacket.decodeInt();
        String objectName = inPacket.decodeString();
        Cluster cluster = cluster(field.getId(), objectName);
        if (charId != chr.getId() || cluster == null) {
            return; // not this character's, or not an object of this map's Map.wz
        }
        long now = System.currentTimeMillis();
        Map<String, Long> last = CharState.kept(chr.getId()).computeIfAbsent(LAST_LAUNCH, HashMap::new);
        Long before = last.get(objectName);
        if (cluster.cooldownMs() > 0 && before != null && now - before < cluster.cooldownMs()) {
            chr.write(UserLocal.illuminantClusterResult(RESULT_COOLDOWN, charId, objectName));
            return;
        }
        last.put(objectName, now);
        field.broadcastPacket(UserLocal.illuminantClusterResult(RESULT_LAUNCH, charId, objectName));
    }
}
