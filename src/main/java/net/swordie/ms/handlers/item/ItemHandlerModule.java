package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.CharState;
import net.swordie.ms.connection.ClientText;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.HeroicRules.Enhancement;

import net.swordie.ms.Server;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.QuickStart;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.ZeroWeaponModule;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.client.character.damage.DamageSkinType;
import net.swordie.ms.client.character.skills.vmatrix.V271Matrix;
import net.swordie.ms.client.character.events.ItemBurningEquipment;
import net.swordie.ms.client.character.familiar.FamiliarCodexManager;
import net.swordie.ms.client.character.familiar.FamiliarCodexUpdateMask;
import net.swordie.ms.client.character.familiar.FamiliarModifiedMask;
import net.swordie.ms.client.character.familiar.FamiliarModifiedType;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MasterPieceReward;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.life.PetHandler;
import net.swordie.ms.handlers.user.MigrationHandler;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.life.pet.PetSkill;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.ForbiddenWordsData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.ItemRewardInfo;
import net.swordie.ms.util.FileTime;
import java.time.LocalDateTime;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.VanishPetFields;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.text.NumberFormat;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static net.swordie.ms.enums.AccountType.Player;
import static net.swordie.ms.enums.ChatType.SystemNotice;
import static net.swordie.ms.enums.EquipBaseStat.tuc;
import static net.swordie.ms.enums.InvType.EQUIP;
import static net.swordie.ms.enums.InvType.EQUIPPED;

public class ItemHandlerModule {
    private static final Logger log = LogManager.getLogger();

    protected static void handleRewardItem(Char chr, ItemInfo itemInfo, Item item) {
        // Reward items
        ItemRewardInfo iri = itemInfo == null ? null : itemInfo.getRandomRewardInfo();
        if (iri == null) {
            chr.chatMessage("This item has no rewards.");
            chr.dispose();
            return;
        }
        if (iri.getItemID() == 0) {
            // a meso prize
            long meso = Math.max(0, iri.getCount());
            if (!chr.canAddMoney(meso)) {
                chr.chatMessage("You can't hold any more mesos.");
                chr.dispose();
                return;
            }
            chr.consumeItem(item);
            chr.addMoney(meso);
            chr.dispose();
            return;
        }
        Item reward = ItemData.getItemDeepCopy(iri.getItemID());
        if (reward == null) {
            log.error(String.format("Reward item %d of item %d doesn't exist.", iri.getItemID(), item.getItemId()));
            chr.chatMessage("This item's reward could not be found. Please report it to a GM.");
            chr.dispose();
            return;
        }
        reward.setQuantity(Math.max(1, iri.getCount()));
        if (iri.getPeriod() > 0) {
            // period is in minutes
            reward.setDateExpire(FileTime.fromDate(LocalDateTime.now().plusMinutes(iri.getPeriod())));
        }
        if (!chr.canHold(reward.deepCopy())) {
            // check space before consuming the box
            chr.chatMessage("Make sure you have enough space in your inventory.");
            chr.dispose();
            return;
        }
        chr.consumeItem(item);
        chr.addItemToInventory(reward);
    }

    /**
     * Uses an item whose effect is in its Item.wz data: cosmetic coupons (change the hair, face or skin) and EXP items.
     *
     * @return whether the item was one of those (handled, including telling the player why it can't be used)
     */
    protected static boolean handleUseDataItem(Char chr, ItemInfo ii, Item item) {
        if (ii == null || item == null) {
            return false;
        }
        int look = ii.getCosmeticLook();
        if (look > 0) {
            // skin coupons have the skin number (2..27), hair and face coupons the hair/face id
            boolean valid = look < 100 ? ItemConstants.isSkin(look)
                    : (ItemConstants.isHair(look) || ItemConstants.isFace(look)) && ItemData.getEquipInfoById(look) != null;
            if (!valid) {
                log.warn(String.format("Coupon %d has an unknown look %d.", item.getItemId(), look));
                chr.chatMessage("This coupon can't be used.");
                chr.dispose();
                return true;
            }
            // styling is free: the coupon is kept (and so gives no charm EXP)
            chr.getScriptManager().changeCharacterLook(look);
            chr.chatMessage("Your new look is on. Coupons aren't used up here: styling is free (@style).");
            chr.dispose();
            return true;
        }
        if (ii.getUseExp() > 0) {
            if (ii.getUseMaxLevel() > 0 && chr.getLevel() > ii.getUseMaxLevel()) {
                chr.chatMessage(String.format("This item can only be used up to level %d.", ii.getUseMaxLevel()));
                chr.dispose();
                return true;
            }
            chr.consumeItem(item);
            chr.addExp(ii.getUseExp());
            chr.giveUseCharmExp(item.getItemId(), 1);
            chr.dispose();
            return true;
        }
        return false;
    }

    private static final java.util.regex.Pattern MAPLE_POINT_COUPON =
            java.util.regex.Pattern.compile("^([\\d,]+)(-Million)?-Maple-Point (Coupon|Chip)$");

    /** The Maple Points a "3,000-Maple-Point Coupon" / "1-Million-Maple-Point Chip" gives (from its name), else 0. */
    protected static long maplePointCouponAmount(int itemId) {
        String name = StringData.getItemStringById(itemId);
        if (name == null) {
            return 0;
        }
        var m = MAPLE_POINT_COUPON.matcher(name.trim());
        if (!m.matches()) {
            return 0;
        }
        long amount = Long.parseLong(m.group(1).replace(",", ""));
        return m.group(2) != null ? amount * 1_000_000 : amount;
    }

    /** Damage Skin Extraction Coupon: the applied damage skin goes back to an item. */
    private static final int DAMAGE_SKIN_EXTRACTION = 2639043;
    /** The two Operation Ultima Base theme coupons. */
    private static final Set<Integer> ULTIMA_BASE_THEME_COUPONS = Set.of(2832305, 2832307);
    /** Etc.wz/customLoginTheme.img id of "Operation Ultima Base". */
    private static final int ULTIMA_BASE_LOGIN_THEME = 8;
    private static final int EXPERIENCE_NODESTONE = 2632290;
    private static final int EXPERIENCE_NODESTONE_V_POINTS = 3;

    /** Energy drinks and revitalizers: profession fatigue is gone in v265, so they do nothing (as in GMS) */
    private static final Set<Integer> FATIGUE_ITEMS = Set.of(2430212, 2430213, 2430214, 2430220, 2430227, 2430231,
            2431940); // hardcode-ok

    /** Why a mount coupon can't give its mount because the client data lacks the skill, or null when it can */
    public static String whyMountUnavailable(int itemId, int skillId) {
        if (SkillData.getSkillInfoById(skillId) != null) {
            return null;
        }
        if (StringData.getSkillStringById(skillId) == null) {
            // a retired mount: the client data has neither the skill nor its name, only the coupon
            log.debug(String.format("Mount coupon %d names skill %d, which the client data no longer has.", itemId, skillId));
            return "This mount is no longer available.";
        }
        log.warn(String.format("Mount coupon %d names an unknown skill %d.", itemId, skillId));
        return "This mount can't be added right now.";
    }

    /**
     * Damage Skin Extraction Coupon (2639043): the damage skin in use becomes a tradable item again, with no expiry,
     * and the character is back on the Basic Damage Skin. The Basic Damage Skin and skins that can't be saved can't be
     * extracted, and so can't a skin that only exists on untradable items.
     */
    private static void extractDamageSkin(Char chr, Item coupon) {
        DamageSkinSaveData active = chr.getActiveDamageSkin();
        int skinId = active.getDamageSkinID();
        if (skinId <= 0 || active.getItemID() <= 0 || active.isNotSave()) {
            chr.chatMessage("The Basic Damage Skin and damage skins that can't be saved can't be extracted.");
            return;
        }
        // the coupon's own text: an item that can be traded and has no expiration
        int skinItemId = DamageSkinConstants.getTradeableItemIdByDmgSkinId(skinId);
        if (skinItemId == 0) {
            chr.chatMessage("This damage skin has no tradable item to extract.");
            return;
        }
        if (!chr.canHold(skinItemId, 1)) {
            chr.chatMessage("Please make room in your Use tab first.");
            return;
        }
        // only the skin that was applied goes back to basic; the others the character has stay as they are.
        // the unset state is the -1 "not save" one the fields start with, as the default skin is never stored
        DamageSkinSaveData premium = chr.getPremiumDamageSkin();
        DamageSkinSaveData unit = chr.getUnitDamageSkin();
        if (premium.getDamageSkinID() == skinId && premium.getDamageSkinID() > 0) {
            chr.setPremiumDamageSkin(new DamageSkinSaveData(true));
        } else if (unit != null && unit.getDamageSkinID() == skinId) {
            chr.setUnitDamageSkin(0, FileTime.MAX_TIME());
        } else {
            chr.setDamageSkin(new DamageSkinSaveData(true));
        }
        DamageSkinSaveData saved = chr.getSavedDamageSkinBySkinID(skinId);
        if (saved != null) {
            chr.removeSavedDamageSkin(saved);
        }
        chr.consumeItem(coupon, 1);
        chr.addItemToInventory(skinItemId, 1);
        // redraw the collection (the skin left the storage) and tell the others the basic skin is on
        UserLocal.sendDamageSkinResult(chr, DamageSkinType.Req_Remove, DamageSkinType.Res_Success);
        if (chr.getField() != null) {
            chr.getField().broadcastPacket(UserPacket.setDamageSkin(chr));
        } else {
            chr.write(UserPacket.setDamageSkin(chr));
        }
        chr.chatMessage("The damage skin was extracted.");
    }

    /**
     * Script items the server has no script for, whose effect is in Item.wz info: mount coupons (ridingSkillID),
     * damage skins (damageSkinID), Honor EXP items, inventory slot coupons, Maple Point coupons.
     *
     * @return whether the item was one of those (used, or the player was told why not)
     */
    protected static boolean handleScriptlessItem(Char chr, ItemInfo ii, Item item) {
        if (ii == null || item == null) {
            return false;
        }
        int itemId = item.getItemId();
        if (ULTIMA_BASE_THEME_COUPONS.contains(itemId)) {
            // Operation Ultima Base: the character select theme is Etc.wz/customLoginTheme.img id 8, whose name is
            // "Operation Ultima Base". The client reads the saved theme at login.
            QuickStart.saveTheme(chr.getUser(), ULTIMA_BASE_LOGIN_THEME);
            chr.consumeItem(item, 1);
            chr.chatMessage("The Operation Ultima Base theme has been applied.");
            chr.dispose();
            return true;
        }
        if (ItemConstants.isRetiredGoldenHammer(itemId)) {
            // GMS v271: "This item is no longer in use ... Use to obtain Spell Trace x..." (one hammer per use)
            int traces = ItemConstants.getRetiredGoldenHammerTraces(itemId);
            if (!chr.canHold(ItemConstants.SPELL_TRACE_ID, traces)) {
                chr.chatMessage("Make room in your Etc tab for the Spell Traces first.");
            } else {
                chr.consumeItem(item, 1);
                chr.addItemToInventory(ItemConstants.SPELL_TRACE_ID, traces);
                chr.chatMessage(String.format("You received %,d Spell Traces.", traces));
            }
            chr.dispose();
            return true;
        }
        if (FATIGUE_ITEMS.contains(itemId)) {
            chr.chatMessage("Professions no longer cause fatigue, so this item has no effect.");
            chr.dispose();
            return true;
        }
        if (itemId == DAMAGE_SKIN_EXTRACTION) {
            extractDamageSkin(chr, item);
            chr.dispose();
            return true;
        }
        if (itemId == EXPERIENCE_NODESTONE) {
            // Experience Nodestone: "Obtain 3 V Points" (its own description), the V Matrix's 1477 vPoint record
            V271Matrix.addPoints(chr, EXPERIENCE_NODESTONE_V_POINTS);
            chr.consumeItem(item, 1);
            chr.chatMessage("You gained 3 V Points.");
            chr.dispose();
            return true;
        }
        if (net.swordie.ms.client.character.skills.vmatrix.NodestoneModule.isFixedNodestone(itemId)) {
            String why = net.swordie.ms.client.character.skills.vmatrix.NodestoneModule.openExperience(chr, item);
            if (why != null) {
                chr.chatMessage(why);
            }
            chr.dispose();
            return true;
        }
        if (GrowthPotions.isGrowthPotion(itemId)) {
            String why = GrowthPotions.use(chr, item);
            if (why != null) {
                chr.chatMessage(why);
            }
            chr.dispose();
            return true;
        }
        if (ii.getRidingSkillId() > 0) {
            int skillId = ii.getRidingSkillId();
            var name = StringData.getSkillStringById(skillId);
            String mount = name != null ? name.getName() : StringData.getItemStringById(itemId);
            String unavailable = whyMountUnavailable(itemId, skillId);
            if (unavailable != null) {
                chr.chatMessage(unavailable);
            } else if (chr.hasSkill(skillId)) {
                chr.chatMessage(String.format("You already have the '%s' mount.", mount));
            } else {
                // skills don't expire on this server, so timed mount coupons give the mount for good
                chr.consumeItem(item, 1);
                chr.addSkill(skillId, 1, 1);
                chr.chatMessage(String.format("Successfully added the '%s' mount.", mount));
            }
            chr.dispose();
            return true;
        }
        if (ii.getIncHonorExp() > 0) {
            chr.consumeItem(item, 1);
            chr.addHonorExp(ii.getIncHonorExp());
            chr.chatMessage(String.format("You gained %,d Honor EXP.", ii.getIncHonorExp()));
            chr.dispose();
            return true;
        }
        if (itemId / 1000 == 5689) {
            // Water of Life: pets here never run out of life (kept)
            chr.chatMessage("Your pets never run out of life here, so the Water of Life isn't needed.");
            chr.dispose();
            return true;
        }
        if (itemId == ItemConstants.CONTINENTAL_RETURN_SCROLL) {
            // Continental Return Scroll: back to the nearest town, from anywhere
            Field town = MigrationHandler.returnTown(chr);
            if (town == null) {
                chr.chatMessage("You can't use a return scroll here.");
            } else {
                chr.consumeItem(item, 1);
                chr.warp(town, town.getInfo().getDefaultPortal());
            }
            chr.dispose();
            return true;
        }
        String itemName = StringData.getItemStringById(itemId);
        if (itemName != null && itemName.matches(".*[0-9]+-slot Coupon.*") && !itemName.contains("Character")) {
            // Selective 8-slot coupons and the like: every inventory tab is at its maximum already
            chr.chatMessage("Your inventory tabs already have the most slots they can have.");
            chr.dispose();
            return true;
        }
        if (ii.getSlotExpand() > 0) {
            // every character's inventory tabs are at the maximum already (Char.raiseToMaxSlots)
            chr.chatMessage("That inventory tab already has the most slots it can have.");
            chr.dispose();
            return true;
        }
        return useMaplePointCoupon(chr, ii, item);
    }

