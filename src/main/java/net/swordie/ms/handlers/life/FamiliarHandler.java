package net.swordie.ms.handlers.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.familiar.FamiliarCodexUpdateMask;
import net.swordie.ms.client.character.familiar.FamiliarModifiedMask;
import net.swordie.ms.client.character.familiar.FamiliarPolicy;
import net.swordie.ms.client.character.familiar.FamiliarPresets;
import net.swordie.ms.client.character.familiar.FamiliarModifiedType;
import net.swordie.ms.client.character.familiar.FamiliarProgression;
import net.swordie.ms.client.character.familiar.FamiliarSkillTarget;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.CFamiliar;
import net.swordie.ms.connection.packet.ShopDlg;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.life.modules.FamiliarHandlerModule;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.life.movement.MovementInfo;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.NpcData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.shop.NpcShopDlg;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

public class FamiliarHandler {
    private static final int RORO_NPC = 9133404;

    private static final Logger log = LogManager.getLogger();


    @Handler(op = InHeader.FAMILIAR_ADD_REQUEST)
    public static void handleFamiliarAddRequest(Char chr, InPacket inPacket) {
        if (HeroicRules.type(chr).isHeroic() && inPacket.getUnreadAmount() < 14) {
            chr.dispose();
            return;
        }
        int tick=inPacket.decodeInt();
        short slot = inPacket.decodeShort();
        int itemID = inPacket.decodeInt();
        int amountConsumed = inPacket.decodeInt(); // Amount of Familiars used
        if(FamiliarPolicy.officialLike(chr)) {
            var result=FamiliarProgression.register(chr,slot,itemID,amountConsumed,tick);
            if(result!=FamiliarProgression.Result.SUCCESS)
                chr.chatMessage("The Familiar Card could not be registered. Check its quantity, expiration and available Familiar slots.");
            chr.dispose();return;
        }
        Item item = chr.getConsumeInventory().getItemBySlot(slot);

        if (item == null || item.getItemId() != itemID || !ItemConstants.isFamiliar(itemID) || !chr.hasItemCount(itemID, amountConsumed)) {
            chr.chatMessage("Could not find that item.");
            chr.getOffenseManager().addOffense(String.format("Character %d tried to add a familiar it doesn't have. (item id %d)", chr.getId(), itemID));
            chr.dispose();
            return;
        }

        var cardInfo = ItemData.getItemInfoByID(item.getItemId());
        if (cardInfo == null) {
            chr.dispose();
            return;
        }
        var familiarId = cardInfo.getFamiliarId();
        var grade = cardInfo.getGrade();
        // the codex only has room for its familiar slots (5 more per Familiar Slot Expansion Coupon)
        var fcm0 = chr.getFamiliarCodexManager();
        int room = fcm0.getFamiliarSlots() - fcm0.getFamiliars().size();
        if (room <= 0) {
            chr.chatMessage("Your Familiar slots are full. Extract familiars or use a Familiar Slot Expansion Coupon.");
            chr.dispose();
            return;
        }
        amountConsumed = Math.min(amountConsumed, room);
        if (familiarId == 0 && !ItemConstants.isFauxmiliarCard(itemID)) {
            chr.chatMessage("That card has no familiar.");
            chr.dispose();
            return;
        }

        List<Familiar> familiars = new ArrayList<>();
        for (int i = 0; i < amountConsumed; i++) {
            if (ItemConstants.isFauxmiliarCard(itemID)) {
                if (itemID == ItemConstants.SUSPICIOUS_FAUXMILIAR_FAMILIAR) {
                    familiarId = 9963000; // hardcode-ok
                } else {
                    familiarId = 9963001; // hardcode-ok
                }
            }

            if (familiarId == 0) {
                continue;
            }
            var familiar = new Familiar(familiarId, "", chr, grade);
            chr.addFamiliar(familiar);
            familiars.add(familiar);
        }
        chr.consumeItem(item, amountConsumed);
        fcm0.updateForClient(FamiliarCodexUpdateMask.FamiliarCount.getVal());
        chr.write(UserLocal.familiarAddResult(familiars));
        chr.write(UserLocal.familiarBadgeAddResult(chr));
    }

