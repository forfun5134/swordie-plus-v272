package net.swordie.ms.client.character;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.friend.FriendshipRingService;
import net.swordie.ms.client.jobs.adventurer.pirate.Corsair;
import net.swordie.ms.client.jobs.adventurer.thief.BladeMaster;
import net.swordie.ms.client.jobs.resistance.WildHunter;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.client.character.emoticons.ChatEmoticons;
import net.swordie.ms.client.character.familiar.FamiliarCodexManager;
import net.swordie.ms.client.character.familiar.FamiliarModifiedMask;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.client.character.info.ZeroInfoFlag;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.modules.BagItemModule;
import net.swordie.ms.client.character.modules.LinkSkillsModule;
import net.swordie.ms.client.character.potential.CharacterPotential;
import net.swordie.ms.client.character.quest.GmsRecordIds;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.ChosenSkill;
import net.swordie.ms.client.character.skills.CoreAura;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.StolenSkill;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.union.UnionArtifactModule;
import net.swordie.ms.client.character.skills.vmatrix.MatrixSlot;
import net.swordie.ms.client.soulcollection.SoulCollectionEntry;
import net.swordie.ms.client.jobs.resistance.WildHunterInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.DamageSkinConstants;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.DBChar;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.connection.packet.BeautyAlbumPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.client.character.familiar.FamiliarPresets;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Util;
import net.swordie.ms.client.character.keys.CustomKeyRecords;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import net.swordie.ms.handlers.user.GameSettingHandler;

import java.util.*;
import java.util.stream.Collectors;

public class CharEncoder {

    /**
     * Encodes this Char's info inside a given {@link OutPacket}, with given info (CharacterData::Decode, v265 order).
     *
     * @param outPacket The OutPacket this method should encode to.
     * @param mask      Which info should be encoded.
     */
    /** v271 CharacterData selector bytes (mask[n] = 1 selects Fn; client decoder 0x1407c9950). */
    private static final int V271_F_CHARACTER = 0;
    private static final int V271_F_MONEY = 1;
    private static final int V271_F_EQUIP = 2;
    private static final int V271_F_CONSUME = 3;
    private static final int V271_F_INSTALL = 4;
    private static final int V271_F_ETC = 5;
    private static final int V271_F_CASH = 6;
    private static final int V271_F_INVENTORY_SIZE = 7;
    private static final int V271_F_DECORATION = 44;
    private static final int V271_F_INVENTORY_STATE = 64;
    private static final int V271_F_SKILL = 8;
    private static final int V271_F_QUEST = 9;
    private static final int V271_F_QUEST_COMPLETE = 14;
    private static final int V271_F_SKILL_COOLTIME = 15;
    private static final int V271_F_QUEST_EX = 16;
    private static final int V271_F_WORLD_SHARE = 19;
    private static final int V271_F_COLLECTION_RECORDS = 47;
    private static final int V271_F_LINK_OWNER = 73;
    private static final int V271_F_LINK_SOURCES = 71;
    private static final int V271_F_LINK_LEVELS = 74;
    private static final int V271_F_LINK_PRESETS = 72;
    private static final int V271_F_VMATRIX = 50;
    private static final int V271_F_HEXA_SKILLS = 59;
    private static final int V271_F_HEXA_STATS = 60;
    private static final int V271_F_ERDA_LINK = 88;
    private static final int V271_F_UNION_ARTIFACT = 63;
    private static final int V271_F_F0_TIME = 62;
    private static final int V271_F_DAMAGE_SKIN_SLOTS = 66;
    private static final int V271_F_DAMAGE_SKINS = 67;
    private static final int V271_F_FAMILIAR = 86;
    private static final int V271_F_ABILITY = 28; // selector 0x1489bf2b0: Inner Ability presets (0x140788ce0)
    private static final int V271_F_HONOR = 29; // selector 0x1489c0040: honor level, honor EXP
    private static final int V271_F_BEAUTY_ALBUM = 89;
    private static final int V271_F_CHAT_EMOTICONS = 56;
    private static final int V271_F_ISN_RECORDS = 78;
    private static final int V271_F_NX_RECORDS = 37;
    private static final int V271_F_ZERO_INFO = 40;
    private static final int V271_F_ACCOUNT_ROWS = 41; // selector 0x1489c0d30: 4 n x (4, 4) at +0x1277
    // F41's one row: the account id, then -1
    private static final int ACCOUNT_ROW_VALUE = -1;
    private static final int ZERO_INFO_JOB_SPAN = 100;
    private static final int V271_F_MINIGAME_RECORDS = 10;
    private static final int V271_F_RINGS = 11;
    private static final int V271_F_TELEPORT_ROCKS = 12;
    private static final int V271_F_SHOP_BUY_LIMITS = 23;
    private static final int V271_F_SHOP_BUY_LIMITS_2 = 52;
    private static final int V271_F_SHOP_BUY_LIMITS_3 = 68;
    private static final int V271_F_STOLEN_SKILLS = 26;
    private static final int V271_F_CHOSEN_SKILLS = 25;
    private static final int V271_F_SOUL_COLLECTION = 45;
    private static final int V271_F_DRESS_UP = 32;
    // Phantom's Steal Skill slots over the five job tabs (4, 4, 3, 3, 2), and one chosen skill per tab
    private static final int STOLEN_SKILL_SLOTS = 16;
    private static final int CHOSEN_SKILL_TABS = 5;
    // F12 map lists in read order; the client's MAP_TRANSFER_RESULT item type 5 (Hyper Teleport Rock) is the last
    private static final int REGULAR_ROCK_SLOTS = 5;
    private static final int VIP_ROCK_SLOTS = 10;
    private static final int THIRD_ROCK_SLOTS = 13;

    // client reads a pet skill cool time <= 0 as ready; GMS sends -2
    private static final int PET_SKILL_READY = -2;
    // -1 = none (0 hides every skill level)
    private static final int NO_RESTRICTED_SKILL_SET = -1;
    // honor level; the system is gone and GMS always sends 1
    private static final int HONOR_LEVEL = 1;
    // ends one bag's item list
    private static final int BAG_LIST_END = -1;
    // empty familiar badge slot
    private static final byte NO_FAMILIAR_BADGE = -1;
    // F85 familiar block flags: which parts follow
    private static final int FAMILIAR_CODEX_RECORD = 1;
    private static final int FAMILIAR_LIST = 2;
    private static final int FAMILIAR_BADGE_PAGES = 4;
    private static final int FAMILIAR_PRESETS = 8;
    // red leaf info int, meaning unknown; the reference tree sends 4
    private static final int RED_LEAF_REFERENCE_VALUE = 4;

    /**
     * The v271 CharacterData with F0 (character), F1 (money), F7 (inventory sizes) and, unless
     * test.fieldItems=false, the item sections (F2-F6, F44, F64). No skills, quests or other sections. Every read the
     * v271 full decoder (0x1407c9950, mode 0) does for this selection, in order:
     * B100 mask; the unconditional prefix (1, 4 4 4, 1, 1 n, 4 n, 1 lists: unchanged from v265);
     * F0: CharacterStat (0x1407cf030), three (1 has, Str) gates (v265's buddy byte before them is gone);
     * F1: 1 (new), 8 money;
     * F3: 4 n {4 4 4 8} (exp consume items), 4 n {4 4 4 4 4 B8 B8} (potion pot);
     * F7: one 4 per inventory (equip, use, setup, etc, cash, decoration), read inside the category loop;
     * F64: 1 1 1; F2: equips (encodeEquips: 1, slot lists of 0x1407d0a70 items, 12 range lists); F4: 2 lists;
     * F44: 1, cash equipped, decoration, 6 range lists (range table 0x14729aaf0, same as v265);
     * F3/F4/F5/F6: slot lists (2 slot, item; 0 ends); F3/F4/F5: bag data (4 n, same as v265);
     * F0 again: 0x140799590 = 6 x 4, 6 x 1, 6 x 4 (skill alarms), then a 4 (new in v271);
     * unconditional: 1 (gates F78), F78 4 n (4, Str), 1 (gates F37), F37 NX records 4 n (4, Str); F28/F29 (ability);
     * F19 world-share records = 2 n, n x (4, Str);
     * then unconditional 0x14077da40 = 4 n, n x (4, Str);
     * F5: 0x140798d60 = 4 n (records changed from v265; sent empty).
     * Skills (test.fieldSkills), after the bag data: F8 skill records + hyper stats, F73/F71/F74/F72 link skills
     * (LinkSkillsModule.encode, in that order), F15 cooltimes. Quests (test.fieldQuests): F9 records and F14
     * completed after the skill alarms, F16 quest ex before the F78 gate. Same reads as v265 except the master level
     * condition (see needsMasterLevelV271).
     */
    public static void encodeV271Minimal(Char chr, OutPacket outPacket) {
        encodeV271Minimal(chr, outPacket, ServerFeatures.forCharacter(chr));
    }

