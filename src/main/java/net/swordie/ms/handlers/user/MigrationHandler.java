package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.BurningGifts;
import net.swordie.ms.client.character.HeroicGiftClaims;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.HyperBlink;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.events.LuxeSauna;
import net.swordie.ms.client.character.events.TeraBlinkRun;
import net.swordie.ms.client.character.CharState;
import net.swordie.ms.client.character.challenger.ChallengerMissions;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.events.BurningExpress;
import net.swordie.ms.client.character.events.ShinePass;
import net.swordie.ms.client.character.challenger.EmergencyEscape;
import net.swordie.ms.client.character.challenger.ChallengerLeap;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.ContentsGuideRewards;
import net.swordie.ms.client.character.HeroicMonsterCollection;
import net.swordie.ms.client.character.HeroicPassives;
import net.swordie.ms.client.character.QuanahStorySkip;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.client.character.TitleActivation;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.challenger.NewRecruitMissions;
import net.swordie.ms.client.character.familiar.FamiliarPolicy;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.character.JobAdvanceGearModule;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.Server;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.CharacterSwitch;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.BossUiEntry;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.DeathPenaltyModule;
import net.swordie.ms.client.character.HyperTPRock;
import net.swordie.ms.client.character.StorySkipModule;
import net.swordie.ms.client.character.modules.LinkSkillsModule;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.ToggleSkillMemory;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.TownPortal;
import net.swordie.ms.client.friend.result.FriendResult;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.client.surprisemission.SurpriseMissionModule;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldEntryStates;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.eventlist.RewardDisplaySender;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.life.ShopModule;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.NpcData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.TransferInfo;
import net.swordie.ms.enums.FieldOption;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.enums.AccountType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import net.swordie.ms.world.mesomarket.MesoMarket;
import net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon;
import net.swordie.ms.world.shop.cashshop.CashShop;
import net.swordie.ms.world.shop.cashshop.StyleBoxRates;
import net.swordie.ms.world.shop.cashshop.HeroicCatalog;
import net.swordie.ms.world.shop.cashshop.StyleCouponTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import net.swordie.ms.client.character.SkillSequences;
import net.swordie.ms.client.friend.FriendshipRingService;
import net.swordie.ms.client.character.ultima.UltimaEvent;

import static net.swordie.ms.enums.ChatType.Notice2;
import net.swordie.ms.client.character.InventorySlotFix;
import net.swordie.ms.client.character.home.Home;
import net.swordie.ms.loaders.FieldData;

public class MigrationHandler {

    private static final Logger log = LogManager.getLogger();

    private static final Lock transferLock = new ReentrantLock();
    private static final long STATE_WAIT_TIMEOUT = 120000; // 2 minutes
    private static final String TOWN_PORTAL_SCRIPT = "pt_regionMove";
    /** The scroll fever state GMS sends at login. */
    private static final int LOGIN_SCROLL_FEVER_STATE = 5;
    private static final int TOWN_PORTAL_NPC = 9010113;

    @Handler(op = InHeader.MIGRATE_IN)
    public static void handleMigrateIn(Client c, InPacket inPacket) {
        try {
            migrateIn(c, inPacket);
        } finally {
            c.finishLoginSequence();
        }
    }

    /** What MIGRATE_IN carries after the machine id today: 1 1 4 4 4 4, the 32-byte machine vector, 1 1 1, B8. */
    private static final int MIGRATE_TAIL_BYTES = 66;
    private static final int ANNOUNCEMENT_BYTES = 2 * Integer.BYTES;
    /** "SPDS" as little-endian bytes 53 44 50 53. */
    private static final int ANNOUNCEMENT_MAGIC = 0x53504453;

    /**
     * The display format a hook announced by appending the magic and its format to MIGRATE_IN, read from the bytes
     * after the machine id without consuming them: the packet's last 8 bytes, when it has at least that many beyond
     * today's tail. A shorter packet, or another magic, is format 0.
     */
    static int announcedDisplayFormat(InPacket afterMachineId) {
        int unread = afterMachineId.getUnreadAmount();
        if (unread < MIGRATE_TAIL_BYTES + ANNOUNCEMENT_BYTES) {
            return RewardDisplayPacket.NO_FORMAT;
        }
        if (afterMachineId.peekInt(unread - ANNOUNCEMENT_BYTES) != ANNOUNCEMENT_MAGIC) {
            return RewardDisplayPacket.NO_FORMAT;
        }
        return afterMachineId.peekInt(unread - Integer.BYTES);
    }

    private static void migrateIn(Client c, InPacket inPacket) {
        int worldId = inPacket.decodeInt();
        inPacket.decodeInt(); // user id
        int charId = inPacket.decodeInt();
        byte[] machineID = inPacket.decodeArr(16);
        int displayFormat = announcedDisplayFormat(inPacket);
        // the rest (66 bytes in v265 and v271 alike: 1 1 4 4 4 4, the 32-byte machine vector, 1 1 1, B8) is not read

        if (testGateStops(c, worldId, charId, machineID, inPacket)) {
            return;
        }
        Transfer transfer = acceptTransfer(c, worldId, charId, machineID);
        if (transfer == null) {
            return;
        }
        int channelId = transfer.channelId();
        Client oldClient = transfer.oldClient();
        User user = transfer.user();

        // RP, Tour and Artifact hydration can emit quest/stat projections before the character is attached.
        // Send them only after SET_FIELD, when the channel cipher and client CharacterData are ready.
        c.beginLoginSequence();
        c.write(Login.sendServerValues());
        c.write(Login.sendServerEnvironment());
        c.setMachineID(machineID);
        c.setDisplayFormat(displayFormat);
        c.setOldChannel(oldClient.getOldChannel());
        c.setUser(user);
        Account acc = oldClient.getAccount();
        c.setAccount(acc);
        c.setChannel(channelId);
        c.setWorldId((byte) worldId);
        c.setChannelInstance(Server.getInstance().getWorldById(worldId).getChannelById(channelId));
        Char chr = oldClient.getChr();
        if (chr == null || chr.getId() != charId) {
            chr = acc.getCharById(charId);
        }
        chr.setChangingChannel(false);
        user.setCurrentChr(chr);
        user.setCurrentAcc(acc);
        chr.setAccount(acc);
        chr.setUser(user);
        chr.setClient(c);
        acc.setCurrentChr(chr);
        chr.initBeforeWarp();
        HeroicMonsterCollection.hydrate(chr);
        if(CharacterMutation.isQuarantined(chr)){c.close();return;}
        HeroicPassives.sync(chr);
        c.setChr(chr);
        c.getChannelInstance().addChar(chr);
        chr.setInstance(null);

        if (chr.isInCashShop()) {
            if (Server.OPCODE_ENCRYPTION) {
                c.sendOpcodeEncryption();
            }
            sendCashShopStage(c, chr);
            return;
        }

        Field field = chr.getOrCreateFieldByCurrentInstanceType(chr.getFieldID() <= 0 ? FieldConstants.HENESYS_FIELD_ID : chr.getFieldID());

        if (Server.OPCODE_ENCRYPTION) {
            c.sendOpcodeEncryption();
        }


        if (chr.getHP() <= 0) { // automatically revive when relogging
            chr.heal(chr.getMaxHP() / 2, false, true);
        }
        if (chr.getPartyID() != 0) {
            Party party = c.getWorld().getPartybyId(chr.getPartyID());
            if (party == null || !party.hasPartyMember(chr.getId())) {
                chr.setPartyID(0);
            } else {
                chr.setParty(party);
            }
        }

        // blessing has to be split up, as adding skills before SetField is send will crash the client
        chr.initBlessingSkillNames();
        // characters saved with the look of an older class get it matched to their job
        if (chr.getAvatarData().getAvatarLook() != null
                && chr.getAvatarData().getAvatarLook().getJob() != chr.getJob()) {
            chr.getAvatarData().getAvatarLook().setJob(chr.getJob());
        }
        chr.getAvatarData().labelLooks();
        // familiars collected before they came at their level cap catch up, before SET_FIELD shows them
        if (chr.getFamiliarCodexManager() != null) {
            for (var familiar : chr.getFamiliarCodexManager().getFamiliars()) {
                familiar.levelToCap();
            }
        }

        chr.write(ActorPacket.clockSync());
        chr.write(WvsContext.guildResult(GuildResult.battleSkillOpen(chr)));
        // GMS sends 01 on every channel entry before SET_FIELD; the client answers In 1966
        var enterFlag = new net.swordie.ms.connection.OutPacket(net.swordie.ms.handlers.header.OutHeader.CHANNEL_ENTER_FLAG);
        enterFlag.encodeByte(1);
        c.write(enterFlag);
        // release any direction lock before the field loads: sent after the warp it could land after the map's enter
        // script locked the UI (a new character's job story choice) and hard-lock the client
        chr.write(UserLocal.setInGameDirectionMode(false, false, false));
        GameSettingHandler.ensureOverallSettings(chr);
        TitleActivation.sendPreset(chr);
        FileTime createdTime = chr.getAvatarData().getCharacterStat().getCreatedTime();
        if (createdTime != null) {
            chr.write(WvsContext.characterCreateTime(createdTime));
        }
        InventorySlotFix.beforeEnter(chr); // two items in one slot
        // these records must be in the CharacterData that SET_FIELD carries: the Cash Shop's CheckQuest and the
        // Beyond window's step checks read the quest list, and a record sent after SET_FIELD can be ignored
        SurpriseMissionModule.forfeitLeftoverMissions(chr);
        BurningModule.prepareBeyondWindow(chr);
        ChallengerPass.prepare(chr);
        BurningGifts.prepareBeyond(chr);
        BurningGifts.prepareHyper(chr);
        BurningGifts.reopenUnclaimedSupport(chr);
        HeroicGiftClaims.prepareOffer(chr);
        var homePortal = Home.loginPortal(chr, field);
        if (homePortal != null) {
            chr.warp(field, homePortal, true); // logged out in the Home: at the town square's house portal (GMS)
        } else {
            chr.warp(field, true);
        }
        sendAfterSetField(chr);
        sendLoginState(c, chr, acc);
    }

