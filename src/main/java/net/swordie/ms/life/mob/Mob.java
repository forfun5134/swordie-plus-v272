package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.union.ChampionRaid;
import net.swordie.ms.client.character.union.ChampionTrials;
import net.swordie.ms.client.character.BlueberryFarm;
import net.swordie.ms.client.character.items.VipBooster;
import net.swordie.ms.client.character.NewPlayerModule;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.events.BurningExpress;
import net.swordie.ms.client.character.hexa.SixthJobQuest;
import net.swordie.ms.client.guild.GuildMission;
import net.swordie.ms.client.guild.GuildPointsModule;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.handlers.social.module.GuildModule;
import net.swordie.ms.client.character.challenger.ChallengerMissions;
import net.swordie.ms.client.character.challenger.DimensionalMissions;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.HyperBlinkMissions;
import net.swordie.ms.client.character.ArcaneRiverSkipModule;
import net.swordie.ms.client.character.familiar.FamiliarPolicy;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.client.character.BossClearRecords;
import net.swordie.ms.client.character.HuntExpRecords;
import net.swordie.ms.client.character.StoryBossRecords;
import net.swordie.ms.client.character.challenger.QuanahBossMissions;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.client.character.BossMileage;
import net.swordie.ms.client.character.SwordieCoinRewards;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.achievement.MapleAchievements;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.client.character.DeathPenaltyModule;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.RateCoupons;
import net.swordie.ms.client.character.info.ExpIncreaseInfo;
import net.swordie.ms.client.character.quest.QuestManagerHandler;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyDamageInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.MobSkillAttackInfo;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.WillFieldPacket;
import net.swordie.ms.connection.packet.BattleRecordMan;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.life.modules.MobModule;
import net.swordie.ms.life.AppearingFoothold;
import net.swordie.ms.life.DeathType;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.drop.AllClassDrops;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.drop.DropTuning;
import net.swordie.ms.life.drop.EquipCatalogDrops;
import net.swordie.ms.life.drop.HomeFurnishingDrops;
import net.swordie.ms.life.drop.KillRates;
import net.swordie.ms.life.drop.MesoDrops;
import net.swordie.ms.life.drop.SpellTraceDrops;
import net.swordie.ms.life.drop.PersonalBossRewards;
import net.swordie.ms.life.mob.skill.*;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.HeroicEconomy;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.GenesisPassPlus;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.modules.EliteFieldModule;
import net.swordie.ms.world.field.modules.RuneStoneFieldModule;
import net.swordie.ms.client.character.ultima.UltimaTraining;
import net.swordie.ms.client.character.ultima.ShadowSupplies;
import net.swordie.ms.client.character.ultima.ShadowBounties;
import net.swordie.ms.client.character.ultima.EtherionRelics;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.swordie.ms.client.character.HardHillaMedals;

public class Mob extends Life {
    private volatile Mob hpLinkMob;
    /**
     * The mob whose id and colors the boss bar shows for this one's HP. A holder shows the form last hit through
     * HpLinkMob: GMS v272 tags each Baldrix form that is hit (8881601, 03, 05-09) with the one HP they
     * share, and the client has bar icons for the forms, not for the holders (UI.wz MobGage: 8881615 yes, its holder
     * 8881614 no, so Mano's). A form fought without its holder shows the holder (Seren's phase 2 forms have no
     * hpTagColor; their Mob.wz HpLinkMob +2 has it and the icon).
     */
    private volatile Mob hpTagFace;
    /**
     * A holder the client has as a mob (Mob.wz HpLinkMob of its forms) also gets its own tag right after its form's:
     * GMS v272 Limbo tags 8881300 and then its spawned holder 8881306 with the same HP on
     * every change. Jupiter's holder 8882000 lists its forms in Mob.wz info/syncHpMob, and the client drew no bar
     * from the form's tag alone.
     */
    private volatile boolean hpTagSelfToo;

    private static final Logger log = LogManager.getLogger();
    private static final long DR_REACTION_TIME = 3000; // 3 seconds
    private static final int TIGER_CHIEF = 9300811, THE_TIGERS_PROPOSAL = 38022;
    private static final int FULL_HP_PERCENT = 100;
    private static final long EXPIRE_TICK_MS = 1000;
    /** GMS v271-v272 closes this window for each character a kill gives EXP, before the EXP message (what it is isn't known). */
    static final int KILL_EXP_CLOSED_UI = 1435;
    private static final int BANBAN_CLIENT_ONLY = 9990033; // in the client's is_banban_boss, not in v271 Mob.wz

    private int afterAttack;
    private int currentAction;
    private int scale;
    private volatile boolean shownToField;
    private volatile boolean walkedByServer;
    private int eliteGrade;
    private int eliteType;
    private String enterTag = "";
    private int targetUserIdFromServer;
    private long hp;
    private int lastHpIndicator = -1;
    private long mp;
    private byte calcDamageIndex = 1, moveAction, appearType;
    private int movementStatChanges;
    private Position prevPos;
    private Foothold curFoodhold;
    private Foothold homeFoothold;
    private ShootingMoveStat shootingMoveStat;
    private ForcedMobStat forcedMobStat;
    private MobTemporaryStat temporaryStat;
    private int powerCrystalShare = 1;
    private Map<Char, Long> damageDone = new java.util.concurrent.ConcurrentHashMap<>(); // read by other threads
    private volatile Char lastDamageDealer;
    /** characters on a Heroic world who dealt too little of this boss's damage to get its rewards */
    private Set<Integer> rewardBarredIds = Collections.emptySet();
    private Set<DropInfo> drops = new HashSet<>();
    private Map<Integer, Long> skillCooldowns = new HashMap<>();
    private long nextPossibleSkillTime = 0;
    private List<MobSkill> eliteSkills = new ArrayList<>();
    private List<MobSkill> skillDelays = new CopyOnWriteArrayList<>();
    private boolean inAttack;
    private List<EscortDest> escortDest = new ArrayList<>();
    private int currentDestIndex = 0;
    private int escortStopDuration = 0;
    private int mobSpawnerId;
    private int attackCooldown;
    private long nextSummonPossible;
    private Map<String, Object> properties = new HashMap<>();
    private boolean broadcastLeaveField;
    private final AtomicBoolean rewardEffectShown = new AtomicBoolean();
    private Set<MobSkill> blockedSkills;
    private Set<Integer> blockedAttacks;
    private Set<Integer> spawnedMobs;
    // summon skills marked summonOnce (skill * 1000 + level) this mob has already cast
    private final Set<Integer> summonedOnce = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final Set<Integer> damageSharers = ConcurrentHashMap.newKeySet();

    // Lotus
    private List<AppearingFoothold> appearingFootholds = new ArrayList<>();
    private List<Rect> purpleAttacks = new ArrayList<>();

    private boolean buffed;
    private long reflectTime;
    private Map<Tuple<Integer, Integer>, List<Rect>> skillDelayRects;
    private boolean split;
    private boolean isBlockEverything;
    private boolean isBlockAttack;
    private int option;
    private int effectItemID;
    private int phase;
    private int curZoneDataType;
    private int refImgMobID;
    private int lifeReleaseOwnerAID;
    private String lifeReleaseOwnerName;
    private String lifeReleaseMobName;
    private int summonEffect;
    private MobSkill forcedSkill;
    private Queue<Integer> hpTriggerBlockPercs;
    private long nextAggressiveRankingUpdate = 0;
    private long nextThreatNotice = 0;
    private MobSkill preparedSkill;
    private MobSkill preparedSkillFromAttack;
    private int mobGroupSpawnProgress = 0;

    /**
     * A mob taken away by Field.removeLife(id, true) (a script's or an instance's, not a kill: die() sends its own):
     * it leaves with its death animation. Life's leave is empty, so such a mob stayed on everyone's screen.
     */
    @Override
    public void broadcastLeavePacket() {
        Field field = getField();
        if (field != null) {
            field.broadcastPacket(MobPool.leaveField(getObjectId(), DeathType.ANIMATION_DEATH));
        }
    }

    public Mob(int templateId) {
        super(templateId);
        forcedMobStat = new ForcedMobStat();
        temporaryStat = new MobTemporaryStat(this);
        scale = 100;
        calcDamageIndex = 1;
        blockedSkills = new HashSet<>();
        blockedAttacks = new HashSet<>();
    }

    public Queue<Integer> getHpTriggerBlockPercs() {
        if (hpTriggerBlockPercs == null) {
            hpTriggerBlockPercs = new LinkedList<>();
        }
        return hpTriggerBlockPercs;
    }

    public void addHpTriggerBlockPerc(int triggerBlockPerc) {
        getHpTriggerBlockPercs().add(triggerBlockPerc);
    }

    public Set<DropInfo> getDrops() {
        return drops;
    }

    public void setDrops(Set<DropInfo> drops) {
        this.drops = drops;
    }

    public ForcedMobStat getForcedMobStat() {
        return forcedMobStat;
    }

    public void setForcedMobStat(ForcedMobStat forcedMobStat) {
        this.forcedMobStat = forcedMobStat;
    }

    public int getAfterAttack() {
        return afterAttack;
    }

    public void setAfterAttack(int afterAttack) {
        this.afterAttack = afterAttack;
    }

    public int getCurrentAction() {
        return currentAction;
    }

    public void setCurrentAction(int currentAction) {
        this.currentAction = currentAction;
    }

    public int getScale() {
        return scale;
    }

    public void setScale(int scale) {
        this.scale = scale;
    }

    public boolean isShownToField() {
        return shownToField;
    }

    public void setShownToField(boolean shownToField) {
        this.shownToField = shownToField;
    }

    public boolean isWalkedByServer() {
        return walkedByServer;
    }

    /** Walked by server move orders: GMS v272 never gives such a mob to a client to control (no MOB_CHANGE_CONTROLLER). */
    public void setWalkedByServer(boolean walkedByServer) {
        this.walkedByServer = walkedByServer;
    }

    public int getEliteGrade() {
        return eliteGrade;
    }

    public void setEliteGrade(int eliteGrade) {
        this.eliteGrade = eliteGrade;
    }

    public int getEliteType() {
        return eliteType;
    }

    public String getEnterTag() {
        return enterTag;
    }

    public void setEnterTag(String enterTag) {
        this.enterTag = enterTag;
    }

    public void setEliteType(int eliteType) {
        this.eliteType = eliteType;
    }

    public int getTargetUserIdFromServer() {
        return targetUserIdFromServer;
    }

    public void setTargetUserIdFromServer(int targetUserIdFromServer) {
        this.targetUserIdFromServer = targetUserIdFromServer;
    }

    public long getHp() {
        return hp;
    }

    /**
     * Returns the current HP of the mob, in percentage in relation to the maximum HP.
     *
     * @return current HP percantage
     */
    public double getHpPerc() {
        return 100 * ((double) getHp() / getMaxHp());
    }

    public synchronized void setHp(long hp) {
        this.hp = hp;
    }

    public byte getCalcDamageIndex() {
        return calcDamageIndex;
    }

    /** A stat set or reset changed what damage the client calculates: one more on the mob's calcDamageStatIndex. */
    public void nextCalcDamageIndex() {
        calcDamageIndex++;
    }

    public void setCalcDamageIndex(byte calcDamageIndex) {
        this.calcDamageIndex = calcDamageIndex;
    }

    /** Stat sets and resets that carried the movement byte since the mob spawned; the byte is this count. */
    public byte getMovementStatChanges() {
        return (byte) movementStatChanges;
    }

    public void addMovementStatChange() {
        movementStatChanges++;
    }

    public byte getMoveAction() {
        return moveAction;
    }

    public void setMoveAction(byte moveAction) {
        this.moveAction = moveAction;
    }

    public byte getAppearType() {
        return appearType;
    }

    public void setAppearType(byte appearType) {
        this.appearType = appearType;
    }

    public Position getPrevPos() {
        return prevPos;
    }

    public void setPrevPos(Position prevPos) {
        this.prevPos = prevPos;
    }

    public Foothold getCurFoodhold() {
        return curFoodhold;
    }

    public void setCurFoodhold(Foothold curFoodhold) {
        this.curFoodhold = curFoodhold;
    }

    /** The client's moves name the foothold the mob stands on (0 in the air); it goes out with the position. */
    @Override
    public void setFh(int fh) {
        super.setFh(fh);
        Field field = getField();
        Foothold standing = fh > 0 && field != null && field.getInfo() != null
                ? field.getInfo().getFootholdById(fh) : null;
        if (standing != null) {
            curFoodhold = standing;
        }
    }

    public ShootingMoveStat getShootingMoveStat() {
        return shootingMoveStat;
    }

    public void setShootingMoveStat(ShootingMoveStat shootingMoveStat) {
        this.shootingMoveStat = shootingMoveStat;
    }

    public Foothold getHomeFoothold() {
        return homeFoothold;
    }

    public void setHomeFoothold(Foothold homeFoothold) {
        this.homeFoothold = homeFoothold;
    }

    public long getMaxHp() {
        return getForcedMobStat().getMaxHP();
    }

    public long getExp() {
        return getForcedMobStat().getExp();
    }

    public void setMaxHp(long maxHp) {
        getForcedMobStat().setMaxHP(maxHp);
    }

    public long getMp() {
        return mp;
    }

    public void setMp(long mp) {
        this.mp = mp;
    }

    public long getMaxMp() {
        return getForcedMobStat().getMaxMP();
    }

    public void setMaxMp(long maxMp) {
        getForcedMobStat().setMaxMP(maxMp);
    }

    public int getLevel() {
        return getForcedMobStat().getLevel();
    }

    public void setLevel(int level) {
        getForcedMobStat().setLevel(level);
    }

    public int getPad() {
        return getForcedMobStat().getPad();
    }

    public void setPad(int pad) {
        getForcedMobStat().setPad(pad);
    }

    public int getMad() {
        return getForcedMobStat().getMad();
    }

    public void setMad(int mad) {
        getForcedMobStat().setMad(mad);
    }

    public int getPdr() {
        return getForcedMobStat().getPdr();
    }

    public int getMdr() {
        return getForcedMobStat().getMdr();
    }

    public void setTemporaryStat(MobTemporaryStat temporaryStat) {
        this.temporaryStat = temporaryStat;
    }

    public MobTemporaryStat getTemporaryStat() {
        return temporaryStat;
    }

    public void damageBySkill(Char dmgDealer, int skillId, int slv, int hits, long damage) {
        this.getField().broadcastPacket(MobPool.damagedBySkill(this.getObjectId(), damage, dmgDealer.getId(), skillId, slv, hits));
        this.damage(dmgDealer, damage);
    }

