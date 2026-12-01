package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatBase;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.archer.AdventurerMark;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.enums.TSIndex;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.*;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static net.swordie.ms.life.mob.MobStat.*;

/**
 * Created on 12/14/2017.
 */
public class WildHunter extends Citizen {

    //Jaguar Mount
    public static final int MOUNT_JAGUAR_GREY = 1932015;
    public static final int MOUNT_JAGUAR_YELLOW = 1932030;
    public static final int MOUNT_JAGUAR_RED = 1932031;
    public static final int MOUNT_JAGUAR_PURPLE = 1932032;
    public static final int MOUNT_JAGUAR_BLUE = 1932033;
    public static final int MOUNT_JAGUAR_JAIRA = 1932036;
    public static final int MOUNT_JAGUAR_SNOW_WHITE = 1932100;
    public static final int MOUNT_JAGUAR_ONYX = 1932149;
    public static final int MOUNT_JAGUAR_CRIMSON = 1932215;
    public static final int[] MOUNTS = new int[]{MOUNT_JAGUAR_GREY, MOUNT_JAGUAR_YELLOW, MOUNT_JAGUAR_RED,
            MOUNT_JAGUAR_PURPLE, MOUNT_JAGUAR_BLUE, MOUNT_JAGUAR_JAIRA, MOUNT_JAGUAR_SNOW_WHITE, MOUNT_JAGUAR_ONYX,
            MOUNT_JAGUAR_CRIMSON};
    /** The vehicle v271 clients treat as a riding Wild Hunter (0x140998050); the old colour mounts block attacks. */
    public static final int MOUNT_JAGUAR_RIDE = 1932982;


    public static final int SECRET_ASSEMBLY = 30001281;
    public static final int CAPTURE = 30001061;
    public static final int CALL_OF_THE_HUNTER = 30001062;

    public static final int RIDE_JAGUAR = 33001001; //Special Buff
    public static final int WILD_LURE = 33001025;
    public static final int WILD_ARROW_BLAST = 33121114;
    public static final int WILD_ARROW_BLAST_JAGUAR = 33121214;
    public static final int JAGUAR_RAMPAGE = 33121255;
    public static final int EXPLODING_ARROWS = 33121155;

    // v271 (v267 remaster): ids that kept or changed their meaning
    public static final int PREDATORS_POUNCE = 33001005;
    public static final int PREDATORS_POUNCE_LEAP = 33001006;
    public static final int PREDATORS_POUNCE_FOOTSTOOL = 33001007; // was Summon Jaguar (v265)
    public static final int TRAP_SEED = 33111004;
    public static final int COMMAND_ALPHA_SURGE = 33121004; // was Sharp Eyes (v265)
    public static final int LURE_BEACON = 33121005; // was Stink Bomb Shot (v265)
    private static final short LURE_BEACON_AREA_DELAY = 10;
    public static final int COMMAND_TITAN_POUNCE = 33121043;
    public static final int VOLT_SNARE = 33121042;
    public static final int WILD_ARROW_BLAST_APEX = 33121000;
    static final int KEY_DOWN_MOVING_X = 1;
    private static final int OVERDRIVE_KEY_DOWN_MOVING_N = 0;
    public static final int HEXA_COMMAND_ALPHA_SURGE = 33141007;
    public static final int HEXA_COMMAND_TITAN_POUNCE = 33141008;
    public static final int HEXA_TRAP_SEED = 33141009;
    // v271 V core skills
    public static final int COMMAND_PREDATORS_EYE = 400031071;
    public static final int WILD_ARROW_BLAST_OVERDRIVE = 400031072;
    public static final int WILD_ARROW_BLAST_OVERDRIVE_EXPLOSION = 400031073;
    /** GMS: the first Overdrive hit that lands in a hold and every third one after it set off the explosion. */
    static final int OVERDRIVE_HITS_PER_EXPLOSION = 3;
    public static final int PRIMAL_BLOOM = 400031074;
    public static final int OVERBITE = 400031076;

    public static final int CALL_OF_THE_WILD = 33101004; // v271 (v265 33101005)

    public static final int FELINE_BERSERK = 33111008; // v271 (v265 33111007, now a Shattershot hit)
    public static final int BACKSTEP = 33111009; // v271 (v265 33111011)

