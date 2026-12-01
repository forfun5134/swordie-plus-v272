package net.swordie.ms.world.field;

import net.swordie.ms.client.character.challenger.NewRecruitMissions;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.Server;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.character.CharacterBossClears;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.client.character.SolHecateSkins;
import net.swordie.ms.client.character.union.AccountArtifactService;
import net.swordie.ms.constants.GameConstants;
import io.netty.util.internal.ConcurrentSet;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.events.ItemBurningMissions;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PowerCrystal;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.client.jobs.common.ItemSkillHandler;
import net.swordie.ms.world.field.modules.RuneStoneFieldModule;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.TownPortal;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.enums.customscripts.CustomFUEFieldScripts;
import net.swordie.ms.enums.customscripts.CustomFieldScripts;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.*;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.drop.RareDropEffect;
import net.swordie.ms.life.mob.BossAppear;
import net.swordie.ms.life.mob.ChangeableMobStats;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobAppearType;
import net.swordie.ms.life.mob.MobEnterTags;
import net.swordie.ms.life.mob.MobMoveAction;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.BuffedChannels;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.HeroicEconomy;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.fieldevents.FieldEvent;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.obstacleatom.ObstacleAtomInfo;
import net.swordie.ms.world.field.obstacleatom.ObstacleInRowInfo;
import net.swordie.ms.world.field.obstacleatom.ObstacleRadianInfo;
import net.swordie.orm.dao.AccountDao;
import net.swordie.orm.dao.SworDaoFactory;
import net.swordie.ms.client.character.ultima.ShadowSupplies;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.SkillStat.time;

/**
 * Created on 12/14/2017.
 */
public class Field {
    private static final AccountDao accountDao = (AccountDao) SworDaoFactory.getByClass(Account.class);
    private static final Logger log = LogManager.getLogger();

    private int id;
    private final Map<Integer, Life> lifes;
    private final Map<Class, Set<Life>> lifeTypeMap;
    private final List<Char> chars;
    private final Map<Life, Char> lifeToControllers;
    private final Map<Life, ScheduledFuture> lifeSchedules;
    private volatile int objectIDCounter = 1000000; // hardcode-ok
    private boolean userFirstEnter = false;
    private ScriptManagerImpl scriptManager;
    private RuneStone runeStone;
    private long nextRuneStoneSpawn;
    private int burningFieldLevel = GameConstants.BURNING_FIELD_LEVEL_ON_START;
    private int burningEmptyTicks; // ticks in a row with no one in the map (a stage more every hour)
    private long nextEliteSpawnTime = System.currentTimeMillis();
    private int killedElites;
    private EliteState eliteState;
    private List<TownPortal> townPortalList = new ArrayList<>();
    private boolean isChannelField;
    private Clock clock;
    private int channel;
    private Channel channelInstance;
    private boolean changeToChannelOnLeave;
    private Map<String, Object> properties;
    private long lastFieldBossSpawnTime;
    private FieldEvent fieldEvent;
    private ScheduledFuture<?> blowWeatherClear;
    private Instance instance;
    private FieldOwnershipManager fieldOwnershipManager;
    private volatile boolean bossSpawned; // a boss monster has appeared here (boss encounters reset cooldowns on leaving)
    private final Set<Integer> spawnedTemplates = ConcurrentHashMap.newKeySet(); // templates that have entered here (a boss's GMS entrance plays once)
    // a life spawned while a char is in the field but before spawnLifesForChar reached it (a first-enter script runs
    // async) already went to that char with the spawn; guarded by the field's monitor, the one addLife and removeLife
    // hold, so a spawn from inside a removal keeps a single lock order
    private final Map<Char, Set<Life>> lifesSentBeforeLoad = new HashMap<>();
    private volatile int consumeItemCoolTime;
    private final long createdAt = System.currentTimeMillis();
    private final AtomicInteger fieldActorIds = new AtomicInteger();
    /** One spawn pass at a time: the channel's timer and a spawn totem's extra passes run on different threads. */
    private final Object mobGenLock = new Object();
    private final List<SkillAreaActor> skillAreaActors = new CopyOnWriteArrayList<>();

    public Field(int fieldID) {
        this.id = fieldID;
        this.lifes = new ConcurrentHashMap<>();
        this.lifeTypeMap = new ConcurrentHashMap<>();
        this.chars = new CopyOnWriteArrayList<>();
        this.lifeToControllers = new ConcurrentHashMap<>();
        this.lifeSchedules = new ConcurrentHashMap<>();
        this.properties = new HashMap<>();
    }

    public void startFieldScript() {
        String script = getInfo().getFieldScript();
        // A map whose field script is also its enter script (Ghost Sniper, Ghostacular Mansion) already runs it for
        // each player who comes in, so don't run it on load too
        if (script != null && (script.equalsIgnoreCase(getInfo().getOnUserEnter())
                || script.equalsIgnoreCase(getInfo().getOnFirstUserEnter()))) {
            return;
        }
        startScript(script);
    }

    public void startScript(String script) {
        if (FieldConstants.isDoNotRunFieldScriptNames(script)) {
            return;
        }
        startScript(script, null);
    }

