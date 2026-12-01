package net.swordie.ms.client.character.home;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Clicking a furniture that isn't a chair (GameUser Housing_ActivateFurniture). The client only says which furniture
 * (its FurnitureSN); what it does comes from the item's info in Item/Consume/0267.img (resources/data/home-furniture.tsv):
 * <ul>
 *     <li>onInteract furniture_animationOnOff (and _WaitFinish), and type light: the furniture switches to its next
 *     state (lamps on and off, the train set running ...), seen by everyone in the house;</li>
 *     <li>type trunk (Red Iron Mini Safe, Triple Layer Safe): the account storage, as GMS opens it;</li>
 *     <li>type shop_N (Wooden Vending Machine: shop_2672004): shop N;</li>
 *     <li>anything else with an onInteract: scripts/npc/&lt;onInteract&gt;.py when there is one (the Night Sky Crystal
 *     Ball's furniture_2672001, the Espresso Machine's ...);</li>
 *     <li>else a decoration with more than one state shows its next state, and anything left only logs.</li>
 * </ul>
 */
public final class HomeFurniture {
    private static final Logger log = LogManager.getLogger(HomeFurniture.class);

    /**
     * The storage window the safes open: GMS 272.3 (packet capture 2026-11-22, recording-safe, the Red Iron Mini Safe)
     * sends TRUNK_DLG 27 with 0, then opens the storage as "npcTrunk Dummy" (9400940).
     */
    private static final int TRUNK_NPC = 9400940;
    /** The speaker template for a furniture's script windows (the scripts speak as the player). */
    static final int SCRIPT_NPC = 9010000;

    private HomeFurniture() {
    }

    static void interact(Char chr, long sn, int itemId, int objectId) {
        String type = Home.furnitureType(itemId);
        String onInteract = Home.furnitureOnInteract(itemId);
        var sm = chr.getScriptManager();
        if (Home.isScriptLight(itemId)) {
            int state = Home.toggleLight(chr, sn, objectId);
            log.info(String.format("[Home] %s switched light %d (item %d) %s", chr.getName(), sn, itemId,
                    state == 1 ? "on" : "off"));
            return;
        }
        if (onInteract.startsWith("furniture_animationOnOff")
                || ("light".equals(type) && Home.furnitureStates(itemId) > 1)) {
            int state = Home.nextState(chr, sn, objectId);
            log.info(String.format("[Home] %s switched furniture %d (item %d) to state %d", chr.getName(), sn, itemId,
                    state));
            return;
        }
        if (HomeJukebox.isJukebox(itemId)) {
            HomeJukebox.clicked(chr, sn, objectId, itemId);
            if (!chr.isTalkingToNpc()) {
                chr.setTalkingToNpc(true);
                sm.startScript(SCRIPT_NPC, "furniture_jukebox", ScriptType.Npc);
            }
            return;
        }
        if ("trunk".equals(type)) {
            net.swordie.ms.connection.OutPacket check = new net.swordie.ms.connection.OutPacket(
                    net.swordie.ms.handlers.header.OutHeader.TRUNK_DLG);
            check.encodeByte(net.swordie.ms.client.trunk.TrunkType.TrunkRes_TrunkCheckSSN2.getVal());
            check.encodeByte(0);
            chr.write(check);
            sm.openTrunk(TRUNK_NPC);
            return;
        }
        if (type.startsWith("shop_")) {
            try {
                sm.openShop(Integer.parseInt(type.substring("shop_".length())));
            } catch (NumberFormatException e) {
                log.warn("[Home] furniture {} has shop type {}", itemId, type);
            }
            return;
        }
        if (!onInteract.isEmpty() && ScriptManagerImpl.scriptFileExists("npc", onInteract)) {
            if (!chr.isTalkingToNpc()) {
                chr.setTalkingToNpc(true);
                sm.startScript(SCRIPT_NPC, onInteract, ScriptType.Npc);
            }
            return;
        }
        if ("deco".equals(type) && Home.furnitureStates(itemId) > 1) {
            // decorations with more than one state and no other function (the Maple Computer Desk's "one base and
            // three Active states", fish tanks, fireplaces ...: MapleStory Wiki, Home): a click shows the next state
            int state = Home.nextState(chr, sn, objectId);
            log.info(String.format("[Home] %s switched decoration %d (item %d) to state %d", chr.getName(), sn,
                    itemId, state));
            return;
        }
        log.info(String.format("[Home] %s used furniture %d (item %d, type %s, onInteract %s): not in yet",
                chr.getName(), sn, itemId, type, onInteract));
    }
}