    public static final int SHARP_EYES = 33121006; // v271 (v265 33121004)
    public static final int MAPLE_WARRIOR_WH = 33121007; //Buff
    public static final int HEROS_WILL_WH = 33121008;

    //Final Attack (v271 ids; v265 33100009 / 33140026)
    public static final int FINAL_ATTACK_WH = 33100005;
    public static final int ADVANCED_FINAL_ATTACK_WH = 33120011;
    public static final int HEXA_FINAL_ATTACK_WH = 33140006;

    public static final int WILD_ARROW_BLAST_PROTO = 33001000;
    public static final int WILD_ARROW_BLAST_DETONATION = 33101001;
    public static final int WILD_ARROW_BLAST_SHATTERSHOT = 33111000;

    // Assist skills: a Spirit Jaguar attack after a landed Crossbow skill; the client rotates through the three
    public static final int ASSIST_RENDING_SWIPE = 33100002;
    public static final int ASSIST_SNAPPING_FANGS = 33110006;
    public static final int ASSIST_SKULL_BASH = 33120002;
    public static final int HEXA_ASSIST_RENDING_SWIPE = 33140003;
    public static final int HEXA_ASSIST_SNAPPING_FANGS = 33140004;
    public static final int HEXA_ASSIST_SKULL_BASH = 33140005;
    private static final int[] ASSIST_SKILLS = {
            ASSIST_RENDING_SWIPE, ASSIST_SNAPPING_FANGS, ASSIST_SKULL_BASH,
            HEXA_ASSIST_RENDING_SWIPE, HEXA_ASSIST_SNAPPING_FANGS, HEXA_ASSIST_SKULL_BASH,
    };
    private static final int[] JOB_ASSIST_SKILLS = {ASSIST_RENDING_SWIPE, ASSIST_SNAPPING_FANGS, ASSIST_SKULL_BASH};
    /** The skill the assist is requested with: the HEXA version first, then the base skill. */
    private static final int[] ASSIST_REQUEST_SKILLS = {HEXA_ASSIST_RENDING_SWIPE, ASSIST_RENDING_SWIPE};

    public static final int ANOTHER_BITE_MARK = 33110010;
    private static final int INSTALL_MAX_TARGET_DISTANCE = 1000;
    private static final short TRAP_SEED_AREA_DELAY = 2;
    private static final int MS_PER_SECOND = 1000;
    private static final int PERCENT = 100;
    private static final int[] ANOTHER_BITE_COMMANDS = {
            COMMAND_PREDATORS_EYE, COMMAND_ALPHA_SURGE, COMMAND_TITAN_POUNCE,
            HEXA_COMMAND_ALPHA_SURGE, HEXA_COMMAND_TITAN_POUNCE,
    };

    public static final int FOR_LIBERTY_WH = 33121041; // v271 (v265 33121053)

    public static final int HEXA_WILD_ARROW_BLAST = 33141000; // HEXA Wild Arrow Blast

    public static final int WILD_INSTINCT = 33120010;
    public static final int NATURES_TRUTH = 33141503;
    public static final int WILD_INSTINCT_2 = 33120012;

    private static final int[] CROSSBOW_HITS = {
            WILD_ARROW_BLAST_PROTO, WILD_ARROW_BLAST_DETONATION, WILD_ARROW_BLAST_SHATTERSHOT,
            WILD_ARROW_BLAST_APEX, HEXA_WILD_ARROW_BLAST,
    };

    private static final int[] addedSkills = new int[]{
            SECRET_ASSEMBLY,
    };

    private int pendingAssists;
    private int overdriveHits;
    private final AnotherBiteMarks anotherBiteMarks = new AnotherBiteMarks();

