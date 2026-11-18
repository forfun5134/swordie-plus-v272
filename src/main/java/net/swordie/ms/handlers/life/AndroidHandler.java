package net.swordie.ms.handlers.life;

import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.AndroidPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.enums.AndroidLookRequestType;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.android.Android;
import net.swordie.ms.life.movement.MovementInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AndroidHandler {

    private static final Logger log = LogManager.getLogger();


    @Handler(op = InHeader.ANDROID_LOOK_REQUEST)
    public static void handleAndroidLookRequest(Char chr, InPacket inPacket) {
        AndroidLookRequestType type = AndroidLookRequestType.getByValue(inPacket.decodeInt());
        if (type != AndroidLookRequestType.OtherLook) {
            return;
        }
        Char owner = chr.getField().getCharByID(inPacket.decodeInt());
        if (owner == null) {
            return;
        }
        chr.write(AndroidPacket.otherLook(owner.getId(), owner.getAvatarData().getAvatarLook()));
    }

    @Handler(op = InHeader.ANDROID_MOVE)
    public static void handleAndroidMove(Char chr, InPacket inPacket) {
        Android android = chr.getAndroid();
        if (android == null) {
            return;
        }
        inPacket.decodeInt(); // idk what, but is != 0 if this[48]
        MovementInfo mi = new MovementInfo(inPacket);
        mi.applyTo(android);
        chr.getField().broadcastPacket(AndroidPacket.move(android, mi), chr);
    }

    /**
     * SHOP button of the Android tab (equipment window): char id, 2, x, y. Officially it opens a general store through a
     * shop-capable android with a Heart; here it opens the Regular Shop of @shop.
     */
    @Handler(op = InHeader.USER_QUICK_MOVE_SCRIPT)
    public static void handleAndroidShopButton(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() == 4) {
            // a Quick Move entry click: one int, the entry's code. GMS v272 sends it only from the town list (13 clicks
            // in the v272 logs, all 4 bytes, each after a 1814-byte town list), so useQuickMove takes only entries
            // the current map offers; the android SHOP button below is longer and keeps its own android check
            int code = inPacket.decodeInt();
            var qmi = net.swordie.ms.constants.GameConstants.getQuickMoveInfos().stream()
                    .filter(info -> info.getV265Code() == code).findFirst().orElse(null);
            if (qmi == null) {
                chr.dispose();
                return;
            }
            net.swordie.ms.handlers.user.MigrationHandler.useQuickMove(chr, qmi);
            return;
        }
        if (chr.getAndroid() == null || chr.getShop() != null || chr.isTalkingToNpc()) {
            chr.dispose();
            return;
        }
        chr.getScriptManager().openShop(GameConstants.COLLECTOR_NPC);
    }

    /**
     * The client plays one of its Android's actions (e.g. an idle animation); relay it so the other players in the map
     * see it too.
     */
    @Handler(op = InHeader.ANDROID_ACTION_SET)
    public static void handleAndroidActionSet(Char chr, InPacket inPacket) {
        Android android = chr.getAndroid();
        if (android == null || chr.getField() == null) {
            return;
        }
        int action = inPacket.decodeByte();
        int randomKey = inPacket.decodeByte();
        chr.getField().broadcastPacket(AndroidPacket.actionSet(android, action, randomKey), chr);
    }
}
