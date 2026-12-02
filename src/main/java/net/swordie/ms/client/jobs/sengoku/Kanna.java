package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorOwner;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.life.Haku;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.SkillAreaActor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.DoubleSupplier;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Kanna as rewritten in v266 (v271 data): Soul-Shatter Talisman attacks, the Shikigami Oni / Tengu / Orochi and their
 * [Order] skills, Haku the Familiar, barriers, Call of Unity; one-handed Spirit Walker Fan (1254xxx) with a Talisman
 * secondary (1354300+).
 * The Shikigami and Haku are actors of the client's WZ2 system (see {@link ActorPacket}): the server creates an
 * AKannaController and one AKannaShikigami_* per summoned Shikigami on the user's channel; the owner's client runs
 * their AI (role autonomous), everyone else gets them as simulated. Haku is out in the form record 68295 keeps.
 * <p>
 * AKannaController slots: 20-24 Shikigamis[EKannaShikigami] (object refs), 25 bEnabledHakumanFinalAttack. RPCs:
 * 50 Client_SetHakumanFinalAttack(byte), 51 Client_ProcessHakumanAssistAttack(), 52 Client_PlayResonanceScreenEffect(byte),
 * 53 Broadcast_PlayResonanceCharEffect(byte), 55 Server_SetHakumanFinalAttack(byte),
 * 56 Server_BindBarrierProjectileDestroyed(object ref, 2 floats).
 * Slot 25 is the "Hakumenkonmou Juubi is up" flag: while it is set the client turns the Juubi key into the Final Blow
 * (400021157), fires the Final Blow by itself once the Juubi buff (IndieLoopEffect from 400021017) is gone, and runs
 * each Client_ProcessHakumanAssistAttack as a Light Shockwave (400021018).
 * AKannaShikigami slots (ACharacter base 1-56): 57 bDrawDebug, 58 ShikigamiType, 59 ShikigamiName, 60 KannaController,
 * 61 bForcedStandBy, 62 SummonerLastAttackTime (double), 63 TargetMobID, 64 bReadyToWaitAction, 65 StandStartedTime
 * (float), 66 ActiveBuffEffects. RPCs: 59 SendServerInput, 60 SendServerMove, 64 MulticastServerMove,
 * 65 BroadcastServerMove, 74 Broadcast_PrepareTeleport(byte), 89 Server_SetShikigamiVisibility,
 * 90 Server_SetShikigamiLeft, 91 Server_PrepareTeleport(byte), 92 Server_TeleportToSummoner(),
 * 93 Server_TeleportToTargetMob, 94 Server_TeleportByReservedAttackSkill, 95 Server_NotifyReserveAttackSkill(20 bytes),
 * 96 Server_ProcessAttackSkill(), 97 Server_StartMoveAction(); Haku 98-100 Broadcast_PlayAttackAnim / PlayHitAnim /
 * PlayModeChange, 101 Client_HideHaku(int); Oni 98 Broadcast_FuriousRushStart(int, 2 floats, 2 floats),
 * 99 Server_FuriousRushStart(int); Orochi 98-100 Client_VenomContagionAttack / NotifyVenomContagion /
 * NotifyVenomStackChanged. Every Server_* call is the owner's client reporting what its AI did; for a solo Kanna none
 * of them needs an answer. The bind barrier projectile is spawned by the client itself.
 */
public class Kanna extends Job implements ActorOwner {

    private static final Logger log = LogManager.getLogger(Kanna.class);

    // Beginner
    public static final int BLESSING_OF_THE_FIVE_ELEMENTS = 40020000;
    public static final int HAND_OF_FATE = 40020001;
    public static final int ELEMENTALISM = 40020002; // link skill
    public static final int HAKU_THE_FAMILIAR = 40021109;
    public static final int RETURN_OF_THE_FIVE_PLANETS = 40021227;

    // 1st
    public static final int SOUL_SHATTER_SCORES = 42001000;
    public static final int COMMUNE = 42001001;
    public static final int LEAP_TALISMAN = 42001002;
    private static final int THIRD_JOB_LEVEL = 60;
    private static final int THIRD_JOB_QUEST = 68538;
    public static final int SUMMON_ONI = 42001003;
    public static final int CELESTIAL_STRIKE = 42001004;
    public static final int LEAPING_STRIKE = 42001005;

    // 2nd
    public static final int SOUL_SHATTER_ICON = 42101000;
    public static final int EVILS_END_TALISMAN = 42101001;
    public static final int ORDER_SPINNING_STRIKE = 42101002;
    public static final int ORDER_SPINNING_STRIKE_ATTACK = 42101003;
    public static final int PEACOCKS_PLUMAGE = 42101004;

    // 3rd
    public static final int SOUL_SHATTER_SPIRIT = 42111000;
    public static final int SUMMON_TENGU = 42111001;
    public static final int PIERCING_SHOT = 42111002;
    public static final int SHIKIGAMI_CHARM_JUMP = 42111003;
    public static final int CURSE_WARD = 42111004;
    public static final int ORDER_STANDBY = 42111005;
    public static final int EXPLOSIVE_SOUL = 42111008;

    // 4th
    public static final int SOUL_SHATTER_DANCE = 42121000;
    public static final int SPIRIT_CHAINS = 42121001;
    public static final int HEART_WRECK_TALISMAN = 42121002;
    public static final int HEART_WRECK_TALISMAN_ATTACK = 42121023;
    public static final int SUMMON_OROCHI = 42121003;
    public static final int CALL_OF_UNITY = 42121008;
    public static final int ORDER_EXECUTE = 42121009;
    public static final int ORDER_SHADE_FLETCHED_ARROW = 42121011;

    // Hyper
    public static final int ORDER_PULVERIZING_STRIKE = 42121052;
    public static final int ORDER_PULVERIZING_STRIKE_2 = 42121056;
    public static final int AKATSUKI_BLESSING = 42121053;
    public static final int TRUE_NAME_REVELATION = 42121054;

    // HEXA / 6th
    public static final int HEXA_HEART_WRECK_TALISMAN = 42141001;
    public static final int HEXA_HEART_WRECK_TALISMAN_ATTACK = 42141002;
    public static final int HEXA_SUMMON_ONI = 42141003;
    public static final int HEXA_CELESTIAL_STRIKE = 42141004;
    public static final int HEXA_LEAPING_STRIKE = 42141005;
    public static final int HEXA_EXPLOSIVE_SOUL = 42141006;
    public static final int HEXA_ORDER_SPINNING_STRIKE_ATTACK = 42141008;
    public static final int HEXA_SUMMON_TENGU = 42141013;
    public static final int HEXA_SUMMON_OROCHI = 42141019;
    public static final int HEXA_ORDER_SPINNING_STRIKE = 42141007;
    public static final int HEXA_ORDER_SPINNING_STRIKE_2 = 42141009;
    public static final int HEXA_ORDER_PULVERIZING_STRIKE = 42141010;
    public static final int HEXA_ORDER_PULVERIZING_STRIKE_2 = 42141012;
    public static final int HEXA_ORDER_SHADE_FLETCHED_ARROW = 42141015;
    public static final int HEXA_ORDER_SHADE_FLETCHED_ARROW_2 = 42141017;
    public static final int HEXA_ORDER_EXECUTE = 42141023;
    public static final int ADVENT_OF_CRIMSON = 42141500;
    public static final int FINAL_REST = 42141501;

