package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.events.SpecterBlast;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.mob.Mob;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The RP Dungeon (Specter Blast) windows' requests (272 client). Until a live test
 * confirms what each value means they are logged with their Verified layouts; the ping is accepted quietly.
 */
public final class SpecterBlastHandler {

    private static final Logger log = LogManager.getLogger(SpecterBlastHandler.class);

    private SpecterBlastHandler() {
    }

    @Handler(op = InHeader.RP_DUNGEON_PING)
    public static void handlePing(Char chr, InPacket inPacket) {
        // once a minute from the field: nothing to answer
    }

    @Handler(op = InHeader.RP_DUNGEON_PICK)
    public static void handlePick(Char chr, InPacket inPacket) {
        int value = inPacket.decodeInt();
        log.info("[SpecterBlast] {} Champ Select pick value={}", chr.getName(), value);
        SpecterBlast.pick(chr, value);
    }

    /** Window 1805's random-matching Select (0x141b5d990): 4 (0x141b5deb0, written as 0), 4 champion. */
    @Handler(op = InHeader.RP_DUNGEON_SELECT)
    public static void handleSelect(Char chr, InPacket inPacket) {
        int first = inPacket.getUnreadAmount() >= 8 ? inPacket.decodeInt() : 0;
        int value = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : first;
        log.info("[SpecterBlast] {} Character Select confirm {} / {}", chr.getName(), first, value);
        SpecterBlast.confirm(chr, value);
    }

    @Handler(op = InHeader.RP_DUNGEON_MOB_HIT)
    public static void handleMobHit(Char chr, InPacket inPacket) {
        int mobObjId = inPacket.decodeInt();
        if (chr.getField().getLifeByObjectID(mobObjId) instanceof Mob mob) {
            SpecterBlast.onMobHit(chr, mob);
        }
    }

    @Handler(op = InHeader.RP_DUNGEON_KEY_SETTING)
    public static void handleKeys(Char chr, InPacket inPacket) {
        log.info("[SpecterBlast] {} key setting, {} bytes", chr.getName(), inPacket.getUnreadAmount());
    }
}