    /**
     * Damages a mob.
     *
     * @param totalDamage the total damage that should be applied to the mob
     */
    public void damage(Char damageDealer, long totalDamage) {
        if (damageDealer != null && damageDealer.isSkipPromptProtected()) {
            return; // no damage (summons, familiars, ...) while the Arcane River skip prompt protects the player
        }
        totalDamage = ChampionTrials.onMobDamage(this, damageDealer, totalDamage); // Champion Mode Final Damage cut
        if (getField() != null && getField().getInstance() != null && getField().getInstance().getInstanceHelper() != null) {
            totalDamage = getField().getInstance().getInstanceHelper().onMobHit(this, damageDealer, totalDamage);
            if (totalDamage <= 0) {
                return;
            }
        }
        Mob link = hpLinkMob;
        if (link != null && link != this && !link.isDead() && link.getField() == getField()) {
            if (hasHpTag()) {
                link.hpTagFace = this;
            }
            link.damage(damageDealer, totalDamage);
            return;
        }
        var mobInfo = getMobInfo();
        if (isSplit() && getOriginMob() != null) {
            getOriginMob().damage(damageDealer, totalDamage);
        }

        if (getTemporaryStat().hasInvincibilityStat()) {
            return;
        }

        addDamage(damageDealer, totalDamage);

        long oldHp = getHp();
        long newHp = oldHp - totalDamage;
        if (hpTriggerBlockPercs != null && hpTriggerBlockPercs.size() > 0) {
            var maxBlockedHp = getMaxHp() * (getHpTriggerBlockPercs().peek() / 100D);
            newHp = (long) Math.max(newHp, maxBlockedHp);
        } else {
            newHp = Math.max(newHp, 0);
        }
        long actualDamageDealt = oldHp - newHp;
        setHp(newHp);
        // GMS: Zakum's body and arms show their damage stage step by step, one MOB_PART_HIT per hit (not the last)
        if (actualDamageDealt > 0 && newHp > 0 && getField() != null) {
            String part = getMobInfo().getStagedHitPart();
            if (part != null) {
                getField().broadcastPacket(MobPool.partHit(this, part));
            }
        }
        if (actualDamageDealt > 0 && getField() != null && getField().getInstance() != null
                && getField().getInstance().getInstanceHelper() != null) {
            getField().getInstance().getInstanceHelper().onMobDamaged(this, damageDealer, actualDamageDealt);
        }

        // @bosses: count only HP the mob actually lost, excluding overkill and HP trigger blocks.
        if (damageDealer != null && actualDamageDealt > 0 && (isBoss() || getTemplateId() == MobConstants.FAKE_STRAW_SCARECROW)) {
            damageDealer.getDpsTracker().record(this, actualDamageDealt);
        }

        // Legion Raid
        if (MobConstants.isUnionRaidBoss(getTemplateId()) &&
                FieldConstants.isUnionRaidField(getField().getId()) &&
                damageDealer.getUnionRaid() != null) {
            damageDealer.getUnionRaid().damageDoneToRaidBoss(this, totalDamage, oldHp, newHp);
            return; // can't 'actually' damage mob.
        }

        damageDealer.getJobHandler().handleMobDamaged(damageDealer, this, actualDamageDealt);
        Events.onMobDamaged(damageDealer, this, actualDamageDealt, oldHp, newHp);

        if (oldHp > 0 && newHp <= 0) {
            // Boss sponges
            if (getTemplateId() == BossConstants.HORNTAIL_EASY || getTemplateId() == BossConstants.HORNTAIL_NORMAL || getTemplateId() == BossConstants.CHAOS_HORNTAIL
                    || getTemplateId() == BossConstants.HORNTAIL_HARD) {
                new HashSet<>(getField().getMobs()).forEach(m -> m.die(true));
            }
            die(true);
            if (getTemplateId() == TIGER_CHIEF && damageDealer.hasQuestInProgress(THE_TIGERS_PROPOSAL)) {
                damageDealer.getScriptManager().setQRValue(THE_TIGERS_PROPOSAL, "clear", false);
            }
            if (getHpTagFace().hasHpTag()) {
                broadcastHpTags();
            }
        } else {
            MobSpeech.onHpDrop(this, oldHp, newHp);
            if (getHpTagFace().hasHpTag()) {
                broadcastHpTags();
                displayAggroRank();
            }
            sendHpIndicatorOnChange();
        }

        damageCorrespondingSponge(damageDealer, actualDamageDealt);
    }

    /** GMS sends MOB_HP_INDICATOR for every mob, bosses too, only when the HP left in its steps changes. */
    private void sendHpIndicatorOnChange() {
        int steps = hpIndicatorSteps(getTemplateId());
        int left = (int) (getHp() * steps / Math.max(1, getMaxHp()));
        if (left == (lastHpIndicator < 0 ? steps : lastHpIndicator) || getField() == null) {
            return;
        }
        lastHpIndicator = left;
        getField().broadcastPacket(MobPool.hpIndicator(getObjectId(), left));
    }

    /** The answer to MOB_HP_DISPLAY_REQUEST: the HP tag (when it has one) and the HP left, to this character only. */
    public void sendHpDisplayTo(Char chr) {
        if (getHpTagFace().hasHpTag()) {
            for (FieldEffect tag : hpTags()) {
                chr.write(FieldPacket.fieldEffect(tag));
            }
        }
        int steps = hpIndicatorSteps(getTemplateId());
        chr.write(MobPool.hpIndicator(getObjectId(), (int) (getHp() * steps / Math.max(1, getMaxHp()))));
    }

    /** The boss HP tag (bosses with an hpTagColor) and the HP bar percent, as GMS sends them after every HP change. */
    public void sendHpUpdate() {
        if (getField() != null && getHpTagFace().hasHpTag()) {
            broadcastHpTags();
        }
        sendHpIndicatorOnChange();
        net.swordie.ms.client.character.HyperBlinkMissions.onMobHp(this);
    }