    /**
     * @param settings the character's world's settings: a character not attached to its account (a Champion Raid
     *                 member) gets its owner's
     */
    public static void encodeV271Minimal(Char chr, OutPacket outPacket, FeatureValues settings) {
        boolean items = ServerSettings.getBoolean("test.fieldItems", true);
        boolean skills = ServerSettings.getBoolean("test.fieldSkills", true);
        boolean quests = ServerSettings.getBoolean("test.fieldQuests", true);
        boolean endgame = ServerSettings.getBoolean("test.fieldEndgame", true);
        boolean damageSkins = ServerSettings.getBoolean("test.fieldDamageSkins", true);
        boolean familiars = ServerSettings.getBoolean("test.fieldFamiliars", true);
        boolean ability = ServerSettings.getBoolean("test.fieldAbility", true);
        boolean beautyAlbum = ServerSettings.getBoolean("test.fieldBeautyAlbum", true);
        boolean records = ServerSettings.getBoolean("test.fieldRecords", true);
        boolean defaults = ServerSettings.getBoolean("test.fieldDefaults", true);
        int start = outPacket.getLength();
        byte[] mask = new byte[100];
        mask[V271_F_CHARACTER] = 1;
        mask[V271_F_MONEY] = 1;
        mask[V271_F_INVENTORY_SIZE] = 1;
        mask[V271_F_WORLD_SHARE] = 1;
        mask[V271_F_ISN_RECORDS] = 1;
        mask[V271_F_NX_RECORDS] = 1;
        mask[V271_F_CHAT_EMOTICONS] = 1;
        if (items) {
            for (int f : new int[]{V271_F_EQUIP, V271_F_CONSUME, V271_F_INSTALL, V271_F_ETC, V271_F_CASH,
                    V271_F_DECORATION, V271_F_INVENTORY_STATE}) {
                mask[f] = 1;
            }
        }
        if (skills) {
            for (int f : new int[]{V271_F_SKILL, V271_F_LINK_OWNER, V271_F_LINK_SOURCES, V271_F_LINK_LEVELS,
                    V271_F_LINK_PRESETS, V271_F_SKILL_COOLTIME}) {
                mask[f] = 1;
            }
        }
        if (quests) {
            mask[V271_F_QUEST] = 1;
            mask[V271_F_QUEST_COMPLETE] = 1;
            mask[V271_F_QUEST_EX] = 1;
        }
        if (endgame) {
            for (int f : new int[]{V271_F_VMATRIX, V271_F_HEXA_SKILLS, V271_F_HEXA_STATS, V271_F_ERDA_LINK,
                    V271_F_UNION_ARTIFACT}) {
                mask[f] = 1;
            }
        }
        if (damageSkins) {
            mask[V271_F_F0_TIME] = 1;
            mask[V271_F_DAMAGE_SKIN_SLOTS] = 1;
            mask[V271_F_DAMAGE_SKINS] = 1;
        }
        if (familiars) {
            mask[V271_F_FAMILIAR] = 1;
        }
        if (ability) {
            mask[V271_F_ABILITY] = 1;
            mask[V271_F_HONOR] = 1;
        }
        if (beautyAlbum) {
            mask[V271_F_BEAUTY_ALBUM] = 1;
        }
        if (records) {
            for (int f : new int[]{V271_F_MINIGAME_RECORDS, V271_F_RINGS, V271_F_TELEPORT_ROCKS, V271_F_ACCOUNT_ROWS,
                    V271_F_ZERO_INFO,
                    V271_F_SHOP_BUY_LIMITS, V271_F_SHOP_BUY_LIMITS_2, V271_F_SHOP_BUY_LIMITS_3, V271_F_STOLEN_SKILLS,
                    V271_F_CHOSEN_SKILLS, V271_F_SOUL_COLLECTION, V271_F_DRESS_UP, V271_F_COLLECTION_RECORDS}) {
                mask[f] = 1;
            }
        }
        if (defaults) {
            CharacterDataDefaults.flagAll(mask);
            mask[CharacterDataDefaults.TIMED_RANK_FLAG] = 1;
        }
        outPacket.encodeArr(mask);
        encodeV271Prefix(chr, outPacket);

        // F0
        BurningModule.syncDisplay(chr); // a run's burn shows the run's levels from the first stat block
        int statStart = outPacket.getLength();
        chr.getAvatarData().getCharacterStat().encode(outPacket, chr.getAvatarData().getAvatarLook());
        int statEnd = outPacket.getLength();
        String fairy = chr.getBlessingOfFairy();
        outPacket.encodeByte(fairy != null);
        if (fairy != null) {
            outPacket.encodeString(fairy);
        }
        String empress = chr.getBlessingOfEmpress();
        outPacket.encodeByte(empress != null);
        if (empress != null) {
            outPacket.encodeString(empress);
        }
        outPacket.encodeByte(false);

        if (damageSkins) {
            // F62 0x1407cf5f0: 2, B8 (v265 sent these after F0 unconditionally); F66 0x1407891a0: slot count;
            // F67 0x140789250: saved skins (4 n, n x (4 4 B8)), then the active / premium / third record
            outPacket.encodeShort(0); // F62 2-byte field, unknown, GMS sends 0
            outPacket.encodeFT(FileTime.MIN_TIME());
            encodeDamageSkins(chr, outPacket);
        }

        // F1
        outPacket.encodeByte(0); // new in v271, read as a bool before the money; meaning unknown
        outPacket.encodeLong(chr.getMoney());

        if (items) {
            outPacket.encodeInt(chr.getExpConsumeItems().size());
            for (ExpConsumeItem eci : chr.getExpConsumeItems()) {
                eci.encode(outPacket);
            }
            PotionPot.encodeList(outPacket, chr);
        }

        // F7
        outPacket.encodeInt(chr.getEquipInventory().getSlots());
        outPacket.encodeInt(chr.getConsumeInventory().getSlots());
        outPacket.encodeInt(chr.getInstallInventory().getSlots());
        outPacket.encodeInt(chr.getEtcInventory().getSlots());
        outPacket.encodeInt(chr.getCashInventory().getSlots());
        outPacket.encodeInt(chr.getDecInventory().getSlots());

        if (items) {
            // F64: applied equipment preset, 0, applied link skill preset
            outPacket.encodeByte(EquipPresetModule.appliedForEncode(chr));
            outPacket.encodeByte(0); // F64 inventory+0x31, unknown, GMS sends 0
            outPacket.encodeByte(LinkSkillsModule.appliedPreset(chr));
            encodeEquips(chr, outPacket); // F2, F4, F44
            encodeBundleItems(outPacket, chr.getConsumeInventory().getItems());
            encodeBundleItems(outPacket, chr.getInstallInventory().getItems());
            encodeBundleItems(outPacket, chr.getEtcInventory().getItems());
            for (Item item : chr.getCashInventory().getItems()) {
                outPacket.encodeShort(item.getBagIndex());
                item.encode(outPacket);
            }
            outPacket.encodeShort(0); // end of the cash slot list
            for (int i = 1; i <= 4; i++) {
                encodeBagData(chr, outPacket, InvType.getInvTypeByVal(i));
            }
        }

        if (defaults) {
            CharacterDataDefaults.ITEM_BOXES.write(outPacket);
            CharacterDataDefaults.LONG_PAIR_LIST.write(outPacket);
            CharacterDataDefaults.LONG_LONG_LIST.write(outPacket);
        }
        if (endgame) {
            // V points + one-time core levels from the node system, before the skill records are written
            net.swordie.ms.client.character.skills.vmatrix.V271Matrix.prepare(chr);
        }
        if (skills) {
            encodeSkillsV271(chr, outPacket);
        }

        // F0, second part: skill alarms (6 skill ids, 6 enabled flags, 6 keys), then the new v271 int
        SkillAlarms.load(chr).encode(outPacket);
        outPacket.encodeInt(NO_RESTRICTED_SKILL_SET); // client +0x1554: restricted skill set id

        if (quests && endgame) {
            net.swordie.ms.client.character.skills.vmatrix.V271Matrix.ensurePoints(chr); // quest ex 1477 in F16
        }
        if (quests) {
            encodeQuestRecordsV271(chr, outPacket, settings);
        }
        if (records) {
            encodeMinigameRecordsV271(outPacket);
            encodeRingsV271(chr, outPacket);
            encodeTeleportRockFieldsV271(chr, outPacket);
        }
        if (familiars) {
            encodeFamiliarsV271(chr, outPacket);
        }
        if (quests) {
            encodeQuestExV271(chr, outPacket);
        }
        if (defaults) {
            CharacterDataDefaults.ID_SHORT_LIST.write(outPacket);
        }

        outPacket.encodeByte(true); // bNxRecordAccessAuth (+0x128F, gates F78): limited Cash Shop items need it
        outPacket.encodeInt(0);
        outPacket.encodeByte(true); // the same for the NX records (+0x125B, gates F37): the Daily Gift needs it
        encodeNxRecords(chr, outPacket);
        if (records) {
            encodeAccountRows(chr, outPacket);
            if (readsZeroInfo(chr.getAvatarData().getCharacterStat().getJob())) {
                encodeZeroInfoV271(chr, outPacket);
            }
            encodeShopBuyLimitsV271(outPacket);
            if (defaults) {
                CharacterDataDefaults.BLOCK16_LIST.write(outPacket);
                CharacterDataDefaults.WIDE_RECORD_LIST.write(outPacket);
            }
            encodeStolenSkillsV271(chr, outPacket);
            encodeChosenSkillsV271(chr, outPacket);
        }
        if (ability) {
            // F28 then F29; the client keeps the Ability button disabled without these
            chr.getPotentialMan().fillPresets();
            net.swordie.ms.connection.packet.WvsContext.encodePotentialPresets(outPacket, chr);
        }
        if (records) {
            encodeSoulCollectionV271(chr, outPacket);
        }
        if (ability) {
            outPacket.encodeInt(HONOR_LEVEL);
            outPacket.encodeInt(chr.getHonorExp());
        }
        if (defaults) {
            CharacterDataDefaults.ABILITY_EXTRA.write(outPacket);
            CharacterDataDefaults.RETURN_EFFECT.write(outPacket);
        }
        if (records) {
            BeautyModule.dressUpInfo(chr).encode(outPacket); // F32 (0x1407951f0, same reads as v265)
        }
        if (defaults) {
            CharacterDataDefaults.FLAGGED_RECORD_36.write(outPacket);
            CharacterDataDefaults.FLAGGED_RECORD_53.write(outPacket);
            CharacterDataDefaults.TIMED_COUNTER.write(outPacket);
            CharacterDataDefaults.writeTimedRank(outPacket, chr.getId());
            CharacterDataDefaults.BADGE_RECORD.write(outPacket);
        }
        encodeWorldShareRecords(chr, outPacket); // F19, read after F32
        if (records) {
            encodeCollectionRecords(chr, outPacket);
        }
        if (defaults) {
            CharacterDataDefaults.TWO_PART_LIST.write(outPacket);
        }
        outPacket.encodeInt(0); // (int, Str) list, always read
        if (defaults) {
            CharacterDataDefaults.PAIR_LIST_49.write(outPacket);
        }

        if (endgame) {
            // after F49 (unset): F50 V matrix cores, F59 HEXA skills, F60 HEXA stats (both read as v265), F87 Erda
            // Link (0x140794e70), F63 Union Artifacts + int list (as v265)
            net.swordie.ms.client.character.skills.vmatrix.V271Matrix.encode(chr, outPacket);
            HexaModule.encodeSkills(chr, outPacket);
            HexaModule.encodeStats(chr, outPacket);
            net.swordie.ms.client.character.erdalink.ErdaLinkModule.encode(chr, outPacket);
            UnionArtifactModule.encode(chr, outPacket);
            outPacket.encodeInt(0); // F63 int list after the Union Artifacts, empty
        }

        if (items) {
            outPacket.encodeInt(0); // F5 list
        }
        if (beautyAlbum) {
            BeautyAlbumPacket.encodeV271Album(outPacket, chr.getBeautyAlbum()); // F88, read after F5
        }
        ChatEmoticons.encodeCharData(chr, outPacket); // F56 (0x1407d0e30), read after F88
        if (defaults) {
            for (CharacterDataDefaults section : new CharacterDataDefaults[]{CharacterDataDefaults.NESTED_LIST, CharacterDataDefaults.GRADE_LIST, CharacterDataDefaults.SLOT_SETS}) {
                section.write(outPacket);
            }
            SolHecateSkins.encodeCharData(chr, outPacket); // F80: the owned Sol Hecate skins
            for (CharacterDataDefaults section : new CharacterDataDefaults[]{CharacterDataDefaults.EQUIP_SLOTS_9,
                    CharacterDataDefaults.SLOT_LIST_90, CharacterDataDefaults.NO_DATE_BLOCK}) {
                section.write(outPacket);
            }
        }
        if (ServerSettings.getBoolean("test.fieldGate", false)) {
            dumpV271(chr, outPacket.getData(), start, statStart - start, statEnd - statStart);
        }
    }

