package net.swordie.ms.handlers;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.partyquests.towerofoz.OzTowerModule;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.field.FieldBuffRulePacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.OzConstants;
import net.swordie.ms.handlers.header.InHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.Map;

public class FieldHandler {
    private static final int GOO_RUINS_EXIT_FIELD = 867155800;

    private static final Logger log = LogManager.getLogger();

    /** The client's empty notice after it loaded a field; GMS answers with the field's tag values (none on GMS v272). */
    /** The client's timer window asks for its state every few seconds (4 timer type); GMS answers each one. */
    @Handler(op = InHeader.USER_TIMER_REQ)
    public static void handleUserTimerRequest(Char chr, InPacket inPacket) {
        if (inPacket.decodeInt() != 1) {
            return;
        }
        if (FieldConstants.isTowerOfOzField(chr.getFieldID()) && chr.getInstance() != null) {
            chr.sendInstanceClock(chr.getInstance());
        } else if (chr.getFieldID() == OzConstants.OZ_LOBBY) {
            OzTowerModule.updateOzTimer(chr);
        }
    }

    @Handler(op = InHeader.UNKNOWN_OPCODE_1342_SINK)
    public static void handleFieldLoadedNotice(Char chr, InPacket inPacket) {
        chr.write(FieldPacket.fieldTagIntInit(Map.of()));
    }

    @Handler(op = InHeader.BROADCAST_EFFECT_TO_SPLIT)
    public static void handleBroadcastEffectToSplit(Char chr, InPacket inPacket) {
        String effectPath = inPacket.decodeString();
        int duration = inPacket.decodeInt();
        int option = inPacket.decodeInt();
    }

    @Handler(op = InHeader.BROADCAST_ONE_TIME_ACTION_TO_SPLIT)
    public static void handleBroadcastOneTimeActionToSplit(Char chr, InPacket inPacket) {
        int action = inPacket.decodeInt();
        int duration = inPacket.decodeInt();
    }

    @Handler(op = InHeader.FIELD_BUFF_RULE_ACK)
    public static void handleFieldBuffRuleAck(Char chr, InPacket inPacket) {
        chr.write(FieldBuffRulePacket.ackResult());
    }

    @Handler(op = InHeader.LEAVE_BUTTON_PRESSED)
    public static void leaveFieldButtonPressed(Char chr, InPacket inPacket){
        if(chr == null) return; //logged out
        if(FieldConstants.isGooExplorationField(chr.getFieldID())){
            chr.getScriptManager().warpInstanceOut(GOO_RUINS_EXIT_FIELD);
        }
    }
}
