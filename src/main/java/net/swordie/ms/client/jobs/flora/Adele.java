package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.AreaDotRect;
import net.swordie.ms.client.character.skills.GraveProclomation;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static net.swordie.ms.life.mob.MobStat.FinalDmgReceived;

/**
 * Created on 14/05/2020.
 *
 * @author Asura
 */
public class Adele extends Job {
    private static final int INFINITY_CAST_INVINCIBLE_SEC = 2; // hardcode-ok: "invincible during casting and disarmament", no stat
    private static final int INFINITY_END_INVINCIBLE_SEC = 3; // hardcode-ok
    private static final org.apache.logging.log4j.Logger DECREE_LOG = org.apache.logging.log4j.LogManager.getLogger(Adele.class);


    // Constants
    public static final int ETHER_CRYSTAL_COUNT = 7; // Max Ether Crystals on Field
    public static final int ETHER_SWORD_COST = 100; // 100 Ether -> 1 Sword
    private static final short SHARD_AREA_DELAY = 3;
    private static final int SHARD_AREA_MS = 1710;


    // Link Skill
    public static final int NOBLE_FIRE_ORIGIN = 150020241; // Link Skill
    public static final int NOBLE_FIRE_LINKED = 80002857; // Link Skill

    // Adele
    public static final int RECALLING_GREATNESS = 150020006;
    public static final int ARTISTIC_RECALL = 150021000;
    public static final int EXCLUSIVE_SPELL = 150021005;
    public static final int MAGIC_CONVERSION = 150020079;

    // 1st Job
    public static final int RUDIMENT = 151000005; // passive
    public static final int PLAIN = 151001000; // Attack
    public static final int SHARD = 151001001; // SecondAtom Creator Skill ( create 5 )
    public static final int LEVITATION = 151001004; // Buff (newFlying)  |  canBeLocked

    // 2nd Job
    public static final int ETHER_CRYSTAL = 151100002; // Summon (MoveAbility: Stop, AssistType: None)
    public static final int MASTERY = 151100014; // passive
    public static final int ATTRIBUTE = 151100015; // passive  |  Heal HP/MP over Time
    public static final int TRAIN = 151100016; // passive
    public static final int ETHER = 151100017; // passive gauge
    private static final int ETHER_STAT_SOURCE = 15002; // the r of every LW_Ether set in 114 GMS packets (Adele Skills 12:57:05)
    public static final int PUNTO = 151101000; // Attack  |  [Trigger Skill]
    public static final int IMPALE = 151101001; // Attack
    public static final int RESONANCE = 151101003; // Attack  |  Rushes to Ether Crystal on Map
    public static final int RESONANCE_COMBO = 151101004; // Attack  |  Rushes to Ether Crystal on Map
    public static final int BOOSTER = 151101005; // Buff (IndieBooster)
    public static final int CREATION = 151100006; // Aether Forge, ON/OFF (v271 id; v265 151101006)
    public static final int CREATION_ATTACK_2_SWORDS = 151101007; // Bonus Skill
    public static final int CREATION_ATTACK_4_SWORDS = 151101008; // Bonus Skill
    public static final int CREATION_ATTACK_6_SWORDS = 151101009; // Bonus Skill
    public static final int WONDER = 151100013; // Aetherial Arms, passive in v271 (v265 151101013, a toggle)

    // 3rd Job
    public static final int ASCENT = 151110006; // passive
    public static final int TOLERANCE = 151110007; // passive
    public static final int CROSS = 151111000; // Attack  |  [Trigger Skill]
    public static final int TERRITORY = 151111001; // Summon (MoveAbility: Stop, AssistType: Attack)
    public static final int GATHERING = 151111002; // Skill  |  Ether Swords from 'ORDER' will return hittings mob in path
    public static final int ORDER = 151111003; // Skill  |  Command Ether Swords from 'CREATION' to target enemies  |  has 'SecondAtom' node in Skill
    public static final int FEATHER = 151111004; // Skill  |  Moves chr back
    public static final int NOBILITY = 151111005; // CTS  |  Redirects some of the damage done to party members in AA to you.

    // 4th Job
    public static final int EXPERT = 151120007; // passive
    public static final int PERFECTION = 151120008; // passive
    public static final int DEMOLITION = 151120009; // passive
    public static final int ATTAIN = 151120010; // passive
    public static final int HIGH_ETHER = 151120012; // passive gauge  |  Enhancement on 'ETHER'
    public static final int DIVIDE = 151121000; // Attack  |  [Trigger Skill]
    public static final int GRAVE = 151121001; // Attack  |  Inflicts Debuff
    public static final int TREAD = 151121002; // Attack  |  InAir
    public static final int BLOSSOM = 151121003; // Skill  |  Ether Swords by 'ORDER' will spin and do damage
    public static final int AETHER_GUARD = 151121004; // Buff  |  100%AsrR
    public static final int LEF_WARRIOR = 151121005; // Buff  | MW
    public static final int LEF_HERO_WILL = 151121006; // Buff  |  100%AsrR & Clear Status

    // Hypers
    public static final int RESONANCE_EXTRA_HEALING = 151120034; // When the Ether Crystal targeted by Resonance disappears, acquire 20 Ether. When using Impale, Ether will no longer be consumed.
    public static final int TERRITORY_PERSIST = 151120035; // #time
    public static final int ATTRIBUTE_HEALING_REINFORCE = 151120037; // #x  |  Additive to 'ATTRIBUTE'
    public static final int NOBILITY_SHIELD_REINFORCE = 151120038; // #x  |  Replacing the Shield% from 'NOBILITY'
    public static final int DIKE_PERSIST = 151120039; // #time

    public static final int SQUALL = 151121040; // Attack  |  Binds Mob  | Lv160
    public static final int MARKER = 151121041; // Skill  |  Creates/Explodes Ether Crystals (Creates up to 10 on Mob Locations)
    public static final int RACE_OF_GOD = 151121042; // Buff  |  IndieDamR