    public void startScript(String script, Mob mob) {
        // mob is filled if starting an onDeath mob script
        Map<String, Object> props = new HashMap<>();
        if (mob != null) {
            props.put("mob", mob);
        }
        if (script != null && !"".equalsIgnoreCase(script)) {
            log.debug(String.format("Starting field script %s.", script));
            getScriptManager().startScript(getId(), script, ScriptType.Field, props);
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public RuneStone getRuneStone() {
        return runeStone;
    }

    public void setRuneStone(RuneStone runeStone) {
        this.runeStone = runeStone;
    }

    public Map<Integer, Life> getLifes() {
        return lifes;
    }

    private Map<Class, Set<Life>> getLifeTypeMap() {
        return lifeTypeMap;
    }

    public synchronized void addLife(Life life) {
        if (life.getObjectId() < 0) {
            life.setObjectId(getNewObjectID());
        }
        if (!getLifes().containsKey(life.getObjectId())) {
            getLifes().put(life.getObjectId(), life);
            addLifeType(life);
            life.setField(this);
            life.onFieldEnter();
        }
    }

    private void addLifeType(Life life) {
        var clazz = life.getClass();
        var map = getLifeTypeMap();
        if (!map.containsKey(clazz)) {
            map.put(clazz, new ConcurrentSet<>());
        }
        map.get(clazz).add(life);
    }

    public void removeLife(int id) {
        Life life = getLifeByObjectID(id);
        if (life == null) {
            return;
        }

        removeLifeType(life);
        getLifes().remove(life.getObjectId());
        getLifeToControllers().remove(life);
        if (life instanceof Mob) {
            noteMobLeft(id, System.currentTimeMillis());
        }

        var future = getLifeSchedules().remove(life);
        EventManager.stopTimer(future);
        getLifeSchedules().remove(life);
    }

    /** How long a monster that left is remembered: its death animation, while the client may still move it. */
    static final long MOB_LEFT_MEMORY_MS = 5000;
    /** The remembered monsters are pruned of expired ones past this many. */
    private static final int MOBS_LEFT_PRUNE_SIZE = 256;
    private final Map<Integer, Long> mobsLeft = new ConcurrentHashMap<>();

    private void noteMobLeft(int objectId, long nowMs) {
        if (mobsLeft.size() > MOBS_LEFT_PRUNE_SIZE) {
            mobsLeft.values().removeIf(at -> nowMs - at > MOB_LEFT_MEMORY_MS);
        }
        mobsLeft.put(objectId, nowMs);
    }

    /**
     * True for a monster that left this field a moment ago. The client keeps moving a monster while its death plays;
     * answering those moves with another leave sent three MOB_LEAVE_FIELD per kill.
     */
    public boolean mobLeftRecently(int objectId, long nowMs) {
        Long at = mobsLeft.get(objectId);
        return at != null && nowMs - at <= MOB_LEFT_MEMORY_MS;
    }

    private void removeLifeType(Life life) {
        var clazz = life.getClass();
        var map = getLifeTypeMap();
        map.get(clazz).remove(life);
    }

    public void spawnSummonAndRemoveOld(Summon summon) {
        if (!SummonNode.canSpawn(summon.getSkillID())) {
            return;
        }
        if (!SkillConstants.isStackingSummon(summon.getSkillID())) {
            Summon oldSummon = (Summon) getLifes().values().stream()
                    .filter(s -> s instanceof Summon &&
                            ((Summon) s).getChr() == summon.getChr() &&
                            ((Summon) s).getSkillID() == summon.getSkillID())
                    .findFirst().orElse(null);
            if (oldSummon != null) {
                oldSummon.setRecast(true);
                removeLife(oldSummon.getObjectId(), false);
            }
        }
        spawnSummon(summon);
    }

    public void spawnSummon(Summon summon) {
        spawnSummon(summon, EnterType.Animation);
    }

    public void spawnSummon(Summon summon, EnterType enterType) {
        if (!SummonNode.canSpawn(summon.getSkillID())) {
            return;
        }
        if (summon.getSummonTerm() > 0) {
            scheduleSummonRemoval(summon);
        }
        spawnLife(summon, null, enterType);
    }

    /** Restarts a spawned summon's removal timer from now with its current term. */
    public void rescheduleSummonRemoval(Summon summon) {
        EventManager.stopTimer(getLifeSchedules().remove(summon));
        scheduleSummonRemoval(summon);
    }

    private void scheduleSummonRemoval(Summon summon) {
        int addedTerm = SkillConstants.isExplodeOnDeathSummon(summon.getSkillID()) ? 2000 : 0;
        ScheduledFuture sf = EventManager.addEvent(() -> removeSummon(summon), summon.getSummonTerm() + addedTerm);
        addLifeSchedule(summon, sf);
    }

    public void removeSummon(Summon summon) {
        removeLife(summon.getObjectId(), true);
    }

    public void removeSummon(int skillID, int chrID) {
        Summon summon = (Summon) getLifes().values().stream()
                .filter(s -> s instanceof Summon &&
                        ((Summon) s).getChr().getId() == chrID &&
                        ((Summon) s).getSkillID() == skillID)
                .findFirst().orElse(null);
        if (summon != null) {
            removeLife(summon.getObjectId(), false);
        }
    }

    public void spawnWreckage(Char chr, Wreckage wreckage) {
        addLife(wreckage);
        broadcastPacket(FieldPacket.addWreckage(wreckage, getWreckageByChrId(chr.getId()).size()));
        addLifeSchedule(wreckage, EventManager.addEvent(() -> removeWreckage(chr, wreckage), wreckage.getDuration(), TimeUnit.MILLISECONDS));
    }

    public void removeWreckage(Char chr, Wreckage wreckage) {
        removeWreckage(chr, Arrays.asList(wreckage));
    }

    public void removeWreckage(Char chr, List<Wreckage> wreckageList) {
        broadcastPacket(FieldPacket.delWreckage(chr, wreckageList));
        for (Wreckage wreckage : wreckageList) {
            removeLife(wreckage);
        }
    }

    public void spawnFamiliar(Familiar familiar, Char onlyChar) {
        spawnFamiliar(familiar, onlyChar, EnterType.Animation);
    }

    public void spawnFamiliar(Familiar familiar, Char onlyChar, EnterType enterType) {
        spawnLife(familiar, onlyChar, enterType);
    }

    public void removeFamiliar(Familiar familiar) {
        familiar.deactivateOptions();
        var life = getLifeByObjectID(familiar.getObjectId());
        if (life instanceof Familiar) {
            removeLife(life);
        }
    }

    public void spawnImmovableObj(ImmovableObj immovableObj) {
        addLife(immovableObj);
        int duration = immovableObj.getDuration();
        if (duration > 0) {
            ScheduledFuture sf = EventManager.addEvent(() -> removeLife(immovableObj.getObjectId(), true), duration);
            addLifeSchedule(immovableObj, sf);
        }

        immovableObj.broadcastSpawnPacket(null, null); // onlyChar & enterType aren't used in ImmovableObj broadcastSpawnPacket
    }

    public void removeImmovableObj(ImmovableObj immovableObj) {
        removeLife(immovableObj);
    }

    public void spawnLife(Life life, Char onlyChar) {
        spawnLife(life, onlyChar, EnterType.Animation);
    }

    public void spawnLife(Life life, Char onlyChar, EnterType enterType) {
        if (life instanceof Mob mob && mob.getEnterTag().isEmpty()) {
            mob.setEnterTag(MobEnterTags.forField(getId()));
        }
        boolean shownToChar = false;
        synchronized (this) {
            addLife(life);
            if (getChars().size() > 0) {
                shownToChar = onlyChar != null;
                Mob entering = life instanceof Mob && onlyChar == null ? (Mob) life : null;
                if (entering != null && spawnedTemplates.add(entering.getTemplateId()) && entering.getAppearType() == -2) {
                    BossAppear.Appear appear = BossAppear.get(entering.getTemplateId());
                    if (appear != null) {
                        entering.setAppearType((byte) appear.type());
                        entering.setOption(appear.option());
                    }
                }
                // a monster's spawn packet to everyone carries the grant: told first as well, the controller got the
                // grant twice, the first time for a monster its client didn't have yet
                determineNewLifeControllerIfAbsent(life, entering == null);
                life.broadcastSpawnPacket(onlyChar, enterType);
                if (entering != null && entering.getAppearType() != MobAppearType.REGEN) {
                    entering.setAppearType(MobAppearType.NORMAL); // the entrance plays once; GMS re-sends it standing
                }
                lifesSentBeforeLoad.forEach((chr, sent) -> {
                    if (onlyChar == null || onlyChar.equals(chr)) {
                        sent.add(life);
                    }
                });
            }
        }
        if (shownToChar && life instanceof AffectedArea) {
            checkCharInAffectedAreas(onlyChar);
        }

        if (life instanceof Mob) {
            var mob = (Mob) life;
            mob.setShownToField(true);
            if (mob.isBoss()) {
                bossSpawned = true;
            }
            Events.onMobSpawn(this, mob);
        }
    }

    /**
     * @return true once a boss monster has spawned in this field
     */
    public boolean isBossSpawned() {
        return bossSpawned;
    }

    private void determineNewLifeControllerIfAbsent(Life life) {
        determineNewLifeControllerIfAbsent(life, true);
    }

    /** @param notify false when the spawn packet that follows goes to every character and carries the controller */
    private void determineNewLifeControllerIfAbsent(Life life, boolean notify) {
        determineNewLifeControllerIfAbsent(life, notify, null);
    }

    /** @param spawnTarget the one character the spawn packet that follows goes to; it carries that character's grant */
    private void determineNewLifeControllerIfAbsent(Life life, Char spawnTarget) {
        determineNewLifeControllerIfAbsent(life, true, spawnTarget);
    }

    private void determineNewLifeControllerIfAbsent(Life life, boolean notify, Char spawnTarget) {
        Char controller = null;
        if (getLifeToControllers().containsKey(life)) {
            controller = getLifeToControllers().get(life);
        }
        if (controller == null) {
            // an NPC's spawn packet that follows carries the controller
            setRandomController(life, notify && !(life instanceof Npc), spawnTarget);
        }
    }

    private void setRandomController(Life life) {
        setRandomController(life, true);
    }

    private void setRandomController(Life life, boolean notify) {
        setRandomController(life, notify, null);
    }

    private void setRandomController(Life life, boolean notify, Char spawnTarget) {
        // No chars -> set controller to null, so a controller will be assigned next time someone enters this field
        Char controller = null;
        if (getChars().size() > 0) {
            var possibleControllers = new HashSet<>(getChars());
            possibleControllers.removeIf(Char::isHidden);
            // Server-driven characters have no client to move what they control, so they never get control
            possibleControllers.removeIf(net.swordie.ms.ext.ServerHooks::isAutomated);
            controller = Util.getRandomFromCollection(possibleControllers);
            // a grant before the monster's MOB_ENTER_FIELD crashes the 272.3 client (OnMobChangeController 0x1440dd530)
            if (notify && (spawnTarget == null || !spawnTarget.equals(controller))) {
                life.notifyControllerChange(controller);
            }
            if (life instanceof Mob && CustomConstants.AUTO_AGGRO && FieldConstants.isAggroField(this.getId())) {
                broadcastPacket(MobPool.forceChase(life.getObjectId(), false));
            }
        }
        putLifeController(life, controller);
    }

    public void removeLife(Life life) {
        removeLife(life.getObjectId(), false);
        life.resetObjectId();
    }

    public List<Char> getChars() {
        return chars;
    }

    public Collection<Char> getCharsReadOnly() {
        return getChars();
    }

    public int nextFieldActorId() {
        return fieldActorIds.incrementAndGet();
    }

    /** The field's time as the actor channel counts it (slot 12 of its objects). */
    public int getFieldTick() {
        return (int) ((System.currentTimeMillis() - createdAt) / SkillAreaActor.FIELD_TICK_MS);
    }

    public void addSkillAreaActor(SkillAreaActor area) {
        skillAreaActors.add(area);
    }

    public void removeSkillAreaActor(SkillAreaActor area) {
        skillAreaActors.remove(area);
    }

    public Char getCharByID(int id) {
        return getChars().stream().filter(c -> c.getId() == id).findFirst().orElse(null);
    }

    public void addChar(Char chr) {
        if (!getChars().contains(chr)) {
            initTimers();
            StrangeOrnateChest.refresh(this);

            synchronized (this) {
                lifesSentBeforeLoad.put(chr, new HashSet<>());
                getChars().add(chr);
            }
            if (!isUserFirstEnter()) {
                // our own script for a map wins over the data's (v265 data names scripts for some of these maps)
                String script = null;
                if (CustomFUEFieldScripts.getByVal(getId()) != null) {
                    script = CustomFUEFieldScripts.getByVal(getId()).toString();
                } else if (hasUserFirstEnterScript()) {
                    script = getInfo().getOnFirstUserEnter();
                }
                if (script != null) {
                    getScriptManager().startScript(getId(), getId(), script, ScriptType.FirstEnterField, "chr", chr);
                    setUserFirstEnter(true);
                }
            }
            execUserEnterScript(chr);
            ShadowSupplies.onFieldEnter(chr);
        }
        broadcastPacket(UserPool.userEnterField(chr), chr);
        OutPacket hecateSkin = SolHecateSkins.remoteSkinPacket(chr);
        if (hecateSkin != null) {
            broadcastPacket(hecateSkin, chr); // before the summons that come along, so their spirit is drawn in it
        }
    }

    private void initTimers() {

    }

    private boolean hasUserFirstEnterScript() {
        return getInfo().getOnFirstUserEnter() != null && !getInfo().getOnFirstUserEnter().equalsIgnoreCase("");
    }

    public void removeChar(Char chr) {
        if (chr.getField() != null) {
            chr.removeLifesFromCurrentField();
        }

        synchronized (this) {
            lifesSentBeforeLoad.remove(chr);
            getChars().remove(chr);
        }
        broadcastPacket(UserPool.userLeaveField(chr), chr);

        chr.getUp();

        if (getChars().size() == 0) {
            // remove all damagedones + controllers if field is now empty
            getLifeToControllers().clear();
            getMobs().forEach(Mob::clearCharInfo);
        } else {
            // change controllers for which the chr was the controller of
            for (Map.Entry<Life, Char> entry : getLifeToControllers().entrySet()) {
                if (entry.getValue() != null && entry.getValue().equals(chr)) {
                    setRandomController(entry.getKey());
                }
            }
        }

        if (JobConstants.isHoYoung(chr.getJob())) {
            for (Mob mob : getMobs()) {
                MobTemporaryStat mts = mob.getTemporaryStat();
                if (mts.hasCurrentMobStat(MobStat.Suction) && mts.getCurrentOptionsByMobStat(MobStat.Suction).xOption == chr.getId()) {
                    mts.removeMobStat(MobStat.Suction);
                }
            }
        }
        var shownAtoms = SecondAtomPool.clientVerifiedIds(chr, new ArrayList<>(chr.getSecondAtoms().keySet()));
        for (int atomId : shownAtoms) {
            broadcastPacket(SecondAtomPool.removeSecondAtom(chr, atomId));
        }
    }

    private void removeFromChannel() {
        var channel = getChannelInstance();
        channel.removeField(this);
    }

    public Map<Life, Char> getLifeToControllers() {
        return lifeToControllers;
    }

    public void putLifeController(Life life, Char chr) {
        if (life == null) {
            return;
        }
        if (chr == null) {
            getLifeToControllers().remove(life);
        } else {
            getLifeToControllers().put(life, chr);
        }
    }

    public Life getLifeByObjectID(int objectId) {
        return getLifes().getOrDefault(objectId, null);
    }

    public <T extends Life> T getLifeByObjectID(Class<T> clazz, int objectId) {
        Life life = getLifeByObjectID(objectId);
        if (life == null) {
            return null;
        }
        return life.castTo(clazz);
    }

    public Life getLifeByTemplateId(int templateId) {
        return getLifes().values().stream().filter(l -> l.getTemplateId() == templateId).findFirst().orElse(null);
    }

    public Life getLifeByTemplateIds(int... templateIds) {
        var set = Util.makeSet(templateIds);
        return getLifes().values().stream().filter(l -> set.contains(l.getTemplateId())).findFirst().orElse(null);
    }

    public void spawnLifesForChar(Char chr) {
        // the Monolith (Frenzy Totem) manager: without it the client won't cast the totem at all
        chr.write(ActorPacket.monolithManager());
        for (Char c : getCharsReadOnly()) {
            if (!c.equals(chr)) {
                c.spawnCharForOther(chr);
            }
        }

        // Life
        ChangeableMobStats.onEnter(this, chr);
        boolean areaShown = false;
        synchronized (this) {
            Set<Life> alreadySent = lifesSentBeforeLoad.remove(chr);
            for (Life life : new HashSet<>(getLifes().values())) {
                if (life instanceof Summon && ((Summon) life).hasChrAsOwner(chr)) {
                    continue; // already sent when it came along (as GMS: one create)
                }
                if (alreadySent != null && alreadySent.contains(life)) {
                    continue;
                }
                determineNewLifeControllerIfAbsent(life, chr);
                life.broadcastSpawnPacket(chr, EnterType.NoAnimation);
                areaShown |= life instanceof AffectedArea;
            }
        }
        if (areaShown) {
            checkCharInAffectedAreas(chr);
        }

        for (SkillAreaActor area : skillAreaActors) {
            area.showTo(chr);
        }

        // Runestone
        if (getRuneStone() != null || RuneStoneFieldModule.hostsRunes(this)) {
            chr.write(FieldPacket.runeStoneRegisterAll(getRuneStone()));
        }
        if (getRuneStone() != null) {

            if (getRuneStone().getCurseLevel() > 0) {
                getRuneStone().showRuneCurseMessageToChr(chr);
            }
        }

        // TownPortals
        if (getTownPortalList() != null && getTownPortalList().size() > 0) {
            for (TownPortal townPortal : getTownPortalList()) {
                townPortal.showTownPortal(this);
            }
        }

        // Show Burning Level
        if (getBurningFieldLevel() > 0) {
            showBurningLevel(chr);
        }

        // Field Clock
        if (getClock() != null) {
            getClock().showClock(chr);
        }
    }

    /**
     * Map.wz info/timeLimit (317 maps: ship and lift rides, mini dungeons, hidden streets, ...): a character may stay
     * that many seconds, then is sent to the map's forcedReturn (or returnMap). The clock is shown unless the map or
     * the instance already shows its own. Called when the character enters this field.
     */
    public void startTimeLimit(Char chr) {
        int limit = getInfo().getTimeLimit();
        long token = System.nanoTime();
        chr.setFieldTimeLimitToken(token); // a timer of a map the character left (or entered before) does nothing
        if (limit <= 0 || chr.getInstance() != null) {
            // instance maps (party quests, bosses, dungeons) run on their own timers and exits
            return;
        }
        int target = getInfo().getForcedReturn();
        if (target <= 0 || target >= GameConstants.NO_MAP_ID || target == getId()) {
            target = getInfo().getReturnMap();
        }
        if (target <= 0 || target >= GameConstants.NO_MAP_ID || target == getId()) {
            return; // nowhere to send them
        }
        var instance = chr.getInstance();
        boolean ownTimer = getClock() != null || (instance != null && instance.getRemainingTime() > 0);
        if (!ownTimer) {
            chr.write(FieldPacket.clock(ClockPacket.secondsClock(limit)));
        }
        int destination = target;
        EventManager.addEvent(() -> {
            if (chr.getFieldTimeLimitToken() != token || chr.getField() != this || !chr.isOnline()) {
                return;
            }
            Field to = chr.getOrCreateFieldByCurrentInstanceType(destination);
            if (to != null) {
                chr.warp(to);
            }
        }, limit, TimeUnit.SECONDS);
    }

    @Override
    public String toString() {
        return "" + getId();
    }

    public void respawn(Mob mob) {
        mob.resetDeath();
        mob.setHp(mob.getMaxHp());
        mob.setMp(mob.getMaxMp());
        mob.setPosition(mob.getHomePosition().deepCopy());
        spawnLife(mob, null);
    }

    /**
     * broadcast {@param outPacket} to all characters in field. However.
     * Filter out characters that have {@param byChr} blacklisted.
     *
     * @param byChr
     * @param outPacket
     */
    public void broadcastPacketByChr(Char byChr, OutPacket outPacket) {
        getCharsReadOnly().stream().filter(c -> c.equals(byChr) || !c.hasChrBlacklisted(byChr.getId())).forEach(c -> c.write(outPacket));
    }

    /** Every character on the map gets the message as a system notice. */
    public void chatMessage(String msg) {
        for (Char chr : getChars()) {
            chr.chatMessage(ChatType.SystemNotice, msg);
        }
    }

    public void broadcastPacket(OutPacket outPacket) {
        getCharsReadOnly().forEach(c -> c.write(outPacket));
    }

    /** A boss line as GMS sends it to the map: a clear, the BLOW_WEATHER line, and a clear when its seconds are up. */
    public synchronized void broadcastBlowWeather(int itemID, String message, int durationSec, boolean flag) {
        if (blowWeatherClear != null) {
            blowWeatherClear.cancel(false);
        }
        broadcastPacket(FieldPacket.removeBlowWeather());
        broadcastPacket(FieldPacket.blowWeather(itemID, message, durationSec, flag));
        blowWeatherClear = EventManager.addEvent(() -> broadcastPacket(FieldPacket.removeBlowWeather()), durationSec * 1000L);
    }

    public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
        var outheader = OutHeader.getOutHeaderByOp(outPacket.getHeader());
        if (CustomConstants.isHiddenBlockedOutPacket(outheader)
                && exceptChr != null
                && exceptChr.isHidden()) {
            // don't send a hidden exceptChr's remote packet
            return;
        }

        // @effects: players who hide other players' effects don't get another player's attacks/skill effects
        boolean otherPlayerEffect = exceptChr != null && CustomConstants.isOtherPlayerEffectPacket(outheader);
        getCharsReadOnly().stream()
                .filter(chr -> !chr.equals(exceptChr) && !(otherPlayerEffect && chr.isHidingOtherEffects()))
                .forEach(chr -> chr.write(outPacket));
    }

    /**
     * Sends a packet that shows an effect of the given player (e.g. its force atoms) to everyone in the map, except
     * to the other players who hide other players' effects (@effects). The owner always gets it.
     */
    public void broadcastPlayerEffect(OutPacket outPacket, Char owner) {
        getCharsReadOnly().stream()
                .filter(chr -> chr.equals(owner) || owner == null || !chr.isHidingOtherEffects())
                .forEach(chr -> chr.write(outPacket));
    }

    private void broadcastPacket(OutPacket outPacket, Predicate<? super Char> predicate) {
        getChars().stream().filter(predicate).forEach(chr -> chr.write(outPacket));
    }

    public void spawnAffectedArea(AffectedArea aa) {
        SkillInfo si = SkillData.getSkillInfoById(aa.getSkillID());
        int duration = aa.getDuration();
        if (si != null && duration == 0) {
            duration = si.getValue(time, aa.getSlv()) * 1000;
        }
        spawnAffectedArea(aa, duration);
    }

    /** Spawns the area and removes it after lifeMs, which may differ from the duration the client is told. */
    public void spawnAffectedArea(AffectedArea aa, int lifeMs) {
        addLife(aa);
        if (lifeMs > 0) {
            aa.setExpireAtMs(System.currentTimeMillis() + lifeMs);
            ScheduledFuture sf = EventManager.addEvent(() -> removeLife(aa.getObjectId(), true), lifeMs);
            addLifeSchedule(aa, sf);
        }
        broadcastPacket(FieldPacket.affectedAreaCreated(aa));
        getChars().forEach(chr -> aa.getField().checkCharInAffectedAreas(chr));
        getMobs().forEach(mob -> aa.getField().checkMobInAffectedAreas(mob));

        if (aa.getDuration() == 0 && aa.isMobOwnedAA()) {
            // duration 0 = delete on cast
            removeLife(aa);
        }
    }

    public void spawnAffectedAreaAndRemoveOld(AffectedArea aa) {
        AffectedArea oldAA = (AffectedArea) getLifes().values().stream()
                .filter(l -> l instanceof AffectedArea &&
                        ((AffectedArea) l).getCharID() == aa.getCharID() &&
                        ((AffectedArea) l).getSkillID() == aa.getSkillID())
                .findFirst().orElse(null);
        if (oldAA != null) {
            removeLife(oldAA.getObjectId(), true);
        }
        spawnAffectedArea(aa);
    }

    public void removeAffectedAreas(int skillId, int charId) {
        getAffectedAreas().stream()
                .filter(l -> l != null &&
                        l.getCharID() == charId &&
                        l.getSkillID() == skillId)
                .forEach(aa -> removeLife(aa.getObjectId(), false));
    }

    public Set<Mob> getMobs() {
        return (Set<Mob>) (Set<?>)lifeTypeMap.getOrDefault(Mob.class, Util.EMPTY_SET);
    }

    public Set<Summon> getSummons() {
        return (Set<Summon>) (Set<?>) lifeTypeMap.getOrDefault(Summon.class, Util.EMPTY_SET);
    }

    public Set<Drop> getDrops() {
        return (Set<Drop>) (Set<?>) lifeTypeMap.getOrDefault(Drop.class, Util.EMPTY_SET);
    }

    public Set<MobGen> getMobGens() {
        return (Set<MobGen>) (Set<?>) lifeTypeMap.getOrDefault(MobGen.class, Util.EMPTY_SET);
    }

    public Set<AffectedArea> getAffectedAreas() {
        return (Set<AffectedArea>) (Set<?>) lifeTypeMap.getOrDefault(AffectedArea.class, Util.EMPTY_SET);
    }

    public Set<Reactor> getReactors() {
        return (Set<Reactor>) (Set<?>) lifeTypeMap.getOrDefault(Reactor.class, Util.EMPTY_SET);
    }

    public Set<Npc> getNpcs() {
        return (Set<Npc>) (Set<?>) lifeTypeMap.getOrDefault(Npc.class, Util.EMPTY_SET);
    }

    public Set<FieldAttackObj> getFieldAttackObjects() {
        return (Set<FieldAttackObj>) (Set<?>) lifeTypeMap.getOrDefault(FieldAttackObj.class, Util.EMPTY_SET);
    }

    public Set<OpenGate> getOpenGates() {
        return (Set<OpenGate>) (Set<?>) lifeTypeMap.getOrDefault(OpenGate.class, Util.EMPTY_SET);
    }

    public Set<Wreckage> getWreckages() {
        return (Set<Wreckage>) (Set<?>) lifeTypeMap.getOrDefault(Wreckage.class, Util.EMPTY_SET);
    }

    public Set<AppearingFoothold> getAppearingFootholds() {
        return (Set<AppearingFoothold>) (Set<?>) lifeTypeMap.getOrDefault(AppearingFoothold.class, Util.EMPTY_SET);
    }

    public Set<Familiar> getFamiliars() {
        return (Set<Familiar>) (Set<?>) lifeTypeMap.getOrDefault(Familiar.class, Util.EMPTY_SET);
    }

    public Set<ImmovableObj> getImmovableObjs() {
        return (Set<ImmovableObj>) (Set<?>) lifeTypeMap.getOrDefault(ImmovableObj.class, Util.EMPTY_SET);
    }

    public List<Wreckage> getWreckageByChrId(int chrId) {
        return getWreckages().stream().filter(w -> w.getOwnerId() == chrId).collect(Collectors.toList());
    }

    public Set<Familiar> getFamiliarsByChrId(int chrId) {
        return getFamiliars().stream().filter(f -> f.getChr().getId() == chrId).collect(Collectors.toSet());
    }

    public void setObjectIDCounter(int idCounter) {
        objectIDCounter = idCounter;
    }

    public synchronized int getNewObjectID() {
        return objectIDCounter++;
    }

    public List<Life> getLifesInRect(Rect rect) {
        List<Life> lifes = new ArrayList<>();
        for (Life life : new HashSet<>(getLifes().values())) {
            Position position = life.getPosition();
            int x = position.getX();
            int y = position.getY();
            if (x >= rect.getLeft() && y >= rect.getTop()
                    && x <= rect.getRight() && y <= rect.getBottom()) {
                lifes.add(life);
            }
        }
        return lifes;
    }

    public Npc getNpcByTemplateIdAndInRect(int templateId, Rect rect) {
        return getNpcs().stream()
                .filter(npc -> npc.getTemplateId() == templateId && rect.hasPositionInside(npc.getPosition()))
                .findFirst()
                .orElse(null);
    }

    public List<Char> getCharsInRect(Rect rect) {
        List<Char> chars = new ArrayList<>();
        for (Char chr : getCharsReadOnly()) {
            Position position = chr.getPosition();
            int x = position.getX();
            int y = position.getY();
            if (x >= rect.getLeft() && y >= rect.getTop()
                    && x <= rect.getRight() && y <= rect.getBottom()) {
                chars.add(chr);
            }
        }
        return chars;
    }

    public List<PartyMember> getPartyMembersInRect(Char chr, Rect rect) {
        Party party = chr.getParty();
        List<PartyMember> partyMembers = new ArrayList<>();
        for (PartyMember partyMember : party.getOnlineMembers()) {
            Position position = partyMember.getChr().getPosition();
            int x = position.getX();
            int y = position.getY();
            if (x >= rect.getLeft() && y >= rect.getTop()
                    && x <= rect.getRight() && y <= rect.getBottom()) {
                partyMembers.add(partyMember);
            }
        }
        return partyMembers;
    }

    public List<Mob> getMobsInRect(Rect rect) {
        return getMobsInRect(rect, 0);
    }

    public List<Mob> getMobsInRect(Rect rect, int templateId) {
        List<Mob> mobs = new ArrayList<>();
        for (Mob mob : getMobs()) {
            Position position = mob.getPosition();
            if (position != null) {
                int x = position.getX();
                int y = position.getY();
                if (x >= rect.getLeft() && y >= rect.getTop()
                        && x <= rect.getRight() && y <= rect.getBottom()) {
                    if (templateId == 0 || templateId == mob.getTemplateId()) {
                        mobs.add(mob);
                    }
                }
            }
        }
        return mobs;
    }

    public List<Mob> getBossMobsInRect(Rect rect) {
        List<Mob> mobs = new ArrayList<>();
        for (Mob mob : getMobs()) {
            if (mob.isBoss()) {
                Position position = mob.getPosition();
                int x = position.getX();
                int y = position.getY();
                if (x >= rect.getLeft() && y >= rect.getTop()
                        && x <= rect.getRight() && y <= rect.getBottom()) {
                    mobs.add(mob);
                }
            }
        }
        return mobs;
    }

    public List<Drop> getDropsInRect(Rect rect) {
        List<Drop> drops = new ArrayList<>();
        for (Drop drop : getDrops()) {
            Position position = drop.getPosition();
            int x = position.getX();
            int y = position.getY();
            if (x >= rect.getLeft() && y >= rect.getTop()
                    && x <= rect.getRight() && y <= rect.getBottom()) {
                drops.add(drop);
            }
        }
        return drops;
    }

    public List<Summon> getSummonsInRect(Rect rect) {
        List<Summon> summons = new ArrayList<>();
        for (Summon summon : getSummons()) {
            Position position = summon.getPosition();
            int x = position.getX();
            int y = position.getY();
            if (x >= rect.getLeft() && y >= rect.getTop()
                    && x <= rect.getRight() && y <= rect.getBottom()) {
                summons.add(summon);
            }
        }
        return summons;
    }

    public List<AffectedArea> getAffectAreasInRect(Rect rect) {
        List<AffectedArea> aas = new ArrayList<>();
        for (AffectedArea aa : getAffectedAreas()) {
            Position position = aa.getPosition();
            int x = position.getX();
            int y = position.getY();
            if (x >= rect.getLeft() && y >= rect.getTop()
                    && x <= rect.getRight() && y <= rect.getBottom()) {
                aas.add(aa);
            }
        }
        return aas;
    }

    public List<Reactor> getReactorsInRect(Rect rect) {
        List<Reactor> reactors = new ArrayList<>();
        for (Reactor r : getReactors()) {
            Position position = r.getPosition();
            if (rect.hasPositionInside(position)) {
                reactors.add(r);
            }
        }
        return reactors;
    }

    public List<Wreckage> getWreckageByChrIdInRect(int chrId, Rect rect) {
        List<Wreckage> wreckageList = new ArrayList<>();
        for (Wreckage wreckage : getWreckageByChrId(chrId)) {
            Position position = wreckage.getPosition();
            int x = position.getX();
            int y = position.getY();
            if (x >= rect.getLeft() && y >= rect.getTop()
                    && x <= rect.getRight() && y <= rect.getBottom()) {
                wreckageList.add(wreckage);
            }
        }
        return wreckageList;
    }

    public Summon getSummonByChrAndSkillId(Char chr, int skillId) {
        return getSummons().stream().filter(s -> s.getSkillID() == skillId && s.getChr() == chr).findFirst().orElse(null);
    }

    public Summon getSummonByChrAndSkillIdInRect(Char chr, int skillId, Rect rect) {
        return getSummonsInRect(rect).stream().filter(s -> s.getSkillID() == skillId && s.getChr() == chr).findFirst().orElse(null);
    }

    /**
     * Detonates one of the caster's own mists (Mist Eruption). Ids the client names that aren't the caster's mists of
     * one of the given skills are ignored.
     *
     * @return whether a mist was removed
     */
    public boolean removeAffectedAreaByMistEruption(Char owner, int id, Set<Integer> mistSkills, boolean fromSchedule) {
        Life life;
        synchronized (this) {
            life = getLifeByObjectID(id);
            if (!(life instanceof AffectedArea aa) || owner == null || aa.getCharID() != owner.getId()
                    || !mistSkills.contains(aa.getSkillID())) {
                return false;
            }
            aa.byMistEruption = true;
            removeLife(id);
            removeSchedule(life, fromSchedule);
        }
        life.broadcastLeavePacket();
        return true;
    }

    /** The leave runs after the field's lock is let go: it reaches into characters' buffs, whose lock is taken first. */
    public void removeLife(int id, boolean fromSchedule) {
        Life life;
        synchronized (this) {
            life = getLifeByObjectID(id);
            if (life == null || life instanceof MobGen) {
                return;
            }
            removeLife(id);
            removeSchedule(life, fromSchedule);
        }
        life.broadcastLeavePacket();
    }

    /**
     * Takes a mob out of the map at once: leave type 3, which the client fades out in 30 ms (272.3 0x143fabfc8)
     * instead of over the mob's death animation. No death events.
     */
    public synchronized void removeMobAtOnce(Mob mob) {
        if (mob == null || getLifeByObjectID(mob.getObjectId()) != mob) {
            return;
        }
        removeLife(mob.getObjectId());
        removeSchedule(mob, true);
        broadcastPacket(MobPool.leaveField(mob.getObjectId(), DeathType.INSTA_DEATH));
    }

    public synchronized void removeDrop(int dropID, int pickupUserID, boolean fromSchedule, int petID) {
        Life life = getLifeByObjectID(dropID);
        if (life instanceof Drop) {
            if (((Drop) life).isSilent()) {
                // never shown (auto-looted straight away): no pick-up animation either
            } else if (petID >= 0) {
                broadcastPacket(DropPool.dropLeaveField(DropLeaveType.PetPickup, pickupUserID, life.getObjectId(),
                        (short) 0, petID, 0));
            } else if (pickupUserID != 0) {
                Char picker = getCharByID(pickupUserID);
                Position pickupPosition = picker != null ? picker.getPosition() : life.getPosition();
                broadcastPacket(DropPool.dropLeaveField(dropID, pickupUserID, pickupPosition));
            } else {
                broadcastPacket(DropPool.dropLeaveField(DropLeaveType.Fade, pickupUserID, life.getObjectId(),
                        (short) 0, 0, 0));
            }
            // not removeLife(id, fromSchedule): that broadcasts the drop's Fade leave as well, so every pickup and
            // every expired drop reached the clients twice
            removeLife(dropID);
            removeSchedule(life, fromSchedule);
            ((Drop) life).cancelOwnerResetTimer();
        }
    }

    public Map<Life, ScheduledFuture> getLifeSchedules() {
        return lifeSchedules;
    }

    public void addLifeSchedule(Life life, ScheduledFuture scheduledFuture) {
        getLifeSchedules().put(life, scheduledFuture);
    }

    public void removeSchedule(Life life, boolean fromSchedule) {
        if (!getLifeSchedules().containsKey(life)) {
            return;
        }
        if (!fromSchedule && getLifeSchedules().containsKey(life)) {
            getLifeSchedules().get(life).cancel(false);
        }
        getLifeSchedules().remove(life);
    }

    public void checkCharsInMobZone() {
        for (Mob mob : getMobs()) {
            checkCharsInMobZone(mob);
        }
    }

    public void checkCharsInMobZone(Mob mob) {
        checkCharsInMobZone(mob, mob.getPosition());
    }

    public void checkCharsInMobZone(Mob mob, Position mobPos) {
        var mobInfo = MobData.getMobInfoById(mob.getTemplateId());
        if (mobInfo == null || mobInfo.getMobZones().size() <= 0) {
            return;
        }

        var mobZoneId = mob.getCurZoneDataType();

        if (mobZoneId == 0) {
            return;
        }

        var mobZone = mobPos.getRectAround(mobInfo.getMobZones().get(mobZoneId));

        for (Char chr : getChars()) {
            checkCharInMobZone(chr, mobZone, mob.getObjectId());
        }
    }

    private void checkCharInMobZone(Char chr, Rect mobZone, int mobObjId) {
        var tsm = chr.getTemporaryStatManager();
        var pos = chr.getPosition();

        // Chr is inside MobZone
        if (mobZone.hasPositionInside(pos)) {
            if (!tsm.hasStat(CharacterTemporaryStat.MobZoneState)) {
                tsm.putCharacterStatValue(CharacterTemporaryStat.MobZoneState, new Option(1, 0, 0));
                tsm.addMobZoneState(mobObjId);
                tsm.sendSetStatPacket();
            }

        // Chr is outside MobZone
        } else if (tsm.hasStat(CharacterTemporaryStat.MobZoneState)) {
            tsm.removeMobZoneState(mobObjId);
            tsm.removeStat(CharacterTemporaryStat.MobZoneState);
            tsm.sendResetStatPacket();
        }
    }

    public void checkMobInAffectedAreas(Mob mob) {
        for (AffectedArea aa : getAffectedAreas()) {
            if (aa.getRect().hasPositionInside(mob.getPosition())) {
                aa.handleMobInside(mob);
            }
        }
    }

    public void checkCharInAffectedAreas(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        for (AffectedArea aa : getAffectedAreas()) {
            boolean isInsideAA = aa.getRect().hasPositionInside(chr.getPosition());

            if (isInsideAA && ((aa.isMobOwnedAA() || (!aa.isMobOwnedAA() && aa.getOwner().isInAPartyWith(chr))))) {
                aa.handleCharInside(chr);
            } else if (!aa.isMobOwnedAA() && tsm.hasAffectedArea(aa) && (!isInsideAA || !aa.getOwner().isInAPartyWith(chr))) {
                tsm.removeAffectedArea(aa);
            }
        }
    }

    public void checkAllCharsInAffectedArea(AffectedArea aa) {
        for (var chr : getCharsReadOnly()) {
            var tsm = chr.getTemporaryStatManager();
            boolean isInsideAA = aa.getRect().hasPositionInside(chr.getPosition());

            if (isInsideAA && ((aa.isMobOwnedAA() || (!aa.isMobOwnedAA() && aa.getOwner().isInAPartyWith(chr))))) {
                aa.handleCharInside(chr);
            } else if (!aa.isMobOwnedAA() && tsm.hasAffectedArea(aa) && (!isInsideAA || !aa.getOwner().isInAPartyWith(chr))) {
                tsm.removeAffectedArea(aa);
            }
        }
    }

    public void drop(Drop drop, Position posFrom, Position posTo) {
        drop(drop, posFrom, posTo, false);
    }

    /**
     * Drops an item to this map, given a {@link Drop}, a starting Position and an ending Position.
     * Immediately broadcasts the drop packet.
     *
     * @param drop              The Drop to drop.
     * @param posFrom           The Position that the drop starts off from.
     * @param posTo             The Position where the drop lands.
     * @param ignoreTradability if the drop should ignore tradability (i.e., untradable items won't disappear)
     */
    public void drop(Drop drop, Position posFrom, Position posTo, boolean ignoreTradability) {
        boolean isTradable = true;
        Item item = drop.getItem();

        if (item != null) {
            ItemInfo itemInfo = ItemData.getItemInfoByID(item.getItemId());
            // must be tradable, and if not an equip, not a quest item
            isTradable = ignoreTradability ||
                    (item.isTradable() && (ItemConstants.isEquip(item.getItemId()) || itemInfo != null
                            && !itemInfo.isQuest()));
            item.setBagItemIndex(-1);
        }

        drop.setPosition(posTo);
        if (isTradable) {
            // times first: the field timer can see the drop as soon as it's added
            drop.setExpireTime(FileTime.fromDate(LocalDateTime.now().plusSeconds(GameConstants.DROP_REMOVE_OWNERSHIP_TIME)));
            drop.setRemoveTime(FileTime.fromDate(LocalDateTime.now().plusSeconds(GameConstants.DROP_REMAIN_ON_GROUND_TIME)));
            addLife(drop);
        } else {
            drop.setObjectId(getNewObjectID()); // just so the client sees the drop
        }

        if (!isTradable) {
            broadcastPacket(DropPool.dropEnterField(drop, posFrom, 0, DropEnterType.FadeAway));
        } else if (drop.getItem() != null && ItemConstants.isCollisionLootItem(drop.getItem().getItemId())) {
            // GMS sends an orb twice: floating in, then as it lies
            for (DropEnterType enterType : new DropEnterType[]{DropEnterType.Floating, DropEnterType.Default}) {
                if (drop.isInstanced()) {
                    var chrForInstance = getCharByID(drop.getOwnerID());
                    if (chrForInstance != null) {
                        chrForInstance.write(DropPool.dropEnterFieldCollisionPickUp(drop, enterType, posFrom, 0));
                    }
                } else {
                    broadcastPacket(DropPool.dropEnterFieldCollisionPickUp(drop, enterType, posFrom, 0));
                }
            }
        } else {
            if (drop.isInstanced()) {
                var chrForInstance = getCharByID(drop.getOwnerID());
                if (chrForInstance != null && drop.canBePickedUpBy(chrForInstance)) {
                    chrForInstance.write(DropPool.dropEnterField(drop, posFrom, posTo, 0, true));
                }
            } else {
                for (Char chr : getCharsReadOnly()) {
                    if (!chr.getClient().getWorld().getWorldType().isDropRestricted() || drop.canBePickedUpBy(chr)) {
                        // to this player only
                        chr.write(DropPool.dropEnterField(drop, posFrom, posTo, 0, drop.canBePickedUpBy(chr)));
                    }
                }
            }
        }

    }

    /**
     * Drops a {@link Drop} according to a given {@link DropInfo DropInfo}'s specification.
     *
     * @param dropInfo The
     * @param posFrom  The Position that hte drop starts off from.
     * @param posTo    The Position where the drop lands.
     * @param ownerId  The owner's character ID. Will not be able to be picked up by Chars that are not the owner.
     */
    public void drop(DropInfo dropInfo, Position posFrom, Position posTo, int ownerId, boolean explosive, Mob mob) {
        drop(dropInfo, posFrom, posTo, ownerId, explosive, mob, false, ServerFeatures.forField(this));
    }

    /**
     * @param silent   add the drop without showing it to the clients (it is auto-looted right away); show the ones
     *                 that are left afterwards with {@link #showDrop}
     * @param settings the game settings of this map's world, read once for the whole kill: a dropped equip's stats
     *                 are rolled with them
     */
    public void drop(DropInfo dropInfo, Position posFrom, Position posTo, int ownerId, boolean explosive, Mob mob,
                     boolean silent, FeatureValues settings) {
        drop(dropInfo, posFrom, posTo, ownerId, explosive, mob, silent, settings, false);
    }

    /** @param personal only the owner can ever pick the drop up, not the owner's party */
    public void drop(DropInfo dropInfo, Position posFrom, Position posTo, int ownerId, boolean explosive, Mob mob,
                     boolean silent, FeatureValues settings, boolean personal) {
        int itemID = dropInfo.getItemID();
        Item item;
        Drop drop = new Drop(-1);
        drop.setPosition(posTo);
        drop.setOwnerID(ownerId);
        drop.setExplosiveDrop(explosive);
        drop.setInstanced(personal);
        if (mob != null) {
            drop.setBarredIds(mob.getRewardBarredIds());
        }
        Set<Integer> quests = new HashSet<>();
        if (itemID != 0) {
            item = ItemData.getItemDeepCopy(itemID, true, settings);
            if (item != null) {
                item.setQuantity(dropInfo.getQuantity());
                if (ItemConstants.isIntensePowerCrystal(item.getItemId())) {
                    item.setDateExpire(FileTime.fromDate(FileTime.currentTime().toLocalDateTime().plusDays(7)));
                    long[] crystal = BossLootConstants.crystalFor(mob.getTemplateId(), getId());
                    item.setPowerCrystalInfo(new PowerCrystal((int) crystal[0], mob.getPowerCrystalShare(), crystal[2] / mob.getPowerCrystalShare(), FileTime.currentTime()));
                }

                drop.setItem(item);
                drop.setRewardEffect(RareDropEffect.shows(itemID));
                ItemInfo ii = ItemData.getItemInfoByID(itemID);
                if (ii != null && ii.isQuest()) {
                    quests = ii.getQuestIDs();
                }
            } else {
                log.error("Was not able to find the item to drop! id = " + itemID);
                return;
            }
        } else {
            drop.setMoney(dropInfo.getMoney());
        }
        // times first: the field timer can see the drop as soon as it's added
        drop.setExpireTime(FileTime.fromDate(LocalDateTime.now().plusSeconds(GameConstants.DROP_REMOVE_OWNERSHIP_TIME)));
        drop.setRemoveTime(FileTime.fromDate(LocalDateTime.now().plusSeconds(GameConstants.DROP_REMAIN_ON_GROUND_TIME)));
        drop.setSilent(silent);
        addLife(drop);
        if (!silent) {
            for (Char chr : getCharsReadOnly()) {
                if (drop.isShownTo(chr) && chr.wantsQuestDrop(itemID, quests)) {
                    chr.write(DropPool.dropEnterField(drop, posFrom, posTo, ownerId, drop.canBePickedUpBy(chr)));
                }
            }
        }
        // also for a silent drop: auto-loot takes it before it is ever shown, but the kill still dropped it
        if (mob != null && drop.hasRewardEffect() && mob.claimRewardEffect()) {
            broadcastPacket(FieldPacket.mobRewardEffect(mob.getTemplateId(), mob.getPosition()));
        }
        Events.onItemDroppedByMob(this, dropInfo.getQuantity(), drop.getPosition(), drop);
    }

    /**
     * Shows a silent drop (see {@link #drop(DropInfo, Position, Position, int, boolean, Mob, boolean, FeatureValues)})
     * that is still on the ground, e.g. because nobody had room for it, falling from posFrom like a normal drop.
     */
    public synchronized void showDrop(Drop drop, Position posFrom) {
        if (!drop.isSilent() || getLifeByObjectID(drop.getObjectId()) != drop) {
            return;
        }
        drop.setSilent(false);
        int itemID = drop.getItem() != null ? drop.getItem().getItemId() : 0;
        Set<Integer> quests = new HashSet<>();
        if (itemID != 0) {
            ItemInfo ii = ItemData.getItemInfoByID(itemID);
            if (ii != null && ii.isQuest()) {
                quests = ii.getQuestIDs();
            }
        }
        for (Char chr : getCharsReadOnly()) {
            if (drop.isShownTo(chr) && chr.wantsQuestDrop(itemID, quests)) {
                chr.write(DropPool.dropEnterField(drop, posFrom, drop.getPosition(), drop.getOwnerID(),
                        drop.canBePickedUpBy(chr)));
            }
        }
    }

    /** The id of the foothold below a position, or 0 when there's none (e.g. a skill used in mid-air). */
    public int findFootHoldIdBelow(Position pos) {
        Foothold fh = findFootHoldBelow(pos);
        return fh == null ? 0 : fh.getId();
    }

    public Foothold findFootHoldBelow(Position position) {
        return getInfo().findFootHoldBelow(position);
    }

    public Foothold findFootHoldBelow(Position position, int maxDistance) {
        return getInfo().findFootHoldBelow(position, maxDistance);
    }

    /**
     * Where something standing on the foothold {@code footholdId} ends up when sent towards x on the floor: it goes on
     * through footholds of the same slope only, and where the next one turns, ends or is a wall it stops 5 px inside
     * the last one. {x, the floor's exact height there}, or null when the foothold is unknown or a wall.
     */
    public double[] spotAlong(int footholdId, int x) {
        Foothold f = getInfo().getFootholdById(footholdId);
        if (f == null || f.isWall()) {
            return null;
        }
        for (int step = 0; step < 256; step++) {
            int left = Math.min(f.getX1(), f.getX2());
            int right = Math.max(f.getX1(), f.getX2());
            if (x >= left && x <= right) {
                return new double[]{x, heightAt(f, x)};
            }
            boolean towardsRight = x > right;
            int link = towardsRight == (f.getX2() > f.getX1()) ? f.getNext() : f.getPrev();
            Foothold next = link == 0 ? null : getInfo().getFootholdById(link);
            if (next == null || next.isWall() || !sameSlope(f, next)) {
                int stop = towardsRight ? right - 5 : left + 5;
                return new double[]{stop, heightAt(f, stop)};
            }
            f = next;
        }
        return null;
    }

    private static boolean sameSlope(Foothold a, Foothold b) {
        return (long) (a.getY2() - a.getY1()) * (b.getX2() - b.getX1())
                == (long) (b.getY2() - b.getY1()) * (a.getX2() - a.getX1());
    }

    private static double heightAt(Foothold f, int x) {
        return f.getY1() + (double) (f.getY2() - f.getY1()) * (x - f.getX1()) / (f.getX2() - f.getX1());
    }

    /**
     * Drops a Set of {@link DropInfo}s from a base Position.
     *
     * @param dropInfos The Set of DropInfos.
     * @param position  The Position the initial Drop comes from.
     * @param ownerID   The owner's character ID.
     */
    public void drop(Set<DropInfo> dropInfos, Position position, int ownerID) {
        drop(dropInfos, footholdBelowForDrop(position), position, ownerID, 0, 100, false, null);
    }

    /**
     * The floor a drop lands on. A spot a little under its platform (a mob dying just below the line, a reactor anchored
     * under its floor) has nothing below it: the drop then looks up to 300 px higher instead of vanishing.
     */
    private Foothold footholdBelowForDrop(Position position) {
        for (int lift = 0; lift <= 300; lift += 50) {
            var fh = findFootHoldBelow(lift == 0 ? position : new Position(position.getX(), position.getY() - lift));
            if (fh != null) {
                return fh;
            }
        }
        return null;
    }

    public void drop(Drop drop, Position position) {
        drop(drop, position, false);
    }

    /**
     * Drops a {@link Drop} at a given Position. Calculates the Position that the Drop should land at.
     *
     * @param drop        The Drop that should be dropped.
     * @param position    The Position it is dropped from.
     * @param fromReactor if it quest item the item will disapear
     */
    public void drop(Drop drop, Position position, boolean fromReactor) {
        int x = position.getX();
        var fh = footholdBelowForDrop(position);

        if (fh == null) {
            log.warn(String.format("Could not find foothold below %s. FieldID = %d", position.toString(), getId()));
            return;
        }

        Position posTo = new Position(x, fh.getYFromX(x));
        drop(drop, position, posTo, fromReactor);
    }

    /**
     * Drops a Set of {@link DropInfo}s, locked to a specific {@link Foothold}.
     * Not all drops are guaranteed to be dropped, as this method calculates whether or not a Drop should drop, according
     * to the DropInfo's prop chance.
     *
     * @param dropInfos The Set of DropInfos that should be dropped.
     * @param fh        The Foothold this Set of DropInfos is bound to.
     * @param position  The Position the Drops originate from.
     * @param ownerId   The id of the owner of all drops.
     * @param mesoRate  The added meso rate of the character.
     * @param dropRate  The added drop rate of the character.
     */
    public void drop(Set<DropInfo> dropInfos, Foothold fh, Position position, int ownerId, double mesoRate, int dropRate,
                     boolean explosive, Mob mob) {
        drop(dropInfos, fh, position, ownerId, mesoRate, dropRate, explosive, mob, false, ServerFeatures.forField(this));
    }

    /**
     * @param silent   see {@link #drop(DropInfo, Position, Position, int, boolean, Mob, boolean, FeatureValues)}
     * @param settings the game settings of this map's world, read once for the whole kill
     */
    public void drop(Set<DropInfo> dropInfos, Foothold fh, Position position, int ownerId, double mesoRate, int dropRate,
                     boolean explosive, Mob mob, boolean silent, FeatureValues settings) {

        //
        // Grab Initial Position from where to 'bloom' out
        //
        var x = position.getX();
        var y = position.getY();
        var minX = getInfo().getVrLeft() + GameConstants.DROP_DIFF_FROM_FIELD_BORDER;
        var maxX = getInfo().getVrRight() - GameConstants.DROP_DIFF_FROM_FIELD_BORDER;

        int diff = 0;
        boolean heroicMesos = mob != null ? heroicBossWorld(mob) != null
                : getChannelWorld() != null && getChannelWorld().isReboot();
        //
        // For each dropInfo, calculate the position where it would land
        //
        for (var dropInfo : dropInfos) {
            //
            // if the drop will drop, given the drop chances
            //
            if (dropInfo.willDrop(dropRate)) {
                var dropX = x;
                var dropY = y;

                //
                // Calculate the next X position, for fanning out the drops
                //
                dropX = (dropX + diff) > maxX ? maxX - GameConstants.DROP_DIFF_FROM_FIELD_BORDER :
                        (dropX + diff) < minX ? minX + GameConstants.DROP_DIFF_FROM_FIELD_BORDER :
                                dropX + diff;

                //
                // Grab the foothold below the position
                //
                var dropFh = findFootHoldBelow(new Position(dropX, dropY));

                //
                // If foothold exists under or above that position.
                //
                if (dropFh != null) {
                    // Grab the Y position based on the foothold below or above
                    dropY = dropFh.getYFromX(dropX);
                } else {
                    // Grab the original position to ensure that no drop is lost
                    dropX = x;
                    dropY = y;
                }

                // Copy the drop info for money, as we chance the amount that's in there.
                // Not copying -> original dropinfo will keep increasing in mesos
                DropInfo moneyDrop = null;
                if (dropInfo.isMoney()) {
                    if (mob != null) {
                        moneyDrop = mob.generateMesoDrop();
                    } else {
                        moneyDrop = dropInfo.deepCopy();
                    }
                    moneyDrop.setMoney(heroicMesos
                            ? HeroicEconomy.dropMesoAmount(dropInfo.getMoney(), mesoRate)
                            : DropInfo.mesosAtRate(dropInfo.getMoney(), (int) mesoRate));
                }

                drop(moneyDrop != null ? moneyDrop : dropInfo, position, new Position(dropX, dropY), ownerId, explosive, mob,
                        silent, settings);
                diff = diff < 0 ? Math.abs(diff - GameConstants.DROP_DIFF) : -(diff + GameConstants.DROP_DIFF);
                dropInfo.generateNextDrop();
            }
        }
    }

    public List<Portal> getClosestPortal(Rect rect) {
        List<Portal> portals = new ArrayList<>();
        for (Portal portals2 : getInfo().getPortals()) {
            int x = portals2.getX();
            int y = portals2.getY();
            if (x >= rect.getLeft() && y >= rect.getTop()
                    && x <= rect.getRight() && y <= rect.getBottom()) {
                portals.add(portals2);
            }
        }
        return portals;
    }

    public Char getCharByName(String name) {
        return getChars().stream().filter(chr -> chr.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public void execUserEnterScript(Char chr) {
        chr.clearCurrentDirectionNode();
        if (getInfo().getOnUserEnter() == null) {
            return;
        }
        String script = null;
        if (CustomFieldScripts.getByVal(getId()) != null) {
            script = CustomFieldScripts.getByVal(getId()).toString();
        } else if (!getInfo().getOnUserEnter().equalsIgnoreCase("")) {
            script = getInfo().getOnUserEnter();
        }
        if (script != null) {
            chr.getScriptManager().startScript(getId(), script, ScriptType.Field);
        }
    }

    public boolean isUserFirstEnter() {
        return userFirstEnter;
    }

    public void setUserFirstEnter(boolean userFirstEnter) {
        this.userFirstEnter = userFirstEnter;
    }

    public int getAliveMobCount() {
        // not using getMobs() to only have to iterate `lifes' once
        return getLifes().values().stream()
                .filter(life -> life instanceof Mob && ((Mob) life).isAlive())
                .collect(Collectors.toList())
                .size();
    }

    public int getAliveMobCount(int mobID) {
        // not using getMobs() to only have to iterate `lifes' once
        return getLifes().values().stream()
                .filter(life -> life instanceof Mob && life.getTemplateId() == mobID && ((Mob) life).isAlive())
                .collect(Collectors.toList())
                .size();
    }

    public Mob spawnMobWithAppearType(int id, int x, int y, int appearType, int option) {
        Mob mob = MobData.getMobDeepCopyById(id);
        Position pos = new Position(x, y);
        mob.setPosition(pos.deepCopy());
        mob.setPrevPos(pos.deepCopy());
        mob.setPosition(pos.deepCopy());
        mob.setNotRespawnable(true);
        mob.setAppearType((byte) appearType);
        mob.setOption(option);
        if (mob.getField() == null) {
            mob.setField(this);
        }
        spawnLife(mob, null);
        return mob;
    }

    public Mob spawnMob(int id, Position pos) {
        return spawnMob(id, pos, false, 0);
    }

    public Mob spawnMob(int id, Position pos, boolean respawnable, long hp) {
        return spawnMob(id, pos.getX(), pos.getY(), respawnable, hp);
    }

    public Mob spawnMob(int id, int x, int y, boolean respawnable, long hp) {
        return spawnMob(id, x, y, respawnable, hp, Byte.MIN_VALUE, 0);
    }

    public Mob spawnMob(int id, int x, int y, boolean respawnable, long hp, int appearType) {
        return spawnMob(id, x, y, respawnable, hp, appearType, 0);
    }

    /** A mob that takes the place of a dead one, as GMS sends it (appear -3, the dead mob's object id). */
    public Mob spawnMobRevivedFrom(int id, Mob dead, long hp) {
        return spawnMob(id, dead.getPosition().getX(), dead.getPosition().getY(), false, hp, -3, dead.getObjectId());
    }

    /**
     * As spawnMob, entering with the given appear type (a summon effect id 0+, or -3 revived) when it isn't
     * Byte.MIN_VALUE. Without one, a boss's first entrance in this map uses the GMS effect (BossAppear, spawnLife).
     */
    public Mob spawnMob(int id, int x, int y, boolean respawnable, long hp, int appearType, int option) {
        return spawnMob(id, x, y, respawnable, hp, appearType, option, false);
    }

    /**
     * As spawnMob; walkedByServer: the server walks it with move orders and no client gets its control. GMS enters
     * such a mob in its walking action, facing right.
     */
    public Mob spawnMob(int id, int x, int y, boolean respawnable, long hp, int appearType, int option,
                        boolean walkedByServer) {
        Mob mob = MobData.getMobDeepCopyById(id);
        if (mob == null) {
            return null; // not in this client's mob data (logged by MobData)
        }
        mob.setWalkedByServer(walkedByServer);
        if (walkedByServer) {
            mob.setMoveAction(MobMoveAction.MOVE.facing(false));
        }
        if (appearType != Byte.MIN_VALUE) {
            spawnedTemplates.add(id);
            mob.setAppearType((byte) appearType);
            mob.setOption(option);
        }
        Position pos = new Position(x, y);
        mob.setPosition(pos.deepCopy());
        mob.setPrevPos(pos.deepCopy());
        mob.setPosition(pos.deepCopy());
        mob.setNotRespawnable(!respawnable);
        if (hp > 0) {
            mob.setHp(hp);
            mob.setMaxHp(hp);
        }
        if (mob.getField() == null) {
            mob.setField(this);
        }
        Foothold fh = findFootHoldBelow(pos);
        if (fh == null) {
            // a scripted spawn just under the ground there (Kaiser's wraith inside a hill): onto the floor above it
            fh = nearestGroundAt(x, y);
            if (fh != null) {
                pos.setY(fh.getYFromX(x));
                mob.setPosition(pos.deepCopy());
                mob.setPrevPos(pos.deepCopy());
            }
        }
        mob.setCurFoodhold(fh);
        mob.setHomeFoothold(fh);
        spawnLife(mob, null);
        if (mob.getAppearType() != MobAppearType.REGEN) {
            mob.setAppearType(MobAppearType.NORMAL); // also when nobody was here to see it
        }
        return mob;
    }

    /**
     * The ground at x a little above y (the spot is inside the terrain), or null. A spot high in the air (a flying
     * monster) has nothing above it and stays where it is.
     */
    private Foothold nearestGroundAt(int x, int y) {
        Foothold best = null;
        int bestDy = 151;
        for (Foothold f : getNonWallFootholds()) {
            if (x < Math.min(f.getX1(), f.getX2()) || x > Math.max(f.getX1(), f.getX2())) {
                continue;
            }
            int dy = y - f.getYFromX(x); // the ground above the spot: y grows downwards
            if (dy >= 0 && dy < bestDy) {
                bestDy = dy;
                best = f;
            }
        }
        return best;
    }

    public int getBurningFieldLevel() {
        // A map that can't burn never shows or gives the bonus
        return canBeBurningField() ? burningFieldLevel : 0;
    }

    public void setBurningFieldLevel(int burningFieldLevel) {
        var oldBurningFieldLevel = getBurningFieldLevel();
        this.burningFieldLevel = Math.max(0, Math.min(burningFieldLevel, GameConstants.BURNING_FIELD_MAX_LEVEL));
        if (oldBurningFieldLevel != getBurningFieldLevel()) {
            showBurningLevel(null); // null -> broadcast to Field
        }
    }

    public int getBonusExpByBurningFieldLevel() {
        return getBurningFieldLevel() * GameConstants.BURNING_FIELD_BONUS_EXP_MULTIPLIER_PER_LEVEL; //Burning Field Level * The GameConstant
    }

    public void showBurningLevel(Char toChr) { // null to broadcast to field
        String string = "#fn ExtraBold##fs26#          Burning Field has been destroyed.          ";
        if (getBurningFieldLevel() > 0) {
            string = "#fn ExtraBold##fs26#          Burning Stage " + getBurningFieldLevel() + ": " + getBonusExpByBurningFieldLevel() + "% Bonus EXP!          ";
        }
        Effect effect = Effect.createFieldTextEffect(string, 50, 2000, 4,
                new Position(0, -200), 1, 4, TextEffectType.BurningField, 0, 0);

        if (toChr != null) {
            toChr.write(UserPacket.effect(effect));
        } else {
            broadcastPacket(UserPacket.effect(effect));
        }
    }

    private void increaseBurningLevel() {
        setBurningFieldLevel(getBurningFieldLevel() + 1);
    }

    private void decreaseBurningLevel() {
        setBurningFieldLevel(getBurningFieldLevel() - 1);
    }

    /** Whether a standing spawn totem speeds up respawns here: hunting maps of a channel, not towns. */
    public boolean isSpawnTotemField() {
        return isChannelField() && !getMobGens().isEmpty() && !getInfo().isTown();
    }

    public boolean canBeBurningField() {
        // As official, only hunting maps with monsters of level 100 and up, not towns
        return isChannelField() && getMobGens().size() > 0 && !getInfo().isTown()
                && getInfo().getAverageMobLevel() >= GameConstants.BURNING_FIELD_MIN_MOB_LEVEL;
    }

    public void updateBurningFieldLevel() {
        if (!canBeBurningField()) {
            return;
        }
        if (getChars().size() > 0) {
            burningEmptyTicks = 0;
            decreaseBurningLevel();
        } else if (++burningEmptyTicks >= GameConstants.BURNING_FIELD_RISE_TICKS) {
            burningEmptyTicks = 0;
            increaseBurningLevel();
        }
    }

    public void setNextEliteSpawnTime(long nextEliteSpawnTime) {
        this.nextEliteSpawnTime = nextEliteSpawnTime;
    }

    public long getNextEliteSpawnTime() {
        return nextEliteSpawnTime;
    }

    public boolean canSpawnElite() {
        return isChannelField()
                && getInfo().getAverageMobLevel() > GameConstants.MIN_LEVEL_FOR_RANDOM_FIELD_OCCURRENCES
                && (getEliteState() == null || getEliteState() == EliteState.None)
                && getNextEliteSpawnTime() < System.currentTimeMillis();
    }

    public int getKilledElites() {
        return killedElites;
    }

    public void setKilledElites(int killedElites) {
        this.killedElites = killedElites;
    }

    public void incrementEliteKillCount() {
        setKilledElites(getKilledElites() + 1);
    }

    public void setEliteState(EliteState eliteState) {
        this.eliteState = eliteState;
    }

    public EliteState getEliteState() {
        return eliteState;
    }

    /** Ground to stand on: not walls, and not ceilings (a foothold running right to left is the underside of one). */
    public List<Foothold> getNonWallFootholds() {
        List<Foothold> cached = groundFootholds;
        if (cached == null) {
            var fhs = getInfo().getFootholds().values().stream()
                    .filter(fh -> !fh.isWall() && !fh.cantGo()).collect(Collectors.toList());
            var ground = fhs.stream().filter(fh -> fh.getX1() < fh.getX2()).collect(Collectors.toList());
            groundFootholds = cached = List.copyOf(ground.isEmpty() ? fhs : ground); // a map's footholds never change
        }
        return cached;
    }

    private volatile List<Foothold> groundFootholds;

    public Foothold getRandomWalkableFoothold() {
        var fhs = getNonWallFootholds();
        return Util.getRandomFromCollection(fhs);
    }

    public List<Foothold> getNonWallFootholdsWithinRect(Rect rect) {
        List<Foothold> ret = new ArrayList<>();

        for (var fh : getNonWallFootholds()) {
            var midX = (fh.getX1() + fh.getX2()) / 2; // grab middle of foothold
            var midY = (fh.getY1() + fh.getY2()) / 2; // grab middle of foothold

            var midPos = new Position(midX, midY);

            if (rect.hasPositionInside(midPos)) {
                ret.add(fh);
            }
        }

        return ret;
    }

    public Position getRandomPosOnWalkableFoothold(int edgeDistance, boolean canSpawnOnPortal) {
        boolean found = false;
        Position pos = null;
        int iterations = 0;
        int maxAttempts = 500;
        while (!found && iterations < maxAttempts) {
            iterations++;
            Foothold fh = getRandomWalkableFoothold();
            Position tempPos = fh.getRandomPositionFromEdges(edgeDistance);

            if (canSpawnOnPortal) {
                found = true;
                pos = tempPos;
            } else {
                Rect rect = new Rect(
                        new Position(
                                tempPos.getX() - 75,
                                tempPos.getY() - 75),
                        new Position(
                                tempPos.getX() + 75,
                                tempPos.getY() + 75)
                );
                List<Portal> portals = getClosestPortal(rect);
                if (portals.isEmpty()) {
                    found = true;
                    pos = tempPos;
                }
            }
        }
        return pos;
    }

    public Position getRandomPosOnWalkableFoothold(int edgeDistance, boolean canSpawnOnLife, boolean canSpawnOnPortals) {
        boolean found = false;
        Position pos = null;
        int iterations = 0;
        int maxAttempts = 500;
        while (!found && iterations < maxAttempts) {
            iterations++;
            Foothold fh = getRandomWalkableFoothold();
            Position tempPos = fh.getRandomPositionFromEdges(edgeDistance);
            if (canSpawnOnLife) {
                found = true;
                pos = tempPos;
            } else {
                Rect rect = new Rect(
                        new Position(
                                tempPos.getX() - 75,
                                tempPos.getY() - 75),
                        new Position(
                                tempPos.getX() + 75,
                                tempPos.getY() + 75)
                );
                List<Life> lifes = getLifesInRect(rect);
                boolean hasBlockingLife = false;
                for (Life life : lifes) {
                    if ((life instanceof Reactor)) {
                        hasBlockingLife = true;
                        break;
                    }
                }
                if (!hasBlockingLife) {
                    found = true;
                    pos = tempPos;
                }
                if (!canSpawnOnPortals) {
                    List<Portal> portals = getClosestPortal(rect);
                    if (portals.isEmpty()) {
                        found = true;
                        pos = tempPos;
                    } else {
                        found = false;
                        pos = null;
                    }
                }
            }
        }
        return pos;
    }

    /** The map's own script manager (its field scripts and their timers). */
    public ScriptManagerImpl getScriptManager() {
        if (scriptManager == null) {
            setScriptManager(new ScriptManagerImpl(this));
        }
        return scriptManager;
    }

    public void setScriptManager(ScriptManagerImpl scriptManager) {
        this.scriptManager = scriptManager;
    }

    /**
     * Goes through all MobGens, and spawns a Mob from it if allowed to do so. Only generates when there are Chars
     * on this Field, or if the field is being initialized.
     *
     * @param init if this is the first time that this method is called.
     */
    public void generateMobs(boolean init) {
        synchronized (mobGenLock) {
            generateMobsLocked(init);
        }
    }

    private void generateMobsLocked(boolean init) {
        if (init || getChars().size() > 0) {
            // Buffed channels are a setting with a schedule (weekends), see BuffedChannels
            boolean buffed = isChannelField() && BuffedChannels.isBuffed(getChannelWorld(), getChannel());
            boolean spread = !init && isChannelField() && SPAWN_BATCH > 0;
            List<MobGen> wave = new ArrayList<>();
            int currentMobs = getMobs().size();
            List<MobGen> shuffledMobs = new ArrayList<>(getMobGens());
            // shuffle so the mobs spawn on random positions, instead of a fixed order
            Collections.shuffle(shuffledMobs);
            for (MobGen mg : shuffledMobs) {
                if (isRespawnBlocked(mg.getTemplateId())) {
                    continue;
                }
                if (mg.canSpawnOnField(this)) {
                    if (spread) {
                        mg.setSpawnPending(true);
                        wave.add(mg);
                    } else {
                        mg.spawnMob(buffed);
                    }
                    currentMobs++;
                    if (atMobCapacity(getInfo().getFieldLimit(), currentMobs, getMobCapacity())) {
                        break;
                    }
                }
            }
            spawnSpread(wave, buffed);
        }

        if (hasFieldBoss() &&
                (getLastFieldBossSpawnTime() == 0 || Util.getCurrentTimeLong() - getLastFieldBossSpawnTime() > FieldConstants.FIELD_BOSS_SPAWN_INTERVAL) &&
                !init) {
            var fieldBossInfo = getBossTemplateByFieldId();
            var bossId = (int) fieldBossInfo[0];
            if (getLifeByTemplateId(bossId) == null) {
                var xPos = (int) fieldBossInfo[1];
                var yPos = (int) fieldBossInfo[2];
                var hp = fieldBossInfo[3];
                spawnMob(bossId, xPos, yPos, false, hp);
                setLastFieldBossSpawnTime(Util.getCurrentTimeLong());
            }
        }
    }

    /**
     * Respawns on channel maps go out SPAWN_BATCH at a time, SPAWN_GAP_MS apart (server.properties mob.spawnBatch,
     * mob.spawnGapMs; batch 0 = all at once). A whole wave in one tick made the client stall: each new monster is
     * an enter, a controller grant with its full data and a target packet, and the client handles them on its
     * drawing thread. The monster count and the 5 s refill are unchanged; a wave of 35 now takes about a second.
     */
    static final int SPAWN_BATCH = ServerSettings.getInt("mob.spawnBatch", 0);
    static final int SPAWN_GAP_MS = ServerSettings.getInt("mob.spawnGapMs", 150);

    /** @return the wave in groups of batch (one group when batch is below 1) */
    static <T> List<List<T>> spawnGroups(List<T> wave, int batch) {
        List<List<T>> groups = new ArrayList<>();
        int size = batch < 1 ? Math.max(1, wave.size()) : batch;
        for (int i = 0; i < wave.size(); i += size) {
            groups.add(new ArrayList<>(wave.subList(i, Math.min(wave.size(), i + size))));
        }
        return groups;
    }

    /** @return whether a map with this field limit and mob count is full (never, with NoMobCapacityLimit) */
    static boolean atMobCapacity(long fieldLimit, int mobs, int capacity) {
        return (fieldLimit & FieldOption.NoMobCapacityLimit.getVal()) == 0 && mobs >= capacity;
    }

    /** The first group now, the rest later while players are still here and the map has room. */
    private void spawnSpread(List<MobGen> wave, boolean buffed) {
        List<List<MobGen>> groups = spawnGroups(wave, SPAWN_BATCH);
        for (int i = 0; i < groups.size(); i++) {
            List<MobGen> group = groups.get(i);
            // a later group runs on a timer: it stops when the spawn points were turned off in between too
            Runnable spawn = () -> spawnGroup(group,
                    () -> stopsWave(respawnOff, getChars().isEmpty(),
                            atMobCapacity(getInfo().getFieldLimit(), getMobs().size(), getMobCapacity())),
                    mg -> mg.spawnMob(buffed));
            if (i == 0) {
                spawn.run();
            } else {
                EventManager.addEvent(spawn, (long) i * SPAWN_GAP_MS);
            }
        }
    }

    /**
     * Spawns one queued group until stop says so. Every spawn point of the group stops being pending, spawned or
     * not, so the next respawn tick can pick the ones left over.
     */
    /** Whether a queued wave group stops: the map's spawn points are off, nobody is in it, or it is full. */
    static boolean stopsWave(boolean respawnOff, boolean noChars, boolean full) {
        return respawnOff || noChars || full;
    }

    static void spawnGroup(List<MobGen> group, BooleanSupplier stop, Consumer<MobGen> spawn) {
        try {
            for (MobGen mg : group) {
                if (stop.getAsBoolean()) {
                    return;
                }
                mg.setSpawnPending(false);
                spawn.accept(mg);
            }
        } finally {
            group.forEach(mg -> mg.setSpawnPending(false));
        }
    }

    /** How many monsters this map holds right now (depends on how many players are in it, and its world). */
    public int getMobCapacity() {
        int capacity = getInfo().getMobCapacity(getChars().size(), ServerFeatures.forField(this));
        int percent = getSpawnTotemCapacityPercent();
        return percent > 100 ? capacity * percent / 100 : capacity;
    }

    /** The strongest spawn totem standing here, as the map's monster count in % of the normal; 100 for none. */
    public int getSpawnTotemCapacityPercent() {
        int best = 100;
        if (!isSpawnTotemField()) {
            return best;
        }
        for (Summon summon : getSummons()) {
            if (ItemSkillHandler.isSpawnTotem(summon.getSkillID())) {
                best = Math.max(best, ItemSkillHandler.totemCapacityPercent(summon.getSkillID(), summon.getSlv()));
            }
        }
        return best;
    }

    public boolean isChannelField() {
        return isChannelField;
    }

    public void setChannelField(boolean channelField) {
        this.isChannelField = channelField;
    }

    public List<TownPortal> getTownPortalList() {
        return townPortalList;
    }

    public void setTownPortalList(List<TownPortal> townPortalList) {
        this.townPortalList = townPortalList;
    }

    public void addTownPortal(TownPortal townPortal) {
        getTownPortalList().add(townPortal);
    }

    public void removeTownPortal(TownPortal townPortal) {
        getTownPortalList().remove(townPortal);
    }

    public TownPortal getTownPortalByChrId(int chrId) {
        return getTownPortalList().stream().filter(tp -> tp.getChr().getId() == chrId).findAny().orElse(null);
    }

    public void increaseReactorState(Char chr, int templateId, int stateLength) {
        Life life = getLifeByTemplateId(templateId);
        if (life instanceof Reactor) {
            Reactor reactor = (Reactor) life;
            reactor.increaseState();
            chr.write(ReactorPool.reactorChangeState(reactor, (short) 0, (byte) stateLength));
        }
    }

    public Clock getClock() {
        return clock;
    }

    public void setClock(Clock clock) {
        this.clock = clock;
    }

    public int getChannel() {
        return channel;
    }

    public void setChannel(int channel) {
        this.channel = channel;
    }

    public Channel getChannelInstance() {
        return channelInstance;
    }

    /** @return the world of this map's channel, or null for a map in no channel */
    public World getChannelWorld() {
        Channel channel = getChannelInstance();
        return channel == null ? null : Server.getInstance().getWorldById(channel.getWorldId().getVal());
    }

    public void setChannelInstance(Channel channelInstance) {
        this.channelInstance = channelInstance;
        setChannel(channelInstance.getChannelId());
    }

    public boolean isChangeToChannelOnLeave() {
        return changeToChannelOnLeave;
    }

    public void setChangeToChannelOnLeave(boolean changeToChannelOnLeave) {
        this.changeToChannelOnLeave = changeToChannelOnLeave;
    }

    public Map<String, Object> getProperties() {
        return properties;
    }

    public void removeProperty(String key) {
        getProperties().remove(key);
    }

    public boolean hasProperty(String key) {
        return getProperties().containsKey(key);
    }

    public Object getProperty(String key) {
        return getProperties().get(key);
    }

    public void setProperty(String key, Object value) {
        getProperties().put(key, value);
    }

    // Script-controlled respawn: monsters of these templates (or all, when respawn is off) don't come back from the
    // map's spawn points. Used by scripted stages that swap one wave of monsters for the next.
    private final Set<Integer> noRespawnMobs = ConcurrentHashMap.newKeySet();
    private volatile boolean respawnOff;

    /** Stops the map's spawn points from respawning these monster templates (a list of ids, or one id). */
    public void setNoRespawn(Collection<?> templateIds) {
        for (Object o : templateIds) {
            if (o instanceof Number) {
                noRespawnMobs.add(((Number) o).intValue());
            }
        }
    }

    public void setNoRespawn(int templateId) {
        noRespawnMobs.add(templateId);
    }

    /** Lets this monster template respawn again. */
    public void allowRespawn(int templateId) {
        noRespawnMobs.remove(templateId);
    }

    /** Lets every monster template respawn again (undoes {@link #setNoRespawn}). */
    public void clearRespawn() {
        noRespawnMobs.clear();
    }

    /** Turns the map's spawn points on or off as a whole. */
    public void setRespawn(boolean respawn) {
        respawnOff = !respawn;
    }

    public boolean isRespawnBlocked(int templateId) {
        return respawnOff || noRespawnMobs.contains(templateId);
    }

    /**
     * Drops items one after another from a start point, landing spread over a line of 2 * range around it.
     *
     * @param items   item ids, one drop each
     * @param range   half the width of the line
     * @param delayMs time between two drops
     */
    public void dropItemsAlongLine(int[] items, int range, int startX, int startY, int delayMs) {
        if (items == null || items.length == 0) {
            return;
        }
        Position from = new Position(startX, startY);
        int step = items.length == 1 ? 0 : (2 * range) / (items.length - 1);
        for (int i = 0; i < items.length; i++) {
            int itemId = items[i];
            int x = items.length == 1 ? startX : startX - range + step * i;
            Runnable dropOne = () -> {
                Item item = ItemData.getItemDeepCopy(itemId);
                if (item == null) {
                    return;
                }
                Drop drop = new Drop(-1);
                drop.setItem(item);
                Foothold fh = findFootHoldBelow(new Position(x, startY - 25));
                if (fh == null) {
                    drop(drop, from, true);
                } else {
                    drop(drop, from, new Position(x, fh.getYFromX(x)), true);
                }
            };
            if (delayMs <= 0 || i == 0) {
                dropOne.run();
            } else {
                EventManager.addEvent(dropOne, (long) delayMs * i, TimeUnit.MILLISECONDS);
            }
        }
    }

    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }

    public void spawnLifeForTime(Life life, int timeMillis) {
        spawnLife(life, null);
        ScheduledFuture sf = EventManager.addEvent(() -> removeLife(life.getObjectId(), true), timeMillis, TimeUnit.MILLISECONDS);
        addLifeSchedule(life, sf);
    }

    public void addLifeForTime(Life life, int timeMillis) {
        addLife(life);
        ScheduledFuture sf = EventManager.addEvent(() -> removeLife(life.getObjectId(), true), timeMillis, TimeUnit.MILLISECONDS);
        addLifeSchedule(life, sf);
    }

    public void spawnRandomHarvest() {
        if (GameConstants.CRAFTING_RETIRED) {
            return; // no herbs or veins: crafting is retired
        }
        var count = 0;
        for (var reactor : getReactors()) {
            if (reactor.isHarvestable()) {
                count++;
            }
        }

        if (!isChannelField() || getMobGens().size() == 0 || count >= GameConstants.MAX_HARVESTABLE_REACTORS) {
            return;
        }

        var foothold = getRandomWalkableFoothold();
        if (foothold == null) {
            return;
        }
        var position = foothold.getRandomPosition();

        var isHerb = Util.succeedProp(50); // else a vein
        var possibleReactors = GameConstants.getRandomHarvestReactorsByLevel(getInfo().getAverageMobLevel(), isHerb);

        var randomReactor = Util.getRandomFromCollection(possibleReactors);

        var reactor = ReactorData.getReactorByID(randomReactor);
        reactor.setFh(foothold.getId());
        reactor.setPosition(position);
        spawnLife(reactor, null);
    }

    public void clear() {
        stopTimers();
        setFieldOwnershipManager(null);

        new HashSet<>(getMobs()).forEach(m -> {
            m.clear();
            removeLife(m);
        });
    }

    public void stopTimers() {
        if (scriptManager != null) {
            scriptManager.stopEvents();
        }
    }

    public long getLastFieldBossSpawnTime() {
        return lastFieldBossSpawnTime;
    }

    public void setLastFieldBossSpawnTime(long lastFieldBossSpawnTime) {
        this.lastFieldBossSpawnTime = lastFieldBossSpawnTime;
    }

    public long[] getBossTemplateByFieldId() {
        return FieldConstants.FIELD_BOSSES.getOrDefault(getId(), new long[4]);
    }

    public boolean hasFieldBoss() {
        return FieldConstants.FIELD_BOSSES.containsKey(getId());
    }

    public void onMobDeath(Mob mob) {
        boolean heroicBoss = heroicBossWorld(mob) != null;
        GenesisLiberation.onMobDeath(this, mob); // Genesis Weapon trace quests
        net.swordie.ms.client.character.MonsterParkExtreme.onMobDeath(this, mob);
        startScript(mob.getMobInfo().getDeathScript(), mob);
        var onClearScript = getInfo().getFieldClearScript();
        if (onClearScript != null && getMobs().size() == 0) {
            startScript(onClearScript);
        }
        if (getMobs().isEmpty()) {
            runClearScript();
        }
        if (FieldConstants.isMonsterParkField(getId())) {
            startScript("die_monsterparkmob", mob);
        }

        Events.onMobDeath(this, mob);
        NewRecruitMissions.onBossDeath(this, mob);

        if (!heroicBoss) applyBossCooldown(mob);
    }

    /**
     * Only Mob.die(true) calls this, before rewards, removal or completion callbacks. Expiry is not a clear. Item
     * Burning Plus's boss evidence is taken here in every world, after a Heroic clear was recorded.
     */
    public void recordHeroicBossClear(Mob mob) {
        var world = heroicBossWorld(mob);
        if (world != null) {
            applyBossCooldown(mob);
            RewardPointWallet.recordBossDefeat(mob, world, getInstance());
            AccountArtifactService.recordBossDefeat(mob, world, getInstance());
            if (getInstance() != null && getInstance().getInstanceHelper() instanceof
                    net.swordie.ms.world.field.instance.instancehelper.events.UrsusInstanceHelper ursus) {
                ursus.recordHeroicClearBeforeDeath(mob);
            }
        }
        try {
            ItemBurningMissions.onMobKilled(this, mob);
        } catch (RuntimeException e) {
            // event evidence never holds up the kill: its own record retries and logs it
            log.error("Could not record the Item Burning Plus clear of " + mob.getTemplateId(), e);
        }
    }

    /**
     * scripts/field/clear_&lt;field id&gt;.py runs for every character in the field once its last monster is defeated
     * (story scenes and tutorials that continue after a fight, in maps without portals).
     */
    private void runClearScript() {
        String name = "clear_" + getId();
        if (!new java.io.File(net.swordie.ms.ServerConstants.SCRIPT_DIR + "/field/" + name + ".py").exists()) {
            return;
        }
        for (Char c : new java.util.ArrayList<>(getCharsReadOnly())) {
            try {
                c.getScriptManager().startScript(getId(), name, ScriptType.Field);
            } catch (Exception e) {
                log.error("Could not run " + name + " for " + c.getName(), e);
            }
        }
    }

    public World heroicBossWorld(Mob mob) {
        if (getChannelInstance() != null) {
            var world = Server.getInstance().getWorldById(getChannelInstance().getWorldId().getVal());
            if (world != null) return world.isReboot() ? world : null;
        }
        for (Char chr : mob.getDamageDone().keySet()) {
            if (chr.getWorld() != null && chr.getWorld().isReboot()) return chr.getWorld();
        }
        if (getInstance() != null) {
            for (Char chr : getInstance().getChars()) {
                if (chr.getWorld() != null && chr.getWorld().isReboot()) return chr.getWorld();
            }
        }
        return null;
    }

    private void applyBossCooldown(Mob mob) {
        FeatureValues settings = ServerFeatures.forField(this);
        if (!settings.on(ServerFeatures.Feature.BOSS_COOLDOWNS)) {
            return; // off: no accounts to load or save for it
        }
        var bossCooldown = mob.getMobInfo().getBossCooldown();
        var heroicWorld = heroicBossWorld(mob);
        if (heroicWorld != null && mob.getTemplateId() == BossConstants.BLACK_MAGE_GENESIS_CRUX) {
            bossCooldown = BossCooldown.BlackMage;
        }
        if (bossCooldown == null) {
            return;
        }

        var cdChars = new HashSet<>(mob.getDamageDone().keySet());
        var instances = new HashSet<Instance>();
        if (heroicWorld != null && getInstance() != null) instances.add(getInstance());
        for (var chr : cdChars) {
            if (chr.getInstance() != null) {
                instances.add(chr.getInstance());
            }
        }
        for (var instance : instances) {
            cdChars.addAll(instance.getChars());
        }

        Set<Integer> doneIds = new HashSet<>();

        if (heroicWorld != null) {
            Set<Integer> practiceIds = new HashSet<>();
            for (var instance : instances) {
                for (int id : instance.getCharIds()) {
                    if (instance.wasBossPracticeParticipant(id)) practiceIds.add(id);
                }
            }
            for (Char chr : cdChars) {
                doneIds.add(chr.getId());
                if (chr.isBossPractice() || practiceIds.contains(chr.getId())) continue;
                if (chr.getWorld() != null) CharacterBossClears.recordClear(chr, bossCooldown);
                else CharacterBossClears.recordOfflineClear(chr.getId(), heroicWorld, bossCooldown);
            }
            for (var instance : instances) {
                for (int id : instance.getCharIds()) {
                    if (doneIds.add(id) && !practiceIds.contains(id)) {
                        CharacterBossClears.recordOfflineClear(id, heroicWorld, bossCooldown);
                    }
                }
            }
            return;
        }

        for (var chr : cdChars) {
            var offline = false;
            var account = chr.getAccount();
            if (account == null) {
                // chr is offline
                account = accountDao.getByCharId(chr.getId());
                offline = true;
            }

            account.setBossCooldown(bossCooldown, true, settings);
            if (offline) {
                accountDao.saveBossCooldown(account);
            }

            doneIds.add(chr.getId());
        }

        for (var instance : instances) {
            for (var chrId : instance.getCharIds()) {
                if (!doneIds.contains(chrId)) {
                    // left party before cooldown applied
                    var account = accountDao.getByCharId(chrId);
                    if (account != null) {
                        account.setBossCooldown(bossCooldown, true, settings);
                        accountDao.saveBossCooldown(account);
                    }
                }
            }
        }
    }

    public void update() {
        if (!getChars().isEmpty()) {
            StrangeOrnateChest.refresh(this);
        }
        removeExpiredDrops();
        removeOwnerOfExpiredDrops();
        getMobs().forEach(Mob::update);
    }

    private void removeExpiredDrops() {
        var dropsToRemove = new HashSet<Drop>();
        for (var drop : new HashSet<>(getDrops())) {
            if (drop.getRemoveTime() != null && drop.getRemoveTime().isExpired()) {
                dropsToRemove.add(drop);
            }
        }
        dropsToRemove.forEach(d -> removeDrop(d.getObjectId(), 0, true, 0));
    }

    private void removeOwnerOfExpiredDrops() {
        for (var drop : new HashSet<>(getDrops())) {
            if (!drop.isInstanced() && drop.getExpireTime() != null && drop.getExpireTime().isExpired()) {
                drop.setOwnerID(0);
            }
        }
    }

    public FieldInfo getInfo() {
        return FieldData.getFieldInfoById(getId());
    }

    /** Potion cooldown in seconds: a boss skill's while one is set, else the map's own. */
    public int getConsumeItemCoolTime() {
        int seconds = consumeItemCoolTime;
        return seconds > 0 ? seconds : getInfo().getConsumeItemCoolTime();
    }

    /** Sets the potion cooldown for everyone here (0 gives the map its own back). */
    public void setConsumeItemCoolTime(int seconds) {
        consumeItemCoolTime = Math.max(0, seconds);
        broadcastPacket(FieldPacket.consumeItemCoolTime(consumeItemCoolTime));
    }

    /** Gives the map its own potion cooldown back if a boss skill's is still set. */
    public void endConsumeItemCoolTime() {
        if (consumeItemCoolTime > 0) {
            setConsumeItemCoolTime(0);
        }
    }

    public void addEvent(ScheduledFuture event) {
        getScriptManager().addEvent(event, true);
    }

    public void changeFoothold(String footholdName, boolean show) {
        changeFoothold(footholdName, show, 0, 0);
    }

    public void changeFoothold(String footholdName, boolean show, int x, int y) {
        broadcastPacket(FieldPacket.footholdAppear(footholdName, show, new Position(x, y)));
    }

    public Instance getInstance() {
        return instance;
    }

    public void setInstance(Instance instance) {
        this.instance = instance;
    }

    public FieldEvent getFieldEvent() {
        return fieldEvent;
    }

    public void setFieldEvent(FieldEvent fieldEvent) {
        this.fieldEvent = fieldEvent;
    }

    public long getNextRuneStoneSpawn() {
        return nextRuneStoneSpawn;
    }

    public void setNextRuneStoneSpawn(long nextRuneStoneSpawn) {
        this.nextRuneStoneSpawn = nextRuneStoneSpawn;
    }

    public FieldOwnershipManager getFieldOwnershipManager() {
        return fieldOwnershipManager;
    }

    public void setFieldOwnershipManager(FieldOwnershipManager fieldOwnershipManager) {
        this.fieldOwnershipManager = fieldOwnershipManager;
    }

    public void createObstacleAtom(ObstacleAtomEnum oae, int key, int damage, int velocity, int angle, int amount, int proc) {
        var fieldInfo = getInfo();
        int xLeft = fieldInfo.getVrLeft();
        int yTop = fieldInfo.getVrTop();

        ObstacleInRowInfo obstacleInRowInfo = new ObstacleInRowInfo(4, false, 5000, 0, 0, 0);
        ObstacleRadianInfo obstacleRadianInfo = new ObstacleRadianInfo(4, 0, 0, 0, 0);
        Set<ObstacleAtomInfo> obstacleAtomInfosSet = new HashSet<>();

        for (int i = 0; i < amount; i++) {
            if (Util.succeedProp(proc)) {
                int randomX = new Random().nextInt(fieldInfo.getWidth()) + xLeft;
                Position position = new Position(randomX, yTop);
                Foothold foothold = findFootHoldBelow(position);
                if (foothold != null) {
                    int footholdY = foothold.getYFromX(position.getX());
                    int height = position.getY() - footholdY;
                    height = height < 0 ? -height : height;

                    obstacleAtomInfosSet.add(new ObstacleAtomInfo(oae.getType(), key, position, new Position(), oae.getHitBox(),
                            damage, 0, 0, height, 0, velocity, height, angle));
                }
            }
        }

        broadcastPacket(FieldPacket.createObstacle(ObstacleAtomCreateType.NORMAL, obstacleInRowInfo, obstacleRadianInfo, obstacleAtomInfosSet));
    }
}