    /** The reads before the first section, whatever the mask: combat orders, pet skill cool times, three lists. */
    private static void encodeV271Prefix(Char chr, OutPacket outPacket) {
        outPacket.encodeByte(chr.getCombatOrders());
        for (int i = 0; i < GameConstants.MAX_PET_AMOUNT; i++) {
            outPacket.encodeInt(PET_SKILL_READY); // pet skill cool time left (stored as deadlines)
        }
        outPacket.encodeByte(0); // client +5923, unknown, GMS sends 0
        outPacket.encodeByte(0); // int list
        outPacket.encodeInt(0); // (int, 8 bytes) list
        outPacket.encodeByte(0); // no (8 bytes) lists
    }

    /**
     * A CharacterData with only F80 flagged (Out 495, 272.1 0x145f6b890): the prefix, then the reads the client
     * makes whatever the mask (0x140829e90): the two access flags, which it stores again, so they stay 1 as at login,
     * and the (int, Str) list, then the given Sol Hecate skin rows. The client adds or updates each row by skin id.
     */
    public static void encodeV271SolHecateSkins(Char chr, OutPacket outPacket, List<SolHecateSkins.Entry> rows) {
        byte[] mask = new byte[100];
        mask[CharacterDataDefaults.SOL_HECATE_SKINS.flag()] = 1;
        outPacket.encodeArr(mask);
        encodeV271Prefix(chr, outPacket);
        outPacket.encodeByte(true); // bNxRecordAccessAuth
        outPacket.encodeByte(true); // NX records access
        outPacket.encodeInt(0); // (int, Str) list
        SolHecateSkins.encodeRows(outPacket, rows);
    }

    /**
     * F8: 1 (1 = replace), 2 n {4 id, 4 level, B8 expire, [4 master level]}, 1 hyper stat preset, 3 x (4 n, n x 4 4 4);
     * F73/F71/F74/F72: link skills; F15: 2 n {4 id, 4 seconds left}.
     */
    static void encodeSkillsV271(Char chr, OutPacket outPacket) {
        outPacket.encodeByte(true);
        List<Skill> skills = chr.getSkills().stream().filter(s -> !SkillConstants.isUnionSkill(s.getSkillId()))
                .filter(s -> !SkillData.isLeftOutOfSkillRecords(s.getSkillId()))
                .sorted(Comparator.comparingInt(Skill::getSkillId)).collect(Collectors.toList());
        outPacket.encodeShort(skills.size());
        for (Skill skill : skills) {
            outPacket.encodeInt(skill.getSkillId());
            outPacket.encodeInt(skill.getCurrentLevel());
            outPacket.encodeFT(FileTime.fromType(FileTime.Type.MAX_TIME));
            if (needsMasterLevelV271(skill.getSkillId())) {
                outPacket.encodeInt(skill.getMasterLevel());
            }
        }
        var hyperStats = chr.getHyperStatsManager();
        outPacket.encodeByte(hyperStats.getCurrentPreset());
        hyperStats.encode(outPacket);

        LinkSkillsModule.encode(chr, outPacket);

        long now = System.currentTimeMillis();
        Map<Integer, Long> cooltimes = new HashMap<>();
        chr.getSkillCoolTimes().forEach((skillId, time) -> {
            if (time - now > 0) {
                cooltimes.put(skillId, time);
            }
        });
        outPacket.encodeShort(cooltimes.size());
        cooltimes.forEach((skillId, time) -> {
            outPacket.encodeInt(skillId);
            outPacket.encodeInt((int) ((time - now) / 1000));
        });
    }

    /**
     * The v271 client's master-level test (0x1407c53c0), as the v265 one (SkillConstants.isSkillNeedMasterLevel) plus
     * its changes: every Beast Tamer 4th job skill (11212xxxx), 4320005 and 33120010 have one; 33120012 and 5221029
     * don't. Checked by running both clients' functions over every Skill.wz id.
     */
    public static boolean needsMasterLevelV271(int skillId) {
        switch (skillId) {
            case BladeMaster.VENOM_DB:
            case WildHunter.WILD_INSTINCT:
                return true;
            case WildHunter.WILD_INSTINCT_2:
            case Corsair.TEMPEST_BOMBARDMENT:
                return false;
        }
        if (skillId / 10000 == 11212) {
            return true;
        }
        return SkillConstants.isSkillNeedMasterLevel(skillId);
    }

    /**
     * F9: 1 (1 = replace), 2 n {4 id, Str value}, 2 n {4, 8-byte value} (sent empty), 2 n {Str, Str} (sent empty);
     * F14: 1 (1 = replace), 2 n {4 id, B8 time}. Same as v265.
     */
    static void encodeQuestRecordsV271(Char chr, OutPacket outPacket, FeatureValues settings) {
        QuestManager qm = chr.getQuestManager();
        outPacket.encodeByte(true);
        var inProgress = qm.getQuestsInProgress().stream()
                .filter(GmsRecordIds::sendsInProgressAtLogin).toList(); // GMS carries hidden records in F16 only
        outPacket.encodeShort(inProgress.size());
        for (Quest quest : inProgress) {
            outPacket.encodeInt(quest.getQRKey());
            outPacket.encodeString(quest.getQRValue());
        }
        outPacket.encodeShort(0); // F9 (int, 8-byte value) list, empty
        outPacket.encodeShort(0); // F9 (Str, Str) list, empty
        if (ServerSettings.getBoolean("test.fieldDefaults", true)) {
            CharacterDataDefaults.QUEST_KEYS.write(outPacket);
        }

        outPacket.encodeByte(true);
        Set<Quest> completedQuests = qm.getCompletedQuests();
        List<Integer> bossUiQuests = BossUiAccess.getQuestsToShowCompleted(chr, settings);
        outPacket.encodeShort(completedQuests.size() + bossUiQuests.size());
        for (Quest quest : completedQuests) {
            outPacket.encodeInt(quest.getQRKey());
            outPacket.encodeFT(quest.getCompletedTime());
        }
        for (int questId : bossUiQuests) {
            outPacket.encodeInt(questId);
            outPacket.encodeFT(FileTime.currentTime());
        }
    }

