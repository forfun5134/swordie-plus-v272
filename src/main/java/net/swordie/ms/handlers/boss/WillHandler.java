package net.swordie.ms.handlers.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.mob.boss.will.WillModule;
import net.swordie.ms.util.Rect;

public class WillHandler {

    @Handler(op = InHeader.WILL_MOONLIGHT_REQUEST)
    public static void handleWillMoonlightRequest(Char chr, InPacket inPacket) {
        var bossInfo = chr.getBossInfo();
        int phase = BossConstants.getWillPhase(chr.getField().getId());
        if (!bossInfo.canUseMoonlight(phase)) {
            chr.chatMessage("You cannot use Moonlight yet.");
            return;
        }

        switch (phase) {
            case 1:
                // give short iframe
                var tsm = chr.getTemporaryStatManager();
                var opt = new Option(1, 0, 3);
                tsm.putCharacterStatValue(CharacterTemporaryStat.IndieNotDamaged, opt);
                tsm.sendSetStatPacket();
                WillModule.moonlightCrossing(chr);
                break;
            case 2:
                chr.getBossInfo().setWillPotionUseTime(System.currentTimeMillis() + BossConstants.WILL_P2_MOONLIGHT_TIME);
                break;
            case 3:
                break;
            default:
                chr.chatMessage("Unhandled Moonlight map: " + chr.getField().getId());
        }

        bossInfo.onMoonlightUse(phase);
    }

    @Handler(op = InHeader.WILL_EYE_ORB_HIT)
    public static void handleWillEyeOrbHit(Char chr, InPacket inPacket) {
        if (!chr.getTemporaryStatManager().isInvincible()) {
            chr.getBossInfo().addMoonlight(-3);
        }
    }

    @Handler(op = InHeader.WILL_WEB_HIT)
    public static void handleWillWebHit(Char chr, InPacket inPacket) {
        var webId = inPacket.decodeInt();
        inPacket.decodeByte();
        inPacket.decodeInt();
        var bossInfo = chr.getBossInfo();
        if (bossInfo.hasWebCleanse() && WillModule.removeWeb(chr.getField(), webId)) {
            bossInfo.useWebCleanse();
        }
    }

    @Handler(op = InHeader.WILL_INFECTION_HIT)
    public static void handleWillInfectionHit(Char chr, InPacket inPacket) {
        if (chr.getTemporaryStatManager().isInvincible()) {
            return;
        }

        var infectionId = inPacket.decodeInt();
        var myPos = inPacket.decodePositionInt();
        var myInfection = chr.getBossInfo().getWillInfection();

        var explosionPos = inPacket.decodePositionInt();
        var explosionRect = explosionPos.getRectAround(new Rect(-140, -140, 140, 140));


        if ((myInfection == null || myInfection.getObjectId() != infectionId) && explosionRect.hasPositionInside(myPos)) {
            chr.damagePerc(44);
        }
    }
}