    private static final int LOG_CLOCK_WRAP_MS = 100000;

    /** A migrate in the server expected: the channel it goes to, the client it came from, its login. */
    record Transfer(int channelId, Client oldClient, User user) {
    }

    /** test.stopAtMigrateIn / test.fieldGate: logs what the migrate carried; true when it stops here. */
    private static boolean testGateStops(Client c, int worldId, int charId, byte[] machineID, InPacket inPacket) { // source-rules: ok the machine id is decoded, 16 opaque bytes
        boolean stop = ServerSettings.getBoolean("test.stopAtMigrateIn", false);
        if (stop || ServerSettings.getBoolean("test.fieldGate", false)) {
            var info = Server.getInstance().getTransferInfo(charId, worldId);
            Client old = info == null ? null : info.getClient();
            byte[] known = old == null ? null : old.getMachineID();
            log.info(String.format("[Test] MIGRATE_IN at %d: world %d, char %d, %d bytes after the machine id; "
                            + "transfer %s, machine id %s (login knew %s), ip %s.%s",
                    System.currentTimeMillis() % LOG_CLOCK_WRAP_MS, worldId, charId, inPacket.getUnreadAmount(),
                    info == null ? "missing" : "found",
                    old == null ? "-" : (old.hasCorrectMachineID(machineID) ? "matches" : "differs"),
                    known == null ? "nothing" : known.length + " bytes",
                    old == null ? "-" : (old.getIP().equals(c.getIP()) ? "matches" : "differs"),
                    stop ? " Stopping here (test.stopAtMigrateIn): no SET_FIELD." : ""));
            if (stop) {
                return true;
            }
            // v271 field test: from here on only the allowed Out packets go out and no In packet is handled
            c.setFieldTestGate(ServerSettings.getBoolean("test.fieldGate", false));
        }
        return false;
    }

    /**
     * Takes the transfer the login or channel change left for this character: null (the connection answered or closed)
     * when there is none, it timed out, the machine or address differ, or the login is banned.
     */
    static Transfer acceptTransfer(Client c, int worldId, int charId, byte[] machineID) { // source-rules: ok the machine id is decoded, 16 opaque bytes
        return acceptTransfer(c, worldId, charId, machineID, STATE_WAIT_TIMEOUT);
    }

    static Transfer acceptTransfer(Client c, int worldId, int charId, byte[] machineID, long waitMillis) { // source-rules: ok the machine id is decoded, 16 opaque bytes
        synchronized (transferLock) {
            var info = Server.getInstance().getTransferInfo(charId, worldId);
            if (info == null) {
                // someone connecting without us expecting them to
                log.error(String.format("[CharId: %d] Logged in without having a transfer.", charId));
                c.close();
                return null;
            }
            if (!awaitOldConnectionGone(info, charId, waitMillis)) {
                c.close();
                return null;
            }

            int channelId = info.getNewChannel().getChannelId();
            Client oldClient = info.getClient();
            if (!oldClient.hasCorrectMachineID(machineID) || !oldClient.getIP().equals(c.getIP())) {
                log.error(String.format("[CharId: %d] Logged in without having the correct ip or hwid.", charId));
                c.write(WvsContext.returnToTitle());
                return null;
            }
            User user = oldClient.getUser();

            if (user.getBanExpireDate() != null && !user.getBanExpireDate().isExpired())
            {
                log.error(String.format("[CharId: %d] Logged in while being banned.", charId));
                c.write(WvsContext.returnToTitle());
                c.close();
                return null;
            }

            // Only remove transfer after we added the user, so there's no 'gap'
            Server.getInstance().addUser(user);
            user.setInGame(true);
            Server.getInstance().getWorldById(worldId).getChannelById(channelId).removeClientFromTransfer(charId);
            info.setState(TransferInfo.State.Complete);
            return new Transfer(channelId, oldClient, user);
        }
    }

    /**
     * Waits until the connection the transfer came from has closed (its close sets Removed after it let go of the
     * character), for waitMillis in all. A wake without that change, which Object.wait allows, waits on for the rest.
     */
    private static boolean awaitOldConnectionGone(TransferInfo info, int charId, long waitMillis) {
        var state = info.getState();
        long start = System.nanoTime();
        long deadline = start + TimeUnit.MILLISECONDS.toNanos(waitMillis);
        synchronized (state) {
            while (state.getState() != TransferInfo.State.Removed) {
                long left = deadline - System.nanoTime();
                if (left <= 0) {
                    log.error(String.format("[CharId: %d] Timed out while waiting for state change (%d ms, state %s).",
                            charId, waitMillis, state.getState()));
                    return false;
                }
                try {
                    state.wait(Math.max(1, TimeUnit.NANOSECONDS.toMillis(left)));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.error(String.format("[CharId: %d] Interrupted while waiting for state change (state %s).",
                            charId, state.getState()));
                    return false;
                }
            }
        }
        long waited = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        if (waited > 0) {
            log.info(String.format("[CharId: %d] Migrate in waited %d ms for the old connection to close.", charId,
                    waited));
        }
        return true;
    }