    // V
    public static final int HAKUMENKONMOU_JUUBI_V = 400021017;
    public static final int HAKUMENKONMOU_LIGHT_SHOCKWAVE = 400021018;
    public static final int HAKUMENKONMOU_FINAL_BLOW = 400021157;
    public static final int UNLEASH_RADIANT_FLAME = 400021054;
    public static final int HEXA_UNLEASH_RADIANT_FLAME = 500061069;
    public static final int UNLEASH_BLACK_WINGED_DESTRUCTION = 400021078;
    public static final int UNLEASH_SOUL_SEARING_VENOM = 400021155;

    // v265 names other files still use. Most of these ids are gone from v271 or are other skills now (see above).
    public static final int AKATSUKI_HERO_KANNA = 42121006;
    public static final int BLOSSOMING_DAWN = 42121007;
    public static final int PRINCESS_VOW_KANNA = AKATSUKI_BLESSING;
    public static final int CIRCLE_OF_SUPRESSION = TRUE_NAME_REVELATION;
    public static final int FALLING_SAKURA = 42121002;
    public static final int VANQUISHER_CHARM = 42121000;
    public static final int HAKU_REBORN = 42101002;
    public static final int SOUL_SHEAR = 42111002;
    public static final int BLOSSOM_BARRIER = 42111004;
    public static final int BELLFLOWER_BARRIER = 42121005;
    public static final int BELLFLOWER_BARRIER_BOSS_RUSH_H = 42120051;
    public static final int YUKI_MUSUME_SHOUKAN = HAKUMENKONMOU_JUUBI_V;
    public static final int SPIRITS_DOMAIN = UNLEASH_RADIANT_FLAME;
    public static final int LIBERATED_SPIRIT_CIRCLE_SMALL = UNLEASH_BLACK_WINGED_DESTRUCTION;
    public static final int YAKSHA_GHOST_GREAT_ONI_LORD = 400021114;

    private static final int[] addedSkills = new int[]{
            RETURN_OF_THE_FIVE_PLANETS,
            BLESSING_OF_THE_FIVE_ELEMENTS,
            HAND_OF_FATE,
            HAKU_THE_FAMILIAR
    };

    /** Shikigami summon skill -> the Shikigami (its normal and HEXA skill count as one). */
    private static final Map<Integer, Integer> SHIKIGAMI = Map.of(
            SUMMON_ONI, SUMMON_ONI, HEXA_SUMMON_ONI, SUMMON_ONI,
            SUMMON_TENGU, SUMMON_TENGU, HEXA_SUMMON_TENGU, SUMMON_TENGU,
            SUMMON_OROCHI, SUMMON_OROCHI, HEXA_SUMMON_OROCHI, SUMMON_OROCHI
    );

    /** Shikigami -> when its summon time runs out. */
    private final Map<Integer, Long> shikigamiUntil = new HashMap<>();

    // Actors

    public static final int CONTROLLER_HASH = 0xa5c63793;
    private static final int ACTOR_ID_BASE = 0x30000000;
    /** The skill-area asset key (slot 31) GMS sends for Heart-Wreck Talisman's talisman. */
    private static final long HEART_WRECK_ASSET = 0x76de05d93f67d07dL;
    /** The skill-area asset key GMS sends for Spirit Chains' barrier (the client's RPC carries the same one). */
    private static final long SPIRIT_CHAINS_ASSET = 0x28ce4b25b4cd6a2bL;
    /** The client's bind-barrier RPC: long asset key, float x, float y. */
    private static final int BIND_BARRIER_ARGS = Long.BYTES + 2 * Float.BYTES;
    /** The chain's points and bound mob id the client sends with the attack (8 floats, int). */
    private static final int SPIRIT_CHAINS_CHAIN_BYTES = 8 * Float.BYTES + Integer.BYTES;
    /** The chain's end point in those bytes: after the start point (2 floats) and the rect (4 floats). */
    private static final int SPIRIT_CHAINS_END_AT = 6 * Float.BYTES;
    /**
     * The chain's flight before the barrier: GMS creates it about 0.5 s after the attack. The server places it itself,
     * as the client only asks for it after the chain effect, which is held back.
     */
    private static final long SPIRIT_CHAINS_FLIGHT_MS = 500;
    /** The int after the chain in GMS's Spirit Chains effect. */
    private static final int SPIRIT_CHAINS_EFFECT_LAST = 40;
    /** GMS's client sends the RPC about 0.5 s after the attack; a later one has no attack behind it. */
    private static final long BIND_BARRIER_WINDOW_MS = 3000;
    private static final float MS_PER_SECOND = 1000f;
    private static final int USER_CONTROLLER = 5;
    private static final String FIELD_ACTORS = "test.kannaFieldActors";
    private static final AtomicInteger NEXT_ACTOR_BLOCK = new AtomicInteger();
    private static final int ACTOR_TYPE_BITS = 3;
    private static final int ACTOR_TYPE_MASK = (1 << ACTOR_TYPE_BITS) - 1;
    private static final int COMPONENT_TYPE_BITS = 4;
    // EKannaShikigami: HakuFox 0, HakuHuman 1, Oni 2, Tengu 3, Orochi 4 (Shikigamis[] index and ShikigamiType)
    static final int HAKU_FOX = 0, HAKU_HUMAN = 1, ONI = 2, TENGU = 3, OROCHI = 4;
    static final int HAKU_AWAY = -1;
    private static final int HAKU_RECORD = 68295;
    private static final String HAKU_HUMAN_MODE = "mode=Human";
    private static final String HAKU_AWAY_MODE = "mode=Invisible";
    static final int[] SHIKIGAMI_HASH = {0xf21a3e0f, 0xf21a3e0f, 0x4c2eee9c, 0x1663d3c8, 0xad0d008a};
    /** Net ids of an actor's two components live apart from the actors' own. */
    private static final int COMPONENT_ID_BASE = 0x40000000;
    private static final int COMPONENTS_PER_ACTOR = 2;
    private static final int RPC_CLIENT_SET_HAKUMAN_FINAL_ATTACK = ActorPacket.BASE_RPC_COUNT;
    private static final int RPC_CLIENT_PROCESS_HAKUMAN_ASSIST_ATTACK = ActorPacket.BASE_RPC_COUNT + 1;
    private static final int RPC_SERVER_SET_HAKUMAN_FINAL_ATTACK = ActorPacket.BASE_RPC_COUNT + 5;
    private static final int RPC_SERVER_BIND_BARRIER_DESTROYED = ActorPacket.BASE_RPC_COUNT + 6;
    // Final Blow data (400021157): dummyStr9 ms between Light Shockwaves, dummyStr10 of them; SkillInfo does not read
    // dummyStr, so the values are kept here
    private static final int JUUBI_SHOCKWAVE_INTERVAL = 1000;
    private static final int JUUBI_SHOCKWAVES = 15;
    /** The client fires the Final Blow itself when the buff ends; the flag is cleared then, or after this at most. */
    private static final int JUUBI_FINAL_BLOW_GRACE = 3000;
    private static final int FINAL_BLOW_INVINCIBLE_SEC = 4;
    public static Option finalBlowInvincibility(int skillId) {
        return new Option(1, skillId, FINAL_BLOW_INVINCIBLE_SEC);
    }

