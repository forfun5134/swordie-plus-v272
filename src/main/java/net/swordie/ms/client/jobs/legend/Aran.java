package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.common.StackTickClock;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.handlers.user.AttackHandler;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Aran extends Job {

    private static final int MAX_COMBO = 1000; // hardcode-ok: the combo gauge's cap, no stat
    private static final int DIRE_WOLF_CURSE_SEC = 10; // hardcode-ok


    public static final int COMBO_ABILITY = 21100019; // v265: 2nd job, the combo builds over time too
    public static final int ADVANCED_COMBO_ABILITY = 21110000;
    /** The client asks for Combo Ability's stack every 500 ms (272 0x140732230). */
    static final int COMBO_ABILITY_TICK_MS = 500;
    public static final int COMBAT_STEP = 20001295;
    public static final int REGAINED_MEMORY = 20000194;
    public static final int RETURN_TO_RIEN = 20001296;


    public static final int SNOW_CHARGE = 21101006; //Buff
    public static final int DRAIN = 21101005; //Special Skill (HP Recovery) (ON/OFF)

    public static final int MAHA_BLESSING = 21111012; //Buff
    public static final int ADRENALINE_RUSH = 21110016; // entered with Adrenaline Rush Activate at 1000 combo
    public static final int ADRENALINE_RUSH_ACTIVATE = 21111030;
    public static final int ADRENALINE_OVERLOAD = 21120003;
    public static final int ADRENALINE_OVERLOAD_ICEFLOW = 21121004;
    public static final int HEXA_ADRENALINE_OVERLOAD = 21141014;
    public static final int PERMAFROST = 21111034;
    public static final int HEXA_PERMAFROST = 21141013;
    public static final int PERMAFROST_PERSIST = 21120061;
    public static final int GLACIAL_PRISON = 21121006;
    public static final int MAHAS_BLESSING = 21121057; // invincibility

    public static final int MAPLE_WARRIOR_ARAN = 21121000; //Buff
    public static final int HEROS_WILL_ARAN = 21121008;

    public static final int HEROIC_MEMORIES_ARAN = 21121053;
    public static final int SURGING_ADRENALINE = 21120064;

    // Final Attack
    public static final int FINAL_ATTACK = 21100010;
    public static final int ADVANCED_FINAL_ATTACK = 21120012;
    public static final int HEXA_FINAL_ATTACK = 21140012;


    // Attacking Skills:

    public static final int SMASH_SWING_1 = 21001010;
    public static final int SMASH_SWING_2 = 21000006;
    public static final int SMASH_SWING_3 = 21000007;

    public static final int JUDGEMENT_DRAW = 21111017;

    public static final int BEYOND_BLADE_1 = 21120022;
    public static final int BEYOND_BLADE_2 = 21121016;
    public static final int BEYOND_BLADE_3 = 21121017;


    // V skill
    public static final int MAHAS_CARNAGE = 400011031;
    public static final int FENRIR_CRASH = 400010070;
    public static final int BLIZZARD_TEMPEST = 400011121;
    public static final int BLIZZARD_TEMPEST_DIRE_WOLF_ATTACK = 400011122;
    public static final int BLIZZARD_TEMPEST_MOB = 400011123;

    //Finisher
    public static final int FINISHER_HUNTER_PREY = 21121029;
    public static final int FINISHER_HUNTER_PREY_ATTACK = 21121030;
    public static final int HEXA_FINISHER_HUNTER_PREY = 21141004;
    public static final int HEXA_FINISHER_HUNTER_PREY_ATTACK = 21141008;
    public static final int ADRENALINE_SURGE = 400011144;

    // Hyper Finisher - Last Stand: 3 taps, usable once per Adrenal Awakening
    public static final int LAST_STAND = 21121054;
    public static final int LAST_STAND_2 = 21121055;
    public static final int LAST_STAND_3 = 21121056;
    public static final int HEXA_LAST_STAND = 21141009;
    public static final int HEXA_LAST_STAND_2 = 21141010;
    public static final int HEXA_LAST_STAND_3 = 21141011;
    public static final int FINAL_CHARGE_2 = 21001012;
    public static final int FINAL_TOSS_2 = 21001013;
    public static final int COLD_FOREST_1_FIELD = 140090010;
    /** Map.wz 993218100 Heroes' Barracks: onUserEnter enter_993218100, the story's SKIP / PLAY question. */
    public static final int HEROES_BARRACKS_FIELD = 993218100;
    private static final int[] LAST_STAND_IDS = {LAST_STAND, LAST_STAND_2, LAST_STAND_3,
            HEXA_LAST_STAND, HEXA_LAST_STAND_2, HEXA_LAST_STAND_3};


    private ScheduledFuture comboRegenTimer;
    private double comboRemainder;
    private int combo;
    private int rushHits; // direct skill attacks landed during Adrenaline Rush
    private long lastDireWolfCurse = Long.MIN_VALUE;
    private final StackTickClock comboAbilityTicks = new StackTickClock(COMBO_ABILITY_TICK_MS);
    private static final int direWolfCurseInterval = 2000;


    private static final int[] addedSkills = new int[]{
            REGAINED_MEMORY,
            RETURN_TO_RIEN,
    };
    /** Combat Step, Aran's double jump, comes from the tutorial; a 1st job Aran always has it. */
    private static final int[] advancedAddedSkills = new int[]{
            REGAINED_MEMORY,
            RETURN_TO_RIEN,
            COMBAT_STEP,
    };


    public Aran(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(JobConstants.isBeginnerJob(chr.getJob()) ? addedSkills : advancedAddedSkills, false);
            syncRushActivateLevel();
            startComboRegen();
        }
    }

    // Adrenaline Rush Activate shares Adrenaline Rush's level (disable=1: it takes no SP of its own)
    private void syncRushActivateLevel() {
        Skill rush = chr.getSkill(ADRENALINE_RUSH);
        if (rush == null || rush.getCurrentLevel() <= 0) {
            return;
        }
        Skill activate = chr.getSkill(ADRENALINE_RUSH_ACTIVATE);
        if (activate == null) {
            activate = SkillData.getSkillDeepCopyById(ADRENALINE_RUSH_ACTIVATE);
            if (activate == null) {
                return;
            }
        } else if (activate.getCurrentLevel() == rush.getCurrentLevel()) {
            return;
        }
        activate.setCurrentLevel(rush.getCurrentLevel());
        activate.setMasterLevel(Math.max(activate.getMasterLevel(), rush.getCurrentLevel()));
        chr.addSkill(activate);
    }

    // The client allows Adrenaline Rush Activate only while AdrenalinActivate is set (or, during the rush, for
    // Adrenal Awakening), so it is set at 1000 combo and cleared below that or once the rush starts.
    private void updateRushAvailable(int combo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        boolean available = combo >= MAX_COMBO && chr.getSkillLevel(ADRENALINE_RUSH) > 0 && !tsm.hasStat(AdrenalinBoost);
        if (available && !tsm.hasStat(AdrenalinActivate)) {
            tsm.putCharacterStatValue(AdrenalinActivate, new Option(1, ADRENALINE_RUSH_ACTIVATE, 0));
            tsm.sendSetStatPacket();
        } else if (!available && tsm.hasStat(AdrenalinActivate)) {
            tsm.removeStat(AdrenalinActivate, false);
        }
    }

    // Combo Ability: while the combo is at least 1, +v combo every u seconds
    private void startComboRegen() {
        EventManager.stopTimer(comboRegenTimer);
        SkillInfo si = SkillData.getSkillInfoById(COMBO_ABILITY);
        if (si == null || !chr.hasSkill(COMBO_ABILITY)) {
            return;
        }
        int slv = chr.getSkillLevel(COMBO_ABILITY);
        int interval = Math.max(1, si.getValue(u, slv));
        comboRegenTimer = EventManager.addFixedRateEvent(() -> {
            if (chr.getField() == null || !chr.hasSkill(COMBO_ABILITY)
                    || chr.getTemporaryStatManager().hasStat(AdrenalinBoost)) {
                return;
            }
            int combo = getCombo();
            if (combo >= 1 && combo < MAX_COMBO) {
                setComboAndBroadcast(combo + si.getValue(v, chr.getSkillLevel(COMBO_ABILITY)));
            }
        }, interval, interval, java.util.concurrent.TimeUnit.SECONDS);
    }

    /** The ms Combo Ability's tick result (Out 595) moves the client's next request by. */
    public int nextComboAbilityTick(long now) {
        return comboAbilityTicks.next(now);
    }

    @Override
    public void updateTimerSkill() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (chr.hasSkill(COMBO_ABILITY) && !tsm.hasStat(ComboAbilityBuff)) {
            tsm.putCharacterStatValue(ComboAbilityBuff, new Option(combo, COMBO_ABILITY, 0));
            tsm.sendSetStatPacket();
        }
        startComboRegen();
        super.updateTimerSkill();
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isAran(id);
    }


    private void giveAdrenalinRushBuff(TemporaryStatManager tsm) {
        Skill skill = chr.getSkill(ADRENALINE_RUSH);
        if (skill == null) {
            return;
        }
        rushHits = 0;
        SkillInfo si = SkillData.getSkillInfoById(ADRENALINE_RUSH);
        int slv = skill.getCurrentLevel();
        if (chr.hasSkill(ADRENALINE_RUSH)) {
            Map<Integer, Integer> uses = new LinkedHashMap<>();
            uses.put(FINISHER_HUNTER_PREY, 1);
            uses.put(FINISHER_HUNTER_PREY_ATTACK, 1);
            uses.put(ADRENALINE_SURGE, 1);
            chr.write(WvsContext.skillUseCount(true, uses));
            Option o = new Option(1, ADRENALINE_RUSH, si.getValue(time, slv) + chr.getSkillStatValue(time, SURGING_ADRENALINE));
            o.cOption = 1;
            tsm.inOneReset(() -> {
                tsm.removeStat(AdrenalinActivate, false);
                tsm.removeStat(AdrenalinMaximum, false);
            });
            Option idle = new Option(0, 0, -Util.getCurrentTime());
            idle.setInMillis(true);
            tsm.putCharacterStatValue(AdrenalinMaximum, idle, true);
            tsm.sendSetStatPacket();
            putRushStats(tsm, o, false);
            tsm.sendSetStatPacket();
            setComboAndBroadcast(0);
            sendAwakeningGauge();
        }
    }

    // GMS sends Iceflow's DevilishPower in the Rush's buff packet, for the same time
    private void putRushStats(TemporaryStatManager tsm, Option boost, boolean keepTime) {
        tsm.putCharacterStatValue(AdrenalinBoost, boost, keepTime);
        if (chr.hasSkill(ADRENALINE_OVERLOAD_ICEFLOW)) {
            Option iceflow = boost.deepCopy();
            iceflow.nOption = 1;
            iceflow.rOption = ADRENALINE_OVERLOAD_ICEFLOW;
            iceflow.cOption = 0;
            iceflow.tStartLong = boost.tStartLong;
            tsm.putCharacterStatValue(DevilishPower, iceflow, true);
        }
    }

    private boolean isAwakeningOn(TemporaryStatManager tsm) {
        Option o = tsm.getOptionElseNull(AdrenalinMaximum);
        return o != null && o.nOption > 0;
    }

    private int getOverloadSkill() {
        return chr.hasSkill(HEXA_ADRENALINE_OVERLOAD) ? HEXA_ADRENALINE_OVERLOAD : ADRENALINE_OVERLOAD;
    }

    // hits needed in the Rush before Adrenal Awakening can be activated; 0 = not available this Rush
    private int getAwakeningHitsNeeded() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int skillId = getOverloadSkill();
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int slv = chr.getSkillLevel(skillId);
        if (si == null || slv <= 0 || !tsm.hasStat(AdrenalinBoost) || isAwakeningOn(tsm)
                || chr.hasSkillOnCooldown(ADRENALINE_OVERLOAD)) {
            return 0;
        }
        return Math.max(1, si.getValue(u, slv));
    }

    private boolean isAwakeningReady() {
        int need = getAwakeningHitsNeeded();
        return need > 0 && rushHits >= need;
    }

    private void sendAwakeningGauge() {
        int need = getAwakeningHitsNeeded();
        chr.write(UserLocal.incComboResponseByComboRecharge(need > 0 ? Math.min(rushHits, need) : 0, need));
    }

    // a full gauge lets the client send Adrenaline Rush Activate again during the Rush (its cooldown is skipped)
    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (skillId == ADRENALINE_RUSH_ACTIVATE && isAwakeningReady()) {
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        // Final Charge's cooltime is only for its use during Beyond Blade; as a plain attack GMS never starts one
        if (skillId == FINAL_CHARGE_2) {
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    // The client allows Last Stand (and its taps) only while AdrenalinMaximum is on and its use count is above 0;
    // Hunter's Prey is also allowed once more.
    private void giveAwakeningUses() {
        Map<Integer, Integer> uses = new HashMap<>();
        for (int id : LAST_STAND_IDS) {
            uses.put(id, 1);
        }
        uses.put(FINISHER_HUNTER_PREY, 1);
        chr.write(WvsContext.skillUseCount(false, uses));
    }

    private void consumeUse(int skillId) {
        int key = skillId == HEXA_FINISHER_HUNTER_PREY ? FINISHER_HUNTER_PREY : skillId;
        chr.write(WvsContext.skillUseCount(false, Map.of(key, 0)));
    }

    private static boolean isLastStand(int skillId) {
        for (int id : LAST_STAND_IDS) {
            if (id == skillId) {
                return true;
            }
        }
        return false;
    }

    // Adrenaline Rush ends: the combo resets, then u combos come back (older data: w2/w3/w4% of u per w hits)
    private int getRushComboRefund() {
        SkillInfo si = SkillData.getSkillInfoById(ADRENALINE_RUSH_ACTIVATE);
        int slv = chr.getSkillLevel(ADRENALINE_RUSH);
        if (si == null || slv <= 0) {
            return 0;
        }
        if (si.getValue(w, slv) <= 0) {
            return si.getValue(u, slv); // v271: a flat u combos back
        }
        int per = si.getValue(w, slv);
        int tiers = Math.min(3, rushHits / per);
        int pct = switch (tiers) {
            case 1 -> si.getValue(w2, slv);
            case 2 -> si.getValue(w3, slv) > 0 ? si.getValue(w3, slv) : 60; // 60/100 until skills.dat has w3/w4
            case 3 -> si.getValue(w4, slv) > 0 ? si.getValue(w4, slv) : 100;
            default -> 0;
        };
        return si.getValue(u, slv) * pct / 100;
    }

    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        if (cts == AdrenalinBoost) {
            if (chr.getTemporaryStatManager().hasAOptByCTSAndSkill(DevilishPower, ADRENALINE_OVERLOAD_ICEFLOW)) {
                chr.getTemporaryStatManager().removeStat(DevilishPower, false);
            }
            setComboAndBroadcast(getRushComboRefund());
            rushHits = 0;
            chr.write(UserLocal.incComboResponseByComboRecharge(0, 0));
            if (isAwakeningOn(chr.getTemporaryStatManager())) {
                chr.write(WvsContext.skillUseCount(false, Map.of(ADRENALINE_SURGE, 0)));
            } else {
                chr.write(WvsContext.skillUseCount(true, Map.of()));
            }
        }
        if (cts == AdrenalinMaximum && o.nOption > 0) {
            Map<Integer, Integer> uses = new HashMap<>();
            for (int id : LAST_STAND_IDS) {
                uses.put(id, 0);
            }
            chr.write(WvsContext.skillUseCount(false, uses));
        }
        if (cts == BlizzardTempest) {
            chr.write(WvsContext.aranDireWolfCurse(new HashMap<>()));
        }
        super.handleRemoveCTS(cts, o);
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        if (chr.getTemporaryStatManager().hasStat(BlizzardTempest)) {
            chr.write(WvsContext.aranDireWolfCurse(new HashMap<>()));
        }

        super.onWarp(oldField, newField);
    }

    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        Char chr = c.getChr();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (attackInfo.skillId == ENDGAME) {
            endgame(tsm);
        }
        if (isLastStand(attackInfo.skillId) || attackInfo.skillId == ADRENALINE_SURGE) {
            consumeUse(attackInfo.skillId); // the client then offers the next tap
        }
        Skill skill = chr.getSkill(attackInfo.skillId);
        int skillID = 0;
        SkillInfo si = null;
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        int slv = 0;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skill.getSkillId());
            slv = skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }
        if (hasHitMobs) {
            if (!isNoIncComboAbilitySkill(attackInfo.skillId)) {
                incrementComboAbility(tsm, attackInfo);

                if (tsm.hasStat(BlizzardTempest)) {
                    chr.write(UserLocal.userBonusAttackRequest(BLIZZARD_TEMPEST_DIRE_WOLF_ATTACK));
                }
            }

            if (tsm.hasStat(AdrenalinBoost) && !isNoIncComboAbilitySkill(attackInfo.skillId)) {
                rushHits++;
                int need = getAwakeningHitsNeeded();
                if (need > 0 && rushHits <= need) {
                    sendAwakeningGauge();
                }
            }
            snowCharge(attackInfo);

        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (attackInfo.skillId) {
            case GLACIAL_PRISON:
                // stun; a monster can't be stunned by it again for 90 seconds
                if (si == null) {
                    break;
                }
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                long now = Util.getCurrentTimeLong();
                glacialPrisonLock.values().removeIf(t -> t <= now);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null || glacialPrisonLock.containsKey(mai.mobId)) {
                        continue;
                    }
                    mob.getTemporaryStat().addStatOptionsAndBroadcast(chr, MobStat.Stun, o1);
                    glacialPrisonLock.put(mai.mobId, now + 90_000);
                }
                break;

            case BLIZZARD_TEMPEST:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.addStatOptionsAndBroadcast(chr, MobStat.Stun, o1);
                }
                o2.nOption = 1;
                o2.rOption = BLIZZARD_TEMPEST_MOB;
                o2.tOption = si.getValue(SkillStat.q, slv);
                o2.xOption = chr.getId();
                o2.bOption = 0;
                tsm.putCharacterStatValue(BlizzardTempest, o2);
                tsm.putCharacterStatValue(AuraScythe, o2);
                tsm.sendSetStatPacket();

                lastDireWolfCurse = Long.MIN_VALUE;
                break;
        }

        super.handleAttack(c, attackInfo);
    }

    private final Map<Integer, Long> glacialPrisonLock = new HashMap<>();

    public static final int ENDGAME = 21141500; // 6th job Origin
    private long endgameAt;

    // Endgame: Adrenal Awakening for u sec (+v sec per y combos), or Adrenaline Rush when Awakening is on cooldown;
    // used while either is on, that one's time becomes s sec. Once per cast (the Origin sends several attacks).
    private void endgame(TemporaryStatManager tsm) {
        long now = System.currentTimeMillis();
        int lv = chr.getSkillLevel(ENDGAME);
        SkillInfo si = SkillData.getSkillInfoById(ENDGAME);
        if (lv <= 0 || si == null || now - endgameAt < 30_000) {
            return;
        }
        endgameAt = now;
        int bonus = getCombo() / Math.max(1, si.getValue(y, lv)) * si.getValue(v, lv);
        for (CharacterTemporaryStat cts : new CharacterTemporaryStat[]{AdrenalinMaximum, AdrenalinBoost}) {
            if (cts == AdrenalinMaximum ? isAwakeningOn(tsm) : tsm.hasStat(cts)) {
                Option o = tsm.getOption(cts).deepCopy();
                o.setInMillis(false);
                o.tOption = si.getValue(s, lv);
                if (cts == AdrenalinBoost) {
                    putRushStats(tsm, o, true);
                } else {
                    tsm.putCharacterStatValue(cts, o, true);
                }
                tsm.sendSetStatPacket();
                return;
            }
        }
        int overload = chr.hasSkill(HEXA_ADRENALINE_OVERLOAD) ? HEXA_ADRENALINE_OVERLOAD : ADRENALINE_OVERLOAD;
        SkillInfo osi = SkillData.getSkillInfoById(overload);
        int olv = chr.getSkillLevel(overload);
        if (osi != null && olv > 0 && !chr.hasSkillOnCooldown(ADRENALINE_OVERLOAD)) {
            tsm.putCharacterStatValue(AdrenalinMaximum, new Option(1, overload, si.getValue(u, lv) + bonus));
            tsm.sendSetStatPacket();
            giveAwakeningUses();
            chr.addSkillCoolTime(ADRENALINE_OVERLOAD, osi.getValue(cooltime, olv) * 1000);
            sendAwakeningGauge();
        } else {
            giveAdrenalinRushBuff(tsm);
            if (tsm.hasStat(AdrenalinBoost) && bonus > 0) {
                Option o = tsm.getOption(AdrenalinBoost).deepCopy();
                o.tOption += bonus;
                putRushStats(tsm, o, true);
                tsm.sendSetStatPacket();
            }
        }
    }

    // Adrenaline Overload: after u hits in Adrenaline Rush, Adrenaline Rush Activate starts Adrenal Awakening for
    // time seconds (once per cooldown)
    private void adrenalAwakening(TemporaryStatManager tsm) {
        if (!isAwakeningReady()) {
            return;
        }
        int skillId = getOverloadSkill();
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int slv = chr.getSkillLevel(skillId);
        Option o = new Option(1, skillId, si.getValue(time, slv));
        tsm.putCharacterStatValue(AdrenalinMaximum, o);
        tsm.sendSetStatPacket();
        giveAwakeningUses();
        chr.addSkillCoolTime(ADRENALINE_OVERLOAD, si.getValue(cooltime, slv) * 1000);
        sendAwakeningGauge();
    }

    // Hunter's Prey: the hold state while held, then u seconds of invincibility after release
    @Override
    public void handleKeyDownSkill(Char chr, int skillID, InPacket inPacket) {
        switch (skillID) {
            case FINISHER_HUNTER_PREY:
            case HEXA_FINISHER_HUNTER_PREY:
                var tsm = chr.getTemporaryStatManager();
                consumeUse(skillID);
                tsm.putCharacterStatValue(AranBoostEndHunt, new Option(1, skillID, 0));
                tsm.sendSetStatPacket();
                break;
        }
        super.handleKeyDownSkill(chr, skillID, inPacket);
    }

    @Override
    public void handleCancelKeyDownSkill(Char chr, int skillID) {
        super.handleCancelKeyDownSkill(chr, skillID);
        switch (skillID) {
            case FINISHER_HUNTER_PREY:
            case HEXA_FINISHER_HUNTER_PREY:
                var tsm = chr.getTemporaryStatManager();
                tsm.removeStatsBySkill(skillID);
                SkillInfo si = SkillData.getSkillInfoById(skillID);
                int after = si != null ? si.getValue(u, chr.getSkillLevel(skillID)) : 0;
                if (after > 0) {
                    tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, skillID, after), true);
                    tsm.sendSetStatPacket();
                }
                break;
        }
    }

    @Override
    public CharacterTemporaryStat[] statsSetOnRelease(int skillId) {
        return skillId == FINISHER_HUNTER_PREY || skillId == HEXA_FINISHER_HUNTER_PREY
                ? new CharacterTemporaryStat[]{IndieNotDamaged} : super.statsSetOnRelease(skillId);
    }

    private boolean isNoIncComboAbilitySkill(int skillId) {
        return skillId == FINISHER_HUNTER_PREY || skillId == FINISHER_HUNTER_PREY_ATTACK
                || skillId == BLIZZARD_TEMPEST_DIRE_WOLF_ATTACK;
    }


    public void applyDireWolfCurse() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(BlizzardTempest) || lastDireWolfCurse + direWolfCurseInterval >Util.getCurrentTimeLong()) {
            return;
        }

        var si = SkillData.getSkillInfoById(BLIZZARD_TEMPEST_MOB);
        List<Mob> mobList = chr.getField().getMobsInRect(chr.getRectAround(si.getFirstRect())).stream().limit(10).collect(Collectors.toList());
        Map<Mob, Integer> mobCursedMap = new HashMap<>();
        for (var mob : mobList) {
            if (mob == null) {
                continue;
            }

            var count = incDireWolfCurse(mob);
            mobCursedMap.put(mob, count);
        }

        lastDireWolfCurse = Util.getCurrentTimeLong();
        chr.write(WvsContext.aranDireWolfCurse(mobCursedMap));
    }

    private int incDireWolfCurse(Mob mob) {
        var rOpt = JobConstants.JobEnum.ARAN_4.getJobId();

        MobTemporaryStat mts = mob.getTemporaryStat();
        Option o = new Option();
        var count = 1;

        var prevOpt = mts.getOptByMobStatAndSkill(MobStat.ACC, rOpt);
        if (prevOpt != null) {
            count = prevOpt.xOption;
            if (count < 6) {
                count++;
            }
        }

        o.tOption = DIRE_WOLF_CURSE_SEC;
        o.rOption = rOpt;
        o.xOption = count;
        mts.addStatOptionsAndBroadcast(chr, MobStat.ACC, o);

        return count;
    }

    // Combo Ability: +t combo per enemy hit by a direct skill attack (held at 1000 during Adrenaline Rush)
    private void incrementComboAbility(TemporaryStatManager tsm, AttackInfo attackInfo) {
        SkillInfo comboInfo = SkillData.getSkillInfoById(COMBO_ABILITY);
        if (comboInfo == null || !chr.hasSkill(COMBO_ABILITY) || tsm.hasStat(AdrenalinBoost)
                || attackInfo.bySummonedID != 0) {
            return;
        }
        double perHit = comboInfo.getValueD(t, chr.getSkillLevel(COMBO_ABILITY));
        comboRemainder += Math.max(1, perHit) * attackInfo.mobAttackInfo.size();
        int gained = (int) comboRemainder;
        comboRemainder -= gained;
        if (gained > 0) {
            setComboAndBroadcast(getCombo() + gained);
        }
    }

    public int getCombo() {
        return combo;
    }

    public void setComboAndBroadcast(int combo) {
        var correctedCombo = Math.min(MAX_COMBO, Math.max(0, combo));
        this.combo = correctedCombo;
        chr.write(WvsContext.modComboResponse(correctedCombo, true));
        updateRushAvailable(correctedCombo);
    }

    @Override
    public boolean sendsFinalAttackRequest() {
        return true;
    }

    @Override
    public void afterAttackDamage(Client c, AttackInfo attackInfo) {
        AttackHandler.sendFinalAttackRequest(chr, attackInfo);
        if (attackInfo.skillId != ADRENALINE_OVERLOAD_ICEFLOW) {
            aranDrain(attackInfo.mobAttackInfo.size());
        }
        super.afterAttackDamage(c, attackInfo);
    }

    public void aranDrain(int hitMobs) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (hitMobs > 0 && tsm.hasStat(AranDrain)) {
            Skill skill = chr.getSkill(DRAIN);
            int slv = skill.getCurrentLevel();
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            int healrate = si.getValue(x, slv);
            chr.heal((int) (chr.getMaxHP() / ((double) 100 / healrate)) * hitMobs);
            for (int i = 0; i < hitMobs; i++) {
                chr.write(UserPacket.effect(Effect.skillAffected(DRAIN, slv, 0)));
                chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillAffected(DRAIN, slv, 0)), chr);
            }
        }
    }

    public void snowCharge(AttackInfo attackInfo) {
        if (!chr.hasSkill(SNOW_CHARGE)) {
            return;
        }
        Skill skill = chr.getSkill(SNOW_CHARGE);
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = chr.getSkill(skill.getSkillId()).getCurrentLevel();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        o1.rOption = skill.getSkillId();
        o1.tOption = si.getValue(y, slv);
        o1.mOption = 1;
        if (tsm.getOptByCTSAndSkill(WeaponCharge, SNOW_CHARGE) != null) {
            for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                MobTemporaryStat mts = mob.getTemporaryStat();
                Option so = new Option();
                so.rOption = skill.getSkillId();
                so.mOption = 1;
                so.nOption = -si.getValue(q, slv);
                so.tOption = mob.isBoss() ? Math.max(1, si.getValue(y, slv) / 2) : si.getValue(y, slv);
                mts.addStatOptionsAndBroadcast(chr, MobStat.Speed, so);
            }
        }
    }

    @Override
    public int getFinalAttackSkill() {
        Skill skill = getFinalAtkSkill();
        if (skill != null) {
            SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
            int slv = skill.getCurrentLevel();
            int proc = si.getValue(prop, slv);

            if (Util.succeedProp(proc)) {
                int fas = 0;
                if (chr.hasSkill(FINAL_ATTACK)) {
                    fas = FINAL_ATTACK;
                }
                if (chr.hasSkill(ADVANCED_FINAL_ATTACK)) {
                    fas = ADVANCED_FINAL_ATTACK;
                }
                if (chr.hasSkill(HEXA_FINAL_ATTACK)) {
                    fas = HEXA_FINAL_ATTACK;
                }
                return fas;
            }
        }
        return super.getFinalAttackSkill();
    }

    private Skill getFinalAtkSkill() {
        Skill skill = null;
        if (chr.hasSkill(FINAL_ATTACK)) {
            skill = chr.getSkill(FINAL_ATTACK);
        }
        if (chr.hasSkill(ADVANCED_FINAL_ATTACK)) {
            skill = chr.getSkill(ADVANCED_FINAL_ATTACK);
        }
        if (chr.hasSkill(HEXA_FINAL_ATTACK)) {
            skill = chr.getSkill(HEXA_FINAL_ATTACK);
        }
        return skill;
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case ADRENALINE_RUSH_ACTIVATE:
                if (tsm.hasStat(AdrenalinBoost)) {
                    adrenalAwakening(tsm);
                } else if (getCombo() >= MAX_COMBO) {
                    giveAdrenalinRushBuff(tsm);
                }
                break;
            case PERMAFROST:
            case HEXA_PERMAFROST: {
                net.swordie.ms.life.Summon permafrost = net.swordie.ms.life.Summon.getSummonBy(chr, skillId, slv);
                permafrost.setMoveAbility(net.swordie.ms.enums.MoveAbility.Stop);
                if (chr.hasSkill(PERMAFROST_PERSIST)) { // Permafrost - Persist: +time sec (the getter is in ms)
                    permafrost.setSummonTerm(permafrost.getSummonTerm() / 1000 + chr.getSkillStatValue(time, PERMAFROST_PERSIST));
                }
                chr.getField().spawnSummonAndRemoveOld(permafrost);
                break;
            }
            case MAHAS_BLESSING:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieNotDamaged, o1);
                break;
            case DRAIN:
                if (tsm.hasStatBySkillId(skillId)) {
                    tsm.removeStatsBySkill(skillId);
                } else {
                    o1.nOption = si.getValue(x, slv);
                    o1.rOption = skillId;
                    tsm.putCharacterStatValue(AranDrain, o1);
                }
                break;
            case SNOW_CHARGE:
                // on/off in v265
                if (tsm.getOptByCTSAndSkill(WeaponCharge, SNOW_CHARGE) != null) {
                    tsm.removeStatsBySkill(skillId);
                    break;
                }
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(WeaponCharge, o1);
                break;
            case MAHA_BLESSING:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieMad, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieMAD, o1);
                o2.rOption = skillId;
                o2.nOption = si.getValue(indiePad, slv);
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePAD, o2);
                break;
            case HEROIC_MEMORIES_ARAN:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
        }
        tsm.sendSetStatPacket();
    }

    // Hit related methods ---------------------------------------------------------------------------------------------


    /** GMS makes a new Aran at Lv. 1 as a beginner in Heroes' Barracks, where the story's SKIP / PLAY question comes. */
    @Override
    public boolean setTutorialCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.getAvatarData().getCharacterStat().setPosMap(HEROES_BARRACKS_FIELD);
        return true;
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setPosMap(COLD_FOREST_1_FIELD); // v265 start: Snow Island Ice Cave (The Return of the Hero, 36901); the v232 prologue quests are blocked
    }

    @Override
    public void stopTimers() {
        EventManager.stopTimer(comboRegenTimer);
        super.stopTimers();
    }
}
