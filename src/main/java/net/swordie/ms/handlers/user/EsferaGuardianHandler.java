package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.FieldAttackObj;
import net.swordie.ms.world.field.instance.instancehelper.arcane.EsferaGuardianInstanceHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Esfera Guardian's turret fired (272.3 sender 0x143964a10, sent by the rider on the key press: 0x1418d6ad0 ->
 * 0x1439623b0 -> 0x143962980): int object id, int rider char id, int action (4 + the turret's attack: 4 Erda Shell
 * (A), 5 Super Erda Shell (S)), byte. GMS takes the shell's Erda on firing, hit or miss; the shell's attack comes only
 * when it hits. Seen: 5E 42 0F 00 02 00 00 00 04 00 00 00 01 for each A (console-20261127-0909.log).
 */
public class EsferaGuardianHandler {
    private static final Logger log = LogManager.getLogger(EsferaGuardianHandler.class);

    @Handler(op = InHeader.ESFERA_GUARDIAN_REQUEST)
    public static void handleEsferaGuardianRequest(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 12) {
            return;
        }
        int objectId = inPacket.decodeInt();
        int riderId = inPacket.decodeInt();
        int action = inPacket.decodeInt();
        var inst = chr.getInstance();
        if (riderId != chr.getId() || inst == null
                || !(inst.getInstanceHelper() instanceof EsferaGuardianInstanceHelper eg)) {
            return;
        }
        // only the turret kept for this player
        if (chr.getField() == null || !(chr.getField().getLifeByObjectID(objectId) instanceof FieldAttackObj turret)
                || turret.getReserveID() != chr.getId()) {
            return;
        }
        if (!eg.turretFired(chr, action)) {
            log.debug(String.format("[EsferaGuardian] %s turret %d action %d: nothing paid", chr.getName(), objectId,
                    action));
        }
    }
}