    /** GMS refreshes the client's replication clock about every five seconds. */
    private static final long CLOCK_SYNC_INTERVAL = 5000;
    /** The client drops actor traffic that reaches it while it is still loading the map. */
    private static final long ACTOR_CREATE_DELAY = 1000;
    static final int RPC_BROADCAST_PREPARE_TELEPORT = 74;
    private static final int RPC_SERVER_PREPARE_TELEPORT = 91;
    private static final int RPC_SERVER_TELEPORT_TO_SUMMONER = 92;
    public static final int START_FIELD = 807100110;
    /** Summon skill's Shikigami -> EKannaShikigami. */
    private static final Map<Integer, Integer> SHIKIGAMI_TYPE = Map.of(SUMMON_ONI, ONI, SUMMON_TENGU, TENGU,
            SUMMON_OROCHI, OROCHI);

    /** EKannaShikigami -> where it stands (the summon spot, or the summoner after a teleport). */
    private final Map<Integer, Position> actorPos = new HashMap<>();
    private final Map<Integer, ScheduledFuture> actorTimers = new HashMap<>();
    /** The replication clock the AI stamps its updates with; a test sets its own. */
    DoubleSupplier replicationClock = ActorPacket::clockNow;
    private final KannaShikigamiAi ai = new KannaShikigamiAi(this, chr, () -> replicationClock.getAsDouble());
    private boolean hakumanFinalAttack;
    private boolean loggedRpc;
    private long spiritChainsAt;
    private int spiritChainsSlv;
    private ScheduledFuture clockSync;
    private int actorBlock;
    private Field actorBlockField;
    private Field actorsField;
    private boolean actorsOnClient;
    private boolean idsFromSetField;
    private boolean actorsCarried;
    private int warpCount;
    private volatile Runnable fieldReady;
    /** EKannaShikigami -> when its summon time runs out. */
    private final Map<Integer, Long> actorUntil = new HashMap<>();
    private long juubiUntil;
    /** While Juubi holds the Shikigami: when their held time would end if the hold ran its longest; else 0. */
    private long holdEnd;
    private final KannaBerserk berserk = new KannaBerserk(chr, this::oniUntil);
    private ScheduledFuture juubiShockwaves;
    private ScheduledFuture juubiEnd;
    private int juubiShockwavesLeft;

