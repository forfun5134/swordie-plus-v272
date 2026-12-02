package net.swordie.ms.handlers.script;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.AutoAbilityModule;
import net.swordie.ms.client.character.AutoSkillPointModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.events.ItemBurningWindow;
import net.swordie.ms.client.character.union.ChampionRaid;
import net.swordie.ms.client.character.MonsterParkExtreme;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.connection.packet.ScriptMan;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.user.MigrationHandler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.RandomPortal;
import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.client.character.ultima.UltimaTraining;
import net.swordie.ms.client.character.ultima.UltimaReport;
import net.swordie.ms.client.character.ultima.UltimaEvent;
import net.swordie.ms.client.character.ultima.ShadowSupplies;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

public class ScriptHandler {
    private static final int CAMERA_SWITCH_ANSWER = 0x3B; // v272.3 USER_SCRIPT_MESSAGE_ANSWER wire type
    private static final int MYSTIC_FACE_ACCESSORY = 1012331;
    private static final int MYSTIC_EYE_ACCESSORY = 1022148;
    private static final int MYSTIC_EARRINGS = 1032156;
    private static final int VETERAN_CRUSADER_PENDANT = 1122157;
    private static final int MYSTIC_PENDANT = 1122208;
    private static final int VETERAN_CRUSADER_BELT = 1132111;
    private static final int MYSTIC_BELT = 1132182;
    private static final int VETERAN_CRUSADER_SHOULDER = 1152069;
    private static final int SILENT_CRUSADE_TRANSTICKET = 2030026;
    private static final int SILENT_CRUSADE_MASTERY_BOOK = 2430668;
    private static final int APPRENTICE_HUNTER = 3700031;
    private static final int CAPABLE_HUNTER = 3700032;
    private static final int VETERAN_HUNTER = 3700033;
    private static final int SUPERIOR_HUNTER = 3700034;
    private static final int CRUSADER_COINS = 4310029;
    private static final int MYSTERIOUS_AIDE_NPC = 9133402;

    private static final Logger log = LogManager.getLogger();


