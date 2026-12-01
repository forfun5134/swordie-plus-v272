package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.events.SpecterBlast;
import net.swordie.ms.world.field.instance.instancehelper.events.SpecterBlastInstanceHelper;
import net.swordie.ms.client.character.HyperBlink;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.ChampionRaid;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.world.field.instance.instancehelper.arcane.ArcaneInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.epic.AnglerCompanyInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon;
import net.swordie.ms.world.field.instance.instancehelper.epic.HighMountainInstanceHelper;

public class SpecialGameExitHandler {

    public static final int TYPE_LEGION_RAID = 2;
    public static final int TYPE_SPIRIT_SAVIOR = 3;

    /**
     * The exit button of special fields (client 0x1440710a0): int type (2 Legion Raid, 3 Spirit Savior), int map.
     * The Legion Raid keeps the dragon's HP and the coins earned; its maps return to the coin exit maps
     * (921172000 -> 921172200, 921172100 -> 921172201).
     */
    @Handler(op = InHeader.SPECIAL_GAME_EXIT)
    public static void handleSpecialGameExit(Char chr, InPacket inPacket) {
        int type = inPacket.decodeInt();
        int fieldId = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : chr.getFieldID();
        if (HyperBlink.inHat(chr)) {
            HyperBlink.leave(chr);
            return;
        }
        // High Mountain's exit button (Etc.wz ExitButton 354-363; the client sends the field type here): out to the
        // save zone, the week's progress stays
        if (chr.getInstance() != null && chr.getInstance().getInstanceHelper()
                instanceof HighMountainInstanceHelper) {
            chr.getScriptManager().warpInstanceOut(
                    EpicDungeon.HM_SAVE_ZONE, 0);
            return;
        }
        // the Angler Company's (ExitButton 372-375, 384, 388): out to its exit, the week's progress stays
        if (chr.getInstance() != null && chr.getInstance().getInstanceHelper()
                instanceof AnglerCompanyInstanceHelper) {
            chr.getScriptManager().warpInstanceOut(
                    EpicDungeon.ANGLER_SAVE_ZONE, 0);
            return;
        }
        // the Arcane River games' (Erda Spectrum 5 / 220, 222; Spirit Savior 3 / 168; Hungry Muto 13 / 148; Midnight
        // Chaser 12 / 318; Esfera Guardian 12 / 282; Ranheim Defense 12 / 286 - 272.3 sender 0x144b3e8a0 sends the
        // field type, not the map): out to the game's exit map, the run is lost
        if (chr.getInstance() != null && chr.getInstance().getInstanceHelper()
                instanceof ArcaneInstanceHelper arcane && arcane.leave(chr)) {
            return;
        }
        // Specter Blast's Leave button (the client sends 12 and the field type, 482-484): out to Escape, the run ends
        if (chr.getInstance() != null && chr.getInstance().getInstanceHelper()
                instanceof SpecterBlastInstanceHelper) {
            SpecterBlast.leave(chr);
            chr.getScriptManager().warpInstanceOut(SpecterBlastInstanceHelper.ESCAPE, 0);
            return;
        }
        // the Legion Raid's Retreat sends its field type (155), not the map
        if (type == TYPE_LEGION_RAID && chr.getField() != null && FieldConstants.isUnionRaidField(chr.getFieldID())
                && chr.getUnionRaid() != null) {
            chr.getUnionRaid().retreat(chr);
            return;
        }
        // the Champion Raid's (ExitButton 409; the client sends the field type): the run ends, out to its exit
        if (ChampionRaid.leave(chr)) {
            return;
        }
        if (chr.getField() == null || fieldId != chr.getFieldID()) {
            chr.dispose();
            return;
        }
        if (type == TYPE_LEGION_RAID && FieldConstants.isUnionRaidField(fieldId) && chr.getUnionRaid() != null) {
            chr.getUnionRaid().retreat(chr);
            return;
        }
        int ret = chr.getField().getInfo() == null ? 0 : chr.getField().getInfo().getReturnMap();
        if (type == TYPE_SPIRIT_SAVIOR && ret > 0 && ret != fieldId) {
            if (chr.getInstance() != null) {
                chr.getScriptManager().warpInstanceOut(ret, 0);
            } else {
                chr.warp(ret);
            }
            return;
        }
        chr.dispose();
    }
}
