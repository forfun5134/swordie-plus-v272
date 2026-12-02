package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.events.SpecterBlast;
import net.swordie.ms.client.character.FastTravelFavorites;
import net.swordie.ms.client.character.MapleGuideRewards;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.world.field.instance.instancehelper.quanah.BattlesimInstanceHelper;
import net.swordie.ms.client.character.HyperBlink;
import net.swordie.ms.client.character.HyperBlinkTutorial;
import net.swordie.ms.client.character.events.ItemBurningWindow;
import net.swordie.ms.client.character.union.ChampionTrials;
import net.swordie.ms.client.character.events.LuxeSauna;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.client.character.challenger.ChallengerSeason;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.challenger.NewRecruitMissions;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.events.BurningExpress;
import net.swordie.ms.client.character.events.ShinePass;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.items.ItemRental;
import net.swordie.ms.client.character.ultima.EtherionRelics;
import net.swordie.ms.client.character.ultima.ShadowBounties;
import net.swordie.ms.client.character.ultima.ShadowSupplies;
import net.swordie.ms.client.character.ultima.UltimaArchive;
import net.swordie.ms.client.character.ultima.UltimaReport;
import net.swordie.ms.client.character.ultima.UltimaTraining;
import net.swordie.ms.client.character.HeroicMonsterCollection;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.client.jobs.adventurer.pirate.Cannoneer;
import net.swordie.ms.client.jobs.adventurer.pirate.Jett;
import net.swordie.ms.client.jobs.cygnus.ThunderBreaker;
import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.BossUiAccess;
import net.swordie.ms.client.character.BossUiEntry;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.FirstEnterReward;
import net.swordie.ms.client.character.MonsterCollection;
import net.swordie.ms.client.character.MonsterCollectionReward;
import net.swordie.ms.client.character.HeroicMonsterCollectionCatalog;
import net.swordie.ms.client.character.MonsterCollectionExploration;
import net.swordie.ms.client.character.chair.CustomChairType;
import net.swordie.ms.client.character.chair.PortableChair;
import net.swordie.ms.client.character.chair.PortableChairFactory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.keys.CustomKeyRecords;
import net.swordie.ms.client.character.keys.FuncKeyMap;
import net.swordie.ms.client.character.keys.FuncKeyRules;
import net.swordie.ms.client.character.keys.KeyPresets;
import net.swordie.ms.client.character.potential.CharacterPotentialMan;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.client.character.runestones.RuneStoneAckType;
import net.swordie.ms.client.character.runestones.RuneStoneArrows;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.BeastTamer;
import net.swordie.ms.client.jobs.adventurer.thief.Shadower;
import net.swordie.ms.client.jobs.adventurer.warrior.DarkKnight;
import net.swordie.ms.client.jobs.flora.Illium;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.client.jobs.nova.AngelicBuster;
import net.swordie.ms.client.jobs.nova.Kaiser;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.mob.skill.MobSkillStat;
import net.swordie.ms.life.movement.MovementInfo;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.eventlist.EventListClicks;
import net.swordie.ms.world.events.SunnySunday;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.modules.RuneStoneFieldModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import net.swordie.ms.client.guild.GuildBaseReturn;
import net.swordie.ms.world.field.GenesisPassPlus;

import static net.swordie.ms.enums.ChatType.SystemNotice;
import net.swordie.ms.client.character.home.Home;

public class UserHandler {

    /** The gift window's answer byte: 1 accepted, 2 refused. */
    private static final int FIRST_ENTER_REWARD_REFUSED = 2;

    /** more slots than any skill bar has; a longer list is not read */
    private static final int MAX_LOADOUT_SLOTS = 32;

    @Handler(op = InHeader.UI_BUTTON_REQUEST)
    public static void handleUiButton(Char chr, InPacket inPacket) {
        inPacket.skipClientSalt(8, Integer.MAX_VALUE);
        int ui = inPacket.decodeInt();
        int button = inPacket.decodeInt();
        if (BattlesimInstanceHelper.onButton(chr, ui, button) || HyperBlinkTutorial.onButton(chr, ui, button)
                || ItemBurningWindow.onButton(chr, ui, button) || WinterCountdown.onButton(chr, ui, button)
                || GuildBaseReturn.onButton(chr, ui, button)
                || LuxeSauna.onButton(chr, ui, button)
                || ShinePass.onButton(chr, ui, button)) {
            return;
        }
        net.swordie.ms.client.character.BurningGifts.onButton(chr, ui, button);
        ItemBurningPlus.onButton(chr, ui, button);
        GenesisPassPlus.onButton(chr, ui, button);
        ChallengerWorld.onButton(chr, ui, button);
        NewRecruitMissions.onButton(chr, ui, button);
        ChallengerPass.onButton(chr, ui, button);
        BurningExpress.onButton(chr, ui, button);
        UltimaReport.onButton(chr, ui, button);
        UltimaTraining.onButton(chr, ui, button);
        UltimaArchive.onButton(chr, ui, button);
        EtherionRelics.onButton(chr, ui, button);
        ShadowBounties.onButton(chr, ui, button);
        ShadowSupplies.onButton(chr, ui, button);
    }

    @Handler(op = InHeader.EVENT_SKILL_START_REQUEST)
    public static void handleEventSkillStartRequest(Char chr, InPacket inPacket) {
        ShadowSupplies.onSkillStartRequest(chr, inPacket.decodeInt());
    }

    @Handler(op = InHeader.EVENT_SKILL_END_REQUEST)
    public static void handleEventSkillEndRequest(Char chr, InPacket inPacket) {
        ShadowSupplies.onSkillEndRequest(chr, inPacket.decodeInt());
    }