    /** What a login sends after SET_FIELD: the client's settings, records and lists, then the character's login. */
    private static void sendLoginState(Client c, Char chr, Account acc) {
        if (chr.getSurpriseMission() != null) {
            SurpriseMissionModule.showSurpriseMissionToClient(chr, chr.getSurpriseMission());
        }

        if (chr.getUser() != null) {
            synchronized (chr.getUser()) { // the login's save lock: no save meets a half replayed gain
                TeraBlinkRun.replayUnpublished(chr);
                ItemBurningPlus.restoreAtLogin(chr);
                HyperBlink.rewardUnsettled(chr);
            }
        }
        chr.setOnline(true); // v195+: respect 'invisible login' setting

        // the server values (v232's UI_PERMISSIONS) now go out with the channel hello
        chr.initBlessingSkills();
        chr.initNobleMind(); // Cygnus Knights: Noble Mind at 0/6 for "The Mind of a Knight"
        // the client keeps 5 event name tags (King of Crowns titles) that start at 0, the first title of each group (the
        // tag array is made with 5 zeroes; the EVENT_NAME_TAG handler reads 5 x (string, signed byte)); this packet's -1s
        // clear them.
        c.write(WvsContext.updateEventNameTag(new int[]{}));
        if (chr.getGuild() != null) {
            chr.setGuild(chr.getClient().getWorld().getGuildByID(chr.getGuild().getId()));
        }

        // v265 carries the quick slots in this packet too
        c.write(FuncKeyMappedMan.funcKeyMappedManInit(chr));
        chr.write(WvsContext.skillSequenceSkills(SkillSequences.load(chr)));
        chr.write(WvsContext.dragonBallUpdate());
        chr.write(WvsContext.scrollUpgradeFeverTime(LOGIN_SCROLL_FEVER_STATE));
        ContentsGuideRewards.send(chr);
        sendFieldRecords(chr);
        for (LoginContextPackets.Slot slot : LoginContextPackets.channelSlots()) {
            LoginContextPackets.write(chr, slot);
        }
        // as GMS, at each login: the client otherwise keeps the event list of the character it showed before
        if (HeroicRules.type(chr).isHeroic()) {
            chr.write(EventListPacket.invalidate());
        }
        WinterCountdown.onEnter(chr);
        try {
            RewardDisplaySender.onEnter(chr);
        } catch (RuntimeException e) {
            log.error("The reward display of " + chr.getName() + " couldn't be sent; they see the new rewards at their "
                    + "next channel entry", e);
        }
        chr.initPetPotions();
        if (chr.getFamiliarCodexManager() != null) {
            chr.getQuestManager().withRecordsHeld(chr.getFamiliarCodexManager()::initQuestsForSlots);
            if(!FamiliarPolicy.officialLike(chr))
                chr.getFamiliarCodexManager().setSummonGauge(GameConstants.MAX_SUMMON_GAUGE);
            try {
                chr.getFamiliarCodexManager().onLogin();
            } catch (Exception e) {
                log.error("Familiar codex login update failed for " + chr.getName(), e);
            }
        }

        chr.setBulletIDForAttack(chr.calculateBulletIDForAttack());

        if (!chr.isInCashShop()) {
            c.write(WvsContext.friendResult(FriendResult.loadFriends(net.swordie.ms.handlers.social.FriendHandler.v271List(chr))));
            c.write(WvsContext.macroSysDataInit(chr.getMacros()));
            // damage skins travel in SET_FIELD in v265; the reference server sends no save result at login
        }

        acc.getMonsterCollection().init(chr);
        chr.loadIgnoredItems();
        chr.getOffenseManager().setChr(chr);
        chr.getJobHandler().giveHyperAfBuff();
        chr.doHackFixes();
        chr.getUnionRaid().updateTotalDamageDone(chr, true);
        c.requestResolution();

        if (HeroicRules.type(chr).isHeroic()
                && chr.getQuestManager().getQuestById(QuestConstants.POWER_CRYSTAL_QUEST) == null) {
            chr.getScriptManager().startQuestNoCheck(QuestConstants.POWER_CRYSTAL_QUEST);
        }
        ShopModule.sendPowerCrystalLimits(chr);
        EpicDungeon.sendRecords(chr);

        if (!chr.isInit()) {
            LinkSkillsModule.initLinkSkills(acc, chr);

            chr.login();
            Home.notifyFinishedShoppingOnLogin(chr);
            ToggleSkillMemory.onLogin(chr, SkillHandler::castToggleAtLogin);

            chr.setInit(true);
        }

        // after the login's own records: the client drops these on the first connection too, not only on channel entries
        NewRecruitMissions.sync(chr);
        LuxeSauna.sync(chr); // 600190/600191/102109/102967 for the Luxe Sauna windows
        ChallengerPass.sync(chr);
        BurningExpress.sync(chr);
        ShinePass.sync(chr);
        ItemBurningPlus.sync(chr);
        UltimaEvent.sync(chr); // Operation Ultima windows and records
        BurningGifts.syncBeyond(chr);
        FriendshipRingService.onEnter(chr);
    }

    /**
     * How far (in pixels) the server's last known position of a character may be from a portal it enters. Generous,
     * since the position is only as recent as the last movement packet.
     */
    private static final int PORTAL_MAX_DISTANCE = 800;
    /** Map.wz info/lvLimit: the map beyond needs this level. */
    static final String AREA_LEVEL_LIMIT = "You must be at least level %d to enter that area.";

    /** Story fights where dying is a retry inside the story, not an exit (the map's return map isn't in the instance). */
    private static final java.util.Set<Integer> STORY_RETRY_MAPS = java.util.Set.of(927000020);

    /**
     * Where a character who died in a story instance with no exit revives inside it: the map's return map, when the
     * map itself has no forced return, the return map is another map, and it belongs to the instance (or the map is a
     * known story fight). Null: the usual death handling (leave the instance).
     */
    private static Field storyRetryField(Char chr, net.swordie.ms.loaders.containerclasses.FieldInfo fieldInfo) {
        var inst = chr.getInstance();
        int ret = fieldInfo.getReturnMap();
        if (inst == null || inst.getForcedReturn() < GameConstants.NO_MAP_ID || fieldInfo.getForcedReturn() < GameConstants.NO_MAP_ID
                || ret <= 0 || ret >= GameConstants.NO_MAP_ID || ret == chr.getFieldID()
                || !(inst.getFields().containsKey(ret) || STORY_RETRY_MAPS.contains(chr.getFieldID()))) {
            return null;
        }
        return chr.getOrCreateFieldByCurrentInstanceType(ret);
    }