    private static boolean useMaplePointCoupon(Char chr, ItemInfo ii, Item item) {
        long points = ii.getMaplePoint() > 0 ? ii.getMaplePoint() : maplePointCouponAmount(item.getItemId());
        if (points <= 0 || points > Integer.MAX_VALUE) {
            return false;
        }
        chr.consumeItem(item, 1);
        chr.addNx((int) points);
        chr.chatMessage(String.format("You received %,d Maple Points.", points));
        chr.dispose();
        return true;
    }

    /**
     * Cash items used from the Cash tab whose effect is in their item data or needs no target: meso sacks, Maple
     * Point coupons, megaphones, Scissors of Karma, the travelling merchant and portable storage.
     *
     * @return whether the item was one of those
     */
    protected static boolean handleDataCashItem(Char chr, InPacket inPacket, ItemInfo ii, Item item) {
        if (ii == null) {
            return false;
        }
        int itemId = item.getItemId();
        if (ii.getMesoBag() > 0) {
            if (!chr.canAddMoney(ii.getMesoBag())) {
                chr.chatMessage("You can't hold any more mesos.");
            } else {
                chr.consumeItem(item, 1);
                chr.addMoney(ii.getMesoBag());
                chr.chatMessage(String.format("You received %,d mesos.", ii.getMesoBag()));
            }
            chr.dispose();
            return true;
        }
        if (useMaplePointCoupon(chr, ii, item)) {
            return true;
        }
        switch (itemId) {
            case ItemConstants.CHEAP_MEGAPHONE:
            case ItemConstants.MEGAPHONE:
            case ItemConstants.HEART_MEGAPHONE:
            case ItemConstants.SKULL_MEGAPHONE:
            case ItemConstants.CAKE_MEGAPHONE:
            case ItemConstants.PIE_MEGAPHONE:
            case ItemConstants.ECHO_MEGAPHONE:
                handleChannelMegaphone(inPacket, chr, item);
                chr.dispose();
                return true;
            case ItemConstants.SCISSORS_OF_KARMA:
            case ItemConstants.OSWELLS_SCISSORS_OF_KARMA:
                inPacket.decodeInt();
                handleScissorsOfKarma(chr, inPacket.decodeInt(), item);
                chr.dispose();
                return true;
            case ItemConstants.PET_NAME_TAG: // long pet SN, S name
                renamePet(chr, inPacket.decodeLong(), inPacket.decodeString(), item);
                chr.dispose();
                return true;
            case ItemConstants.HOUSE_WEDDING_TICKET:
                // sold in Heroic worlds as a keepsake: there are no weddings here
                chr.chatMessage("Weddings aren't held in this world, so the ticket is a keepsake.");
                chr.dispose();
                return true;
            case ItemConstants.ANDROID_NAMING_COUPON: // long android SN, S name
                inPacket.decodeLong();
                renameAndroid(chr, inPacket.decodeString(), item);
                chr.dispose();
                return true;
            case WonderPets.WONDERBERRY: // Use 1 / Use All dialog; Use All sends the count last
            case WonderPets.WONDERBERRY_2: {
                String why = WonderPets.openWonderberries(chr, item, WonderPets.requestedCount(inPacket));
                if (why != null) {
                    chr.chatMessage(why);
                }
                chr.dispose();
                return true;
            }
            case WonderPets.LUNA_CRYSTAL: // 4, 2, B8 base pet; 4, 2, B8 material pet (client 0x14426c710)
            case WonderPets.SPECIAL_LUNA_CRYSTAL: {
                MasterPieceReward reward = MasterPieceReward.fail(MasterPieceFailReason.FAILED);
                try {
                    inPacket.decodeInt();
                    inPacket.decodeShort();
                    long baseSn = inPacket.decodeLong();
                    inPacket.decodeInt();
                    inPacket.decodeShort();
                    long materialSn = inPacket.decodeLong();
                    reward = WonderPets.useLunaCrystal(chr, item, baseSn, materialSn);
                } finally {
                    chr.write(WvsContext.masterPieceReward(reward));
                    chr.dispose();
                }
                return true;
            }
            case ItemConstants.PASSED_GAS, ItemConstants.FLORAL_SCENT, ItemConstants.STINKBOMB,
                    ItemConstants.FLORAL_SCENT_2: // a 60 s area around the user
                useMapAreaItem(chr, item);
                chr.dispose();
                return true;
            case ItemConstants.ITEM_GUARD, ItemConstants.ITEM_GUARD_7, ItemConstants.ITEM_GUARD_30,
                    ItemConstants.ITEM_GUARD_90, ItemConstants.ITEM_GUARD_365: // int inv type, int equip slot, int tick
                useItemGuard(chr, inPacket.decodeInt(), inPacket.decodeInt(), item);
                chr.dispose();
                return true;
            case ItemConstants.BEAUTY_FACE_SLOT_COUPON, ItemConstants.BEAUTY_HAIR_SLOT_COUPON,
                    ItemConstants.BEAUTY_SKIN_SLOT_COUPON:
                BeautyModule.useSlotCoupon(chr, item);
                chr.dispose();
                return true;
            case ItemConstants.SHARING_TAG: // kept: nothing to unlock
                chr.chatMessage("Storage already shares every item with your other characters here, so the Sharing Tag isn't needed.");
                chr.dispose();
                return true;
        }
        if (itemId >= ItemConstants.MAGICAL_HOURGLASS_FIRST && itemId <= ItemConstants.MAGICAL_HOURGLASS_LAST) {
            // Magical Hourglass: pets here never run out of life (kept)
            chr.chatMessage("Your pets never run out of life here, so the Magical Hourglass isn't needed.");
            chr.dispose();
            return true;
        }
        if (itemId / 10000 == 512 && ii.getPath() != null && ii.getPath().startsWith("Map/MapHelper.img/weather")) {
            useWeatherItem(chr, inPacket, item);
            chr.dispose();
            return true;
        }
        if (itemId / 10000 == 524 || itemId == ItemConstants.PET_SNACK) {
            // cash pet food (for the pets its data lists, or any) / Pet Snack: fills the summoned pets, +100 closeness
            var forPets = ii.getPetFoodPets();
            var pets = chr.getPets().stream()
                    .filter(p -> p.getItem() != null && (forPets.isEmpty() || forPets.contains(p.getItem().getItemId())))
                    .toList();
            if (pets.isEmpty()) {
                chr.chatMessage(forPets.isEmpty() ? "Summon a pet first." : "None of your summoned pets eat this food.");
                chr.dispose();
                return true;
            }
            chr.consumeItem(item, 1);
            for (var pet : pets) {
                var pi = pet.getItem();
                pi.setRepleteness((byte) 100);
                boolean leveled = PetHandler.addCloseness(pet, 100);
                pi.updateToChar(chr);
                chr.getField().broadcastPacket(PetPacket.foodResult(chr.getId(), pet.getIdx(), true, 0));
                if (leveled) {
                    PetHandler.showLevelUp(chr, pet);
                }
            }
            chr.dispose();
            return true;
        }
        if (itemId / 10000 == 545 && ii.getNpcID() > 0) {
            // Miu Miu the Traveling Merchant (a shop) or a Portable Storage (Mr. Wang's storage); not used up
            var sm = chr.getScriptManager();
            if (ii.getNpcID() == GameConstants.STORAGE_NPC) {
                sm.openTrunk(ii.getNpcID());
            } else if (net.swordie.ms.loaders.NpcData.getShopById(ii.getNpcID()) != null) {
                sm.openShop(ii.getNpcID());
            } else {
                chr.chatMessage("This merchant has nothing for sale right now.");
            }
            chr.dispose();
            return true;
        }
        return false;
    }

    private static final int WEATHER_SECONDS = 30;
    private static final Map<Field, Long> weatherUntil = Collections.synchronizedMap(new WeakHashMap<>());

    /** Map weather items (Soap Bubbles, Sprinkled Presents...): the effect and the message for the whole map. */
    private static void useWeatherItem(Char chr, InPacket inPacket, Item item) {
        Field field = chr.getField();
        long now = System.currentTimeMillis();
        Long until = weatherUntil.get(field);
        if (until != null && until > now) {
            chr.chatMessage("Another weather effect is already running in this map.");
            return;
        }
        String text = inPacket.getUnreadAmount() >= 2 ? inPacket.decodeString() : "";
        if (ForbiddenWordsData.isForbiddenChat(text)) {
            chr.chatMessage("An error occurred. Try again later.");
            return;
        }
        weatherUntil.put(field, now + WEATHER_SECONDS * 1000L);
        field.broadcastPacket(FieldPacket.blowWeather(item.getItemId(),
                String.format("%s : %s", chr.getName(), text), WEATHER_SECONDS));
        // INFERRED (a use is not known on GMS): String.wz says "everyone in the map receives" the buff of the item's
        // info/stateChangeItem (5121057 -> 2023520, 5122000 -> 2022302, 5121171 -> 2024307); given after the weather
        ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
        int buff = ii == null ? 0 : ii.getStateChangeItem();
        giveCashBuff(chr, field.getCharsReadOnly(), item, buff == 0 ? null : ItemData.getItemDeepCopy(buff));
    }

    /**
     * A cash item that gives a buff (info/stateChangeItem): the buff consumable's own effect, the way using that
     * consumable gives it (Char#useStatChangeItem), to each of {@code targets}; the cash item is used up once.
     */
    static void giveCashBuff(Char user, Collection<Char> targets, Item cash, Item buffItem) {
        user.consumeItem(cash, 1);
        if (buffItem == null) {
            return;
        }
        for (Char target : targets) {
            target.useStatChangeItem(buffItem, false);
        }
    }

    /**
     * MVP Superpower Buff (5880000) and other cash items whose only effect is their info/stateChangeItem buff, for
     * the user alone (its String.wz text: "Increases your Attack Power and Magic Attack"; INFERRED, no GMS).
     */
    static boolean useStateChangeCashItem(Char chr, ItemInfo ii, Item item) {
        int buff = ii == null ? 0 : ii.getStateChangeItem();
        Item buffItem = buff == 0 ? null : ItemData.getItemDeepCopy(buff);
        if (buffItem == null) {
            return false;
        }
        giveCashBuff(chr, List.of(chr), item, buffItem);
        return true;
    }

    /** Pet and android names: 1-12 letters, digits and spaces, no forbidden words. */
    private static String checkName(String name) {
        if (name == null || name.isBlank() || ClientText.byteLength(name) > 12
                || !ClientText.isNameText(name.replace(" ", ""))) {
            return "Names can have 1 to 12 letters, digits and spaces.";
        }
        if (ForbiddenWordsData.isForbiddenChat(name)) {
            return "You can't use that name.";
        }
        return null;
    }

    private static void renamePet(Char chr, long sn, String name, Item tag) {
        Item pi = chr.getCashInventory().getItemBySN(sn);
        if (!(pi instanceof PetItem petItem)) {
            chr.chatMessage("Could not find that pet.");
            return;
        }
        String why = checkName(name.trim());
        if (why != null) {
            chr.chatMessage(why);
            return;
        }
        petItem.setName(name.trim());
        petItem.updateToChar(chr);
        for (var pet : chr.getPets()) {
            if (pet.getItem() == petItem) {
                pet.setName(name.trim());
                chr.getField().broadcastPacket(PetPacket.nameChanged(chr.getId(), pet.getIdx(), name.trim()));
            }
        }
        chr.consumeItem(tag, 1);
    }

    private static void renameAndroid(Char chr, String name, Item coupon) {
        var android = chr.getAndroid();
        if (android == null) {
            chr.chatMessage("Equip your android first.");
            return;
        }
        String why = checkName(name.trim());
        if (why != null) {
            chr.chatMessage(why);
            return;
        }
        android.rename(name.trim());
        chr.consumeItem(coupon, 1);
    }

    /**
     * Passed Gas / Floral Scent (Item/Cash/0528.img): AFFECTED_AREA type 2 with the negative item id (client reader
     * 0x141605970 draws Item/Cash/0528.img/<id>/tile and takes the time from info/time). Only these ids: the client
     * looks a type-2 area's item up without checking it, so any other id would crash everyone in the map.
     */
    private static final Set<Integer> MAP_AREA_ITEMS = Set.of(ItemConstants.PASSED_GAS, ItemConstants.FLORAL_SCENT,
            ItemConstants.STINKBOMB, ItemConstants.FLORAL_SCENT_2);
    private static final int MAP_AREA_MS = 60_000;