    @Handler(op = InHeader.USER_SCRIPT_MESSAGE_ANSWER)
    public static void handleUserScriptMessageAnswer(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        ScriptManagerImpl smi = chr.getScriptManager();
        var serverType = inPacket.decodeInt(); // given in type 0 scriptmessage, unused for now
        int wireType = Byte.toUnsignedInt(inPacket.decodeByte());
        // CAMERA_SWITCH runs asynchronously. Its reply can arrive while the next menu or delay is waiting.
        if (wireType == CAMERA_SWITCH_ANSWER) {
            return;
        }
        byte lastType = (byte) NpcMessageType.fromV271(wireType);
        NpcMessageType nmt = smi.getNpcScriptInfo().getMessageType();
        // whether the server itself sent this dialog type (otherwise it's taken from the client)
        boolean serverSentType = nmt != null && smi.isActive(smi.getLastActiveScriptType());
        // a scene's camera move or delay answering late (client 0x143C751E0) is never the answer to an open dialog:
        // taken as one, it would close the line early and the next line would arrive over it
        if (serverSentType && lastType == NpcMessageType.AskIngameDirection.getVal()
                && nmt != NpcMessageType.AskIngameDirection) {
            return;
        }
        if (nmt == null) {
            nmt = lastType < NpcMessageType.values().length
                    ? Arrays.stream(NpcMessageType.values()).filter(n -> n.getVal() == lastType).findAny().orElse(NpcMessageType.None)
                    : NpcMessageType.None;
        }

        // v265 per-type response decoding
        byte action = 0;
        int answer = 0;
        String ans = null;
        switch (nmt) {
            case Say:
            case SayOk:
            case SayNext:
            case SayPrev:
                inPacket.decodeInt();
                inPacket.decodeString();
                action = inPacket.decodeByte();
                break;
            case AskAccept:
            case AskAccept2:
            case AskYesNo:
                action = inPacket.decodeByte();
                break;
            case AskMenu:
            case AskSlideMenu:
            case AskStoryUI:
                action = (byte) (inPacket.decodeByte() > 0 ? 1 : -1);
                if (action > 0) {
                    answer = Math.max(inPacket.decodeInt(), 0);
                }
                break;
            case AskText:
            case AskBoxtext:
                action = (byte) (inPacket.decodeByte() > 0 ? 1 : -1);
                if (action > 0) {
                    ans = inPacket.decodeString();
                }
                break;
            case AskNumber:
            case OnAskNumberUseKeyPad:
                action = (byte) (inPacket.decodeByte() > 0 ? 1 : -1);
                if (action > 0) {
                    answer = (int) Math.max(inPacket.decodeLong(), 0L);
                }
                break;
            case AskAvatar:
            case AskAvatar2:
                action = (byte) (inPacket.decodeByte() > 0 ? 1 : -1);
                if (action > 0) {
                    inPacket.decodeByte(); // Angelic Buster flag (echoed)
                    inPacket.decodeByte();
                    answer = inPacket.decodeByte() & 0xFF; // option index, up to 255 options
                }
                break;
            case AskAvatarZero:
                inPacket.decodeByte();
                action = (byte) (inPacket.decodeByte() > 0 ? 1 : -1);
                if (action > 0) {
                    answer = inPacket.decodeByte();
                }
                break;
            case AskAndroid:
            case AskAndroid2:
                action = (byte) (inPacket.decodeByte() > 0 ? 1 : -1);
                if (action > 0) {
                    answer = inPacket.decodeByte() & 0xFF;
                }
                break;
            case AskPet:
            case AskPetAll:
            case AskActionPetEvolution:
                action = (byte) (inPacket.decodeByte() > 0 ? 1 : -1);
                if (action > 0) {
                    answer = (int) inPacket.decodeLong();
                }
                break;
            case AskAngelicBuster:
                action = inPacket.decodeByte();
                answer = action;
                break;
            case AskSelectMenu:
                action = inPacket.decodeByte();
                answer = inPacket.decodeByte();
                break;
            case PlayMovieClip:
                // 272 0x1459c87e0: one byte, whether the video played; the script goes on either way
                answer = inPacket.decodeByte();
                action = 1;
                break;
            case AskIngameDirection:
                action = inPacket.decodeByte();
                InGameDirectionAsk answerType = InGameDirectionAsk.getByVal(action);
                // a skipped scene's camera moves and delays still answer after the scene has moved on: with no wait
                // open they would end the next scene's first wait at once and send its next dialog over an open one
                if (answerType == null || answerType == InGameDirectionAsk.NOT || !smi.isWaitingForAnswer()) {
                    return;
                }
                if (inPacket.getUnreadAmount() >= 2) {
                    inPacket.decodeByte(); // v271 0x1438626a0: context flag before success
                }
                var activeType = smi.getLastActiveScriptType();
                var directionScript = activeType == null ? null : smi.getScriptInfoByType(activeType);
                if (directionScript != null && directionScript.acceptDirection(answerType,
                        inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() == 1)) {
                    return;
                }
                chr.getScriptManager().handleAction(nmt, (byte) 1, answerType.getVal());
                return;
            case Monologue:
            case ForcedMoveDone:
            case CloseStoryUI:
            case PlayWebVideo:
                action = 1;
                break;
            case SayIllustration:
            case SayDualIllustration:
                // same as Say in v265
                inPacket.decodeInt();
                inPacket.decodeString();
                action = inPacket.decodeByte();
                break;
            case AskYesNoIllustration:
            case AskAcceptIllustration:
            case AskYesNoDualIllustration:
            case AskAcceptDualIllustration:
                action = inPacket.decodeByte();
                break;
            case AskMenuIllustration:
            case AskMenuDualIllustration:
                action = (byte) (inPacket.decodeByte() > 0 ? 1 : -1);
                if (action > 0) {
                    answer = Math.max(inPacket.decodeInt(), 0);
                }
                break;
            default:
                // unknown type: try reading action + optional int
                if (inPacket.getUnreadAmount() >= 1) {
                    action = inPacket.decodeByte();
                }
                if (inPacket.getUnreadAmount() >= 4) {
                    answer = inPacket.decodeInt();
                }
                break;
        }
        // route the answer to the script engine
        if (action == -1 && nmt == NpcMessageType.AskStoryUI && serverSentType) {
            smi.handleAction(nmt, (byte) 1, -1); // closed without a pick: the script asks again
            return;
        }
        if (action == -1) {
            smi.dispose(false);
            return;
        }
        if (nmt == NpcMessageType.AskSlideMenu) {
            // only while a Dimensional Mirror dialog is really open
            if (!serverSentType || chr.getHP() <= 0) {
                smi.dispose(false);
                return;
            }
            if (smi.getNpcScriptInfo().getDlgType() == ScriptMan.SLIDE_MENU_DIMENSIONAL_PORTAL) {
                var portal = DimensionalPortalType.getByVal(answer);
                smi.dispose(false);
                MigrationHandler.warpByDimensionalMirror(chr, portal == null ? null : portal.getMirrorType(), false);
                return;
            }
            var town = DimensionalPortalTownType.getByVal(answer);
            if (town == null) {
                smi.dispose(false);
                return;
            }
            chr.warp(town.getMapID());
            chr.dispose();
        }
        if (ans != null) {
            chr.getScriptManager().handleAction(nmt, action, ans);
        } else {
            chr.getScriptManager().handleAction(nmt, action, answer);
        }
    }

