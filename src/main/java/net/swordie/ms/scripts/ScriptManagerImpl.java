package net.swordie.ms.scripts;

import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.QuestSayData;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RewardChoice;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.instance.instancehelper.quanah.BattlesimInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import net.swordie.ms.client.character.BeginnerRewards;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.CharacterBossClears;
import net.swordie.ms.client.character.ContentsGuideRewards;
import net.swordie.ms.client.character.TutorialModule;
import net.swordie.ms.client.character.HeroicGiftClaims;
import net.swordie.ms.client.character.HyperBlink;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.events.IgnitiaEffects;
import net.swordie.ms.client.character.events.ItemBurningEquipment;
import net.swordie.ms.client.character.events.ItemBurningProgress;
import net.swordie.ms.client.character.events.ItemBurningWindow;
import net.swordie.ms.client.character.events.TeraBlinkRun;
import net.swordie.ms.client.character.JobAdvanceGearModule;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.character.AutoAbilityModule;
import net.swordie.ms.client.character.JobMedalModule;
import net.swordie.ms.client.character.StorySkipModule;
import net.swordie.ms.client.character.PowerCrystalSales;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.client.character.MenuModule;
import net.swordie.ms.constants.FieldConstants;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.AccountBossCooldown;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.alliance.Alliance;
import net.swordie.ms.client.character.BossUiEntry;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.ArcaneRiverSkipModule;
import net.swordie.ms.client.character.QuanahStorySkip;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.HeroicPetLife;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.handlers.item.ItemHandlerModule;
import net.swordie.ms.handlers.life.ShopModule;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.MonsterPark;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.commerce.voyage.Voyage;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.QuietQuests;
import net.swordie.ms.client.character.scene.Scene;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatBase;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.client.character.skills.vmatrix.NodestoneModule;
import net.swordie.ms.client.character.union.AccountArtifactService;
import net.swordie.ms.client.character.union.ChampionTrials;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.client.character.union.UnionRaid;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.GuildMember;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.client.guild.result.GuildType;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.client.party.PartyResult;
import net.swordie.ms.client.trunk.TrunkDlg;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.LucidFieldPacket;
import net.swordie.ms.connection.packet.field.PapulatusFieldPacket;
import net.swordie.ms.connection.packet.field.ScenePacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.DeathType;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Reactor;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.boss.papulatus.PapulatusFieldObject;
import net.swordie.ms.life.mob.boss.papulatus.PapulatusLaserInfo;
import net.swordie.ms.life.mob.boss.papulatus.PapulatusSealTime;
import net.swordie.ms.life.mob.boss.papulatus.PapulatusTweezerInfo;
import net.swordie.ms.life.mob.boss.will.WillModule;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.life.npc.NpcMessageType;
import net.swordie.ms.life.npc.NpcScriptInfo;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.PerfLog;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.*;
import net.swordie.ms.world.field.bosses.gollux.FallingCatcher;
import net.swordie.ms.world.field.bosses.gollux.GolluxMiniMapFieldClearType;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.fieldeffect.GreyFieldType;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.obstacleatom.ObstacleAtomFactory;
import net.swordie.ms.world.field.obstacleatom.ObstacleAtomInfo;
import net.swordie.ms.world.field.obstacleatom.ObstacleInRowInfo;
import net.swordie.ms.world.field.obstacleatom.ObstacleRadianInfo;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.orm.dao.AllianceDao;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.python.core.Py;
import org.python.core.PyDictionary;
import org.python.core.PyException;
import org.python.core.PySyntaxError;
import org.python.core.PyTraceback;
import org.python.core.PyTuple;
import org.python.core.PyType;

import javax.script.*;
import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.character.skills.vmatrix.V271Matrix;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.PapulatusTimeLock;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.RideVehicle;
import static net.swordie.ms.enums.ChatType.*;
import static net.swordie.ms.life.npc.NpcMessageType.*;
import net.swordie.ms.client.character.home.Home;

/**
 * Created on 2/19/2018.
 *
 * @see ScriptManager
 */
public class ScriptManagerImpl implements ScriptManager {
    /** Every scripted mailbox entry uses the same account/world transaction. */
    public HeroicGiftClaims.ClaimResult acquireHeroicGift() {
        return HeroicGiftClaims.acquire(getChr());
    }

    public BeginnerRewards.Result claimBeginnerReward(int questId) {
        return BeginnerRewards.claim(getChr(), questId);
    }
    public RewardPointWallet.Result claimRewardPoints(int questId) {
        return RewardPointWallet.claimQuest(getChr(), questId);
    }
    public HeroicPetLife.Result reviveHeroicPet(long petId) {
        return HeroicPetLife.revive(getChr(), petId, getParentIDByScriptType(ScriptType.Item));
    }

    /** The pets the water of life running this item script can revive. */
    public List<PetItem> heroicWaterPets() {
        return HeroicPetLife.candidates(getChr(), getParentIDByScriptType(ScriptType.Item));
    }

    public int heroicWaterDays() {
        return HeroicPetLife.waterDays(getParentIDByScriptType(ScriptType.Item));
    }
    private static final int NO_SPEAKER_TEMPLATE = 0;
    private static final int HENESYS_HAIR_COLOR_COUPON_REG = 5151000;
    private static final int HALF_AND_HALF_COLORBLEND_HAIR_DYE_COUPON = 5151040;
    private static final int HALF_AND_HALF_COLORBLEND_HAIR_DYE_COUPON_2 = 5151042;
    private static final int ONE_TIME_EYE_COLOR = 5152100;
    private static final int HENESYS_SKIN_COUPON = 5153000;
    private static final int BLACK_HEAVEN_CORE_MOB = 8950000;
    private static final int BLACK_HEAVEN_CORE_MOB_2 = 8950100;
    private static final int GOLDEN_WYVERN_MOB = 9833111;
    private static final int MU_LUNG_DOJO_ATRIUM_FIELD = 925070000;
    /** Picks the Demon's 3rd and 4th job quests: Demon Slayer's 23214, 23215 or Demon Avenger's 23218, 23219. */
    private static final int DEMON_PATH_RECORD = 23206;
    private static final String DEMON_SLAYER_PATH = "1", DEMON_AVENGER_PATH = "2";

    private static final AllianceDao allianceDao = (AllianceDao) SworDaoFactory.getByClass(Alliance.class);
    private static final CharDao charDao = (CharDao) SworDaoFactory.getByClass(Char.class);

    public static final String SCRIPT_ENGINE_NAME = "python";
    public static final String QUEST_COMPLETE_SCRIPT_END_TAG = "e";
    public static final String QUEST_START_SCRIPT_END_TAG = "s";
    public static final String QUEST_RESIGN_SCRIPT_END_TAG = "x";

    private static final ThreadFactory namedThreadFactory = new ThreadFactoryBuilder().setNameFormat("script-%d").build();
    private static final ExecutorService SCRIPT_EXECUTOR_SERVICE = Executors.newCachedThreadPool(namedThreadFactory);
    private static final Pattern listPattern = Pattern.compile("(.)*#[lL][0-9]+#(.)*");
    private static final String SCRIPT_ENGINE_EXTENSION = ".py";
    private static final String DEFAULT_SCRIPT = "undefined";
    public static final String INTENDED_NPE_MSG = "Intended NPE by forceful script stop.";
    private static final String SCRIPT_INFO_GONE = "its script info was stopped while it waited";
    private static final String CHARACTER_GONE = "its character left the map";
    private static final int MAPLE_ADMINISTRATOR = 2007;
    // shared by every script thread; a null value marks a script file that doesn't exist
    private static final Map<String, CompiledScript> scriptCache = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Boolean> scriptFileExists = new ConcurrentHashMap<>();
    public static final Logger log = LogManager.getRootLogger();
    private static final Lock fileReadLock = new ReentrantLock();

    private static final ScriptEngine scriptEngine = new ScriptEngineManager().getEngineByName(SCRIPT_ENGINE_NAME);
    private static final Random random = new Random();

    /**
     * Starts the script engine and its compiler at server start, so the first NPC, portal or quest script after a
     * restart doesn't make that player wait seconds for it.
     */
    public static void warmUp() {
        try {
            long start = System.currentTimeMillis();
            ((Compilable) scriptEngine).compile("warm_up = 1 + 1").eval(scriptEngine.createBindings());
            log.info(String.format("Started the %s script engine in %dms.", SCRIPT_ENGINE_NAME,
                    System.currentTimeMillis() - start));
        } catch (Exception e) {
            log.warn("Could not start the script engine ahead of time", e);
        }
        warmUpScripts();
    }

    /**
     * Compiles the hot scripts of resources/data/prewarm-scripts.tsv into the script cache and runs their import lines,
     * so their first run doesn't wait for the compile and for the engine to read every class they import.
     */
    static void warmUpScripts() {
        long start = System.currentTimeMillis();
        int done = 0;
        for (DataTable.Row r : DataTable.read("prewarm-scripts").rows()) {
            String dir = String.format("%s/%s/%s%s", ServerConstants.SCRIPT_DIR, r.str("dir"), r.str("name"),
                    SCRIPT_ENGINE_EXTENSION);
            try {
                String text = Util.readFile(dir, Charset.defaultCharset());
                if (!scriptCache.containsKey(dir)) {
                    scriptCache.put(dir, ((Compilable) scriptEngine).compile(text));
                }
                StringBuilder imports = new StringBuilder();
                for (String line : text.split("\\R")) {
                    if (line.startsWith("from ") || line.startsWith("import ")) {
                        imports.append(line).append('\n');
                    }
                }
                ((Compilable) scriptEngine).compile(imports.toString()).eval(scriptEngine.createBindings());
                done++;
            } catch (Exception e) {
                log.warn("Could not warm up the script " + dir + ": " + e.getMessage());
            }
        }
        log.info(String.format("Compiled %d hot scripts ahead of time in %dms.", done, System.currentTimeMillis() - start));
    }

    private static final String[] fieldEventMethodNames = new String[]{
            "createObstacleAtom",
            "createObstacleAtomToFoothold",
            "giveUnityTrainingExp",
    };

    private static boolean isFieldEventMethodName(String methodName) {
        return Arrays.asList(fieldEventMethodNames).contains(methodName);
    }

    private final Char chr;
    private final Field field;
    private final boolean isField;
    private final NpcScriptInfo npcScriptInfo;
    private final Map<ScriptType, ScriptInfo> scripts;
    private final FieldTransferInfo fieldTransferInfo;

    private int returnField = 0;
    private ScriptType lastActiveScriptType;
    // scripts add events from their own threads while a map change iterates them
    private Map<ScheduledFuture, Boolean> events = new java.util.concurrent.ConcurrentHashMap<>();
    private ScriptMemory memory = new ScriptMemory();
    /** Properties the next instance this script warps into starts with (see {@link #setNextInstanceProperty}). */
    private final Map<String, Object> nextInstanceProperties = new HashMap<>();
    private int nextInstanceDeathCount;
    /** A boss entry set its cooldown before the warp: the next instance this script warps into is a boss run. */
    private boolean nextInstanceBossRun;
    private BossCooldown.Limit nextInstanceBossLimit;
    private boolean curNodeEventEnd;

    private ScriptManagerImpl(Char chr, Field field) {
        this.chr = chr;
        this.field = field;
        this.npcScriptInfo = new NpcScriptInfo();
        this.scripts = new ConcurrentHashMap<>(); // scripts start and finish on other threads
        this.isField = chr == null;
        this.lastActiveScriptType = ScriptType.None;
        this.fieldTransferInfo = new FieldTransferInfo();
        fieldTransferInfo.setField(isField);
    }

    public ScriptManagerImpl(Char chr) {
        this(chr, null);
    }

    public ScriptManagerImpl(Field field) {
        this(null, field);
    }

    private Bindings getBindingsByType(ScriptType scriptType) {
        ScriptInfo si = getScriptInfoByType(scriptType);
        return si == null ? null : si.getBindings();
    }

    public ScriptInfo getScriptInfoByType(ScriptType scriptType) {
        return scripts.getOrDefault(scriptType, null);
    }

    @Override
    public Char getChr() {
        if (chr != null) {
            return chr;
        }
        // a map's own scripts act for its first character; the list can empty between a size check and a get
        return getField().getChars().stream().findFirst().orElse(null);
    }

    public String getScriptNameByType(ScriptType scriptType) {
        return getScriptInfoByType(scriptType).getScriptName();
    }

    public Invocable getInvocableByType(ScriptType scriptType) {
        return getScriptInfoByType(scriptType).getInvocable();
    }

    public int getParentIDByScriptType(ScriptType scriptType) {
        ScriptInfo si = getScriptInfoByType(scriptType);
        return si != null ? si.getParentID() : MAPLE_ADMINISTRATOR;
    }

    public int getObjectIDByScriptType(ScriptType scriptType) {
        ScriptInfo si = getScriptInfoByType(scriptType);
        return si != null ? si.getObjectID() : 0;
    }

    public void startScript(int parentID, ScriptType scriptType) {
        startScript(parentID, 0, scriptType);
    }

    public void startScript(int parentID, String scriptName, ScriptType scriptType) {
        startScript(parentID, 0, scriptName, scriptType, null);
    }

    public void startScript(int parentID, String scriptName, ScriptType scriptType, Map<String, Object> customBindings) {
        startScript(parentID, 0, scriptName, scriptType, customBindings);
    }

    public void startScript(int parentID, int objID, ScriptType scriptType) {
        startScript(parentID, objID, parentID + ".py", scriptType, null);
    }

    public void startScript(int parentId, int objId, String scriptName, ScriptType scriptType) {
        startScript(parentId, objId, scriptName, scriptType, null);
    }

    public void startScript(int parentID, int objID, String scriptName, ScriptType scriptType, String key, Object value) {
        Map<String, Object> props = new HashMap<>();
        props.put(key, value);
        startScript(parentID, objID, scriptName, scriptType, props);
    }

    /** Starts the script on the script threads; false if it was refused or its reactor is gone. */
    public boolean startScript(int parentID, int objID, String scriptName, ScriptType scriptType, Map<String, Object> customBindings) {
        return startScript(new ScriptStart(parentID, false), objID, scriptName, scriptType, customBindings);
    }

    /** Runs a runOnPickup item's script: the item is used as it is picked up and never enters the inventory. */
    public boolean startPickupScript(int itemID, String scriptName) {
        return startScript(new ScriptStart(itemID, true), 0, scriptName, ScriptType.Item, null);
    }

    private synchronized boolean startScript(ScriptStart start, int objID, String scriptName, ScriptType scriptType,
                                             Map<String, Object> customBindings) {
        int parentID = start.parentID();
        if (refusesStart(parentID, scriptName, scriptType)) {
            return false;
        }
        // one lookup for the check and the binding: another player's hit can remove the reactor in between
        Life hitReactor = scriptType == ScriptType.Reactor ? getField().getLifeByObjectID(objID) : null;
        if (scriptType == ScriptType.Reactor && !(hitReactor instanceof Reactor)) {
            // the reactor was removed (another hit finished it) before this hit's script started
            log.debug(String.format("Skipped reactor script %s: reactor %d is gone", scriptName, objID));
            return false;
        }
        setLastActiveScriptType(scriptType);

        if (!isField()) {
            getChr().debugMessage(String.format("Starting script %s, scriptType %s.", scriptName, scriptType));
            log.debug(String.format("Starting script %s, scriptType %s.", scriptName, scriptType));
        }

        resetParam();
        Bindings bindings = startBindings(parentID, objID, scriptName, scriptType, customBindings, hitReactor);
        ScriptInfo scriptInfo = new ScriptInfo(scriptType, bindings, parentID, scriptName);
        scriptInfo.setActive(true);
        setStartSpeaker(parentID, scriptType);
        scriptInfo.setObjectID(objID);
        getScripts().put(scriptType, scriptInfo);
        SCRIPT_EXECUTOR_SERVICE.execute(() -> startScript(scriptName, scriptType, start, bindings)); // makes the script execute async
        return true;
    }

    /** An NPC script speaks as its NPC; a portal script as no NPC (GMS sends template 0) until the script names one. */
    void setStartSpeaker(int parentID, ScriptType scriptType) {
        if (scriptType == ScriptType.Npc) {
            getNpcScriptInfo().setTemplateID(parentID);
        } else if (scriptType == ScriptType.Portal) {
            getNpcScriptInfo().setTemplateID(NO_SPEAKER_TEMPLATE);
        }
    }

    /**
     * Whether this start is refused: no script type, a quest under another script, a portal or reactor under a
     * dialog, or a script of the same type still running (field scripts run side by side).
     */
    boolean refusesStart(int parentID, String scriptName, ScriptType scriptType) {
        if (scriptType == ScriptType.None || (scriptType == ScriptType.Quest && !isQuestScriptAllowed())) {
            ScriptInfo active = getScriptInfoByType(getLastActiveScriptType());
            log.debug(String.format("Did not allow script %s to go through (type %s)  |  Active Script Type: %s (%s)", scriptName,
                    scriptType, getLastActiveScriptType(), active == null ? "-" : active.getScriptName()));
            return true;
        }
        // no portal or reactor script while a dialog is open (an NPC or quest chat, or a field scene waiting for an
        // answer): its stop() would reset the shared dialog state and the open chat would never get the player's answer.
        // The official client can't use portals while talking either.
        Char runner = scriptType == ScriptType.Portal || scriptType == ScriptType.Reactor ? getChr() : null;
        if (runner != null && runner.isSkipPromptProtected() && isActive(ScriptType.Npc)
                && !isActive(ScriptType.Quest)) {
            // Spiegelmann's skip offer opens by itself and must never hold the player: a portal or reactor closes it
            ArcaneRiverSkipModule.endPrompt(runner);
            dispose();
        }
        if (runner != null && (isWaitingForAnswer() || isActive(ScriptType.Npc) || isActive(ScriptType.Quest))) {
            log.debug(String.format("Did not start %s script %s: a dialog is open (%s)", scriptType, scriptName,
                    getLastActiveScriptType()));
            runner.dispose();
            return true;
        }
        var activeScriptType = getScriptInfoByType(scriptType);

        if (isActive(scriptType) && (scriptType != ScriptType.Field && scriptType != ScriptType.FirstEnterField)) { // because Field Scripts don't get disposed.
            if (activeScriptType != null && parentID != Shade.LIVER) { // Liver to prevent chat spam
                getChr().chatMessage(String.format("Already running a script of the same type (%s, id %d)! " +
                                "Type @stuck if this is not intended.",
                        scriptType.getDir(),
                        activeScriptType.getParentID()));
                log.debug(String.format("Could not run script %s because one of the same type is already running (%s, type %s)",
                        scriptName,
                        activeScriptType.getScriptName(),
                        scriptType));
            } else if (activeScriptType == null) {
                getChr().chatMessage(String.format("Already running a script of the same type (%s)! Type @stuck if this" +
                                " is not intended.",
                        scriptType.getDir()));
                log.debug(String.format("Could not run script %s because one of the same type is already running (type %s)",
                        scriptName,
                        scriptType));
            }
            return true;
        }
        return false;
    }

    Bindings startBindings(int parentID, int objID, String scriptName, ScriptType scriptType,
                           Map<String, Object> customBindings, Life hitReactor) {
        // field scripts run side by side (several mobs dying at once start the same script on pool threads), so
        // each run gets its own globals; a shared set let one run overwrite another's variables mid-script
        boolean ownGlobals = scriptType == ScriptType.Field || scriptType == ScriptType.FirstEnterField;
        Bindings bindings = ownGlobals ? null : getBindingsByType(scriptType);
        if (bindings == null) {
            bindings = scriptEngine.createBindings();
            bindings.put("sm", this);
            bindings.put("chr", getChr());
        }
        bindings.put("field", getChr() == null ? field : getField());
        bindings.put("parentID", parentID);
        bindings.put("scriptType", scriptType);
        bindings.put("objectID", objID);

        if (customBindings != null) {
            bindings.putAll(customBindings);
        }

        if (scriptType == ScriptType.Reactor) {
            bindings.put("reactor", hitReactor);
        }

        if (scriptType == ScriptType.Quest) {
            // QuestHandler passes these as custom bindings; otherwise guess from the script name's last letter
            if (customBindings == null || !customBindings.containsKey("startQuest")) {
                bindings.put("startQuest",
                        scriptName.charAt(scriptName.length() - 1) == QUEST_START_SCRIPT_END_TAG.charAt(0)); // biggest hack eu
            }
            if (customBindings == null || !customBindings.containsKey("resignQuest")) {
                bindings.put("resignQuest",
                        scriptName.charAt(scriptName.length() - 1) == QUEST_RESIGN_SCRIPT_END_TAG.charAt(0));
            }
        }

        return bindings;
    }

    private boolean isQuestScriptAllowed() {
        return getLastActiveScriptType() == ScriptType.None;
    }

    public void notifyMobDeath(Mob mob) {
        for (ScriptType type : new ScriptType[]{ScriptType.FirstEnterField, ScriptType.Field, ScriptType.Quest}) {
            if (isActive(type)) {
                ScriptInfo si = getScriptInfoByType(type);
                if (si != null) {
                    si.addResponseMob(mob);
                }
            }
        }
    }

    public Mob waitForMobDeath() {
        for (ScriptType type : new ScriptType[]{ScriptType.FirstEnterField, ScriptType.Field, ScriptType.Quest}) {
            if (isActive(type)) {
                ScriptInfo si = getScriptInfoByType(type);
                Mob mob = si == null ? null : si.awaitResponseMob(30 * 60 * 1000L);
                if (mob == null) {
                    throw new NullPointerException(INTENDED_NPE_MSG);
                }
                return mob;
            }
        }
        throw new NullPointerException(INTENDED_NPE_MSG);
    }

    public Mob waitForMobDeath(int... possibleMobs) {
        while (true) {
            Mob mob = waitForMobDeath();
            for (int mobID : possibleMobs) {
                if (mob.getTemplateId() == mobID) {
                    return mob;
                }
            }
        }
    }

    /** Whether this character runs a script of that name (tespia, heroic or normal folder), without logging a missing one. */
    public boolean hasScript(String name, ScriptType scriptType) {
        return existingScriptDir(name, scriptType) != null;
    }

    private static String scriptPath(String root, String name, ScriptType scriptType) {
        return String.format("%s/%s/%s%s", root, scriptType.getDir().toLowerCase(), name, SCRIPT_ENGINE_EXTENSION);
    }

    private static boolean scriptFileExists(String dir) {
        return scriptCache.containsKey(dir) ? scriptCache.get(dir) != null : new File(dir).exists();
    }

    /** The script's file in the first folder that has it: tespia (on a tespia server), heroic (heroic worlds), normal. */
    private String existingScriptDir(String name, ScriptType scriptType) {
        if (ServerConstants.IS_TESPIA) {
            String dir = scriptPath(ServerConstants.SCRIPT_DIR_TESPIA, name, scriptType);
            if (scriptFileExists(dir)) {
                return dir;
            }
        }
        if (RewardPointWallet.heroic(getChr())) {
            String heroicDir = scriptPath(ServerConstants.SCRIPT_DIR_HEROIC, name, scriptType);
            if (scriptFileExists(heroicDir)) {
                return heroicDir;
            }
        }
        String dir = scriptPath(ServerConstants.SCRIPT_DIR, name, scriptType);
        return scriptFileExists(dir) ? dir : null;
    }

    private String getScriptDir(String name, ScriptType scriptType) {
        String found = existingScriptDir(name, scriptType);
        if (found != null) {
            return found;
        }
        // v265 data renamed boss first-enter scripts to <name>pre; without a <name>pre script, run <name>
        if ((scriptType == ScriptType.Field || scriptType == ScriptType.FirstEnterField)
                && name.length() > 3 && name.endsWith("pre")) {
            return getScriptDir(name.substring(0, name.length() - 3), scriptType);
        }

        // If script doesn't exist in normal scripts directory either. return the default script
        if (scriptType == ScriptType.Item && name.matches("cash_[0-9]+") && RewardPointWallet.heroic(getChr())
                && HeroicPetLife.isWater(Integer.parseInt(name.substring(5)))) {
            return ServerConstants.SCRIPT_DIR+"/item/heroic_water_of_life.py";
        }
        // Heroic RP end scripts share one claim adapter. Interactive retains its original undefined fallback.
        if (scriptType == ScriptType.Quest && name.matches("q[0-9]+e")) {
            try {
                int quest = Integer.parseInt(name.substring(1, name.length() - 1));
                if (RewardPointWallet.handles(getChr(), quest)) {
                    return ServerConstants.SCRIPT_DIR + "/quest/heroic_reward_points.py";
                }
            } catch (NumberFormatException ignored) { }
        }
        log.debug(String.format("[Error] Could not find script %s/%s", scriptType.getDir().toLowerCase(), name));
        Char runner = getChr();
        ServerHooks.onScriptMissing(runner, scriptType, name);
        if (runner != null) {
            runner.debugMessage(String.format("[Script] Could not find script %s/%s", scriptType.getDir().toLowerCase(), name));
        }
        scriptCache.put(scriptPath(ServerConstants.SCRIPT_DIR, name, scriptType), null);
        return scriptPath(ServerConstants.SCRIPT_DIR, DEFAULT_SCRIPT, scriptType);
    }

    // the script type whose code runs on this thread (scripts run on pooled threads, one script at a time per thread)
    private static final ThreadLocal<ScriptType> RUNNING_SCRIPT_TYPE = new ThreadLocal<>();
    // the run of the script whose code runs on this thread
    private static final ThreadLocal<ScriptInfo> RUNNING_SCRIPT_INFO = new ThreadLocal<>();
    // how the script running on this thread was started; a stop or dispose resets its ScriptInfo
    private static final ThreadLocal<ScriptStart> RUNNING_SCRIPT_START = new ThreadLocal<>();

    /** The file of the script whose code runs on this thread (e.g. "q59020s.py"), or null outside a script. */
    public static String runningScriptFile() {
        ScriptInfo si = RUNNING_SCRIPT_INFO.get();
        if (si == null) {
            return null;
        }
        String dir = si.getFileDir();
        return dir == null ? si.getScriptName() : new File(dir).getName();
    }

    /** A script's parent id, and whether it is a runOnPickup item's script (no item in the inventory). */
    private record ScriptStart(int parentID, boolean pickedUp) {
    }
    // the effects of the script step running on this thread, not sent yet
    private static final ThreadLocal<List<Tuple<Char, OutPacket>>> STEP_EFFECTS = new ThreadLocal<>();

    /**
     * Sends a script step's own effect (items gained or lost, quest complete) as GMS does: last, once the step waits
     * for the client (after its dialog line) or the script ends; outside a script and in item scripts at once.
     */
    public static void writeStepEffect(Char chr, OutPacket packet) {
        writeStepEffect(chr, packet, RUNNING_SCRIPT_TYPE.get() == ScriptType.Item);
    }

    private static void writeStepEffect(Char chr, OutPacket packet, boolean atOnce) {
        List<Tuple<Char, OutPacket>> pending = STEP_EFFECTS.get();
        if (pending == null || atOnce) {
            chr.write(packet);
        } else {
            pending.add(new Tuple<>(chr, packet));
        }
    }

    private static void flushStepEffects() {
        List<Tuple<Char, OutPacket>> pending = STEP_EFFECTS.get();
        if (pending == null || pending.isEmpty()) {
            return;
        }
        List<Tuple<Char, OutPacket>> due = new ArrayList<>(pending);
        pending.clear();
        due.forEach(effect -> effect.getLeft().write(effect.getRight()));
    }

    private void startScript(String name, ScriptType scriptType, ScriptStart start, Bindings bindings) {
        ScriptType outerType = RUNNING_SCRIPT_TYPE.get();
        ScriptInfo outerInfo = RUNNING_SCRIPT_INFO.get();
        ScriptStart outerStart = RUNNING_SCRIPT_START.get();
        List<Tuple<Char, OutPacket>> outerEffects = STEP_EFFECTS.get();
        RUNNING_SCRIPT_TYPE.set(scriptType);
        RUNNING_SCRIPT_START.set(start);
        STEP_EFFECTS.set(new ArrayList<>());
        try {
            runScript(name, scriptType, bindings);
        } finally {
            try {
                flushStepEffects();
            } finally {
                Char runner = scriptType == ScriptType.Portal ? getChr() : null;
                if (runner != null) {
                    runner.unlockPortalArea();
                }
                RUNNING_SCRIPT_TYPE.set(outerType);
                RUNNING_SCRIPT_INFO.set(outerInfo);
                RUNNING_SCRIPT_START.set(outerStart);
                STEP_EFFECTS.set(outerEffects);
            }
        }
    }

    private void runScript(String name, ScriptType scriptType, Bindings bindings) {
        String dir = getScriptDir(name, scriptType); // Grab directory. if tespia, first look in tespia folder. otherwise normal folder. otherwise default script
        ScriptInfo si = getScriptInfoByType(scriptType);
        if (si == null) {
            return;
        }
        sayLines = 0;

        si.setFileDir(dir);
        RUNNING_SCRIPT_INFO.set(si);
        ScriptEngine se = scriptEngine;
        Object[] hookTokens = null;
        String end = "returned";
        boolean compiling = false;
        try {
            // counted as running before it stops counting as queued (a set invocable), so it never looks finished
            hookTokens = ServerHooks.onScriptStart(getChr());
            si.setInvocable((Invocable) se);
            String script = scriptCache.containsKey(dir) ? "" : readScript(dir);
            var cs = scriptCache.getOrDefault(dir, null);
            if (cs == null) {
                compiling = true;
                long compileStart = PerfLog.start();
                cs = ((Compilable) se).compile(script);
                PerfLog.end("script", "compile", compileStart);
                scriptCache.put(dir, cs);
                compiling = false;
            }
            evalTimed(cs, bindings, name, scriptType);
        } catch (ScriptException e) {
            end = scriptFailed(e, name, scriptType, compiling);
        } finally {
            Char runner = getChr();
            log.debug(String.format("Script %s (%s) ended for %s: %s", name, scriptType,
                    runner == null ? "-" : runner.getName(), end));
            afterScript(si, name, scriptType, hookTokens);
        }
    }

    private String readScript(String dir) {
        try {
            fileReadLock.lock();
            return Util.readFile(dir, Charset.defaultCharset());
        } catch (IOException e) {
            log.error("ScriptManagerImpl.runScript", e);
            lockInGameUI(false); // so players don't get stuck if a script fails
            return "";
        } finally {
            fileReadLock.unlock();
        }
    }

    /** Runs the script; with PerfLog on, records the thread's CPU time (scripts wait on dialogs and sleep in scenes). */
    private static void evalTimed(CompiledScript cs, Bindings bindings, String name, ScriptType scriptType)
            throws ScriptException {
        boolean timed = PerfLog.start() != 0;
        var threads = ManagementFactory.getThreadMXBean();
        long cpuStart = timed ? threads.getCurrentThreadCpuTime() : 0;
        cs.eval(bindings);
        if (timed) {
            // end() records now minus start, so a start of (now - cpu) records the CPU time
            long cpu = threads.getCurrentThreadCpuTime() - cpuStart;
            PerfLog.end("script", scriptType.name() + " " + name, System.nanoTime() - cpu);
        }
    }

    /** A script that threw: a dispose or a timed-out wait stops it on purpose, anything else is an error. */
    private String scriptFailed(ScriptException e, String name, ScriptType scriptType, boolean compiling) {
        boolean stopped = e.getMessage() != null && e.getMessage().contains(INTENDED_NPE_MSG);
        boolean failed = e.getMessage() != null && !stopped;
        if (failed) {
            ServerHooks.onScriptError(getChr(), name, scriptType, e.getMessage());
        }
        if (uiLocked) {
            // the script stopped (escape pressed, or an error) while it had the UI locked: unlock it, the rest
            // of the scene won't run
            lockInGameUI(false);
        }
        String failure = failed ? failureLine(e, name, compiling) : null;
        if (failed) {
            log.error(failure);
            log.error("ScriptManagerImpl.runScript", e);
        }
        if (failed && Server.DEBUG) {
            Char runner = getChr();
            if (runner != null) {
                runner.debugMessage(failure);
                runner.debugMessage(e.getMessage());
            }
            lockInGameUI(false); // so players don't get stuck if a script fails
        }
        if (stopped && e.getMessage().contains(SCRIPT_INFO_GONE)) {
            return "stopped (" + SCRIPT_INFO_GONE + ")";
        }
        if (stopped && e.getMessage().contains(CHARACTER_GONE)) {
            return "stopped (" + CHARACTER_GONE + ")";
        }
        return stopped ? "stopped (dispose, end of chat or a wait timed out)" : "error";
    }

    /** The log line of a failed script: a parse error or a failed compile step, or the error it raised while running. */
    static String failureLine(ScriptException e, String name, boolean compiling) {
        if (compiling || isSyntaxError(e)) {
            return String.format("Unable to compile script %s!", name);
        }
        return String.format("Script %s failed: %s", name, runtimeError(e));
    }