    // V skills
    public static final int RUIN = 400011105; // Attack
    public static final int INFINITE = 400011108; // Buff  |  has 'SecondAtom' node in Skill
    public static final int LEGACY_RESTORATION = 400011109; // Buff  |  30%Damage, +30%Ether Acquisition, Periodically Flap wings dealing dmg <- Wing dmg heals you and party members
    public static final int STORM = 400011136;
    public static final int HEXA_RESONANCE = 151141011; // HEXA Resonance Rush
    public static final int HEXA_GATHERING = 151141014; // HEXA Noble Summons
    public static final int HEXA_IMPALE = 151141010; // HEXA Impale
    public static final int HEXA_ORDER = 151141004; // HEXA Hunting Decree
    public static final int HEXA_BLOSSOM = 151141016; // HEXA Aether Bloom
    public static final int HEXA_SHARD = 151141002; // HEXA Magic Dispatch
    public static final int HEXA_WONDER = 151140003; // HEXA Aetherial Arms (v271 id; always on)
    public static final int HEXA_CREATION = 151140006; // HEXA Aether Forge (v271 id)
    public static final int HEXA_TERRITORY = 151141015; // HEXA Reign of Destruction
    public static final int HEXA_MARKER = 151141017; // HEXA Shardbreaker
    public static final int HEXA_CLEAVE = 151141000;
    public static final int HEXA_CLEAVE_2 = 151141001;
    public static final int HEXA_PLUMMET = 151141005;
    public static final int HEXA_AETHER_FORGE = 151141007;
    public static final int HEXA_AETHER_FORGE_2 = 151141008;
    public static final int HEXA_AETHER_FORGE_3 = 151141009;
    public static final int HEXA_RESONANCE_RUSH = 151141012;
    public static final int TRACE_BLADEBINDER = 1354000;
    public static final int FOUNTAIN_SQUARE_FIELD = 410000300;
    private static final int ARMS_TIMER = -WONDER;
    private static final int FORGE_TIMER = -CREATION;


    public static final int[] triggerSkill = new int[] {
            PUNTO,
            CROSS,
            DIVIDE,
            TREAD,
            HEXA_CLEAVE, HEXA_CLEAVE_2, // HEXA Cleave
            HEXA_PLUMMET, // HEXA Plummet
    };

    public static final int[] etherCrystalSpawningSkill = new int[] {
            CREATION_ATTACK_2_SWORDS,
            CREATION_ATTACK_4_SWORDS,
            CREATION_ATTACK_6_SWORDS,
            ORDER,
            GATHERING,
            BLOSSOM,
            INFINITE,
            HEXA_AETHER_FORGE, HEXA_AETHER_FORGE_2, HEXA_AETHER_FORGE_3, // HEXA Aether Forge hits
            HEXA_GATHERING,
            HEXA_ORDER,
            HEXA_BLOSSOM,
    };

    private ScheduledFuture attributeTimer;
    private ScheduledFuture nobilityAuraTimer;
    private ScheduledFuture aetherGuardEnd;
    private List<Position> offeredShards = new ArrayList<>();

    public static final int[] addedSkills = new int[] {
            ARTISTIC_RECALL,
            EXCLUSIVE_SPELL,
            MAGIC_CONVERSION,
    };

    public Adele(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
            startAttribute();
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isAdele(id);
    }


    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        Char chr = c.getChr();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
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
        Option o1 = new Option();
        Option o2 = new Option();
        Field field = chr.getField();
        if (hasHitMobs && isSpawnEtherCrystalSkill(attackInfo.skillId) && Util.succeedProp(getEtherCrystalSpawnProp(attackInfo.skillId))) {
            MobAttackInfo mai = attackInfo.mobAttackInfo.get(0);
            spawnEtherCrystal(new Position(mai.hitX, mai.hitY));
        }

        switch (attackInfo.skillId) {
            case GRAVE:
                if (hasHitMobs) {
                    Mob mob = attackInfo.mobAttackInfo.get(0).mob;
                    if (mob != null) {
                        if (tsm.hasStat(Grave)) {
                            tsm.removeStat(Grave);
                        }
                        GraveProclomation gp = (GraveProclomation) tsm.getTSBByTSIndex(TSIndex.Grave);

                        gp.setNOption(1);
                        gp.setROption(skillID);
                        gp.setTargetObjId(mob.getObjectId());
                        gp.setDynamicTermSet(false);

                        tsm.putCharacterStatValue(Grave, gp.getOption());
                        tsm.sendSetStatPacket();
                    }
                }
                break;
            case SQUALL:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = si.getValue(time, slv);

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, o1, attackInfo.getMobIds());
                break;
            case GATHERING:
            case HEXA_GATHERING:
                increaseEther(si.getValue(y, slv));
                // no defense debuff any more (x/time gone from the data)
                break;
            case LEGACY_RESTORATION:
                Effect effect = Effect.skillSpecialAffected(skillID, slv, chr.getLevel());
                chr.write(UserPacket.effect(effect));
                field.broadcastPacket(UserRemote.effect(chr.getId(), effect));

                var healed = si.getValue(t, slv);
                Party party = chr.getParty();
                if (party == null) {
                    chr.heal(chr.getHPPerc(healed));
                } else {
                    for (Char pChr : party.getPartyMembersInField(chr)) {
                        pChr.heal(pChr.getHPPerc(healed));
                    }
                }
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    /**
     * A Trigger skill's hit, after its damage and kills as GMS sends it: Aether Forge's swords, Aether Weaving's s
     * aether, Aetherial Arms' MP, u aether for each normal monster the hit killed, then the Aetherial Arms shards.
     */
    @Override
    public void afterAttackDamage(Client c, AttackInfo attackInfo) {
        if (!attackInfo.mobAttackInfo.isEmpty() && isTriggerSkill(attackInfo.skillId)) {
            doCreationAttack();
            bonusConversionOverdriveAttack();
            if (chr.hasSkill(ETHER)) {
                increaseEther(chr.getSkillStatValue(s, ETHER));
            }
            boolean shards = payArmsShards();
            if (chr.hasSkill(ETHER)) {
                int perKill = chr.getSkillStatValue(u, ETHER);
                for (int i = 0; i < killedNormalMobs(attackInfo); i++) {
                    increaseEther(perKill);
                }
            }
            if (shards) {
                createShardSecondAtoms(chr.getPosition());
            }
        }
        super.afterAttackDamage(c, attackInfo);
    }