    @Handler(op = InHeader.DIRECTION_NODE_COLLISION)
    public static void handleDirectionNodeCollision(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (chr == null || chr.getField() == null) {
            return;
        }
        Field field = chr.getField();

        int node = inPacket.decodeInt();
        List<String> directionNode = field.getInfo().getDirectionNode(node);
        if (directionNode == null) {
            return;
        }
        int index = chr.getCurrentDirectionNode(node);
        String script = index < directionNode.size() ? directionNode.get(index) : null;
        if (script == null) {
            return;
        }
        chr.increaseCurrentDirectionNode(node);
        chr.getScriptManager().setCurNodeEventEnd(false);
        chr.getScriptManager().startScript(field.getId(), script, ScriptType.Field);
    }

    @Handler(op = InHeader.USER_CONTENTS_MAP_REQUEST)
    public static void handleUserContentsMapRequest(Char chr, InPacket inPacket) {
        // 272 0x14301b2c0/0x14301b4e0/0x14301b700: the Maple Guide's move, only the field id (999999999 for none)
        if (inPacket.getUnreadAmount() < 4) {
            return;
        }
        int fieldId = inPacket.decodeInt();

        boolean special = EtcData.isContentsGuideStoryCard(fieldId);
        Integer requiredLv = EtcData.contentsGuideMoveLevel(fieldId);
        if (requiredLv == null || requiredLv > chr.getLevel()) {
            chr.getOffenseManager().addOffense(String.format("Tried going to %d, requires lv %s. Current lv: %d",
                    fieldId, requiredLv, chr.getLevel()));
            return;
        }

        Field field = chr.getOrCreateFieldByCurrentInstanceType(fieldId);
        if (field == null || net.swordie.ms.constants.FieldConstants.teleportWouldBreak(null, field)) {
            chr.chatMessage("You may not warp to that map.");
            chr.dispose();
            return;
        }
        if (special && chr.getScriptManager() != null) {
            // a story card's map leads back out to where the guide was used (Conference Pavilion's UMFieldOut)
            chr.getScriptManager().setReturnField(chr.getFieldID());
        }
        chr.warp(field);
    }

    public static final short RUN_SCRIPT_STORAGE_ROOM = 112; // 271.5 sent 111
    public static final short RUN_SCRIPT_MENU_STORAGE_ROOM = 113; // 271.5 sent 112
    public static final short RUN_SCRIPT_UNION_CHAMPION_BATTLEGROUND = 17;
    public static final short RUN_SCRIPT_UNION_HELP = 18;
    /** An Operation Ultima window asking for its live-event skills. */
    public static final short RUN_SCRIPT_EVENT_SKILL_WINDOW = 68;
    private static final short RUN_SCRIPT_UNION_COIN = 19;

