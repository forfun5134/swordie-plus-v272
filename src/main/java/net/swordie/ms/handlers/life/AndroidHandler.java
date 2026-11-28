package net.swordie.ms.handlers.life;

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