    /** What GMS sends right after SET_FIELD at login (272): the clock, the taming mob record. */
    private static void sendAfterSetField(Char chr) {
        chr.write(LoginPackets.authMessage());
        chr.write(LoginPackets.hourChanged(ResetClock.now())); // the client's clock zone
        chr.write(LoginPackets.questClear());
        chr.write(LoginPackets.tamingMobInfo(chr));
        // a channel change must pay any level mission the level-up hook missed, without a relog
        ChallengerMissions.catchUp(chr);
        // Classes whose job advancements upgrade the worn secondary (Kaiser, Angelic Buster, Xenon, Demon, Mihile);
        // swaps through packets, so after SET_FIELD
        JobAdvanceGearModule.repairSecondary(chr);
        if (JobConstants.isZero(chr.getJob())) {
            Zero.repairDualCombat(chr);
        }
    }

    /** GMS sends these with the field data at login; a character still to make its story choice also gets the mentoring record. */
    private static void sendFieldRecords(Char chr) {
        boolean choiceOpen = StorySkipModule.choiceOpen(chr);
        chr.write(LoginPackets.skillSequenceBuffs());
        chr.write(LoginPackets.claimServerAvailableTime());
        chr.write(LoginPackets.claimServerStatus());
        if (choiceOpen) {
            chr.write(LoginPackets.mentoring());
        }
        chr.write(LoginPackets.userCommonIdPair(chr));
        chr.write(LoginPackets.loginEventObjectOff());
        chr.write(WvsContext.statChangePoint(chr, chr.nextStatChangePoint()));
        if (chr.getGuild() == null) {
            chr.write(WvsContext.guildResult(GuildResult.contentToken("")));
        }
        chr.write(LoginPackets.fieldFlag(false));
        chr.write(LoginPackets.fieldTagVisibleInit());
        chr.write(LoginPackets.userLocalIntListOff());
        chr.write(LoginPackets.monsterDebuffMarkOff());
        chr.write(LoginPackets.userLocalIntListsOff());
        chr.write(LoginPackets.annualEventNone());
        chr.write(FieldPacket.momentAreaOffAll(false, List.of()));
        if (choiceOpen) {
            chr.write(FieldPacket.curNodeEventEnd(true));
        }
        chr.write(FieldPacket.setTemporarySkillSet(0, 0, false));
        chr.write(WvsContext.townPortal(chr.getTownPortal()));
        chr.write(LoginPackets.potionDiscountRate(0));
        chr.write(LoginPackets.isUniverse(false));
        chr.write(LoginPackets.buyEquipExt());
        if (choiceOpen) {
            chr.write(WvsContext.modComboResponse(0, false));
        }
        chr.write(UserPacket.immovableObjCreated(chr.getId(), List.of()));
        chr.write(FieldPacket.sessionValue("kill_count", "0"));
    }

    /** The client finished loading the map of a character-data SET_FIELD (empty body). */
    @Handler(op = InHeader.UNKNOWN_OPCODE_263_SINK)
    public static void handleClientFieldLoaded(Char chr, InPacket inPacket) {
        chr.onClientFieldLoaded();
    }

    /** The in-game World Leap button: GMS sends the client back to the title screen, where it logs in again. */
    @Handler(op = InHeader.WORLD_LEAP_IN_GAME_REQUEST)
    public static void handleWorldLeapRequest(Char chr, InPacket inPacket) {
        int targetWorld = inPacket.decodeInt();
        String refusal = ChallengerLeap.requestFromClient(chr, targetWorld);
        if (refusal != null) {
            chr.chatMessage(refusal);
            chr.dispose();
            return;
        }
        chr.write(WvsContext.returnToTitle());
    }

    @Handler(op = InHeader.USER_TRANSFER_FIELD_REQUEST)
    public static void handleUserTransferFieldRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (inPacket.getUnreadAmount() == 0) {
            returnFromCashShop(c, chr);
            return;
        }

        inPacket.decodeByte(); // v265: a byte before the field key
        byte fieldKey = inPacket.decodeByte();
        int targetField = inPacket.decodeInt();
        String portalName = inPacket.decodeString();