    @Handler(op = InHeader.USER_RUN_SCRIPT)
    public static void handleUserRunScript(Char chr, InPacket inPacket) {
        // v265 numbers these one lower than SendTypeFromClient (T: 10 monster collection FAQ, 11 platformer exit,
        // 12 damage skin FAQ, 18/19 union raid/coin)
        // every sender writes the type and an int field (6 bytes); at 2, an unsalted 10-byte request read as salt
        inPacket.skipClientSalt(6, 0xFF);
        short type = inPacket.decodeShort();
        if (type == AutoAbilityModule.RUN_SCRIPT_TOGGLE) {
            AutoAbilityModule.toggle(chr);
            return;
        }
        if (type == AutoSkillPointModule.RUN_SCRIPT_TOGGLE) {
            AutoSkillPointModule.toggle(chr);
            return;
        }
        if (type >= EpicDungeon.RUN_REWARD && type <= EpicDungeon.RUN_EXPRESS) {
            // 272 0x14303d970 / 0x14303de60 (Selazar's window), 0x143030680 / 0x143028920 (reward windows)
            EpicDungeon.handleRunScript(chr, type, inPacket);
            return;
        }
        if (type == MonsterParkExtreme.RUN_SCRIPT_WINDOW) {
            // Monster Park Extreme window (272 0x142a72c10): short type + int current field + int button
            int fieldID = inPacket.decodeInt();
            MonsterParkExtreme.handleWindow(chr, fieldID, inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0);
            return;
        }
        if (type == RUN_SCRIPT_STORAGE_ROOM || type == RUN_SCRIPT_MENU_STORAGE_ROOM) {
            // Storage Room buttons, inventory (client 0x145f84e40, type 0x70) and menu (0x1446f8ff0, type 0x71): short type + int
            // current field; GMS v272 sends the menu one as type 113
            int fieldID = inPacket.decodeInt();
            if (chr.getFieldID() == fieldID) {
                if (type == RUN_SCRIPT_MENU_STORAGE_ROOM) {
                    net.swordie.ms.client.character.MenuModule.openStorage(chr,
                            net.swordie.ms.client.character.MenuModule.MENU_STORAGE_NPC);
                } else {
                    net.swordie.ms.client.character.MenuModule.openStorage(chr);
                }
            }
            return;
        }
        if (type == ItemBurningWindow.RUN_SCRIPT_STAGES) {
            ItemBurningWindow.sendStages(chr);
            return;
        }
        if (type == ItemBurningPlus.RUN_SCRIPT_MISSION_GEAR) {
            ItemBurningPlus.sendGear(chr);
            return;
        }
        if (type == RUN_SCRIPT_EVENT_SKILL_WINDOW) {
            // an Operation Ultima window sends this when a row is pressed: type 68, a constant,
            // the window id, then the skill's 0-based index (0 = Attack Power & Magic ATT, 1 = Boss Damage, ...).
            // GMS sends the window's records itself; the Training Report's rows are qrex-gated, so they are re-sent
            // before the dialog, as GMS does after the window opens.
            if (inPacket.getUnreadAmount() >= 8) {
                inPacket.decodeInt();
                int ui = inPacket.decodeInt();
                int row = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
                if (ui == UltimaEvent.TRAINING) {
                    UltimaTraining.refresh(chr);
                    if (row >= 0 && row <= 16) {
                        chr.getScriptManager().startScript(
                                UltimaReport.COUPON_NPC, "ultima_train",
                                ScriptType.Npc, Map.of("slot", row));
                    }
                } else if (ui == ShadowSupplies.WINDOW) {
                    ShadowSupplies.refresh(chr);
                }
            }
            return;
        }
        if (type == RUN_SCRIPT_UNION_COIN) {
            // Legion window Claim Coins (272 0x14483dcc0, button 3008): short type + int current field
            int fieldID = inPacket.decodeInt();
            if (chr.getFieldID() == fieldID && chr.getUnionRaid() != null && chr.getUnion() != null) {
                chr.getUnionRaid().claimCoins(chr);
            }
            return;
        }
        if (type == RUN_SCRIPT_UNION_CHAMPION_BATTLEGROUND) {
            // Legion window Champion Battleground (272 0x14483dcc0, button 3003): short type + int current field
            int fieldID = inPacket.decodeInt();
            if (chr.getFieldID() == fieldID && !chr.isTalkingToNpc() && chr.getHP() > 0) {
                ChampionRaid.enterFromLegion(chr);
            }
            return;
        }
        if (type == RUN_SCRIPT_UNION_HELP) {
            // the Legion window's help button (272 0x14483dcc0, button 1001): short type + int current field
            return;
        }
        if (type == 11) {
            int fieldID = inPacket.decodeInt();
            if (chr.getFieldID() == fieldID && GameConstants.getMaplerunnerField(fieldID) > 0) {
                chr.warp(chr.getOrCreateFieldByCurrentInstanceType(GameConstants.FOREST_OF_TENACITY));
            }
        }
    }