    /** F10: minigame records, 2 n x 5 ints; none are kept, so the list goes out empty as GMS sends it. */
    static void encodeMinigameRecordsV271(OutPacket outPacket) {
        outPacket.encodeShort(0);
    }

    /**
     * F11: couple (B33), friendship (B37) and marriage records, 2 n each (0x140789860, 0x1407898a0, 0x1407898e0).
     * The couple and friendship lists hold the Cash Shop ring pairs (FriendshipRingService); no marriage is ever made
     * here, so that list goes out empty as GMS sends it for a character who isn't married.
     */
    static void encodeRingsV271(Char chr, OutPacket outPacket) {
        FriendshipRingService.encodeCoupleLoginList(chr, outPacket);
        FriendshipRingService.encodeLoginList(chr, outPacket);
        outPacket.encodeShort(0);
    }

    /**
     * F12, the teleport rock maps (5, 10, 13, 13 ints); only Hyper Teleport Rock maps are kept, the others go out
     * empty as GMS sends them.
     */
    static void encodeTeleportRockFieldsV271(Char chr, OutPacket outPacket) {
        for (int i = 0; i < REGULAR_ROCK_SLOTS + VIP_ROCK_SLOTS + THIRD_ROCK_SLOTS; i++) {
            outPacket.encodeInt(GameConstants.NO_MAP_ID);
        }
        List<Integer> hyperRockFields = chr.getHyperRockFields();
        for (int i = 0; i < GameConstants.HYPER_ROCK_SLOTS; i++) {
            outPacket.encodeInt(hyperRockFields != null && i < hyperRockFields.size()
                    ? hyperRockFields.get(i) : GameConstants.NO_MAP_ID);
        }
    }

    /** F16: 2 n {4 id, Str}, same as v265. */
    static void encodeQuestExV271(Char chr, OutPacket outPacket) {
        QuestManager qm = chr.getQuestManager();
        // the boss window only updates a clear record it got here, so the ones without a clear go out empty;
        // the Monster Park selector reads its records here at once (the v271 client queues MESSAGE:13)
        var monsterParkRecords = MonsterPark.getClientClearRecords(chr);
        List<Integer> missingClearRecords = BossClearRecords.getMissingRecords(chr).stream()
                .filter(id -> !monsterParkRecords.containsKey(id)).toList();
        var exRecords = qm.getEx().stream().filter(q -> !monsterParkRecords.containsKey(q.getQRKey())
                && GmsRecordIds.sendsAtLogin(q)).toList();
        Map<Integer, String> collectionRecords = chr.getAccount() == null ? Map.of()
                : chr.getAccount().getMonsterCollection().questExRecords(chr);
        outPacket.encodeShort(exRecords.size() + missingClearRecords.size()
                + monsterParkRecords.size() + collectionRecords.size());
        collectionRecords.forEach((key, value) -> {
            outPacket.encodeInt(key);
            outPacket.encodeString(value);
        });
        for (Quest quest : exRecords) {
            outPacket.encodeInt(quest.getQRKey());
            String value = quest.exMessageValue();
            outPacket.encodeString(value);
        }
        for (int recordId : missingClearRecords) {
            outPacket.encodeInt(recordId);
            outPacket.encodeString("");
        }
        monsterParkRecords.forEach((id, value) -> {
            outPacket.encodeInt(id);
            outPacket.encodeString(value);
        });
    }

    /** F47: 2 n {4 id, Str}, the Monster Collection's records (GMS sends the session records 1000xx here). */
    static void encodeCollectionRecords(Char chr, OutPacket outPacket) {
        Map<Integer, String> records = chr.getAccount() == null ? Map.of()
                : chr.getAccount().getMonsterCollection().collectionRecords();
        outPacket.encodeShort(records.size());
        records.forEach((id, value) -> {
            outPacket.encodeInt(id);
            outPacket.encodeString(value);
        });
    }

    /**
     * F85, the familiar block (v271 0x1407c9950): 4 flags, then 1: B23 codex record; 8: 5 x (B12 familiar SNs,
     * B8 badges) per preset; 2: 1 clear, 4 n, n x B56 GW_Familiar; 4: 1 clear, 4 n, n x B21 badge page.
     */
    private static void encodeFamiliarsV271(Char chr, OutPacket outPacket) {
        var fcm = chr.getFamiliarCodexManager();
        outPacket.encodeInt(FAMILIAR_CODEX_RECORD | FAMILIAR_LIST | FAMILIAR_BADGE_PAGES | FAMILIAR_PRESETS);
        UserLocal.encodeCodexRecordV271(outPacket, fcm);
        for (int p = 0; p < FamiliarPresets.MAX_PRESETS; p++) {
            UserLocal.encodeCodexFamiliarsV271(outPacket, FamiliarPresets.getFamiliars(chr, p));
            UserLocal.encodeCodexBadgesV271(outPacket, FamiliarPresets.getBadges(chr, p));
        }
        var familiars = new java.util.ArrayList<>(fcm.getFamiliars());
        outPacket.encodeByte(true); // clear the client's familiar list first
        outPacket.encodeInt(familiars.size());
        for (Familiar familiar : familiars) {
            familiar.encodeRecord(outPacket);
        }
        var pages = fcm.getBadgePageInfo();
        outPacket.encodeByte(true); // clear the client's badge pages first
        outPacket.encodeInt(pages.size());
        for (var entry : pages.entrySet()) {
            UserLocal.encodeBadgePageV271(outPacket, chr.getId(), entry.getKey(), entry.getValue().getCollectedMask());
        }
    }

