package net.swordie.ms.handlers.boss;

import net.swordie.ms.client.Client;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.world.field.instance.instancehelper.boss.BaldrixInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.FirstAdversaryInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.JupiterInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.LimboInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.LotusV265InstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.MaleficStarInstanceHelper;

/** The First Adversary's client reports (other bosses send them too; they're ignored there). */
public class FirstAdversaryHandler {

    /** v271 0x14545e590: 4 0, 4 pattern key (category * 100000 + pattern), 4 sub attack, 4 attack index. */
    @Handler(op = InHeader.UNKNOWN_OPCODE_661_SINK)
    public static void handlePatternAttackHit(Client c, InPacket inPacket) {
        var chr = c.getChr();
        if (chr == null || chr.getInstance() == null || inPacket.getUnreadAmount() < 12) {
            return;
        }
        inPacket.decodeInt();
        int key = inPacket.decodeInt();
        int sub = inPacket.decodeInt();
        var ih = chr.getInstance().getInstanceHelper();
        if (ih instanceof FirstAdversaryInstanceHelper h) {
            h.onPatternAttackHit(chr, key, sub);
        } else if (ih instanceof LotusV265InstanceHelper lotus && inPacket.getUnreadAmount() >= 4) {
            lotus.onPlayerHit(key, inPacket.decodeInt());
        } else if (ih instanceof LimboInstanceHelper limbo) {
            limbo.onPatternAttackHit(chr, key);
        } else if (ih instanceof BaldrixInstanceHelper baldrix) {
            baldrix.onPatternAttackHit(chr, key, sub);
        } else if (ih instanceof JupiterInstanceHelper jupiter) {
            jupiter.onPatternAttackHit(chr, key, sub);
        }
    }

    /**
     * v271 0x14198a0b0 family: 4 type; type 4 = a field skill used (4 skill, 4 char id); type 0 = a boss object ran
     * one of its event handlers (4 4 4, 4 pattern key, 4 4, 4 user, 32 bytes, 4 object serial, 4 object template,
     * 4 pattern key, 4, 4 handler index, ...): Malefic Star's Essences of Illusion.
     */
    @Handler(op = InHeader.UNKNOWN_OPCODE_1772_SINK)
    public static void handleFieldSetReport(Client c, InPacket inPacket) {
        var chr = c.getChr();
        if (chr == null || chr.getInstance() == null || inPacket.getUnreadAmount() < 8) {
            return;
        }
        int type = inPacket.decodeInt();
        var ih = chr.getInstance().getInstanceHelper();
        if (type == 4 && ih instanceof FirstAdversaryInstanceHelper h) {
            h.onGuardUsed(chr, inPacket.decodeInt());
        } else if (type == 0 && ih instanceof MaleficStarInstanceHelper ms && inPacket.getUnreadAmount() >= 80) {
            inPacket.skip(60);
            int serial = inPacket.decodeInt();
            int template = inPacket.decodeInt();
            inPacket.skip(8);
            ms.onObjectEvent(chr, template, serial, inPacket.decodeInt());
        }
    }

    /** v271 0x141f3d240: 4 type; type 4 = a boss pattern hit (4 pattern key, 4 mob template, 4 mob id, 1). Lotus' gauge. */
    @Handler(op = InHeader.UNKNOWN_OPCODE_1777_SINK)
    public static void handlePatternHitReport(Client c, InPacket inPacket) {
        var chr = c.getChr();
        if (chr == null || chr.getInstance() == null || inPacket.getUnreadAmount() < 17
                || !(chr.getInstance().getInstanceHelper()
                instanceof LotusV265InstanceHelper lotus)) {
            return;
        }
        if (inPacket.decodeInt() != 4) {
            return;
        }
        int key = inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeInt();
        lotus.onPatternHit(key, inPacket.decodeByte());
    }
}
