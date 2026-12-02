package net.swordie.ms.client.character;

import net.swordie.ms.client.partyquests.towerofoz.OzTowerModule;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.events.BurningExpress;
import net.swordie.ms.client.character.events.ShinePass;
import net.swordie.ms.client.jobs.common.ContinuousRing;
import net.swordie.ms.client.jobs.common.GuildSkillHandler;
import net.swordie.ms.client.character.challenger.EmergencyEscape;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.world.field.instance.instancehelper.quanah.BattlesimInstanceHelper;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.challenger.ChallengerMissions;
import net.swordie.ms.client.character.challenger.NewRecruitMissions;
import net.swordie.ms.client.character.challenger.IgnitiaSet;
import net.swordie.ms.client.character.skills.vmatrix.V271MatrixTransactions;
import net.swordie.ms.client.character.skills.vmatrix.V271SpecialNodes;
import net.swordie.ms.client.character.union.AccountArtifactService;
import net.swordie.ms.client.guild.HeroicGuildRules;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.client.jobs.cygnus.Mihile;
import net.swordie.ms.client.jobs.cygnus.Noblesse;
import net.swordie.ms.client.jobs.common.SixthJobSkills;
import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.erdalink.ErdaLinkEffects;
import net.swordie.ms.client.User;
import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.blacklist.BlackListModule;
import net.swordie.ms.client.blacklist.BlackListResult;
import net.swordie.ms.client.blacklist.BlackListTabType;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.avatar.ItemEffectSetting;
import net.swordie.ms.client.character.avatar.WeaponMotion;
import net.swordie.ms.client.character.cards.MonsterBookInfo;
import net.swordie.ms.client.character.cashshop.IterativeBuyInfo;
import net.swordie.ms.client.character.chair.PortableChair;
import net.swordie.ms.client.character.commerce.vessel.Vessel;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.client.character.damage.DamageSkinResult;
import net.swordie.ms.client.character.damage.DamageSkinType;
import net.swordie.ms.client.character.emoticons.Emoticon;
import net.swordie.ms.client.character.emoticons.EmoticonShortcut;
import net.swordie.ms.client.character.familiar.FamiliarCodexManager;
import net.swordie.ms.client.character.hyperstats.HyperStatsManager;
import net.swordie.ms.client.character.hyperstats.HyperStatsModule;
import net.swordie.ms.client.character.info.*;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.keys.FuncKeyMap;
import net.swordie.ms.client.character.modules.BagItemModule;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.modules.LinkSkillsModule;
import net.swordie.ms.client.character.monsterbattle.MonsterBattleLadder;
import net.swordie.ms.client.character.monsterbattle.MonsterBattleMobInfo;
import net.swordie.ms.client.character.monsterbattle.MonsterBattleRankInfo;
import net.swordie.ms.client.character.potential.CharacterPotential;
import net.swordie.ms.client.character.potential.CharacterPotentialMan;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.QuestManagerHandler;
import net.swordie.ms.client.character.quest.QuestNpcVisibility;
import net.swordie.ms.client.character.quest.StellarHold;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.client.character.skills.SkillCooltime;
import net.swordie.ms.client.character.skills.*;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.jupiterthunder.JupiterThunder;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.client.character.hexa.HexaEffects;
import net.swordie.ms.client.character.quest.QuestMapTags;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.hexa.HexaSkill;
import net.swordie.ms.client.character.hexa.HexaStat;
import net.swordie.ms.client.character.skills.vmatrix.MatrixSlot;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.client.character.skills.vmatrix.V271Matrix;
import net.swordie.ms.client.character.union.ChampionRaid;
import net.swordie.ms.client.character.union.ChampionTrials;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.union.UnionStatResult;
import net.swordie.ms.client.character.union.UnionArtifactModule;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.client.character.union.UnionRaid;
import net.swordie.ms.client.friend.Friend;
import net.swordie.ms.client.friend.FriendFlag;
import net.swordie.ms.client.friend.FriendRecord;
import net.swordie.ms.client.friend.FriendshipRingRecord;
import net.swordie.ms.client.friend.FriendshipRingService;
import net.swordie.ms.client.friend.result.FriendResult;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.GuildMember;
import net.swordie.ms.client.guild.GuildSkill;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.common.LinkSkillHandler;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.client.jobs.legend.Luminous;
import net.swordie.ms.client.jobs.resistance.WildHunterInfo;
import net.swordie.ms.client.jobs.resistance.demon.DemonAvenger;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.client.party.PartyResult;
import net.swordie.ms.client.social.minigamerecord.MiniGameRecord;
import net.swordie.ms.client.social.miniroom.MiniRoom;
import net.swordie.ms.client.soulcollection.SoulCollectionModule;
import net.swordie.ms.client.surprisemission.SurpriseMission;
import net.swordie.ms.client.surprisemission.SurpriseMissionCompleter;
import net.swordie.ms.client.surprisemission.SurpriseMissionModule;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldBuffRulePacket;
import net.swordie.ms.connection.packet.field.FieldEntryStates;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.PapulatusFieldPacket;
import net.swordie.ms.life.mob.boss.papulatus.PapulatusClock;
import net.swordie.ms.client.trunk.TrunkDlg;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.PsychicLock;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.item.ItemUpgradeHandler;
import net.swordie.ms.life.*;
import net.swordie.ms.life.android.Android;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.life.pet.PetHunger;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.AndroidInfo;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.connection.db.SaveRetry;
import net.swordie.ms.logging.TransactionLogger;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.*;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.ServerEvents;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.auction.AuctionItemSearchCriteria;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.modules.RuneStoneFieldModule;
import net.swordie.ms.world.field.modules.SpineEffectFieldModule;
import net.swordie.ms.world.events.SunnySunday;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.VanishPetFields;
import net.swordie.ms.world.field.FieldInstanceType;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.gach.GachaponManager;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.world.shop.NpcShopItem;
import net.swordie.orm.dao.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.*;
import java.io.IOException;
import java.security.InvalidParameterException;
import java.time.Instant;
import net.swordie.ms.client.character.events.BurningEventProgress;
import net.swordie.ms.client.character.events.ItemBurningEquipment;
import net.swordie.ms.client.character.events.ItemBurningProgress;
import net.swordie.ms.client.character.events.SpecterBlast;
import net.swordie.ms.client.character.events.LuxeSauna;
import net.swordie.ms.client.character.events.TeraBlinkRun;
import net.swordie.ms.client.character.achievement.MapleAchievements;
import java.util.List;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.swordie.ms.client.guild.GuildContents;
import net.swordie.ms.handlers.social.module.GuildModule;
import net.swordie.ms.client.character.ultima.UltimaTraining;
import net.swordie.ms.client.character.ultima.UltimaEvent;

import static net.swordie.ms.client.character.skills.BypassCooldownCheckType.BypassCheck;
import static net.swordie.ms.client.character.skills.BypassCooldownCheckType.BypassCheckAndCooldown;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static net.swordie.ms.enums.ChatType.SystemNotice;
import static net.swordie.ms.enums.InvType.*;
import static net.swordie.ms.enums.InventoryOperation.*;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import net.swordie.ms.client.character.home.Home;
import net.swordie.ms.client.character.home.HomeEpisodes;

/**
 * Created on 11/17/2017.
 */
public class Char {
    private static final UserDao userDao = (UserDao) SworDaoFactory.getByClass(User.class);
    private static final FuncKeyMapDao funcKeyMapDao = (FuncKeyMapDao) SworDaoFactory.getByClass(FuncKeyMap.class);
    private static final ItemDao itemDao = (ItemDao) SworDaoFactory.getByClass(Item.class);

    private static final Logger log = LogManager.getLogger();
    /** the move action's lowest bit: set when the character faces left */
    private static final int FACING_LEFT_BIT = 1;
    private static final int CD_BYPASS_STACK_FILL_MS = 500;
    /** A shop's buy-back tab keeps the last 10 sales; the next sale drops the oldest. */
    public static final int BUY_BACK_MAX = 10;

    private static final CharDao charDao = (CharDao) SworDaoFactory.getByClass(Char.class);
    private static final SkillCooltimeDao skillCooltimeDao = (SkillCooltimeDao) SworDaoFactory.getByClass(SkillCooltime.class);
    private static final SkillDao skillDao = (SkillDao) SworDaoFactory.getByClass(Skill.class);
    private static final FriendDao friendDao = (FriendDao) SworDaoFactory.getByClass(Friend.class);
    private static final CharacterPotentialDao cpDao = (CharacterPotentialDao) SworDaoFactory.getByClass(CharacterPotential.class);
    private static final DamageSkinSaveDataDao dssdDao = (DamageSkinSaveDataDao) SworDaoFactory.getByClass(DamageSkinSaveData.class);
    private static final MacroDao macroDao = (MacroDao) SworDaoFactory.getByClass(Macro.class);
    private static final StolenSkillDao stolenSkillDao = (StolenSkillDao) SworDaoFactory.getByClass(StolenSkill.class);
    private static final ChosenSkillDao chosenSkillDao = (ChosenSkillDao) SworDaoFactory.getByClass(ChosenSkill.class);
    private static final MatrixRecordDao matrixRecordDao = (MatrixRecordDao) SworDaoFactory.getByClass(MatrixRecord.class);
    private static final MatrixSlotDao matrixSlotDao = (MatrixSlotDao) SworDaoFactory.getByClass(MatrixSlot.class);
    private static final IgnoredItemsDao ignoredItemsDao = (IgnoredItemsDao) SworDaoFactory.getByClass(IgnoredItemsDao.class);
    private static final EmoticonDao emoticonDao = (EmoticonDao) SworDaoFactory.getByClass(Emoticon.class);
    private static final EmoticonShortcutDao emoticonShortcutDao = (EmoticonShortcutDao) SworDaoFactory.getByClass(EmoticonShortcut.class);
    private static final VesselDao vesselDao = (VesselDao) SworDaoFactory.getByClass(Vessel.class);
    private static final FirstEnterRewardDao firstEnterRewardDao = (FirstEnterRewardDao) SworDaoFactory.getByClass(FirstEnterReward.class);
    private static final HyperStatsManagerDao hyperStatsManagerDao = (HyperStatsManagerDao) SworDaoFactory.getByClass(HyperStatsManager.class);
    private static final MiniGameRecordDao miniGameRecordDao = (MiniGameRecordDao) SworDaoFactory.getByClass(MiniGameRecord.class);

    private Client client;
    private int rewardPoints;

    private int id;
    private int userId;

    private QuestManager questManager;

    private Inventory equippedInventory = new Inventory(EQUIPPED, 9999);
    private Inventory equipInventory = new Inventory(EQUIP, Inventory.START_SLOTS);
    private Inventory consumeInventory = new Inventory(CONSUME, Inventory.START_SLOTS);
    private Inventory etcInventory = new Inventory(ETC, Inventory.START_SLOTS);
    private Inventory installInventory = new Inventory(INSTALL, Inventory.START_SLOTS);
    private Inventory cashInventory = new Inventory(CASH, Inventory.MAX_SLOTS); // not sold in the Cash Shop: always full
    private Inventory decInventory = new Inventory(DEC, 128);
    private List<ItemOperation> heldInventoryOperations;

    // written by game threads while a save reads it
    private final Set<Item> removedItems = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private AvatarData avatarData;

    private List<FuncKeyMap> funcKeyMap;
    private List<Integer> petFuncKeyMap;

    private int guildId;

    private Guild guild;

    private Vessel vessel;

    private MonsterBookInfo monsterBookInfo;

    private Set<Skill> skills;

    private Set<Friend> friends;

    private Set<CharacterPotential> potentials;

    private List<Macro> macros;
    /** The skins this character saved; GMS keeps the list per character, not per account. */
    private Set<DamageSkinSaveData> savedDamageSkins;

    private Set<StolenSkill> stolenSkills;
    private Set<ChosenSkill> chosenSkills;

    private Set<MatrixRecord> matrixRecords;
    private List<HexaSkill> hexaSkills;
    private List<HexaStat> hexaStats;
    private List<net.swordie.ms.client.character.erdalink.ErdaLinkStone> erdaLinkStones;
    private BurningEventProgress burningEvents;
    private ItemBurningProgress itemBurning;
    /** Tera Blink mission EXP given to this object that no save has stored yet */
    private final TeraBlinkRun.Gains teraBlinkGains = new TeraBlinkRun.Gains();
    /** when the server made this character (characters.created_at_ms), or null for a character made before it kept one */
    private Instant createdAt;

    private List<MatrixSlot> matrixSlots;

    private Map<Integer, Long> skillCoolTimes;

    private Set<Integer> ignoredItems;

    private FamiliarCodexManager familiarCodexManager;

    private int partyID = 0; // Just for DB purposes
    private int previousFieldID;
    private transient int ornateChestEntrance;
    private int location;

    private List<Integer> towerChairs;
    private List<Integer> hyperRockFields;

    private Account account;
    private User user;

    // Transient
    private CharacterPotentialMan potentialMan;
    private Ranking ranking;
    private int combatOrders;
    private List<ItemPot> itemPots;
    private List<Pet> pets = new ArrayList<>();
    private List<FriendRecord> friendRecords;
    private List<ExpConsumeItem> expConsumeItems;
    private List<MonsterBattleMobInfo> monsterBattleMobInfos;
    private MonsterBattleLadder monsterBattleLadder;
    private MonsterBattleRankInfo monsterBattleRankInfo;
    private Position position;
    private Position oldPosition;
    private Field field;
    private byte moveAction;
    private TemporaryStatManager temporaryStatManager;
    private GachaponManager gachaponManager;
    private Job jobHandler;
    private MarriageRecord marriageRecord;
    private WildHunterInfo wildHunterInfo;
    private DamageSkinSaveData damageSkin = new DamageSkinSaveData(true);
    private DamageSkinSaveData premiumDamageSkin = new DamageSkinSaveData(true);
    private boolean partyInvitable;
    private ScriptManagerImpl scriptManagerImpl = new ScriptManagerImpl(this);
    private int driverID;
    private int passengerID;
    private int chocoCount;
    private int activeEffectItemID;
    private int monkeyEffectItemID;
    private int completedSetItemID;
    private short fieldSeatID;
    private PortableChair chair;
    private short foothold;
    private int tamingMobLevel;
    private int tamingMobExp;
    private int tamingMobFatigue;
    private String ADBoardRemoteMsg;
    private boolean inCouple;
    private CoupleRecord couple;
    private FriendshipRingRecord friendshipRingRecord;
    private int evanDragonGlide;
    private int kaiserMorphRotateHueExtern;
    private int kaiserMorphPrimiumBlack;
    private int kaiserMorphRotateHueInnner;
    private int makingMeisterSkillEff;
    private FarmUserInfo farmUserInfo;
    private int customizeEffect;
    private String customizeEffectMsg;
    private FreezeHotEventInfo freezeHotEventInfo;
    private int eventBestFriendAID;
    private int mesoChairCount;
    private boolean beastFormWingOn;
    private int mechanicHue;
    private volatile boolean online;
    private Party party;
    private Instance instance;
    private int bulletIDForAttack;
    private NpcShopDlg shop;
    private DamageCalc damageCalc;
    private boolean buffProtector;
    private boolean respawnTokenOffered;
    private volatile boolean forcesStale;
    private volatile int arcaneForce, sacredForce;
    private int comboCounter;
    private ScheduledFuture itemExpiryTimer;
    private ScheduledFuture lieDetectorTimer;
    private int deathCount = -1;
    private int deathCountLimit;
    private static final int OUT_OF_LIVES_CLOCK_SECONDS = 3;
    private MemorialCubeInfo memorialCubeInfo;
    private transient net.swordie.ms.client.character.items.MemorialFlameInfo memorialFlameInfo;
    private transient int levelScaledPassiveLevel;
    private transient int[] startSkillIds = new int[0];
    private transient Map<Stat, Object> levelUpStats;
    private transient net.swordie.ms.client.character.items.VioletCubeChoice violetCubeChoice;
    private transient net.swordie.ms.client.character.items.UnicubeRoll unicubeRoll;
    private boolean skillCDBypass = false;
    private transient long cdBypassStackFillAt;
    // TODO Move this to CharacterStat?
    private Map<BaseStat, Long> baseStats = new HashMap<>();
    private Map<BaseStat, List<Integer>> nonAddBaseStats = new HashMap<>();
    private boolean changingChannel;
    private TownPortal townPortal;
    private boolean battleRecordOn;
    private long nextRandomPortalTime;
    private int lastMapId;
    private Map<Integer, Integer> currentDirectionNode = new HashMap<>();
    private boolean tutor = false;
    private int transferField = 0;
    private int transferFieldReq = 0;
    private String blessingOfFairy = null;
    private String blessingOfEmpress = null;
    // the weaker of Blessing of the Fairy and Empress's Blessing: shown at its level, but its stats don't count
    private transient int inactiveBlessingSkillId = 0;
    // the quest whose accept the client was just told succeeded, and when (QuestManager.START_TRANSFER_WINDOW_MS)
    private transient int justAcceptedQuestId;
    private transient long justAcceptedAt;
    private static final int MAX_EXTRA_SYSTEM_SEQ = 255;
    private static final int LOGIN_FIELD_KEY = 1;
    private static final int MAX_FIELD_KEY = 255;
    private transient int extraSystemSeq;
    private transient long gaugeChangedAt = System.currentTimeMillis();
    private boolean isInvincible;
    /** The reason id of !god's IndieNotDamaged option; no skill has it. */
    public static final int GOD_MODE_BUFF_ID = 1;
    private static final int GOD_MODE_SECONDS = 3600;
    /** while the Arcane River skip prompt is open (ArcaneRiverSkipModule): takes and deals no damage */
    private transient boolean skipPromptProtected;
    private transient boolean reviving;
    /** the quest whose mission guide waits for the client's MISSION_GUIDE_REQUEST (0: none) */
    private transient int guideWatchQuestId;
    /** the town a tutorial's next script warp goes to, its story skip just applied (0: none) */
    private transient int storySkipLanding;
    /** the account-level Item Burning Plus start, read from the ledger the first time this session asks */
    private transient Boolean itemBurningPlusStarted;
    private transient long challengerPassPendingRunId;
    private transient String challengerPassPendingWeek;
    private transient int challengerPassPendingKills;
    private final transient Object challengerPassPendingLock = new Object();
    private transient long burningExpressPendingRunId;
    private transient String burningExpressPendingDate;
    private transient int burningExpressPendingKills;
    private transient int burningExpressKnownKills;
    private transient int burningExpressKnownDay;
    private transient boolean burningExpressCompletedToday;
    private final transient Object burningExpressPendingLock = new Object();
    private transient long shinePassTimeGiftRunId;
    private transient String shinePassTimeGiftSessionDate;
    private transient long shinePassTimeGiftStartMs;
    private transient long shinePassKnownRunId;
    private transient long shinePassKnownEpoch;
    private transient boolean shinePassKnownLoaded;
    private transient boolean shinePassKnownPremium;
    private final transient Object shinePassLock = new Object();
    private final transient CharState session = new CharState();
    private static final Map<Integer, CharState> KEPT_STATE = new ConcurrentHashMap<>();
    private transient boolean fieldBuffRuleOn;
    private boolean talkingToNpc;
    private List<Integer> quickslotKeys;
    private Android android;
    private boolean skillInfoMode = false;
    private List<NpcShopItem> buyBack = new ArrayList<>();
    private PsychicLock psychicLock = null;
    private Map<Integer, PsychicArea> psychicAreas = new HashMap<>();
    private Map<Integer, ForceAtom> forceAtoms = new HashMap<>();
    private Map<Integer, SecondAtom> secondAtoms = new HashMap<>();
    private Map<Integer, JupiterThunder> jupiterThunders = new HashMap<>();
    private int forceAtomKeyCounter = 1;
    private int secondAtomKeyCounter = SecondAtom.FIRST_OBJECT_ID;
    private List<OutPacket> heldCooltimes;
    private int jupiterThunder = 1000;
    private Char copy;
    private boolean showDamageCalc;
    private SpecialNode specialNode = new SpecialNode();
    private V271SpecialNodes.State matrixSpecialState;

    public V271SpecialNodes.State getMatrixSpecialState() { return matrixSpecialState; }
    public void setMatrixSpecialState(V271SpecialNodes.State state) { matrixSpecialState=state; }
    private boolean debugMode;
    private boolean inTrunk;
    private boolean inCashShop;
    private boolean hidden;
    private Boolean hidingOtherEffects; // cached GameConstants.HIDE_OTHER_EFFECTS_QR, see isHidingOtherEffects
    private BossReadinessModule.DpsTracker dpsTracker; // damage per second measured on bosses, for @bosses
    private final SixthJobSkills.State sixthJobState = new SixthJobSkills.State();
    private KeyDownSkillInfo keyDownSkillInfo;
    private BossInfo bossInfo;
    private boolean inAuctionHouse;
    private boolean hasPetVac;
    private long lastComboKill;
    private int stylishKillSkin = -1; // default -1
    private long polloFritto = 0;
    private int lastBagItemIndexOpened = -1;
    private long lastKeydownMPConsumption = 0;
    private final AtomicBoolean levelUpShockwaveReady = new AtomicBoolean(); // a level up whose Level Up! attack hasn't come in yet
    private final AtomicBoolean itemUseAnswerPending = new AtomicBoolean();
    private final AtomicBoolean portalAreaUnlockPending = new AtomicBoolean();
    private final ItemCoolTimes itemCoolTimes = new ItemCoolTimes();
    /** GMS v272 asks for the client's state (CLIENT_STATE_CHECK) once the character is in and on this period after. */
    private static final long CLIENT_STATE_CHECK_MS = 1_800_000;
    private long nextClientStateCheck;
    private static final long TITLE_FIELD_ENTRY_MS = 5000;
    private long lastFieldSwitchTime = 0;
    private transient int fieldKey;
    private IterativeBuyInfo iterativeBuyInfo;
    private long willImmuneUntil;
    private long nextAvailableMegaphone = 0;
    private long nextAvailableAvatarMegaphone = 0;
    private long nextAvailableTripleMegaphone = 0;
    private long nextAvailableConsumeItemTime;
    private Set<Emoticon> emoticons; // Favourite Emoticons
    private Set<EmoticonShortcut> emoticonShortcuts; // Emoticon Shortcuts
    private AuctionItemSearchCriteria lastAuctionCriteria;
    private Gun gun;
    private boolean init = false; // for init stuff on migration that only has to be send upon login. not cc
    private Set<Life> transferLifes;
    private final DeathHold deathHold = new DeathHold();
    private SurpriseMission surpriseMission;
    private HyperStatsManager hyperStatsManager;
    private Set<FirstEnterReward> firstEnterRewards;
    private MiniRoom miniRoom;
    private List<MiniGameRecord> miniGameRecords;
    private int currentExpRate;
    private int currentExpRateLevel; // the level currentExpRate was worked out for

    // Per loaded object, never keyed by Char's mutable name/id hash and never persisted.
    private volatile boolean giftCommitUncertain;
    boolean isGiftCommitUncertain() { return giftCommitUncertain; }
    void setGiftCommitUncertain(boolean value) { giftCommitUncertain = value; }

    public Char() {
        itemPots = new ArrayList<>();
        friendRecords = new ArrayList<>();
        expConsumeItems = new ArrayList<>();
        monsterBattleMobInfos = new ArrayList<>();
        temporaryStatManager = new TemporaryStatManager(this);
        familiarCodexManager = new FamiliarCodexManager(this);
        gachaponManager = new GachaponManager();
        potentialMan = new CharacterPotentialMan(this);
        towerChairs = Util.makeList(0, 0, 0, 0, 0, 0);
        bossInfo = new BossInfo(this);
    }

    public Char(Account account, String name, int keySettingType, int eventNewCharSaleJob, int job, short curSelectedSubJob,
                byte gender, byte skin, int face, int hair, int[] items) {
        this();
        createdAt = Instant.ofEpochMilli(System.currentTimeMillis()); // as stored: whole milliseconds
        FeatureValues settings = ServerFeatures.forAccount(account);
        this.account = account;
        MaxSlotsModule.raiseInventories(this, settings);
        ChallengerWorld.raiseInventories(this, settings);
        avatarData = new AvatarData();
        avatarData.setAvatarLook(new AvatarLook(true));
        AvatarLook avatarLook = avatarData.getAvatarLook();
        avatarLook.setGender(gender);
        avatarLook.setSkin(skin);
        avatarLook.setFace(face);
        avatarLook.setHair(hair);
        avatarLook.setEarStyle(EarStyle.defaultEar(job));
        List<Integer> hairEquips = new ArrayList<>();
        for (int itemId : items) {
            Equip equip = ItemData.getEquipDeepCopy(itemId, false);
            if (equip != null && ItemConstants.isEquip(itemId)) {
                hairEquips.add(itemId);
                if (ItemConstants.isWeapon(itemId)) {
                    if (!equip.isCash()) {
                        avatarLook.setWeaponId(itemId);
                    } else {
                        avatarLook.setWeaponStickerId(itemId);
                    }
                }
            }
        }
        avatarLook.setHairEquips(hairEquips);
        avatarLook.setJob(job);
        CharacterStat characterStat = new CharacterStat(name, job);
        getAvatarData().setCharacterStat(characterStat);
        characterStat.setGender(gender);
        characterStat.setSkin(skin);
        // the sorted face and hair, as for the look: some creation screens (Ren's) send the hair first
        characterStat.setFace(face);
        characterStat.setHair(hair);
        characterStat.setSubJob(curSelectedSubJob);

        questManager = new QuestManager(this);
        skills = java.util.concurrent.ConcurrentHashMap.newKeySet(); // see getSkills
        friends = new HashSet<>();
        monsterBookInfo = new MonsterBookInfo(true);
        matrixSlots = new ArrayList<>();
        hyperRockFields = new ArrayList<>(Collections.nCopies(GameConstants.HYPER_ROCK_SLOTS, GameConstants.NO_MAP_ID));
        for (int i = 0; i < GameConstants.MAX_NODE_SLOTS; i++) {
            addMatrixSlot(new MatrixSlot(this, i)); // initialise MatrixSlots with appropriate Position)
        }
        potentials = java.util.concurrent.ConcurrentHashMap.newKeySet();
        ignoredItems = new HashSet<>();

        equippedInventory.setChr(this);
        equipInventory.setChr(this);
        consumeInventory.setChr(this);
        etcInventory.setChr(this);
        installInventory.setChr(this);
        cashInventory.setChr(this);
        account.setCoreAura(new CoreAura(this));
    }

    private void addMatrixSlot(MatrixSlot matrixSlot) {
        matrixSlots.add(matrixSlot);
    }

    public AvatarData getAvatarData() {
        return avatarData;
    }

    public Ranking getRanking() {
        return ranking;
    }

    public int getId() {
        return id;
    }

    public void setAvatarData(AvatarData avatarData) {
        this.avatarData = avatarData;
    }

    public void setRanking(Ranking ranking) {
        this.ranking = ranking;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getUserId() {
        return userId;
    }

    public Inventory getEquippedInventory() {
        return equippedInventory;
    }

    /**
     * Items (not equips: they give theirs when equipped) with charm EXP in their data, like titles, give it the first
     * time this character gets them.
     */
    private void giveItemCharmExp(Item item, FeatureValues settings) {
        if (item == null || item instanceof Equip || getQuestManager() == null) {
            return;
        }
        ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
        if (ii == null || ii.getCharmEXP() <= 0) {
            return;
        }
        // the list is spread over several records: a quest record is stored in a varchar(255)
        String id = String.valueOf(item.getItemId());
        int freeRecord = 0;
        for (int i = 0; i <= GameConstants.CHARM_ITEMS_QR_EXTRA_COUNT; i++) {
            int record = i == 0 ? GameConstants.CHARM_ITEMS_QR : GameConstants.CHARM_ITEMS_QR_EXTRA_FIRST + i - 1;
            String done = getQuestManager().getHiddenRecord(record);
            if (done != null && Arrays.asList(done.split(",")).contains(id)) {
                return;
            }
            int newLength = done == null || done.isEmpty() ? id.length() : done.length() + 1 + id.length();
            if (freeRecord == 0 && newLength <= GameConstants.HIDDEN_RECORD_MAX_LENGTH) {
                freeRecord = record;
            }
        }
        if (freeRecord != 0) {
            String done = getQuestManager().getHiddenRecord(freeRecord);
            getQuestManager().setHiddenRecord(freeRecord, done == null || done.isEmpty() ? id : done + "," + id);
        }
        addStatAndSendPacket(Stat.charmEXP,
                ii.getCharmEXP() * settings.getInt(ServerFeatures.Feature.CHARM_EXP_MULTIPLIER));
    }

    public void addItemToInventory(InvType type, Item item, boolean hasCorrectBagIndex) {
        addItemToInventory(type, item, hasCorrectBagIndex, false);
    }

    /**
     * Runs the changes and sends every inventory change they make as one update that answers no request, sent even
     * when nothing changed, as GMS sends the items a quest takes and the items it gives.
     */
    public void changeInventoryInOneUpdate(Runnable changes) {
        if (heldInventoryOperations != null) {
            changes.run();
            return;
        }
        List<ItemOperation> operations = new ArrayList<>();
        heldInventoryOperations = operations;
        try {
            changes.run();
        } finally {
            heldInventoryOperations = null;
        }
        write(WvsContext.inventoryOperation(false, false, operations));
    }

    private void writeInventoryOperation(boolean exclRequest, InventoryOperation type, short pos, short newPos, Item item) {
        List<ItemOperation> held = heldInventoryOperations;
        if (held != null) {
            held.add(new ItemOperation(type, item, pos, newPos));
        } else {
            write(WvsContext.inventoryOperation(exclRequest, false, type, pos, newPos, 0, item));
        }
    }

    public void addItemToInventory(InvType type, Item item, boolean hasCorrectBagIndex, boolean noAnswer) {
        if (!addItemIfRoom(type, item, hasCorrectBagIndex, noAnswer)) {
            throw new IllegalStateException("Cannot add item to a full inventory.");
        }
    }

    /** addItemToInventory that leaves everything as it was and returns false when the item has no room. */
    private boolean addItemIfRoom(InvType type, Item item, boolean hasCorrectBagIndex, boolean noAnswer) {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            if (item == null) {
                return true;
            }
            // charm EXP and symbol merging below follow the world's settings, read before the item goes in
            FeatureValues settings = ServerFeatures.forCharacter(this);
            RewardPointCoupons.prepareGrant(this, item);
            if (item instanceof PetItem) {
                ((PetItem) item).hatchIfEgg(); // pet eggs come out hatched
            }
            // a familiar card goes straight into the codex (no need to use it); with no room it stays
            if (!hasCorrectBagIndex && ItemConstants.isFamiliar(item.getItemId()) && getFamiliarCodexManager() != null
                    && getFamiliarCodexManager().registerCard(item.getItemId(), Math.max(1, item.getQuantity()))) {
                chatMessage(ChatType.SystemNotice, "The familiar card was added to your Familiar Codex.");
                return true;
            }
            var qm = getQuestManager();
            var questsWaitingForItem = qm == null ? null : qm.getQuestsNotReadyNeedingItem(item.getItemId());
            if (!placeItem(type, item, hasCorrectBagIndex, noAnswer)) {
                return false;
            }
            giveItemCharmExp(item, settings);
            SymbolAutoMergeModule.onObtained(this, item, settings); // a symbol merges into the same equipped one
            if (questsWaitingForItem != null && !questsWaitingForItem.isEmpty()) {
                qm.notifyQuestsReady(questsWaitingForItem);
            }
            return true;

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    /**
     * Puts an item back in the inventory (e.g. a cancelled trade) without the QoL handling of newly gained items
     * (quest ready notices).
     */
    public void restoreItemToInventory(Item item) {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            addItemToInventoryInternal(item.getInvType(), item, false, false);

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    private void addItemToInventoryInternal(InvType type, Item item, boolean hasCorrectBagIndex, boolean noAnswer) {
        if (!placeItem(type, item, hasCorrectBagIndex, noAnswer)) {
            throw new IllegalStateException("Cannot add item to a full inventory.");
        }
    }

    /**
     * Puts the item in its tab (or an opened bag) when it has room, else changes nothing and returns false. The room
     * check and the add hold the tab's lock: kills on other threads (burn ticks) auto-loot into the same tab.
     */
    private boolean placeItem(InvType type, Item item, boolean hasCorrectBagIndex, boolean noAnswer) {
        if (item == null) {
            return true;
        }
        Inventory inventory = getInventoryByType(type);
        if (inventory == null) {
            return false;
        }
        synchronized (inventory) {
            return placeItemLocked(inventory, type, item, hasCorrectBagIndex, noAnswer);
        }
    }

    private boolean placeItemLocked(Inventory inventory, InvType type, Item item, boolean hasCorrectBagIndex,
                                    boolean noAnswer) {
        ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
        // a new herb, ore, boss loot, ... goes into an opened bag of its kind with room, even when the tab is full
        Item bag = hasCorrectBagIndex || ii == null || item.getQuantity() > ii.getSlotMax() ? null
                : BagItemModule.bagFor(this, type, item.getItemId());
        // only room is checked here: the one-of-a-kind rule is for getting items (canHold), and an item given back
        // or moved (a cancelled trade, a reclaimed auction item, NX equips moved at login) must never be lost
        if (bag == null && !hasSpaceFor(item)) {
            return false;
        }
        int quantity = item.getQuantity();
        Item existingItem = inventory.getStackFor(item.getItemId(), item.getDateExpire());

        if (item.getItemId() == CustomConstants.PET_VAC) {
            setHasPetVac(true);
        }

        boolean rec = false;
        if (existingItem != null
                && existingItem.getInvType().isStackable(existingItem.getItemId())
                && existingItem.getQuantity() < ii.getSlotMax()
                && existingItem.getDateExpire().equals(item.getDateExpire())) {
            if (quantity + existingItem.getQuantity() > ii.getSlotMax()) {
                quantity = ii.getSlotMax() - existingItem.getQuantity();
                item.setQuantity(item.getQuantity() - quantity);
                rec = true;
            }
            existingItem.addQuantity(quantity);
            writeInventoryOperation(!noAnswer, existingItem.isInBag() ? UpdateBagQuantity : UpdateQuantity,
                    (short) existingItem.getBagIndex(), (short) -1, existingItem);
            if (rec) {
                addItemToInventoryInternal(item.getInvType(), item, false, noAnswer);
            }
        } else {
            if (bag != null) {
                item.setBagItemIndex(bag.getBagItemIndex());
                item.setBagIndex(BagItemModule.getFirstFreeSlotInBagItem(this, type, bag.getBagItemIndex()));
            }
            Item itemCopy = null;
            if (item.getInvType().isStackable(item.getItemId()) && ii != null && item.getQuantity() > ii.getSlotMax()) {
                itemCopy = item.deepCopy();
                quantity = quantity - ii.getSlotMax();
                itemCopy.setQuantity(quantity);
                item.setQuantity(ii.getSlotMax());
                rec = true;
            }
            if (bag == null && !hasCorrectBagIndex) {
                inventory.addItemToFirstOpenSlot(item);
            } else {
                inventory.addItem(item);
            }
            if (ItemConstants.isSymbol(item.getItemId())) {
                var equip = (Equip) item;
                ((Equip) item).initSymbolStats(equip.getSymbolLevel(), equip.getSymbolExp(), getJob());
            }
            writeInventoryOperation(!noAnswer, item.isInBag() ? BagNewItem : Add, (short) item.getBagIndex(), (short) -1, item);
            if (rec) {
                addItemToInventoryInternal(itemCopy.getInvType(), itemCopy, false, noAnswer);
            }
        }
        setBulletIDForAttack(calculateBulletIDForAttack());
        return true;
    }

    public void addItemToInventory(Item item) {
        addItemToInventory(item.getInvType(), item, false);
    }

    public void setEquippedInventory(Inventory equippedInventory) {
        this.equippedInventory = equippedInventory;
        if (equippedInventory != null) {
            equippedInventory.setChr(this);
        }
    }

    public Inventory getEquipInventory() {
        return equipInventory;
    }

    public void setEquipInventory(Inventory equipInventory) {
        this.equipInventory = equipInventory;
        if (equipInventory != null) {
            equipInventory.setChr(this);
        }
    }

    public Inventory getConsumeInventory() {
        return consumeInventory;
    }

    public void setConsumeInventory(Inventory consumeInventory) {
        this.consumeInventory = consumeInventory;
        if (consumeInventory != null) {
            consumeInventory.setChr(this);
        }
    }

    public Inventory getEtcInventory() {
        return etcInventory;
    }

    public void setEtcInventory(Inventory etcInventory) {
        this.etcInventory = etcInventory;
        if (etcInventory != null) {
            etcInventory.setChr(this);
        }
    }

    public Inventory getInstallInventory() {
        return installInventory;
    }

    public void setInstallInventory(Inventory installInventory) {
        this.installInventory = installInventory;
        if (installInventory != null) {
            installInventory.setChr(this);
        }
    }

    public Inventory getCashInventory() {
        return cashInventory;
    }

    public void setCashInventory(Inventory cashInventory) {
        this.cashInventory = cashInventory;
        if (cashInventory != null) {
            cashInventory.setSlots(Math.max(cashInventory.getSlots(), Inventory.MAX_SLOTS));
            cashInventory.setChr(this);
        }
    }

    public void setDecInventory(Inventory decInventory) {
        if (this.decInventory != null && decInventory == null) {
            // don't override with null
            return;
        }

        this.decInventory = decInventory;
        if (decInventory != null) {
            decInventory.setSlots(128);
            decInventory.setType(DEC);
            decInventory.setChr(this);
        }
    }

    public Inventory getDecInventory() {
        return decInventory;
    }

    public List<MatrixRecord> getSortedMatrixRecords() {
        return getMatrixRecords().stream()
                .sorted(Comparator.comparingLong(MatrixRecord::getId))
                .collect(Collectors.toList());
    }

    public List<MatrixSlot> getMatrixSlots() {
        if (matrixSlots == null) {
            matrixSlots = matrixSlotDao.byChar(this);
        }
        return matrixSlots;
    }

    public void setMatrixSlots(List<MatrixSlot> matrixSlots) {
        this.matrixSlots = matrixSlots;
    }

    public MatrixSlot getMatrixSlotByPosition(int pos) {
        return getMatrixSlots().stream().filter(ms -> ms.getPosition() == pos).findFirst().orElse(null);
    }

    public void resetMatrixSlotEnhancements() {
        for (int i = 0; i < getMatrixSlots().size(); i++) {
            MatrixSlot ms = getMatrixSlotByPosition(i);
            MatrixRecord mr = getMatrixRecordByPosition(i);
            if (mr != null) {
                mr.addSkillsToChar(this, true); // remove Skill
            }
            ms.setEnhancementLv(0);
            if (mr != null) {
                mr.addSkillsToChar(this, false); // add skill
            }
        }
    }

    public int getTotalMatrixSlotsEnhancements() {
        return getMatrixSlots().stream().mapToInt(MatrixSlot::getEnhancementLv).sum();
    }

    public int getMatrixPoints() {
        return Math.max(0, getLevel() - 200);
    }

    public int getAvailableMatrixPoints() {
        return Math.max(0, getMatrixPoints() - getTotalMatrixSlotsEnhancements());
    }

    /** Whether this V Matrix slot takes a node: opened by level (as the client's window) or bought. */
    public boolean isMatrixSlotOpen(int pos) {
        if (pos < 0 || pos >= GameConstants.MAX_NODE_SLOTS) {
            return false;
        }
        if (getLevel() >= GameConstants.REQ_LV_BY_MATRIX_SLOT_POS[pos]) {
            return true;
        }
        MatrixSlot ms = getMatrixSlotByPosition(pos);
        return ms != null && ms.isUnlockedByPurchase();
    }

    public int getMaxMatrixSlots() {
        return (int) getMatrixSlots().stream().filter(ms -> ms.getPosition() < GameConstants.MAX_NODE_SLOTS
                && (getLevel() >= GameConstants.REQ_LV_BY_MATRIX_SLOT_POS[ms.getPosition()] || ms.isUnlockedByPurchase())).count();
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof Char)) {
            return false;
        }
        Char chr = (Char) other;
        return chr.getId() == getId() && chr.getName().equals(getName());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, getName());
    }

    protected String getBlessingOfEmpress() {
        return blessingOfEmpress;
    }

    public void setBlessingOfEmpress(String blessingOfEmpress) {
        this.blessingOfEmpress = blessingOfEmpress;
    }

    protected String getBlessingOfFairy() {
        return blessingOfFairy;
    }

    public void setBlessingOfFairy(String blessingOfFairy) {
        this.blessingOfFairy = blessingOfFairy;
    }

    public void setCombatOrders(int combatOrders) {
        this.combatOrders = combatOrders;
    }

    public int getCombatOrders() {
        return combatOrders;
    }

    /** @return whether the character has its quests (a character made without them has none) */
    public boolean hasQuestManager() {
        return questManager != null;
    }

    public QuestManager getQuestManager() {
        if (questManager.getChr() == null) {
            questManager.setChr(this);
        }
        return questManager;
    }

    public void setQuestManager(QuestManager questManager) {
        this.questManager = questManager;
    }

    public void setQuests(QuestManager questManager) {
        this.questManager = questManager;
    }

    public List<ItemPot> getItemPots() {
        return null;
    }

    public void setItemPots(List<ItemPot> itemPots) {
        this.itemPots = itemPots;
    }

    public List<Pet> getPets() {
        return pets;
    }

    public void setPets(List<Pet> pets) {
        this.pets = pets;
    }

    public List<FriendRecord> getFriendRecords() {
        return friendRecords;
    }

    public void setFriendRecords(List<FriendRecord> friendRecords) {
        this.friendRecords = friendRecords;
    }

    /**
     * @return how many buddies this character's list can hold (the client's list size)
     */
    public int getBuddyCapacity() {
        QuestManager qm = getQuestManager();
        String value = qm == null ? null : qm.getHiddenRecord(GameConstants.BUDDY_CAPACITY_QR);
        if (value != null) {
            try {
                int capacity = Integer.parseInt(value);
                return Math.max(GameConstants.BUDDY_CAPACITY_DEFAULT, Math.min(GameConstants.BUDDY_CAPACITY_MAX, capacity));
            } catch (NumberFormatException ignored) {
            }
        }
        int friends = getFriends() == null ? 0 : getFriends().size();
        int step = GameConstants.BUDDY_CAPACITY_STEP;
        int fit = (friends + step - 1) / step * step;
        return Math.max(GameConstants.BUDDY_CAPACITY_DEFAULT, Math.min(GameConstants.BUDDY_CAPACITY_MAX, fit));
    }

    public void setBuddyCapacity(int capacity) {
        getQuestManager().setHiddenRecord(GameConstants.BUDDY_CAPACITY_QR, String.valueOf(capacity));
    }

    public long getMoney() {
        return getAvatarData().getCharacterStat().getMoney();
    }

    public List<ExpConsumeItem> getExpConsumeItems() {
        return expConsumeItems;
    }

    public void setExpConsumeItems(List<ExpConsumeItem> expConsumeItems) {
        this.expConsumeItems = expConsumeItems;
    }

    public List<MonsterBattleMobInfo> getMonsterBattleMobInfos() {
        return monsterBattleMobInfos;
    }

    public void setMonsterBattleMobInfos(List<MonsterBattleMobInfo> monsterBattleMobInfos) {
        this.monsterBattleMobInfos = monsterBattleMobInfos;
    }

    public MonsterBattleLadder getMonsterBattleLadder() {
        return monsterBattleLadder;
    }

    public void setMonsterBattleLadder(MonsterBattleLadder monsterBattleLadder) {
        this.monsterBattleLadder = monsterBattleLadder;
    }

    public MonsterBattleRankInfo getMonsterBattleRankInfo() {
        return monsterBattleRankInfo;
    }

    public void setMonsterBattleRankInfo(MonsterBattleRankInfo monsterBattleRankInfo) {
        this.monsterBattleRankInfo = monsterBattleRankInfo;
    }

    public List<Inventory> getInventories() {
        return new ArrayList<>(Arrays.asList(getEquippedInventory(), getEquipInventory(),
                getConsumeInventory(), getEtcInventory(), getInstallInventory(), getCashInventory(), getDecInventory()));
    }

    public Inventory getInventoryByType(InvType invType) {
        switch (invType) {
            case EQUIPPED:
                return getEquippedInventory();
            case EQUIP:
                return getEquipInventory();
            case CONSUME:
                return getConsumeInventory();
            case ETC:
                return getEtcInventory();
            case INSTALL:
                return getInstallInventory();
            case CASH:
                return getCashInventory();
            case DEC:
                return getDecInventory();
            default:
                return null;
        }
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public int getFieldID() {
        return (int) getAvatarData().getCharacterStat().getPosMap();
    }

    private void setFieldID(int fieldID) {
        getAvatarData().getCharacterStat().setPosMap(fieldID);
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public void setField(Field field) {
        this.field = field;
        setFieldID(field.getId());
    }

    public Field getField() {
        return field;
    }

    /**
     * Sets the job of this Char with a given id. Does nothing if the id is invalid.
     * If it is valid, will set this Char's job, add all Skills that the job should have by default,
     * and sends the info to the client.
     *
     * @param id
     */
    public void setJob(int id) {
        setJob(id, null);
    }

    /**
     * @param advancement for a job advancement, what GMS sends between the skill record and the job (the record 1073,
     *                    ...); the record then holds no unlearned skill below the 4th job, as GMS's
     */
    private void setJob(int id, Runnable advancement) {
        JobConstants.JobEnum job = JobConstants.JobEnum.getJobById((short) id);
        if (job == null) {
            return;
        }
        int oldJob = getAvatarData().getCharacterStat().getJob();
        getAvatarData().getCharacterStat().setJob(id);
        // the look carries its own job; it decides the class-only fields of the look packet (Demon/Xenon face marks,
        // Zero, Beast Tamer ears). Left at an old class, the client reads the look 4 bytes off.
        AvatarLook look = getAvatarData().getAvatarLook();
        boolean newEars = false;
        if (look != null) {
            look.setJob(id);
            EarStyle ear = EarStyle.defaultEar(id);
            newEars = ear != EarStyle.Normal && ear != EarStyle.defaultEar(oldJob) && look.getEarStyle() != ear;
            if (newEars) {
                look.setEarStyle(ear);
            }
        }
        startSkillIds = new int[0];
        Job handler = JobManager.getJobById((short) id, this);
        if (getJobHandler() == null || !handler.getClass().equals(getJobHandler().getClass())) {
            // only change handlers if the job path changes; the old one's timers would keep running otherwise
            if (getJobHandler() != null) {
                getJobHandler().stopTimers();
                if (getField() != null) {
                    // the old class's companions
                    removeDragon();
                    removeHaku();
                    removeSummons();
                    removeAffectedAreas();
                }
                // the old class's buffs too
                getTemporaryStatManager().removeAllStats();
            }
            setJobHandler(handler);
            Events.onWarp(this, getField(), getField());
        } else {
            handler.stopTimers();
        }
        List<Skill> skills = SkillData.getSkillsByJob((short) id);
        if (job == JobConstants.JobEnum.ZERO_4) {
            // hack to add all non-4th job zero skills
            skills.addAll(SkillData.getSkillsByJob((short) JobConstants.JobEnum.ZERO.getJobId()));
            skills.addAll(SkillData.getSkillsByJob((short) JobConstants.JobEnum.ZERO_1.getJobId()));
            skills.addAll(SkillData.getSkillsByJob((short) JobConstants.JobEnum.ZERO_2.getJobId()));
            skills.addAll(SkillData.getSkillsByJob((short) JobConstants.JobEnum.ZERO_3.getJobId()));
        }
        // Skills the Char already has keep their levels (e.g. a reborn Char returning to its old jobs); only new
        // skills are added (at their default level).
        List<Skill> sent = new ArrayList<>();
        for (Skill s : skills) {
            Skill existing = getSkill(s.getSkillId());
            if (existing == null) {
                addSkill(s, true);
                sent.add(s);
            } else {
                if (s.getMasterLevel() > existing.getMasterLevel()) {
                    existing.setMasterLevel(s.getMasterLevel());
                }
                sent.add(existing);
            }
        }
        if (advancement == null) {
            write(WvsContext.changeSkillRecordResult(sent, false, false, false, false));
        } else {
            // GMS lists no unlearned skill of a 1st to 3rd job; the 4th job's go with their master levels
            sent.removeIf(s -> s.getCurrentLevel() <= 0 && JobConstants.getAdvancementTier(s.getRootId()) < 4);
            write(WvsContext.changeSkillRecordResult(sent, nextStatChangePoint()));
            advancement.run();
        }
        setStatAndSendPacket(Stat.job, getJob());
        notifyChanges();
        if (getAccount() != null) {
            initBlessingSkills(); // the new Beginner family has different blessing skill ids
        }
        if (RebirthModule.isReborn(this)) {
            initBaseStats(); // which class's passives count depends on the job, see isPassiveOfOtherClass
        }
        ClassQuestSetupModule.onJobChanged(this); // e.g. Phantom's Judgment Draw
        getJobHandler().onJobChanged();
        LinkSkillsModule.grantMissingOwn(this);
        if (newEars && getField() != null) {
            broadcastRemoteAvatarModified();
        }
    }

    /**
     * Job advancement: sets the job (see {@link #setJob(int)}) and gives the SP the advancement gives on live servers
     * ({@link JobConstants#getJobAdvancementSp(int)}) to the new job's SP slot. Skipped tiers (e.g. a beginner going
     * straight to a 2nd job) get their SP too; a change that isn't an advancement (same tier or lower, e.g. a legacy
     * job id, or Demon Slayer to Demon Avenger) gives none. All job advancements should go through here, so the SP
     * can't be given twice.
     *
     * @return the SP given, or -1 if the Char already has this job or the id is invalid (nothing was done)
     */
    public int advanceJob(int id) {
        return advanceJob(id, true);
    }

    /**
     * @param complete false leaves Auto-Assign's SP and the inventory tabs ({@link #growInventories}) to the caller,
     *                 which puts the class's own stats between them as the job story skip does, and sends no AP guide
     *                 (GMS's skip shows none)
     */
    public int advanceJob(int id, boolean complete) {
        if (getJob() == id || JobConstants.JobEnum.getJobById((short) id) == null) {
            return -1;
        }
        int oldTier = JobConstants.getAdvancementTier(getJob());
        int newTier = JobConstants.getAdvancementTier(id);
        if (newTier >= 1) {
            if (oldTier == 0) {
                getAvatarData().getCharacterStat().setJob(id); // the own link is the new job's
                LinkSkillsModule.onFirstJobAdvance(this);
            }
            // GMS v272's job-change block
            setJob(id, () -> {
                JobAdvanceRecord.add(this, id);
                if (oldTier == 0) {
                    V271Matrix.sendPointRecord(this);
                }
                write(V271Matrix.update(this));
                write(WvsContext.timer520(0));
            });
        } else {
            setJob(id);
        }
        if (oldTier == 0 && newTier >= 1 && getField() != null) {
            AutoAbilityModule.onFirstJobAdvance(this, complete);
        }
        giveMissingJobSkills(); // a class made at its 1st job never ran setJob for it; its SP would be trimmed away
        int total = 0;
        CharacterStat cs = getAvatarData().getCharacterStat();
        for (int tier = Math.max(1, oldTier + 1); tier <= newTier; tier++) {
            int sp = JobConstants.getJobAdvancementSpByTier(id, tier);
            if (sp <= 0) {
                continue;
            }
            if (JobConstants.isExtendSpJob(id)) {
                ExtendSP esp = cs.getExtendSP();
                esp.setSpToJobLevel(tier, Math.max(0, esp.getSpByJobLevel((byte) tier)) + sp);
            } else {
                cs.setSp(cs.getSp() + sp);
            }
            total += sp;
        }
        trimUnusableSp(); // a reborn character's already-maxed skills don't get SP again
        if (total > 0) {
            Map<Stat, Object> stats = new HashMap<>();
            stats.put(Stat.sp, JobConstants.isExtendSpJob(id) ? cs.getExtendSP() : (short) cs.getSp());
            write(WvsContext.statChanged(this, stats));
        }
        if (complete) {
            if (newTier >= 1 && getField() != null) {
                AutoSkillPointModule.onJobAdvance(this);
            }
            if (!JobConstants.isLethe(id)) { // Lethe's tabs grow after its own Max MP (Lethe.giveAdvancementExtras)
                growInventories();
            }
        }
        return total;
    }

    /**
     * The tabs of every advancement on the path to the current job, lowest first: a class made at its 1st job gets that
     * job's tabs with its 2nd.
     */
    public void growInventories() {
        for (int job : JobPathModule.getJobPath(getJob())) {
            JobInventoryGrowth.onAdvance(this, job);
        }
    }

    public void setStartSkillIds(int[] ids) {
        startSkillIds = ids == null ? new int[0] : ids.clone();
    }

    /**
     * Gives the skills a new character of the current class starts with (its job handler's always-known skills) at
     * their master level, and sends them. A reborn character that picks its class again lost them on the client
     * (job 0 in between) or kept them at level 0.
     *
     * @return the skills that were missing or at level 0
     */
    public List<Skill> giveStartSkills() {
        List<Skill> changed = new ArrayList<>();
        for (int id : startSkillIds) {
            Skill have = getSkill(id);
            if (have != null && have.getCurrentLevel() > 0) {
                continue;
            }
            Skill skill = SkillData.getSkillDeepCopyById(id);
            if (skill == null) {
                continue;
            }
            skill.setCurrentLevel(skill.getMasterLevel());
            addSkill(skill, true);
            changed.add(getSkill(id));
        }
        List<Skill> sent = new ArrayList<>();
        for (int id : startSkillIds) {
            Skill skill = getSkill(id);
            if (skill != null) {
                sent.add(skill);
            }
        }
        if (!sent.isEmpty()) {
            write(WvsContext.changeSkillRecordResult(sent, false, false, false, false));
        }
        return changed;
    }

    /**
     * Gives the skills of the jobs on the way to the current job that the character lacks: a class that's created at
     * its 1st job (Angelic Buster, Kaiser, ...) never ran {@link #setJob(int)} for it, and SP with no skill to take it
     * is trimmed away.
     *
     * @return whether any skill was added
     */
    public boolean giveMissingJobSkills() {
        if (JobConstants.isBeginnerJob(getJob()) || JobConstants.isZero(getJob())) {
            return false;
        }
        List<Skill> added = new ArrayList<>();
        for (int job : JobPathModule.getJobPath(getJob())) {
            for (Skill s : SkillData.getSkillsByJob((short) job)) {
                if (getSkill(s.getSkillId()) == null) {
                    addSkill(s, true);
                    added.add(s);
                }
            }
        }
        if (!added.isEmpty()) {
            write(WvsContext.changeSkillRecordResult(added, false, false, false, false));
        }
        return !added.isEmpty();
    }

    public short getJob() {
        return getAvatarData().getCharacterStat().getJob();
    }

    /**
     * Sets the SP to the current job level.
     *
     * @param num The new SP amount.
     */
    public void setSpToCurrentJob(int num) {
        if (JobConstants.isExtendSpJob(getJob())) {
            byte jobLevel = (byte) JobConstants.getJobLevel(getJob());
            getAvatarData().getCharacterStat().getExtendSP().setSpToJobLevel(jobLevel, num);
        } else {
            getAvatarData().getCharacterStat().setSp(num);
        }
    }

    /**
     * Sets the SP to the job level according to the current level.
     *
     * @param num The amount of SP to add
     */
    public void addSpToJobByCurrentLevel(int num) {
        CharacterStat cs = getAvatarData().getCharacterStat();
        if (JobConstants.isExtendSpJob(getJob())) {
            byte jobLevel = (byte) JobConstants.getJobLevelByCharLevel(getJob(), getSubJob(), getLevel());
            num += cs.getExtendSP().getSpByJobLevel(jobLevel);
            getAvatarData().getCharacterStat().getExtendSP().setSpToJobLevel(jobLevel, num);
        } else {
            num += cs.getSp();
            getAvatarData().getCharacterStat().setSp(num);
        }
    }

    /**
     * Adds SP to the job advancement the skill belongs to (its ExtendSP slot), or to the plain SP of a job without
     * slots. Sends nothing.
     */
    public void addSpToJobOfSkill(int skillId, int num) {
        CharacterStat cs = getAvatarData().getCharacterStat();
        if (JobConstants.isExtendSpJob(getJob()) && cs.getExtendSP() != null) {
            int jobLevel = JobConstants.getJobLevel(SkillConstants.getSkillRootFromSkill(skillId));
            cs.getExtendSP().setSpToJobLevel(jobLevel, cs.getExtendSP().getSpByJobLevel((byte) jobLevel) + num);
        } else {
            cs.setSp(cs.getSp() + num);
        }
    }

    public void addSpToJobByCurrentJob(int num) {
        byte jobLevel = (byte) JobConstants.getJobLevel(getJob());
        int currentSP = getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel(jobLevel);
        setSpToCurrentJob(currentSP + num);

        trimUnusableSp();

        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.sp, getAvatarData().getCharacterStat().getExtendSP());
        write(WvsContext.statChanged(this, stats));
    }

    /**
     * The SP the character's skills of a job advancement (ExtendSP slot) can still take, up to their max levels, so a
     * character reborn into a class it played before doesn't get SP it can't use. Hidden, hyper, fixed-level,
     * SP-locked (level shared with another skill) and beginner skills don't take SP.
     */
    public int getUsableSpForJobLevel(int jobLevel) {
        int usable = 0;
        for (Skill skill : getSpSkillsForJobLevel(jobLevel)) {
            usable += Math.max(0, skill.getMaxLevel() - skill.getCurrentLevel());
        }
        return usable;
    }

    /** The character's skills that take the SP of a job advancement (ExtendSP slot); 0 or less = the current job's. */
    public List<Skill> getSpSkillsForJobLevel(int jobLevel) {
        List<Skill> skills = new ArrayList<>();
        for (Skill skill : getSkills()) {
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            // a hidden skill counts once it's learned (Luminous' path skills: Abyssal Drop, Dark Affinity)
            if (si == null || skill.getSkillId() == Lethe.MAJEURE_2
                    || (SkillConstants.isInvisible(si) && skill.getCurrentLevel() <= 0) || si.getHyper() > 0
                    || si.getHyperStat() > 0 || si.getFixLevel() > 0 || SkillData.isSpLocked(si.getSkillId())
                    || SkillConstants.getLevelSourceSkill(si.getSkillId()) != 0
                    // a fusion, wings or tap skill has no SP of its own: it takes the plain skill's level
                    || SkillConstants.getOriginalSkillForSlv(si.getSkillId()) != si.getSkillId()
                    || JobConstants.isBeginnerJob((short) si.getRootId())
                    || (jobLevel > 0 && !SkillConstants.isValidSkillForJobAndJobLevel(skill.getSkillId(), getJob(), jobLevel))
                    || (jobLevel <= 0 && !SkillConstants.isMatching(si.getRootId(), getJob()))) {
                continue;
            }
            skills.add(skill);
        }
        return skills;
    }

    /**
     * Unspent SP above what the skills can still take is removed, for the job advancements the character has
     * reached (the later ones' skills aren't learned yet, so their SP is checked when the character advances). Called
     * whenever SP is given: level up, job advancement, quest rewards.
     *
     * @return whether any SP was removed
     */
    /**
     * Job tiers the character has advanced past get the SP to max their skills, as in GMS.
     *
     * @return whether any SP was added
     */
    public boolean topUpPastJobSp() {
        if (JobConstants.isBeginnerJob((short) getJob()) || JobConstants.isZero((short) getJob())
                || !JobConstants.isExtendSpJob(getJob())) {
            return false;
        }
        CharacterStat cs = getAvatarData().getCharacterStat();
        if (cs.getExtendSP() == null) {
            return false;
        }
        int reached = JobConstants.getJobLevel((short) getJob());
        boolean added = false;
        for (SPSet set : cs.getExtendSP().getSpSet()) {
            int jobLevel = set.getJobLevel();
            if (jobLevel < 1 || jobLevel >= reached || jobLevel > 4) {
                continue;
            }
            int usable = getUsableSpForJobLevel(jobLevel);
            if (set.getSp() < usable) {
                set.setSp(usable);
                added = true;
            }
        }
        if (added) {
            Map<Stat, Object> stats = new HashMap<>();
            stats.put(Stat.sp, cs.getExtendSP());
            write(WvsContext.statChanged(this, stats));
        }
        return added;
    }

    public boolean trimUnusableSp() {
        // Zero's job levels go by skill, not by job id: left as they are
        if (JobConstants.isBeginnerJob((short) getJob()) || JobConstants.isZero((short) getJob())) {
            return false;
        }
        CharacterStat cs = getAvatarData().getCharacterStat();
        boolean trimmed = false;
        if (JobConstants.isExtendSpJob(getJob())) {
            if (cs.getExtendSP() == null) {
                return false;
            }
            int reached = JobConstants.getJobLevel((short) getJob());
            for (SPSet set : cs.getExtendSP().getSpSet()) {
                int jobLevel = set.getJobLevel();
                if (set.getSp() <= 0 || jobLevel < 1 || jobLevel > reached) {
                    continue;
                }
                int usable = getUsableSpForJobLevel(jobLevel);
                if (set.getSp() > usable) {
                    set.setSp(usable);
                    trimmed = true;
                }
            }
        } else if (cs.getSp() > 0) {
            int usable = getUsableSpForJobLevel(0);
            if (cs.getSp() > usable) {
                cs.setSp(usable);
                trimmed = true;
            }
        }
        return trimmed;
    }

    /**
     * The skills are kept in a concurrent set, since a script or another packet can change it while the stats are
     * worked out (getPsdWTSkills).
     */
    public Set<Skill> getSkills() {
        if (skills == null) {
            Set<Skill> loaded = java.util.concurrent.ConcurrentHashMap.newKeySet();
            loaded.addAll(skillDao.byChar(this));
            skills = loaded;
        }
        return skills;
    }

    public void setSkills(Set<Skill> skills) {
        if (skills == null) {
            this.skills = null;
            return;
        }
        Set<Skill> copy = java.util.concurrent.ConcurrentHashMap.newKeySet();
        copy.addAll(skills);
        this.skills = copy;
    }

    /**
     * Adds a {@link Skill} to this Char. Changes the old Skill if the Char already has a Skill
     * with the same id. Removes the skill if the given skill's id is 0.
     *
     * @param skill The Skill this Char should get.
     */
    public void addSkill(Skill skill) {
        addSkill(skill, false);
    }

    /**
     * Adds a {@link Skill} to this Char. Changes the old Skill if the Char already has a Skill
     * with the same id. Removes the skill if the given skill's id is 0.
     *
     * @param skill                The Skill this Char should get.
     * @param addRegardlessOfLevel if this is true, the skill will not be removed from the char, even if the cur level
     *                             of the given skill is 0.
     */
    public void addSkill(Skill skill, boolean addRegardlessOfLevel) {
        if (getId() == 0) {
            log.warn("Did not add skill " + skill + ", as the current Char does not exist in the DB.");
            return;
        }

        if (!addRegardlessOfLevel && skill.getCurrentLevel() == 0 && skill.getMasterLevel() == 0) {
            removeSkill(skill.getSkillId());
            return;
        }

        boolean isPassive = SkillConstants.isPassiveSkill(skill.getSkillId());
        boolean isChanged;
        if (getSkills().stream().noneMatch(s -> s.getSkillId() == skill.getSkillId())) {
            getSkills().add(skill);
            isChanged = true;
        } else {
            Skill oldSkill = getSkill(skill.getSkillId());
            isChanged = oldSkill.getCurrentLevel() != skill.getCurrentLevel();
            if (isPassive && isChanged) {
                removeFromBaseStatCache(oldSkill);
            }
            oldSkill.setCurrentLevel(skill.getCurrentLevel());
            oldSkill.setMasterLevel(skill.getMasterLevel());
        }
        // Change cache accordingly
        if (isPassive && isChanged) {
            addToBaseStatCache(skill);
        }
        if (skill.getSkillId() == Lethe.MAJEURE) {
            Lethe.synchronizeMajeure(this, true);
        }
    }

    public void addSkillAndSendPacket(Skill skill) {
        addSkill(skill);
        write(WvsContext.changeSkillRecordResult(skill));
    }

    /**
     * Removes a Skill from this Char.
     *
     * @param skillID the id of the skill that should be removed
     */
    public void removeSkill(int skillID) {
        Skill skill = Util.findWithPred(getSkills(), s -> s.getSkillId() == skillID);
        if (skill != null) {
            if (SkillConstants.isPassiveSkill(skillID)) {
                removeFromBaseStatCache(skill);
            }
            getSkills().remove(skill);
            skillDao.delete(skill);
        }
        if (skillID == Lethe.MAJEURE) {
            Lethe.synchronizeMajeure(this, true); // a reset passive takes the hidden active with it
        }
    }

    /** Removes every skill, with one DELETE for all of them (removeSkill sends one per skill). */
    public void removeAllSkills() {
        for (Skill skill : new ArrayList<>(getSkills())) {
            if (SkillConstants.isPassiveSkill(skill.getSkillId())) {
                removeFromBaseStatCache(skill);
            }
        }
        getSkills().clear();
        skillDao.deleteByChar(this);
    }

    public void removeSkills(List<Skill> skills) {
        for (Skill skill : skills) {
            int skillId = skill.getSkillId();
            removeSkill(skillId);
            skill.setCurrentLevel(-1);
            skill.setMasterLevel(-1);
        }
        if (skills.size() > 0) {
            write(WvsContext.changeSkillRecordResult(skills));
        }
    }

    /**
     * Removes a Skill from this Char.
     * Sends change skill record to remove the skill from the client.
     *
     * @param skillID the id of the skill that should be removed
     */
    public void removeSkillAndSendPacket(int skillID) {
        Skill skill = getSkill(skillID);
        if (skill != null) {
            removeSkill(skillID);
            skill.setCurrentLevel(-1);
            skill.setMasterLevel(-1);
            write(WvsContext.changeSkillRecordResult(Collections.singletonList(skill), true, false, false, false));
        }
    }

    /**
     * Initializes the BaseStat cache, by going through all the needed passive stat changers.
     */
    public void initBaseStats() {
        HeroicPetRules.synchronizeSkills(this);
        getBaseStats().clear();
        getNonAddBaseStats().clear(); // the passives below add their final damage / ied again

        Map<BaseStat, Long> stats = getBaseStats();
        stats.put(BaseStat.cr, 5L);
        stats.put(BaseStat.crDmg, 0L);
        stats.put(BaseStat.pdd, 9L);
        stats.put(BaseStat.mdd, 9L);
        stats.put(BaseStat.acc, 11L);
        stats.put(BaseStat.eva, 8L);
        stats.put(BaseStat.buffTimeR, 100L);
        stats.put(BaseStat.summonTimeR, 100L);
        stats.put(BaseStat.dropR, 100L);
        stats.put(BaseStat.mesoR, 100L);
        stats.put(BaseStat.expR, 100L);
        stats.put(BaseStat.costmpR, 100L);
        stats.put(BaseStat.costForceR, 100L);
        stats.put(BaseStat.runeBuffTimerR, 100L);
        stats.put(BaseStat.comboKillOrbExpR, 100L);
        stats.put(BaseStat.dotBuffTimeR, 100L);
        getSkills().stream().filter(skill -> SkillConstants.isPassiveSkill_NoPsdSkillsCheck(skill.getSkillId())).
                forEach(this::addToBaseStatCache);

        if (getGuild() != null) {
            getGuild().getSkills().values().stream().filter(skill -> SkillConstants.isPassiveSkill_NoPsdSkillsCheck(skill.getSkillID())).
                    forEach(this::addToBaseStatCache);
        }

        addTitleSkillToBaseStatCache();
        getEquippedInventory().recalcBaseStats(this);
        IgnitiaSet.apply(this);
        markForcesStale();
    }

    private void addTitleSkillToBaseStatCache() {
        int nickItem = getNickItem();
        if (nickItem == 0 || getInstallInventory() == null || getInstallInventory().getItemByItemID(nickItem) == null) {
            return;
        }
        ItemInfo info = ItemData.getItemInfoByID(nickItem);
        if (info != null && info.getNickSkill() > 0) {
            addToBaseStatCache(info.getNickSkill(), 1);
        }
    }

    public void addToBaseStatCache(Skill skill) {
        if (SkillConstants.isGuildContentSkill(skill.getSkillId())
                && !HeroicGuildRules.allows(HeroicRules.type(this),
                skill.getSkillId(),skill.getCurrentLevel())) return;
        if (isPassiveOfOtherClass(skill.getSkillId()) || skill.getSkillId() == inactiveBlessingSkillId
                || isPassiveOfOtherZeroForm(skill.getSkillId())) {
            return;
        }
        addToBaseStatCache(skill.getSkillId(), cacheLevel(skill, true));
    }

    /**
     * The level a passive counts at in the base stat cache: its own, except Heroic's, which counts at the character's
     * level while it is stored at 1 (as GMS v272 sends it); the level it was added at is kept for its removal.
     */
    private int cacheLevel(Skill skill, boolean adding) {
        if (skill.getSkillId() != HeroicPassives.LEVEL_SCALED) {
            return skill.getCurrentLevel();
        }
        if (adding) {
            levelScaledPassiveLevel = HeroicPassives.statLevel(getLevel());
        }
        return levelScaledPassiveLevel;
    }

    /** Recounts Heroic's stats when the character's level moved since they were counted. */
    public void refreshLevelScaledPassive(Skill skill) {
        if (levelScaledPassiveLevel != HeroicPassives.statLevel(getLevel())) {
            removeFromBaseStatCache(skill);
            addToBaseStatCache(skill);
        }
    }

    /**
     * Reborn characters keep the skills of their earlier classes. Their passives only count while the Char is that
     * class again, so that rebirths into other classes don't stack the passives of every class.
     *
     * @return whether the skill belongs to a class (job path) the Char doesn't currently have
     */
    private boolean isPassiveOfOtherClass(int skillId) {
        int job = getJob();
        if (JobConstants.isPhantom(job) || !RebirthModule.isReborn(this)) {
            return false; // Phantoms use other classes' skills
        }
        int root = skillId / 10000;
        if (root >= 40000 || root == 800 || root == 900 || root == 910 || root == 9000
                || JobConstants.isBeginnerJob(root) || JobConstants.JobEnum.getJobById(root) == null) {
            return false; // common, beginner, 5th job and other non-class skills
        }
        // the world's rebirth_passives_stack: every learned passive counts, as the client counts it (otherwise the
        // two disagree on max HP/MP for reborn characters); read only when it decides
        return !JobPathModule.getJobPath(job).contains(root)
                && !ServerFeatures.forCharacter(this).on(ServerFeatures.Feature.REBIRTH_PASSIVES_STACK);
    }

    public void addToBaseStatCache(GuildSkill guildSkill) {
        if (!HeroicGuildRules.allows(HeroicRules.type(this),
                guildSkill.getSkillID(),guildSkill.getLevel())) return;
        addToBaseStatCache(guildSkill.getSkillID(), guildSkill.getLevel());
    }

    /**
     * Adds a Skill's info to the current base stat cache.
     *
     * @param skillId Id of the skill to add
     */
    private void addToBaseStatCache(int skillId, int slv) {
        if (SkillConstants.isNotIncreasedByRate(skillId)) {
            return;
        }

        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            log.warn("[addToBaseStatCache] Could not find skill with id " + skillId);
            return;
        }

        if (SkillConstants.isPassiveSkill(skillId)) {
            Map<BaseStat, Integer> stats = si.getBaseStatValues(this, slv);
            stats.forEach(this::addBaseStat);
        }

        if (SkillConstants.isMultilateral(skillId)) {
            updateMultilateral(si, slv);
        }
    }

    private void updateMultilateral(SkillInfo si, int slv) {
        var str = getStat(Stat.str);
        var dex = getStat(Stat.dex);
        var luk = getStat(Stat.luk);

        var stance = si.getValue(SkillStat.y, slv); // also SkillStat for EleResist
        var abnRes = si.getValue(SkillStat.z, slv);
        var evaR = si.getValue(SkillStat.u, slv);
        var reqStat = si.getValue(SkillStat.x, slv);
        var addedHpMpRate = si.getValue(SkillStat.s, slv);
        var damage = si.getValue(SkillStat.w, slv);

        if (str >= reqStat) {
            addBaseStat(BaseStat.stance, stance);
        }
        if (dex >= reqStat) {
            addBaseStat(BaseStat.asr, abnRes);
            addBaseStat(BaseStat.ter, stance);
        }
        if (luk >= reqStat) {
            addBaseStat(BaseStat.evaR, evaR);
        }
        if (str >= reqStat && dex >= reqStat && luk >= reqStat) {
            if (addedHpMpRate > 0) {
                addBaseStat(BaseStat.mhpR, addedHpMpRate);
                addBaseStat(BaseStat.mmpR, addedHpMpRate);
            }
            if (damage > 0) {
                addBaseStat(BaseStat.damR, damage); // Multilateral I and VI give Dmg instead of HP/MP
            }
        }
    }

    /**
     * Adds the bonus for the specified WeaponType of the psdWT Skill.
     *
     * @param skill The skill's bonuses to add
     * @param wt    The skill's weapon Type bonuses to check for.
     */
    public void addPsdWTToBaseStatCache(Skill skill, WeaponType wt) {
        if (SkillConstants.isNotIncreasedByRate(skill.getSkillId())) {
            return;
        }

        SkillInfo si = SkillData.getSkillInfoOrLog(skill.getSkillId(), "weapon passive");
        if (si == null) {
            return;
        }
        Map<SkillStat, Double> ssMap = si.getSkillStatsByWT(wt);
        Map<BaseStat, Integer> stats = new HashMap<>();
        ssMap.forEach((k, v) -> {
            {
                Tuple<BaseStat, Integer> bs = si.getBaseStatValue(k, this, v.intValue());
                stats.put(bs.getLeft(), bs.getRight());
            }
        });
        stats.forEach(this::addBaseStat);
    }

    /** Zero's Alpha-only and Beta-only passives count only in their own form (Zero.isPassiveOfOtherForm). */
    private boolean isPassiveOfOtherZeroForm(int skillId) {
        return JobConstants.isZero(getJob()) && Zero.isPassiveOfOtherForm(skillId, isZeroBeta());
    }

    public void removeFromBaseStatCache(Skill skill) {
        if (isPassiveOfOtherClass(skill.getSkillId()) || skill.getSkillId() == inactiveBlessingSkillId
                || isPassiveOfOtherZeroForm(skill.getSkillId())) {
            return; // was never added
        }
        if (skill.getSkillId() == HeroicPassives.LEVEL_SCALED && levelScaledPassiveLevel == 0) {
            return; // not counted yet
        }
        removeFromBaseStatCache(skill.getSkillId(), cacheLevel(skill, false));
    }

    public void removeFromBaseStatCache(GuildSkill guildSkill) {
        if (!HeroicGuildRules.allows(HeroicRules.type(this),
                guildSkill.getSkillID(),guildSkill.getLevel())) return;
        removeFromBaseStatCache(guildSkill.getSkillID(), guildSkill.getLevel());
    }

    /**
     * Removes a Skill's info from the current base stat cache.
     *
     * @param skillId The skill to remove
     */
    private void removeFromBaseStatCache(int skillId, int slv) {
        if (SkillConstants.isNotIncreasedByRate(skillId)) {
            return;
        }

        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }

        Map<BaseStat, Integer> stats = si.getBaseStatValues(this, slv);
        stats.forEach(this::removeBaseStat);
    }

    /**
     * Returns whether or not this Char has a {@link Skill} with a given id.
     *
     * @param id The id of the Skill.
     * @return Whether or not this Char has a Skill with the given id.
     */
    public boolean hasSkill(int id) {
        Skill skill = getSkill(id, false);
        return skill != null && skill.getCurrentLevel() > 0 && !isLockedByRebirth(id);
    }

    /**
     * A reborn Char keeps the skills of its earlier lives, but those of a job it hasn't reached again (a later job of
     * its class, another class, or the 6th job below its level) stay unusable until it does: the client has no such
     * skill for its current job, and effects sent for one can crash it.
     *
     * @return whether the skill belongs to a job this reborn Char doesn't have now
     */
    public boolean isLockedByRebirth(int skillId) {
        return RebirthModule.isReborn(this) && isSkillOfAnotherJob(skillId);
    }

    public boolean isSkillOfAnotherJob(int skillId) {
        if (JobConstants.isGmJob(getJob())) {
            return false;
        }
        int root = skillId / 10000;
        if (root >= JobPathModule.MATRIX_ROOTS_START) {
            // V and HEXA skill ids don't say the class: the V Matrix and HEXA data do
            return V271Matrix.getOtherJobsSkills(getJob()).contains(skillId)
                    || HexaCoreData.getOtherJobsSkills(getJob()).contains(skillId);
        }
        if (root == JobConstants.JobEnum.MANAGER.getJobId() || JobConstants.isGmJob(root)
                || root == JobConstants.JobEnum.ADDITIONAL_SKILLS.getJobId() || JobConstants.isBeginnerJob(root)) {
            return false; // GM, beginner and other non-class skills
        }
        int job = getJob();
        boolean classSkill = JobConstants.JobEnum.getJobById(root) != null;
        int fourthOfSixth = root - HexaConstants.SIXTH_JOB_ROOT_OFFSET;
        boolean sixthSkill = !classSkill && JobConstants.JobEnum.getJobById(fourthOfSixth) != null
                && !JobConstants.isBeginnerJob(fourthOfSixth) && JobConstants.getJobLevel(fourthOfSixth) >= 4;
        if ((!classSkill && !sixthSkill) || JobConstants.isPhantom(job)) {
            return false; // Phantoms use other classes' skills
        }
        List<Integer> path = JobPathModule.getJobPath(job);
        if (sixthSkill) {
            return getLevel() < HexaConstants.SIXTH_JOB_LEVEL || !path.contains(fourthOfSixth);
        }
        return !path.contains(root);
    }

    private List<Skill> psdWTSkills;
    private long psdWTSkillsKey = Long.MIN_VALUE;

    /**
     * The skills whose passive stats depend on the weapon type. Every stat read asks for them, and finding them looks
     * up every skill the character has: the list is kept until a skill is added or removed (the Skill objects in it
     * carry their current levels).
     */
    public List<Skill> getPsdWTSkills() {
        var skills = getSkills();
        long key = skills.size();
        for (Skill s : skills) {
            key = key * 31 + s.getSkillId();
        }
        List<Skill> cached = psdWTSkills;
        if (cached != null && key == psdWTSkillsKey) {
            return cached;
        }
        cached = skills.stream()
                .filter(
                        s -> SkillData.getSkillInfoById(s.getSkillId()) != null
                                && SkillData.getSkillInfoById(s.getSkillId()).isPsdWTSkill())
                .collect(Collectors.toList());
        psdWTSkills = cached;
        psdWTSkillsKey = key;
        return cached;
    }

    /**
     * Gets a {@link Skill} of this Char with a given id.
     *
     * @param id The id of the requested Skill.
     * @return The Skill corresponding to the given id of this Char, or null if there is none.
     */
    public Skill getSkill(int id) {
        // TODO: grab original if it's a "linked skill", like WH's 2 different Wild Arrow Blast
        return getSkill(id, false);
    }

    /**
     * Gets a {@link Skill} with a given ID. If <code>createIfNull</code> is true, creates the Skill
     * if it doesn't exist yet.
     * If it is false, will return null if this Char does not have the given Skill.
     *
     * @param id           The id of the requested Skill.
     * @param createIfNull Whether or not this method should create the Skill if it doesn't exist.
     * @return The Skill that the Char has, or <code>null</code> if there is no such skill and
     * <code>createIfNull</code> is false.
     */
    public Skill getSkill(int id, boolean createIfNull) {
        for (Skill s : getSkills()) {
            if (s.getSkillId() == id) {
                return s;
            }
        }
        if (createIfNull) {
            return createAndReturnSkill(id);
        }
        // a HEXA-boosted skill has no record of its own: its level is the boost node's
        return SkillConstants.isHexaBoostSkill(id)
                ? net.swordie.ms.client.character.hexa.HexaModule.getBoostedSkill(this, id) : null;
    }

    public int getSkillLevel(int skillID) {
        skillID = SkillConstants.getOriginalSkillForSlv(skillID);

        Skill skill = getSkill(skillID);
        if (skill != null && !isLockedByRebirth(skillID)) {
            return skill.getCurrentLevel();
        }
        return 0;
    }

    /**
     * Gets the given SkillStat's Value.
     *
     * @param skillStat SkillStat to get the value from.
     * @param skillId   Specified skillId to grab the SkillInfo from.
     * @return value of the given SkillStat of the given Skill Id
     */
    public int getSkillStatValue(SkillStat skillStat, int skillId) {
        if (hasSkill(skillId)) {
            SkillInfo si = SkillData.getSkillInfoOrLog(skillId, "skill stat");
            return si == null ? 0 : si.getValue(skillStat, getSkillLevel(skillId));
        }
        return 0;
    }

    public double getSkillStatValueD(SkillStat skillStat, int skillId) {
        if (hasSkill(skillId)) {
            SkillInfo si = SkillData.getSkillInfoOrLog(skillId, "skill stat");
            return si == null ? 0 : si.getValueD(skillStat, getSkillLevel(skillId));
        }
        return 0;
    }

    public int getRemainRecipeUseCount(int recipeID) {
        if (SkillConstants.isMakingSkillRecipe(recipeID)) {
            return getSkillLevel(recipeID);
        }
        return 0;
    }

    /**
     * Creates a new {@link Skill} for this Char.
     *
     * @param id The skillID of the Skill to be created.
     * @return The new Skill.
     */
    private Skill createAndReturnSkill(int id) {
        Skill skill = SkillData.getSkillDeepCopyById(id);
        addSkill(skill);
        return skill;
    }

    public void setStat(Stat charStat, int amount) {
        CharacterStat cs = getAvatarData().getCharacterStat();
        int maxTraitExp = Math.max(0, Math.min(amount, GameConstants.MAX_TRAIT_EXP));
        switch (charStat) {
            case str:
                cs.setStr(amount);
                break;
            case dex:
                cs.setDex(amount);
                break;
            case inte:
                cs.setInt(amount);
                break;
            case luk:
                cs.setLuk(amount);
                break;
            case hp:
                cs.setHp(amount);
                if (amount > 0) {
                    deathHold.onAlive();
                }
                break;
            case mhp:
                cs.setMaxHp(amount);
                if (getJobHandler() instanceof DemonAvenger demonAvenger) {
                    demonAvenger.sendHpUpdate();
                }
                break;
            case mp:
                cs.setMp(amount);
                break;
            case mmp:
                cs.setMaxMp(amount);
                break;
            case ap:
                cs.setAp(amount);
                break;
            case level:
                cs.setLevel(amount);
                notifyChanges();
                break;
            case skin:
                cs.setSkin(amount);
                break;
            case face:
                cs.setFace(amount);
                break;
            case hair:
                cs.setHair(amount);
                break;
            case pop:
                cs.setPop(amount);
                break;
            case charismaEXP:
                cs.setCharismaExp(maxTraitExp);
                break;
            case charmEXP:
                cs.setCharmExp(maxTraitExp);
                break;
            case craftEXP:
                cs.setCraftExp(maxTraitExp);
                break;
            case insightEXP:
                cs.setInsightExp(maxTraitExp);
                break;
            case senseEXP:
                cs.setSenseExp(maxTraitExp);
                break;
            case willEXP:
                cs.setWillExp(maxTraitExp);
                break;
            case fatigue:
                cs.setFatigue(amount);
                break;
            case sp:
                cs.setSp(amount);
                break;
            case exp:
                // "set EXP to 0" (rebirth, !level, sm.setLevel) must clear the old EXP, or the next kill spends it on levels
                cs.setExp((long) amount);
                break;
        }
    }

    /**
     * Notifies all groups (such as party, guild) about all your changes, such as level and job.
     */
    private void notifyChanges() {
        Party party = getParty();
        if (party != null) {
            party.updatePartyMemberInfoByChr(this);
            party.broadcastMigration();
        }
        Guild guild = getGuild();
        if (guild != null) {
            GuildMember gm = guild.getMemberByCharID(getId());
            if (gm != null) {
                // the client shows "has reached Lv." for each level packet, so only on a real change (this also runs on warps)
                boolean levelChanged = gm.getLevel() != getLevel();
                boolean jobChanged = gm.getJob() != getJob();
                gm.setLevel(getLevel());
                gm.setJob(getJob());
                if (levelChanged) {
                    guild.broadcast(WvsContext.guildResult(GuildResult.changeLevelOrJob(guild, gm, true)));
                }
                if (jobChanged) {
                    guild.broadcast(WvsContext.guildResult(GuildResult.changeLevelOrJob(guild, gm, false)));
                }
                // ALLIANCE_RESULT is another packet in this client (guild-data events by int type): the guild
                // broadcasts above are the notice
            } else {
                setGuild(null);
            }
        }
    }

    /**
     * Gets a raw Stat from this Char, unaffected by things such as equips and skills.
     *
     * @param charStat The requested Stat
     * @return the requested stat's value
     */
    public int getStat(Stat charStat) {
        CharacterStat cs = getAvatarData().getCharacterStat();
        switch (charStat) {
            case str:
                return cs.getStr();
            case dex:
                return cs.getDex();
            case inte:
                return cs.getInt();
            case luk:
                return cs.getLuk();
            case hp:
                return cs.getHp();
            case mhp:
                return cs.getMaxHp();
            case mp:
                return cs.getMp();
            case mmp:
                return cs.getMaxMp();
            case ap:
                return cs.getAp();
            case level:
                return cs.getLevel();
            case skin:
                return cs.getSkin();
            case face:
                return cs.getFace();
            case hair:
                return cs.getHair();
            case pop:
                return cs.getPop();
            case charismaEXP:
                return cs.getCharismaExp();
            case charmEXP:
                return cs.getCharmExp();
            case craftEXP:
                return cs.getCraftExp();
            case insightEXP:
                return cs.getInsightExp();
            case senseEXP:
                return cs.getSenseExp();
            case willEXP:
                return cs.getWillExp();
            case fatigue:
                return cs.getFatigueOn(fatigueDay());
            case job:
                return cs.getJob();
            case sp:
                return cs.getSp();
        }
        return -1;
    }

    /**
     * Adds a Stat to this Char.
     *
     * @param charStat which Stat to add
     * @param amount   the amount of Stat to add
     */
    public void addStat(Stat charStat, int amount) {
        setStat(charStat, getStat(charStat) + amount);
    }

    /**
     * Adds a Stat to this Char, and immediately sends the packet to the client notifying the change.
     *
     * @param charStat which Stat to change
     * @param amount   the amount of Stat to add
     */
    public void addStatAndSendPacket(Stat charStat, int amount) {
        setStatAndSendPacket(charStat, getStat(charStat) + amount);
    }

    /**
     * Adds a Stat to this Char, and immediately sends the packet to the client notifying the change.
     *
     * @param charStat which Stat to change
     * @param value    the value of Stat to set
     */
    public void setStatAndSendPacket(Stat charStat, int value) {
        setStat(charStat, value);
        Map<Stat, Object> stats = new HashMap<>();
        switch (charStat) {
            case skin:
                stats.put(charStat, (byte) getStat(charStat));
                break;
            case str:
            case dex:
            case inte:
            case luk:
            case ap:
            case job:
            case sp:
            case fatigue: // encoded as a short
                stats.put(charStat, (short) getStat(charStat));
                break;
            case hp:
            case mhp:
            case mp:
            case mmp:
            case pop:
            case charismaEXP:
            case insightEXP:
            case willEXP:
            case craftEXP:
            case senseEXP:
            case charmEXP:
            case eventPoints:
            case level:
                stats.put(charStat, getStat(charStat));
                break;
            case face:
                stats.put(charStat, getAvatarData().getAvatarLook().encodeFace(getStat(charStat)));
                break;
            case hair:
                stats.put(charStat, getAvatarData().getAvatarLook().encodeHair(getStat(charStat)));
                break;
            case exp:
                stats.put(charStat, getAvatarData().getCharacterStat().getExp());
                break;
        }
        write(WvsContext.statChanged(this, stats, getSubJob()));
    }

    /**
     * Adds a certain amount of money to the current character. Also sends the
     * packet to update the client's state.
     *
     * @param amount The amount of money to add. May be negative.
     */
    public void addMoney(long amount) {
        addMoney(amount, false);
    }

    public void addMoney(long amount, boolean exclRequest) {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            CharacterStat cs = getAvatarData().getCharacterStat();
            long money = cs.getMoney();
            long newMoney = amount > 0 && money > Long.MAX_VALUE - amount ? Long.MAX_VALUE : money + amount;
            if (newMoney >= 0) {
                if (amount > 0) {
                    newMoney = GoldenLeafModule.bank(this, newMoney); // above 80B into Golden Maple Leaves
                }
                newMoney = Math.min(GameConstants.MAX_MONEY, newMoney);
                Map<Stat, Object> stats = new HashMap<>();
                cs.setMoney(newMoney);
                stats.put(Stat.money, newMoney);
                write(WvsContext.statChanged(this, stats, exclRequest));
                if (amount < 0) {
                    ProgressionLog.onMesosSpent(this, money - newMoney);
                }
            }

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    /**
     * The same as addMoney, but negates the amount.
     *
     * @param amount The money to deduct. May be negative.
     */
    public void deductMoney(long amount) {
        addMoney(-amount);
    }

    /** {@link #deductMoney(long)}, counted as {@code sink} in the progression log. */
    public void deductMoney(long amount, ProgressionLog.Sink sink) {
        ProgressionLog.spending(sink, () -> deductMoney(amount));
    }

    public Position getOldPosition() {
        return oldPosition;
    }

    public void setOldPosition(Position oldPosition) {
        this.oldPosition = oldPosition;
    }

    public void setMoveAction(byte moveAction) {
        this.moveAction = moveAction;
    }

    /** the character turns to the side it attacks, before the movement that shows the turn arrives */
    public void setFacingLeft(boolean left) {
        moveAction = (byte) ((moveAction & ~FACING_LEFT_BIT) | (left ? FACING_LEFT_BIT : 0));
    }

    public byte getMoveAction() {
        return moveAction;
    }

    /**
     * Sends a message to this Char through the ScriptProgress packet.
     *
     * @param msg The message to display.
     */
    public void chatScriptMessage(String msg) {
        write(UserPacket.scriptProgressMessage(msg));
    }

    /**
     * Sends a message to this Char with a default colour {@link ChatType#SystemNotice}.
     *
     * @param msg The message to display.
     */
    public void chatMessage(String msg) {
        chatMessage(SystemNotice, msg);
    }

    /**
     * Sends a formatted message to this Char with a default color {@link ChatType#SystemNotice}.
     *
     * @param msg  The message to display
     * @param args The format arguments
     */
    public void chatMessage(String msg, Object... args) {
        chatMessage(SystemNotice, msg, args);
    }

    /**
     * Sends a message to this Char with a given {@link ChatType colour}.
     *
     * @param clr The Colour this message should be in.
     * @param msg The message to display.
     */
    public void chatMessage(ChatType clr, String msg) {
        if (isDebugMode() || clr != ChatType.Mob) {
            // As most debug info is printed in ChatType  Mob,
            // this is a hacky way to turn 'debug' mode  on/off
            write(UserLocal.chatMsg(clr, msg));
            List<String> collecting = collectedChat;
            if (collecting != null) {
                collecting.add(msg);
            }
        }
    }

    private transient volatile List<String> collectedChat;

    /** Collects the chat lines this character is sent until {@link #stopCollectingChat()} (the admin API's command runs). */
    public void startCollectingChat() {
        collectedChat = java.util.Collections.synchronizedList(new ArrayList<>());
    }

    public List<String> stopCollectingChat() {
        List<String> lines = collectedChat;
        collectedChat = null;
        return lines == null ? List.of() : List.copyOf(lines);
    }

    private record FieldChatMessage(ChatType type, String text) {}
    private final Queue<FieldChatMessage> pendingFieldChatMessages = new ConcurrentLinkedQueue<>();
    private final transient ActorView actorView = new ActorView();

    /** Cash Shop has no field chat; keep committed receipts across its connection migration. */
    public void chatMessageWhenInField(ChatType type, String text) {
        if (isInCashShop() || isChangingChannel()) {
            pendingFieldChatMessages.add(new FieldChatMessage(type, text));
        } else {
            chatMessage(type, text);
        }
    }

    /** Held until the next SET_FIELD: what a character is told before it is in a field (on the login screen). */
    public void chatMessageAtNextField(ChatType type, String text) {
        pendingFieldChatMessages.add(new FieldChatMessage(type, text));
    }

    /**
     * Sends a formatted message to this Char with a given {@link ChatType colour}.
     *
     * @param clr  The Colour this message should be in.
     * @param msg  The message to display.
     * @param args The format arguments
     */
    public void chatMessage(ChatType clr, String msg, Object... args) {
        if (isDebugMode() || clr != ChatType.Mob) {
            // As most debug info is printed in ChatType  Mob,
            // this is a hacky way to turn 'debug' mode  on/off
            chatMessage(clr, String.format(msg, args));
        }
    }

    public void boxMessage(String msg) {
        write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(msg)));
    }

    public void unequip(Item item) {
        unequip(item, false);
    }

    /**
     * Unequips an {@link Item}. Ensures that the hairEquips and both inventories get updated.
     *
     * @param item The Item to equip.
     */
    public void unequip(Item item, boolean bySwap) {
        var equip = (Equip) item;
        int itemID = item.getItemId();
        var toInv = equip.isCash() ? DEC : EQUIP;

        if (getInventoryByType(toInv).isFull()) {
            throw new InvalidParameterException("Trying to unequip an item with a full inventory");
        }

        getInventoryByType(EQUIPPED).removeItem(item, false);
        getInventoryByType(toInv).addItem(item);

        int pos = item.getBagIndex();
        unequipAvatarLookLogic((Equip) item, pos);


        if (getTemporaryStatManager().hasStat(SoulMP) && ItemConstants.isWeapon(item.getItemId())) {
            getTemporaryStatManager().removeStat(SoulMP);
            getTemporaryStatManager().removeStat(FullSoulMP);
            getTemporaryStatManager().sendResetStatPacket();
        }

        ContinuousRing.onUnequip(this, equip);
        GenesisWeaponSkills.sync(this);
        AstraInfusion.sync(this);
        List<Skill> skills = new ArrayList<>();
        for (ItemSkill itemSkill : ItemData.getEquipInfoById(item.getItemId()).getItemSkillsByEquipLv(equip.getItemLevel())) {
            Skill skill = getSkill(itemSkill.getSkill());
            removeSkill(itemSkill.getSkill());
            skill.setCurrentLevel(-1); // workaround to remove skill from window without a cc
            skills.add(skill);

            getTemporaryStatManager().removeStatsBySkill(itemSkill.getSkill());
        }

        if (skills.size() > 0) {
            write(WvsContext.changeSkillRecordResult(skills, true, false, false, false));
        }

        int equippedSummonSkill = ItemConstants.getEquippedSummonSkillItem(item.getItemId(), getJob());
        if (equippedSummonSkill != 0) {
            getField().removeSummon(equippedSummonSkill, getId());

            getTemporaryStatManager().removeStatsBySkill(equippedSummonSkill);
            getTemporaryStatManager().removeStatsBySkill(getTemporaryStatManager().getOption(RepeatEffect).rOption);
        }

        if (equip.getSoulOptionId() > 0) {
            int soulSkillID = SoulCollectionConstants.getSoulSkillFromSoulID(((Equip) item).getSoulOptionId());
            if (hasSkill(soulSkillID)) {
                removeSkillAndSendPacket(soulSkillID);
            }
        }

        equip.updateDecentSkills(this, false);

        if (!bySwap && getJobHandler() instanceof DemonAvenger demonAvenger) {
            demonAvenger.sendHpUpdate(); // if by swap, wait for Char::equip to call it. and update after the new equip is equipped
        }

        if (ItemConstants.isAndroid(itemID) || ItemConstants.isMechanicalHeart(itemID)) {
            if (getAndroid() != null) {
                getField().removeLife(getAndroid());
            }
            setAndroid(null);
        }

        if (!bySwap) { // if by swap, wait for Char::equip to call it. and update after the new equip is equipped
            getEquippedInventory().recalcBaseStats(this);

            capHpMpToMax();
        }
    }

    /** Puts a new equip in its slot in place of the worn one, which is used up; the worn one's potential carries over. */
    public void giveNewSecondary(int itemId) {
        if (!(ItemData.getItemDeepCopy(itemId) instanceof Equip newEquip)) {
            return;
        }
        Inventory equipInv = getEquippedInventory();
        int bodyPart = ItemConstants.getBodyPartFromItem(itemId, getAvatarData().getAvatarLook().getGender());
        Item oldEquip = equipInv.getItemBySlot(bodyPart);
        if (oldEquip != null) {
            if (oldEquip.getItemId() == itemId) {
                return;
            }
            newEquip.setOptions(new ArrayList<>(((Equip) oldEquip).getOptions()));
            consumeItemFull(oldEquip);
        }
        newEquip.setBagIndex(bodyPart);
        equip(newEquip, bodyPart);
        newEquip.updateToChar(this);
    }

    /**
     * Equips an {@link Item}. Ensures that the hairEquips and both inventories get updated.
     *
     * @param item The Item to equip.
     */
    /** The skills an equip gives at its item level (Equip info/level), sent in one skill update. */
    public void addItemSkills(Equip equip) {
        // a special skill ring made before its default level was set (level 0) is brought to that level on equip
        if (equip.getItemLevel() == 0) {
            int defaultLevel = ItemConstants.getDefaultSlotLevel(equip.getItemId());
            if (defaultLevel > 0) {
                equip.setLevel((short) defaultLevel);
                equip.updateToChar(this);
            }
        }
        List<Skill> skills = new ArrayList<>();
        var ei = ItemData.getEquipInfoById(equip.getItemId());
        for (ItemSkill itemSkill : ei.getItemSkillsByEquipLv(equip.getItemLevel())) {
            Skill skill = SkillData.getSkillDeepCopyById(itemSkill.getSkill());
            int slv = itemSkill.getSlv();

            if (skill != null) {
                skill.setCurrentLevel(slv);
                skills.add(skill);
                addSkill(skill);
            }
        }

        if (skills.size() > 0) {
            write(WvsContext.changeSkillRecordResult(skills, true, false, false, false));
        }
    }

    /** A Soul Weapon's soul skill, at the level the Soul Collection gives its boss's souls (1 without one). */
    private void addSoulSkill(int soulOptionId) {
        var soulSkillID = SoulCollectionConstants.getSoulSkillFromSoulID(soulOptionId);
        var soulSkillLv = SoulCollectionModule.getSoulSkillLevel(this, soulOptionId);

        addSkill(soulSkillID, soulSkillLv, 2);
    }

    public boolean equip(Item item, int newPos) {
        FeatureValues settings = ServerFeatures.forCharacter(this);
        Equip equip = (Equip) item;
        int itemID = equip.getItemId();

        if (equip.hasSpecialAttribute(EquipSpecialAttribute.Vestige)) {
            return false;
        }

        equip.bindOnEquip();

        getInventoryByType(equip.isCash() ? DEC : EQUIP).removeItem(item, false);
        getInventoryByType(EQUIPPED).addItem(item);

        item.setBagIndex(-newPos);

        equipAvatarLookLogic(equip, newPos); // Change Avatar Look

        if (!equip.hasAttribute(EquipAttribute.NoNonCombatStatGain) && equip.getInfo().getCharmEXP() != 0) {
            addStatAndSendPacket(Stat.charmEXP, equip.getInfo().getCharmEXP()
                    * settings.getInt(ServerFeatures.Feature.CHARM_EXP_MULTIPLIER));
            equip.addAttribute(EquipAttribute.NoNonCombatStatGain);
        }

        addItemSkills(equip);
        GenesisWeaponSkills.sync(this);
        AstraInfusion.sync(this);
        ContinuousRing.onEquip(this, equip);

        int equippedSummonSkill = ItemConstants.getEquippedSummonSkillItem(equip.getItemId(), getJob());
        if (equippedSummonSkill != 0) {
            getJobHandler().handleSkill(this, getTemporaryStatManager(), equippedSummonSkill, (byte) 1, null, new SkillUseInfo());
        }

        initSoulMP();

        if (equip.getSoulOptionId() > 0) {
            addSoulSkill(equip.getSoulOptionId());
        }

        equip.updateDecentSkills(this, true);

        if (getJobHandler() instanceof DemonAvenger demonAvenger) {
            demonAvenger.sendHpUpdate();
        }

        // check android status
        if (ItemConstants.isAndroid(itemID) || ItemConstants.isMechanicalHeart(itemID)) {
            initAndroid(true);
            if (getAndroid() != null) {
                getField().spawnLife(getAndroid(), null);
            }
        }

        getEquippedInventory().recalcBaseStats(this);

        capHpMpToMax();
        return true;
    }

    public void unequipAvatarLookLogic(Equip equip, int pos) {
        AvatarLook al = getAvatarData().getAvatarLook();
        boolean isCash = equip.isCash();
        int bodyPartVal = Math.abs(pos);
        int itemId = equip.getItemId();
        int anvilId = equip.getAnvilId() <= 0 ? 0 : ItemConstants.getItemIdFromAnvilIdAndOriginId(itemId, equip.getAnvilId());

        // Update AvatarLook
        if (JobConstants.isZero(getJob())) {
            unequipZeroAvatarLookLogic(equip, pos, al, isCash, bodyPartVal, itemId);
        } else {
            al.removeItem(itemId, anvilId, isCash, getOverrideItemId(equip, pos));
        }
        ColoringPrism.refreshLook(this);

        // Broadcast Change
        broadcastRemoteAvatarModified();
    }

    private void unequipZeroAvatarLookLogic(Equip equip, int pos, AvatarLook al, boolean isCash, int bodyPartVal, int itemId) {
        AvatarLook zeroal = getAvatarData().getZeroAvatarLook();
        int anvilId = equip.getAnvilId() <= 0 ? 0 : ItemConstants.getItemIdFromAnvilIdAndOriginId(itemId, equip.getAnvilId());

        if (ItemConstants.isLazuli(itemId)) { // Alpha Weapon
            al.removeItem(itemId, anvilId, isCash, getOverrideItemId(equip, pos, false));
        } else if (ItemConstants.isLapis(itemId)) { // Beta Weapon
            zeroal.removeItem(itemId, anvilId, isCash, getOverrideItemId(equip, pos, true));

        } else { // Other cases

            if (isCash) {
                if (bodyPartVal >= BodyPart.ZeroBase.getVal() && bodyPartVal < BodyPart.ZeroEnd.getVal()) { // Unequipped from Beta's Cash Layout
                    zeroal.removeItem(itemId, anvilId, isCash, getOverrideItemId(equip, pos, true));
                } else { // Unequipped from Alpha's Cash Layout
                    al.removeItem(itemId, anvilId, isCash, getOverrideItemId(equip, pos, false));
                }

            } else { // Non-Cash Items are shared
                al.removeItem(itemId, anvilId, isCash, getOverrideItemId(equip, pos, false));
                zeroal.removeItem(itemId, anvilId, isCash, getOverrideItemId(equip, pos, true));
            }
        }
        refreshZeroBetaLook();
    }

    /**
     * Beta's worn items as the client builds her look (272.1 0x14068d120): the gear both forms share (Lapis, not
     * Alpha's Lazuli), and on each body part with a Beta cash slot (1500-1513) her own cash item, or Alpha's cash item
     * there when that part is linked on the worn outfit (ZERO_INFO link bits); a part with no Beta slot shows Alpha's.
     */
    public void refreshZeroBetaLook() {
        AvatarData ad = getAvatarData();
        AvatarLook beta = ad == null ? null : ad.getZeroAvatarLook();
        if (beta == null || !JobConstants.isZero(getJob())) {
            return;
        }
        Inventory inv = getEquippedInventory();
        ZeroInfo zi = getZeroInfo();
        long links = zi == null ? 0 : zi.getDbcharZeroLinkCashPart();
        Quest presets = getQuestManager() == null ? null
                : getQuestManager().getQuestById(QuestConstants.CASH_OUTFIT_PRESETS);
        int block = ZeroInfoCashLinkFlag.block(-1,
                presets == null ? null : presets.getProperty(ZeroInfoCashLinkFlag.APPLIED_KEY));
        Equip[] cash = new Equip[BodyPart.BPEnd.getVal()];
        for (int part = 1; part < cash.length; part++) {
            int betaSlot = BodyPart.zeroBetaCashSlot(part);
            boolean linked = false;
            if (betaSlot != 0) {
                ZeroInfoCashLinkFlag flag = ZeroInfoCashLinkFlag.getByBetaCashBodyPart(BodyPart.getByVal(betaSlot));
                linked = flag != null && (links & flag.bitIn(block)) != 0;
            }
            Item item = inv.getItemBySlot(betaSlot != 0 && !linked ? betaSlot : part + 100);
            cash[part] = item instanceof Equip e && e.isCash() ? e : null;
        }
        AvatarLook worn = new AvatarLook(true);
        List<Item> items = new ArrayList<>(inv.getItems());
        items.sort(Comparator.comparingInt(Item::getBagIndex));
        for (Item item : items) {
            int pos = item.getBagIndex();
            if (item instanceof Equip equip && !equip.isCash() && pos > 0 && pos < cash.length
                    && !ItemConstants.isLazuli(equip.getItemId())) {
                worn.addItem(equip.getItemId(), lookAnvilId(equip), false,
                        cash[pos] == null ? -1 : cash[pos].getItemId());
            }
        }
        for (int part = 1; part < cash.length; part++) {
            Equip equip = cash[part];
            if (equip != null) {
                Item under = inv.getItemBySlot(part);
                worn.addItem(equip.getItemId(), lookAnvilId(equip), true,
                        under == null || ItemConstants.isLazuli(under.getItemId()) ? -1 : under.getItemId());
            }
        }
        beta.setWeaponId(worn.getWeaponId());
        beta.setWeaponStickerId(worn.getWeaponStickerId());
        beta.setUnseenEquips(worn.getUnseenEquips());
        beta.setHairEquips(worn.getHairEquips());
    }

    private static int lookAnvilId(Equip equip) {
        return equip.getAnvilId() <= 0 ? 0
                : ItemConstants.getItemIdFromAnvilIdAndOriginId(equip.getItemId(), equip.getAnvilId());
    }

    public void equipAvatarLookLogic(Equip equip, int newPos) {
        AvatarLook al = getAvatarData().getAvatarLook();
        boolean isCash = equip.isCash();
        int bodyPartVal = Math.abs(newPos);
        int itemId = equip.getItemId();
        int anvilId = equip.getAnvilId() <= 0 ? 0 : ItemConstants.getItemIdFromAnvilIdAndOriginId(itemId, equip.getAnvilId());

        // Update AvatarLook
        if (bodyPartVal < BodyPart.APBase.getVal() || bodyPartVal >= BodyPart.APEnd.getVal()) {
            // only add if not part of your own body
            al.wearRing(itemId, newPos);
            if (JobConstants.isZero(getJob())) {
                equipZeroAvatarLookLogic(equip, newPos, al, isCash, bodyPartVal, itemId);
            } else {
                al.addItem(itemId, anvilId, isCash, getOverrideItemId(equip, newPos));
            }
        }
        ColoringPrism.refreshLook(this);

        // Broadcast Change
        if (getField() != null) {
            broadcastRemoteAvatarModified();
        }
    }

    private void equipZeroAvatarLookLogic(Equip equip, int newPos, AvatarLook al, boolean isCash, int bodyPartVal, int itemId) {
        AvatarLook zeroal = getAvatarData().getZeroAvatarLook();
        int anvilId = equip.getAnvilId() <= 0 ? 0 : ItemConstants.getItemIdFromAnvilIdAndOriginId(itemId, equip.getAnvilId());

        if (ItemConstants.isLazuli(itemId)) { // Alpha
            al.addItem(itemId, anvilId, isCash, getOverrideItemId(equip, newPos, false));
        } else if (ItemConstants.isLapis(itemId)) { // Beta
            zeroal.addItem(itemId, anvilId, isCash, getOverrideItemId(equip, newPos, true));

        } else { // Other cases

            if (isCash) {
                if (bodyPartVal >= BodyPart.ZeroBase.getVal() && bodyPartVal < BodyPart.ZeroEnd.getVal()) { // Equipped on Beta's Cash Layout
                    zeroal.addItem(itemId, anvilId, isCash, getOverrideItemId(equip, newPos, true));
                } else { // Equipped on Alpha's Cash Layout
                    al.addItem(itemId, anvilId, isCash, getOverrideItemId(equip, newPos, false));
                }

            } else { // Non-Cash Items are shared
                al.addItem(itemId, anvilId, isCash, getOverrideItemId(equip, newPos, false));
                zeroal.addItem(itemId, anvilId, isCash, getOverrideItemId(equip, newPos, true));
            }
        }
        refreshZeroBetaLook();
    }

    public void rebuildAvatarLook() {
        AvatarData ad = getAvatarData();
        AvatarLook al = ad == null ? null : ad.getAvatarLook();
        CharacterStat cs = ad == null ? null : ad.getCharacterStat();
        if (al == null || cs == null) {
            return;
        }
        al.setJob(cs.getJob());
        if (JobConstants.isAngelicBuster(cs.getJob())) {
            // the character list builds this look without the album ever being read: keep the form she logged out in
            al.setDressUp(getBeautyAlbum().isDressOn());
        }
        if (!JobConstants.isZero(cs.getJob())) {
            al.setGender(cs.getGender());
            al.setSkin(cs.getSkin());
            if (al.getFace() != cs.getFace()) {
                al.setFace(cs.getFace());
                al.clearFaceMix();
            }
            if (al.getHair() != cs.getHair()) {
                al.setHair(cs.getHair());
                al.clearHairMix();
            }
            AvatarLook worn = new AvatarLook(true);
            worn.setGender(al.getGender());
            List<Item> items = new ArrayList<>(getEquippedInventory().getItems());
            items.sort(Comparator.comparingInt(Item::getBagIndex));
            for (Item item : items) {
                int pos = item.getBagIndex();
                if (item instanceof Equip equip && pos > 0 && pos < BodyPart.CBPEnd.getVal()
                        && pos != BodyPart.BPEnd.getVal()) {
                    int itemId = equip.getItemId();
                    int anvilId = equip.getAnvilId() <= 0 ? 0
                            : ItemConstants.getItemIdFromAnvilIdAndOriginId(itemId, equip.getAnvilId());
                    worn.addItem(itemId, anvilId, equip.isCash(), getOverrideItemId(equip, pos));
                    al.wearRing(itemId, pos);
                }
            }
            al.setWeaponId(worn.getWeaponId());
            al.setWeaponStickerId(worn.getWeaponStickerId());
            al.setUnseenEquips(worn.getUnseenEquips());
            al.setHairEquips(worn.getHairEquips());
        }
        ColoringPrism.refreshLook(this);
        WeaponMotion.refreshLook(this);
        ItemEffectSetting.refreshLook(this);
    }

    public int getOverrideItemId(Equip equip, int newPos) {
        return getOverrideItemId(equip, newPos, false);
    }

    public int getOverrideItemId(Equip equip, int newPos, boolean beta) {
        boolean isCash = equip.isCash();
        Inventory inv = getEquippedInventory();
        int bodyPartVal = Math.abs(newPos);
        BodyPart bp = BodyPart.getByVal(bodyPartVal);

        if (bp == null) {
            log.error("Could not find a BodyPart by value = " + bodyPartVal);
            return -1;
        }

        Equip overrideItem;
        if (JobConstants.isZero(getJob()) && beta) {
            if (isCash) {
                BodyPart betaBodyPart = bp.getBetaBodyPart();
                if (betaBodyPart == null) {
                    log.error("Found no BodyPart for Beta CashBodyPart " + bodyPartVal);
                    return -1;
                }
                overrideItem = (Equip) inv.getItemBySlot(betaBodyPart.getVal());

            } else {
                BodyPart betaCashBodyPart = bp.getBetaCashBodyPart();
                if (betaCashBodyPart == null) {
                    return -1; // no cash layer over this slot (symbols, badges, ...)
                }
                overrideItem = (Equip) inv.getItemBySlot(bp.getBetaCashBodyPart().getVal());
            }

        } else {
            // get corresponding cash item
            if (isCash) {
                overrideItem = (Equip) inv.getItemBySlot(bodyPartVal - 100);
            } else {
                overrideItem = (Equip) inv.getItemBySlot(bodyPartVal + 100);
            }
        }

        return overrideItem == null ? -1 : overrideItem.getItemId();
    }

    public boolean hasEquipEquipped(int itemId) {
        return getEquippedInventory().containsItem(itemId);
    }

    public TemporaryStatManager getTemporaryStatManager() {
        return temporaryStatManager;
    }

    public void setTemporaryStatManager(TemporaryStatManager temporaryStatManager) {
        this.temporaryStatManager = temporaryStatManager;
    }

    public GachaponManager getGachaponManager() {
        return gachaponManager;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setJobHandler(Job jobHandler) {
        this.jobHandler = jobHandler;
    }

    public Job getJobHandler() {
        return jobHandler;
    }

    /**
     * The class handler, made now if login hasn't yet (a new character's first map script can level it first).
     * Contributed by Dapsy (from the Discord).
     */
    public Job getOrCreateJobHandler() {
        if (jobHandler == null) {
            setJobHandler(JobManager.getJobById(getJob(), this));
        }
        return jobHandler;
    }

    public List<FuncKeyMap> getFuncKeyMap() {
        if (funcKeyMap == null) {
            funcKeyMap = funcKeyMapDao.byChar(this);
        }

        return funcKeyMap;
    }

    public void setFuncKeyMap(List<FuncKeyMap> funcKeyMap) {
        this.funcKeyMap = funcKeyMap;
    }

    /**
     * Creates a {@link Rect} with regard to this character. Adds all values to this Char's
     * position. Except bottom, that's always 0 & top is bottom + top.
     *
     * @param rect The rectangle to use.
     * @return The new rectangle.
     */
    public Rect getRectAround(Rect rect) {
        int x = getPosition().getX();
        int y = getPosition().getY();
        return new Rect(x + rect.getLeft(), y + rect.getTop(), x + rect.getRight(), y + rect.getBottom());
    }

    /**
     * Returns the Equip equipped at a certain {@link BodyPart}.
     *
     * @param bodyPart The requested bodyPart.
     * @return The Equip corresponding to <code>bodyPart</code>. Null if there is none.
     */
    public Item getEquippedItemByBodyPart(BodyPart bodyPart) {
        List<Item> items = getEquippedInventory().getItemsByBodyPart(bodyPart);
        return items.size() > 0 ? items.get(0) : null;
    }

    public boolean isLeft() {
        return moveAction > 0 && (moveAction % 2) == 1;
    }

    public MarriageRecord getMarriageRecord() {
        return marriageRecord;
    }

    public void setMarriageRecord(MarriageRecord marriageRecord) {
        this.marriageRecord = marriageRecord;
    }

    /**
     * Returns a {@link Field} based on the current {@link FieldInstanceType} of this Char (channel,
     * expedition, party or solo).
     *
     * @return The Field corresponding to the current FieldInstanceType.
     */
    public Field getOrCreateFieldByCurrentInstanceType(int fieldID) {
        Field res = null;
        if (getInstance() != null && leavesInstanceAt(getInstance(), fieldID)) {
            getInstance().removeChar(this, false);
        }
        if (getInstance() == null) {
            res = getClient().getChannelInstance().getField(fieldID);
        } else {
            res = getInstance().getField(fieldID);
            res.setRuneStone(null);
        }
        return res;
    }

    /**
     * Warps this Char to a given field at the starting portal.
     *
     * @param fieldId the ID of the field to warp to
     */
    public void warp(int fieldId) {
        warp(getOrCreateFieldByCurrentInstanceType(fieldId));
    }

    /**
     * Warps this Char to a given field at the given portal. If the portal doesn't exist, takes the starting portal.
     *
     * @param fieldId  the ID of the field to warp to
     * @param portalId the ID of the portal where the Char should spawn
     */
    public void warp(int fieldId, int portalId) {
        Field field = getOrCreateFieldByCurrentInstanceType(fieldId);
        if (field == null && getInstance() == null) {
            field = getOrCreateFieldByCurrentInstanceType(FieldConstants.HENESYS_FIELD_ID);
        }
        Portal portal = field.getInfo().getPortalByID(portalId);
        if (portal == null) {
            portal = field.getInfo().getDefaultPortal();
        }
        warp(field, portal);
    }

    /**
     * Warps this character to a given field, at the starting position.
     * See {@link #warp(Field, Portal) warp}.
     *
     * @param toField The field to warp to.
     */
    public void warp(Field toField) {
        warp(toField, toField.getInfo().getPortalByName("sp"), false);
    }

    /**
     * Warps this Char to a given {@link Field}, with the Field's "sp" portal as spawn position.
     *
     * @param toField       The Field to warp to.
     * @param characterData Whether or not the character data should be encoded.
     */
    public void warp(Field toField, boolean characterData) {
        if (toField == null) {
            toField = getOrCreateFieldByCurrentInstanceType(FieldConstants.HENESYS_FIELD_ID);
        }
        warp(toField, toField.getInfo().getPortalByName("sp"), characterData);
    }

    /**
     * Warps this Char to a given {@link Field} and {@link Portal}. Will not include character data.
     *
     * @param toField  The Field to warp to.
     * @param toPortal The Portal to spawn at.
     */
    public void warp(Field toField, Portal toPortal) {
        warp(toField, toPortal, false);
    }

    private static final int KUPOS_RIDE = 1932165; // Stone Colossus: Kupo's car (scripts q31336s/q31339s, portals)
    private static final int KUPOS_ROADS = 24009080; // field id / 10 of Kupo's roads 240090800/801
    private static final int RIENA_SKIFF = 1930000; // Helmsman Tanya's skiff (enter_141060000, riena_anchor)
    private static final int RIENA_STRAIT = 141060000;

    /**
     * Kupo's car is ridden only on his roads (240090800/801): leaving them takes you off it. The ride scripts remove
     * it on a timer, which didn't fire when the instance timer warped the character first (stuck riding it in
     * Kupo's Station), so a map change does it too.
     */
    private void dismountKuposRide(Field toField) {
        TemporaryStatManager tsm = getTemporaryStatManager();
        if (tsm == null || !tsm.hasStat(CharacterTemporaryStat.RideVehicle)) {
            return;
        }
        int ride = tsm.getOption(CharacterTemporaryStat.RideVehicle).nOption;
        if (ride == KUPOS_RIDE && toField.getId() / 10 != KUPOS_ROADS) {
            tsm.removeStat(CharacterTemporaryStat.RideVehicle);
            getScriptManager().lockInGameUI(false, false);
        } else if (ride == RIENA_SKIFF && toField.getId() != RIENA_STRAIT) {
            // the anchor portals take it off; a warp out any other way (return scroll, GM warp, death) did not
            tsm.removeStat(CharacterTemporaryStat.RideVehicle);
        }
    }

    /**
     * Warps this character to a given field, at a given portal.
     * Ensures that the previous map does not contain this Char anymore, and that the new field
     * does.
     * Ensures that all Lifes are immediately spawned for the new player.
     *
     * @param toField The {@link Field} to warp to.
     * @param portal  The {@link Portal} where to spawn at.
     */
    public void warp(Field toField, Portal portal, boolean characterData) {
        // leaving a boss encounter (its instance) resets every skill cooldown by the world's setting; both worked out
        // before the warp changes anything
        Instance bossInstance = getInstance() != null && getInstance().isBossEncounter() ? getInstance() : null;
        boolean resetCooldownsAfterBoss = bossInstance != null
                && ServerFeatures.forCharacter(this).on(ServerFeatures.Feature.RESET_COOLDOWNS_AFTER_BOSS);
        if (skipPromptProtected) {
            ArcaneRiverSkipModule.endPrompt(this); // the Arcane River skip prompt ends with a map change
        }
        if (portal != null) {
            getAvatarData().getCharacterStat().setPortal(portal.getId());
        } else {
            getAvatarData().getCharacterStat().setPortal(0);
        }
        Field currentField = getField();
        TemporaryStatManager tsm = getTemporaryStatManager();
        if (toField == null) {
            return;
        }
        if (currentField != null) {
            lastMapId = LastMap.after(lastMapId, currentField.getId(), currentField.isChannelField(), toField.getId());
        }
        if (currentField != null && getScriptManager() != null) {
            getScriptManager().endSceneOnFieldLeave(currentField.getId());
        }
        if (currentField != null && currentField != toField) {
            Job.endSoaring(tsm);
        }
        setInTrunk(false); // a storage window doesn't survive a map change
        clearPendingEnhancementChoices(); // pending picks do not survive map transitions

        if (getMiniRoom() != null) {
            getMiniRoom().charLeave(this, RoomLeaveType.LeftRoom);
        }

        Set<Life> removedLifesToTransfer = new HashSet<>();
        if (currentField != null) {
            write(WvsContext.extraSystemInit());
            RuneStoneFieldModule.onLeaving(this, currentField);
            LuxeSauna.onFieldLeave(this, currentField, toField); // its result record, before SET_FIELD
            OzTowerModule.onFieldLeave(this, currentField.getId(), toField.getId());
            if (FieldConstants.isPapulatusField(currentField.getId()) && toField != currentField) {
                write(PapulatusFieldPacket.papulatusClock(PapulatusClock.off())); // GMS, before SET_FIELD
            }
            removedLifesToTransfer = removeLifesFromCurrentField();

            toField = getChannelFieldIfFieldIsNeverInstanced(toField);
            removeFromCurrentFieldAndCheckForInstance();
        }
        if (getTransferLifes() != null) {
            removedLifesToTransfer.addAll(getTransferLifes());
            setTransferLifes(null);
        }

        QuestManager questManager = getQuestManager();
        if (questManager != null && questManager.onFieldChange(toField.getInstance() != null)) {
            characterData = true; // quest records a story skip kept back (QuestManager#isQuiet)
        }

        dismountKuposRide(toField);
        updateFieldBuffRule(toField, characterData && currentField == toField);
        initCharInNewField(toField, portal, characterData, currentField != null);
        if (currentField != null) {
            OzTowerModule.onFieldEntered(this, currentField.getId(), toField.getId());
        }
        if (characterData && questManager != null) {
            questManager.onCharacterDataSent();
            BossUiAccess.onLogin(this);
            StellarHold.onLogin(this);
        }
        // getField() is new field

        checkFirstEnterReward();

        setLastFieldSwitchTime();
        boolean sameFieldReload = characterData && currentField != null && currentField == getField();
        List<Summon> summonsAfterBuffs = characterData ? takeSummons(removedLifesToTransfer) : new ArrayList<>();
        removedLifesToTransfer.forEach(life -> life.reenterFieldAfterWarp(this));

        showProperUI(currentField != null ? currentField.getId() : -1, toField.getId());
        write(WvsContext.broadcastMsg(BroadcastMsg.slideNoticeOff()));
        // party load after every SET_FIELD, also without a party (GMS: 1D 00 00)
        write(WvsContext.partyResult(PartyResult.loadParty(getParty(), this)));

        if (characterData) {
            initCharData();
        }

        toField.spawnLifesForChar(this);
        if (characterData) {
            // the client drops its buffs and summons while it loads the map: they come back after its In 266
            runAfterClientFieldLoad(() -> {
                tsm.resendAllToClient();
                for (Summon summon : summonsAfterBuffs) {
                    if (sameFieldReload) {
                        summon.respawnIn(getField()); // same map: every summon stays, where it was
                    } else {
                        summon.reenterFieldAfterWarp(this);
                    }
                }
            });
        }
        toField.startTimeLimit(this);
        QuestNpcVisibility.refresh(this); // Arcane River quest NPCs the client hides until the server shows them
        HyperBlink.onFieldEnter(this);
        BossUiEntry.onFieldEnter(this);
        ChallengerMissions.checkSeasonal(this);
        if (isHidden()) {
            write(FieldPacket.adminResult(isHidden()));
        }

        clearAndReinitForceAtoms();

        Events.onWarp(this, currentField, getField());
        net.swordie.ms.client.character.achievement.MapleAchievements.onFieldEnter(this, getField().getId());
        ChampionTrials.onFieldEnter(this, getField());

        if (bossInstance != null && getInstance() != bossInstance && resetCooldownsAfterBoss) {
            resetAllSkillCoolTimes();
        }
        if (FieldConstants.isBossWaitingRoom(toField.getInfo()) && !sameFieldReload) {
            resetSkillCoolTimesOnWaitingRoomEntry();
            fillStackSkills();
        }
        GenesisWeaponSkills.sync(this);
        AstraInfusion.sync(this);
        ContinuousRing.onFieldEnter(this, characterData);

        if (!sameFieldReload) {
            removeWarpBuffs(tsm);
        }

        flushHonorExp();

        notifyChanges();

        if (field.getEliteState() == EliteState.EliteBoss) {
            write(FieldPacket.eliteState(EliteState.EliteBoss, true, GameConstants.ELITE_BOSS_BGM, null, null, true));
        }

        // GMS clears any forced stats on every field entry
        write(new net.swordie.ms.connection.OutPacket(net.swordie.ms.handlers.header.OutHeader.FORCED_STAT_RESET));
        FieldEntryStates.npcTemplateList(toField.getId()).forEach(this::write);
        var instance = getInstance();
        // GMS: flag 1 everywhere, the button's entries only in towns (an empty list hides it, so it doesn't sit over
        // the Arcane / Sacred Force widget in hunting maps)
        write(FieldPacket.setQuickMoveInfo(true, getAvailableQuickMoves()));
        FieldEntryStates.eventTags(toField.getId()).forEach(this::write);

        if (instance != null && (int) (instance.getRemainingTime() / 1000) > 0) {
            sendInstanceClock(instance);
        }

        if (getScriptManager() != null) {
            getScriptManager().stopFieldEvents(); // Stop field events such as ObstacleAtoms once the character warps
        }

        if (getParty() != null) {
            getParty().updateHealth();
        }

        if (isDead() && !reviving) {
            reviveOnEnter(instance);
        }

        EmergencyEscape.onFieldEnter(this);
        writeDeathCount();

        // Area Control
        var fi = FieldData.getFieldInfoById(getFieldID());
        if (fi != null && fi.getAreaControl().size() > 0) {
            write(FieldPacket.momentAreaOffAll(true, fi.getAreaControl()));
        }
        SpineEffectFieldModule.onEnter(this, getFieldID());
        HomeEpisodes.onFieldEnter(this, getFieldID());
        FieldEntryStates.sendAfterUsers(this);
        QuestMapTags.onEnter(this);

        // Surprise Mission - Is Burning Field
        if (getField().getBurningFieldLevel() > 0) {
            SurpriseMissionCompleter.completeFindBurningField(this);
        }

        initPets();
        write(UserLocal.userPetsRefresh(getId()));
        showUserEffects();
    }

    /** A character-data SET_FIELD clears the client's summons with its buffs: they come back after the buffs. */
    static List<Summon> takeSummons(Set<Life> lifes) {
        List<Summon> summons = new ArrayList<>();
        for (Life life : new ArrayList<>(lifes)) {
            if (life instanceof Summon) {
                summons.add((Summon) life);
                lifes.remove(life);
            }
        }
        return summons;
    }

    private static void removeWarpBuffs(TemporaryStatManager tsm) {
        for (int skill : Job.REMOVE_ON_WARP) {
            if (tsm.hasStatBySkillId(skill)) {
                tsm.removeStatsBySkill(skill);
            }
        }
    }

    /** The length a TimerInfoEx (Mu Lung Dojo) clock counts from, in seconds. */
    private static final int DOJO_CLOCK_SECONDS = 901;

    /** The instance's clock on entering one of its maps: the Tower of Oz bar, or the clock it runs (GMS rounds up). */
    public void sendInstanceClock(Instance instance) {
        if (FieldConstants.isTowerOfOzField(getFieldID())) {
            OzTowerModule.sendFloorClock(this, instance);
        } else if (instance.getClockPacket() != null && instance.getClockPacket().getClockType() == ClockType.SecondsClock) {
            write(FieldPacket.clock(ClockPacket.secondsClock((int) Math.ceil(instance.getRemainingTime() / 1000.0))));
        } else if (instance.getClockPacket() != null && instance.getClockPacket().getClockType() == ClockType.ElapsedTimer) {
            write(FieldPacket.clock(instance.elapsedClock()));
        } else if (instance.getClockPacket() != null && instance.getClockPacket().getClockType() == ClockType.TimerInfoEx) {
            if (instance.isTimerPaused() && getField() != null && !Boolean.TRUE.equals(getField().getProperty("cleared"))) {
                instance.resumeTimer(); // the next floor: the run's clock goes on from where the clear stopped it
            }
            write(FieldPacket.clock(ClockPacket.DojoTimer(DOJO_CLOCK_SECONDS,
                    DOJO_CLOCK_SECONDS - (int) (instance.getRemainingTime() / 1000))));
        }
    }

    /** A dead character entering a map: an instance heals it, elsewhere the revive window opens. */
    private void reviveOnEnter(Instance instance) {
        if (instance != null) {
            heal(getMaxHP(), false, true);
        } else {
            write(UserLocal.openUIOnDead(true, getBuffProtectorItem() != null,
                    false, false, false, DeathPenaltyModule.reviveType(this, getDeathCount() > 0)));
        }
    }

    private void clearAndReinitForceAtoms() {
        var tsm = getTemporaryStatManager();
        ForceAtom fa = null;

        if (getTemporaryStatManager().hasStatBySkillId(Job.GUIDED_ARROW)) {
            fa = getForceAtomByKey(getTemporaryStatManager().getOptByCTSAndSkill(GuidedArrow, Job.GUIDED_ARROW).xOption);
        }

        clearForceAtomMap();
        clearJupiterThunderMap();

        if (fa != null) {
            ForceAtomInfo fai = fa.getFaiList().get(0);
            fai.setKey(getNewForceAtomKey());
            fa.setFaiList(Collections.singletonList(fai));
            Option o = new Option();
            o.xOption = fa.getFaiList().get(0).getKey();
            o.tOption = (int) getTemporaryStatManager().getRemainingTime(GuidedArrow, Job.GUIDED_ARROW);
            o.setInMillis(true);
            tsm.putCharacterStatValue(GuidedArrow, o, true);
            tsm.sendSetStatPacket();
            createForceAtom(fa);
        }
    }

    /**
     * Called upon Login
     */
    private void initCharData() {
        setOnline(true);
        getTemporaryStatManager().discardLostStatResetPackets();
        initSoulMP();
        write(WvsContext.mesoFlameItem(ItemUpgradeHandler.mesoFlameItemId(this)));
        // before the guild load: the load starts the automatic check-in, which needs the map list
        write(WvsContext.guildAttendMapInfo());
        // the guild window shows "Failed to load Guild information" until this arrives, even without a guild
        write(WvsContext.guildResult(GuildResult.loadGuild(getGuild(), this))); // carries the alliance too
        // GMS sends the contents table right after the guild at login; the guild window's Noblesse reset reads its
        // GP cost from it and does nothing until it arrives
        write(GuildContents.contentsTable());
        if (getGuild() != null) {
            try {
                GuildModule.giveWeeklyBanner(this); // Banner of Plenty
            } catch (Exception e) {
                log.error("Could not give Banner of Plenty to " + getId(), e);
            }
        }
        try {
            // notes the Hyper Stat points an older reborn character brought along, before it can set new ones
            RebirthModule.getCarriedHyperStatSp(this);
        } catch (Exception e) {
            log.error("Could not check the rebirth Hyper Stat points of " + getId(), e);
        }
        try {
            if (RebirthModule.isReborn(this)) {
                HyperStatsModule.reapplyCurrentPreset(this);
                HyperStatsModule.refreshPointDisplay(this);
            } else {
                HyperStatsModule.restoreFromCurrentPreset(this); // restores Hyper Stats the blessing check removed
            }
        } catch (Exception e) {
            log.error("Could not restore Hyper Stats of reborn character " + getId(), e);
        }
        if (getPotentialMan().getActivePreset() != 0) {
            write(WvsContext.characterPotentialChangePreset(getPotentialMan().getActivePreset(), false));
        }
        try {
            RebirthModule.resetMatrixSlotEnhancementsForRebornCharacter(this);
        } catch (Exception e) {
            log.error("Could not reset stale Matrix slot enhancements of " + getId(), e);
        }

        sendUnionPacketForInitialLoadDone();

        write(FieldPacket.trunkDlg(TrunkDlg.loginSummary()));
        write(WvsContext.setMaplePoints(account.getNxPrepaid()));
        write(ShopDlg.shopCollectorInit(this)); // boss crystal price list, right after the Maple Points, as GMS

        if (getJobHandler() == null) {
            var jobHandler = JobManager.getJobById(getJob(), this);
            setJobHandler(jobHandler);
        }

        Events.onWarp(this, getField(), getField());

        if (getAndroid() != null && !getAndroid().hasObjectId()) {
            getField().spawnLife(getAndroid(), null);
        }

        updateCooltimeBuffs();
        if (!isInit()) {
            try {
                RelogBuffMemory.onLogin(this);
            } catch (RuntimeException e) {
                log.warn(String.format("Character %d: kept buffs not restored at login", getId()), e);
            }
        }

        write(WvsContext.powerCrystalInfo(getInventoryByType(ETC).getItems().stream().filter(it -> it.getPowerCrystalInfo() != null).collect(Collectors.toList())));
        write(WvsContext.emptyBossRewardStorage()); // no party reward distribution here, so it stays empty
    }

    /**
     * The new-quest alert (quest-ex 1099 "qid=N") over the character's head stays until the client says it was seen.
     * One naming a quest that isn't in progress any more (finished, dropped, or from before an update) can't be opened
     * and never clears: it is cleared on login.
     */
    private void clearStaleQuestAlert() {
        String alert = getScriptManager().getQRValue(QuestConstants.QUEST_ALERT, "qid");
        if (alert == null || alert.isEmpty()) {
            return;
        }
        try {
            if (getQuestManager().hasQuestInProgress(Integer.parseInt(alert.trim()))) {
                return;
            }
        } catch (NumberFormatException ignored) {
            // not a quest id: clear it
        }
        ClientRecordHandler.setQuestEx(this, QuestConstants.QUEST_ALERT, "");
    }

    public void login() {
        applyNewDayUponLogin(); // Dailies Reset if character wasn't online
        getAccount().applyCompletedAccountQuests(this);
        Home.shareFinishedTutorial(this); // the Home is the account's
        getQuestManager().withRecordsHeld(() -> LevelUnlockModule.check(this)); // Inner Ability, 5th job and Legion unlock without their quests
        MapleAchievements.sendLogin(this); // the v271 character data carries no achievement block
        HexaModule.onLogin(this); // HEXA Matrix costs
        getQuestManager().withRecordsHeld(() -> UnionArtifactModule.onLogin(this));
        WorldMapTravel.sync(this);
        clearStaleQuestAlert();
        ClassQuestSetupModule.onLogin(this); // job advancement quests reachable for classes created past their tutorial
        HoYoungSkillFix.onLogin(this); // Ho Young's 1st job skills and trimmed SP
        OnboardingModule.onLogin(this); // a welcome on the first login
        net.swordie.ms.client.character.items.InverseCodex.onLogin(this); // the codex's daily anti-magic loss
        TutorialModule.onLogin(this);
        DailyGiftModule.onLogin(this); // the Daily Gift calendar
        ItemCollectionModule.onLogin(this);
        write(RingPolish.tablePacket(RingPolish.table())); // the Polish Special Skill Ring rows
        PlusGiftBoxes.onLogin(this); // stage boxes for levels reached before
        ServerEvents.tellGifts(this); // gifts of burns it hasn't heard about
        MaxSlotsModule.onLogin(this); // extra storage slots
        BurningSkills.sync(this);
        BurningModule.onLogin(this); // the start greeting of a burn begun at character select
        ChallengerWorld.onLogin(this);
        ChallengerMissions.onLogin(this);
        NewRecruitMissions.onLogin(this); // 600560/600561 for the client-side New Recruit window
        ItemBurningPlus.sync(this); // 102992 start=0 lets 1798 open
        UltimaEvent.sync(this); // the Ultima windows' records
        NewPlayerModule.onLogin(this); // rested EXP
        ProgressionLog.onLogin(this);
        EarStyle.syncRecord(this); // ears saved before the ear record was written
        Zero.onLogin(this); // both forms' max HP for the level, AP put into Max MP comes back
        TestCharacterKit.onLogin(this); // a character !allclasses made

        initBlacklist();
    }

    private void initBlacklist() {
        var acc = getAccount();
        write(WvsContext.blackList(BlackListTabType.Individual, BlackListResult.EncodeBlackListView, null,
                BlackListModule.getIndividualBlackList(acc)));
        write(WvsContext.blackList(BlackListTabType.Guild, BlackListResult.EncodeBlackListView, null,
                BlackListModule.getGuildBlackList(acc)));
    }

    public boolean hasChrBlacklisted(int chrId) {
        var acc = getAccount();
        return acc.hasChrBlacklisted(chrId);
    }

    /** The Legion rank into the rank record, which keeps its other keys. */
    public void sendUnionRankRecord() {
        QuestManager qm = getQuestManager();
        if (!qm.hasQuestCompleted(QuestConstants.UNION_START_QUEST)) {
            return;
        }
        Quest q = qm.getQuestById(QuestConstants.UNION_RANK);
        if (q == null) {
            q = QuestData.createQuestFromId(QuestConstants.UNION_RANK);
            qm.addQuest(q);
        }
        Union.putRankRecord(q, Union.RANK_RECORD_KEY, getUnion().getUnionRank());
        write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    /** At login, as GMS v272: UNION_PRESETS (the old boards), then the Legion stats, with or without a Legion. */
    private void sendUnionPacketForInitialLoadDone() {
        Union union = getUnion();
        write(CUIHandler.unionPresets(union));
        write(CUIHandler.unionStatResult(UnionStatResult.info(union, this, union.getLegionPoints())));

        QuestManager qm = getQuestManager();
        if (qm.hasQuestCompleted(QuestConstants.UNION_START_QUEST)) {
            sendUnionRankRecord();
            // the Legion Coin display (the shop and the Legion window read it) shows the Legion's real coin count
            Quest coinQuest = qm.getOrCreateQuestById(QuestConstants.UNION_COIN);
            coinQuest.setProperty("point", union.getUnionCoin());
            write(WvsContext.message(MessagePacket.questRecordExMessage(coinQuest)));
            if (getUnionRaid() != null && union.isEligibleUnionChar(this)) {
                // coins the attackers earned while away, then the unclaimed count and the coins-full timer
                getUnionRaid().updateTotalDamageDone(this, true);
                getUnionRaid().sendCoinState(this, true);
            }
        }
        union.updateUnionBonuses(this);
        net.swordie.ms.client.character.union.ChampionModule.onLogin(this); // Legion Champions (quest records, insignia)
    }

    /**
     * GMS turns the buff rule on before the SET_FIELD of every boss waiting room and off before the first field outside
     * the run (its instance).
     */
    private void updateFieldBuffRule(Field toField, boolean sameFieldReload) {
        if (sameFieldReload) {
            return;
        }
        if (FieldConstants.isBossWaitingRoom(toField.getInfo())) {
            fieldBuffRuleOn = true;
            write(FieldBuffRulePacket.rule(true));
        } else if (fieldBuffRuleOn && toField.getInstance() == null) {
            fieldBuffRuleOn = false;
            write(FieldBuffRulePacket.rule(false));
        }
    }

    public Set<Life> removeLifesFromCurrentField() {
        Set<Life> removedLifes = new HashSet<>();

        if (getField() == null) {
            return removedLifes;
        }

        removedLifes.addAll(removeFamiliars());
        removedLifes.addAll(removeSummons());
        removedLifes.add(removeAndroid());
        removePets();
        removeDragon();
        removeHaku();
        removeAffectedAreas();
        removeWreckages();
        removedLifes.remove(null);

        return removedLifes;
    }

    private void removeAffectedAreas() {
        TemporaryStatManager tsm = getTemporaryStatManager();
        for (AffectedArea aa : new HashSet<>(tsm.getAffectedAreas())) {
            tsm.removeStatsBySkill(aa.getSkillID());
            getField().removeLife(aa);
        }
        tsm.getAffectedAreas().clear();
    }

    private void removePets() {
        // Pets don't actually get added to the field's life
        for (Pet pet : new HashSet<>(getPets())) {
            // kinda hacky, but meh
            pet.setField(getField());
            pet.broadcastLeavePacket();
            pet.setField(null);
        }
    }

    private Life removeAndroid() {
        var android = getAndroid();
        if (android != null) {
            getField().removeLife(android);
        }
        return android;
    }

    private Life removeDragon() {
        var isEvan = getJobHandler() instanceof Evan;
        var dragon = getDragon();
        if (isEvan && dragon != null) {
            getField().removeLife(dragon);
        }
        return dragon;
    }

    private Life removeHaku() {
        var isKanna = getJobHandler() instanceof Kanna;
        Life haku = null;
        if (isKanna) {
            haku = ((Kanna) getJobHandler()).getHaku();
            if (haku != null) {
                getField().removeLife(haku);
            }
        }
        return haku;
    }

    private Set<Life> removeFamiliars() {
        Set<Life> myFamiliars = new HashSet<>();
        List<Familiar> familiarList = new ArrayList<>();
        for (var familiar : new HashSet<>(getField().getFamiliarsByChrId(getId()))) {
            if (familiar.hasChrAsOwner(this)) {
                getField().removeFamiliar(familiar);
                myFamiliars.add(familiar);
                familiarList.add(familiar);
            }
        }
//		getField().broadcastPacket(CFamiliar.familiarEnterField(familiarList, false, false));
        return myFamiliars;
    }

    private Set<Life> removeSummons() {
        // as GMS: leave type 4, and none of the summon's own end effects; it comes along or its buff ends
        return new HashSet<>(removeSummons(LeaveType.CHANGE_FIELD));
    }

    /** Takes the character's summons off the field without ending them (their time and stats stay). */
    Set<Summon> removeSummons(LeaveType leaveType) {
        Set<Summon> mySummons = new HashSet<>();
        var field = getField();
        var fieldSummons = new HashSet<>(field.getSummons());
        // also includes NW's bats
        for (var summon : fieldSummons) {
            if (summon.hasChrAsOwner(this)) {
                field.broadcastPacket(Summoned.summonedRemoved(summon, leaveType));
                field.removeLife(summon.getObjectId());
                summon.resetObjectId();
                mySummons.add(summon);
            }
        }
        return mySummons;
    }

    private void removeWreckages() {
        for (var wreckage : new HashSet<>(getField().getWreckageByChrId(getId()))) {
            getField().removeLife(wreckage);
        }
    }

    private void initCharInNewField(Field toField, Portal portal, boolean characterData, boolean fromField) {
        setField(toField);
        setChair(null);
        if (portal != null) {
            getAvatarData().getCharacterStat().setPortal(portal.getId());
            setPosition(new Position(portal.getX(), portal.getY()));
        } else {
            getAvatarData().getCharacterStat().setPortal(0);
            setPosition(new Position(0, 0));
        }

        initFriendStatus();

        if (fromField) {
            FieldEntryStates.sendBeforeSetField(this);
        }
        statChangePoint.set(0);
        if (characterData) {
            ChallengerWorld.syncWorldPassive(this);
            rebuildAvatarLook();
            // GMS's character data carries the event's base skill (80004164) and none of the 17 row skills. The rows
            // come from the event table, and owning them makes the client apply every bonus twice, so they are taken
            // off before SET_FIELD and the base skill is put on.
            UltimaTraining.ensureBaseSkill(this);
            UltimaTraining.stripEventSkills(this);
        }
        write(Stage.setField(this, toField, getChannel(), false, 0, characterData, hasBuffProtector(),
                (byte) (portal != null ? portal.getId() : 0), false, 100, null, false, -1));
        if (characterData) {
            // the boss window resolves its clear records through this table
            write(UserLocal.bossClearRecordTable(BossClearRecords.recordIds()));
        } else {
            FieldEntryStates.sendMapleRelay(this, toField.getId());
        }
        FieldEntryStates.send(this);
        FieldEntryStates.sendQuestsArrived(this);
        SixthJobSkills.onFieldEnter(this, toField);
        DeathPenaltyModule.onFieldEnter(this);
        ColoringPrism.refreshLook(this); // before others get this look
        WeaponMotion.refreshLook(this);
        ItemEffectSetting.refreshLook(this);
        toField.addChar(this);
        BypassKeys.sendExpiry(this, BypassKeys.expire(this));
        CombatPower.askClientAfterEntry(this);
    }

    private final ClientFieldLoad clientFieldLoad = new ClientFieldLoad();

    /** Runs the task when the client reports its map loaded (In 266), or after {@link #CLIENT_FIELD_LOAD_WAIT_MS} if it never does. */
    private void runAfterClientFieldLoad(Runnable task) {
        if (clientFieldLoad.await(task)) {
            EventManager.addEvent(this::onClientFieldLoaded, CLIENT_FIELD_LOAD_WAIT_MS);
        }
    }

    public void onClientFieldLoaded() {
        clientFieldLoad.loaded();
    }

    private static final int CLIENT_FIELD_LOAD_WAIT_MS = 3000;

    private void removeFromCurrentFieldAndCheckForInstance() {
        var currentField = getField();
        currentField.removeChar(this);

        var toChannelField = currentField.isChangeToChannelOnLeave();
        if (toChannelField) {
            if (getInstance() != null) {
                getInstance().clear();
            }
            setInstance(null);
        }
    }

    /**
     * A warp to a map outside the instance ends the instance for this character: its lobby (forced return), a map
     * its helper doesn't use, or (GM warps) any map the instance hasn't loaded.
     */
    private boolean leavesInstanceAt(Instance instance, int fieldId) {
        if (instance.getEnterFieldId() == HyperBlink.FIELD && fieldId != HyperBlink.FIELD) {
            return true;
        }
        if (instance.getEnterFieldId() == BlueberryFarm.FARM && fieldId != BlueberryFarm.FARM) {
            return true; // a character's own farm: any other map is outside it
        }
        var helper = net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory.getHelperByInstance(instance);
        if (helper != null && !helper.usesField(fieldId)) {
            return true;
        }
        // the entry map is never outside the instance: story maps (993060011, Moonbridge) are their own forcedReturn,
        // and the first warp in comes before the instance has loaded that map
        return !instance.getFields().containsKey(fieldId) && fieldId != instance.getEnterFieldId()
                && (fieldId == instance.getForcedReturn() || gmWarp);
    }

    private boolean gmWarp;

    /** A GM warp (!warpmap and the like): leaves the current instance unless the instance has that map. */
    public void warpAsGm(int fieldId) {
        warp(getOrCreateFieldForGmWarp(fieldId));
    }

    /** {@link #getOrCreateFieldByCurrentInstanceType} for GM warps: see {@link #warpAsGm}. */
    public Field getOrCreateFieldForGmWarp(int fieldId) {
        gmWarp = true;
        try {
            return getOrCreateFieldByCurrentInstanceType(fieldId);
        } finally {
            gmWarp = false;
        }
    }

    private Field getChannelFieldIfFieldIsNeverInstanced(Field toField) {
        // Check if toField is a 'never instanced field', if so Clear Instance only for Chr and set the toField to channel instance
        if (FieldConstants.isNeverInstancedField(toField.getId()) && getInstance() != null) {
            // getInstance().clearForChr(this);
            getInstance().removeChar(this, false);
            toField = getOrCreateFieldByCurrentInstanceType(toField.getId()); // now grabs channel's field instead of instance field
        } else if (getInstance() != null && toField.getInstance() == null) {
            // a channel map: the character leaves the instance (its timers, death count and helper stop for them)
            getInstance().removeChar(this, false);
        }
        return toField;
    }

    private void initFriendStatus() {
        for (Friend f : getFriends()) {
            Char friendChr = getWorld().getCharByID(f.getFriendID());
            if (friendChr != null) {
                f.setChr(friendChr);
                var otherFriendChar = friendChr.getFriendByCharID(getId());
                if (otherFriendChar != null) {
                    otherFriendChar.setChr(this);
                }
            }
            if (!f.isPending()) {
                f.setFlag(friendChr != null
                        ? FriendFlag.FriendOnline
                        : FriendFlag.FriendOffline);
            }
        }
        for (Friend f : getUser().getFriends()) {
            User friendAcc = getWorld().getUserById(f.getFriendAccountID());
            if (friendAcc != null && friendAcc.getCurrentChr() != null) {
                f.setChr(friendAcc.getCurrentChr());
                var otherAccFriend = friendAcc.getFriendByUserID(getAccount().getId());
                if (otherAccFriend != null) {
                    otherAccFriend.setChr(this);
                }
            }
            if (!f.isPending()) {
                f.setFlag(friendAcc != null
                        ? FriendFlag.AccountFriendOnline
                        : FriendFlag.AccountFriendOffline);
            }
        }
    }

    public int getCurrentLevelExpRate() {
        // the rate depends on the level (EXP curve), so it's refreshed whenever the level changed, however it changed
        // (level up, rebirth, a GM setting the level, ...)
        if (currentExpRate == 0
                || currentExpRateLevel != BlueberryFarm.expLevel(getLevel(), BlueberryFarm.isFarm(getField()))) {
            updateExpRate();
        }

        return currentExpRate;
    }

    public void updateExpRate() {
        // Lv. 279 at most in the Blueberry Farm
        currentExpRateLevel = BlueberryFarm.expLevel(getLevel(), BlueberryFarm.isFarm(getField()));
        currentExpRate = MobExpConstants.getRateForCharacterLevel(currentExpRateLevel,
                ServerFeatures.forCharacter(this));
        int server = net.swordie.ms.constants.ServerRates.getExpRate();
        if (botExpRate > 0 && server > 0 && botExpRate != server) {
            // a test bot's own rate: the level's rate scaled by its rate against the server's
            currentExpRate = (int) Math.max(1, Math.min(Integer.MAX_VALUE,
                    Math.round((double) currentExpRate * botExpRate / server)));
        }
    }

    /** A journey bot's own monster EXP rate in place of the server's (0: the server's; never set for players). */
    private int botExpRate;

    public void setBotExpRate(int rate) {
        botExpRate = Math.max(0, rate);
        currentExpRate = 0; // worked out again at the next kill
    }

    public int getBotExpRate() {
        return botExpRate;
    }

    public Set<Summon> getSummons() {
        Set<Summon> summons = new HashSet<>();
        TemporaryStatManager tsm = getTemporaryStatManager();
        for (Option option : tsm.getOptions(IndieSummon)) {
            if (option.summon != null) { // some IndieSummon stats carry no summon object (Lara's Manifestation)
                summons.add(option.summon);
            }
        }
        return summons;
    }

    public World getWorld() {
        if (getClient() == null) {
            return null;
        }
        return getClient().getWorld();
    }

    /**
     * Adds a given amount of exp to this Char. Immediately checks for level-up possibility, and
     * sends the updated
     * stats to the client. Allows multi-leveling.
     *
     * @param amount The amount of exp to add.
     */
    public void addExp(long amount) {
        ExpIncreaseInfo eii = new ExpIncreaseInfo();
        eii.setLastHit(true);
        eii.setIncEXP(amount);
        addExp(amount, eii);
    }

    /**
     * Adds exp to this Char. Will calculate the extra exp gained from buffs and the exp rate of the server.
     * Also takes an argument to show this info to the client. Will not send anything if this argument (eii) is null.
     *
     * @param amount The amount of exp to add
     * @param eii    The info to send to the client
     */
    public void addExp(long amount, ExpIncreaseInfo eii) {
        mutating(() -> addExpLocked(amount, eii));
    }

    /** A quest's EXP: GMS v272 sends the stats first, then the EXP message with its quest flag set. */
    public void addQuestExp(long amount) {
        addExp(amount, questExpInfo(amount));
    }

    private static ExpIncreaseInfo questExpInfo(long amount) {
        ExpIncreaseInfo eii = new ExpIncreaseInfo();
        eii.setLastHit(true);
        eii.setOnQuest(true);
        eii.setIncEXP(amount);
        return eii;
    }

    /**
     * EXP no EXP rate raises, the exact amount: a Hyper Blink mission's level reward (GMS v272 sends its level-ups
     * with exp=0 under the hat's EXP bonus) and the Extreme Growth Potion. Burning's extra levels still apply.
     */
    public void addExactExp(long amount, boolean showMessage) {
        if (amount <= 0) {
            return;
        }
        ExpIncreaseInfo eii = null;
        if (showMessage) {
            eii = new ExpIncreaseInfo();
            eii.setLastHit(true);
            eii.setIncEXP(amount);
        }
        ExpIncreaseInfo info = eii;
        mutating(() -> gainExp(amount, info, true));
    }

    private void mutating(Runnable change) {
        if (!HeroicRules.type(this).isHeroic()) {
            change.run();
            return;
        }
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {
            change.run();
        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    private void addExpLocked(long amount, ExpIncreaseInfo eii) {
        if (amount <= 0) {
            return;
        }
        long incExp = eii == null ? amount : eii.getIncEXP();
        // the Blueberry Farm applies no EXP buff effects
        long extraExpPct = (getTotalStat(BaseStat.expR) - 100L) + ShinePass.bonusExpPct(this);
        long expFromExtraExpR = BlueberryFarm.isFarm(getField()) ? 0
                : (long) (incExp * (extraExpPct / 100D)); // int capped big gains
        if (eii != null) {
            eii.setIndieBonusExp(Util.maxInt(expFromExtraExpR));
        }
        gainExp(amount + expFromExtraExpR, eii, true);
    }

    /**
     * Levels up once with exactly the EXP the level takes, as GMS v272's job story skip gives each level: the level's
     * block, its stats, then the EXP as a quest's; no EXP bonus and no Burning extra level.
     */
    public void gainOneLevel() {
        int level = getLevel();
        if (level >= GameConstants.MAX_CHAR_LEVEL || level >= GameConstants.charExp.length) {
            return;
        }
        long needed = Math.max(0, GameConstants.charExp[level] - getAvatarData().getCharacterStat().getExp());
        mutating(() -> gainExp(needed, questExpInfo(needed), false));
    }

    /** A quest's EXP message (GMS v272: onQuest set) follows the stats; a monster's comes before them. */
    private void gainExp(long amount, ExpIncreaseInfo eii, boolean burningLevels) {
        int level = getLevel();
        int startLevel = level;
        CharacterStat cs = getAvatarData().getCharacterStat();
        long curExp = cs.getExp();
        if (level >= GameConstants.charExp.length) {
            return;
        }
        long newExp = curExp + amount;
        Map<Stat, Object> stats = new HashMap<>();
        levelUpStats = stats;
        try {
            while (level < GameConstants.MAX_CHAR_LEVEL && newExp >= GameConstants.charExp[level]) {
                newExp -= GameConstants.charExp[level];
                gainLevel(stats, level == startLevel);
                level++;
                // Burning: extra levels (Hyper Burning MAX +4, Burning Beyond +1); the EXP left over stays as it is
                int extra = burningLevels ? BurningModule.getExtraLevels(this, level) : 0;
                for (int i = 0; i < extra; i++) {
                    gainLevel(stats, false);
                    level++;
                }
                // GMS v272 shows the level-up to the others only (no local effect on GMS)
                Field field = getField();
                if (field != null) {
                    field.broadcastPacket(UserRemote.effect(getId(), Effect.levelUpEffect()), this);
                }
                heal(getMaxHP(), false, false, 0, stats);
                healMP(getMaxMP(), 0, stats);

                getAvatarData().getCharacterStat().setLastLevelObtainedTime(FileTime.currentTime()); // used for rankings. to ensure the first max lv stays first by comparing level time
            }
        } finally {
            levelUpStats = null;
        }
        if (stats.containsKey(Stat.ap)) {
            stats.put(Stat.ap, (short) getStat(Stat.ap));
        }
        if (stats.containsKey(Stat.sp)) {
            stats.put(Stat.sp, JobConstants.isExtendSpJob(getJob()) ? cs.getExtendSP() : (short) cs.getSp());
        }
        cs.setExp(newExp);
        stats.put(Stat.exp, newExp);
        boolean messageFirst = eii != null && !eii.isOnQuest();
        if (messageFirst) {
            write(WvsContext.message(MessagePacket.incExpMessage(eii)));
        }

        // ensure that exp is 0 at lv300, and thus won't affect ranking results
        if (level >= GameConstants.MAX_CHAR_LEVEL) {
            cs.setExp(0L);
            stats.put(Stat.exp, 0L);
        }
        write(WvsContext.statChanged(this, stats));
        if (eii != null && !messageFirst) {
            write(WvsContext.message(MessagePacket.incExpMessage(eii)));
        }
        onExperienceLevelUp(startLevel, level, false);
    }

    /**
     * One level of an EXP level-up, with what GMS v272 sends for each level: the level record, Auto-Assign's AP then
     * its SP, the level-up minute (first level only), the Contents Guide rewards, the highest Combat Power and the
     * Honor EXP. The stats themselves go out once after the last level.
     */
    private void gainLevel(Map<Stat, Object> stats, boolean first) {
        addStat(Stat.level, 1);
        stats.put(Stat.level, getStat(Stat.level));
        readyLevelUpShockwave();
        if (getJobHandler() != null) {
            getJobHandler().handleLevelUp();
        }
        LevelUpRecords.sendLevelRecord(this);
        AutoAbilityModule.onLevelUp(this);
        AutoSkillPointModule.onLevelUp(this);
        if (first) {
            LevelUpRecords.sendLastTime(this);
        }
        ContentsGuideRewards.send(this);
        ActivityPoints.onLevelUp(this);
        LevelUpRecords.addHonor(this);
    }

    /**
     * Sets the level at once (GM and test jumps): every level's job stats, then one STAT_CHANGED with EXP 0, as one
     * EXP level-up step sends; the client plays its level-up on each STAT_CHANGED that raises the level (272
     * 0x145fef260), so a jump of hundreds of levels plays it once. The others see one level-up, the player none.
     * The level record, the Honor EXP and what follows a level-up (Legion, achievements, medals, Auto-Assign) come
     * once for the whole jump.
     */
    public void jumpToLevel(int target) {
        int startLevel = getLevel();
        int level = startLevel;
        int end = Math.min(target, GameConstants.MAX_CHAR_LEVEL);
        if (end <= level) {
            return;
        }
        Map<Stat, Object> stats = new HashMap<>();
        int honor = 0;
        levelUpStats = stats;
        try {
            // the live level, not a count: a map script can level the character at the same time (a tutorial skip)
            for (int steps = 0; getLevel() < end && steps < GameConstants.MAX_CHAR_LEVEL; steps++) {
                addStat(Stat.level, 1);
                readyLevelUpShockwave();
                getOrCreateJobHandler().handleLevelUp();
                honor += LevelUpRecords.honorFor(getLevel());
            }
        } finally {
            levelUpStats = null;
        }
        level = getLevel();
        stats.put(Stat.level, getStat(Stat.level));
        getAvatarData().getCharacterStat().setExp(0L);
        stats.put(Stat.exp, 0L);
        write(WvsContext.statChanged(this, stats));
        if (getField() != null) {
            getField().broadcastPacket(UserRemote.effect(getId(), Effect.levelUpEffect()), this);
        }
        LevelUpRecords.sendLevelRecord(this);
        if (honor > 0) {
            addHonorExp(honor);
        }
        onExperienceLevelUp(startLevel, level);
    }

    /** The stats of the EXP level-up in progress, which {@link Job#handleLevelUp} adds to instead of sending; else null. */
    public Map<Stat, Object> getLevelUpStats() {
        return levelUpStats;
    }

    /** Shared notifications and milestone hooks after committed level/AP/SP changes. */
    void onExperienceLevelUp(int startLevel, int level) {
        onExperienceLevelUp(startLevel, level, true);
    }

    /** @param autoAssign run Auto-Assign once for all the levels (an EXP level-up runs it per level) */
    private void onExperienceLevelUp(int startLevel, int level, boolean autoAssign) {
        Events.onLevelUp(this, startLevel, level, autoAssign);
    }

    /**
     * Adds a given amount of exp to this Char, however it does not display the Exp Message.
     * Immediately checks for level-up possibility, and sends the updated
     * stats to the client. Allows multi-leveling.
     *
     * @param amount The amount of exp to add.
     */
    public void addExpNoMsg(long amount) {
        addExp(amount, null);
    }

    public void addTraitExp(Stat traitStat, int amount) {
        addTraitExp(Map.of(traitStat, amount));
    }

    public void addTraitExp(Stat traitStat, int amount, boolean countsToDayLimit) {
        addTraitExp(Map.of(traitStat, amount), countsToDayLimit);
    }

    public void addTraitExp(Map<Stat, Integer> gains) {
        addTraitExp(gains, true);
    }

    /** One stat update and one message for all the traits that gained. */
    public void addTraitExp(Map<Stat, Integer> gains, boolean countsToDayLimit) {
        Map<Stat, Object> stats = new HashMap<>();
        Map<Stat, Integer> given = new LinkedHashMap<>();
        gains.forEach((traitStat, amount) -> {
            int room = GameConstants.MAX_TRAIT_EXP - getStat(traitStat);
            int gained = Math.min(amount, room);
            if (gained > 0) {
                addStat(traitStat, gained);
                stats.put(traitStat, getStat(traitStat));
                given.put(traitStat, gained);
            }
        });
        if (given.isEmpty()) {
            return;
        }
        stats.put(Stat.dayLimit, getAvatarData().getCharacterStat().getNonCombatStatDayLimit());
        write(WvsContext.statChanged(this, stats));
        write(WvsContext.message(MessagePacket.incNonCombatStatEXPMessage(given, countsToDayLimit)));
        given.forEach((traitStat, amount) ->
                MapleAchievements.onTraitExp(this, traitStat, amount));
    }

    /**
     * Writes a packet to this Char's client.
     *
     * @param outPacket The OutPacket to write.
     */
    public ActorView getActorView() {
        return actorView;
    }

    private void writeActors(OutPacket outPacket) {
        synchronized (actorView) {
            if (actorView.admit(this, outPacket)) {
                getClient().write(outPacket);
            }
        }
    }

    public void write(OutPacket outPacket) {
        if (getClient() != null) {
            if (ActorView.concerns(outPacket)) {
                writeActors(outPacket);
            } else {
                getClient().write(outPacket);
            }
            // Client.write completes CharacterData initialization before releasing field chat.
            if (outPacket.getHeader() == OutHeader.SET_FIELD.getValue() && !isInCashShop()) {
                FieldChatMessage message;
                while ((message = pendingFieldChatMessages.poll()) != null) {
                    chatMessage(message.type(), message.text());
                }
            }
        }
    }

    public ExpIncreaseInfo getExpIncreaseInfo() {
        return new ExpIncreaseInfo();
    }

    public WildHunterInfo getWildHunterInfo() {
        if (wildHunterInfo == null && JobConstants.isWildHunter(getJob())) {
            wildHunterInfo = new WildHunterInfo();
        }
        return wildHunterInfo;
    }


    public void setWildHunterInfo(WildHunterInfo wildHunterInfo) {
        this.wildHunterInfo = wildHunterInfo;
    }

    public ZeroInfo getZeroInfo() {
        return getAvatarData().getZeroInfo();
    }

    public void setZeroInfo(ZeroInfo zeroInfo) {
        if (this.getAvatarData() != null) {
            this.getAvatarData().setZeroInfo(zeroInfo);
        }
    }

    public int getWpCoin() {
        if (getAvatarData() == null || getAvatarData().getZeroInfo() == null) {
            return 0;
        }
        return getAvatarData().getZeroInfo().getWpCoin();
    }

    public void setWpCoin(int wpCoin) {
        if (this.getAvatarData() != null && this.getAvatarData().getZeroInfo() != null) {
            this.getAvatarData().getZeroInfo().setWpCoin(wpCoin);
        }
    }

    public void addWpCoin(int addAmount) {
        setWpCoin(getWpCoin() + addAmount);
        updateWpCoin();
    }

    public void deductWpCoin(int deductAmount) {
        setWpCoin(getWpCoin() - Math.abs(deductAmount));
        updateWpCoin();
    }

    public void updateWpCoin() {
        write(WvsContext.zeroWp(getWpCoin()));
    }

    public int getNickItem() {
        Quest title = getQuestManager().getQuestById(QuestConstants.ACTIVE_TITLE_RECORD);
        if (title != null) {
            String value = title.getQRValue();
            return value == null || value.isEmpty() || !value.chars().allMatch(Character::isDigit) ? 0 : Integer.parseInt(value);
        }
        Quest legacy = getQuestManager().getQuestById(QuestConstants.ACTIVE_TITLE_QUEST_ID);
        return legacy == null ? 0 : legacy.getIntProperty("nickItem");
    }

    /** The worn medal's item id (the anvilled look when it has one), 0 without a medal. */
    public int getMedalItemId() {
        Equip medal = (Equip) getEquippedInventory().getFirstItemByBodyPart(BodyPart.Medal);
        if (medal == null) {
            return 0;
        }
        return medal.getAnvilId() == 0 ? medal.getItemId() : medal.getAnvilId();
    }

    /** A title change as GMS answers it: the title items sent again, 0, the record, then a stat change point, and a second one when a title is worn. */
    public void wearTitle(int nickItem) {
        int previous = getNickItem();
        boolean atFieldEntry = System.currentTimeMillis() - getLastFieldSwitchTime() < TITLE_FIELD_ENTRY_MS;
        Item next = nickItem == 0 ? null : getInstallInventory().getItemByItemID(nickItem);
        if (!atFieldEntry) {
            TitleActivation.sendRecords(this, nickItem, next);
        }
        Item old = previous == 0 ? null : getInstallInventory().getItemByItemID(previous);
        if (old != null) {
            setNickItemQuietly(0);
            write(WvsContext.inventoryRefresh((short) old.getBagIndex(), old));
        }
        setNickItemQuietly(nickItem);
        if (next != null) {
            write(WvsContext.inventoryRefresh((short) next.getBagIndex(), next));
        }
        write(WvsContext.nickSkillExpired(false));
        write(WvsContext.nickItemChanged(previous, nickItem));
        setNickItem(nickItem);
        initBaseStats();
        write(WvsContext.statChangePoint(this, nextStatChangePoint()));
        if (nickItem != 0) {
            write(WvsContext.statChangePoint(this, nextStatChangePoint()));
        }
        TitleActivation.syncPreset(this);
        if (atFieldEntry) {
            TitleActivation.sendEntryDate(this);
        }
    }

    private void setNickItemQuietly(int nickItem) {
        QuestManager qm = getQuestManager();
        Quest title = qm.getQuestById(QuestConstants.ACTIVE_TITLE_RECORD);
        if (title == null) {
            title = new Quest(QuestConstants.ACTIVE_TITLE_RECORD, QuestStatus.Started);
            qm.getQuests().put(QuestConstants.ACTIVE_TITLE_RECORD, title);
        }
        title.setQrValue(String.valueOf(nickItem));
    }

    public void setNickItem(int nickItem) {
        QuestManager qm = getQuestManager();
        Quest title = qm.getQuestById(QuestConstants.ACTIVE_TITLE_RECORD);
        if (title == null) {
            title = new Quest(QuestConstants.ACTIVE_TITLE_RECORD, QuestStatus.Started);
            qm.getQuests().put(QuestConstants.ACTIVE_TITLE_RECORD, title);
        }
        title.setQrValue(String.valueOf(nickItem));
        qm.sendRecord(title);
    }

    public void setDamageSkin(int itemID) {
        DamageSkinSaveData dssd = getDamageSkinByItemId(itemID);
        if (dssd != null) {
            DamageSkinSaveData applied = new DamageSkinSaveData(dssd.getDamageSkinID(), itemID, false,
                    StringData.getItemStringById(itemID));
            applied.setDateExpire(dssd.getDateExpire());
            setDamageSkin(applied);
        }
    }

    public void setDamageSkin(DamageSkinSaveData damageSkin) {
        this.damageSkin = damageSkin;
    }

    public DamageSkinSaveData getDamageSkin() {
        if (damageSkin == null) {
            return DamageSkinSaveData.DEFAULT_SKIN;
        }
        return damageSkin;
    }

    public DamageSkinSaveData getPremiumDamageSkin() {
        if (premiumDamageSkin == null) {
            return DamageSkinSaveData.DEFAULT_SKIN;
        }
        return premiumDamageSkin;
    }

    public DamageSkinSaveData getActiveDamageSkin() {
        DamageSkinSaveData ds = getDamageSkin();
        DamageSkinSaveData pds = getPremiumDamageSkin();
        // unset skins hold -1 (DamageSkinSaveData(true)), not 0
        if (pds != null && pds.getDamageSkinID() > 0) {
            return pds;
        }
        DamageSkinSaveData unit = getUnitDamageSkin();
        if (unit != null) {
            return unit;
        }
        if (ds != null && ds.getDamageSkinID() > 0) {
            return ds;
        }
        return DamageSkinSaveData.DEFAULT_SKIN;
    }

    /**
     * The skin in the separate slot (an MVP skin), or null. A Consume skin item an older build put there is ignored:
     * the client never puts those in that slot and won't store a skin while the slot is in use.
     */
    public DamageSkinSaveData getUnitDamageSkin() {
        int itemId = getAvatarData().getCharacterStat().getUnitDamageSkinItem();
        if (!DamageSkinConstants.isSeparateSlotSkinItem(itemId)) {
            return null;
        }
        int skinId = unitDamageSkinIdOf(itemId);
        return skinId < 0 ? null : new DamageSkinSaveData(skinId, itemId, false, StringData.getItemStringById(itemId));
    }

    /** The skin an item applies as the unit damage skin (Item.wz info/damageSkinID), -1 for none. */
    public static int unitDamageSkinIdOf(int itemId) {
        ItemInfo ii = itemId == 0 ? null : ItemData.getItemInfoByID(itemId);
        return ii == null ? -1 : ii.getDamageSkinId();
    }

    public void setUnitDamageSkin(int itemId, FileTime appliedAt) {
        CharacterStat cs = getAvatarData().getCharacterStat();
        cs.setUnitDamageSkinItem(itemId);
        cs.setUnitDamageSkinTime(appliedAt);
    }

    /** Takes the unit skin off: it shows ahead of the regular skin, so a regular skin put on must clear it. */
    public void clearUnitDamageSkin() {
        setUnitDamageSkin(0, null);
    }

    public void setPremiumDamageSkin(DamageSkinSaveData premiumDamageSkin) {
        this.premiumDamageSkin = premiumDamageSkin;
    }

    public void setPremiumDamageSkin(int itemID) {
        DamageSkinSaveData dssd = getDamageSkinByItemId(itemID);
        if (dssd != null) {
            DamageSkinSaveData applied = new DamageSkinSaveData(dssd.getDamageSkinID(), itemID, false,
                    StringData.getItemStringById(itemID));
            applied.setDateExpire(dssd.getDateExpire());
            setPremiumDamageSkin(applied);
        }
    }

    private DamageSkinSaveData getDamageSkinByItemId(int itemId) {
        return getSavedDamageSkinByItemID(itemId);
    }

    public void setPartyInvitable(boolean partyInvitable) {
        this.partyInvitable = partyInvitable;
    }

    /**
     * Returns if this Char can be invited to a party.
     *
     * @return Whether or not this Char can be invited to a party.
     */
    public boolean isPartyInvitable() {
        return partyInvitable;
    }

    /**
     * Returns if this character is currently in its beta state.
     *
     * @return true if this Char is in a beta state.
     */
    public boolean isZeroBeta() {
        return getZeroInfo() != null && getZeroInfo().isZeroBetaState();
    }

    /**
     * Zero only.
     * Goes into Beta form if Alpha, and into Alpha if Beta.
     */
    public void swapZeroState(int leftFormTimeForce) {
        if (!(JobConstants.isZero(getJob())) || getZeroInfo() == null) {
            return;
        }
        List<Skill> formPassives = getSkills().stream()
                .filter(s -> Zero.isFormPassive(s.getSkillId())
                        && SkillConstants.isPassiveSkill_NoPsdSkillsCheck(s.getSkillId())) // as initBaseStats
                .toList();
        formPassives.forEach(this::removeFromBaseStatCache); // the form leaving: its own passives stop counting
        Map<Stat, Object> updatedStats = flipZeroForm();
        formPassives.forEach(this::addToBaseStatCache); // and the form coming in: its own start
        // a form's HP never shows above its own max (Alpha has Reinforce Body's Max HP, Beta doesn't)
        if (getHP() > getMaxHP()) {
            setStat(Stat.hp, getMaxHP());
            updatedStats.put(Stat.hp, getHP());
        }
        if (leftFormTimeForce >= 0 && leftFormTimeForce <= getMaxTimeForce()) {
            getZeroInfo().setSubMP(leftFormTimeForce);
        }
        write(WvsContext.zeroInfo(getZeroInfo()));
        write(WvsContext.statChanged(this, updatedStats));
    }

    private Map<Stat, Object> flipZeroForm() {
        ZeroInfo oldInfo = getZeroInfo().deepCopy();
        ZeroInfo currentInfo = getZeroInfo();
        CharacterStat cs = getAvatarData().getCharacterStat();
        int hpBefore = cs.getHp();
        int maxHpBefore = cs.getMaxHp();
        currentInfo.setZeroBetaState(!oldInfo.isZeroBetaState());
        currentInfo.setSubHP(cs.getHp());
        currentInfo.setSubMHP(cs.getMaxHp());
        currentInfo.setSubMP(cs.getMp());
        currentInfo.setSubMMP(cs.getMaxMp());
        setStat(Stat.hp, oldInfo.getSubHP());
        cs.setMaxHp(oldInfo.getSubMHP());
        cs.setMp(oldInfo.getSubMP());
        cs.setMaxMp(oldInfo.getSubMMP());
        Map<Stat, Object> updatedStats = new HashMap<>();
        if (cs.getHp() != hpBefore) {
            updatedStats.put(Stat.hp, cs.getHp());
        }
        if (cs.getMaxHp() != maxHpBefore) {
            updatedStats.put(Stat.mhp, cs.getMaxHp());
        }
        return updatedStats;
    }

    /** The client always enters a field as Alpha, so a Zero who left as Beta is put back to Alpha before its data goes out. */
    private void enterZeroAsAlpha() {
        if (JobConstants.isZero(getJob()) && isZeroBeta()) {
            flipZeroForm();
        }
    }

    /**
     * Initializes zero info with HP values.
     */
    public void initZeroInfo() {
        ZeroInfo zeroInfo = new ZeroInfo();
        CharacterStat cs = getAvatarData().getCharacterStat();
        AvatarLook zal = getAvatarData().getZeroAvatarLook();
        if (zal != null) {
            zeroInfo.setSubHP(cs.getHp());
            zeroInfo.setSubMHP(cs.getMaxHp());
            zeroInfo.setSubMP(cs.getMp());
            zeroInfo.setSubMMP(cs.getMaxMp());
            zeroInfo.setSubFace(zal.getEncodedFace()); // the client's ids, blends included
            zeroInfo.setSubHair(zal.getEncodedHair());
            zeroInfo.setSubSkin(zal.getSkin());
            zeroInfo.setMixHairBaseProb(zal.getMixHairPercent());
            zeroInfo.setMixBaseHairColor(zal.getHair() % 10); // get Hair Colour
            zeroInfo.setMixAddHairColor(zal.getMixedHairColor());
            setZeroInfo(zeroInfo);
        }
    }

    /**
     * @return
     */
    public void updateZeroInfo() {
        write(WvsContext.zeroInfo(getZeroInfo(), ZeroInfoFlag.all()));
        broadcastRemoteAvatarModified();
    }

    public ScriptManagerImpl getScriptManager() {
        return scriptManagerImpl;
    }

    /**
     * Adds a {@link Drop} to this Char.
     *
     * @param drop The Drop that has been picked up.
     */
    public boolean addDrop(Drop drop, boolean byPet) {
        return addDrop(drop, byPet, 0);
    }

    /** @param requestTick the tick of the pickup request this answers (its message carries it), 0 for none */
    public boolean addDrop(Drop drop, boolean byPet, int requestTick) {
        if (drop.blockFromPickup() || getLevel() < drop.getMinLevelToPickup()) {
            return false;
        }
        return drop.isMoney() ? addMoneyDrop(drop, byPet, requestTick) : addItemDrop(drop, byPet, requestTick);
    }

    private boolean addMoneyDrop(Drop drop, boolean byPet, int requestTick) {
        int additionalMoney = 0;
        int smallChange = 0;
        if(drop.getDropper() == null) {
            //Small Change
            if (getGuild() != null) {
                GuildSkill smallChangeSkill = getGuild().getSkillById(GuildSkillHandler.SMALL_CHANGE);
                SkillInfo si = smallChangeSkill == null || !HeroicGuildRules.allows(
                        HeroicRules.type(this), smallChangeSkill.getSkillID(), smallChangeSkill.getLevel())
                        ? null : SkillData.getSkillInfoOrLog(smallChangeSkill.getSkillID(), "guild skill");
                if (si != null) {
                    smallChange = si.getBaseStatValue(SkillStat.mesoG, smallChangeSkill.getLevel(), this).getRight();
                }
            }
            //Flat meso from skills (Spotting small change guild skill)
            additionalMoney += getTotalStat(BaseStat.mesoG);
            if (additionalMoney != 0) {
                drop.setMoney(drop.getMoney() + additionalMoney);
            }
        }

        addMoney(drop.getMoney(), !byPet);
        QuestManagerHandler.handleMoneyGain(getQuestManager(), drop.getMoney());
        if (drop.getDropper() == null) {
            MapleAchievements.onMobMesos(this, drop.getMoney());
        }
        write(WvsContext.message(MessagePacket.pickupAnswer(
                MessagePacket.dropPickupMessage(drop.getMoney() - smallChange, (short) smallChange), requestTick, byPet)));
        // GMS: the meso gain for the client's meso trackers (0x145a7c4c0), after every meso pickup
        var meso = new OutPacket(OutHeader.MOB_DROP_MESO_PICKUP);
        meso.encodeInt((int) Math.min(Integer.MAX_VALUE, drop.getMoney()));
        write(meso);

        if (drop.getDropper() != null && drop.getDropper().getId() != getId()) {
            TransactionLogger.addDropTransaction(drop.getMoney(), drop.getDropper(), this);
        }

        return true;
    }

    private boolean addItemDrop(Drop drop, boolean byPet, int requestTick) {
        FeatureValues settings = ServerFeatures.forCharacter(this);
        Item item = drop.getItem();

        int itemID = item.getItemId();
        boolean isConsume = false;
        boolean isRunOnPickUp = false;
        if (ItemConstants.isExpOrb(itemID)) {
            MapleAchievements.onComboOrb(this, itemID);
            long expGain = (long) (drop.getMobExp()
                    * GameConstants.getExpOrbExpModifierById(itemID, getCurrentLevelExpRate())
                    * (SunnySunday.comboOrbExpRate(settings, getTotalStat(BaseStat.comboKillOrbExpR)) / 100D)
            );

            write(UserPacket.effect(Effect.fieldItemConsumed((int) (expGain > Integer.MAX_VALUE ? Integer.MAX_VALUE : expGain))));
            addExpNoMsg(expGain);

            // Exp Orb Buff On Pickup
            if (itemID != GameConstants.ELITE_CHAMPION_ORB) {
                TemporaryStatManager tsm = getTemporaryStatManager();
                ItemBuffs.giveItemBuffsFromItemID(this, tsm, itemID);
            }
            dispose();
            return true;
        }

        // Medals of Honor turn into Honor EXP (Inner Ability rerolls) when picked up
        int honor = ItemConstants.getHonorExpFromMedal(itemID);
        if (honor > 0) {
            int gained = honor * Math.max(1, item.getQuantity());
            addHonorExpQuietly(gained); // the client hears of it at most every 10 s (see addHonorExpQuietly)
            Events.onItemLooted(this, item, item.getQuantity());
            dispose();
            return true;
        }

        if (HexaModule.useEnergyItem(this, itemID, item.getQuantity())) { // Sol Erda energy
            Events.onItemLooted(this, item, item.getQuantity());
            dispose();
            return true;
        }

        if (BattlesimInstanceHelper.takePickup(this, drop)) {
            Events.onItemLooted(this, item, item.getQuantity());
            return true;
        }

        if (isOneOfAKindBlocked(itemID, item.getQuantity())) {
            chatMessage("You can't have more than one of this item.");
            return false;
        }
        if (!canHold(item) && !fitsInBag(item)) {
            return false;
        }

        if (!ItemConstants.isEquip(itemID)) {
            ItemInfo ii = ItemData.getItemInfoByID(itemID);
            if (ii != null) {
                isConsume = ii.getSpecStats().getOrDefault(SpecStat.consumeOnPickup, 0) != 0;
                isRunOnPickUp = ii.getSpecStats().getOrDefault(SpecStat.runOnPickup, 0) != 0;
            } else {
                log.error(String.format("Looting drop with ItemId %d. Has no ItemInfo", itemID));
            }
        }
        if (isConsume) {
            consumeItemOnPickup(item);
            Events.onItemLooted(this, item, item.getQuantity());
            dispose();
            return true;
        } else if (isRunOnPickUp && !ItemConstants.isNotRunOnPickup(itemID)) {
            String script = String.valueOf(itemID);
            ItemInfo ii = ItemData.getItemInfoByID(itemID);
            if (ii.getScript() != null && !"".equals(ii.getScript())) {
                script = ii.getScript();
            }
            if (!getScriptManager().startPickupScript(itemID, script)) {
                return false; // refused (another item's script still runs): the drop stays on the ground
            }
            Events.onItemLooted(this, item, item.getQuantity());
            return true;
        } else {
            if (item instanceof Equip) {
                Equip equip = (Equip) item;
                if (equip.hasAttribute(EquipAttribute.UntradableAfterTransaction)) {
                    equip.removeAttribute(EquipAttribute.UntradableAfterTransaction);
                    equip.addAttribute(EquipAttribute.Untradable);
                }
            }

            if (ItemConstants.isRechargable(itemID) && drop.getDropper() == null) {
                // mob drops come as a full set; a set a player dropped keeps its quantity
                var itemInfo = ItemData.getItemInfoByID(itemID);
                item.setQuantity(itemInfo.getSlotMax());
            }
            var itemQuantity = item.getQuantity();
            if (!addItemIfRoom(item.getInvType(), item, false, byPet)) {
                // another kill's auto-loot on another thread took the room since canHold: the drop stays
                return refusePickupNoSpace();
            }
            if (SymbolAutoMergeModule.isGone(this, item)) {
                // merged into the equipped symbol, or turned to dust (its own message)
                Events.onItemLooted(this, item, itemQuantity);
                return true;
            }
            if (settings.on(ServerFeatures.Feature.SUMMARIZE_EQUIP_LOOT) && item instanceof Equip) {
                noteEquipLooted((Equip) item); // one summary message once looting stops
            } else {
                write(WvsContext.message(MessagePacket.pickupAnswer(
                        MessagePacket.dropPickupMessage(item, itemQuantity), requestTick, byPet)));
            }

            if (drop.getDropper() != null && drop.getDropper().getId() != getId()) {
                TransactionLogger.addDropTransaction(item, drop.getDropper(), this);
            }

            //Handle Power crystal packet
            if (ItemConstants.isIntensePowerCrystal(item.getItemId())) {
                write(WvsContext.powerCrystalInfo(getInventoryByType(ETC).getItems().stream().filter(it -> it.getPowerCrystalInfo() != null).collect(Collectors.toList())));
            }

            Events.onItemLooted(this, item, itemQuantity);

            return true;
        }
    }

    private boolean refusePickupNoSpace() {
        write(WvsContext.message(MessagePacket.dropPickupMessage(0, 0, DropPickupMessageType.Fail_NoSpace, (short) 0, (short) 0)));
        return false;
    }

    private final AtomicInteger statChangePoint = new AtomicInteger();

    /**
     * The running count of stat changes in this field (equips, buffs, AP), one more per packet that carries it, wrapping
     * at a byte. The client puts it in its next move path (element 0x0C), marking where the new stats apply.
     */
    public byte nextStatChangePoint() {
        return (byte) statChangePoint.incrementAndGet();
    }

    /** The buff count byte the client holds from the last buff set or reset; every STAT_CHANGED repeats it. */
    public byte getClientStatCount() {
        return getTemporaryStatManager().getClientStatCount();
    }

    // equips looted since the last loot summary, per potential grade ("" = no potential)
    private final Map<String, Integer> equipLootSummary = new LinkedHashMap<>();
    private ScheduledFuture equipLootSummaryTimer;

    /**
     * Counts a looted equip for the loot summary instead of a pickup message per equip. The summary is sent once no
     * equip has been looted for {@link GameConstants#EQUIP_LOOT_SUMMARY_DELAY_SECONDS}.
     */
    private void noteEquipLooted(Equip equip) {
        ItemGrade itemGrade = ItemGrade.getGradeByVal(equip.getBaseGrade());
        String grade = itemGrade == null ? "" : switch (itemGrade) {
            case Rare, HiddenRare, RareSecondary -> "Rare";
            case Epic, HiddenEpic -> "Epic";
            case Unique, HiddenUnique -> "Unique";
            case Legendary, HiddenLegendary -> "Legendary";
            default -> "";
        };
        synchronized (equipLootSummary) {
            equipLootSummary.merge(grade, 1, Integer::sum);
            if (equipLootSummaryTimer != null) {
                equipLootSummaryTimer.cancel(false);
            }
            equipLootSummaryTimer = EventManager.addEvent(this::sendEquipLootSummary,
                    GameConstants.EQUIP_LOOT_SUMMARY_DELAY_SECONDS, TimeUnit.SECONDS);
        }
    }

    private void sendEquipLootSummary() {
        Map<String, Integer> counts;
        synchronized (equipLootSummary) {
            counts = new LinkedHashMap<>(equipLootSummary);
            equipLootSummary.clear();
            equipLootSummaryTimer = null;
        }
        if (counts.isEmpty() || getClient() == null || !isOnline()) {
            return;
        }
        List<String> parts = new ArrayList<>();
        for (String grade : new String[]{"Legendary", "Unique", "Epic", "Rare", ""}) {
            int n = counts.getOrDefault(grade, 0);
            if (n > 0) {
                parts.add(String.format("%d %s%s", n, grade.isEmpty() ? "" : grade + " ", n == 1 ? "Equip" : "Equips"));
            }
        }
        try {
            chatMessage(String.join(", ", parts) + " Obtained.");
        } catch (Exception e) {
            log.debug("Could not send the loot summary", e);
        }
    }

    private void consumeItemOnPickup(Item item) {
        int itemID = item.getItemId();
        TemporaryStatManager tsm = getTemporaryStatManager();
        ItemBuffs.giveItemBuffsFromItemID(this, tsm, itemID);
        if (ItemConstants.isMobCard(itemID)) {
            MonsterBookInfo mbi = getMonsterBookInfo();
            int id = 0;
            if (!mbi.hasCard(itemID)) {
                mbi.addCard(itemID);
                id = itemID;
            }
            write(WvsContext.monsterBookSetCard(id));
        }
    }

    /**
     * Returns the Char's name.
     *
     * @return The Char's name.
     */
    public String getName() {
        return getAvatarData().getCharacterStat().getName();
    }

    /**
     * Checks whether or not this Char has a given quest in progress.
     *
     * @param questReq The quest ID of the requested quest.
     * @return Whether or not this char is in progress with the quest.
     */
    public boolean hasQuestInProgress(int questReq) {
        return getQuestManager().hasQuestInProgress(questReq);
    }

    /**
     * Disposes this Char, allowing it to send packets to the server again.
     */
    public void dispose() {
        setTalkingToNpc(false);
        // not the storage flag: storage packets are only accepted while it's set (see NpcHandler), and dispose runs
        // while the storage window is still open (e.g. when the script that opened it ends). It's cleared when the
        // storage closes or the Char changes maps.
        if (!answerPendingItemUse()) {
            write(WvsContext.exclRequest());
        }
    }

    /**
     * Ends a skill cast that went through. GMS sends no EXCL_REQUEST after one: a skill whose sender locks the client
     * gets the empty stat change with excl set, which clears the same lock, and the rest get nothing.
     */
    public void finishSkillCast(boolean unlock) {
        setTalkingToNpc(false);
        if (!answerPendingItemUse() && unlock) {
            write(WvsContext.statChanged(this, Collections.emptyMap(), true));
        }
    }

    /** An item use whose script answers it: the answer goes out when the script first waits or ends, as GMS does. */
    public void awaitItemUseAnswer() {
        itemUseAnswerPending.set(true);
    }

    /** An area portal request (USER_PORTAL_AREA_REQUEST): the client sends no other one until it is unlocked. */
    public void awaitPortalAreaUnlock() {
        portalAreaUnlockPending.set(true);
    }

    /** Sends EXCL_REQUEST_2 once for the area portal request awaiting it, if there is one. */
    public boolean unlockPortalArea() {
        if (!portalAreaUnlockPending.getAndSet(false)) {
            return false;
        }
        write(WvsContext.exclRequest2());
        return true;
    }

    /** Answers the item use awaiting its answer, if there is one. */
    public boolean answerPendingItemUse() {
        if (!itemUseAnswerPending.getAndSet(false)) {
            return false;
        }
        write(WvsContext.statChanged(this, Collections.emptyMap(), true));
        write(UserLocal.itemUseUnlock());
        return true;
    }

    /**
     * Returns the current HP of this Char.
     *
     * @return the current HP of this Char.
     */
    public int getHP() {
        return getStat(Stat.hp);
    }

    /**
     * Returns the current MP of this Char.
     *
     * @return the current MP of this Char.
     */
    public int getMP() {
        return getStat(Stat.mp);
    }

    /**
     * Gets the max hp of this Char.
     *
     * @return The max hp of this Char
     */
    public int getMaxHP() {
        return Math.min(GameConstants.MAX_HP_MP, getTotalStat(BaseStat.mhp) + GameConstants.getTraitHPMP(GameConstants.getTraitLevel(getStat(Stat.willEXP))));
    }

    /**
     * Gets the max mp of this Char.
     *
     * @return The max mp of this Char
     */
    public int getMaxMP() {
        if (JobConstants.isZero(getJob())) {
            // the GMS v272 client counts only Zero's base Max MP (no gear, no trait): 100 in GMS
            return Math.min(GameConstants.MAX_HP_MP, getStat(Stat.mmp));
        }
        return Math.min(GameConstants.MAX_HP_MP, getTotalStat(BaseStat.mmp) + GameConstants.getTraitHPMP(GameConstants.getTraitLevel(getStat(Stat.senseEXP))));
    }

    /**
     * Gets the current percentage of HP of this Char.
     *
     * @return
     */
    public double getCurrentHPPerc() {
        return 100 * (((double) getHP()) / getMaxHP());
    }

    /**
     * Gets the current percentage of MP of this Char.
     *
     * @return
     */
    public double getCurrentMPPerc() {
        return 100 * (((double) getMP()) / getMaxMP());
    }

    /**
     * Gets the amount that is 1% of this Char's Max HP
     *
     * @return
     */

    public int getHPPerc() {
        return getHPPerc(1);
    }

    /**
     * Gets the amount that is 'amount'% of this Char's Max HP
     *
     * @param amount
     * @return
     */

    public int getHPPerc(int amount) {
        return (int) (amount * (getMaxHP() / 100D));
    }

    public int getMPPerc(int amount) {
        return (int) (amount * (getMaxMP() / 100D));
    }

    /**
     * Heals this Char's HP for a certain amount. Caps off at maximum HP.
     *
     * @param amount The amount to heal.
     */
    public void heal(int amount) {
        heal(amount, false, false);
    }

    public void heal(int amount, boolean showEffect, boolean allowedWhenDead) {
        heal(amount, showEffect, allowedWhenDead, 0);
    }

    /** Hits, heals and the death change HP under this lock, so a heal running beside a killing hit can't put HP back. */
    private final Object hpLock = new Object();

    /** Takes a hit from HP and sends the new HP; true for the hit that takes the last HP, whose HP 0 die() sends. */
    public boolean takeHitDamage(int damage) {
        synchronized (hpLock) {
            if (isGodMode()) {
                return false;
            }
            int before = getHP();
            int after = Math.max(0, before - Math.max(0, damage));
            if (after > 0) {
                setStatAndSendPacket(Stat.hp, after);
            } else {
                setStat(Stat.hp, 0);
            }
            return before > 0 && after == 0;
        }
    }

    /** Healing this character receives, in percent (a boss can cut it, e.g. Chosen Seren's Dusk: 20). */
    private volatile int healReceivedPercent = 100;

    public void setHealReceivedPercent(int percent) {
        healReceivedPercent = Math.max(0, percent);
    }

    public void heal(int amount, boolean showEffect, boolean allowedWhenDead, int healSourceId) {
        heal(amount, showEffect, allowedWhenDead, healSourceId, null);
    }

    /** As heal, but the new HP goes into {@code changed} for the caller to send with its other stats (sent at once when null). */
    public void heal(int amount, boolean showEffect, boolean allowedWhenDead, int healSourceId, Map<Stat, Object> changed) {
        if (!allowedWhenDead && isDead()) {
            return;
        }
        if (amount > 0 && healReceivedPercent != 100) {
            amount = (int) ((long) amount * healReceivedPercent / 100);
        }
        if (isDead()) {
            getScriptManager().dispose(ScriptType.Npc);
        }

        //If character has Undead debuff, only heal for half
        if (temporaryStatManager.hasStat(Undead)) {
            if (healSourceId == Bishop.HEAL || temporaryStatManager.getOption(Undead).slv == 17) //Queen zombify harms player instead
            {
                amount *= -0.5;
            } else {
                amount /= 2;
            }
        }

        if (getJobHandler() != null) {
            var replaceHP = getJobHandler().alterHeal(getHP(), amount, healSourceId);
            if (replaceHP >= 0) { // Only replace if more or equal to 0.  -1 represents not being changed.
                amount = replaceHP;
            }
        }

        int maxHP = SpecterBlast.capHp(this, getMaxHP());
        int curHP;
        int newHP;
        boolean killed;
        synchronized (hpLock) {
            curHP = getHP();
            if (!allowedWhenDead && curHP <= 0) {
                return;
            }
            int lowestHP = isGodMode() && curHP > 0 ? 1 : 0;
            newHP = Math.min(maxHP, Math.max(curHP + amount, lowestHP));
            if (showEffect && newHP != curHP) {
                write(UserPacket.effect(Effect.changeHPEffect(newHP - curHP)));
            }
            if (newHP > 0) {
                setStat(Stat.hp, newHP);
                sendOrCollect(Stat.hp, newHP, changed);
            } else {
                setStat(Stat.hp, 0);
            }
            killed = curHP > 0 && newHP <= 0;
        }

        if (showEffect && newHP != curHP) {
            getField().broadcastPacket(UserRemote.effect(getId(), Effect.changeHPEffect(newHP - curHP)));
        }

        if (killed) {
            die();
        } else if (curHP <= 0 && newHP > 0) {
            deathHold.returnAfterRevive(this);
        }
        if (getParty() != null) {
            getParty().broadcast(UserRemote.receiveHP(this), this);
        }

        if (getJobHandler() != null) {
            getJobHandler().handleChangeHP(curHP, newHP);
        }
    }

    public void healMP(int amount) {
        healMP(amount, 0);
    }

    /**
     * "Heals" this Char's MP for a certain amount. Caps off at maximum MP or 0.
     *
     * @param amount The amount to heal.
     */
    public void healMP(int amount, int healMPSourceId) {
        healMP(amount, healMPSourceId, null);
    }

    /** As healMP, but the new MP goes into {@code changed} for the caller to send with its other stats (sent at once when null). */
    public void healMP(int amount, int healMPSourceId, Map<Stat, Object> changed) {
        int curMP = getMP();
        int maxMP = SpecterBlast.capMp(this, getMaxMP());

        if (getJobHandler() != null) {
            var replaceMP = getJobHandler().alterHealMP(curMP, amount, healMPSourceId);
            if (replaceMP >= 0) { // Only replace if more or equal to 0.  -1 represents not being changed.
                amount = replaceMP;
            }
        }

        int newMP = Math.min(maxMP, Math.max(0, curMP + amount));

        setStat(Stat.mp, newMP);
        sendOrCollect(Stat.mp, newMP, changed);

        if (getJobHandler() != null) {
            getJobHandler().handleChangeMP(curMP, newMP);
        }
    }

    private void sendOrCollect(Stat stat, Object value, Map<Stat, Object> changed) {
        if (changed != null) {
            changed.put(stat, value);
        } else {
            write(WvsContext.statChanged(this, Map.of(stat, value)));
        }
    }

    /**
     * Consumes a single {@link Item} from this Char's {@link Inventory}. Will remove the Item if it
     * has a quantity of 1.
     *
     * @param item The Item to consume, which is currently in the Char's inventory.
     */
    public void consumeItem(Item item) {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            // data race possible
            boolean exclRequest = !isInDialogScript();
            if (item.getQuantity() <= 1 && !ItemConstants.isThrowingItem(item.getItemId())) {
                consumeItemFull(item, true, true, exclRequest);
            } else {
                item.setQuantity(item.getQuantity() - 1);
                write(WvsContext.inventoryOperation(exclRequest, false,
                        item.isInBag() ? UpdateBagQuantity : UpdateQuantity, (short) item.getBagIndex(), (byte) -1, 0, item));
            }
            setBulletIDForAttack(calculateBulletIDForAttack());

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    public void consumeItemFull(Item item) {
        consumeItemFull(item, true, true);
    }

    public void consumeItemFull(Item item, boolean addToRemovedItems, boolean sendPacket) {
        consumeItemFull(item, addToRemovedItems, sendPacket, true);
    }

    private void consumeItemFull(Item item, boolean addToRemovedItems, boolean sendPacket, boolean exclRequest) {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            Inventory inventory = getInventoryByType(item.getInvType());
            item.setQuantity(0);
            inventory.removeItem(item, addToRemovedItems);
            short bagIndex = (short) item.getBagIndex();

            if (item.getInvType() == EQUIPPED) {
                boolean isCash = item.isCash();
                int pos = item.getBagIndex();
                Equip overrideItem;
                // get corresponding cash item
                if (isCash) {
                    overrideItem = (Equip) inventory.getItemBySlot(pos - 100);
                } else {
                    overrideItem = (Equip) inventory.getItemBySlot(pos + 100);
                }
                int anvilId = ((Equip) item).getAnvilId() <= 0 ? 0 : ItemConstants.getItemIdFromAnvilIdAndOriginId(item.getItemId(), ((Equip) item).getAnvilId());
                int overrideItemId = overrideItem == null ? -1 : overrideItem.getItemId();
                getAvatarData().getAvatarLook().removeItem(item.getItemId(), anvilId, isCash, overrideItemId);
                bagIndex = (short) -bagIndex;
            }

            if (item.getItemId() == CustomConstants.PET_VAC) {
                checkAndSetPetVac();
            }

            if (sendPacket) {
                writeInventoryOperation(exclRequest, item.isInBag() ? BagRemove : Remove, bagIndex, (short) 0, item);
            }

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    /**
     * Removes a certain amount of an item from this Char.
     *
     * @param item     the item to remove
     * @param quantity the amount to remove
     */
    public void consumeItem(Item item, int quantity) {
        consumeItem(item, quantity, !isInDialogScript());
    }

    /** True while an NPC, portal, item or quest script runs for this character: GMS answers its item changes with 0 after a dialog answer. */
    private boolean isInDialogScript() {
        return getScriptManager() != null && getScriptManager().hasClashingScriptTypeActive(ScriptType.Npc);
    }

    /** As consumeItem; {@code exclRequest} false when another packet answers the client's request, as GMS does for item uses. */
    public void consumeItem(Item item, int quantity, boolean exclRequest) {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            if (quantity >= item.getQuantity()) {
                consumeItemFull(item, true, true, exclRequest);
            } else {
                item.setQuantity(item.getQuantity() - quantity);
                writeInventoryOperation(exclRequest, item.isInBag() ? UpdateBagQuantity : UpdateQuantity,
                        (short) item.getBagIndex(), (short) -1, item);
            }
            setBulletIDForAttack(calculateBulletIDForAttack());
            // GMS answers a script item's use once the script has taken the item
            answerPendingItemUse();

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    /**
     * Consumes an item of this Char with the given id. Will do nothing if the Char doesn't have the
     * Item.
     * Only works for non-Equip (i.e., type is not EQUIPPED or EQUIP, CASH is fine) items.
     * Calls {@link #consumeItem(Item)} if an Item is found.
     *
     * @param id       The Item's id.
     * @param quantity The amount to consume.
     */
    public void consumeItem(int id, int quantity) {
        consumeItem(id, quantity, !isInDialogScript());
    }

    /** As consumeItem(id, quantity); {@code exclRequest} false when the change answers no request of the client's. */
    public void consumeItem(int id, int quantity, boolean exclRequest) {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            InvType invType = ItemConstants.getInvTypeByItemID(id);
            Inventory inventory = invType == null ? null : getInventoryByType(invType);
            while (quantity > 0 && inventory != null) {
                Item item = inventory.getItemByItemID(id);
                int taken = item == null ? 0 : Math.min(quantity, item.getQuantity());
                if (taken <= 0) {
                    break;
                }
                consumeItem(item, taken, exclRequest);
                quantity -= taken;
            }

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    /**
     * Consumes an item of this Char in a given slot. Will do nothing if the Item cannot be found.
     * Only works for non-Equip (i.e., type is not EQUIPPED or EQUIP, CASH is fine) items.
     * Calls {@link #consumeItem(Item)} if an Item is found.
     *
     * @param invType  the inventory of which it should be consumed
     * @param slot     the slot of the Item
     * @param quantity the quantity that should be consumed
     */
    public void consumeItemBySlot(InvType invType, int slot, int quantity) {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            while (quantity > 0) {
                Item item = getInventoryByType(invType).getItemBySlot(slot);
                if (item != null) {
                    int consumed = quantity > item.getQuantity() ? 0 : item.getQuantity() - quantity;
                    quantity -= Math.min(quantity, item.getQuantity());
                    item.setQuantity(consumed + 1); // +1 because 1 gets consumed by consumeItem(item)
                    consumeItem(item);
                } else {
                    break;
                }
            }

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    public boolean hasItem(int itemID) {
        return getInventories().stream().anyMatch(inv -> inv.containsItem(itemID));
    }

    public boolean hasItemCount(int itemID, int count) {
        Item template = ItemData.getItemDeepCopy(itemID);
        if (template == null) {
            // an item the data doesn't have (a quest's start requirement can name one): count it in every
            // inventory instead of failing the whole quest check with a NullPointerException
            return getInventories().stream().flatMap(inv -> inv.getItems().stream())
                    .filter(i -> i.getItemId() == itemID).mapToInt(Item::getQuantity).sum() >= count;
        }
        Inventory inv = getInventoryByType(template.getInvType());
        return inv.getItems().stream()
                .filter(i -> i.getItemId() == itemID)
                .mapToInt(Item::getQuantity)
                .sum() >= count;
    }

    public short getLevel() {
        return getAvatarData().getCharacterStat().getLevel();
    }

    public boolean isMarried() {
        // TODO
        return false;
    }

    public int getGuildId() {
        return guildId;
    }

    public void setGuildId(int guildId) {
        this.guildId = guildId;
    }

    public Guild getGuild() {
        if (guild == null && getGuildId() != 0 && getWorld() != null) {
            guild = getWorld().getGuildByID(getGuildId());
        }
        return guild;
    }

    public void setGuild(Guild guild) {
        if (guild != null) {
            setGuildId(guild.getId());
        } else {
            setGuildId(0);
        }
        this.guild = guild;
    }

    /** Combat Power as the server works it out (cached for a few seconds); what anything with a gameplay effect reads. */
    public long getCombatPower() {
        return CombatPower.get(this);
    }

    /** Combat Power as the owner's own stat window shows it, for display only (see {@link CombatPower#shown}). */
    public long getShownCombatPower() {
        return CombatPower.shown(this);
    }

    public int getTotalChuc() {
        int total = 0;
        for (Item item : getEquippedInventory().getItems()) {
            if (item instanceof Equip) {
                Equip equip = (Equip) item;
                if (ItemConstants.isOverall(equip.getItemId())) {
                    total += 2 * equip.getChuc();
                } else {
                    total += equip.getChuc();
                }
            }
        }
        return total;
    }

    public int getTotalChucForStarForceConversion() {
        int total = 0;
        for (Item item : getEquippedInventory().getItems()) {
            if (item instanceof Equip) {
                Equip equip = (Equip) item;
                if (ItemConstants.isMedal(equip.getItemId())) { // Medal and Title are not covered
                    continue;
                }

                if (ItemConstants.isOverall(equip.getItemId())) {
                    total += 2 * equip.getChuc();
                } else {
                    total += equip.getChuc();
                }
            }
        }
        return total;
    }

    public int getDriverID() {
        return driverID;
    }

    public void setDriverID(int driverID) {
        this.driverID = driverID;
    }

    public int getPassengerID() {
        return passengerID;
    }

    public void setPassengerID(int passengerID) {
        this.passengerID = passengerID;
    }

    public int getChocoCount() {
        return chocoCount;
    }

    public void setChocoCount(int chocoCount) {
        this.chocoCount = chocoCount;
    }

    public int getActiveEffectItemID() {
        return activeEffectItemID;
    }

    public void setActiveEffectItemID(int activeEffectItemID) {
        this.activeEffectItemID = activeEffectItemID;
    }

    public int getMonkeyEffectItemID() {
        return monkeyEffectItemID;
    }

    public void setMonkeyEffectItemID(int monkeyEffectItemID) {
        this.monkeyEffectItemID = monkeyEffectItemID;
    }

    public int getCompletedSetItemID() {
        return completedSetItemID;
    }

    public void setCompletedSetItemID(int completedSetItemID) {
        this.completedSetItemID = completedSetItemID;
    }

    public short getFieldSeatID() {
        return -1;
    }

    public void setFieldSeatID(short fieldSeatID) {
        this.fieldSeatID = fieldSeatID;
    }

    public PortableChair getChair() {
        return chair;
    }

    public void setChair(PortableChair chair) {
        this.chair = chair;
    }

    public short getFoothold() {
        return foothold;
    }

    public void setFoothold(short foothold) {
        this.foothold = foothold;
    }

    public int getTamingMobLevel() {
        return tamingMobLevel;
    }

    public void setTamingMobLevel(int tamingMobLevel) {
        this.tamingMobLevel = tamingMobLevel;
    }

    public int getTamingMobExp() {
        return tamingMobExp;
    }

    public void setTamingMobExp(int tamingMobExp) {
        this.tamingMobExp = tamingMobExp;
    }

    public int getTamingMobFatigue() {
        return tamingMobFatigue;
    }

    public void setTamingMobFatigue(int tamingMobFatigue) {
        this.tamingMobFatigue = tamingMobFatigue;
    }

    public String getADBoardRemoteMsg() {
        return ADBoardRemoteMsg;
    }

    public void setADBoardRemoteMsg(String ADBoardRemoteMsg) {
        this.ADBoardRemoteMsg = ADBoardRemoteMsg;
    }

    public boolean isInCouple() {
        return inCouple || FriendshipRingService.remoteCoupleRecord(this) != null;
    }

    public void setInCouple(boolean inCouple) {
        this.inCouple = inCouple;
    }

    public CoupleRecord getCouple() {
        // a Couple Ring bought in the Cash Shop (contributed by sn00py)
        CoupleRecord linked = FriendshipRingService.remoteCoupleRecord(this);
        return linked != null ? linked : couple;
    }

    public void setCouple(CoupleRecord couple) {
        this.couple = couple;
    }

    public boolean hasFriendshipItem() {
        return getFriendshipRingRecord() != null;
    }

    public FriendshipRingRecord getFriendshipRingRecord() {
        return friendshipRingRecord != null ? friendshipRingRecord : FriendshipRingService.remoteRecord(this);
    }

    public void setFriendshipRingRecord(FriendshipRingRecord friendshipRingRecord) {
        this.friendshipRingRecord = friendshipRingRecord;
    }

    public int getComboCounter() {
        return comboCounter;
    }

    public void setComboCounter(int comboCounter) {
        this.comboCounter = comboCounter;
    }

    public void resetComboCounter() {
        setComboCounter(0);
    }

    public long getLastComboKill() {
        return lastComboKill;
    }

    public void setLastComboKill(long lastComboKill) {
        this.lastComboKill = lastComboKill;
    }

    public void comboKillLogic(Mob mob) {
        var curTime = Util.getCurrentTimeLong();
        var lastTime = getLastComboKill();
        if (lastTime == 0 || curTime - lastTime > GameConstants.COMBO_KILL_RESET_TIMER) {
            resetComboCounter();
        }
        setComboCounter(getComboCounter() + 1);
        net.swordie.ms.client.character.achievement.MapleAchievements.onCombo(this, getComboCounter());
        write(WvsContext.message(MessagePacket.stylishKillMessage(StylishKillType.COMBO, getComboCounter(), mob.getObjectId(), getComboCountSkinType())));
        setLastComboKill(Util.getCurrentTimeLong());
        if (getComboCounter() % 50 == 0) {
            spawnExpOrb(mob);
        }

        // Surprise Mission - Combo Kill Requirement
        QuestManagerHandler.handleComboKill(getQuestManager(), getComboCounter());
    }

    public void spawnExpOrb(Mob mob) {
        // Special Node Activation
        getSpecialNode().onComboKill(this);

        Item item = ItemData.getItemDeepCopy(GameConstants.BLUE_EXP_ORB_ID);
        if (getComboCounter() >= GameConstants.COMBO_KILL_REWARD_PURPLE) {
            item = ItemData.getItemDeepCopy(GameConstants.PURPLE_EXP_ORB_ID);
        }
        if (getComboCounter() >= GameConstants.COMBO_KILL_REWARD_RED) {
            item = ItemData.getItemDeepCopy(GameConstants.RED_EXP_ORB_ID);
        }
        if (getComboCounter() >= GameConstants.COMBO_KILL_REWARD_GOLD) {
            item = ItemData.getItemDeepCopy(GameConstants.GOLD_EXP_ORB_ID);
        }
        Drop drop = new Drop(-1, item, true);
        drop.setMobExp(mob.getForcedMobStat().getExp());
        // no minimum level to pick up a combo orb (it was the monster's level, which GMS doesn't have)
        drop.setOwnerID(getId());
        // GMS puts the orb where the monster that made the combo died, not on the player
        getField().drop(drop, mob.getPosition().deepCopy());
    }

    public int getStylishKillSkin() {
        return stylishKillSkin;
    }

    public void setStylishKillSkin(int stylishKillSkin) {
        this.stylishKillSkin = stylishKillSkin;
    }

    public int getComboCountSkinType() {
        if (!(getStylishKillSkin() == -1)) {
            return getStylishKillSkin();
        }
        QuestManager qm = getQuestManager();
        Quest q = qm.getOrCreateQuestById(CustomConstants.COMBO_COUNTER_SKIN_QUEST_ID);

        var res = q.getIntProperty("skinType");
        setStylishKillSkin(res);
        return res;
    }

    public void setComboCountSkinType(int type) {
        QuestManager qm = getQuestManager();
        Quest q = qm.getOrCreateQuestById(CustomConstants.COMBO_COUNTER_SKIN_QUEST_ID);

        setStylishKillSkin(type);
        q.setProperty("skinType", type);
    }

    public void multiKillMessage(int mobsKilled, long mobexp) {
        int bonusExpMultiplier = (mobsKilled - 2) * 5;
        long totalBonusExp = 0;
        if (getLevel() < GameConstants.charExp.length - 1) {
            totalBonusExp = (long) (mobexp * (bonusExpMultiplier * GameConstants.MULTI_KILL_BONUS_EXP_MULTIPLIER));
        }
        write(WvsContext.message(MessagePacket.stylishKillMessage(StylishKillType.MULTI_KILL, (int) totalBonusExp, Math.min(mobsKilled, 10), getComboCountSkinType())));
        addExpNoMsg(totalBonusExp);

        // QuestManagerHandler - Handle quests that require Multi Kills as requirement
        QuestManagerHandler.handleMultiKillCount(getQuestManager());
        net.swordie.ms.client.character.achievement.MapleAchievements.onMultiKill(this, mobsKilled);
    }

    public int getEvanDragonGlide() {
        return evanDragonGlide;
    }

    public void setEvanDragonGlide(int evanDragonGlide) {
        this.evanDragonGlide = evanDragonGlide;
    }

    public int getKaiserMorphRotateHueExtern() {
        return kaiserMorphRotateHueExtern;
    }

    public void setKaiserMorphRotateHueExtern(int kaiserMorphRotateHueExtern) {
        this.kaiserMorphRotateHueExtern = kaiserMorphRotateHueExtern;
    }

    public int getKaiserMorphPrimiumBlack() {
        return kaiserMorphPrimiumBlack;
    }

    public void setKaiserMorphPrimiumBlack(int kaiserMorphPrimiumBlack) {
        this.kaiserMorphPrimiumBlack = kaiserMorphPrimiumBlack;
    }

    public int getKaiserMorphRotateHueInnner() {
        return kaiserMorphRotateHueInnner;
    }

    public void setKaiserMorphRotateHueInnner(int kaiserMorphRotateHueInnner) {
        this.kaiserMorphRotateHueInnner = kaiserMorphRotateHueInnner;
    }

    public int getMakingMeisterSkillEff() {
        return makingMeisterSkillEff;
    }

    public void setMakingMeisterSkillEff(int makingMeisterSkillEff) {
        this.makingMeisterSkillEff = makingMeisterSkillEff;
    }

    public FarmUserInfo getFarmUserInfo() {
        if (farmUserInfo == null) {
            return new FarmUserInfo();
        }
        return farmUserInfo;
    }

    public void setFarmUserInfo(FarmUserInfo farmUserInfo) {
        this.farmUserInfo = farmUserInfo;
    }

    public int getCustomizeEffect() {
        return customizeEffect;
    }

    public void setCustomizeEffect(int customizeEffect) {
        this.customizeEffect = customizeEffect;
    }

    public String getCustomizeEffectMsg() {
        return customizeEffectMsg;
    }

    public void setCustomizeEffectMsg(String customizeEffectMsg) {
        this.customizeEffectMsg = customizeEffectMsg;
    }

    public boolean isSoulEffectShown() {
        Quest q = getQuestManager().getQuestById(QuestConstants.SOUL_EFFECT);
        return q == null || q.getIntProperty("effect") == 1;
    }

    public FreezeHotEventInfo getFreezeHotEventInfo() {
        if (freezeHotEventInfo == null) {
            return new FreezeHotEventInfo();
        }
        return freezeHotEventInfo;
    }

    public void setFreezeHotEventInfo(FreezeHotEventInfo freezeHotEventInfo) {
        this.freezeHotEventInfo = freezeHotEventInfo;
    }

    public int getEventBestFriendAID() {
        return eventBestFriendAID;
    }

    public void setEventBestFriendAID(int eventBestFriendAID) {
        this.eventBestFriendAID = eventBestFriendAID;
    }

    public int getMesoChairCount() {
        return mesoChairCount;
    }

    public void setMesoChairCount(int mesoChairCount) {
        this.mesoChairCount = mesoChairCount;
    }

    public boolean isBeastFormWingOn() {
        return beastFormWingOn;
    }

    public void setBeastFormWingOn(boolean beastFormWingOn) {
        this.beastFormWingOn = beastFormWingOn;
    }

    public int getMechanicHue() {
        return mechanicHue;
    }

    public void setMechanicHue(int mechanicHue) {
        this.mechanicHue = mechanicHue;
    }

    public boolean isOnline() {
        return online;
    }

    /** Changes on every field enter: a field time limit timer only acts if it's still the current one. */
    private volatile long fieldTimeLimitToken;

    public long getFieldTimeLimitToken() {
        return fieldTimeLimitToken;
    }

    public void setFieldTimeLimitToken(long fieldTimeLimitToken) {
        this.fieldTimeLimitToken = fieldTimeLimitToken;
    }

    /** Only the session's online flag, without the guild, party and friend notices of a login (a Champion Raid tag). */
    public void setOnlineSilently(boolean online) {
        this.online = online;
    }

    public void setOnline(boolean online) {
        boolean changed = online != this.online;

        this.online = online;
        if (getGuild() != null) {
            setGuild(getGuild()); // Hack to ensure that all chars have the same instance of a guild
            Guild g = getGuild();
            GuildMember gm = g.getMemberByCharID(getId());
            if (gm == null) {
                // Mismatch between guild and player
                setGuildId(0);
                setGuild(null);
            } else {
                gm.setOnline(online);
                gm.setChr(online ? this : null);
                // the guild's own notice, also for alliance guilds (ALLIANCE_RESULT has no login type here)
                getGuild().broadcast(WvsContext.guildResult(
                        GuildResult.notifyLoginOrLogout(g, gm, online, changed)), this);
            }
        }
        if (getParty() != null) {
            PartyMember pm = getParty().getPartyMemberByID(getId());
            if (pm != null) {
                pm.setChr(online ? this : null);
                if (!online && !isChangingChannel() && getParty().hasCharAsLeader(this)) {
                    getParty().passLeadership(getId(), 1); // the leader logging off hands the lead to someone online
                }
                getParty().broadcast(WvsContext.partyResult(PartyResult.userMigration(getParty(), this)));
                getParty().updateHealth();
            }
        }
        for (Friend f : getOnlineFriends()) {
            boolean account = f.isAccount();
            Char chr = f.getChr();
            Friend me;
            if (account) {
                me = chr.getUser().getFriendByUserID(getAccount().getId());
            } else {
                me = chr.getFriendByCharID(getId());
            }
            if (me != null) {
                me.setChr(online ? this : null);
                if (!me.isPending()) me.setFlag(account ?
                        online ? FriendFlag.AccountFriendOnline : FriendFlag.AccountFriendOffline
                        : online ? FriendFlag.FriendOnline : FriendFlag.FriendOffline);
                if (me.getV271Flag() == Friend.V271_FRIEND) {
                    // the login notice: which character is on, its channel, and the "has logged in" line
                    chr.write(WvsContext.friendResult(FriendResult.loginNotice(getId(), getAccount().getId(),
                            me.getV271Channel(), getName())));
                } else {
                    chr.write(WvsContext.friendResult(FriendResult.updateFriend(me)));
                }
            }
        }
    }

    public void setParty(Party party) {
        if (party != null) {
            setPartyID(party.getId());
        } else {
            setPartyID(0);
        }
        this.party = party;
    }

    public Party getParty() {
        return party;
    }

    /**
     * The map a logout or a server stop saves: a party quest or boss map gives way to its forced return, so the next
     * login doesn't land in a map whose instance is gone.
     */
    public void leaveForcedReturnMap(Field field) {
        if (field != null && Home.isHomeMap(field.getId())) {
            // GMS: logging out in your Home puts you back in Querencia's town square at the house portal (goHome)
            setFieldID(Home.RETURN_MAP);
            getAvatarData().getCharacterStat().setPortal(Home.returnPortalId());
            return;
        }
        if (field != null && field.getInfo() != null && field.getInfo().getForcedReturn() != GameConstants.NO_MAP_ID) {
            setFieldID(field.getInfo().getForcedReturn());
        } else if (field != null && field.getInfo() != null && ScriptManagerImpl.isBossWaitingRoom(field.getId())
                && field.getInfo().getReturnMap() != GameConstants.NO_MAP_ID && field.getInfo().getReturnMap() > 0) {
            // a boss waiting room whose Map.wz has no forcedReturn: GMS still logs you in outside it
            setFieldID(field.getInfo().getReturnMap());
        }
    }

    /**
     * Logs a User fully out (after crash/request to go to world select).
     */
    public void logout() {
        try {
            try {
                ToggleSkillMemory.onLogout(this);
            } catch (RuntimeException e) {
                log.warn(String.format("Character %d: toggle skills not kept at logout", getId()), e);
            }
            try {
                RelogBuffMemory.keep(this);
            } catch (RuntimeException e) {
                log.warn(String.format("Character %d: buffs not kept at logout", getId()), e);
            }
            stopTimers();
            getScriptManager().leaveBossIntro();
            ContinuousRing.onLogout(this);
            getOffenseManager().punishLieDetectorEvasion(false);
            getOffenseManager().stopLieDetectorTimer();
            Field field = getField();
            removeLifesFromCurrentField();

            Events.onWarp(this, field, null);

            getClient().getChannelInstance().removeChar(this);

            if (getFieldID() == -1) {
                // player was in cash shop
                field = getOrCreateFieldByCurrentInstanceType(getPreviousFieldID());
                if (getAvatarData() != null && getAvatarData().getCharacterStat() != null && field != null) {
                    getAvatarData().getCharacterStat().setPosMap(field.getId());
                }
            }
            leaveForcedReturnMap(field);

            if (getMiniRoom() != null) {
                getMiniRoom().charLeave(this, RoomLeaveType.LeftRoom);
            }

            if (getInstance() != null) {
                getInstance().removeChar(this, false);
            }
            clearPendingEnhancementChoices(); // unanswered choices keep the paid original
            if (field != null && FieldConstants.isUnionRaidField(field.getId()) && getUnionRaid() != null) {
                getUnionRaid().updateTotalDamageDone(this, true);
                getUnionRaid().playerLeave();
            }
            if (getSurpriseMission() != null) {
                SurpriseMissionModule.removeSurpriseMission(this);
            }

            Arrays.stream(ScriptType.values()).forEach(
                    st -> getScriptManager().stop(st)
            );
            getScriptManager().stopEvents();
            setOnline(false);
            if (getField() != null) {
                getField().removeChar(this);
            }
            if (getUser() != null) {
                getUser().setCurrentChr(null);
            }
            clearBuyBack();
            removeExpireOnLogoutItems();
            NewPlayerModule.onLogout(this); // when, for rested EXP
            ProgressionLog.onLogout(this);
            WinterCountdown.onLogout(this); // the kills counted in memory
            ChallengerPass.flushPendingKills(this);
            BurningExpress.flushPendingKills(this);
            ShinePass.onLogout(this);
            net.swordie.ms.ext.ServerHooks.onLogout(this);

        } catch (Exception e) {
            log.error("Logout cleanup failed for character " + getId(), e);
        } finally {
            SaveRetry.run("Logout", getName() + " (" + getId() + ")", () -> userDao.saveOrUpdate(getUser(), this));
            Server.getInstance().removeUser(getUser()); // don't unstuck, as that would save the account (twice)
            MapleAchievements.onLogout(this);
            unload();
        }

    }

    /**
     * Items with info/expireOnLogout (event and trial items) are gone once the character logs out (changing channels
     * or going to the cash shop keeps them).
     */
    private void removeExpireOnLogoutItems() {
        for (Inventory inv : getInventories()) {
            for (Item item : new ArrayList<>(inv.getItems())) {
                if (item instanceof PetItem || !ItemData.isExpireOnLogout(item.getItemId())) {
                    continue; // pets are tied to their pet slots: left alone
                }
                try {
                    consumeItemFull(item, true, false);
                } catch (Exception e) {
                    log.error(String.format("Could not remove expire-on-logout item %d of character %d.",
                            item.getItemId(), getId()), e);
                }
            }
        }
    }

    private void clearBuyBack() {
        for (var npcItem : getBuyBack()) {
            if (!npcItem.getItem().isInit()) {
                getRemovedItems().add(npcItem.getItem());
            }
        }
        getBuyBack().clear();
    }

    public int getSubJob() {
        return getAvatarData().getCharacterStat().getSubJob();
    }

    @Deprecated // Don't use. instead from Instance class, remove Char
    public void setInstance(Instance instance) {
        if (instance == null && this.instance != null) {
            bossPractice = false; // a practice run ends with its instance
        } else if (instance != null && this.instance == null && !isBossPractice()) {
            bossPractice = false;
        }
        this.instance = instance;
    }

    private transient boolean bossPractice;
    private transient long bossPracticeSetAt;

    /** Practice Mode from the boss window: until the run's instance ends, no drops, clears or entry use */
    public boolean isBossPractice() {
        // picked in the window but never entered: it doesn't carry over to a later normal run
        return bossPractice && (instance != null || System.currentTimeMillis() - bossPracticeSetAt < 10 * 60_000);
    }

    /** @return whether this character is inside a practice boss run now */
    public boolean inBossPracticeRun() {
        return bossPractice && instance != null;
    }

    private transient BossUiEntry.Pending bossUiPending;

    private final transient ChampionTrials.Session championTrialSession = new ChampionTrials.Session();

    /** The Legion Champion Trial's Champion Mode state of this session. */
    public ChampionTrials.Session getChampionTrialSession() {
        return championTrialSession;
    }

    public BossUiEntry.Pending getBossUiPending() {
        return bossUiPending;
    }

    public void setBossUiPending(BossUiEntry.Pending bossUiPending) {
        this.bossUiPending = bossUiPending;
    }

    /** The current stay in the Luxe Sauna Room, while there. */
    private transient volatile LuxeSauna.Stay luxeSaunaStay;

    public LuxeSauna.Stay getLuxeSaunaStay() {
        return luxeSaunaStay;
    }

    public void setLuxeSaunaStay(LuxeSauna.Stay luxeSaunaStay) {
        this.luxeSaunaStay = luxeSaunaStay;
    }

    /** Buffered Challenger Pass near-level kills not yet flushed to ChallengerPassStore. */
    public record ChallengerPassPending(long runId, String weekKey, int kills) {
    }

    public int addChallengerPassPendingKill(long runId, String weekKey) {
        synchronized (challengerPassPendingLock) {
            challengerPassPendingRunId = runId;
            challengerPassPendingWeek = weekKey;
            return ++challengerPassPendingKills;
        }
    }

    public ChallengerPassPending getChallengerPassPending() {
        synchronized (challengerPassPendingLock) {
            return new ChallengerPassPending(challengerPassPendingRunId, challengerPassPendingWeek,
                    challengerPassPendingKills);
        }
    }

    public ChallengerPassPending drainChallengerPassPending() {
        synchronized (challengerPassPendingLock) {
            ChallengerPassPending pending = new ChallengerPassPending(challengerPassPendingRunId,
                    challengerPassPendingWeek, challengerPassPendingKills);
            challengerPassPendingRunId = 0L;
            challengerPassPendingWeek = null;
            challengerPassPendingKills = 0;
            return pending;
        }
    }

    public void restoreChallengerPassPending(long runId, String weekKey, int kills) {
        if (kills <= 0 || runId <= 0 || weekKey == null || weekKey.isEmpty()) {
            return;
        }
        synchronized (challengerPassPendingLock) {
            if (challengerPassPendingKills == 0) {
                challengerPassPendingRunId = runId;
                challengerPassPendingWeek = weekKey;
                challengerPassPendingKills = kills;
            } else if (challengerPassPendingRunId == runId && weekKey.equals(challengerPassPendingWeek)) {
                challengerPassPendingKills += kills;
            }
        }
    }

    /** Buffered Burning Express near-level kills and snapshot not yet flushed to BurningExpressStore. */
    public record BurningExpressPending(long runId, String dateKey, int pendingKills, int knownKills, int day,
                                        boolean completedToday) {
    }

    /** Result of buffering one Burning Express mob kill in memory. */
    public record BurningExpressKillTick(int pendingKills, int totalKills) {
    }

    public void syncBurningExpressSnapshot(long runId, String dateKey, int knownKills, int day,
                                           boolean completedToday) {
        synchronized (burningExpressPendingLock) {
            burningExpressPendingRunId = runId;
            burningExpressPendingDate = dateKey;
            burningExpressKnownKills = knownKills;
            burningExpressKnownDay = day;
            burningExpressCompletedToday = completedToday;
        }
    }

    public BurningExpressKillTick addBurningExpressPendingKill(long runId, String dateKey, int killsPerDay) {
        synchronized (burningExpressPendingLock) {
            if (burningExpressPendingRunId != runId || !dateKey.equals(burningExpressPendingDate)) {
                burningExpressPendingRunId = runId;
                burningExpressPendingDate = dateKey;
                burningExpressKnownKills = 0;
                burningExpressPendingKills = 0;
                burningExpressCompletedToday = false;
            }
            burningExpressPendingKills++;
            int total = Math.min(killsPerDay, burningExpressKnownKills + burningExpressPendingKills);
            return new BurningExpressKillTick(burningExpressPendingKills, total);
        }
    }

    public BurningExpressPending getBurningExpressPending() {
        synchronized (burningExpressPendingLock) {
            return new BurningExpressPending(burningExpressPendingRunId, burningExpressPendingDate,
                    burningExpressPendingKills, burningExpressKnownKills, burningExpressKnownDay,
                    burningExpressCompletedToday);
        }
    }

    public BurningExpressPending drainBurningExpressPending() {
        synchronized (burningExpressPendingLock) {
            BurningExpressPending pending = new BurningExpressPending(burningExpressPendingRunId,
                    burningExpressPendingDate, burningExpressPendingKills, burningExpressKnownKills,
                    burningExpressKnownDay, burningExpressCompletedToday);
            burningExpressPendingKills = 0;
            return pending;
        }
    }

    public void restoreBurningExpressPending(long runId, String dateKey, int kills) {
        if (kills <= 0 || runId <= 0 || dateKey == null || dateKey.isEmpty()) {
            return;
        }
        synchronized (burningExpressPendingLock) {
            if (burningExpressPendingKills == 0) {
                burningExpressPendingRunId = runId;
                burningExpressPendingDate = dateKey;
                burningExpressPendingKills = kills;
            } else if (burningExpressPendingRunId == runId && dateKey.equals(burningExpressPendingDate)) {
                burningExpressPendingKills += kills;
            }
        }
    }

    public record ShinePassTimeGiftSession(long runId, String sessionDate, long startMs) {
    }

    public void startShinePassTimeGift(long runId, String sessionDate, long startMs) {
        if (runId <= 0 || sessionDate == null || sessionDate.isEmpty() || startMs <= 0) {
            return;
        }
        synchronized (shinePassLock) {
            shinePassTimeGiftRunId = runId;
            shinePassTimeGiftSessionDate = sessionDate;
            shinePassTimeGiftStartMs = startMs;
        }
    }

    public ShinePassTimeGiftSession getShinePassTimeGiftSession() {
        synchronized (shinePassLock) {
            if (shinePassTimeGiftRunId <= 0 || shinePassTimeGiftStartMs <= 0) {
                return null;
            }
            return new ShinePassTimeGiftSession(shinePassTimeGiftRunId, shinePassTimeGiftSessionDate,
                    shinePassTimeGiftStartMs);
        }
    }

    public ShinePassTimeGiftSession drainShinePassTimeGiftSession() {
        synchronized (shinePassLock) {
            ShinePassTimeGiftSession session = shinePassTimeGiftRunId > 0 && shinePassTimeGiftStartMs > 0
                    ? new ShinePassTimeGiftSession(shinePassTimeGiftRunId, shinePassTimeGiftSessionDate,
                            shinePassTimeGiftStartMs)
                    : null;
            shinePassTimeGiftRunId = 0L;
            shinePassTimeGiftSessionDate = null;
            shinePassTimeGiftStartMs = 0L;
            return session;
        }
    }

    public void restoreShinePassTimeGiftSession(long runId, String sessionDate, long startMs) {
        if (runId <= 0 || sessionDate == null || sessionDate.isEmpty() || startMs <= 0) {
            return;
        }
        synchronized (shinePassLock) {
            if (shinePassTimeGiftStartMs <= 0) {
                shinePassTimeGiftRunId = runId;
                shinePassTimeGiftSessionDate = sessionDate;
                shinePassTimeGiftStartMs = startMs;
            }
        }
    }

    public void updateShinePassCache(long runId, boolean premiumActive, long epoch) {
        synchronized (shinePassLock) {
            shinePassKnownRunId = runId;
            shinePassKnownEpoch = epoch;
            shinePassKnownLoaded = true;
            shinePassKnownPremium = premiumActive;
        }
    }

    public Boolean getCachedShinePassPremium(long runId, long epoch) {
        synchronized (shinePassLock) {
            if (!shinePassKnownLoaded || shinePassKnownRunId != runId || shinePassKnownEpoch != epoch) {
                return null;
            }
            return shinePassKnownPremium;
        }
    }

    public void clearShinePassCache() {
        synchronized (shinePassLock) {
            shinePassKnownLoaded = false;
            shinePassKnownRunId = 0L;
            shinePassKnownEpoch = 0L;
            shinePassKnownPremium = false;
        }
    }

    public void setBossPractice(boolean bossPractice) {
        this.bossPractice = bossPractice;
        bossPracticeSetAt = System.currentTimeMillis();
    }

    /** maps where GMS shows the Quick Move entries (button y) besides QuickMoveModule's towns, or doesn't (n) */
    private static final java.util.function.Supplier<Map<Integer, Boolean>> QUICK_MOVE_BUTTON =
            net.swordie.ms.loaders.DataTable.cached("quick-move-button", t -> {
                Map<Integer, Boolean> m = new HashMap<>();
                for (var r : t.rows()) {
                    m.put(r.i("map"), r.b("button"));
                }
                return m;
            });

    public static boolean hasQuickMoveButton(int fieldId) {
        Boolean listed = QUICK_MOVE_BUTTON.get().get(fieldId);
        if (listed != null && !listed) {
            return false;
        }
        return QuickMoveModule.isTown(fieldId) || listed != null;
    }

    public List<QuickMoveInfo> getAvailableQuickMoves() {
        return quickMovesFor(getFieldID(), getField().isChannelField(), getInstance() != null);
    }

    /** The Quick Move entries sent on entering a field: none outside the button maps or in an instance. */
    public static List<QuickMoveInfo> quickMovesFor(int fieldId, boolean channelField, boolean inInstance) {
        if (inInstance || !hasQuickMoveButton(fieldId)) {
            return new ArrayList<>();
        }
        return GameConstants.getQuickMoveInfos().stream()
                .filter(qmi -> !qmi.isNoInstances() || channelField)
                .collect(Collectors.toList());
    }

    public Instance getInstance() {
        return instance;
    }

    public int getJustAcceptedQuestId() {
        return justAcceptedQuestId;
    }

    public long getJustAcceptedAt() {
        return justAcceptedAt;
    }

    public void setJustAcceptedQuest(int questId, long at) {
        justAcceptedQuestId = questId;
        justAcceptedAt = at;
    }

    private void showProperUI(int fromField, int toField) {
        if (GameConstants.getMaplerunnerField(toField) > 0 && GameConstants.getMaplerunnerField(fromField) <= 0) {
            write(FieldPacket.openUI(UIType.PLATFORM_STAGE_LEAVE));
        } else if (GameConstants.getMaplerunnerField(fromField) > 0 && GameConstants.getMaplerunnerField(toField) <= 0) {
            write(FieldPacket.closeUI(UIType.PLATFORM_STAGE_LEAVE));
        }
    }

    public int calculateBulletIDForAttack() {
        Item weapon = getEquippedInventory().getFirstItemByBodyPart(BodyPart.Weapon);
        if (weapon == null) {
            return 0;
        }
        Predicate<Item> p;
        int id = weapon.getItemId();

        if (ItemConstants.isClaw(id)) {
            p = i -> ItemConstants.isThrowingStar(i.getItemId());
        } else if (ItemConstants.isBow(id)) {
            p = i -> ItemConstants.isBowArrow(i.getItemId());
        } else if (ItemConstants.isXBow(id)) {
            p = i -> ItemConstants.isXBowArrow(i.getItemId());
        } else if (ItemConstants.isGun(id)) {
            p = i -> ItemConstants.isBullet(i.getItemId());
        } else {
            return 0;
        }
        Item i = getConsumeInventory().getItems().stream().sorted(Comparator.comparing(Item::getBagIndex)).filter(p).findFirst().orElse(null);
        return i != null ? i.getItemId() : 0;
    }

    public int getBulletIDForAttack() {
        return bulletIDForAttack;
    }

    public void setBulletIDForAttack(int bulletIDForAttack) {
        this.bulletIDForAttack = bulletIDForAttack;
    }

    public void setShop(NpcShopDlg shop) {
        this.shop = shop == null ? null : shop.visibleTo(this);
    }

    public NpcShopDlg getShop() {
        return shop;
    }

    /** Whether an opened bag of the item's kind takes it whole (see addItemToInventoryInternal). */
    private boolean fitsInBag(Item item) {
        ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
        return ii != null && item.getQuantity() <= ii.getSlotMax()
                && BagItemModule.bagFor(this, item.getInvType(), item.getItemId()) != null;
    }

    /** Whether addItemToInventory has room for the item: a free slot or a stack in its tab, or an opened bag of its kind. */
    public boolean hasRoomFor(Item item) {
        return fitsInBag(item) || hasSpaceFor(item.getItemId(), Math.max(1, item.getQuantity()));
    }

    public boolean canHold(Item item) {
        List<Item> canHoldList = new ArrayList<>();
        canHoldList.add(item);
        return canHold(canHoldList);
    }

    public boolean canHold(Item item, int quantity) {
        List<Item> canHoldList = new ArrayList<>();
        canHoldList.add(item);
        item.setQuantity(quantity);
        return canHold(canHoldList);
    }

    /**
     * Checks if this Char can hold an Item in their inventory, assuming that its quantity is 1.
     *
     * @param id       the item's itemID
     * @param quantity the item's quantity
     * @return whether or not this Char can hold an item in their inventory
     */
    public boolean canHoldItem(int id, int quantity) {
        return !isOneOfAKindBlocked(id, quantity) && hasSpaceForItem(id, quantity);
    }

    /** canHoldItem without the one-of-a-kind rule: only whether there's room. */
    private boolean hasSpaceForItem(int id, int quantity) {
        return hasSpaceForItem(id, quantity, null);
    }

    /** @param dateExpire the expiry a stack must have to take the item in a full tab, null for any */
    private boolean hasSpaceForItem(int id, int quantity, FileTime dateExpire) {
        boolean canHold;
        boolean isEquip = ItemConstants.isEquip(id);

        ItemInfo ii;
        InvType it;
        Inventory inv;

        if (!isEquip) {
            ii = ItemData.getItemInfoByID(id);
            if (ii == null) {
                return false;
            }
            it = ii.getInvType();
            inv = getInventoryByType(it);
        } else {
            ii = null;
            it = roomTab(id);
            inv = getInventoryByType(it);
        }

        if (!it.isStackable(id)) {
            // Non stackables, such as Equips/Rechargables/Pets
            return !inv.isFull();
        } else {
            //Item
            if (!inv.isFull()) {
                return true;
            }

            Item curItem = inv.getStackFor(id, dateExpire); // the first stack it merges into that's not maxStack
            canHold = (curItem != null && curItem.getQuantity() + quantity <= ii.getSlotMax());
        }
        return canHold;
    }

    public boolean canHold(int id, int quantity) {
        return !isOneOfAKindBlocked(id, quantity) && hasSpaceFor(id, quantity);
    }

    /** canHold(id, quantity) without the one-of-a-kind rule. */
    private boolean hasSpaceFor(int id, int quantity) {
        Item item = ItemData.getItemDeepCopy(id);
        if (item == null) {
            return false;
        }
        item.setQuantity(quantity);
        return hasSpaceFor(item);
    }

    /** Whether addItemToInventory has room for the item in its tab (bags aside), as it splits and stacks it. */
    private boolean hasSpaceFor(Item item) {
        return hasSpaceFor(Collections.singletonList(item));
    }

    /** The one room check of canHold and addItemToInventory: each item takes the stacks addItemToInventory makes. */
    private boolean hasSpaceFor(Collection<Item> items) {
        List<Item> stacks = new ArrayList<>();
        for (Item item : items) {
            if (!addStacks(item, stacks)) {
                return false;
            }
        }
        return canHold(stacks, deepCopyForInvCheck(stacks));
    }

    /**
     * Adds the stacks the item goes in as (addItemToInventoryInternal): one per slotMax when there's more than
     * slotMax of a stackable item (one each when slotMax is 1), else the item itself.
     *
     * @return false when the stacks can't fit in the tab's empty slots (plus one stack topping up a partial one)
     */
    private boolean addStacks(Item item, List<Item> stacks) {
        int id = item.getItemId();
        ItemInfo ii = ItemConstants.isEquip(id) ? null : ItemData.getItemInfoByID(id);
        InvType type = item.getInvType() != null ? item.getInvType() : ii == null ? null : ii.getInvType();
        int quantity = item.getQuantity();
        if (ii == null || type == null || ii.getSlotMax() < 1 || quantity <= ii.getSlotMax()
                || !type.isStackable(id)) {
            stacks.add(item); // a recharged set above slotMax, a pet, an equip, ... is one
            return true;
        }
        int slotMax = ii.getSlotMax();
        Inventory inv = getInventoryByType(type);
        if (inv == null || (quantity + (long) slotMax - 1) / slotMax > inv.getEmptySlots() + 1) {
            return false;
        }
        for (int left = quantity; left > 0; left -= slotMax) {
            Item stack = item.deepCopy();
            stack.setQuantity(Math.min(left, slotMax));
            stacks.add(stack);
        }
        return true;
    }

    /** The tab an item takes room in: an equip goes to EQUIP, or DEC when it's cash; others by their item data. */
    private static InvType roomTab(int id) {
        if (ItemConstants.isEquip(id)) {
            return ItemConstants.isCash(id) ? DEC : EQUIP;
        }
        ItemInfo ii = ItemData.getItemInfoByID(id);
        return ii == null ? null : ii.getInvType();
    }

    /**
     * Recursive function that checks if this Char can hold a list of items in their inventory.
     *
     * @param items the list of items this char should be able to hold
     * @return whether or not this Char can hold the list of items
     */
    public boolean canHold(List<Item> items) {
        // one-of-a-kind items (info/only): at most one, counting the ones already held
        Map<Integer, Integer> counts = new HashMap<>();
        for (Item item : items) {
            counts.merge(item.getItemId(), Math.max(1, item.getQuantity()), Integer::sum);
        }
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            if (isOneOfAKindBlocked(e.getKey(), e.getValue())) {
                return false;
            }
        }
        return hasSpaceFor(items);
    }

    /**
     * @return whether getting quantity of this item would break its one-of-a-kind rule (Item.wz / Character.wz
     * info/only): more than one, or one more while one is already held (equipped included)
     */
    public boolean isOneOfAKindBlocked(int itemId, int quantity) {
        return ItemData.isOneOfAKind(itemId) && (quantity > 1 || hasItem(itemId));
    }

    private boolean canHold(List<Item> items, Char deepCopiedChar) {
        // explicitly use a Char param to avoid accidentally adding items
        if (items.size() == 0) {
            return true;
        }

        Item item = items.get(0);
        if (hasSpaceForItem(item.getItemId(), item.getQuantity(), item.getDateExpire())) {
            Inventory inv = deepCopiedChar.getInventoryByType(item.getInvType());

            //Can't have an early out, because items can be part of multiple inventories
            /*if (inv.getEmptySlots() >= items.size()) {
                return true;
            }*/

            // a full tab only has room by stacking, which takes no new slot
            if (!inv.isFull()) {
                Item placed = item.deepCopy();
                placed.setBagIndex(inv.getFirstOpenSlot());
                inv.getItems().add(placed);
            }
            items.remove(item);
            return deepCopiedChar.canHold(items, deepCopiedChar);
        } else {
            return false;
        }

    }

    /**
     * A stand-in for room checks that add to it: copies of the tabs the items go into (their items copied too), and an
     * empty zero-slot tab for every other one, so the real items stay as they are.
     */
    public Char deepCopyForInvCheck(Collection<Item> items) {
        Set<InvType> tabs = EnumSet.noneOf(InvType.class);
        for (Item item : items) {
            if (item.getInvType() != null) {
                tabs.add(item.getInvType());
            }
            InvType roomTab = roomTab(item.getItemId());
            if (roomTab != null) {
                tabs.add(roomTab);
            }
        }
        Char chr = new Char();
        chr.setEquippedInventory(copyOf(getEquippedInventory(), tabs));
        chr.setEquipInventory(copyOf(getEquipInventory(), tabs));
        chr.setConsumeInventory(copyOf(getConsumeInventory(), tabs));
        chr.setEtcInventory(copyOf(getEtcInventory(), tabs));
        chr.setInstallInventory(copyOf(getInstallInventory(), tabs));
        chr.setCashInventory(copyOf(getCashInventory(), tabs));
        chr.setDecInventory(copyOf(getDecInventory(), tabs));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static Inventory copyOf(Inventory inv, Set<InvType> tabs) {
        if (inv == null) {
            return null;
        }
        return tabs.contains(inv.getType()) ? inv.deepCopy() : new Inventory(inv.getType(), 0);
    }

    /**
     * Returns the set of personal (i.e., non-account) friends of this Char.
     *
     * @return The set of personal friends
     */
    public Set<Friend> getFriends() {
        if (friends == null) {
            friends = friendDao.byChar(this);
        }

        return friends;
    }

    public void setFriends(Set<Friend> friends) {
        this.friends = friends;
    }

    /**
     * Returns the total list of friends of this Char + the owning Account's friends.
     *
     * @return The total list of friends
     */
    public Set<Friend> getAllFriends() {
        Set<Friend> res = new HashSet<>(getFriends());
        res.addAll(getUser().getFriends());
        return res;
    }

    public Friend getFriendByCharID(int charID) {
        return getFriends().stream().filter(f -> f.getFriendID() == charID).findAny().orElse(null);
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
        if (account != null && account.getTrunk() != null) {
            account.getTrunk().setChr(this);
        }
    }

    /**
     * The account this character was loaded with. Unlike {@link #setAccount}, the account's storage stays with the
     * character being played.
     */
    public void setLoadedAccount(Account account) {
        this.account = account;
    }

    public void removeFriend(Friend friend) {
        if (friend != null) {
            friend.setChr(null);
            getFriends().remove(friend);
            friendDao.delete(friend);
        }
    }

    public void removeFriendByID(int charID) {
        removeFriend(getFriendByCharID(charID));
    }

    public void addFriend(Friend friend) {
        if (getFriendByCharID(friend.getFriendID()) == null) {
            friend.setChr(this);
            getFriends().add(friend);
        }
    }

    public List<Macro> getMacros() {
        if (macros == null) {
            macros = macroDao.byChar(this);
        }
        return macros;
    }

    public Set<DamageSkinSaveData> getSavedDamageSkins() {
        if (savedDamageSkins == null) {
            savedDamageSkins = new HashSet<>(dssdDao.byChar(this));
            if (savedDamageSkins.stream().noneMatch(d -> d.getDamageSkinID() == 0)) {
                savedDamageSkins.add(new DamageSkinSaveData(0, ItemConstants.BASIC_DAMAGE_SKIN, false,
                        DamageSkinSaveData.DEFAULT_DESCRIPTION));
            }
        }
        return savedDamageSkins;
    }

    public void saveDamageSkin(DamageSkinSaveData dssd) {
        if (dssd.getDamageSkinID() == 0) {
            if (getStoredDamageSkinBySkinID(0) != null) {
                return; // one Basic in storage, whichever of its items gave it
            }
            // the Basic skin: the hidden copy becomes the stored one, so the collection keeps a single Basic
            DamageSkinSaveData hidden = getSavedDamageSkins().stream().filter(DamageSkinSaveData::isHiddenDefault)
                    .findAny().orElse(null);
            if (hidden != null) {
                hidden.setItemID(dssd.getItemID());
                hidden.setDescription(dssd.getDescription());
                hidden.setDateExpire(dssd.getDateExpire());
                return;
            }
        }
        if (getSavedDamageSkinByItemID(dssd.getItemID()) == null) {
            getSavedDamageSkins().add(dssd);
        }
    }

    /** A skin of this id the player stored (shown in storage); the hidden Basic skin doesn't count. */
    public DamageSkinSaveData getStoredDamageSkinBySkinID(int skinID) {
        return getSavedDamageSkins().stream().filter(d -> d.getDamageSkinID() == skinID && !d.isHiddenDefault())
                .findAny().orElse(null);
    }

    /** A stored skin from this item (shown in storage); the hidden Basic skin doesn't count. */
    public DamageSkinSaveData getStoredDamageSkinByItemID(int itemID) {
        return getSavedDamageSkins().stream().filter(d -> d.getItemID() == itemID && !d.isHiddenDefault())
                .findAny().orElse(null);
    }

    public void removeSavedDamageSkin(DamageSkinSaveData dssd) {
        if (dssd != null) {
            getSavedDamageSkins().remove(dssd);
            dssdDao.delete(dssd);
        }
    }

    /**
     * Drops the saved damage skins whose time ran out. The applied one falls back to a saved skin of the same id, else
     * the default skin; online, the collection and the skin shown are sent again.
     */
    public void removeExpiredDamageSkins(long nowMillis, boolean online) {
        List<DamageSkinSaveData> expired = getSavedDamageSkins().stream().filter(s -> s.isExpiredAt(nowMillis)).toList();
        if (expired.isEmpty()) {
            return;
        }
        expired.forEach(this::removeSavedDamageSkin);
        DamageSkinSaveData applied = damageSkin;
        Quest record = getQuestManager().getQuestById(QuestConstants.DAMAGE_SKIN);
        int appliedSkinId;
        boolean appliedExpired;
        if (applied != null && applied.getItemID() != 0) {
            appliedSkinId = applied.getDamageSkinID();
            appliedExpired = applied.isExpiredAt(nowMillis)
                    || expired.stream().anyMatch(s -> s.getItemID() == applied.getItemID());
        } else {
            // at login the skin isn't applied yet: the record names it
            String recorded = record == null ? null : record.getQRValue();
            appliedSkinId = recorded != null && recorded.matches("-?\\d+") ? Integer.parseInt(recorded) : -1;
            appliedExpired = expired.stream().anyMatch(s -> s.getDamageSkinID() == appliedSkinId);
        }
        if (appliedExpired) {
            DamageSkinSaveData fallback = getSavedDamageSkinBySkinID(appliedSkinId);
            if (fallback == null) {
                fallback = getSavedDamageSkinBySkinID(DamageSkinSaveData.DEFAULT_SKIN.getDamageSkinID());
            }
            setDamageSkin(fallback);
            if (record != null) {
                record.setQrValue(String.valueOf(getDamageSkin().getDamageSkinID()));
            }
        }
        if (!online) {
            return;
        }
        write(UserLocal.damageSkinResult(DamageSkinResult.collection(this)));
        if (appliedExpired) {
            if (getField() != null) {
                getField().broadcastPacket(UserPacket.setDamageSkin(this));
            } else {
                write(UserPacket.setDamageSkin(this));
            }
            if (record != null) {
                write(WvsContext.message(MessagePacket.questRecordMessage(record)));
            }
        }
    }

    public DamageSkinSaveData getSavedDamageSkinByItemID(int itemID) {
        return getSavedDamageSkins().stream().filter(d -> d.getItemID() == itemID).findAny().orElse(null);
    }

    public DamageSkinSaveData getSavedDamageSkinBySkinID(int skinID) {
        return getSavedDamageSkins().stream().filter(d -> d.getDamageSkinID() == skinID).findAny().orElse(null);
    }

    public void setMacros(List<Macro> macros) {
        this.macros = macros;
    }

    public void encodeDamageSkins(OutPacket outPacket) {
        DamageSkinSaveData defaultSkin = DamageSkinSaveData.DEFAULT_SKIN;
        outPacket.encodeByte(true); // hasDamageSkins. Always true in this design.

        // check ida for structure
        if (getDamageSkin() != null) {
            getDamageSkin().encode(outPacket);
        } else {
            defaultSkin.encode(outPacket);
        }

        if (getPremiumDamageSkin() != null) {
            getPremiumDamageSkin().encode(outPacket);
        } else {
            defaultSkin.encode(outPacket);
        }

        defaultSkin.encode(outPacket); // unit damage skin

        outPacket.encodeShort(GameConstants.DAMAGE_SKIN_MAX_SIZE); // slotCount
        outPacket.encodeShort(getSavedDamageSkins().size());
        for (DamageSkinSaveData dssd : getSavedDamageSkins()) {
            dssd.encode(outPacket);
        }
    }

    /** Whether the wallet can take this change; past the cap it can when the rest fits as Golden Maple Leaves. */
    public boolean canAddMoney(long reqMoney) {
        long total = getMoney() + reqMoney;
        return total >= 0 && (total <= GameConstants.MAX_MONEY || GoldenLeafModule.canBank(this, total));
    }

    public void addPet(Pet pet) {
        getPets().add(pet);
    }

    public void removePet(Pet pet) {
        getPets().remove(pet);
    }

    public void initPets() {
        HeroicPetLife.expire(this);
        var activePets = getCashInventory().getItems()
                .stream()
                .filter(i -> i instanceof PetItem && ((PetItem) i).getActiveState() > 0)
                .map(i -> (PetItem) i).collect(Collectors.toList());
        for (PetItem pi : activePets) {
            if (pi.addBuiltInSkills()) {
                pi.updateToChar(this);
            }
            Pet p = getPets().stream().filter(pet -> pet.getItem().equals(pi)).findAny().orElse(null);
            if (p == null) {
                // only create a new pet if the active state is > 0 (active), but isn't added to our own list yet
                p = pi.createPet(this);
                p.setIdx(pi.getActiveState() - 1);
                addPet(p);
            }
            p.setPosition(getPosition());
            if (VanishPetFields.vanishesPets(getField())) {
                continue;
            }
            getField().broadcastPacket(UserLocal.petActivateChange(p, true, (byte) 0));
            PetItem.syncSetSkills(this, pi.getItemId(), null);
        }

        updatePetIgnoredItemList();
    }

    public Pet getPetByIdx(int idx) {
        return getPets().stream()
                .filter(p -> p.getIdx() == idx)
                .findAny()
                .orElse(null);
    }

    public int getFirstPetIdx() {
        int chosenIdx = -1;
        for (int i = 0; i < GameConstants.MAX_PET_AMOUNT; i++) {
            Pet p = getPetByIdx(i);
            if (p == null) {
                chosenIdx = i;
                break;
            }
        }
        return chosenIdx;
    }

    /**
     * Initializes the equips' enchantment stats.
     */
    public void initEquips() {
        for (Equip e : getEquippedInventory()
                .getItems()
                .stream()
                .filter(e -> e instanceof Equip)
                .map(e -> (Equip) e)
                .collect(Collectors.toList())) {
            e.recalcEnchantmentStats();
            if (ItemConstants.isSymbol(e.getItemId())) {
                e.initSymbolStats(e.getSymbolLevel(), e.getSymbolExp(), getJob());
            }
        }
        for (Equip e : getEquipInventory()
                .getItems()
                .stream()
                .filter(e -> e instanceof Equip)
                .map(e -> (Equip) e)
                .collect(Collectors.toList())) {
            e.recalcEnchantmentStats();
            if (ItemConstants.isSymbol(e.getItemId())) {
                e.initSymbolStats(e.getSymbolLevel(), e.getSymbolExp(), getJob());
            }
        }
    }

    public boolean hasSoulWeapon() {
        Equip weapon = (Equip) getEquippedItemByBodyPart(BodyPart.Weapon);
        return weapon != null && weapon.getSoulSocketId() != 0;
    }

    public boolean hasNotMaxSoulMP() {
        return this.getTemporaryStatManager() != null
                && this.getTemporaryStatManager().hasStat(SoulMP)
                && this.getTemporaryStatManager().getOption(SoulMP).nOption < ItemConstants.MAX_SOUL_CAPACITY;
    }

    public void initSoulMP() {
        Equip weapon = (Equip) getEquippedItemByBodyPart(BodyPart.Weapon);
        TemporaryStatManager tsm = getTemporaryStatManager();
        if (hasSoulWeapon() && !tsm.hasStat(SoulMP)) {
            Option o = new Option();
            o.rOption = SoulCollectionConstants.getSoulSkillFromSoulID(weapon.getSoulOptionId());
            o.xOption = ItemConstants.MAX_SOUL_CAPACITY;
            tsm.putCharacterStatValue(SoulMP, o);
            tsm.sendSetStatPacket();
        }
    }

    public boolean hasInvincibilityCTS() {
        TemporaryStatManager tsm = getTemporaryStatManager();
        return tsm.hasStat(IndieNotDamaged) || tsm.hasStat(NotDamaged);
    }

    public void createSoulOrb(Position pos) {
        createSoulOrb(pos, ItemConstants.MOB_DEATH_SOUL_MP_COUNT);
    }

    /** @param gauge how much Soul gauge the kill gives (see SoulWeaponData.getGaugeFromKill) */
    public void createSoulOrb(Position pos, int gauge) {
        Item item = new Item();
        item.setItemId(ItemConstants.SOUL_MP_ITEM_ID);
        Drop drop = new Drop(ItemConstants.SOUL_MP_ITEM_ID, item);
        drop.setNotSoulOrb(false);
        drop.setDropType(DropType.Mesos);

        for (int i = 0; i < ItemConstants.SOUL_ORBS_PER_DEATH; i++) {
            write(DropPool.dropEnterField(drop, pos, this.getId(), false));
            write(DropPool.dropLeaveField(drop.getObjectId(), this.getId(), getPosition()));
            getTemporaryStatManager().addSoulMPFromMobDeath(gauge);
        }
    }

    public MonsterBookInfo getMonsterBookInfo() {
        return monsterBookInfo;
    }

    public void setMonsterBookInfo(MonsterBookInfo monsterBookInfo) {
        this.monsterBookInfo = monsterBookInfo;
    }

    public void setDamageCalc(DamageCalc damageCalc) {
        this.damageCalc = damageCalc;
    }

    public DamageCalc getDamageCalc() {
        return damageCalc;
    }

    /**
     * This character takes the session over from another without a SET_FIELD (a Champion Raid tag): the client keeps
     * its per-session state, so this character's damage random numbers and field keys go on from from's.
     */
    public void continueSessionOf(Char from) {
        if (from.getDamageCalc() != null) {
            setDamageCalc(from.getDamageCalc().forChar(this));
        }
        fieldKey = from.fieldKey;
    }

    /**
     * Gets the current amount of a given stat the character has. Includes things such as skills, items, etc...
     *
     * @param baseStat the requested stat
     * @return the amount of stat
     */
    private double getTotalStatAsDouble(BaseStat baseStat) {
        if (baseStat == null) {
            return 0;
        }
        if (baseStat == BaseStat.mmp && JobConstants.isDemonSlayer(getJob())) {
            return getMaxDemonForce();
        }
        return baseStat.isNonAdditiveStat() ? nonAdditiveStat(baseStat) : additiveStat(baseStat);
    }

    /** Final damage and Ignore Defense: each source multiplies in. */
    private double nonAdditiveStat(BaseStat baseStat) {
        double stat = 0;
        List<Integer> statSet = new ArrayList<>();
        // Stat gained by passives
        if (getNonAddBaseStats().get(baseStat) != null) {
            statSet.addAll(getNonAddBaseStats().get(baseStat));
        }

        // Stat gained by Job specific skills
        if (getJobHandler() != null && getJobHandler().getJobNonAddBaseStat(baseStat) != null) {
            statSet.addAll(getJobHandler().getJobNonAddBaseStat(baseStat)); // Should only be used for 'conditional passives' such as Paladin: Shield Mastery or Bucc: Energy Charged
        }

        // psdWT Skills
        statSet.addAll(getTotalWeaponTypePSDNonAdditive(baseStat));

        // Stat gained by buffs
        if (getTemporaryStatManager().getNonAddBaseStats().get(baseStat) != null) {
            statSet.addAll(getTemporaryStatManager().getNonAddBaseStats().get(baseStat));
        }
        // Stat gained by equips
        var nonAddBaseStat = getEquippedInventory().getNonAddBaseStat(baseStat);
        if (nonAddBaseStat != null) {
            statSet.addAll(nonAddBaseStat);
        }
        // Character potential
        for (Map<BaseStat, Integer> stats : innerAbilityStats()) {
            statSet.add(stats.getOrDefault(baseStat, 0));
        }
        if (getUnion() != null) {
            var unionNonAddBS = this.getUnion().getGridBaseStat(baseStat);
            if (unionNonAddBS > 0) {
                statSet.add(unionNonAddBS);
            }
        }
        // FamiliarCodex System
        if (getFamiliarCodexManager() != null) {
            var fcmNonAddBS = getFamiliarCodexManager().getBaseStat(baseStat);
            if (fcmNonAddBS > 0) {
                statSet.add((int) fcmNonAddBS);
            }
        }
        // HEXA Stat
        if (baseStat == BaseStat.ied) {
            statSet.addAll(HexaEffects.getIgnoreDefense(this));
            statSet.addAll(ErdaLinkEffects.getIgnoreDefense(this));
        }
        statSet = statSet.stream().filter(val -> val != 0).collect(Collectors.toList());

        switch (baseStat) {
            case fd:
                stat = 100;
                for (int s : statSet) {
                    stat *= 1D + s / 100D;
                }
                stat -= 100;
                break;
            case ied:
                stat = 100;
                for (int s : statSet) {
                    stat *= 1D - s / 100D;
                }
                stat = 100 - (int) stat;
                break;
        }
        return stat;
    }

    private double additiveStat(BaseStat baseStat) {
        double stat = 0;
        // Stat allocated by sp
        stat += baseStat.toStat() == null ? 0 : getStat(baseStat.toStat());

        // Stat gained by Union Grid Bonuses (STR/DEX/INT/LUK come after the % stats, like the member bonuses)
        boolean unionFlatStat = baseStat == BaseStat.str || baseStat == BaseStat.dex
                || baseStat == BaseStat.inte || baseStat == BaseStat.luk;
        if (getUnion() != null && !unionFlatStat) {
            stat += this.getUnion().getGridBaseStat(baseStat);
        }

        // HEXA Stat (all but the main stat)
        stat += HexaEffects.getStat(this, baseStat);
        stat += ErdaLinkEffects.getStat(this, baseStat);

        // Stat gained by passives
        if (baseStat.isLevelStat()) {
            stat += getBaseStats().getOrDefault(baseStat, 0L) / 100D;
        } else {
            stat += getBaseStats().getOrDefault(baseStat, 0L);
        }
        // "All Stats" passives and Inner Ability lines count for each of STR, DEX, INT and LUK
        BaseStat allVar = baseStat.getAllStatVar();
        if (allVar != null) {
            stat += getBaseStats().getOrDefault(allVar, 0L);
        }

        // Stat gained by Job specific skills
        if (getJobHandler() != null) {
            stat += getJobHandler().getJobBaseStat(baseStat); // Should only be used for 'conditional passives' such as Paladin: Shield Mastery or Bucc: Energy Charged
        }

        // psdWT Skills
        stat += getTotalWeaponTypePSDAdditive(baseStat);

        // Core Aura - Jett Link Skill
        if (getAccount() != null && getAccount().getCoreAura() != null) {
            stat += getAccount().getCoreAura().getBaseStat(baseStat);
        }

        // Stat gained by buffs
        int ctsStat = getTemporaryStatManager().getBaseStats().getOrDefault(baseStat, 0);
        stat += ctsStat;

        // Stat gained by the stat's corresponding "per level" value from equips (affected by %)
        var levelVar = baseStat.getLevelVar();
        if (levelVar != null) {
            stat += getEquippedInventory().getBaseStat(levelVar) * (getLevel() / 10); // int division intended
        }

        // Stat gained by equips
        stat += getEquippedInventory().getBaseStat(baseStat);
        // a Soul Weapon's gauge: +10 to +20 ATT/MATT with a soul (+1 to +10 without one), by how full it is
        if ((baseStat == BaseStat.pad || baseStat == BaseStat.mad) && getTemporaryStatManager().hasStat(SoulMP)) {
            Item weapon = getEquippedItemByBodyPart(BodyPart.Weapon);
            boolean hasSoul = weapon instanceof Equip && ((Equip) weapon).getSoulOptionId() > 0;
            stat += SoulWeaponData.getGaugeAttBonus(getTemporaryStatManager().getOption(SoulMP).nOption, hasSoul);
        }

        // Max HP per level from passives is raised by Max HP % (a Lv. 260 Hero's 20 per level and 20% show
        // 9240 = (2300 + 200 + 5200) x 1.2 in the client)
        boolean perLevelBeforeRate = levelVar == BaseStat.mhpLv;
        if (perLevelBeforeRate) {
            stat += passivePerLevelStat(getBaseStats(), levelVar, getLevel());
        }

        // Stat gained by the stat's corresponding rate value
        if (baseStat.getRateVar() != null) {
            stat += stat * (getTotalStat(baseStat.getRateVar()) / 100D);
        }

        // Stat gained by the stat's corresponding "per level" value from passives (not affected by %)
        if (levelVar != null && !perLevelBeforeRate) {
            stat += passivePerLevelStat(getBaseStats(), levelVar, getLevel());
        }
        // --- Everything below this doesn't get affected by the rate var

        // Character potential
        for (Map<BaseStat, Integer> stats : innerAbilityStats()) {
            if (baseStat.isLevelStat() && stats.containsKey(baseStat)) {
                stat += 1D / stats.get(baseStat);
            } else {
                stat += stats.getOrDefault(baseStat, 0);
            }
            if (allVar != null) {
                stat += stats.getOrDefault(allVar, 0);
            }
            // "+1 ATT / Magic ATT per X levels" (lv2pad/lv2mad, value X) adds to ATT, not only to the per-level stat
            if (levelVar != null && stats.getOrDefault(levelVar, 0) > 0) {
                stat += getLevel() / stats.get(levelVar);
            }
        }

        // Hyper stat (STR/INT/DEX/LUK)
        stat += getHyperStatValue(baseStat);

        // Stat gained by Union Member Bonuses
        if (getUnion() != null) {
            stat += this.getUnion().getMemberBaseStat(baseStat);
            if (unionFlatStat) {
                stat += this.getUnion().getGridBaseStat(baseStat);
            }
        }

        // Familiar Effect
        if (getFamiliarCodexManager() != null) {
            stat += getFamiliarCodexManager().getBaseStat(baseStat);
        }

        // Arcane Symbols
        stat += getEquippedInventory().getArcBaseStat(baseStat);

        // HEXA Stat main stat
        stat += HexaEffects.getMainStat(this, baseStat);
        stat += ErdaLinkEffects.getFlatStat(this, baseStat);
        if (baseStat == BaseStat.dropR) {
            stat += ShinePass.bonusDropPct(this);
        }
        return stat;
    }

    /** The base stat values of the active Inner Ability lines, in line order. */
    private List<Map<BaseStat, Integer>> innerAbilityStats() {
        List<Map<BaseStat, Integer>> lines = new ArrayList<>();
        for (CharacterPotential cp : getPotentialMan().getActivePotentials()) {
            Skill skill = cp.getSkill();
            if (skill == null) continue;

            SkillInfo si = SkillData.getSkillInfoOrLog(skill.getSkillId(), "inner ability");
            if (si == null) continue;
            lines.add(si.getBaseStatValues(this, skill.getCurrentLevel()));
        }
        return lines;
    }

    private List<Integer> getTotalWeaponTypePSDNonAdditive(BaseStat baseStat) {
        var returnList = new ArrayList<Integer>();

        for (var skill : getPsdWTSkills()) {
            var wt = getEquippedItemByBodyPart(BodyPart.Weapon);

            // No Weapon Being held
            if (wt == null) {
                break;
            }

            var si = SkillData.getSkillInfoById(skill.getSkillId());

            // Skill has no SkillInfo
            if (si == null) {
                continue;
            }

            var skillStatDoubleMap = si.getPsdWT().getOrDefault(ItemConstants.getWeaponType(wt.getItemId()), new HashMap<>());
            for (var entry : skillStatDoubleMap.entrySet()) {
                var bs = entry.getKey().getBaseStat();
                var value = entry.getValue();

                if (bs == baseStat) {
                    returnList.add(value.intValue());
                }
            }
        }

        return returnList;
    }

    private double getTotalWeaponTypePSDAdditive(BaseStat baseStat) {
        var returnVal = 0D;

        for (var skill : getPsdWTSkills()) {
            var wt = getEquippedItemByBodyPart(BodyPart.Weapon);

            // No Weapon Being held
            if (wt == null) {
                break;
            }

            var si = SkillData.getSkillInfoById(skill.getSkillId());

            // Skill has no SkillInfo
            if (si == null) {
                continue;
            }

            var skillStatDoubleMap = si.getPsdWT().getOrDefault(ItemConstants.getWeaponType(wt.getItemId()), new HashMap<>());
            for (var entry : skillStatDoubleMap.entrySet()) {
                var bs = entry.getKey().getBaseStat();
                var value = entry.getValue();

                if (bs == baseStat) {
                    returnVal += value.intValue();
                }
            }
        }

        return returnVal;
    }

    private double getMaxDemonForce() {
        var shield = getEquippedItemByBodyPart(BodyPart.Shield);
        // the base is the character's own max MP (50 for a Demon Slayer, not 10), and the Aegis gives all its Max MP
        // (scrolled, flamed and from Star Force)
        var demonForce = Math.max(10, getStat(Stat.mmp));
        if (shield != null && ItemConstants.isDemonAegis(shield.getItemId())) {
            demonForce += ((Equip) shield).getTotalStat(net.swordie.ms.enums.EquipBaseStat.iMaxMP);
        }
        return demonForce + getHyperStatDfTf();
    }

    /** The Hyper Stat DF/TF: Max Demon Fury for a Demon, Max Time Force for a Zero. */
    private int getHyperStatDfTf() {
        var maxDfSkill = getSkill(SkillConstants.HYPER_STAT_DF);
        var skillInfo = maxDfSkill == null ? null : SkillData.getSkillInfoOrLog(maxDfSkill.getSkillId(), "hyper stat");
        return skillInfo == null ? 0 : skillInfo.getValue(SkillStat.MDF, maxDfSkill.getCurrentLevel());
    }

    /** Zero's Max Time Force: the base Max MP and the Hyper Stat DF/TF. */
    public int getMaxTimeForce() {
        return getMaxMP() + getHyperStatDfTf();
    }

    private double getHyperStatValue(BaseStat baseStat) {
        int skillId = -1;
        switch (baseStat) {
            case str:
                skillId = SkillConstants.HYPER_STAT_STR;
                break;
            case dex:
                skillId = SkillConstants.HYPER_STAT_DEX;
                break;
            case inte:
                skillId = SkillConstants.HYPER_STAT_INT;
                break;
            case luk:
                skillId = SkillConstants.HYPER_STAT_LUK;
                break;
        }

        if (skillId == -1) {
            return 0;
        }

        var skill = getSkill(skillId);
        if (skill == null) {
            return 0;
        }

        var si = SkillData.getSkillInfoOrLog(skillId, "hyper stat");
        if (si == null) {
            return 0;
        }
        var slv = skill.getCurrentLevel();

        var baseStats = si.getBaseStatValues(this, slv);
        if (baseStats.containsKey(baseStat)) {
            return baseStats.get(baseStat);
        }

        return 0;
    }

    public int getTotalStat(BaseStat stat) {
        return (int) getTotalStatAsDouble(stat);
    }

    /**
     * Gets a total list of basic stats that a character has, including from skills, items, etc...
     *
     * @return the total list of basic stats
     */
    public Map<BaseStat, Integer> getTotalBasicStats() {
        Map<BaseStat, Integer> stats = new HashMap<>();
        for (BaseStat bs : BaseStat.values()) {
            stats.put(bs, getTotalStat(bs));
        }
        return stats;
    }

    /**
     * Sets whether or not this user has chosen to use up an item to protect their buffs upon next respawn.
     *
     * @param buffProtector buff protectability
     */
    public boolean isRespawnTokenOffered() {
        return respawnTokenOffered;
    }

    public void setRespawnTokenOffered(boolean respawnTokenOffered) {
        this.respawnTokenOffered = respawnTokenOffered;
    }

    public void setBuffProtector(boolean buffProtector) {
        this.buffProtector = buffProtector;
    }

    /**
     * Returns whether this user has chosen to activate a buff protector for their next respawn.
     *
     * @return buff protectability
     */
    public boolean hasBuffProtector() {
        return buffProtector;
    }

    /**
     * Returns the item the user has for protecting buffs.
     *
     * @return the Item the user has for prtoecting buffs, or null if there is none.
     */
    public Item getBuffProtectorItem() {
        int[] buffItems = {ItemConstants.BUFF_FREEZER, ItemConstants.BUFF_FREEZER_2, ItemConstants.BUFF_FREEZER_ETC};
        Item item = null;
        for (int id : buffItems) {
            item = getConsumeInventory().getItemByItemID(id);
            if (item == null) {
                item = getCashInventory().getItemByItemID(id);
            }
            if (item != null) {
                // just break when an item was found.
                break;
            }
        }
        return item;
    }

    public Item getExpProtectorItem() {
        int[] buffItems = {DeathPenaltyModule.SAFETY_CHARM};
        Item item = null;
        for (int id : buffItems) {
            item = getConsumeInventory().getItemByItemID(id);
            if (item == null) {
                item = getCashInventory().getItemByItemID(id);
            }
            if (item != null) {
                // just break when an item was found.
                break;
            }
        }
        return item;
    }

    public Map<Integer, Long> getSkillCoolTimes() {
        if (skillCoolTimes == null) {
            skillCoolTimes = skillCooltimeDao.byChar(this);
        }
        return skillCoolTimes;
    }

    public void setSkillCoolTimes(Map<Integer, Long> skillCoolTimes) {
        this.skillCoolTimes = skillCoolTimes;
    }

    /**
     * Sets a SkillId on cooltime for nextUsableTime - CurrentTime.
     * Does NOT take into account for Skill Cooltime Reductions
     *
     * @param skillId        Skill that is set on cooldown
     * @param nextusabletime Time when it will be off cooldown
     */
    private void addSkillCoolTime(int skillId, long nextusabletime) {
        getSkillCoolTimes().put(skillId, nextusabletime);
        long remaining = nextusabletime - Util.getCurrentTimeLong();
        // negative ids are the server's own timers (Time Leap's party lockout, aura ticks); the client never sees them
        if (skillId > 0) {
            OutPacket cooltime = UserLocal.skillCooltimeSetM(skillId, (int) remaining);
            if (!holdCooltime(cooltime)) {
                write(cooltime);
            }
        }
        if (remaining > 0 && !SkillConstants.isInternalCooltime(skillId)) {
            EventManager.addEvent(() -> announceCooltimeEnd(skillId, nextusabletime), remaining);
        }
    }

    /** Keeps cooldown packets back until {@link #releaseCooltimes()}; false when they are already held. */
    public synchronized boolean holdCooltimes() {
        if (heldCooltimes != null) {
            return false;
        }
        heldCooltimes = new ArrayList<>();
        return true;
    }

    private synchronized boolean holdCooltime(OutPacket cooltime) {
        if (heldCooltimes == null) {
            return false;
        }
        heldCooltimes.add(cooltime);
        return true;
    }

    public void releaseCooltimes() {
        List<OutPacket> held;
        synchronized (this) {
            held = heldCooltimes;
            heldCooltimes = null;
        }
        if (held != null) {
            held.forEach(this::write);
        }
    }

    private void announceCooltimeEnd(int skillId, long nextusabletime) {
        if (getClient() != null && getSkillCoolTimes().getOrDefault(skillId, 0L) == nextusabletime) {
            write(UserLocal.skillCooltimeSetM(skillId, 0));
        }
    }

    public void addSkillCoolTime(int skillId, int cooldownTimeMS) {
        addSkillCoolTime(skillId, Util.getCurrentTimeLong() + cooldownTimeMS);
        if (SkillConstants.isShowCooltimeInBuffBarSkill(Math.abs(skillId))) {
            applyCooltimeCTS(Math.abs(skillId), cooldownTimeMS);
        }
    }

    /**
     * Ends the cooldown of every skill (hyper and 5th job skills too), but not the server's internal timers that are
     * kept as cooldowns ({@link SkillConstants#isInternalCooltime(int)}).
     */
    public void resetAllSkillCoolTimes() {
        for (int skillId : new ArrayList<>(getSkillCoolTimes().keySet())) {
            if (!SkillConstants.isInternalCooltime(skillId)) {
                resetSkillCoolTime(skillId);
            }
        }
    }

    public void resetSkillCoolTimesOnWaitingRoomEntry() {
        for (int skillId : new ArrayList<>(getSkillCoolTimes().keySet())) {
            if (!SkillConstants.isKeptOnWaitingRoomEntry(skillId)) {
                resetSkillCoolTime(skillId);
            }
        }
    }

    public void resetSkillCoolTime(int skillId) {
        if (hasSkillOnCooldown(skillId)) {
            addSkillCoolTime(skillId, 0);

            if (SkillConstants.isShowCooltimeInBuffBarSkill(skillId)) {
                getTemporaryStatManager().removeStatsBySkill(skillId);
            }
        }
    }

    public long getSkillCooltimeBySkillId(int skillId) {
        return getSkillCoolTimes().getOrDefault(skillId, 0L);
    }

    public void reduceSkillCoolTime(int skillId, int cooltimeReduction) {
        reduceSkillCoolTime(Collections.singletonList(skillId), cooltimeReduction);
    }

    public void reduceSkillCoolTime(List<Integer> skills, int cooltimeReduction) {
        var tuples = new ArrayList<Tuple<Integer, Integer>>();
        skills.forEach(s -> {
            {
                long nextUsableTime = getSkillCooltimeBySkillId(s) - cooltimeReduction;
                getSkillCoolTimes().put(s, nextUsableTime);

                if (SkillConstants.isShowCooltimeInBuffBarSkill(s)) {
                    var tuple = new Tuple<>(s, (int) getRemainingCoolTime(s));
                    tuples.add(tuple);
                }
            }
        });
        write(UserLocal.skillCooltimeReduce(skills, cooltimeReduction));

        if (tuples.size() > 0) {
            applyCooltimeCTS(tuples);
        }
    }

    public long getRemainingCoolTime(int skillId) {
        var nextAvailableTime = getSkillCooltimeBySkillId(skillId);
        long now = Util.getCurrentTimeLong();
        if (now < nextAvailableTime) {
            return nextAvailableTime - now;
        }
        return 0L;
    }

    /**
     * Checks whether or not a skill is currently on cooldown.
     *
     * @param skillID the skill's id to check
     * @return whether or not a skill is currently on cooldown
     */
    public boolean hasSkillOnCooldown(int skillID) {
        return getSkillCooltimeBySkillId(skillID) > Util.getCurrentTimeLong();
    }

    /**
     * Checks if a skill is allowed to be cast, according to its cooltime. If it is allowed, it immediately sets
     * the cooltime and stores the next moment where the skill is allowed. Skills without cooltime are always allowed.
     *
     * @param skillID the skill id of the skill to put on cooldown
     * @return whether or not the skill was allowed
     */
    public boolean checkAndSetSkillCooltime(int skillID, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        SkillCooldownStart.Trigger kind = SkillCooldownStart.kindOf(source);
        List<SkillCooldownStart.Rule> started = SkillCooldownStart.started(skillID, kind);
        boolean skipped = SkillCooldownStart.skips(skillID, kind);
        int rawSkillID = skillID;
        int timeSkill = SkillConstants.getCooltimeTimeSkillID(skillID);
        skillID = SkillConstants.getCorrectCooltimeSkillID(skillID);
        var checkType = getJobHandler().canBypassCooldownCheck(skillID, attackInfo, sui, source);

        // Bypass Both the Cooldown check AND the cooldown set
        if (checkType.equals(BypassCheckAndCooldown)) {
            if (!started.isEmpty() && !isCooldownFreeRequest(skillID, attackInfo, sui, source)) {
                startCooldowns(started, skillID, attackInfo, sui, source);
            }
            return true;
        }

        if (skipped && source.isAttackRequest()) {
            return true;
        }
        if (skipped && source.isSkillRequest() && takePreparedCast(rawSkillID)) {
            // GMS starts Dark Omen's cooldown on the key-down start and still takes the cast that follows it
            return true;
        }
        int checked = started.isEmpty() || source.isAttackRequest() ? skillID : started.get(0).key();
        // Bypass the cooldown check ONLY
        if (!checkType.equals(BypassCheck) && hasSkillOnCooldown(checked)) {
            logCooldownRefusal(checked, source);
            return false;
        } else if (!started.isEmpty()) {
            startCooldowns(started, skillID, attackInfo, sui, source);
            return true;
        } else if (skipped) {
            return true;
        } else {
            int slv = cooldownLevel(timeSkill, attackInfo, sui, source);
            SkillInfo si = slv <= 0 ? null : SkillData.getSkillInfoOrLog(timeSkill, "cooldown");
            if (si != null && si.hasCooltime()) {
                startCooldown(skillID, timeSkill, slv, attackInfo, sui, source);
            }
            return true;
        }
    }

    private int cooldownLevel(int skillID, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        // the level comes from the skill the character owns (Erda Fountain: Erda Shower)
        // Contributed by Arixal (from GitLab).
        Skill skill = getSkill(SkillConstants.getCooltimeLevelSkillID(SkillConstants.getOriginalSkillForSlv(skillID)));
        int slv = skill != null ? skill.getCurrentLevel() : 0;
        if (skill == null && source.isSkillRequest() && sui != null) {
            // a cast of a skill the character has no record of (Sol Hecate's Styx comes with Sol Hecate): the
            // level the cast came with
            slv = Math.max(1, sui.slv);
        } else if (skill == null && attackInfo != null) {
            // a HEXA-boosted attack (Shadow Bite VI): its level comes with the boost node
            slv = HexaModule.boostedCastLevel(this, skillID, attackInfo.slv);
            if (slv <= 0) {
                // a skill a HEXA node only lists has no record: the node's level
                slv = HexaModule.listedSkillLevel(this, skillID);
            }
        }
        return slv;
    }

    private boolean isCooldownFreeRequest(int skillID, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (hasSkillCDBypass() || attackInfo.byUnreliableMemory || sui.byUnreliableMemory) {
            return true;
        }
        if (source.isSkillRequest()) {
            return SixthJobSkills.isFreeUse(this, skillID) || HexaSkillHandler.isDawnCastWithFreeSlot(this, skillID);
        }
        return attackInfo.isNoCoolTimeHeaders() || attackInfo.zeroTag == 1 || attackInfo.summonID > 0
                || attackInfo.dragon && attackInfo.dragonAttackStart == 0
                || SixthJobSkills.isCastHit(this, skillID);
    }

    public boolean startCooldownsOn(int skillID, SkillCooldownStart.Trigger kind) {
        List<SkillCooldownStart.Rule> started = SkillCooldownStart.started(skillID, kind);
        if (started.isEmpty() || hasSkillCDBypass()) {
            return false;
        }
        // a start during the cooldown begins nothing, so it lets no cast through either
        boolean wasReady = !hasSkillOnCooldown(started.get(0).key());
        startCooldowns(started, SkillConstants.getCorrectCooltimeSkillID(skillID), new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.SkillUseRequest);
        if (kind == SkillCooldownStart.Trigger.prepare && wasReady) {
            preparedCastSkill = skillID;
            preparedCastAt = System.currentTimeMillis();
        }
        return true;
    }

    /**
     * How long after a key-down start its cast is still taken past the cooldown that start began. GMS sends the
     * cast about 0.35 s after the start; the rest allows for lag.
     */
    static final long PREPARED_CAST_WINDOW_MS = 3000;
    private transient int preparedCastSkill;
    private transient long preparedCastAt;

    /** @return whether this cast follows its own key-down start, which began its cooldown; the start is used up */
    boolean takePreparedCast(int skillID) {
        boolean taken = preparedCastSkill == skillID && preparedCastSkill != 0
                && System.currentTimeMillis() - preparedCastAt <= PREPARED_CAST_WINDOW_MS;
        if (taken) {
            preparedCastSkill = 0;
        }
        return taken;
    }

    private void startCooldowns(List<SkillCooldownStart.Rule> rules, int requestSkill, AttackInfo attackInfo, SkillUseInfo sui,
                                SkillUseSource source) {
        for (SkillCooldownStart.Rule rule : rules) {
            if (hasSkillOnCooldown(rule.key())) {
                continue;
            }
            if (rule.fixedMs() > 0) {
                addSkillCoolTime(rule.key(), rule.fixedMs());
                continue;
            }
            int slv = cooldownLevel(rule.timeSkill(), attackInfo, sui, source);
            if (slv <= 0) {
                slv = cooldownLevel(requestSkill, attackInfo, sui, source);
            }
            if (slv > 0) {
                startCooldown(rule.key(), rule.timeSkill(), slv, attackInfo, sui, source);
            }
        }
    }

    private transient Map<Integer, Long> skillRefusalLogged;
    private transient HologramSkills hologramSkills;

    public HologramSkills getHologramSkills() {
        if (hologramSkills == null) {
            hologramSkills = new HologramSkills(this);
        }
        return hologramSkills;
    }

    private void logCooldownRefusal(int skillID, SkillUseSource source) {
        if (isRefusalLogDue(skillID)) {
            log.info(String.format("[Cooldown] %s: %s for skill %d refused, %d ms left",
                    getName(), source, skillID, getRemainingCoolTime(skillID)));
        }
    }

    /** Refused casts/attacks are otherwise silent; one line per skill per minute is enough to spot them in a log. */
    private boolean isRefusalLogDue(int skillID) {
        if (net.swordie.ms.ext.ServerHooks.isAutomated(this)) {
            return false;
        }
        if (skillRefusalLogged == null) {
            skillRefusalLogged = new HashMap<>();
        }
        long now = System.currentTimeMillis();
        Long last = skillRefusalLogged.get(skillID);
        if (last != null && now - last < 60_000) {
            return false;
        }
        skillRefusalLogged.put(skillID, now);
        return true;
    }

    public void setSkillCooldown(int skillID, int slv) {
        setSkillCooldown(skillID, slv, new AttackInfo(), new SkillUseInfo(), SkillUseSource.SkillUseRequest);
    }

    /**
     * Sets a skill's cooltime according to their property in the WZ files, and stores the moment where the skill
     * comes off of cooldown. Takes into account for Cooltime Reductions
     *
     * @param skillId the skill's id to set
     * @param slv     the current skill level
     */
    public void setSkillCooldown(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        startCooldown(SkillConstants.getCorrectCooltimeSkillID(skillId), SkillConstants.getCooltimeTimeSkillID(skillId),
                slv, attackInfo, sui, source);
    }

    private void startCooldown(int skillId, int timeSkill, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        SkillInfo si = SkillData.getSkillInfoById(timeSkill);
        if (si != null) {
            int cdInSec = si.getValue(SkillConstants.getCooltimeSkillStat(timeSkill), slv);
            int cdInMillis = cdInSec > 0 ? cdInSec * 1000 : si.getValue(SkillStat.cooltimeMS, slv);

            // Grandis Goddess' Blessing - Nova
            TemporaryStatManager tsm = getTemporaryStatManager();
            Option o = tsm.getOptByCTSAndSkill(BlessingVSkill, Job.GRANDIS_BLESSING_NOVA);
            if (o != null && !SkillConstants.isNoCooltimeResetSkill(skillId)) { // has Nova Blessing
                var remainingBypasses = o.xOption;
                if (remainingBypasses > 0 && Util.succeedProp(o.yOption)) {
                    getJobHandler().deductBypassCountNovaBlessing();
                    return; // Don't set Skill on CD
                }
            }

            // Cooldown Bypass %
            if (!SkillConstants.isNoCooltimeResetSkill(skillId) &&
                    Util.succeedProp(getTotalStat(BaseStat.noCoolProp)) && !SkillConstants.isKeyDownSkill(skillId)) {
                return;
            }

            int alteredcd = getJobHandler().alterCooldownSkill(skillId, slv, attackInfo, sui, source); // for active cd reductions / custom cd reductions
            if (alteredcd >= 0) {
                cdInMillis = alteredcd;
            }

            // CD Reduction
            // (reduceCooltimeR		|  Mercedes Union Bonus  or  Cooldown Cutter Hyper Skill)
            // (reduceCooltime		|  Cooltime -X sec ItemOption)
            int redCdR = getTotalStat(BaseStat.reduceCooltimeR);
            int redCd = getTotalStat(BaseStat.reduceCooltime) * 1000;

            int reductionFromCooldownCutter = SkillConstants.getReduceCooltimeRforSkillId(this, skillId);
            if (reductionFromCooldownCutter > 0) {
                cdInMillis = cdInMillis - (int) (cdInMillis * (reductionFromCooldownCutter / 100D));
            }

            if (!SkillConstants.isNoCooltimeReductionAppliedSkill(skillId)) {
                cdInMillis = reducedCooldown(cdInMillis, redCdR, redCd);
            }

            cdInMillis = HexaSkillHandler.accelerateCooldown(this, skillId, cdInMillis);

            // RuneStone of Skill
            if (getTemporaryStatManager().hasStatBySkillId(RuneStone.LIBERATE_THE_RUNE_OF_SKILL) && cdInMillis > 2000 && !SkillConstants.isNoCooltimeResetSkill(skillId)) {
                cdInMillis = 2000; // the rune's fixCoolTime
            }

            if (!hasSkillCDBypass() && cdInMillis > 0) {
                addSkillCoolTime(skillId, cdInMillis);
                for (int shared : SkillCooldownStart.sharedKeys(skillId)) {
                    if (!hasSkillOnCooldown(shared)) {
                        addSkillCoolTime(shared, cdInMillis);
                    }
                }
            }
        }
    }

    /**
     * A cooldown after the % cut (reduceCooltimeR), which counts on short cooldowns too, then the flat cut
     * (reduceCooltime), which only applies above 5 sec and never takes the cooldown below it.
     */
    static int reducedCooldown(int cdInMillis, int redCdR, int redCdMs) {
        if (redCdR > 0) {
            cdInMillis -= (int) (cdInMillis * (redCdR / 100D));
        }
        if (cdInMillis <= GameConstants.NO_REDUCE_COOLTIME_CD_MS || redCdMs <= 0) {
            return cdInMillis;
        }
        int unusedMS = Math.max(0, redCdMs - Math.max(0, (cdInMillis - GameConstants.COOLTIME_THRESHOLD_MS)));
        int newCd = cdInMillis - Math.max(0, (redCdMs - unusedMS));
        if (unusedMS > 0) {
            int convertToR = unusedMS / GameConstants.UNUSED_COOLTIME_MS_PER_PERCENT;
            newCd -= (int) (newCd * (convertToR / 100D));
        }
        return Math.max(newCd, GameConstants.NO_REDUCE_COOLTIME_CD_MS);
    }

    /**
     * Used for Logging in.
     */
    private void updateCooltimeBuffs() {
        List<Tuple<Integer, Integer>> tuples = new ArrayList<>();
        getSkillCoolTimes().keySet().stream()
                .filter(SkillConstants::isShowCooltimeInBuffBarSkill)
                .forEach(s -> tuples.add(new Tuple<>(Math.abs(s), (int) getRemainingCoolTime(s))));
        if (tuples.size() > 0) {
            applyCooltimeCTS(tuples);
        }
    }

    public void applyCooltimeCTS(int skillId, int cooltimeMS) {
        applyCooltimeCTS(Collections.singletonList(new Tuple<>(skillId, cooltimeMS)));
    }

    public void applyCooltimeCTS(List<Tuple<Integer, Integer>> tuples) {
        for (var tuple : tuples) {
            applyCooltimeCTS(tuple);
        }
        getTemporaryStatManager().sendSetStatPacket();
    }


    /**
     * @Deprecated This method is not to be invoked directly.
     * Use {@link Char#applyCooltimeCTS(int, int)} or {@link Char#applyCooltimeCTS(List)}
     */
    @Deprecated
    private void applyCooltimeCTS(Tuple<Integer, Integer> tuple) {
        var skillId = tuple.getLeft();
        var cooltimeMS = tuple.getRight();
        if (cooltimeMS <= 0) {
            // an ended cooldown: a zero time would make the buff-bar icon permanent
            getTemporaryStatManager().removeStatsBySkill(skillId);
            return;
        }

        var cts = SkillCooltime;

        switch (skillId) {
            case Bishop.HEAVENS_DOOR_SKILL_USE:
                cts = HeavensDoorCooltime;
                break;

            case Bishop.HOLY_MAGIC_SHELL_COOLTIME:
                cts = HolyMagicShellCooltime;
                break;

            case RuneStone.SEALED_RUNE_POWER:
            case RuneStone.FAILED_RUNE_POWER:
                cts = SealedRuneCooltime;
                break;
        }

        var o = new Option(1, skillId, cooltimeMS);
        o.setInMillis(true);
        getTemporaryStatManager().putCharacterStatValue(cts, o, true);
    }

    public CharacterPotentialMan getPotentialMan() {
        return potentialMan;
    }

    public Set<CharacterPotential> getPotentials() {
        if (potentials == null) {
            var loaded = java.util.concurrent.ConcurrentHashMap.<CharacterPotential>newKeySet();
            loaded.addAll(cpDao.byChar(this));
            potentials = loaded;
        }
        return potentials;
    }

    public void setPotentials(Set<CharacterPotential> potentials) {
        this.potentials = potentials;
    }

    /** Honor EXP the client hasn't been told about yet (see addHonorExpQuietly) */
    private transient boolean honorExpPending;
    private transient long honorExpSentAt;
    private transient ScheduledFuture<?> honorExpFlushTimer;
    private final transient Object honorExpLock = new Object();
    private static final long HONOR_EXP_UPDATE_MS = 10_000;

    public int getHonorExp() {
        return getAvatarData().getCharacterStat().getHonorExp();
    }

    /** GMS keeps Honor EXP between 0 and 9,999,999. */
    public static final int MAX_HONOR_EXP = 9_999_999;

    public void setHonorExp(int honorExp) {
        setHonorExp((long) honorExp);
    }

    public void setHonorExp(long honorExp) {
        getAvatarData().getCharacterStat().setHonorExp((int) Math.max(0, Math.min(MAX_HONOR_EXP, honorExp)));
    }

    /**
     * Adds honor exp to this Char, and sends a packet to the client with the new honor exp.
     * Honor exp added may be negative, but the total honor exp will never go below 0.
     *
     * @param exp the exp to add (may be negative)
     */
    public void addHonorExp(int exp) {
        synchronized (honorExpLock) {
            setHonorExp((long) getHonorExp() + exp);
            honorExpPending = true;
            flushHonorExp();
        }
    }

    /**
     * Adds Honor EXP without telling the client yet: every Honor EXP update makes the client show an "Honor EXP"
     * message, which came up for every Medal of Honor picked up. The client gets the total at most every 10 s (the
     * last of a burst once those 10 s are up), and on the next map change ({@link #flushHonorExp}). The server's
     * amount is always up to date.
     */
    public void addHonorExpQuietly(int exp) {
        synchronized (honorExpLock) {
            setHonorExp((long) getHonorExp() + exp);
            honorExpPending = true;
            long wait = honorExpSentAt + HONOR_EXP_UPDATE_MS - System.currentTimeMillis();
            if (wait <= 0) {
                flushHonorExp();
            } else if (honorExpFlushTimer == null) {
                honorExpFlushTimer = EventManager.addEvent(this::flushHonorExp, wait);
            }
        }
    }

    /** Sends the client the Honor EXP gained quietly since the last update, if any. */
    public void flushHonorExp() {
        synchronized (honorExpLock) {
            if (honorExpFlushTimer != null) {
                honorExpFlushTimer.cancel(false);
                honorExpFlushTimer = null;
            }
            if (honorExpPending) {
                honorExpPending = false;
                honorExpSentAt = System.currentTimeMillis();
                write(WvsContext.characterHonorExp(getHonorExp()));
            }
        }
    }

    /** The count the client echoes back on each gauge packet: 1 to 255 per connection, never 0. */
    public int nextExtraSystemSeq() {
        extraSystemSeq = extraSystemSeq % MAX_EXTRA_SYSTEM_SEQ + 1;
        return extraSystemSeq;
    }

    public void markGaugeChanged() {
        gaugeChangedAt = System.currentTimeMillis();
    }

    public int getMsSinceGaugeChange() {
        return (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - gaugeChangedAt);
    }

    public int getDeathCount() {
        return deathCount;
    }

    public void setDeathCount(int deathCount) {
        this.deathCount = deathCount;
    }

    /** A fight's death count: every life left, shown in the death count window. */
    public void startDeathCount(int limit) {
        deathCountLimit = limit;
        deathCount = limit;
        writeDeathCount();
    }

    /** A fight's death count for the map this character is about to enter, shown with that entry. */
    public void prepareDeathCount(int limit) {
        deathCountLimit = limit;
        deathCount = limit;
    }

    /** A death count shown only as the counter (no window). */
    public void startDeathCounter(int count) {
        deathCountLimit = 0;
        deathCount = count;
        write(UserLocal.deathCountInfo2(getId(), count));
    }

    /** The death count as GMS sends it on every map entry: the window with the lives left, else the window off. */
    private void writeDeathCount() {
        if (deathCount > 0 && deathCountLimit > 0) {
            write(UserLocal.deathCountSetup(deathCountLimit, getId(), deathCount));
            for (int i = 0; i < DeathCountMaps.entryCounts(getFieldID()); i++) {
                write(UserLocal.deathCountInfo2(getId(), deathCount));
            }
            return;
        }
        write(UserLocal.deathCountOff());
        if (deathCount > 0) {
            write(UserLocal.deathCountInfo2(getId(), deathCount));
        }
    }

    /** True if this character's own death count, or the fight's gauge (Willpower, Erosion...), revives it in place. */
    public boolean canReviveInBoss() {
        return getDeathCount() > 0 || reviveByFightGauge();
    }

    /** True if no death count is set but the instance's fight gauge still allows a revive in place. */
    public boolean reviveByFightGauge() {
        if (getDeathCount() > 0 || getInstance() == null) {
            return false;
        }
        var helper = net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory
                .getHelperByInstance(getInstance());
        return helper != null && helper.canReviveInFight(this);
    }

    /**
     * Adds a skill to this Char. If the Char already has this skill, just changes the levels.
     *
     * @param skillID      the skill's id to add
     * @param currentLevel the current level of the skill
     * @param masterLevel  the master level of the skill
     */
    public void addSkill(int skillID, int currentLevel, int masterLevel) {
        Skill skill = SkillData.getSkillDeepCopyById(skillID);
        if (skill == null && !SkillConstants.isMakingSkillRecipe(skillID)) {
            log.warn("No such skill found: " + skillID);
            return;
        }
        skill.setCurrentLevel(currentLevel);
        skill.setMasterLevel(masterLevel);
        addSkill(skill);
        write(WvsContext.changeSkillRecordResult(skill));
    }

    public void addSkills(List<Skill> skills) {
        for (Skill skill : skills) {
            addSkill(skill);
        }
        write(WvsContext.changeSkillRecordResult(skills));
    }

    public MemorialCubeInfo getMemorialCubeInfo() {
        return memorialCubeInfo;
    }

    public void setMemorialCubeInfo(MemorialCubeInfo memorialCubeInfo) {
        this.memorialCubeInfo = memorialCubeInfo;
    }

    /** A Heroic session/map transition keeps original flame stats; paid rolls are not refunded. */
    public void clearPendingEnhancementChoices() {
        setMemorialCubeInfo(null);
        setVioletCubeChoice(null); // a Violet Cube roll: the old lines stay
        setUnicubeRoll(null); // a Unicube keep / revert: the new line stays
        if (HeroicRules.type(this) == WorldType.Reboot) {
            setMemorialFlameInfo(null);
        }
    }

    /** A Violet Cube roll waiting for the player's pick, or null. */
    public net.swordie.ms.client.character.items.VioletCubeChoice getVioletCubeChoice() {
        return violetCubeChoice;
    }

    public void setVioletCubeChoice(net.swordie.ms.client.character.items.VioletCubeChoice violetCubeChoice) {
        this.violetCubeChoice = violetCubeChoice;
    }

    /** A Unicube line waiting for the player's keep / revert, or null. */
    public net.swordie.ms.client.character.items.UnicubeRoll getUnicubeRoll() {
        return unicubeRoll;
    }

    public void setUnicubeRoll(net.swordie.ms.client.character.items.UnicubeRoll unicubeRoll) {
        this.unicubeRoll = unicubeRoll;
    }

    public net.swordie.ms.client.character.items.MemorialFlameInfo getMemorialFlameInfo() {
        return memorialFlameInfo;
    }

    public void setMemorialFlameInfo(net.swordie.ms.client.character.items.MemorialFlameInfo memorialFlameInfo) {
        this.memorialFlameInfo = memorialFlameInfo;
    }

    public FamiliarCodexManager getFamiliarCodexManager() {
        return familiarCodexManager;
    }

    public void setFamiliarCodexManager(FamiliarCodexManager familiarCodexManager) {
        this.familiarCodexManager = familiarCodexManager;
    }

    public void summonFamiliars() {
        getFamiliarCodexManager().summonFamiliars();
    }

    public void banishFamiliars() {
        getFamiliarCodexManager().banishFamiliars();
    }

    public Set<Familiar> getFamiliars() {
        return getFamiliarCodexManager().getFamiliars();
    }

    public void setFamiliars(Set<Familiar> familiars) {
        getFamiliarCodexManager().setFamiliars(familiars);
    }

    public Familiar getFamiliarByID(int familiarID) {
        return getFamiliarCodexManager().getFamiliarByID(familiarID);
    }

    public void addFamiliar(Familiar familiar) {
        getFamiliarCodexManager().addFamiliar(familiar);
    }

    public boolean hasSkillCDBypass() {
        return skillCDBypass;
    }

    public void setSkillCDBypass(boolean skillCDBypass) {
        this.skillCDBypass = skillCDBypass;
    }

    /** Every skill that stores uses gets them all back, as entering a boss waiting room gives: Ascent uses and job stacks. */
    public void fillStackSkills() {
        SixthJobSkills.onWaitingRoomEntry(this);
        if (getJobHandler() != null) {
            getJobHandler().fillStacksOnWaitingRoomEntry();
        }
    }

    /** With the cooldown bypass on, a cast's spent stacks come straight back (at most every CD_BYPASS_STACK_FILL_MS). */
    public void keepStacksFullOnCdBypass(int skillId) {
        if (!hasSkillCDBypass()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - cdBypassStackFillAt < CD_BYPASS_STACK_FILL_MS) {
            return;
        }
        cdBypassStackFillAt = now;
        if (SixthJobSkills.hasRunUses(skillId)) {
            SixthJobSkills.onWaitingRoomEntry(this);
        }
        if (getJobHandler() != null) {
            getJobHandler().fillStacksOnWaitingRoomEntry();
        }
    }


    public Set<StolenSkill> getStolenSkills() {
        if (stolenSkills == null) {
            stolenSkills = stolenSkillDao.byChar(this);
        }
        return stolenSkills;
    }

    public void setStolenSkills(Set<StolenSkill> stolenSkills) {
        this.stolenSkills = stolenSkills;
    }

    public void addStolenSkill(StolenSkill stolenSkill) {
        getStolenSkills().add(stolenSkill);
    }

    public void removeStolenSkill(StolenSkill stolenSkill) {
        if (stolenSkill != null) {
            getStolenSkills().remove(stolenSkill);
            stolenSkillDao.delete(stolenSkill);
        }
    }

    public StolenSkill getStolenSkillByPosition(int position) {
        return getStolenSkills().stream().filter(ss -> ss.getPosition() == position).findAny().orElse(null);
    }

    public StolenSkill getStolenSkillBySkillId(int skillId) {
        return getStolenSkills().stream().filter(ss -> ss.getSkillId() == skillId).findAny().orElse(null);
    }


    public Set<ChosenSkill> getChosenSkills() {
        if (chosenSkills == null) {
            chosenSkills = chosenSkillDao.byChar(this);
        }
        return chosenSkills;
    }

    public void setChosenSkills(Set<ChosenSkill> chosenSkills) {
        this.chosenSkills = chosenSkills;
    }

    public void addChosenSkill(ChosenSkill chosenSkill) {
        getChosenSkills().add(chosenSkill);
    }

    public void removeChosenSkill(ChosenSkill chosenSkill) {
        if (chosenSkill != null) {
            getChosenSkills().remove(chosenSkill);
            chosenSkillDao.delete(chosenSkill);
        }
    }

    public ChosenSkill getChosenSkillByPosition(int position) {
        return getChosenSkills().stream().filter(ss -> ss.getPosition() == position).findAny().orElse(null);
    }

    public boolean isChosenSkillInStolenSkillList(int skillId) {
        return getStolenSkills().stream().filter(ss -> ss.getSkillId() == skillId).findAny().orElse(null) != null;
    }

    public Map<BaseStat, Long> getBaseStats() {
        return baseStats;
    }

    public Map<BaseStat, List<Integer>> getNonAddBaseStats() {
        return nonAddBaseStats;
    }

    /** A passive's per-level stat: lv2str/dex/int/luk are hundredths per level (50 = +1 per 2 levels), lv2mhp/lv2mmp whole points per level. */
    static double passivePerLevelStat(Map<BaseStat, Long> baseStats, BaseStat levelVar, int level) {
        double perLevel = baseStats.getOrDefault(levelVar, 0L);
        if (levelVar == BaseStat.strLv || levelVar == BaseStat.dexLv || levelVar == BaseStat.intLv || levelVar == BaseStat.lukLv) {
            perLevel /= 100D;
        }
        return perLevel * level;
    }

    /**
     * Adds a BaseStat's amount to this Char's BaseStat cache.
     *
     * @param bs     The BaseStat
     * @param amount the amount of BaseStat to add
     */
    public void addBaseStat(BaseStat bs, int amount) {
        if (bs != null) {
            if (bs.isNonAdditiveStat()) {
                if (!getNonAddBaseStats().containsKey(bs)) {
                    getNonAddBaseStats().put(bs, new ArrayList<>());
                }
                getNonAddBaseStats().get(bs).add(amount);
            } else {
                getBaseStats().put(bs, getBaseStats().getOrDefault(bs, 0L) + amount);
            }
        }
    }

    /**
     * Removes a BaseStat's amount from this Char's BaseStat cache.
     *
     * @param bs     The BaseStat
     * @param amount the amount of BaseStat to remove
     */
    public void removeBaseStat(BaseStat bs, int amount) {
        if (bs != null && bs.isNonAdditiveStat()) {
            List<Integer> values = getNonAddBaseStats().get(bs);
            if (values != null) {
                values.remove(Integer.valueOf(amount));
            }
            return;
        }
        addBaseStat(bs, -amount);
    }

    public void addItemToInventory(int id, int quantity) {
        addItemToInventory(id, quantity, FileTime.MAX_TIME());
    }

    /** Item scripts' form: an item that expires after amount of unit ("day", "hour" or "minute"). */
    public void addItemToInventory(int id, int quantity, String unit, int amount) {
        long ms = switch (unit == null ? "" : unit.toLowerCase()) {
            case "hour" -> amount * 3_600_000L;
            case "minute" -> amount * 60_000L;
            default -> amount * 86_400_000L;
        };
        addItemToInventory(id, quantity, FileTime.fromEpochMillis(System.currentTimeMillis() + ms), false);
    }

    public void addItemToInventory(int id, int quantity, FileTime dateExpire) {
        addItemToInventory(id, quantity, dateExpire, true);
    }

    /** {@code exclRequest} false when the change answers no request of the client's, as GMS sends a script's items. */
    public void addItemToInventory(int id, int quantity, FileTime dateExpire, boolean exclRequest) {
        var item = ItemData.getItemDeepCopy(id);
        if (!ItemConstants.isEquip(id)) {
            item.setQuantity(quantity);
        }
        item.setDateExpire(dateExpire);
        addItemToInventory(item.getInvType(), item, false, !exclRequest);
    }

    public int getSpentHyperSp() {
        int sp = 0;
        for (int skillID : SkillConstants.HYPER_STAT_SKILLS) {
            Skill skill = getSkill(skillID);
            if (skill != null) {
                sp += SkillConstants.getTotalNeededSpForHyperStatSkill(skill.getCurrentLevel());
            }
        }
        return sp;
    }

    public int getSpentPassiveHyperSkillSp() {
        int sp = 0;
        for (Skill skill : getSkills()) {
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            // only the current job's: a reborn character keeps its old class's hyper skills, which don't use its points
            if (si != null && si.getHyper() == 1 && SkillConstants.isMatching(si.getRootId(), getJob())) {
                sp += skill.getCurrentLevel();
            }
        }
        return sp;
    }

    public int getSpentActiveHyperSkillSp() {
        int sp = 0;
        for (Skill skill : getSkills()) {
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            if (si != null && si.getHyper() == 2 && SkillConstants.isMatching(si.getRootId(), getJob())) {
                if (JobConstants.isPhantom(getJob()) && !SkillConstants.isPhantomSkill(skill.getSkillId())) {
                    continue;
                }

                sp += skill.getCurrentLevel();
            }
        }
        return sp;
    }

    public void resetHyperSkills() {
        Set<Skill> skillSet = this.getSkills().stream()
                .filter(s -> this.hasSkill(s.getSkillId())
                        && SkillData.getSkillInfoById(s.getSkillId()) != null
                        && SkillData.getSkillInfoById(s.getSkillId()).getHyper() > 0
                        // only the current class's; a reborn character's old classes' hyper skills stay
                        // (they stack, and don't use this class's points)
                        && SkillConstants.isMatching(SkillData.getSkillInfoById(s.getSkillId()).getRootId(), getJob()))
                .collect(Collectors.toSet());
        this.removeSkills(new ArrayList<>(skillSet));
    }

    public int getRewardPoints() {
        return rewardPoints;
    }

    public void setRewardPoints(int rewardPoints) {
        this.rewardPoints = rewardPoints;
    }

    public List<Integer> getHyperRockFields() {
        return hyperRockFields;
    }

    public void setHyperRockFields(List<Integer> hyperRockFields) {
        this.hyperRockFields = hyperRockFields;
    }

    public List<Integer> getTowerChairs() {
        return towerChairs;
    }

    public void setTowerChairs(List<Integer> towerChairs) {
        this.towerChairs = towerChairs;
    }

    public boolean isChangingChannel() {
        return changingChannel;
    }

    public void setChangingChannel(boolean changingChannel) {
        this.changingChannel = changingChannel;
    }

    public int getPartyID() {
        return partyID;
    }

    public void setPartyID(int partyID) {
        this.partyID = partyID;
    }

    public TownPortal getTownPortal() {
        return townPortal;
    }

    public void setTownPortal(TownPortal townPortal) {
        this.townPortal = townPortal;
    }

    public void damage(int damage) {
        damage(damage, false);
    }

    public void damage(int damage, boolean showHitAboveHead) {
        if (skipPromptProtected || isGodMode() || isDead()) {
            return; // the Arcane River skip prompt is open (ArcaneRiverSkipModule)
        }
        HitInfo hi = new HitInfo();
        hi.hpDamage = damage;
        if (showHitAboveHead) {
            write(UserPacket.effect(Effect.changeHPEffect(-damage)));
        }

        if (getJobHandler() != null) {
            getJobHandler().handleHit(getClient(), null, hi);
            getJobHandler().handleHit(getClient(), hi);
        }
        Events.onChrHit(this, damage);
    }

    /** The death; a character already down from one can't die again until something brings HP back. */
    public void die() {
        if (isGodMode() || !deathHold.beginDeath()) {
            return;
        }
        int lives = getDeathCount();
        synchronized (hpLock) {
            setStat(Stat.hp, 0);
        }
        if (SpecterBlast.revivesInPlace(this)) {
            // Specter Blast: the champion goes down where it stands and gets up 10 s later (GMS)
            synchronized (hpLock) {
                setStatAndSendPacket(Stat.hp, 0);
            }
            SpecterBlast.onChampionDeath(this);
            return;
        }

        boolean down = false;
        try {
            if (lives > 0) {
                setDeathCount(lives - 1);
                write(UserLocal.deathCountInfo2(getId(), getDeathCount()));
            }
            EmergencyEscape.onDeath(this);
            getSpecialNode().onDie(this);
            if (lives <= 0) {
                giveDeathPenalty();
            }
            // the fight's gauge is updated first, so the revive window knows whether this death still revives in place
            Events.onChrDeath(this);
        } finally {
            synchronized (hpLock) {
                // GMS: HP 0 right before the revive window, in one flush; a revive in the hooks above sent its HP instead
                if (getHP() <= 0) {
                    down = true;
                    setStatAndSendPacket(Stat.hp, 0);
                    write(UserLocal.openUIOnDead(true, getBuffProtectorItem() != null,
                            false, false, false, DeathPenaltyModule.reviveType(this, canReviveInBoss())));
                }
            }
        }
        if (down) {
            deathHold.onDeath(this);
        }
        if (lives == 1 && !reviveByFightGauge()) {
            write(FieldPacket.fieldEffect(FieldEffect.screen(WzConstants.BOSS_FAIL_SCREEN)));
            write(FieldPacket.clock(ClockPacket.secondsClock(OUT_OF_LIVES_CLOCK_SECONDS)));
        }
    }

    private void giveDeathPenalty() {
        DeathPenaltyModule.onDeath(this);
    }

    public void changeChannel(byte channelId) {
        changeChannelAndWarp(channelId, getFieldID());
    }

    public void changeChannelAndWarp(int channelId, int fieldId) {
        if(familiarCodexManager!=null)familiarCodexManager.suspendGauge();
        setChangingChannel(true);
        ShinePass.flushTimeGift(this);
        Field field = getField();
        if (field != null && getScriptManager() != null) {
            getScriptManager().endSceneOnFieldLeave(field.getId());
        }

        setFieldID(fieldId);

        var transferLife = removeLifesFromCurrentField();
        setTransferLifes(transferLife);
        field.removeChar(this);

        int worldID = getClient().getChannelInstance().getWorldId().getVal();
        World world = Server.getInstance().getWorldById(worldID);
        Channel channel = world.getChannelById(channelId);
        channel.addClientInTransfer(getClient().getChannelInstance(), channel, getId(), getClient());

        short port = (short) channel.getPort();
        write(ClientSocket.migrateCommand(true, port));
    }

    @Override
    public String toString() {
        return "Char{" +
                "id=" + id +
                ", name=" + getName() +
                '}';
    }

    public void setBattleRecordOn(boolean battleRecordOn) {
        this.battleRecordOn = battleRecordOn;
    }

    public boolean isBattleRecordOn() {
        return battleRecordOn;
    }

    public void checkAndRemoveExpiredItems() {
        boolean expiryWarnings = ServerFeatures.forCharacter(this).on(ServerFeatures.Feature.EXPIRY_WARNINGS);
        AccountArtifactService.expire(this);
        HeroicPetLife.expire(this);
        ItemBurningEquipment.expire(this, Instant.now());
        V271MatrixTransactions.expireSpecial(this,ResetClock.millis());
        removeExpiredDamageSkins(ResetClock.millis(), true);
        Set<Item> expiredItems = new HashSet<>();
        var inventories = getInventories();

        if (inventories.contains(null)) {
            // unloaded char
            return;
        }

        for (Inventory inv : getInventories()) {
            expiredItems.addAll(
                    inv.getItems().stream()
                            .filter(item -> item != null && item.getDateExpire() != null && item.getDateExpire().isExpired())
                            .collect(Collectors.toSet())
            );
        }

        if (expiryWarnings) {
            warnAboutExpiringItems();
        }

        List<Integer> expiredItemIDs = expiredItems.stream().map(Item::getItemId).collect(Collectors.toList());
        if (expiredItemIDs.size() > 0) {
            write(WvsContext.message(MessagePacket.generalItemExpireMessage(expiredItemIDs)));
            for (Item item : expiredItems) {
                consumeItemFull(item);
                net.swordie.ms.world.ExpiryReplacements.onExpired(this, item); // Item.wz info/replace
            }
            checkAndSetPetVac();
        }
    }

    // items already warned about (by identity: items not saved yet all have id 0), so each is only announced once
    private transient Set<Item> expiryWarnedItems;

    /**
     * QoL: tells the player which items will expire before the next expiry check.
     */
    private void warnAboutExpiringItems() {
        if (expiryWarnedItems == null) {
            expiryWarnedItems = Collections.newSetFromMap(new IdentityHashMap<>());
        }
        long now = System.currentTimeMillis();
        long window = TimeUnit.MINUTES.toMillis(GameConstants.EXPIRY_TIME_CHECK + 1);
        for (Inventory inv : getInventories()) {
            for (Item item : inv.getItems()) {
                var expire = item == null ? null : item.getDateExpire();
                if (expire == null || expire.isMaxTime() || expire.isMinTime() || expire.isExpired()) {
                    continue;
                }
                long left = expire.toMillis() - now;
                if (left <= window && expiryWarnedItems.add(item)) {
                    String name = StringData.getItemStringById(item.getItemId());
                    chatMessage(ChatType.Notice2, String.format("Your %s will expire in %d minute(s).",
                            name == null ? "item " + item.getItemId() : name, Math.max(1, left / 60000)));
                }
            }
        }
    }

    public boolean isGuildMaster() {
        var guild = getGuild();
        if (guild == null) {
            return false;
        }
        var gm = guild.getMemberByCharID(getId());
        if (gm == null) {
            return false;
        }
        return (guild.getLeaderID() == getId() || gm.getGrade() == Guild.MASTER);
    }

    /**
     * Checks if this Char has any of the given quests in progress. Also true if the size of the given set is 0.
     *
     * @param quests the set of quest ids to check
     * @return whether or not this Char has any of the given quests
     */
    public boolean hasAnyQuestsInProgress(Set<Integer> quests) {
        return quests.size() == 0 || quests.stream().anyMatch(this::hasQuestInProgress);
    }

    public int getPreviousFieldID() {
        return previousFieldID == 0 || previousFieldID == GameConstants.NO_MAP_ID ? FieldConstants.HENESYS_FIELD_ID : previousFieldID;
    }

    /** The last channel map left this login, for !back; 0 for none. */
    public int getLastMapId() {
        return lastMapId;
    }

    public void setPreviousFieldID(int previousFieldID) {
        this.previousFieldID = previousFieldID;
    }

    public int getOrnateChestEntrance() {
        return ornateChestEntrance;
    }

    public void setOrnateChestEntrance(int ornateChestEntrance) {
        this.ornateChestEntrance = ornateChestEntrance;
    }

    public void trySpawnRandomPortal() {
        var field = getField();
        if (field.isChannelField() && getNextRandomPortalTime() <= System.currentTimeMillis()
                && getField().getInfo().getAverageMobLevel() > GameConstants.MIN_LEVEL_FOR_RANDOM_FIELD_OCCURRENCES
                && Util.succeedProp(GameConstants.RANDOM_PORTAL_SPAWN_CHANCE, 10_000)
                && field.getLifes().values().stream().noneMatch(l -> l instanceof RandomPortal)) {
            spawnRandomPortal();
        }
    }

    public void spawnRandomPortal() {
        var field = getField();
        setNextRandomPortalTime(System.currentTimeMillis() + GameConstants.RANDOM_PORTAL_COOLTIME);
        // 1% chance for inferno/yellow portal
        Position pos = field.getRandomPosOnWalkableFoothold(50, false);
        if (pos != null) {
            RandomPortal.Type portalType = Util.succeedProp(50)
                    ? RandomPortal.Type.PolloFritto
                    : RandomPortal.Type.Inferno;
            RandomPortal randomPortal = new RandomPortal(portalType, pos, getId());
            field.addLifeForTime(randomPortal, GameConstants.RANDOM_PORTAL_DURATION); // portal will be deleted after 3min
            write(RandomPortalPool.created(randomPortal));
        }
    }

    public long getNextRandomPortalTime() {
        if (this.nextRandomPortalTime == 0) {
            var nextTime = getNextRandomPortalTimeFromQR();
            setNextRandomPortalTime(nextTime);
            return nextTime;
        }
        return this.nextRandomPortalTime;
    }

    public long getNextRandomPortalTimeFromQR() {
        QuestManager qm = getQuestManager();
        Quest q = qm.getOrCreateQuestById(GameConstants.RANDOM_PORTAL_NEXT_SPAWN_TIME_QUEST_ID);

        return q.getLongProperty("nextTime");
    }

    public void setNextRandomPortalTimeInQR(long nextTime) {
        QuestManager qm = getQuestManager();
        Quest q = qm.getOrCreateQuestById(GameConstants.RANDOM_PORTAL_NEXT_SPAWN_TIME_QUEST_ID);

        q.setProperty("nextTime", nextTime);
    }

    public void setNextRandomPortalTime(long nextRandomPortalTime) {
        setNextRandomPortalTimeInQR(nextRandomPortalTime);
        this.nextRandomPortalTime = nextRandomPortalTime;
    }

    public long getPolloFritto() {
        return polloFritto;
    }

    public void setPolloFritto(long polloFritto) {
        this.polloFritto = polloFritto;
    }

    public void addPolloFritto(long val) {
        setPolloFritto(getPolloFritto() + val);
    }

    public void resetPolloFritto() {
        setPolloFritto(0);
    }

    public void tryDoLieDetection() {
        if (getLevel() >= GameConstants.LIE_DETECTOR_MIN_LEVEL && Util.succeedProp(1, GameConstants.LIE_DETECTOR_CHANCE)) {
            sendLieDetector(false);
        }
    }

    public Set<MatrixRecord> getMatrixRecords() {
        if (matrixRecords == null) {
            matrixRecords = matrixRecordDao.byChar(this);
        }
        return matrixRecords;
    }

    public void setMatrixRecords(Set<MatrixRecord> matrixRecords) {
        this.matrixRecords = matrixRecords;
    }

    public List<HexaSkill> getHexaSkills() {
        if (hexaSkills == null) {
            hexaSkills = getId() == 0 ? new java.util.concurrent.CopyOnWriteArrayList<>()
                    : new java.util.concurrent.CopyOnWriteArrayList<>(HexaModule.DAO.skillsByChar(this));
        }
        return hexaSkills;
    }

    /** The HEXA nodes already loaded (at login), empty when they are not: never reads the database. */
    public List<HexaSkill> getLoadedHexaSkills() {
        List<HexaSkill> loaded = hexaSkills;
        return loaded == null ? List.of() : loaded;
    }

    public List<HexaStat> getHexaStats() {
        if (hexaStats == null) {
            hexaStats = getId() == 0 ? new java.util.concurrent.CopyOnWriteArrayList<>()
                    : new java.util.concurrent.CopyOnWriteArrayList<>(HexaModule.DAO.statsByChar(this));
        }
        return hexaStats;
    }

    public List<net.swordie.ms.client.character.erdalink.ErdaLinkStone> getErdaLinkStones() {
        if (erdaLinkStones == null) {
            erdaLinkStones = getId() == 0 ? new java.util.concurrent.CopyOnWriteArrayList<>()
                    : new java.util.concurrent.CopyOnWriteArrayList<>(
                    net.swordie.ms.client.character.erdalink.ErdaLinkModule.DAO.byChar(this));
        }
        return erdaLinkStones;
    }

    /** @return whether the Erda Link stones were read from the database (only then they need saving) */
    public boolean isErdaLinkLoaded() {
        return erdaLinkStones != null;
    }

    /** @return the character's burning-event designations; read once from the database, then kept current */
    public BurningEventProgress getBurningEvents() {
        var progress = burningEvents;
        if (progress == null || progress.characterId() != getId()) {
            progress = new BurningEventProgress(getId());
            burningEvents = progress;
        }
        return progress;
    }

    /** @return the character's Item Burning Plus equipment and bindings; read once from the database, then kept current */
    public ItemBurningProgress getItemBurning() {
        var progress = itemBurning;
        if (progress == null || progress.characterId() != getId()) {
            progress = new ItemBurningProgress(getId());
            itemBurning = progress;
        }
        return progress;
    }

    public TeraBlinkRun.Gains getTeraBlinkGains() {
        return teraBlinkGains;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** @return whether the HEXA lists were read from the database (only those need saving) */
    public boolean isHexaLoaded() {
        return hexaSkills != null || hexaStats != null;
    }

    public int getNodeShards() {
        Quest quest = getQuestManager().getQuestById(QuestConstants.NODESHARD_COUNT);
        if (quest == null) {
            quest = QuestData.createQuestFromId(QuestConstants.NODESHARD_COUNT);
            quest.setProperty("count", 0);
            getQuestManager().addQuest(quest);
        }
        String count = quest.getProperty("count"); // the quest can exist without it
        return count != null && !count.isEmpty() && count.chars().allMatch(Character::isDigit) ? Integer.parseInt(count) : 0;
    }

    public VCoreInfo getActiveSpecialNode() {
        if (V271MatrixTransactions.heroic(this)
                && net.swordie.ms.ServerSettings.getBoolean("test.v271Matrix",true))
            return V271SpecialNodes.active(this);
        return V271Matrix.activeSpecial(this);
    }

    public SpecialNode getSpecialNode() {
        return specialNode;
    }

    public void setSpecialNode(SpecialNode specialNode) {
        this.specialNode = specialNode;
    }

    public void setNodeShards(int nodeShards) {
        Quest quest = getQuestManager().getQuestById(QuestConstants.NODESHARD_COUNT);
        if (quest == null) {
            quest = QuestData.createQuestFromId(QuestConstants.NODESHARD_COUNT);
            quest.setProperty("count", 0);
            getQuestManager().addQuest(quest);
        }
        quest.setProperty("count", Math.max(0, nodeShards));
        write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    public void addNodeShards(int shards) {
        setNodeShards(getNodeShards() + shards);
    }

    public UnionMember createUnionMember() {
        return new UnionMember(1, this, null);
    }

    public Union getUnion() {
        if (getAccount() == null) {
            return null;
        }
        return getAccount().getUnion();
    }

    public UnionRaid getUnionRaid() {
        if (getAccount() == null) {
            return null;
        }
        return getAccount().getUnionRaid();
    }

    public void clearCurrentDirectionNode() {
        this.currentDirectionNode.clear();
    }

    public int getCurrentDirectionNode(int node) {
        Integer direction = currentDirectionNode.getOrDefault(node, null);
        if (direction == null) {
            currentDirectionNode.put(node, 0);
        }
        return currentDirectionNode.get(node);
    }

    public void increaseCurrentDirectionNode(int node) {
        Integer direction = currentDirectionNode.getOrDefault(node, null);
        if (direction == null) {
            currentDirectionNode.put(node, 1);
        } else {
            currentDirectionNode.put(node, direction + 1);
        }
    }

    public boolean sendLieDetector() {
        return sendLieDetector(false);
    }

    public boolean sendLieDetector(boolean force) {
        if (getInstance() != null || isInInterface()) {
            return true;
        }
        var offenseManager = getOffenseManager();

        // LD ran too recently (15 min)
        if (!force && !offenseManager.canBeLieDetected()) {
            return false;
        }

        var lieDetectorAnswer = "";
        String font = AntiMacro.FONTS[Util.getRandom(AntiMacro.FONTS.length - 1)];

        String options = "ABCDEFGHJKLMNOPQRSTUVWXYZ";

        for (int i = 1; i <= 6; i++) {
            options = options.toUpperCase();
            lieDetectorAnswer += options.charAt(Util.getRandom(options.length() - 1));
        }

        try {
            AntiMacro am = new AntiMacro(font, lieDetectorAnswer);

            byte[] image = am.generateImage(190, 44, Color.BLACK, AntiMacro.getRandomColor());
            chatMessage("You have been given a random lie detection test. Click on the window and type out the 6 letters in there.");
            write(WvsContext.antiMacroResult(image, AntiMacro.AntiMacroResultType.AntiMacroRes, AntiMacro.AntiMacroType.AntiMacroFieldRequest, 6));

            offenseManager.setNextLieDetectorTime();
            offenseManager.setLieDetectorAnswer(lieDetectorAnswer);
        } catch (IOException | FontFormatException e) {
            log.error("Char.sendLieDetector", e);

            return false;
        }

        return true;
    }

    public OffenseManager getOffenseManager() {
        return getUser().getOffenseManager();
    }

    /**
     * Applies the mp consumption of a skill.
     *
     * @param skillID the skill's id
     * @param slv     the current skill level
     * @return whether the consumption was successful (unsuccessful = not enough mp)
     */
    public boolean applyMpCon(int skillID, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        int curMp = getStat(Stat.mp);
        if (SkillData.getSkillInfoById(SkillConstants.getCorrectMpConSkillID(skillID)) == null || isMpPaidByCast(skillID, source)) {
            return true;
        }
        if (isInKeydownMpConInterval(skillID)) {
            return true;
        }
        if (SkillConstants.getKeydownMPConInterval(skillID) > 0) {
            setLastKeydownMPConsumption(Util.getCurrentTimeLong());
        }
        int mpCon = mpConOf(skillID, slv, attackInfo, sui, source);
        boolean hasEnough = curMp >= mpCon;

        if (mpCon > 0 && hasEnough
                && (JobConstants.isDemonSlayer(getJob()) || !JobConstants.isNoManaJob(getJob()))) {
            addStatAndSendPacket(Stat.mp, -mpCon);
        }
        return hasEnough;
    }

    public boolean payForSkill(int skillID, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (isSkillOfAnotherJob(skillID)) {
            if (isRefusalLogDue(skillID)) {
                log.warn(String.format("Character %d: %s for skill %d refused, not a skill of job %d",
                        getId(), source, skillID, getJob()));
            }
            return false;
        }
        if (HologramSkills.skillOfAttack(skillID) != 0) {
            return getHologramSkills().acceptsAttack(skillID);
        }
        if (source != null && source.isAttackRequest() && getJobHandler() != null
                && !getJobHandler().acceptsAttack(skillID)) {
            return false;
        }
        if (!isMpPaidByCast(skillID, source) && !isInKeydownMpConInterval(skillID)
                && getStat(Stat.mp) < mpConOf(skillID, slv, attackInfo, sui, source)) {
            return false;
        }
        // a cast's cost goes out before its cooldown on GMS
        boolean held = source == SkillUseSource.SkillUseRequest && holdCooltimes();
        try {
            return checkAndSetSkillCooltime(skillID, attackInfo, sui, source)
                    && applyMpCon(skillID, slv, attackInfo, sui, source);
        } finally {
            if (held) {
                releaseCooltimes();
            }
        }
    }

    private boolean isMpPaidByCast(int skillID, SkillUseSource source) {
        // hits of a cast that already paid the MP (Origin/Ascent, HEXA Cleave)
        return source != null && source.isAttackRequest() && SixthJobSkills.isCastHit(this, skillID);
    }

    private boolean isInKeydownMpConInterval(int skillID) {
        var keyDownConInterval = SkillConstants.getKeydownMPConInterval(skillID);
        return keyDownConInterval > 0 && getLastKeydownMPConsumption() + keyDownConInterval >= Util.getCurrentTimeLong();
    }

    private int mpConOf(int skillID, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        SkillInfo si = SkillData.getSkillInfoById(SkillConstants.getCorrectMpConSkillID(skillID));
        if (si == null) {
            return 0;
        }
        // Get Correct MP Consumption SkillStat
        var mpSkillStat = JobConstants.isDemonSlayer(getJob()) ? SkillStat.forceCon : SkillStat.mpCon;

        // Get Correct MP Con value
        int mpCon = si.getValue(mpSkillStat, slv);

        // Apply MP Consumption Reduction%
        if (JobConstants.isDemonSlayer(getJob())) {
            mpCon -= (mpCon * ((getBaseStats().getOrDefault(BaseStat.costForceR, (long) 100) - 100) / 100D));
        } else {
            mpCon -= (mpCon * ((getBaseStats().getOrDefault(BaseStat.costmpR, (long) 100) - 100) / 100D));
        }
        mpCon = Math.max(0, mpCon);

        // Alter MP Consumption through skills or buffs
        if (getJobHandler() != null) {
            var alteredMpCon = getJobHandler().alterMpCon(mpCon, skillID, slv, attackInfo, sui, source);
            if (alteredMpCon >= 0) {
                mpCon = Math.max(0, alteredMpCon);
            }
        }
        return mpCon;
    }

    public boolean hasTutor() {
        return tutor;
    }

    public void hireTutor(boolean set) {
        tutor = set;
        write(UserLocal.hireTutor(set));
    }

    /**
     * Shows tutor automated message (the client is taking the message information from wz).
     *
     * @param id       the id of the message.
     * @param duration message duration
     */
    public void tutorAutomatedMsg(int id, int duration) {
        if (!tutor) {
            hireTutor(true);
        }
        write(UserLocal.tutorMsg(id, duration));
    }

    /**
     * Shows tutor custom message (you decide which message the tutor will say).
     *
     * @param message  your custom message
     * @param width    size of the message box
     * @param duration message duration
     */
    public void tutorCustomMsg(String message, int width, int duration) {
        if (!tutor) {
            hireTutor(true);
        }
        write(UserLocal.tutorMsg(message, width, duration));
    }

    public void setTransferField(int fieldID) {
        this.transferField = fieldID;
        this.transferFieldReq = fieldID == 0 ? 0 : getField().getId();
    }

    public int getTransferField() {
        return transferField;
    }

    public int getTransferFieldReq() {
        return transferFieldReq;
    }

    public void setMakingSkillLevel(int skillID, int level) {
        Skill skill = getSkill(skillID);
        if (skill != null) {
            skill.setCurrentLevel((level << 24) + getMakingSkillProficiency(skillID));
            addSkill(skill);
            write(WvsContext.changeSkillRecordResult(skill));
        }
    }

    private static int fatigueDay() {
        return Integer.parseInt(ResetClock.today("yyyyMMdd"));
    }

    public int getMakingFatigueCap() {
        return getWorld() != null && getWorld().isReboot()
                ? SkillConstants.MAKING_FATIGUE_DAILY_CAP_HEROIC : SkillConstants.MAKING_FATIGUE_DAILY_CAP;
    }

    /** Fatigue lives on the server only: the 272 stat decoder (0x1407da860) has no fatigue field, so nothing is sent. */
    public void addMakingFatigue(int amount) {
        getAvatarData().getCharacterStat().addFatigue(amount, fatigueDay(), getMakingFatigueCap());
    }

    public int getMakingSkillLevel(int skillID) {
        return Math.max((getSkillLevel(skillID) >>> 24), 0);
    }

    public void setMakingSkillProficiency(int skillID, int proficiency) {
        Skill skill = getSkill(skillID);
        if (skill != null) {
            skill.setCurrentLevel((getMakingSkillLevel(skillID) << 24) + proficiency);
            addSkill(skill);
            write(WvsContext.changeSkillRecordResult(skill));
        }
    }

    public int getMakingSkillProficiency(int skillID) {
        return Math.max((getSkillLevel(skillID) & 0xFFFFFF), 0);
    }

    public void addMakingSkillProficiency(int skillID, int amount) {
        int makingSkillID = SkillConstants.recipeCodeToMakingSkillCode(skillID);
        int level = getMakingSkillLevel(makingSkillID);
        if (level >= Professions.maxLevel(makingSkillID)) {
            return;
        }

        int neededExp = SkillConstants.getNeededProficiency(level);
        if (neededExp <= 0) {
            return;
        }
        int exp = getMakingSkillProficiency(makingSkillID);
        if (exp >= neededExp) {
            write(UserLocal.chatMsg(ChatType.GameDesc, "You can't gain any more " + SkillConstants.getMakingSkillName(makingSkillID)
                    + " mastery until you level your skill."));
            write(UserLocal.chatMsg(ChatType.GameDesc, "See the appropriate NPC in Ardentmill to level up."));
            setMakingSkillProficiency(makingSkillID, neededExp);
            return;
        }
        int newExp = exp + amount;
        write(UserLocal.chatMsg(ChatType.GameDesc, SkillConstants.getMakingSkillName(makingSkillID) + "'s mastery increased. (+" + amount + ")"));
        if (newExp >= neededExp) {
            write(UserLocal.noticeMsg("You've accumulated " + SkillConstants.getMakingSkillName(makingSkillID) + " mastery. See an NPC in town to level up.", true));
            setMakingSkillProficiency(makingSkillID, neededExp);
        } else {
            setMakingSkillProficiency(makingSkillID, newExp);
        }
    }

    public void makingSkillLevelUp(int skillID) {
        int level = getMakingSkillLevel(skillID);
        if (level >= Professions.maxLevel(skillID)) {
            return;
        }
        int neededExp = SkillConstants.getNeededProficiency(level);
        if (neededExp <= 0) {
            return;
        }
        int exp = getMakingSkillProficiency(skillID);
        if (exp >= neededExp) {
            setMakingSkillProficiency(skillID, 0);
            setMakingSkillLevel(skillID, level + 1);
            net.swordie.ms.client.character.achievement.MapleAchievements.onProfessionLevel(this, skillID, level + 1);
            Stat trait = Stat.craftEXP;
            switch (skillID) {
                case SkillConstants.HERBALISM_SKILL:
                    trait = Stat.senseEXP;
                    break;
                case SkillConstants.MINING_SKILL:
                    trait = Stat.willEXP;
                    break;
            }
            addTraitExp(trait, GameConstants.getTraitExpByMakingSkillLevel(level));
            write(FieldPacket.fieldEffect(FieldEffect.playSound("profession/levelup", 100)));
        }
    }

    /** Gear, union, HEXA or Erda Link may have changed Arcane and Sacred Force: the next read adds them up again. */
    public void markForcesStale() {
        forcesStale = true;
    }

    private void refreshForces() {
        if (forcesStale) {
            forcesStale = false;
            arcaneForce = getTotalStat(BaseStat.arc);
            sacredForce = getTotalStat(BaseStat.authForce);
        }
    }

    /** Total Arcane Force as of the last gear or stat change (what the party window shows). */
    public int getArcaneForce() {
        refreshForces();
        return arcaneForce;
    }

    public int getSacredForce() {
        refreshForces();
        return sacredForce;
    }

    public int getTotalAf() {
        return getEquippedInventory().getItems().stream()
                .filter(i -> i instanceof Equip)
                .mapToInt(item -> ((Equip) item).getArc()).sum();
    }

    private static final long NX_NOTICE_QUIET_MS = 5_000;
    private final Object nxNoticeLock = new Object();
    private long pendingNxNotice;
    private long lastNxNoticeAt;
    private ScheduledFuture<?> nxNoticeTimer;
    private ScheduledFuture<?> weatherClearTimer;

    /** The weather notice on screen is taken away after the delay, unless another notice replaces it first. */
    public void clearWeatherAfter(long delayMs) {
        if (weatherClearTimer != null) {
            weatherClearTimer.cancel(false);
        }
        weatherClearTimer = EventManager.addEvent(() -> write(FieldPacket.removeBlowWeather()), delayMs);
    }

    public void addNx(int nx) {
        account.addNXPrepaid(nx);
        if (nx != 0) {
            // a mass kill can award NX for many monsters at once; aggregate it and wait until drops have been
            // quiet for five seconds before sending one screen message and Maple Point update.
            synchronized (nxNoticeLock) {
                pendingNxNotice += nx;
                lastNxNoticeAt = System.currentTimeMillis();
                if (nxNoticeTimer == null) {
                    nxNoticeTimer = EventManager.addEvent(this::flushNxNotice,
                            NX_NOTICE_QUIET_MS);
                }
            }
        }
    }

    private void flushNxNotice() {
        long total;
        synchronized (nxNoticeLock) {
            long quietFor = System.currentTimeMillis() - lastNxNoticeAt;
            if (getClient() != null && getScriptManager() != null && getScriptManager().isInDirectionMode()) {
                // a story scene shows no notices; the NX of the kills before it waits for the scene's end
                nxNoticeTimer = EventManager.addEvent(this::flushNxNotice, NX_NOTICE_QUIET_MS);
                return;
            }
            if (quietFor < NX_NOTICE_QUIET_MS) {
                // Keep one timer alive and recheck the latest drop time instead of queueing a timer per monster.
                nxNoticeTimer = EventManager.addEvent(this::flushNxNotice,
                        NX_NOTICE_QUIET_MS - quietFor);
                return;
            }
            nxNoticeTimer = null;
            total = pendingNxNotice;
            pendingNxNotice = 0;
        }
        if (total != 0 && getClient() != null) {
            write(UserPacket.progressMessageFont(ProgressMessageFontType.Normal, 16,
                    ProgressMessageColourType.White, 300, String.format("You have gained %,d NX.", total)));
            write(WvsContext.setMaplePoints(account.getNxPrepaid()));
        }
    }

    public int getNX() {
        return account.getNxPrepaid();
    }

    public void deductNX(int amount) {
        if (amount == 0) {
            return;
        }
        if (account.getNxPrepaid() - amount >= 0) {
            account.deductNXPrepaid(amount);
            write(WvsContext.setMaplePoints(account.getNxPrepaid()));
            write(UserPacket.progressMessageFont(ProgressMessageFontType.Normal, 16, ProgressMessageColourType.White, 300, String.format("You have lost %,d NX.", amount)));
        }
    }

    /**
     * The character a blessing comes from: for Blessing of the Fairy the highest level other character on the account
     * (level 10+), for Empress's Blessing the highest level other Cygnus Knight or Mihile (level 5+).
     */
    private Char findBlessingSource(boolean empress) {
        Char best = null;
        for (Char other : getAccount().getCharacters()) {
            if (other == null || other.getId() == getId() || other.getAvatarData() == null) {
                continue;
            }
            if (empress && !(JobConstants.isCygnusKnight(other.getJob()) || JobConstants.isMihile(other.getJob()))) {
                continue;
            }
            if (other.getLevel() >= (empress ? 5 : 10) && (best == null || other.getLevel() > best.getLevel())) {
                best = other;
            }
        }
        return best;
    }

    public void initBlessingSkillNames() {
        Char fairyChar = findBlessingSource(false);
        Char empressChar = findBlessingSource(true);
        setBlessingOfFairy(fairyChar == null ? null : fairyChar.getName());
        setBlessingOfEmpress(empressChar == null ? null : empressChar.getName());
    }

    // Empress's Blessing goes up to this level; each level of the Cygnus/Mihile character's Noble Mind adds to it
    // (up to 30)
    private static final int EMPRESS_BLESSING_BASE_MAX_LEVEL = 24;
    private static final int[] NOBLE_MIND_SKILLS = {Noblesse.NOBLE_MIND, Mihile.NOBLE_MIND};

    /**
     * Blessing of the Fairy (1 level per 10 levels of the highest other character, max 20) and Empress's Blessing (1
     * level per 5 levels of the highest Cygnus Knight/Mihile, max 24 + that character's Noble Mind, up to 30). As on
     * the official servers, both are shown at their levels, but they don't stack: only the stronger one's stats count
     * (see {@link #inactiveBlessingSkillId}). The levels are always sent to the client, so it never keeps old ones.
     */
    public void initBlessingSkills() {
        int fairyId = SkillConstants.getFairyBlessingByJob(getJob());
        int empressId = SkillConstants.getEmpressBlessingByJob(getJob());
        int fairyLv = 0;
        int empressLv = 0;
        Char fairyChar = findBlessingSource(false);
        if (fairyChar != null) {
            fairyLv = Math.min(20, fairyChar.getLevel() / 10);
        }
        Char empressChar = findBlessingSource(true);
        if (empressChar != null) {
            int maxLv = EMPRESS_BLESSING_BASE_MAX_LEVEL;
            for (int nobleMind : NOBLE_MIND_SKILLS) {
                int nmLv = empressChar.getSkillLevel(nobleMind);
                SkillInfo nmInfo = nmLv > 0 ? SkillData.getSkillInfoById(nobleMind) : null;
                if (nmInfo != null) {
                    maxLv += Math.max(nmLv, nmInfo.getValue(SkillStat.x, nmLv));
                }
            }
            empressLv = Math.min(Math.min(30, maxLv), empressChar.getLevel() / 5);
        }
        setBlessingOfFairy(fairyChar == null ? null : fairyChar.getName());
        setBlessingOfEmpress(empressChar == null ? null : empressChar.getName());

        // Blessings follow the current job family; old families must not stack
        // another copy of the same account bonus after a rebirth/job change.
        List<Skill> records = new ArrayList<>();
        for (Skill s : new ArrayList<>(getSkills())) {
            int id = s.getSkillId();
            if (!SkillConstants.isBlessingSkill(id)) {
                continue;
            }
            if (SkillConstants.isPassiveSkill_NoPsdSkillsCheck(id)) {
                removeFromBaseStatCache(s);
            }
            if (id != fairyId && id != empressId) {
                getSkills().remove(s);
                skillDao.delete(s);
                s.setCurrentLevel(-1);
                s.setMasterLevel(-1);
                records.add(s);
            }
        }
        inactiveBlessingSkillId = 0;
        if (fairyLv > 0 && empressLv > 0) {
            inactiveBlessingSkillId = blessingAttack(empressId, empressLv) >= blessingAttack(fairyId, fairyLv)
                    ? fairyId : empressId;
        }
        setBlessingLevel(fairyId, fairyLv, 20, records);
        setBlessingLevel(empressId, empressLv, 30, records);
        for (int id : new int[]{fairyId, empressId}) {
            Skill s = getSkill(id);
            if (s != null && SkillConstants.isPassiveSkill_NoPsdSkillsCheck(id)) {
                addToBaseStatCache(s);
            }
        }
        if (!records.isEmpty()) {
            write(WvsContext.changeSkillRecordResult(records));
        }
        log.info(String.format("[Blessings] %s: Blessing of the Fairy %d (from %s), Empress's Blessing %d (from %s), "
                        + "%d other character(s) on the account",
                getName(), fairyLv, fairyChar == null ? "nobody" : fairyChar.getName(),
                empressLv, empressChar == null ? "nobody" : empressChar.getName(),
                getAccount().getCharacters().size() - 1));
    }

    /**
     * Sets a blessing skill to a level (removing it at 0) and adds the record to send to the client.
     */
    private void setBlessingLevel(int skillId, int level, int masterLevel, List<Skill> records) {
        Skill skill = getSkill(skillId);
        if (level > 0) {
            if (skill == null) {
                skill = SkillData.getSkillDeepCopyById(skillId);
                if (skill == null) {
                    log.warn("No such blessing skill found: " + skillId);
                    return;
                }
                getSkills().add(skill);
            }
            skill.setCurrentLevel(level);
            skill.setMasterLevel(masterLevel);
            records.add(skill);
        } else if (skill != null) {
            getSkills().remove(skill);
            skillDao.delete(skill);
            skill.setCurrentLevel(-1); // removes it from the client's skill window
            skill.setMasterLevel(-1);
            records.add(skill);
        }
    }

    private static int blessingAttack(int skillId, int level) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return si == null ? level : Math.max(si.getValue(SkillStat.x, level), si.getValue(SkillStat.y, level));
    }

    /**
     * Cygnus Knights have Noble Mind in their skill list at level 0 (max 6): the "The Mind of a Knight" quests need it
     * there before they can be started, and each of them raises it by a level.
     */
    public void initNobleMind() {
        int job = getJob();
        if (JobConstants.isCygnusKnight(job) && job / 100 >= 11 && job / 100 <= 15 && getSkill(Noblesse.NOBLE_MIND) == null) {
            addSkill(Noblesse.NOBLE_MIND, 0, 6);
        } else if (JobConstants.isMihile(job)) {
            ClassQuestSetupModule.syncMihileNobleMind(this);
        }
    }

    public boolean isInvincible() {
        return isGodMode() || skipPromptProtected || hasInvincibilityCTS();
    }

    /**
     * GM invincibility (!god) while the client still has its IndieNotDamaged: no hit, server damage or instant kill
     * takes HP or kills. When that option runs out or is reset, the server takes hits again as the client does.
     */
    public boolean isGodMode() {
        return isInvincible && getTemporaryStatManager().hasAOptByCTSAndSkill(IndieNotDamaged, GOD_MODE_BUFF_ID);
    }

    /** The death screen's revive is moving this character: the field it lands in shows no second death screen. */
    public void setReviving(boolean reviving) {
        this.reviving = reviving;
    }

    public boolean isSkipPromptProtected() {
        return skipPromptProtected;
    }

    public void setSkipPromptProtected(boolean skipPromptProtected) {
        this.skipPromptProtected = skipPromptProtected;
    }

    /** The account-level Item Burning Plus start as last read, or null when this session has not asked yet. */
    public Boolean getItemBurningPlusStarted() {
        return itemBurningPlusStarted;
    }

    public void setItemBurningPlusStarted(Boolean itemBurningPlusStarted) {
        this.itemBurningPlusStarted = itemBurningPlusStarted;
    }

    /** What systems keep for a character id until the server stops ({@link CharState#kept}). */
    static CharState keptState(int charId) {
        return KEPT_STATE.computeIfAbsent(charId, id -> new CharState());
    }

    /** What systems keep for this character until it logs out or changes channel. */
    public CharState getSession() {
        return session;
    }

    public int getStorySkipLanding() {
        return storySkipLanding;
    }

    public void setStorySkipLanding(int storySkipLanding) {
        this.storySkipLanding = storySkipLanding;
    }

    public int getGuideWatchQuestId() {
        return guideWatchQuestId;
    }

    public void setGuideWatchQuestId(int guideWatchQuestId) {
        this.guideWatchQuestId = guideWatchQuestId;
    }

    /** GM invincibility (!god): the server's flag and the client's IndieNotDamaged go on and off together. */
    public void setInvincible(boolean invincible) {
        isInvincible = invincible;
        TemporaryStatManager tsm = getTemporaryStatManager();
        Option god = tsm.getOptByCTSAndSkill(IndieNotDamaged, GOD_MODE_BUFF_ID);
        if (invincible && god == null) {
            // an indie option with no skill or time reads as already over to the client, which then reports it nonstop
            tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, GOD_MODE_BUFF_ID, GOD_MODE_SECONDS), true);
            tsm.sendSetStatPacket();
        } else if (!invincible && god != null) {
            tsm.removeIndieStat(IndieNotDamaged, god);
        }
    }

    public void setQuickslotKeys(List<Integer> quickslotKeys) {
        this.quickslotKeys = quickslotKeys;
    }

    public List<Integer> getQuickslotKeys() {
        return quickslotKeys;
    }

    public Dragon getDragon() {
        Dragon dragon = null;
        if (getJobHandler() instanceof Evan) {
            dragon = ((Evan) getJobHandler()).getDragon();
        }
        return dragon;
    }

    /**
     * Checks if this Char has a skill with at least a given level.
     *
     * @param skillID the skill to get
     * @param slv     the minimum skill level
     * @return whether or not this Char has the skill with the given skill level
     */
    public boolean hasSkillWithSlv(int skillID, short slv) {
        Skill skill = getSkill(skillID);
        return skill != null && skill.getCurrentLevel() >= slv;
    }

    public Set<Friend> getOnlineFriends() {
        Set<Friend> friends = new HashSet<>(getFriends());
        if (getUser() != null) {
            friends.addAll(getUser().getFriends());
        }
        friends = friends.stream().filter(Friend::isOnline).collect(Collectors.toSet());
        return friends;
    }

    public boolean isTalkingToNpc() {
        return talkingToNpc;
    }

    public void setTalkingToNpc(boolean talkingToNpc) {
        this.talkingToNpc = talkingToNpc;
    }

    public void useStatChangeItem(Item item, boolean consume) {
        useStatChangeItem(item, consume, 1);
    }

    /** Uses the item {@code uses} times (the quantity box of a bulk use); at most what the stack holds. */
    public void useStatChangeItem(Item item, boolean consume, int uses) {
        TemporaryStatManager tsm = getTemporaryStatManager();
        int itemID = item.getItemId();
        if (!isAllowedToUseStatChangeItem(item)) {
            dispose();
            return;
        }
        ItemInfo itemInfo = ItemData.getItemInfoByID(itemID);
        Map<SpecStat, Integer> specStats = itemInfo.getSpecStats();
        boolean cured = cureDebuffsOfItem(itemID);
        if (specStats.isEmpty() && !cured) {
            chatMessage(ChatType.Mob, String.format("Unhandled stat change item %d", itemID));
        }
        if (consume) {
            int times = Math.max(1, Math.min(uses, item.getQuantity()));
            if (itemInfo.isNotConsume()) { // Item.wz info/notConsume: the unlimited elixirs stay
                times = 1;
            } else {
                consumeItem(item, times, false);
            }
            itemCoolTimes.onUse(this, itemID);
            ItemBuffs.useConsumable(this, tsm, itemID, specStats.isEmpty() ? 0 : times);
            return;
        }
        if (!specStats.isEmpty()) {
            ItemBuffs.giveItemBuffsFromItemID(this, tsm, itemID);
        }
        dispose();
    }

    /** the debuff each ItemInfo.CURES flag cures, in that order */
    private static final CharacterTemporaryStat[] CURE_STATS = {CharacterTemporaryStat.Poison,
            CharacterTemporaryStat.Seal, CharacterTemporaryStat.Darkness, CharacterTemporaryStat.Weakness,
            CharacterTemporaryStat.Curse};

    /** Whether the item's cure flags match a debuff currently on this character. */
    public boolean hasDebuffCuredBy(ItemInfo itemInfo) {
        int flags = itemInfo.getCureFlags();
        TemporaryStatManager tsm = getTemporaryStatManager();
        if (flags == (1 << CURE_STATS.length) - 1) {
            return tsm.hasCleansableDebuff();
        }
        for (int i = 0; i < CURE_STATS.length; i++) {
            if ((flags & (1 << i)) != 0 && tsm.hasStat(CURE_STATS[i])) {
                return true;
            }
        }
        return false;
    }

    /**
     * The cures of Item.wz spec poison/seal/darkness/weakness/curse: Antidote, Eyedrop, Tonic, Holy Water and the
     * All Cure items (all five: every debuff).
     *
     * @return whether the item is one that cures something
     */
    private boolean cureDebuffsOfItem(int itemID) {
        TemporaryStatManager tsm = getTemporaryStatManager();
        ItemInfo ii = ItemData.getItemInfoByID(itemID);
        int flags = ii == null ? 0 : ii.getCureFlags();
        if (flags == 0) {
            return false;
        }
        if (flags == (1 << CURE_STATS.length) - 1) {
            tsm.removeAllDebuffs(); // All Cure (also part of some potions and buff items)
            return true;
        }
        for (int i = 0; i < CURE_STATS.length; i++) {
            if ((flags & (1 << i)) != 0 && tsm.hasStat(CURE_STATS[i])) {
                tsm.removeStat(CURE_STATS[i]);
            }
        }
        return true;
    }

    /**
     * The charm EXP a coupon gives when it's used (Item.wz info/incCharmExp, e.g. the hair and face coupons).
     */
    public void giveUseCharmExp(int itemId, int count) {
        ItemInfo ii = ItemConstants.isEquip(itemId) ? null : ItemData.getItemInfoByID(itemId);
        if (ii != null && ii.getUseCharmExp() > 0 && count > 0) {
            addStatAndSendPacket(Stat.charmEXP, (int) Math.min(Integer.MAX_VALUE, (long) ii.getUseCharmExp() * count
                    * ServerFeatures.forCharacter(this).getInt(ServerFeatures.Feature.CHARM_EXP_MULTIPLIER)));
        }
    }

    public boolean isAllowedToUseStatChangeItem(Item item) {

        // For later checks

        return true;
    }

    public void incrementUnionRank() {
        Union union = getUnion();
        int curUnionRank = union.getUnionRank();
        if (curUnionRank == 0) {
            union.setUnionRank(101);
        } else {
            if (curUnionRank % 100 == 5) {
                union.setUnionRank(curUnionRank + 95);
            }
            union.setUnionRank(union.getUnionRank() + 1);
        }
        sendUnionRankRecord();

        if (union.isEligibleUnionChar(this)) {
            write(CUIHandler.unionStatResult(UnionStatResult.memberUpdate(this)));
        }
        union.updateUnionBonuses(this);
    }

    public int getActiveUnionPreset() {
/*		QuestManager qm = getQuestManager();
		Quest quest = qm.getQuestById(QuestConstants.UNION_PRESET);
		if (quest == null) {
			qm.addQuest(QuestConstants.UNION_PRESET);
			quest = qm.getQuestById(QuestConstants.UNION_PRESET);
			quest.setProperty("presetNo", 0);
			write(WvsContext.questRecordExMessage(quest));
		}
		return quest.getIntProperty("presetNo");*/

        return getUnion().getActivePreset();
    }

    public void setActiveUnionPreset(int preset) {
        getUnion().setActivePreset(preset);
        sendUnionPresetRecord();
    }

    /** Sends the Legion preset record (active preset and preset names) when it differs from what the client has. */
    public void sendUnionPresetRecord() {
        QuestManager qm = getQuestManager();
        Quest quest = qm.getQuestById(QuestConstants.UNION_PRESET);
        if (quest == null) {
            qm.addQuest(QuestConstants.UNION_PRESET);
            quest = qm.getQuestById(QuestConstants.UNION_PRESET);
        }
        String value = getUnion().presetRecord();
        if (!value.equals(quest.getQRValue())) {
            quest.setQrValue(value);
            write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }
    }

    public long getUnionPower() {
        return getUnion().getUnionPower(this);
    }

    public void encodeSymbolData(OutPacket outPacket) {
        Set<Item> equips = new HashSet<>(getEquippedInventory().getItems());
        equips.addAll(getEquipInventory().getItems());
        Set<Equip> symbols = equips.stream()
                .filter(i -> ItemConstants.isSymbol(i.getItemId()))
                .map(i -> (Equip) i)
                .collect(Collectors.toSet());
        for (Equip symbol : symbols) {
            int bagIndex = symbol.getInvType() == EQUIPPED ? -symbol.getBagIndex() : symbol.getBagIndex();
            outPacket.encodeInt(bagIndex);
            symbol.encodeSymbolData(outPacket);
        }
        outPacket.encodeInt(0); // indicate end of previous structure
    }

    public Item getItemBySn(long itemSn) {
        Item item = null;
        for (Inventory i : getInventories()) {
            item = i.getItemBySN(itemSn);
            if (item != null) {
                break;
            }
        }
        return item;
    }

    public void encodeChatInfo(OutPacket outPacket, String msg) {
        // vm'd sub
        outPacket.encodeString(getName());
        outPacket.encodeString(msg);
        outPacket.encodeInt(getUserId());
        outPacket.encodeInt(getId());
        outPacket.encodeByte(getAccount().getWorldId());
        outPacket.encodeInt(getId());
        outPacket.encodeInt(0);
        outPacket.encodeString("");
        outPacket.encodeInt(0);
        outPacket.encodeString("");
        outPacket.encodeInt(0);
    }

    public boolean isSkillInfoMode() {
        return skillInfoMode;
    }

    public void setSkillInfoMode(boolean skillInfoMode) {
        this.skillInfoMode = skillInfoMode;
    }

    public boolean isDebugMode() {
        return Server.DEBUG && debugMode;
    }

    public void setDebugMode(boolean debugMode) {
        this.debugMode = debugMode;
    }

    public void initDamageSkin() {
        removeExpiredDamageSkins(ResetClock.millis(), false);
        QuestManager qm = getQuestManager();
        Quest q = qm.getQuestById(QuestConstants.DAMAGE_SKIN);
        if (q != null) {
            DamageSkinSaveData dssd = getSavedDamageSkinBySkinID(Integer.parseInt(q.getQRValue()));
            setDamageSkin(dssd);
        }
    }

    public List<NpcShopItem> getBuyBack() {
        return buyBack;
    }

    public void addItemToBuyBack(Item item) {
        addItemToBuyBack(item, -1);
    }

    /**
     * Contributed by Arixal (from GitLab).
     *
     * @param paid what the sale paid for it, so buying it back costs the same (the guild's Merchandising raises a
     *             sale); -1 prices it at the item's own price
     */
    public void addItemToBuyBack(Item item, long paid) {
        if (item.isCash() || item.getPowerCrystalInfo() != null) {
            return;
        }

        NpcShopItem nsi = new NpcShopItem();
        nsi.setItemID(item.getItemId());
        nsi.setItem(item);
        nsi.setBuyBack(true);
        long cost;
        if (paid >= 0) {
            cost = paid;
        } else if (ItemConstants.isEquip(item.getItemId())) {
            cost = ((Equip) item).getInfo().getPrice();
        } else if (ItemConstants.isRechargable(item.getItemId())) {
            cost = ItemData.getItemInfoByID(item.getItemId()).getPrice();
        } else {
            cost = (long) ItemData.getItemInfoByID(item.getItemId()).getPrice() * item.getQuantity();
        }
        nsi.setPrice(cost);
        nsi.setQuantity(item.getQuantity());
        getBuyBack().add(nsi);

        while (getBuyBack().size() > BUY_BACK_MAX) {
            var oldest = getBuyBack().removeFirst();
            if (!oldest.getItem().isInit()) {
                getRemovedItems().add(oldest.getItem());
            }
        }
    }

    public NpcShopItem getBuyBackItemBySlot(int slot) {
        NpcShopItem nsi = null;
        if (slot >= 0 && slot < getBuyBack().size()) {
            return getBuyBack().get(slot);
        }
        return nsi;
    }

    public void removeBuyBackItem(NpcShopItem nsi) {
        getBuyBack().remove(nsi);
    }

    public int getLocation() {
        return location;
    }

    public Android getAndroid() {
        return android;
    }

    public void setAndroid(Android android) {
        this.android = android;
    }

    public void setLocation(int location) {
        this.location = location;
    }

    public PsychicLock getPsychicLock() {
        return psychicLock;
    }

    public void setPsychicLock(PsychicLock psychicLock) {
        this.psychicLock = psychicLock;
    }

    public Map<Integer, PsychicArea> getPsychicAreas() {
        return psychicAreas;
    }

    public void setPsychicAreas(Map<Integer, PsychicArea> psychicAreas) {
        this.psychicAreas = psychicAreas;
    }

    public void addPsychicArea(int localPsychicAreaKey, PsychicArea psychicArea) {
        getPsychicAreas().put(localPsychicAreaKey, psychicArea);
    }

    public void removePsychicArea(int localPsychicAreaKey) {
        getPsychicAreas().remove(localPsychicAreaKey);
    }

    /**
     * Initializes this Char's Android according to their heart + android equips. Will not do anything if an Android
     * already exists.
     *
     * @param override Whether or not to override the old Android if one exists.
     */
    public void initAndroid(boolean override) {
        if (getAndroid() == null || override) {
            Item heart = getEquippedItemByBodyPart(BodyPart.MechanicalHeart);
            Item android = getEquippedItemByBodyPart(BodyPart.Android);
            if (heart != null && ((Equip) heart).getInfo() != null
                    && android != null && ((Equip) android).getInfo() != null
                    && ((Equip) heart).getInfo().getAndroidGrade() <= ((Equip) android).getInfo().getAndroidGrade()) {
                int androidId = ((Equip) android).getInfo().getAndroid();
                AndroidInfo androidInfo = EtcData.getAndroidInfoById(androidId);
                if (getAndroid() != null) {
                    getField().removeLife(getAndroid());
                }
                Android newAndroid = new Android(this, androidInfo, android.getItemId());
                if (getPosition() != null) {
                    newAndroid.setPosition(getPosition().deepCopy());
                }
                setAndroid(newAndroid);
            }
        }
    }

    public Map<Integer, ForceAtom> getForceAtoms() {
        return forceAtoms;
    }

    public void setForceAtoms(Map<Integer, ForceAtom> forceAtoms) {
        this.forceAtoms = forceAtoms;
    }

    public void addForceAtom(ForceAtom forceAtom) {
        forceAtom.getKeys().forEach(k -> getForceAtoms().put(k, forceAtom));
    }

    public void addForceAtomByKey(int faKey, ForceAtom forceAtom) {
        getForceAtoms().put(faKey, forceAtom);
    }

    public void removeForceAtomByKey(int key) {
        getForceAtoms().remove(key);
    }

    public ForceAtom getForceAtomByKey(int key) {
        return getForceAtoms().getOrDefault(key, null);
    }

    public void recreateforceAtom(int faKey, ForceAtom forceAtom) {
        addForceAtomByKey(faKey, forceAtom);
        ForceAtomInfo fai = forceAtom.getFaiByKey(faKey);
        ForceAtom fa = new ForceAtom(forceAtom);
        fa.setFaiList(Collections.singletonList(fai));
        getField().broadcastPlayerEffect(FieldPacket.createForceAtom(fa), this);
    }

    /** @return this character's 6th job boss-run uses and cast windows */
    public SixthJobSkills.State getSixthJobState() {
        return sixthJobState;
    }

    /** @return the measurement of this character's damage on bosses (@bosses), made when first needed */
    public synchronized BossReadinessModule.DpsTracker getDpsTracker() {
        if (dpsTracker == null) {
            dpsTracker = new BossReadinessModule.DpsTracker(this);
        }
        return dpsTracker;
    }

    /** @return whether this character hides other players' attacks and skill effects (@effects), for less lag */
    public boolean isHidingOtherEffects() {
        Boolean hiding = hidingOtherEffects;
        if (hiding == null) {
            var qm = getQuestManager();
            if (qm == null) {
                return false;
            }
            hiding = "1".equals(qm.getHiddenRecord(GameConstants.HIDE_OTHER_EFFECTS_QR));
            hidingOtherEffects = hiding;
        }
        return hiding;
    }

    public void setHidingOtherEffects(boolean hiding) {
        hidingOtherEffects = hiding;
        getQuestManager().setHiddenRecord(GameConstants.HIDE_OTHER_EFFECTS_QR, hiding ? "1" : "0");
    }

    public void createForceAtom(ForceAtom forceAtom) {
        createForceAtom(forceAtom, true);
    }

    public void createForceAtom(ForceAtom forceAtom, boolean broadcastToField) {
        if (broadcastToField) {
            getField().broadcastPlayerEffect(FieldPacket.createForceAtom(forceAtom), this);
        } else {
            write(FieldPacket.createForceAtom(forceAtom));
        }
        addForceAtom(forceAtom);
    }

    public void clearForceAtomMap() {
        getForceAtoms().clear();
        setForceAtomKeyCounter(1);
    }

    public int getForceAtomKeyCounter() {
        return forceAtomKeyCounter;
    }

    public void setForceAtomKeyCounter(int forceAtomKeyCounter) {
        this.forceAtomKeyCounter = forceAtomKeyCounter;
    }

    public int getNewForceAtomKey() {
        return forceAtomKeyCounter++;
    }

    public Map<Integer, SecondAtom> getSecondAtoms() {
        return secondAtoms;
    }

    public void setSecondAtoms(Map<Integer, SecondAtom> secondAtoms) {
        this.secondAtoms = secondAtoms;
    }

    public void clearSecondAtomMap() {
        getSecondAtoms().clear();
        setSecondAtomKeyCounter(SecondAtom.FIRST_OBJECT_ID);
    }

    public int getSecondAtomKeyCounter() {
        return secondAtomKeyCounter;
    }

    public void setSecondAtomKeyCounter(int secondAtomKeyCounter) {
        this.secondAtomKeyCounter = secondAtomKeyCounter;
    }

    public int getNewSecondAtomKey() {
        return secondAtomKeyCounter++;
    }

    public void removeSecondAtomByKey(int key) {
        getSecondAtoms().remove(key);
    }

    public void spawnSecondAtoms(List<SecondAtom> secondAtomList) {
        spawnSecondAtoms(secondAtomList, false);
    }

    public void spawnSecondAtoms(List<SecondAtom> secondAtomList, boolean startInfinity) {
        if (secondAtomList.size() <= 0) {
            return;
        }
        for (SecondAtom secondAtom : secondAtomList) {
            getSecondAtoms().put(secondAtom.getObjectId(), secondAtom);
        }
        boolean localOnly = secondAtomList.get(0).isLocalOnly();
        secondAtomList = SecondAtomPool.clientVerified(secondAtomList);
        if (secondAtomList.isEmpty()) {
            return;
        }
        if (localOnly) {
            write(SecondAtomPool.createMultipleSecondAtoms(this, secondAtomList, startInfinity));
        } else {
            getField().broadcastPacket(SecondAtomPool.createMultipleSecondAtoms(this, secondAtomList, startInfinity));
        }
    }

    public void removeSecondAtom(List<Integer> secondAtomList) {
        removeSecondAtom(secondAtomList, 0);
    }

    public void removeSecondAtom(List<Integer> secondAtomList, int reason) {
        var shown = SecondAtomPool.clientVerifiedIds(this, secondAtomList);
        for (int sa : secondAtomList) {
            removeSecondAtomByKey(sa);
        }
        for (int sa : shown) {
            getField().broadcastPacket(SecondAtomPool.removeSecondAtom(this, List.of(sa), reason));
        }
    }

    public SecondAtom getSecondAtomById(int objectId) {
        return getSecondAtoms().getOrDefault(objectId, null);
    }

    public Map<Integer, JupiterThunder> getJupiterThunders() {
        return jupiterThunders;
    }

    public void setJupiterThunders(Map<Integer, JupiterThunder> jupiterThunders) {
        this.jupiterThunders = jupiterThunders;
    }

    public void createJupiterThunder(JupiterThunder jupiterThunder) {
        addJupiterThunder(jupiterThunder);
        write(UserPacket.jupiterThunderCreated(this, jupiterThunder));
    }

    public void addJupiterThunder(JupiterThunder jupiterThunder) {
        getJupiterThunders().put(jupiterThunder.getObjectId(), jupiterThunder);
    }

    public void removeJupiterThunder(int objId) {
        getJupiterThunders().remove(objId);
    }

    public JupiterThunder getJupiterThunderById(int objId) {
        return getJupiterThunders().getOrDefault(objId, null);
    }

    public void clearJupiterThunderMap() {
        getJupiterThunders().clear();
        jupiterThunder = 1000;
    }

    public int getNewJupiterThunderId() {
        return jupiterThunder++;
    }

    public void setCopy(Char copy) {
        this.copy = copy;
    }

    public Char getCopy() {
        return copy;
    }

    public boolean isInAPartyWith(Char otherChr) {
        if (otherChr == this) {
            return true;
        }
        if (otherChr.getParty() == null || getParty() == null) {
            return false;
        }
        return otherChr.getPartyID() == getPartyID();
    }

    public boolean isInSameField(Char otherChr) {
        if (otherChr.isInCashShop() || otherChr.isInAuctionHouse() ||
                isInCashShop() || isInAuctionHouse()) {
            return false;
        }
        return getField() == otherChr.getField();
    }

    public boolean isDead() {
        return getHP() <= 0;
    }

    public void showSkillOnOffEffect() {
        int questId = QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2; // questId 1544
        Quest quest = getQuestManager().getQuestById(questId);
        if (quest == null) {
            return;
        }

        var lock = quest.getQRValue().equalsIgnoreCase("");

        if (JobConstants.isLuminous(getJob())) {
            getField().broadcastPacket(UserPool.skillOnOffEffect2(getId(), Luminous.ECLIPSE, lock));
        } else if (JobConstants.isMechanic(getJob())) {
            getField().broadcastPacket(UserPool.skillOnOffEffect2(getId(), net.swordie.ms.client.jobs.resistance.Mechanic.HOMING_BEACON, lock));
        } else if (JobConstants.isWildHunter(getJob())) {
            getField().broadcastPacket(UserPool.skillOnOffEffect(getId(), lock));

        } else {
            getField().broadcastPacket(UserPool.skillOnOffEffect(getId(), lock));
        }

    }

    /** The right-click toggles that are on in quest-ex 1544, sent again as SKILL_ON_OFF_EFFECT where GMS does. */
    public void sendSkillActionToggles() {
        Quest quest = getQuestManager().getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2);
        if (quest == null) {
            return;
        }
        quest.convertQRValueToProperties();
        for (var e : quest.getProperties().entrySet()) {
            int skillId;
            try {
                skillId = Integer.parseInt(e.getKey());
            } catch (NumberFormatException ex) {
                continue;
            }
            if (SkillConstants.isActionToggleSkill(skillId)
                    && SkillConstants.sendsEntryEffect(SkillConstants.getActionToggleBase(skillId))
                    && "1".equals(e.getValue())) {
                write(UserPool.skillOnOffEffectOf(getId(), skillId, true));
            }
        }
    }

    public void showUserSoulEffect() {
        QuestManager qm = getQuestManager();
        Quest q = qm.getQuestById(QuestConstants.SOUL_EFFECT);
        if (q != null) {
            var set = q.getIntProperty("effect");
            write(WvsContext.message(MessagePacket.questRecordExMessage(q.getQRKey(), q.getQRValue())));
            getField().broadcastPacket(UserPacket.SetSoulEffect(getId(), set == 1));
        }
    }

    public void showHoYoungAppearance() {
        QuestManager qm = getQuestManager();
        Quest q = qm.getQuestById(QuestConstants.HO_YOUNG_SHAPESHIFT_QUEST_ID);
        boolean showEars = true;
        if (q != null) {
            showEars = q.getIntProperty("sw") == 1;
        }
        getField().broadcastPacket(UserPacket.hoYoungShapeshiftResult(getId(), showEars));
    }

    /** Effect Settings apply to both of Zero's looks; the field gets the change, the player's own copy included. */
    public void changeItemEffectSetting(int effectSetting) {
        AvatarData avatarData = getAvatarData();
        avatarData.getAvatarLook().setEffectSetting(effectSetting);
        if (avatarData.getZeroAvatarLook() != null) {
            avatarData.getZeroAvatarLook().setEffectSetting(effectSetting);
        }
        getField().broadcastPacket(UserPacket.itemEffectSetting(getId(), avatarData.getAvatarLook().getEffectSetting()));
    }

    public void showUserEffects() {
        sendSkillActionToggles();
        showUserSoulEffect();
        if (JobConstants.isHoYoung(getJob())) {
            showHoYoungAppearance();
        }
    }

    public int getFirstOpenMatrixSlot() {
        for (int i = 0; i < GameConstants.MAX_NODE_SLOTS; i++) {
            MatrixRecord mr = getMatrixRecordByPosition(i);
            if (mr == null && isMatrixSlotOpen(i)) {
                return i;
            }
        }
        return -1337;
    }

    public MatrixRecord getMatrixRecordByPosition(int pos) {
        return getSortedMatrixRecords().stream().filter(n -> n.getPosition() == pos).findFirst().orElse(null);
    }

    public MatrixRecord getMatrixRecordById(int nodeId) {
        return getSortedMatrixRecords().stream().filter(n -> n.getId() == nodeId).findFirst().orElse(null);
    }

    public WeaponType getWeaponType() {
        var weapon = getEquippedItemByBodyPart(BodyPart.Weapon);
        return weapon == null ? WeaponType.None : ItemConstants.getWeaponType(weapon.getItemId());
    }

    public boolean isShowDamageCalc() {
        return showDamageCalc;
    }

    public void setShowDamageCalc(boolean showDamageCalc) {
        this.showDamageCalc = showDamageCalc;
    }

    public boolean canEquip(Item item) {
        return item instanceof Equip && getEquipRequirementFailure((Equip) item, null) == null;
    }

    /**
     * Checks the requirements of an equip (Character.wz reqLevel, reqSTR/DEX/INT/LUK, reqJob, reqSpecJob, reqJob2)
     * against this character: its level (with the equip's own requirement changes, e.g. reduced level flames) and its
     * total stats (not counting the flat stats of the item that comes off in the swap).
     *
     * @param leaving the equipped item this one replaces (its stats don't count), or null
     * @return null if it can be worn, else what's missing (for the player)
     */
    public String getEquipRequirementFailure(Equip equip, Item leaving) {
        int position = ItemConstants.getBodyPartFromItem(equip.getItemId(), getAvatarData().getCharacterStat().getGender());
        return getEquipRequirementFailure(equip, leaving, position);
    }

    /** As {@link #getEquipRequirementFailure(Equip, Item)}, for equip slot {@code position} (its Bypass Key counts). */
    public String getEquipRequirementFailure(Equip equip, Item leaving, int position) {
        if (equip.isCash() || equip.isVestige()) {
            return null; // cosmetics have no requirements
        }
        var info = equip.getInfo();
        if (info == null) {
            return null;
        }
        int job = getJob();
        int rJob = info.getrJob();
        boolean jobOk;
        if (rJob == 0) {
            jobOk = true;
        } else if (rJob < 0) {
            jobOk = JobConstants.isBeginnerJob(job); // beginner only
        } else {
            // any of the flagged classes may wear it (thief|pirate gear is for both, e.g. Xenon's)
            jobOk = ((rJob & 1) != 0 && JobConstants.isWarriorEquipJob(job))
                    || ((rJob & 2) != 0 && JobConstants.isMageEquipJob(job))
                    || ((rJob & 4) != 0 && JobConstants.isArcherEquipJob(job))
                    || ((rJob & 8) != 0 && JobConstants.isThiefEquipJob(job))
                    || ((rJob & 16) != 0 && JobConstants.isPirateEquipJob(job));
        }
        if (jobOk && info.getReqSpecJob() > 0) {
            jobOk = job / 100 == info.getReqSpecJob();
        }
        if (jobOk && info.getReqJob2() > 0) {
            jobOk = job / 100 == info.getReqJob2();
        }
        if (!jobOk) {
            return "Your class can't use this item.";
        }
        int reqLevel = equip.getRequiredLevel();
        int bypass = BypassKeys.levelBonus(this, position, equip.getItemId());
        if (getLevel() + bypass < reqLevel) {
            return String.format("You must be at least level %d to equip this item.", reqLevel);
        }
        // the stats the stat window shows (AP, gear, potentials, sets, hyper stats, Legion, buffs), like the client
        // checks, minus the flat stats of the item that comes off in a swap
        int str = getTotalStat(BaseStat.str), dex = getTotalStat(BaseStat.dex);
        int inte = getTotalStat(BaseStat.inte), luk = getTotalStat(BaseStat.luk);
        if (leaving instanceof Equip && leaving != equip) {
            Equip e = (Equip) leaving;
            str -= e.getTotalStat(EquipBaseStat.iStr);
            dex -= e.getTotalStat(EquipBaseStat.iDex);
            inte -= e.getTotalStat(EquipBaseStat.iInt);
            luk -= e.getTotalStat(EquipBaseStat.iLuk);
        }
        List<String> missing = new ArrayList<>();
        if (str < info.getrStr() && !JobConstants.isDemonAvenger(job)) {
            missing.add(info.getrStr() + " STR");
        }
        if (dex < info.getrDex()) {
            missing.add(info.getrDex() + " DEX");
        }
        if (inte < info.getrInt()) {
            missing.add(info.getrInt() + " INT");
        }
        if (luk < info.getrLuk()) {
            missing.add(info.getrLuk() + " LUK");
        }
        if (!missing.isEmpty()) {
            return "You need " + String.join(", ", missing) + " to equip this item.";
        }
        return null;
    }

    public Char createCopy() {
        Char other = new Char();

        int id = 1337;
        other.setId(id);
        other.setPosition(getPosition().deepCopy());
        other.setMoveAction(getMoveAction());
        other.setFoothold(getFoothold());
        other.setAvatarData(new AvatarData());
        other.getAvatarData().setAvatarLook(getAvatarData().getAvatarLook());
        other.getAvatarData().setZeroAvatarLook(getAvatarData().getZeroAvatarLook());
        other.setAccount(getAccount());
        other.getAccount().setUnion(getUnion());
        CharacterStat oldCs = getAvatarData().getCharacterStat();
        CharacterStat cs = new CharacterStat(true);
        cs.setCharacterId(id);
        cs.setCharacterIdForLog(id);
        cs.setName("[Remote]" + getName());
        cs.setJob(getJob());
        cs.setLevel(getLevel());
        cs.setGender(oldCs.getGender());
        cs.setFace(oldCs.getFace());
        cs.setHair(oldCs.getHair());
        cs.setSkin(oldCs.getSkin());
        other.setJobHandler(getJobHandler());
        other.setTemporaryStatManager(getTemporaryStatManager());
        other.getAvatarData().setCharacterStat(cs);
        other.setField(getField());
        other.setQuestManager(getQuestManager());
        other.setPets(new ArrayList<>(getPets()));
        other.setGuild(getGuild());
        other.setZeroInfo(getZeroInfo());

        return other;
    }

    public int getChannel() {
        return getClient() != null ? getClient().getChannel() : -2;
    }

    public void clearOutdatedCooltimes() {
        var skillCooltimes = getSkillCoolTimes();
        var toRemove = new HashSet<Integer>();
        for (var entry : skillCooltimes.entrySet()) {
            var skillId = entry.getKey();
            var nextUsableTime = entry.getValue();
            if (nextUsableTime <= System.currentTimeMillis()) {
                toRemove.add(skillId);
            }
        }

        var cds = getSkillCoolTimes();
        toRemove.forEach(cds::remove);
    }

    public void doHackFixes() {
        // hack to fix characters being teleported to maple island
        if ((getFieldID() < FieldConstants.HENESYS_FIELD_ID || getFieldID() > GameConstants.NO_MAP_ID) && getJob() != 0) {
            warp(FieldConstants.HENESYS_FIELD_ID);
        }
        // move NX equips to DEC
        InventoryModule.moveNxEquipsFromEqpToDec(this);
    }

    public void setInTrunk(boolean inTrunk) {
        this.inTrunk = inTrunk;
    }

    public boolean isInTrunk() {
        return inTrunk;
    }

    public Set<Skill> getSkillsByJobLevel(byte jobLevel) {
        return getSkills().stream()
                .filter(s -> SkillConstants.isValidSkillForJobAndJobLevel(s.getSkillId(), getJob(), jobLevel))
                .collect(Collectors.toSet());
    }

    public boolean isInCashShop() {
        return inCashShop;
    }

    public void setInCashShop(boolean inCashShop) {
        this.inCashShop = inCashShop;
        if (inCashShop) {
            ShinePass.pauseTimeGift(this);
        }
    }

    public void addMatrixRecord(MatrixRecord mr) {
        getMatrixRecords().add(mr);
    }

    public void removeMatrixRecord(MatrixRecord mr) {
        if (!mr.isActive()) {
            getMatrixRecords().remove(mr);
            matrixRecordDao.delete(mr);
        }
    }

    public void initGuild() {
        // a guild of another world isn't loaded here: the character plays without it and keeps the stored id
        getGuild();
    }

    public void spawnCharForOther(Char chr) {
        if (isHidden() || getField() == null) {
            return;
        }
        chr.write(UserPool.userEnterField(this));
        OutPacket hecateSkin = SolHecateSkins.remoteSkinPacket(this);
        if (hecateSkin != null) {
            chr.write(hecateSkin); // before this character's summons reach chr
        }

        // Skill KeyDowns
        if (getKeyDownSkillInfo() != null) {
            chr.write(UserRemote.skillPrepare(this, getKeyDownSkillInfo()));
        }

        // Pets
        for (Pet pet : getPets()) {
            pet.broadcastSpawnPacket(chr, EnterType.NoAnimation);
        }

        // Chairs
        if (getChair() != null && ItemConstants.isGroupChair(chair.getItemID()) && getChair().getChr().equals(this)) {
            chr.write(FieldPacket.groupChairSitResult(getChair(), chr.getId(), true, true, true));
        }

        // Familiars
        var fcm = getFamiliarCodexManager();
        if (fcm != null && fcm.isFamiliarsSummoned()) {
            chr.write(CFamiliar.familiarEnterField(fcm.getCurrentActiveFamiliars(), true, false));
        }

        // SecondAtoms
        var shownAtoms = SecondAtomPool.clientVerified(new ArrayList<>(getSecondAtoms().values()));
        if (shownAtoms.size() > 0) {
            chr.write(SecondAtomPool.createMultipleSecondAtoms(this, shownAtoms));
        }

        var guidedArrow = getTemporaryStatManager().getOptByCTSAndSkill(GuidedArrow, Job.GUIDED_ARROW);
        if (guidedArrow != null) {
            ForceAtom arrowAtom = getForceAtomByKey(guidedArrow.xOption);
            if (arrowAtom != null && !arrowAtom.getFaiList().isEmpty()) {
                chr.write(FieldPacket.guidedArrowCreate(getId(), guidedArrow.xOption, arrowAtom.getFaiList().get(0), getPosition()));
            }
        }

        // Psychic Lock & Psychic Area
        if (getPsychicLock() != null || (getPsychicAreas() != null && getPsychicAreas().size() > 0)) {
            chr.write(UserLocal.enterFieldPsychicInfo(getId(), getPsychicLock(), new ArrayList<>(getPsychicAreas().values())));
        }

        // Misc Effects
        showUserEffects();
    }

    public void capHpMpToMax() {
        if (getHP() > getMaxHP()) {
            heal(getMaxHP() - getHP());
        }
        if (getMP() > getMaxMP()) {
            healMP(getMaxMP() - getMP());
        }
        // not by job: setJob stores a new Demon Avenger's job before it swaps in the Avenger handler
        if (getJobHandler() instanceof DemonAvenger demonAvenger) {
            demonAvenger.sendHpUpdate();
        }
    }

    public boolean isHidden() {
        return hidden;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    public KeyDownSkillInfo getKeyDownSkillInfo() {
        return keyDownSkillInfo;
    }

    public void setKeyDownSkillInfo(KeyDownSkillInfo keyDownSkillInfo) {
        this.keyDownSkillInfo = keyDownSkillInfo;
    }


    public void sit(PortableChair chair) {
        setChair(chair);
        boolean isGuest = !getChair().getChr().equals(this);

        if (ItemConstants.isGroupChair(chair.getItemID())) {
            getChair().placeOnSeat(this);
            if (isGuest) {
                write(UserLocal.sitDummyPortableChair(chair.getItemID()));
            }
            getField().broadcastPacket(FieldPacket.groupChairSitResult(chair, getId(), true, true));
        }

        // Remote Test
        if (getCopy() != null) {
            write(UserRemote.remoteSetActivePortableChair(getCopy().getId(), getChair()));
        }

        // the sitter gets it too (as on GMS)
        getField().broadcastPacket(UserRemote.remoteSetActivePortableChair(getId(), getChair()));
        dispose();
    }


    public void getUp() {
        PortableChair oldChair = getChair();
        if (oldChair == null || oldChair.getItemID() == 0) {
            // the client may sit locally without the server knowing: still let it stand up
            write(FieldPacket.sitResult(getId(), -1));
            dispose();
            return;
        }
        boolean isGuest = !getChair().getChr().equals(this);

        if (ItemConstants.isGroupChair(chair.getItemID())) {
            if (!isGuest) {
                oldChair.removeAll();
            } else {
                oldChair.clearSeat(this);
            }
            getField().broadcastPacket(FieldPacket.groupChairSitResult(oldChair, getId(), false, isGuest));
        }

        setChair(null);
        getField().broadcastPacket(UserRemote.remoteSetActivePortableChair(getId(), getChair()), this);

        // Remote Test
        if (getCopy() != null) {
            write(UserRemote.remoteSetActivePortableChair(getCopy().getId(), getChair()));
        }

        write(FieldPacket.sitResult(getId(), -1));
        dispose();
    }

    public BossInfo getBossInfo() {
        if (bossInfo == null) {
            setBossInfo(new BossInfo(this));
        }
        return bossInfo;
    }

    public void setBossInfo(BossInfo bossInfo) {
        this.bossInfo = bossInfo;
    }

    public boolean isInAuctionHouse() {
        return inAuctionHouse;
    }

    public void setInAuctionHouse(boolean inAuctionHouse) {
        this.inAuctionHouse = inAuctionHouse;
        if (inAuctionHouse) {
            ShinePass.pauseTimeGift(this);
        }
    }

    public void sendToAuctionHouse() {
        if (!HeroicRules.allowsPlayerExchange(HeroicRules.type(this))) {
            chatMessage("The Auction House is unavailable in Heroic worlds.");
            dispose();
            return;
        }
        getOffenseManager().punishLieDetectorEvasion(false);
        setInAuctionHouse(true);
        // No changeChannel = true, as we're not actually migrating
        Events.onWarp(this, getField(), null);
        getField().removeChar(this);

        if (getParty() != null) {
            Party party = getParty();
            PartyMember pm = party.getPartyMemberByID(getId());
            pm.updateInfoByChar(this);
            party.broadcastMigration();
        }

        setPreviousFieldID(getFieldID());
        write(Stage.setAuctionField(this)); // the client asks for the lists itself (request 0)
    }

    public void unload() {
        stopTimers();
        account.unload();
        user.unload();
        friends = null;
        guild = null;
        field = null;

        clearForceAtomMap();
        clearSecondAtomMap();
        clearJupiterThunderMap();
//		user = null;
//		account = null;
//		questManager = null;
//		equipInventory = null;
//		equippedInventory = null;
//		consumeInventory = null;
//		etcInventory = null;
//		installInventory = null;
//		cashInventory = null;
//		monsterBookInfo = null;
//		guild = null;
//
//		skills = null;
//		friends = null;
//		potentials = null;
//		potentialMan = null;
//		familiarCodexManager = null;
//		stolenSkills = null;
//		chosenSkills = null;
//		matrixRecords = null;
//		matrixSlots = null;
//		funcKeyMap = null;
    }

    public List<Integer> getPetFuncKeyMap() {
        if (this.petFuncKeyMap == null) {
            // kept: a new character's pet potion slots are set before its first save.
            // Contributed by Dapsy (from the Discord).
            this.petFuncKeyMap = Util.makeList(0, 0, 0);
        }
        return petFuncKeyMap;
    }

    public void setPetFuncKeyMap(List<Integer> petFuncKeyMap) {
        if (petFuncKeyMap.size() != 3) {
            this.petFuncKeyMap = Util.makeList(0, 0, 0);
            return;
        }
        this.petFuncKeyMap = petFuncKeyMap;
    }

    public void setPetHpPotion(int hpPotion) {
        if (getPetFuncKeyMap() != null) {
            getPetFuncKeyMap().set(0, hpPotion);
        } else {
            setPetFuncKeyMap(Util.makeList(hpPotion, 0, 0));
        }
    }

    public void setPetMpPotion(int mpPotion) {
        if (getPetFuncKeyMap() != null) {
            getPetFuncKeyMap().set(1, mpPotion);
        } else {
            setPetFuncKeyMap(Util.makeList(0, mpPotion, 0));
        }
    }

    public void setPetAcPotion(int acPotion) {
        if (getPetFuncKeyMap() != null) {
            getPetFuncKeyMap().set(2, acPotion);
        } else {
            setPetFuncKeyMap(Util.makeList(0, 0, acPotion));
        }
    }

    public void initPetPotions() {
        if (getPetFuncKeyMap() == null) {
            setPetFuncKeyMap(Util.makeList(0, 0, 0));
        }
        write(FuncKeyMappedMan.petConsumeHpInit(getPetFuncKeyMap().get(0)));
        write(FuncKeyMappedMan.petConsumeMpInit(getPetFuncKeyMap().get(1)));
        write(FuncKeyMappedMan.petConsumeAllCureInit(getPetFuncKeyMap().get(2)));
    }

    public boolean isUnloaded() {
        return equipInventory == null;
    }

    public boolean hasPetVac() {
        return hasPetVac;
    }

    public void setHasPetVac(boolean hasPetVac) {
        this.hasPetVac = hasPetVac;
    }

    /**
     * QoL: merges partial stacks of the same item (same expiry) in an inventory tab, filling the earlier stacks first.
     *
     * @param type the inventory tab
     * @return the number of stacks that were merged into others
     */
    public int mergeStacks(InvType type) {
        if (type == null || !type.isStackable()) {
            return 0;
        }
        Inventory inv = getInventoryByType(type);
        if (inv == null) {
            return 0;
        }
        List<Item> items = inv.getItems().stream()
                .filter(i -> i != null && !i.isInBag() && !i.isPositionLocked() && type.isStackable(i.getItemId()))
                .sorted(Comparator.comparingInt(Item::getBagIndex))
                .collect(Collectors.toList());
        Map<String, Item> open = new HashMap<>();
        int merged = 0;
        for (Item item : items) {
            ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
            int slotMax = ii == null || ii.getSlotMax() <= 0 ? 1 : ii.getSlotMax();
            String key = item.getItemId() + ":" + (item.getDateExpire() == null ? "" : item.getDateExpire().toLong());
            Item target = open.get(key);
            if (target != null && target.getQuantity() < slotMax) {
                int move = Math.min(slotMax - target.getQuantity(), item.getQuantity());
                target.addQuantity(move);
                write(WvsContext.inventoryOperation(true, false, UpdateQuantity, (short) target.getBagIndex(),
                        (byte) -1, 0, target));
                consumeItem(item, move);
                merged++;
                if (target.getQuantity() >= slotMax) {
                    open.remove(key);
                }
                if (item.getQuantity() > 0) {
                    open.put(key, item);
                }
            } else if (item.getQuantity() < slotMax) {
                open.put(key, item);
            }
        }
        return merged;
    }

    /**
     * QoL auto-loot: picks up the given drops (the ones a kill just created) that belong to this Char, like the pet
     * vac does, but without needing the pet vac item. Drops that don't fit, Pick Pocket mesos and items that run a
     * script on pickup stay on the ground.
     */
    public void autoLootDrops(Collection<Drop> candidates) {
        if (getMiniRoom() != null || field == null || candidates == null || candidates.isEmpty()) {
            return;
        }
        for (var drop : candidates) {
            if (drop.getOwnerID() == 0 || !drop.canBePickedUpBy(this) || !drop.canSpawn(this)
                    || !drop.canBePickedUpByPet() || drop.isByPickPocket() || isInIgnoredItemList(drop)
                    || ItemConstants.isNotLootableByPetVac(drop) || isRunOnPickup(drop)
                    || field.getLifeByObjectID(drop.getObjectId()) != drop) {
                continue; // left on the ground for a normal pickup
            }
            if (!drop.tryClaim()) {
                continue;
            }
            boolean added;
            try {
                // mesos too, so they get the same checks and bonuses as a normal pickup
                added = addDrop(drop, false);
            } catch (RuntimeException e) {
                // the rest of the kill (other drops, death events, the boss clear) must still run
                drop.releaseClaim();
                log.error(String.format("Auto-loot of drop %d (item %d x%d) for %s failed; it stays on the ground",
                        drop.getObjectId(), drop.getItem() == null ? 0 : drop.getItem().getItemId(),
                        drop.getItem() == null ? 0 : drop.getItem().getQuantity(), getName()), e);
                continue;
            }
            if (added) {
                field.removeDrop(drop.getObjectId(), getId(), false, 0);
            } else {
                drop.releaseClaim(); // doesn't fit, stays on the ground
            }
        }
    }

    private static boolean isRunOnPickup(Drop drop) {
        if (drop.isMoney() || drop.getItem() == null
                || ItemConstants.getHonorExpFromMedal(drop.getItem().getItemId()) > 0) {
            return false; // Medals of Honor are auto-looted: they turn into Honor EXP (addDrop)
        }
        int itemId = drop.getItem().getItemId();
        if (ItemConstants.isNotRunOnPickup(itemId)) {
            return false; // kept as items (Soul Shards, ...): pets loot them like anything else
        }
        if (net.swordie.ms.constants.HexaConstants.getSolErdaEnergy(itemId) > 0) {
            return false; // Sol Erda energy goes straight into the HEXA Matrix (addDrop)
        }
        ItemInfo ii = ItemData.getItemInfoByID(itemId);
        return ii != null && ii.getSpecStats().getOrDefault(SpecStat.runOnPickup, 0) != 0;
    }

    /**
     * Whether a quest-only drop of the given item should be shown to this Char: one of the item's quests must be in
     * progress, and (with the setting {@link ServerFeatures.Feature#QUEST_DROPS_ONLY_WHILE_NEEDED}) the Char must still
     * need more of it.
     *
     * @param itemID the dropped item
     * @param quests the quests the item is for (empty for normal items)
     */
    public boolean wantsQuestDrop(int itemID, Set<Integer> quests) {
        if (quests == null || quests.isEmpty()) {
            // an item no quest asks for, that only works during one quest (Item.wz info/reqQuestOnProgress, e.g.
            // Elodin's Pure Water or the Specter Corps Letter), shows up only for characters on that quest
            if (itemID != 0 && !ItemConstants.isEquip(itemID)) {
                ItemInfo reqInfo = ItemData.getItemInfoByID(itemID);
                if (reqInfo != null && reqInfo.getReqQuestOnProgress() > 0) {
                    return hasQuestInProgress(reqInfo.getReqQuestOnProgress());
                }
            }
            return true;
        }
        boolean onlyWhileNeeded = ServerFeatures.forCharacter(this)
                .on(ServerFeatures.Feature.QUEST_DROPS_ONLY_WHILE_NEEDED);
        for (int questID : quests) {
            if (!hasQuestInProgress(questID)) {
                continue;
            }
            if (!onlyWhileNeeded) {
                return true;
            }
            var quest = getQuestManager().getQuestById(questID);
            boolean hasRequirement = false;
            if (quest != null) {
                for (var req : quest.getItemReqs()) {
                    if (req.getItemID() == itemID) {
                        hasRequirement = true;
                        if (!req.isComplete(this)) {
                            return true; // still needs more
                        }
                    }
                }
            }
            if (!hasRequirement) {
                return true; // the quest uses the item in another way (e.g. a script), can't tell if it's enough
            }
        }
        return false;
    }

    /**
     * @return whether developer/debug messages ("(Field) Not coded", "Starting script ...", ...) should be shown to
     * this Char: never to players (unless SHOW_DEBUG_MESSAGES_TO_PLAYERS), and to staff only while they have debug
     * mode on (!debug), so they can play without them too
     */
    public boolean isDebugViewer() {
        return GameConstants.SHOW_DEBUG_MESSAGES_TO_PLAYERS
                || (getUser() != null && getUser().getAccountType() != null
                && getUser().getAccountType().ordinal() >= AccountType.Tester.ordinal()
                && isDebugMode());
    }

    /**
     * Sends a developer/debug message, only to Chars that should see them (see {@link #isDebugViewer()}).
     */
    public void debugMessage(String msg) {
        if (isDebugViewer()) {
            chatMessage(ChatType.Mob, msg);
        }
    }

    public void vacItems() {
        if (ChampionRaid.onScreen(this) != this || !hasPetVac() || getMiniRoom() != null
                || !ServerFeatures.forCharacter(this).on(ServerFeatures.Feature.ITEM_VAC)) {
            return;
        }

        var drops = new HashSet<>(field.getDrops()).stream()
                .filter(d -> d.canBePickedUpBy(this) && d.canSpawn(this) && !isInIgnoredItemList(d))
                .collect(Collectors.toSet());
        int money = 0;
        for (var drop : drops) {
            var successfullyPickedUp = true;

            if (ItemConstants.isNotLootableByPetVac(drop)) continue;
            if (!drop.tryClaim()) continue;

            if (drop.isMoney()) {
                // add money so we don't have to send a million statSets
                money += drop.getMoney();
            } else {
                try {
                    successfullyPickedUp = addDrop(drop, false);
                } catch (RuntimeException e) {
                    drop.releaseClaim();
                    throw e;
                }
            }

            if (successfullyPickedUp) {
                field.removeDrop(drop.getObjectId(), getId(), false, 0);
            } else {
                drop.releaseClaim();
            }
        }

        if (money > 0) {
            addMoney(money, true);
            QuestManagerHandler.handleMoneyGain(getQuestManager(), money);
            write(WvsContext.message(MessagePacket.dropPickupMessage(money, (short) 0)));
        }
    }

    public void checkAndSetPetVac() {
        setHasPetVac(getEtcInventory().hasItem(CustomConstants.PET_VAC));
    }

    private void setMegaphonesOnCooldown() {
        setMegaphoneCooldown();
        setAvatarMegaphoneCooldown();
        setTripleMegaphoneCooldown();
    }

    public void setMegaphoneCooldown() {
        setNextAvailableMegaphone(Util.getCurrentTimeLong() + GameConstants.MEGAPHONE_COOLTIME);
    }

    public long getMegaphoneRemainingCooldown() {
        return Math.max(0, getNextAvailableMegaphone() - Util.getCurrentTimeLong());
    }

    public boolean isOnMegaphoneCooldown() {
        return Util.getCurrentTimeLong() < getNextAvailableMegaphone();
    }

    public void setAvatarMegaphoneCooldown() {
        setNextAvailableAvatarMegaphone(Util.getCurrentTimeLong() + GameConstants.AVATAR_MEGAPHONE_COOLTIME);
    }

    public long getAvatarMegaphoneRemainingCooldown() {
        return Math.max(0, getNextAvailableAvatarMegaphone() - Util.getCurrentTimeLong());
    }

    public boolean isOnAvatarMegaphoneCooldown() {
        return Util.getCurrentTimeLong() < getNextAvailableAvatarMegaphone();
    }

    public void setTripleMegaphoneCooldown() {
        setNextAvailableTripleMegaphone(Util.getCurrentTimeLong() + GameConstants.TRIPLE_MEGAPHONE_COOLTIME);
    }

    public long getTripleMegaphoneRemainingCooldown() {
        return Math.max(0, getNextAvailableTripleMegaphone() - Util.getCurrentTimeLong());
    }

    public boolean isOnTripleMegaphoneCooldown() {
        return Util.getCurrentTimeLong() < getNextAvailableTripleMegaphone();
    }

    public void initBeforeWarp() {
        Lethe.synchronizeMajeure(this, false); // repair existing characters before SET_FIELD sends their skills
        MaxSlotsModule.raiseInventories(this); // before the character data shows the slots
        if (HeroicRules.type(this) == WorldType.Reboot) clearPendingEnhancementChoices();
        enterZeroAsAlpha();
        ZeroWeaponModule.repairPair(this);
        ItemBurningEquipment.onEnter(this); // expired event equipment goes before its stats count
        initEquips();
        initDamageSkin();
        initAndroid(false);
        initBaseStats();
        initGuild();
        clearOutdatedCooltimes();
        checkAndSetPetVac();
        V271SpecialNodes.onEnter(this);
        V271Matrix.syncSpecialSkill(this, false);
        RewardPointWallet.sync(this);
        MapleTour.sync(this);
        MonsterPark.syncClientClearRecords(this);
        AccountArtifactService.hydrate(this);
        checkAndRemoveExpiredItems();
        initTimers();
        setNextAvailableConsumeItemTime(0);
        setLastFieldSwitchTime();
        updateMatrixSlots();
    }

    private void updateMatrixSlots() {
        // Add new matrixslots if MAX_NODE_SLOTS got expanded
        for (int i = getMatrixSlots().size(); i < GameConstants.MAX_NODE_SLOTS; i++) {
            getMatrixSlots().add(new MatrixSlot(this, i));
        }
    }

    private void initTimers() {
        // nothing for now
    }

    private void stopTimers() {
        CombatPower.stopAsking(this);
        if(familiarCodexManager!=null)familiarCodexManager.suspendGauge();
        V271SpecialNodes.stop(this);
        if (getJobHandler() != null) {
            getJobHandler().stopTimers();
        }
        EventManager.stopTimer(itemExpiryTimer);
        itemExpiryTimer = null;
    }

    public Set<Integer> getIgnoredItems() {
        if (ignoredItems == null) {
            ignoredItems = ignoredItemsDao.getIgnoredItems(this);
        }

        return ignoredItems;
    }

    /**
     * Reads the auto-loot ignore list now, so the first kill's pickups don't wait on the database for it; a failed read
     * is left to the first pickup, which reads it again.
     */
    public void loadIgnoredItems() {
        try {
            getIgnoredItems();
        } catch (DatabaseException e) {
            log.warn("Auto-loot ignore list of character " + getId() + " not read at login, read at the first pickup: "
                    + e.getMessage());
        }
    }

    public void setIgnoredItems(Set<Integer> ignoredItems) {
        this.ignoredItems = ignoredItems;
    }

    public boolean hasIgnoredItem(int ignoredItem) {
        return getIgnoredItems().contains(ignoredItem);
    }

    public void addIgnoredItem(int ignoredItemId) {
        getIgnoredItems().add(ignoredItemId);
    }

    public boolean isInIgnoredItemList(Drop drop) {
        var ignoredItems = getIgnoredItems();
        return drop.isMoney() ? ignoredItems.contains(Integer.MAX_VALUE)
                : drop.getItem() != null && ignoredItems.contains(drop.getItem().getItemId());
    }

    public void updatePetIgnoredItemList() {
        var ignoredItems = getIgnoredItems();
        // TODO: Fix this server side
    }

    /** The first unused bag index: the client shows a bag by the one it remembers at that index. */
    public int getNewBagItemIndex(InvType invType) {
        // contents left behind by a bag that was dropped or sold keep their index: a new bag must not show them
        var used = getInventoryByType(invType).getItems().stream().map(Item::getBagItemIndex)
                .filter(i -> i >= 0).collect(Collectors.toSet());
        for (int i = 0; i < GameConstants.getMaxItemPerBagByType(invType); i++) {
            if (!used.contains(i)) {
                return i;
            }
        }
        return -1;
    }

    public int getLastBagItemIndexOpened() {
        return lastBagItemIndexOpened;
    }

    public void setLastBagItemIndexOpened(int lastBagItemIndexOpened) {
        this.lastBagItemIndexOpened = lastBagItemIndexOpened;
    }

    public void setIterativeBuyInfo(IterativeBuyInfo iterativeBuyInfo) {
        this.iterativeBuyInfo = iterativeBuyInfo;
    }

    public IterativeBuyInfo getIterativeBuyInfo() {
        return iterativeBuyInfo;
    }

    public void changeKaiserColour(int extern, int inner, boolean premium) {
        QuestManager qm = getQuestManager();
        Quest q = qm.getOrCreateQuestById(QuestConstants.KAISER_MORPH_COLOUR);

        q.setProperty("extern", extern);
        q.setProperty("inner", inner);
        q.setProperty("premium", premium ? 1 : 0);

        write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        getField().broadcastPacket(UserRemote.kaiserColorOrMorphChange(this, extern, inner, premium), this);
    }

    public int getKaiserColourInner() {
        QuestManager qm = getQuestManager();
        Quest q = qm.getOrCreateQuestById(QuestConstants.KAISER_MORPH_COLOUR);

        return q.getIntProperty("inner");
    }

    public int getKaiserColourExtern() {
        QuestManager qm = getQuestManager();
        Quest q = qm.getOrCreateQuestById(QuestConstants.KAISER_MORPH_COLOUR);

        return q.getIntProperty("extern");
    }

    public boolean getKaiserColourPremium() {
        QuestManager qm = getQuestManager();
        Quest q = qm.getOrCreateQuestById(QuestConstants.KAISER_MORPH_COLOUR);

        return q.getIntProperty("premium") == 1;
    }

    public long getLastKeydownMPConsumption() {
        return lastKeydownMPConsumption;
    }

    public void setLastKeydownMPConsumption(long lastKeydownMPConsumption) {
        this.lastKeydownMPConsumption = lastKeydownMPConsumption;
    }

    /** A level up: the client's Level Up! attack (SkillConstants.LEVEL_UP_DAMAGE_SKILL_ID) may hit once. */
    public void readyLevelUpShockwave() {
        levelUpShockwaveReady.set(true);
    }

    /** Whether a level up readied the Level Up! attack; uses it up. */
    public boolean takeLevelUpShockwave() {
        return levelUpShockwaveReady.getAndSet(false);
    }

    public void damagePerc(int damR) {
        damage((int) (getMaxHP() * (damR / 100D)), true);
    }

    /** A Will skill (Hero's Will and the like) keeps monster debuffs off for the given seconds; the client shows no icon. */
    public void startWillImmunity(int seconds) {
        willImmuneUntil = Util.getCurrentTimeLong() + TimeUnit.SECONDS.toMillis(seconds);
    }

    public boolean isWillImmune() {
        return Util.getCurrentTimeLong() < willImmuneUntil;
    }

    public long getNextAvailableMegaphone() {
        return nextAvailableMegaphone;
    }

    public void setNextAvailableMegaphone(long nextAvailableMegaphone) {
        this.nextAvailableMegaphone = nextAvailableMegaphone;
    }

    public long getNextAvailableAvatarMegaphone() {
        return nextAvailableAvatarMegaphone;
    }

    public void setNextAvailableAvatarMegaphone(long nextAvailableAvatarMegaphone) {
        this.nextAvailableAvatarMegaphone = nextAvailableAvatarMegaphone;
    }

    public long getNextAvailableTripleMegaphone() {
        return nextAvailableTripleMegaphone;
    }

    public void setNextAvailableTripleMegaphone(long nextAvailableTripleMegaphone) {
        this.nextAvailableTripleMegaphone = nextAvailableTripleMegaphone;
    }

    public void broadcastRemoteAvatarModified() {
        byte mask = AvatarModifiedMask.AvatarLook.getVal();
        if (JobConstants.isZero(getJob())) {
            mask = AvatarModifiedMask.getAvatarLookVal();
        }
        getField().broadcastPacket(UserRemote.avatarModified(this, mask, (byte) 0), this);

        if (getCopy() != null) {
            write(UserRemote.avatarModified(getCopy(), mask, (byte) 0));
        }
    }

    private BeautyAlbum beautyAlbum;

    /** Beauty Album slots and the dress-up look, read on first use */
    public synchronized BeautyAlbum getBeautyAlbum() {
        if (beautyAlbum == null) {
            beautyAlbum = BeautyModule.ALBUM_DAO.byChar(getId());
            AvatarLook al = getAvatarData() != null ? getAvatarData().getAvatarLook() : null;
            if (al != null) {
                al.setDressUp(beautyAlbum.isDressOn());
            }
        }
        return beautyAlbum;
    }

    /** For tests: stands in for the saved album */
    public synchronized void setBeautyAlbum(BeautyAlbum album) {
        beautyAlbum = album;
    }

    public Set<Emoticon> getEmoticons() {
        if (emoticons == null) {
            emoticons = emoticonDao.byChar(this);
        }
        return emoticons;
    }

    public void setEmoticons(Set<Emoticon> emoticons) {
        this.emoticons = emoticons;
    }

    public void removeEmoticon(Emoticon emoticon) {
        if (emoticon != null) {
            getEmoticons().remove(emoticon);
            emoticonDao.delete(emoticon);
        }
    }

    public Set<EmoticonShortcut> getEmoticonShortcuts() {
        if (emoticonShortcuts == null) {
            emoticonShortcuts = emoticonShortcutDao.byChar(this);
        }
        return emoticonShortcuts;
    }

    public void setEmoticonShortcuts(Set<EmoticonShortcut> emoticonShortcuts) {
        this.emoticonShortcuts = emoticonShortcuts;
    }

    public void removeEmoticonShortcut(EmoticonShortcut emoticonShortcut) {
        if (emoticonShortcut != null) {
            getEmoticonShortcuts().remove(emoticonShortcut);
            emoticonShortcutDao.delete(emoticonShortcut);
        }
    }

    public long getNextAvailableConsumeItemTime() {
        return nextAvailableConsumeItemTime;
    }

    public void setNextAvailableConsumeItemTime(long nextAvailableConsumeItemTime) {
        this.nextAvailableConsumeItemTime = nextAvailableConsumeItemTime;
    }

    public void setLastAuctionCriteria(AuctionItemSearchCriteria lastAuctionCriteria) {
        this.lastAuctionCriteria = lastAuctionCriteria;
    }

    public AuctionItemSearchCriteria getLastAuctionCriteria() {
        return lastAuctionCriteria;
    }

    public Set<Item> getRemovedItems() {
        return removedItems;
    }

    /**
     * Deletes the removed items from the database (every save does). They're only forgotten once the delete went through
     * (and items removed meanwhile wait for the next time), so a failed delete can't bring items back on the next login.
     * An item that is back in an inventory or storage is kept; a deleted one is written as new if it ever comes back.
     */
    public void flushRemovedItems() {
        boolean mutationLocked = CharacterMutation.lockMutable(this);
        try {

            Set<Item> snapshot = new HashSet<>(getRemovedItems());
            if (snapshot.isEmpty()) {
                return;
            }
            Set<Item> held = new HashSet<>();
            for (Item item : snapshot) {
                if (item.getInventory() != null || item.getTrunk() != null) {
                    held.add(item);
                }
            }
            snapshot.removeAll(held);
            getRemovedItems().removeAll(held);
            if (itemDao.delete(snapshot)) {
                UnitOfWork.afterCommit(() -> {
                    getRemovedItems().removeAll(snapshot);
                    snapshot.forEach(item -> item.setInit(true));
                });
            }

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    public void addRemovedItem(Item item) {
        getRemovedItems().add(item);
        if (getRemovedItems().size() >= ItemDao.REMOVE_ITEMS_BATCH_SIZE) {
            flushRemovedItems();
        }
    }

    public boolean isInInterface() {
        return isInAuctionHouse() || isInCashShop() || isInTrunk();
    }

    public boolean isInit() {
        return init;
    }

    public void setInit(boolean init) {
        this.init = init;
    }

    public long getLastFieldSwitchTime() {
        return lastFieldSwitchTime;
    }

    public void setLastFieldSwitchTime() {
        this.lastFieldSwitchTime = System.currentTimeMillis();
    }

    /**
     * The key of the next SET_FIELD (the client sends it back in its field requests): 1 on login, then one more per
     * field change, past 255 back to 2 (1 would clear the client's per-session state).
     */
    public int nextFieldKey(boolean login) {
        fieldKey = login ? LOGIN_FIELD_KEY : fieldKey <= LOGIN_FIELD_KEY || fieldKey >= MAX_FIELD_KEY
                ? LOGIN_FIELD_KEY + 1 : fieldKey + 1;
        return fieldKey;
    }

    public boolean canWarpTo(Field field) {
        return (field.getInfo().getLvLimit() == 0 || getLevel() >= field.getInfo().getLvLimit())
                /*&& (field.getInfo().getQrLimit() == 0 || getQuestManager().hasQuestCompleted(field.getInfo().getQrLimit()))*/;
    }

    public void giveLinkSkillToAccount() {
        LinkSkillsModule.onLevelOrJobChange(this);
    }

    public void update() {
        getTemporaryStatManager().update();
        if (getField() != null) {
            LinkSkillHandler.syncMoonlitBladeLearnings(this);
        }
        long now = System.currentTimeMillis();
        PetHunger.tick(this, now);
        itemCoolTimes.tick(this, now);
        checkClientState(now);
    }

    public ItemCoolTimes getItemCoolTimes() {
        return itemCoolTimes;
    }

    void checkClientState(long now) {
        if (getField() == null || now < nextClientStateCheck) {
            return;
        }
        nextClientStateCheck = now + CLIENT_STATE_CHECK_MS;
        write(WvsContext.clientStateCheck());
    }

    /**
     * A damage skin item the client sends as USER_DAMAGE_SKIN_ITEM_REPLACE_REQUEST (no script: "(Unit)", "(Symbol)"
     * and plain ones): its skin replaces the regular one and the item is used up. It is not stored: the player stores
     * it with the window's Save button. A "(30 Days)" item's skin runs out that long after now; the item's own expiry
     * is not carried over.
     *
     * @return null when applied, else why not (nothing is used up then)
     */
    public DamageSkinType applyDamageSkinItem(int itemID) {
        DamageSkinSaveData skin = DamageSkinSaveData.usedFromItem(itemID, ResetClock.millis());
        if (skin == null || skin.getDamageSkinID() < 0 || DamageSkinConstants.isSeparateSlotSkinItem(itemID)) {
            return DamageSkinType.Res_Fail_Unknown;
        }
        if (!hasItem(itemID)) {
            return DamageSkinType.Res_Fail_ServerValueBlock;
        }
        consumeItem(itemID, 1);
        setDamageSkin(skin);
        clearUnitDamageSkin();
        QuestManager qm = getQuestManager();
        Quest q = qm.getQuestById(QuestConstants.DAMAGE_SKIN);
        if (q == null) {
            q = QuestData.createQuestFromId(QuestConstants.DAMAGE_SKIN);
            qm.addQuest(q);
        }
        q.setQrValue(String.valueOf(skin.getDamageSkinID()));
        UserLocal.sendDamageSkinResult(this, DamageSkinType.Req_Active, DamageSkinType.Res_Success);
        if (getField() != null) {
            getField().broadcastPacket(UserPacket.setDamageSkin(this));
        } else {
            write(UserPacket.setDamageSkin(this));
        }
        write(WvsContext.message(MessagePacket.questRecordMessage(q)));
        return null;
    }

    public boolean addDamageSkin(int itemID) {
        Account acc = getAccount();
        DamageSkinType error = null;
        DamageSkinSaveData skin = DamageSkinSaveData.usedFromItem(itemID, ResetClock.millis());
        // the Basic skin item always puts it back on; it's stored the first time, if there's room
        boolean basicStored = skin != null && skin.getDamageSkinID() == 0 && getStoredDamageSkinBySkinID(0) != null;
        if (skin == null) {
            error = DamageSkinType.Res_Fail_Unknown;
        } else if (basicStored) {
            // already in storage: just put it on
        } else if (getStoredDamageSkinByItemID(itemID) != null) {
            error = DamageSkinType.Res_Fail_AlreadyExist;
        } else if (CharEncoder.savedDamageSkins(this).size() >= CharEncoder.damageSkinSlots(this)) {
            error = DamageSkinType.Res_Fail_SlotCount;
        }
        if (error != null) {
            UserLocal.sendDamageSkinResult(this, DamageSkinType.Req_Reg, error);
        } else {
            QuestManager qm = getQuestManager();
            Quest q = qm.getQuestById(QuestConstants.DAMAGE_SKIN);
            if (q == null) {
                q = QuestData.createQuestFromId(QuestConstants.DAMAGE_SKIN);
                qm.addQuest(q);
            }
            consumeItem(itemID, 1);
            DamageSkinSaveData dssd = skin;
            q.setQrValue(String.valueOf(dssd.getDamageSkinID()));
            saveDamageSkin(dssd); // the Basic skin (id 0) too
            setDamageSkin(dssd);
            clearUnitDamageSkin(); // or the unit skin keeps showing over the new one
            UserLocal.sendDamageSkinResult(this, DamageSkinType.Req_Reg, DamageSkinType.Res_Success);
            if (getField() != null) {
                getField().broadcastPacket(UserPacket.setDamageSkin(this));
            } else {
                write(UserPacket.setDamageSkin(this));
            }
            write(WvsContext.message(MessagePacket.questRecordMessage(q)));
        }
        return error == null;
    }

    /** A Damage Skin Slot Expansion Coupon: one more Damage Skin Storage slot for the account; false at the max. */
    public boolean expandDamageSkinSlots(int itemId) {
        Account acc = getAccount();
        if (acc == null || !hasItem(itemId)) {
            return false;
        }
        int slots = acc.getDamageSkinSlots();
        if (slots >= DamageSkinConstants.MAX_SLOTS) {
            write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(
                    String.format(DamageSkinConstants.SLOTS_AT_MAX, slots, DamageSkinConstants.MAX_SLOTS))));
            return false;
        }
        acc.setDamageSkinSlots(slots + 1);
        consumeItem(itemId, 1);
        write(UserLocal.damageSkinResult(DamageSkinResult.collection(this)));
        return true;
    }

    public void activateCustomEffect(String res, int fadeDuration) {
        var qm = getQuestManager();
        var quest = qm.getOrCreateQuestById(QuestConstants.SW_CUSTOM_EFFECT);
        if (quest.hasProperty("NoEffect") && quest.getProperty("NoEffect").equals("1")) {
            return;
        }

        getJobHandler().activateCustomEffect(res, fadeDuration);
    }

    public void deactivateCustomEffect() {
        getJobHandler().deactivateCustomEffect();
    }

    public Vessel getVessel() {
        if (vessel == null) {
            vessel = vesselDao.byChar(this);
        }
        return vessel;
    }

    public void setVessel(Vessel vessel) {
        this.vessel = vessel;
    }

    public void openVesselUI() {
        getVessel().openVesselUI(this);
    }

    public void openVoyageUI() {
        write(FieldPacket.openUI(UIType.SAILING));
    }

    /**
     * Invoked on the start of each new day (server Time)
     */
    public void onNewDay() {
        resetDailyQuestsIfNeeded();
        Server.getInstance().getDailiesManager().reset(this, true);
        chatMessage("Your dailies have been refreshed.");
        RewardPointWallet.sync(this);
        MapleTour.sync(this);
        MonsterPark.syncClientClearRecords(this);
        AccountArtifactService.onNewDay(this);
        ChallengerPass.onNewDay(this);
        BurningExpress.onNewDay(this);
        ShinePass.onNewDay(this);
        if (familiarCodexManager != null) {
            familiarCodexManager.onNewDay();
        }
    }

    /**
     * If user was not online when 'onServerNewDay' was invoked. Apply it upon login.
     */
    public void applyNewDayUponLogin() {
        resetDailyQuestsIfNeeded();
        Server.getInstance().getDailiesManager().reset(this, false);
    }

    private void resetDailyQuestsIfNeeded() {
        var quests = getQuestManager();
        synchronized (quests) {
            // Login and the midnight timer can both reach this character on the same day.
            String today = ResetClock.today().toString();
            if (!today.equals(quests.getHiddenRecord(DAILY_QUESTS_RESET_QR))) {
                Server.getInstance().getDailiesManager().resetQuests(this);
                quests.setHiddenRecord(DAILY_QUESTS_RESET_QR, today);
            }
        }
    }

    /** Server-only record: the day the region dailies were last cleared for this character. */
    public static final int DAILY_QUESTS_RESET_QR = 89999939;

    public Gun getGun() {
        return gun;
    }

    public void setGun(Gun gun) {
        this.gun = gun;
    }

    public Instance getReEnterableInstance(int enterFieldId) {
        var channel = getWorld().getChannelById(getChannel());

        var tuple = channel.getInstances().stream()
                .filter(t -> t.getLeft() == enterFieldId                    // Instance must have same enterFieldId
                        && t.getRight().canReEnter(this)                // Instance must contain CharId
                        && !t.getRight().isBeingDeleted                        // Instance must NOT be in the process of being deleted
                        && !t.getRight().getInstanceType().equals(FieldInstanceType.SOLO)) // Instance must not be a SOLO instance
                .findFirst()
                .orElse(null);
        if (tuple == null) {
            return null;
        }

        return tuple.getRight(); // instance
    }

    public void reEnterInstance(Instance instance) {
        setInstance(instance);
        instance.reEnter(this);
    }

    public void setTransferLifes(Set<Life> transferLifes) {
        this.transferLifes = transferLifes;
    }

    public Set<Life> getTransferLifes() {
        return transferLifes;
    }

    public DeathHold getDeathHold() {
        return deathHold;
    }

    public void addFirstEnterReward(FirstEnterReward firstEnterReward) {
        if (FirstEnterReward.isRemovedSource(firstEnterReward.getDescription())) {
            log.warn("Gift box: refused a gift from a removed source for " + getName() + ": "
                    + firstEnterReward.getDescription());
            return;
        }
        getFirstEnterRewards().add(firstEnterReward);
        firstEnterRewardDao.saveOrUpdate(getAccount(), getFirstEnterRewards());
    }

    /**
     * Puts this exact item in the gift box, its stats, stars and potential kept.
     * @return false when it could not be written: then there is no gift, and the caller still holds the item
     */
    public boolean addItemGift(Item item, String description) {
        var gifts = getFirstEnterRewards();
        var gift = new FirstEnterReward(getId(), item, description);
        try {
            firstEnterRewardDao.saveWithItem(getAccount(), gift);
        } catch (DatabaseException e) {
            log.error("Gift box: item {} ({} x{}) of character {} not stored", item.getId(), item.getItemId(),
                    item.getQuantity(), getId());
            return false;
        }
        gifts.add(gift);
        return true;
    }

    /**
     * The gift box's list, only while the box holds something (an empty list is not among the packets GMS sends at
     * login) and only on a client whose gift box packet has a known number.
     */
    public void checkFirstEnterReward() {
        if (getFirstEnterRewards() == null || getFirstEnterRewards().isEmpty()) {
            return;
        }
        OutPacket giftList = WvsContext.firstEnterReward(getFirstEnterRewards(), FirstEnterRewardPacketType.Load_Items, null);
        if (giftList.getHeader() != ServerConstants.UNVERIFIED_OP) {
            write(giftList);
        }
    }

    public void removeFirstEnterReward(FirstEnterReward firstEnterReward) {
        getFirstEnterRewards().remove(firstEnterReward);
        firstEnterRewardDao.delete(firstEnterReward);
    }

    //Used when chr doesn't have an instanced account yet.
    public Set<FirstEnterReward> getFirstEnterRewards(Account account) {
        if (firstEnterRewards == null) {
            firstEnterRewards = firstEnterRewardDao.getFirstEnterRewardsByAccount(this, account);
        }
        return firstEnterRewards;
    }

    public Set<FirstEnterReward> getFirstEnterRewards() {
        if (firstEnterRewards == null) {
            firstEnterRewards = firstEnterRewardDao.getFirstEnterRewardsByAccount(this, getAccount());
        }
        return firstEnterRewards;
    }

    public SurpriseMission getSurpriseMission() {
        return surpriseMission;
    }

    public void setSurpriseMission(SurpriseMission surpriseMission) {
        this.surpriseMission = surpriseMission;
    }

    public HyperStatsManager getHyperStatsManager() {
        if (hyperStatsManager == null) {
            hyperStatsManager = hyperStatsManagerDao.byChar(this);
        }
        return hyperStatsManager;
    }

    public void setHyperStatsManager(HyperStatsManager hyperStatsManager) {
        this.hyperStatsManager = hyperStatsManager;
    }

    public MiniRoom getMiniRoom() {
        return miniRoom;
    }

    public void setMiniRoom(MiniRoom miniRoom) {
        this.miniRoom = miniRoom;
    }

    public List<MiniGameRecord> getMiniGameRecords() {
        if (miniGameRecords == null) {
            miniGameRecords = miniGameRecordDao.byChar(this);
        }
        return miniGameRecords;
    }

    public void setMiniGameRecords(List<MiniGameRecord> miniGameRecords) {
        this.miniGameRecords = miniGameRecords;
    }

    public MiniGameRecord getMiniGameRecordByType(int typeVal) {
        var record = getMiniGameRecords().stream().filter(mgr -> mgr.getMiniRoomType() == typeVal).findFirst().orElse(null);
        if (record == null) {
            record = new MiniGameRecord();
            record.setMiniRoomType(typeVal);
            getMiniGameRecords().add(record);
        }
        return record;
    }
}