    /** Test aid: writes the CharacterData bytes to logs/v271-chardata-NAME.txt for the offline read-order check. */
    private static void dumpV271(Char chr, byte[] data, int start, int statOffset, int statLength) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("stat ").append(statOffset).append(' ').append(statLength).append("\n");
            for (int i = start; i < data.length; i++) {
                sb.append(String.format("%02X", data[i]));
            }
            sb.append("\n");
            java.nio.file.Path dir = java.nio.file.Paths.get("logs");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Files.writeString(dir.resolve("v271-chardata-" + chr.getName() + ".txt"), sb.toString());
        } catch (Exception e) {
            // test aid only
        }
    }

    /** Bag owners of one inventory and their contents (client 0x140791bd0 / v265 0x14064f440, same reads). */
    private static void encodeBagData(Char chr, OutPacket outPacket, InvType type) {
        var itemBagOwners = BagItemModule.getBagItemOwners(chr, type);
        outPacket.encodeInt(itemBagOwners.size());
        for (Item itemBagOwner : itemBagOwners) {
            var itemBagIndex = itemBagOwner.getBagItemIndex();
            outPacket.encodeInt(itemBagIndex);
            if (itemBagIndex < GameConstants.getMaxItemPerBagByType(type) && itemBagIndex >= 0) {
                outPacket.encodeInt(itemBagOwner.getItemId());
                for (Item itemBagItem : BagItemModule.getItemsByBagItemIndex(chr, type, itemBagIndex)) {
                    outPacket.encodeInt(itemBagItem.getBagIndexInBagItem());
                    itemBagItem.encode(outPacket);
                }
                outPacket.encodeInt(BAG_LIST_END);
            }
        }
    }

    public static void encode(Char chr, OutPacket outPacket, DBChar mask) {
        // v265 starts with one byte per section flag instead of the v232 long mask. The reference tree always sends
        // 100 ones (it only ever encodes DBChar.All); a partial mask sends its low 64 bits this way (unconfirmed).
        for (int i = 0; i < 100; i++) {
            outPacket.encodeByte(i >= 64 || (mask.get() & (1L << i)) != 0);
        }

        outPacket.encodeByte(chr.getCombatOrders());
        for (int i = 0; i < GameConstants.MAX_PET_AMOUNT; i++) {
            if (chr.getPets() != null && i < chr.getPets().size()) {
                outPacket.encodeInt(chr.getPets().get(i).getActiveSkillCoolTime());
            } else {
                outPacket.encodeInt(PET_SKILL_READY);
            }
        }
        outPacket.encodeByte(0); // unk, not in kmst
        outPacket.encodeByte(0); // size of an int list
        outPacket.encodeInt(0); // size of an (int, long) list
        outPacket.encodeByte(0); // no (8 bytes) lists

        if (mask.isInMask(DBChar.Character)) {
            BurningModule.syncDisplay(chr);
            chr.getAvatarData().getCharacterStat().encode(outPacket, chr.getAvatarData().getAvatarLook());
            outPacket.encodeByte(chr.getBuddyCapacity());

            boolean hasBlessingOfFairy = chr.getBlessingOfFairy() != null;
            outPacket.encodeByte(hasBlessingOfFairy);
            if (hasBlessingOfFairy) {
                outPacket.encodeString(chr.getBlessingOfFairy());
            }

            boolean hasBlessingOfEmpress = chr.getBlessingOfEmpress() != null;
            outPacket.encodeByte(hasBlessingOfEmpress);
            if (hasBlessingOfEmpress) {
                outPacket.encodeString(chr.getBlessingOfEmpress());
            }

            outPacket.encodeByte(false); // ultimate explorer, deprecated
        }

        outPacket.encodeShort(0); // F62 2-byte field, unknown, GMS sends 0
        outPacket.encodeFT(FileTime.MIN_TIME());

        encodeDamageSkins(chr, outPacket);

        if (mask.isInMask(DBChar.Money)) {
            outPacket.encodeLong(chr.getMoney());
        }

        if (mask.isInMask(DBChar.ItemSlotConsume) || mask.isInMask(DBChar.ExpConsumeItem)) {
            outPacket.encodeInt(chr.getExpConsumeItems().size());
            for (ExpConsumeItem eci : chr.getExpConsumeItems()) {
                eci.encode(outPacket);
            }
        }

        if (mask.isInMask(DBChar.ItemSlotConsume) || mask.isInMask(DBChar.ShopBuyLimit)) {
            // Potion Pots (client reader at 0x14068154a: int n, n x (4 item, 4 char, 4 max, 4 hp, 4 mp, FT, FT))
            net.swordie.ms.client.character.items.PotionPot.encodeList(outPacket, chr);
        }

        // Items ------------------------------------------------

        if (mask.isInMask(DBChar.InventorySize)) {
            outPacket.encodeInt(chr.getEquipInventory().getSlots());
            outPacket.encodeInt(chr.getConsumeInventory().getSlots());
            outPacket.encodeInt(chr.getInstallInventory().getSlots());
            outPacket.encodeInt(chr.getEtcInventory().getSlots());
            outPacket.encodeInt(chr.getCashInventory().getSlots());
            outPacket.encodeInt(chr.getDecInventory().getSlots());
        }

        // client 0x140680fe0 stores these at inventory+0x30: [0] applied equipment preset, [1], [2] applied link
        // skill preset
        outPacket.encodeByte(EquipPresetModule.appliedForEncode(chr));
        outPacket.encodeByte(0); // inventory+0x31, unknown, GMS sends 0
        outPacket.encodeByte(LinkSkillsModule.appliedPreset(chr));

        if (mask.isInMask(DBChar.ItemSlotEquip)) {
            encodeEquips(chr, outPacket);
        }

        if (mask.isInMask(DBChar.ItemSlotConsume)) {
            encodeBundleItems(outPacket, chr.getConsumeInventory().getItems());
        }
        if (mask.isInMask(DBChar.ItemSlotInstall)) {
            encodeBundleItems(outPacket, chr.getInstallInventory().getItems());
        }
        if (mask.isInMask(DBChar.ItemSlotEtc)) {
            encodeBundleItems(outPacket, chr.getEtcInventory().getItems());
        }
        if (mask.isInMask(DBChar.ItemSlotCash)) {
            for (Item item : chr.getCashInventory().getItems()) {
                outPacket.encodeShort(item.getBagIndex());
                item.encode(outPacket);
            }
            outPacket.encodeShort(0); // end of the cash slot list
        }

        // BagDatas (Consume, Install, Etc); the reference tree only ever sends empty lists here
        for (int i = 2; i <= 4; i++) {
            var type = InvType.getInvTypeByVal(i);
            if (!mask.isInMask(i == 2 ? DBChar.ItemSlotConsume : i == 3 ? DBChar.ItemSlotInstall : DBChar.ItemSlotEtc)) {
                continue;
            }
            var itemBagOwners = BagItemModule.getBagItemOwners(chr, type);
            outPacket.encodeInt(itemBagOwners.size());
            for (Item itemBagOwner : itemBagOwners) {
                var itemBagIndex = itemBagOwner.getBagItemIndex();
                outPacket.encodeInt(itemBagIndex);
                if (itemBagIndex < GameConstants.getMaxItemPerBagByType(type) && itemBagIndex >= 0) {
                    outPacket.encodeInt(itemBagOwner.getItemId());
                    for (Item itemBagItem : BagItemModule.getItemsByBagItemIndex(chr, type, itemBagIndex)) {
                        outPacket.encodeInt(itemBagItem.getBagIndexInBagItem());
                        itemBagItem.encode(outPacket);
                    }
                    outPacket.encodeInt(BAG_LIST_END);
                }
            }
        }
        for (int i = 0; i < 5; i++) {
            outPacket.encodeInt(0); // more item lists
        }
        // End bagdatas

        if (mask.isInMask(DBChar.ItemSlotEtc)) {
            outPacket.encodeInt(0); // boss reward crystals
        }
        if (mask.isInMask(DBChar.CoreAura)) {
            outPacket.encodeInt(0); // core aura list, empty
        }
        if (mask.isInMask(DBChar.Unk40000000)) {
            outPacket.encodeInt(0); // (long, FileTime) list
        }

        if (mask.isInMask(DBChar.SkillRecord)) {
            outPacket.encodeByte(true);
            List<Skill> skills = chr.getSkills().stream().filter(s -> !SkillConstants.isUnionSkill(s.getSkillId()))
                    .sorted(Comparator.comparingInt(Skill::getSkillId)).collect(Collectors.toList());
            outPacket.encodeShort(skills.size());
            for (Skill skill : skills) {
                outPacket.encodeInt(skill.getSkillId());
                outPacket.encodeInt(skill.getCurrentLevel());
                outPacket.encodeFT(FileTime.fromType(FileTime.Type.MAX_TIME));
                if (SkillConstants.isSkillNeedMasterLevel(skill.getSkillId())) {
                    outPacket.encodeInt(skill.getMasterLevel());
                }
            }

            // Hyper Stats
            var hyperStats = chr.getHyperStatsManager();
            outPacket.encodeByte(hyperStats.getCurrentPreset());
            hyperStats.encode(outPacket);

            LinkSkillsModule.encode(chr, outPacket);
        }

        if (mask.isInMask(DBChar.SkillCooltime)) {
            long curTime = System.currentTimeMillis();
            Map<Integer, Long> cooltimes = new HashMap<>();
            chr.getSkillCoolTimes().forEach((skillId, time) -> {
                if (time - curTime > 0) {
                    cooltimes.put(skillId, time);
                }
            });
            outPacket.encodeShort(cooltimes.size());
            cooltimes.forEach((skillId, time) -> {
                outPacket.encodeInt(skillId); // nSkillId
                outPacket.encodeInt((int) ((time - curTime) / 1000)); // nSkillCooltime
            });
        }

        // skill alarms: 6 skill ids, 6 enabled flags, 6 sequence keys
        SkillAlarms.load(chr).encode(outPacket);

        if (mask.isInMask(DBChar.QuestRecord)) {
            outPacket.encodeByte(true); // remove all old entries
            var inProgress = chr.getQuestManager().getQuestsInProgress();
            outPacket.encodeShort(inProgress.size());
            for (Quest quest : inProgress) {
                outPacket.encodeInt(quest.getQRKey());
                outPacket.encodeString(quest.getQRValue());
            }
            outPacket.encodeShort(0); // (int, 8-byte value) list, empty
            outPacket.encodeShort(0); // (string, string) list
        }
        if (mask.isInMask(DBChar.QuestComplete)) {
            outPacket.encodeByte(true); // remove all old entries
            Set<Quest> completedQuests = chr.getQuestManager().getCompletedQuests();
            // boss window prerequisites shown as completed to the client only (see BossUiAccess)
            List<Integer> bossUiQuests = BossUiAccess.getQuestsToShowCompleted(chr);
            outPacket.encodeShort(completedQuests.size() + bossUiQuests.size());
            for (Quest quest : completedQuests) {
                outPacket.encodeInt(quest.getQRKey());
                outPacket.encodeFT(quest.getCompletedTime()); // Timestamp of completion
            }
            for (int questId : bossUiQuests) {
                outPacket.encodeInt(questId);
                outPacket.encodeFT(FileTime.currentTime());
            }
        }

        if (mask.isInMask(DBChar.MinigameRecord)) {
            outPacket.encodeShort(0); // minigame records, none
        }

        if (mask.isInMask(DBChar.CoupleRecord)) {
            encodeRingsV271(chr, outPacket);
        }

        if (mask.isInMask(DBChar.MapTransfer)) {
            for (int i = 0; i < 5; i++) {
                outPacket.encodeInt(GameConstants.NO_MAP_ID);
            }
            for (int i = 0; i < 10; i++) {
                outPacket.encodeInt(GameConstants.NO_MAP_ID);
            }
            for (int i = 0; i < 13; i++) {
                outPacket.encodeInt(GameConstants.NO_MAP_ID);
            }
            var hyperRockFields = chr.getHyperRockFields();
            for (int i = 0; i < 13; i++) {
                if (hyperRockFields != null && i < hyperRockFields.size()) {
                    outPacket.encodeInt(hyperRockFields.get(i));
                } else {
                    outPacket.encodeInt(GameConstants.NO_MAP_ID);
                }
            }
        }

        if (mask.isInMask(DBChar.FamiliarCodex)) { // 44 bytes, then presets
            FamiliarCodexManager fcm = chr.getFamiliarCodexManager();

            // zeros, as the reference tree and GMS send; v232 put char id, gauge, slots, active familiars
            // and badges here
            outPacket.encodeArr(new byte[44]);

            for (int i = 0; i < 5; i++) {
                for (int j = 0; j < 3; j++) {
                    outPacket.encodeInt(i == 0 ? fcm.getActiveFamiliars()[j] : 0);
                }
            }
            for (int i = 0; i < 5; i++) {
                if (i == 0) {
                    for (int activeBadge : fcm.getActiveBadges()) {
                        outPacket.encodeByte(activeBadge);
                    }
                } else {
                    for (int j = 0; j < 8; j++) {
                        outPacket.encodeByte(NO_FAMILIAR_BADGE);
                    }
                }
            }
        }

        if (mask.isInMask(DBChar.Familiar)) {
            outPacket.encodeByte(false); // init?
            outPacket.encodeInt(chr.getFamiliars().size());
            for (var familiar : chr.getFamiliars()) {
                outPacket.encodeInt((int) familiar.getId());
                familiar.encode(outPacket, FamiliarModifiedMask.All.getVal());
            }
        }

        if (mask.isInMask(DBChar.FamiliarCodex)) { // badge collection
            var badgePageInfo = chr.getFamiliarCodexManager().getBadgePageInfo();
            outPacket.encodeByte(false); // already init
            outPacket.encodeInt(badgePageInfo.size());
            for (var entry : badgePageInfo.entrySet()) {
                var page = entry.getKey();
                var info = entry.getValue();
                outPacket.encodeInt(page);
                outPacket.encodeInt(chr.getId());
                outPacket.encodeShort(page);
                for (int j = 0; j < 4; j++) {
                    outPacket.encodeInt(info.getCollectedMask()[j]);
                }
            }
        }

        if (mask.isInMask(DBChar.QuestRecordEx)) {
            var exRecords = chr.getQuestManager().getEx(); // one snapshot: the count must match what's written
            var monsterCollection = chr.getAccount().getMonsterCollection();
            var collectionRecords = monsterCollection.collectionRecords();
            collectionRecords.putAll(monsterCollection.questExRecords(chr));
            outPacket.encodeShort(exRecords.size() + collectionRecords.size());
            collectionRecords.forEach((key, value) -> {
                outPacket.encodeInt(key);
                outPacket.encodeString(value);
            });
            for (Quest quest : exRecords) {
                outPacket.encodeInt(quest.getQRKey());
                String value = quest.exMessageValue();
                outPacket.encodeString(value);
            }
        }

        if (mask.isInMask(DBChar.AvatarLook)) { // NewYearCard in the reference tree
            outPacket.encodeShort(0); // (int, short) list
        }

        outPacket.encodeByte(true); // bNxRecordAccessAuth
        if (mask.isInMask(DBChar.Unk10000000000)) {
            outPacket.encodeInt(0); // (int, string) list
        }
        if (mask.isInMask(DBChar.Unk100000000000)) {
            outPacket.encodeInt(0); // (int, int) list
        }

        if (mask.isInMask(DBChar.WildHunterInfo)) {
            if (JobConstants.isWildHunter(chr.getAvatarData().getCharacterStat().getJob())) {
                QuestManager qm = chr.getQuestManager();
                WildHunterInfo whi = chr.getWildHunterInfo();
                Quest chosenQuest = qm.getQuestById(QuestConstants.WILD_HUNTER_JAGUAR_CHOSEN_ID);
                int toID = -1;
                if (chosenQuest == null) {
                    chosenQuest = QuestData.createQuestFromId(QuestConstants.WILD_HUNTER_JAGUAR_CHOSEN_ID);
                    qm.addQuest(chosenQuest);
                } else if (Util.isNumber(chosenQuest.getQRValue())) {
                    toID = Integer.parseInt(chosenQuest.getQRValue());
                }
                whi.setIdx((byte) toID);
                whi.setRidingType((byte) toID);
                chosenQuest.setQrValue("" + toID);
                chr.getWildHunterInfo().encode(outPacket); // GW_WildHunterInfo::Decode
            }
        }

        if (mask.isInMask(DBChar.ZeroInfo)) {
            if (JobConstants.isZero(chr.getAvatarData().getCharacterStat().getJob())) {
                if (chr.getZeroInfo() == null) {
                    chr.initZeroInfo();
                }
                chr.getZeroInfo().encode(ZeroInfoFlag.all(), outPacket); // ZeroInfo::Decode
            }
        }

        if (mask.isInMask(DBChar.ShopBuyLimit)) {
            outPacket.encodeShort(0); // shop buy limit list, empty
            outPacket.encodeShort(0); // shop buy limit list, empty
            outPacket.encodeShort(0); // shop buy limit list, empty
        }

        outPacket.encodeInt(0); // (int x4) list
        outPacket.encodeInt(0); // unknown list, GMS sends 0

        if (mask.isInMask(DBChar.StolenSkills)) {
            boolean phantom = JobConstants.isPhantom(chr.getAvatarData().getCharacterStat().getJob());
            for (int i = 0; i < 16; i++) {
                StolenSkill stolenSkill = phantom ? chr.getStolenSkillByPosition(i) : null;
                outPacket.encodeInt(stolenSkill == null ? 0 : stolenSkill.getSkillId());
            }
        }

        if (mask.isInMask(DBChar.ChosenSkills)) {
            if (JobConstants.isPhantom(chr.getAvatarData().getCharacterStat().getJob())) {
                for (int i = 1; i <= 5; i++) { //Shifted by +1 to accomodate the Skill Management Tabs
                    ChosenSkill chosenSkill = chr.getChosenSkillByPosition(i);
                    outPacket.encodeInt(chosenSkill == null
                            ? 0
                            : chr.isChosenSkillInStolenSkillList(chosenSkill.getSkillId())
                            ? chosenSkill.getSkillId()
                            : 0
                    );
                }
            } else {
                for (int i = 0; i < 5; i++) {
                    outPacket.encodeInt(0); // chosen skill, none
                }
            }
        }

        if (mask.isInMask(DBChar.CharacterPotential)) { // 3 presets
            chr.getPotentialMan().fillPresets();
            net.swordie.ms.connection.packet.WvsContext.encodePotentialPresets(outPacket, chr);
        }

        if (mask.isInMask(DBChar.SoulCollection)) {
            var entries = chr.getAccount().getSoulCollectionEntries();
            outPacket.encodeShort(entries.size());
            entries.forEach(outPacket::encode);
        }

        if (mask.isInMask(DBChar.Character)) {
            outPacket.encodeInt(HONOR_LEVEL);
            outPacket.encodeInt(chr.getHonorExp()); // honor exp
        }

        if (mask.isInMask(DBChar.Unk200000000)) {
            outPacket.encodeByte(true);
            outPacket.encodeShort(0); // (short category, (int item, int count) list) list
        }

        if (mask.isInMask(DBChar.ReturnEffectInfo)) {
            outPacket.encodeByte(0); // return effect info, none
        }
        if (mask.isInMask(DBChar.DressUpInfo)) {
            BeautyModule.dressUpInfo(chr).encode(outPacket); // GW_DressUpInfo::Decode
        }

        if (mask.isInMask(DBChar.ActiveDamageSkin)) {
            outPacket.encodeInt(activeSkinId(chr.getDamageSkin()));
            outPacket.encodeInt(chr.getPremiumDamageSkin().getDamageSkinID());
            outPacket.encodeFT(activeSkinTime());
            outPacket.encodeString(chr.getActiveDamageSkin().getDescription());
            outPacket.encodeInt(activeSkinId(chr.getActiveDamageSkin()));
        }

        if (mask.isInMask(DBChar.MemorialCubeInfo)) {
            // MemorialCubeInfo.encode is the v232 layout; v265's differs, so a held cube result isn't sent
            outPacket.encodeByte(false);
        }

        if (mask.isInMask(DBChar.MemorialFlameInfo)) {
            outPacket.encodeByte(false);
        }

        if (mask.isInMask(DBChar.LikePoint)) {
            new LikePoint().encode(outPacket);
        }

        if (mask.isInMask(DBChar.RunnerGameRecord)) {
            new RunnerGameRecord().encode(outPacket); // RunnerGameRecord::Decode
        }

        if (mask.isInMask(DBChar.Unk8000000000000)) {
            outPacket.encodeInt(0); // (int, byte x3) list
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeLong(0); // unknown, GMS sends 0
            outPacket.encodeByte(0); // unknown, GMS sends 0
            outPacket.encodeByte(0); // unknown, GMS sends 0
        }

        encodeWorldShareRecords(chr, outPacket);

        if (mask.isInMask(DBChar.MonsterCollection)) {
            Set<MonsterCollectionExploration> mces = chr.getAccount().getMonsterCollection().getMonsterCollectionExplorations();
            outPacket.encodeShort(mces.size());
            for (MonsterCollectionExploration mce : mces) {
                outPacket.encodeInt(mce.getPosition());
                outPacket.encodeString(mce.getValue(true));
            }
        }

        outPacket.encodeByte(true); // unknown flag, the reference tree sends 1
        outPacket.encodeShort(0); // unknown short list, empty
        outPacket.encodeInt(0); // CharacterData::DecodeTextEquipInfo

        if (mask.isInMask(DBChar.Unk10000000000000)) {
            outPacket.encodeShort(0); // (int, int) list
        }

        if (mask.isInMask(DBChar.VMatrix)) {
            List<MatrixRecord> matrixRecords = chr.getSortedMatrixRecords();
            outPacket.encodeInt(matrixRecords.size());
            for (MatrixRecord mr : matrixRecords) {
                outPacket.encode(mr);
            }
            outPacket.encodeInt(GameConstants.MAX_NODE_SLOTS);
            for (int i = 0; i < GameConstants.MAX_NODE_SLOTS; i++) {
                MatrixRecord mr = chr.getMatrixRecordByPosition(i);
                MatrixSlot ms = chr.getMatrixSlotByPosition(i);
                outPacket.encodeInt(mr != null ? matrixRecords.indexOf(mr) : -1); // nodeID
                outPacket.encodeInt(i); // matrix Slot position
                outPacket.encodeInt(ms.getEnhancementLv()); // slot enhancement level
                outPacket.encodeByte(ms.isUnlockedByPurchase()); // bShow Unlocked Symbol
            }
        }

        HexaModule.encodeSkills(chr, outPacket);
        HexaModule.encodeStats(chr, outPacket);
        net.swordie.ms.client.character.erdalink.ErdaLinkModule.encode(chr, outPacket); // Erda Link (0x1406525d0)
        UnionArtifactModule.encode(chr, outPacket);
        outPacket.encodeInt(0); // int list

        if (mask.isInMask(DBChar.Achievement)) {
            // client 0x140655090: account, character, two ints (MESSAGE 47), records, insignias
            net.swordie.ms.client.character.achievement.MapleAchievements.encodeCharData(chr, outPacket);
        }

        if (mask.isInMask(DBChar.ItemSlotEtc)) {
            outPacket.encodeInt(0); // boss reward crystals
        }

        for (int i = 0; i < 3; i++) {
            MannequinModule.encode(chr, outPacket, i); // salon mannequins: hair, face, skin
        }

        if (mask.isInMask(DBChar.Familiar)) {
            ChatEmoticons.encodeCharData(chr, outPacket);
        }

        outPacket.encodeInt(0); // unknown list after the emoticons, empty

        if (mask.isInMask(DBChar.Commerce)) {
            var vessel = chr.getVessel();
            outPacket.encodeByte(vessel != null);
            if (vessel != null) {
                vessel.encode(outPacket);
            }

            var q = chr.getQuestManager().getQuestById(QuestConstants.VOYAGES);
            Map<String, String> routes = Map.of();
            if (q != null) {
                q.convertQRValueToProperties();
                routes = q.getProperties();
            }
            outPacket.encodeShort(routes.size()); // Routes
            for (var entry : routes.entrySet()) {
                outPacket.encodeByte(Integer.parseInt(entry.getKey()));
                outPacket.encodeInt(Integer.parseInt(entry.getValue()));
                outPacket.encodeInt(0); // route second value, unknown
            }
            outPacket.encodeShort(0); // Cargo
        }

        if (mask.isInMask(DBChar.AvatarLook)) { // NewYearCard in the reference tree
            outPacket.encodeByte(0); // NewYearCard flag, none
            outPacket.encodeInt(0); // (short, short) list
            outPacket.encodeInt(0); // (short, int) list
        }

        if (mask.isInMask(DBChar.ActiveDamageSkin)) { // Unk20000000000 in the reference tree
            outPacket.encodeShort(0); // list, empty
        }

        if (mask.isInMask(DBChar.RedLeafInfo)) {
            outPacket.encodeInt(chr.getUserId());
            outPacket.encodeInt(chr.getId());
            outPacket.encodeInt(RED_LEAF_REFERENCE_VALUE);
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeArr(new byte[32]);
        }
    }

    /**
     * The reference server sends 0 for the default skin in the active slots; ours keeps -1 for "none".
     */
    public static int activeSkinId(DamageSkinSaveData skin) {
        return skin == null ? 0 : Math.max(0, skin.getDamageSkinID());
    }

    /**
     * When the active skin was set: the reference tree sends a real date (the default skin's creation) where ours had
     * the 1900 zero time or 0. We don't store it, so this is now.
     */
    private static FileTime activeSkinTime() {
        return FileTime.currentTime();
    }

    /** The account's Damage Skin Storage slots. */
    public static int damageSkinSlots(Char chr) {
        return chr.getAccount() == null ? DamageSkinConstants.START_SLOTS : chr.getAccount().getDamageSkinSlots();
    }

    /**
     * The collection as the client lists it (its requests name a skin by index in this list), by id. The Basic skin
     * (id 0) is listed once a player stores it; the hidden one every collection holds and unset skins (-1) are not.
     */
    public static List<DamageSkinSaveData> savedDamageSkins(Char chr) {
        if (chr.getAccount() == null) {
            return List.of();
        }
        return chr.getSavedDamageSkins().stream().filter(skin -> skin.getDamageSkinID() >= 0 && !skin.isHiddenDefault())
                .sorted(java.util.Comparator.comparingInt(DamageSkinSaveData::getDamageSkinID)
                        .thenComparingInt(DamageSkinSaveData::getItemID)).toList();
    }

    /** v265 damage skin block: slot count, saved skins, active, premium and the unit skin */
    public static void encodeDamageSkins(Char chr, OutPacket outPacket) {
        outPacket.encodeInt(damageSkinSlots(chr));
        var saved = savedDamageSkins(chr);
        outPacket.encodeInt(saved.size());
        for (var skin : saved) {
            outPacket.encodeInt(skin.getDamageSkinID());
            outPacket.encodeInt(skin.getItemID());
            outPacket.encodeFT(FileTime.MIN_TIME());
        }
        var active = chr.getDamageSkin();
        outPacket.encodeInt(activeSkinId(active));
        outPacket.encodeInt(active == null ? 0 : active.getItemID());
        outPacket.encodeFT(activeSkinId(active) == 0 ? FileTime.MIN_TIME() : activeSkinTime());
        var premium = chr.getPremiumDamageSkin();
        outPacket.encodeInt(premium == null ? -1 : premium.getDamageSkinID());
        outPacket.encodeInt(premium == null ? 0 : premium.getItemID());
        outPacket.encodeFT(FileTime.MIN_TIME());
        var unit = chr.getUnitDamageSkin();
        var unitTime = chr.getAvatarData().getCharacterStat().getUnitDamageSkinTime();
        outPacket.encodeInt(unit == null ? -1 : unit.getDamageSkinID());
        outPacket.encodeInt(unit == null ? 0 : unit.getItemID());
        outPacket.encodeFT(unit == null || unitTime == null ? FileTime.MIN_TIME() : unitTime);
    }

    private static void encodeBundleItems(OutPacket outPacket, List<Item> items) {
        for (Item item : items) {
            if (!item.isInBag()) {
                outPacket.encodeShort(item.getBagIndex());
                item.encode(outPacket);
            }
        }
        outPacket.encodeShort(0); // end of the slot list
    }

    private static void encodeEquipRange(OutPacket outPacket, List<Item> equipped, BodyPart from, BodyPart to) {
        encodeEquipRange(outPacket, equipped, from.getVal(), to.getVal());
    }

    private static void encodeEquipRange(OutPacket outPacket, List<Item> equipped, int from, int to) {
        for (Item item : equipped) {
            if (item instanceof Equip && item.getBagIndex() >= from && item.getBagIndex() < to) {
                outPacket.encodeShort(item.getBagIndex());
                item.encode(outPacket);
            }
        }
        outPacket.encodeShort(0); // end of the range list
    }

    /**
     * v265 equip block (order from the reference tree): equipped, equip inventory, 12 special ranges, 2 empty
     * lists, then cash equipped, decorations and 6 more ranges.
     */
    private static void encodeEquips(Char chr, OutPacket outPacket) {
        List<Item> equipped = new ArrayList<>(chr.getEquippedInventory().getItems());
        equipped.sort(Comparator.comparingInt(Item::getBagIndex));

        outPacket.encodeByte(false); // only equipped
        for (Item item : equipped) {
            if (item instanceof Equip && !item.isCash() && item.getBagIndex() > BodyPart.BPBase.getVal()
                    && item.getBagIndex() < BodyPart.BPEnd.getVal()) {
                outPacket.encodeShort(item.getBagIndex());
                item.encode(outPacket);
            }
        }
        outPacket.encodeShort(0); // end of the equipped list
        for (Item item : chr.getEquipInventory().getItems()) {
            if (!item.isCash()) {
                outPacket.encodeShort(item.getBagIndex());
                item.encode(outPacket);
            }
        }
        outPacket.encodeShort(0); // end of the equip inventory list

        encodeEquipRange(outPacket, equipped, BodyPart.EvanBase, BodyPart.EvanEnd);
        encodeEquipRange(outPacket, equipped, BodyPart.MechBase, BodyPart.MechEnd);
        encodeEquipRange(outPacket, equipped, BodyPart.BitsBase, BodyPart.BitsEnd);
        encodeEquipRange(outPacket, equipped, BodyPart.MBPBase, BodyPart.MBPEnd);
        encodeEquipRange(outPacket, equipped, BodyPart.AFBase, BodyPart.AFEnd);
        encodeEquipRange(outPacket, equipped, BodyPart.AUSBase, BodyPart.AUSEnd);
        // client range table 0x146861be0: 1750 (Grand Sacred Symbols), the 3 equipment presets (3000/3100/3200), totems, Haku
        encodeEquipRange(outPacket, equipped, BodyPart.GSSBase, BodyPart.GSSEnd);
        List<Item> presets = new ArrayList<>(chr.getEquippedInventory().getPresetItems());
        presets.sort(Comparator.comparingInt(Item::getBagIndex));
        for (int p = 0; p < EquipPresetModule.PRESETS; p++) {
            encodeEquipRange(outPacket, presets, EquipPresetModule.base(p) + 1, EquipPresetModule.base(p) + 66);
        }
        encodeEquipRange(outPacket, equipped, BodyPart.TotemBase, BodyPart.TotemEnd);
        encodeEquipRange(outPacket, equipped, BodyPart.HakuStart, BodyPart.HakuEnd);

        outPacket.encodeShort(0); // 20001~20048
        outPacket.encodeShort(0); // 20049~20051

        outPacket.encodeByte(false); // only equipped
        for (Item item : equipped) {
            if (item instanceof Equip && item.getBagIndex() >= BodyPart.CBPBase.getVal()
                    && item.getBagIndex() <= BodyPart.CBPEnd.getVal()) {
                outPacket.encodeShort(item.getBagIndex() - 100);
                item.encode(outPacket);
            }
        }
        outPacket.encodeShort(0); // end of the cash equipped list
        for (Item item : chr.getDecInventory().getItems()) {
            if (item instanceof Equip) {
                outPacket.encodeShort(item.getBagIndex());
                item.encode(outPacket);
            }
        }
        outPacket.encodeShort(0); // end of the decoration list

        encodeEquipRange(outPacket, equipped, BodyPart.APBase, BodyPart.APEnd);
        encodeEquipRange(outPacket, equipped, BodyPart.DUBase, BodyPart.DUEnd);
        encodeEquipRange(outPacket, equipped, BodyPart.ZeroBase, BodyPart.ZeroEnd);
        outPacket.encodeShort(0); // range list, empty
        outPacket.encodeShort(0); // range list, empty
        outPacket.encodeShort(0); // range list, empty
    }

    /** F41: one (account id, -1) row at login, as GMS sends it; none without an account */
    static void encodeAccountRows(Char chr, OutPacket outPacket) {
        List<Integer> accountIds = chr.getAccount() == null ? List.of() : List.of(chr.getAccount().getId());
        outPacket.encodeInt(accountIds.size());
        for (int accountId : accountIds) {
            outPacket.encodeInt(accountId);
            outPacket.encodeInt(ACCOUNT_ROW_VALUE);
        }
    }

    private static void encodeNxRecords(Char chr, OutPacket outPacket) {
        String dailyGift = DailyGiftModule.nxRecord(chr);
        outPacket.encodeInt(dailyGift == null ? 0 : 1);
        if (dailyGift != null) {
            outPacket.encodeInt(DailyGiftModule.NX_RECORD_KEY);
            outPacket.encodeString(dailyGift);
        }
    }

    /**
     * F23, F52, F68: three shop purchase-limit lists (0x14078a300: 2 n x (4 shop, 2 m x (4 shop, 2 slot, 4 item,
     * 2 count, B8 time, Str, 4))). Purchases toward a shop limit aren't kept per character, so the lists go out
     * empty as GMS sends them for a character that bought nothing limited.
     */
    static void encodeShopBuyLimitsV271(OutPacket outPacket) {
        outPacket.encodeShort(0);
        outPacket.encodeShort(0);
        outPacket.encodeShort(0);
    }

    /** F26: Phantom's stolen skills by slot (16 ints, tab after tab); 0 for an empty slot or another job. */
    static void encodeStolenSkillsV271(Char chr, OutPacket outPacket) {
        boolean phantom = JobConstants.isPhantom(chr.getAvatarData().getCharacterStat().getJob());
        for (int i = 0; i < STOLEN_SKILL_SLOTS; i++) {
            StolenSkill stolenSkill = phantom ? chr.getStolenSkillByPosition(i) : null;
            outPacket.encodeInt(stolenSkill == null ? 0 : stolenSkill.getSkillId());
        }
    }

    /** F25: the stolen skill chosen for each tab (5 ints), only while it is still stolen. */
    static void encodeChosenSkillsV271(Char chr, OutPacket outPacket) {
        boolean phantom = JobConstants.isPhantom(chr.getAvatarData().getCharacterStat().getJob());
        for (int tab = 1; tab <= CHOSEN_SKILL_TABS; tab++) {
            ChosenSkill chosenSkill = phantom ? chr.getChosenSkillByPosition(tab) : null;
            boolean held = chosenSkill != null && chr.isChosenSkillInStolenSkillList(chosenSkill.getSkillId());
            outPacket.encodeInt(held ? chosenSkill.getSkillId() : 0);
        }
    }

    /** F45: the account's Soul Collection, 2 n x (4 boss soul, 4 collected flags), as v265. */
    static void encodeSoulCollectionV271(Char chr, OutPacket outPacket) {
        var entries = chr.getAccount() == null ? List.<SoulCollectionEntry>of() : chr.getAccount().getSoulCollectionEntries();
        outPacket.encodeShort(entries.size());
        entries.forEach(entry -> entry.encode(outPacket));
    }

    /** The client reads F40 only for these jobs (0x1407cd707): 10000 and 10100-10199. */
    static boolean readsZeroInfo(int job) {
        int first = JobConstants.JobEnum.ZERO_1.getJobId();
        return job == JobConstants.JobEnum.ZERO.getJobId() || (job >= first && job < first + ZERO_INFO_JOB_SPAN);
    }

    /** F40: Zero's other form (0x14131a3d0); without it the client has no Beta look or HP until the first tag. */
    static void encodeZeroInfoV271(Char chr, OutPacket outPacket) {
        if (chr.getZeroInfo() == null) {
            chr.initZeroInfo();
        }
        ZeroInfo zeroInfo = chr.getZeroInfo() == null ? new ZeroInfo() : chr.getZeroInfo();
        zeroInfo.encode(ZeroInfoFlag.CHARACTER_DATA, outPacket);
    }


    /**
     * World-shared records: 131 "uiOpen" is 0 until quest 16370 is done and 1 after (the menu keeps Maple Achievements
     * grey without it, and the quest's own check asks for 0); the boss window and Contents Guide checks read their
     * clears from here too, the key window its Custom layout and the Settings window its options.
     */
    private static void encodeWorldShareRecords(Char chr, OutPacket outPacket) {
        boolean achievementsOpen = isAchievementsOpen(chr);
        List<Quest> records = new ArrayList<>(BossClearRecords.getWorldShareRecords(chr));
        records.addAll(CustomKeyRecords.forWorldShare(chr));
        records.addAll(CustomKeyRecords.forWorldShare(chr, GameSettingHandler.SETTINGS_RECORDS));
        records.addAll(CustomKeyRecords.forWorldShare(chr, ClientRecordHandler.CASH_GACHAPON_SKIP_RECORDS));
        outPacket.encodeShort(1 + records.size());
        outPacket.encodeInt(LevelUnlockModule.ACHIEVEMENTS_WSR);
        outPacket.encodeString(achievementsOpen ? LevelUnlockModule.ACHIEVEMENTS_WSR_VALUE
                : LevelUnlockModule.ACHIEVEMENTS_WSR_CLOSED);
        for (Quest record : records) {
            outPacket.encodeInt(record.getQRKey());
            outPacket.encodeString(record.getQRValue());
        }
    }

    private static boolean isAchievementsOpen(Char chr) {
        try {
            return chr.getAccount() != null && chr.getQuestManager() != null
                    && chr.getQuestManager().hasQuestCompleted(LevelUnlockModule.ACHIEVEMENTS_QUEST)
                    && net.swordie.ms.client.character.achievement.MapleAchievements.isComplete(chr, 1);
        } catch (Exception e) {
            return false;
        }
    }
}