    @Handler(op = InHeader.ENTER_RANDOM_PORTAL_REQUEST)
    public static void handleEnterRandomPortalRequest(Char chr, InPacket inPacket) {
        int portalObjID = inPacket.decodeInt();
        Life life = chr.getField().getLifeByObjectID(portalObjID);
        if (!(life instanceof RandomPortal)) {
            chr.chatMessage("Could not find that portal.");
            return;
        }
        RandomPortal randomPortal = (RandomPortal) life;
        if (randomPortal.getCharID() != chr.getId()) {
            chr.chatMessage("A mysterious force is blocking your way.");
            chr.dispose();
            return;
        }
        RandomPortal.Type type = randomPortal.getAppearType();
        String script = type.getScript();
        chr.dispose();
        chr.getScriptManager().startScript(randomPortal.getAppearType().getVal(), randomPortal.getObjectId(),
                script, ScriptType.Portal);
    }

    @Handler(op = InHeader.LIBRARY_START_SCRIPT)
    public static void handleLibraryStartScript(Char chr, InPacket inPacket) {
        int bookId = inPacket.decodeByte();
        if (chr.getQuestManager().hasQuestCompleted(32662)) {
            int questID = QuestConstants.DIMENSION_LIBRARY + bookId;
            chr.getScriptManager().startScript(questID, "q" + questID + "s", ScriptType.Quest);
        }
    }

    /** Silent Crusade chapter rewards per chapter (tab): item, quantity. */
    private static final int[][][] SILENT_CRUSADE_REWARDS = {
            {{APPRENTICE_HUNTER, 1}, {CRUSADER_COINS, 10}},
            {{CAPABLE_HUNTER, 1}, {ItemConstants.SPELL_TRACE_ID, 100}, {CRUSADER_COINS, 15}},
            {{VETERAN_HUNTER, 1}, {SILENT_CRUSADE_MASTERY_BOOK, 1}, {CRUSADER_COINS, 20}},
            {{SUPERIOR_HUNTER, 1}, {ItemConstants.SPELL_TRACE_ID, 500}, {CRUSADER_COINS, 30}},
    };

    @Handler(op = InHeader.CROSS_HUNTER_COMPLETE_REQUEST)
    public static void handleCrossHunterCompleteRequest(Char chr, InPacket inPacket) {
        short tab = inPacket.decodeShort();
        HashMap<Item, Integer> itemMap = new HashMap<>();

        if (chr.getScriptManager().getQRValue(QuestConstants.SILENT_CRUSADE_WANTED_TAB_1 + tab).contains("r=1")) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to complete Silent Crusade Chapter %d, whilst already having claimed the reward.", chr.getId(), tab + 1));
            chr.dispose();
            return;
        }

        if (tab < 0 || tab >= SILENT_CRUSADE_REWARDS.length) {
            chr.dispose();
            return;
        }
        for (int[] reward : SILENT_CRUSADE_REWARDS[tab]) {
            itemMap.put(ItemData.getItemDeepCopy(reward[0]), reward[1]);
        }

        if (!chr.canHold(new ArrayList<>(itemMap.keySet()))) {
            chr.chatMessage("Please make some space in your inventory.");
            chr.dispose();
            return;
        }