    public Kanna(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, true);
            if (!chr.getQuestManager().hasQuestCompleted(57439)) {
                chr.getQuestManager().completeQuest(57439, false); // required to job adv
            }
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isKanna(id);
    }

    @Override
    public boolean setsCooltimeAfterSkill(int skillId) {
        return isClassJobSkill(skillId) || skillId == HAKUMENKONMOU_JUUBI_V || skillId == UNLEASH_RADIANT_FLAME
                || skillId == PRINCESS_SAKUNOS_BLESSING;
    }

    /** Haku is a client actor in v271 (AKannaShikigami_Haku); the v265 skill-pet / fox-man Haku is not used. */
    public Haku getHaku() {
        return null;
    }

    /** Shikigami whose summon time has not run out. */
    public int getActiveShikigamiCount() {
        long now = System.currentTimeMillis();
        shikigamiUntil.values().removeIf(t -> t <= now);
        return shikigamiUntil.size();
    }


    /** GMS gives the actors fresh object ids on every map; reused ones make the client build bare actors. */
    private int actorBlock() {
        Field field = chr.getField();
        if (actorBlock == 0 || field != actorBlockField) {
            actorBlock = NEXT_ACTOR_BLOCK.incrementAndGet();
            actorBlockField = field;
        }
        return actorBlock;
    }

    int actorId(int type) {
        return ACTOR_ID_BASE | (actorBlock() << ACTOR_TYPE_BITS) | type;
    }

    public int getControllerId() {
        return actorId(7);
    }

    /** The AUserController this Kanna's current actor set carries. */
    public int userControllerId() {
        return actorId(USER_CONTROLLER);
    }

    public boolean isActorId(int objectId) {
        return (objectId & ~ACTOR_TYPE_MASK) == (ACTOR_ID_BASE | (actorBlock() << ACTOR_TYPE_BITS));
    }

    /** Haku's form as GMS keeps it in record 68295: mode=Human, mode=Invisible (away), no mode with the fox out. */
    int hakuForm() {
        QuestManager qm = chr.getQuestManager();
        Quest record = qm == null ? null : qm.getQuestById(HAKU_RECORD);
        String value = record == null ? null : record.getCustomQrValue();
        if (HAKU_HUMAN_MODE.equals(value)) {
            return HAKU_HUMAN;
        }
        return HAKU_AWAY_MODE.equals(value) ? HAKU_AWAY : HAKU_FOX;
    }

    /** Haku the Familiar: the fox comes out, the next use turns Haku human, the one after sends Haku away. */
    void cycleHaku() {
        int from = hakuForm();
        int to = from == HAKU_FOX ? HAKU_HUMAN : from == HAKU_HUMAN ? HAKU_AWAY : HAKU_FOX;
        if (chr.getQuestManager() != null) {
            ClientRecordHandler.setQuestEx(chr, HAKU_RECORD,
                    to == HAKU_HUMAN ? HAKU_HUMAN_MODE : to == HAKU_AWAY ? HAKU_AWAY_MODE : "");
        }
        if (from != HAKU_AWAY) {
            ai.setHakuSummoned(from, false);
        }
        if (to != HAKU_AWAY) {
            ai.setHakuSummoned(to, true);
        }
    }

    /** Shikigami on the channel: Haku always, the others while summoned. */
    boolean isActorUp(int type) {
        return type == HAKU_FOX || actorTimers.containsKey(type);
    }

    private int[] componentIds(int type) {
        int[] ids = new int[COMPONENTS_PER_ACTOR];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = COMPONENT_ID_BASE | (actorBlock() << COMPONENT_TYPE_BITS) | (type * COMPONENTS_PER_ACTOR + i);
        }
        return ids;
    }

    private void encodeShikigami(OutPacket outPacket, int type, int hakuOut) {
        boolean out = type == hakuOut;
        KannaActorSnapshot.encodeShikigami(outPacket, type, SHIKIGAMI_HASH[type],
                new KannaActorSnapshot.Actor(actorId(type), componentIds(type), getControllerId(), chr.getUserId(),
                        chr.getId(), ActorPacket.ROLE_AUTONOMOUS, !out, out,
                        actorPos.getOrDefault(type, chr.getPosition()), chr.getFoothold()));
    }

    private void encodeRemoteController(OutPacket outPacket) {
        KannaActorSnapshot.encodeRemoteController(outPacket, getControllerId(), CONTROLLER_HASH, chr.getUserId(),
                chr.getId(), ActorPacket.ROLE_SIMULATED, shikigamiIds());
    }

    private void encodeController(OutPacket outPacket, boolean entry) {
        int[] ids = shikigamiIds();
        if (entry) {
            KannaActorSnapshot.encodeEntryController(outPacket, getControllerId(), CONTROLLER_HASH, chr.getUserId(),
                    chr.getId(), ActorPacket.ROLE_SIMULATED, ids, hakumanFinalAttack);
        } else {
            KannaActorSnapshot.encodeController(outPacket, getControllerId(), CONTROLLER_HASH, chr.getUserId(),
                    chr.getId(), ActorPacket.ROLE_SIMULATED, ids, hakumanFinalAttack);
        }
    }

    public void encodeRemoteActors(OutPacket outPacket) {
        encodeRemoteController(outPacket);
        encodeShikigamis(outPacket);
    }

    private void encodeActors(OutPacket outPacket, boolean entry) {
        encodeController(outPacket, entry);
        encodeShikigamis(outPacket);
    }

    private void encodeShikigamis(OutPacket outPacket) {
        int hakuOut = hakuForm();
        for (int type = 0; type < SHIKIGAMI_HASH.length; type++) {
            encodeShikigami(outPacket, type, hakuOut);
        }
    }

    /** The owner gets the actors as autonomous, everyone else in the map as simulated; the AI waits for this. */
    void createActors() {
        Field field = chr.getField();
        if (field == null || chr.getClient() == null) {
            return;
        }
        actorsField = field;
        actorsOnClient = true;
        chr.write(ownerCreate());
    }

    private OutPacket ownerCreate() {
        boolean userController = ServerSettings.getBoolean(FIELD_ACTORS, true);
        OutPacket owner = new OutPacket();
        if (userController) {
            ActorPacket.encodeUserController(owner, actorId(USER_CONTROLLER), chr.getUserId(), chr.getId(), true);
        }
        encodeActors(owner, false);
        return ActorPacket.create(this, chr.getId(), actorIds(userController), owner.getData());
    }

    private OutPacket remoteCreate() {
        OutPacket remote = new OutPacket();
        encodeRemoteActors(remote);
        return ActorPacket.create(this, chr.getId(), actorIds(false), remote.getData());
    }

    private int[] actorIds(boolean withUserController) {
        int[] ids = new int[SHIKIGAMI_HASH.length + (withUserController ? 2 : 1)];
        for (int type = 0; type < SHIKIGAMI_HASH.length; type++) {
            ids[type] = actorId(type);
        }
        ids[SHIKIGAMI_HASH.length] = getControllerId();
        if (withUserController) {
            ids[SHIKIGAMI_HASH.length + 1] = actorId(USER_CONTROLLER);
        }
        return ids;
    }

    int[] shikigamiIds() {
        int[] ids = new int[SHIKIGAMI_HASH.length];
        for (int type = 0; type < ids.length; type++) {
            ids[type] = actorId(type);
        }
        return ids;
    }

    OutPacket actorUpdate(byte[] objects, int... ids) {
        return ActorPacket.update(this, chr.getId(), ids, objects);
    }

    @Override
    public OutPacket actorCreate(Char receiver) {
        if (receiver == chr) {
            return actorsLive() ? ownerCreate() : null;
        }
        return chr.isHidden() ? null : remoteCreate();
    }

    @Override
    public int[] carriedActorIds() {
        return actorsCarried ? actorIds(true) : new int[0];
    }

    @Override
    public int[] remoteActorIds() {
        return actorIds(false);
    }

    /** True once the owner's client has been given this map's actors. */
    boolean actorsLive() {
        Field field = chr.getField();
        return field != null && field == actorsField;
    }

    /** The actors for the remote enter-field block, if {@code chr} is a Kanna. */
    public static boolean encodeActorsFor(Char chr, OutPacket outPacket) {
        if (chr != null && JobConstants.isKanna(chr.getJob()) && chr.getJobHandler() instanceof Kanna kanna) {
            kanna.encodeRemoteActors(outPacket);
            return true;
        }
        return false;
    }

    /**
     * SET_FIELD's actors for a Kanna, as GMS: every SET_FIELD gives them new ids; once the client has them (after the
     * first create) a map change carries them, the user controller first, and no create follows. A character-data
     * SET_FIELD carries none: they are created again once the map is up.
     */
    public static boolean encodeFieldActorsFor(Char chr, OutPacket outPacket, boolean characterData) {
        if (chr == null || !JobConstants.isKanna(chr.getJob()) || !(chr.getJobHandler() instanceof Kanna kanna)) {
            return false;
        }
        if (!ServerSettings.getBoolean(FIELD_ACTORS, true)) {
            kanna.idsFromSetField = false;
            return false;
        }
        return kanna.encodeFieldActors(outPacket, characterData);
    }

    private boolean encodeFieldActors(OutPacket outPacket, boolean characterData) {
        actorBlock = NEXT_ACTOR_BLOCK.incrementAndGet();
        actorBlockField = chr.getField();
        actorsField = null;
        idsFromSetField = true;
        actorsCarried = actorsOnClient && !characterData;
        actorsOnClient = actorsCarried;
        if (!actorsCarried) {
            return false;
        }
        ActorPacket.encodeUserController(outPacket, actorId(USER_CONTROLLER), chr.getUserId(), chr.getId(), false);
        encodeActors(outPacket, true);
        return true;
    }

    void summonActor(int type, int seconds) {
        ScheduledFuture old = actorTimers.remove(type);
        if (old != null) {
            old.cancel(false);
        }
        Position p = chr.getPosition();
        if (p != null) {
            actorPos.put(type, new Position(p.getX(), p.getY()));
        }
        long ms = Math.max(1, seconds) * 1000L;
        actorUntil.put(type, System.currentTimeMillis() + ms);
        actorTimers.put(type, EventManager.addEvent(() -> unsummonActor(type), ms));
        ai.forget(type);
        ai.summoned(type);
        ai.ensureTargeting();
        ai.place(type, p);
    }

    private void extendShikigami(long ms) {
        for (int type : new ArrayList<>(actorTimers.keySet())) {
            extendShikigami(type, ms);
        }
    }

    void extendShikigami(int type, long ms) {
        long now = System.currentTimeMillis();
        ScheduledFuture old = actorTimers.get(type);
        if (old != null) {
            old.cancel(false);
        }
        long until = actorUntil.getOrDefault(type, now) + ms;
        actorUntil.put(type, until);
        actorTimers.put(type, EventManager.addEvent(() -> unsummonActor(type), Math.max(1, until - now)));
        SHIKIGAMI_TYPE.forEach((shikigami, t) -> {
            if (t == type) {
                shikigamiUntil.computeIfPresent(shikigami, (k, end) -> end > now ? end + ms : end);
            }
        });
    }

    /** When Oni's summon time ends; while Hakumenkonmou Juubi holds it, the time it had left counts from now. */
    private long oniUntil() {
        long until = actorUntil.getOrDefault(ONI, 0L);
        return holdEnd == 0 || until == 0 ? until : System.currentTimeMillis() + until - holdEnd;
    }

    /**
     * Hakumenkonmou Juubi stops the summon time of every Shikigami out, Oni, Tengu, then Orochi: for each, one stat
     * packet with an IndieBuffTimeHold entry per skill of its buffs (n = its time left, t = Juubi's time).
     */
    void holdShikigami(int holdTime) {
        long now = System.currentTimeMillis();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        for (int type : HELD_ORDER) {
            long left = actorUntil.getOrDefault(type, 0L) - now;
            if (!actorTimers.containsKey(type) || left <= 0) {
                continue;
            }
            boolean held = false;
            for (int skill : SHIKIGAMI_BUFF_SKILLS.get(type)) {
                if (tsm.hasIndieOptionOf(skill)) {
                    tsm.holdBuffTime(skill, (int) left, holdTime);
                    held = true;
                }
            }
            if (held) {
                tsm.sendSetStatPacket();
            }
        }
        long cap = TimeUnit.SECONDS.toMillis(holdTime) + JUUBI_FINAL_BLOW_GRACE;
        holdEnd = now + cap;
        extendShikigami(cap);
    }

    /** A Shikigami summoned while Juubi holds the others is held from its start: n = its time, t = Juubi's time left. */
    void holdNewShikigami(int skillId, int type, int dur, int juubiLeftMs) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.holdBuffTime(skillId, (int) TimeUnit.SECONDS.toMillis(dur), juubiLeftMs);
        tsm.sendSetStatPacket();
        extendShikigami(type, holdEnd - System.currentTimeMillis());
    }

    /** The Final Blow restarts the held time: per Shikigami, its buffs last the time they were held longer. */
    void releaseShikigami() {
        if (holdEnd == 0) {
            return;
        }
        extendShikigami(System.currentTimeMillis() - holdEnd);
        holdEnd = 0;
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        for (int type : HELD_ORDER) {
            boolean released = false;
            for (int skill : SHIKIGAMI_BUFF_SKILLS.get(type)) {
                Option hold = tsm.getOptByCTSAndSkill(IndieBuffTimeHold, skill);
                if (hold != null && hold.nOption > 0) {
                    tsm.releaseBuffTimeHold(skill);
                    released = true;
                }
            }
            if (released) {
                tsm.sendSetStatPacket();
            }
        }
    }

    private void unsummonActor(int type) {
        actorTimers.remove(type);
        actorUntil.remove(type);
        actorPos.remove(type);
        ai.forget(type);
        ai.setHidden(type, true);
    }

    /** An RPC the owner's client called on one of this Kanna's actors (USER_ACTOR_RPC). */
    public void handleRpc(int objectId, int rpc, byte[] args) {
        ByteBuffer in = ByteBuffer.wrap(args).order(ByteOrder.LITTLE_ENDIAN);
        int type = objectId & ACTOR_TYPE_MASK;
        if (objectId == getControllerId()) {
            if (rpc == RPC_SERVER_SET_HAKUMAN_FINAL_ATTACK && in.remaining() >= 1) {
                hakumanFinalAttack = in.get() != 0;
                if (!hakumanFinalAttack) {
                    stopShockwaves();
                }
                return;
            }
            if (rpc == RPC_SERVER_BIND_BARRIER_DESTROYED) {
                if (in.remaining() >= BIND_BARRIER_ARGS) {
                    in.getLong();
                    spiritChainsBarrier(new Position(Math.round(in.getFloat()), Math.round(in.getFloat())),
                            SkillData.getSkillInfoById(SPIRIT_CHAINS));
                }
                return;
            }
        } else if (type < SHIKIGAMI_HASH.length) {
            if (ai.handle(type, objectId, rpc, args)) {
                return;
            }
            if (rpc == RPC_SERVER_PREPARE_TELEPORT && in.remaining() >= 1) {
                if (chr.getField() != null) {
                    chr.getField().broadcastPacket(ActorPacket.userActorRpc(chr.getId(), objectId,
                            RPC_BROADCAST_PREPARE_TELEPORT, new byte[]{in.get()}), chr);
                }
                return;
            }
            if (rpc == RPC_SERVER_TELEPORT_TO_SUMMONER) {
                Position p = type == HAKU_FOX || type == HAKU_HUMAN ? ai.teleportToFollowSpot(type)
                        : ai.teleportTo(type, chr.getPosition());
                if (p != null) {
                    actorPos.put(type, p);
                }
                return;
            }
        }
        if (!loggedRpc) {
            loggedRpc = true;
            log.info("[Kanna] {} actor RPC: object {}, RPC {}, {} arg bytes (not handled; later ones at debug)",
                    chr.getName(), Integer.toHexString(objectId), rpc, args.length);
        } else {
            log.debug("[Kanna] {} actor RPC: object {}, RPC {}, {} arg bytes", chr.getName(),
                    Integer.toHexString(objectId), rpc, args.length);
        }
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        super.onWarp(oldField, newField);
        if (newField == null || !isHandlerOfJob(chr.getJob())) {
            return;
        }
        // the client drops the user's actors with the map; the summoned ones come along to the new spot
        for (int type : actorTimers.keySet()) {
            actorPos.remove(type);
        }
        ai.forgetAll();
        boolean carried = actorsCarried;
        // the client dropped the old actors even when the map is the same one: new ids, none live until created
        actorsField = null;
        // a character-data SET_FIELD runs this twice (char data, then the warp's end); the ids that SET_FIELD gave
        // stay, or the ones already sent to the others in the map go stale and they keep copies of the summons
        if (!idsFromSetField) {
            actorBlock = 0;
        }
        actorsCarried = false;
        int warp = ++warpCount;
        // created once the client has its map up; until then the AI sends nothing for the new ids
        Runnable[] ready = new Runnable[1];
        ready[0] = () -> {
            if (fieldReady != ready[0]) {
                return;
            }
            fieldReady = null;
            if (chr.getClient() != null && chr.getField() == newField && warp == warpCount) {
                syncClock();
                if (carried) {
                    actorsField = newField;
                } else {
                    createActors();
                }
                for (int type = 0; type < SHIKIGAMI_HASH.length; type++) {
                    ai.place(type, chr.getPosition());
                }
                ai.ensureFollowing();
                if (clockSync == null) {
                    clockSync = EventManager.addFixedRateEvent(this::syncClock, CLOCK_SYNC_INTERVAL,
                            CLOCK_SYNC_INTERVAL);
                }
            }
        };
        fieldReady = ready[0];
        EventManager.addEvent(ready[0], ACTOR_CREATE_DELAY);
    }

    void runFieldReady() {
        Runnable ready = fieldReady;
        if (ready != null) {
            ready.run();
        }
    }

    private void syncClock() {
        if (chr.getClient() != null) {
            chr.write(ActorPacket.clockSync());
        }
    }

    @Override
    public void stopTimers() {
        releaseShikigami();
        for (ScheduledFuture f : actorTimers.values()) {
            f.cancel(false);
        }
        actorTimers.clear();
        actorUntil.clear();
        actorPos.clear();
        ai.stop();
        if (clockSync != null) {
            clockSync.cancel(false);
            clockSync = null;
        }
        stopShockwaves();
        berserk.stop();
        if (juubiEnd != null) {
            juubiEnd.cancel(false);
            juubiEnd = null;
        }
        juubiUntil = 0;
        hakumanFinalAttack = false;
        super.stopTimers();
    }


    // Hakumenkonmou Juubi ---------------------------------------------------------------------------------------------

    private void setHakumanFinalAttack(boolean on) {
        hakumanFinalAttack = on;
        if (chr.getClient() != null) {
            chr.write(ActorPacket.userActorRpc(chr.getId(), getControllerId(), RPC_CLIENT_SET_HAKUMAN_FINAL_ATTACK,
                    new byte[]{(byte) (on ? 1 : 0)}));
        }
    }

    private void stopShockwaves() {
        if (juubiShockwaves != null) {
            juubiShockwaves.cancel(false);
            juubiShockwaves = null;
        }
        juubiShockwavesLeft = 0;
    }

    /**
     * Haku awakens for time sec: the buff the client checks (IndieLoopEffect, reason 400021017), the slot 25 flag, a
     * Light Shockwave every interval, Shikigami summon time held.
     */
    private void startJuubi(int slv) {
        long now = System.currentTimeMillis();
        SkillInfo si = SkillData.getSkillInfoById(HAKUMENKONMOU_JUUBI_V);
        if (si == null || now < juubiUntil) {
            return;
        }
        int sec = Math.max(1, si.getValue(time, Math.max(1, slv)));
        juubiUntil = now + sec * 1000L;
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieLoopEffect, new Option(Math.max(1, slv), HAKUMENKONMOU_JUUBI_V, sec));
        tsm.sendSetStatPacket();
        holdShikigami(sec);
        setHakumanFinalAttack(true);
        stopShockwaves();
        juubiShockwavesLeft = JUUBI_SHOCKWAVES;
        juubiShockwaves = EventManager.addFixedRateEvent(this::shockwave, JUUBI_SHOCKWAVE_INTERVAL,
                JUUBI_SHOCKWAVE_INTERVAL);
        if (juubiEnd != null) {
            juubiEnd.cancel(false);
        }
        juubiEnd = EventManager.addEvent(() -> {
            stopShockwaves();
            if (hakumanFinalAttack && System.currentTimeMillis() >= juubiUntil) {
                setHakumanFinalAttack(false);
            }
            releaseShikigami();
        }, sec * 1000L + JUUBI_FINAL_BLOW_GRACE);
    }

    private void shockwave() {
        if (!hakumanFinalAttack || juubiShockwavesLeft <= 0 || System.currentTimeMillis() >= juubiUntil
                || chr.getClient() == null || chr.getField() == null) {
            stopShockwaves();
            return;
        }
        juubiShockwavesLeft--;
        chr.write(ActorPacket.userActorRpc(chr.getId(), getControllerId(), RPC_CLIENT_PROCESS_HAKUMAN_ASSIST_ATTACK,
                new byte[0]));
    }

    /** The Final Blow ends the awakening; the flag goes first, or the client would fire a second one. */
    private void finalBlow() {
        stopShockwaves();
        juubiUntil = 0;
        if (hakumanFinalAttack) {
            setHakumanFinalAttack(false);
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasAOptByCTSAndSkill(IndieLoopEffect, HAKUMENKONMOU_JUUBI_V)) {
            tsm.removeStatsBySkill(HAKUMENKONMOU_JUUBI_V);
        }
        releaseShikigami();
    }

    /**
     * Barrier: Spirit Chains: its one target (dummyStr4; the client picks the highest Max HP) is bound for time sec.
     * Runs after the attack's damage: GMS sends the cooldown, then the HP indicator, then the bind (bind register,
     * freeze effect, mob stat set).
     */
    private void spiritChains(AttackInfo attackInfo) {
        SkillInfo si = SkillData.getSkillInfoById(SPIRIT_CHAINS);
        Field field = chr.getField();
        if (si == null || field == null || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }
        Mob target = null;
        for (int id : attackInfo.getMobIds()) {
            if (field.getLifeByObjectID(id) instanceof Mob m && m.getHp() > 0 && (target == null || m.getMaxHp() > target.getMaxHp())) {
                target = m;
            }
        }
        if (target == null) {
            return;
        }
        Option o = new Option();
        o.nOption = 1;
        o.rOption = SPIRIT_CHAINS;
        o.tOption = si.getValue(time, Math.max(1, attackInfo.slv));
        DebuffUtil.applyDebuffOnMobs(chr, MobStat.Freeze, o, List.of(target.getObjectId()));
        Position landing = spiritChainsLanding(attackInfo, target.getPosition());
        EventManager.addEvent(() -> {
            if (chr.getField() == field) {
                spiritChainsBarrier(landing, si);
            }
        }, SPIRIT_CHAINS_FLIGHT_MS);
    }

    /**
     * Where the chain lands: the end point the client's attack carries (after its start point and rect), which is the
     * spot GMS's client asks the barrier for; the bound mob's position when the attack has no chain.
     */
    static Position spiritChainsLanding(AttackInfo attackInfo, Position target) {
        byte[] points = attackInfo.sui == null ? null : attackInfo.sui.trailer;
        if (points == null || points.length != SPIRIT_CHAINS_CHAIN_BYTES) {
            return target.deepCopy();
        }
        ByteBuffer in = ByteBuffer.wrap(points, SPIRIT_CHAINS_END_AT, 2 * Float.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        return new Position(Math.round(in.getFloat()), Math.round(in.getFloat()));
    }

    /**
     * The chain GMS draws after the bind: the client flies it along the attack's points and, where it lands, asks for
     * the barrier (the bind-barrier RPC). Without it the client never asks.
     */
    static Effect spiritChainsEffect(AttackInfo attackInfo, SkillInfo si) {
        byte[] points = attackInfo.sui == null ? null : attackInfo.sui.trailer;
        if (points == null || points.length != SPIRIT_CHAINS_CHAIN_BYTES) {
            return null;
        }
        return Effect.skillObjectEffect(SPIRIT_CHAINS, points, si.getValue(x, Math.max(1, attackInfo.slv)),
                SPIRIT_CHAINS_EFFECT_LAST);
    }


    /**
     * Heart-Wreck Talisman's field hits mark every monster it hits: more damage taken from the Shikigami, x% for time
     * sec, carried by the attack skill.
     */
    private void heartWreckMark(AttackInfo attackInfo) {
        Option o = heartWreckMark(attackInfo.skillId, attackInfo.slv);
        if (o == null || chr.getField() == null || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }
        DebuffUtil.applyDebuffOnMobs(chr, MobStat.KannaAddAttack, o, attackInfo.getMobIds());
    }

    /**
     * The talisman Heart-Wreck Talisman leaves where it is cast: a skill area the client attacks from (42121023, HEXA
     * 42141002) every subTime for its time, the first hit attackDelay after the cast.
     */
    static SkillAreaActor.Kind heartWreckArea(int skillId, SkillInfo si, int slv) {
        return talismanArea(skillId, si, slv, HEART_WRECK_ASSET);
    }

    /**
     * The barrier Spirit Chains leaves where its chain lands: a skill area the client attacks from (42121026) every
     * subTime for its time. The client asks for it once its chain reaches the target (the bind-barrier RPC, with the
     * spot), about 0.5 s after the attack.
     */
    static SkillAreaActor.Kind spiritChainsArea(SkillInfo si, int slv) {
        return talismanArea(SPIRIT_CHAINS, si, slv, SPIRIT_CHAINS_ASSET);
    }

    private static SkillAreaActor.Kind talismanArea(int skillId, SkillInfo si, int slv, long assetKey) {
        float interval = si.getValue(subTime, slv) / MS_PER_SECOND;
        int life = si.getValue(time, slv);
        int hits = interval > 0 ? Math.round(life / interval) : life;
        return new SkillAreaActor.Kind(skillId, 0, interval, life, hits, assetKey,
                si.getValue(attackDelay, slv) / (double) MS_PER_SECOND);
    }

    void onSpiritChainsAttack(int slv) {
        spiritChainsAt = System.currentTimeMillis();
        spiritChainsSlv = Math.max(1, slv);
    }

    /** One barrier per Spirit Chains attack, where the client's chain landed; direction 0 on GMS. */
    SkillAreaActor spiritChainsBarrier(Position at, SkillInfo si) {
        if (si == null || System.currentTimeMillis() - spiritChainsAt > BIND_BARRIER_WINDOW_MS) {
            return null;
        }
        spiritChainsAt = 0;
        return SkillAreaActor.spawn(chr, spiritChainsArea(si, spiritChainsSlv), spiritChainsSlv, at, 0);
    }

    static Option heartWreckMark(int skillId, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return null;
        }
        int level = Math.max(1, slv);
        Option o = new Option();
        o.nOption = si.getValue(x, level);
        o.rOption = skillId;
        o.tOption = si.getValue(time, level);
        return o;
    }

    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        boolean byQuest = !JobPathModule.isManaged(chr);
        if (byQuest && chr.getJob() < JobConstants.JobEnum.KANNA_3.getJobId()) {
            advanceByLevel(JobConstants.JobEnum.KANNA_1.getJobId(), JobConstants.JobEnum.KANNA_2.getJobId());
            return;
        }
        advanceByLevel(JobConstants.JobEnum.KANNA_1.getJobId(), JobConstants.JobEnum.KANNA_2.getJobId(),
                JobConstants.JobEnum.KANNA_3.getJobId(), JobConstants.JobEnum.KANNA_4.getJobId());
        if (chr.getLevel() >= THIRD_JOB_LEVEL && !byQuest) {
            completeQuestsIfNeeded(THIRD_JOB_QUEST);
        }
    }


    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void afterAttackDamage(Client c, AttackInfo attackInfo) {
        if (attackInfo.skillId == SPIRIT_CHAINS) {
            spiritChains(attackInfo);
        }
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        ai.onOwnerAttack();
        if (KannaBerserk.isOniAttack(attackInfo.skillId)) {
            berserk.onOniAttack();
        }
        switch (attackInfo.skillId) {
            case HAKUMENKONMOU_JUUBI_V:
                startJuubi(attackInfo.slv);
                break;
            case HAKUMENKONMOU_FINAL_BLOW:
                finalBlow();
                break;
            case SPIRIT_CHAINS:
                onSpiritChainsAttack(attackInfo.slv); // the bind goes out in afterAttackDamage
                break;
            case HEART_WRECK_TALISMAN_ATTACK:
            case HEXA_HEART_WRECK_TALISMAN_ATTACK:
                heartWreckMark(attackInfo);
                break;
        }
        super.handleAttack(c, attackInfo);
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    private static final int CRIMSON_FLAME = 42100008;
    private static final int CRIMSON_COVENANT_II = 42100005;
    private static final int IVORY_FANG = 42120015;
    private static final int CRIMSON_COVENANT_III = 42110009;
    private static final int OBSIDIAN_FEATHER_II = 42120016;
    private static final int RAIN_OF_DARKNESS = 42120021;
    /** Rain of Darkness stacks a Tengu summon gives (dummyStr2 of 42120016, dummyStr7 of 42141013). */
    private static final int RAIN_OF_DARKNESS_STACKS = 1;
    /** EKannaShikigami in the order GMS holds and restarts their buff time. */
    private static final int[] HELD_ORDER = {ONI, TENGU, OROCHI};
    /** EKannaShikigami -> the skills its buffs carry: the summon (normal or HEXA) and what the summon brings. */
    private static final Map<Integer, List<Integer>> SHIKIGAMI_BUFF_SKILLS = Map.of(
            ONI, List.of(SUMMON_ONI, HEXA_SUMMON_ONI, CRIMSON_FLAME, KannaBerserk.BERSERK),
            TENGU, List.of(SUMMON_TENGU, HEXA_SUMMON_TENGU, RAIN_OF_DARKNESS),
            OROCHI, List.of(SUMMON_OROCHI, HEXA_SUMMON_OROCHI, IVORY_FANG));

    /**
     * The packets GMS sends with a Shikigami: its icon and calc entry for the summon's time; Oni: Crimson Flame's
     * IndieNBDR (Crimson Covenant II's w at its level), then the Berserk stacks; Tengu: the Rain of Darkness stacks; Orochi: IndieDamReduceR x and, with
     * Ivory Fang, no knock-back.
     */
    private void shikigamiBuffs(int skillId, int shikigami, SkillInfo si, int slv, int dur) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieBuffIcon, new Option(slv, skillId, dur));
        tsm.putCharacterStatValue(IndieCalcDamageStat, new Option(slv, skillId, dur));
        tsm.sendSetStatPacket();
        if (shikigami == SUMMON_ONI) {
            int covenantLevel = chr.getSkillLevel(CRIMSON_COVENANT_II);
            SkillInfo covenant = SkillData.getSkillInfoById(CRIMSON_COVENANT_II);
            if (covenantLevel > 0 && covenant != null) {
                tsm.putCharacterStatValue(IndieNBDR,
                        new Option(covenant.getValue(w, covenantLevel), CRIMSON_FLAME, dur));
                tsm.sendSetStatPacket();
            }
            if (skillId == HEXA_SUMMON_ONI || chr.hasSkill(CRIMSON_COVENANT_III)) {
                berserk.start();
            } else {
                berserk.stop();
            }
        } else if (shikigami == SUMMON_TENGU) {
            if (skillId == HEXA_SUMMON_TENGU || chr.hasSkill(OBSIDIAN_FEATHER_II)) {
                tsm.putCharacterStatValue(IndieCalcDamageStat,
                        new Option(RAIN_OF_DARKNESS_STACKS, RAIN_OF_DARKNESS, dur));
                tsm.sendSetStatPacket();
            }
        } else if (shikigami == SUMMON_OROCHI) {
            if (si.getValue(x, slv) > 0) {
                tsm.putCharacterStatValue(IndieDamReduceR, new Option(si.getValue(x, slv), skillId, dur));
            }
            if (chr.hasSkill(IVORY_FANG)) {
                tsm.putCharacterStatValue(IndieNoKnockBack, new Option(1, IVORY_FANG, dur));
            }
            tsm.sendSetStatPacket();
        }
    }

    /** Unleash the Radiant Flame: the icon and the calc entry of the skill cast (n = its level) for its time. */
    private void radiantFlame(TemporaryStatManager tsm, int skillId, SkillInfo si, int slv) {
        int dur = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieBuffIcon, new Option(slv, skillId, dur));
        tsm.putCharacterStatValue(IndieCalcDamageStat, new Option(slv, skillId, dur));
        tsm.sendSetStatPacket();
    }

    /** [Order] Standby is a switch: the first cast puts the loop effect on without an end, the next one takes it off. */
    private void toggleStandby(TemporaryStatManager tsm, int skillId) {
        if (tsm.hasAOptByCTSAndSkill(IndieLoopEffect, skillId)) {
            tsm.removeStatsBySkill(skillId);
        } else {
            tsm.putCharacterStatValue(IndieLoopEffect, new Option(1, skillId, 0), true);
            tsm.sendSetStatPacket();
        }
        chr.write(UserPacket.effect(Effect.skillObjectEffect(skillId)));
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        ai.onOrder(skillId);
        if (SHIKIGAMI.containsKey(skillId)) {
            int shikigami = SHIKIGAMI.get(skillId);
            int dur = si.getValue(time, slv);
            int type = SHIKIGAMI_TYPE.get(shikigami);
            shikigamiUntil.put(shikigami, System.currentTimeMillis() + dur * 1000L);
            summonActor(type, dur);
            if (holdEnd != 0) {
                holdNewShikigami(skillId, type, dur, (int) Math.max(0, juubiUntil - System.currentTimeMillis()));
            }
            shikigamiBuffs(skillId, shikigami, si, slv, dur);
            return;
        }
        switch (skillId) {
            case HAKU_THE_FAMILIAR:
                cycleHaku();
                break;
            case HAKUMENKONMOU_JUUBI_V:
                startJuubi(slv);
                break;
            case HAKUMENKONMOU_FINAL_BLOW:
                finalBlow();
                tsm.putCharacterStatValue(IndieNotDamaged, finalBlowInvincibility(skillId), true);
                tsm.sendSetStatPacket();
                break;
            case CURSE_WARD: {
                // invincible for time sec, with the barrier's loop effect
                int dur = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, skillId, dur), true);
                tsm.putCharacterStatValue(IndieInfiniteMDF, new Option(1, skillId, dur), true);
                tsm.sendSetStatPacket();
                tsm.putCharacterStatValue(IndieLoopEffect, new Option(1, skillId, dur), true);
                tsm.sendSetStatPacket();
                break;
            }
            case UNLEASH_RADIANT_FLAME:
            case HEXA_UNLEASH_RADIANT_FLAME:
                radiantFlame(tsm, skillId, si, slv);
                break;
            case HEART_WRECK_TALISMAN:
            case HEXA_HEART_WRECK_TALISMAN: {
                Position at = skillUseInfo.targetPosition != null ? skillUseInfo.targetPosition : chr.getPosition();
                SkillAreaActor.spawn(chr, heartWreckArea(skillId, si, slv), slv, at, skillUseInfo.isLeft ? 1 : 0);
                break;
            }
            case ORDER_STANDBY:
                toggleStandby(tsm, skillId);
                break;
            case CALL_OF_UNITY: {
                // a stack per summoned Shikigami (up to 3): Damage x% and Critical Rate y% per stack
                int stacks = Math.max(1, Math.min(3, getActiveShikigamiCount()));
                int dur = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, new Option(si.getValue(x, slv) * stacks, skillId, dur));
                if (si.getValue(y, slv) > 0) {
                    tsm.putCharacterStatValue(IndieCr, new Option(si.getValue(y, slv) * stacks, skillId, dur));
                }
                tsm.putCharacterStatValue(IndieBuffIcon, new Option(slv, skillId, dur));
                tsm.sendSetStatPacket();
                chr.write(UserPacket.effect(Effect.skillObjectEffect(skillId)));
                break;
            }
        }
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setPosMap(START_FIELD);
        if (chr.getEquippedInventory().getItemBySlot(BodyPart.Shield.getVal()) == null) {
            Item item = ItemData.getItemDeepCopy(1354300); // Talisman (v266+ secondary); hardcode-ok
            if (item != null) {
                item.setBagIndex(BodyPart.Shield.getVal());
                chr.getEquippedInventory().addItem(item);
            }
        }
    }

    /** A character made outside the tutorial (the bots, the test command) starts in Momijigaoka at its 1st job. */
    public static void startAtFirstJob(Char chr) {
        Hayato.startInTown(chr, JobConstants.JobEnum.KANNA_1.getJobId());
    }
}
