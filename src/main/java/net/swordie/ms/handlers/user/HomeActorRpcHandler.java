package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.home.Home;
import net.swordie.ms.client.character.home.HomeActors;
import net.swordie.ms.connection.InPacket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Decodes the RPCs the client calls on a Home's actors (ActorRpcHandler) and hands their values to Home. */
public class HomeActorRpcHandler {
    private static final Logger log = LogManager.getLogger(HomeActorRpcHandler.class);

    /** int grid key, int x, int y, bool flip. */
    private static final int FURNITURE_STATUS_SIZE = 3 * Integer.BYTES + 1;
    /** long FurnitureSN, then the furniture status. */
    private static final int INSTALL_SIZE = Long.BYTES + FURNITURE_STATUS_SIZE;

    public static void handle(Char chr, int objectId, int rpc, byte[] args) { // source-rules: ok the actor RPC args arrive as a length-prefixed blob; this handler is where they are decoded
        boolean controller = Home.isController(objectId);
        boolean piece = Home.isPiece(objectId);
        InPacket in = new InPacket(args); // source-rules: ok the actor RPC args arrive as a length-prefixed blob; this handler is where they are decoded
        int size = args.length;
        String dump = in.toString();
        try {
            if (controller && rpc == HomeActors.RPC_SET_CONSTRUCTION_INFO) {
                // int template, varint count, (int part group key, int item) per pair
                int template = in.decodeInt();
                int count = in.decodeCompactInt();
                Map<Integer, Integer> picks = new HashMap<>();
                for (int i = 0; i < count; i++) {
                    int key = in.decodeInt();
                    picks.put(key, in.decodeInt());
                }
                Home.setConstructionInfo(chr, template, picks);
            } else if (controller && rpc == HomeActors.RPC_REQUEST_SHOPPING_AND_COLLECTION_INFO) {
                Home.sendShoppingAndCollectionInfo(chr, objectId);
            } else if (rpc == HomeActors.RPC_COLLECT_SHOPPING) {
                if (size == 0 && controller) {
                    Home.requestCollectShopping(chr, objectId);
                }
            } else if (controller && rpc == HomeActors.RPC_REQUEST_SHOPPING) {
                Home.startShopping(chr, decodeZigzagAscii(in));
            } else if (piece && rpc == HomeActors.RPC_UPDATE_FURNITURE_STATUS) {
                if (size >= FURNITURE_STATUS_SIZE) {
                    Home.updateFurnitureStatus(chr, objectId, in.decodeInt(), in.decodeInt(), in.decodeInt(),
                            in.decodeByte() != 0);
                }
            } else if (piece && rpc == HomeActors.RPC_MOVE_TO_INVENTORY) {
                Home.moveToInventory(chr, objectId);
            } else if (controller && rpc == HomeActors.RPC_STORE_ALL_FURNITURE) {
                Home.storeAllPlaced(chr);
            } else if (controller && rpc == HomeActors.RPC_DELETE_FURNITURE && size >= Long.BYTES) {
                Home.deleteFurniture(chr, in.decodeLong());
            } else if (controller && rpc == HomeActors.RPC_INSTALL_FURNITURE) {
                if (size >= INSTALL_SIZE) {
                    Home.installFurniture(chr, in.decodeLong(), in.decodeInt(), in.decodeInt(), in.decodeInt(),
                            in.decodeByte() != 0);
                }
            } else if (controller && rpc == HomeActors.RPC_REQUEST_COLLECTION_REWARD) {
                // the collection's name as a u16-length wide string, then int reward index
                int length = Short.toUnsignedInt(in.decodeShort());
                String name = new String(in.decodeArr(length * 2), StandardCharsets.UTF_16LE);
                Home.claimCollectionReward(chr, name, in.decodeInt());
            } else {
                log.info(String.format("[Home] %s: RPC %d on Home actor %d (not implemented yet), args %s",
                        chr.getName(), rpc, objectId, dump));
            }
        } catch (IndexOutOfBoundsException e) {
            log.warn(String.format("[Home] %s: RPC %d on Home actor %d too short: %s", chr.getName(), rpc, objectId,
                    dump));
        } finally {
            in.release();
        }
    }

    /** The shopping pack key: a byte holding the length shifted left by one, then that many ASCII bytes. */
    private static String decodeZigzagAscii(InPacket in) {
        if (in.getUnreadAmount() == 0) {
            return null;
        }
        int length = (in.decodeByte() & 0xFF) >> 1;
        return in.getUnreadAmount() >= length ? new String(in.decodeArr(length), StandardCharsets.US_ASCII) : null;
    }
}