        var field = chr.getField();
        var fieldInfo = field.getInfo();
        if (portalName != null && !"".equals(portalName)) {
            usePortal(chr, field, fieldInfo, portalName);
        } else if (chr.getHP() <= 0) {
            revive(chr, inPacket, fieldInfo, targetField);
        } else if (chr.getTransferField() == targetField && chr.getTransferFieldReq() == chr.getField().getId()) {
            warpToTransferField(chr);
        }
    }

    private static void returnFromCashShop(Client c, Char chr) {
        chr.getAvatarData().getCharacterStat().setPosMap(chr.getPreviousFieldID());
        chr.setInCashShop(false);
        chr.setChangingChannel(true);
        c.getChannelInstance().addClientInTransfer(c.getChannelInstance(), c.getChannelInstance(), chr.getId(), c);
        c.write(ClientSocket.migrateCommand(true, (short) c.getChannelInstance().getPort()));
    }

    /** A portal the client touched: closed, shut by its instance, too far away, scripted, or a plain way on. */
    private static void usePortal(Char chr, Field field, FieldInfo fieldInfo, String portalName) {
        Portal portal = fieldInfo.getPortalByName(portalName);
        if (portal == null) {
            chr.chatMessage("This portal seems to lead to nowhere...");
            log.error(String.format("Could not find portal %s, fieldId %s", portalName, field.getId()));
            chr.dispose(); // the client waits for an answer to its request; without one the player is stuck
            return;
        }
        if (!portal.getEnabled()) {
            tellOnce(chr, "This way is closed right now.");
            chr.dispose();
            return;
        }
        // party quests: a stage's door stays shut until the stage is cleared (decided per instance)
        var portalInstance = chr.getInstance();
        if (portalInstance != null && portalInstance.getInstanceHelper() != null
                && !portalInstance.getInstanceHelper().canUsePortal(chr, field, portal)) {
            tellOnce(chr, "This way won't open yet.");
            chr.dispose();
            return;
        }
        Position chrPos = chr.getPosition();
        if (chrPos != null && chrPos.distanceTo(new Position(portal.getX(), portal.getY())) > PORTAL_MAX_DISTANCE) {
            // nowhere near the portal (the client sends this when it touches one): a packet-made field change
            chr.getOffenseManager().addOffense(String.format("Character %d used portal %s of field %d from %s (portal at %d, %d).",
                    chr.getId(), portalName, field.getId(), chrPos, portal.getX(), portal.getY()));
            chr.dispose();
            return;
        }
        if (portal.getScript() != null && !portal.getScript().equals("")) {
            if (PortalFallback.handle(chr, portal, portal.getScript())) {
                return; // its script is missing, but the data says where it leads
            }
            chr.getScriptManager().startScript(portal.getId(), portal.getScript(), ScriptType.Portal);
        } else {
            Field toField = chr.getOrCreateFieldByCurrentInstanceType(portal.getTargetMapId());
            if (toField == null) {
                // some maps keep portals to maps that aren't in the game data at all (Sleepywood 105040300,
                // Singapore 540000000, Kulan Field V 221040400, ...): nothing happens, but the player can move on
                tellOnce(chr, "This way doesn't lead anywhere.");
                chr.dispose();
                return;
            }
            int lvLimit = toField.getInfo().getLvLimit();
            if (!chr.canWarpTo(toField) && chr.getUser().getAccountType() == AccountType.Player) {
                chr.chatMessage(String.format(AREA_LEVEL_LIMIT, lvLimit));
                chr.dispose();
                return;
            }
            Portal toPortal = toField.getInfo().getPortalByName(portal.getTargetPortalName());
            if (toPortal == null) {
                toPortal = toField.getInfo().getPortalByName("sp");
            }
            // walking out of a solo story instance (a quest's or a tutorial's own copy of a map) into an ordinary
            // map: leave the instance, instead of wandering on through private copies of the world
            var soloInstance = chr.getInstance();
            int toForcedReturn = toField.getInfo().getForcedReturn();
            if (soloInstance != null && !soloInstance.isBossEncounter()
                    && InstanceHelperFactory.getHelperByInstance(soloInstance) == null
                    && soloInstance.getChars().size() <= 1
                    && (toForcedReturn == GameConstants.NO_MAP_ID || toForcedReturn == 0)) {
                soloInstance.removeChar(chr, portal.getTargetMapId(), toPortal != null ? toPortal.getId() : 0,
                        true, true);
                return;
            }
            chr.warp(toField, toPortal);
        }
    }

    /** The dead character's respawn request: in place, by a token or the fight gauge, an escape, or the return map. */
    private static void revive(Char chr, InPacket inPacket, FieldInfo fieldInfo, int targetField) {
        // Character is dead, respawn request
        inPacket.decodeByte(); // always 0
        byte tarfield = inPacket.decodeByte(); // ?
        byte reviveType = inPacket.decodeByte();
        int returnMap = fieldInfo.getReturnMap();

        // buff freezer logic
        var buffProtector = chr.getBuffProtectorItem();
        if (buffProtector != null) {
            chr.setBuffProtector(true);
            chr.consumeItem(buffProtector);
            chr.write(UserLocal.setBuffProtector(buffProtector.getItemId(), true));
        } else {
            chr.getDeathHold().reviveKeepingBuffs(chr);
        }

        boolean revivedInPlace = false;
        chr.setReviving(true);
        try {
            if (chr.getDeathCount() > 0) {
                chr.write(FieldPacket.teleport(chr.getPosition(), chr));
                if(FieldConstants.isAlwaysRespawnInReturnMap(chr.getFieldID())) {
                     chr.warp(chr.getOrCreateFieldByCurrentInstanceType(returnMap));
                } else {
                    revivedInPlace = true;
                }
            } else if (DeathPenaltyModule.useRespawnToken(chr, reviveType)) {
                chr.write(FieldPacket.teleport(chr.getPosition(), chr));
                revivedInPlace = true;
            } else if (chr.reviveByFightGauge()) {
                chr.write(FieldPacket.teleport(chr.getPosition(), chr)); // the gauge took the death: back up in place
            } else if (EmergencyEscape.escapes(chr)) {
                var inst = chr.getInstance();
                if (inst != null) {
                    inst.removeChar(chr, EmergencyEscape.ESCAPE_FIELD, 0, true, true);
                } else {
                    chr.warp(chr.getOrCreateFieldByCurrentInstanceType(EmergencyEscape.ESCAPE_FIELD));
                }
            } else if (storyRetryField(chr, fieldInfo) != null) {
                // a story instance with no way out (Demon Slayer's guard fight 927000020): leaving it sent the player
                // to Henesys, out of the story; they come back in its return map instead, as a retry
                chr.warp(storyRetryField(chr, fieldInfo));
            } else if (ShinePass.canReviveInPlace(chr)) {
                chr.write(FieldPacket.teleport(chr.getPosition(), chr));
                revivedInPlace = true;
            } else {
                var inst = chr.getInstance();
                if (inst != null) {
                    // out of the instance to the death map's forced return / return map, as GMS
                    inst.removeChar(chr, inst.exitFor(fieldInfo), 0, true, true);
                } else if (chr.getTransferField() == targetField && chr.getTransferFieldReq() == chr.getField().getId()) {
                    warpToTransferField(chr); // the scene's next map; nothing else raises HP there, the heal below does
                } else {
                    returnMap = fieldInfo.getForcedReturn();
                    if (returnMap >= GameConstants.NO_MAP_ID) {
                        returnMap = fieldInfo.getReturnMap();
                    }
                    Field targetFieldInstance = chr.getOrCreateFieldByCurrentInstanceType(returnMap);
                    chr.warp(targetFieldInstance != null ? targetFieldInstance : chr.getField());
                }
            }
            chr.heal(chr.getMaxHP(), false, true);
        } finally {
            chr.setReviving(false);
        }
        chr.setBuffProtector(false);
        if (revivedInPlace) {
            // GMS: a moment without damage after getting back up in the boss map
            Option protect = new Option(1, 0, GameConstants.REVIVE_IN_PLACE_INVINCIBLE_MS);
            protect.setInMillis(true);
            chr.getTemporaryStatManager().putCharacterStatValue(CharacterTemporaryStat.IndieNotDamaged, protect, true);
            chr.getTemporaryStatManager().sendSetStatPacket();
        }
        if (chr.getJobHandler() != null) {
            chr.getJobHandler().handleRevive();
        }
    }

    /** The field a script set this character to move on to (the request names it), once. */
    private static void warpToTransferField(Char chr) {
        Field toField = chr.getOrCreateFieldByCurrentInstanceType(chr.getTransferField());
        if (toField != null && chr.getTransferField() > 0) {
            chr.warp(toField);
        }
        chr.setTransferField(0);
    }

    /** The field's return map, for the To Town key and the Continental Return Scroll; null where there is none. */
    public static Field returnTown(Char chr) {
        Field field = chr.getField();
        int to = field == null ? 0 : field.getInfo().getReturnMap();
        if (to <= 0 || to == GameConstants.NO_MAP_ID || to == chr.getFieldID() || !field.isChannelField()) {
            return null;
        }
        return chr.getOrCreateFieldByCurrentInstanceType(to);
    }

    @Handler(op = InHeader.USER_RETURN_TO_TOWN_REQUEST)
    public static void handleUserReturnToTownRequest(Char chr, InPacket inPacket) {
        Field town = returnTown(chr);
        if (town == null) {
            chr.chatMessage("You can't move to town from here.");
            chr.dispose();
            return;
        }
        chr.warp(town, town.getInfo().getDefaultPortal());
    }

    @Handler(op = InHeader.USER_PORTAL_SCRIPT_REQUEST)
    public static void handleUserPortalScriptRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        byte portalID = inPacket.decodeByte();
        String portalName = inPacket.decodeString();
        Portal portal = chr.getField().getInfo().getPortalByName(portalName);
        if (portal == null) {
            // a Home is drawn from its Construction template's map, whose portals the client then uses
            int image = Home.mapImageFor(chr, chr.getField());
            var info = image == 0 ? null : FieldData.getFieldInfoById(image);
            portal = info == null ? null : info.getPortalByName(portalName);
            // Expanded Colonial homes repeat these touch requests while crossing the zone. Until a GMS
            // GMS run establishes the response, leave movement to the client and skip the missing script.
            if (portal != null && ("myHome_3rdMove00".equals(portal.getScript())
                    || "myHome_3rdMove01".equals(portal.getScript()))
                    && !ScriptManagerImpl.scriptFileExists("portal", portal.getScript())) {
                return;
            }
        }
        String script = portalName;
        if (portal != null) {
            portalID = (byte) portal.getId();
            script = "".equals(portal.getScript()) ? portalName : portal.getScript();
            if (BossUiEntry.isExit(chr.getFieldID(), script) && BossUiEntry.leave(chr)) {
                return;
            }
            if (PortalFallback.handle(chr, portal, script)) {
                return; // its script is missing, but the data says where it leads
            }
            chr.getScriptManager().startScript(portalID, script, ScriptType.Portal);
        } else {
            chr.chatMessage("Could not find that portal.");
        }
    }

    /**
     * A type 16 portal (an area, such as Limbo's pit) touched: its script answers. The client sends no other area
     * request until EXCL_REQUEST_2, which goes out once whatever happens: when the script ends (or earlier, from the
     * script, in GMS's order), or at once if the script doesn't start.
     */
    @Handler(op = InHeader.USER_PORTAL_AREA_REQUEST)
    public static void handleUserPortalAreaRequest(Char chr, InPacket inPacket) {
        chr.awaitPortalAreaUnlock();
        boolean started = false;
        try {
            inPacket.decodeByte();
            String portalName = inPacket.decodeString();
            Field field = chr.getField();
            Portal portal = field == null || field.getInfo() == null ? null : field.getInfo().getPortalByName(portalName);
            if (portal == null) {
                log.warn("Area portal {} not found in field {} (char {})", portalName, chr.getFieldID(), chr.getId());
                return;
            }
            String script = portal.getScript() == null || portal.getScript().isEmpty() ? portalName : portal.getScript();
            started = chr.getScriptManager().startScript(portal.getId(), 0, script, ScriptType.Portal, null);
        } finally {
            if (!started) {
                chr.unlockPortalArea();
            }
        }
    }

    @Handler(op = InHeader.USER_PORTAL_TELEPORT_REQUEST)
    public static void handleUserPortalTeleportRequest(Char chr, InPacket inPacket) {
        byte portalID = inPacket.decodeByte();
        String portalName = inPacket.decodeString();
        Portal portal = null;
        Field field = chr.getField();
        if (field != null && field.getInfo() != null) {
            portal = chr.getField().getInfo().getPortalByName(portalName);
        }

        Events.onPortalTeleportRequest(chr, portal);
    }

    @Handler(op = InHeader.USER_TRANSFER_CHANNEL_REQUEST)
    public static void handleUserTransferChannelRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        byte channelId = (byte) (inPacket.decodeByte() + 1);

        //If player not in any channel
        if(!Server.getInstance().isUserLoggedIn(c.getUser())){
            c.close();
        }

        if (c.getWorld().getChannelById(channelId) == null) {
            chr.chatMessage("Could not find that world.");
            chr.write(FieldPacket.transferChannelReqIgnored(FieldPacket.TRANSFER_IGNORED_CHANNEL));
            return;
        }
        Field field = chr.getField();
        if (net.swordie.ms.constants.FieldConstants.teleportWouldBreak(chr, field)
                || channelId < 1 || channelId > c.getWorld().getChannels().size()) {
            chr.write(FieldPacket.transferChannelReqIgnored(FieldPacket.TRANSFER_IGNORED_CHANNEL));
            chr.dispose();
            return;
        }

        chr.changeChannel(channelId);
    }

    @Handler(op = InHeader.USER_MIGRATE_TO_CASH_SHOP_REQUEST)
    public static void handleUserMigrateToCashShopRequest(Client c, InPacket inPacket) {
        migrateToCashShop(c, c.getChr());
    }

    /** Moves the client to its Cash Shop connection; used by the pass's Purchase buttons. */
    public static void migrateToCashShop(Char chr) {
        migrateToCashShop(chr.getClient(), chr);
    }

    private static void migrateToCashShop(Client c, Char chr) {
        if (c == null || chr == null) {
            return;
        }
        Field field = chr.getField();

        if (!net.swordie.ms.ServerSettings.getBoolean("test.cashShop", true)) {
            // the client's own refusal notice names the wrong reason
            chr.chatMessage("The Cash Shop is turned off on this server.");
            chr.dispose();
            return;
        }
        // the map's MigrateLimit, and places a return to the same map id can't restore (instances); GMS refuses every
        // Quanah World request with reason 2, also in its towns (fieldLimit 0)
        if (QuanahStorySkip.isQuanahWorld(chr)
                || field == null || field.getInfo() == null || !field.isChannelField() || chr.getInstance() != null
                || (field.getInfo().getFieldLimit() & FieldOption.MigrateLimit.getVal()) != 0) {
            chr.write(FieldPacket.transferChannelReqIgnored(FieldPacket.TRANSFER_IGNORED_CASH_SHOP));
            chr.dispose();
            return;
        }

        chr.getOffenseManager().punishLieDetectorEvasion(false);
        chr.setPreviousFieldID(chr.getFieldID());
        Events.onWarp(chr, field, null);
        chr.getField().removeChar(chr);
        chr.getAvatarData().getCharacterStat().setPosMap(-1);
        FieldEntryStates.sendBeforeSetField(chr);

        if (chr.getParty() != null) {
            Party party = chr.getParty();
            PartyMember pm = party.getPartyMemberByID(chr.getId());
            pm.updateInfoByChar(chr);
            party.broadcastMigration();
        }

        chr.setInCashShop(true);
        RewardPointWallet.redeem(chr);
        if (!ServerSettings.getBoolean(CASH_SHOP_RECONNECT_SETTING, true)) {
            sendCashShopStage(c, chr);
            return;
        }
        sendCashShopPreview(c);
        chr.setChangingChannel(true);
        c.getChannelInstance().addClientInTransfer(c.getChannelInstance(), c.getChannelInstance(), chr.getId(), c);
        c.write(ClientSocket.migrateCommand(true, (short) c.getChannelInstance().getPort(),
                ClientSocket.MigrateTarget.CashShop));
    }

    /** GMS moves the client to its own connection for the Cash Shop; off keeps the shop on the field's connection. */
    private static final String CASH_SHOP_RECONNECT_SETTING = "cashShop.reconnect";

    private static void sendCashShopStage(Client c, Char chr) {
        CashShop cs = Server.getInstance().getCashShop();
        c.write(Stage.setCashShop(chr, cs, HeroicCatalog.hiddenOffers(chr)));
        c.write(LoginPackets.authMessage());
        c.write(CCashShop.entryPeriod());
        c.write(CCashShop.styleCouponTable(FileTime.fromEpochMillis(StyleCouponTable.loadedAt())));
        c.write(CCashShop.loadLockerDone(chr.getAccount()));
        c.write(CCashShop.unk6());
        c.write(CCashShop.wishList(CCashShop.WISH_LOAD_DONE,
                net.swordie.ms.handlers.CashShopHandler.wishList(chr)));
        c.write(CCashShop.popupNotices());
        c.write(CCashShop.queryCashResult(chr));
        if (!ServerSettings.getBoolean(CASH_SHOP_RECONNECT_SETTING, true)) {
            sendCashShopPreview(c);
        }
    }

    private static void sendCashShopPreview(Client c) {
        var map = new HashMap<Integer, Collection<Integer>>();
        map.put(ItemConstants.SURPRISE_STYLE_BOX, SSBConstants.getCurrentSsbItemIds());
        map.putAll(StyleBoxRates.previews());
        c.write(WvsContext.cashShopPreviewInfo(map));
    }

    @Handler(op = InHeader.USER_MAP_TRANSFER_REQUEST)
    public static void handleUserMapTransferRequest(Char chr, InPacket inPacket) {
        byte mtType = inPacket.decodeByte();
        byte itemType = inPacket.decodeByte();

        MapTransferType mapTransferType = MapTransferType.getByVal(mtType);
        switch (mapTransferType) {
            case DeleteListRecv: //Delete request that's received
                int targetFieldID = inPacket.decodeInt();
                HyperTPRock.removeFieldId(chr, targetFieldID);
                chr.write(WvsContext.mapTransferResult(MapTransferType.DeleteListSend, itemType, chr.getHyperRockFields()));
                break;

            case RegisterListRecv: //Register request that's received
                targetFieldID = chr.getFieldID();
                Field field = chr.getField();
                if (field == null || net.swordie.ms.constants.FieldConstants.teleportWouldBreak(chr, field)) {
                    chr.chatMessage("You may not warp to that map.");
                    chr.dispose();
                    return;
                }
                HyperTPRock.addFieldId(chr, targetFieldID);
                chr.write(WvsContext.mapTransferResult(MapTransferType.RegisterListSend, itemType, chr.getHyperRockFields()));
                break;

        }
    }

    @Handler(op = InHeader.USER_FIELD_TRANSFER_REQUEST)
    public static void handleUserFieldTransferRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        if (net.swordie.ms.constants.FieldConstants.teleportWouldBreak(chr, field)) {
            chr.chatMessage("You may not warp to that map.");
            chr.dispose();
            return;
        }
        int fieldID = inPacket.decodeInt();
        if (fieldID == 7860) {
            chr.warp(GameConstants.ARDENTMILL);
        } else if (fieldID == net.swordie.ms.client.guild.GuildBaseReturn.TRANSFER_KEY) {
            if (chr.getFieldID() == GameConstants.GUILD_BASE) {
                net.swordie.ms.client.guild.GuildBaseReturn.leave(chr); // the same button from inside: back out
            } else {
                net.swordie.ms.client.guild.GuildBaseReturn.enter(chr);
            }
        }
    }

    @Handler(op = InHeader.USER_TOWN_PORTAL_MOVE_REQUEST)
    public static void handleUserTownPortalMoveRequest(Char chr, InPacket inPacket) {
        int fieldID = inPacket.decodeInt();
        Field from = chr.getField();
        if (!hasTownPortal(from) || !EtcData.getRegionMoveFields().contains(fieldID)) {
            log.warn("Town Portal move to {} refused for character {} on map {}: no Town Portal there or not a listed town",
                    fieldID, chr.getId(), chr.getFieldID());
            chr.dispose();
            return;
        }
        if (chr.getHP() <= 0 || fieldID == chr.getFieldID() || FieldConstants.teleportWouldBreak(chr, from)) {
            chr.dispose();
            return;
        }
        Field to = chr.getClient().getChannelInstance().getField(fieldID);
        if (to == null) {
            chr.dispose();
            return;
        }
        chr.warp(to);
    }

    /** The Town Portal window opens from a pt_regionMove portal or the Town Portal NPC. */
    private static boolean hasTownPortal(Field field) {
        return field != null && (field.getLifeByTemplateId(TOWN_PORTAL_NPC) instanceof Npc
                || field.getInfo().getPortals().stream().anyMatch(p -> TOWN_PORTAL_SCRIPT.equals(p.getScript())));
    }

    /** A Quick Move entry clicked in the town list: one int, the entry's code (272 0x144f216f0 sends nothing else). */
    @Handler(op = InHeader.USER_QUICK_MOVE_SCRIPT)
    public static void handleUserQuickMoveScript(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() != Integer.BYTES) {
            chr.dispose();
            return;
        }
        int code = inPacket.decodeInt();
        QuickMoveInfo qmi = GameConstants.getQuickMoveInfos().stream()
                .filter(info -> info.getV265Code() == code).findFirst().orElse(null);
        if (qmi == null) {
            chr.dispose();
            return;
        }
        useQuickMove(chr, qmi);
    }

    @Handler(op = InHeader.MAKE_ENTER_FIELD_PACKET_FOR_QUICK_MOVE)
    public static void handleMakeEnterFieldPacketForQuickMove(Char chr, InPacket inPacket) {
        int templateID = inPacket.decodeInt();
        if (chr == null) {
            return;
        }
        useQuickMove(chr, templateID);
    }

    /** Runs the quick move entry of this NPC (the map's quick move buttons). */
    public static void useQuickMove(Char chr, int templateID) {
        QuickMoveInfo qmi = GameConstants.getQuickMoveInfos().stream().filter(info -> info.getTemplateID() == templateID).findFirst().orElse(null);
        if (qmi == null) {
            chr.dispose();
            chr.getOffenseManager().addOffense(String.format("Attempted to use non-existing quick move NPC (%d).", templateID));
            return;
        }
        useQuickMove(chr, qmi);
    }

    /** Quick Move's Meso Market entry (Miss Richfield) */
    private static final int MESO_MARKET_QUICK_MOVE_NPC = 9062008;

    /**
     * Runs a quick move entry: only one the current map offers (the list sent on entering it), then its level and
     * quest gates as GMS, then its NPC's script.
     */
    public static void useQuickMove(Char chr, QuickMoveInfo qmi) {
        Field field = chr.getField();
        int templateID = qmi.getTemplateID();
        if (!offeredHere(chr, field, qmi)) {
            log.warn("{} asked for quick move {} (NPC {}) in field {}, which doesn't offer it", chr.getName(),
                    qmi.getV265Code(), templateID, field == null ? -1 : field.getId());
            chr.dispose();
            return;
        }
        if (chr.getLevel() < qmi.getLevelMin()
                || (qmi.getQuestReq() > 0 && !chr.getQuestManager().hasQuestCompleted(qmi.getQuestReq()))) {
            chr.dispose();
            return;
        }
        if (templateID == MESO_MARKET_QUICK_MOVE_NPC) {
            // GMS opens the Meso Market window itself, as talking to Miss Richfield does
            MesoMarket.open(chr);
            return;
        }
        if (templateID == GameConstants.MENU_QUICK_MOVE_NPC) {
            net.swordie.ms.client.character.MenuModule.openMenu(chr); // the "Menu" entry opens @menu
            chr.dispose();
            return;
        }
        String script = qmi.getRunScript();
        if (script == null || script.isEmpty()) {
            Npc npc = NpcData.getNpcDeepCopyById(templateID);
            script = npc == null || npc.getScripts().isEmpty() ? String.valueOf(templateID) : npc.getScripts().get(0);
        }
        int runNpc = qmi.getRunNpc();
        chr.getScriptManager().startScript(runNpc, runNpc, script, ScriptType.Npc);
    }

    private static boolean offeredHere(Char chr, Field field, QuickMoveInfo qmi) {
        return field != null && Char.quickMovesFor(chr.getFieldID(), field.isChannelField(), chr.getInstance() != null)
                .stream().anyMatch(offered -> offered.getV265Code() == qmi.getV265Code());
    }

    @Handler(op = InHeader.ENTER_TOWN_PORTAL_REQUEST)
    public static void handleEnterTownPortalRequest(Char chr, InPacket inPacket) {
        int chrId = inPacket.decodeInt(); // Char id
        boolean town = inPacket.decodeByte() != 0;

        Field field = chr.getField();
        TownPortal townPortal = field.getTownPortalByChrId(chrId);
        if (townPortal != null) {       // TODO Using teleports, as grabbing the TownPortalPoint portal id is not working
            if (town) {
                // townField -> fieldField
                Field fieldField = townPortal.getChannel().getField(townPortal.getFieldFieldId());

                chr.warp(fieldField); // Back to the original Door
                chr.write(FieldPacket.teleport(townPortal.getFieldPosition(), chr)); // Teleports player to the position of the TownPortal
            } else {
                // fieldField -> townField
                Field returnField = townPortal.getChannel().getField(townPortal.getTownFieldId()); // Initialise the Town Map,

                chr.warp(returnField); // warp Char
                chr.write(FieldPacket.teleport(townPortal.getTownPosition(), chr));
                if (returnField.getTownPortalByChrId(chrId) == null) { // So that every re-enter into the TownField doesn't spawn another TownPortal
                    returnField.broadcastPacket(WvsContext.townPortal(townPortal)); // create the TownPortal
                    returnField.addTownPortal(townPortal);
                }
            }
        } else {
            chr.dispose();
            log.warn("Character {" + chrId + "} tried entering a Town Portal in field {" + field.getId() + "} which does not exist."); // Potential Hacking Log
        }
    }

    @Handler(op = InHeader.USER_MIGRATE_AUCTION_REQUEST)
    public static void handleUserMigrateAuctionRequest(Char chr, InPacket inPacket) {
        if (!HeroicRules.allowsPlayerExchange(HeroicRules.type(chr))) {
            chr.chatMessage("Player exchange is unavailable in Heroic worlds.");
            chr.dispose();
            return;
        }
        if (chr.getField().getInfo().isTown()) {
            chr.sendToAuctionHouse();
        } else {
            chr.getOffenseManager().addOffense("Tried to go to the auction house without being in a town.");
            chr.dispose();
        }
    }

    @Handler(op = InHeader.DIMENSIONAL_MIRROR_WARP_REQUEST)
    public static void handleDimensionalMirrorWarpRequest(Char chr, InPacket inpacket) {
        int tick = inpacket.decodeInt();
        int slot = inpacket.decodeInt();
        DimensionalMirrorType dmt = DimensionalMirrorType.getBySlot(slot); // the card slot
        if (dmt == null && slot >= 0 && slot < DimensionalMirrorType.SLOTS.length) {
            // a card this server has no destination for (the Dimensional Battleground) says so instead of nothing
            chr.chatMessage(Notice2, "That destination isn't available.");
        }
        warpByDimensionalMirror(chr, dmt, true);
    }

    /** Warps to a Dimensional Mirror destination with the mirror's level and quest checks. */
    public static void warpByDimensionalMirror(Char chr, DimensionalMirrorType dmt, boolean townOnly) {
        if (dmt == null || chr.getHP() <= 0) {
            chr.dispose();
            return;
        }
        if (dmt.getReqLv() > chr.getLevel()) {
            chr.chatMessage(Notice2, "You haven't reached the required level yet.");
            chr.dispose();
            return;

        }
        if (dmt.getQuestID() != 0 && !chr.getQuestManager().hasQuestCompleted(dmt.getQuestID())) {
            chr.chatMessage(Notice2, "You haven't finished the required quest yet.");
            chr.dispose();
            return;
        }
        int toMap = dmt.getWarpTo();
        if (townOnly && !chr.getField().getInfo().isTown()) {
            chr.chatMessage("Can only warp from a town.");
            chr.dispose();
            return;
        }
        Field toField = dmt.isAvailable()
                ? chr.getClient().getChannelInstance().getField(toMap) : null;
        if (toField == null) {
            chr.chatMessage(Notice2, "That destination isn't available.");
            chr.dispose();
            return;
        }
        // like on live servers, leaving the destination (e.g. the party quest hub, the Dojo, Monster Park) takes the
        // character back to the town the mirror was used in
        if (chr.getScriptManager() != null) {
            chr.getScriptManager().setReturnField(chr.getFieldID());
        }
        chr.warp(toField);
    }

    @Handler(op = InHeader.AUCTION_LEAVE_REQUEST)
    public static void handleAuctionLeaveRequest(Char chr, InPacket inPacket) {
        if (!chr.isInAuctionHouse()) {
            return; // the exit button sends both 310 type 59 and 311
        }
        var c = chr.getClient();
        chr.getAvatarData().getCharacterStat().setPosMap(chr.getPreviousFieldID());
        chr.setInAuctionHouse(false);
        chr.setChangingChannel(true);
        chr.setLastAuctionCriteria(null);
        c.getChannelInstance().addClientInTransfer(c.getChannelInstance(), c.getChannelInstance(), chr.getId(), c);
        chr.write(ClientSocket.migrateCommand(true, (short) c.getChannelInstance().getPort()));
    }

    @Handler(op = InHeader.USER_TRANSFER_FREE_MARKET_REQUEST)
    public static void handleTransferFreeMarketRequest(Char chr, InPacket inPacket) {
        byte toChannelID = (byte) (inPacket.decodeByte() + 1);
        int fieldID = inPacket.decodeInt();
        if (chr.getWorld().getChannelById(toChannelID) != null && GameConstants.isFreeMarketField(fieldID)
                && GameConstants.isFreeMarketField(chr.getField().getId())) {
            Field toField = chr.getClient().getChannelInstance().getField(fieldID);
            if (toField == null) {
                chr.dispose();
                return;
            }
            int currentChannelID = chr.getClient().getChannel();
            if (currentChannelID != toChannelID) {
                chr.changeChannelAndWarp(toChannelID, fieldID);
            } else {
                chr.warp(toField);
            }
        }

        inPacket.decodeInt(); // tick
    }

    @Handler(op = InHeader.USER_CLIENT_RESOLUTION_RESULT)
    public static void handleUserClientResolutionResult(Client c, InPacket inPacket) {
        int resolutionTypeVal = inPacket.decodeShort();
        ResolutionType resolutionType = ResolutionType.getByVal(resolutionTypeVal);
        if (resolutionType != null) {
            c.setResolution(resolutionType);
        }
    }

    /**
     * Switch Characters asks with its target (int, "."): see CharacterSwitch. The menu's "Log out" / "Change
     * character" asks with int 0 and goes back to the title screen; closing the connection then saves and logs the
     * character out.
     */
    @Handler(op = InHeader.REQUEST_RELOGIN_COOKIE)
    public static void handleRequestReloginCookie(Client c, InPacket inPacket) {
        int targetId = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
        CharacterSwitch.handleCookieRequest(c, targetId);
    }

    @Handler(op = InHeader.USER_SWITCH_CHARACTER_REQUEST)
    public static void handleUserSwitchCharacterRequest(Client c, InPacket inPacket) {
        CharacterSwitch.handleRequest(c, inPacket);
    }

    private static final CharState.Key<Long> LAST_PORTAL_MESSAGE = CharState.key();

    /** A refused portal's reason, at most once every 3 seconds (the client asks again while the player holds up). */
    private static void tellOnce(Char chr, String message) {
        long now = System.currentTimeMillis();
        Long last = CharState.kept(chr.getId()).get(LAST_PORTAL_MESSAGE);
        if (last == null || now - last >= 3000) {
            CharState.kept(chr.getId()).put(LAST_PORTAL_MESSAGE, now);
            chr.chatMessage(message);
        }
    }
}
