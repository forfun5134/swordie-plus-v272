package net.swordie.ms.connection.packet;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.loaders.NpcData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A scene NPC a script spawns: it walks when Npc.wz gives it forceMove and faces the way the scene sets. GMS: the
 * Explorer lying beside the player in the Warden's oath scene, facing right (gms-1113-v272-lethe-skip-arcane 2022
 * Channel 1 20:28:36.101); the Halflinger villagers that do not walk in the Henesys scene (2234 Channel 1 22:40:39.731).
 */
public class SceneNpcGoldenTest {

    private static final int EXPLORER = 3007127;
    private static final int RINA = 3007136;
    private static final int EXPLORER_OBJECT_ID = 0x02DCAD27;
    private static final int EXPLORER_FOOTHOLD = 15;
    private static final int HALF_RANGE = 50;

    private static Npc sceneNpc(int template, int x, int y, boolean faceLeft, int foothold) {
        Npc npc = new Npc(template);
        npc.setObjectId(EXPLORER_OBJECT_ID);
        npc.setFlip(!faceLeft);
        npc.setMove(template == EXPLORER);
        npc.setPosition(new Position(x, y));
        npc.setCy(y);
        npc.setRx0(x - HALF_RANGE);
        npc.setRx1(x + HALF_RANGE);
        npc.setFh(foothold);
        return npc;
    }

    @Test
    public void theExplorerWalksAndFacesRight() {
        PacketBytes.assertBytes("5A07 27ADDC02 97E22D00 E8FE 5A00 FFFFFFFF FFFFFFFF 01 00 0F00 B6FE 1AFF 5A00 5A00 01"
                        + " 00000000 00000000 00 FFFFFFFF 0040E0FD3B374F01 00000000 00000000 00000000 0000 00 00",
                NpcPool.npcEnterField(sceneNpc(EXPLORER, -280, 90, false, EXPLORER_FOOTHOLD)));
    }

    @Test
    public void onlyForceMoveNpcsWalk() {
        GameDataAssume.wz();
        WzFile npcWz = new WzFile(ServerConstants.WZ_DIR + "/Npc.wz");
        assertTrue(NpcData.fromWz(npcWz.getChild(EXPLORER + ".img")).isForceMove());
        assertFalse(NpcData.fromWz(npcWz.getChild(RINA + ".img")).isForceMove());
    }
}
