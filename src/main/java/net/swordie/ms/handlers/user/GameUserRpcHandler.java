package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.home.Home;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.scripts.ScriptType;

/**
 * The v271 client's GameUser RPC channel (In GAME_USER_RPC). The client keeps one channel object for it (made at
 * 0x14596d440: opcode 0x77e, reply header 0x22b = POTENTIAL_RPC_RESULT, call id -1) and sends each call as
 * int 0x0a1a383a (GameUser), u16 method index ({@link GameUserRpc}), then the method's arguments. A call with
 * call id -1 expects no reply.
 * <p>
 * The Home (My Home) requests come here: Housing_RequestTransferTo (int, the [Go Home] button and hotkey send the
 * user's own id), the visit and friend calls, Housing_ConsumeItem, Housing_RunScript and the subscribe list calls.
 * See easy-setup/quest-status/evidence/home-protocol.md.
 */
public class GameUserRpcHandler {
    private static final Logger log = LogManager.getLogger(GameUserRpcHandler.class);

    public static final int GAME_USER = 0x0a1a383a;
    private static final int HEADER_SIZE = Integer.BYTES + Short.BYTES;

    /**
     * The reply header the client names in a call that wants a reply: POTENTIAL_RPC_RESULT, 560 (0x230) in v272.3
     * (555 was v271's: the v272.3 client's Housing_ActivateFurniture ends 00 01 30 02 and the call id, so no reply
     * went out and sitting never finished).
     */
    private static final int REPLY_HEADER = Short.toUnsignedInt((short) OutHeader.POTENTIAL_RPC_RESULT.getValue());
    private static final int REPLY_STATUS_OK = 0;
    /** GMS 272.3 ends every furniture-use reply with these 4 bytes, all zero. */
    private static final int REPLY_TAIL = 0;
    /** u16 reply header, then the int call id. */
    private static final int REPLY_REQUEST_SIZE = Short.BYTES + Integer.BYTES;

    /**
     * A call that wants a reply ends with its reply header (u16 555) and a 4-byte call id (Housing_ActivateFurniture:
     * long SN, then 00 01, the u16 header and the id). Until the reply comes the client holds its request lock: sitting down
     * then half-happens (the avatar drawn on the seat, the character itself still free and falling). GMS 272.3
     * answers every furniture use (GMS 272.3: sitting, lights, the safe, the clock) after its other
     * packets with POTENTIAL_RPC_RESULT: the call id, status 0, then 4 zero bytes.
     */
    private static void replyIfAsked(Char chr, InPacket tail) {
        if (tail.getUnreadAmount() < REPLY_REQUEST_SIZE) {
            return;
        }
        tail.decodeArr(tail.getUnreadAmount() - REPLY_REQUEST_SIZE);
        int header = Short.toUnsignedInt(tail.decodeShort());
        int callId = tail.decodeInt();
        if (header != REPLY_HEADER) {
            return;
        }
        OutPacket reply = new OutPacket(
                OutHeader.POTENTIAL_RPC_RESULT);
        // the call id as sent (00 00 00 <n>, GMS's layout read from its replies, crashed the client: 5797e77d)
        reply.encodeInt(callId);
        reply.encodeInt(REPLY_STATUS_OK);
        reply.encodeInt(REPLY_TAIL);
        chr.write(reply);
    }

    @Handler(op = InHeader.GAME_USER_RPC)
    public static void handleGameUserRpc(Char chr, InPacket inPacket) {
        if (chr == null || inPacket.getUnreadAmount() < HEADER_SIZE) {
            return;
        }
        int service = inPacket.decodeInt();
        int index = Short.toUnsignedInt(inPacket.decodeShort());
        if (service != GAME_USER) {
            return;
        }
        GameUserRpc method = GameUserRpc.byIndex(index);
        if (method == GameUserRpc.HOUSING_REQUEST_TRANSFER_TO) {
            // The Go Home hotkey and Character Info button use this RPC. Log the actual
            // target to distinguish a missing client request from a rejected transfer.
            int remaining = inPacket.getUnreadAmount();
            if (remaining == 0) {
                log.info("[HomeTransfer] {}: request without target (using self character id {})",
                        chr.getName(), chr.getId());
                Home.requestTransferTo(chr, chr.getId());
            } else if (remaining >= Integer.BYTES) {
                int target = inPacket.decodeInt();
                log.info("[HomeTransfer] {}: target={} character={} user={} trailing={} byte(s)",
                        chr.getName(), target, chr.getId(), chr.getUserId(), inPacket.getUnreadAmount());
                Home.requestTransferTo(chr, target);
            } else {
                log.warn("[HomeTransfer] {}: malformed transfer request with {} bytes",
                        chr.getName(), remaining);
            }
            return;
        }
        if (method == GameUserRpc.HOUSING_CONSUME_ITEM) {
            if (inPacket.getUnreadAmount() == Integer.BYTES) {
                int slot = inPacket.decodeInt();
                log.debug("[GameUser] {}: Housing_ConsumeItem slot {}", chr.getName(), slot);
                Home.consumeItem(chr, slot);
            }
            return;
        }
        if (method == GameUserRpc.HOUSING_RUN_SCRIPT && inPacket.getUnreadAmount() == Integer.BYTES) {
            int action = inPacket.decodeInt();
            if (Home.canManageCaretaker(chr) && !chr.isTalkingToNpc()) {
                if (action == 4) {
                    Home.openCaretakerPanel(chr);
                } else if (action == 1 || action == 2 || action == 7 || action == 8 || action == 9
                        || action == 10) { // 10: Jenny's Call Caretaker (assumed)
                    chr.getScriptManager().startScript(Home.caretakerOf(chr), 0, "homeCaretakerMenu",
                            ScriptType.Npc, "caretakerAction", action);
                } else {
                    // the Home bar's Settings (its action number isn't known yet: every other one opens it)
                    log.info("[GameUser] {}: Housing_RunScript {} (Settings)", chr.getName(), action);
                    chr.getScriptManager().startScript(Home.caretakerOf(chr), 0, "homeSettings",
                            ScriptType.Npc);
                }
            } else {
                log.info("[GameUser] {}: Housing_RunScript {} ignored (not the Home owner with a caretaker, or "
                        + "talking to an NPC)", chr.getName(), action);
            }
            return;
        }
        if (method == GameUserRpc.HOUSING_ACTIVATE_FURNITURE && inPacket.getUnreadAmount() >= Long.BYTES) {
            long sn = inPacket.decodeLong();
            log.info(String.format("[GameUser] %s: Housing_ActivateFurniture %d", chr.getName(), sn));
            Home.activateFurniture(chr, sn);
            replyIfAsked(chr, inPacket);
            return;
        }
        logUnhandled(chr, method, index, inPacket);
    }

    private static void logUnhandled(Char chr, GameUserRpc method, int index, InPacket args) {
        if (method != null && method.name().startsWith("HOUSING_")) {
            log.info(String.format("[GameUser] %s: %s (not implemented yet), args %s",
                    chr.getName(), method.getClientName(), args));
        } else {
            log.debug(String.format("[GameUser] %s: %s, args %s", chr.getName(),
                    method == null ? "method " + index : method.getClientName(), args));
        }
    }
}