    private static boolean isSyntaxError(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
            if (t instanceof PySyntaxError || (t instanceof PyException pe && pe.match(Py.SyntaxError))) {
                return true;
            }
        }
        return false;
    }

    /** The Python exception type and message, and the innermost script line and function Jython reports. */
    private static String runtimeError(ScriptException e) {
        if (!(e.getCause() instanceof PyException pe) || pe.type == null) {
            return e.getMessage();
        }
        String error;
        if (pe.value != null && pe.value.__tojava__(Throwable.class) instanceof Throwable java) {
            error = java.toString();
        } else {
            String type = pe.type instanceof PyType t ? t.getName() : String.valueOf(pe.type);
            String value = pe.value == null || pe.value == Py.None ? "" : pe.value.__str__().toString();
            error = value.isEmpty() ? type : type + ": " + value;
        }
        PyTraceback tb = pe.traceback;
        while (tb != null && tb.tb_next instanceof PyTraceback next) {
            tb = next;
        }
        if (tb == null) {
            return e.getLineNumber() > 0 ? String.format("%s (line %d)", error, e.getLineNumber()) : error;
        }
        String in = tb.tb_frame != null && tb.tb_frame.f_code != null ? tb.tb_frame.f_code.co_name : null;
        return in == null || in.equals("<module>") ? String.format("%s (line %d)", error, tb.tb_lineno)
                : String.format("%s (line %d, in %s)", error, tb.tb_lineno, in);
    }

    /** After every run: its effects, the hooks, the script stopped if it is still the active one, the queued warp. */
    private void afterScript(ScriptInfo si, String name, ScriptType scriptType, Object[] hookTokens) {
        flushStepEffects(); // before the script's warp
        ServerHooks.onScriptEnd(hookTokens);
        ScriptAdvancement adv = lastAdvancement;
        if (adv != null && adv.thread == Thread.currentThread()) {
            // the script that advanced the job is over: a later script on this (pooled) thread may give SP again
            lastAdvancement = null;
        }
        if (si.isActive() && name.equals(si.getScriptName()) &&
                ((scriptType != ScriptType.Field && scriptType != ScriptType.FirstEnterField)
                        || inScriptsField(si))) {
            // gracefully stop script if it's still active with the same script info (scriptName, or scriptName +
            // current chr fieldID == fieldscript's fieldID if scriptType == Field).
            // This makes it so field scripts won't cancel new field scripts when having a warp() in them.
            stop(scriptType);
        }
        FieldTransferInfo fti = getFieldTransferInfo();
        if (!fti.isInit()) {
            if (fti.isField()) {
                fti.warp(field);
            } else {
                fti.warp(getChr());
            }
        }
    }

    /** A map's own manager stays in its map, even once everyone left; a character's, in the map it is in now. */
    private boolean inScriptsField(ScriptInfo si) {
        return (isField ? field.getId() : chr.getFieldID()) == si.getParentID();
    }

    public void stop(ScriptType scriptType) {
        stop(scriptType, true);
    }

    private void stop(ScriptType scriptType, boolean unlock) {
        setSpeakerID(0);
        // the dialog state belongs to the last started script: a portal script ending after its warp started a
        // field scene must leave that scene's state alone
        boolean ownsDialog = getLastActiveScriptType() == scriptType || !isActive(getLastActiveScriptType());
        if (getLastActiveScriptType() == scriptType) {
            setLastActiveScriptType(ScriptType.None);
        }
        ScriptInfo si = getScriptInfoByType(scriptType);
        if (si != null) {
            si.reset();
        }
        if (ownsDialog) {
            getNpcScriptInfo().reset();
            getMemory().clear();
        }
        getScripts().remove(scriptType);
        Char runner = unlock ? getChr() : null;
        if (runner != null) {
            runner.dispose();
        }
    }

    public void handleAction(NpcMessageType lastType, byte response, int answer) {
        handleAction(getLastActiveScriptType(), lastType, response, answer, null);
    }

    public void handleAction(NpcMessageType lastType, byte response, String text) {
        handleAction(getLastActiveScriptType(), lastType, response, 0, text);
    }

    public void handleAction(ScriptType scriptType, NpcMessageType lastType, byte response, int answer, String text) {
        switch (response) {
            case -1:
            case 5:
                stop(scriptType);
                break;
            default:
                ScriptMemory sm = getMemory();
                if (lastType.isPrevPossible() && response == 0) {
                    // back button pressed. Only while the script still waits on a dialog: an answer that arrives after
                    // it moved on (a scene that already closed its dialogs, e.g. the Stone Colossus Heart)
                    // made the old page come back outside the scene and crashed the client (error 553648131).
                    ScriptInfo waitingScript = getScriptInfoByType(scriptType);
                    if (waitingScript == null || !waitingScript.isWaiting()) {
                        log.debug("[Script] back answer with no dialog waiting: ignored");
                        break;
                    }
                    NpcScriptInfo prev = sm.getPreviousScriptInfo();
                    if (prev != null) {
                        chrOrStop().write(ScriptMan.scriptMessage(prev, prev.getMessageType()));
                    }
                } else {
                    if (getMemory().isInMemory()) {
                        NpcScriptInfo next = sm.getNextScriptInfo();
                        chrOrStop().write(ScriptMan.scriptMessage(next, next.getMessageType()));
                    } else {
                        ScriptInfo si = getScriptInfoByType(scriptType);
                        if (si != null && si.isActive()) {
                            switch (lastType.getResponseType()) {
                                case Response:
                                    si.addResponse((int) response);
                                    break;
                                case Answer:
                                    si.addResponse(answer);
                                    break;
                                case Text:
                                    si.addResponse(text);
                                    break;
                            }
                        }
                    }
                }
        }
    }

    public boolean isActive(ScriptType scriptType) {
        ScriptInfo info = scriptType == null ? null : getScriptInfoByType(scriptType);
        return info != null && info.isActive();
    }

    public boolean hasClashingScriptTypeActive(ScriptType scriptType) {
        return Arrays.stream(scriptType.getClashingScriptTypes()).anyMatch(this::isActive);
    }

    public NpcScriptInfo getNpcScriptInfo() {
        return npcScriptInfo;
    }

    public Map<ScriptType, ScriptInfo> getScripts() {
        return scripts;
    }

    public int getParentID() {
        int res = 0;
        for (ScriptType type : ScriptType.values()) {
            ScriptInfo si = getScriptInfoByType(type);
            if (si != null) {
                res = si.getParentID();
            }
        }
        return res;
    }

    public boolean isField() {
        return isField;
    }

    public Field getField() {
        return isField ? field : getChr().getField();
    }

    public ScriptType getLastActiveScriptType() {
        return lastActiveScriptType;
    }

    public void setLastActiveScriptType(ScriptType lastActiveScriptType) {
        this.lastActiveScriptType = lastActiveScriptType;
    }

    public FieldTransferInfo getFieldTransferInfo() {
        return fieldTransferInfo;
    }

    // Start of the sends/asks -----------------------------------------------------------------------------------------

    /**
     * Waits for the client's answer on the script info of that type; another script stopping it between the caller's
     * active check and this wait (a field script of the next map ending as the player left) stops this script.
     */
    private Object awaitAnswer(ScriptType scriptType) {
        flushStepEffects();
        Char runner = getChr();
        if (runner != null) {
            runner.answerPendingItemUse();
        }
        ScriptInfo si = getScriptInfoByType(scriptType);
        if (si == null) {
            throw new NullPointerException(INTENDED_NPE_MSG + " " + SCRIPT_INFO_GONE);
        }
        return si.awaitResponse();
    }

    /** An answer of the wrong type (a bot sent a number to a text box) ends the script like a cancel. */
    static <T> T typedAnswer(Object response, Class<T> type) {
        if (!type.isInstance(response)) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return type.cast(response);
    }

    @Override
    public int sendSay(String text) {
        if (getLastActiveScriptType() == ScriptType.None) {
            return 0;
        }
        NpcMessageType last = getNpcScriptInfo().getMessageType();
        boolean continuing = last == Say || last == SayNext || last == SayPrev;
        return sendGeneralSay(text, continuing ? Say : SayNext);
    }

    /**
     * Helper function that ensures that selections have the appropriate type (AskMenu).
     *
     * @param text
     * @param nmt
     */
    private int sendGeneralSay(String text, NpcMessageType nmt) throws NullPointerException {
        if (sceneSkipping && (nmt == Say || nmt == SayNext || nmt == SayPrev)
                && !listPattern.matcher(text.replaceAll("[\r\n]", "")).matches()) {
            return 1;
        }
        var npcScriptInfo = getNpcScriptInfo();
        npcScriptInfo.setText(text);
        String checkText = text.replaceAll("[\r\n]", "");
        if (listPattern.matcher(checkText).matches()) {
            nmt = AskMenu;
        }
        npcScriptInfo.setMessageType(nmt);
        npcScriptInfo.setInDirectionMode(isInDirectionMode());
        npcScriptInfo.setSayIndex(nmt == Say || nmt == SayOk || nmt == SayNext || nmt == SayPrev ? ++sayLines : 0);
        chrOrStop().write(ScriptMan.scriptMessage(npcScriptInfo, nmt));
        getMemory().addMemoryInfo(npcScriptInfo);
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, Integer.class);
    }

    @Override
    public int sendNext(String text) {
        return sendGeneralSay(text, SayNext);
    }

    @Override
    public int sendPrev(String text) {
        return sendGeneralSay(text, SayPrev);
    }

    @Override
    public int sendSayOkay(String text) {
        return sendGeneralSay(text, SayOk);
    }

    @Override
    public int sendSayImage(String image) {
        return sendSayImage(new String[]{image});
    }

    @Override
    public int sendSayImage(String[] images) {
        getNpcScriptInfo().setImages(images);
        getNpcScriptInfo().setMessageType(SayImage);
        return sendGeneralSay("", SayImage);
    }

    @Override
    public boolean sendAskYesNo(String text) {
        return sendGeneralSay(text, AskYesNo) != 0;
    }

    @Override
    public boolean sendAskAccept(String text) {
        return sendGeneralSay(text, AskAccept) != 0;
    }

    public boolean sendAskAccept2(String text) {
        return sendGeneralSay(text, AskAccept2) != 0;
    }

    @Override
    public String sendAskText(String text, String defaultText, short minLength, short maxLength) throws NullPointerException {
        var npcScriptInfo = getNpcScriptInfo();
        npcScriptInfo.setMin(minLength);
        npcScriptInfo.setMax(maxLength);
        npcScriptInfo.setDefaultText(defaultText);
        npcScriptInfo.setText(text);
        npcScriptInfo.setMessageType(AskText);
        npcScriptInfo.setInDirectionMode(isInDirectionMode());
        chrOrStop().write(ScriptMan.scriptMessage(npcScriptInfo, AskText));
        getMemory().addMemoryInfo(npcScriptInfo);
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, String.class);
    }

    @Override
    public int sendAskNumber(String text, int defaultNum, int min, int max) {
        getNpcScriptInfo().setDefaultNumber(defaultNum);
        getNpcScriptInfo().setMin(min);
        getNpcScriptInfo().setMax(max);
        var num = sendGeneralSay(text, AskNumber);

        if (num < min || num > max) {
            throw new IllegalArgumentException(String.format("%d is outside of bounds (%d, %d)", num, min, max));
        }

        return num;
    }

    @Override
    public int sendInitialQuiz(byte type, String title, String problem, String hint, int min, int max, int time) {
        NpcScriptInfo nsi = getNpcScriptInfo();
        nsi.setType(type);
        if (type != 1) {
            nsi.setTitle(title);
            nsi.setProblemText(problem);
            nsi.setHintText(hint);
            nsi.setMin(min);
            nsi.setMax(max);
            nsi.setTime(time);
        }
        return sendGeneralSay(title, InitialQuiz);
    }

    @Override
    public int sendInitialSpeedQuiz(byte type, int quizType, int answer, int correctAnswers, int remaining, int time) {
        NpcScriptInfo nsi = getNpcScriptInfo();
        nsi.setType(type);
        if (type != 1) {
            nsi.setQuizType(quizType);
            nsi.setAnswer(answer);
            nsi.setCorrectAnswers(correctAnswers);
            nsi.setRemaining(remaining);
            nsi.setTime(time);
        }
        return sendGeneralSay("", InitialSpeedQuiz);
    }

    @Override
    public int sendICQuiz(byte type, String text, String hintText, int time) {
        getNpcScriptInfo().setType(type);
        getNpcScriptInfo().setHintText(hintText);
        getNpcScriptInfo().setTime(time);
        return sendGeneralSay(text, ICQuiz);
    }

    /**
     * The client picks AskAvatar's preview mode from the coupon id (the first int). With none it takes the mode from
     * the first option: style modes redraw every option in the current colour, and skin 0 gets no preview. So colour
     * lists of one style and skin lists get a dye, lens or skin coupon; style lists keep 0.
     */
    private static int previewCoupon(List<Integer> options) {
        if (options.stream().allMatch(o -> o < 100)) {
            return HENESYS_SKIN_COUPON;
        }
        if (options.size() < 2) {
            return 0;
        }
        if (options.stream().allMatch(ItemConstants::isHair)
                && options.stream().map(o -> o / 10).distinct().count() == 1) {
            return HENESYS_HAIR_COLOR_COUPON_REG;
        }
        if (options.stream().allMatch(ItemConstants::isFace)
                && options.stream().map(o -> o - o / 100 % 10 * 100).distinct().count() == 1) {
            return ONE_TIME_EYE_COLOR;
        }
        return 0;
    }

    /** Hair dye coupons (not the mix-dye ones): the client's dye preview takes colour indices 0-7, not hair ids */
    private static boolean isDyeCoupon(int coupon) {
        return coupon / 1000 == 5151 && (coupon < HALF_AND_HALF_COLORBLEND_HAIR_DYE_COUPON || coupon > HALF_AND_HALF_COLORBLEND_HAIR_DYE_COUPON_2);
    }

    @Override
    public int sendAskAvatar(String text, boolean angelicBuster, boolean zeroBeta, int... options) {
        List<Integer> safeOptions = new ArrayList<>();
        for (var opt : options) {
            boolean exists = opt < 100 ? ItemConstants.isSkin(opt)
                    : (ItemConstants.isHair(opt) || ItemConstants.isFace(opt)) && ItemData.getEquipInfoById(opt) != null;
            if (exists && !safeOptions.contains(opt) && safeOptions.size() < 255) { // the client's count is a byte
                safeOptions.add(opt);
            }
        }

        if (safeOptions.size() > 0) {
            getNpcScriptInfo().setAngelicBuster(angelicBuster || BeautyModule.isDressedUp(getChr()));
            getNpcScriptInfo().setZeroBeta(zeroBeta || getChr().isZeroBeta());
            int[] shown = safeOptions.stream().mapToInt(i -> i).toArray();
            int coupon = getNpcScriptInfo().getIndex();
            int preview = coupon != 0 ? coupon : previewCoupon(safeOptions);
            if (isDyeCoupon(preview) && safeOptions.stream().allMatch(ItemConstants::isHair)) {
                if (safeOptions.stream().allMatch(o -> o % 10 < 8)) {
                    shown = safeOptions.stream().mapToInt(o -> o % 10).toArray();
                } else {
                    preview = 0; // colours 8/9 can't be shown that way
                }
            }
            getNpcScriptInfo().setOptions(shown);
            getNpcScriptInfo().setIndex(preview);
            int safeIdx;
            try {
                safeIdx = sendGeneralSay(text, AskAvatar);
            } finally {
                getNpcScriptInfo().setIndex(coupon);
            }
            if (safeIdx < 0 || safeIdx >= safeOptions.size()) {
                return FieldConstants.HENESYS_FIELD_ID; // cancelled or invalid preview response; do not change the look
            }
            return safeOptions.get(safeIdx);
        } else {
            sendGeneralSay("We don't have any options here, sorry.", SayOk);
            return FieldConstants.HENESYS_FIELD_ID; // makes setCharacterLook not do anything
        }
    }

    // ---- Android Beautician (npc/1012123) ----

    /**
     * @return the player's current Android, or null if they don't have one out
     */
    public net.swordie.ms.life.android.Android getAndroid() {
        return getChr().getAndroid();
    }

    /**
     * @return the hairs (full ids) the player's Android can have, from its own Etc/Android options
     */
    public int[] getAndroidHairs() {
        var android = getChr().getAndroid();
        if (android == null || android.getAndroidInfo() == null) {
            return new int[0];
        }
        return android.getAndroidInfo().getHairs().stream().mapToInt(i -> i).toArray();
    }

    /**
     * @return the faces (full ids) the player's Android can have, from its own Etc/Android options
     */
    public int[] getAndroidFaces() {
        var android = getChr().getAndroid();
        if (android == null || android.getAndroidInfo() == null) {
            return new int[0];
        }
        return android.getAndroidInfo().getFaces().stream().mapToInt(i -> i).toArray();
    }

    /**
     * @return the skins (0-99) the player's Android can have, from its own Etc/Android options
     */
    public int[] getAndroidSkins() {
        var android = getChr().getAndroid();
        if (android == null || android.getAndroidInfo() == null) {
            return new int[0];
        }
        return android.getAndroidInfo().getSkins().stream().mapToInt(i -> i % 1000).distinct().toArray();
    }

    /**
     * Shows the Android style preview (like sendAskAvatar, but on the player's Android).
     *
     * @return the chosen option, or 100000000 (does nothing in changeAndroidLook) if there was nothing to show
     */
    public int sendAskAndroid(String text, int... options) {
        List<Integer> safeOptions = new ArrayList<>();
        for (var opt : options) {
            if (opt < 100 || ItemData.getItemDeepCopy(opt) != null) {
                safeOptions.add(opt);
            }
        }
        if (safeOptions.size() > 0) {
            var android = getChr().getAndroid();
            getNpcScriptInfo().setAndroidName(android != null ? android.getName() : "");
            getNpcScriptInfo().setAndroids(safeOptions.stream().mapToInt(i -> i).toArray());
            var idx = sendGeneralSay(text, AskAndroid);
            if (idx < 0 || idx >= safeOptions.size()) {
                return FieldConstants.HENESYS_FIELD_ID;
            }
            return safeOptions.get(idx);
        } else {
            sendGeneralSay("We don't have any options for your Android here, sorry.", SayOk);
            return FieldConstants.HENESYS_FIELD_ID;
        }
    }

    /**
     * Changes the player's Android skin (0-99), hair or face (full ids), saves it and shows it to the map.
     */
    public void changeAndroidLook(int look) {
        var android = getChr().getAndroid();
        if (android == null || look == 100000000) { // hardcode-ok
            return;
        }
        android.changeLook(look);
    }

    public int sendAskStoryUI(String text, String key, byte type) {
        NpcScriptInfo nsi = getNpcScriptInfo();
        nsi.setText(text);
        nsi.setHintText(key);
        nsi.setType(type);
        return sendGeneralSay(text, AskStoryUI);
    }

    /** Closes the story UI asked with this key; the script goes on once the client answers. */
    public int closeStoryUI(String key) {
        NpcScriptInfo nsi = getNpcScriptInfo();
        nsi.setHintText(key);
        nsi.setMessageType(NpcMessageType.CloseStoryUI);
        chrOrStop().write(ScriptMan.scriptMessage(nsi, NpcMessageType.CloseStoryUI));
        return awaitDirectionAnswer();
    }

    public int sendAskCustomMixHair(String text, boolean zeroBeta) {
        NpcScriptInfo nsi = getNpcScriptInfo();
        nsi.setAngelicBuster(JobConstants.isAngelicBuster(chr.getJob()));
        nsi.setZeroBeta(zeroBeta);
        return sendGeneralSay(text, OnAskCustomMixHair);
    }

    public int sendAskSlideMenu(int dlgType) {
        getNpcScriptInfo().setDlgType(dlgType);
        return sendGeneralSay("", AskSlideMenu);
    }

    public int sendAskSelectMenu(int dlgType, int defaultSelect) {
        return sendAskSelectMenu(dlgType, defaultSelect, new String[]{});
    }

    public int sendAskSelectMenu(int dlgType, int defaultSelect, String[] text) {
        getNpcScriptInfo().setDlgType(dlgType);
        getNpcScriptInfo().setDefaultSelect(defaultSelect);
        getNpcScriptInfo().setSelectText(text);
        return sendGeneralSay("", AskSelectMenu);
    }

    // Start of param methods ------------------------------------------------------------------------------------------

    public void setParam(int param) {
        getNpcScriptInfo().setParam((short) param);
    }

    public void setSayDelay(int delay) {
        getNpcScriptInfo().setDelay(delay);
    }

    public void setColor(int color) {
        getNpcScriptInfo().setColor((byte) color);
    }

    public void resetParam() {
        getNpcScriptInfo().resetParam();
    }

    public void removeEscapeButton() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.NotCancellable);
    }

    public void addEscapeButton() {
        if (getNpcScriptInfo().hasParam(NpcScriptInfo.Param.NotCancellable)) {
            getNpcScriptInfo().removeParam(NpcScriptInfo.Param.NotCancellable);
        }
    }

    public void flipSpeaker() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.FlipSpeaker);
    }

    public void flipDialogue() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.OverrideSpeakerID);
    }

    public void setNpcBoxChat(int npcID) {
        setSpeakerID(npcID);
        getNpcScriptInfo().setColor((byte) 1);
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.BoxChatOverrideSpeakerNoEndChat);
    }

    public void setPlayerBoxChat() {
        setBoxChat();
        flipBoxChat();
        flipBoxChatPlayerAsSpeaker();
    }

    /** The player's own story box in the Explorer story (resources/data/explorer-story.tsv), by job and gender. */
    public int getExplorerStorySpeaker() {
        DataTable.Row row = explorerStoryRow(DataTable.read("explorer-story").rows(), chr.getJob());
        return row == null ? 0 : row.i(chr.getAvatarData().getAvatarLook().getGender() == 1 ? "female" : "male");
    }

    /** The map of the Job Instructor who gives this Explorer the 3rd job quest (resources/data/explorer-story.tsv). */
    public int getExplorerInstructorMap() {
        DataTable.Row row = explorerStoryRow(DataTable.read("explorer-story").rows(), chr.getJob());
        return row == null ? 0 : row.i("instructor");
    }

    /**
     * Whether the job is an Explorer branch of the Explorer story (its own row in resources/data/explorer-story.tsv, not
     * the Beginner fallback): those Explorers knew the Goddess of Maple World as Sugar.
     */
    public static boolean hasExplorerStory(int job) {
        DataTable.Row row = explorerStoryRow(DataTable.read("explorer-story").rows(), job);
        return job >= 10 && row != null && row.i("branch") == job / 10;
    }

    /** The job branch's row, else the Beginner row (branch 0). */
    static DataTable.Row explorerStoryRow(List<DataTable.Row> rows, int job) {
        DataTable.Row beginner = null;
        for (DataTable.Row r : rows) {
            if (r.i("branch") == job / 10) {
                return r;
            }
            if (r.i("branch") == 0) {
                beginner = r;
            }
        }
        if (beginner == null) {
            log.error("explorer-story.tsv has no row for job {} and no branch 0 row", job);
        }
        return beginner;
    }

    public boolean hasMobById(int templateID) {
        return getField().getLifeByTemplateId(templateID) != null;
    }

    public int getActivatedDamageSkin() {
        var skin = getChr().getActiveDamageSkin();
        return skin == null ? 0 : skin.getItemID();
    }

    public boolean hasDamageSkin(int itemID) {
        return getChr().getSavedDamageSkinByItemID(itemID) != null;
    }

    public net.swordie.ms.world.field.instance.Instance getInstance() {
        Char c = getChr();
        return c.getParty() != null ? c.getParty().getInstance() : c.getInstance();
    }

    public void flipDialoguePlayerAsSpeaker() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.PlayerAsSpeakerFlip);
    }

    public void setPlayerAsSpeaker() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.PlayerAsSpeaker);
    }

    public void setBoxChat() {
        setBoxChat(true);
    }

    public void setBoxChat(boolean color) { // true = Standard BoxChat  |  false = Zero BoxChat
        getNpcScriptInfo().setColor((byte) (color ? 1 : 0));
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.BoxChat);
    }

    public void flipBoxChat() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.FlipBoxChat);
    }

    public void boxChatPlayerAsSpeaker() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.BoxChatAsPlayer);
    }

    public void flipBoxChatPlayerAsSpeaker() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.FlipBoxChatAsPlayer);
    }

    public void flipBoxChatPlayerNoEscape() {
        getNpcScriptInfo().addParam(NpcScriptInfo.Param.FlipBoxChatAsPlayerNoEscape);
    }


    // Start helper methods for scripts --------------------------------------------------------------------------------

    @Override
    public void dispose() {
        dispose(true);
    }

    public void dispose(boolean stop) {
        nextInstanceBossRun = false;
        nextInstanceBossLimit = null;
        ScriptType caller = RUNNING_SCRIPT_TYPE.get();
        Char runner = getChr();
        // a map's entry script ending must not close the dialog of an npc clicked right after arriving
        boolean otherDialogOpen = caller == ScriptType.Field && getLastActiveScriptType() != ScriptType.Field
                && isActive(getLastActiveScriptType());
        if (runner != null && !otherDialogOpen) {
            runner.setTalkingToNpc(false);
            if (runner.isSkipPromptProtected()) {
                // the Arcane River skip prompt was closed (answered, Esc, ...): its protection ends with it
                ArcaneRiverSkipModule.endPrompt(runner);
            }
        }
        boolean sceneRunning = getLastActiveScriptType() == ScriptType.Field && isActive(ScriptType.Field)
                && caller != null && caller != ScriptType.Field;
        if (!sceneRunning && !otherDialogOpen) {
            getNpcScriptInfo().reset();
            getMemory().clear();
        }
        if (!otherDialogOpen) {
            for (ScriptType type : List.of(ScriptType.Npc, ScriptType.Portal, ScriptType.Item, ScriptType.Quest, ScriptType.Reactor)) {
                stop(type, false);
            }
        }
        // a field script that warped away: the field script running now is the next map's, not the caller's, even
        // when both maps run the same script
        ScriptInfo fieldSi = getScriptInfoByType(ScriptType.Field);
        boolean nextMapScript = caller == ScriptType.Field && fieldSi != null && fieldSi != RUNNING_SCRIPT_INFO.get();
        if (getLastActiveScriptType() == ScriptType.Field && !sceneRunning && !nextMapScript) {
            // a portal or npc script whose warp started a field script (a boss intro) must not stop that one
            // only fields are able to stop themselves, otherwise things like npcs would stop field scripts
            // like magnus leave script would make the orbs disappear if you don't actually leave
            stop(ScriptType.Field, false);
        }
        if (runner != null) {
            runner.dispose();
        }
        if (stop) {
            throw new NullPointerException(INTENDED_NPE_MSG); // makes the underlying script stop
        }
        setCurNodeEventEnd(false);
    }

    public void dispose(ScriptType scriptType) {
        getMemory().clear();
        stop(scriptType);
    }

    public Position getPosition(int objId) {
        Life life = getField().getLifeByObjectID(objId);
        if (life == null) {
            throw new NullPointerException(INTENDED_NPE_MSG); // the life is gone: stop the script quietly
        }
        return life.getPosition();
    }


    // Character Stat-related methods ----------------------------------------------------------------------------------

    @Override
    public void setJob(short jobID) {
        advanceJob(jobID);
    }

    /**
     * Changes the job like a job advancement does ({@link Char#advanceJob(int)}): a higher job gets the SP its
     * advancement gives on live servers, so scripts don't add SP for job advancements themselves.
     *
     * @return whether the job changed
     */
    @Override
    public boolean advanceJob(int jobID) {
        Char chr = getChr();
        if (chr.getJob() != jobID && JobPathModule.getJobPath(chr.getJob()).contains(jobID)) {
            return false; // a job the character is already past (a tutorial's own skip after the story skip)
        }
        int sp = chr.advanceJob(jobID);
        if (sp < 0) {
            return false;
        }
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.job, chr.getJob());
        chr.write(WvsContext.statChanged(chr, stats, chr.getSubJob()));
        JobAdvanceGearModule.upgradeSecondaryOnAdvance(chr);
        if (sp > 0) {
            lastAdvancement = new ScriptAdvancement(chr.getJob(), Thread.currentThread(), System.currentTimeMillis());
        }
        return true;
    }

    /**
     * The last job advancement a script did that gave SP. Older scripts add the advancement SP themselves right after
     * changing the job; while the same script (thread) is still on that job, such addSP calls are ignored so the SP
     * isn't given twice.
     */
    private static final class ScriptAdvancement {
        private final int job;
        private final Thread thread;
        private final long time;

        private ScriptAdvancement(int job, Thread thread, long time) {
            this.job = job;
            this.thread = thread;
            this.time = time;
        }
    }

    private volatile ScriptAdvancement lastAdvancement;

    private boolean isAdvancementSp() {
        ScriptAdvancement adv = lastAdvancement;
        return adv != null && adv.job == getChr().getJob() && adv.thread == Thread.currentThread()
                && System.currentTimeMillis() - adv.time < 10 * 60 * 1000;
    }

    public void addSP(int amount) {
        addSP(amount, false);
    }

    @Override
    public void addSP(int amount, boolean jobAdv) {
        if (amount > 0 && isAdvancementSp()) {
            log.warn(String.format("Ignored addSP(%d) right after the job advancement to %d (the advancement already " +
                    "gave its SP), char %d.", amount, getChr().getJob(), getChr().getId()));
            return;
        }
        byte jobLevel = (byte) JobConstants.getJobLevel(getChr().getJob());
        int currentSP = getChr().getAvatarData().getCharacterStat().getExtendSP().getSpByJobLevel(jobLevel);
        setSP(currentSP + amount);
        if (jobAdv) {
            chrOrStop().write(WvsContext.message(MessagePacket.incSpMessage(JobConstants.getIncSpMessageJob(getChr().getJob()), (byte) amount)));
        }
    }

    @Override
    public void setSP(int amount) {
        getChr().setSpToCurrentJob(amount);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.sp, getChr().getAvatarData().getCharacterStat().getExtendSP());
        chrOrStop().write(WvsContext.statChanged(getChr(), stats));
    }

    @Override
    public void addAP(int amount) {
        int currentAP = getChr().getAvatarData().getCharacterStat().getAp();
        setAP(currentAP + amount);
    }

    @Override
    public void setAP(int amount) {
        getChr().setStat(Stat.ap, (short) amount);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.ap, (short) amount);
        chrOrStop().write(WvsContext.statChanged(getChr(), stats));
    }

    @Override
    public void setSTR(short amount) {
        getChr().setStat(Stat.str, amount);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.str, amount);
        chrOrStop().write(WvsContext.statChanged(getChr(), stats));
    }

    @Override
    public void setINT(short amount) {
        getChr().setStat(Stat.inte, amount);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.inte, amount);
        chrOrStop().write(WvsContext.statChanged(getChr(), stats));
    }

    @Override
    public void setDEX(short amount) {
        getChr().setStat(Stat.dex, amount);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.dex, amount);
        chrOrStop().write(WvsContext.statChanged(getChr(), stats));
    }

    @Override
    public void setLUK(short amount) {
        getChr().setStat(Stat.luk, amount);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.luk, amount);
        chrOrStop().write(WvsContext.statChanged(getChr(), stats));
    }

    public void addMaxHP(int amount) {
        getChr().addStatAndSendPacket(Stat.mhp, amount);
    }

    @Override
    public void setMaxHP(int amount) {
        getChr().setStat(Stat.mhp, amount);
        getChr().setStat(Stat.hp, amount);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.mhp, amount);
        stats.put(Stat.hp, amount);
        chrOrStop().write(WvsContext.statChanged(getChr(), stats));
    }

    public void addMaxMP(int amount) {
        getChr().addStatAndSendPacket(Stat.mmp, amount);
    }

    @Override
    public void setMaxMP(int amount) {
        getChr().setStat(Stat.mmp, amount);
        getChr().setStat(Stat.mp, amount);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.mmp, amount);
        stats.put(Stat.mp, amount);
        chrOrStop().write(WvsContext.statChanged(getChr(), stats));
    }

    /**
     * The official job advancement quests that advance the job themselves (Kain's "Second Malice", Adele's "Second
     * Sword's Calling", Evan's "Dragon Master 2nd Job Advancement", ...): if the character is on fromJob, advances it
     * to toJob (with the advancement's SP and AP, like jobAdvance) and shows the job advancement effect, then completes
     * the quest with its Quest.wz rewards (starting it first if needed).
     *
     * @return whether the character is (now) on toJob
     */
    public boolean questJobAdvance(int questId, int fromJob, int toJob) {
        return questJobAdvance(questId, fromJob, fromJob, toJob);
    }

    /** {@link #questJobAdvance(int, int, int)} for classes with two possible previous job ids (Evan's old ids). */
    public boolean questJobAdvance(int questId, int fromJob, int fromJob2, int toJob) {
        return questJobAdvance(questId, fromJob, fromJob2, toJob, true);
    }

    /**
     * The quest's completion, then the advancement, as GMS sends them (the quest record first, then the job; no job
     * change effect for the character: v272 Lethe's 2nd to 4th jobs, 271.5 Wild Hunter's and Dawn Warrior's). A quest the
     * character never started is completed as it is, without a started record first (GMS's Lethe advancements).
     */
    public boolean questJobAdvanceUnstarted(int questId, int fromJob, int toJob) {
        return questJobAdvance(questId, fromJob, fromJob, toJob, false);
    }

    private boolean questJobAdvance(int questId, int fromJob, int fromJob2, int toJob, boolean startFirst) {
        Char chr = getChr();
        int job = chr.getJob();
        if (job != fromJob && job != fromJob2 && job != toJob) {
            return false;
        }
        QuestManager qm = chr.getQuestManager();
        if (!qm.hasQuestCompleted(questId)) {
            if (startFirst && !qm.hasQuestInProgress(questId)) {
                startQuestNoCheck(questId);
            }
            completeQuestNoCheck(questId);
        }
        if (job != toJob) {
            jobAdvance((short) toJob);
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.changeJobEffect(chr)), chr);
        }
        return chr.getJob() == toJob;
    }

    @Override
    public void jobAdvance(short jobID) {
        // gives the advancement's SP. GMS: no AP at the 1st or 2nd job; 3rd/4th keep the +5 (unverified)
        boolean advanced = advanceJob(jobID);
        if (advanced && JobConstants.getAdvancementTier(jobID) >= 3) {
            addAP(5);
            AutoAbilityModule.onLevelUp(getChr()); // with the toggle on, spent at once
        }
        if (advanced) {
            // a medal whose level came before this job (Cygnus Advanced Knight at 60 before 3rd job) is only checked
            // at level up otherwise
            JobMedalModule.check(getChr());
        }
    }

    @Override
    public void giveExp(long expGiven) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        if (RUNNING_SCRIPT_TYPE.get() == ScriptType.Quest) {
            chr.addQuestExp(expGiven);
        } else {
            chr.addExp(expGiven);
        }
    }

    /** Mu Lung Dojo Unity Training Center (925080000): EXP every 5 seconds, by level (maplestorywiki.net, Lv. 105-219+). */
    private static final int[] UNITY_TRAINING_EXP = {3190, 3307, 3425, 3520, 3640, 4518, 4668, 4785, 4938, 5092, 5247,
            5405, 5565, 5690, 5850, 6013, 6180, 6347, 6517, 6687, 6857, 7087, 7263, 7613, 7968, 8327, 8687, 9053, 9475,
            9852, 10230, 10615, 11005, 11393, 11852, 12253, 12657, 13065, 13545, 13963, 14385, 14880, 15310, 15742,
            16253, 16698, 17143, 18018, 18823, 19720, 20542, 21465, 22302, 23247, 24103, 25068, 25940, 26930, 27932,
            28830, 29850, 30763, 31807, 32862, 33800, 34878, 35965, 37063, 38038, 39158, 40288, 41432, 42585, 43598,
            44773, 45957, 48000, 50075, 52168, 54282, 56425, 58582, 60768, 62972, 65207, 67452, 69727, 72018, 74333,
            76670, 79030, 81413, 83812, 86475, 88928, 91397, 93878, 96390, 99190, 101747, 104317, 106917, 109813,
            112457, 115113, 118097, 120797, 123832, 126575, 129343, 132447, 135258, 138418, 144473, 147367};
    public static final int UNITY_TRAINING_CENTER = 925080000;

    public void giveUnityTrainingExp() {
        Char c = getChr();
        if (c == null || c.getField() == null || c.getField().getId() != UNITY_TRAINING_CENTER || c.getLevel() < 105) {
            return;
        }
        int i = Math.min(UNITY_TRAINING_EXP.length - 1, c.getLevel() - 105);
        c.addExpNoMsg(UNITY_TRAINING_EXP[i]);
    }

    @Override
    public void giveExpNoMsg(long expGiven) {
        getChr().addExpNoMsg(expGiven);
    }

    public void giveExpNoAffectedByExpRate(long expGiven) {
        getChr().addExp(expGiven);
    }

    @Override
    public void changeCharacterLook(int look) {
        if (BeautyModule.isDressedUp(getChr()) && BeautyModule.changeDressUpLook(getChr(), look)) {
            return; // Angelic Buster in her dress-up look: salons style that look
        }
        AvatarLook al = getChr().getAvatarData().getAvatarLook();
        boolean isBeta = getChr().isZeroBeta();
        if (isBeta) {
            al = getChr().getAvatarData().getZeroAvatarLook();
        }
        if (look < 100) { // skin
            al.setSkin(look);
            if (!isBeta) {
                getChr().setStatAndSendPacket(Stat.skin, look);
            } else {
                getChr().getZeroInfo().setSubSkin(look);
            }
        } else if (ItemConstants.isFace(look)) {
            al.setFace(look);

            if (!isBeta) {
                getChr().setStatAndSendPacket(Stat.face, look);
            } else {
                getChr().getZeroInfo().setSubFace(al.getEncodedFace());
            }
        } else if (ItemConstants.isHair(look)) {
            boolean newStyle = al.getHair() / 10 != look / 10; // the last digit is the colour
            al.setHair(look);
            if (!isBeta) {
                getChr().setStatAndSendPacket(Stat.hair, look);
            } else {
                getChr().getZeroInfo().setSubHair(al.getEncodedHair());
            }
            if (newStyle) {
                countHairStyleChange();
            }
        } else {
            log.error(String.format("Tried changing a look with invalid id (%d)", look));
        }
        if (isBeta) {
            getChr().updateZeroInfo();
        } else {
            getChr().broadcastRemoteAvatarModified();
        }
    }

    /** "Dynamic Hair" (medal): hairstyle changes, not colour changes, counted on its own record while it's held. */
    private void countHairStyleChange() {
        final int dynamicHair = 29020;
        Quest quest = getChr().getQuestManager().getQuestById(dynamicHair);
        if (quest == null || !hasQuest(dynamicHair)) {
            return;
        }
        String v = quest.getQRValue();
        int changes = Util.isNumber(v) ? Integer.parseInt(v) : 0;
        quest.setQrValue(String.valueOf(changes + 1));
        updateQRValue(dynamicHair, true);
    }

    public void giveSkill(int skillId) {
        giveSkill(skillId, 1);
    }

    public void giveSkill(int skillId, int slv) {
        giveSkill(skillId, slv, slv);
    }

    @Override
    public void giveSkill(int skillId, int slv, int maxLvl) {
        getChr().addSkill(skillId, slv, maxLvl);
    }

    public void removeBuff(CharacterTemporaryStat cts) {
        TemporaryStatManager tsm = getChr().getTemporaryStatManager();
        tsm.removeStat(cts);
    }

    public void removeAllBuffs() {
        TemporaryStatManager tsm = getChr().getTemporaryStatManager();
        tsm.removeAllStats();
    }

    public void removeSkill(int skillId) {
        Char runner = getChr();
        if (runner != null) {
            runner.removeSkillAndSendPacket(skillId);
        }
    }

    /** The mount skill (ItemInfo.getMountSkillId) of the item whose script runs; 0 when there is none. */
    public int getSkillByItem() {
        return getSkillByItem(runningItemID());
    }

    public int getSkillByItem(int itemId) {
        ItemInfo itemInfo = ItemData.getItemInfoByID(itemId);
        return itemInfo == null ? 0 : itemInfo.getMountSkillId();
    }

    /** Why the running item's mount coupon can't give skillId (ItemHandlerModule.whyMountUnavailable), or null */
    public String whyMountUnavailable(int skillId) {
        return ItemHandlerModule.whyMountUnavailable(runningItemID(), skillId);
    }

    public boolean hasSkill(int skillId) {
        return getChr().hasSkill(skillId);
    }

    public void heal() {
        getChr().heal(getChr().getMaxHP());
        getChr().healMP(getChr().getMaxMP());
    }

    public void setLevel(int level) {
        getChr().setStatAndSendPacket(Stat.level, level);
        getChr().setStatAndSendPacket(Stat.exp, 0);
        getChr().getOrCreateJobHandler().handleLevelUp();
        getField().broadcastPacket(UserRemote.effect(getChr().getId(), Effect.levelUpEffect()), getChr());
    }

    public void addLevel(int level) {
        // one level up from the live level each time: a level jump on another thread would be undone by set levels
        for (int n = 0; n < level && getChr().getLevel() < GameConstants.MAX_CHAR_LEVEL; n++) {
            getChr().addStat(Stat.level, 1);
            Map<Stat, Object> stats = new HashMap<>();
            stats.put(Stat.level, getChr().getStat(Stat.level));
            stats.put(Stat.exp, (long) 0);
            ContentsGuideRewards.send(getChr());
            chrOrStop().write(WvsContext.statChanged(getChr(), stats));
            getChr().getOrCreateJobHandler().handleLevelUp();
            getField().broadcastPacket(UserRemote.effect(getChr().getId(), Effect.levelUpEffect()), getChr());
        }
    }

    public void lockInGameUI(boolean lock) {
        lockInGameUI(lock, true);
    }

    /**
     * Whether a script last locked the UI (for unlocking it when the script stops halfway).
     */
    private volatile boolean uiLocked;

    /**
     * The first question of every class tutorial: the job story's SKIP / PLAY screen where the class has one
     * (TutorialModule).
     *
     * @param destinationMap where the tutorial's skip takes the character
     * @return true to skip the tutorial
     */
    public boolean askTutorialSkip(int destinationMap) {
        if (TutorialModule.isPastTutorial(getChr())) {
            QuietQuests.holdUntilWarp(getChr());
            return true;
        }
        boolean skip = TutorialModule.askInTutorial(this, getChr(), destinationMap);
        if (!skip || !StorySkipModule.applyInTutorial(getChr())) {
            getChr().getOrCreateJobHandler().raiseToClassStart(getChr());
        }
        if (skip) {
            // the skip's completions go out with the CharacterData of its warp, like a character made past the story
            QuietQuests.holdUntilWarp(getChr());
        }
        return skip;
    }

    /** @return whether any script (NPC, field, quest, ...) is waiting for the player to answer a dialog */
    public boolean isWaitingForAnswer() {
        return getScripts().values().stream().anyMatch(si -> si != null && si.isWaiting());
    }

    /** The say lines the running script has sent (GMS numbers them from 1 in each script). */
    private volatile int sayLines;

    /** The field a script put the character into in-game direction mode in; a field change ends the mode. */
    private volatile int directionModeField = NO_DIRECTION_MODE;
    private static final int NO_DIRECTION_MODE = -1;

    private void markDirectionMode(boolean on) {
        Char runner = on ? getChr() : null;
        directionModeField = runner != null ? runner.getFieldID() : NO_DIRECTION_MODE;
    }

    public boolean isInDirectionMode() {
        Char runner = directionModeField != NO_DIRECTION_MODE ? getChr() : null;
        return runner != null && runner.getFieldID() == directionModeField;
    }

    /** @return whether a script has the UI locked right now (a cutscene or direction scene) */
    public boolean isUiLocked() {
        if (uiLocked && getChr() != null && !isInDirectionMode()) {
            uiLocked = false; // the field changed: endSceneOnFieldLeave ended the client's direction mode
        }
        return uiLocked;
    }

    /**
     * The character leaves a field: a script's direction mode ends before the SET_FIELD (and the stand-alone mode of a
     * UI lock with it), as GMS v272 ends it on every map change; the 272 client keeps both through a SET_FIELD. A
     * scene of the left field waiting on the player stops, its dialog and the rest of the scene are gone.
     */
    public void endSceneOnFieldLeave(int leftFieldId) {
        Char chr = getChr();
        if (chr == null || (!uiLocked && directionModeField == NO_DIRECTION_MODE)) {
            return;
        }
        boolean standAlone = uiLocked && !sceneSkipping;
        uiLocked = false;
        sceneSkipping = false;
        passBossIntroSkipOn();
        endBossIntroSkip();
        markDirectionMode(false);
        chr.write(UserLocal.setInGameDirectionMode(false, true, false));
        if (standAlone) {
            chr.write(UserLocal.setStandAloneMode(false));
        }
        for (ScriptType type : List.of(ScriptType.Field, ScriptType.FirstEnterField)) {
            ScriptInfo si = getScriptInfoByType(type);
            if (si != null && si.isActive() && si.isWaiting() && si.getParentID() == leftFieldId) {
                stop(type, false);
            }
        }
    }

    /**
     * A field script's dispose() ends the character's NPC script too; this opens that script's dialog state again so
     * the running script's next dialog waits for the player's answer.
     */
    public synchronized void resumeNpcScript(int parentID, String scriptName) {
        if (isActive(ScriptType.Npc)) {
            return;
        }
        var info = new ScriptInfo(ScriptType.Npc, getBindingsByType(ScriptType.Npc), parentID, scriptName);
        info.setActive(true);
        getNpcScriptInfo().setTemplateID(parentID);
        getScripts().put(ScriptType.Npc, info);
        setLastActiveScriptType(ScriptType.Npc);
    }

    public void lockInGameUI(boolean lock, boolean blackFrame) {
        lockInGameUI(lock, blackFrame, true);
    }

    /** A scene GMS gives no skip button (its key is empty) passes skipButton false. */
    public void lockInGameUI(boolean lock, boolean blackFrame, boolean skipButton) {
        lockInGameUI(lock, blackFrame, skipButton, false);
    }

    /** The Mushroom Park GMS run enters direction mode with an empty key and no standalone-mode packet. */
    public void enterNativeCameraDirectionMode() {
        lockInGameUI(true, false, false, true);
    }

    private void lockInGameUI(boolean lock, boolean blackFrame, boolean skipButton, boolean nativeCameraEntry) {
        boolean wasLocked = uiLocked;
        uiLocked = lock;
        markDirectionMode(lock);
        if (!lock) {
            sceneSkipping = false;
            endBossIntroSkip();
        }
        Char runner = getChr();
        if (runner != null) {
            if (wasLocked && !lock) {
                // the scene left the camera zoomed, moved or held on a point (skipped, or the script never undid it):
                // give it back to the character, or the map stops scrolling with the player
                if (cameraZoomed) {
                    cameraZoomed = false;
                    runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoomBack()));
                }
                if (cameraMoved) {
                    cameraMoved = false;
                    Position at = runner.getPosition();
                    runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraMove(true, 0,
                            at != null ? at : new Position(0, 0))));
                }
                if (cameraPinned) {
                    cameraPinned = false;
                    runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraReleaseFromUserPoint(0)));
                }
                runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.sceneEnd()));
            }
            if (lock != wasLocked) {
                runner.write(FieldPacket.setTemporarySkillSet(0, 0, false)); // GMS clears the skill bar before each mode change
            }
            if (nativeCameraEntry) {
                runner.write(UserLocal.setInGameDirectionModeWithSkip(false, ""));
            } else if (lock && ServerSettings.getBoolean("scene.skipButton", true)) {
                // a party scene skips together from the leader's button; GMS's empty key makes a member's button local only
                String skipKey = skipButton && leadsPartyScene() ? "skip_" + runner.getFieldID() : "";
                runner.write(UserLocal.setInGameDirectionModeWithSkip(blackFrame, skipKey));
            } else {
                runner.write(UserLocal.setInGameDirectionMode(lock, blackFrame, false));
            }
            if (lock != wasLocked && !nativeCameraEntry) {
                if (lock) {
                    runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.sceneStart()));
                }
                runner.write(UserLocal.setStandAloneMode(lock));
            }
        }
    }

    /**
     * A direction lock without the stand-alone mode, the scene-start event or the camera clean-ups (GMS: the Tower of
     * Oz floor intros): lock = skill bar cleared and direction mode on with the black frame and an empty skip key;
     * unlock = the scene end, skill bar cleared, direction mode off.
     */
    public void lockDirection(boolean lock) {
        boolean wasLocked = uiLocked;
        uiLocked = lock;
        markDirectionMode(lock);
        if (!lock) {
            sceneSkipping = false;
            cameraMoved = false;
            cameraPinned = false;
            cameraZoomed = false;
        }
        Char runner = getChr();
        if (runner == null) {
            return;
        }
        if (wasLocked && !lock) {
            runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.sceneEnd()));
        }
        runner.write(FieldPacket.setTemporarySkillSet(0, 0, false));
        runner.write(lock ? UserLocal.setInGameDirectionModeWithSkip(true, "")
                : UserLocal.setInGameDirectionMode(false, true, false));
    }

    /** Set by the skip button: the rest of the scene runs without its delays and plain lines. */
    private volatile boolean sceneSkipping;

    /** A scene zoomed the camera and hasn't zoomed it back yet; the scene's end does it if the script didn't. */
    private volatile boolean cameraZoomed;
    /** A scene moved the camera away and hasn't moved it back yet. */
    private volatile boolean cameraMoved;
    /** A scene's zoom or move held the camera on a point and nothing released it to the character yet. */
    private volatile boolean cameraPinned;

    public boolean isSceneSkipping() {
        return sceneSkipping;
    }

    /**
     * The scene's skip button (In SCENE_SKIP_REQUEST). Like GMS: direction event 37 and stand-alone mode off, then
     * the script fast-forwards to its end (delays and say/next lines return at once), so its warps and quest steps
     * still happen; the script's own unlock ends the scene.
     */
    public void skipScene() {
        Char runner = getChr();
        if (!uiLocked || sceneSkipping || runner == null) {
            return;
        }
        NpcMessageType shown = getNpcScriptInfo().getMessageType();
        // story lines and scene pauses end with the scene; a question keeps waiting for the player
        boolean sceneLine = shown == Say || shown == SayNext || shown == SayPrev || shown == SayOk || shown == SayImage
                || shown == Monologue || shown == AskIngameDirection;
        if (isWaitingForAnswer() && shown != null && !sceneLine) {
            return;
        }
        sceneSkipping = true;
        runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.skipped()));
        runner.write(UserLocal.setStandAloneMode(false));
        for (var si : getScripts().values()) {
            if (si != null && si.isWaiting()) {
                si.addResponse(1);
            }
        }
        for (Char member : partySceneMembers()) {
            member.getScriptManager().skipScene();
        }
    }

    /** GMS's transition over a skipped boss intro, and the direction delay it plays for. */
    private static final String BOSS_INTRO_SKIP_TRANSITION = "UI/UIWindow8.img/DirectionSkip/effect/transition";
    private static final int BOSS_INTRO_SKIP_TRANSITION_FADE_MS = 100;
    private static final int BOSS_INTRO_SKIP_TRANSITION_ALPHA = 255;
    private static final int BOSS_INTRO_SKIP_END_MS = 1500;
    /** How long past the transition the server waits for the client to answer its delay. */
    private static final int BOSS_INTRO_SKIP_ANSWER_GRACE_MS = 3000;
    /** The blind's final mode after a skipped boss intro (a plain scene fade sends 2). */
    private static final int BOSS_INTRO_SKIP_BLIND_MODE = 3;
    private static final int BLIND_ALPHA_FULL = 255;

    private final Object bossIntroLock = new Object();
    /** The boss intro's Skip window as the client shows it; null outside a boss intro or once it has ended. */
    private BossIntroSkipStage bossIntroStage;
    /** Whether this player has the Skip window open: in a party only the appointed skipper does. */
    private boolean bossIntroButtonShown;
    /** The script's timers from before the intro began; a skip stops only the intro's own. */
    private Set<ScheduledFuture> eventsBeforeBossIntro = Set.of();

    /**
     * Shows a locked boss intro's Skip window (Out BOSS_INTRO_SKIP_BUTTON 1), as GMS v272 does after the intro's
     * opening effects. The intro's lock passes no skip key (lockInGameUI(true, blackFrame, false)): this window is
     * its only skip. In a party only the appointed skipper (see {@link #bossIntroSkipper}) gets the window; the
     * others' intros wait for the skipper's press.
     */
    public void showBossIntroSkip() {
        Char runner = getChr();
        if (runner == null || !uiLocked) {
            return;
        }
        synchronized (bossIntroLock) {
            eventsBeforeBossIntro = Set.copyOf(getEvents().keySet());
            bossIntroStage = BossIntroSkipStage.SHOW;
            bossIntroButtonShown = false;
        }
        if (bossIntroSkipper(null) == runner) {
            for (Char other : bossIntroParty(null)) {
                if (other != runner) {
                    other.getScriptManager().closeBossIntroButton();
                }
            }
            openBossIntroButton();
        }
    }

    private void openBossIntroButton() {
        Char runner = getChr();
        synchronized (bossIntroLock) {
            if (runner == null || !inBossIntro()) {
                return;
            }
            bossIntroButtonShown = true;
        }
        runner.write(UserLocal.bossIntroSkipButton(BossIntroSkipStage.SHOW));
    }

    /** The skipper is someone else now: this player's window goes away and the intro keeps playing. */
    private void closeBossIntroButton() {
        Char runner = getChr();
        synchronized (bossIntroLock) {
            if (runner == null || !bossIntroButtonShown) {
                return;
            }
            bossIntroButtonShown = false;
            bossIntroStage = BossIntroSkipStage.SHOW;
        }
        runner.write(UserLocal.bossIntroSkipButton(BossIntroSkipStage.CLOSE));
    }

    private boolean inBossIntro() {
        synchronized (bossIntroLock) {
            return bossIntroStage == BossIntroSkipStage.SHOW || bossIntroStage == BossIntroSkipStage.ARMED;
        }
    }

    /** The party members (this player included) in this player's map whose boss intro can still be skipped. */
    private List<Char> bossIntroParty(Char excluding) {
        Char runner = getChr();
        List<Char> inIntro = new ArrayList<>();
        Party party = runner == null ? null : runner.getParty();
        if (party != null) {
            for (PartyMember pm : party.getPartyMembers()) {
                Char c = pm == null ? null : pm.getChr();
                if (c != null && c != excluding && c.getFieldID() == runner.getFieldID()
                        && c.getScriptManager().inBossIntro()) {
                    inIntro.add(c);
                }
            }
        }
        if (inIntro.isEmpty() && runner != null && runner != excluding && inBossIntro()) {
            inIntro.add(runner);
        }
        return inIntro;
    }

    /**
     * Who presses Skip for the party (GMS v255 notes: the party leader's ESC skips the cutscene, and if the leader
     * is gone another member is appointed): the leader when in the intro, otherwise the first party member in it.
     * A player outside a party is their own skipper.
     *
     * @return null when nobody in the intro is left to skip it
     */
    private Char bossIntroSkipper(Char excluding) {
        List<Char> inIntro = bossIntroParty(excluding);
        Char runner = getChr();
        Party party = runner == null ? null : runner.getParty();
        if (party == null || inIntro.size() <= 1) {
            return inIntro.isEmpty() ? null : inIntro.get(0);
        }
        return inIntro.stream().filter(party::hasCharAsLeader).findFirst().orElse(inIntro.get(0));
    }

    /**
     * This player leaves the intro's map or the game: if they held the Skip window, the next party member in the
     * intro gets it.
     */
    private void passBossIntroSkipOn() {
        Char leaver = getChr();
        boolean held;
        synchronized (bossIntroLock) {
            held = bossIntroButtonShown;
            bossIntroButtonShown = false;
        }
        if (!held || leaver == null) {
            return;
        }
        Char next = bossIntroSkipper(leaver);
        if (next != null) {
            next.getScriptManager().openBossIntroButton();
        }
    }

    /** The player leaves the game: their party's boss intro Skip window goes to the next member. */
    public void leaveBossIntro() {
        passBossIntroSkipOn();
        endBossIntroSkip();
    }

    /**
     * The Skip window's button (In BOSS_INTRO_SKIP_REQUEST). As GMS v272 in every boss intro: the first
     * press only darkens the screen and arms the button, and the intro plays on; the second skips it (direction
     * event 37, the transition, a 1500 ms delay, the window closed) and the script fast-forwards to
     * {@link #finishBossIntroSkip}. In a party only the skipper's press counts, and the skip applies to every
     * party member in the intro's map.
     */
    public void skipBossIntro() {
        Char runner = getChr();
        if (runner == null || bossIntroSkipper(null) != runner) {
            return;
        }
        synchronized (bossIntroLock) {
            if (bossIntroStage == BossIntroSkipStage.SHOW) {
                bossIntroStage = BossIntroSkipStage.ARMED;
                runner.write(FieldPacket.fieldEffect(FieldEffect.screenOverlay(true)));
                runner.write(UserLocal.bossIntroSkipButton(BossIntroSkipStage.ARMED));
                return;
            }
            if (bossIntroStage != BossIntroSkipStage.ARMED || !uiLocked) {
                return;
            }
        }
        List<Char> party = bossIntroParty(null);
        applyBossIntroSkip();
        for (Char member : party) {
            if (member != runner) {
                member.getScriptManager().applyBossIntroSkip();
            }
        }
    }

    /** The skip for this player: the skipper's second press, or for a party member the skipper's. */
    private void applyBossIntroSkip() {
        Char runner = getChr();
        synchronized (bossIntroLock) {
            if (runner == null || !uiLocked || !inBossIntro()) {
                return;
            }
            bossIntroStage = BossIntroSkipStage.CLOSE;
            sceneSkipping = true;
            stopBossIntroEvents();
            getNpcScriptInfo().setMessageType(NpcMessageType.AskIngameDirection);
            runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.skipped()));
            runner.write(ScenePacket.illustrationShow("skip", BOSS_INTRO_SKIP_TRANSITION, false, 0, 0, 0,
                    BOSS_INTRO_SKIP_TRANSITION_FADE_MS, true, 1, BOSS_INTRO_SKIP_TRANSITION_ALPHA));
            runner.write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.delay(BOSS_INTRO_SKIP_END_MS)));
            if (bossIntroButtonShown) {
                runner.write(UserLocal.bossIntroSkipButton(BossIntroSkipStage.CLOSE));
            }
            bossIntroButtonShown = false;
        }
        for (var si : getScripts().values()) {
            if (si != null && si.isWaiting()) {
                si.addResponse(1);
            }
        }
    }

    private void stopBossIntroEvents() {
        for (ScheduledFuture event : getEvents().keySet()) {
            if (!eventsBeforeBossIntro.contains(event)) {
                EventManager.stopTimer(event);
                getEvents().remove(event);
            }
        }
    }

    /**
     * Where a boss intro's own scene ends, before its boss guides and its unlock: after a skip, waits for the
     * client to answer the transition's delay and fades out as GMS does (blind mode 3); the guides then show as
     * after a full intro. A press from here on does nothing.
     *
     * @return whether the intro was skipped
     */
    public boolean finishBossIntroSkip() {
        boolean skipped;
        synchronized (bossIntroLock) {
            skipped = bossIntroStage == BossIntroSkipStage.CLOSE;
            bossIntroStage = null;
            bossIntroButtonShown = false;
            eventsBeforeBossIntro = Set.of();
        }
        if (!skipped) {
            return false;
        }
        sceneSkipping = false;
        ScriptType type = getLastActiveScriptType();
        ScriptInfo si = type == null ? null : getScriptInfoByType(type);
        if (si != null && si.isActive()) {
            si.awaitResponse(BOSS_INTRO_SKIP_END_MS + BOSS_INTRO_SKIP_ANSWER_GRACE_MS);
        }
        blind(1, BLIND_ALPHA_FULL, 0, 0, 0, 0, BOSS_INTRO_SKIP_BLIND_MODE);
        return true;
    }

    private void endBossIntroSkip() {
        synchronized (bossIntroLock) {
            bossIntroStage = null;
            bossIntroButtonShown = false;
            eventsBeforeBossIntro = Set.of();
        }
    }

    private Instance partySceneInstance() {
        Char chr = getChr();
        Instance instance = chr == null ? null : chr.getInstance();
        return instance != null && instance.isParty() && instance.getParty() != null ? instance : null;
    }

    /** @return whether this character's skip button ends the scene: always outside a party instance */
    private boolean leadsPartyScene() {
        Instance instance = partySceneInstance();
        if (instance == null) {
            return true;
        }
        Party party = instance.getParty();
        return party.hasCharAsLeader(getChr())
                || instance.getChars().stream().noneMatch(c -> c != null && party.hasCharAsLeader(c) && c.isOnline());
    }

    /** The others in this party instance's field whose scene the leader's skip also ends. */
    private List<Char> partySceneMembers() {
        Instance instance = partySceneInstance();
        Char runner = getChr();
        Field field = runner == null ? null : runner.getField();
        if (instance == null || field == null || !leadsPartyScene()) {
            return List.of();
        }
        List<Char> members = new ArrayList<>();
        for (Char c : field.getChars()) {
            if (c != getChr() && instance.getChars().contains(c) && c.getScriptManager().isUiLocked()) {
                members.add(c);
            }
        }
        return members;
    }

    public void setInGameDirectionMode(boolean lockUI, boolean blackFrame, boolean forceMouseOver, boolean showUI) {
        markDirectionMode(lockUI);
        writeToChr(UserLocal.setInGameDirectionMode(lockUI, blackFrame, forceMouseOver, showUI));
    }

    /**
     * Clears the temporary skill bar. Like the reference, the argument is not used as a set index.
     */
    public void setTemporarySkillSet(int skillSet) {
        writeToChr(FieldPacket.setTemporarySkillSet(0));
    }

    public void lockUI() {
        curNodeEventEnd(true);
        setTemporarySkillSet(0);
        lockInGameUI(true, false);
    }

    public void unlockUI() {
        curNodeEventEnd(false);
        setTemporarySkillSet(0);
        lockInGameUI(false, true);
    }

    public void curNodeEventEnd(boolean enable) {
        setCurNodeEventEnd(enable);
        chrOrStop().write(FieldPacket.curNodeEventEnd(enable));
    }

    public void setCurNodeEventEnd(boolean curNodeEventEnd) {
        this.curNodeEventEnd = curNodeEventEnd;
    }

    /** Whether a script turned direction node events on (server-driven characters follow the next node then). */
    public boolean isCurNodeEventEnd() {
        return curNodeEventEnd;
    }

    public void progressMessageFont(int fontNameType, int fontSize, int fontColorType, int fadeOutDelay, String message) {
        ProgressMessageFontType type = ProgressMessageFontType.getByVal(fontNameType);
        ProgressMessageColourType colour = ProgressMessageColourType.getByVal(fontColorType);
        if (colour == null || type == null) {
            log.warn(String.format("Could not find fontType %d or ColourType %d", fontNameType, fontColorType));
            return;
        }
        progressMessageFont(type, fontSize, colour, fadeOutDelay, message);
    }

    public void progressMessageFont(ProgressMessageFontType fontType, int fontSize, ProgressMessageColourType colour, int fadeOutDelay, String msg) {
        writeToChr(UserPacket.progressMessageFont(fontType, fontSize, colour, fadeOutDelay, msg));
    }

    public void progressMessageFont(String msg) {
        progressMessageFont(3, 20, 20, 0, msg);
    }

    /** No-op, as in the reference. */
    public void setStandAloneMode(boolean enable) {
    }

    public void setDirectionMode(boolean show, int unk) {
        chrOrStop().write(UserLocal.setDirectionMode(show, unk));
    }

    public void openUIWithOption(int uiID, int option) {
        chrOrStop().write(FieldPacket.openUIWithOption(uiID, option, new int[0]));
    }

    public void openUIWithOption(UIType uiType, int option) {
        openUIWithOption(uiType.getVal(), option);
    }

    public void openUIWithOption(int uiID, int option, int extra) {
        chrOrStop().write(FieldPacket.openUIWithOption(uiID, option, new int[]{extra}));
    }

    /** Highlights a rectangle (left, top, right, bottom) of a window for a guide; all zero marks the whole window. */
    public void highlightUI(int uiId, int left, int top, int right, int bottom) {
        chrOrStop().write(UIGuidePacket.highlight(getChr().getFieldID(), uiId, left, top, right, bottom));
    }

    public void clearUIHighlights() {
        chrOrStop().write(UIGuidePacket.clear(getChr().getFieldID()));
    }

    /** A quest record watch of a guide, sent on its own (the script's last call is hyperBlinkGuideWatch). */
    public void uiGuideWatch(int questId, String key, String value) {
        chrOrStop().write(UIGuidePacket.watch(getChr().getFieldID(), questId, key, value));
    }

    public void moveUI(int uiId, int x, int y) {
        chrOrStop().write(FieldPacket.uiWindowPosition(uiId, x, y));
    }

    /** Spawns the NPC at the position for this character's direction scene; returns its object id (0 if the NPC is unknown). */
    public int sendNpcController(int npcId, int x, int y) {
        return sendNpcController(npcId, x, y, true);
    }

    /** As above, facing left or right: GMS sets each scene NPC's facing in the packet that spawns it. */
    public int sendNpcController(int npcId, int x, int y, boolean faceLeft) {
        return spawnNpcGetObjectId(npcId, x, y, !faceLeft);
    }

    /** True hands the NPC to this character, false removes it from the map. */
    public void sendNpcController(int objectId, boolean controller) {
        if (objectId == 0) {
            return;
        }
        Life life = getField().getLifeByObjectID(objectId);
        if (!(life instanceof Npc)) {
            return;
        }
        if (controller) {
            chrOrStop().write(NpcPool.npcChangeController((Npc) life, true));
        } else {
            getField().removeLife(life);
        }
    }

    public void localEmotion(int emotion, int duration, boolean byItemOption) {
        chrOrStop().write(UserLocal.emotion(emotion, duration, byItemOption));
    }


    // Field-related methods -------------------------------------------------------------------------------------------

    public boolean fieldExists(int fieldId) {
        return FieldData.getFieldInfoById(fieldId) != null;
    }

    public void warpField(int fieldId, int portalId) {
        for (Char chrz : new HashSet<>(getField().getChars())) {
            chrz.warp(fieldId, portalId);
        }
    }

    public void warpField(int fieldId) {
        for (Char chrz : new HashSet<>(getField().getChars())) {
            chrz.warp(fieldId, 0);
        }
    }

    @Override
    public void warp(int fieldId) {
        warp(fieldId, 0);
    }

    public void warp(int fieldId, boolean executeAfterScript) {
        warp(fieldId, 0, executeAfterScript, false);
    }

    @Override
    public void warp(int fieldId, int portalId) {
        warp(fieldId, portalId, true, false);
    }

    public void warp(int fieldId, int portalId, boolean instanceField) {
        warp(fieldId, portalId, true, instanceField);
    }

    public void warp(int fieldId, int portalId, boolean executeAfterScript, boolean instanceField) {
        Char chr = getChr();
        int landing = StorySkipModule.landingField(chr, fieldId);
        if (landing != fieldId) {
            fieldId = landing;
            portalId = 0;
        }
        ScriptType type = getLastActiveScriptType();
        if ((type == ScriptType.Portal || type == ScriptType.Field) && fieldId != FieldConstants.UNKNOWN_FIELD_ID
                && FieldData.getFieldInfoById(fieldId) == null) {
            // a warp to a map the game no longer has stays shut instead of sending players to Henesys; a field script
            // (a boss death script run outside its boss map) just stops
            log.warn(type + " script warp to missing field " + fieldId);
            if (type == ScriptType.Portal) {
                chr.chatMessage(SystemNotice, "This way is closed.");
            }
            return;
        }
        if (executeAfterScript) {
            FieldTransferInfo fti = getFieldTransferInfo();
            fti.setFieldId(fieldId);
            fti.setPortal(portalId);
            fti.setIsInstanceField(instanceField);
        } else if (chr != null) {
            chr.warp(fieldId, portalId);
        }
    }

    public void changeChannelAndWarp(int channel, int fieldID, boolean executeAfterScript, boolean instanceField) {
        if (executeAfterScript) {
            FieldTransferInfo fti = getFieldTransferInfo();
            fti.setChannel(channel);
            fti.setFieldId(fieldID);
            fti.setIsInstanceField(instanceField);
        } else {
            Client c = getChr().getClient();
            c.setOldChannel(c.getChannel());
            getChr().changeChannelAndWarp((byte) channel, fieldID);
        }
    }

    public void changeChannelAndWarp(int channel, int fieldID) {
        changeChannelAndWarp(channel, fieldID, true, false);
    }

    @Override
    public int getFieldID() {
        return getField().getId();
    }

    public void warpInstanceOut() {
        warpInstance(-1, false, 0, false);
    }

    /** A house map's onUserEnter (myHomeOnUserEnter): sends the Home's actors (Home). */
    public void enterHome() {
        Home.onUserEnter(getChr());
    }

    /** As {@link #enterHome()}, with Home test options (Home.onUserEnter). */
    /** Unlocks Home Construction templates (a blueprint); returns how many weren't unlocked yet. */
    public int unlockHomeTemplates(int... templates) {
        return Home.unlockTemplates(getChr(), templates);
    }

    /** Unlocks a Home building customization (a Construction part item); false when already owned. */
    public boolean unlockHomePart(int itemId) {
        return Home.unlockPart(getChr(), itemId);
    }

    /** Puts a furniture item into the Home furnishing storage; false when the storage is full. */
    public boolean addHomeFurniture(int itemId) {
        return Home.addToStorage(getChr(), itemId);
    }

    public void enterHome(String options) {
        Home.onUserEnter(getChr(), options);
    }

    public void warpInstanceIn(int id, int portal) {
        warpInstance(id, true, portal, false);
    }

    public void warpInstanceIn(int id, int portalId, boolean partyAllowed) {
        warpInstance(id, true, portalId, partyAllowed);
    }

    /**
     * The next instance this script warps into (warpInstanceIn) starts with this property, so the map's first-enter
     * script can read it (e.g. the difficulty, when Normal and Hard share a map). Read it with
     * {@link #hasInstanceProperty(String)}.
     */
    public void setNextInstanceProperty(String key, Object value) {
        nextInstanceProperties.put(key, value);
    }

    /** The next instance this script warps into shows this death count with its first map's entry. */
    public void setNextInstanceDeathCount(int deathCount) {
        nextInstanceDeathCount = deathCount;
    }

    /**
     * @return whether the character's current instance has this property
     */
    public boolean hasInstanceProperty(String key) {
        Char runner = getChr();
        Instance instance = runner == null ? null : runner.getInstance();
        return instance != null && instance.hasProperty(key);
    }

    public void warpInstanceOut(int id, int portal) {
        warpInstance(id, false, portal, false);
    }

    @Override
    public void warpInstanceIn(int id) {
        warpInstance(id, true, 0, false);
    }

    @Override
    public void warpInstanceOut(int id) {
        warpInstance(id, false, 0, false);
    }

    /** Quest record value for a key, or null when the record or key is absent. */
    public String getQRValueByKey(int questId, String key) {
        Quest quest = getChr().getQuestManager().getQuestById(questId);
        if (quest == null) {
            return null;
        }
        String v = quest.getProperty(key);
        return v == null || v.isEmpty() ? null : v;
    }

    public void warpNoReturn(int id, int portal) {
        getChr().warp(id, portal);
    }

    private static final int BOSS_PARTY_QR = 102401;

    /**
     * Boss waiting room (ptBossIn): sends the party on to the boss's entrance, where its own NPC starts the fight.
     * Boss order/difficulty come from QR 102401 when set, else the waiting map's return map is used.
     */
    public void startBoss() {
        Char chr = getChr();
        if (startFromWaitingRoom(chr)) {
            return;
        }
        int target = 0;
        String order = getQRValueByKey(BOSS_PARTY_QR, "order");
        String diff = getQRValueByKey(BOSS_PARTY_QR, "diff");
        if (order != null && diff != null && order.matches("\\d+") && diff.matches("\\d+")) {
            int[] entry = net.swordie.ms.client.character.BossUiAccess.getEntry(Integer.parseInt(order), Integer.parseInt(diff));
            if (entry != null) {
                target = entry[0];
            }
        }
        if (target == 0) {
            target = getField().getInfo().getReturnMap();
        }
        setSpeakerID(MenuModule.SPEAKER);
        if (target <= 0 || target >= GameConstants.NO_MAP_ID || target == getFieldID()) {
            sendSayOkay("This boss can't be entered from here. Use the boss window (Boss button) instead.");
            return;
        }
        Party party = chr.getParty();
        if (party != null && party.getPartyLeaderID() != chr.getId()) {
            sendSayOkay("Please have your party leader talk to me.");
            return;
        }
        if (!sendAskYesNo("Head to the boss's entrance? The boss is started by the guardian there.")) {
            return;
        }
        int from = getFieldID();
        if (party != null) {
            for (Char member : party.getPartyMembersInSameField(chr)) {
                if (member.getFieldID() == from) {
                    member.warp(target);
                }
            }
        }
        chr.warp(target);
    }

    /** arrival: the maps where the fight's helper starts (null: the fight map); practiceClock 0: clock */
    private record WaitingRoom(int room, int fight, int go, int clock, String name, int[] arrival, String entryLine,
                               int practiceClock, boolean elapsed) {
        int fightClock(boolean practice) {
            return practice && practiceClock > 0 ? practiceClock : clock;
        }
    }

    /** GMS breaks the line with a lone \r. */
    static final Map<String, String> ENTRY_LINES = Map.of("Awakener",
            "\r#r* If no Awakener has been designated upon entry, the party leader will be selected as the Awakener.");

    /** resources/data/boss-waiting-rooms.tsv: GMS waiting rooms (fieldType 421) */
    private static final java.util.function.Supplier<List<WaitingRoom>> BOSS_WAITING_ROOMS =
            net.swordie.ms.loaders.DataTable.cached("boss-waiting-rooms", t -> t.rows().stream()
                    .map(r -> new WaitingRoom(r.i("room"), r.i("fight"), r.i("go"), r.i("clock"), r.str("name").trim(),
                            r.has("arrival") ? r.ints("arrival") : null, r.has("entry_line") ? ENTRY_LINES.get(r.str("entry_line").trim()) : null,
                            r.i("practice_clock", 0), r.i("elapsed", 0) == 1)).toList());

    /** @return the fight clock (s) a party leaves this waiting room with, 0 when it is no known waiting room */
    public static int waitingRoomFightClock(int room, boolean practice) {
        return BOSS_WAITING_ROOMS.get().stream().filter(w -> w.room() == room).findFirst()
                .map(w -> w.fightClock(practice)).orElse(0);
    }

    /** @return whether this map is one of GMS's boss waiting rooms (boss-waiting-rooms.tsv) */
    public static boolean isBossWaitingRoom(int field) {
        return BOSS_WAITING_ROOMS.get().stream().anyMatch(w -> w.room() == field);
    }

    /** @return whether this waiting room shows its own clock as the elapsed fight timer on entry (Damien) */
    public static boolean waitingRoomShowsElapsedClock(int room) {
        return BOSS_WAITING_ROOMS.get().stream().anyMatch(w -> w.room() == room && w.elapsed());
    }

    /** resources/data/gollux-maps.tsv: Gollux's maps for the mini map */
    private static final java.util.function.Supplier<List<Integer>> GOLLUX_MAPS =
            net.swordie.ms.loaders.DataTable.cached("gollux-maps", t -> t.rows().stream().map(r -> r.i("map")).toList());

    /** In a known waiting room inside an instance: the GMS entry question, then the party goes in and the clock restarts. */
    private boolean startFromWaitingRoom(Char chr) {
        Instance instance = chr.getInstance();
        if (instance == null) {
            return false;
        }
        for (WaitingRoom room : BOSS_WAITING_ROOMS.get()) {
            if (room.room() == getFieldID()) {
                sendIntoFight(chr, instance, room.fight(), room.go(), room.fightClock(chr.isBossPractice()), room.name(),
                        room.arrival(), room.entryLine());
                return true;
            }
        }
        // A boss that picks its fight map before the waiting room (e.g. Magnus by difficulty) stores it on the instance.
        if (instance.hasProperty(WR_FIGHT_MAP_KEY)) {
            int fight = (int) instance.getProperty(WR_FIGHT_MAP_KEY);
            int clock = (int) instance.getProperty(WR_FIGHT_CLOCK_KEY);
            String name = String.valueOf(instance.getProperty(WR_FIGHT_NAME_KEY));
            sendIntoFight(chr, instance, fight, fight, clock, name, null, null);
            return true;
        }
        return false;
    }

    /** GMS v272 asks every waiting room's entry question with parameter 0x10. */
    static final short BOSS_ENTRY_PARAM = 0x10;
    /** An NPC asking (Adobis) speaks with type 4, the ptBossIn portal (no NPC) with 8. */
    static final byte BOSS_ENTRY_NPC_SPEAKER_TYPE = 4;
    static final byte BOSS_ENTRY_PORTAL_SPEAKER_TYPE = 8;
    static final byte BOSS_ENTRY_COLOR = 0;

    /** The waiting room's entry question; the party goes in on Yes. The dialog's look is put back afterwards. */
    public boolean askBossEntry(String name) {
        return askBossEntry(name, null);
    }

    private boolean askBossEntry(String name, String entryLine) {
        NpcScriptInfo nsi = getNpcScriptInfo();
        byte speakerType = nsi.getSpeakerType();
        short param = nsi.getParam();
        byte color = nsi.getColor();
        setBossEntryLook(nsi, getLastActiveScriptType() == ScriptType.Npc);
        try {
            return sendAskYesNo(bossEntryQuestion(name, entryLine));
        } finally {
            nsi.setSpeakerType(speakerType);
            nsi.setParam(param);
            nsi.setColor(color);
        }
    }

    static void setBossEntryLook(NpcScriptInfo nsi, boolean npcAsks) {
        nsi.setSpeakerType(npcAsks ? BOSS_ENTRY_NPC_SPEAKER_TYPE : BOSS_ENTRY_PORTAL_SPEAKER_TYPE);
        nsi.setParam(BOSS_ENTRY_PARAM);
        nsi.setColor(BOSS_ENTRY_COLOR);
    }

    static String bossEntryQuestion(String name, String entryLine) {
        return "#b#e<Boss Battle Map Entry>#n#k\r\n\r\nEverything is ready. #k#nDo you want to begin the " + name
                + " battle?" + (entryLine == null ? "" : entryLine);
    }

    public static final String WR_FIGHT_MAP_KEY = "wrFightMap";
    public static final String WR_FIGHT_CLOCK_KEY = "wrFightClock";
    public static final String WR_FIGHT_NAME_KEY = "wrFightName";

    private void sendIntoFight(Char chr, Instance instance, int fightMap, int goMap, int clock, String name,
                               int[] arrivalMaps, String entryLine) {
        Party party = chr.getParty();
        if (party != null && party.getPartyLeaderID() != chr.getId()) {
            sendSayOkay("Please have your party leader talk to me.");
            return;
        }
        int from = getFieldID();
        if (askBossEntry(name, entryLine)) {
            // the answered question would otherwise still count as open and refuse the intro's skip button
            getNpcScriptInfo().reset();
            // the waiting room has no helper: from here the instance is the fight's, as if entered directly
            instance.setEnterFieldId(fightMap);
            instance.setInstanceHelper(null);
            var helper = net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory
                    .getHelperByInstance(instance);
            instance.moveToFight(from, goMap, ChampionTrials.fightClock(chr, from, clock));
            if (helper != null) {
                if (goMap == fightMap) {
                    helper.setup(instance);
                } else {
                    setupOnArrival(instance, helper, arrivalMaps != null ? arrivalMaps : new int[]{fightMap});
                }
            }
        }
    }

    /**
     * The party first sits through an intro map: the fight's helper starts once someone reaches a fight map (its
     * mechanics would otherwise run on an empty map during the intro), or after a minute if nobody does.
     */
    private static void setupOnArrival(Instance instance, net.swordie.ms.world.field.instance.instancehelper.InstanceHelper helper,
                                       int[] arrivalMaps) {
        long deadline = System.currentTimeMillis() + 60_000;
        var done = new java.util.concurrent.atomic.AtomicBoolean();
        var task = new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.ScheduledFuture<?>>();
        task.set(EventManager.addFixedRateEvent(() -> {
            if (done.get()) {
                return;
            }
            boolean there = instance.getChars().stream().anyMatch(c -> java.util.Arrays.stream(arrivalMaps)
                    .anyMatch(m -> m == c.getFieldID()));
            if (there || System.currentTimeMillis() > deadline || instance.getChars().isEmpty()) {
                if (done.compareAndSet(false, true)) {
                    var t = task.get();
                    if (t != null) {
                        t.cancel(false);
                    }
                    if (!instance.getChars().isEmpty()) {
                        helper.setup(instance);
                    }
                }
            }
        }, 250, 250));
    }

    /** ptBossOut / give-up button: leave to the boss's return map. */
    public void exitBoss() {
        setSpeakerID(MenuModule.SPEAKER);
        if (!sendAskYesNo("Do you want to leave this battle?")) {
            return;
        }
        String mapR = getQRValueByKey(BOSS_PARTY_QR, "mapR");
        int target = mapR != null && mapR.matches("\\d+") ? Integer.parseInt(mapR) : 0;
        if (target <= 0 || target >= GameConstants.NO_MAP_ID) {
            target = getField().getInfo().getReturnMap();
        }
        if (target <= 0 || target >= GameConstants.NO_MAP_ID || target == getFieldID()) {
            target = FieldConstants.HENESYS_FIELD_ID;
        }
        if (getChr().getInstance() != null) {
            warpInstanceOut(target);
        } else {
            getChr().warp(target);
        }
    }

    /** Balrog: body, the sealed left arm, the right arm and the HP-tag mob at the altar, as on GMS v272. */
    public void spawnBalrog(boolean easy) {
        int[] parts = easy ? BossConstants.EASY_BALROG_PARTS : BossConstants.NORMAL_BALROG_PARTS;
        int[] spawns = {parts[0], easy ? BossConstants.EASY_BALROG_SEAL : BossConstants.NORMAL_BALROG_SEAL, parts[2],
                easy ? BossConstants.EASY_BALROG_HP_TAG : BossConstants.NORMAL_BALROG_HP_TAG};
        for (int id : spawns) {
            spawnMob(id, 412, 258, false);
        }
    }

    /** Clears clock, mobs, drops and death counts of a boss map (in the character's current instance). */
    public void resetBossMap(int fieldId) {
        Field map = getChr().getOrCreateFieldByCurrentInstanceType(fieldId);
        if (map == null) {
            return;
        }
        if (map.getClock() != null) {
            map.getClock().removeClock();
        }
        for (Mob m : new ArrayList<>(map.getMobs())) {
            map.removeLife(m);
        }
        for (Drop d : new ArrayList<>(map.getDrops())) {
            map.removeLife(d);
        }
        for (Char c : map.getChars()) {
            c.setDeathCount(0);
            c.write(UserLocal.deathCountInfo(0));
        }
    }

    /** Lotus phase 1 entry: restarts his laser pattern (skill level 5 = four lasers). */
    public void respawnLotusLaser() {
        Field f = getChr().getField();
        Life life = f.getLifeByTemplateIds(BLACK_HEAVEN_CORE_MOB, BLACK_HEAVEN_CORE_MOB_2);
        if (!(life instanceof Mob)) {
            return;
        }
        int laser = MobSkillID.LaserAttack.getVal();
        net.swordie.ms.loaders.containerclasses.MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(laser, 1);
        net.swordie.ms.life.mob.skill.MobSkill skill = new net.swordie.ms.life.mob.skill.MobSkill();
        skill.setSkillID(laser);
        skill.setLevel(5);
        if (msi != null) {
            skill.setFixDamR(msi.getSkillStatIntValue(net.swordie.ms.life.mob.skill.MobSkillStat.fixDamR));
        }
        skill.applyEffect((Mob) life, false);
    }

    private void warpInstance(int fieldId, boolean in, int portalId, boolean partyAllowed) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        chr.getBossInfo().reset();

        Instance instance;
        if (in) {
            // warp party in if there is a party and party is allowed, solo instance otherwise
            Party party = chr.getParty();
            if (party == null || !partyAllowed) {
                instance = new Instance(chr);
            } else {
                instance = new Instance(party);
            }
            if (!nextInstanceProperties.isEmpty()) {
                nextInstanceProperties.forEach(instance::addProperty);
                nextInstanceProperties.clear();
            }
            instance.setEntryDeathCount(nextInstanceDeathCount);
            nextInstanceDeathCount = 0;
            boolean bossRun = nextInstanceBossRun;
            BossCooldown.Limit bossLimit = nextInstanceBossLimit;
            nextInstanceBossRun = false;
            nextInstanceBossLimit = null;
            if (bossRun) {
                instance.markBossRun(bossLimit);
            }
            // setup the instance & warp
            instance.setup(fieldId, portalId);
            if (bossRun) {
                instance.markBossRun(bossLimit);
            }
        } else {
            instance = chr.getInstance();
            stopEvents();
            if (instance == null) {
                // no info, just warp them; with no map named (warpInstanceOut()) the map's own way back
                if (fieldId < 0) {
                    fieldId = chr.getField() == null ? 0 : chr.getField().getInfo().getForcedReturn();
                    if (fieldId <= 0 || fieldId >= GameConstants.NO_MAP_ID) {
                        fieldId = chr.getField() == null ? 0 : chr.getField().getInfo().getReturnMap();
                    }
                    if (fieldId <= 0 || fieldId >= GameConstants.NO_MAP_ID || fieldId == chr.getFieldID()) {
                        return;
                    }
                }
                chr.setDeathCount(-1);
                chr.warp(fieldId, portalId);
            } else {

                // remove chr from eligible instance members
                int forcedReturn;
                int forcedReturnPortal;
                if (fieldId >= 0) {
                    forcedReturn = fieldId;
                    forcedReturnPortal = portalId;
                } else {
                    forcedReturn = instance.getForcedReturn();
                    forcedReturnPortal = instance.getForcedReturnPortalId();
                }

                instance.removeChar(chr, forcedReturn, forcedReturnPortal, true, true);
            }
        }
    }

    /** Opens the boss window (BossParty.img order) on the character's client. */
    public void openBossUi(int boss) {
        BossUiEntry.open(getChr(), boss);
    }

    /** A boss entrance's way out: back to where the boss window took the character from, else to the fallback map. */
    public void returnFromBossUi(int fallbackField, int fallbackPortal) {
        if (!BossUiEntry.leave(getChr())) {
            warp(fallbackField, fallbackPortal);
        }
    }

    /** @return whether the boss window moved the character to this boss, so its way out leads back (returnFromBossUi) */
    public boolean enteredByBossUi() {
        return BossUiEntry.origin(getChr()) > 0;
    }

    public void setInstanceTime(int seconds) {
        setInstanceTime(seconds, 0);
    }

    public void setInstanceTime(int seconds, int forcedReturnFieldId) {
        Char runner = getChr();
        Instance instance = runner == null ? null : runner.getInstance();
        if (instance != null) {
            if (forcedReturnFieldId != 0) {
                instance.setForcedReturn(forcedReturnFieldId);
            }
            if (instance.getRemainingTime() / 1000 < System.currentTimeMillis()) {
                // don't override old timeout value
                instance.setTimeout(seconds);
            }
        }
    }

    @Override
    public int getReturnField() {
        Char runner = returnField == 0 ? getChr() : null;
        if (runner != null) {
            // remembered across logins/channel changes (QoL)
            String saved = runner.getQuestManager().getHiddenRecord(GameConstants.FREE_MARKET_RETURN_QR);
            if (saved != null && saved.matches("\\d+")) {
                returnField = Integer.parseInt(saved);
            }
        }
        // Do this to prevent infinite returnField Loop
        if (getField().getId() == returnField || returnField < FieldConstants.HENESYS_FIELD_ID) {
            return FieldConstants.HENESYS_FIELD_ID;
        }
        return returnField;
    }

    @Override
    public void setReturnField(int returnField) {
        this.returnField = returnField;
        Char runner = returnField > 0 ? getChr() : null;
        if (runner != null) {
            runner.getQuestManager().setHiddenRecord(GameConstants.FREE_MARKET_RETURN_QR, String.valueOf(returnField));
        }
    }

    @Override
    public void setReturnField() {
        setReturnField(getFieldID());
    }

    @Override
    public boolean hasMobsInField() {
        return getAmountOfMobsInField() > 0;
    }

    public boolean hasMobsInField(int fieldId) {
        return getAmountOfMobsInField(fieldId) > 0;
    }

    public boolean hasMobsInField(int fieldId, int templateId) {
        return getAmountOfMobsInField(fieldId, templateId) > 0;
    }

    @Override
    public int getAmountOfMobsInField() {
        return getField().getMobs().size();
    }

    public int getAmountOfMobsInField(int fieldId) {
        Field field = fieldOfInstance(fieldId);
        return field == null ? 0 : field.getMobs().size();
    }

    public int getAmountOfMobsInField(int fieldId, int templateId) {
        Field field = fieldOfInstance(fieldId);
        return field == null ? 0 : (int) field.getMobs().stream()
                .filter(m -> m.getTemplateId() == templateId)
                .count();
    }

    /** The map in the character's instance; with no character, only the script's own map. */
    private Field fieldOfInstance(int fieldId) {
        Char chr = getChr();
        if (chr != null) {
            return chr.getOrCreateFieldByCurrentInstanceType(fieldId);
        }
        return getField() != null && getField().getId() == fieldId ? getField() : null;
    }

    public void killMobs() {
        List<Mob> mobs = new ArrayList<>(getField().getMobs());
        for (Mob mob : mobs) {
            mob.die(false);
        }
    }

    public void killMobs(int templateId) {
        List<Mob> mobs = new ArrayList<>(getField().getMobs());
        for (Mob mob : mobs) {
            if (mob.getTemplateId() == templateId) {
                mob.die(false);
            }
        }
    }

    public void showWeatherNoticeToField(String text, WeatherEffNoticeType type) {
        showWeatherNoticeToField(text, type, 7000); // 7 seconds
    }

    public void showWeatherNoticeToField(String text, WeatherEffNoticeType type, int duration) {
        Field field = getField();
        field.broadcastPacket(WvsContext.weatherEffectNotice(type, text, duration));
    }

    public void showEffectToField(String dir) {
        showEffectToField(dir, 0);
    }

    public void showEffectToField(String dir, int delay) {
        Field field = getField();
        field.broadcastPacket(UserPacket.effect(Effect.effectFromWZ(dir, false, delay, 4, 0)));
    }

    public void showFieldEffect(String dir) {
        showFieldEffect(dir, 0);
    }

    @Override
    public void showFieldEffect(String dir, int delay) {
        getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(dir, delay)));
    }

    /** A screen effect for the script's character only. */
    public void showFieldEffectToChr(String dir) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(dir, 0)));
    }

    @Override
    public void showObjectFieldEffect(String objectEffectName) {
        getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromObject(objectEffectName)));
    }

    @Override
    public void setPortalEnabled(String portalName, boolean enabled){
        Portal portal = getField().getInfo().getPortalByName(portalName);
        if(portal != null){
            portal.setEnabled(enabled);
        }
    }

    public void showFieldEffectToField(String dir) {
        showFieldEffect(dir, 0);
    }

    public void showFieldEffectToField(String dir, int delay) {
        Field field = getField();
        field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(dir, delay)));
    }

    public void showOffFieldEffect(String dir) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.getOffFieldEffectFromWz(dir, 0)));
    }

    public void changeBGM(String dir, int startTime, int idk) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.changeBGM(dir, startTime, idk)));
    }

    public void bgmVolumeOnly(boolean volumeOnly) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.bgmVolumeOnly(volumeOnly)));
    }

    public void bgmVolume(int volume, int fadingDuration) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.bgmVolume(volume, fadingDuration)));
    }

    public void showFieldBackgroundEffect(String dir) {
        showFieldBackgroundEffect(dir, 0);
    }

    public void showFieldBackgroundEffect(String dir, int delay) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.getFieldBackgroundEffectFromWz(dir, delay)));
    }

    public void showFadeTransition(int duration, int fadeInTime, int fadeOutTime) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.takeSnapShotOfClient2(fadeInTime, duration, fadeOutTime, true)));
    }

    public void showFade(int duration) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.takeSnapShotOfClient(duration)));
    }

    public void setFieldColour(GreyFieldType colorFieldType, short red, short green, short blue, int time) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.setFieldColor(colorFieldType, red, green, blue, time)));
    }

    public void setFieldGrey(GreyFieldType colorFieldType, boolean show) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.setFieldGrey(colorFieldType, show)));
    }

    public void removeOverlapScreen(int duration) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.removeOverlapScreen(duration)));
    }

    public void onLayer(int duration, String key, int x, int y, int z, String origin, int org, boolean postRender, int idk, boolean repeat) {
        writeToChr(FieldPacket.fieldEffect(FieldEffect.onOffLayer(0, duration, key, x, y, z, origin, org, postRender, idk, repeat)));
    }

    public void moveLayer(int duration, String key, int x, int y) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.onOffLayer(1, duration, key, x, y, 0, null, 0, false, 0, false)));
    }

    public void offLayer(int duration, String key, boolean repeat) {
        writeToChr(FieldPacket.fieldEffect(FieldEffect.onOffLayer(2, duration, key, 0, 0, 0, null, 0, false, 0, repeat)));
    }

    public void spineScreen(boolean binary, boolean loop, boolean postRender, int endDelay, String path,
                            String animationName, String keyName) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.spineScreen(binary, loop, postRender, endDelay, path, animationName, keyName)));
    }

    /** Kaling's Four Seasons hub: opens the season picker (KalingSeasonPick). */
    public void openKalingSeasonPick() {
        net.swordie.ms.world.field.instance.instancehelper.boss.KalingSeasonPick.open(getChr());
    }

    /** A boss intro spine scene, as GMS v271. */
    public void spineIntro(String key, String path, String animation) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.spineScene(key, path, animation)));
    }

    /** A boss entrance animation, as GMS v271. */
    public void bossEnterAnimation(String path) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.bossEnterAnimation(path)));
    }

    /** where GMS puts Limbo's entrance skeleton; Lotus's sits at 0, 0 */
    private static final int LIMBO_SKELETON_X = -2, LIMBO_SKELETON_Y = -273;

    /** A boss entrance skeleton at Limbo's offset, as GMS v271. */
    public void bossEnterSkeleton(String path, String animation) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.bossEnterSkeleton(path, animation, LIMBO_SKELETON_X,
                LIMBO_SKELETON_Y)));
    }

    public void offSpineScreen(String keyName, int type, String aniName, int alphaTime) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.offSpineScreen(keyName, type, aniName, alphaTime)));
    }

    @Override
    public void dropItem(int itemId, int x, int y) {
        dropItem(itemId, 1, x, y);
    }

    public void dropItem(int itemId, int quantity, int x, int y) {
        Field field = getField();
        Drop drop = new Drop(-1);
        drop.setItem(ItemData.getItemDeepCopy(itemId));
        drop.getItem().setQuantity(quantity);
        Position position = new Position(x, y);
        drop.setPosition(position);
        field.drop(drop, position, true);
    }

    @Override
    public void dropItems(Set<Tuple<Integer, Integer>> dropInfos, int x, int y, int ownerId) {
        Set<DropInfo> dropInfoSet = new HashSet<>();
        for (Tuple<Integer, Integer> dropInfo : dropInfos) {
            int itemid = dropInfo.getLeft(); // itemId
            int chance = dropInfo.getRight(); // per 10,000

            DropInfo di = new DropInfo(itemid, chance); // add min/max Quantity if needed
            dropInfoSet.add(di);
        }

        getField().drop(dropInfoSet, new Position(x, y), ownerId);
    }

    public void dropItemsWithQuantity(List<List<Integer>> drops, int x, int y, int ownerId) {
        Set<DropInfo> dropInfoSet = new HashSet<>();
        for (var drop : drops) {
            var itemid = drop.get(0);
            var quantity = drop.get(1);

            DropInfo di = new DropInfo(itemid, 10000);
            di.setMinQuant(quantity);
            di.setMaxQuant(quantity);
            dropInfoSet.add(di);
        }

        getField().drop(dropInfoSet, new Position(x, y), ownerId);
    }

    @Override
    public Set<DropInfo> genDropInfoFromPyTuples(List<PyTuple> tuples) {
        Set<DropInfo> dropInfos = new HashSet<>();
        for (PyTuple tuple : tuples) {
            int itemId = (int) tuple.get(0);
            int chance = (int) tuple.get(1);

            dropInfos.add(new DropInfo(itemId, chance));
        }

        return dropInfos;
    }

    public Set<DropInfo> genDropInfoQuantityFromPyTuples(List<List<Integer>> tuples) {
        Set<DropInfo> dropInfos = new HashSet<>();
        for (var tuple : tuples) {
            int itemId = tuple.get(0);
            int quantity = tuple.get(1);

            dropInfos.add(new DropInfo(itemId, 10000));
        }

        return dropInfos;
    }

    @Override
    public Position newPosition(int x, int y) {
        return new Position(x, y);
    }

    @Override
    public void teleportInField(Position position) {
        chrOrStop().write(FieldPacket.teleport(position, getChr()));
    }

    @Override
    public void teleportInField(int x, int y) {
        teleportInField(new Position(x, y));
    }

    public void teleportInScene(int x, int y) {
        Char chr = getChr();
        Position position = new Position(x, y);
        chr.setPosition(position);
        // the character's own id: GMS looks like 0 here, but that is the id being blanked the character's id
        // (sent as 0, the teleport didn't apply and the character disappeared)
        chr.write(FieldPacket.sceneTeleport(chr.getId(), position));
    }

    @Override
    public void teleportToPortal(int portalId) {
        Portal portal = getField().getInfo().getPortalByID(portalId);
        if (portal != null) {
            Position position = new Position(portal.getX(), portal.getY());
            getChr().setPosition(position.deepCopy()); // the server knows where it is right away (the client reports later)
            chrOrStop().write(FieldPacket.teleport(position, getChr()));
        }
    }

    /** Moves the character to the portal through the TELEPORT portal form (the client places it by the portal id). */
    public void teleportByPortal(int portalId) {
        Portal portal = getField().getInfo().getPortalByID(portalId);
        if (portal != null) {
            Char chr = chrOrStop();
            Position position = new Position(portal.getX(), portal.getY());
            chr.setPosition(position.deepCopy());
            chr.write(FieldPacket.teleport(position, chr, portal));
        }
    }

    /** A scene teleport to rise pixels above the portal. */
    public void teleportInSceneAbovePortal(int portalId, int rise) {
        Portal portal = getField().getInfo().getPortalByID(portalId);
        if (portal != null) {
            teleportInScene(portal.getX(), portal.getY() - rise);
        }
    }

    public Drop getDropInRect(int itemID, Rect rect) {
        Field field = getField();
        if (field == null) {
            field = getField();
        }
        return field.getDropsInRect(rect).stream()
                .filter(drop -> drop.getItem() != null && drop.getItem().getItemId() == itemID)
                .findAny().orElse(null);
    }

    @Override
    public Drop getDropInRect(int itemID, int rectRange) {
        return getDropInRect(itemID, new Rect(
                new Position(
                        getChr().getPosition().getX() - rectRange,
                        getChr().getPosition().getY() - rectRange),
                new Position(
                        getChr().getPosition().getX() + rectRange,
                        getChr().getPosition().getY() + rectRange))
        );

    }

    public void changeFoothold(String footholdName, boolean show) {
        changeFoothold(footholdName, show, 0, 0);
    }

    public void changeFoothold(String footholdName, boolean show, int x, int y) {
        getField().broadcastPacket(FieldPacket.footholdAppear(footholdName, show, new Position(x, y)));
    }

    public void createFallingCatcher(String templateStr, int hpR, int amount, int chance) {
        Field field = getField();
        List<Position> positions = new ArrayList<>();
        for (int i = 0; i < amount; i++) {
            if (Util.succeedProp(chance)) {
                positions.add(Util.getRandomFromCollection(field.getInfo().getFootholds().values()).getRandomPosition());
            }
        }
        createFallingCatcher(templateStr, hpR, positions);
    }

    public void createFallingCatcher(String templateStr, int hpR, List<Position> positions) {
        FallingCatcher fallingCatcher = new FallingCatcher(templateStr, hpR, positions);
        getField().broadcastPacket(LucidFieldPacket.createFallingCatcher(fallingCatcher));
    }

    // Life-related methods --------------------------------------------------------------------------------------------


    // NPC methods
    @Override
    public void spawnNpc(int npcId, int x, int y) {
        Npc npc = NpcData.getNpcDeepCopyById(npcId);
        if (npc == null) {
            return; // not in this version's Npc.wz (logged by NpcData)
        }
        Position position = new Position(x, y);
        npc.setPosition(position);
        npc.setCy(y);
        npc.setRx0(x - 50);
        npc.setRx1(x + 50);
        Foothold fh = getField().findFootHoldBelow(new Position(x, y - 2));
        if (fh != null) {
            npc.setFh(getField().findFootHoldBelow(new Position(x, y - 2)).getId());
        }
        npc.setNotRespawnable(true);

        getField().spawnLife(npc, getChr());
    }

    /** Spawns the NPC unless the field already has one (for map scripts that run on every entry). */
    public void spawnNpcIfAbsent(int npcId, int x, int y) {
        if (!(getField().getLifeByTemplateId(npcId) instanceof Npc)) {
            spawnNpc(npcId, x, y);
        }
    }

    @Override
    public void spawnNpc(int npcId, int x, int y, boolean flip) {
        spawnNpcGetObjectId(npcId, x, y, flip);
    }

    /** spawnNpc that returns the NPC's object id (0 if not in the data), for scenes with several of one NPC. */
    public int spawnNpcGetObjectId(int npcId, int x, int y, boolean flip) {
        return spawnNpcGetObjectId(npcId, x, y, flip, 0);
    }

    /**
     * spawnNpcGetObjectId with a fade-in: GMS (GMS 272.3) spawns Alvin in the first-visit scene with
     * 1000 in the spawn field after the notice board type (Npc.alpha), and he fades in over about a second.
     */
    public int spawnNpcGetObjectId(int npcId, int x, int y, boolean flip, int fadeInMs) {
        return spawnNpcGetObjectId(npcId, x, y, flip, fadeInMs, -1);
    }

    /**
     * spawnNpcGetObjectId on a given foothold (fh &lt; 0: the one below (x, y) in this field). A Home is drawn from its
     * template map, whose footholds the field's own don't match: GMS spawns the house's scene NPCs on foothold 3, the
     * house floor (GMS 272.3).
     */
    public int spawnNpcGetObjectId(int npcId, int x, int y, boolean flip, int fadeInMs, int fh) {
        Npc npc = NpcData.getNpcDeepCopyById(npcId);
        if (npc == null) {
            return 0; // not in this version's Npc.wz (logged by NpcData)
        }
        Position position = new Position(x, y);
        npc.setPosition(position);
        npc.setCy(y);
        npc.setRx0(x - 50);
        npc.setRx1(x + 50);
        npc.setFlip(flip);
        npc.setMove(npc.isForceMove());
        npc.setAlpha(fadeInMs);
        Foothold below = fh >= 0 ? null : getField().findFootHoldBelow(new Position(x, y - 2));
        if (fh >= 0) {
            npc.setFh(fh);
        } else if (below != null) {
            npc.setFh(below.getId());
        }
        npc.setNotRespawnable(true);
        if (npc.getField() == null) {
            npc.setField(getField());
        }

        getField().spawnLife(npc, getChr());
        return npc.getObjectId();
    }

    @Override
    public void removeNpc(int npcId) {
        var npc = getField().getNpcs().stream()
                .filter(n -> n.getTemplateId() == npcId)
                .findFirst()
                .orElse(null);
        if (npc instanceof Npc) {
            getField().removeLife(npc);
        }
    }

    @Override
    public void openNpc(int npcId) {
        Npc npc = NpcData.getNpcDeepCopyById(npcId);
        String script;
        if (npc.getScripts().size() > 0) {
            script = npc.getScripts().get(0);
        } else {
            script = String.valueOf(npc.getTemplateId());
        }
        getChr().getScriptManager().startScript(npc.getTemplateId(), npcId, script, ScriptType.Npc, null);
    }

    public boolean hasShop(int shopID) {
        return NpcData.getShopById(shopID) != null;
    }

    @Override
    public void openShop(int shopID) {
        NpcShopDlg nsd = NpcData.getShopById(shopID);
        if (nsd != null) {
            if (getChr().getShop() == null) {
                getChr().setShop(nsd);
                if(shopID == GameConstants.COLLECTOR_NPC) {
                    if (ShopModule.gmsCrystalRules(getChr())) {
                        PowerCrystalSales.sync(getChr());
                    }
                    chrOrStop().write(ShopDlg.shopCollectorInit(getChr()));
                }

                chrOrStop().write(ShopDlg.openShop(getChr(), 0, nsd));
            }
        } else {
            chat(String.format("Could not find shop with id %d.", shopID));
            log.error(String.format("Could not find shop with id %d.", shopID));
        }
    }

    @Override
    public void openTrunk(int npcTemplateID) {
        if(getChr() == null || getChr().isOnline() == false) {
            log.error(String.format("[CharId: %d] tried to open trunk while being offline.", chr.getId()));
            return;
        }
        getChr().setInTrunk(true); // storage requests are only accepted while the storage is open
        chrOrStop().write(FieldPacket.trunkDlg(TrunkDlg.open(npcTemplateID, getChr().getAccount().getTrunk())));
    }

    @Override
    public void setSpeakerID(int templateID) {
        NpcScriptInfo nsi = getNpcScriptInfo();
        nsi.removeParam(NpcScriptInfo.Param.PlayerAsSpeaker);
        boolean isNotCancellable = nsi.hasParam(NpcScriptInfo.Param.NotCancellable);
        nsi.setTemplateID(templateID);
        if (isNotCancellable) {
            nsi.addParam(NpcScriptInfo.Param.NotCancellable);
        }
    }

    public void setInnerOverrideSpeakerTemplateID(int templateID) {
        getNpcScriptInfo().setInnerOverrideSpeakerTemplateID(templateID);
    }

    @Override
    public void setOverrideSpeakerTemplateID(int templateID) {
        getNpcScriptInfo().setOverrideSpeakerTemplateID(templateID);
    }

    @Override
    public void setSpeakerType(byte speakerType) {
        NpcScriptInfo nsi = getNpcScriptInfo();
        nsi.setSpeakerType(speakerType);
    }

    public void hideNpcByTemplateId(int npcTemplateId, boolean hide) {
        hideNpcByTemplateId(npcTemplateId, hide, hide);
    }

    @Override
    public void hideNpcByTemplateId(int npcTemplateId, boolean hideTemplate, boolean hideNameTag) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(npcTemplateId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[hideNpcByTemplateId] npc %d is null or not an instance of Npc", npcTemplateId));
            return;
        }
        chrOrStop().write(NpcPool.npcViewOrHide(life.getObjectId(), !hideTemplate, !hideNameTag));
    }

    public void hideNpcByObjectId(int npcObjId, boolean hide) {
        hideNpcByObjectId(npcObjId, hide, hide);
    }

    /** As hideNpcByObjectId, if the character is still in that map (for a delayed call: object ids are per map). */
    public void hideNpcInField(int fieldId, int npcObjId, boolean hide) {
        Char runner = getChr();
        if (runner != null && runner.getFieldID() == fieldId) {
            hideNpcByObjectId(npcObjId, hide, hide);
        }
    }

    @Override
    public void hideNpcByObjectId(int npcObjId, boolean hideTemplate, boolean hideNameTag) {
        Field field = getField();
        Life life = field.getLifeByObjectID(npcObjId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[hideNpcByObjectId] npc %d is null or not an instance of Npc", npcObjId));
            return;
        }
        chrOrStop().write(NpcPool.npcViewOrHide(life.getObjectId(), !hideTemplate, !hideNameTag));
    }

    @Override
    public void moveNpcByTemplateId(int npcTemplateId, boolean left, int distance, int speed) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(npcTemplateId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[moveNpcByTemplateId] npc %d is null or not an instance of Npc", npcTemplateId));
            return;
        }
        chrOrStop().write(NpcPool.npcSetForceMove(life.getObjectId(), left, distance, speed));
    }

    @Override
    public void moveNpcByObjectId(int npcObjId, boolean left, int distance, int speed) {
        Field field = getField();
        Life life = field.getLifeByObjectID(npcObjId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[moveNpcByObjectId] npc %d is null or not an instance of Npc", npcObjId));
            return;
        }
        chrOrStop().write(NpcPool.npcSetForceMove(life.getObjectId(), left, distance, speed));
    }

    @Override
    public void flipNpcByTemplateId(int npcTemplateId, boolean left) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(npcTemplateId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[flipNpcByTemplateId] npc %d is null or not an instance of Npc", npcTemplateId));
            return;
        }
        chrOrStop().write(NpcPool.npcSetForceFlip(life.getObjectId(), left));
    }

    @Override
    public void flipNpcByObjectId(int npcObjId, boolean left) {
        Field field = getField();
        Life life = field.getLifeByObjectID(npcObjId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[flipNpcByObjectId] npc %d is null or not an instance of Npc", npcObjId));
            return;
        }
        chrOrStop().write(NpcPool.npcSetForceFlip(life.getObjectId(), left));
    }

    public void showNpcSpecialActionByTemplateId(int npcTemplateId, String effectName) {
        showNpcSpecialActionByTemplateId(npcTemplateId, effectName, 0);
    }

    @Override
    public void showNpcSpecialActionByTemplateId(int npcTemplateId, String effectName, int duration) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(npcTemplateId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[showNpcSpecialActionByTemplateId] npc %d is null or not an instance of Npc", npcTemplateId));
            return;
        }
        chrOrStop().write(NpcPool.npcSetSpecialAction(life.getObjectId(), effectName, duration));
    }

    /** The NPC plays one of its actions once. */
    public void playNpcActionOnce(int npcTemplateId, String actionName) {
        if (getField().getLifeByTemplateId(npcTemplateId) instanceof Npc npc) {
            writeToChr(NpcPool.npcSetSpecialAction(npc.getObjectId(), actionName, 0, false));
        }
    }

    public void showNpcSpecialActionByObjectId(int npcObjId, String effectName) {
        showNpcSpecialActionByObjectId(npcObjId, effectName, 0);

    }

    @Override
    public void showNpcSpecialActionByObjectId(int npcObjId, String effectName, int duration) {
        Field field = getField();
        Life life = field.getLifeByObjectID(npcObjId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[showNpcSpecialActionByObjectId] npc %d is null or not an instance of Npc", npcObjId));
            return;
        }
        writeToChr(NpcPool.npcSetSpecialAction(life.getObjectId(), effectName, duration));
    }

    /** The NPC plays the actions in order, each for its time in ms; -1 on the last keeps it in that action. */
    public void showNpcSpecialActionsByObjectId(int npcObjId, List<String> actions, List<Integer> durationsMs) {
        if (actions.size() != durationsMs.size()) {
            log.error("[showNpcSpecialActionsByObjectId] {} actions but {} durations for npc {}", actions.size(),
                    durationsMs.size(), npcObjId);
            return;
        }
        if (getField().getLifeByObjectID(npcObjId) instanceof Npc) {
            chrOrStop().write(NpcPool.npcSetSpecialActions(npcObjId, true, actions, durationsMs));
        }
    }

    public void setNpcAlphaByObjectId(int npcObjId, int alpha, int fadeMs) {
        if (getField().getLifeByObjectID(npcObjId) instanceof Npc) {
            chrOrStop().write(NpcPool.npcSetAlpha(npcObjId, alpha, fadeMs));
        }
    }

    public void resetNpcSpecialActionByTemplateId(int templateId) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(templateId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[resetNpcSpecialActionByTemplateId] npc %d is null or not an instance of Npc", templateId));
            return;
        }
        resetNpcSpecialActionByObjectId(life.getObjectId());
    }

    public void resetNpcSpecialActionByObjectId(int objectId) {
        chrOrStop().write(NpcPool.npcResetSpecialAction(objectId));
    }

    public int getNpcObjectIdByTemplateId(int npcTemplateId) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(npcTemplateId);
        if (!(life instanceof Npc)) {
            log.debug(String.format("[getNpcObjectIdByTemplateId] npc %d is null or not an instance of Npc", npcTemplateId));
            return 0;
        }
        return life.getObjectId();
    }


    // Mob methods
    @Override
    public Mob spawnMob(int id) {
        return spawnMob(id, 0, 0, false);
    }

    @Override
    public Mob spawnMob(int id, boolean respawnable) {
        return spawnMob(id, 0, 0, respawnable);
    }

    @Override
    public Mob spawnMobOnChar(int id) {
        return spawnMob(id, getChr().getPosition().getX(), getChr().getPosition().getY(), false);
    }

    @Override
    public Mob spawnMobOnChar(int id, boolean respawnable) {
        return spawnMob(id, getChr().getPosition().getX(), getChr().getPosition().getY(), respawnable);
    }

    @Override
    public Mob spawnMob(int id, int x, int y, boolean respawnable) {
        return spawnMob(id, x, y, respawnable, 0);
    }

    public Mob spawnMob(int id, int x, int y) {
        return spawnMob(id, x, y, false, 0);
    }

    public Mob spawnMob(int id, int x, int y, long hp) {
        return spawnMob(id, x, y, false, hp);
    }

    public Mob spawnMob(int id, int x, int y, boolean respawnable, long hp) {
        return getField().spawnMob(id, x, y, respawnable, hp);
    }

    /** A boss entering with its summon effect (appearType = Effect.wz Summon.img index). */
    public Mob spawnMobAppearing(int id, int x, int y, int appearType) {
        return getField().spawnMob(id, x, y, false, 0, appearType);
    }

    public Mob spawnMobAppearing(int id, int x, int y, long hp, int appearType) {
        return getField().spawnMob(id, x, y, false, hp, appearType);
    }

    public Mob spawnMobWithAppearType(int id, int x, int y, int appearType, int option) {
        return getField().spawnMobWithAppearType(id, x, y, appearType, option);
    }

    @Override
    public void removeMobByObjId(int id) {
        getField().removeLife(id);
        getField().broadcastPacket(MobPool.leaveField(id, DeathType.ANIMATION_DEATH));
    }

    @Override
    public void removeMobByTemplateId(int id) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(id);
        if (life == null) {
            log.error(String.format("Could not find Mob by template id %d.", id));
            return;
        }
        removeMobByObjId(life.getObjectId());
    }

    public boolean isFinishedEscort(int templateID) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(templateID);
        if (!(life instanceof Mob)) {
            getChr().dispose();
            return false;
        }
        Mob mob = (Mob) life;
        boolean finished = mob.isFinishedEscort();
        if (!finished) {
            getChr().dispose();
        }
        return finished;
    }

    @Override
    public void showHP(int templateID) {
        getField().getMobs().stream()
                .filter(m -> m.getTemplateId() == templateID)
                .findFirst()
                .ifPresent(mob -> getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(mob))));
    }

    @Override
    public void showHP() {
        getField().getMobs().stream()
                .filter(m -> m.getHp() > 0)
                .findFirst()
                .ifPresent(mob -> getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(mob))));
    }


    // Reactor methods
    @Override
    public void removeReactor() {
        Field field = getField();
        Life life = field.getLifeByObjectID(getObjectIDByScriptType(ScriptType.Reactor));
        if (life instanceof Reactor) {
            field.removeLife(life.getObjectId(), false);
        }
    }

    @Override
    public void spawnReactor(int reactorId, int x, int y) {
        Field field = getField();
        Reactor reactor = ReactorData.getReactorByID(reactorId);
        reactor.setPosition(new Position(x, y));
        field.spawnLife(reactor, null);
    }

    @Override
    public boolean hasReactors() {
        Field field = getField();
        return field.getReactors().size() > 0;
    }

    @Override
    public int getReactorQuantity() {
        Field field = getField();
        return field.getReactors().size();
    }


    public int getReactorState(int reactorId) {
        Field field = getField();
        Life life = field.getLifeByTemplateId(reactorId);
        if (life != null && life instanceof Reactor) {
            Reactor reactor = (Reactor) life;
            return reactor.getState();
        }
        return -1;
    }

    public void increaseReactorState(int reactorId, int stateLength) {
        getField().increaseReactorState(getChr(), reactorId, stateLength);
    }

    public void changeReactorStateByTemplateId(int templateId, byte state, short delay, byte stateLength) {
        Field field = getField();
        Set<Reactor> reactors = field.getReactors().stream()
                .filter(r -> r.getTemplateId() == templateId)
                .collect(Collectors.toSet());

        for (var reactor : reactors) {
            reactor.setState(state);
            getField().broadcastPacket(ReactorPool.reactorChangeState(reactor, delay, stateLength));
        }
    }


    // Party-related methods -------------------------------------------------------------------------------------------

    @Override
    public Party getParty() {
        return getChr().getParty();
    }

    @Override
    public Party createSoloParty() {
        return createSoloParty(true);
    }

    /** @param announce whether the client is told about the new party now (the caller sends it otherwise) */
    public Party createSoloParty(boolean announce) {
        Party party = Party.createNewParty(
            true,
            true,
            getChr().getName() + "'s Party",
            getChr().getClient().getWorld()
        );
        party.addPartyMember(getChr());
        party.setBossSolo(true); // only for the fight: ended when its instance closes (Instance.clear)
        if (announce) {
            party.broadcast(WvsContext.partyResult(PartyResult.createNewParty(party)));
        }

        return party;
    }

    @Override
    public int getPartySize() {
        return getParty().getMembers().size();
    }

    @Override
    public boolean isPartyLeader() {
        return getChr().getParty() != null && getChr().getParty().getPartyLeaderID() == getChr().getId();
    }

    public boolean checkParty() {
        return checkParty(null);
    }

    @Override
    public boolean checkParty(BossCooldown bossCooldown) {
        return checkParty(bossCooldown, 0);
    }

    private static final boolean ADMIN_BOSS_BYPASS =
            net.swordie.ms.ServerSettings.getBoolean("test.bossEntryAdminBypass", false);

    @Override
    public boolean checkParty(BossCooldown bossCooldown, int reqLevel) {
        if (getChr().getParty() == null) {
            chat("You are not in a party.");
            return false;
        } else if (!isPartyLeader()) {
            chat("You are not the party leader.");
            return false;
        }
        boolean res = true;
        String prereqMsg = null; // the first member missing the boss's story quest
        Char leader = getChr().getParty().getPartyLeader().getChr();
        if (leader == null) {
            chat("Your leader is currently offline.");
            res = false;
        } else {
            for (PartyMember partyMember : getChr().getParty().getPartyMembers()) {
                if (partyMember != null) {
                    Char pmChr = partyMember.getChr();
                    if (pmChr == null || !pmChr.isOnline()) {
                        // (an offline member has no Char: its name comes from the party record)
                        chat(partyMember.getCharName() + " is not online.");
                        res = false;
                        continue;
                    }
                    String name = pmChr.getName();
                    if (pmChr.getField() != getChr().getField()) {
                        chat(name + " is not in the same map as you.");
                        res = false;
                    } else if (pmChr.getInstance() != null) {
                        // kinda overlaps with the above check, but to prevent weird stuff from happening
                        chat(name + " is already in their own instance.");
                        res = false;
                    } else if (bossCooldown != null && !CharacterBossClears.isAvailable(pmChr, bossCooldown)
                            && !net.swordie.ms.ext.ServerHooks.ignoresBossCooldown(pmChr, leader)) {
                        int totalMinutes = pmChr.getScriptManager().getRemainingBossCooldownMinutes(bossCooldown);
                        int hours = totalMinutes / 60;
                        int minutes = totalMinutes % 60;

                        chat(String.format("%s has recently fought this boss. Time remaining: %s hours and %s minutes.", name, hours, minutes));
                        res = false;
                    }
                    // test.bossEntryAdminBypass: admin characters skip the level and story-quest checks (boss tests)
                    boolean bypass = ADMIN_BOSS_BYPASS && pmChr.getUser().getAccountType().isGmOrAdmin();
                    if (pmChr.getLevel() < reqLevel && !bypass) {
                        chat(name + " doesn't meet the required level to enter.");
                        res = false; // every member's problems are listed, not just the first
                    }
                    int missing = bypass ? 0
                            : net.swordie.ms.client.character.BossPrereqModule.getMissingQuest(pmChr, bossCooldown);
                    if (missing != 0) {
                        chat(name + " hasn't completed " + net.swordie.ms.client.character.BossPrereqModule.questName(missing)
                                + " yet.");
                        if (prereqMsg == null) {
                            prereqMsg = net.swordie.ms.client.character.BossPrereqModule.getMessage(
                                    pmChr == getChr() ? null : name, missing);
                        }
                        res = false;
                    }
                }
            }
        }
        if (prereqMsg != null) {
            sendSayOkay(prereqMsg);
        }
        return res;
    }

    public List<Char> getOnlinePartyMembers() {
        Party party = getParty();
        if (party == null) {
            return new ArrayList<>();
        }
        return party.getOnlineChars();
    }

    public List<Char> getPartyMembersInSameField(Char chr) {
        Party party = getParty();
        if (party == null) {
            return new ArrayList<>();
        }
        List<Char> list = new ArrayList<>(party.getPartyMembersInSameField(chr));
        list.add(chr);
        return new ArrayList<>(list);
    }


    // Guild/Alliance related methods -------------------------------------------------------------------------------------------

    @Override
    public void showGuildCreateWindow() {
        chrOrStop().write(WvsContext.guildResult(GuildResult.msg(GuildType.Res_InputGuildName)));
    }

    @Override
    public boolean checkAllianceName(String name) {
        World world = getChr().getClient().getWorld();
        return world.getAlliance(name) == null;
    }

    public void incrementMaxGuildMembers(int amount) {
        Guild guild = getChr().getGuild();
        guild.setMaxMembers(guild.getMaxMembers() + amount);
        guild.broadcast(WvsContext.guildResult(GuildResult.incMaxMemberNum(guild)));
    }

    public void createAlliance(String name, Char other) {
        Alliance alliance = new Alliance(true);
        alliance.setName(name);
        alliance.addGuild(getChr().getGuild());
        alliance.addGuild(other.getGuild());
        GuildMember chrMember = getChr().getGuild().getMemberByCharID(getChr().getId());
        chrMember.setAllianceGrade(1);
        GuildMember otherMember = other.getGuild().getMemberByCharID(other.getId());
        otherMember.setAllianceGrade(2);
        allianceDao.saveOrUpdate(alliance);
        getChr().getGuild().setAlliance(alliance);
        other.getGuild().setAlliance(alliance);
        alliance.broadcast(net.swordie.ms.connection.packet.AlliancePacket.created(alliance));
        getChr().deductMoney(5000000, ProgressionLog.Sink.FEES); // hardcode-ok

        getChr().getWorld().addAlliance(alliance);
    }


    // Chat-related methods --------------------------------------------------------------------------------------------

    @Override
    public void chat(String text) {
        chatRed(text);
    }

    /**
     * Sends a developer message (e.g. "Not coded") only to Tester/GM accounts, see
     * {@link net.swordie.ms.constants.GameConstants#SHOW_DEBUG_MESSAGES_TO_PLAYERS}.
     */
    public void debugChat(String text) {
        Char runner = getChr();
        if (runner != null && runner.isDebugViewer()) {
            chatRed(text);
        }
    }

    @Override
    public void chatRed(String text) {
        Char chr = getChr();
        if (chr != null) {
            chr.chatMessage(SystemNotice, text);
        }
    }

    @Override
    public void chatBlue(String text) {
        getChr().chatMessage(Notice2, text);
    }

    public void systemMessage(String message) {
        chrOrStop().write(WvsContext.message(MessagePacket.systemMessage(message)));
    }

    public void systemMessageToField(String message) {
        getField().broadcastPacket(WvsContext.message(MessagePacket.systemMessage(message)));
    }

    public void blueChatToField(String text) {
        getField().broadcastPacket(WvsContext.broadcastMsg(BroadcastMsg.blueChat(text)));
    }

    /** The character a packet goes to; a map's own scene whose player left the map stops quietly. */
    private Char chrOrStop() {
        Char chr = getChr();
        if (chr == null) {
            throw new NullPointerException(INTENDED_NPE_MSG + " " + CHARACTER_GONE);
        }
        return chr;
    }

    /** Sends the packet to the script's character; a map's own script may have none left in the map. */
    private void writeToChr(OutPacket packet) {
        Char chr = getChr();
        if (chr != null) {
            chr.write(packet);
        }
    }

    @Override
    public void chatScript(String text) {
        Char chr = getChr();
        if (chr != null) {
            chr.chatScriptMessage(text);
        }
    }

    public void showWeatherNotice(String text, WeatherEffNoticeType type) {
        showWeatherNotice(text, type, 7000); // 7 seconds
    }

    @Override
    public void showWeatherNotice(String text, WeatherEffNoticeType type, int duration) {
        getField().broadcastPacket(WvsContext.weatherEffectNotice(type, text, duration));
    }

    /** A weather notice for the script's character only. */
    public void showWeatherNoticeToChr(String text, WeatherEffNoticeType type, int duration) {
        chrOrStop().write(WvsContext.weatherEffectNotice(type, text, duration));
    }


    // Inventory-related methods ---------------------------------------------------------------------------------------

    @Override
    public void giveMesos(long mesos) {
        getChr().addMoney(mesos);
        chrOrStop().write(WvsContext.message(MessagePacket.incMoneyMessage(mesos)));
    }

    @Override
    public void deductMesos(long mesos) {
        getChr().deductMoney(mesos, ProgressionLog.Sink.FEES);
        chrOrStop().write(WvsContext.message(MessagePacket.incMoneyMessage(-mesos)));
    }

    @Override
    public long getMesos() {
        return getChr().getMoney();
    }

    @Override
    public void giveItem(int id) {
        giveItem(id, 1);
    }

    @Override
    public void giveItem(int id, int quantity) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        chr.addItemToInventory(id, quantity, FileTime.MAX_TIME(), false);
        showQuestItemEffect(id, quantity);
    }

    /**
     * Gives a special skill ring at the level a selector coupon names (Lv. 3, 4 and 5), not above the levels its data has
     * skills for. A ring created at level 0 would only add its skill at level 1.
     */
    public void giveEquipAtLevel(int id, int level) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        Item item = ItemData.getItemDeepCopy(id);
        if (!(item instanceof Equip equip)) {
            log.error("giveEquipAtLevel: {} is not an equip, char {}", id, chr.getId());
            return;
        }
        int highest = ItemData.getEquipInfoById(id).getItemSkills().keySet().stream()
                .mapToInt(Integer::intValue).max().orElse(0);
        int ringLevel = highest > 0 ? Math.max(1, Math.min(level, highest)) : level;
        equip.setLevel((short) ringLevel);
        chr.addItemToInventory(equip.getInvType(), equip, false, true);
        showQuestItemEffect(id, 1);
    }

    /** A pet whose item never expires and whose life ends after its Item.wz life in days, as GMS gives a box's pet. */
    public void givePet(int id) {
        if (!(ItemData.getItemDeepCopy(id) instanceof PetItem pet)) {
            log.error("givePet: {} is no pet, char {}", id, getChr().getId());
            return;
        }
        var info = ItemData.getPetInfoByID(id);
        if (info != null && info.getLife() > 0) {
            pet.setDateDead(FileTime.fromEpochMillis(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(info.getLife())));
        }
        getChr().addItemToInventory(pet.getInvType(), pet, false, true);
        showQuestItemEffect(id, 1);
    }

    /** One of each item in a single inventory update with no chat line, as GMS hands out a quest's gear. */
    public boolean giveItems(List<Integer> ids) {
        List<Item> items = new ArrayList<>();
        for (int id : ids) {
            Item item = ItemData.getItemDeepCopy(id);
            if (item == null) {
                log.error("giveItems: no item {} for char {}", id, getChr().getId());
                return false;
            }
            items.add(item);
        }
        // GMS sends this update without the exclusive-request flag, as for a pet's pickup
        return InventoryModule.addItems(getChr(), items, true);
    }

    /**
     * A box's items in a single inventory update with no chat line, then their gain effect, as GMS sends the
     * Legendary Cryptic Chest's: equips with their flames rolled as they drop, the other items expiring after days.
     */
    public boolean giveBoxItems(List<Integer> ids, int days) {
        var settings = ServerFeatures.forCharacter(getChr());
        var expire = FileTime.fromEpochMillis(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days));
        List<Item> items = new ArrayList<>();
        for (int id : ids) {
            Item item = ItemData.getItemDeepCopy(id);
            if (item == null) {
                log.error("giveBoxItems: no item {} for char {}", id, getChr().getId());
                return false;
            }
            if (item instanceof Equip equip) {
                if (ItemConstants.canEquipHaveFlame(equip)) {
                    equip.randomizeFlameStats(true, settings);
                }
            } else if (days > 0) {
                item.setDateExpire(expire.deepCopy());
            }
            items.add(item);
        }
        if (!InventoryModule.addItems(getChr(), items, true)) {
            return false;
        }
        showQuestItemsEffect(ids);
        return true;
    }

    @Override
    public void showQuestItemEffect(int id, int quantity) {
        writeStepEffect(getChr(), UserPacket.effect(Effect.gainQuestItem(id, quantity)));
    }

    public void showQuestCompleteEffect() {
        Char chr = getChr();
        if (chr.getField() != null) {
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.questCompleteEffect()), chr);
        }
        writeStepEffect(chr, UserPacket.effect(Effect.questCompleteEffect()));
    }

    /** The quest-complete effect after the script's next dialog line, in an item script too (the Genesis Pass). */
    public void showQuestCompleteEffectAfterLine() {
        Char chr = getChr();
        if (chr.getField() != null) {
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.questCompleteEffect()), chr);
        }
        writeStepEffect(chr, UserPacket.effect(Effect.questCompleteEffect()), false);
    }

    /** Gives the item with no effect of its own, for a script that shows it (showQuestItemEffectAfterLine); days 0 never expire. */
    public void giveItemWithoutEffect(int id, int quantity, int days) {
        FileTime expire = days > 0
                ? FileTime.fromEpochMillis(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days)) : FileTime.MAX_TIME();
        getChr().addItemToInventory(id, quantity, expire, false);
    }

    /** One quest item effect for [item, quantity] pairs (negative for items taken), after the next dialog line, in an item script too. */
    public void showQuestItemEffectAfterLine(List<List<Integer>> items) {
        List<Tuple<Integer, Integer>> shown = new ArrayList<>();
        for (List<Integer> item : items) {
            shown.add(new Tuple<>(item.get(0), item.get(1)));
        }
        writeStepEffect(getChr(), UserPacket.effect(Effect.gainQuestItem(shown)), false);
    }

    public void showQuestItemsEffect(List<Integer> ids) {
        List<Tuple<Integer, Integer>> shown = new ArrayList<>();
        for (int id : ids) {
            shown.add(new Tuple<>(id, 1));
        }
        writeStepEffect(getChr(), UserPacket.effect(Effect.gainQuestItem(shown)));
    }

    public boolean giveItemWithExpiry(int id, int hours) {
        var item = ItemData.getItemDeepCopy(id);
        if (item == null || !canHoldSeparate(id, 1)) {
            chatRed("Please make room in your inventory first.");
            return false;
        }
        item.setDateExpire(FileTime.fromDate(LocalDateTime.now().plusHours(hours)));
        item.setQuantity(1);
        getChr().addItemToInventory(item.getInvType(), item, false, true);
        showQuestItemEffect(id, 1);
        return true;
    }

    /** Room for count separate copies of the item, one free slot each (timed items never stack). */
    public boolean canHoldSeparate(int id, int count) {
        var info = ItemData.getItemInfoByID(id);
        return info != null && getChr().getInventoryByType(info.getInvType()).getEmptySlots() >= count;
    }

    public void giveAndEquip(int id) {
        if (!ItemConstants.isEquip(id)) {
            giveItem(id);
        }
        Item equip = ItemData.getItemDeepCopy(id);
        if (equip == null) {
            return;
        }

        Char chr = getChr();
        Inventory equipInv = chr.getEquippedInventory();
        int bodyPart = ItemConstants.getBodyPartFromItem(id, chr.getAvatarData().getAvatarLook().getGender());
        Item oldEquip = equipInv.getItemBySlot(bodyPart);
        List<ItemOperation> operations = new ArrayList<>();
        if (oldEquip != null) {
            int newSlot = chr.getEquipInventory().getFirstOpenSlot();
            chr.unequip(oldEquip);
            oldEquip.setBagIndex(newSlot);
            operations.add(new ItemOperation(InventoryOperation.Move, oldEquip, (short) -bodyPart, (short) newSlot));
        }
        equip.setBagIndex(bodyPart);
        chr.equip(equip, bodyPart);
        operations.add(new ItemOperation(InventoryOperation.Add, equip, (short) -bodyPart, (short) 0));
        chr.write(WvsContext.scriptEquip(operations, oldEquip != null ? chr.nextStatChangePoint() : null));
    }

    public void giveNewSecondary(int id) {
        if (!ItemConstants.isEquip(id)) {
            giveItem(id);
        }
        getChr().giveNewSecondary(id);
    }

    public String enumerateInventory(InvType invType) {
        var inv = getChr().getInventoryByType(invType);

        StringBuilder sb = new StringBuilder();
        inv.sortItemsByIndex();
        for (var item : inv.getItemsNotInBag().stream().filter(i -> !i.isBagItemOwner()).collect(Collectors.toList())) {
            sb.append(String.format("#b#L%d##i%d##t%dl#\r\n", item.getBagIndex(), item.getItemId(), item.getItemId()));
        }
        sb.append("#k");

        return sb.toString();
    }

    public String enumerateList(String[] strings) {
        var sb = new StringBuilder();
        var i = 0;
        for (var str : strings) {
            sb.append(String.format("#b#L%d#%s#l\r\n", i++, str));
        }
        sb.append("#k");
        return sb.toString();
    }

    @Override
    public boolean hasItem(int id) {
        return hasItem(id, 1);
    }

    @Override
    public boolean isEquipped(int id) {
        return getChr().getInventoryByType(InvType.EQUIPPED).getItems().stream()
                .anyMatch(item -> item.getItemId() == id);
    }

    @Override
    public boolean hasItem(int id, int quantity) {
        return getQuantityOfItem(id) >= quantity;
    }

    /** Artifact Booster (5681074): APPLIED, or why it can't be used (AccountArtifactService.Booster); the script takes the item. */
    public String useArtifactBooster() {
        return AccountArtifactService.useBooster(getChr()).name();
    }

    /** Uses up one of the item whose script runs, also when a stop or dispose already ended that script's info. */
    public void consumeItem() {
        ScriptStart start = runningItemStart();
        if (start != null && start.pickedUp()) {
            return; // used as it was picked up: there is no stack to take from
        }
        int itemID = runningItemID();
        if (itemID == 0 || consumeItem(itemID, 1) == 0) {
            log.warn(String.format("consumeItem() took no item %d from %s (running %s)", itemID,
                    getChr() == null ? "-" : getChr().getId(), RUNNING_SCRIPT_TYPE.get()));
            throw new NullPointerException(INTENDED_NPE_MSG); // nothing taken: the script must not give its reward
        }
    }

    /** Whether the running Item script is a runOnPickup item's, used as it was picked up. */
    public boolean isRunOnPickup() {
        ScriptStart start = runningItemStart();
        return start != null && start.pickedUp();
    }

    private ScriptStart runningItemStart() {
        return RUNNING_SCRIPT_TYPE.get() == ScriptType.Item ? RUNNING_SCRIPT_START.get() : null;
    }

    private int runningItemID() {
        ScriptStart start = runningItemStart();
        if (start != null) {
            return start.parentID();
        }
        ScriptInfo si = getScriptInfoByType(ScriptType.Item);
        return si == null ? 0 : si.getParentID();
    }

    @Override
    public void consumeItem(int itemID) {
        consumeItem(itemID, 1);
    }

    @Override
    public int consumeItem(int itemID, int amount) {
        int taken = consumeItemWithoutEffect(itemID, amount);
        if (taken > 0) {
            showQuestItemEffect(itemID, -taken);
        }
        return taken;
    }

    /** Takes up to amount of the item with no effect of its own, for a script that shows it (showQuestItemEffectAfterLine); the count taken. */
    public int consumeItemWithoutEffect(int itemID, int amount) {
        int had = heldQuantity(itemID);
        getChr().consumeItem(itemID, amount, false);
        int taken = had - heldQuantity(itemID);
        getChr().giveUseCharmExp(itemID, taken); // coupons used by a script (e.g. a hair salon)
        return taken;
    }

    public void consumeItem(Item item, int amount) {
        int taken = Math.min(amount, item.getQuantity());
        getChr().consumeItem(item, amount, false);
        if (taken > 0) {
            showQuestItemEffect(item.getItemId(), -taken);
        }
    }

    private int heldQuantity(int itemID) {
        InvType invType = ItemConstants.getInvTypeByItemID(itemID);
        Inventory inventory = invType == null ? null : getChr().getInventoryByType(invType);
        return inventory == null ? 0 : inventory.getQuantity(itemID);
    }

    public void unequip(Item item) {
        if (item instanceof Equip) {
            var equip = (Equip) item;
            int oldBagIndex = item.getBagIndex();
            getChr().unequip(equip);
            equip.setBagIndex(getChr().getEquipInventory().getFirstOpenSlot());
            equip.updateToChar(getChr());
            chrOrStop().write(WvsContext.inventoryOperation(true, false, InventoryOperation.Move,
                    (short) -oldBagIndex, (short) equip.getBagIndex(), 0, equip));
            chrOrStop().write(WvsContext.inventoryOperation(true, false, InventoryOperation.Remove,
                    (short) -oldBagIndex, (short) 0, 0, equip));
        }
    }

    @Override
    public void useItem(int id) {
        ItemBuffs.giveItemBuffsFromItemID(getChr(), getChr().getTemporaryStatManager(), id);
    }

    @Override
    public int getQuantityOfItem(int id) {
        var item2 = ItemData.getItemDeepCopy(id);
        var invType = item2.getInvType();
        return getChr().getInventoryByType(invType).getQuantity(id);
    }

    @Override
    public boolean canHold(int id) {
        return getChr().canHoldItem(id, 1);
    }

    @Override
    public boolean canHold(int id, int quantity) {
        return getChr().canHold(id, quantity);
    }

    @Override
    public int getEmptyInventorySlots(InvType invType) {
        return getChr().getInventoryByType(invType).getEmptySlots();
    }

    /** Same, by inventory type number (1 = equip ... 5 = cash), as older scripts pass it. */
    public int getEmptyInventorySlots(int invType) {
        InvType type = InvType.getInvTypeByVal(invType);
        return type == null ? 0 : getEmptyInventorySlots(type);
    }

    public boolean hasAnyFullInventory() {
        for (var inv : getChr().getInventories()) {
            if (inv.isFull()) {
                return true;
            }
        }

        return false;
    }

    public boolean itemHasWantedStats(Map<String, Integer> wantedStats, int bagIndex, boolean bonus) {
        if (wantedStats.isEmpty()) {
            return false;
        }

        InvType invType = InvType.EQUIP;
        if (bagIndex >= 1000) {
            bagIndex = bagIndex % 1000;
            invType = InvType.EQUIPPED;
        }

        Equip equip = (Equip) getChr().getInventoryByType(invType).getItemBySlot(bagIndex);
        for (Map.Entry<String, Integer> entry : wantedStats.entrySet()) {
            BaseStat bs = BaseStat.getBaseStatByName(entry.getKey());
            int wantedAmount = entry.getValue();
            int amount = equip.getPotentialStat(bs, bonus);
            switch (bs) {
                case str:
                case dex:
                case inte:
                case luk:
                    amount += equip.getPotentialStat(BaseStat.allStat, bonus);
                    break;
                case strR:
                case dexR:
                case intR:
                case lukR:
                    amount += equip.getPotentialStat(BaseStat.allStatR, bonus);
                    break;
                case allStat:
                    int minAmount = equip.getPotentialStat(BaseStat.str, bonus);
                    for (BaseStat stat : BaseStat.getMainStats()) {
                        int statAmount = equip.getPotentialStat(stat, bonus);
                        if (statAmount < minAmount) {
                            minAmount = statAmount;
                        }
                    }
                    amount = minAmount;
                    break;
                case allStatR:
                    minAmount = equip.getPotentialStat(BaseStat.strR, bonus);
                    for (BaseStat stat : BaseStat.getMainStatsPerc()) {
                        int statAmount = equip.getPotentialStat(stat, bonus);
                        if (statAmount < minAmount) {
                            minAmount = statAmount;
                        }
                    }
                    amount = minAmount;
                    break;
            }
            if (amount < wantedAmount) {
                return false;
            }
        }
        return true;
    }

    public void batchRemoveItems(List<Item> items) {
        InventoryModule.removeItems(chr, items.stream().collect(Collectors.toMap(item -> item, Item::getQuantity)));
    }


    // Quest-related methods -------------------------------------------------------------------------------------------

    @Override
    public boolean completeQuest(int questID) {
        return hasQuest(questID) && isComplete(questID) && completeQuestNoCheck(questID);
    }

    @Override
    public boolean completeQuestNoCheck(int questID) {
        Char chr = getChr();
        return chr != null && chr.getQuestManager().completeQuest(questID);
    }

    @Override
    public void completeQuestNoRewards(int id) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(id);
        boolean fresh = quest == null;
        if (fresh) {
            quest = QuestData.createQuestFromId(id);
        }
        quest.setCompletedTime(FileTime.currentTime());
        quest.setStatus(QuestStatus.Completed);
        qm.addQuest(quest);
        qm.checkAndAddCompletedAccountQuest(id);
        boolean recordSentByAdd = fresh && (quest.getProperties() == null || quest.getProperties().isEmpty())
                && !QuestConstants.EX_ONLY_RECORDS.contains(id);
        if (!recordSentByAdd) {
            qm.sendRecord(quest);
        }