    private static void useMapAreaItem(Char chr, Item item) {
        if (!MAP_AREA_ITEMS.contains(item.getItemId())) {
            return;
        }
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        var aa = new net.swordie.ms.life.AffectedArea(-1);
        aa.setObjectId(field.getNewObjectID());
        aa.setAaType((byte) 2);
        aa.setOwner(chr);
        aa.setSkillID(-item.getItemId());
        aa.setPosition(chr.getPosition().deepCopy());
        aa.setRect(chr.getPosition().getRectAround(new net.swordie.ms.util.Rect(new Position(-110, -82),
                new Position(110, 83))));
        aa.setDuration(MAP_AREA_MS);
        chr.consumeItem(item, 1);
        field.broadcastPacket(FieldPacket.affectedAreaCreated(aa));
        // some carry a buff (info/stateChangeItem): everyone in the area when it's made gets it
        ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
        int buff = ii == null ? 0 : ii.getStateChangeItem();
        // (once each, also when walking in while the cloud lasts: checked every second)
        if (buff != 0) {
            Item buffItem = ItemData.getItemDeepCopy(buff);
            Set<Integer> given = java.util.concurrent.ConcurrentHashMap.newKeySet();
            Runnable tick = () -> {
                if (buffItem == null) {
                    return;
                }
                for (Char other : field.getCharsReadOnly()) {
                    if (!given.contains(other.getId()) && aa.getRect().hasPositionInside(other.getPosition())) {
                        given.add(other.getId());
                        other.useStatChangeItem(buffItem, false);
                    }
                }
            };
            tick.run();
            net.swordie.ms.handlers.executors.EventManager.addFixedRateEvent(tick, 1000, 1000,
                    MAP_AREA_MS / 1000 - 1);
        }
        net.swordie.ms.handlers.executors.EventManager.addEvent(
                () -> field.broadcastPacket(FieldPacket.affectedAreaRemoved(aa, false)), MAP_AREA_MS);
    }