    @Handler(op = InHeader.TEMPORARY_SKILL_BAR_LOADOUT_REQUEST)
    public static void handleTemporarySkillBarLoadout(Char chr, InPacket inPacket) {
        int bar = inPacket.decodeInt();
        int n = inPacket.decodeInt();
        if (n < 0 || n > MAX_LOADOUT_SLOTS) {
            log.warn("{} sent a skill bar loadout of {} slots for bar {}", chr.getName(), n, bar);
            return;
        }
        Map<String, Integer> slots = new java.util.LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            String key = inPacket.decodeString();
            slots.put(key, inPacket.decodeInt());
        }
        if (!SpecterBlast.saveKeys(chr, bar, slots)) {
            BattlesimInstanceHelper.saveLoadout(chr, bar, slots);
        }
    }

    @Handler(op = InHeader.EVENT_LIST_ENTRY_REQUEST)
    public static void handleEventListEntry(Char chr, InPacket inPacket) {
        inPacket.decodeInt();
        int category = inPacket.decodeInt();
        int entry = inPacket.decodeInt();
        boolean participate = inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() != 0;
        EventListClicks.onEntry(chr, category, entry, participate);
    }

    @Handler(op = InHeader.ITEM_RENTAL_REQUEST)
    public static void handleItemRental(Char chr, InPacket inPacket) {
        inPacket.decodeByte();
        inPacket.decodeShort();
        int row = inPacket.decodeShort();
        ItemRental.onRequest(chr, row);
    }

    @Handler(op = InHeader.GET_SERVER_TIME)
    public static void handleGetServerTime(Char chr, InPacket inPacket) {
        chr.write(WvsContext.serverTime());
    }
    private static final int PERFECT_TACTICAL_RELAY_CHAIR_2_0 = 3018464;

    private static final Logger log = LogManager.getLogger();


    @Handler(op = InHeader.USER_MOVE)
    public static void handleUserMove(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        // CVecCtrlUser::EndUpdateActive
        byte fieldKey = inPacket.decodeByte();
        inPacket.decodeInt(); // ? something with field
        inPacket.decodeInt(); // tick
        inPacket.decodeByte(); // ? doesn't get set at all
        // CMovePathCommon::Encode
        MovementInfo movementInfo = new MovementInfo(inPacket);
        movementInfo.applyTo(chr);
        net.swordie.ms.ext.ServerHooks.onUserMove(chr, movementInfo);
        var instance = chr.getInstance();
        if (instance != null && instance.getInstanceHelper() != null) {
            instance.getInstanceHelper().onCharMove(chr);
        }
        if (instance != null) {
            Home.onUserMove(chr);
        }
        field.checkCharInAffectedAreas(chr);
        field.checkCharsInMobZone();
        field.broadcastPacket(UserRemote.move(chr, movementInfo), chr);

        if (Server.DEBUG_MOVEMENT) {
            chr.chatMessage("[M] Pos: [%d, %d] | Left: [%s]", chr.getPosition().getX(), chr.getPosition().getY(), chr.isLeft());
        }

        Char copy = chr.getCopy();
        if (copy != null) {
            chr.write(UserRemote.move(copy, movementInfo));
        }
        if (chr.getPosition().getY() > 5000) {
            // failsafe when the char falls outside of the map
            Portal portal = field.getInfo().getDefaultPortal();
            Position position = new Position(portal.getX(), portal.getY());
            chr.setPosition(position);
            chr.write(FieldPacket.teleport(position, chr));
        }
        // client has stopped moving. this might not be the best way
        if (chr.getMoveAction() == 4 || chr.getMoveAction() == 5) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            for (int skill : Job.REMOVE_ON_STOP) {
                if (tsm.hasStatBySkillId(skill)) {
                    tsm.removeStatsBySkill(skill);
                }
            }
        }
    }

    @Handler(op = InHeader.MICRO_BUFF_END_TIME)
    public static void handleDodgeSkillRequest(Char chr, InPacket inPacket) {
        chr.getJobHandler().handleDodgeSkillRequest(inPacket.decodeInt());
    }

    @Handler(op = InHeader.USER_HIT)
    public static void handleUserHit(Char chr, InPacket inPacket) {
        int hpBefore = chr.getHP();
        int[] skillHit = mobSkillHit(inPacket);
        chr.getJobHandler().handleHit(inPacket);
        if (skillHit != null) {
            net.swordie.ms.life.mob.skill.MobSkillModule.onMobSkillHit(chr, skillHit[0], skillHit[1], skillHit[2]);
        }
        net.swordie.ms.client.character.achievement.MapleAchievements.onUserHit(chr, hpBefore, chr.getHP(), chr.getMaxHP());
    }

    /**
     * A hit by a monster skill the client draws (v265 0x144ee38a0: attack index -8, damage from the skill's fixDamR):
     * int, int, byte -8, byte, byte, int damage, byte, byte, int mob object id, the 47-byte block (0x141073610), then
     * int skill id, int level. Read from a copy so the job's hit handling gets the packet untouched.
     *
     * @return {mob object id, skill id, level}, or null for any other hit
     */
    private static int[] mobSkillHit(InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 21 + 47 + 8) {
            return null;
        }
        InPacket p = inPacket.clone();
        p.decodeInt();
        p.decodeInt();
        if (p.decodeByte() != net.swordie.ms.enums.AttackIndex.MobSkill.getVal()) {
            return null;
        }
        p.decodeByte();
        p.decodeByte();
        int damage = p.decodeInt();
        p.decodeByte();
        p.decodeByte();
        int mobObjectId = p.decodeInt();
        p.decodeArr(47);
        int skillId = p.decodeInt();
        int slv = p.decodeInt();
        return damage > 0 && skillId > 0 && slv > 0 ? new int[]{mobObjectId, skillId, slv} : null;
    }


    @Handler(op = InHeader.USER_OPEN_QUICK_MOVE_REQUEST)
    public static void handleUserOpenQuickMoveRequest(Char chr, InPacket inPacket) {
        // the short echoes the flag of the last SET_QUICK_MOVE_INFO. GMS v272 answers a single 00 every time; client 0x144f1f4e0 then opens the panel with the list the
        // last SET_QUICK_MOVE_INFO gave it (non-empty)
        inPacket.decodeShort();
        chr.write(FieldPacket.userOpenQuickMove());
    }

    @Handler(op = InHeader.USER_GROWTH_HELPER_REQUEST)
    public static void handleUserGrowthRequestHelper(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        Field field = chr.getField();
        // v265 (reference server): byte status; 0 = int field id, byte portal
        short status = inPacket.decodeByte();
        if (status == MapleGuideRewards.REQUEST_TAB_SEEN) {
            MapleGuideRewards.onTabSeen(chr, inPacket.decodeByte());
        } else if (status == MapleGuideRewards.REQUEST_LEVEL_REWARD) {
            MapleGuideRewards.claim(chr, inPacket.decodeInt());
        } else if (status == FastTravelFavorites.SAVE_REQUEST) {
            int count = inPacket.decodeInt();
            List<Integer> rows = new ArrayList<>();
            for (int i = 0; i < count && i < FastTravelFavorites.MAX_SLOTS && inPacket.getUnreadAmount() >= 4; i++) {
                rows.add(inPacket.decodeInt());
            }
            FastTravelFavorites.save(chr, rows);
        } else if (status == 0) {
            if (FieldConstants.teleportWouldBreak(chr, field)) {
                chr.dispose();
                return;
            }
            int mapleGuideMapId = inPacket.decodeInt();

            Integer requiredLv = EtcData.contentsGuideMoveLevel(mapleGuideMapId);
            if (requiredLv == null || requiredLv > chr.getLevel()) {
                chr.getOffenseManager().addOffense(String.format("Tried going to %d, requires lv %s. Current lv: %d",
                        mapleGuideMapId, requiredLv, chr.getLevel()));
                return;
            }

            Field toField = chr.getClient().getChannelInstance().getField(mapleGuideMapId);
            if (toField == null || FieldConstants.teleportWouldBreak(null, toField)) {
                chr.dispose();
                return;
            }
            if (EtcData.isContentsGuideStoryCard(mapleGuideMapId) && chr.getScriptManager() != null) {
                // a story card's map leads back out to where the guide was used
                chr.getScriptManager().setReturnField(chr.getFieldID());
            }
            chr.warp(toField);
        }
    }

    @Handler(op = InHeader.FUNC_KEY_MAPPED_MODIFIED)
    public static void handleFuncKeyMappedModified(Char chr, InPacket inPacket) {
        int mode = beastKeyMapIndex(chr);
        while (chr.getFuncKeyMap().size() < mode + 1) {
            chr.getFuncKeyMap().add(FuncKeyMap.getDefaultMapping(0));
        }

        int updateType = inPacket.decodeByte();
        FuncKeyRequestType type = FuncKeyRequestType.getByVal(updateType);
        if (type == null) {
            log.debug(String.format("Key setting type %d from %s: %s", updateType, chr.getName(), inPacket));
        } else {
            switch (type) {
                case KeyList -> updateKeyList(chr, inPacket, mode);
                case PetHpPotion -> {
                    chr.setPetHpPotion(inPacket.decodeInt());
                    HyperBlink.onPetPotionSet(chr, true);
                }
                case PetMpPotion -> {
                    chr.setPetMpPotion(inPacket.decodeInt());
                    HyperBlink.onPetPotionSet(chr, false);
                }
                case PetCurePotion -> chr.setPetAcPotion(inPacket.decodeInt());
                case PresetSelect -> {
                    // the key window's preset buttons and Apply (client 0x143815DBC): byte preset
                    Quest q = KeyPresets.select(chr, inPacket.decodeByte());
                    if (q != null) {
                        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
                    }
                }
                case CustomSave -> saveCustomKeys(chr, inPacket);
            }
        }
        HyperBlink.onSkillsChanged(chr);
    }

    /** A Beast Tamer keeps one key map per animal mode (0 without one); everyone else uses map 0 here. */
    private static int beastKeyMapIndex(Char chr) {
        if (!JobConstants.isBeastTamer(chr.getJob())) {
            return 0;
        }
        var option = chr.getTemporaryStatManager().getOption(CharacterTemporaryStat.BeastMode);
        if (option == null) {
            return 0;
        }
        return switch (option.rOption) {
            case BeastTamer.BEAR_MODE -> 1;
            case BeastTamer.SNOW_LEOPARD_MODE -> 2;
            case BeastTamer.HAWK_MODE -> 3;
            case BeastTamer.CAT_MODE -> 4;
            default -> 0;
        };
    }

    /** byte preset, int -1, byte count, then count x (byte key, byte type, int id). */
    private static void updateKeyList(Char chr, InPacket inPacket, int mode) {
        boolean bt = JobConstants.isBeastTamer(chr.getJob());
        int preset = inPacket.decodeByte();
        inPacket.decodeInt(); // -1
        int size = inPacket.decodeByte() & 0xFF;
        // Beast Tamer: one map per mode (every preset gets it); others: one map per preset (0-3)
        if (bt && preset != 0) {
            return;
        }
        var fkm = bt ? chr.getFuncKeyMap().get(mode) : KeyPresets.map(chr, preset);
        if (fkm == null) {
            return;
        }
        for (int i = 0; i < size; i++) {
            int index = inPacket.decodeByte() & 0xFF;
            byte type = inPacket.decodeByte();
            int value = inPacket.decodeInt();
            if (!FuncKeyRules.isAllowed(type, value)) {
                type = 0;
                value = 0;
            }
            fkm.putKeyBinding(index, type, value);
        }
    }

    /**
     * The Custom window's Save (client 0x143813310): byte count, byte has quick slots, count x (byte key, byte type,
     * int value) = the keys changed against the saved Custom, then 32 ints quick slot keys. Custom is its own layout
     * (world-share records), not a preset.
     */
    private static void saveCustomKeys(Char chr, InPacket inPacket) {
        int count = inPacket.decodeByte() & 0xFF;
        boolean quickslots = inPacket.decodeByte() != 0;
        Map<Integer, Quest> changed = new LinkedHashMap<>();
        for (int i = 0; i < count && inPacket.getUnreadAmount() >= 6; i++) {
            int index = inPacket.decodeByte() & 0xFF;
            byte type = inPacket.decodeByte();
            int value = inPacket.decodeInt();
            boolean allowed = FuncKeyRules.isAllowed(type, value);
            CustomKeyRecords.setKey(chr, changed, index, allowed ? type : FuncKeyRules.TYPE_NONE,
                    allowed ? value : 0);
        }
        if (quickslots && inPacket.getUnreadAmount() >= 4 * GameConstants.QUICKSLOT_LENGTH) {
            List<Integer> keys = new ArrayList<>();
            for (int i = 0; i < GameConstants.QUICKSLOT_LENGTH; i++) {
                keys.add(inPacket.decodeInt());
            }
            CustomKeyRecords.setQuickslots(chr, changed, keys);
        }
        CustomKeyRecords.send(chr, changed.values());
        CustomKeyRecords.shareWithAccount(chr);
    }

    @Handler(op = InHeader.USER_CHARACTER_INFO_REQUEST)
    public static void handleUserCharacterInfoRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        Field field = chr.getField();
        inPacket.decodeInt(); // tick
        // v265 asks by name (reference server), not by character id
        String name = inPacket.decodeString();
        Char requestChar = chr.getName().equals(name) ? chr : field.getCharByName(name);
        if (requestChar == null) {
            chr.chatMessage(SystemNotice, "The character you tried to find could not be found.");
            chr.dispose();
        } else {
            c.write(FieldPacket.characterInfo(requestChar));
        }
    }


    @Handler(op = InHeader.EVENT_UI_REQ)
    public static void handleEventUiReq(Client c, InPacket inPacket) {
        //TODO: get opcodes for CUIContext::OnPacket
    }


    @Handler(op = InHeader.BATTLE_RECORD_ON_OFF_REQUEST)
    public static void handleBattleRecordOnOffRequest(Client c, InPacket inPacket) {
        // CBattleRecordMan::RequestOnCalc
        boolean on = inPacket.decodeByte() != 0;
        boolean isNew = inPacket.decodeByte() != 0;
        boolean clear = inPacket.decodeByte() != 0;
        c.getChr().setBattleRecordOn(on);
        c.write(BattleRecordMan.serverOnCalcRequestResult(on));
    }

    @Handler(op = InHeader.USER_SIT_REQUEST)
    public static void handleUserSitRequest(Char chr, InPacket inPacket) {
        int fieldSeatId = inPacket.decodeShort();

        if (fieldSeatId == -1) {
            Home.standUp(chr); // off a Home chair first (GMS order)
            chr.getUp();
        }
    }

    @Handler(op = InHeader.USER_PORTABLE_CHAIR_SIT_REQUEST)
    public static void handleUserPortableChairSitRequest(Char chr, InPacket inpacket) {
        Field field = chr.getField();
        int fieldId = inpacket.decodeInt(); // fieldId
        int itemId = inpacket.decodeInt(); // item id
        int bagIndex = inpacket.decodeInt(); // bag Index
        byte chairBag = inpacket.decodeByte(); // is PortableChair in a bag
        inpacket.decodeInt(); // v265: -1 before the position
        Position position = inpacket.decodePositionInt(); // Position

        if (!chr.hasItem(itemId)) {
            log.error(String.format("Character %d sat on chair %d without having it.", chr.getId(), itemId));
            chr.dispose();
            return;
        }

        ItemInfo itemInfo = ItemData.getItemInfoByID(itemId);
        if (itemInfo == null) {
            chr.dispose();
            return;
        }

        if (itemId == PERFECT_TACTICAL_RELAY_CHAIR_2_0) { // Perfect Tactical Relay Chair 2.0
            chr.chatMessage("This chair has been temporarily disabled.");
            chr.dispose();
            return;
        }

        CustomChairType type = itemInfo.getCustomChairInfo() != null ? itemInfo.getCustomChairInfo().getChairType() : null;
        PortableChair chair;
        try {
            chair = PortableChairFactory.getBy(chr, type, itemId, inpacket);
        } catch (RuntimeException e) {
            // the client is already seated: an unread chair layout must not leave it with no chair to get up from
            log.warn(String.format("Chair %d (%s): data not read (%s)", itemId, type, e));
            chair = new PortableChair(chr, itemId);
        }

        chr.sit(chair);
    }

    @Handler(op = InHeader.USER_TOWER_CHAIR_SETTING)
    public static void handleUserTowerChairSetting(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        int unk = inPacket.decodeInt();

        QuestManager qm = chr.getQuestManager();
        Quest q = qm.getQuestById(QuestConstants.TOWER_CHAIR);
        if (q == null) {
            q = QuestData.createQuestFromId(QuestConstants.TOWER_CHAIR);
            qm.addQuest(q);
        }

        for (int i = 0; i < 6; i++) {
            q.setProperty(String.format("%d", i), inPacket.decodeInt());
        }

        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));

        chr.write(WvsContext.towerChairSettingResult());
        chr.getUp();

    }

    @Handler(op = InHeader.USER_EMOTION)
    public static void handleUserEmotion(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        int emotion = inPacket.decodeInt();
        int duration = inPacket.decodeInt();
        boolean byItemOption = inPacket.decodeByte() != 0;
        if (GameConstants.isValidEmotion(emotion)) {
            chr.getField().broadcastPacket(UserRemote.emotion(chr.getId(), emotion, duration, byItemOption), chr);
        }
    }

    @Handler(op = InHeader.USER_ACTIVATE_EFFECT_ITEM)
    public static void handleUserActivateEffectItem(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        int itemId = inPacket.decodeInt();
        if (chr.hasItem(itemId)) {
            chr.setActiveEffectItemID(itemId);
            chr.getField().broadcastPacket(UserRemote.setActiveEffectItem(chr), chr);
        }
    }

    @Handler(op = InHeader.USER_SOUL_EFFECT_REQUEST)
    public static void handleUserSoulEffectRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        boolean set = inPacket.decodeByte() != 0;

        QuestManager qm = chr.getQuestManager();
        Quest q = qm.getQuestById(QuestConstants.SOUL_EFFECT);
        if (q == null) {
            q = QuestData.createQuestFromId(QuestConstants.SOUL_EFFECT);
            qm.addQuest(q);
        }
        q.setProperty("effect", set ? 1 : 0);
        chr.showUserSoulEffect();
    }

    /** The Ability window's Honor EXP reset of one preset; locked lines come as whole lines. */
    @Handler(op = InHeader.USER_REQUEST_CHARACTER_POTENTIAL_SKILL_RAND_VALUE_SET)
    public static void handleUserRequestCharacterPotentialSkillRandValueSet(Char chr, InPacket inPacket) {
        CharacterPotentialMan cpm = chr.getPotentialMan();
        int preset = inPacket.decodeByte();
        int size = inPacket.decodeInt();
        Set<Integer> lockedLines = new HashSet<>();
        for (int i = 0; i < size && i < 3; i++) {
            lockedLines.add((int) inPacket.decodeByte()); // key
            inPacket.decodeInt(); // skill
            inPacket.decodeByte(); // slv
            inPacket.decodeByte(); // grade
        }
        if (!CharacterPotentialMan.isValidPreset(preset)) {
            chr.dispose();
            return;
        }
        int cost = cpm.getRerollCost(preset, lockedLines.size());
        if (cost > chr.getHonorExp()) {
            chr.chatMessage("You do not have enough honor exp for that action.");
            chr.getOffenseManager().addOffense(String.format("Character %d tried to reset honor without having enough exp (required %d, has %d)",
                    chr.getId(), cost, chr.getHonorExp()));
            chr.dispose();
            return;
        }

        // the same reroll as @menu's (CharacterPotentialMan#rerollWithHonor)
        String error = cpm.rerollWithHonor(preset, lockedLines);
        if (error != null) {
            chr.chatMessage(error);
            chr.dispose();
        }
    }

    @Handler(op = InHeader.USER_REQUEST_CHARACTER_POTENTIAL_SKILL_CHANGE_PRESET)
    public static void handleUserRequestCharacterPotentialSkillChangePreset(Char chr, InPacket inPacket) {
        if (!chr.getPotentialMan().changePreset(inPacket.decodeByte())) {
            chr.dispose();
        }
    }

    @Handler(op = InHeader.RUNE_STONE_USE_REQ)
    public static void handleRuneStoneUseRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        int runestoneSkillId = RuneStone.SEALED_RUNE_POWER;

        int runestoneId = inPacket.decodeInt(); // unknown
        RuneType runeType = RuneType.getByVal((byte) inPacket.decodeInt());
        RuneStone runeStone = chr.getField().getRuneStone();

        // No Rune
        if (runeStone == null) {
            chr.dispose();
            return;
        }

        // Chr on Rune Cooltime
        if (chr.hasSkillOnCooldown(RuneStone.FAILED_RUNE_POWER) && !chr.hasSkillOnCooldown(runestoneSkillId)) {
            // the 3 s after a wrong arrow: GMS answers a new try with the time left, like the 15 min one
            runestoneSkillId = RuneStone.FAILED_RUNE_POWER;
        }
        if (chr.hasSkillOnCooldown(runestoneSkillId)) {
            var cdTime = chr.getRemainingCoolTime(runestoneSkillId);
            chr.write(FieldPacket.runeStoneUseAck(chr.getFieldID(), RuneStoneAckType.CantUseAnotherRuneYet, runestoneId, null, (int) cdTime));
            chr.dispose();
            return;
        }

        // Rune is too strong for chr
        int minLevel = chr.getField().getMobs().stream().mapToInt(m -> m.getForcedMobStat().getLevel()).min().orElse(0);
        if (minLevel - GameConstants.RUNE_LEVEL_RANGE > chr.getLevel()) {
            chr.write(FieldPacket.runeStoneUseAck(chr.getFieldID(), RuneStoneAckType.TooStrongForYouToHandle_Rune));
            chr.dispose();
            return;
        }

        // Rune is too far away
        Rect rect = runeStone.getPosition().getRectAround(GameConstants.RUNE_USE_RECT);
        if (!rect.hasPositionInside(chr.getPosition())) {
            chr.write(FieldPacket.runeStoneUseAck(chr.getFieldID(), RuneStoneAckType.TooFarAway));
            chr.dispose();
            return;
        }


        // Send Arrow Message
        var arrows = RuneStoneArrows.random();
        chr.getOffenseManager().resetRunestoneInfo();
        chr.getOffenseManager().setRandArrows(arrows.getArrows());
        chr.write(FieldPacket.runeStoneShowArrows(arrows));
    }

    /** Sent by the client once the arrows are done: byte 1 = all arrows right, 0 = failed or cancelled. */
    @Handler(op = InHeader.RUNE_STONE_END_NOTICE)
    public static void handleRuneStoneEndNotice(Char chr, InPacket inPacket) {
        var om = chr.getOffenseManager();
        boolean success = inPacket.decodeByte() == 1;
        Field field = chr.getField();
        RuneStone runeStone = field.getRuneStone();
        boolean started = om.getRandArrows() != null;
        om.resetRunestoneInfo();
        if (!success || !started || runeStone == null || chr.hasSkillOnCooldown(RuneStone.SEALED_RUNE_POWER)) {
            chr.dispose();
            return;
        }
        RuneStoneFieldModule.useRuneStone(chr, field, runeStone);
        runeStone.activateRuneStoneEffect(chr);
        // the end notice locked the client's requests; only the Giants' Potion needs them back before it is drunk
        chr.write(FieldPacket.runeStoneUseEnd(runeStone.getRuneType() == RuneType.Might));
        chr.addSkillCoolTime(RuneStone.SEALED_RUNE_POWER,
                SunnySunday.runeMinutes(chr, GameConstants.RUNE_COOLDOWN_TIME) * 60 * 1000);
    }

    @Handler(op = InHeader.RUNE_STONE_ARROW_INPUT)
    public static void handleRuneStoneArrowInput(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        var om = chr.getOffenseManager();

        RuneStone runeStone = field.getRuneStone();
        if (runeStone == null) {
            return;
        }

        var idx = inPacket.decodeInt();
        var arrowSide = inPacket.decodeInt();

        // the client judges the arrows and reports in RUNE_STONE_END_NOTICE; key numbering not confirmed yet, so only log
        var expected = om.getRandArrows();
        if (RuneStone.isWrongArrow(expected, idx, arrowSide)) {
            log.debug("Rune arrow {} of {}: input {} but the set has {}", idx, chr.getName(), arrowSide, expected[idx]);
            // GMS ends a wrong arrow here: no RUNE_STONE_END_NOTICE follows it, the server starts the 3 s cooldown
            // and the client's rune lock is released
            om.resetRunestoneInfo();
            chr.addSkillCoolTime(RuneStone.FAILED_RUNE_POWER, RuneStone.FAILED_RUNE_COOLDOWN_MS);
            chr.dispose();
            return;
        }
        om.setCorrectArrows(om.getCorrectArrows() + 1);

    }

    @Handler(op = InHeader.MONSTER_COLLECTION_LAST_SEEN)
    public static void handleMonsterCollectionLastSeen(Char chr, InPacket inPacket) {
        if (chr.getAccount() != null) {
            chr.getAccount().getMonsterCollection().lastCollectedSeen(chr);
        }
    }

    @Handler(op = InHeader.MONSTER_COLLECTION_EXPLORE_REQ)
    public static void handleMonsterCollectionExploreReq(Char chr, InPacket inPacket) {
        if (RewardPointWallet.heroic(chr)) {
            if(inPacket.getUnreadAmount()<12){chr.dispose();return;}
            HeroicMonsterCollection.tell(chr,
                    HeroicMonsterCollection.start(chr,inPacket.decodeInt(),inPacket.decodeInt(),inPacket.decodeInt()));
            return;
        }
        int region = inPacket.decodeInt();
        int session = inPacket.decodeInt();
        int group = inPacket.decodeInt();
        int key = region * 10000 + session * 100 + group;
        Account account = chr.getAccount();
        MonsterCollection mc = account.getMonsterCollection();
        MonsterCollectionExploration mce = mc.getExploration(region, session, group);
        boolean complete = mc.isComplete(region, session, group);
        if (complete && mce == null) {
            // starting an exploration
            if (mc.getOpenExplorationSlots() <= 0) {
                chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.NotEnoughExplorationSlots, null));
                return;
            }
            mce = mc.createExploration(region, session, group);
            mc.addExploration(mce);
            for (String record : mce.getValueSteps(true)) {
                chr.write(WvsContext.message(MessagePacket.collectionRecordMessage(mce.getPosition(), record)));
            }
            chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.ExploreBegin, null));
        } else {
            // trying to start an incomplete/already exploring group
            chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.NoMonstersForExploring, null));
        }
        chr.dispose(); // still required even if you send a collection result
    }

    // v265 sends the boss window's teleport as CHECK_BOSS_PARTY_BY_SCRIPT: boss, difficulty, map
    @Handler(ops = {InHeader.BOSS_TELEPORT_REQUEST, InHeader.CHECK_BOSS_PARTY_BY_SCRIPT})
    public static void handleBossTeleportRequest(Char chr, InPacket inPacket) {
        var idx = inPacket.decodeInt();
        var difficulty = inPacket.decodeInt(); // same teleport anyway
        var mapId = inPacket.decodeInt();
        // BOSS_TELEPORT_REQUEST has one more int; take whichever of the two is a boss window map
        if (!BossUiAccess.isTeleportMap(mapId) && inPacket.getUnreadAmount() >= 4) {
            int next = inPacket.decodeInt();
            if (BossUiAccess.isTeleportMap(next)) {
                mapId = next;
            }
        }
        log.info(String.format("[Boss] %s boss window teleport: boss %d, difficulty %d, map %d", chr.getName(), idx,
                difficulty, mapId));
        // only the boss window's destinations: the map id comes from the client, which could ask for any map
        if (!BossUiAccess.isTeleportMap(mapId)) {
            chr.getOffenseManager().addOffense(String.format("Tried to use the boss teleport to map %d.", mapId));
            chr.dispose();
            return;
        }
        if (!BossUiEntry.moveToBoss(chr, mapId)) {
            chr.dispose();
        }
    }

    /** The boss window's Enter button: boss (window order), practice mode and difficulty. */
    @Handler(op = InHeader.BOSS_UI_REQUEST)
    public static void handleBossUiRequest(Char chr, InPacket inPacket) {
        BossUiPacket.Request request = BossUiPacket.Request.decode(inPacket);
        ChampionTrials.onBossUiEnter(chr, request.boss(), request.difficulty());
        int difficulty = ChampionTrials.entryDifficulty(chr, request.boss(), request.difficulty());
        BossUiEntry.press(chr, request.boss(), difficulty, request.practice(),
                BossUiAccess.getEntry(request.boss(), difficulty));
    }

    /** The answer to the boss window's message box: the event name and whether it was confirmed. */
    @Handler(op = InHeader.BOSS_UI_NOTICE_ANSWER)
    public static void handleBossUiNoticeAnswer(Char chr, InPacket inPacket) {
        BossUiPacket.NoticeAnswer answer = BossUiPacket.NoticeAnswer.decode(inPacket);
        BossUiEntry.onNoticeAnswer(chr, answer.event(), answer.ok());
    }

    @Handler(op = InHeader.DAILY_GIFT_REQUEST)
    public static void handleDailyGiftRequest(Char chr, InPacket inPacket) {
        net.swordie.ms.client.character.DailyGiftModule.claim(chr, inPacket.decodeInt());
    }

    @Handler(op = InHeader.MONSTER_COLLECTION_COMPLETE_REWARD_REQ)
    public static void handleMonsterCollectionCompleteRewardReq(Char chr, InPacket inPacket) {
        if (RewardPointWallet.heroic(chr)) {
            if(inPacket.getUnreadAmount()<20){chr.dispose();return;}
            var claim = HeroicMonsterCollection.claim(chr, inPacket.decodeInt(), inPacket.decodeInt(), inPacket.decodeInt(),
                    inPacket.decodeInt(), inPacket.decodeInt());
            if (claim != HeroicMonsterCollection.Result.CLAIMED) {
                HeroicMonsterCollection.tell(chr, claim);
            }
            return;
        }
        int reqType = inPacket.decodeInt();
        int region = inPacket.decodeInt();
        int session = inPacket.decodeInt();
        int group = inPacket.decodeInt();
        int exploreIndex = inPacket.decodeInt();
        MonsterCollection mc = chr.getAccount().getMonsterCollection();
        MonsterCollectionClaimType claimType = MonsterCollectionClaimType.getByVal(reqType);
        if (claimType == null) {
            log.warn("Unhandled MonsterCollectionCompleteRewardReq type " + reqType);
            chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.TryAgainInAMoment, null));
            chr.dispose();
            return;
        }
        switch (claimType) {
            case Group:
                MonsterCollectionGroup mcs = mc.getGroup(region, session, group);
                if (mcs != null && !mcs.isRewardClaimed() && mc.isComplete(region, session, group)) {
                    Tuple<Integer, Integer> rewardInfo = MonsterCollectionData.getReward(region, session, group);
                    giveCollectionReward(chr, mc, region, session, group, rewardInfo.getLeft(),
                            rewardInfo.getRight(), 0, () -> mc.sendClaimedRecord(chr, region, session));
                } else if (mcs != null && mcs.isRewardClaimed()) {
                    answerAlreadyClaimed(chr, () -> mc.sendClaimedRecord(chr, region, session));
                } else {
                    chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.CompleteCollectionBeforeClaim, null));
                }
                break;
            case Page:
                if (mc.isPageClaimed(region, session)) {
                    answerAlreadyClaimed(chr, () -> mc.sendClaimedRecord(chr, region, session));
                } else if (!mc.isPageComplete(region, session)) {
                    chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.CompleteCollectionBeforeClaim, null));
                } else {
                    Tuple<Integer, Integer> pageReward = MonsterCollectionData.getSessionReward(region, session);
                    var page = HeroicMonsterCollectionCatalog.get(region, session, MonsterCollectionReward.WHOLE);
                    giveCollectionReward(chr, mc, region, session, MonsterCollectionReward.WHOLE,
                            pageReward.getLeft(), pageReward.getRight(), page == null ? 0 : page.period(),
                            () -> mc.sendClaimedRecord(chr, region, session));
                }
                break;
            case Medal:
                MonsterCollection.Medal medal = mc.nextMedal(region);
                if (medal == null) {
                    chr.write(WvsContext.monsterCollectionResult(MonsterCollection.medals(region).isEmpty()
                            ? MonsterCollectionResultType.CompleteCollectionBeforeClaim
                            : MonsterCollectionResultType.MedalAlreadyObtained, null));
                } else if (mc.registeredCount(region) < medal.clearCount()) {
                    chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.CompleteCollectionBeforeClaim, null));
                } else if (giveCollectionReward(chr, mc, region, MonsterCollectionReward.MEDAL, medal.clearCount(),
                        medal.medalId(), 1, 0, () -> mc.sendMedalRecord(chr, medal))) {
                    QuestManager qm = chr.getQuestManager();
                    if (medal.titleQuestId() > 0 && !qm.hasQuestCompleted(medal.titleQuestId())) {
                        qm.completeQuest(medal.titleQuestId(), false);
                    }
                }
                break;
            case Exploration:
                MonsterCollectionExploration mce = mc.getExploration(region, session, group);
                if (mce != null && mce.getEndDate().isExpired()) {
                    // the group's Exploration Box (client result 9: "An Exploration Box has been awarded.")
                    Item box = ItemData.getItemDeepCopy(MonsterCollectionData.getExplorationBox(region, session, group));
                    if (box == null) {
                        chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.CollectionCompletionRewardError, null));
                        break;
                    }
                    box.setQuantity(1);
                    if (!chr.canHold(box)) {
                        chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.FullInventory,
                                List.of(new Tuple<>((int) box.getInvType().getVal(), 1))));
                        break;
                    }
                    mc.removeExploration(mce);
                    net.swordie.ms.client.character.achievement.MapleAchievements.onExplorationDone(chr,
                            net.swordie.ms.loaders.MonsterCollectionData.getExplorationMinutes(region, session, group));
                    chr.addItemToInventory(box);
                    chr.write(WvsContext.message(MessagePacket.collectionRecordMessage(mce.getPosition(), mce.getValue(false))));
                    chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.ExplorationBoxSuccess,
                            List.of(new Tuple<>(box.getItemId(), 1))));
                    chr.write(UserPacket.effect(Effect.gainQuestItem(box.getItemId(), 1)));
                } else {
                    chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.TryAgainInAMoment, null));
                }
                break;
        }
        chr.dispose(); // still required even if you send a collection result
    }

    /**
     * The client asking for a reward the server has claimed means its record doesn't show the claim (one sent before
     * a relog, or lost): the record goes first, then the answer (the checks that answer before the claim
     * didn't resend it, so the Claim button stayed).
     */
    static void answerAlreadyClaimed(Char chr, Runnable sendRecord) {
        sendRecord.run();
        chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.AlreadyClaimedReward, null));
    }

    /**
     * Gives a Monster Collection reward once (room checked, claim written, then the item); false when not given. The
     * claim record goes before the result, as GMS sends them.
     */
    static boolean giveCollectionReward(Char chr, MonsterCollection mc, int region, int session, int group,
                                                int itemId, int quantity, int periodMinutes, Runnable sendRecord) {
        Item item = itemId <= 0 ? null : ItemData.getItemDeepCopy(itemId);
        if (item == null) {
            log.warn(String.format("Monster Collection reward %d:%d:%d has no item (%d)", region, session, group, itemId));
            chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.CollectionCompletionRewardError, null));
            return false;
        }
        int count = Math.max(1, quantity);
        item.setQuantity(count);
        if (periodMinutes > 0) {
            item.setDateExpire(FileTime.fromEpochMillis(ResetClock.millis() + TimeUnit.MINUTES.toMillis(periodMinutes)));
        }
        if (!chr.canHold(item)) {
            chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.FullInventory,
                    List.of(new Tuple<>((int) item.getInvType().getVal(), 1))));
            return false;
        }
        if (!mc.claimReward(region, session, group)) {
            answerAlreadyClaimed(chr, sendRecord);
            return false;
        }
        chr.addItemToInventory(item);
        sendRecord.run();
        chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.CollectionCompletionRewardSuccess,
                List.of(new Tuple<>(item.getItemId(), count))));
        chr.write(UserPacket.effect(Effect.gainQuestItem(item.getItemId(), count)));
        return true;
    }

    @Handler(op = InHeader.USER_EFFECT_LOCAL)
    public static void handleUserEffectLocal(Char chr, InPacket inPacket) {
        if (chr == null) {
            return;
        }

        int skillId = inPacket.decodeInt();
        int slv = inPacket.decodeByte();
        boolean sendLocal = false;
        if (inPacket.getUnreadAmount() > 0) {
            sendLocal = inPacket.decodeByte() != 0;
        }

        int chrId = chr.getId();
        Field field = chr.getField();
        Effect effect = null;

        if (!chr.hasSkill(skillId) && HexaModule.listedSkillLevel(chr, skillId) <= 0) {
            chr.getOffenseManager().addOffense(String.format("Character {%d} tried to use a skill {%d} they do not have.", chrId, skillId));
            return;
        }

        if (skillId == Evan.DRAGON_FURY) {
            effect = Effect.showDragonFuryEffect(skillId, slv, 0, true);

        } else if (skillId == DarkKnight.FINAL_PACT) {
            effect = Effect.showFinalPactEffect(skillId, slv, 0, true);

        } else if (skillId == Kaiser.VERTICAL_GRAPPLE || skillId == AngelicBuster.GRAPPLING_HEART || skillId == Job.ROPE_LIFT) { // 'Grappling Hook' Skills
            int chrPositionY = inPacket.decodeInt();
            Position ropeConnectDest = inPacket.decodePositionInt();
            effect = Effect.showVerticalGrappleEffect(skillId, chr.getLevel(), slv, 0, chrPositionY, ropeConnectDest.getX(), ropeConnectDest.getY());

        } else if (skillId == ThunderBreaker.FLASH/*TB  Flash*/ || skillId == Shade.FOX_TROT
                || skillId == Jett.VORTEX_JUMP/*Jett Flash*/ || skillId == Shadower.TRICKBLADE_FINISHER
                || skillId == Shadower.INTO_DARKNESS || skillId == Illium.CRYSTALLINE_WINGS) { // 'Flash' Skills
            Position origin = inPacket.decodePositionInt();
            Position dest = inPacket.decodePositionInt();
            effect = Effect.showFlashBlinkEffect(skillId, slv, 0, origin.getX(), origin.getY(), dest.getX(), dest.getY());

        } else if (SkillConstants.isSuperNovaSkill(skillId)) { // 'SuperNova' Skills
            Position chrPosition = inPacket.decodePositionInt();
            effect = Effect.showSuperNovaEffect(skillId, slv, 0, chrPosition.getX(), chrPosition.getY());

        } else if (SkillConstants.isUnregisteredSkill(skillId)) { // 'Unregistered' Skills
            effect = Effect.showUnregisteredSkill(skillId, slv, 0, chr.isLeft());

        } else if (SkillConstants.isHomeTeleportSkill(skillId) || skillId == Cannoneer.MONKEY_MORTAR
                || skillId == Cannoneer.HEXA_MONKEY_MORTAR) {
            effect = Effect.skillUse(skillId, chr.getLevel(), slv, 0);

        } else if (BattleMage.isDarkShock(skillId)) {
            Position origin = inPacket.decodePositionInt();
            Position dest = inPacket.decodePositionInt();
            effect = Effect.showDarkShockSkill(skillId, slv, origin, dest);
        } else if (skillId == Xenon.TRIANGULATION) {
            
        } else {
            if (Server.DEBUG) {
                log.error(String.format("Unhandled Remote Effect Skill id %d", skillId));
                chr.debugMessage(String.format("Unhandled Remote Effect Skill:  id = %d", skillId));
            }
        }

        if (effect != null) {
            if (sendLocal) {
                chr.write(UserPacket.effect(effect));
            }
            if (chr.getCopy() != null) {
                chr.write(UserRemote.effect(1337, effect));
            }
            field.broadcastPacket(UserRemote.effect(chr.getId(), effect));
        }
    }

    @Handler(op = InHeader.REQUEST_EVENT_LIST)
    public static void handleEventListRequest(Client c, InPacket inPacket) {
        var chr = c.getChr();
        if (chr == null) {
            return;
        }
        c.write(EventListPacket.list(chr, ChallengerSeason.current(),EventListData.getActiveEvents()));
    }

    @Handler(op = InHeader.ACHIEVEMENT_REQUEST)
    public static void handleAchievementRequest(Char chr, InPacket inPacket) {
        net.swordie.ms.client.character.achievement.MapleAchievements.handleRequest(chr, inPacket.decodeInt(), inPacket);
    }

    @Handler(op = InHeader.USER_FOLLOW_CHARACTER_REQUEST)
    public static void handleUserFollowCharacterRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        int driverChrId = inPacket.decodeInt();
        short unk = inPacket.decodeShort();

        Char driverChr = field.getCharByID(driverChrId);
        if (driverChr == null) {
            return;
        }
        driverChr.write(WvsContext.setPassenserRequest(chr.getId()));
    }

    @Handler(op = InHeader.SET_PASSENGER_RESULT)
    public static void handleSetPassengerResult(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        int requestorChrId = inPacket.decodeInt();
        boolean accepted = inPacket.decodeByte() != 0;
        Char requestorChr = field.getCharByID(requestorChrId);
        if (requestorChr == null) {
            return;
        }

        if (!accepted) {

            int errorType = inPacket.decodeInt();
            switch (errorType) {

            }

        } else {
            requestorChr.write(UserPacket.followCharacter(requestorChr.getId(), chr.getId(), false, new Position()));

        }
    }

    @Handler(op = InHeader.QUICKSLOT_KEY_MAPPED_MODIFIED)
    public static void handleQuickslotKeyMappedModified(Char chr, InPacket inPacket) {
        final int length = GameConstants.QUICKSLOT_LENGTH;
        List<Integer> quickslotKeys = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            quickslotKeys.add(inPacket.decodeInt());
        }
        chr.setQuickslotKeys(quickslotKeys);
    }

    @Handler(op = InHeader.USER_CATCH_DEBUFF_COLLISION)
    public static void handleUserCatchDebuffCollision(Char chr, InPacket inPacket) {
        if(FieldConstants.isPierreField(chr.getFieldID()) && !chr.isDead()){
            MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(MobSkillID.Lapidification.getVal(), 3);
            Option o = new Option(MobSkillID.Lapidification.getVal());
            o.slv = 3;
            o.nOption = 1;
            o.tOption = msi.getSkillStatIntValue(MobSkillStat.time);
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            tsm.putCharacterStatValueFromMobSkill(CharacterTemporaryStat.Lapidification, o);
            tsm.sendSetStatPacket();
        } else if (FieldConstants.isVellumField(chr.getFieldID()) && !chr.isDead()) {
            MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(MobSkillID.Stun.getVal(), 43);
            Option o = new Option(MobSkillID.Stun.getVal());
            o.slv = 43;
            o.nOption = 1;
            o.tOption = msi.getSkillStatIntValue(MobSkillStat.time);
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            tsm.putCharacterStatValueFromMobSkill(CharacterTemporaryStat.Stun, o);
            tsm.sendSetStatPacket();
        }
        else {
            int hpR = inPacket.decodeInt();
            chr.damage(chr.getHPPerc(hpR), true);
        }
    }

    @Handler(op = InHeader.USER_DAZZLE_HIT)
    public static void handleUserDazzleHit(Char chr, InPacket inPacket){
        if(chr.isDead()) return;

        // v265 0x143625820: sent when a player charmed by Dazzle (Attract from mob skill 188) touches the Alluring
        // Mirror or Gollux's head / abdomen; int template id
        int templateID = inPacket.decodeInt();
        Mob mob = MobData.getMobDeepCopyById(templateID);
        if (mob == null || !chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.Attract)) {
            return;
        }
        // the mirror has 188 as a skill, Gollux as an attack's status
        MobSkill ms = Util.findWithPred(mob.getSkills(), it -> it.getSkillID() == MobSkillID.Dazzle.getVal());
        int level = ms != null ? ms.getLevel() : 0;
        if (ms == null && mob.getMobInfo() != null) {
            MobSkill attack = Util.findWithPred(mob.getMobInfo().getAttacks(), it -> it.getDisease() == MobSkillID.Dazzle.getVal());
            level = attack == null ? 0 : attack.getLevel();
        }
        MobSkillInfo msi = level <= 0 ? null : SkillData.getMobSkillInfoByIdAndLevel(MobSkillID.Dazzle.getVal(), level);
        if (msi == null) {
            return;
        }
        chr.getTemporaryStatManager().removeStat(CharacterTemporaryStat.Attract);
        chr.getTemporaryStatManager().sendResetStatPacket();
        // x: the share of max HP it takes (50 for the mirror and Gollux, 100 for Alang); bossHeal: the boss gets back
        int share = msi.getSkillStatIntValue(MobSkillStat.x);
        chr.damage(share > 0 ? chr.getHPPerc(Math.min(100, share)) : chr.getMaxHP(), true);
        int bossHeal = msi.getSkillStatIntValue(MobSkillStat.bossHeal);
        if (bossHeal > 0) {
            for (Mob m : chr.getField().getMobs()) {
                if (m.isBoss() && m.isAlive()) {
                    net.swordie.ms.life.mob.skill.MobSkillModule.healMobPercent(m, bossHeal);
                }
            }
        }
    }

    @Handler(op = InHeader.USER_RECIPE_COOLTIME_REQUEST)
    public static void handleUserRecipeInfoRequest(Char chr, InPacket inPacket) {
        int recipe = inPacket.decodeInt();
        chr.write(UserLocal.recipeCooltimeResult(recipe, 0));
    }

    @Handler(op = InHeader.REQUEST_FIRST_ENTER_REWARD)
    public static void handleFirstEnterRewardClaimRequest(Char chr, InPacket inPacket) {
        int id = inPacket.decodeInt();
        // the gift as the list sent it: type, item, quantity, 4, date, 4, points, 8 mesos, 8 EXP, 4, 4, 3 strings,
        // 4 and the key, then the answer
        for (int i = 0; i < 4; i++) {
            inPacket.decodeInt();
        }
        inPacket.decodeFT();
        inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeLong();
        inPacket.decodeLong();
        inPacket.decodeInt();
        inPacket.decodeInt();
        for (int i = 0; i < 3; i++) {
            inPacket.decodeString();
        }
        inPacket.decodeInt();
        inPacket.decodeInt();
        boolean refused = inPacket.decodeByte() == FIRST_ENTER_REWARD_REFUSED;
        FirstEnterReward.claimFromWindow(chr, id, refused);
    }

    @Handler(op = InHeader.REWARD_MOB_LIST_REQUEST)
    public static void rewardMobListRequest(Char chr, InPacket inPacket) {
        short reqCount = inPacket.decodeShort();
        var groups = new ArrayList<List<Integer>>(reqCount);

        for (int i = 0; i < reqCount; i++) {
            int itemId = inPacket.decodeInt();
            var raw = DropData.getDropInfoByItemId(itemId);
            var filtered = new ArrayList<Integer>();
            var seen = new HashSet<Integer>(); // Each group has its own seen set

            for (var dropInfo : raw) {
                int mobId = dropInfo.getMobId();
                if (mobId > 0 && seen.add(mobId)) { // Only add valid mobIds and avoid duplicates within group
                    filtered.add(mobId);
                }
            }
            groups.add(filtered);
        }

        // Validation checks
        short groupCount = (short) groups.size();
        if (groupCount < 0) groupCount = 0;
        if (groupCount > 100) groupCount = 100; // client guard

        chr.write(WvsContext.rewardMobListResult(groupCount, groups));
    }

    @Handler(op = InHeader.USER_MEDAL_MODIFIED)
    public static void handleUserMedalModified(Char chr, InPacket inPacket) {
        int questID = QuestConstants.TITLE_MEDAL_SHOW;
        byte isOn = inPacket.decodeByte();
        inPacket.decodeInt();
        QuestManager qm = chr.getQuestManager();
        Quest q = qm.getQuestById(questID);
        if (q == null) {
            qm.addQuestWithQr(chr, questID, "1007=" + isOn + ";1009=1");
        } else {
            q.setProperty("1007", isOn + "");
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        }
        chr.dispose();
    }

    @Handler(op = InHeader.SHINE_PASS_INIT_REQUEST)
    public static void handleShinePassInitRequest(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < Integer.BYTES * 2) {
            return;
        }
        int passIndex = inPacket.decodeInt();
        inPacket.decodeInt(); // subtype (client sends 2)
        ShinePass.handleInitRequest(chr, passIndex);
    }

    @Handler(op = InHeader.USER_TITLE_MODIFIED)
    public static void handleUserTitleModified(Char chr, InPacket inPacket) {
        int questID = QuestConstants.TITLE_MEDAL_SHOW;
        byte isOn = inPacket.decodeByte();
        inPacket.decodeInt();
        QuestManager qm = chr.getQuestManager();
        Quest q = qm.getQuestById(questID);
        if (q == null) {
            qm.addQuestWithQr(chr, questID, "1007=1;1009=" + isOn);
        } else {
            q.setProperty("1009", isOn + "");
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        }
        chr.dispose();
    }
}