//        chr.chatMessage(String.format("Quest %d completed by completeQuestNoRewards", id));
    }

    @Override
    public void startQuestNoCheck(int id) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        QuestManager qm = chr.getQuestManager();
        qm.addQuest(QuestData.createQuestFromId(id));
//        chr.chatMessage(String.format("Quest %d started by startQuestNoCheck", id));
    }

    @Override
    public void startQuest(int id) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        QuestManager qm = chr.getQuestManager();
        if (qm.canStartQuestFromScript(id)) {
            qm.addQuest(QuestData.createQuestFromId(id));
        } else if (refusalDue(id)) {
            chr.chatMessage("You don't fit the requirements to start this quest, if you think this is unintended, please report it to a GM.");
        }
    }

    /** Starts the quest when its requirements are met, without a message otherwise (map-entry auto starts). */
    public boolean startQuestIfAble(int id) {
        QuestManager qm = getChr().getQuestManager();
        if (!qm.canStartQuestFromScript(id)) {
            return false;
        }
        qm.addQuest(QuestData.createQuestFromId(id));
        return true;
    }

    private final Map<Integer, Long> lastRefusal = new ConcurrentHashMap<>();

    /** The refusal message at most once a minute per quest: scripts run on every map entry would repeat it. */
    private boolean refusalDue(int questId) {
        long now = System.currentTimeMillis();
        Long last = lastRefusal.get(questId);
        if (last != null && now - last < 60_000) {
            return false;
        }
        lastRefusal.put(questId, now);
        return true;
    }

    @Override
    public boolean hasQuest(int id) {
        Char chr = getChr();
        return chr != null && chr.getQuestManager().hasQuestInProgress(id);
    }

    @Override
    public boolean hasQuestCompleted(int id) {
        Char chr = getChr();
        return chr != null && chr.getQuestManager().hasQuestCompleted(id);
    }

    /**
     * The official dialogue (Quest.wz/Say.img) of a quest whose script doesn't exist, for quest/undefined.py.
     *
     * @param part   0 = start, 1 = end
     * @param branch "say", "yes" or "no"
     */
    public List<QuestSayData.Line> getQuestSay(int questId, int part, String branch) {
        return QuestSayData.getLines(questId, part, branch);
    }

    private void questSaySpeaker(QuestSayData.Line line, int npc) {
        final int defaultSpeaker = MenuModule.SPEAKER; // Maple Administrator: lines the player says in quests without an NPC
        if (line.isUserSay()) {
            setSpeakerID(line.getNpcId() > 0 ? line.getNpcId() : npc > 0 ? npc : defaultSpeaker);
            setPlayerAsSpeaker();
        } else if (line.getNpcId() > 0) {
            setSpeakerID(line.getNpcId());
        } else if (npc > 0) {
            setSpeakerID(npc);
        } else {
            // a quest without an NPC: the player's own thoughts
            setSpeakerID(defaultSpeaker);
            setPlayerAsSpeaker();
        }
    }

    private int questSayNpc(int questId, int part, int npc) {
        if (npc > 0) {
            return npc;
        }
        net.swordie.ms.loaders.containerclasses.QuestInfo qi = QuestData.getQuestInfoById(questId);
        return qi == null ? 0 : part == 0 ? qi.getStartNpc() : qi.getEndNpc();
    }

    private void questSayLines(List<QuestSayData.Line> lines, int npc, boolean okayLast) {
        for (int i = 0; i < lines.size(); i++) {
            questSaySpeaker(lines.get(i), npc);
            if (okayLast && i == lines.size() - 1) {
                sendSayOkay(lines.get(i).getText());
            } else {
                sendNext(lines.get(i).getText());
            }
        }
    }

    /**
     * Starts a quest the official way: plays its Quest.wz/Say.img start dialogue (the last line asks to accept when
     * the quest has an accept/decline dialogue), starts the quest, then plays the lines said after accepting.
     *
     * @param npc the speaking NPC, or 0 for the quest's start NPC
     * @return whether the quest is (now) in progress
     */
    public boolean questStartDialogue(int questId, int npc) {
        if (hasQuest(questId)) {
            return true;
        }
        if (hasQuestCompleted(questId)) {
            return false;
        }
        npc = questSayNpc(questId, 0, npc);
        var say = QuestSayData.getLines(questId, 0, "say");
        var yes = QuestSayData.getLines(questId, 0, "yes");
        var no = QuestSayData.getLines(questId, 0, "no");
        if (!say.isEmpty()) {
            questSayLines(say.subList(0, say.size() - 1), npc, false);
            var last = say.get(say.size() - 1);
            questSaySpeaker(last, npc);
            if (!yes.isEmpty() || !no.isEmpty()) {
                if (!sendAskAccept(last.getText())) {
                    questSayLines(no, npc, true);
                    return false;
                }
            } else {
                sendNext(last.getText());
            }
        }
        startQuest(questId);
        if (!hasQuest(questId)) {
            return false;
        }
        questSayLines(yes, npc, true);
        return true;
    }

    /** {@link #questStartDialogue(int, int)} with the quest's start NPC. */
    public boolean questStartDialogue(int questId) {
        return questStartDialogue(questId, 0);
    }

    /**
     * Completes a quest the official way: plays its Quest.wz/Say.img end dialogue, completes it (with its rewards),
     * then plays the lines said after completing. Nothing is said if the quest's requirements aren't met.
     *
     * @param npc the speaking NPC, or 0 for the quest's end NPC
     * @return whether the quest was completed
     */
    public boolean questEndDialogue(int questId, int npc) {
        if (!hasQuest(questId) || !isComplete(questId)) {
            return false;
        }
        npc = questSayNpc(questId, 1, npc);
        questSayLines(QuestSayData.getLines(questId, 1, "say"), npc, false);
        if (!completeQuest(questId)) {
            return false;
        }
        questSayLines(QuestSayData.getLines(questId, 1, "yes"), npc, true);
        return true;
    }

    /**
     * The official stop lines (Quest.wz/Say.img) of a quest the NPC can't start or hand in: the stop/[reason] branch,
     * else stop/default, the plain stop branch, stop/npc, or any other stop branch.
     *
     * @param part   0 = start, 1 = end
     * @param reason npc, item, mob, quest, info or default (QuestManager#stopReason); null to look it up
     * @return the lines (empty if the quest has none)
     */
    public List<QuestSayData.Line> questStopLines(int questId, int part, int npc,
                                                                                 String reason) {
        if (reason == null) {
            reason = getChr().getQuestManager().stopReason(questId, part, npc);
        }
        List<String> order = new ArrayList<>();
        if (reason != null) {
            order.add("stop/" + reason);
        }
        java.util.Collections.addAll(order, "stop/default", "stop", "stop/npc", "stop/item", "stop/mob",
                "stop/quest", "stop/info");
        for (String branch : order) {
            var lines = QuestSayData.getLines(questId, part, branch);
            if (!lines.isEmpty()) {
                return lines;
            }
        }
        return java.util.Collections.emptyList();
    }

    /**
     * Plays {@link #questStopLines}: what the NPC says when the quest can't be started or handed in yet.
     *
     * @return whether anything was said
     */
    public boolean questStopDialogue(int questId, int part, int npc, String reason) {
        var lines = questStopLines(questId, part, npc, reason);
        if (lines.isEmpty()) {
            return false;
        }
        questSayLines(lines, questSayNpc(questId, part, npc), true);
        return true;
    }

    public boolean questStopDialogue(int questId, int part, int npc) {
        return questStopDialogue(questId, part, npc, null);
    }

    /** {@link #questEndDialogue(int, int)} with the quest's end NPC. */
    public boolean questEndDialogue(int questId) {
        return questEndDialogue(questId, 0);
    }

    public boolean hasHadQuest(int id) {
        return hasQuest(id) || hasQuestCompleted(id);
    }

    /** {@link QuestManager#startRecordQuest}: a quest record with no Quest.wz quest, started with the 1099 alert. */
    public void startRecordQRValue(int questId) {
        getChr().getQuestManager().startRecordQuest(questId, "", true);
    }

    /** {@link QuestManager#startRecordQuest} with a value, alert or not. */
    public void startRecordQRValue(int questId, String value, boolean alert) {
        getChr().getQuestManager().startRecordQuest(questId, value, alert);
    }

    public void createQuestWithQRValue(int questId, String qrValue, boolean ex) {
        createQuestWithQRValue(getChr(), questId, qrValue, ex);
    }

    public void createQuestWithQRValue(int questId, String qrValue) {
        createQuestWithQRValue(getChr(), questId, qrValue, true);
    }

    public void createQuestWithQRValue(Char chr, int questId, String qrValue) {
        createQuestWithQRValue(chr, questId, qrValue, true);
    }

    /**
     * Sets the Demon's job path record for the character's class. Quest.wz Check.img infoex compares the whole value,
     * so it is set, never appended ("1;1" matches neither). It goes out as both the quest record and the ex record, as
     * Mastema's quest list reads the quest record.
     */
    public void setDemonJobPath() {
        String path = JobConstants.isDemonAvenger(getChr().getJob()) ? DEMON_AVENGER_PATH : DEMON_SLAYER_PATH;
        createQuestWithQRValue(DEMON_PATH_RECORD, path, false);
        updateQRValue(DEMON_PATH_RECORD, true);
    }

    public void createQuestWithQRValue(Char character, int questId, String qrValue, boolean ex) {
        if (character == null) {
            return;
        }
        QuestManager qm = character.getQuestManager();
        Quest quest = qm.getQuestById(questId);
        if (quest == null && ex) {
            quest = qm.newExOnlyRecord(questId);
        }
        if (quest == null) {
            quest = QuestData.createQuestFromId(questId);
            quest.setQrValue(qrValue);
            qm.addCustomQuest(quest);
        }
        quest.setQrValue(qrValue);
        updateQRValue(questId, ex);
    }

    public void deleteQuest(int questId) {
        deleteQuest(getChr(), questId);
    }

    public void deleteQuest(Char chr, int questId) {
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(questId);
        if (quest == null) {
            return;
        }
        qm.removeQuest(quest.getQRKey());
    }

    public String getQRValue(int questId) {
        return getQRValue(getChr(), questId);
    }

    public String getQRValue(int questId, String questKey) {
        Char chr = getChr();
        Quest quest = chr == null ? null : chr.getQuestManager().getQuestById(questId);
        if (quest == null) {
            return "";
        }
        return quest.getProperty(questKey);
    }

    public String getQRValue(Char chr, int questId) {
        Quest quest = chr == null ? null : chr.getQuestManager().getQuestById(questId);
        if (quest == null) {
            return "";
        }
        return quest.getQRValue();
    }

    public boolean hasQuestWithValue(int qrKey, String str) {
        Quest quest = getChr().getQuestManager().getQuestById(qrKey);
        if (quest == null) {
            return false;
        }
        return quest.getQRValue().contains(str);
    }

    public void setQRValue(int questId, String qrValue) {
        setQRValue(questId, qrValue, true);
    }

    public void setQRValue(int questId, String key, String value) {
        Map<String, String> values = new HashMap<>();
        values.put(key, value);
        setQuestEx(questId, values);
    }

    /** Several keys of a quest-ex record in one message, as GMS sends the keys it changes together. */
    public void setQuestEx(int questId, Map<?, ?> values) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        Quest quest = chr.getQuestManager().putExKeys(questId, values);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    public void setQRValue(int questId, String qrValue, boolean ex) {
        setQRValue(getChr(), questId, qrValue, ex);
    }

    public void setQRValue(Char chr, int questId, String qrValue, boolean ex) {
        if (chr == null) {
            return;
        }
        Quest quest = chr.getQuestManager().getQuestById(questId);
        if (quest == null && ex) {
            quest = chr.getQuestManager().newExOnlyRecord(questId);
        }
        if (quest == null) {
            quest = QuestData.createQuestFromId(questId);
            chr.getQuestManager().addQuest(quest);
        }
        quest.setQrValue(qrValue);
        updateQRValue(questId, ex);
    }

    public void addQRValue(int questId, String qrValue) {
        addQRValue(questId, qrValue, true);
    }

    public void addQRValue(int questId, String qrValue, boolean ex) {
        String qrVal = getQRValue(questId);
        if (qrVal.equals("")) {
            createQuestWithQRValue(questId, qrValue);
            return;
        }
        setQRValue(questId, qrValue + ";" + qrVal);
        updateQRValue(questId, ex);
    }

    // ---- Rebirth (RebirthModule), used by the Lawry NPC script ----

    public int getRebirthCount() {
        return net.swordie.ms.client.character.RebirthModule.getRebirthCount(getChr());
    }

    /**
     * @return why the Char can't be reborn right now, or null if it can
     */
    public String getRebirthBlocker() {
        return net.swordie.ms.client.character.RebirthModule.getRebirthBlocker(getChr());
    }

    public String getRebirthBlockerIgnoringEquips() {
        return net.swordie.ms.client.character.RebirthModule.getRebirthBlockerIgnoringEquips(getChr());
    }

    /**
     * @return the names of the equipped items that must come off before a rebirth
     */
    public List<String> getRebirthBlockingEquipNames() {
        List<String> res = new ArrayList<>();
        for (var equip : net.swordie.ms.client.character.RebirthModule.getEquipsBlockingRebirth(getChr())) {
            String name = StringData.getItemStringById(equip.getItemId());
            res.add(name == null ? String.valueOf(equip.getItemId()) : name);
        }
        return res;
    }

    /**
     * @return null if the blocking equipment was unequipped, or why it wasn't
     */
    public String unequipForRebirth() {
        return net.swordie.ms.client.character.RebirthModule.unequipForRebirth(getChr());
    }

    public boolean rebirth() {
        return net.swordie.ms.client.character.RebirthModule.rebirth(getChr());
    }

    // Job paths (@job, see JobPathModule) --------------------------------------------------------------------------

    public List<JobPathModule.ClassChoice> getJobPathChoices() {
        return JobPathModule.getChoices(getChr());
    }

    public String[] getJobPathGroups() {
        return JobPathModule.GROUPS;
    }

    public JobPathModule.ClassChoice getPreviousClass() {
        return JobPathModule.getPreviousClass(getChr());
    }

    public boolean isBeginnerJob() {
        return JobConstants.isBeginnerJob(getChr().getJob());
    }

    public String getJobPathStatus() {
        return JobPathModule.getStatus(getChr());
    }

    /**
     * @return a message for the player: what happened, or why it didn't
     */
    public String chooseJobPath(int finalJob) {
        return JobPathModule.choosePath(getChr(), finalJob);
    }

    public boolean isComplete(int questID) {
        Char chr = getChr();
        return chr != null && chr.getQuestManager().isComplete(questID);
    }

    // Arcane River story skip (Chief Legato, see ArcaneRiverSkipModule) ---------------------------------------------

    public List<ArcaneRiverSkipModule.Area> getArcaneRiverSkipAreas() {
        return ArcaneRiverSkipModule.getSkippableAreas(getChr());
    }

    public List<ArcaneRiverSkipModule.Area> getArcaneRiverAreas() {
        return ArcaneRiverSkipModule.AREAS;
    }

    public boolean hasFifthJob() {
        return ArcaneRiverSkipModule.hasFifthJob(getChr());
    }

    /**
     * @return a message for the player: what was skipped, or why nothing was
     */
    public String skipArcaneRiver(int lastAreaIndex) {
        return ArcaneRiverSkipModule.skip(getChr(), lastAreaIndex);
    }

    public boolean isSpiegelmannShown() {
        return ArcaneRiverSkipModule.isSpiegelmannShown(getChr());
    }

    /** Nameless Town's enter script: Chief Legato's one-time offer to skip the Vanishing Journey story */
    public void offerArcaneSkipOnArrival() {
        ArcaneRiverSkipModule.offerOnArrival(getChr());
    }

    /** @return the area the open level-up prompt offers to go to, or null if it's no longer open */
    public ArcaneRiverSkipModule.Area getArcaneSkipPromptArea() {
        return ArcaneRiverSkipModule.getPromptArea(getChr());
    }

    public ArcaneRiverSkipModule.Area getArcaneSkipPromptSkippedArea() {
        return ArcaneRiverSkipModule.getPromptSkippedArea(getChr());
    }

    /** @return "Arcane River" or "Grandis" for the open level-up prompt, or null */
    public String getArcaneSkipPromptRegion() {
        return ArcaneRiverSkipModule.getPromptRegion(getChr());
    }

    /** @return whether the open prompt is the level 260 Cernium offer (the Black Mage story isn't done) */
    public boolean isCerniumSkipPrompt() {
        return ArcaneRiverSkipModule.isCerniumPrompt(getChr());
    }

    public String acceptArcaneSkipPrompt() {
        return ArcaneRiverSkipModule.acceptPrompt(getChr());
    }

    public void endArcaneSkipPrompt() {
        ArcaneRiverSkipModule.endPrompt(getChr());
    }

    /** A Quanah World [Quanah] Cutting Edge Tech quest's end: skips its Grandis area (see QuanahStorySkip) */
    public boolean completeQuanahStorySkip(int questId) {
        return QuanahStorySkip.complete(getChr(), questId);
    }

    private static volatile Map<Integer, List<String>> npcDefaultLines;

    /**
     * The default dialogue of an NPC (String.wz/Npc.img d0, d1, ...), read once from the file the server makes from
     * the game data (StringData.NPC_DEFAULT_LINES_FILE, lines of "npc id TAB text"); an older
     * scripts/npc/npc_default_lines.txt is used while that one doesn't exist yet.
     *
     * @param npcID the NPC's template id
     * @return the NPC's default lines, empty if it has none
     */
    public static List<String> getNpcDefaultLines(int npcID) {
        if (npcDefaultLines == null) {
            synchronized (ScriptManagerImpl.class) {
                if (npcDefaultLines == null) {
                    Map<Integer, List<String>> lines = new HashMap<>();
                    File file = new File(StringData.NPC_DEFAULT_LINES_FILE);
                    if (!file.exists()) {
                        file = new File(ServerConstants.SCRIPT_DIR + "/npc/npc_default_lines.txt");
                    }
                    if (file.exists()) {
                        try {
                            for (String line : java.nio.file.Files.readAllLines(file.toPath(),
                                    java.nio.charset.StandardCharsets.UTF_8)) {
                                int tab = line.indexOf('\t');
                                if (line.startsWith("#") || tab <= 0) {
                                    continue;
                                }
                                try {
                                    int id = Integer.parseInt(line.substring(0, tab).trim());
                                    String text = line.substring(tab + 1).replace("\\n", "\r\n");
                                    lines.computeIfAbsent(id, k -> new ArrayList<>()).add(text);
                                } catch (NumberFormatException ignored) {
                                }
                            }
                        } catch (IOException e) {
                            log.error("Could not read " + file.getPath(), e);
                        }
                    }
                    npcDefaultLines = lines;
                }
            }
        }
        return npcDefaultLines.getOrDefault(npcID, Collections.emptyList());
    }

    /**
     * @param npcID the NPC's template id
     * @return one of the NPC's default lines picked at random, or null if it has none
     */
    public String getRandomNpcDefaultLine(int npcID) {
        List<String> lines = getNpcDefaultLines(npcID);
        return lines.isEmpty() ? null : Util.getRandomFromCollection(lines);
    }

    /**
     * Completes a quest the Char has in progress and gives its Quest.wz rewards, if its completion requirements
     * (Check.img/1) are met and the item rewards fit in the inventory.
     *
     * @param questID the quest to complete
     * @return whether the quest got completed
     */
    public boolean tryCompleteQuest(int questID) {
        QuestManager qm = getChr().getQuestManager();
        if (!qm.isComplete(questID) || !qm.meetsCompleteRequirements(questID)) {
            return false;
        }
        return qm.completeQuest(questID);
    }

    public void updateQRValue(int questId, boolean ex) {
        Char chr = getChr();
        if (chr == null) {
            return;
        }
        Quest quest = chr.getQuestManager().getQuestById(questId);
        if (quest == null) {
            log.error(String.format("The user does not have the quest %d.", questId));
            return;
        }
        if (ex) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        } else {
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        }
    }

    /** @return today's reset day as yy/MM/dd (turns at the daily reset) */
    public String getCurrentDateAsString() {
        return net.swordie.ms.util.ResetClock.todayYYMMDD();
    }

    /** @return today's reset day in a java DateTimeFormatter pattern, e.g. "yyyy-MM-dd" */
    public String getResetDay(String pattern) {
        return net.swordie.ms.util.ResetClock.today(pattern);
    }


    // Party Quest-related methods -------------------------------------------------------------------------------------

    public String getDay() {
        return new SimpleDateFormat("EEEE", Locale.ENGLISH).format(System.currentTimeMillis());
    }

    public int getMPExpByMobId(int templateId) {
        return MonsterPark.getExpByMobId(templateId);
    }

    public int getMPReward() {
        return MonsterPark.getRewardByDay();
    }

    public long getPQExp() {
        return getPQExp(getChr());
    }

    public long getPQExp(Char chr) {
        return GameConstants.PARTY_QUEST_EXP_FORMULA(chr);
    }

    // true if everyone is good. false is someone is above max floors per day
    public boolean checkOzFloorRequirement(Char chr, Party party) {
        if (party == null) {
            var q = net.swordie.ms.client.partyquests.towerofoz.OzTowerModule.record(chr, QuestConstants.TOWER_OF_OZ_DAILY_CLEARS);
            return q.getIntProperty("tf") < OzConstants.MAX_FLOORS_PER_DAY;
        } else {
            for (var c : party.getPartyMembersInField(chr)) {
                var q = net.swordie.ms.client.partyquests.towerofoz.OzTowerModule.record(c, QuestConstants.TOWER_OF_OZ_DAILY_CLEARS);
                if (q.getIntProperty("tf") >= OzConstants.MAX_FLOORS_PER_DAY) {
                    return false;
                }
            }
            return true;
        }
    }


    // Boss-related methods --------------------------------------------------------------------------------------------

    @Override
    public void setDeathCount(int deathCount) {
        Instance info = getChr().getInstance();
        for (Char chr : info == null ? List.of(getChr()) : info.getChars()) {
            chr.startDeathCount(deathCount);
        }
    }

    public void setDeathCount2(int deathCount) {
        Char owner = getChr();
        if (owner == null) {
            return;
        }
        Instance info = owner.getInstance();
        for (Char chr : info == null ? List.of(owner) : info.getChars()) {
            chr.startDeathCounter(deathCount);
        }
    }

    public void createObstacleAtom(ObstacleAtomEnum oae, int key, int damage, int velocity, int amount, int proc) {
        createObstacleAtom(oae, key, damage, velocity, 0, amount, proc);
    }

    @Override
    public void createObstacleAtom(ObstacleAtomEnum oae, int key, int damage, int velocity, int angle, int amount, int proc) {
        Field field = getField();
        var fieldInfo = field.getInfo();
        int xLeft = fieldInfo.getVrLeft();
        int yTop = fieldInfo.getVrTop();

        ObstacleInRowInfo obstacleInRowInfo = new ObstacleInRowInfo(4, false, 5000, 0, 0, 0);
        ObstacleRadianInfo obstacleRadianInfo = new ObstacleRadianInfo(4, 0, 0, 0, 0);
        Set<ObstacleAtomInfo> obstacleAtomInfosSet = new HashSet<>();

        for (int i = 0; i < amount; i++) {
            if (Util.succeedProp(proc)) {
                int randomX = new Random().nextInt(fieldInfo.getWidth()) + xLeft;
                Position position = new Position(randomX, yTop);
                Foothold foothold = field.findFootHoldBelow(position);
                if (foothold != null) {
                    int footholdY = foothold.getYFromX(position.getX());
                    int height = position.getY() - footholdY;
                    height = height < 0 ? -height : height;

                    obstacleAtomInfosSet.add(new ObstacleAtomInfo(oae.getType(), key, position, new Position(), oae.getHitBox(),
                            damage, 0, 0, height, 0, velocity, height, angle));
                }
            }
        }

        field.broadcastPacket(FieldPacket.createObstacle(ObstacleAtomCreateType.NORMAL, obstacleInRowInfo, obstacleRadianInfo, obstacleAtomInfosSet));
    }

    public void createObstacleAtomToFoothold(ObstacleAtomEnum oae, Rect allowedFhsRect, int damage, int velocity, int angle, int amount, int chance) {
        var oact = ObstacleAtomCreateType.NORMAL;

        ObstacleInRowInfo oiri = null;
        ObstacleRadianInfo ori = null;

        var field = getField();
        if (field == null) {
            return;
        }
        var allowedFhs = field.getNonWallFootholdsWithinRect(allowedFhsRect);

        Set<ObstacleAtomInfo> atomInfos = ObstacleAtomFactory.createObstacleAtoms(oae, allowedFhs,
                field.getInfo().getVrTop(), damage, velocity, angle, chance, amount);

        chrOrStop().write(FieldPacket.createObstacle(oact, oiri, ori, atomInfos));
    }

    @Override
    public void stopFieldEvents() {
        var events = getEvents();
        if (events.size() <= 0) {
            return;
        }

        var removedTimers = new HashSet<ScheduledFuture>();
        for (var entry : events.entrySet()) {
            var st = entry.getKey();
            var isFieldEvent = entry.getValue();
            if (isFieldEvent) {
                EventManager.stopTimer(st);
                removedTimers.add(st);
            }
        }

        for (var st : removedTimers) {
            events.remove(st);
        }
    }

    public void stopEvents() {
        var events = getEvents();
        for (ScheduledFuture st : events.keySet()) {
            EventManager.stopTimer(st);
        }
        events.clear();
        Field field = getField();
        Arrays.stream(ScriptType.values()).forEach(this::stop);
        if (field != null) {
            field.broadcastPacket(FieldPacket.clock(ClockPacket.removeClock()));
        }
        var chr = getChr();
        if (chr != null) {
            chr.write(FieldPacket.updateTemporarySkillBar(0)); // resets special skill bar
            chr.getTemporaryStatManager().removeStatsBySkill(237); // Damien Stigma
        }
    }

    private Map<ScheduledFuture, Boolean> getEvents() {
        return events;
    }

    public void addEvent(ScheduledFuture event) {
        addEvent(event, false);
    }

    public void addEvent(ScheduledFuture event, boolean isFieldEvent) {
        if (event != null) { // ConcurrentHashMap: no null keys
            getEvents().put(event, isFieldEvent);
        }
    }

    public void showGolluxMiniMap() {
        Char runner = getChr();
        if (runner == null || runner.getInstance() == null) {
            return; // out of the Gollux instance already (a field script running after a warp out)
        }
        Map<String, GolluxMiniMapFieldClearType> gFieldMap = new HashMap<>();
        gFieldMap.put("clearType", GolluxMiniMapFieldClearType.Defeated);

        for (int gFieldId : GOLLUX_MAPS.get()) {
            Field gField = runner.getInstance().getFields().get(gFieldId);
            if (gField == null) {
                continue;
            }

            if (gField.hasProperty("Killed") && (boolean) gField.getProperty("Killed")) {
                gFieldMap.put(gFieldId + "", GolluxMiniMapFieldClearType.Defeated);
            } else if (gField.hasProperty("Spawned") && (boolean) gField.getProperty("Spawned")) {
                gFieldMap.put(gFieldId + "", GolluxMiniMapFieldClearType.Attacked);
            } else {
                gFieldMap.put(gFieldId + "", GolluxMiniMapFieldClearType.Unvisited);
            }
        }

        runner.getInstance().broadcast(GiantBossFieldPacket.golluxMiniMap(gFieldMap));
    }

    public void golluxPortalOpen(String happeningName) {
        getField().broadcastPacket(GiantBossFieldPacket.golluxPortalOpen(happeningName));
    }


    // Union-related methods -------------------------------------------------------------------------------------------

    public int getUnionCoin() {
        return getChr().getUnion().getUnionCoin();
    }

    public void addUnionCoin(int amount, boolean fromRaid) {
        if (fromRaid) {
            if (chr.getUnionRaid() != null) {
                chr.getUnionRaid().addUnclaimedCoins(chr, -amount);
            } else {
                return;
            }
        }
        Union union = getChr().getUnion();
        union.addUnionCoin(amount);
    }

    public int getUnionRank() {
        return getChr().getUnion().getUnionRank();
    }

    private int getUnionRankIndex() {
        int high = getUnionRank() / 100;
        int low = getUnionRank() % 100;
        return (low - 1) + (high - 1) * 5;
    }

    private boolean isMaxUnionRank() {
        return getUnionRank() == 505; // Supreme V
    }

    public String getUnionRankName() {
        return getChr().getUnion().getUnionRankName();
    }

    public String getUnionNextRankName() {
        return getChr().getUnion().getUnionNextRankName();
    }

    public boolean isMaxUnionRankReached() {
        return getChr().getUnion().isMaxRank();
    }

    /** Legion Coins needed to rank up (0 at the highest rank; the old version crashed there). */
    public int getUnionCoinReq() {
        return getChr().getUnion().getRankUpCoinReq();
    }

    /** Legion level needed to rank up (0 at the highest rank; the old version crashed there). */
    public int getUnionLevelReq() {
        return getChr().getUnion().getRankUpLevelReq();
    }

    /** The Legion level: the 40 highest level eligible characters (one Zero) added up, like on live servers. */
    public int getUnionLevel() {
        return getChr().getUnion().getUnionLevel();
    }

    public int getUnionCharacterCount() {
        return getChr().getUnion().getEligibleUnionChars().size();
    }

    public int getUnionAssignedCharacterCount() {
        return getChr().getUnion().getRankingMembers().size();
    }

    public int getUnionAssignedMaxCharacterCount() {
        return getChr().getUnion().getAttackerCount();
    }

    public int getUnionAssignedNextMaxCharacterCount() {
        int idx = getUnionRankIndex();
        if (isMaxUnionRank() || idx < 0) {
            return getUnionAssignedMaxCharacterCount();
        }
        return UnionMember.attackerCount[Math.min(idx + 1, UnionMember.attackerCount.length - 1)];
    }

    public void incrementUnionRank() {
        getChr().incrementUnionRank();
    }

    public void spawnDragonWhelps() {
        if (FieldConstants.isUnionRaidField(getFieldID()) && getChr().getInstance() != null) {
            Field field = getField();

            for (int i = 0; i < 10; i++) {
                if (field.getMobs().size() > 15) {
                    continue;
                }

                int dragon = Util.getRandomFromCollection(UnionRaid.mobs);
                Position position = Util.getRandomFromCollection(UnionRaid.positions);

                if (Util.succeedProp(5) && i == 5) {
                    dragon = GOLDEN_WYVERN_MOB; // Golden Whelp
                }
                Mob mob = field.spawnMob(dragon, position.getX(), position.getY(), false, 50_000_000L);
                Char runner = getChr();
                if (runner != null) {
                    mob.setLevel(runner.getLevel());
                }
            }
        }
    }


    // Character Temporary Stat-related methods ------------------------------------------------------------------------

    @Override
    public void giveCTS(CharacterTemporaryStat cts, int nOption, int rOption, int time) {
        TemporaryStatManager tsm = getChr().getTemporaryStatManager();
        Option o = new Option();
        o.nOption = nOption;
        o.rOption = rOption;
        o.tOption = time;
        tsm.putCharacterStatValue(cts, o);
        tsm.sendSetStatPacket();
    }

    @Override
    public void removeCTS(CharacterTemporaryStat cts) {
        TemporaryStatManager tsm = getChr().getTemporaryStatManager();
        tsm.removeStat(cts);
    }

    @Override
    public void removeBuffBySkill(int skillId) {
        TemporaryStatManager tsm = getChr().getTemporaryStatManager();
        tsm.removeStatsBySkill(skillId);
    }

    @Override
    public boolean hasCTS(CharacterTemporaryStat cts) {
        TemporaryStatManager tsm = getChr().getTemporaryStatManager();
        return tsm.hasStat(cts);
    }

    @Override
    public int getnOptionByCTS(CharacterTemporaryStat cts) {
        TemporaryStatManager tsm = getChr().getTemporaryStatManager();
        return hasCTS(cts) ? tsm.getOption(cts).nOption : 0;
    }

    @Override
    public void rideVehicle(int mountID) {
        rideVehicle(mountID, 0);
    }

    /** Puts the character on a mount the way its riding skill does: the vehicle as nOption, the skill as rOption. */
    public void rideVehicle(int mountID, int skillID) {
        TemporaryStatManager tsm = getChr().getTemporaryStatManager();
        TemporaryStatBase tsb = tsm.getTSBByTSIndex(TSIndex.RideVehicle);

        tsb.setNOption(mountID);
        tsb.setROption(skillID);
        tsm.putCharacterStatValue(RideVehicle, tsb.getOption());
        tsm.sendSetStatPacket();
    }

    public void consumeLiver() {
        if (JobConstants.isShade(chr.getJob())) {
            ((Shade) chr.getJobHandler()).extendSpiritBondMax();
        }
    }


    // InGameDirectionEvent methods ------------------------------------------------------------------------------------

    @Override
    public int moveCamera(boolean back, int speed, int x, int y) {
        if (sceneSkipping) {
            if (back) {
                // a skipped scene still brings the camera back (see sendCameraDirection)
                cameraMoved = false;
                chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraMove(true, speed, new Position(x, y))));
            }
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.AskIngameDirection);
        cameraMoved = !back;
        cameraPinned |= !back;
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraMove(back, speed, new Position(x, y))));
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, Integer.class);
    }

    public void moveCamera(int speed, int x, int y) {
        moveCamera(false, speed, x, y);
    }

    public void moveCameraBack(int speed) {
        moveCamera(true, speed, getChr().getPosition().getX(), getChr().getPosition().getY());
    }

    public void zoomCameraNoResponse(int time, int scale, int timePos, int x, int y) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoom(time, scale, timePos, new Position(x, y))));
    }

    public int zoomCamera(int time, int scale, int timePos, int x, int y) {
        return zoomCamera(time, scale, timePos, x, y, 0);
    }

    public int zoomCamera(int time, int scale, int timePos, int x, int y, int curve) {
        return zoomCamera(InGameDirectionEvent.cameraZoom(time, scale, timePos, new Position(x, y), curve));
    }

    /** A zoom with a named curve as GMS 272.3 sends it ("easy ease in"). */
    public int zoomCamera(int time, int scale, int timePos, int x, int y, String curveName) {
        return zoomCamera(InGameDirectionEvent.cameraZoom(time, scale, timePos, new Position(x, y), curveName));
    }

    private int zoomCamera(InGameDirectionEvent zoom) {
        if (sceneSkipping) {
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.AskIngameDirection);
        cameraZoomed = true;
        cameraPinned = true;
        chrOrStop().write(UserLocal.inGameDirectionEvent(zoom));
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, Integer.class);
    }

    @Override
    public int zoomCamera(int inZoomDuration, int scale, int x, int y) {
        if (sceneSkipping) {
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.AskIngameDirection);
        cameraZoomed = true;
        cameraPinned = true;
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoom(inZoomDuration, scale, 1000, new Position(x, y))));
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, Integer.class);
    }

    public void zoomCameraNoResponse(int zoomInDuration, int scale, int x, int y) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoom(zoomInDuration, scale, 1000, new Position(x, y))));
    }

    @Override
    public void resetCamera() {
        cameraPinned = false;
        cameraMoved = false;
        cameraZoomed = false;
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraOnCharacter(0))); // 0 resets the Camera
    }

    /** Takes the scene's camera zoom back to normal; the script goes on once the client answers. */
    public int zoomCameraBack() {
        cameraZoomed = false;
        return sendCameraDirection(InGameDirectionEvent.cameraZoomBack());
    }

    /** Gives the camera back to the character after a scene's camera moves; the script goes on once the client answers. */
    public int releaseCamera(int timeMs) {
        cameraPinned = false;
        return sendCameraDirection(InGameDirectionEvent.cameraReleaseFromUserPoint(timeMs));
    }

    private int sendCameraDirection(InGameDirectionEvent event) {
        if (sceneSkipping) {
            // a skipped scene still gives the camera back: without this the camera stays where the scene left it and
            // the map no longer scrolls with the player (Dark Knight's Rondo's Hat scene, 993166026)
            chrOrStop().write(UserLocal.inGameDirectionEvent(event));
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.AskIngameDirection);
        chrOrStop().write(UserLocal.inGameDirectionEvent(event));
        return awaitDirectionAnswer();
    }

    public void setCameraOnNpc(int npcTemplateId) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraOnCharacter(npcTemplateId)));
    }

    /**
     * GMS boss intros: shows the boss guide page with this key unless the character has seen it (the client keeps
     * that) and waits for the client's answer (when it is closed, 60 s at most; at once if seen).
     */
    public int sendBossGuide(String key) {
        if (sceneSkipping) {
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.AskIngameDirection);
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.bossGuide(key)));
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, Integer.class);
    }

    /**
     * A pause of a locked scene that the server times itself (the client answers nothing for it): ends early at the
     * scene's skip button, and is skipped once the scene is skipping.
     */
    public void sceneWait(int delay) {
        if (sceneSkipping) {
            return;
        }
        ScriptType type = getLastActiveScriptType();
        ScriptInfo si = type == null ? null : getScriptInfoByType(type);
        if (si != null && si.isActive()) {
            si.awaitResponse(delay);
        }
    }

    @Override
    public int sendDelay(int delay) {
        if (sceneSkipping) {
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.AskIngameDirection);
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.delay(delay)));
        return awaitDirectionAnswer();
    }

    /** A narration line over the scene; like a monologue line, the script goes on once the client answers it. */
    public int narration(String text, boolean clear, int offsetY, int fadeMs, int align, String backColor) {
        if (sceneSkipping) {
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.Monologue);
        getNpcScriptInfo().setText(text);
        chrOrStop().write(ScenePacket.narration(text, clear, offsetY, fadeMs, align, backColor));
        return awaitDirectionAnswer();
    }

    /** Field-entry replies from the preceding map may still be queued when this scene starts. */
    public void confirmedSceneEntryZoom(int scale, int x, int y) {
        cameraZoomed = true;
        cameraPinned = true;
        awaitSceneCommand(InGameDirectionEvent.cameraZoom(0, scale, 0, new Position(x, y), 0),
                InGameDirectionAsk.CAMERA_MOVE_TIME);
    }

    public void confirmedSceneDelay(int milliseconds) {
        awaitSceneCommand(InGameDirectionEvent.delay(milliseconds), InGameDirectionAsk.DELAY);
    }

    private void awaitSceneCommand(InGameDirectionEvent event, InGameDirectionAsk expected) {
        if (sceneSkipping) {
            return;
        }
        var type = getLastActiveScriptType();
        var script = getScriptInfoByType(type);
        if (script == null || !script.isActive()) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        script.expectDirection(expected);
        try {
            getNpcScriptInfo().setMessageType(NpcMessageType.AskIngameDirection);
            chrOrStop().write(UserLocal.inGameDirectionEvent(event));
            while (!sceneSkipping) {
                Object response = script.awaitResponse();
                if (response == null || !script.isActive()) {
                    throw new NullPointerException(INTENDED_NPE_MSG);
                }
                if (response == expected) {
                    return;
                }
            }
        } finally {
            script.expectDirection(null);
        }
    }

    private int awaitDirectionAnswer() {
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, Integer.class);
    }

    @Override
    public void doEventAndSendDelay(int delay, String methodName, Object... args) {
        invoke(getChr().getScriptManager(), methodName, args);
        sendDelay(delay);
    }

    @Override
    public void forcedMove(boolean left, int distance) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.forcedMove(left, distance)));
    }

    /** A forced move the script waits out: the client answers when the character has walked the distance. */
    public int forcedMove(boolean left, int distance, boolean wait) {
        if (!wait) {
            forcedMove(left, distance);
            return 1;
        }
        if (sceneSkipping) {
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.ForcedMoveDone);
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.forcedMove(left, distance, true)));
        return awaitDirectionAnswer();
    }

    @Override
    public void forcedFlip(boolean left) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.forcedFlip(left)));
    }

    @Override
    public void forcedAction(int type, int duration) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.forcedAction(type, duration)));
    }

    @Override
    public void forcedInput(int type) {
        ForcedInputType fit = ForcedInputType.getByVal(type);
        if (fit == null) {
            log.error(String.format("Unknown Forced Input Type %d", type));
            return;
        }
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.forcedInput(type)));
    }

    public void patternInputRequest(String pattern, int act, int requestCount, int time) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.patternInputRequest(pattern, act, requestCount, time)));
    }

    @Override
    public void hideUser(boolean hide) {
        writeToChr(UserLocal.inGameDirectionEvent(InGameDirectionEvent.vansheeMode(hide)));
    }

    public void showEffect(String path, int duration, int x, int y) {
        showEffect(path, duration, x, y, 0, 0, true, 0);
    }

    @Override
    public void showEffect(String path, int duration, int x, int y, int z, int npcIdForExtend, boolean onUser, int idk2) {
        writeToChr(UserLocal.inGameDirectionEvent(InGameDirectionEvent.effectPlay(path, duration, new Position(x, y), z, npcIdForExtend, onUser, idk2)));
    }

    public void showEffectOnPosition(String path, int duration, int x, int y) {
        writeToChr(UserLocal.inGameDirectionEvent(InGameDirectionEvent.effectPlay(path, duration,
                new Position(x, y), 0, 1, false, 0)));
    }

    public void showBalloonMsgOnNpc(String path, int duration, int x, int y, int templateID) {
        int objectID = getNpcObjectIdByTemplateId(templateID);
        if (objectID == 0) return;
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.effectPlay(path, duration,
                new Position(x, y), 0, objectID, false, 0)));
    }

    public void showBalloonMsgOnNpc(String path, int duration, int templateID) {
        showBalloonMsgOnNpc(path, duration, 0, -100, templateID);
    }

    public void showNpcEffectOnPosition(String path, int x, int y, int templateID) {
        int objectID = getNpcObjectIdByTemplateId(templateID);
        if (objectID == 0) return;
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.effectPlay(path, 0,
                new Position(x, y), 0, objectID, false, 0)));
    }

    public void showBalloonMsg(String path, int duration) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.effectPlay(path, duration,
                new Position(0, -100), 0, 0, true, 0)));
    }

    public int sayMonologue(String text, boolean isEnd) {
        if (sceneSkipping) {
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.Monologue);
        getNpcScriptInfo().setText(text);
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.monologue(text, isEnd)));
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, Integer.class);
    }

    public void avatarLookSet(int[] equipIDs) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.avatarLookSet(equipIDs)));
    }

    /** In-game direction event 28 with {@code value}: GMS's last event of a scene (700), see InGameDirectionEvent#sceneEnd. */
    public void directionSceneEnd(int value) {
        getChr().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.sceneEnd(value)));
    }

    public void removeAdditionalEffect() {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.removeAdditionalEffect()));
    }

    public void faceOff(int faceItemID) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.faceOff(faceItemID)));
    }

    public void monologueScroll(String msg, boolean stayModal, short align, int updateSpeedTime, int decTic) {
        chrOrStop().write(UserLocal.inGameDirectionEvent(InGameDirectionEvent.monologueScroll(msg, stayModal, align,
                updateSpeedTime, decTic)));
    }

    // Clock methods ---------------------------------------------------------------------------------------------------

    public Clock createStopWatch(int seconds) {
        return new Clock(ClockType.StopWatch, getField(), seconds);
    }

    public Clock createStopWatchForChrOnly(int seconds) {
        if (chr != null) {
            return new Clock(ClockType.StopWatch, chr, seconds);
        }

        return null;
    }

    public Clock createClock(int seconds) {
        return new Clock(ClockType.SecondsClock, getField(), seconds);
    }

    public void createClock(int hours, int minutes, int seconds) {
        int total = (int) (TimeUnit.HOURS.toSeconds(hours) + TimeUnit.MINUTES.toSeconds(minutes) + seconds);
        writeToChr(FieldPacket.clock(ClockPacket.secondsClock(total))); // a countdown; type 1 is a time of day and the client throws on seconds past 59
        addEvent(EventManager.addEvent(this::removeClock, total, TimeUnit.SECONDS));
    }

    public void removeClock() {
        writeToChr(FieldPacket.clock(ClockPacket.removeClock()));
    }

    public void createDojoClock(int seconds) {
        if (getChr().getInstance() == null) {
            return; // out of the Dojo already (a delayed call after leaving)
        }
        if (getChr().getInstance().getClockPacket() == null) {
            getChr().getInstance().setDojoTimer(seconds);
            getChr().getInstance().getField(MU_LUNG_DOJO_ATRIUM_FIELD).setProperty("StartTime", System.currentTimeMillis());
            getChr().getInstance().setForcedReturn(FieldConstants.MU_LUNG_DOJO_EXIT_FIELD);
        }
    }

    /**
     * A cleared Dojo floor stops the run's clock; the next floor's entry sends the clock again (Char.sendInstanceClock)
     * and resumes it. The client has no packet we know that freezes its own count, so it keeps showing on the cleared floor.
     */
    public void setDojoClockPaused(boolean isPaused) {
        Instance instance = getChr().getInstance();
        if (instance == null || instance.getClockPacket() == null) {
            return;
        }
        if (isPaused) {
            instance.pauseTimer();
        } else {
            instance.resumeTimer();
        }
    }

    /** Seconds of the Dojo run so far, the paused part not counted; -1 outside a run. */
    public int getDojoElapsedSec() {
        Instance instance = getChr().getInstance();
        return instance == null ? -1 : instance.getDojoElapsedSec();
    }

    public String getCurClockTime() {
        if (getChr().getInstance().getClockPacket() != null) {
            long time = getChr().getInstance().getClockPacket().getCurDuration();
            long seconds = (time / 1000) % 60;
            long minutes = ((time / 1000) - seconds) / 60;
            return String.format("%d minutes and %d seconds", minutes, seconds);
        }
        return "";
    }

    public long getCurClockTimeSec() {
        long seconds = -1;
        Char runner = getChr();
        Instance instance = runner == null ? null : runner.getInstance();
        if (instance != null && instance.getClockPacket() != null) {
            long time = instance.getClockPacket().getCurDuration();
            seconds = instance.getDojoElapsedSec() >= 0 ? instance.getDojoElapsedSec() : (time / 1000);
        }
        return seconds;
    }

    // Other methods ---------------------------------------------------------------------------------------------------

    @Override
    public boolean addDamageSkin(int itemID) {
        return chr.addDamageSkin(itemID);
    }

    @Override
    public void openUI(UIType uiType) {
        int id = uiType.getVal();
        openUI(id);
    }

    public void openUI(int id) {
        chrOrStop().write(FieldPacket.openUI(id));
    }

    @Override
    public void openDimensionalMirror() {
        chrOrStop().write(FieldPacket.openDimensionalMirror());
    }

    @Override
    public void closeUI(UIType uiType) {
        int id = uiType.getVal();
        closeUI(id);
    }

    public void closeUI(int id) {
        chrOrStop().write(FieldPacket.closeUI(id));
    }

    @Override
    public void showClearStageExpWindow(long expGiven) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.showClearStageExpWindow((int) expGiven)));
        giveExpNoMsg(expGiven);
    }

    public void removeBlowWeather() {
        writeToChr(FieldPacket.removeBlowWeather());
    }

    public void blowWeather(int itemID, String message) {
        removeBlowWeather();// removing old one if exists.
        chrOrStop().write(FieldPacket.blowWeather(itemID, message));
    }

    public void playSound(String sound) {
        playSound(sound, 100);
    }// default

    public void playSound(String sound, int vol) {
        writeToChr(FieldPacket.fieldEffect(FieldEffect.playSound(sound, vol)));
    }

    /** A sound that plays until stopSound stops it (as GMS sends a scene's helicopter sounds). */
    public void playSoundUntilStopped(String sound, int vol) {
        writeToChr(FieldPacket.fieldEffect(FieldEffect.playSoundUntilStopped(sound, vol)));
    }

    /** Stops a sound from playSoundUntilStopped; value as GMS sends it (-1, or a fade time in ms: 400, 1000). */
    public void stopSound(String sound, int value) {
        writeToChr(FieldPacket.fieldEffect(FieldEffect.stopSound(sound, value)));
    }

    public void blind(int enable, int x, int color, int time) {
        blind(enable, x, color, 0, 0, time);
    }

    public void blind(int enable, int x, int color, int unk1, int unk2, int time) {
        chrOrStop().write(FieldPacket.fieldEffect(FieldEffect.blind(enable, x, color, unk1, unk2, time)));
    }

    /** A fade to or from a colour; GMS's scene fades send a final mode of 2. */
    public void blind(int enable, int x, int color, int unk1, int unk2, int time, int mode) {
        FieldEffect effect = FieldEffect.blind(enable, x, color, unk1, unk2, time);
        effect.setArg7(mode);
        chrOrStop().write(FieldPacket.fieldEffect(effect));
    }

    @Override
    public int getRandomIntBelow(int upBound) {
        return random.nextInt(upBound);
    }

    public int getRandomIntBetween(int lowerBound, int inclUpperBound) {
        return random.nextInt((inclUpperBound - lowerBound) + 1) + lowerBound;
    }

    public void showEffect(String dir) {
        showEffect(dir, 0);
    }

    public void showEffect(String dir, int delay) {
        showEffect(dir, 4, delay);
    }

    public void showScene(String xmlPath, String sceneName, String sceneNumber) {
        Scene scene = new Scene(getChr(), xmlPath, sceneName, sceneNumber);
        scene.createScene();
    }

    @Override
    public void showEffect(String dir, int placement, int delay) {
        writeToChr(UserPacket.effect(Effect.effectFromWZ(dir, false, delay, placement, 0)));
    }

    /** An effect over the character for durationMS (GMS tutorial guides, e.g. UI/tutorial.img/Erel/skill). */
    public void avatarOrientedRepeat(String effectPath, int durationMS) {
        writeToChr(UserPacket.effect(Effect.avatarOrientedRepeat(effectPath, durationMS, 0)));
    }

    public void avatarOriented(String effectPath) {
        writeToChr(UserPacket.effect(Effect.avatarOriented(effectPath)));
    }

    public void reservedEffect(String effectPath) {
        chrOrStop().write(UserPacket.effect(Effect.reservedEffect(effectPath)));

        String[] splitted = effectPath.split("/");
        String sceneName = splitted[splitted.length - 2];
        String sceneNumber = splitted[splitted.length - 1];
        String xmlPath = effectPath.replace("/" + sceneName, "").replace("/" + sceneNumber, "").replace("Effect/", "Effect.wz/");

        Scene scene = new Scene(getChr(), xmlPath, sceneName, sceneNumber);
        scene.setTransferField();
    }

    public void reservedEffect(boolean screenCoord, int x, int y, String effectName) {
        chrOrStop().write(UserPacket.effect(Effect.reservedEffect(screenCoord, x, y, effectName)));
    }

    public void reservedEffectRepeat(String effectPath, boolean start) {
        chrOrStop().write(UserPacket.effect(Effect.reservedEffectRepeat(effectPath, start)));
    }

    public void reservedEffectRepeat(String effectName, boolean idk, boolean show, int x, int y, int duration) {
        chrOrStop().write(UserPacket.effect(Effect.reservedEffectRepeat(effectName, idk, show, x, y, duration)));
    }

    public void reservedEffectRepeat(String effectPath) {
        reservedEffectRepeat(effectPath, true);
    }

    public void playExclSoundWithDownBGM(String soundPath, int volume) {
        writeToChr(UserPacket.effect(Effect.playExclSoundWithDownBGM(soundPath, volume)));
    }

    public void blindEffect(boolean blind) {
        chrOrStop().write(UserPacket.effect(Effect.blindEffect(blind)));
    }

    public void fadeInOut(int fadeIn, int delay, int fadeOut, int alpha) {
        chrOrStop().write(UserPacket.effect(Effect.fadeInOut(fadeIn, delay, fadeOut, alpha)));
    }

    /** The text effect with GMS's ints as it sends them (Effect.textEffectAsGms). */
    public void textEffectAsGms(String msg, List<Integer> ints) {
        getChr().write(UserPacket.effect(Effect.textEffectAsGms(msg,
                ints.stream().mapToInt(Integer::intValue).toArray())));
    }

    public void createFieldTextEffect(String msg, int letterDelay, int showTime, int clientPosition,
                                      int x, int y, int align, int lineSpace, int type,
                                      int enterType, int leaveType) {
        TextEffectType tet = TextEffectType.values()[type];
        chrOrStop().write(UserPacket.effect(Effect.createFieldTextEffect(msg, letterDelay, showTime, clientPosition, new Position(x, y),
                align, lineSpace, tet, enterType, leaveType)));
    }

    public void speechBalloon(boolean normal, int idx, int linkType, String speech, int time, int align, int x,
                              int y, int z, int lineSpace, int npcTemplateId, int idk) {
        chrOrStop().write(UserPacket.effect(Effect.speechBalloon(normal, idx, linkType, speech, time, align, x, y, z, lineSpace, npcTemplateId, idk)));
    }

    /** A speech balloon as GMS 272.3 sends it (Effect.speechBalloonAsGms); npcTemplateId 0 puts it on the player. */
    public void speechBalloonAsGms(String key, String speech, int timeMs, int npcTemplateId, int tail) {
        chrOrStop().write(UserPacket.effect(Effect.speechBalloonAsGms(key, speech, timeMs, npcTemplateId, tail)));
    }

    /** A balloon over an NPC for this character only. */
    public void speechBalloonForUser(boolean normal, int idx, int linkType, String speech, int time, int align, int x,
                                     int y, int z, int lineSpace, int npcTemplateId) {
        chrOrStop().write(UserPacket.effect(Effect.speechBalloonForUser(normal, idx, linkType, speech, time, align, x, y, z,
                lineSpace, npcTemplateId, getChr().getId())));
    }

    public String formatNumber(String number) {
        return Util.formatNumber(number);
    }

    public String formatNumber(int number) {
        return formatNumber(String.valueOf(number));
    }

    public String formatItem(Item item) {
        return String.format("#b#L%d##i%d##z%dl#\r\n", item.getBagIndex(), item.getItemId(), item.getItemId());
    }

    public String formatInlineItem(Item item) {
        return formatInlineItem(item.getItemId());
    }

    public String formatInlineItem(int itemId) {
        return String.format("#i%d# #z%d#", itemId, itemId);
    }

    public String join(String... args) {
        final String[] s = {""};
        Arrays.stream(args).forEach(a -> s[0] += a);
        return s[0];
    }

    public String formatString(String line, PyDictionary dict) {
        var copyLine = line;
        for (var key : dict.keys()) {
            var value = dict.get(key).toString();
            var keyInBraces = "{" + key + "}";
            copyLine = copyLine.replace(keyInBraces, value);
        }

        return copyLine;
    }

    public String selectionString(String line, List<PyDictionary> dicts) {
        StringBuilder str = new StringBuilder();
        var newLine = "\r\n";

        var i = 0;

        for (var dict : dicts) {
            if (!dict.containsKey("i")) {
                dict.put("i", i);
                i++;
            }

            str.append(formatString(line, dict));
            str.append(newLine);

            //Remove the i again, else it'll stay in the dictionary in python since everything is by ref.
            //keeping it in the dictionary will mess up the selection indexes of the list next time it's ran over in the same script.
            if (dict.containsKey("i")) {
                dict.remove("i");
            }
        }

        return str.toString();
    }

    private Object invoke(Object invokeOn, String methodName, Object... args) {
        List<Class<?>> classList = Arrays.stream(args).map(Object::getClass).collect(Collectors.toList());
        Class<?>[] classes = classList.stream().map(Util::convertBoxedToPrimitiveClass).toArray(Class<?>[]::new);
        Method func;
        try {
            func = getClass().getMethod(methodName, classes);
            return func.invoke(invokeOn, args);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            log.error("ScriptManagerImpl.invoke", e);
        }
        return null;
    }

    public void invokeForParty(String methodName, Object... args) {
        if (getChr().getParty() == null) {
            // no party (a solo run of Easy Hilla's corridors): the player alone, as a party of one
            invoke(this, methodName, args);
            return;
        }
        for (PartyMember pm : getChr().getParty().getMembers()) {
            boolean fromDB = false;
            Char chr = pm.getChr();
            if (chr == null) {
                chr = charDao.getById(pm.getCharID());
                fromDB = true;
            }
            invoke(chr.getScriptManager(), methodName, args);
            if (fromDB && methodName.equalsIgnoreCase("setQRValue")) {
                // big hack
                charDao.saveOrUpdate(chr);
            }
        }
    }

    /**
     * Warps the character on after a delay if it is still in this field then. The timer isn't one of this script's
     * events, so a script or map change can't cancel it; use it as a backup for scene warps that must happen.
     */
    public void warpLaterIfStillIn(long delay, int fromFieldId, int toFieldId) {
        Char c = getChr();
        if (c == null) {
            return;
        }
        EventManager.addEvent(() -> {
            if (c.isOnline() && c.getField() != null && c.getField().getId() == fromFieldId) {
                if (uiLocked) {
                    lockInGameUI(false);
                }
                c.warp(toFieldId, 0);
            }
        }, delay);
    }

    /**
     * Warps everyone still in this script's field (this instance's copy of it) on after a delay. A plain timer, as
     * above: the backup for a boss phase move made by a field or death script.
     */
    public void warpFieldLaterIfStillIn(long delay, int toFieldId) {
        Field f = getField();
        if (f == null || FieldData.getFieldInfoById(toFieldId) == null) {
            return;
        }
        EventManager.addEvent(() -> {
            for (Char c : new HashSet<>(f.getChars())) {
                if (c.isOnline() && c.getField() == f) {
                    c.warp(toFieldId, 0);
                }
            }
        }, delay);
    }

    /** A mob for this script's field after a delay; nothing spawns once the character has left that field. */
    public void spawnMobLaterIfStillIn(long delay, int id, int x, int y) {
        Field f = getField();
        if (f == null) {
            return;
        }
        addEvent(EventManager.addEvent(() -> {
            Char c = getChr();
            if (c == null ? !f.getChars().isEmpty() : c.getField() == f) {
                f.spawnMob(id, x, y, false, 0);
            }
        }, delay));
    }

    public ScheduledFuture invokeAfterDelay(long delay, String methodName, Object... args) {
        Object[] funcArgs = args;
        if ("warp".equals(methodName) || "warpParty".equalsIgnoreCase(methodName)) {
            // executeAfterScript = false: the warp runs when the timer fires. With (id, portal) a single false would
            // pick warp(int, int, boolean instanceField) and queue the warp for a script that has already ended.
            int extra = args.length == 2 ? 2 : 1;
            funcArgs = new Object[args.length + extra];
            System.arraycopy(args, 0, funcArgs, 0, args.length);
            for (int k = args.length; k < funcArgs.length; k++) {
                funcArgs[k] = false;
            }
        }
        Object[] a = funcArgs;
        ScheduledFuture sf = EventManager.addEvent(() -> invoke(this, methodName, a), delay);

        var isFieldEvent = isFieldEventMethodName(methodName);

        addEvent(sf, isFieldEvent);
        return sf;
    }

    public ScheduledFuture invokeAtFixedRate(long initialDelay, long delayBetweenExecutions,
                                             int executes, String methodName, Object... args) {
        ScheduledFuture scheduledFuture;
        if (executes == 0) {
            scheduledFuture = EventManager.addFixedRateEvent(() -> invoke(this, methodName, args), initialDelay,
                    delayBetweenExecutions);
        } else {
            scheduledFuture = EventManager.addFixedRateEvent(() -> invoke(this, methodName, args), initialDelay,
                    delayBetweenExecutions, executes);
        }

        var isFieldEvent = isFieldEventMethodName(methodName);

        addEvent(scheduledFuture, isFieldEvent);
        return scheduledFuture;
    }

    @Override
    public int playVideoByScript(String videoPath) {
        getNpcScriptInfo().setMessageType(NpcMessageType.PlayMovieClip);
        chrOrStop().write(UserLocal.videoByScript(videoPath, false));
        Object response = null;
        var lastActiveScriptType = getLastActiveScriptType();
        if (isActive(lastActiveScriptType)) {
            response = awaitAnswer(lastActiveScriptType);
        }
        if (response == null) {
            throw new NullPointerException(INTENDED_NPE_MSG);
        }
        return typedAnswer(response, Integer.class);
    }

    @Override
    public void playWebVideoByScript(String pageUrl) {
        chrOrStop().write(UserLocal.videoWebByScript(pageUrl, false));
    }

    /** A web video the script waits out: the client answers when it ends or is closed. */
    public int playWebVideoAndWait(String pageUrl) {
        if (sceneSkipping) {
            return 1;
        }
        getNpcScriptInfo().setMessageType(NpcMessageType.PlayWebVideo);
        chrOrStop().write(UserLocal.videoWebByScript(pageUrl, false));
        return awaitDirectionAnswer();
    }

    public void setFuncKeyByScript(boolean add, int action, int key) {
        chrOrStop().write(UserLocal.setFuncKeyByScript(add, action, key));
        getChr().getFuncKeyMap().get(0).putKeyBinding(key, add ? (byte) 1 : (byte) 0, action);
    }

    public void setActionBar(boolean show, ActionBarType type){
        chrOrStop().write(UserLocal.setActionBar(show, type));
    }

    public void setMapTaggedObjectSmoothVisible(String key, boolean visible, int manual, int delay) {
        chrOrStop().write(MapLoadable.setMapTaggedObjectSmoothVisible(new MapTaggedObject(key, visible, manual, delay)));
    }

    /** SET_MAP_TAGGED_OBJECT_ANIMATION for one tag (v271 0x143aecb60: 4 n, n x (S 4)). */
    public void setMapTaggedObjectAnimation(String key, int delay) {
        getChr().write(MapLoadable.setMapTaggedObjectAnimation(new MapTaggedObject(key, true, 0, delay)));
    }


    public void setMapTaggedObjectVisible(String key, boolean visible, int manual, int delay) {
        chrOrStop().write(MapLoadable.setMapTaggedObjectVisible(new MapTaggedObject(key, visible, manual, delay)));
    }

    public void addPopUpSay(int npcID, int duration, String message, String effect) {
        chrOrStop().write(UserLocal.addPopupSay(npcID, duration, message, effect));
    }

    public void moveParticleEff(String type, int startX, int startY, int endX, int endY, int moveTime, int totalCount, int oneSprayMin, int oneSprayMax) {
        chrOrStop().write(UserLocal.moveParticleEff(type, new Position(startX, startY), new Position(endX, endY), moveTime, totalCount, oneSprayMin, oneSprayMax));
    }

    public void levelUntil(int toLevel) {
        short level = getChr().getLevel();
        if (level >= toLevel) {
            return;
        }
        while (level < toLevel) {
            addLevel(1);
            level++;
        }
    }

    /** Hyper Blink: into World Inside the Hat, with its warp and clock; false when a run governs and refuses it. */
    public boolean hyperBlinkEnter() {
        return HyperBlink.enter(getChr());
    }

    /** Tera Blink as a run governs it for the character (visit length, who may enter, the run's lines); else v272's. */
    public TeraBlinkRun.Rule teraBlinkRule() {
        return TeraBlinkRun.rule(getChr());
    }

    /**
     * @return whether the character may be offered to join its world's Item Burning Plus run now: the run is open for
     * progression under the 8-stage rules, the character isn't in it yet and nothing bars it (level, quest, made during
     * the event, its login's one character); joining checks everything again
     */
    public boolean canJoinItemBurning() {
        return ItemBurningEquipment.context(getChr()).filter(EventContext::progressionOpen)
                .filter(c -> c.profile().available(Track.ITEM_BURNING_PLUS))
                .filter(c -> ItemBurningWindow.eightStages(c.profile()))
                .filter(c -> getChr().getItemBurning().participation(c.run().id()).isEmpty())
                .filter(c -> BurningEventEnrollment.blocker(getChr(), c) == null).isPresent();
    }

    /**
     * @return why the character can't join its world's 8-stage Item Burning Plus run now, or "" when it can
     */
    public String itemBurningJoinRefusal() {
        Optional<EventContext> ctx = ItemBurningEquipment.context(getChr());
        if (ctx.isEmpty() || !ctx.get().profile().available(Track.ITEM_BURNING_PLUS)
                || !ItemBurningWindow.eightStages(ctx.get().profile())) {
            return ItemBurningEquipment.message(ActionResult.INELIGIBLE);
        }
        Optional<ItemBurningProgress.Participation> existing = getChr().getItemBurning()
                .participation(ctx.get().run().id());
        if (existing.isPresent()) {
            return switch (existing.get().state()) {
                case BOX -> "Open the #bItem Burning Box#k in your Use tab to get your Challenger equipment.";
                case ACTIVE -> "";
                case EXPIRED, RELEASED -> ItemBurningEquipment.message(ActionResult.ALREADY_APPLIED);
            };
        }
        if (!ctx.get().progressionOpen()) {
            return "Item Burning Plus is not open for new characters right now.";
        }
        String why = BurningEventEnrollment.blocker(getChr(), ctx.get());
        return why != null ? why : "";
    }

    /**
     * Joins the world's Item Burning Plus run and hands out its box.
     *
     * @return "" when done, else what to tell the player
     */
    public String joinItemBurning() {
        Optional<EventContext> ctx = ItemBurningEquipment.context(getChr());
        if (ctx.isEmpty()) {
            return ItemBurningEquipment.message(ActionResult.INELIGIBLE);
        }
        ActionResult result = ItemBurningEquipment.participate(getChr(), ctx.get());
        if (result == ActionResult.APPLIED) {
            return "";
        }
        String why = result == ActionResult.INELIGIBLE ? BurningEventEnrollment.blocker(getChr(), ctx.get()) : null;
        return why != null ? why : ItemBurningEquipment.message(result);
    }

    /** @return whether the character has the Item Burning Plus window of a run it took part in */
    public boolean hasItemBurningWindow() {
        return ItemBurningWindow.canOpen(getChr());
    }

    /** Opens the Item Burning Plus window of the run the character took part in. */
    public void openItemBurningWindow() {
        ItemBurningWindow.open(getChr());
    }

    /** @return the Challenger weapons the Item Burning Box lets this character choose from (empty: no choice) */
    public List<Integer> getItemBurningWeapons() {
        return ItemBurningEquipment.context(getChr()).map(c -> ItemBurningEquipment.choices(getChr(), c))
                .orElse(List.of());
    }

    /**
     * Opens the Item Burning Box this item script runs for: the character's own box row, never one the client names.
     *
     * @param weapon the chosen Challenger weapon, 0 for none
     * @return "" when opened, else what to tell the player
     */
    public String openItemBurningBox(int weapon) {
        Optional<EventContext> ctx = ItemBurningEquipment.context(getChr());
        if (ctx.isEmpty()) {
            return ItemBurningEquipment.message(ActionResult.INELIGIBLE);
        }
        int boxId = getParentIDByScriptType(ScriptType.Item);
        long sn = getChr().getItemBurning().participation(ctx.get().run().id())
                .map(ItemBurningProgress.Participation::boxItemSn).orElse(0L);
        Item box = getChr().getConsumeInventory().getItems().stream()
                .filter(i -> i.getItemId() == boxId && i.getId() == sn).findFirst().orElse(null);
        if (box == null) {
            return ItemBurningEquipment.message(ActionResult.INELIGIBLE);
        }
        var result = ItemBurningEquipment.openBox(getChr(), ctx.get(), box.getId(), weapon == 0
                ? RewardChoice.NONE : RewardChoice.of(weapon));
        return result == ActionResult.APPLIED ? "" : ItemBurningEquipment.message(result);
    }

    /**
     * Zero's Ignitia NPC: uses one of the character's Challenger Keys on its weapon slot. Only the NPC the profile
     * names may do it (the NPC this script runs for).
     *
     * @return "" when done, else what to tell the player
     */
    public String applyZeroIgnitia() {
        Optional<EventContext> ctx = ItemBurningEquipment.context(getChr());
        if (ctx.isEmpty()) {
            return ItemBurningEquipment.message(ActionResult.INELIGIBLE);
        }
        var result = IgnitiaEffects.applyZero(getChr(), ctx.get(), getParentIDByScriptType(ScriptType.Npc));
        return result == ActionResult.APPLIED ? "" : ItemBurningEquipment.message(result);
    }

    /** @return what this NPC offers the character for Zero's Ignitia (NONE to everyone but an eligible Zero) */
    public IgnitiaEffects.ZeroOffer zeroIgnitiaOffer() {
        if (!JobConstants.isZero(getChr().getJob())) {
            return IgnitiaEffects.ZeroOffer.NONE;
        }
        return ItemBurningEquipment.context(getChr())
                .map(c -> IgnitiaEffects.zeroOffer(getChr(), c, getParentIDByScriptType(ScriptType.Npc)))
                .orElse(IgnitiaEffects.ZeroOffer.NONE);
    }

    /** Writes the character's Ignitia record again from the server's key ledger (Zero's NPC restores it). */
    public void restoreIgnitia() {
        IgnitiaEffects.restore(getChr());
    }

    /** Hyper Blink: out of the hat to the map it was entered from. */
    public void hyperBlinkLeave() {
        HyperBlink.leave(getChr());
    }

    /** Hyper Blink: Spiegelmann sends the character out for its job advancement (no warp effects). */
    public void hyperBlinkSendOut() {
        HyperBlink.sendOut(getChr());
    }

    /** Whether the character already has the job advancement of the Hyper Blink job mission. */
    public boolean hyperBlinkAdvanced(int questId) {
        return HyperBlink.hasAdvancement(getChr(), questId);
    }

    /** A completed Hyper Blink mission's level and its exp=1 record. */
    public void hyperBlinkReward(int questId) {
        HyperBlink.reward(getChr(), questId);
    }

    public void hyperBlinkNotice(int questId) {
        HyperBlink.notice(getChr(), questId);
    }

    /** Whether the character already did this mission part (then it is met now). */
    public boolean hyperBlinkCheck(int questId, String key) {
        return HyperBlink.check(getChr(), questId, key);
    }

    /** As hyperBlinkCheck; with finish false a met part only sets its record key. */
    public boolean hyperBlinkCheck(int questId, String key, boolean finish) {
        return HyperBlink.check(getChr(), questId, key, finish);
    }

    public void hyperBlinkMeet(int questId, String key) {
        HyperBlink.meet(getChr(), questId, key);
    }

    /**
     * Ends the script and has the client watch the mission's record key: once it is met, the client's answer runs
     * the mission's guide script for the next step.
     */
    public void hyperBlinkGuideWatch(int questId, String key) {
        dispose(false);
        HyperBlink.watch(getChr(), questId, key);
        throw new NullPointerException(INTENDED_NPE_MSG);
    }

    /** I-BA in the Hologram Projection Room: the Battlesim window. */
    public void battlesimWindow() {
        BattlesimInstanceHelper.openWindow(getChr());
    }

    /** A Battlesim Simulation Console: its Programs or its encounter, by the console's NPC id. */
    public void battlesimConsole(int npc) {
        BattlesimInstanceHelper.console(getChr(), npc);
    }

    /** I-BA in the Battlesim's exit room: out of the run. */
    public void battlesimLeave() {
        BattlesimInstanceHelper.leave(getChr());
    }

    /** A Battlesim floor's pt_Normal or pt_Special portal (script pt_QD_Next), by its portal id. */
    public void battlesimNext(int portalId) {
        var helper = InstanceHelperFactory
                .getHelperByInstance(getChr().getInstance());
        if (helper instanceof BattlesimInstanceHelper battlesim) {
            battlesim.onPortal(getChr(), portalId);
        }
    }

    /** A Hyper Blink fight mission accepted: its waves, or the door. */
    public void hyperBlinkMission(int questId) {
        net.swordie.ms.client.character.HyperBlinkMissions.start(getChr(), questId);
    }

    /** Spiegelmann's Ignore Defense buff for the door. */
    public void hyperBlinkDoorHelp() {
        net.swordie.ms.client.character.HyperBlinkMissions.doorHelp(getChr());
    }

    /** Through the opened door: the hat's last rewards; false while the door stands. */
    public boolean hyperBlinkFinish() {
        return net.swordie.ms.client.character.HyperBlinkMissions.finish(getChr());
    }

    /** Whether every part of the Hyper Blink mission is met. */
    public boolean hyperBlinkMet(int questId) {
        return HyperBlink.allMet(getChr(), questId);
    }

    public void balloonMsg(String message) {
        chrOrStop().write(UserLocal.balloonMsg(message, 100, 3, null));
    }

    /** Returns true when the item script still needs to consume the legacy Nodestone. */
    public boolean openNodestone(int id) {
        if (ServerSettings.getBoolean("test.v271Matrix", true) && V271Matrix.isGemstone(id)) {
            V271Matrix.useGemstonesFromItem(getChr(), id, 1); // v271 consumes the item itself
            getChr().dispose();
            return false;
        }
        if (!getChr().getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST)) {
            getChr().chatMessage("You need to be 5th job to open this item.");
            return false;
        }

        if (getChr().getMatrixRecords().size() > MatrixRecord.MAX_RECORDS) {
            getChr().chatMessage("You currently have a lot of nodes. Please disassemble before trying to get new nodes.");
            return false;
        }

        NodestoneModule.openNodestone(getChr(), id, true);
        return true;
    }

    public void openMultiNodestones(int id, int amount) {
        if (ServerSettings.getBoolean("test.v271Matrix", true) && V271Matrix.isGemstone(id)) {
            V271Matrix.useGemstonesFromItem(getChr(), id, amount); // v271: Nodestones give V points
            getChr().dispose();
            return;
        }
        if (!getChr().getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST)) {
            getChr().chatMessage("You need to be 5th job to open this item.");
            getChr().dispose();
            return;
        }

        if (amount <= 0 || getChr().getMatrixRecords().size() > MatrixRecord.MAX_RECORDS) {
            getChr().chatMessage("You already have the maximum amount of Nodestones in your VMatrix.");
            getChr().dispose();
            return;
        }

        var consumeAmount = 0;
        for (int j = 0; j < amount; j++) {

            if (getChr().getMatrixRecords().size() > MatrixRecord.MAX_RECORDS) {
                continue;
            }

            NodestoneModule.openNodestone(getChr(), id, false);
            consumeAmount++;
        }

        if (consumeAmount < amount) {
            getChr().chatMessage("You have the maximum amount of Nodestones in your VMatrix.");
        }

        chrOrStop().write(WvsContext.matrixUpdate(getChr(), false, 0, 0));
        consumeItem(id, consumeAmount);
    }

    public void hireTutor(boolean set) {
        getChr().hireTutor(set);
    }

    public void tutorAutomatedMsg(int id) {
        tutorAutomatedMsg(id, 10000);
    }

    public void tutorAutomatedMsg(int id, int duration) {
        getChr().tutorAutomatedMsg(id, duration);
    }

    public void tutorCustomMsg(String message, int width, int duration) {
        getChr().tutorCustomMsg(message, width, duration);
    }

    public boolean hasTutor() {
        return getChr().hasTutor();
    }

    public int getMakingSkillLevel(int skillID) {
        return getChr().getMakingSkillLevel(skillID);
    }

    public boolean isAbleToLevelUpMakingSkill(int skillID) {
        int neededProficiency = SkillConstants.getNeededProficiency(getChr().getMakingSkillLevel(skillID));
        if (neededProficiency <= 0) {
            return false;
        }
        return getChr().getMakingSkillProficiency(skillID) >= neededProficiency;
    }

    public void makingSkillLevelUp(int skillID) {
        getChr().makingSkillLevelUp(skillID);
    }

    private ScriptMemory getMemory() {
        return memory;
    }

    public void setBossCooldown(BossCooldown bc) {
        // Only for entry
        if (getChr().getInstance() != null) {
            getChr().getInstance().markBossRun(bc.getLimit()); // its trash drops like a boss fight's from the first map
        } else {
            nextInstanceBossRun = true;
            nextInstanceBossLimit = bc.getLimit();
        }
        var instance = getChr().getInstance();
        if (instance != null && !instance.getChars().isEmpty()) {
            // everyone who went in with the party (members elsewhere didn't enter and keep their entry)
            for (Char c : instance.getChars()) {
                CharacterBossClears.recordEntry(c, bc);
            }
        } else if (getChr().getParty() != null) {
            for (var pm : getChr().getParty().getOnlineMembers()) {
                if (pm != null && pm.getChr() != null) {
                    CharacterBossClears.recordEntry(pm.getChr(), bc);
                }
            }
        } else {
            CharacterBossClears.recordEntry(getChr(), bc);
        }
    }

    public boolean isOnBossCooldown(BossCooldown bc) {
        return !CharacterBossClears.isAvailable(getChr(), bc);
    }

    public int getRemainingBossCooldownMinutes(BossCooldown bc) {
        if (CharacterBossClears.isHeroic(getChr())) {
            return CharacterBossClears.remainingMinutes(getChr(), bc);
        }
        AccountBossCooldown abc = getChr().getAccount().getBossCooldown(bc);
        FileTime nextEntry = abc == null ? null : abc.getNextEntryTime();
        if (nextEntry == null || nextEntry.isExpired()) {
            return 0;
        } else {
            LocalDateTime cur = FileTime.currentTime().toLocalDateTime();
            LocalDateTime to = nextEntry.toLocalDateTime();
            return (int) ((to.toEpochSecond(ZoneOffset.UTC) - cur.toEpochSecond(ZoneOffset.UTC)) / 60);
        }
    }

    // Will methods

    public void startWillTriggerTimer() {
        Field willField = getField();
        boolean phase1 = BossConstants.getWillPhase(getFieldID()) == 1;
        if (phase1) {
            // GMS: the first "unlock his power" about a minute in, then 2 minutes after the last one, with the countdown shown
            WillModule.setNextCycle(willField, 60_000);
            WillModule.sendCycleTimer(willField, 0);
        }
        Runnable tick = phase1 ? () -> WillModule.p1Tick(willField) : () -> WillModule.p2Tick(willField);
        addEvent(EventManager.addFixedRateEvent(tick, WillModule.HP_RESEND_MS, WillModule.HP_RESEND_MS, TimeUnit.MILLISECONDS));
    }

    public void startWillWebTimer() {
        addEvent(EventManager.addFixedRateEvent(() -> WillModule.spawnNarrowWeb(getField()),
                BossConstants.WILL_WEB_INTERVAL_MS, BossConstants.WILL_WEB_INTERVAL_MS, TimeUnit.MILLISECONDS));
    }

    public void startWillMoonlightMeter() {
        Field willField = getField();
        addEvent(EventManager.addFixedRateEvent(() -> WillModule.tickMoonlight(willField),
                BossConstants.WILL_MOONLIGHT_PERIOD_MS, BossConstants.WILL_MOONLIGHT_PERIOD_MS, TimeUnit.MILLISECONDS));
    }

    // Papulatus

    public void startTweezerTimers() {
        getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.tweezers(papulatusTweezers(1))));
    }

    /**
     * The Piece of Cracked Dimension filled the crack: the Otherworld Papulatus appears, and once the portal's hit
     * animation has played the time attack music starts, the Time Sphere comes and the crack's notice shows (GMS v272).
     */
    public void startPapulatusTimeSphere(int sphereId, int x, int y) {
        Field field = getField();
        field.spawnMob(BossConstants.PAPULATUS_OTHERWORLD, BossConstants.PAPULATUS_OTHERWORLD_X,
                BossConstants.PAPULATUS_OTHERWORLD_Y, false, 0);
        addEvent(EventManager.addEvent(() -> {
            if (field.getChars().isEmpty()) {
                return;
            }
            field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.changeBGM("Bgm09/TimeAttack", 0, 0)));
            field.spawnMob(sphereId, x, y, false, 0);
            field.broadcastPacket(WvsContext.message(MessagePacket.systemMessage(
                    "The Dimensional Crack was closed by the Dimensional Crack Fragment.")));
        }, BossConstants.PAPULATUS_TIME_SPHERE_DELAY_MILLIS));
    }

    /** After Papulatus falls the monsters left in the map go, and the Otherworld Papulatus comes back (GMS v272). */
    public void clearPapulatusMobs() {
        Field field = getField();
        for (Mob mob : new ArrayList<>(field.getMobs())) {
            field.removeLife(mob.getObjectId());
            field.broadcastPacket(MobPool.leaveFieldCleared(mob.getObjectId()));
        }
        addEvent(EventManager.addEvent(() -> {
            if (!field.getChars().isEmpty()) {
                field.spawnMob(BossConstants.PAPULATUS_OTHERWORLD, BossConstants.PAPULATUS_OTHERWORLD_X,
                        BossConstants.PAPULATUS_OTHERWORLD_Y, false, 0);
            }
        }, BossConstants.PAPULATUS_OTHERWORLD_RETURN_MILLIS));
    }

    /** GMS has 6 tweezers: state 1 while the fight runs, 0 once it is over. */
    private static List<PapulatusTweezerInfo> papulatusTweezers(int state) {
        var tweezers = new ArrayList<PapulatusTweezerInfo>();
        for (int i = 0; i < BossConstants.PAPULATUS_TWEEZERS; i++) {
            tweezers.add(new PapulatusTweezerInfo(i, state, 0, 0));
        }
        return tweezers;
    }

    private Mob getPapulatus() {
        var papulatusLife = getField().getLifeByTemplateIds(BossConstants.PAPULATUS_EASY_P1, BossConstants.PAPULATUS_EASY_P2,
                BossConstants.PAPULATUS_NORMAL_P1, BossConstants.PAPULATUS_NORMAL_P2,
                BossConstants.PAPULATUS_CHAOS_P1, BossConstants.PAPULATUS_CHAOS_P2
        );
        return papulatusLife instanceof Mob ? (Mob) papulatusLife : null;
    }

    public void startPapulatusAlarmClockTimer() {
        var papulatus = getPapulatus();
        if (papulatus != null) {
            papulatus.addBlockedSkill(papulatus.getSkillByMobSkillInfo(MobSkillID.PapulatusSkill.getVal(), 6));
        }

        getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(
                PapulatusFieldObject.alarmClockTimer(true, false, BossConstants.PAPULATUS_ALARM_CLOCK_COOLTIME_MILLIS))
        );
        addEvent(EventManager.addEvent(inPapulatusCycle(this::papulatusAlarmClockActivate),
                BossConstants.PAPULATUS_ALARM_CLOCK_COOLTIME_MILLIS));
    }

    private int papulatusCycle() {
        Object cycle = getField().getProperty(PapulatusSealTime.CYCLE_PROPERTY);
        return cycle instanceof Integer i ? i : 0;
    }

    /** A Papulatus alarm or laser timer: it does nothing once the schedule it was set in has been paused. */
    private Runnable inPapulatusCycle(Runnable timer) {
        int cycle = papulatusCycle();
        return () -> {
            if (cycle == papulatusCycle()) {
                timer.run();
            }
        };
    }

    /**
     * The seal time starts: as GMS, the alarm and the lasers stop (FIELD_CONSUME_ITEM_COOLTIME 0, the alarm timer
     * off, the alarm not ringing, no lasers) and their timers set so far do nothing.
     */
    public void pausePapulatusCycles(int clockTemplateId) {
        var field = getField();
        field.setProperty(PapulatusSealTime.CYCLE_PROPERTY, papulatusCycle() + 1);
        var papulatus = getPapulatus();
        if (papulatus != null) {
            papulatus.addBlockedSkill(papulatus.getSkillByMobSkillInfo(MobSkillID.PapulatusSkill.getVal(), 6));
        }
        field.setConsumeItemCoolTime(0);
        field.broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(
                PapulatusFieldObject.alarmClockTimer(false, false, BossConstants.PAPULATUS_ALARM_CLOCK_COOLTIME_MILLIS)));
        field.broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.alarmState(clockTemplateId, false)));
        field.broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.lasers(new ArrayList<>())));
    }

    /** The seal time is over: the alarm timer starts again and the lasers come back at once (GMS v272). */
    public void resumePapulatusCycles() {
        startPapulatusAlarmClockTimer();
        startPapulatusLaserTimer();
    }

    /** papulatusBlock, the Dimensional Portal: seals the piece of the clock the hands point at, during the seal time. */
    public boolean sealPapulatusTime() {
        return PapulatusSealTime.seal(getChr());
    }

    /** A Time Travel Item (2437659-64) picked up: Papulatus's clock moves on by these hours and minutes. */
    public void movePapulatusClock(int hours, int minutes) {
        PapulatusSealTime.moveHands(getChr(), hours, minutes);
    }

    public void papulatusAlarmClockActivate() {
        var papulatus = getPapulatus();
        if (papulatus != null) {
            var alarmClockSkill = papulatus.getSkillByMobSkillInfo(MobSkillID.PapulatusSkill.getVal(), 6);
            papulatus.removeBlockedSkill(alarmClockSkill);
            papulatus.setForcedSkill(alarmClockSkill);
        }

        getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(
                PapulatusFieldObject.alarmClockTimer(true, true, BossConstants.PAPULATUS_ALARM_CLOCK_MILLIS))
        );
        if (papulatus != null) { // GMS: the alarm starts ringing on Papulatus
            getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(
                    PapulatusFieldObject.alarmState(papulatus.getTemplateId(), true)));
        }
        getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.lasers(new ArrayList<>())));

        // clock keys
        addEvent(EventManager.addFixedRateEvent(inPapulatusCycle(() -> createObstacleAtom(ObstacleAtomEnum.PapulatusPurpleKey, 1, 50, 9, 10, 25))
                , 0, 5000, (BossConstants.PAPULATUS_ALARM_CLOCK_MILLIS / 5000) - 1));
        addEvent(EventManager.addFixedRateEvent(inPapulatusCycle(() -> createObstacleAtom(ObstacleAtomEnum.PapulatusYellowKey, 1, 50, 12, 10, 50))
                , 0, 5000, (BossConstants.PAPULATUS_ALARM_CLOCK_MILLIS / 5000) - 1));

        addEvent(EventManager.addEvent(inPapulatusCycle(() -> {
            var p = getPapulatus();
            if (p != null) {
                getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(
                        PapulatusFieldObject.alarmState(p.getTemplateId(), false)));
            }
            startPapulatusAlarmClockTimer();
        }), BossConstants.PAPULATUS_ALARM_CLOCK_MILLIS));
    }

    /** The laser pairs GMS uses (index 2k and 2k+1): start angle and turn, as GMS Chaos. */
    private static final double[][][] PAPULATUS_LASERS = {
            {{60, 35}, {270, -10}},
            {{130, -20}, {130, 30}},
            {{0, 30}, {300, -10}},
            {{0, 100}, {300, -10}},
    };

    public void startPapulatusLaserCooltimeTimerInit() {
        addEvent(EventManager.addEvent(inPapulatusCycle(this::startPapulatusLaserTimer), BossConstants.PAPULATUS_LASER_INIT_COOLTIME_MILLIS));
    }

    /** Lasers off as GMS: a 2 s fade, then an empty list; back on after a short break. */
    public void startPapulatusLaserCooltimeTimer() {
        getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.laserEnd(2000)));
        getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.lasers(new ArrayList<>())));
        addEvent(EventManager.addEvent(inPapulatusCycle(this::startPapulatusLaserTimer), Util.getRandom(
                BossConstants.PAPULATUS_LASER_OFF_MIN_MILLIS, BossConstants.PAPULATUS_LASER_OFF_MAX_MILLIS)));
    }

    public void startPapulatusLaserTimer() {
        int pattern = Util.getRandom(PAPULATUS_LASERS.length - 1);
        double[][] pair = PAPULATUS_LASERS[pattern];
        var list = new ArrayList<PapulatusLaserInfo>();
        list.add(new PapulatusLaserInfo(pattern * 2, true, pair[0][0], pair[0][1]));
        list.add(new PapulatusLaserInfo(pattern * 2 + 1, true, pair[1][0], pair[1][1]));
        getField().broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.lasers(list)));

        addEvent(EventManager.addEvent(inPapulatusCycle(this::startPapulatusLaserCooltimeTimer), Util.getRandom(
                BossConstants.PAPULATUS_LASER_ON_MIN_MILLIS, BossConstants.PAPULATUS_LASER_ON_MAX_MILLIS)));
    }

    /** Papulatus is beaten: as GMS, the alarm stops, the tweezers go idle and the lasers go out. */
    public void endPapulatusFight(int templateId) {
        stopEvents();
        var field = getField();
        field.setProperty(PapulatusSealTime.CYCLE_PROPERTY, papulatusCycle() + 1); // timers set by the map's own manager too
        field.setConsumeItemCoolTime(0);
        field.broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(
                PapulatusFieldObject.alarmClockTimer(false, false, BossConstants.PAPULATUS_ALARM_CLOCK_COOLTIME_MILLIS)));
        field.broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.alarmState(templateId, false)));
        field.broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.tweezers(papulatusTweezers(0))));
        field.broadcastPacket(PapulatusFieldPacket.papulatusFieldObjectChanged(PapulatusFieldObject.lasers(new ArrayList<>())));
    }

    public void changePapulatusTime(boolean divide) {
        var tsm = getChr().getTemporaryStatManager();
        var option = tsm.getOption(PapulatusTimeLock);
        if (option != null && tsm.hasStat(PapulatusTimeLock)) {
            var remainingTime = (int) option.getRemainingTime() / 1000;
            if (divide) {
                remainingTime /= 2;
            } else {
                remainingTime *= 2;
            }
            if (remainingTime > 99) {
                remainingTime = 99;
            }
            var o = new Option();
            o.nOption = 1;
            o.rOption = MobSkillID.PapulatusSkill.getVal();
            o.slv = 3;
            o.tOption = remainingTime;
            o.xOption = remainingTime;
            tsm.putCharacterStatValueFromMobSkill(PapulatusTimeLock, o);
        }
        tsm.sendSetStatPacket();
    }


    // Professions

    public void increaseMasteryAndShowSuccess(int reqLevel, boolean herb) {
        var skillId = herb ? SkillConstants.HERBALISM_SKILL : SkillConstants.MINING_SKILL;
        var slv = getChr().getMakingSkillLevel(skillId);
        var chanceToSucceed = 100 - ((reqLevel - slv) * 10);
        var success = Util.succeedProp(chanceToSucceed);
        var mastery = success ? 20 : 2;
        getChr().addMakingSkillProficiency(skillId, mastery);

        var trait = SkillConstants.getIncStatByMakingSkill(skillId);
        getChr().addTraitExp(trait, GameConstants.getTraitExpByMakingSkillLevel(reqLevel));
        chrOrStop().write(FieldPacket.gatherResult(getChr(), success));
    }


    // San Commerci | Voyage
    public void finishVoyageHorde() {
        Char chr = getChr();
        if (chr != null) {
            Voyage.finishHorde(chr);
        }
    }


    public static void clear() {
        scriptCache.clear();
        scriptFileExists.clear();
    }

    /** Whether a script file exists, remembered until the next reload so handlers never touch the disk per packet. */
    public static boolean scriptFileExists(String subDir, String name) {
        return scriptFileExists.computeIfAbsent(subDir + "/" + name,
                key -> new File(ServerConstants.SCRIPT_DIR + "/" + key + ".py").exists());
    }

    //DailyEntry methods
    public int getRemainingDailyEntries(DailyEntry de){
        return getChr().getAccount().getRemainingEntries(de);
    }

    public void addDailyEntry(DailyEntry de){
        getChr().getAccount().addDailyEntry(de);
    }

    public void reduceDailyEntry(DailyEntry de){
        getChr().getAccount().reduceDailyEntry(de);
    }

    private Equip wornSymbol(int symbolId) {
        Item worn = chr.getEquippedInventory().getItemByItemID(symbolId);
        return worn instanceof Equip symbol && ItemConstants.hasSymbolBlock(symbolId) ? symbol : null;
    }

    /** @return the growth the worn copy of the symbol still takes up to its max level, 0 when none is worn or it is maxed */
    public int getSymbolGrowthToMax(int symbolId) {
        Equip symbol = wornSymbol(symbolId);
        if (symbol == null || symbol.getSymbolLevel() >= ItemConstants.getMaxSymbolLevel(symbolId)) {
            return 0;
        }
        return Math.max(0, ItemConstants.getSymbolExpToMaxLevel(symbolId) - symbol.getTotalSymbolExp());
    }

    /** Combines symbols into the worn copy, one growth each, as a selector's "Combine with Equipped Symbol" does. */
    public boolean combineIntoWornSymbol(int symbolId, int count) {
        Equip symbol = wornSymbol(symbolId);
        if (symbol == null || count <= 0) {
            return false;
        }
        symbol.addSymbolExp(count);
        symbol.updateSymbolToChar(chr);
        chr.write(WvsContext.symbolResult(symbolId, SymbolEnhanceMode.AutoCombine));
        return true;
    }

    @Override
    public boolean levelArcaneSymbol(BodyPart symbolPart, int levelAmount) {
        Item item = chr.getEquippedInventory().getFirstItemByBodyPart(symbolPart);
        if (item != null) {
            Equip symbol = (Equip)item;
            if (symbol.getSymbolLevel() < ItemConstants.MAX_ARCANE_SYMBOL_LEVEL) {
                symbol.initSymbolStats(Math.min(ItemConstants.MAX_ARCANE_SYMBOL_LEVEL, symbol.getSymbolLevel() + levelAmount),
                        symbol.getSymbolExp(), chr.getJob());
                symbol.updateSymbolToChar(chr);
                return true;
            }
        } else {
            chr.chatMessage("Please equip your symbol before you try to complete the weekly.");
        }
        return false;
    }

    @Override
    public boolean levelAuthSymbol(BodyPart symbolPart, int levelAmount) {
        Item item = chr.getEquippedInventory().getFirstItemByBodyPart(symbolPart);
        if (item != null) {
            Equip symbol = (Equip)item;
            if (symbol.getSymbolLevel() < ItemConstants.MAX_AUTH_SYMBOL_LEVEL) {
                symbol.initSymbolStats(Math.min(ItemConstants.MAX_AUTH_SYMBOL_LEVEL, symbol.getSymbolLevel() + levelAmount),
                        symbol.getSymbolExp(), chr.getJob());
                symbol.updateSymbolToChar(chr);
                return true;
            }
        } else {
            chr.chatMessage("Please equip your symbol before you try to complete the weekly.");
        }
        return false;
    }

    // ---- Names GMS-style scripts use for things we already have ----

    /** One key of a quest record (Quest.wz infoex/exVariable), "" when absent. */
    public String getQuestEx(int questId, String key) {
        String v = getQRValue(questId, key);
        return v == null ? "" : v;
    }

    public void setQuestEx(int questId, String key, String value) {
        setQRValue(questId, key, value);
    }

    /** A map property that is set and not false. */
    public boolean fieldHasProperty(String key) {
        Object v = getField().getProperty(key);
        return v != null && !Boolean.FALSE.equals(v);
    }

    public void setFieldProperty(String key, Object value) {
        getField().setProperty(key, value);
    }

    /** Sets every reactor of this template in the map to a state and shows it to the map. */
    public void changeReactorState(int templateId, int state) {
        changeReactorState(templateId, state, 0, 0);
    }

    public void changeReactorState(int templateId, int state, int delay, int stateLength) {
        changeReactorStateByTemplateId(templateId, (byte) state, (short) delay, (byte) stateLength);
    }

    public void OnOffLayer_On(int duration, String key, int x, int y, int z, String path, int origin, int postRender,
                              int idk, int repeat) {
        onLayer(duration, key, x, y, z, path, origin, postRender != 0, idk, repeat != 0);
    }

    public void OnOffLayer_Off(int duration, String key, int repeat) {
        offLayer(duration, key, repeat != 0);
    }

    /** Drops one of each item, one after another, spread over 2 * range around (x, y). */
    public void dropItemsAlongLine(int[] items, int range, int x, int y, int delayMs) {
        getField().dropItemsAlongLine(items, range, x, y, delayMs);
    }

    public void dropItemsAlongLine(int[] items, int range, int x, int y, int delayMs, Char owner) {
        dropItemsAlongLine(items, range, x, y, delayMs);
    }

}