    private static int killedNormalMobs(AttackInfo attackInfo) {
        return (int) attackInfo.mobAttackInfo.stream()
                .filter(mai -> mai.mob != null && mai.mob.getHp() <= 0 && !mai.mob.isBoss())
                .count();
    }

    /** Aetherial Arms: a shard burst every x sec. of Trigger hits, paid with y MP. */
    private boolean payArmsShards() {
        int arms = chr.getSkillLevel(HEXA_WONDER) > 0 ? HEXA_WONDER : WONDER;
        if (chr.hasSkillOnCooldown(ARMS_TIMER) || !chr.hasSkill(arms) || !chr.hasSkill(SHARD)) {
            return false;
        }
        chr.addSkillCoolTime(ARMS_TIMER, Math.max(1, chr.getSkillStatValue(x, arms)) * 1000);
        chr.healMP(-chr.getSkillStatValue(y, arms));
        return true;
    }

    @Override
    public void handleShootObj(Char chr, ShootObjectSkillInfo sosi) {
        var skillId = sosi.getSkillId();
        switch (skillId) {
            case IMPALE:
            case HEXA_IMPALE:
                applyEtherCon(skillId);
                break;
        }
        super.handleShootObj(chr, sosi);
    }

    public boolean isTriggerSkill(int skillId) {
        return Arrays.stream(triggerSkill).anyMatch(s -> s == skillId);
    }

    public boolean isSpawnEtherCrystalSkill(int skillId) {
        return Arrays.stream(etherCrystalSpawningSkill).anyMatch(s -> s == skillId);
    }

    // Grave Proclamation
    public int getGraveTarget() {
        Mob mob = chr.getField().getMobs().stream()
                .filter(m -> m.getTemporaryStat().hasCurrentMobStat(FinalDmgReceived) && m.getTemporaryStat().getCurrentOptionsByMobStat(FinalDmgReceived).chr == chr)
                .findFirst()
                .orElse(null);
        return mob != null ? mob.getObjectId() : 0;
    }