    /**
     * Item Guard: seals an equip (EquipAttribute.Locked) so it can't be dropped, traded or destroyed. Without
     * info/protectTime it's permanent; otherwise it seals for that many days, the end kept in the equip's expiry (at
     * most info/maxDays out).
     */
    private static void useItemGuard(Char chr, int invType, int slot, Item guard) {
        var inv = chr.getInventoryByType(invType == -1 || slot < 0 ? EQUIPPED : InvType.getInvTypeByVal(invType));
        Item target = inv == null ? null : inv.getItemBySlot(slot);
        if (!(target instanceof Equip equip)) {
            chr.chatMessage("Choose an equip to seal.");
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.EXTEND)) {
            return;
        }
        if (equip.isCash()) {
            chr.chatMessage("Cash items can't be sealed.");
            return;
        }
        ItemInfo guardInfo = ItemData.getItemInfoByID(guard.getItemId());
        int days = guardInfo == null ? 0 : guardInfo.getProtectTime();
        int maxDays = guardInfo == null ? 0 : guardInfo.getMaxDays();
        boolean timed = equip.getDateExpire() != null && !equip.getDateExpire().isMaxTime()
                && equip.getDateExpire().toMillis() > 0;
        if (equip.hasAttribute(EquipAttribute.Locked) && !timed) {
            chr.chatMessage("This item is already sealed.");
            return;
        }
        if (days == 0) {
            if (timed && !equip.hasAttribute(EquipAttribute.Locked)) {
                chr.chatMessage("Time-limited items can't be sealed for good.");
                return;
            }
            equip.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        } else {
            LocalDateTime from = LocalDateTime.now();
            if (equip.hasAttribute(EquipAttribute.Locked) && timed) {
                from = equip.getDateExpire().toLocalDateTime();
            } else if (timed) {
                chr.chatMessage("Time-limited items can't be sealed.");
                return;
            }
            LocalDateTime end = from.plusDays(days);
            if (maxDays > 0 && end.isAfter(LocalDateTime.now().plusDays(maxDays))) {
                chr.chatMessage(String.format("An item can't be sealed for more than %d days.", maxDays));
                return;
            }
            equip.setDateExpire(FileTime.fromDate(end));
        }
        equip.addAttribute(EquipAttribute.Locked);
        equip.updateToChar(chr);
        chr.consumeItem(guard, 1);
        chr.chatMessage("The item has been sealed.");
    }

    /** Megaphones that reach the player's channel (the Super Megaphone reaches the world). */
    private static void handleChannelMegaphone(InPacket inPacket, Char chr, Item item) {
        if (item.getItemId() == ItemConstants.MEGAPHONE && chr.getLevel() < ItemConstants.MEGAPHONE_MIN_LEVEL) {
            chr.chatMessage(String.format("You must be at least level %d to use a Megaphone.", ItemConstants.MEGAPHONE_MIN_LEVEL));
            return;
        }
        if (chr.isOnMegaphoneCooldown()) {
            long remaining = chr.getMegaphoneRemainingCooldown() / 1000;
            chr.chatMessage(String.format("You are on cooldown! Remaining time: %d minutes and %d seconds",
                    remaining / 60, remaining % 60));
            return;
        }
        String text = inPacket.decodeString();
        if (text.isEmpty() || ForbiddenWordsData.isForbiddenChat(text)) {
            chr.chatMessage("An error occurred. Try again later.");
            return;
        }
        boolean whisperIcon = inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() != 0;
        var channel = chr.getClient().getChannelInstance();
        BroadcastMsg mega = BroadcastMsg.megaphone(String.format("%s : %s", chr.getName(), text),
                (byte) channel.getChannelId(), whisperIcon, chr);
        channel.broadcastPacketByChr(chr, WvsContext.broadcastMsg(mega));
        chr.consumeItem(item, 1);
        chr.setMegaphoneCooldown();
    }

    /**
     * Scissors of Karma: makes an equip that can be traded once with scissors (Item.wz tradeAvailable) tradable
     * once more.
     */
    protected static void handleScissorsOfKarma(Char chr, int equipPos, Item scissors) {
        var invItem = chr.getEquipInventory().getItemBySlot(equipPos);
        if (!(invItem instanceof Equip equip)) {
            chr.chatMessage("Could not find that item.");
            return;
        }
        var info = ItemData.getEquipInfoById(equip.getItemId());
        if (equip.isCash() || info == null || info.getTradeAvailable() == 0) {
            chr.chatMessage("The Scissors of Karma can't be used on that item.");
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.TRADE)) {
            return;
        }
        if (equip.isTradable()) {
            chr.chatMessage("This item is already tradable.");
            return;
        }
        equip.removeAttribute(EquipAttribute.Untradable);
        equip.addAttribute(EquipAttribute.UntradableAfterTransaction);
        equip.updateToChar(chr);
        chr.consumeItem(scissors, 1);
    }

    /**
     * @return whether the item has a reward list in the item data and no script of its own: such items are boxes
     * that are opened through {@link #handleRewardItem}, whichever way the client uses them
     */
    protected static boolean isRewardBox(ItemInfo ii) {
        return ii != null && !ii.getItemRewardInfos().isEmpty() && (ii.getScript() == null || ii.getScript().isEmpty());
    }

    protected static void handleFusionAnvil(InPacket inPacket, Char chr, Item item) {
        int appearancePos = inPacket.decodeInt();
        int functionPos = inPacket.decodeInt();
        Inventory inv = chr.getEquipInventory();
        Equip appearance = (Equip) inv.getItemBySlot(appearancePos);
        Equip function = (Equip) inv.getItemBySlot(functionPos);
        if (!ItemBurningEquipment.allowSetEffect(chr, function)) {
            chr.dispose();
            return;
        }
        if (appearance != null && function != null && appearance.getItemId() / 10000 == function.getItemId() / 10000) {
            function.getOptions().set(6, appearance.getItemId() % 10000);
            function.updateToChar(chr);
        }
        chr.consumeItem(item);
    }

    protected static void handleTripleMegaphone(InPacket inPacket, Char chr, String medalString, Item item) {
        if (chr.isOnMegaphoneCooldown()) {
            long remainingCooldown = chr.getMegaphoneRemainingCooldown() / 1000;
            var minutes = remainingCooldown / 60;
            var seconds = remainingCooldown % 60;
            chr.chatMessage(String.format("You are on cooldown! Remaining time: %d minutes and %d seconds", minutes, seconds));
            chr.dispose();
            return;
        }

        boolean whisperIcon;
        World world;
        BroadcastMsg smega;
        byte stringListSize = inPacket.decodeByte();
        List<String> stringList = new ArrayList<>();
        for (int i = 0; i < stringListSize; i++) {
            stringList.add(String.format("%s%s : %s", medalString, chr.getName(), inPacket.decodeString()));
        }

        // Forbidden Words Check
        var isForbidden = false;
        for (var chat : stringList) {
            isForbidden = ForbiddenWordsData.isForbiddenChat(chat);
            if (isForbidden) {
                break;
            }
        }
        if (isForbidden) {
            chr.chatMessage("An error occurred. Try again later.");
            chr.dispose();
            return;
        }
        // Forbidden Words Check

        whisperIcon = inPacket.decodeByte() != 0;

        world = chr.getClient().getWorld();
        smega = BroadcastMsg.tripleMegaphone(stringList,
                (byte) chr.getClient().getChannelInstance().getChannelId(), whisperIcon, chr);
        world.broadcastPacketByChr(chr, WvsContext.broadcastMsg(smega));
        chr.consumeItem(item);
        chr.setTripleMegaphoneCooldown();
    }

    protected static void handleItemMegaphone(InPacket inPacket, Char chr, String medalString, Item item) {
        if (chr.isOnMegaphoneCooldown()) {
            long remainingCooldown = chr.getMegaphoneRemainingCooldown() / 1000;
            var minutes = remainingCooldown / 60;
            var seconds = remainingCooldown % 60;
            chr.chatMessage(String.format("You are on cooldown! Remaining time: %d minutes and %d seconds", minutes, seconds));
            chr.dispose();
            return;
        }

        String text;
        boolean whisperIcon;
        InvType invType;
        World world;
        BroadcastMsg smega;
        text = inPacket.decodeString();

        // Forbidden Words Check
        if (ForbiddenWordsData.isForbiddenChat(text)) {
            chr.chatMessage("An error occurred. Try again later.");
            chr.dispose();
            return;
        }
        // Forbidden Words Check

        whisperIcon = inPacket.decodeByte() != 0;
        var subType = inPacket.decodeInt();
        if (subType == 0 || subType == 1) {
            var equipSelected = subType == 1;
            invType = EQUIP;
            int itemPosition = 0;
            if (equipSelected) {
                invType = InvType.getInvTypeByVal(inPacket.decodeInt());
                itemPosition = inPacket.decodeInt();
                if (invType.isEquipType() && itemPosition < 0) {
                    invType = EQUIPPED;
                }
            }
            Item broadcastedItem = chr.getInventoryByType(invType).getItemBySlot(itemPosition);

            world = chr.getClient().getWorld();
            smega = BroadcastMsg.itemMegaphone(String.format("%s%s : %s", medalString, chr.getName(), text),
                    (byte) chr.getClient().getChannelInstance().getChannelId(), whisperIcon, equipSelected,
                    broadcastedItem, chr);
            world.broadcastPacketByChr(chr, WvsContext.broadcastMsg(smega));
            chr.consumeItem(item);
            chr.setMegaphoneCooldown();
        } else {
            chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage("This is not implemented yet.")));
        }
    }

    protected static void handleSuperMegaphone(InPacket inPacket, Char chr, String medalString, Item item) {
        if (chr.isOnMegaphoneCooldown()) {
            long remainingCooldown = chr.getMegaphoneRemainingCooldown() / 1000;
            var minutes = remainingCooldown / 60;
            var seconds = remainingCooldown % 60;
            chr.chatMessage(String.format("You are on cooldown! Remaining time: %d minutes and %d seconds", minutes, seconds));
            chr.dispose();
            return;
        }

        String text = inPacket.decodeString();

        // Forbidden Words Check
        if (ForbiddenWordsData.isForbiddenChat(text)) {
            chr.chatMessage("An error occurred. Try again later.");
            chr.dispose();
            return;
        }
        // Forbidden Words Check

        boolean whisperIcon = inPacket.decodeByte() != 0;
        World world = chr.getClient().getWorld();
        BroadcastMsg smega = BroadcastMsg.megaphone(
                String.format("%s%s : %s", medalString, chr.getName(), text),
                (byte) chr.getClient().getChannelInstance().getChannelId(), whisperIcon, chr);
        world.broadcastPacketByChr(chr, WvsContext.broadcastMsg(smega));
        chr.consumeItem(item);
        chr.setMegaphoneCooldown();
    }

    protected static boolean handleNebuliteDiffuser(InPacket inPacket, Char chr, Item item) {
        short ePos;
        Equip equip;
        ePos = inPacket.decodeShort();
        InvType invType = ePos < 0 ? EQUIPPED : EQUIP;
        equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);
        if (equip == null || equip.getSocket(0) == 0 || equip.getSocket(0) == ItemConstants.EMPTY_SOCKET_ID) {
            chr.chatMessage("That item currently does not have an active socket.");
            chr.dispose();
            return true;
        }
        equip.setSocket(0, ItemConstants.EMPTY_SOCKET_ID);
        equip.updateToChar(chr);

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, ePos);
            otherEquip.copySocketsFrom(equip);
            otherEquip.updateToChar(chr);

            chr.write(ZeroPool.egoEquipComplete(true, true));
        }

        chr.consumeItem(item);
        return false;
    }

    protected static boolean handleBonusCube(Client c, InPacket inPacket, Char chr, short pos, int itemId, Item item) {
        short ePos = (short) inPacket.decodeInt();
        return handleBonusCube(c, chr, pos, itemId, item, ePos, readCubeCount(inPacket));
    }

    /**
     * The cash cube tail after the equip slot (client 0x1433df8a0): int, [byte count (1 / 3) for the cube types that
     * allow Reset x3], byte, byte, string. Whether the count is there is told by the string's length.
     */
    private static int readCubeCount(InPacket inPacket) {
        if (inPacket.getUnreadAmount() < Integer.BYTES) {
            return 1;
        }
        inPacket.decodeInt(); // meaning not mapped
        int left = inPacket.getUnreadAmount();
        // with the count: byte count, byte, byte, then the string (its short length 3 bytes in)
        boolean hasCount = left >= CUBE_TAIL_WITH_COUNT
                && CUBE_TAIL_WITH_COUNT + inPacket.peekUShort(CUBE_TAIL_STRING_AT) == left;
        int count = hasCount && inPacket.decodeByte() == CUBE_RESET_X3 ? CUBE_RESET_X3 : 1;
        inPacket.skip(inPacket.getUnreadAmount()); // the bytes and the string aren't used
        return count;
    }

    /** The cube tail's size with the count and an empty string, where its string starts, and Reset x3's count. */
    private static final int CUBE_TAIL_WITH_COUNT = 5, CUBE_TAIL_STRING_AT = 3, CUBE_RESET_X3 = 3;

    protected static boolean handleBonusCube(Client c, Char chr, short pos, int itemId, Item item, short ePos,
                                             int count) {
        InvType invType;
        Equip equip;
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.BONUS_POTENTIAL)) {
            chr.dispose();
            return true;
        }
        invType = ePos < 0 ? EQUIPPED : EQUIP;
        equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);
        if (equip == null) {
            chr.chatMessage(SystemNotice, "Could not find equip.");
            return true;
        } else if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return true;
        } else if (equip.getBonusGrade() < ItemGrade.Rare.getVal() || isFixedPotential(equip)) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to use cube (id %d) an equip without a potential (id %d)", chr.getId(), itemId, equip.getItemId()));
            chr.dispose();
            return true;
        }

        if (!ItemConstants.canCubeGrade(itemId, ItemGrade.getHiddenGradeByVal(equip.getBonusGrade()).getVal())) {
            chr.chatMessage(SystemNotice, "This cube can't be used on an item of this rank.");
            chr.dispose();
            return true;
        }
        // v265 has no bonus cube result packet (v232 708 is gone): every bonus cube uses the before/after popup
        openPotentialChoice(c, chr, equip, itemId, item, ePos, pos, true, count);
        return false;
    }

    protected static boolean handleVioletCube(InPacket inPacket, Char chr, int itemId) {
        short ePos;
        InvType invType;
        Equip equip;
        Equip oldEquip;
        ePos = (short) inPacket.decodeInt();
        invType = ePos < 0 ? EQUIPPED : EQUIP;
        equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);
        if (equip == null) {
            chr.chatMessage(SystemNotice, "Could not find equip.");
            chr.dispose();
            return true;
        } else if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return true;
        } else if (equip.getBaseGrade() < ItemGrade.Rare.getVal() || isFixedPotential(equip)) {
            String msg = String.format("Character %d tried to use cube (id %d) an equip without a potential (id %d)", chr.getId(), itemId, equip.getItemId());
            chr.getOffenseManager().addOffense(msg);
            chr.dispose();
            return true;
        }
        oldEquip = equip.deepCopy();

        chr.write(UserLocal.violetCubeUse(chr.getId()));
        return false;
    }

    /** Equips with a fixed potential (Character.wz info/fixedPotential) can't be cubed. */
    private static boolean isFixedPotential(Equip equip) {
        var info = equip.getInfo();
        return info != null && info.isFixedPotential();
    }

    protected static boolean handleCube(Client c, InPacket inPacket, Char chr, short pos, int itemID, Item item) {
        short ePos = (short) inPacket.decodeInt();
        return handleCube(c, chr, pos, itemID, item, ePos, readCubeCount(inPacket));
    }

    protected static boolean handleCube(Client c, Char chr, short pos, int itemID, Item item, short ePos, int count) {
        InvType invType = ePos < 0 ? EQUIPPED : EQUIP;
        Equip equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(ePos);
        ItemInfo cubeInfo = ItemData.getItemInfoByID(itemID);
        if (equip == null) {
            chr.chatMessage(SystemNotice, "Could not find equip.");
            chr.dispose();
            return true;
        } else if (cubeInfo != null && !cubeInfo.canBeUsedOnItem(equip)) {
            chr.chatMessage(SystemNotice, "This item's Potential cannot be reset.");
            chr.dispose();
            return true;
        } else if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return true;
        } else if (equip.getBaseGrade() < ItemGrade.Rare.getVal() || isFixedPotential(equip)) {
            String msg = String.format("Character %d tried to use cube (id %d) an equip without a potential (id %d)", chr.getId(), itemID, equip.getItemId());
            chr.getOffenseManager().addOffense(msg);
            chr.dispose();
            return true;
        }

        if (!ItemConstants.canCubeGrade(itemID, ItemGrade.getHiddenGradeByVal(equip.getBaseGrade()).getVal())) {
            chr.chatMessage(SystemNotice, "This cube can't be used on an item of this rank.");
            chr.dispose();
            return true;
        }
        // v265 has no red/in-game cube result packet (v232 707/742 are gone; 981 is the Chaos Ring window):
        // every potential cube uses the Enhance window's before/after popup
        openPotentialChoice(c, chr, equip, itemID, item, ePos, pos, false, count);
        return false;
    }

    /**
     * Rolls copies of the equip and opens the before/after popup (342; window 1 = potential, 2 = bonus potential).
     * The equip keeps its lines until the pick (382); rolling again replaces the pending pick, which keeps BEFORE.
     * Reset x3 (count 3) takes three cubes and three fees and shows three AFTER cards.
     */
    private static void openPotentialChoice(Client c, Char chr, Equip equip, int cubeId, Item cube, short ePos,
                                            short cubePos, boolean bonus, int count) {
        count = count == 3 ? 3 : 1;
        if (cube.getQuantity() < count) {
            chr.chatMessage(SystemNotice, "Reset x3 needs 3 cubes.");
            chr.dispose();
            return;
        }
        long fee = cubeMesoFee(chr, equip);
        Item glass = fee > 0 ? feeWaiver(chr, equip) : null;
        int waived = glass == null ? 0 : Math.min(count, glass.getQuantity());
        long total = fee * (count - waived);
        if (chr.getMoney() < total) {
            chr.chatMessage(SystemNotice, String.format("You need %,d mesos to use a cube on this item.", total));
            chr.dispose();
            return;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        if (total > 0) {
            chr.deductMoney(total, ProgressionLog.Sink.CUBES);
        }
        if (waived > 0) {
            chr.consumeItem(glass, waived);
        }
        int[] ceiling = ceilingFamily(cubeId);
        List<Equip> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            results.add(rollWithCeiling(equip, cubeId, bonus, ceiling, settings));
        }
        MemorialCubeInfo mci = new MemorialCubeInfo(equip, cubeId, results, (short) cube.getBagIndex());
        chr.setMemorialCubeInfo(mci);
        chr.getField().broadcastPacket(UserPacket.showItemMemorialEffect(chr.getId(), true, cubeId, ePos, cubePos));
        c.write(WvsContext.memorialCubeWindow(mci, bonus ? 2 : 1));
        chr.consumeItem(cube, count);
        chr.write(net.swordie.ms.connection.packet.UserLocal.cubeResultNotice(cubeId, equip.getItemId()));
    }

    // Etc/CubeCeiling.img: cubes at Rare / Epic / Unique until a guaranteed rank-up, by cube family (it has no Heroic
    // cube rows: Glowing / Bright count as Red / Black, the bonus ones as additional)
    private static final int[] CEILING_RED = {25, 83, 500};
    private static final int[] CEILING_BLACK = {10, 42, 107};
    private static final int[] CEILING_ADDITIONAL = {31, 76, 214}; // additional and whiteAdditional
    private static final int[] CEILING_MESO_MAIN = {10, 42, 107}; // potentialReset
    private static final int[] CEILING_MESO_BONUS = {62, 152, 214}; // additionalPotentialReset

    /** @return the ceiling for this cube (-1 / -2 = meso reset), or null for cubes without one (in-game cubes) */
    private static int[] ceilingFamily(int cubeId) {
        return switch (cubeId) {
            case ItemConstants.RED_CUBE, ItemConstants.GLOWING_CUBE -> CEILING_RED;
            case ItemConstants.BLACK_CUBE, ItemConstants.BRIGHT_CUBE -> CEILING_BLACK;
            case ItemConstants.BONUS_POT_CUBE, ItemConstants.SPECIAL_BONUS_POT_CUBE,
                    ItemConstants.WHITE_BONUS_POT_CUBE, ItemConstants.BONUS_GLOWING_CUBE,
                    ItemConstants.BONUS_BRIGHT_CUBE -> CEILING_ADDITIONAL;
            case -1 -> CEILING_MESO_MAIN;
            case -2 -> CEILING_MESO_BONUS;
            default -> null;
        };
    }

    /**
     * Rolls a copy with the world's settings; the ceiling's last cube ranks up for sure. The item counts each roll
     * that didn't rank up; the 382 pick clears the count when a higher grade is kept.
     */
    private static Equip rollWithCeiling(Equip equip, int cubeId, boolean bonus, int[] ceiling,
                                         FeatureValues settings) {
        if (cubeId == PotentialCubes.EQUALITY_CUBE) {
            return PotentialCubes.rollEquality(equip, settings);
        }
        int grade = bonus ? equip.getBonusGrade() : equip.getBaseGrade();
        int idx = grade - ItemGrade.Rare.getVal();
        boolean counted = ceiling != null && idx >= 0 && idx < ceiling.length;
        boolean force = counted && equip.getCubeCeiling(bonus) + 1 >= ceiling[idx];
        Equip result = equip.deepCopy();
        boolean tierUp = result.rollCube(cubeId, bonus, force, settings);
        if (counted && !tierUp) {
            equip.setCubeCeiling(bonus, equip.getCubeCeiling(bonus) + 1);
        }
        return result;
    }

    // Use-tab appraisal glasses that are used up instead of the cube meso fee (info/autoUse, levelMin..levelMax)
    private static final int[] FEE_GLASSES = {2460007, 2460008, 2460010};

    /** @return a glass stack covering this item's level (client 0x1453de950 checks Use 2460000..2469999), or null */
    public static Item feeWaiver(Char chr, Equip equip) {
        int level = equip.getReqLevel();
        if (level < 130 || level > 200) {
            return null;
        }
        for (int id : FEE_GLASSES) {
            Item glass = chr.getConsumeInventory().getItemByItemID(id);
            if (glass != null) {
                return glass;
            }
        }
        return null;
    }

    // Etc/potentialCostTable.img by grade (rare..legendary); columns: item level /10 below 16, 16..19, 20..24, 25
    private static final long[][] MESO_RESET_MAIN = {
            {4_000_000, 4_250_000, 4_500_000, 5_000_000}, {16_000_000, 17_000_000, 18_000_000, 20_000_000},
            {34_000_000, 36_125_000, 38_250_000, 42_500_000}, {40_000_000, 42_500_000, 45_000_000, 50_000_000}};
    private static final long[][] MESO_RESET_BONUS = {
            {9_750_000, 10_375_000, 11_000_000, 12_250_000}, {27_300_000, 29_050_000, 30_800_000, 34_300_000},
            {66_300_000, 70_550_000, 74_800_000, 83_300_000}, {78_000_000, 83_000_000, 88_000_000, 98_000_000}};

    /**
     * Enhance window meso-only reset (697): type -1 main / -2 bonus potential, equip position, count (1 or 3).
     * Costs the table price (0x1404fa650); shows the same before/after popup as a cube.
     */
    protected static void handlePotentialMesoReset(Client c, Char chr, int type, short ePos, int count) {
        if (type == -2 && !HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.BONUS_POTENTIAL)) {
            chr.dispose();
            return;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        if (!settings.on(ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET)) {
            chr.dispose();
            return;
        }
        boolean bonus = type == -2;
        Equip equip = chr.getInventoryByType(ePos < 0 ? EQUIPPED : EQUIP).getItemBySlot(ePos) instanceof Equip e ? e : null;
        int grade = equip == null ? 0 : bonus ? equip.getBonusGrade() : equip.getBaseGrade();
        if (equip == null || (type != -1 && type != -2) || grade < ItemGrade.Rare.getVal()
                || grade > ItemGrade.Legendary.getVal() || isFixedPotential(equip)
                || ItemRestrictions.refuses(equip, ItemRestrictions.Operation.ENHANCE)) {
            chr.dispose();
            return;
        }
        count = count == 3 ? 3 : 1;
        long cost = mesoResetPrice(equip, bonus) * count;
        if (chr.getMoney() < cost) {
            chr.chatMessage(SystemNotice, String.format("You need %,d mesos to reset this Potential.", cost));
            chr.dispose();
            return;
        }
        chr.deductMoney(cost, ProgressionLog.Sink.CUBES);
        int cubeId = bonus ? -2 : -1;
        int[] ceiling = ceilingFamily(cubeId);
        List<Equip> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            results.add(rollWithCeiling(equip, cubeId, bonus, ceiling, settings));
        }
        MemorialCubeInfo mci = new MemorialCubeInfo(equip, cubeId, results, (short) 0);
        chr.setMemorialCubeInfo(mci);
        c.write(WvsContext.memorialCubeWindow(mci, bonus ? 2 : 1));
    }

    /** The table price of one meso reset for the item's current grade (Rare..Legendary; 0 outside them). */
    private static long mesoResetPrice(Equip equip, boolean bonus) {
        int grade = bonus ? equip.getBonusGrade() : equip.getBaseGrade();
        if (grade < ItemGrade.Rare.getVal() || grade > ItemGrade.Legendary.getVal()) {
            return 0;
        }
        int col = Math.min(equip.getReqLevel() / 10, 25);
        col = col >= 25 ? 3 : col >= 20 ? 2 : col >= 16 ? 1 : 0;
        return (bonus ? MESO_RESET_BONUS : MESO_RESET_MAIN)[grade - ItemGrade.Rare.getVal()][col];
    }

    /**
     * @param settings the game settings of the item's world
     * @return what one meso-only reset of this item's (bonus) potential costs in the Enhance window, or -1 when the
     * window wouldn't offer it (setting off, no Rare..Legendary potential, fixed potential)
     */
    public static long potentialMesoResetCost(Equip equip, boolean bonus, FeatureValues settings) {
        if (equip == null || isFixedPotential(equip) || ItemRestrictions.refuses(equip, ItemRestrictions.Operation.ENHANCE)
                || !settings.on(ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET)) {
            return -1;
        }
        long price = mesoResetPrice(equip, bonus);
        return price > 0 ? price : -1;
    }

    /**
     * Rolls the item's own (bonus) potential with no before/after window, as a cube (or a meso reset: -1 main, -2
     * bonus) does by hand, with its cube ceiling: the roll is kept, so a rank-up starts the count over.
     *
     * @param settings the game settings of the item's world
     * @return whether the rank went up
     */
    public static boolean rollPotentialInPlace(Equip equip, int cubeId, boolean bonus, FeatureValues settings) {
        int[] ceiling = ceilingFamily(cubeId);
        int grade = bonus ? equip.getBonusGrade() : equip.getBaseGrade();
        int idx = grade - ItemGrade.Rare.getVal();
        boolean counted = ceiling != null && idx >= 0 && idx < ceiling.length;
        boolean force = counted && equip.getCubeCeiling(bonus) + 1 >= ceiling[idx];
        boolean tierUp = equip.rollCube(cubeId, bonus, force, settings);
        if (tierUp) {
            equip.setCubeCeiling(bonus, 0);
        } else if (counted) {
            equip.setCubeCeiling(bonus, equip.getCubeCeiling(bonus) + 1);
        }
        return tierUp;
    }

    /**
     * Meso fee per cube use, as the Enhance window shows it (client 0x1453de950 / 0x1407f5720): item level L
     * squared times 0.5 (31..70), 2.5 (71..120) or 20 (121+); free up to level 30, up to 70 for characters
     * 60..89 and up to 120 for 90..100; Zero weapons are free; rounded down to hundreds. The client also takes
     * an event discount % from its event list (0x1453e7800); the game data defines none, so there is none here.
     */
    public static long cubeMesoFee(Char chr, Equip equip) {
        int type = (equip.getItemId() / 10000) % 100;
        if (type == 56 || type == 57) {
            return 0;
        }
        int level = equip.getReqLevel();
        int charLevel = chr.getLevel();
        int freeUpTo = charLevel >= 60 && charLevel < 90 ? 70 : charLevel >= 90 && charLevel <= 100 ? 120 : 30;
        if (level <= freeUpTo) {
            return 0;
        }
        double rate = level > 120 ? 20 : level > 70 ? 2.5 : 0.5;
        long fee = (long) ((double) level * level * rate);
        return fee / 100 * 100;
    }

    private static final CharState.Key<Long> WARP_DRIVE_USED = CharState.key();

    /**
     * World Map Warp Drives and the 5044xxx Hyper Teleport Rocks (client cash type 106: 1 mode, then the teleport
     * rock target). Those with a cooldown (info/limitMin) aren't used up; the ones without (Alliance Teleport and
     * Teleport World Scrolls) are.
     */
    protected static void useWarpDrive(Client c, InPacket inPacket, Char chr, ItemInfo ii, Item item) {
        int itemId = item.getItemId();
        int limitMin = ii == null ? 0 : ii.getLimitMin();
        boolean usedUp = limitMin <= 0; // the scrolls without a cooldown are used up
        long cooldown = limitMin * 60_000L;
        long now = System.currentTimeMillis();
        Long last = CharState.kept(chr.getId()).get(WARP_DRIVE_USED);
        if (!usedUp && last != null && now - last < cooldown) {
            chr.chatMessage(String.format("You can use this again in %d seconds.", (cooldown - (now - last) + 999) / 1000));
            chr.dispose();
            return;
        }
        if (teleportRockTo(c, inPacket, chr)) {
            if (usedUp) {
                chr.consumeItem(item, 1);
            } else {
                CharState.kept(chr.getId()).put(WARP_DRIVE_USED, now);
            }
        }
    }

    protected static boolean handleTeleportRock(Client c, InPacket inPacket, Char chr, Item item) {
        if (item.getQuantity() <= 0 || item.getDateExpire() == null
                || (!item.getDateExpire().isMaxTime()
                    && item.getDateExpire().toMillis() <= ResetClock.millis())) {
            chr.chatMessage("This Hyper Teleport Rock has expired.");
            chr.dispose();
            return false;
        }
        if (chr.getHP() <= 0 || chr.getField() == null) {
            chr.dispose();
            return false;
        }
        if (inPacket.getUnreadAmount() < 1) {
            chr.dispose();
            return false;
        }
        // v271 cash type92 (5040004/5040015): byte world-map mode, then target.
        // Cancelling the locally opened rock UI sends only mode0, with no target.
        int mode = inPacket.decodeUByte();
        if (mode > 1 || inPacket.getUnreadAmount() == 0) {
            chr.dispose();
            return false;
        }
        return teleportRockTo(c, inPacket, chr);
    }

    /** Resolves a destination without mutating the character; the instance check is the caller's. */
    public static Field teleportRockDestination(Char chr, int fieldId) {
        Field field = chr.getOrCreateFieldByCurrentInstanceType(fieldId);
        if (field == null || net.swordie.ms.constants.FieldConstants.teleportWouldBreak(chr, chr.getField()) || net.swordie.ms.constants.FieldConstants.teleportWouldBreak(null, field) ||
                !FieldData.getWorldMapFields().contains(fieldId)) {
            chr.chatMessage("You may not warp to that map, as you cannot teleport from your current map.");
            chr.dispose();
            return null;
        }

        if (heroicTeleportRestricted(chr, field) || !chr.canWarpTo(field)) {
            chr.chatMessage("You cannot teleport to that map. Check that your level is high enough and that you have all required quests completed.");
            chr.dispose();
            return null;
        }

        return field;
    }

    private static boolean heroicTeleportRestricted(Char chr, Field destination) {
        return chr.getWorld() != null && chr.getWorld().isReboot()
                && (((chr.getField().getInfo().getFieldLimit() | destination.getInfo().getFieldLimit())
                    & FieldOption.TeleportItemLimit.getVal()) != 0
                    || (destination.getInfo().getQrLimit() > 0
                        && !chr.getQuestManager().hasQuestCompleted(destination.getInfo().getQrLimit())));
    }

    public static boolean teleportRockToField(Char chr, int fieldId) {
        Field field = teleportRockDestination(chr, fieldId);
        if (field == null) return false;
        chr.setInstance(null);
        chr.warp(field);
        return true;
    }

    /** v271 target (client0x1459d3e90): byte by-name, then string name or int field plus metadata. */
    protected static boolean teleportRockTo(Client c, InPacket inPacket, Char chr) {
        if (chr.getField().getInstance() != null) {
            chr.chatMessage("You can't use a teleport rock inside an instance.");
            chr.dispose();
            return false;
        }
        if (inPacket.getUnreadAmount() < 1) {
            chr.dispose();
            return false;
        }
        short type = inPacket.decodeUByte();
        if (type == 0) {
            if (inPacket.getUnreadAmount() < 4) {
                chr.dispose();
                return false;
            }
            return teleportRockToField(chr, inPacket.decodeInt());
        } else if (type == 1) {
            if (inPacket.getUnreadAmount() < 2) {
                chr.dispose();
                return false;
            }
            int nameLength = inPacket.decodeShort() & 0xffff;
            if (nameLength == 0 || nameLength > inPacket.getUnreadAmount()) {
                chr.dispose();
                return false;
            }
            String targetName = inPacket.decodeString(nameLength);
            int worldID = chr.getClient().getChannelInstance().getWorldId().getVal();
            World world = Server.getInstance().getWorldById(worldID);
            Char targetChr = world.getCharByName(targetName);

            // Target doesn't exist (checked first: an offline name has no account to look at)
            if (targetChr == null) {
                chr.chatMessage(String.format("%s is not online.", targetName));
                chr.dispose();
                return false;
            }

            if (targetChr.getUser() == null || targetChr.getUser().getAccountType() != Player) {
                chr.boxMessage("You can't warp to admins");
                chr.dispose();
                return false;
            }

            Position targetPosition = targetChr.getPosition();
            int targetChannel = targetChr.getChannel();
            Field targetField = targetChr.getField();
            if (targetField == null || net.swordie.ms.constants.FieldConstants.teleportWouldBreak(null, targetField)
                    || net.swordie.ms.constants.FieldConstants.teleportWouldBreak(chr, chr.getField())) {
                chr.chatMessage("You may not warp to that map, as the targeted map cannot be teleported to.");
                chr.dispose();
                return false;
            }

            if (heroicTeleportRestricted(chr, targetField) || !chr.canWarpTo(targetField)) {
                String message = "You cannot teleport to that map. Check that your level is high enough and that you have all required quests completed.";
                if (chr.getWorld() != null && chr.getWorld().isReboot()) chr.chatMessage(message);
                else chr.boxMessage(message);
                chr.dispose();
                return false;
            }

            if (targetChr.getInstance() != null) {
                // Target is in an instanced Map
                chr.chatMessage(String.format("%s is currently in an instance.", targetName));
                chr.dispose();
                return false;
            } else if (targetChr.isInCashShop() || targetChr.isInAuctionHouse()) {
                chr.chatMessage("%s is currently in the Cash Shop or Auction House.", targetName);
                chr.dispose();
                return false;
            } else if (targetChannel != c.getChannel()) {
                // Change channels & warp & teleport
                chr.setInstance(null);
                chr.changeChannelAndWarp(targetChannel, targetField.getId());
            } else if (targetField.getId() != chr.getFieldID()) {
                // warp & teleport
                chr.setInstance(null);
                chr.warp(targetField);
                chr.write(FieldPacket.teleport(targetPosition, chr));
            } else {
                // teleport
                chr.write(FieldPacket.teleport(targetPosition, chr));
            }
        } else {
            chr.dispose();
            return false;
        }
        return true;
    }

    /** The client reads a pet's skill flags when it is summoned, so a pet that is out is summoned again with the new ones. */
    private static void resummonActivePet(Char chr, PetItem petItem) {
        if (petItem.getActiveState() == 0 || VanishPetFields.vanishesPets(chr.getField())) {
            return;
        }
        for (Pet pet : chr.getPets()) {
            if (pet.getItem() == petItem) {
                chr.getField().broadcastPacket(UserLocal.petActivateChange(pet, false, (byte) 0));
                chr.getField().broadcastPacket(UserLocal.petActivateChange(pet, true, (byte) 0));
            }
        }
    }

    protected static boolean handlePetSkillItem(InPacket inPacket, Char chr, int itemID, Item item) {
        // Pet Skill Items
        long sn = inPacket.decodeLong();
        PetSkill ps = ItemConstants.getPetSkillFromID(itemID);
        if (ps == null) {
            chr.chatMessage(String.format("Unhandled pet skill item %d", itemID));
            return true;
        }
        Item pi = chr.getCashInventory().getItemBySN(sn);
        if (!(pi instanceof PetItem)) {
            chr.chatMessage("Could not find that pet.");
            return true;
        }
        boolean add = itemID < ItemConstants.PET_SKILL_REMOVE_FIRST; // add property doesn't include the "Slimming Medicine"
        PetItem petItem = (PetItem) pi;
        FileTime expiry = item.getDateExpire();
        if (expiry != null && !expiry.isMaxTime() && expiry.toMillis() > 0 && expiry.toMillis() <= ResetClock.millis()) {
            chr.chatMessage("That coupon has expired.");
            return true;
        }
        if (add == petItem.hasPetSkill(ps)) {
            // the coupon is kept: nothing to learn (or to remove)
            chr.chatMessage(add ? "Your pet already has that skill." : "Your pet doesn't have that skill.");
            return true;
        }
        if (add) {
            petItem.addPetSkill(ps);
        } else {
            petItem.removePetSkill(ps);
        }
        petItem.updateToChar(chr);
        resummonActivePet(chr, petItem);
        chr.consumeItem(item);
        return false;
    }

    protected static void handleAvatarMegaphone(Client c, InPacket inPacket, Char chr, int itemID, Item item) {
        // Avatar Megaphones
        if (chr.isOnAvatarMegaphoneCooldown()) {
            long remainingCooldown = chr.getAvatarMegaphoneRemainingCooldown() / 1000;
            var minutes = remainingCooldown / 60;
            var seconds = remainingCooldown % 60;
            chr.chatMessage(String.format("You are on cooldown! Remaining time: %d minutes and %d seconds", minutes, seconds));
            chr.dispose();
            return;
        }

        List<String> lineList = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String line = inPacket.decodeString();
            lineList.add(line);
        }

        // Forbidden Words Check
        var isForbidden = false;
        for (var chat : lineList) {
            isForbidden = ForbiddenWordsData.isForbiddenChat(chat);
            if (isForbidden) {
                break;
            }
        }
        if (isForbidden) {
            chr.chatMessage("An error occurred. Try again later.");
            chr.dispose();
            return;
        }
        // Forbidden Words Check

        boolean whisperIcon = inPacket.decodeByte() != 0;
        World world = c.getWorld();
        world.broadcastPacketByChr(chr, WvsContext.setAvatarMegaphone(chr, itemID, lineList, whisperIcon));
        chr.consumeItem(item);
        chr.setAvatarMegaphoneCooldown();
    }

    /**
     * @return true if the skill's levels are bought with the job's normal SP, so an SP reset may return or move them.
     * Fixed-level and hidden skills aren't, and neither are hyper skills or hyper stats, which have their own points.
     */
    private static boolean isSpResettable(SkillInfo si) {
        return si != null && si.getFixLevel() == 0 && !si.isInvisible() && si.getHyper() == 0
                && si.getHyperStat() == 0 && !SkillConstants.isHyperstatSkill(si.getSkillId())
                && !SkillData.isSpLocked(si.getSkillId()) && SkillConstants.getLevelSourceSkill(si.getSkillId()) == 0;
    }

    protected static void handleFullSpReset(Char chr, Item item) {
        var cs = chr.getAvatarData().getCharacterStat();
        var isExtendSpJob = JobConstants.isExtendSpJob(chr.getJob());
        var extendSp = cs.getExtendSP();

        List<Skill> skillsToReset = new ArrayList<>();
        var totalReturnedSp = 0;
        for (var spSet : extendSp.getSpSet()) {
            int returnedSp = 0;
            var skills = chr.getSkillsByJobLevel(spSet.getJobLevel());
            for (var skill : skills) {
                var si = SkillData.getSkillInfoById(skill.getSkillId());
                if (isSpResettable(si)) {
                    returnedSp += skill.getCurrentLevel();
                    skill.setCurrentLevel(0);
                    skillsToReset.add(skill);
                }
            }
            if (isExtendSpJob) {
                spSet.setSp(spSet.getSp() + returnedSp);
            } else {
                totalReturnedSp += returnedSp;
            }
        }

        if (skillsToReset.isEmpty()) {
            // the client also refuses when no skill has SP in it (0x1453b98c0)
            chr.chatMessage("You have no skills to reset.");
            return;
        }
        if (!isExtendSpJob) {
            cs.addSp(totalReturnedSp);
        }

        skillsToReset.forEach(chr::addSkill);
        chr.write(WvsContext.changeSkillRecordResult(skillsToReset, true, false, false, false));
        chr.trimUnusableSp();

        Map<Stat, Object> stats = new HashMap<>();
        if (isExtendSpJob) {
            stats.put(Stat.sp, extendSp);
        } else {
            stats.put(Stat.sp, cs.getSp());
        }
        chr.write(WvsContext.statChanged(chr, stats));
        chr.consumeItem(item);
    }

    protected static void handleSingleSpReset(Char chr, InPacket inPacket, int jobLevel, Item item) {
        int toSkillId = inPacket.decodeInt();
        int fromSkillId = inPacket.decodeInt();

        if (!SkillConstants.isValidSkillForJobAndJobLevel(toSkillId, chr.getJob(), jobLevel)
        || !SkillConstants.isValidSkillForJobAndJobLevel(fromSkillId, chr.getJob(), jobLevel)) {
            chr.chatMessage("Invalid skill to reset from/to.");
            return;
        }

        var toSkill = chr.getSkill(toSkillId);
        var fromSkill = chr.getSkill(fromSkillId);

        var toSi = SkillData.getSkillInfoById(toSkillId);
        var fromSi = SkillData.getSkillInfoById(fromSkillId);

        if (fromSkill == null || !isSpResettable(fromSi) || fromSkill.getCurrentLevel() < 1) {
            chr.chatMessage("You don't have enough SP to reset from that skill.");
            return;
        }

        if (!isSpResettable(toSi) || (toSkill != null && toSkill.getCurrentLevel() >= toSkill.getMaxLevel())
                || toSkillId == fromSkillId) {
            chr.chatMessage("That skill is already at its maximum level.");
            return;
        }
        if (toSkill == null) {
            toSkill = SkillData.getSkillDeepCopyById(toSkillId);
            if (toSkill == null) {
                chr.chatMessage("Invalid skill to reset from/to.");
                return;
            }
            toSkill.setCurrentLevel(0);
        }

        toSkill.incCurrentLevel(1);
        fromSkill.incCurrentLevel(-1);

        chr.addSkill(toSkill);
        chr.addSkill(fromSkill);

        toSkill.updateToChar(chr);
        fromSkill.updateToChar(chr);
        chr.consumeItem(item);
    }

    protected static void handlePlatinumScissorsOfKarma(InPacket inPacket, Char chr, Item item) {
        inPacket.decodeInt();
        var slot = inPacket.decodeInt();

        var psokItem = chr.getEquipInventory().getItemBySlot(slot);
        if (psokItem == null) {
            chr.chatMessage("Could not find that item.");
            chr.dispose();
            return;
        }
        if (ItemRestrictions.refuse(chr, psokItem, ItemRestrictions.Operation.TRADE)) {
            return;
        }

        if (psokItem.applyPsok(chr)) {
            chr.consumeItem(item);
        }
    }

    protected static void displayEnchantHyperUpgrade(Client c, InPacket inPacket, Char chr) {
        var ePos = inPacket.decodeInt();
        var safeGuard = inPacket.decodeByte() != 0;
        // set by the client for items on its special-item list; the reply then carries one more int
        var extraCount = inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() != 0;
        // v271: the Star Force mode picked in the window (0..3); the reply echoes it, or the client asks again
        int mode = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
        var inv = ePos < 0 ? chr.getEquippedInventory() : chr.getEquipInventory();
        ePos = Math.abs(ePos);
        var equip = (Equip) inv.getItemBySlot(ePos);
        if (equip == null || equip.hasSpecialAttribute(EquipSpecialAttribute.Vestige) || !ItemConstants.isUpgradable(equip.getItemId())) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to enchant a non-enchantable equip (pos %d, itemid %d).",
                    chr.getId(), ePos, equip == null ? 0 : equip.getItemId()));
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }
        safeGuard &= equip.canSafeguardHyperUpgrade();
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        boolean alwaysSucceeds = settings.on(ServerFeatures.Feature.STAR_FORCE_ALWAYS_SUCCEEDS);
        // GMS Interactive: an item with upgrade slots left gets no cost or rates, and the window's
        // confirm stays inert without a display reply (272 0x142577b70); the enhance request refuses it too
        if (equip.getBaseStat(tuc) != 0 && !c.getWorld().isReboot()) {
            return;
        }
        c.write(FieldPacket.hyperUpgradeDisplay(equip,
                GameConstants.canStarForceDrop(equip),
                GameConstants.starForceCost(equip, mode, safeGuard),
                GameConstants.starForceCost(equip, mode, safeGuard),
                GameConstants.starForceChances(equip, mode, safeGuard, alwaysSucceeds, settings),
                equip.getDropStreak() >= 2,
                extraCount,
                mode)
        );
    }

    protected static void displayEnchantScrollUpgrade(Client c, InPacket inPacket, Char chr) {
        int ePos = inPacket.decodeInt();
        var inv = ePos < 0 ? chr.getEquippedInventory() : chr.getEquipInventory();
        ePos = Math.abs(ePos);
        var equip = (Equip) inv.getItemBySlot(ePos);
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.SLOT_SCROLL)) {
            chr.dispose();
            return;
        }
        if (equip == null || equip.hasSpecialAttribute(EquipSpecialAttribute.Vestige) || !ItemConstants.isUpgradable(equip.getItemId())) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to scroll a non-scrollable equip (pos %d, itemid %d).",
                    chr.getId(), ePos, equip == null ? 0 : equip.getItemId()));
            chr.dispose();
            return;
        }
        var suis = ItemConstants.getScrollUpgradeInfosByEquip(equip, ServerFeatures.forCharacter(chr));
        c.write(FieldPacket.scrollUpgradeDisplay(false, suis));
    }

    /** The 272 trace tab's mode byte: 0x142587640 and the trace pick 0x142589874 only ever set 0. */
    static final byte TRACE_MODE_IDENTICAL_ITEM = 0;
    /** 272 0x1408f2ca0: a trace takes exactly one identical item. */
    static final int TRACE_SPARES_NEEDED = 1;

    protected static void doEnchantTransmission(Client c, InPacket inPacket, Char chr) {
        inPacket.decodeInt(); // tick
        byte mode = inPacket.decodeByte();
        short tracePos = inPacket.decodeShort();
        int count = inPacket.decodeInt();
        if (count < 0 || count > inPacket.getUnreadAmount() / Short.BYTES) {
            log.error("Trace restoration with {} spares from character {}", count, chr.getId());
            c.write(FieldPacket.showTraceRestorationFail());
            return;
        }
        short[] sparePositions = new short[count];
        for (int i = 0; i < count; i++) {
            sparePositions[i] = inPacket.decodeShort();
        }
        if (restoreTrace(chr, mode, tracePos, sparePositions)) {
            c.write(FieldPacket.showTraceRestorationResult(tracePos, mode));
        } else {
            c.write(FieldPacket.showTraceRestorationFail());
        }
    }

    /**
     * Restores the trace at tracePos with one intact copy of the same item from the Equip inventory: the copy is used
     * up and the trace becomes the item again with everything it kept (stars set when it was destroyed, potential,
     * flames, scrolls, soul). A Zero weapon trace comes back with its worn basic weapon instead.
     */
    static boolean restoreTrace(Char chr, byte mode, short tracePos, short[] sparePositions) {
        boolean locked = CharacterMutation.lockMutable(chr);
        try {
            var traceInv = tracePos < 0 ? chr.getEquippedInventory() : chr.getEquipInventory();
            Equip trace = traceInv.getItemBySlot(tracePos) instanceof Equip e ? e : null;
            if (trace == null || !trace.hasSpecialAttribute(EquipSpecialAttribute.Vestige)) {
                log.error("Trace restoration: no trace at {} for character {}", tracePos, chr.getId());
                return false;
            }
            if (ZeroWeaponModule.replacementFor(chr, trace) != null) {
                return ZeroWeaponModule.restore(chr, trace);
            }
            if (mode != TRACE_MODE_IDENTICAL_ITEM || sparePositions.length != TRACE_SPARES_NEEDED
                    || sparePositions[0] <= 0) {
                log.error("Trace restoration of {}: mode {}, spares {} from character {}", trace.getItemId(), mode,
                        Arrays.toString(sparePositions), chr.getId());
                return false;
            }
            Equip spare = chr.getEquipInventory().getItemBySlot(sparePositions[0]) instanceof Equip e ? e : null;
            if (spare == null || spare == trace || spare.getItemId() != trace.getItemId()
                    || spare.hasSpecialAttribute(EquipSpecialAttribute.Vestige)) {
                log.error("Trace restoration of {}: spare at {} is {} for character {}", trace.getItemId(),
                        sparePositions[0], spare == null ? 0 : spare.getItemId(), chr.getId());
                return false;
            }
            chr.consumeItemFull(spare);
            trace.removeVestige();
            trace.updateToChar(chr);
            return true;
        } finally {
            CharacterMutation.unlock(locked);
        }
    }

    // Etc/GL_StarforceRecovery.img: the set items each Star Core restores
    private static final Set<Integer> STAR_CORE_SETS = Set.of(462, 442, 443, 444, 445, 446, 447, 448, 449, 450, 451,
            457, 458, 459, 460, 461, 287, 289, 310, 119, 120, 25, 26, 27, 28, 29, 247, 248, 249, 250, 251, 504, 505, 506,
            507, 508, 617, 618, 619, 620, 621, 315, 316, 317, 318, 328, 127, 128, 129, 130, 131, 473, 782);
    private static final int STAR_CORE = 4037448;
    private static final int DAWN_STAR_CORE = 4037449;
    private static final int PITCHED_STAR_CORE = 4037450;

    private static boolean starCoreRestores(int coreId, Equip trace) {
        int setId = trace.getInfo() == null ? 0 : trace.getInfo().getSetItemID();
        return switch (coreId) {
            case STAR_CORE -> STAR_CORE_SETS.contains(setId);
            case DAWN_STAR_CORE -> setId == 869;
            case PITCHED_STAR_CORE -> setId == 677;
            default -> false;
        };
    }

    /** @return an Etc stack of a Star Core that restores this trace, or null */
    public static Item restoringStarCore(Char chr, Equip trace) {
        for (int id : new int[]{STAR_CORE, DAWN_STAR_CORE, PITCHED_STAR_CORE}) {
            Item core = chr.getEtcInventory().getItemByItemID(id);
            if (core != null && starCoreRestores(id, trace)) {
                return core;
            }
        }
        return null;
    }

    /** @return an intact copy of the trace's item in the Equip inventory (fewest stars first), or null */
    public static Equip identicalIntactItem(Char chr, Equip trace) {
        Equip best = null;
        for (Item item : chr.getEquipInventory().getItems()) {
            if (item instanceof Equip e && e != trace && e.getItemId() == trace.getItemId()
                    && !e.hasSpecialAttribute(EquipSpecialAttribute.Vestige)
                    && (best == null || e.getChuc() < best.getChuc())) {
                best = e;
            }
        }
        return best;
    }

    /**
     * Trace Restoration with a Star Core instead of an identical item (set equipment only): 272 In 2078
     * (0x142588660), 271.5 sub 9; int tick, short Etc slot, short trace.
     */
    protected static void doStarCoreTraceRestoration(Client c, InPacket inPacket, Char chr) {
        inPacket.decodeInt(); // tick
        short corePos = inPacket.decodeShort();
        short tracePos = inPacket.decodeShort();
        if (restoreTraceWithStarCore(chr, corePos, tracePos)) {
            c.write(FieldPacket.showTraceRestorationResult(tracePos, TRACE_MODE_IDENTICAL_ITEM));
        } else {
            c.write(FieldPacket.showTraceRestorationFail());
        }
    }

    static boolean restoreTraceWithStarCore(Char chr, short corePos, short tracePos) {
        boolean locked = CharacterMutation.lockMutable(chr);
        try {
            var traceInv = tracePos < 0 ? chr.getEquippedInventory() : chr.getEquipInventory();
            Item core = chr.getInventoryByType(InvType.ETC).getItemBySlot(corePos);
            Equip trace = traceInv.getItemBySlot(tracePos) instanceof Equip e ? e : null;
            if (core == null || trace == null || !trace.hasSpecialAttribute(EquipSpecialAttribute.Vestige)
                    || !starCoreRestores(core.getItemId(), trace)) {
                log.error(String.format("Star Core trace restoration failed: core = %s, trace = %s", core, trace));
                return false;
            }
            chr.consumeItem(core);
            trace.removeVestige();
            trace.updateToChar(chr);
            return true;
        } finally {
            CharacterMutation.unlock(locked);
        }
    }

    protected static void doEnchantHyperUpgrade(Client c, InPacket inPacket, Char chr, boolean extraInts) {
        // v271 (client 0x1421f4b50): type 1 / 7, int tick, int pos, int, int, byte safeguard, byte, byte, byte,
        // string, [type 7: int, int], int mode (the destroy-rate slider, 0..3)
        inPacket.decodeInt(); //tick
        int eqpPos = inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeInt();

        boolean equippedInv = eqpPos < 0;
        var inv = equippedInv ? chr.getEquippedInventory() : chr.getEquipInventory();
        var equip = (Equip) inv.getItemBySlot(Math.abs(eqpPos));

        boolean safeGuard = inPacket.decodeByte() != 0 && equip != null && equip.canSafeguardHyperUpgrade();
        inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeString();
        if (extraInts && inPacket.getUnreadAmount() >= 8) {
            inPacket.decodeInt();
            inPacket.decodeInt();
        }
        int mode = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;

        if (equip == null) {
            chr.chatMessage("Could not find the given equip.");
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }

        if (ItemConstants.isUpgradable(equip.getItemId()) && equip.getBaseStat(tuc) != 0 && !c.getWorld().isReboot()) {
            chr.chatMessage("Use up this item's upgrade slots (scrolls or Spell Traces) before Star Force.");
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }

        if (!ItemConstants.isUpgradable(equip.getItemId())
                || equip.getChuc() >= GameConstants.getMaxStars(equip)
                || equip.hasSpecialAttribute(EquipSpecialAttribute.Vestige) || ZeroWeaponModule.partnerBlocks(chr, equip)) {
            chr.chatMessage("Equipment cannot be enhanced.");
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }

        long cost = GameConstants.starForceCost(equip, mode, safeGuard);

        if (chr.getMoney() < cost) {
            chr.chatMessage("Mesos required: " + NumberFormat.getNumberInstance(Locale.US).format(cost));
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }

        Equip oldEquip = equip.deepCopy();
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        boolean alwaysSucceeds = settings.on(ServerFeatures.Feature.STAR_FORCE_ALWAYS_SUCCEEDS);
        int[] chances = GameConstants.starForceChances(equip, mode, safeGuard, alwaysSucceeds, settings);
        int boomRoom = ZeroWeaponModule.isZeroWeapon(chr, equip) ? ZeroWeaponModule.WEAPON_SLOTS : 1;
        boolean guarded = GameConstants.starForceGuarded(equip, safeGuard);
        if (equippedInv && chances[1] > 0 && !guarded && chr.getEquipInventory().getEmptySlots() < boomRoom) {
            c.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage("You do not have enough space in your "
                    + "equip inventory in case your item gets destroyed.")));
            return;
        }

        int roll = GameConstants.rollStarForce(chances, true);
        var success = roll == 1;
        boolean destroyPrevented = roll == 2 && guarded;
        boolean boom = roll == 2 && !guarded;
        boolean canDegrade = GameConstants.canStarForceDrop(equip);
        if (success) {
            equip.setChuc((short) (equip.getChuc() + 1));
            equip.setDropStreak(0);
        } else if (boom) {
            if (!destroyByStarForce(chr, equip)) {
                chr.deductMoney(cost, ProgressionLog.Sink.STAR_FORCE);
                ZeroWeaponModule.destroy(chr, equip);
                c.write(FieldPacket.showUpgradeResult(oldEquip, equip, success, boom, canDegrade, false));
                chr.dispose();
                return;
            }
        } else if (canDegrade) {
            equip.setChuc((short) (equip.getChuc() - 1));
            equip.setDropStreak(equip.getDropStreak() + 1);
        }
        net.swordie.ms.client.character.achievement.MapleAchievements.onStarForce(chr, success ? "success" : boom ? "destroy" : "fail", equip.getChuc());
        equip.recalcEnchantmentStats();
        oldEquip.recalcEnchantmentStats();
        equip.replaceInChar(chr);

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, eqpPos);
            otherEquip.copyChucFrom(equip);
            otherEquip.replaceInChar(chr);
        }

        net.swordie.ms.client.character.HyperBlink.onStarForce(chr, equip.getItemId(), success, equip.getChuc());
        chr.deductMoney(cost, ProgressionLog.Sink.STAR_FORCE);
        c.write(FieldPacket.showUpgradeResult(oldEquip, equip, success, boom, canDegrade, destroyPrevented));
    }

    /**
     * Star Force destruction: the stars fall to what the trace comes back with (GMS: 15-19 -> 12, 20 -> 15, 21-22 ->
     * 17, ...) and the item becomes a trace.
     *
     * @return false for a Zero weapon, which keeps the lower stars and goes to {@link ZeroWeaponModule#destroy}
     */
    public static boolean destroyByStarForce(Char chr, Equip equip) {
        equip.setChuc((short) GameConstants.getStarForceRecoveryStars(equip, equip.getChuc()));
        if (ZeroWeaponModule.isZeroWeapon(chr, equip)) {
            return false;
        }
        equip.makeVestige();
        return true;
    }

    public static boolean enhanceItem(Char chr, Equip equip, boolean advanced, boolean safeguard) {
        if (equip == null) {
            chr.chatMessage("Could not find the given equip.");
            return false;
        }

        if (equip.cannotBeEnhanced(chr)) {
            chr.chatMessage("Equipment cannot be enhanced.");
            return false;
        }

        long cost = GameConstants.getEnchantmentMesoCost(equip);
        long nxCost = 0;

        if (chr.getMoney() < cost) {
            chr.chatMessage("Mesos required: " + NumberFormat.getNumberInstance(Locale.US).format(cost));
            return false;
        }

        Equip oldEquip = equip.deepCopy();
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        boolean alwaysSucceeds = settings.on(ServerFeatures.Feature.STAR_FORCE_ALWAYS_SUCCEEDS);
        // the window's standard odds (slider 1), destroy as a share of the failures
        int[] chances = GameConstants.starForceChances(equip, 0, false, alwaysSucceeds, settings);
        if (advanced) {
            chances[0] = Math.min(1000, chances[0] + 100);
            nxCost = GameConstants.getEnchantmentNxCost(equip, cost);
        }
        if (safeguard) {
            chances[1] = 0; // the no-boom scroll never destroys
        }

        if (chr.getNX() < nxCost) {
            chr.chatMessage("NX required: " + NumberFormat.getNumberInstance(Locale.US).format(nxCost));
            return false;
        }

        int boomRoom = ZeroWeaponModule.isZeroWeapon(chr, equip) ? ZeroWeaponModule.WEAPON_SLOTS : 1;
        if (equip.getInvType() == EQUIPPED && chances[1] > 0 && chr.getEquipInventory().getEmptySlots() < boomRoom) {
            chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage("You do not have enough space in your "
                    + "equip inventory in case your item gets destroyed.")));
            return false;
        }

        int roll = GameConstants.rollStarForce(chances, false); // Enhancement Scrolls: the base rate
        var success = roll == 1;
        boolean boom = roll == 2;
        boolean canDegrade = GameConstants.canStarForceDrop(equip);
        if (success) {
            equip.setChuc((short) (equip.getChuc() + 1));
            equip.setDropStreak(0);
        } else if (boom) {
            if (!destroyByStarForce(chr, equip)) {
                chr.deductMoney(cost, ProgressionLog.Sink.STAR_FORCE);
                chr.deductNX((int) nxCost);
                ZeroWeaponModule.destroy(chr, equip);
                return true;
            }
        } else if (canDegrade) {
            equip.setChuc((short) (equip.getChuc() - 1));
            equip.setDropStreak(equip.getDropStreak() + 1);
        }
        chr.deductMoney(cost, ProgressionLog.Sink.STAR_FORCE);
        chr.deductNX((int) nxCost);
        equip.recalcEnchantmentStats();
        oldEquip.recalcEnchantmentStats();
        equip.updateToChar(chr);

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, equip.getBagIndex());
            otherEquip.copyChucFrom(equip);
            otherEquip.updateToChar(chr);
        }

        return true;
    }

    protected static void doEnchantScrollUpgrade(Client c, InPacket inPacket, Char chr) {
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.SLOT_SCROLL)) {
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            chr.dispose();
            return;
        }
        inPacket.decodeInt();// tick
        short pos = inPacket.decodeShort();
        int scrollIndex = inPacket.decodeInt();
        Inventory inv = pos < 0 ? chr.getEquippedInventory() : chr.getEquipInventory();
        pos = (short) Math.abs(pos);
        Equip equip = (Equip) inv.getItemBySlot(pos);

        if (equip != null && ZeroWeaponModule.partnerBlocks(chr, equip)) {
            chr.chatMessage("Restore Lapis and Lazuli before enhancing them.");
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }
        if (equip == null || equip.hasSpecialAttribute(EquipSpecialAttribute.Vestige)) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to enchant a non-scrollable equip (pos %d, itemid %d).",
                    chr.getId(), pos, equip == null ? 0 : equip.getItemId()));
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }

        FeatureValues settings = ServerFeatures.forCharacter(chr);
        List<ScrollUpgradeInfo> suis = ItemConstants.getScrollUpgradeInfosByEquip(equip, settings);
        if (scrollIndex < 0 || scrollIndex >= suis.size()) {
            chr.getOffenseManager().addOffense(String.format("Characer %d tried to spell trace scroll with an invalid scoll ID (%d, "
                    + "itemID %d).", chr.getId(), scrollIndex, equip.getItemId()));
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }

        ScrollUpgradeInfo sui = suis.get(scrollIndex);
        if (!chr.hasItemCount(ItemConstants.SPELL_TRACE_ID, sui.getCost())) {
            chr.write(FieldPacket.showUnknownEnchantFailResult((byte) 0));
            return;
        }
        Equip prevEquip = equip.deepCopy();
        chr.consumeItem(ItemConstants.SPELL_TRACE_ID, sui.getCost());
        boolean success = sui.applyTo(equip, chr, settings);
        net.swordie.ms.client.character.achievement.MapleAchievements.onSpellTrace(chr, sui.getCost(), success, sui.getChance(),
                sui.getType() == SpellTraceScrollType.Innocence ? "innocent" : sui.getType() == SpellTraceScrollType.CleanSlate ? "white" : "");
        equip.recalcEnchantmentStats();
        String desc = success ? "Your item has been upgraded." : "Your upgrade has failed.";
        chr.write(FieldPacket.showScrollUpgradeResult(false, success ? 1 : 0, desc, prevEquip, equip));

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, pos);
            otherEquip.copyScrollStatsFrom(equip);
            otherEquip.copyAttributesFrom(equip);
            otherEquip.updateToChar(chr);
        }

        equip.updateToChar(chr);
        suis = ItemConstants.getScrollUpgradeInfosByEquip(equip, settings);
        c.write(FieldPacket.scrollUpgradeDisplay(false, suis));

        var props = new HashMap<String, Object>();
        props.put("equip", equip);

        chr.getScriptManager().startScript(0, "custom_reapply_helper_scrolls", ScriptType.Npc, props);
    }

    /** The Beast Tamer modes in the order the SP reset request numbers them. */
    private static final JobConstants.JobEnum[] BEAST_TAMER_MODES = {JobConstants.JobEnum.BEAST_TAMER_1,
            JobConstants.JobEnum.BEAST_TAMER_2, JobConstants.JobEnum.BEAST_TAMER_3, JobConstants.JobEnum.BEAST_TAMER_4};

    public static void handleBeastTamerSpReset(Char chr, InPacket inPacket, Item item) {
        if (!JobConstants.isBeastTamer(chr.getJob())) {
            chr.chatMessage("Only Beast Tamers can use this item.");
            chr.dispose();
            return;
        }

        // the request numbers the modes 1-4: Bear, Leopard, Hawk, Cat
        int mode = inPacket.decodeInt() - 1;
        if (mode < 0 || mode >= BEAST_TAMER_MODES.length) {
            chr.chatMessage("Unknown BT SP reset request.");
            return;
        }
        int rootId = BEAST_TAMER_MODES[mode].getJobId();

        var sp = 0;
        Set<Skill> resetSkills = new HashSet<>();

        for (var skill : chr.getSkills()) {
            if (skill.getRootId() == rootId) {
                sp += skill.getCurrentLevel();
                skill.setCurrentLevel(0);
                resetSkills.add(skill);
            }
        }

        chr.addStatAndSendPacket(Stat.sp, sp);
        chr.write(WvsContext.changeSkillRecordResult(resetSkills));

        chr.consumeItem(item);
    }

    public static void handleFamiliarSlotExpansionCoupon(InPacket inPacket, Char chr, Item item) {
        var slotInc = 5; // item increases familiar slots by 5 slots.

        FamiliarCodexManager fcm = chr.getFamiliarCodexManager();
        fcm.incFamiliarSlots(slotInc);
        fcm.updateForClient(FamiliarCodexUpdateMask.FamiliarSlots.getVal());
        chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.FamiliarSlotExpanded, true));
        chr.consumeItem(item);
    }

    public static void handleRedFamiliarCard(InPacket inPacket, Char chr, Item item) {
        int familiarId = inPacket.decodeInt();
        rerollFamiliarPotential(chr, item, familiarId, true);
    }

    public static void handleMysticalFamiliarCard(InPacket inPacket, Char chr) {
        inPacket.decodeInt(); // tick
        short pos = inPacket.decodeShort();
        int itemId = inPacket.decodeInt();
        int familiarId = inPacket.decodeInt();
        Item item = chr.getConsumeInventory().getItemBySlot(pos);
        if (item == null || item.getItemId() != itemId || !ItemConstants.isMysticalFamiliarCard(itemId)) {
            chr.dispose();
            return;
        }
        rerollFamiliarPotential(chr, item, familiarId, false);
        chr.dispose();
    }

    private static void rerollFamiliarPotential(Char chr, Item item, int familiarId, boolean canGradeUp) {
        Familiar f = chr.getFamiliarByID(familiarId);
        if (f == null) {
            chr.dispose();
            return;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        f.rerollPotentialLines(chr, settings);
        if (canGradeUp && Util.succeedProp(GameConstants.boosted(GameConstants.RANK_UP_CHANCE, settings))) {
            f.doGradeUp(chr, settings);
        }
        chr.write(UserLocal.familiarAddResult(f, FamiliarModifiedMask.PotLines0.getVal() + FamiliarModifiedMask.PotLines1.getVal()));
        chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.ReleaseOption, true));
        chr.consumeItem(item);
    }

    public static void handleFamiliarBreakthroughCard(InPacket inPacket, Char chr, Item item) {
        byte unk = inPacket.decodeByte();
        int familiarId = inPacket.decodeInt();
        Familiar f = chr.getFamiliarByID(familiarId);
        if (f == null) {
            chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.MaxLvIncreased, false));
            return;
        }
        var curCap = f.getCapLevel();
        f.incCapLevel();
        var newCap = f.getCapLevel();
        boolean success = newCap > curCap;
        if (success && f.levelToCap()) { // and level up to the new cap at once
            chr.write(UserLocal.familiarAddResult(f, FamiliarModifiedMask.Level.getVal()
                    + FamiliarModifiedMask.LvExp.getVal() + FamiliarModifiedMask.LvMaxExp.getVal()
                    + FamiliarModifiedMask.Attack.getVal() + FamiliarModifiedMask.Defense.getVal()));
        }
        chr.write(UserLocal.familiarModifyResult(FamiliarModifiedType.MaxLvIncreased, success));
        if (success) {
            chr.consumeItem(item);
        }
    }

    public static void handleKaiserChangeColorCoupon(Char chr, Item item) {
        var itemId = item.getItemId();

        var extern = chr.getKaiserColourExtern();
        var inner = chr.getKaiserColourInner();
        var premium = chr.getKaiserColourPremium();
        switch (itemId) {
            case ItemConstants.FINAL_FORM_MAIN_COLOR_CHANGE_COUPON:
                extern = Util.getRandom(0, 75) * 10;
                break;
            case ItemConstants.FINAL_FORM_SUB_COLOR_CHANGE_COUPON:
                inner = Util.getRandom(0, 75) * 10;
                break;
            case ItemConstants.FINAL_FORM_PREMIUM_BLACK_COUPON:
                extern = 842;
                inner = 0;
                premium = true;
                break;
            case ItemConstants.FINAL_FORM_RESET_COUPON:
                extern = 0;
                inner = 0;
                premium = false;
                break;
        }
        chr.changeKaiserColour(extern, inner, premium);
        chr.consumeItem(item);
    }

    public static void handleItemTag(Char chr, InPacket inPacket, Item item) {
        var equipPos = inPacket.decodeShort();
        Equip equip = (Equip) chr.getEquippedInventory().getItemBySlot(equipPos);
        if (item.getItemId() == ItemConstants.ITEM_TAG_CLEAR) {
            if (equip.getOwner().length() == 0) {
                chr.chatMessage("This item does not have an owner.");
                return;
            }
            equip.setOwner("");
        } else {
            if (equip.getOwner().length() > 0) {
                chr.chatMessage("This item already has an owner.");
                return;
            }
            equip.setOwner(chr.getName());

        }
        equip.updateToChar(chr);
        chr.consumeItem(item);
    }

    public static void displayAdBoard(Char chr, String msg) {
        if (msg.length() == 0) {
            chr.chatMessage("You cannot put up an empty message.");
            return;
        }

        if (msg.length() > GameConstants.MAX_AD_BOARD_MSG_LEN) {
            chr.chatMessage("This messsage is too long.");
            return;
        }
        chr.setADBoardRemoteMsg(msg);
        chr.getField().broadcastPacket(UserPacket.adBoard(chr));
    }

    public static void handleUserLotteryItemUseRequest(Char chr, Item item, int unk1, int unk2, int quantity) {

        var itemId = item.getItemId();

        if (ItemConstants.isLotteryItem(itemId)) {
            List<DropInfo> rewardPool = new ArrayList<>(LotteryItemConstants.getRewardPoolFromLotteryItem(itemId));
            Collections.shuffle(rewardPool);

            if (rewardPool.size() == 0) {
                chr.chatMessage("This Lottery Item does not have any rewards");
                return;
            }

            if (chr.getEquipInventory().isFull() || chr.getConsumeInventory().isFull() || chr.getEtcInventory().isFull() || chr.getInstallInventory().isFull()) {
                chr.chatMessage("Make sure you have enough space in your inventory");
                return;
            }

            if (unk1 == 0 && unk2 == 0) {
                // Click to Spin
                chr.write(UserLocal.doLotteryUI(item, rewardPool.stream().map(DropInfo::getItemID).collect(Collectors.toList())));
            }

            if (unk1 == 1 && unk2 == 1) {
                // Spinning
            }

            if (unk1 == 1 && unk2 == 0) {
                // Finished Spinning
                var inv = chr.getInventoryByType(item.getInvType());
                if (item.getQuantity() <= 0 || inv == null || inv.getItemBySlot(item.getBagIndex()) != item) {
                    // the box must still be in that slot (the quantity is never taken from the client)
                    chr.dispose();
                    return;
                }
                var rewardedItem = LotteryItemConstants.getRandomItemFromRewardPool(itemId);
                chr.consumeItem(item, 1); // consume one lottery box
                chr.addItemToInventory(rewardedItem.getItemID(), rewardedItem.getQuantity()); // give reward
                net.swordie.ms.client.character.achievement.MapleAchievements.onLottery(chr, itemId, rewardedItem.getItemID());
                chr.write(UserPacket.effect(Effect.lotteryUIResult(rewardedItem.getItemID(), rewardedItem.getQuantity()))); // effects that go with the lottery UI
                chr.write(UserPacket.effect(Effect.lotteryUse(itemId))); // effects that go with the lottery UI

                // Ensure next reward is not the same quantity
                rewardedItem.generateNextDrop();
            }
        }

        switch (itemId) {
            case ItemConstants.RANDOM_CHAIR_BOX:
                var script = "consume_" + itemId;
                chr.getScriptManager().startScript(itemId, script, ScriptType.Item);
                break;
        }
    }

    public static void handleCartasPearl(InPacket inPacket, Char chr, Item item) {
        var newEarVal = inPacket.decodeInt();

        if (newEarVal >= EarStyle.values().length) {
            chr.chatMessage("Unknown selected value.");
            return;
        }

        var avatarLook = chr.getAvatarData().getAvatarLook();

        if (newEarVal == avatarLook.getEarStyle().ordinal()) {
            chr.chatMessage("You already have this ear shape.");
            return;
        }

        var newStyle = EarStyle.values()[newEarVal];
        avatarLook.setEarStyle(newStyle);
        if (chr.getAvatarData().getZeroAvatarLook() != null) {
            chr.getAvatarData().getZeroAvatarLook().setEarStyle(newStyle);
        }

        chr.consumeItem(item);

        chr.getField().broadcastPacket(UserRemote.avatarModified(chr, AvatarModifiedMask.AvatarLook.getVal(), (byte) 0), chr);
    }

    /** what an assist scroll puts on an equip (resources/data/assist-scrolls.tsv) */
    private record AssistScroll(List<EquipAttribute> attributes, boolean lite, boolean superiorOnly, boolean reset,
                                boolean cash) {
    }

    /** Lite assist scrolls only work on equips up to this level */
    private static final int LITE_ASSIST_MAX_LEVEL = 105;

    private static final Supplier<Map<Integer, AssistScroll>> ASSIST_SCROLLS = DataTable.cached("assist-scrolls", t -> {
        Map<Integer, AssistScroll> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            List<EquipAttribute> attributes = new ArrayList<>();
            for (String a : r.str("attributes").split(",")) {
                if (!a.isBlank()) {
                    attributes.add(EquipAttribute.valueOf(a.trim()));
                }
            }
            m.put(r.i("item"), new AssistScroll(List.copyOf(attributes), r.b("lite"), r.b("superiorOnly"), r.b("reset"),
                    r.b("cash")));
        }
        return m;
    });

    /** Cash-tab assist scrolls (Shielding Ward, Shield, Guardian, Innocence, Luck's Key, pet ones). */
    public static boolean isCashAssistScroll(int itemId) {
        AssistScroll scroll = assistScroll(itemId);
        return scroll != null && scroll.cash();
    }

    private static AssistScroll assistScroll(int scrollId) {
        return ASSIST_SCROLLS.get().get(scrollId);
    }

    /**
     * Puts an assist scroll's protection on an equip: Lucky Day (+10% on the next scroll), Shielding Ward (not
     * destroyed), Shield (upgrade slot kept), Guardian (the next failed scroll isn't used up); Innocence resets the
     * equip's scroll stats. Lite versions only work on equips up to level 105.
     *
     * @return whether it was applied (the player is told why not)
     */
    protected static boolean applyAssistScroll(Char chr, int scrollId, Equip equip) {
        if (ItemRestrictions.refuse(chr, equip, ItemRestrictions.Operation.ENHANCE)) {
            return false;
        }
        if (!HeroicRules.allowsEnhancement(HeroicRules.type(chr), Enhancement.SLOT_SCROLL)) {
            chr.dispose();
            return false;
        }
        AssistScroll scroll = assistScroll(scrollId);
        if (scroll == null) {
            chr.chatMessage("This scroll can't be used yet.");
            return false;
        }
        if (scroll.lite() && equip.getReqLevel() > LITE_ASSIST_MAX_LEVEL) {
            chr.chatMessage("This scroll only works on equipment up to level 105.");
            return false;
        }
        var info = ItemData.getEquipInfoById(equip.getItemId());
        if (scroll.superiorOnly() && (info == null || !info.isSuperiorEqp())) {
            chr.chatMessage("This scroll only works on Superior equipment.");
            return false;
        }
        if (scroll.reset()) {
            equip.resetStats();
        }
        for (EquipAttribute attribute : scroll.attributes()) {
            equip.addAttribute(attribute);
        }
        return true;
    }

    public static void handleAddEquipAttributeScroll(InPacket inPacket, Char chr, Item scroll) {
        var invTypeNum = inPacket.decodeShort();
        var equipPos = inPacket.decodeShort();

        var invType = equipPos < 0 ? EQUIPPED : EQUIP;
        Equip equip = (Equip) chr.getInventoryByType(invType).getItemBySlot(equipPos);
        if (scroll == null || equip == null) {
            chr.chatMessage(SystemNotice, "Could not find scroll or equip.");
            return;
        }

        if (!applyAssistScroll(chr, scroll.getItemId(), equip)) {
            return;
        }
        if (ItemConstants.isLongOrBigSword(equip.getItemId()) && JobConstants.isZero(chr.getJob())
                && scroll.getItemId() / 100 == 50642) {
            Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, equipPos);
            if (otherEquip != null) {
                otherEquip.resetStats();
            }
        }

        chr.write(FieldPacket.showItemUpgradeEffect(chr.getId(), true, false, scroll.getItemId(), equip.getItemId(), false));

        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())) {
            Equip otherEquip = ZeroWeaponModule.equipInOtherSlot(chr, equipPos);
            otherEquip.copyAttributesFrom(equip);
            otherEquip.updateToChar(chr);

            chr.write(ZeroPool.egoEquipComplete(true, true));
        }

        equip.updateToChar(chr);
        chr.consumeItem(scroll);
    }
}