    @Handler(op = InHeader.FAMILIAR_SUMMON_REQUEST)
    public static void handleFamiliarSummonRequest(Char chr, InPacket inPacket) {
        boolean summon = inPacket.decodeByte() != 0; // summon | remove

        // GMS starts the skill's 1 s cooldown (Skill.wz) and releases the request lock the client set (0x14551c4f0)
        // before the familiars come or go, on a summon and on a recall alike
        chr.setSkillCooldown(GameConstants.SUMMON_FAMILIARS_SKILL, 1);
        chr.write(WvsContext.exclRequest());
        if (summon) {
            chr.summonFamiliars();
        } else {
            chr.banishFamiliars();
        }
    }

    @Handler(op = InHeader.FAMILIAR_EDIT_REQUEST)
    public static void handleFamiliarEditRequest(Char chr, InPacket inPacket) {
        var type = inPacket.decodeByte();
        var famModifiedRequest = FamiliarModifiedType.byVal(type);

        if (famModifiedRequest == FamiliarModifiedType.SelectPreset
                || famModifiedRequest == FamiliarModifiedType.SetPresetFamiliars
                || famModifiedRequest == FamiliarModifiedType.SetBadge) {
            handlePresetEdit(chr, famModifiedRequest, inPacket);
            return;
        }
        if (famModifiedRequest == FamiliarModifiedType.MysticFrontier) {
            // Mystic Frontier (the familiar expedition board: dice, Action Points, weekly expeditions), 17 sub-types
            // logged so the board's flow can be learned; answered as failed (MODIFY_RESULT type 15: sub, success 0)
            // so the window doesn't wait
            int sub = inPacket.getUnreadAmount() > 0 ? inPacket.decodeByte() : -1;
            // sub 13 (int n, n x SN) reveals potentials like type 5; GMS answers it with the familiars and 5 / 1
            final int revealSub = 13;
            if (sub == revealSub && inPacket.getUnreadAmount() >= 4) {
                handleRelease(chr, inPacket.decodeInt(), inPacket);
                return;
            }
            log.info("[MysticFrontier] character {} sub {} body {}", chr.getId(), sub,
                    Util.readableByteArray(inPacket.decodeArr(inPacket.getUnreadAmount())));
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.MysticFrontier, sub));
            chr.chatMessage("Mystic Frontier isn't available yet.");
            chr.dispose();
            return;
        }
        if (famModifiedRequest == null) {
            chr.chatMessage("Unknown familiar request.");
            log.debug("Unknown familiar request: " + type);
            return;
        }

        int familiarId = inPacket.decodeInt();

        switch (famModifiedRequest) {
            case Extract:
                FamiliarHandlerModule.handleFamiliarExtract(chr, familiarId, inPacket);
                break;
            case Fuse:
                FamiliarHandlerModule.handleFamiliarFuse(chr, familiarId, inPacket);
                break;
            case Upgrade:
                FamiliarHandlerModule.handleFamiliarUpgrade(chr, familiarId, inPacket);
                break;
            case ToggleLock:
                FamiliarHandlerModule.handleFamiliarToggleLock(chr, familiarId, inPacket);
                break;
            case Rename:
                FamiliarHandlerModule.handleFamiliarRename(chr, familiarId, inPacket);
                break;
            case ReleaseOption:
                // senders 0x145b5e0c0 / 0x145b62ae0: byte 5, int count, count x int SN; the client asks
                // count x 35,000 mesos (string 0x457a) to reveal hidden lines
                handleRelease(chr, familiarId, inPacket);
                break;
            default:
                chr.chatMessage("Unhandled familiar request.");
                log.debug("Unhandled familiar request: " + famModifiedRequest);
                break;
        }
    }

    /**
     * v271 preset edits (they replace v265's codex modify request; one preset index for familiars and badges):
     * 12 = 4 preset (select), 13 = 4 preset, 3 x 4 familiar SN (that preset's familiars), 14 = 1 slot, 4 badge
     * (255 = none) in the current preset. Answered with CODEX_UPDATE.
     */
    private static void handlePresetEdit(Char chr, FamiliarModifiedType type, InPacket inPacket) {
        var fcm = chr.getFamiliarCodexManager();
        int len = inPacket.getUnreadAmount();
        switch (type) {
            case SelectPreset -> {
                int preset = inPacket.decodeInt();
                FamiliarPresets.selectFamiliarPreset(chr, preset);
                if (FamiliarPresets.selectBadgePreset(chr, preset)) {
                    fcm.setActiveBadges(fcm.filterBadges(fcm.getActiveBadges()));
                }
            }
            case SetPresetFamiliars -> {
                int preset = inPacket.decodeInt();
                int[] fams = new int[GameConstants.ACTIVE_FAMILIARS_SLOTS];
                for (int i = 0; i < fams.length && inPacket.getUnreadAmount() >= 4; i++) {
                    int sn = inPacket.decodeInt();
                    fams[i] = sn != 0 && fcm.getFamiliarByID(sn) != null ? sn : 0;
                }
                if (preset == FamiliarPresets.getFamiliarPreset(chr)) {
                    if (fcm.isFamiliarsSummoned()) {
                        fcm.banishFamiliars();
                    }
                    fcm.setActiveFamiliars(fams);
                    FamiliarPresets.saveFamiliars(chr, fams);
                } else {
                    FamiliarPresets.setFamiliarPreset(chr, preset, fams);
                }
            }
            case SetBadge -> {
                int slot = inPacket.decodeByte();
                int badge = inPacket.decodeInt();
                int[] badges = fcm.getActiveBadges().clone();
                if (slot >= 0 && slot < badges.length) {
                    badges[slot] = badge == NO_BADGE || badge < 0 ? -1 : badge;
                }
                badges = fcm.filterBadges(badges);
                fcm.setActiveBadges(badges);
                FamiliarPresets.saveBadges(chr, badges);
                fcm.initQuestsForSlots();
            }
        }
        log.debug("[Familiar] character {} preset edit {} ({} bytes)", chr.getId(), type, len);
        fcm.updateForClient(FamiliarCodexUpdateMask.All.getVal());
    }

    private static final long RELEASE_COST = 35_000;
    /** The badge id the client sends for an empty slot. */
    private static final int NO_BADGE = 255;

    private static void handleRelease(Char chr, int count, InPacket inPacket) {
        List<Familiar> asked = new ArrayList<>();
        List<Familiar> release = new ArrayList<>();
        for (int i = 0; i < count && inPacket.getUnreadAmount() >= 4; i++) {
            Familiar f = chr.getFamiliarByID(inPacket.decodeInt());
            if (f == null || asked.contains(f)) {
                continue;
            }
            asked.add(f);
            if (!f.hasReleasedPotential()) {
                release.add(f);
            }
        }
        long cost = RELEASE_COST * release.size();
        if (release.isEmpty() && !asked.isEmpty()) {
            // all already revealed: GMS still answers with the familiars and a success
            chr.write(UserLocal.familiarAddResult(asked,
                    FamiliarModifiedMask.PotLines0.getVal() | FamiliarModifiedMask.PotLines1.getVal()));
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.ReleaseOption, true));
            return;
        }
        if (release.isEmpty() || chr.getMoney() < cost) {
            if (!release.isEmpty()) {
                chr.chatMessage(String.format("Revealing the potential costs %,d mesos.", cost));
            }
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.ReleaseOption, false));
            chr.dispose();
            return;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        chr.deductMoney(cost);
        for (Familiar f : release) {
            f.rollPotentialLines(settings);
        }
        chr.write(UserLocal.familiarAddResult(release,
                FamiliarModifiedMask.PotLines0.getVal() | FamiliarModifiedMask.PotLines1.getVal()));
        chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.ReleaseOption, true));
    }

    @Handler(op = InHeader.FAMILIAR_SHOP_OPEN_REQUEST)
    public static void handleFamiliarShopOpenRequest(Char chr, InPacket inPacket) {
        if(chr == null || !chr.isOnline()  || chr.getUser() == null) {
            log.error(String.format("[CharId: %d] tried to open familiar shop while being offline.", chr.getId()));
            return;
        }
        var roro = RORO_NPC;

        NpcShopDlg nsd = NpcData.getShopById(roro);
        chr.getScriptManager().stop(ScriptType.Npc); // reset contents before opening shop?
        if (chr.getShop() == null) {
            chr.setShop(nsd);
            chr.write(ShopDlg.openShop(chr, 0, nsd));
        }
    }


    @Handler(op = InHeader.FAMILIAR_MOVE)
    public static void handleFamiliarMove(Char chr, InPacket inPacket) {
        byte idx = inPacket.decodeByte(); // ?
        var familiarTemplateId = inPacket.decodeInt(); // familiar id
        var fcm = chr.getFamiliarCodexManager();
        if (fcm == null || fcm.getCurrentActiveFamiliars() == null || idx >= fcm.getCurrentActiveFamiliars().size()) {
            return;
        }
        Familiar f = chr.getFamiliarCodexManager().getFamiliarByIdx(idx);
        if (f != null && Util.arrayContains(chr.getFamiliarCodexManager().getActiveFamiliars(), (int) f.getId()) && chr.getFamiliarCodexManager().isFamiliarsSummoned()) {
            MovementInfo movementInfo = new MovementInfo(inPacket);
            movementInfo.applyTo(f);
            chr.getField().broadcastPacket(CFamiliar.familiarMove(chr.getId(), f.getIdx(), movementInfo), chr);
        }
    }


    /** In FAMILIAR_SKILL (v271 0x143444680): the summoned familiar and the item of its passive skill. */
    record SkillRequest(int familiarId, int skillItemId) {
        static SkillRequest decode(InPacket inPacket) {
            inPacket.decodeByte(); // summon slot
            int familiarId = inPacket.decodeInt();
            inPacket.decodeByte();
            int skillItemId = inPacket.decodeInt();
            inPacket.decodeInt();
            return new SkillRequest(familiarId, skillItemId);
        }
    }

    @Handler(op = InHeader.FAMILIAR_SKILL)
    public static void handleFamiliarSkill(Char chr, InPacket inPacket) {
        var request = SkillRequest.decode(inPacket);
        int familiarID = request.familiarId();
        int familiarBuffItemId = request.skillItemId();

        Familiar f = chr.getFamiliarCodexManager().getFamiliarByTemplateId(familiarID);
        if (f == null) {
            return;
        }

        Item item = ItemData.getItemDeepCopy(familiarBuffItemId);
        if (item == null) {
            return;
        }

        ItemInfo ii = ItemData.getItemInfoByID(familiarBuffItemId);
        if (ii == null) {
            return;
        }

        if (!f.checkFamiliarCon(ii)) {
            return;
        }

        var targetType = FamiliarSkillTarget.getByVal(
                ii.getSpecStats().getOrDefault(SpecStat.familiarPassiveSkillTarget, 0));
        if (targetType == null) {
            return;
        }
        switch (targetType) {
            case Self:
                chr.useStatChangeItem(item, false);
                break;

            case Party: // members in the map, and the user
                var p = chr.getParty();
                if (p != null) {
                    for (Char pChr : p.getPartyMembersInSameField(chr)) { // Excl chr
                        pChr.useStatChangeItem(item, false);
                    }
                }
                chr.useStatChangeItem(item, false);
                break;

            case Nearby:
                Position position = f.getPosition();
                Rect rect = position.getRectAround(GameConstants.FAMILIAR_AFFECT_NEARBY_ALLIES_RECT);
                for (Char fChr : chr.getField().getCharsInRect(rect)) {
                    fChr.useStatChangeItem(item, false);
                }
                break;
        }
    }
}