        chr.getScriptManager().setQRValue(QuestConstants.SILENT_CRUSADE_WANTED_TAB_1 + tab, "r=1");
        for (Map.Entry<Item, Integer> entry : itemMap.entrySet()) {
            Item item = entry.getKey();
            item.setQuantity(entry.getValue());
            chr.addItemToInventory(item);
        }
        chr.dispose();
    }

    @Handler(op = InHeader.CROSS_HUNTER_SHOP_REQUEST)
    public static void handleCrossHunterShopRequest(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() == 0) {
            // shop showing
            return;
        }

        short itemIndexInShop = inPacket.decodeShort();
        int itemId = inPacket.decodeInt();
        short itemQuantity = inPacket.decodeShort();

        int crusaderCoin = CRUSADER_COINS;
        List<Integer> coinCostList = Arrays.asList(50, 40, 60, 255, 170, 85, 170, 85, 10);
        List<Integer> itemList = Arrays.asList(VETERAN_CRUSADER_BELT, VETERAN_CRUSADER_SHOULDER, VETERAN_CRUSADER_PENDANT, MYSTIC_FACE_ACCESSORY, MYSTIC_EYE_ACCESSORY, MYSTIC_EARRINGS, MYSTIC_PENDANT, MYSTIC_BELT, SILENT_CRUSADE_TRANSTICKET);

        if (!itemList.contains(itemId)) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to trade an item {%d} that is not in the shop list.", chr.getId(), itemId));

        } else if (itemList.get(itemIndexInShop) != itemId) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to trade an item {%d} that is not in the given position {%d}.", chr.getId(), itemId, itemIndexInShop));

        } else if (ItemConstants.isEquip(itemId) && itemQuantity > 1) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to get a quantity {%d} that is more than 1 Silent Crusade equip {%d}.", chr.getId(), itemQuantity, itemId));

        } else if (itemIndexInShop >= itemList.size()) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to get an item from a shopIndex {%d} that is more than or equal to the amount of items in the shop {%d}.", chr.getId(), itemIndexInShop, itemList.size()));

        } else if (!chr.hasItemCount(crusaderCoin, (coinCostList.get(itemIndexInShop)) * itemQuantity)) {
            chr.chatMessage("You don't have enough Crusader Coins.");

        } else if (!chr.canHoldItem(itemId, 1)) {
            chr.chatMessage("You don't have any inventory space.");

        } else {
            chr.consumeItem(crusaderCoin, coinCostList.get(itemIndexInShop));
            chr.addItemToInventory(itemList.get(itemIndexInShop), 1);
        }
        chr.dispose();
    }

    @Handler(op = InHeader.UI_SCRIPT_REQUEST)
    public static void handleUiScriptRequest(Char chr, InPacket inPacket) {
        short typeVal = inPacket.decodeShort();
        int fieldID = inPacket.decodeInt();
        // No normal script: use a self-made one
        UiScript us = UiScript.getByVal(typeVal);
        if (us == null) {
            log.error("Unknown UiScript " + typeVal);
            return;
        }
        switch (us) {
            case UnionRaidStart:
                //chr.getScriptManager().startScript(9010106, "unionRaid_IN", ScriptType.Npc);
                chr.getScriptManager().createQuestWithQRValue(QuestConstants.UNION_MAP, "map=" + chr.getFieldID());
                if (chr.getUnionRaid() != null) {
                    chr.getUnionRaid().enter(chr);
                }
                break;
            case FamiliarHelp:

                chr.getScriptManager().startScript(MYSTERIOUS_AIDE_NPC, -1, "familiar_help", ScriptType.Npc);
                break;
            default:
                log.error("Unhandled UiScript " + us);
        }
    }

    @Handler(op = InHeader.GOLLUX_MINI_MAP_LEAVE_REQUEST)
    public static void handleGolluxMiniMapLeaveRequest(Char chr, InPacket inPacket) {
        // the mini map's Leave button: solo players too (a solo player in a Gollux map whose portals are still
        // closed has no other way out)
        if (chr.isTalkingToNpc()) {
            return;
        }
        chr.getScriptManager().startScript(0, "GiantBossQuit1", ScriptType.Portal);
    }
}