    private void damageCorrespondingSponge(Char damageDealer, long actualDamageDealt) {
        if ((getTemplateId() >= BossConstants.EASY_HORNTAIL_HEAD_A && getTemplateId() <= BossConstants.EASY_HORNTAIL_TAIL)) {
            Life life = damageDealer.getField().getLifeByTemplateId(BossConstants.HORNTAIL_EASY);
            if (life != null) {
                Mob mob = (Mob) life;
                mob.damage(damageDealer, actualDamageDealt);
                damageDealer.getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(mob)));
            }
        }
        if ((getTemplateId() >= BossConstants.NORMAL_HORNTAIL_HEAD_A && getTemplateId() <= BossConstants.NORMAL_HORNTAIL_TAIL)) {
            Life life = damageDealer.getField().getLifeByTemplateId(BossConstants.HORNTAIL_NORMAL);
            if (life != null) {
                Mob mob = (Mob) life;
                mob.damage(damageDealer, actualDamageDealt);
                damageDealer.getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(mob)));
            }
        }
        if ((getTemplateId() >= BossConstants.CHAOS_HORNTAIL_HEAD_A && getTemplateId() <= BossConstants.CHAOS_HORNTAIL_TAIL)) {
            Life life = damageDealer.getField().getLifeByTemplateId(BossConstants.CHAOS_HORNTAIL);
            if (life == null) {
                life = damageDealer.getField().getLifeByTemplateId(BossConstants.HORNTAIL_HARD);
            }
            if (life != null) {
                Mob mob = (Mob) life;
                mob.damage(damageDealer, actualDamageDealt);
                damageDealer.getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(mob)));
            }
        }
    }

    public MobInfo getMobInfo() {
        return MobData.getMobInfoById(getTemplateId());
    }

    public void displayAggroRank() {
        if (Util.getCurrentTimeLong() < nextAggressiveRankingUpdate) {
            return;
        }

        var dmgDone = getDamageDone();
        var rankInfoNames = new ArrayList<Tuple<Long, String>>();
        var totalDmgDone = dmgDone.values().stream().mapToLong(d -> d).sum();

        for (var entry : dmgDone.entrySet()) {
            var chr = entry.getKey();
            var dmg = entry.getValue();
            var dmgR = (int) (dmgDone.size() == 1 ? 100 : (((double) dmg / totalDmgDone) * 100D));

            rankInfoNames.add(new Tuple<>(dmg, String.format("%s(%d", chr.getName(), dmgR) + "%)"));
        }

        rankInfoNames.sort((o1, o2) -> o2.getLeft().compareTo(o1.getLeft()));

        var sortedList = rankInfoNames.stream().limit(6).collect(Collectors.toList());

        for (Char c : damageDone.keySet()) {
            c.write(UserLocal.aggroRankInfoName(sortedList));
        }
        long now = Util.getCurrentTimeLong();
        if (now >= nextThreatNotice && getField() != null) {
            // GMS: on the boss's first hits, then every minute
            nextThreatNotice = now + 60_000;
            dmgDone.entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(top -> getField().broadcastPacket(
                    FieldPacket.smartMobNotice(1, getTemplateId(), 3, 0,
                            net.swordie.ms.loaders.StringData.getMobStringById(getTemplateId()) + " considers "
                                    + top.getKey().getName() + " the most threatening enemy.")));
        }

        nextAggressiveRankingUpdate = Util.getCurrentTimeLong() + GameConstants.AGGRESSIVE_RANKING_UPDATE_DELAY;
    }

    public synchronized void heal(int amount) {
        long oldHp = getHp();
        long newHp = oldHp + amount;
        if (newHp > getMaxHp()) {
            newHp = getMaxHp();
        } else if (newHp < 0) {
            newHp = 0;
        }
        setHp(newHp);
        long diff = newHp - oldHp;
        if (getField() != null & diff != 0) {
            sendHpUpdate();
            getField().broadcastPacket(MobPool.healed(this, diff));
        }
        if (oldHp > 0 && newHp <= 0) {
            die(true);
        }
    }

    public synchronized void healMP(int amount) {
        long oldMp = getMp();
        long newMp = oldMp + amount;
        if (newMp > getMaxMp()) {
            newMp = getMaxMp();
        } else if (newMp < 0) {
            newMp = 0;
        }
        setMp(newMp);
    }

    /**
     * Set by the first {@link #die(boolean)}: a mob can be killed by two attacks at the same time, and the death (drops,
     * EXP, quest kills, revives) must only run once.
     */
    private volatile boolean dead;

    public boolean isDead() {
        return dead;
    }

    private MobPatternDriver.State patternState;

    MobPatternDriver.State getPatternState() {
        return patternState;
    }

    void setPatternState(MobPatternDriver.State patternState) {
        this.patternState = patternState;
    }

    // a mob the client moves itself: the facing of the last MOB_REQUEST_RESULT order (null before the first), the
    // skill move it was sent and hasn't reported arrived, and until when its last answered attack runs (ms)
    private volatile Boolean orderedLeft;
    private final AtomicReference<MobSkillMove.Pending> skillMove =
            new AtomicReference<>();
    private final AtomicInteger skillMoveGen = new AtomicInteger();
    private final AtomicLong requestedAttackUntil = new AtomicLong();

    public Boolean getOrderedLeft() {
        return orderedLeft;
    }

    public void setOrderedLeft(Boolean orderedLeft) {
        this.orderedLeft = orderedLeft;
    }

    public MobSkillMove.Pending getSkillMove() {
        return skillMove.get();
    }

    public void setSkillMove(MobSkillMove.Pending skillMove) {
        this.skillMove.set(skillMove);
    }

    /** Starts scheduling a skill move: a move offered with an older number than the last one handed out is stale. */
    public int nextSkillMoveGen() {
        return skillMoveGen.incrementAndGet();
    }

    /**
     * Sets the pending skill move if no skill move was scheduled after it (gen is from nextSkillMoveGen).
     *
     * @return whether this move is now the pending one
     */
    public synchronized boolean offerSkillMove(int gen, MobSkillMove.Pending move) {
        if (gen != skillMoveGen.get()) {
            return false;
        }
        skillMove.set(move);
        return true;
    }

    /** Takes the pending skill move if it has this request number (once: a second call gets null). */
    public MobSkillMove.Pending takeSkillMove(int requestNo) {
        while (true) {
            MobSkillMove.Pending cur = skillMove.get();
            if (cur == null || cur.requestNo() != requestNo) {
                return null;
            }
            if (skillMove.compareAndSet(cur, null)) {
                return cur;
            }
        }
    }

    /**
     * Starts a requested attack lasting lengthMs unless the last one still runs at now + slackMs.
     *
     * @return whether the attack was started
     */
    public boolean tryStartRequestedAttack(long now, long lengthMs, long slackMs) {
        while (true) {
            long until = requestedAttackUntil.get();
            if (now + slackMs < until) {
                return false;
            }
            if (requestedAttackUntil.compareAndSet(until, now + lengthMs)) {
                return true;
            }
        }
    }

    /** Pause after a held skill (holdForSkill) before the next attack or skill. */
    private static final long SKILL_HOLD_GAP_MS = 1000;
    private final AtomicLong skillHoldUntil = new AtomicLong();

    /** A used skill plays out in full ("skill{action}" animation) before the mob's next attack or skill. */
    public void holdForSkill(int action) {
        long hold = Math.max(0, MobPatternDriver.animLength(getTemplateId(), "skill" + action));
        extendSkillHold(hold + SKILL_HOLD_GAP_MS);
    }

    /** Holds the mob's attacks and skills for ms from now, if that is longer than the hold it has. */
    public void extendSkillHold(long ms) {
        long until = System.currentTimeMillis() + ms;
        skillHoldUntil.accumulateAndGet(until, Math::max);
        requestedAttackUntil.accumulateAndGet(until, Math::max);
        if (getNextPossibleSkillTime() < until) {
            setNextPossibleSkillTime(until);
        }
    }

    /** Whether a held skill still plays out: no new attack may start. */
    public boolean isHeldForSkill() {
        return System.currentTimeMillis() < skillHoldUntil.get();
    }

    /**
     * For a mob that is spawned again after dying.
     */
    public void resetDeath() {
        dead = false;
    }

    public synchronized void die(boolean drops) {
        if (dead) {
            return;
        }
        if (drops && !isSplit() && getField() != null) {
            try {
                getField().recordHeroicBossClear(this);
            } catch (RuntimeException e) {
                // Leave the boss retryable when a durable Heroic clear cannot be confirmed.
                setHp(Math.max(1, getHp()));
                throw e;
            }
        }
        dead = true;
        var mobInfo = getMobInfo();

        Field field = getField();
        setBroadcastLeaveField(true);
        Char killer = getMostDamageChar();
        if (killer != null) {
            field.broadcastPacket(MobPool.lastHitInfo(getObjectId(), killer.getId(), 3000));
        }
        Char controller = field.getLifeToControllers().get(this);
        getField().removeLife(getObjectId());
        if (!isSplit()) {
            reviveMob();
            if (getHpTagFace().hasHpTag()) {
                field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(this)));
            }
            sendHpIndicatorOnChange();
        }
        if (controller != null && !walkedByServer) {
            controller.write(MobPool.changeController(this, false, false));
        }
        if (!isSplit() && hidesHpTag()) {
            field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagEndFieldEffect(this)));
        }
        field.broadcastPacket(MobPool.leaveField(getObjectId(), DeathType.ANIMATION_DEATH));
        for (Char c : new ArrayList<>(field.getChars())) {
            var scm = c.getScriptManager();
            if (scm != null) {
                try {
                    scm.notifyMobDeath(this);
                } catch (RuntimeException e) {
                    log.error("Mob death notify failed for " + c.getName(), e);
                }
            }
        }

        // Shade - Soul Splitter
        Mob copy = getCopyMob();
        if (copy != null) {
            copy.die(false);
        }
        if (isSplit()) {
            return;
        }

        try {
            rewardKill(drops);
        } finally {
            getField().onMobDeath(this);
            clear();
        }
    }

    /** The kill's EXP, drops, kill counts and the parts or attached mobs that die with it. */
    private void rewardKill(boolean drops) {
        distributeExp();
        // Damien's phase 2 leaves its reward to the Restrained Sword of Destruction in the clear room
        // (DemianInstanceHelper spawns the sword with these drops); it drops nothing where it falls.
        boolean demianClearBoss = getTemplateId() == BossConstants.DEMIAN_NORMAL_TEMPLATE_ID_2
                || getTemplateId() == BossConstants.DEMIAN_HARD_TEMPLATE_ID_2;
        if (drops && !demianClearBoss && !FieldConstants.isNoItemDropField(getField().getId())) {
            dropDrops(); // xd
        }
        countKillForFighters();
        if (getMostDamageChar() != null) {
            countKillForQuests(getMostDamageChar());
        }
        Char mostDmgChr = getMostDamageChar();
        if (mostDmgChr != null) {
            RuneStoneFieldModule.trySpawnRune(getMostDamageChar(), getField());
            if (mostDmgChr.isBattleRecordOn()) {
                mostDmgChr.write(BattleRecordMan.enemiesDefeatedInc());
            }
        }

        MobTemporaryStat tsm = getTemporaryStat();
        tsm.removeAllMobStats(false);

        if (!net.swordie.ms.client.character.HyperBlinkMissions.onMobDeath(this)) {
            EliteFieldModule.checkSpawnElite(getField(), this);
        }

        HyperBlinkMissions.onMobHp(this);

        // Mobs that are part of a boss but have their own templateId (Such as GrossoPolpo and his Arms)
        var attachedMobs = MobConstants.getAttachedMobs(getTemplateId());
        for (var attachedMob : attachedMobs) {
            var life = getField().getLifeByTemplateId(attachedMob);
            if (life instanceof Mob) {
                var mob = (Mob) life;
                mob.die(false);
            }
        }

        killHorntailIfAllPartsDead();
    }

    /** Each fighter's share of a kill: the familiar, the Soul Weapon orb, the Monster Collection, the Quanah hunt. */
    private void countKillForFighters() {
        MobInfo killedInfo = getMobInfo();
        int quanahExp = killedInfo == null ? 0 : killedInfo.getQuanahExp();
        for (Char chr : getDamageDone().keySet()) {
            FamiliarPolicy.onKill(chr, this);
            if (chr.hasSoulWeapon() && chr.hasNotMaxSoulMP()) {
                chr.createSoulOrb(this.getPosition(),
                        SoulWeaponData.getGaugeFromKill(chr.getLevel(), getForcedMobStat().getLevel()));
            }
            // Chaos Horntail is fought as 8810122 but collected as 8810118 (the Monster Collection's entry)
            int collectionId = getTemplateId() == BossConstants.HORNTAIL_HARD ? BossConstants.CHAOS_HORNTAIL : getTemplateId();
            chr.getAccount().getMonsterCollection().registerKill(collectionId, getEliteGrade() >= 0, chr);
            DimensionalMissions.onHunt(chr, quanahExp);
        }
    }

    /** The kill counts for the quests of the top fighter and its party members on the map. */
    private void countKillForQuests(Char top) {
        List<Char> counted = new ArrayList<>();
        counted.add(top);
        var party = top.getParty();
        if (party != null) {
            counted.addAll(party.getPartyMembersInSameField(top));
        }
        counted.forEach(pChr -> {
            QuestManagerHandler.handleMobKill(pChr.getQuestManager(), this);
            QuestManagerHandler.handleAreaKillCounters(pChr.getQuestManager(), this); // e.g. Kritias anti-magic points
            MapleAchievements.onMobKill(pChr, this);
        });
    }

    public void dropDrops() {
        dropDrops(false);
    }

    /** the basic symbol counts as the Vanishing Journey symbol */
    private static int vanishingJourneyAsOne(int symbolId) {
        return symbolId == ArcaneRiverSkipModule.BASIC_SYMBOL ? ItemConstants.ARCANE_SYMBOL_VANISHING_JOURNEY : symbolId;
    }

    /**
     * @return true if the Char has a max level copy of this Arcane Symbol equipped or in their Equip inventory
     * (the basic symbol and the Vanishing Journey symbol are both Vanishing Journey)
     */
    private static boolean hasMaxedArcaneSymbol(Char chr, int symbolId) {
        int region = vanishingJourneyAsOne(symbolId);
        for (var inv : List.of(chr.getEquippedInventory(), chr.getEquipInventory())) {
            for (Item item : inv.getItems()) {
                int id = vanishingJourneyAsOne(item.getItemId());
                // Sacred Symbols too, at their own max level
                int max = ItemConstants.getMaxSymbolLevel(id);
                if (id == region && item instanceof Equip && ((Equip) item).getSymbolLevel() >= max) {
                    return true;
                }
            }
        }
        return false;
    }

    // Horntail's preliminary heads in the Caves of Trial (normal, chaos) drop nothing
    private static final java.util.Set<Integer> NO_DROP_MOBS = java.util.Set.of(BossConstants.NORMAL_HORNTAIL_HEAD_1,
            BossConstants.NORMAL_HORNTAIL_HEAD_2, BossConstants.CHAOS_HORNTAIL_HEAD_1, BossConstants.CHAOS_HORNTAIL_HEAD_2,
            BossConstants.AKECHI, BossConstants.AKECHI_P1);

    /** Who a class-only drop may be for: the killer and its party members on this map. */
    private List<Char> dropUsers(Char mostDamageChar) {
        List<Char> users = new ArrayList<>();
        if (mostDamageChar != null) {
            users.add(mostDamageChar);
            if (mostDamageChar.getParty() != null) {
                for (Char member : mostDamageChar.getParty().getOnlineChars()) {
                    if (member != mostDamageChar && member.getField() == getField()) {
                        users.add(member);
                    }
                }
            }
        }
        return users;
    }

    /**
     * QoL: equips only drop if the killer (or a party member on this map) can use them: class, weapon type and
     * gender. The same goes for throwing stars, arrows and bullets (claw, bow, crossbow and gun classes only). Mobs
     * with public drops keep all their drops. No more drops of an Arcane or Sacred Symbol the killer already has at max
     * level (equipped or in the Equip tab).
     */
    private void keepKillersDrops(Set<DropInfo> dropInfoSet, Char killer, List<Char> users, FeatureValues settings) {
        if (settings.on(ServerFeatures.Feature.EQUIP_DROPS_FOR_KILLER_ONLY)) {
            dropInfoSet.removeIf(di -> !di.isMoney() && !AllClassDrops.allows(getTemplateId(), di.getItemID())
                    && !EquipDropFilter.isUsableByAny(di.getItemID(), users));
        }
        if (settings.on(ServerFeatures.Feature.NO_MAXED_SYMBOL_DROPS)) {
            dropInfoSet.removeIf(di -> {
                if (di.isMoney()) {
                    return false;
                }
                int id = DropTuning.symbolOfCoupon(di.getItemID()); // a Grandis coupon counts as its symbol
                id = id != 0 ? id : di.getItemID();
                return ItemConstants.hasSymbolBlock(id) && hasMaxedArcaneSymbol(killer, id);
            });
        }
    }

    /** A personal reward rolls with its fighter's own drop rate. */
    private void dropPersonalRewards(List<Char> fighters, List<DropInfo> personalRewards, Option treasure,
                                     double runeAntibotRate, boolean silent, FeatureValues settings) {
        for (Char fighter : fighters) {
            int ownDropRate = KillRates.of(fighter.getTotalStat(BaseStat.dropR), fighter.getTotalStat(BaseStat.mesoR),
                    RateCoupons.getRate(fighter, RateCoupons.DROP), ServerRates.getDropRate(),
                    ServerRates.getMesoRate(), DeathPenaltyModule.dropFactor(fighter), treasure, runeAntibotRate).drop();
            for (DropInfo reward : personalRewards) {
                if (reward.willDrop(ownDropRate)) {
                    getField().drop(reward, getPosition(), getPosition(), fighter.getId(), false, this, silent,
                            settings, true);
                }
            }
        }
    }

    /** As in GMS, every fighter still on the map gets their own crystal, the boss's value split between them. */
    private void dropPowerCrystals(List<Char> fighters, boolean silent, FeatureValues settings) {
        powerCrystalShare = Math.max(1, fighters.size());
        for (Char fighter : fighters) {
            getField().drop(new DropInfo(BossLootConstants.isWeeklyCrystal(getTemplateId())
                            ? ItemConstants.INTENSE_POWER_CRYSTAL_WEEKLY : ItemConstants.INTENSE_POWER_CRYSTAL, GameConstants.MAX_DROP_CHANCE), getPosition(), getPosition(),
                    fighter.getId(), false, this, silent, settings);
        }
    }

    /** The drops this kill added go to the fighters' inventories; with silent loot the ones left are shown after. */
    private void autoLootNewDrops(Char mostDamageChar, Set<Drop> dropsBefore, boolean silent) {
        Set<Drop> newDrops = new HashSet<>(getField().getDrops());
        newDrops.removeAll(dropsBefore);
        try {
            autoLootBossDrops(mostDamageChar, newDrops);
        } catch (RuntimeException e) {
            // what wasn't looted stays on the ground; the death events and boss clear after this still run
            log.error(String.format("Auto-loot of mob %d's drops failed", getTemplateId()), e);
        }
        if (silent) {
            for (Drop drop : newDrops) {
                getField().showDrop(drop, getPosition());
            }
        }
    }

    public void dropDrops(boolean bypassRuneAntiBot) {
        if (getField() != null && getField().getInstance() != null
                && getField().getInstance().getInstanceHelper() instanceof net.swordie.ms.world.field.instance.instancehelper.MapleTourInstanceHelper) {
            return;
        }
        if (NO_DROP_MOBS.contains(getTemplateId())) {
            return;
        }
        int ownerID = 0;
        Char mostDamageChar = getMostDamageChar();
        if (mostDamageChar != null && mostDamageChar.inBossPracticeRun()) {
            return;
        }
        FeatureValues settings = ServerFeatures.forField(getField());

        if (MobConstants.isPublicDropsMob(getTemplateId())) { // Ensure that drops are not locked to an owner.
            mostDamageChar = null;
        }

        int level = mostDamageChar == null ? 0 : mostDamageChar.getLevel();
        if (mostDamageChar != null) {
            ownerID = mostDamageChar.getId();
        }
        int fhID = getFh();
        if (fhID == 0) {
            Foothold fhBelow = getField().findFootHoldBelow(getPosition());
            if (fhBelow != null) {
                fhID = fhBelow.getId();
            }
        }
        Set<DropInfo> dropInfoSet = new HashSet<>(getDrops());
        // monsters that are part of a boss fight without being the boss (Gollux's trash, Horntail's wyverns, ...)
        // only drop what their own drop table has for them (e.g. Gollux Pennies): no mesos, no generic items
        boolean bossFightAdd = isBossFightAdd();
        if (bossFightAdd) {
            dropInfoSet.removeIf(DropInfo::isMoney);
            // no equips either, even ones on their own table
            dropInfoSet.removeIf(di -> !di.isMoney() && ItemConstants.isEquip(di.getItemID()));
        }

        if (mostDamageChar != null && !isBoss()) {
            MesoDrops.applyLevelGap(dropInfoSet, mostDamageChar.getLevel(), getForcedMobStat().getLevel());
        }

        // Add drops based on loot pool of the mob
        dropInfoSet.addAll(BossLootConstants.getLootPoolByTemplateId(getTemplateId(), getField().getId()));

        // Honor EXP (Inner Ability rerolls): Medals of Honor from monsters, a Boss Medal of Honor from every boss clear
        if (MobConstants.isBossClearNxMob(getTemplateId())) {
            dropInfoSet.add(new DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 10000));
        } else if (!isBoss() && !bossFightAdd && getForcedMobStat().getLevel() >= 30) {
            int medalChance = settings.getInt(ServerFeatures.Feature.MEDAL_OF_HONOR_CHANCE);
            if (medalChance > 0) {
                dropInfoSet.add(new DropInfo(ItemConstants.MEDAL_OF_HONOR, medalChance));
            }
        }
        // souls (Soul Weapons): bosses drop their own souls now and then
        int soul = SoulWeaponData.rollSoulDrop(getTemplateId(), MobConstants.isBossClearNxMob(getTemplateId()), isBoss(),
                settings);
        if (soul != 0) {
            dropInfoSet.add(new DropInfo(soul, 10000));
        }
        // cubes and flames by monster level; boss clears drop cubes more often
        net.swordie.ms.life.drop.CubeDrops.add(dropInfoSet, getTemplateId(), getForcedMobStat().getLevel(), isBoss(),
                bossFightAdd, settings);
        SpellTraceDrops.add(dropInfoSet, getTemplateId(), getForcedMobStat().getLevel(), isBoss(),
                bossFightAdd);
        // Sol Erda energy and fragments from Lv. 260+ Grandis monsters
        if (!bossFightAdd) {
            net.swordie.ms.client.character.hexa.HexaEffects.addMobDrops(mostDamageChar, getField().getId(),
                    getForcedMobStat().getLevel(), isBoss(), dropInfoSet, settings);
        }

        // Add consumable drops based on min(charLv, mobLv); bosses keep to their own loot
        level = Math.min(level, getForcedMobStat().getLevel());
        boolean ordinary = !bossFightAdd && !isBoss() && !MobConstants.isBossClearNxMob(getTemplateId());
        if (settings.on(ServerFeatures.Feature.GENERIC_LEVEL_DROPS) && ordinary) {
            dropInfoSet.addAll(ItemConstants.getConsumableMobDrops(level));
        }


        // in Gollux's maps only the reward monster drops equips: parts and trash give teleport rocks and the like
        boolean golluxNoEquips = BossConstants.isGolluxFightField(getField().getId())
                && (getTemplateId() < BossConstants.GOLLUX_REWARD_EASY || getTemplateId() > BossConstants.GOLLUX_REWARD_HELL);
        if (golluxNoEquips) {
            dropInfoSet.removeIf(di -> !di.isMoney() && ItemConstants.isEquip(di.getItemID()));
        }

        List<Char> users = dropUsers(mostDamageChar);
        if (mostDamageChar != null) {
            keepKillersDrops(dropInfoSet, mostDamageChar, users, settings);
        }

        // DropRate & MesoRate Increases
        int killerDropR = mostDamageChar != null ? mostDamageChar.getTotalStat(BaseStat.dropR) : KillRates.BASE;
        int killerMesoR = mostDamageChar != null ? mostDamageChar.getTotalStat(BaseStat.mesoR) : KillRates.BASE;
        int dropCoupon = mostDamageChar != null ? RateCoupons.getRate(mostDamageChar, RateCoupons.DROP) : 1;
        Option treasure = getTemporaryStat().hasCurrentMobStat(MobStat.Treasure)
                ? getTemporaryStat().getCurrentOptionsByMobStat(MobStat.Treasure)
                : null;
        var runeAntibotRate = (double) KillRates.BASE;
        if (!bypassRuneAntiBot) {
            runeAntibotRate = RuneStoneFieldModule.getRuneCurseMultiplier(getMostDamageChar(), getField());
        }
        KillRates killRates = KillRates.of(killerDropR, killerMesoR, dropCoupon, ServerRates.getDropRate(),
                ServerRates.getMesoRate(), DeathPenaltyModule.dropFactor(mostDamageChar), treasure, runeAntibotRate);
        double totalMesoRate = killRates.meso();
        if (mostDamageChar != null && mostDamageChar.getWorld() != null && mostDamageChar.getWorld().isReboot()) {
            int treasureMeso = treasure != null ? treasure.zOption : 0;
            double existingRate = (treasureMeso + (double) mostDamageChar.getTotalStat(BaseStat.mesoR)
                    * ServerRates.getMesoRate()) * (runeAntibotRate / 100D);
            totalMesoRate = HeroicEconomy.monsterMesoRate(
                    mostDamageChar.getWorld().getWorldType(), existingRate,
                    settings.getInt(ServerFeatures.Feature.HEROIC_MESO_MULTIPLIER));
        }
        int totalDropRate = killRates.drop();
        if (settings.on(ServerFeatures.Feature.NO_RECIPE_DROPS)) {
            dropInfoSet.removeIf(di -> !di.isMoney() && ItemConstants.isCraftingRecipe(di.getItemID()));
        }
        if (settings.on(ServerFeatures.Feature.NO_GENERIC_SCROLL_DROPS)) {
            dropInfoSet.removeIf(di -> !di.isMoney() && ItemConstants.isGenericEquipScroll(di.getItemID()));
        }
        DropTuning.apply(dropInfoSet, getTemplateId(), settings);
        DropTuning.keepFixedOdds(dropInfoSet, totalDropRate, KillRates.of(KillRates.BASE, KillRates.BASE, 1,
                ServerRates.getDropRate(), ServerRates.getMesoRate(), DeathPenaltyModule.dropFactor(mostDamageChar),
                treasure, runeAntibotRate).drop());
        scaleSpellTraceDrops(dropInfoSet, ServerRates.getSpellTraceRate());
        if (ordinary && !golluxNoEquips) {
            EquipCatalogDrops.add(dropInfoSet, getForcedMobStat().getLevel(), mostDamageChar, users, settings);
        }
        HomeFurnishingDrops.add(dropInfoSet, getTemplateId(), getField(), settings);
        if (getField().getInstance() != null && getField().getInstance().getInstanceHelper() != null) {
            getField().getInstance().getInstanceHelper().adjustMobDrops(this, mostDamageChar, dropInfoSet);
        }
        int bossEquipBoost = settings.getInt(ServerFeatures.Feature.BOSS_EQUIP_BOOST);
        if (bossEquipBoost != 0 && isBoss()) {
            boostBossEquipDrops(dropInfoSet, totalDropRate, bossEquipBoost);
        }
        // read once per kill, so a settings reload can't change them halfway through
        boolean autoLootOn = settings.on(isBoss() ? ServerFeatures.Feature.AUTO_LOOT_BOSS
                : ServerFeatures.Feature.AUTO_LOOT);
        boolean silentOn = settings.on(ServerFeatures.Feature.SILENT_LOOT);
        Set<Drop> dropsBefore = autoLootOn ? new HashSet<>(getField().getDrops()) : null;
        // QoL auto-loot: the drops go straight into the inventories of the players who fought the mob (and party members
        // on the map), handed out in turns among the ones allowed to pick each drop up, so nobody gets loot that wasn't
        // theirs to take. Works the same solo, in a party (also the one-person party boss NPCs make) and for bosses.
        boolean autoLoot = autoLootOn && dropsBefore != null && mostDamageChar != null;
        // silent: the auto-looted drops are never shown falling and flying to the player (less client lag); the ones
        // nobody could take are shown afterwards
        boolean silent = autoLoot && silentOn;
        boolean heroicWorld = getField().heroicBossWorld(this) != null;
        List<Char> fighters = rewardFighters(settings, heroicWorld);
        List<DropInfo> personalRewards = fighters.isEmpty() ? Collections.emptyList()
                : takePersonalRewards(getTemplateId(), dropInfoSet, heroicWorld);
        getField().drop(dropInfoSet, getField().getInfo().getFootholdById(fhID), getPosition(), ownerID, totalMesoRate,
                totalDropRate, getMobInfo().getExplosiveReward() != 0, this, silent, settings);
        if (!personalRewards.isEmpty()) {
            dropPersonalRewards(fighters, personalRewards, treasure, runeAntibotRate, silent, settings);
        }
        if (BossLootConstants.dropsNewCrystal(getTemplateId())) {
            dropPowerCrystals(fighters, silent, settings);
        }

        if (autoLoot) {
            autoLootNewDrops(mostDamageChar, dropsBefore, silent);
        }

        // VacItems
        if (mostDamageChar != null && !(mostDamageChar.hasSkillOnCooldown(CustomConstants.PET_VAC_SKILL_ID))) {
            mostDamageChar.vacItems();
            mostDamageChar.addSkillCoolTime(CustomConstants.PET_VAC_SKILL_ID, CustomConstants.PET_VAC_DELAY);
        }
    }

    /**
     * The fighters still on the map who get this monster's own rewards (crystal, personal rewards): whoever damaged it
     * or, in a boss run, the run's bosses. On a Heroic world a boss clear's rewards need the world's share of that
     * damage: the fighters below it are left out, and nobody on the map below it can take a drop of this kill.
     */
    private List<Char> rewardFighters(FeatureValues settings, boolean heroicWorld) {
        boolean bossClear = MobConstants.isBossClearNxMob(getTemplateId())
                || BossLootConstants.dropsNewCrystal(getTemplateId());
        Instance run = getField().getInstance();
        Map<Integer, Long> runDamage = bossClear && run != null ? run.getBossDamage() : Collections.emptyMap();
        Map<Integer, Char> fighters = new LinkedHashMap<>();
        for (Char chr : getDamageDone().keySet()) {
            if (isLootable(chr)) {
                fighters.putIfAbsent(chr.getId(), chr);
            }
        }
        for (Char chr : getField().getChars()) {
            if (runDamage.getOrDefault(chr.getId(), 0L) > 0 && isLootable(chr)) {
                fighters.putIfAbsent(chr.getId(), chr);
            }
        }
        rewardBarredIds = Collections.emptySet();
        int minPercent = bossClear && heroicWorld ? settings.getInt(ServerFeatures.Feature.HEROIC_BOSS_MIN_DAMAGE) : 0;
        if (minPercent > 0) {
            long total = 0;
            for (long dealt : runDamage.isEmpty() ? getDamageDone().values() : runDamage.values()) {
                total += dealt;
            }
            Set<Integer> barred = new HashSet<>();
            for (Char chr : getField().getChars()) {
                long dealt = runDamage.isEmpty() ? getDamageDone(chr) : runDamage.getOrDefault(chr.getId(), 0L);
                if (!PersonalBossRewards.dealtEnough(dealt, total, minPercent)) {
                    barred.add(chr.getId());
                }
            }
            fighters.keySet().removeAll(barred);
            rewardBarredIds = barred;
        }
        return new ArrayList<>(fighters.values());
    }

    /** Takes the rows each fighter gets as their own out of a kill's shared drops, at the amount each one gets. */
    static List<DropInfo> takePersonalRewards(int templateId, Set<DropInfo> dropInfoSet, boolean heroicWorld) {
        List<DropInfo> personal = new ArrayList<>();
        for (Iterator<DropInfo> it = dropInfoSet.iterator(); it.hasNext(); ) {
            DropInfo di = it.next();
            int amount = di.isMoney() ? 0 : PersonalBossRewards.amountFor(templateId, di.getItemID(), heroicWorld);
            if (amount <= 0) {
                continue;
            }
            it.remove();
            DropInfo own = di.deepCopy();
            own.setMinQuant(amount);
            own.setMaxQuant(amount);
            own.setQuantity(amount);
            personal.add(own);
        }
        return personal;
    }

    public Set<Integer> getRewardBarredIds() {
        return rewardBarredIds;
    }

    /**
     * Raises the odds of every equip drop (used for bosses), going by the odds the killer actually gets with the drop
     * rate: below {@link GameConstants#BOSS_EQUIP_LOW_ODDS_BELOW}% they become {@link GameConstants#BOSS_EQUIP_LOW_ODDS}%,
     * below {@link GameConstants#BOSS_EQUIP_MID_ODDS_BELOW}% they become {@link GameConstants#BOSS_EQUIP_MID_ODDS}%, and
     * higher odds go up by bonusPercent %. Works on copies: the DropInfos are shared.
     */
    private static void boostBossEquipDrops(Set<DropInfo> dropInfoSet, int dropRate, int bonusPercent) {
        if (dropRate <= 0) {
            return;
        }
        double factor = 1 + bonusPercent / 100D;
        List<DropInfo> boosted = new ArrayList<>();
        for (Iterator<DropInfo> it = dropInfoSet.iterator(); it.hasNext(); ) {
            DropInfo di = it.next();
            if (di.isMoney() || di.getChance() <= 0 || !ItemConstants.isEquip(di.getItemID())) {
                continue;
            }
            // odds in % with the drop rate, the same way DropInfo#willDrop rolls them
            double odds = di.getChance() * (dropRate / 100D) * 100D / GameConstants.MAX_DROP_CHANCE;
            if (odds >= 100D) {
                continue; // already certain
            }
            double newOdds;
            if (odds < GameConstants.BOSS_EQUIP_LOW_ODDS_BELOW) {
                newOdds = GameConstants.BOSS_EQUIP_LOW_ODDS;
            } else if (odds < GameConstants.BOSS_EQUIP_MID_ODDS_BELOW) {
                newOdds = GameConstants.BOSS_EQUIP_MID_ODDS;
            } else {
                newOdds = odds * factor;
            }
            newOdds = Math.min(100D, Math.max(odds, newOdds));
            // back to a chance before the drop rate (rounded up, so the odds are at least what was asked for)
            long chance = (long) Math.ceil(newOdds / 100D * GameConstants.MAX_DROP_CHANCE / (dropRate / 100D));
            DropInfo copy = di.deepCopy();
            copy.setChance((int) Math.min(Integer.MAX_VALUE / 100L, Math.max(di.getChance(), chance)));
            it.remove();
            boosted.add(copy);
        }
        dropInfoSet.addAll(boosted);
    }

    /**
     * Multiplies the Spell Traces each drop gives by the server's Spell Trace rate (1 leaves the drop tables' amounts).
     * Works on copies: the DropInfos are shared.
     */
    private static void scaleSpellTraceDrops(Set<DropInfo> dropInfoSet, double rate) {
        if (rate == 1D) {
            return;
        }
        var info = ItemData.getItemInfoByID(ItemConstants.SPELL_TRACE_ID);
        int cap = info != null && info.getSlotMax() > 0 ? info.getSlotMax() : Integer.MAX_VALUE;
        List<DropInfo> scaled = new ArrayList<>();
        for (Iterator<DropInfo> it = dropInfoSet.iterator(); it.hasNext(); ) {
            DropInfo di = it.next();
            if (di.isMoney() || di.getItemID() != ItemConstants.SPELL_TRACE_ID) {
                continue;
            }
            DropInfo copy = di.deepCopy();
            copy.setMinQuant((int) Math.max(1, Math.min(cap, Math.round(di.getMinQuant() * rate))));
            copy.setMaxQuant((int) Math.max(copy.getMinQuant(), Math.min(cap, Math.round(di.getMaxQuant() * rate))));
            copy.generateNextDrop();
            it.remove();
            scaled.add(copy);
        }
        dropInfoSet.addAll(scaled);
    }

    /**
     * Loot goes straight into the inventories of the players who fought the mob (on this map): dealt out in turns,
     * each drop to the next player allowed to pick it up (the killer's party, or anyone once a drop is free for all).
     * A drop nobody can take or hold stays on the ground.
     */
    private void autoLootBossDrops(Char killer, Set<Drop> drops) {
        List<Char> looters = new ArrayList<>();
        if (isLootable(killer)) {
            looters.add(killer);
        }
        for (Char chr : getDamageDone().keySet()) {
            if (chr != killer && isLootable(chr)) {
                looters.add(chr);
            }
        }
        if (killer != null && killer.getParty() != null) {
            for (Char member : killer.getParty().getOnlineChars()) {
                if (!looters.contains(member) && isLootable(member)) {
                    looters.add(member);
                }
            }
        }
        if (looters.isEmpty()) {
            return; // the drops stay on the ground
        }
        int next = 0;
        for (Drop drop : drops) {
            // equipment goes to a fighter who can use it (a party's warrior gets the axe), else in turn as before
            int itemId = drop.getItem() == null ? 0 : drop.getItem().getItemId();
            boolean equip = itemId != 0 && ItemConstants.isEquip(itemId);
            boolean anyCanUse = equip && looters.stream().anyMatch(l -> drop.canBePickedUpBy(l)
                    && net.swordie.ms.client.character.items.EquipDropFilter.isUsableBy(itemId, l));
            for (int i = 0; i < looters.size(); i++) {
                Char looter = looters.get((next + i) % looters.size());
                if (!drop.canBePickedUpBy(looter)) {
                    continue;
                }
                if (anyCanUse && !net.swordie.ms.client.character.items.EquipDropFilter.isUsableBy(itemId, looter)) {
                    continue;
                }
                looter.autoLootDrops(Collections.singleton(drop));
                if (getField().getLifeByObjectID(drop.getObjectId()) != drop) { // picked up
                    next = (next + i + 1) % looters.size();
                    break;
                }
            }
        }
    }

    /**
     * @return whether the Char can get auto-looted drops: still online and still on this map (a Char that logged out
     * or left keeps its field reference, and items put in its inventory after its last save would be lost)
     */
    /** How many fighters this kill's crystals are split between. */
    public int getPowerCrystalShare() {
        return powerCrystalShare;
    }

    /** @return true only the first time: a kill plays one reward burst however many rare items it left */
    public boolean claimRewardEffect() {
        return rewardEffectShown.compareAndSet(false, true);
    }

    private boolean isLootable(Char chr) {
        return chr != null && chr.isOnline() && chr.getField() == getField()
                && getField().getCharByID(chr.getId()) == chr;
    }

    /**
     * Horntail's parts (heads, hands, wings, legs, tail) and the invisible Horntail that holds the fight's HP and
     * loot: once every part of a fight is dead, Horntail dies too, even if the damage to the parts didn't add up to all
     * of its HP.
     */
    private static final int[][] HORNTAIL_PARTS = {
            // first part, last part, Horntail ids
            {BossConstants.NORMAL_HORNTAIL_HEAD_A, BossConstants.NORMAL_HORNTAIL_TAIL, BossConstants.HORNTAIL_NORMAL},
            {BossConstants.CHAOS_HORNTAIL_HEAD_A, BossConstants.CHAOS_HORNTAIL_TAIL, BossConstants.CHAOS_HORNTAIL,
                    BossConstants.HORNTAIL_HARD},
            {BossConstants.EASY_HORNTAIL_HEAD_A, BossConstants.EASY_HORNTAIL_TAIL, BossConstants.HORNTAIL_EASY},
    };

    private static int[] getHorntailFight(int templateId) {
        for (int[] fight : HORNTAIL_PARTS) {
            if (templateId >= fight[0] && templateId <= fight[1]) {
                return fight;
            }
        }
        return null;
    }

    private void killHorntailIfAllPartsDead() {
        int[] fight = getHorntailFight(getTemplateId());
        Field field = getField();
        if (fight == null || field == null) {
            return;
        }
        for (Mob mob : field.getMobs()) {
            if (mob != this && !mob.isDead() && mob.getTemplateId() >= fight[0] && mob.getTemplateId() <= fight[1]) {
                return; // a part is still alive
            }
        }
        for (Mob mob : new ArrayList<>(field.getMobs())) {
            for (int i = 2; i < fight.length; i++) {
                if (mob.getTemplateId() == fight[i] && !mob.isDead()) {
                    mob.setHp(0);
                    mob.die(true);
                }
            }
        }
    }

    public Map<Char, Long> getDamageDone() {
        return damageDone;
    }

    public void setDamageDone(Map<Char, Long> damageDone){
        this.damageDone = damageDone;
    }

    public long getDamageDone(Char chr) {
        return chr == null ? 0L : getDamageDone().getOrDefault(chr, 0L);
    }

    /**
     * Adds a damage amount to the given Char's current damage. Purely used for keeping track of total damage done by
     * a Char.
     *
     * @param chr    the Char the damage originates from
     * @param damage the damage done
     */
    public synchronized void addDamage(Char chr, long damage) {
        if (chr == null) {
            return;
        }
        chr = ChampionRaid.onScreen(chr);
        long cur = 0;
        if (getDamageDone().containsKey(chr)) {
            cur = getDamageDone().get(chr);
        }
        if (damage <= getHp()) {
            cur += damage;
        } else {
            cur += getHp();
        }
        getDamageDone().put(chr, cur);
        lastDamageDealer = chr;
        Instance run = getField() == null ? null : getField().getInstance();
        if (run != null && isBoss()) {
            run.addBossDamage(chr.getId(), Math.max(0, Math.min(damage, getHp())));
        }
    }

    /** Damage done by one character counts as another's from now on (a Champion Raid tag). */
    public synchronized void handOverDamage(Char from, Char to) {
        Long dealt = from == null || to == null || from == to ? null : getDamageDone().remove(from);
        if (dealt != null) {
            getDamageDone().merge(to, dealt, Long::sum);
        }
        if (lastDamageDealer == from && to != null) {
            lastDamageDealer = to;
        }
    }

    public void distributeExp() {
        boolean bossFightAdd = isBossFightAdd(); // no NX from a boss fight's adds
        long exp = BlueberryFarm.killExp(this, getForcedMobStat().getExp());
        long totalDamage = getDamageDone().values().stream().mapToLong(l -> l).sum();
        Map<Party, PartyDamageInfo> damagePercPerParty = new HashMap<>();
        for (Char chr : getDamageDone().keySet()) {
            double damagePerc = getDamageDone().getOrDefault(chr, 0L) / (double) Math.max(1, totalDamage);
            giveKillExp(chr, exp, damagePerc);
            countKillForGuild(chr);
            giveKillNx(chr, damagePerc, bossFightAdd);

            Party party = chr.getParty();
            if (party != null) {
                if (!damagePercPerParty.containsKey(party)) {
                    damagePercPerParty.put(party, new PartyDamageInfo(party, this));
                }
                damagePercPerParty.get(party).addDamageInfo(chr, damagePerc);
            }
        }

        for (PartyDamageInfo pdi : damagePercPerParty.values()) {
            pdi.distributeExp(getMostDamageChar());
        }
        onKilledForSystems();
    }

    /** One killer's share of the EXP and its bonuses (Burning Field, Treasure, guild, coupon, rune, death, Sprout). */
    private void giveKillExp(Char chr, long exp, double damagePerc) {
        int mobExpRate = chr.getCurrentLevelExpRate();
        long appliedExpPre = (long) (exp * damagePerc * mobExpRate);
        long appliedExpPost = appliedExpPre;
        boolean ignoreExpBuff = VipBooster.ignoresExpBuff(getTemplateId());
        ExpIncreaseInfo eei = ignoreExpBuff ? null : new ExpIncreaseInfo();

        // Burning Field
        if (!ignoreExpBuff && getField().getBurningFieldLevel() > 0) {
            // long: with the EXP curve's high multipliers a kill can be worth more than an int
            long burningFieldBonusExp = appliedExpPre * getField().getBonusExpByBurningFieldLevel() / 100;
            eei.setRestFieldBonusExp(Util.maxInt(burningFieldBonusExp)); // shown in the EXP message
            eei.setRestFieldExpRate(getField().getBonusExpByBurningFieldLevel());
            appliedExpPost += burningFieldBonusExp;
        }

        // + Exp% MobStats
        if (!ignoreExpBuff && getTemporaryStat().hasCurrentMobStat(MobStat.Treasure) && getTemporaryStat().getCurrentOptionsByMobStat(MobStat.Treasure).xOption > 0) { // xOption for Exp%
            int expIncrease = getTemporaryStat().getCurrentOptionsByMobStat(MobStat.Treasure).xOption;
            long mobStatBonusExp = ((appliedExpPre * expIncrease) / 100);
            eei.setBaseAddExp((int) mobStatBonusExp);
            appliedExpPost += mobStatBonusExp;
        }

        // the guild's Guild Expertise (+5% from normal monsters Lv. 101-200)
        int guildExpR = ignoreExpBuff ? 0 : GuildModule.getExpertiseExpR(chr,
                getForcedMobStat().getLevel(), isBoss());
        if (guildExpR > 0) {
            appliedExpPost += appliedExpPre * guildExpR / 100;
        }

        // 2x/3x EXP coupon (Cash tab, in its time window)
        int couponRate = ignoreExpBuff || BlueberryFarm.isFarm(getField()) ? 1 // no EXP buff effects there
                : RateCoupons.getRate(chr, RateCoupons.EXP);
        if (couponRate > 1) {
            long couponExp = appliedExpPre * (couponRate - 1);
            eei.setItemBonusExp(Util.maxInt(couponExp));
            appliedExpPost += couponExp;
        }

        // Rune anti-bot multi
        var runeCurseMulti = RuneStoneFieldModule.getRuneCurseMultiplier(chr, getField()) / 100D;
        appliedExpPost *= runeCurseMulti;

        if (runeCurseMulti < 1D) {
            getField().getRuneStone().showRuneCurseMessageToChr(chr);
        }

        // death debuff: hunting EXP -80%
        double deathFactor = DeathPenaltyModule.rateFactor(chr);
        if (deathFactor < 1D) {
            appliedExpPost = (long) (appliedExpPost * deathFactor);
            appliedExpPre = (long) (appliedExpPre * deathFactor);
        }

        // Sprout party bonus and rested EXP (new player help)
        if (!ignoreExpBuff) {
            eei.setLastHit(true);
            eei.setIncEXP(appliedExpPre);
            appliedExpPost += NewPlayerModule.getKillBonus(chr, appliedExpPost, eei);
        }
        if (appliedExpPost > 0) {
            chr.write(FieldPacket.closeUI(KILL_EXP_CLOSED_UI));
        }
        if (ignoreExpBuff) {
            chr.addExactExp(appliedExpPost, true);
        } else {
            chr.addExp(appliedExpPost, eei);
        }
        SixthJobQuest.onHuntExp(chr, appliedExpPost); // Arcane Stones
        HuntExpRecords.onHuntExp(chr, appliedExpPost); // quest records filled by hunting
    }

    private void countKillForGuild(Char chr) {
        boolean raidField = getField() != null && FieldConstants.isUnionRaidField(getField().getId());
        if (isBoss() && chr.getGuild() != null && !raidField) {
            GuildPointsModule.onBossKill(chr, this); // independent of EXP buffs
        }
        if (chr.getGuild() != null && !raidField) { // Legion raid mobs aren't hunting
            try {
                GuildMission.onMobKill(chr, this);
            } catch (Exception e) {
                log.error("Guild mission points failed", e);
            }
        }
    }

    private void giveKillNx(Char chr, double damagePerc, boolean bossFightAdd) {
        if (MobConstants.isBossClearNxMob(getTemplateId())
                || !bossFightAdd && Util.succeedProp(GameConstants.NX_DROP_CHANCE)) {
            double runeCurse = RuneStoneFieldModule.getRuneCurseMultiplier(chr, getField()) / 100D;
            int nx = (int) (damagePerc * getNxDropAmount() * runeCurse);
            if (nx <= 0 && getNxDropAmount() > 0 && damagePerc > 0 && runeCurse > 0) {
                nx = 1; // a part of a kill still gives at least 1 NX
            }
            chr.addNx(nx);
        }
    }

    /** The systems that count a kill, each on its own so one failing doesn't stop the rest. */
    private void onKilledForSystems() {
        // 5 Swordie Coins for each boss's first clear of the day
        SwordieCoinRewards.onMobKilled(this);
        try {
            BlueberryFarm.onMobKilled(this); // the harvest's waves and progress
        } catch (Exception e) {
            log.error("Blueberry Farm: kill of monster " + getTemplateId(), e);
        }
        try {
            ChallengerMissions.onMobKilled(this);
        } catch (Exception e) {
            log.error("Challenger World: missions for monster " + getTemplateId(), e);
        }
        try {
            ItemBurningPlus.onMobKilled(this); // its solo boss missions
        } catch (Exception e) {
            log.error("Item Burning Plus: boss mission for monster " + getTemplateId(), e);
        }
        try {
            ChallengerPass.onMobKilled(this); // pass points
        } catch (Exception e) {
            log.error("Challenger Pass: kill for monster " + getTemplateId(), e);
        }
        try {
            BurningExpress.onMobKilled(this); // daily attendance kills
        } catch (Exception e) {
            log.error("Burning Express: kill for monster " + getTemplateId(), e);
        }
        try {
            GenesisPassPlus.onMobKilled(this);
        } catch (Exception e) {
            log.error("Genesis Pass Plus: boss mission for monster " + getTemplateId(), e);
        }
        try {
            UltimaTraining.onMobKilled(this); // defence mission kills
        } catch (Exception e) {
            log.error("Operation Ultima: defence kill for monster " + getTemplateId(), e);
        }
        try {
            ShadowBounties.onMobKilled(this); // bounty coins of a solo boss clear
        } catch (Exception e) {
            log.error("Operation Ultima: bounty coins for monster " + getTemplateId(), e);
        }
        try {
            EtherionRelics.onMobKilled(this); // energy collection kills
        } catch (Exception e) {
            log.error("Operation Ultima: energy collection for monster " + getTemplateId(), e);
        }
        try {
            ShadowSupplies.onMobKilled(this); // supply drop gauge
        } catch (Exception e) {
            log.error("Operation Ultima: Shadow Supplies gauge for monster " + getTemplateId(), e);
        }
        try {
            net.swordie.ms.client.character.union.UnionArtifactModule.onMobKilled(this); // artifact hunting missions
        } catch (Exception e) {
            log.error("Union Artifact mob count failed", e);
        }
        try {
            net.swordie.ms.client.character.DailyGiftModule.onMobKilled(this); // the Daily Gift hunting goal
        } catch (Exception e) {
            log.error("Daily Gift mob count failed", e);
        }
        try {
            BossClearRecords.onMobKilled(this); // boss window and Contents Guide checks
        } catch (Exception e) {
            log.error("Boss clear records failed", e);
        }
        try {
            HardHillaMedals.onMobKilled(this); // Phoenix / Light of Azwan medals
        } catch (Exception e) {
            log.error("Hard Hilla medal records failed", e);
        }
        try {
            StoryBossRecords.onMobKilled(this); // story quests' boss records
        } catch (Exception e) {
            log.error("Story boss records failed for mob " + getTemplateId(), e);
        }
        try {
            QuanahBossMissions.onMobKilled(this);
        } catch (Exception e) {
            log.error("Quanah boss mission failed for mob " + getTemplateId(), e);
        }
        try {
            BossMileage.onMobKilled(this); // daily boss Reward Points
        } catch (Exception e) {
            log.error("Boss Reward Points failed for mob {} in field {}", getTemplateId(), getField() == null ? 0 : getField().getId(), e);
        }
        // event finds (Halloween ticket pieces, Secret Agent items) and kill counters
        net.swordie.ms.world.SeasonalEvents.onMobKilled(this);
        try {
            Char killer = getMostDamageChar();
            if (killer != null) {
                WinterCountdown.onMobKilled(killer, this);
            }
        } catch (Exception e) {
            log.error("Winter Countdown kill count failed for mob " + getTemplateId(), e);
        }
    }

    public Char getMostDamageChar() {
        Tuple<Char, Long> max = new Tuple<>(null, (long) -1);
        for (Map.Entry<Char, Long> entry : getDamageDone().entrySet()) {
            Char chr = entry.getKey();
            long damage = entry.getValue();
            // of two with the same damage, the one who dealt damage last
            if (damage > max.getRight() || damage == max.getRight() && chr == lastDamageDealer) {
                max.setLeft(chr);
                max.setRight(damage);
            }
        }
        return max.getLeft();
    }

    public MobSkill getAttackById(int attackID) {
        return Util.findWithPred(getMobInfo().getAttacks(), att -> att.getSkillIdx() == attackID);
    }

    /** The attack that leaves this mob skill as its disease (Mob.wz attack/N/disease and level), or null. */
    public MobSkill getAttackByDisease(int skillId, int slv) {
        return Util.findWithPred(getMobInfo().getAttacks(), att -> att.getDisease() == skillId && att.getLevel() == slv);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(getTemplateId(), getObjectId());
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof Mob) {
            Mob mob = (Mob) obj;
            return mob.getTemplateId() == getTemplateId() && mob.getObjectId() == getObjectId() && mob.getField().equals(getField());
        }
        return false;
    }

    public boolean isAlive() {
        return getHp() > 0;
    }

    public void reviveMob() {
        var revives = getMobInfo().getRevives();
        if (revives.size() > 0) {
            for (int reviveTemplateID : revives) {

                if (MobConstants.isDoNotReviveMob(reviveTemplateID)) {
                    continue;
                }

                Mob mob = MobData.getMobDeepCopyById(reviveTemplateID);
                if (mob == null) {
                    log.warn("Mob.java::reviveMob() | Could not find mob with template " + reviveTemplateID);
                    continue;
                }
                mob.setNotRespawnable(true);
                mob.setPosition(getPosition());

                mob = MobConstants.alterMobRevive(mob); // Slightly alter the mob revival based on mob's info.
                mob.setAppearType(MobConstants.reviveAppearType(getTemplateId(), reviveTemplateID));
                mob.setOption(getObjectId()); // with -3, GMS names the dead mob's object id

                getField().spawnLife(mob, null);
                mob.setAppearType(MobAppearType.REGEN);

                // game pls
                MobModule.afterMobSpawnByRevive(mob);
            }
        }
    }

    private Map<Integer, Long> getSkillCooldowns() {
        return skillCooldowns;
    }

    public boolean hasSkillOffCooldown(int skillID, int slv) {
        return System.currentTimeMillis() >= getSkillCooldowns().getOrDefault(skillID | (slv << 16), Long.MIN_VALUE);
    }

    public boolean hasAttackOffCooldown(int attackID) {
        return System.currentTimeMillis() >= getSkillCooldowns().getOrDefault(-attackID, Long.MIN_VALUE);
    }

    public void putSkillCooldown(int skillID, int slv, long nextUseableTime) {
        getSkillCooldowns().put(skillID | (slv << 16), nextUseableTime);
    }

    /** Keeps the later of the skill's current cooldown end and the given one. */
    public void extendSkillCooldown(int skillID, int slv, long nextUseableTime) {
        getSkillCooldowns().merge(skillID | (slv << 16), nextUseableTime, Math::max);
    }

    public void putAttackOnCooldown(int skillID, int delayForNextAttack) {
        getSkillCooldowns().put(-skillID, System.currentTimeMillis() + delayForNextAttack);
    }

    public boolean hasSkillDelayExpired() {
        return System.currentTimeMillis() > getNextPossibleSkillTime();
    }

    /**
     * Sets when a next skill can be used (in ms from current time).
     *
     * @param delay The delay until the next skill can be used
     */
    public void setSkillDelay(long delay) {
        setNextPossibleSkillTime(System.currentTimeMillis() + delay);
    }

    private long getNextPossibleSkillTime() {
        return nextPossibleSkillTime;
    }

    private void setNextPossibleSkillTime(long nextPossibleSkillTime) {
        this.nextPossibleSkillTime = nextPossibleSkillTime;
    }

    @Override
    public void broadcastSpawnPacket(Char onlyChar, EnterType enterType) {
        Char controller = getField().getLifeToControllers().get(this);
        if (onlyChar == null) {
            for (Char chr : getField().getCharsReadOnly()) {
                chr.write(MobPool.enterField(this, false));
                writeControl(chr, controller == chr);
                sendTriggerBlock(chr);
            }
        } else {
            onlyChar.write(MobPool.enterField(this, false));
            writeControl(onlyChar, controller == onlyChar);
            sendTriggerBlock(onlyChar);
        }
        shownToField = true;
    }

    private void sendTriggerBlock(Char chr) {
        if (hpTriggerBlockPercs != null) {
            chr.write(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(this)));
            switch (BossConstants.getWillPhase(getField().getId())) {
                case 1:
                    chr.write(WillFieldPacket.willTriggerBlockP1(hpTriggerBlockPercs, Collections.singletonList(getTemplateId())));
                    break;
                case 2:
                    chr.write(WillFieldPacket.willTriggerBlockP2(hpTriggerBlockPercs));
                    break;
            }
        }
    }

    public List<MobSkill> getEliteSkills() {
        return eliteSkills;
    }

    public void addEliteSkill(int skillID, int skillLevel) {
        MobSkill ms = new MobSkill();
        ms.setSkillIdx(-1);
        ms.setSkillID(skillID);
        ms.setLevel(skillLevel);
        getEliteSkills().add(ms);
    }

    public List<MobSkill> getSkillDelays() {
        return skillDelays;
    }

    public boolean isInAttack() {
        return inAttack;
    }

    public void setInAttack(boolean inAttack) {
        this.inAttack = inAttack;
    }

    public void killedByChar(Char chr, AttackInfo attackInfo) {
        // Combo Counter per Kill
        chr.comboKillLogic(this);
        chr.getSpecialNode().onKill(chr);

        // Any special skills
        chr.getJobHandler().handleMobDeath(attackInfo, this);

        // Random portal spawn: is channel field, is not on cd, has min mob level, and field has no portal already
        chr.trySpawnRandomPortal();

        if (CustomConstants.LIE_DETECTOR_ENABLED) {
            chr.tryDoLieDetection();
        }
    }

    public List<EscortDest> getEscortDest() {
        return escortDest;
    }

    public void addEscortDest(int destPosX, int destPosY, int attr) {
        addEscortDest(destPosX, destPosY, attr, 0, 0);
    }

    public void addEscortDest(int destPosX, int destPosY, int attr, int mass, int stopDuration) {
        escortDest.add(new EscortDest(destPosX, destPosY, attr, mass, stopDuration));
    }

    public int getCurrentDestIndex() {
        return currentDestIndex;
    }

    public void setCurrentDestIndex(int currentDestIndex) {
        this.currentDestIndex = currentDestIndex;
    }

    public int getEscortStopDuration() {
        return escortStopDuration;
    }

    public void setEscortStopDuration(int escortStopDuration) {
        this.escortStopDuration = escortStopDuration;
    }

    public void clearEscortDest() {
        escortDest = new ArrayList<>();
    }

    public void escortFullPath(int oldAttr) {
        getField().broadcastPacket(MobPool.escortFullPath(this, oldAttr, false));
    }

    public boolean isFinishedEscort() {
        return escortDest.size() == 0;
    }

    @Override
    public void notifyControllerChange(Char controller) {
        for (Char chr : getField().getChars()) {
            writeControl(chr, controller == chr);
        }
    }

    /** GMS: the control grant comes right after MOB_NEXT_TARGET_FROM_SVR with the controller as the target. */
    private void writeControl(Char chr, boolean isController) {
        if (isController) {
            chr.write(MobPool.nextTargetFromSvr(getObjectId(), chr.getId()));
        }
        if (!walkedByServer) {
            chr.write(MobPool.changeController(this, false, isController));
        }
    }

    @Override
    public void onFieldEnter() {
        super.onFieldEnter();

        var removeAfter = getMobInfo().getRemoveAfter();
        if (removeAfter > 0) {
            Field spawnField = getField();
            EventManager.addEvent(() -> {
                if (isAlive() && getField() == spawnField) {
                    expire();
                }
            }, expireDelayMs(removeAfter, System.currentTimeMillis()), TimeUnit.MILLISECONDS);
        }
    }

    // init blocks the client reads only for its own lists of mobs
    private static final Set<Integer> BANBAN_BOSSES = Set.of(BossConstants.VON_BON_CHAOS, BossConstants.VON_BON_NORMAL,
            BANBAN_CLIENT_ONLY);
    private static final Supplier<Map<Integer, Integer>> GAUGE_LENGTHS = DataTable.cached("mob-gauge", t -> {
        Map<Integer, Integer> m = new HashMap<>();
        for (var r : t.rows()) {
            m.put(r.i("mob"), r.i("gauge"));
        }
        return m;
    });

    private static final Supplier<Map<Integer, Integer>> HP_INDICATOR_STEPS = DataTable.cached("mob-hp-indicator", t -> {
        Map<Integer, Integer> m = new HashMap<>();
        for (var r : t.rows()) {
            m.put(r.i("mob"), r.i("steps"));
        }
        return m;
    });

    /** The steps MOB_HP_INDICATOR counts this template's full HP in (mob-hp-indicator.tsv); whole percents otherwise. */
    public static int hpIndicatorSteps(int templateId) {
        return HP_INDICATOR_STEPS.get().getOrDefault(templateId, FULL_HP_PERCENT);
    }

    /** The HP gauge layers GMS sends in this template's init (mob-gauge.tsv); 0 when it sends none. */
    public static int gaugeLength(int templateId) {
        return GAUGE_LENGTHS.get().getOrDefault(templateId, 0);
    }

    /** The client scales the template's max HP by this percent; GMS always sends 100 (unchanged). */
    private static final int INIT_MAX_HP_PERCENT = 100;
    /** No Monster Carnival team. */
    private static final byte NO_CARNIVAL_TEAM = -1;
    /** The client starts an after-attack only when afterAttack >= 0 and currentAction > 0; GMS sends these with it. */
    private static final int NO_AFTER_ATTACK_ARG = -1;
    private static final byte NO_AFTER_ATTACK_FLAG = 0;

    public void encodeInit(OutPacket outPacket) {
        if (getCurFoodhold() == null) {
            setCurFoodhold(getField().findFootHoldBelow(getPosition()));
            if (getCurFoodhold() == null) {
                setCurFoodhold(getField().getInfo().getFootholdById(0));
            }
            if (getHomeFoothold() == null) {
                setHomeFoothold(getCurFoodhold());
            }
        }
        Char controller = getField() == null ? null : getField().getLifeToControllers().get(this);
        encodeInit(outPacket, getMobInfo(), controller == null ? 0 : controller.getId());
    }

    /** CMob::Init (v271 client 0x143b75e90), field by field. */
    void encodeInit(OutPacket outPacket, MobInfo mobInfo, int controllerId) {
        outPacket.encodePosition(getPosition());
        outPacket.encodeByte(getMoveAction());
        int tid = getTemplateId();
        if (BANBAN_BOSSES.contains(tid)) {
            outPacket.encodeByte(false); // true: the client puts the boss in action 51 on entry
        }
        outPacket.encodeShort(getCurFoodhold() == null ? -1 : getCurFoodhold().getId());
        outPacket.encodeShort(getHomeFoothold() == null ? -1 : getHomeFoothold().getId());
        outPacket.encodeByte(MobEnterTags.targetsController(tid));
        byte appearType = getAppearType();
        outPacket.encodeByte(appearType);
        if (MobAppearType.hasOption(appearType)) {
            outPacket.encodeInt(getOption());
        }
        outPacket.encodeByte(NO_CARNIVAL_TEAM);
        outPacket.encodeInt(INIT_MAX_HP_PERCENT); // not the scale: that comes after the after-attack block
        outPacket.encodeLong(getHp());
        outPacket.encodeInt(getEffectItemID());

        if (mobInfo.isPatrolMob()) {
            outPacket.encodeInt(getPosition().getX() - mobInfo.getRange());
            outPacket.encodeInt(getPosition().getX() + mobInfo.getRange());
            outPacket.encodeInt(mobInfo.getDetectX());
            outPacket.encodeInt(mobInfo.getSenseX());
        }

        outPacket.encodeInt(0);
        outPacket.encodeInt(getCurZoneDataType()); // 272 GMS: the value of the last CHANGE_MOB_ZONE
        outPacket.encodeInt(getPhase());
        outPacket.encodeInt(getRefImgMobID());
        outPacket.encodeInt(getAfterAttack());
        outPacket.encodeInt(getCurrentAction());
        outPacket.encodeInt(NO_AFTER_ATTACK_ARG);
        outPacket.encodeByte(NO_AFTER_ATTACK_FLAG);
        outPacket.encodeByte(false); // true: int
        outPacket.encodeByte(false);
        outPacket.encodeInt(0); // list of (int, int)
        outPacket.encodeInt(getScale()); // percent; the client resizes the mob when it isn't 100
        outPacket.encodeInt(getEliteGrade());
        if (getEliteGrade() >= 0) {
            outPacket.encodeInt(getEliteSkills().size());
            for (MobSkill skill : getEliteSkills()) {
                outPacket.encodeInt(skill.getSkillID());
                outPacket.encodeInt(skill.getLevel());
            }
            outPacket.encodeInt(getEliteType()); // 1 normal, 3 elite boss probably
        }
        ShootingMoveStat sms = getShootingMoveStat();
        outPacket.encodeByte(sms != null);
        if (sms != null) {
            sms.encode(outPacket);
        }
        // v271 (and v265) read one list count here (B4, 5-int records; client 0x140d46640), then the pair list below
        outPacket.encodeInt(0);
        if (tid == BossConstants.DEMIAN_HARD_TEMPLATE_ID_2 || tid == BossConstants.DEMIAN_NORMAL_TEMPLATE_ID_2) {
            // links to the flying sword
            List<Integer> swords = new ArrayList<>();
            for (Mob m : getField().getMobs()) {
                if (m.getTemplateId() == BossConstants.DEMIAN_SHADOW_ZONE) {
                    swords.add(m.getObjectId());
                }
            }
            outPacket.encodeInt(swords.size());
            for (int objectId : swords) {
                outPacket.encodeInt(RelMobZoneType.SHADOW_ZONE.getVal());
                outPacket.encodeInt(objectId);
            }
        } else {
            outPacket.encodeInt(0);
        }
        outPacket.encodeByte(0); // true: 120-byte buffer
        outPacket.encodeString("");
        if (mobInfo.isTargetFromSvr()) {
            outPacket.encodeInt(getTargetUserIdFromServer());
        }
        outPacket.encodeInt(0); // CMob::OnAttackBlock
        outPacket.encodeByte(0);
        outPacket.encodeByte(0);
        outPacket.encodeInt(0);

        int gaugeLength = gaugeLength(tid);
        outPacket.encodeInt(gaugeLength > 0 ? 1 : 0);
        if (gaugeLength > 0) {
            outPacket.encodeInt(gaugeLength);
        }
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0); // int list
        outPacket.encodeInt(controllerId);
        outPacket.encodeLong(0); // v272 reads a long after the controller (0x143f98ca2)
        outPacket.encodeInt(0); // v271: one int here (v265 two; client 0x143b75e90)
        outPacket.encodeShort(0);
        if (BossConstants.isLotusV265PhaseOneMob(tid)) {
            outPacket.encodeArr(new byte[14]);
        }
        Map<String, Integer> hitParts = mobInfo.getHitParts();
        if (!hitParts.isEmpty()) {
            outPacket.encodeByte(hitParts.size());
            for (Map.Entry<String, Integer> part : hitParts.entrySet()) {
                outPacket.encodeString(part.getKey());
                outPacket.encodeByte(0); // GMS sends 0 here for every part
                outPacket.encodeInt(Math.max(0, part.getValue()));
            }
        }
        // info/ex mobs (not skeleton) use a mob class (v265 ctor 0x141be1c40, v271 0x141fd0ff0) that reads 4 4 4 1 after
        // the base init; v271 then reads a flag byte and a position (B8, read either way), then 1 [record]; 272 reads one
        // more int after it (0x14233fd95)
        if (mobInfo.isEx() && !mobInfo.isSkeleton() && tid != BossConstants.URSUS_TEMPLATE_ID) {
            outPacket.encodeInt(0);
            outPacket.encodeInt(0);
            outPacket.encodeInt(0);
            outPacket.encodeByte(0);
            outPacket.encodeByte(0);
            outPacket.encodeInt(0);
            outPacket.encodeInt(0);
            outPacket.encodeByte(0); // no record
            outPacket.encodeInt(0);
        }
    }

    /**
     * @return the NX this monster gives for one kill (split between the attackers by damage): at most
     * {@link ServerRates#getMaxNxPerKill()}, at least 1, by level (see {@link MobConstants#getNxPerKill}); a boss
     * clear gives up to {@link MobConstants#MAX_BOSS_NX_PER_KILL} (see {@link MobConstants#getBossClearNx})
     */
    public int getNxDropAmount() {
        if (getTemplateId() == MobConstants.FAKE_STRAW_SCARECROW) {
            return 0;
        }
        if (MobConstants.isBossClearNxMob(getTemplateId())) {
            return MobConstants.getBossClearNx(getForcedMobStat().getLevel(), ServerRates.getNxRate());
        }
        return MobConstants.getNxPerKill(getForcedMobStat().getLevel(), isBoss(), ServerRates.getNxRate(),
                ServerRates.getMaxNxPerKill());
    }

    public void handleDamageReflect(Char chr, int skillID, long totalDamage, boolean isMagicAttack) {
        MobTemporaryStat mts = getTemporaryStat();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        boolean hasIgnoreCounterCts =
                tsm.hasStat(CharacterTemporaryStat.IgnoreAllCounter)
                        || tsm.hasStat(CharacterTemporaryStat.IgnoreAllImmune)
                        || tsm.hasStat(CharacterTemporaryStat.Invincible);
        boolean ignoreCounter = hasIgnoreCounterCts || SkillConstants.isIgnoreDRSkill(skillID);
        if (hasDamageReflect() && !ignoreCounter) {
            // DR is always P and M
            // nOption = % of hp, mOption = chance to reflect
            Option o;
            if (isMagicAttack) {
                o = mts.getCurrentOptionsByMobStat(MobStat.MCounter);
            } else {
                o = mts.getCurrentOptionsByMobStat(MobStat.PCounter);
            }
            if (o != null) {
                int damage = o.nOption;
                int prop = o.mOption;
                if (prop >= 100 || Util.succeedProp(prop)) {
                    int hpDamage = damage;
                    chr.damage(hpDamage);
                    getField().broadcastPacket(UserPacket.userHitByCounter(chr.getId(), hpDamage));
                }
            }
        }
    }

    public void applyHitDiseaseToPlayer(Char chr, MobSkill mobSkill) {
        if (mobSkill != null && mobSkill.getDisease() != 0) {
            MobSkillModule.applyEffect(chr, mobSkill);
        }
    }

    public Mob getOriginMob() {
        if (getTemporaryStat().hasCurrentMobStat(MobStat.SeperateSoulC)) {
            return (Mob) getField().getLifeByObjectID(getTemporaryStat().getCurrentOptionsByMobStat(MobStat.SeperateSoulC).rOption);
        }
        return null;
    }

    public Mob getCopyMob() {
        if (getTemporaryStat().hasCurrentMobStat(MobStat.SeperateSoulP)) {
            return (Mob) getField().getLifeByObjectID(getTemporaryStat().getCurrentOptionsByMobStat(MobStat.SeperateSoulP).rOption);
        }
        return null;
    }

    public MobSkill getRandomAvailableSkill() {
        if (isBlockEverything() || !Util.succeedProp(GameConstants.MOB_SKILL_CHANCE)) {
            return null;
        }

        List<MobSkill> list = new ArrayList<>();
        for (MobSkill ms : getSkills()) {
            if (canUseSkill(ms)) {
                list.add(ms);
            }
        }
        return Util.getRandomFromCollection(list);
    }

    public boolean canUseSkill(MobSkill ms) {
        // Gloom's area force and laser beam are cast by its helper after the eye opens, never picked at random
        boolean gloomHelperSkill = ms.isOnlyOtherSkill()
                && (getTemplateId() == BossConstants.GLOOM || getTemplateId() == BossConstants.GLOOM_HARD);
        return (MobConstants.isZakumArm(getTemplateId()) || MobConstants.isZakumBody(getTemplateId()) || !ms.isOnlyFsm())
                && !gloomHelperSkill
                && isSkillReady(ms);
    }

    /** The skill level is in the data, not blocked, off cooldown, and the mob's HP is in the skill's range. */
    public boolean isSkillReady(MobSkill ms) {
        MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(ms.getSkillID(), ms.getLevel());
        if (msi == null) {
            // the mob lists a skill level that Skill.wz/MobSkill.img doesn't have (e.g. Hekaton's 207 level 5)
            return false;
        }
        int reqHp = msi.getSkillStatIntValue(MobSkillStat.hp);
        int minHp = msi.getSkillStatIntValue(MobSkillStat.minHP);
        return isSkillFree(ms)
                && (reqHp == 0 || getHpPerc() <= reqHp)
                && getHpPerc() >= minHp;
    }

    /** Not blocked and off cooldown. */
    public boolean isSkillFree(MobSkill ms) {
        return !isBlockedSkill(ms) && hasSkillOffCooldown(ms.getSkillID(), ms.getLevel());
    }

    public int getMobSpawnerId() {
        return mobSpawnerId;
    }

    public void setMobSpawnerId(int mobSpawnerId) {
        this.mobSpawnerId = mobSpawnerId;
    }

    public void teleport(int xPos, int yPos) {
        Rect possibleRect = getPosition().getRectAround(new Rect(-xPos, -yPos, xPos, yPos));
        setPosition(new Position(Util.getRandom(possibleRect.getLeft(), possibleRect.getRight()),
                Util.getRandom(possibleRect.getTop(), possibleRect.getBottom())));
        getField().broadcastPacket(MobPool.teleportRequest(this, 2, getPosition()));
    }

    public void teleport(Position position, int skillAfter) {
        setPosition(position);
        getField().broadcastPacket(MobPool.teleportRequest(this, skillAfter, getPosition()));
    }

    /** Buffed channels: HP (and attack, by its square root) and EXP by their own multipliers. */
    public void buff(double hpMulti, double expMulti) {
        if (MobConstants.isCantBuffMob(templateId)) {
            return;
        }
        ForcedMobStat fms = getForcedMobStat();
        setMaxHp((long) (getMaxHp() * hpMulti));
        setHp((long) (getHp() * hpMulti));
        fms.setExp((long) (fms.getExp() * expMulti));
        setPad((int) (getPad() + Math.sqrt(hpMulti)));
        setMad((int) (getMad() + Math.sqrt(hpMulti)));
        setBuffed(true);
    }

    public void buff(double multi) {
        if(MobConstants.isCantBuffMob(templateId)) {return;}
        ForcedMobStat fms = getForcedMobStat();
        setMaxHp((long) (getMaxHp() * multi));
        setHp((long) (getHp() * multi));
        fms.setExp((long) (fms.getExp() * multi));
        setPad((int) (getPad() + Math.sqrt(multi)));
        setMad((int) (getMad() + Math.sqrt(multi)));
        setBuffed(true);
    }

    public int getAttackCooldown() {
        return attackCooldown;
    }

    public void setAttackCooldown(int attackCooldown) {
        this.attackCooldown = attackCooldown;
    }

    /**
     * Sets the amount of time before this mob can summon an "afterdead" summon (like Queen).
     *
     * @param nextSummonPossible amount of seconds until next possible summon
     */
    public void setNextSummonPossible(int nextSummonPossible) {
        this.nextSummonPossible = System.currentTimeMillis() + nextSummonPossible * 1000;
    }

    public boolean canResummon() {
        return nextSummonPossible <= System.currentTimeMillis();
    }

    public Map<String, Object> getProperties() {
        return properties;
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

    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }

    public void setBroadcastLeaveField(boolean broadcastLeaveField) {
        this.broadcastLeaveField = broadcastLeaveField;
    }

    public boolean isBroadcastLeaveField() {
        return broadcastLeaveField;
    }

    public List<AppearingFoothold> getAppearingFootholds() {
        return appearingFootholds;
    }

    public void addAppearingFoothold(AppearingFoothold afh) {
        getAppearingFootholds().add(afh);
    }

    public List<Rect> getPurpleAttacks() {
        return purpleAttacks;
    }

    public void setPurpleAttacks(List<Rect> purpleAttacks) {
        this.purpleAttacks = purpleAttacks;
    }

    public void addPurpleAttack(Rect rect) {
        getPurpleAttacks().add(rect);
    }

    public void setBuffed(boolean buffed) {
        this.buffed = buffed;
    }

    public boolean isBuffed() {
        return buffed;
    }

    public DropInfo generateMesoDrop() {
        // the meso drop used the old NX amount as its base (always 2 unless the monster gave no NX at all)
        int baseMoney = MobConstants.getBaseNxDropAmount(this) > 0 ? 2 : 0;

        var drop = new DropInfo(GameConstants.MAX_DROP_CHANCE,
                GameConstants.MIN_MONEY_MULT * baseMoney,
                GameConstants.maxMesoDrop(baseMoney)
        );
        drop.generateNextDrop();

        return drop;
    }

    /** Mob.wz selfDestruction/removeAfter in ms, or 0 when the mob has none. */
    public long selfDestructionDelayMs() {
        MobInfo info = getMobInfo();
        return info == null || !info.isSelfDestruction() ? 0
                : TimeUnit.SECONDS.toMillis(Math.max(0, info.getSelfDestructionAfter()));
    }

    public void setSelfDestructionTimer() {
        int timeToSelfDestruct = getMobInfo().getSelfDestructionAfter();
        if (timeToSelfDestruct > 0) {
            EventManager.addEvent(() -> selfDestruct(), timeToSelfDestruct, TimeUnit.SECONDS);
        }
    }

    public void disappear() {
        getField().removeLife(getObjectId());
        getField().broadcastPacket(MobPool.leaveField(getObjectId(), DeathType.DISAPPEAR));

    }

    public synchronized void selfDestruct() {
        int action = Math.abs(getMobInfo().getSelfDestructionAction());
        selfDestruct(action < DeathType.values().length ? DeathType.values()[action] : DeathType.EXPLODE);
    }

    /** Leaves the field the way given; a self-destruct the client reports leaves with {@link DeathType#EXPLODE}. */
    public synchronized void selfDestruct(DeathType deathType) {
        if (dead) {
            return;
        }
        dead = true;
        Field field = getField();
        field.removeLife(getObjectId());
        field.broadcastPacket(MobPool.leaveField(getObjectId(), deathType));
        Events.onMobDeath(field, this); // the instance's stage checks see it go (no death scripts, rewards or cooldowns)
    }

    /**
     * A mob whose time ran out (Mob.wz info/removeAfter) leaves the field like a dead mob, but nobody gets EXP, drops
     * or quest kills for it. Death scripts and field clear scripts still run.
     */
    public synchronized void expire() {
        if (dead) {
            return;
        }
        Field field = getField();
        if (field == null || !field.getMobs().contains(this)) {
            return; // already gone (the field was reset or the instance closed)
        }
        dead = true;
        Char controller = field.getLifeToControllers().get(this);
        field.removeLife(getObjectId());
        Mob copy = getCopyMob();
        if (copy != null) {
            copy.die(false);
        }
        getTemporaryStat().removeAllMobStats(false);
        // GMS v272: the controller loses the mob first and no HP bar goes out; then the revives, then the leave
        if (controller != null && !walkedByServer) {
            controller.write(MobPool.changeController(this, false, false));
        }
        // the revived mob (appearType -3) names this mob's object id, so it spawns before this one leaves, as in die()
        // (Papulatus's core 8500000/10/20, Von Leon and Arkarium's entrance forms: removeAfter, then revive)
        reviveMob();
        field.broadcastPacket(MobPool.leaveField(getObjectId(), DeathType.ANIMATION_DEATH));
        field.onMobDeath(this);
        clear();
    }

    /**
     * When a mob with Mob.wz removeAfter goes: GMS v272 checks it once a second, so it leaves at the first whole second
     * after its time is up (1.1 to 2.0 s for removeAfter 1, 5.6 s for 5, 10.5 s for 10).
     */
    static long expireDelayMs(int removeAfterSec, long now) {
        long due = now + removeAfterSec * 1000L;
        return removeAfterSec * 1000L + (EXPIRE_TICK_MS - due % EXPIRE_TICK_MS);
    }

    /** False when this summonOnce skill was already cast by this mob. */
    public boolean markSummonOnce(int skillId, int level) {
        return summonedOnce.add(skillId * 1000 + level);
    }

    private Set<MobSkill> getBlockedSkills() {
        return blockedSkills;
    }

    public void addBlockedSkill(MobSkill ms) {
        if (ms != null) {
            getBlockedSkills().add(ms);
        }
    }

    public void removeBlockedSkill(MobSkill ms) {
        if (ms != null) {
            getBlockedSkills().remove(ms);
        }
        getField().broadcastPacket(MobPool.mobAttackBlock(this, getBlockedAttacks()));
    }

    private Set<Integer> getBlockedAttacks() {return blockedAttacks;}

    public void addBlockedAttack(int attackID){
        getBlockedAttacks().add(attackID);

        getField().broadcastPacket(MobPool.mobAttackBlock(this, getBlockedAttacks()));
    }

    /** Replaces the attacks (Mob.wz info/attack index) the mob's controller may not pick and sends the list once. */
    public void setBlockedAttacks(Collection<Integer> attackIds) {
        getBlockedAttacks().clear();
        getBlockedAttacks().addAll(attackIds);
        if (getField() != null) {
            getField().broadcastPacket(MobPool.mobAttackBlock(this, getBlockedAttacks()));
        }
    }

    public void removeBlockedAttack(int attackID){
        getBlockedAttacks().remove(attackID);
        getField().broadcastPacket(MobPool.mobAttackBlock(this, getBlockedAttacks()));
    }

    public void addBlockedSkill(MobSkillID mobSkillID, int slv) {
        addBlockedSkill(getSkillByMobSkillInfo(mobSkillID.getVal(), slv));
    }

    public void removeBlockedSkill(MobSkillID mobSkillID, int slv) {
        removeBlockedSkill(getSkillByMobSkillInfo(mobSkillID.getVal(), slv));
    }

    public boolean isBlockedSkill(MobSkill ms) {
        return getBlockedSkills().stream().anyMatch(m -> m.getLevel() == ms.getLevel() && m.getSkillID() == ms.getSkillID());
    }

    private Set<Integer> getSpawnedMobs() {
        if (spawnedMobs == null) {
            spawnedMobs = new HashSet<>();
        }
        return spawnedMobs;
    }

    public void addSpawnedMob(int mobId) {
        getSpawnedMobs().add(mobId);
    }

    public boolean hasSpawnedMob(int mobId) {
        return getSpawnedMobs().contains(mobId);
    }

    public void removeSpawnedMob(int mobId) {
        getSpawnedMobs().remove(mobId);
    }

    public void setReflectTime(long reflectTime) {
        this.reflectTime = reflectTime;
    }

    public long getReflectTime() {
        return reflectTime;
    }

    public boolean hasDamageReflect() {
        var mts = getTemporaryStat();
        var hasCounterStat = mts.hasCurrentMobStat(MobStat.PCounter) || mts.hasCurrentMobStat(MobStat.MCounter);
        return hasCounterStat && System.currentTimeMillis() > getReflectTime() + DR_REACTION_TIME;
    }

    public void clearCharInfo() {
        getDamageDone().clear();
    }

    public void addSkillDelayRects(int msId, int slv, List<Rect> skillDelayRects) {
        getSkillDelayRects().put(new Tuple<>(msId, slv), skillDelayRects);
    }

    private Map<Tuple<Integer, Integer>, List<Rect>> getSkillDelayRects() {
        if (skillDelayRects == null) {
            skillDelayRects = new HashMap<>();
        }
        return skillDelayRects;
    }

    public List<Rect> getSkillDelayRects(MobSkillID msID, int slv) {
        return getSkillDelayRects().get(new Tuple<>(msID.getVal(), slv));
    }

    public boolean isSplit() {
        return split;
    }

    /** GMS sends no HP tag with HP for a Mob.wz info/HPgaugeHide mob, only its end tag at the death (hidesHpTag). */
    public boolean hasHpTag() {
        MobInfo mobInfo = getMobInfo();
        return mobInfo != null && mobInfo.isBoss() && mobInfo.getHpTagColor() != 0 && !mobInfo.isHPgaugeHide();
    }

    public boolean hidesHpTag() {
        MobInfo mobInfo = getMobInfo();
        return mobInfo != null && mobInfo.isHPgaugeHide() && mobInfo.getHpTagColor() != 0;
    }

    public Mob getHpTagFace() {
        Mob face = hpTagFace;
        return face != null ? face : this;
    }

    public void setHpTagFace(Mob face) {
        hpTagFace = face;
    }

    public void setHpTagSelfToo(boolean selfToo) {
        hpTagSelfToo = selfToo;
    }

    private boolean tagsSelfToo() {
        return hpTagSelfToo && getHpTagFace() != this && hasHpTag();
    }

    /** The boss bar under the face's id, then (for a holder the client has) under its own, as GMS orders them. */
    public List<FieldEffect> hpTags() {
        List<FieldEffect> tags = new ArrayList<>(2);
        tags.add(FieldEffect.mobHPTagFieldEffect(this));
        if (tagsSelfToo()) {
            tags.add(FieldEffect.mobHPTagFieldEffect(this, this));
        }
        return tags;
    }

    public void broadcastHpTags() {
        broadcastHpTags(getField());
    }

    public void broadcastHpTags(Field f) {
        if (f == null) {
            return;
        }
        for (FieldEffect tag : hpTags()) {
            f.broadcastPacket(FieldPacket.fieldEffect(tag));
        }
    }

    /** The mob whose HP this one uses (Mob.wz HpLinkMob): hits on this mob go to it. */
    public Mob getHpLinkMob() {
        return hpLinkMob;
    }

    public void setHpLinkMob(Mob hpLinkMob) {
        this.hpLinkMob = hpLinkMob;
    }

    public void setSplit(boolean split) {
        this.split = split;
    }

    public int getOption() {
        return option;
    }

    public void setOption(int option) {
        this.option = option;
    }

    public int getEffectItemID() {
        return effectItemID;
    }

    public void setEffectItemID(int effectItemID) {
        this.effectItemID = effectItemID;
    }

    public int getPhase() {
        return phase;
    }

    public void setPhase(int phase) {
        this.phase = phase;
    }

    public int getCurZoneDataType() {
        return curZoneDataType;
    }

    public void setCurZoneDataType(int curZoneDataType) {
        this.curZoneDataType = curZoneDataType;
    }

    public int getRefImgMobID() {
        return refImgMobID;
    }

    public void setRefImgMobID(int refImgMobID) {
        this.refImgMobID = refImgMobID;
    }

    public int getLifeReleaseOwnerAID() {
        return lifeReleaseOwnerAID;
    }

    public void setLifeReleaseOwnerAID(int lifeReleaseOwnerAID) {
        this.lifeReleaseOwnerAID = lifeReleaseOwnerAID;
    }

    public String getLifeReleaseOwnerName() {
        return lifeReleaseOwnerName;
    }

    public void setLifeReleaseOwnerName(String lifeReleaseOwnerName) {
        this.lifeReleaseOwnerName = lifeReleaseOwnerName;
    }

    public String getLifeReleaseMobName() {
        return lifeReleaseMobName;
    }

    public void setLifeReleaseMobName(String lifeReleaseMobName) {
        this.lifeReleaseMobName = lifeReleaseMobName;
    }

    public void setSummonEffect(int summonEffect) {
        this.summonEffect = summonEffect;
    }

    public int getSummonEffect() {
        return summonEffect;
    }

    public List<MobSkill> getSkills() {
        var mobInfo = getMobInfo();
        var skills = new ArrayList<MobSkill>();
        if (mobInfo.getSkills() != null) {
            skills.addAll(mobInfo.getSkills());
        }
        skills.addAll(getEliteSkills());
        return skills;
    }

    public boolean isBoss() {
        return getMobInfo().isBoss();
    }

    public boolean isElite() {
        return getEliteGrade() >= 0;
    }

    /**
     * @return whether this monster is part of a boss fight without being the boss or its reward: a non-boss monster in
     * a boss instance once a boss has appeared there (Horntail's wyverns, Pink Bean's minions, ...), or in the Gollux
     * maps. These drop only what their own drop table has for them (e.g. Gollux Pennies, teleport rocks), and no
     * mesos, NX, Medals of Honor or generic items. Area bosses in normal maps don't count: those maps aren't instances.
     */
    public boolean isBossFightAdd() {
        Field f = getField();
        if (f == null || MobConstants.isBossClearNxMob(getTemplateId())) {
            return false;
        }
        // in Gollux's maps everything but Gollux himself is trash, boss flag or not (the leg, torso and arm maps' cores
        // and guards are flagged as bosses in Mob.wz)
        if (BossConstants.isGolluxFightField(f.getId())) {
            return !BossConstants.isGolluxPart(getTemplateId());
        }
        if (isBoss()) {
            return false;
        }
        var instance = f.getInstance();
        if (instance != null && instance.isBossRun()) {
            return true; // from the boss entry on (Hilla's corridors)
        }
        // a map the boss sends players to isn't always one of the run's own fields (e.g. Cygnus); it counts when the
        // players fighting here are on a boss run
        for (var c : getDamageDone().keySet()) {
            var ci = c.getInstance();
            if (ci != null && ci.isBossRun()) {
                return true;
            }
        }
        return false;
    }

    public MobSkill getSkillByMobSkillInfo(MobSkillInfo mobSkill) {
        return getSkillByMobSkillInfo(mobSkill.getSkillId(), mobSkill.getLevel());
    }

    public MobSkill getSkillByMobSkillInfo(int id, int slv) {
        return getSkills().stream()
                .filter(ms -> ms.getSkillID() == id && ms.getLevel() == slv)
                .findFirst().orElse(null);
    }

    public MobSkill findPrepareSkill(MobSkillAttackInfo msai) {
        var mobSkillId = msai.skillID;
        var mobSkillSlv = msai.slv;

        var preparedSkill = getPreparedSkill();
        if (preparedSkill == null) {
            return null;
        }

        return mobSkillId == preparedSkill.getSkillID() && mobSkillSlv == preparedSkill.getLevel()
                ? preparedSkill
                : null;
    }

    public void setForcedSkill(MobSkill forcedSkill) {
        this.forcedSkill = forcedSkill;
    }

    public MobSkill getForcedSkill() {
        return forcedSkill;
    }

    public void setForcedSkill(int level, int slv) {
        var skill = getSkillByMobSkillInfo(level, slv);
        if (skill != null) {
            setForcedSkill(skill);
        }
    }

    /** The HP % this mob can't be hit below until its test is passed (Will), -1 when none. */
    public int getNextHpTriggerBlockPerc() {
        var percs = hpTriggerBlockPercs;
        Integer next = percs == null ? null : percs.peek();
        return next == null ? -1 : next;
    }

    /** Whether the HP sits on the next trigger block, where hits stop taking HP until the test is passed (Will). */
    public boolean isAtHpTriggerBlock() {
        int block = getNextHpTriggerBlockPerc();
        return block >= 0 && getHp() <= (long) (getMaxHp() * (block / 100D));
    }

    public boolean isBlockEverything() {
        return isBlockEverything;
    }

    public void setBlockEverything(boolean blockEverything) {
        isBlockEverything = blockEverything;
    }

    public boolean isBlockAttack() {
        return isBlockAttack;
    }

    public void setBlockAttack(boolean blockAttack) {
        isBlockAttack = blockAttack;
    }

    public void clear() {
        clearCharInfo();
        getTemporaryStat().clear();
    }

    public void update() {
        getTemporaryStat().update();
        recover();
        MobPatternDriver.tick(this);
        checkStuck();
    }

    /** How long a boss that used to attack may go without an attack or skill while someone is next to it. */
    private static final long STUCK_MS = 30_000;
    private long lastActedAt;
    private long lastUnstuckAt;

    /** The controller's client reported an attack or a skill for this mob. */
    public void markActed() {
        lastActedAt = System.currentTimeMillis();
    }

    /**
     * A boss can hang in an action the client never finishes (it then neither moves nor attacks, and is free to hit).
     * Clears what the server holds for its next action and hands control to the client again, which restarts the mob.
     */
    private void checkStuck() {
        long now = System.currentTimeMillis();
        if (lastActedAt == 0 || now - lastActedAt < STUCK_MS || now - lastUnstuckAt < STUCK_MS
                || isDead() || getMobInfo() == null || !isBoss() || isBlockAttack() || isBlockEverything()) {
            return;
        }
        Field field = getField();
        if (field == null || MobPatternDriver.patternSys(getTemplateId()).length > 0) {
            return;
        }
        var mts = getTemporaryStat();
        if (mts.hasCurrentMobStat(MobStat.Stun) || mts.hasCurrentMobStat(MobStat.Freeze)) {
            return;
        }
        Char controller = field.getLifeToControllers().get(this);
        if (controller == null || controller.getField() != field) {
            return;
        }
        boolean someoneNear = field.getChars().stream().anyMatch(c -> !c.isHidden() && !c.isDead()
                && Math.abs(c.getPosition().getX() - getX()) < 1000 && Math.abs(c.getPosition().getY() - getY()) < 700);
        if (!someoneNear) {
            return;
        }
        lastUnstuckAt = now;
        log.info(String.format("[Mob] boss %d (%d) in %d did nothing for %d s: restarting its control on %s",
                getTemplateId(), getObjectId(), field.getId(), (now - lastActedAt) / 1000, controller.getName()));
        lastActedAt = now;
        setPreparedSkill(null);
        setPreparedSkillFromAttack(null);
        setForcedSkill(null);
        setInAttack(false);
        setSkillDelay(0);
        getSkillDelays().clear();
        controller.write(MobPool.changeController(this, false, false));
        writeControl(controller, true);
    }

    /** How often a monster gets back its Mob.wz info/hpRecovery HP and mpRecovery MP (official servers: 8 seconds). */
    public static final long RECOVERY_INTERVAL_MS = 8000;
    private long lastRecoveryTime = System.currentTimeMillis();

    /**
     * Mob.wz info/hpRecovery and mpRecovery: the HP/MP a monster gets back every {@link #RECOVERY_INTERVAL_MS}
     * (1,438 monsters have it, mostly bosses; e.g. 5,000 HP for Zakum's arms).
     */
    private void recover() {
        long now = System.currentTimeMillis();
        if (now - lastRecoveryTime < RECOVERY_INTERVAL_MS) {
            return;
        }
        lastRecoveryTime = now;
        var mobInfo = getMobInfo();
        Field field = getField();
        if (mobInfo == null || field == null) {
            return;
        }
        int hpRecovery = mobInfo.getHpRecovery();
        if (hpRecovery > 0) {
            boolean healed;
            synchronized (this) {
                healed = !dead && getHp() > 0 && getHp() < getMaxHp();
                if (healed) {
                    setHp(Math.min(getMaxHp(), getHp() + hpRecovery));
                }
            }
            if (healed) {
                sendHpUpdate();
            }
        }
        int mpRecovery = mobInfo.getMpRecovery();
        if (mpRecovery > 0 && !dead && getMp() < getMaxMp()) {
            healMP(mpRecovery);
        }
    }

    public void changePhase(int phase) {
        setPhase(phase);
        getField().broadcastPacket(MobPool.changePhase(getObjectId(), getPhase()));
    }

    public void changeZoneId(int zoneId) {
        setCurZoneDataType(zoneId);
        getField().broadcastPacket(FieldPacket.changeMobZone(getObjectId(), getCurZoneDataType()));
    }

    public void setPreparedSkill(MobSkill preparedSkill) {
        this.preparedSkill = preparedSkill;
    }

    public MobSkill getPreparedSkill() {
        return preparedSkill;
    }

    public MobSkill getPreparedSkillFromAttack() {
        return preparedSkillFromAttack;
    }

    public void setPreparedSkillFromAttack(MobSkill preparedSkillFromAttack) {
        this.preparedSkillFromAttack = preparedSkillFromAttack;
    }

    public MobSkill getSkillByIdx(int idx) {
        return getSkills().stream()
                .filter(s -> s.getSkillIdx() == idx)
                .findFirst().orElse(null);
    }

    public boolean hasBlockedSkill(MobSkill mobSkill) {
        return getBlockedSkills().contains(mobSkill);
    }

    public int getMobGroupSpawnProgress() {
        return mobGroupSpawnProgress;
    }

    public void increaseMobGroupSpawnProgress() {
        this.mobGroupSpawnProgress += 1;
    }

    /** Marks whether the character stands in this mob's damage share area; returns how many share it now. */
    public int setDamageSharer(int charId, boolean inside) {
        if (inside) {
            damageSharers.add(charId);
        } else {
            damageSharers.remove(charId);
        }
        if (getField() != null) {
            damageSharers.removeIf(id -> getField().getCharByID(id) == null);
        }
        return damageSharers.size();
    }
}