    public WildHunter(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            for (int id : addedSkills) {
                Skill skill = chr.getSkill(id);
                if (!chr.hasSkill(id) || skill.getCurrentLevel() != skill.getMaxLevel()) {
                    skill = SkillData.getSkillDeepCopyById(id);
                    skill.setCurrentLevel(skill.getMaxLevel());
                    chr.addSkill(skill);
                }
            }
            giveFirstJaguar();
        }
    }

    /**
     * A Wild Hunter rides the Grey Jaguar from its first job, as in GMS; without one it can't summon or ride a
     * jaguar (@job characters never went to the habitat to capture one). Others still catch theirs there.
     */
    private void giveFirstJaguar() {
        WildHunterInfo whi = chr.getWildHunterInfo();
        if (whi == null) {
            return;
        }
        if (whi.getCapturedJaguars(chr) > 0) {
            // the chosen jaguar is otherwise only read at login
            if (whi.getIdx() < 0 || whi.getIdx() >= MOUNTS.length) {
                Quest chosen = chr.getQuestManager().getOrCreateQuestById(QuestConstants.WILD_HUNTER_JAGUAR_CHOSEN_ID);
                int idx = Util.isNumber(chosen.getQRValue()) ? Integer.parseInt(chosen.getQRValue()) : 0;
                idx = idx >= 0 && idx < MOUNTS.length ? idx : 0;
                chosen.setQrValue("" + idx);
                whi.setIdx((byte) idx);
                whi.setRidingType((byte) idx);
            }
            return;
        }
        Quest storage = chr.getQuestManager().getOrCreateQuestById(QuestConstants.WILD_HUNTER_JAGUAR_STORAGE_ID);
        storage.setProperty(QuestConstants.getWhStorageQuestValByTemplateID(MobConstants.TAMABLE_JAGUAR_MOB), "1"); // Grey Jaguar
        Quest chosen = chr.getQuestManager().getOrCreateQuestById(QuestConstants.WILD_HUNTER_JAGUAR_CHOSEN_ID);
        chosen.setQrValue("0");
        whi.setIdx((byte) 0);
        whi.setRidingType((byte) 0);
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isWildHunter(id);
    }


    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        if (attackInfo.skillId == VOLT_SNARE) {
            snare(attackInfo);
        }
        handleAnotherBite(attackInfo);
        overdriveExplosion(attackInfo.skillId, hasHitMobs);
        followWithAssist(attackInfo, hasHitMobs);
        super.handleAttack(c, attackInfo);
    }

    /**
     * The explosion is an extra skill the client casts where the server last saw the caster, facing as they face. It is
     * registered under Overdrive, the skill whose hits bring it, as other extra skills are under their parent (Evan's
     * Elemental Barrage, Blaster). Registered under the explosion itself, each explosion the client cast set off the
     * next one: the client cast it without end, past the key's release, until the map changed (server log
     * 2026-12-01: 230 casts of 400031073 from one hold).
     */
    void overdriveExplosion(int skillId, boolean landed) {
        if (skillId != WILD_ARROW_BLAST_OVERDRIVE || !landed) {
            return;
        }
        if (overdriveHits++ % OVERDRIVE_HITS_PER_EXPLOSION == 0) {
            chr.write(FieldPacket.registerExtraSkill(chr, WILD_ARROW_BLAST_OVERDRIVE,
                    List.of(WILD_ARROW_BLAST_OVERDRIVE_EXPLOSION)));
        }
    }

    void snare(AttackInfo attackInfo) {
        SkillInfo si = SkillData.getSkillInfoById(VOLT_SNARE);
        int slv = chr.getSkillLevel(VOLT_SNARE);
        if (si == null || slv <= 0) {
            return;
        }
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null || mob.getHp() <= mai.totalDamage) {
                continue;
            }
            mob.getTemporaryStat().addStatOptionsAndBroadcast(chr, Freeze,
                    new Option(1, VOLT_SNARE, si.getValue(time, slv)), mai.hitDelay);
        }
    }

    private static boolean isAssistSkill(int skillId) {
        return Arrays.stream(ASSIST_SKILLS).anyMatch(s -> s == skillId);
    }

    private static boolean isCrossbowHit(int skillId) {
        return Arrays.stream(CROSSBOW_HITS).anyMatch(s -> s == skillId);
    }

    private void followWithAssist(AttackInfo attackInfo, boolean landed) {
        if (isAssistSkill(attackInfo.skillId)) {
            pendingAssists = Math.max(0, pendingAssists - 1);
        } else if (landed && isCrossbowHit(attackInfo.skillId)) {
            requestAssist(attackInfo);
        }
    }

    /**
     * One assist per landed Crossbow skill, paced by its cooldown, aimed at the first mob hit; under Primal Bloom every
     * Assist skill comes at once, s ms apart.
     */
    private void requestAssist(AttackInfo attackInfo) {
        List<Integer> target = attackInfo.mobAttackInfo.stream()
                .filter(mai -> mai.mob != null)
                .map(mai -> mai.mobId)
                .limit(1)
                .collect(Collectors.toList());
        for (int skillId : ASSIST_REQUEST_SKILLS) {
            int slv = chr.getSkillLevel(skillId);
            if (slv <= 0) {
                continue;
            }
            if (chr.hasSkillOnCooldown(skillId)) {
                return;
            }
            chr.setSkillCooldown(skillId, slv);
            SkillInfo bloom = primalBloom();
            int assists = bloom == null ? 1 : knownAssists();
            int stepMs = bloom == null ? 0 : bloom.getValue(s, chr.getSkillLevel(PRIMAL_BLOOM));
            pendingAssists = assists;
            for (int i = 0; i < assists; i++) {
                chr.write(UserLocal.userBonusAttackRequestOnChar(skillId, target, i * stepMs));
            }
            return;
        }
    }

    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui,
                                                          SkillUseSource source) {
        if (source.isAttackRequest() && pendingAssists > 0 && isAssistSkill(skillId)) {
            return BypassCooldownCheckType.BypassCheck;
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    @Override
    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        SkillInfo bloom = primalBloom();
        if (bloom != null) {
            int bloomSlv = chr.getSkillLevel(PRIMAL_BLOOM);
            if (isAssistSkill(skillId)) {
                return (int) (bloom.getValueD(t, bloomSlv) * MS_PER_SECOND);
            }
            SkillInfo si = SkillData.getSkillInfoById(skillId);
            if (si != null && isCommandSkill(skillId)) {
                int ms = si.getValue(cooltime, slv) * MS_PER_SECOND;
                return ms - ms * bloom.getValue(w, bloomSlv) / PERCENT;
            }
        }
        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
    }

    private SkillInfo primalBloom() {
        if (chr.getTemporaryStatManager().getOptByCTSAndSkill(IndiePMdR, PRIMAL_BLOOM) == null) {
            return null;
        }
        return SkillData.getSkillInfoById(PRIMAL_BLOOM);
    }

    private int knownAssists() {
        return (int) Arrays.stream(JOB_ASSIST_SKILLS).filter(id -> chr.getSkillLevel(id) > 0).count();
    }

    private static boolean isCommandSkill(int skillId) {
        return Arrays.stream(ANOTHER_BITE_COMMANDS).anyMatch(id -> id == skillId);
    }

    private List<Integer> hitMobIds(AttackInfo attackInfo) {
        return attackInfo.mobAttackInfo.stream()
                .filter(mai -> mai.mob != null)
                .map(mai -> mai.mobId)
                .collect(Collectors.toList());
    }

    /**
     * Another Bite as GMS plays it: Assist hits mark the mobs they reach for s stacks, the Command skills for x stacks
     * each, and a Crossbow hit on marked mobs spends one stack each and sets off the bite on them (v2 times under
     * Primal Bloom).
     */
    private void handleAnotherBite(AttackInfo attackInfo) {
        SkillInfo si = SkillData.getSkillInfoById(ANOTHER_BITE_MARK);
        int slv = chr.getSkillLevel(ANOTHER_BITE_MARK);
        int skillId = attackInfo.skillId;
        List<Integer> hit = hitMobIds(attackInfo);
        if (si == null || slv <= 0 || chr.getField() == null || hit.isEmpty()) {
            return;
        }
        if (isAssistSkill(skillId)) {
            markMobs(hit, si.getValue(s, slv));
        } else if (isCommandSkill(skillId)) {
            markMobs(hit, si.getValue(x, slv));
        } else if (isCrossbowHit(skillId)) {
            bite(hit, skillId);
        }
    }

    private long pruneMarks(SkillInfo si, int slv) {
        long now = System.currentTimeMillis();
        Field field = chr.getField();
        anotherBiteMarks.prune(id -> field.getLifeByObjectID(id) == null, now, si.getValue(time, slv) * 1000L);
        return now;
    }

    private void writeMarks(SkillInfo si, int slv, long now) {
        chr.write(UserLocal.setStackedMobAdvMark(ANOTHER_BITE_MARK, anotherBiteMarks.entries(now),
                si.getValue(time, slv) * MS_PER_SECOND));
    }

    void markMobs(List<Integer> mobObjectIds, int stacks) {
        SkillInfo si = SkillData.getSkillInfoById(ANOTHER_BITE_MARK);
        int slv = chr.getSkillLevel(ANOTHER_BITE_MARK);
        if (si == null || slv <= 0 || chr.getField() == null || mobObjectIds.isEmpty()) {
            return;
        }
        long now = pruneMarks(si, slv);
        anotherBiteMarks.gain(mobObjectIds, stacks, si.getValue(y, slv), now);
        writeMarks(si, slv, now);
    }

    void bite(List<Integer> hit, int crossbowSkillId) {
        SkillInfo si = SkillData.getSkillInfoById(ANOTHER_BITE_MARK);
        int slv = chr.getSkillLevel(ANOTHER_BITE_MARK);
        long now = pruneMarks(si, slv);
        SkillInfo bloom = primalBloom();
        int rounds = bloom == null ? 1 : bloom.getValue(v2, chr.getSkillLevel(PRIMAL_BLOOM));
        List<List<AdventurerMark.Hit>> sequences = new ArrayList<>();
        for (int i = 0; i < rounds; i++) {
            List<AdventurerMark.Hit> bites = anotherBiteMarks.spend(hit);
            if (!bites.isEmpty()) {
                sequences.add(bites);
            }
        }
        if (sequences.isEmpty()) {
            return;
        }
        writeMarks(si, slv, now);
        for (List<AdventurerMark.Hit> bites : sequences) {
            chr.write(UserLocal.attackAdvMarkSequence(ANOTHER_BITE_MARK, crossbowSkillId, bites));
        }
        countOverbite(sequences.get(0));
    }

    private void bloomMarks(SkillInfo bloom, int slv) {
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        List<Integer> mobs = field.getMobsInRect(chr.getRectAround(bloom.getFirstRect())).stream()
                .limit(bloom.getValue(mobCount, slv))
                .map(Mob::getObjectId)
                .collect(Collectors.toList());
        markMobs(mobs, bloom.getValue(x, slv));
    }

    private Position installPosition(SkillUseInfo sui) {
        Position caster = chr.getPosition().deepCopy();
        if (sui != null && sui.targetPosition != null
                && Math.abs((long) sui.targetPosition.getX() - caster.getX()) <= INSTALL_MAX_TARGET_DISTANCE
                && Math.abs((long) sui.targetPosition.getY() - caster.getY()) <= INSTALL_MAX_TARGET_DISTANCE) {
            return sui.targetPosition.deepCopy();
        }
        return caster;
    }

    private AffectedArea placeTrapSeedArea(int skillId, int slv, SkillInfo si, SkillUseInfo sui) {
        // Installed skills supply their own placement, including the offset and map-edge adjustment.
        Position center = installPosition(sui);
        // Choose the final center before creating the area so its position and hit rectangle agree.
        AffectedArea aa = AffectedArea.getPassiveAA(chr, skillId, slv, center);
        aa.setDelay(TRAP_SEED_AREA_DELAY);
        aa.setOption(si.getValue(y, slv));
        aa.setDuration(si.getValue(time, slv) * MS_PER_SECOND);
        chr.getField().spawnAffectedAreaAndRemoveOld(aa);
        return aa;
    }

    void placeLureBeacon(int skillId, int slv, SkillUseInfo sui) {
        Field field = chr.getField();
        Summon summon = Summon.getSummonBy(chr, skillId, slv);
        summon.setPosition(installPosition(sui));
        boolean left = sui != null ? sui.isLeft : chr.isLeft();
        summon.setMoveAction(left ? Summon.STAND_LEFT : Summon.STAND_RIGHT);
        // GMS sends no foothold: with one the client drops the beacon onto it
        summon.setCurFoothold(Summon.NO_FOOTHOLD);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setAssistType(AssistType.None);
        summon.setTemplateId(0);
        summon.setMaxWalkDistance(0);
        // Position the summon before constructing its area, so the visual and effect rectangle agree.
        AffectedArea beacon = AffectedArea.getPassiveAA(chr, skillId, slv, summon.getPosition().deepCopy());
        beacon.setDelay(LURE_BEACON_AREA_DELAY);
        beacon.setDuration(summon.getSummonTerm() - LURE_BEACON_AREA_DELAY * AffectedArea.DELAY_UNIT_MS);
        field.spawnAffectedAreaAndRemoveOld(beacon);
        field.spawnSummonAndRemoveOld(summon);
    }

    /** The area of the character's Trap Seed with this object id, the one its seed reports are for. */
    public static boolean ownsTrapSeedArea(Char chr, int areaObjectId) {
        Field field = chr.getField();
        return field != null && field.getAffectedAreas().stream().anyMatch(aa ->
                aa.getObjectId() == areaObjectId && aa.getCharID() == chr.getId()
                        && (aa.getSkillID() == TRAP_SEED || aa.getSkillID() == HEXA_TRAP_SEED));
    }

    /**
     * Each boss or elite monster bitten counts toward Overbite; the count that reaches x ends the stat and the client
     * casts Overbite.
     */
    private void countOverbite(List<AdventurerMark.Hit> bites) {
        SkillInfo si = SkillData.getSkillInfoById(OVERBITE);
        int slv = chr.getSkillLevel(OVERBITE);
        Field field = chr.getField();
        if (si == null || slv <= 0 || field == null) {
            return;
        }
        long counted = bites.stream()
                .map(bite -> field.getLifeByObjectID(Mob.class, bite.mobObjectId()))
                .filter(mob -> mob != null && (mob.isBoss() || mob.isElite()))
                .count();
        if (counted == 0) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int count = (tsm.hasStat(WHOverbite) ? tsm.getOption(WHOverbite).nOption : 0) + (int) counted;
        if (count >= si.getValue(x, slv)) {
            tsm.removeStat(WHOverbite);
            tsm.sendResetStatPacket();
        } else {
            tsm.putCharacterStatValue(WHOverbite, new Option(count, OVERBITE, 0));
            tsm.sendSetStatPacket();
        }
    }

    /**
     * The client holds the movement of Apex and Overdrive while the key is down; the stat comes on the press and goes
     * on release. Overdrive also guards the caster for its hold.
     */
    @Override
    public void handleKeyDownSkill(Char chr, int skillID, InPacket inPacket) {
        if (skillID == WILD_ARROW_BLAST_APEX) {
            holdMove(skillID, KEY_DOWN_MOVING_X);
        }
        super.handleKeyDownSkill(chr, skillID, inPacket);
        if (skillID == WILD_ARROW_BLAST_OVERDRIVE) {
            overdriveHits = 0;
            putHoldGuard(skillID);
            holdMove(skillID, OVERDRIVE_KEY_DOWN_MOVING_N);
        }
    }

    private void holdMove(int skillId, int n) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.getOptByCTSAndSkill(KeyDownMoving, skillId) != null) {
            return;
        }
        Option held = new Option(n, skillId, 0);
        held.xOption = KEY_DOWN_MOVING_X;
        tsm.putCharacterStatValue(KeyDownMoving, held);
        tsm.sendSetStatPacket();
    }

    @Override
    public int getFinalAttackSkill() {
        if (Util.succeedProp(getFinalAttackProc())) {
            int fas = 0;
            if (chr.hasSkill(FINAL_ATTACK_WH)) {
                fas = FINAL_ATTACK_WH;
            }
            if (chr.hasSkill(ADVANCED_FINAL_ATTACK_WH)) {
                fas = ADVANCED_FINAL_ATTACK_WH;
            }
            if (chr.hasSkill(HEXA_FINAL_ATTACK_WH)) {
                fas = HEXA_FINAL_ATTACK_WH;
            }
            return fas;
        } else {
            return super.getFinalAttackSkill();
        }
    }

    private Skill getFinalAtkSkill(Char chr) {
        Skill skill = null;
        if (chr.hasSkill(FINAL_ATTACK_WH)) {
            skill = chr.getSkill(FINAL_ATTACK_WH);
        }
        if (chr.hasSkill(ADVANCED_FINAL_ATTACK_WH)) {
            skill = chr.getSkill(ADVANCED_FINAL_ATTACK_WH);
        }
        if (chr.hasSkill(HEXA_FINAL_ATTACK_WH)) {
            skill = chr.getSkill(HEXA_FINAL_ATTACK_WH);
        }
        return skill;
    }

    private int getFinalAttackProc() {
        Skill skill = getFinalAtkSkill(chr);
        if (skill == null) {
            return 0;
        }
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = chr.getSkill(skill.getSkillId()).getCurrentLevel();
        int proc = si.getValue(prop, slv);

        return proc;
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    private static java.util.Set<Char> getPartyInFieldWithSelf(Char chr) {
        java.util.Set<Char> set = new java.util.LinkedHashSet<>();
        set.add(chr);
        if (chr.getParty() != null) {
            set.addAll(chr.getParty().getPartyMembersInSameField(chr));
        }
        return set;
    }

    /** As GMS: every shot uses up one crossbow arrow (the slot the client names); none left, no shot. */
    @Override
    public boolean useShootObjAmmo(Char chr, net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo sosi) {
        if (chr.getTemporaryStatManager().hasStat(NoBulletConsume)) {
            return true;
        }
        var use = chr.getInventoryByType(net.swordie.ms.enums.InvType.CONSUME);
        net.swordie.ms.client.character.items.Item arrow = use.getItemBySlot(sosi.getProjectileItemPosition());
        if (arrow == null || !ItemConstants.isXBowArrow(arrow.getItemId()) || arrow.getQuantity() <= 0) {
            arrow = use.getItems().stream()
                    .filter(i -> ItemConstants.isXBowArrow(i.getItemId()) && i.getQuantity() > 0)
                    .findFirst().orElse(null);
        }
        if (arrow == null) {
            chr.chatMessage("You have no crossbow arrows.");
            chr.dispose();
            return false;
        }
        chr.consumeItem(arrow);
        return true;
    }

    /**
     * Predator's Pounce marking its prey, as GMS answers it: the mark on the mob (SET_MOB_ADVENTURER_MARK) and the
     * skill's icon, both for time sec.
     */
    private void markPrey(TemporaryStatManager tsm, int skillId, int slv, int mobObjectId) {
        SkillInfo si = SkillData.getSkillInfoOrLog(skillId, "prey mark");
        if (si == null) {
            return;
        }
        int ms = si.getValue(time, slv) * 1000;
        chr.write(UserLocal.setTimedMobAdvMark(skillId, mobObjectId, ms));
        Option icon = new Option(1, skillId, ms);
        icon.setInMillis(true);
        tsm.putCharacterStatValue(IndieBuffIcon, icon, true);
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        TemporaryStatBase tsb = tsm.getTSBByTSIndex(TSIndex.RideVehicle);
        Summon summon;
        Field field = chr.getField();
        Option o1 = new Option();
        switch (skillId) {
            case NATURES_TRUTH: { // Nature's Truth's Soul Resonance (the client asks for it after the Origin; its attacks are the client's)
                SkillInfo rsi = SkillData.getSkillInfoOrLog(skillId, "Nature's Truth");
                if (rsi == null) {
                    break;
                }
                tsm.putCharacterStatValue(NaturesBelief, new Option(1, skillId, rsi.getValue(time, Math.max(1, slv))));
                tsm.sendSetStatPacket();
                break;
            }
            case LURE_BEACON:
                placeLureBeacon(skillId, slv, skillUseInfo);
                break;
            case PREDATORS_POUNCE:
                if (skillUseInfo != null && skillUseInfo.lifeObjectId != 0) {
                    markPrey(tsm, skillId, slv, skillUseInfo.lifeObjectId); // the client names the prey
                }
                break;
            case PREDATORS_POUNCE_LEAP:
                // the leap to the marked prey: Footstool may follow once, and takes this off
                tsm.putCharacterStatValue(PredatorsLeap, new Option(1, skillId, 0));
                break;
            case PREDATORS_POUNCE_FOOTSTOOL:
                if (tsm.hasStat(PredatorsLeap)) {
                    tsm.removeStat(PredatorsLeap);
                }
                break;
            case TRAP_SEED:
                placeTrapSeedArea(skillId, slv, si, skillUseInfo).putOwnerIcon(tsm, 1, si.getValue(time, slv));
                break;
            case PRIMAL_BLOOM: {
                bloomMarks(si, slv);
                // GMS: IndiePMdR (n 0) and IndieNotDamaged (reason 400031075) for the bloom's time
                tsm.putCharacterStatValue(IndiePMdR, new Option(0, PRIMAL_BLOOM, si.getValue(time, slv)), true);
                Option nd = new Option(1, PRIMAL_BLOOM + 1, si.getValue(time, slv));
                tsm.putCharacterStatValue(IndieNotDamaged, nd, true);
                break;
            }
            case OVERBITE: {
                // GMS: IndieNotDamaged (reason 400031077) for t sec
                Option nd = new Option(1, OVERBITE + 1, (int) (si.getValueD(t, slv) * 1000));
                nd.setInMillis(true);
                tsm.putCharacterStatValue(IndieNotDamaged, nd, true);
                break;
            }
            case RIDE_JAGUAR:
                if (chr.getWildHunterInfo() == null
                        || chr.getWildHunterInfo().getIdx() < 0
                        || chr.getWildHunterInfo().getIdx() >= MOUNTS.length) {
                    chr.chatMessage("You haven't selected a jaguar.");
                    return;
                }

                if (tsm.hasStat(RideVehicle)) {
                    tsm.removeStat(RideVehicle);
                    tsm.removeStatsBySkill(skillId);
                    tsm.sendResetStatPacket();
                } else {
                    // GMS sends the Jaguar stat (n 1, no end time) with the ride: without it the client refuses
                    // attacks on the jaguar vehicle
                    tsm.putCharacterStatValue(Jaguar, new Option(1, skillId, 0));
                    tsb.setNOption(MOUNT_JAGUAR_RIDE);
                    tsb.setROption(skillId);
                    tsm.putCharacterStatValue(RideVehicle, tsb.getOption());
                }
                break;
            case CALL_OF_THE_WILD:
                // party Attack Power / Magic ATT +x%: GMS sends it as HowlingAttackDamage (n = x)
                for (Char member : getPartyInFieldWithSelf(chr)) {
                    var mtsm = member.getTemporaryStatManager();
                    mtsm.putCharacterStatValue(HowlingAttackDamage, new Option(si.getValue(x, slv), skillId, si.getValue(time, slv)));
                    if (member != chr) {
                        mtsm.sendSetStatPacket();
                    }
                }
                break;
            case FELINE_BERSERK:
                // v265: u2 sec of invincibility; its stats (and the hypers') are passive
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(u2, slv);
                tsm.putCharacterStatValue(IndieNotDamaged, o1, true);
                // GMS also: BeastFormDamageUp n 1 for the same time
                tsm.putCharacterStatValue(BeastFormDamageUp, new Option(1, skillId, si.getValue(u2, slv)));
                break;
            case BACKSTEP:
                o1.nOption = 1;
                o1.rOption = skillId;
                tsm.putCharacterStatValue(DrawBack, o1);
                break;
            case SHARP_EYES: // x = crit rate%  |  y = max crit dmg%
                // Short nOption is split in  2 bytes,  first one = CritDmg  second one = Crit%
                int cr = si.getValue(x, slv);
                int crDmg = si.getValue(y, slv);
                o1.xOption = cr;
                o1.yOption = crDmg;
                o1.nOption = (cr << 8) + crDmg;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(SharpEyes, o1);
                break;
            case FOR_LIBERTY_WH:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
        }
        tsm.sendSetStatPacket();
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        // off the jaguar by any way: the Jaguar stat goes with the ride
        if (cts == CharacterTemporaryStat.RideVehicle && chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.Jaguar)) {
            chr.getTemporaryStatManager().removeStat(CharacterTemporaryStat.Jaguar);
        }
        super.handleRemoveCTS(cts, o);
    }
}