    // Creation Attack
    public void doCreationAttack() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!chr.hasSkill(CREATION) || !tsm.hasStat(LW_Creation) || chr.hasSkillOnCooldown(FORGE_TIMER)) {
            return;
        }

        var swords = Math.min(3, getEtherSwords());
        if (swords == 0) {
            return;
        }
        int shownId = getCreationSourceId() == HEXA_CREATION ? HEXA_AETHER_FORGE : CREATION_ATTACK_2_SWORDS;
        chr.write(UserLocal.aetherForgeAttack(shownId + swords - 1));
        int cooldown = getCreationAttackCooldown();
        chr.addSkillCoolTime(FORGE_TIMER, cooldown);
        // the cooldown table starts it already on a Skewering request
        if (!chr.hasSkillOnCooldown(shownId)) {
            chr.addSkillCoolTime(shownId, cooldown);
        }
    }

    /** Aether Forge's t sec., s sec. shorter for each of the 3rd and 4th job advancements. */
    public int getCreationAttackCooldown() {
        int source = getCreationSourceId();
        SkillInfo si = SkillData.getSkillInfoById(source);
        if (si == null) {
            return 0;
        }
        int slv = Math.max(1, chr.getSkillLevel(source));
        int advancements = chr.getJob() == JobConstants.JobEnum.ADELE_4.getJobId() ? 2
                : chr.getJob() == JobConstants.JobEnum.ADELE_3.getJobId() ? 1 : 0;
        return (int) Math.round((si.getValueD(t, slv) - advancements * si.getValue(s, slv)) * 1000);
    }

    // Ether Crystal
    public int getEtherCrystalsOnFieldCount() {
        return (int) chr.getField().getSummons().stream().filter(s -> s.getChr() == chr && s.getSkillID() == ETHER_CRYSTAL).count();
    }

    public void removeEarliestEtherCrystal() {
        Summon crystal = new ArrayList<>(chr.getField().getSummons()).stream().filter(s -> s.getChr() == chr && s.getSkillID() == ETHER_CRYSTAL).min(Comparator.comparingInt(Life::getObjectId)).orElse(null);
        if (crystal == null) {
            return;
        }
        chr.getField().removeSummon(crystal);
    }

    public void removeNearbyEtherCrystal(Position position) {
        Rect rect = position.getRectAround(SkillData.getSkillInfoById(ETHER_CRYSTAL).getFirstRect());
        Summon crystal = chr.getField().getSummonByChrAndSkillIdInRect(chr, ETHER_CRYSTAL, rect);
        if (crystal != null) {
            chr.getField().removeSummon(crystal);
        }
    }

    public boolean canSpawnEtherCrystal() {
        return getEtherCrystalsOnFieldCount() < ETHER_CRYSTAL_COUNT;
    }

    public void spawnEtherCrystal(Position position) {
        spawnEtherCrystal(position, false, true);
    }

    /** @param startsCooldown a crystal from a hit starts the 4 s wait; Shard Breaker's and the client's own cast don't */
    private void spawnEtherCrystal(Position position, boolean byShardBreaker, boolean startsCooldown) {
        if (chr.hasSkillOnCooldown(ETHER_CRYSTAL) || (!chr.hasSkill(ETHER_CRYSTAL) && !byShardBreaker)) {
            return;
        }

        removeNearbyEtherCrystal(position);

        // If
        if (!canSpawnEtherCrystal()) {
            removeEarliestEtherCrystal();
        }

        Field field = chr.getField();
        Summon crystal = Summon.getSummonByNoCTS(chr, ETHER_CRYSTAL, 1);
        crystal.setMoveAbility(MoveAbility.Stop);
        crystal.setAssistType(AssistType.None);
        crystal.setCurFoothold((short) 0);
        crystal.setPosition(position);

        field.spawnSummonAndRemoveOld(crystal);
        if (startsCooldown) {
            chr.addSkillCoolTime(ETHER_CRYSTAL, 4000);
        }
    }

    public int getEtherCrystalSpawnProp(int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        var slv = 1;
        switch (skillId) {
            case CREATION_ATTACK_2_SWORDS:
            case CREATION_ATTACK_4_SWORDS:
            case CREATION_ATTACK_6_SWORDS:
                si = SkillData.getSkillInfoById(CREATION);
                return si == null ? 0 : si.getValue(q, slv); // gone from the v271 data

            case HEXA_AETHER_FORGE: // HEXA Aether Forge hits: the Forge's q
            case HEXA_AETHER_FORGE_2:
            case HEXA_AETHER_FORGE_3:
                si = SkillData.getSkillInfoById(HEXA_CREATION);
                return si == null ? 0 : si.getValue(q, slv); // gone from the v271 data

            case GATHERING:
            case HEXA_GATHERING:
                return si.getValue(s, slv); // "each attack has an s% chance" (q is another value)

            case ORDER:
            case HEXA_ORDER:
            case BLOSSOM:
            case HEXA_BLOSSOM:
            case INFINITE:
                return si.getValue(prop, slv);
        }
        return 0;
    }



    // Ether
    public void updateEther(int ether) {
        var etherSkill = getEtherSkill();
        if (etherSkill == 0) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();

        var oldEther = getEther();
        ether = Math.max(0, Math.min(ether, getMaxEther()));

        if (ether == oldEther && tsm.hasStat(LW_Ether)) {
            return;
        }
        if (ether == 0) {
            tsm.removeStat(LW_Ether, false);
        } else {
            o.nOption = ether;
            o.rOption = ETHER_STAT_SOURCE;
            tsm.putCharacterStatValue(LW_Ether, o);
            tsm.sendSetStatPacket();
        }

        if (tsm.hasStat(LW_Creation)) {
            updateCreation(oldEther, ether);
        }
    }

    public int getEther() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(LW_Ether)) {
            return 0;
        }
        return tsm.getOption(LW_Ether).nOption;
    }

    public int getEtherSwords() {
        return getEther() / ETHER_SWORD_COST;
    }

    public void increaseEther(int incEther) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(LW_Restore)) {
            incEther += (incEther / 100D) * tsm.getOption(LW_Restore).xOption;
        }
        updateEther(getEther() + incEther);
    }

    public void decreaseEther(int decEther) {
        updateEther(getEther() - decEther);
    }

    public void applyEtherCon(int skillId) {
        var con = getEtherCon(skillId);
        if (con > 0) {
            decreaseEther(getEtherCon(skillId));
        }
    }

    /** Aether Weaving's z aether, given each time the client's interval timer asks for it. */
    public void weaveEther() {
        if (chr.hasSkill(ETHER)) {
            increaseEther(chr.getSkillStatValue(z, ETHER));
        }
    }

    public int getEtherSkill() {
        if (chr.hasSkill(HIGH_ETHER)) {
            return HIGH_ETHER;
        } else if (chr.hasSkill(ETHER)) {
            return ETHER;
        } else {
            return 0;
        }
    }

    public int getMaxEther() {
        if (chr.hasSkill(HIGH_ETHER)) {
            return 400;
        }
        if (chr.hasSkill(ETHER)) {
            return 300;
        }
        return 0;
    }

    public int getEtherCon(int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return 0;
        }
        var slv = chr.getSkillLevel(skillId);
        if (slv <= 0) {
            return 0;
        }
        switch (skillId) {
            case IMPALE:
            case HEXA_IMPALE:
                if (chr.hasSkill(RESONANCE_EXTRA_HEALING)) { // Does not consume aether when using Impale
                    return 0;
                }
                return si.getValue(y, slv);
            case FEATHER:
                return si.getValue(y, slv);
        }
        return 0;
    }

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
        Field field = chr.getField();
        applyEtherCon(skillId);
        switch (skillId) {
            case ETHER_CRYSTAL:
                Position pos = inPacket.decodePosition();
                spawnEtherCrystal(pos, false, false);
                break;
            case RESONANCE:
            case HEXA_RESONANCE:
                var crystalObjId = inPacket.decodeInt();
                Life life = field.getLifeByObjectID(crystalObjId);
                if (life instanceof Summon) {
                    field.removeSummon((Summon) life);
                }
                if (chr.hasSkill(RESONANCE_EXTRA_HEALING)) {
                    increaseEther(chr.getSkillStatValue(x, RESONANCE_EXTRA_HEALING));
                }
                break;
            case SHARD: // Utilises new 'SecondAtom'
            case HEXA_SHARD:
                createShardSecondAtoms(chr.getPosition());
                break;
            case LEVITATION:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                o1.setInMillis(true);
                tsm.putCharacterStatValue(NewFlying, o1);
                break;
            case BOOSTER:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieBooster, o1);
                break;
            case WONDER: // OF/OFF
            case HEXA_WONDER:
                if (tsm.hasStatBySkillId(skillId)) {
                    tsm.removeStatsBySkill(skillId);
                } else {
                    o1.nOption = 1;
                    o1.rOption = skillId;
                    tsm.putCharacterStatValue(LW_Wonder, o1);
                }
                break;
            case CREATION:
            case HEXA_CREATION:
                if (tsm.hasStatBySkillId(skillId)) {
                    tsm.removeStatsBySkill(skillId);
                } else {
                    var swords = Math.min(3, getEtherSwords());
                    o1.nOption = 1;
                    o1.rOption = skillId;
                    tsm.putCharacterStatValue(LW_Creation, o1);
                    createCreation(swords * 2);
                }
                break;
            case LEF_HERO_WILL:
                chr.getTemporaryStatManager().removeAllDebuffs();
                break;
            case TERRITORY:
            case HEXA_TERRITORY:
                Position position = inPacket.decodePosition();

                Summon territory = Summon.getSummonByNoCTS(chr, skillId, slv);
                int persist = skillId == TERRITORY ? chr.getSkillStatValue(time, TERRITORY_PERSIST) : 0; // HEXA's time already includes it
                territory.setSummonTerm(si.getValue(time, slv) + persist);
                territory.setPosition(position);
                territory.setMoveAbility(MoveAbility.Stop);
                territory.setCurFoothold((short) field.findFootHoldIdBelow(position));

                field.spawnSummonAndRemoveOld(territory);
                break;
            case RACE_OF_GOD:
                o1.nOption = si.getValue(indieDamR, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            case INFINITE:
                o1.nOption = 0;
                o1.rOption = skillId + 100; // oof
                o1.tOption = si.getValue(y, slv);
                tsm.putCharacterStatValue(EVA, o1);
                o2.nOption = 1;
                o2.rOption = skillId;
                o2.tOption = INFINITY_CAST_INVINCIBLE_SEC;
                tsm.putCharacterStatValue(IndieNotDamaged, o2, true);

                createInfiniteEtherSwordSecondAtoms(slv);
                break;
            case LEGACY_RESTORATION:
                o1.nOption = 1;
                o1.xOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(LW_Restore, o1);
                o2.nOption = si.getValue(y, slv);
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o2);
                break;
            case NOBILITY:
                o1.nOption = slv;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                o1.xOption = chr.getId();
                o1.yOption = si.getValue(y, slv) + chr.getSkillStatValue(x, NOBILITY_SHIELD_REINFORCE);
                o1.chr = chr;
                tsm.putCharacterStatValue(LW_Nobility, o1);
                EventManager.stopTimer(nobilityAuraTimer);
                var interval = 500;
                var executes = o1.tOption / interval;
                nobilityAuraTimer = EventManager.addFixedRateEvent(this::doNobility, 0, interval, executes);
                break;
            case ORDER:
            case HEXA_ORDER:
                var size = inPacket.decodeByte();
                var targetObjId = 0;
                for (int i = 0; i < size; i++) {
                    targetObjId = inPacket.decodeInt();
                }
                inPacket.decodeArr(3);
                position = inPacket.decodePositionInt();
                var oldEther = getEther();
                createEtherSwordSecondAtoms(targetObjId, position);
                updateCreation(oldEther, getEther());
                break;
            case MARKER:
            case HEXA_MARKER:
                offerShards(skillId, si, slv, skillUseInfo.positions);
                break;
            case FEATHER:
                break;
            case STORM:
                o1.nOption = getActiveEtherSwordsCount();
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(DevilishPower, o1);
                break;
        }
        tsm.sendSetStatPacket();
    }

    /** Shardbreaker: offers a shard rect at each spot the client picked; the client answers with the rects it keeps. */
    private void offerShards(int skillId, SkillInfo si, int slv, List<Position> spots) {
        Rect shardRect = si == null ? null : si.getLastRect();
        if (shardRect == null) {
            DECREE_LOG.warn("Shardbreaker {} has no shard rect at level {}", skillId, slv);
            return;
        }
        offeredShards = new ArrayList<>(spots);
        List<AreaDotRect> rects = new ArrayList<>();
        for (int i = 0; i < spots.size(); i++) {
            rects.add(new AreaDotRect(i + 1, spots.get(i).getRectAround(shardRect)));
        }
        chr.write(UserLocal.createMultiAreaDotInfo(skillId, rects));
    }

    /** The shard areas for the rects the client kept; when they go, the client casts its Aether Crystals itself. */
    public void createShards(int skillId, List<AreaDotRect> rects) {
        int slv = chr.getSkillLevel(skillId);
        if ((skillId != MARKER && skillId != HEXA_MARKER) || slv <= 0 || offeredShards.isEmpty()) {
            DECREE_LOG.warn("Character {} sent shard rects for skill {} with none offered", chr.getId(), skillId);
            return;
        }
        List<Position> spots = offeredShards;
        offeredShards = new ArrayList<>();
        boolean first = true;
        for (AreaDotRect r : rects) {
            if (r.index() < 1 || r.index() > spots.size()) {
                continue;
            }
            AffectedArea shard = AffectedArea.getPassiveAA(chr, skillId, slv, spots.get(r.index() - 1));
            shard.setRect(r.rect());
            shard.setDelay(SHARD_AREA_DELAY);
            shard.setDuration(SHARD_AREA_MS);
            shard.setGroupLead(first);
            first = false;
            chr.getField().spawnAffectedArea(shard, shard.getLifeMs());
        }
    }

    private void doNobility() {
        var tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(LW_Nobility)) {
            EventManager.stopTimer(nobilityAuraTimer);
            return;
        }

        var party = chr.getParty();
        if (party == null) {
            return;
        }

        var slv = chr.getSkillLevel(NOBILITY);
        var rect = chr.getRectAround(SkillData.getSkillInfoById(NOBILITY).getFirstRect());
        var chrList = party.getPartyMembersInField(chr).stream()
                .filter(pChr -> pChr != chr
                        && (!pChr.getTemporaryStatManager().hasStat(LW_Nobility) || pChr.getTemporaryStatManager().getOption(LW_Nobility).chr == chr))
                .collect(Collectors.toList());

        for (var pChr : chrList) {
            var pTsm = pChr.getTemporaryStatManager();
            if (rect.hasPositionInside(pChr.getPosition())) {
                var opt = new Option(slv, NOBILITY, 0);
                opt.chr = chr;
                opt.xOption = chr.getId();
                opt.yOption = tsm.getOption(LW_Nobility).yOption;
                pTsm.putCharacterStatValue(LW_Nobility, opt);
                pTsm.sendSetStatPacket();
            } else {
                pTsm.removeStatsBySkill(NOBILITY);
            }
        }
    }

    @Override
    public int alterCooldownSkill(int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (skillId == ETHER_CRYSTAL) {
            return 0;
        }
        return super.alterCooldownSkill(skillId, slv, attackInfo, sui, source);
    }

    /** The swords belong to HEXA Aether Forge once it's learned (as the v265 reference does), so they hit with its data */
    private int getCreationSourceId() {
        return chr.getSkillLevel(HEXA_CREATION) > 0 ? HEXA_CREATION : CREATION;
    }

    public void createCreation(int swords) {
        int chrId = chr.getId();
        Position position = chr.getPosition();
        List<SecondAtom> secondAtomList = new ArrayList<>();
        for (int i = 1; i <= swords; i++) {
            SecondAtom sa = new SecondAtom(i, i, 0, chrId, 0,
                    getCreationSourceId(), 100, 100, 0, 0, 0, 1,
                    position, new ArrayList<>());
            secondAtomList.add(sa);
        }
        if (secondAtomList.size() > 0) {
            chr.spawnSecondAtoms(secondAtomList);
        }
    }

    public void updateCreation(int oldEther, int newEther) {
        if ((oldEther / 100) == (newEther / 100) || oldEther == newEther) {
            return;
        }

        var chrId = chr.getId();

        boolean create = oldEther < newEther;
        List<Integer> changedList = new ArrayList<>();

        // Create
        if (oldEther < 100 && newEther >= 100) { // Create 1, 2
            changedList.add(1);
            changedList.add(2);
        } else if (oldEther < 200 && newEther >= 200) { // Create 3, 4
            changedList.add(3);
            changedList.add(4);
        } else if (oldEther < 300 && newEther >= 300) { // Create 5, 6
            changedList.add(5);
            changedList.add(6);
        }

        // Remove
        if (oldEther >= 100 && newEther < 100) { // Remove 1, 2
            changedList.add(1);
            changedList.add(2);
        } else if (oldEther >= 200 && newEther < 200) { // Remove 3, 4
            changedList.add(3);
            changedList.add(4);
        } else if (oldEther >= 300 && newEther < 300) { // Remove 5, 6
            changedList.add(5);
            changedList.add(6);
        }


        if (changedList.size() > 0) {
            if (!create) {
                chr.removeSecondAtom(changedList);
            } else {
                List<SecondAtom> secondAtomList = new ArrayList<>();
                Position position = chr.getPosition();
                for (int i : changedList) {
                    secondAtomList.add(new SecondAtom(i, i, 0, chrId,
                            getCreationSourceId(), 0, 0, 0, 0, 0, 0, 1,
                            position, new ArrayList<>()));
                }
                chr.spawnSecondAtoms(secondAtomList);
            }
        }
    }

    public void removeCreationSwords() {
        chr.removeSecondAtom(Arrays.asList(1, 2, 3, 4, 5, 6));
    }

    public void createInfiniteEtherSwordSecondAtoms(int slv) {
        var chrId = chr.getId();
        List<SecondAtom> secondAtomList = new ArrayList<>();
        SkillInfo si = SkillData.getSkillInfoById(INFINITE);
        var swordsCreated = si.getValue(bulletCount, slv);
        SecondAtomInfo sai = si.getSecondAtomInfos().get(0);
        var dataIndex = sai.getDataIndex();
        var createDelay = sai.getCreateDelay();
        var enableDelay = sai.getEnableDelay();
        var rotate = sai.getRotate();
        var expire = sai.getExpire();
        var attackableCount = sai.getAttackableCount();
        for (int i = 0; i< swordsCreated; i++) {
            SecondAtom sa = new SecondAtom(chr.getNewSecondAtomKey(), dataIndex, 1, chrId, getGraveTarget(),
                    INFINITE, createDelay, enableDelay, rotate, expire, 0, attackableCount, new Position(), new ArrayList<>());
            secondAtomList.add(sa);
        }
        chr.spawnSecondAtoms(secondAtomList, true);
    }

    public void createEtherSwordSecondAtoms(int target, Position position) {
        // the client tracks Aether Forge's toggle; LW_Creation is gone after a relog
        if (!chr.hasSkill(CREATION) || (!chr.hasSkill(ORDER) && !chr.hasSkill(HEXA_ORDER))) {
            DECREE_LOG.info("[Adele] {} Hunting Decree: no Aether Forge / Hunting Decree skill", chr.getName());
            return;
        }
        var chrId = chr.getId();
        List<SecondAtom> secondAtomList = new ArrayList<>();
        int decreeId = chr.getSkillLevel(HEXA_ORDER) > 0 ? HEXA_ORDER : ORDER; // HEXA Hunting Decree once learned
        SkillInfo si = SkillData.getSkillInfoById(decreeId);
        int swords = getEtherSwords();
        if (swords == 0) {
            DECREE_LOG.info("[Adele] {} Hunting Decree: not enough Aether ({} of {})", chr.getName(), getEther(), ETHER_SWORD_COST);
            return;
        }
        int key = 0;
        for (SecondAtomInfo sai : si.getSecondAtomInfos()) {
            var dataIndex = sai.getDataIndex();
            var createDelay = sai.getCreateDelay();
            var enableDelay = sai.getEnableDelay();
            var rotate = sai.getRotate();
            var expire = sai.getExpire() > 0 ? sai.getExpire()
                    : SkillData.getSkillInfoById(ORDER).getSecondAtomInfos().get(0).getExpire(); // HEXA's data has none
            if (SkillChangeConstants.HUNTING_DECREE_AFFECTED_BY_BUFF_DURATION) {
                long buffTimeR = chr.getTotalStat(BaseStat.buffTimeR); // includes the 100% base;
                expire = Math.min(SkillChangeConstants.HUNTING_DECREE_DURATION_CAP, (int) ((expire * buffTimeR) / 100D));
            }
            var attackableCount = sai.getAttackableCount();
            List<Integer> customList = sai.getCustomList();
            int index = Math.min(swords, Math.min(customList.size(), sai.getExtraPosList().size()) - 1);
            if (index < 0) {
                continue;
            }
            var customRotation = customList.get(index);
            var posOffset = sai.getExtraPosList().get(index);
            SecondAtom sa = new SecondAtom(chr.getNewSecondAtomKey(), dataIndex, key++, chrId, getGraveTarget() == 0 ? target : getGraveTarget(),
                    decreeId, createDelay, enableDelay, rotate, expire, customRotation, attackableCount, position.add(posOffset), customList)
                    .withoutGroup();
            secondAtomList.add(sa);
        }
        decreaseEther(ETHER_SWORD_COST);
        chr.spawnSecondAtoms(secondAtomList);
    }

    /**
     * Magic Dispatch's shards in the data's order and places while the character faces right; facing left each one's
     * x offset and angle are mirrored and the atom carries the first flag.
     */
    public void createShardSecondAtoms(Position position) {
        if (!chr.hasSkill(SHARD)) {
            return;
        }

        int shardId = chr.getSkillLevel(HEXA_SHARD) > 0 ? HEXA_SHARD : SHARD; // HEXA Magic Dispatch once learned
        SkillInfo si = SkillData.getSkillInfoById(shardId);

        var chrId = chr.getId();
        List<SecondAtom> secondAtomList = new ArrayList<>();
        boolean left = chr.isLeft();
        int key = 0;
        for (SecondAtomInfo sai : si.getSecondAtomInfos()) {
            Position offset = sai.getPosition();
            int rotate = sai.getRotate();
            if (left) {
                offset = new Position(-offset.getX(), offset.getY());
                rotate = -rotate;
            }
            SecondAtom sa = new SecondAtom(chr.getNewSecondAtomKey(), sai.getDataIndex(), key++, chrId, 0,
                    shardId, sai.getCreateDelay(), sai.getEnableDelay(), rotate, sai.getExpire(), 0,
                    sai.getAttackableCount(), position.add(offset), sai.getCustomList()).withoutGroup();
            secondAtomList.add(left ? sa.special() : sa);
        }

        chr.spawnSecondAtoms(secondAtomList);
    }

    public int getActiveEtherSwordsCount() {
        return (int) chr.getSecondAtoms().values().stream().filter(sa -> sa.getSource() == ORDER || sa.getSource() == HEXA_ORDER).count();
    }

    private void startAttribute() {
        if (!chr.hasSkill(ATTRIBUTE)) {
            return;
        }
        Skill skill = chr.getSkill(ATTRIBUTE);
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        var slv = chr.getSkillLevel(skill.getSkillId());
        int interval = si.getValue(y, slv);
        EventManager.stopTimer(attributeTimer);
        if (interval > 0) {
            attributeTimer = EventManager.addFixedRateEvent(this::doAttributeHeal, interval, interval, TimeUnit.MILLISECONDS);
        }
    }

    private void doAttributeHeal() {
        var skillId = ATTRIBUTE;
        if (!chr.hasSkill(skillId)) {
            EventManager.stopTimer(attributeTimer);
        } else {
            SkillInfo si = SkillData.getSkillInfoById(skillId);
            var slv = chr.getSkillLevel(skillId);
            var hpR = si.getValue(x, slv) + chr.getSkillStatValue(x, ATTRIBUTE_HEALING_REINFORCE);
            chr.heal(chr.getHPPerc(hpR));
            chr.healMP(chr.getMPPerc(hpR));
        }
    }

    @Override
    public void handleSkillPrepareStart(Char chr, int skillId, SkillUseInfo sui) {
        if (skillId == RUIN) {
            chr.setSkillCooldown(skillId, sui.slv); // hardcode-ok
        }
        super.handleSkillPrepareStart(chr, skillId, sui);
    }

    @Override
    public void stopTimers() {
        EventManager.stopTimer(attributeTimer);
        EventManager.stopTimer(nobilityAuraTimer);
        EventManager.stopTimer(aetherGuardEnd);

        super.stopTimers();
    }

    /** Aether Guard: invincible and floating for dummyStr2 sec. at the cast, the guard itself while the key is held. */
    @Override
    public void handleKeyDownSkill(Char chr, int skillID, InPacket inPacket) {
        if (skillID == AETHER_GUARD) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            SkillInfo si = SkillData.getSkillInfoById(skillID);
            int slv = chr.getSkillLevel(skillID);
            int held = si.getValue(q, slv) + chr.getSkillStatValue(x, DIKE_PERSIST);
            int invincible = si.getValue(dummyStr2, slv);

            tsm.putCharacterStatValue(NotDamaged, new Option(1, skillID, invincible), true);
            tsm.putCharacterStatValue(KeyDownEnable, new Option(1, skillID, held), true);
            tsm.putCharacterStatValue(LW_Dike, new Option(1, skillID, 0), true);
            tsm.putCharacterStatValue(IndieNoKnockBack, new Option(1, skillID, held), true);
            tsm.putCharacterStatValue(IndieHitDamageInclHPR, new Option(-si.getValue(x, slv), skillID, held), true);
            tsm.putCharacterStatValue(IndieFloating, new Option(1, skillID, invincible), true);
            tsm.putCharacterStatValue(IndieAntiMagicShell, new Option(1, skillID, held), true);
            tsm.sendSetStatPacket();
            EventManager.stopTimer(aetherGuardEnd);
            aetherGuardEnd = EventManager.addEvent(this::endAetherGuard, held, TimeUnit.SECONDS);
        }
        super.handleKeyDownSkill(chr, skillID, inPacket);
    }

    /** The guard ends with the key (the cast's invincibility runs out on its own); t sec. off the cooldown per second left. */
    @Override
    public void handleCancelKeyDownSkill(Char chr, int skillID) {
        if (skillID == AETHER_GUARD) {
            EventManager.stopTimer(aetherGuardEnd);
            endAetherGuard();
            return; // no call to super as we have to set Skill Cooldown ourselves
        }
        super.handleCancelKeyDownSkill(chr, skillID);
    }

    /** The key let go, or its time up without the client's cancel: Dike (sent without a time) goes with the rest. */
    void endAetherGuard() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.getOptByCTSAndSkill(LW_Dike, AETHER_GUARD) == null) {
            return;
        }
        var si = SkillData.getSkillInfoById(AETHER_GUARD);
        var slv = chr.getSkillLevel(AETHER_GUARD);
        long remainingMs = tsm.getRemainingTime(IndieHitDamageInclHPR, AETHER_GUARD);
        long cooldownMs = si.getValue(cooltime, slv) * 1000L - Math.round(si.getValueD(t, slv) * remainingMs);

        tsm.removeStatsBySkillExcept(AETHER_GUARD, NotDamaged);
        chr.addSkillCoolTime(AETHER_GUARD, (int) Math.max(0, cooldownMs));
    }


    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option option) {
        if (cts.equals(LW_Nobility)) {
            EventManager.stopTimer(nobilityAuraTimer);
            if (chr.getParty() != null) {
                var chrList = chr.getParty().getPartyMembersInField(chr);
                for (var fChr : chrList) {
                    if (fChr == chr) {
                        continue;
                    }

                    fChr.getTemporaryStatManager().removeStatsBySkill(NOBILITY);
                }
            }
        }
        if (cts.equals(LW_Creation)) {
            removeCreationSwords();
        }
        if (cts.equals(EVA) && option.rOption == INFINITE + 100) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            Option o = new Option();
            o.nOption = 1;
            o.rOption = INFINITE;
            o.tOption = INFINITY_END_INVINCIBLE_SEC;
            tsm.putCharacterStatValue(IndieNotDamaged, o, true);
            tsm.sendSetStatPacket();
        }
        super.handleRemoveCTS(cts, option);
    }

    @Override
    public void updateTimerSkill() {
        EventManager.stopTimer(attributeTimer);
        startAttribute();
        super.updateTimerSkill();
    }

    @Override
    public void onLeaveParty() {
        if (chr.getParty() != null) {
            var chrList = chr.getParty().getPartyMembersInField(chr);
            for (var fChr : chrList) {
                if (fChr == chr) {
                    continue;
                }

                fChr.getTemporaryStatManager().removeStatsBySkill(NOBILITY);
            }
        }

        super.onLeaveParty();
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        List<SecondAtom> saList = new ArrayList<>(chr.getSecondAtoms().values());
        if (saList.size() > 0) {
            saList.forEach(SecondAtom::updateRemainingTime);
            saList = SecondAtomPool.clientVerified(saList);
            if (!saList.isEmpty()) {
                chr.getField().broadcastPacket(SecondAtomPool.createMultipleSecondAtoms(chr, saList));
            }
        }

        if (chr.getParty() != null) {
            var chrList = chr.getParty().getPartyMembersInField(chr);
            for (var fChr : chrList) {
                if (fChr == chr) {
                    continue;
                }

                fChr.getTemporaryStatManager().removeStatsBySkill(NOBILITY);
            }
        }

        super.onWarp(oldField, newField);
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setPosMap(FOUNTAIN_SQUARE_FIELD);
        cs.setLevel(10);
        chr.setJob(JobConstants.JobEnum.ADELE_1.getJobId());
        chr.addSpToJobByCurrentJob(5);
        cs.setStr(5);
        cs.setDex(5);
        cs.setInt(5);
        cs.setLuk(5);
        cs.setAp(4 + cs.getLevel() * 5);
        cs.setHp(450);
        cs.setMaxHp(450);
        cs.setMp(300);
        cs.setMaxMp(300);
        Item item = ItemData.getItemDeepCopy(TRACE_BLADEBINDER);
        chr.addItemToInventory(item);
        chr.addSkill(LEVITATION, 0, 1);

        chr.getAvatarData().getAvatarLook().setEarStyle(EarStyle.Flora2);
    }

    /** The tutorial's first map (The Void). */
    public static final int TUTORIAL_MAP = 993162001;

    /**
     * A player's new Adele (LoginHandler): Lv. 1 with the beginner job in the tutorial's first map, which asks SKIP or
     * PLAY. Journey bots are made with {@link #setCharCreationStats} (Lv. 10 in Ristonia).
     */
    @Override
    public boolean setTutorialCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.getAvatarData().getCharacterStat().setPosMap(TUTORIAL_MAP);
        chr.addItemToInventory(ItemData.getItemDeepCopy(TRACE_BLADEBINDER));
        chr.addSkill(LEVITATION, 0, 1);
        chr.getAvatarData().getAvatarLook().setEarStyle(EarStyle.Flora2);
        return true;
    }

    @Override
    public void handleLevelUp() {
        super.handleLevelUp();
        if (!net.swordie.ms.client.character.JobPathModule.classHandlesAdvancement(chr)) {
            return; // job path chosen with @job, or a reborn character: JobPathModule advances it
        }
        var level = chr.getLevel();
        if (level == 10) {
            chr.advanceJob(JobConstants.JobEnum.ADELE_1.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 5);
        } else if (level == 30) {
            chr.advanceJob(JobConstants.JobEnum.ADELE_2.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 4);
        } else if (level == 60) {
            chr.advanceJob(JobConstants.JobEnum.ADELE_3.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 5);
        } else if (level == 100) {
            chr.advanceJob(JobConstants.JobEnum.ADELE_4.getJobId()); // + its advancement SP
            chr.addStatAndSendPacket(Stat.ap, 5);
        } else if (level == 200) {
            chr.addSkill(RECALLING_GREATNESS, 10, 10);
        }

    }

}
