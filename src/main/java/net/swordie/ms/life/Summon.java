package net.swordie.ms.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.ItemBuffs;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.archer.Archer;
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.adventurer.archer.Marksman;
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.jobs.adventurer.magician.FirePoison;
import net.swordie.ms.client.jobs.adventurer.pirate.Corsair;
import net.swordie.ms.client.jobs.adventurer.pirate.Jett;
import net.swordie.ms.client.jobs.adventurer.thief.BladeMaster;
import net.swordie.ms.client.jobs.adventurer.thief.NightLord;
import net.swordie.ms.client.jobs.adventurer.thief.Thief;
import net.swordie.ms.client.jobs.adventurer.warrior.DarkKnight;
import net.swordie.ms.client.jobs.anima.HoYoung;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.client.jobs.common.ItemSkillHandler;
import net.swordie.ms.client.jobs.cygnus.BlazeWizard;
import net.swordie.ms.client.jobs.cygnus.NightWalker;
import net.swordie.ms.client.jobs.cygnus.WindArcher;
import net.swordie.ms.client.jobs.flora.Illium;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.jobs.resistance.Mechanic;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.client.jobs.resistance.demon.Demon;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.function.BiFunction;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 1/6/2018.
 */
public class Summon extends Life {
    private static final int COPY_OBJECT_ID_BASE = 13371337;
    public static final byte STAND_RIGHT = 4;
    public static final byte STAND_LEFT = 5;
    public static final short NO_FOOTHOLD = 0;

    private static final Logger log = LogManager.getLogger();

    private Char chr;
    private int skillID;
    private int bulletID;
    private int summonTerm;
    private boolean replaced;
    private boolean recast;
    private int charLevel;
    private int slv;
    private AssistType assistType;
    private EnterType enterType;
    private byte teslaCoilState;
    private boolean flyMob;
    private boolean beforeFirstAttack;
    private boolean jaguarActive;
    private boolean attackActive;
    private short curFoothold;
    private AvatarLook avatarLook;
    private List<Position> teslaCoilPositions = new ArrayList<>();
    private MoveAbility moveAbility;
    private Position[] kishinPositions = new Position[2];
    private int maxHP;
    private int hp;
    private int count;
    private int state;
    private int mobTemplateId;
    private List<Integer> linkedSummonSkillIds = new ArrayList<>();
    private int actionDelay = 400, movementDelay = 30;
    private boolean deleteOnNextAttack, hasExploded;
    private long gravityCrushDmg, gravityCrushMaxDmg;
    private long spawnTime;
    private int maxWalkDistance;
    private int[] clientEffectIds = new int[2];

    public Summon(int templateId) {
        super(templateId);
    }

    public Char getChr() {
        return chr;
    }

    public void setChr(Char chr) {
        this.chr = chr;
    }

    public int getSkillID() {
        return skillID;
    }

    public void setSkillID(int skillID) {
        this.skillID = skillID;
    }

    public int getCharLevel() {
        return charLevel;
    }

    public void setCharLevel(int charLevel) {
        this.charLevel = charLevel;
    }

    public int getSlv() {
        return slv;
    }

    public void setSlv(int slv) {
        this.slv = slv;
    }

    public int getBulletID() {
        return bulletID;
    }

    public void setBulletID(int bulletID) {
        this.bulletID = bulletID;
    }

    public void setReplaced(boolean replaced) {
        this.replaced = replaced;
    }

    /** taken off because its skill was cast again */
    public void setRecast(boolean recast) {
        this.recast = recast;
    }

    public int getSummonTerm() {
        return summonTerm;
    }

    public void setSummonTerm(int summonTerm) {
        this.summonTerm = 1000 * summonTerm;
    }

    public void setSummonTermMs(int summonTermMs) {
        this.summonTerm = summonTermMs;
    }

    public AssistType getAssistType() {
        return assistType;
    }

    public void setAssistType(AssistType assistType) {
        this.assistType = assistType;
    }

    public EnterType getEnterType() {
        return enterType;
    }

    public void setEnterType(EnterType enterType) {
        this.enterType = enterType;
    }

    public byte getTeslaCoilState() {
        return teslaCoilState;
    }

    public void setTeslaCoilState(byte teslaCoilState) {
        this.teslaCoilState = teslaCoilState;
    }

    public boolean isFlyMob() {
        return flyMob;
    }

    public void setFlyMob(boolean flyMob) {
        this.flyMob = flyMob;
    }

    public boolean isBeforeFirstAttack() {
        return beforeFirstAttack;
    }

    public void setBeforeFirstAttack(boolean beforeFirstAttack) {
        this.beforeFirstAttack = beforeFirstAttack;
    }

    public boolean isJaguarActive() {
        return jaguarActive;
    }

    public void setJaguarActive(boolean jaguarActive) {
        this.jaguarActive = jaguarActive;
    }

    public boolean isAttackActive() {
        return attackActive;
    }

    public void setAttackActive(boolean attackActive) {
        this.attackActive = attackActive;
    }

    public short getCurFoothold() {
        return curFoothold;
    }

    public void setCurFoothold(short curFoothold) {
        this.curFoothold = curFoothold;
    }

    public AvatarLook getAvatarLook() {
        return avatarLook;
    }

    public void setAvatarLook(AvatarLook avatarLook) {
        this.avatarLook = avatarLook;
    }

    public List<Position> getTeslaCoilPositions() {
        return teslaCoilPositions;
    }

    public void setTeslaCoilPositions(List<Position> teslaCoilPositions) {
        this.teslaCoilPositions = teslaCoilPositions;
    }

    public MoveAbility getMoveAbility() {
        return moveAbility;
    }

    public void setMoveAbility(MoveAbility moveAbility) {
        this.moveAbility = moveAbility;
    }

    public int getMobTemplateId() {
        return mobTemplateId;
    }

    public void setMobTemplateId(int mobTemplateId) {
        this.mobTemplateId = mobTemplateId;
    }

    public int getActionDelay() {
        return actionDelay;
    }

    public void setActionDelay(int actionDelay) {
        this.actionDelay = actionDelay;
    }

    public int getMovementDelay() {
        return movementDelay;
    }

    public void setMovementDelay(int movementDelay) {
        this.movementDelay = movementDelay;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public void incCount() {
        incCount(1);
    }

    public void incCount(int add) {
        setCount(getCount() + add);
    }

    public long getSpawnTime() {
        return spawnTime;
    }

    public void setSpawnTime(long spawnTime) {
        this.spawnTime = spawnTime;
    }

    public int getRemainingTime() {
        return (int) (Util.getCurrentTimeLong() - getSpawnTime());
    }

    public int[] getClientEffectIds() {
        return clientEffectIds;
    }

    public void setClientEffectIds(int[] clientEffectIds) {
        this.clientEffectIds = clientEffectIds;
    }

    public int getMaxWalkDistance() {
        return maxWalkDistance;
    }

    public void setMaxWalkDistance(int maxWalkDistance) {
        this.maxWalkDistance = maxWalkDistance;
    }

    public static Summon getSummonBy(Char chr, int skillID, int slv) {
        Summon summon = getSummonByNoCTS(chr, skillID, slv);
        putSummonStat(chr, summon);
        return summon;
    }

    /** The owner's IndieSummon for a summon (its skill, its term), which holds the summon while it is out. */
    public static void putSummonStat(Char chr, Summon summon) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        o1.rOption = summon.getSkillID();
        o1.nOption = 1;
        o1.summon = summon;
        o1.tOption = summon.getSummonTerm();
        o1.setInMillis(true);
        tsm.putCharacterStatValue(IndieSummon, o1, true);
        tsm.sendSetStatPacket();
    }

    /** A summon time of the given seconds in ms with the character's summon duration bonus. */
    public static int withSummonTime(Char chr, int sec) {
        return (int) (sec * 1000L * chr.getTotalStat(BaseStat.summonTimeR) / 100);
    }

    public static Summon getSummonByNoCTS(Char chr, int skillID, int slv) {
        SkillInfo si = SkillData.getSkillInfoById(skillID);
        Summon summon = new Summon(-1);
        summon.setSpawnTime(Util.getCurrentTimeLong());
        summon.setChr(chr);
        summon.setSkillID(skillID);
        summon.setSlv(slv);
        if (SkillConstants.isNoBuffDurationAppliedSkill(skillID)) {
            summon.setSummonTerm(si.getValue(SkillStat.time, slv));
        } else {
            summon.setSummonTermMs(withSummonTime(chr, si.getValue(SkillStat.time, slv)));
        }
        summon.setCharLevel(chr.getLevel());
        summon.setPosition(chr.getPosition().deepCopy());
        summon.setMoveAction(STAND_RIGHT);
        if (chr.getField().findFootHoldBelow(summon.getPosition()) != null) {
            summon.setCurFoothold((short) chr.getField().findFootHoldBelow(summon.getPosition()).getId());
        }
        summon.setMoveAbility(MoveAbility.Walk);
        summon.setAssistType(AssistType.Attack);
        summon.setEnterType(EnterType.Animation);
        summon.setBeforeFirstAttack(true);
        if (Summoned.drawnFromTemplate(skillID)) {
            summon.setTemplateId(skillID);
        }
        summon.setAttackActive(true);
        return summon;
    }

    public Position[] getKishinPositions() {
        return kishinPositions;
    }

    public void setKishinPositions(Position[] kishinPositions) {
        this.kishinPositions = kishinPositions;
    }

    public void setMaxHP(int maxHP) {
        this.maxHP = maxHP;
    }

    public int getMaxHP() {
        return maxHP;
    }

    public int getHp() {
        return hp;
    }

    public void setHp(int hp) {
        this.hp = hp;
    }

    public void onSkillUse(int skillId, InPacket inPacket) {
        if (skillId == 0) {
            skillId = getSkillID();
        }
        switch (skillId) {
            case DarkKnight.EVIL_EYE:
                ((DarkKnight) chr.getJobHandler()).healByEvilEye();
                break;

            case DarkKnight.HEX_OF_THE_EVIL_EYE:
                ((DarkKnight) chr.getJobHandler()).giveHexOfTheEvilEyeBuffs(this);
                break;

            case net.swordie.ms.client.jobs.resistance.Mechanic.SUPPORT_UNIT_HEX:
            case net.swordie.ms.client.jobs.resistance.Mechanic.ENHANCED_SUPPORT_UNIT:
                ((Mechanic) chr.getJobHandler()).doSupportUnitSkill(this);
                break;

            case net.swordie.ms.client.jobs.resistance.Mechanic.BOTS_N_TOTS:
                ((Mechanic) chr.getJobHandler()).summonBotsNTotsDogs(this);
                break;

            case Demon.DEFENDER_OF_THE_DEMON:
            case Demon.HEXA_DEFENDER_OF_THE_DEMON_DS:
            case Demon.HEXA_MASTEMAS_MARK_DS:
            case Demon.HEXA_DEFENDER_OF_THE_DEMON_DA:
            case Demon.HEXA_MASTEMAS_MARK_DA:
                ((Demon) chr.getJobHandler()).giveMastemasMark(this);
                break;

            case Bishop.ANGEL_OF_BALANCE_BENEVOLENCE:
                ((Bishop) chr.getJobHandler()).giveAngelOfBalanceSummonBuff();
                break;

            case Jett.SUBORBITAL_SUMMON_BIG:
                ((Jett) chr.getJobHandler()).flipSuborbitalSummon(inPacket);
                break;

            case Illium.RESONANCE:
                ((Illium) chr.getJobHandler()).doResonanceSkill();
                break;

            case Shade.SPIRITGATE_SUMMONER:
                ((Shade) chr.getJobHandler()).summonSpiritgateSummons(getPosition());
                break;

            case BlazeWizard.FIRES_OF_CREATION_FOX:
                ((BlazeWizard) chr.getJobHandler()).doFoxSavageFlameAttack();
                break;

            case Corsair.SCURVY_SUMMONS_MURAT:
            case Corsair.ALL_ABOARD_MURAT:
                ((Corsair) chr.getJobHandler()).fireCrewAtoms(this);
                break;

            case NightLord.DARK_LORDS_OMEN:
                ((NightLord) chr.getJobHandler()).createDarkLordOmenForceAtoms(getPosition());
                break;

            case Jett.SUBORBITAL_SUMMON_SMALL_4:
            case Jett.SUBORBITAL_SUMMON_SMALL_3:
            case Jett.SUBORBITAL_SUMMON_SMALL_2:
            case Jett.SUBORBITAL_SUMMON_SMALL_1:
                break;

            case HexaSkillHandler.SOL_HECATE:
                HexaSkillHandler.hecateParticles(chr, this);
                return;

            case Xenon.HYPOGRAM_FIELD_SUPPORT:
                ((Xenon) chr.getJobHandler()).healHypogramField(this);
                break;

            default:
                int buffItem = SkillConstants.getBuffSkillItem(skillId);
                if (buffItem != 0) {
                    ItemBuffs.giveItemBuffsFromItemID(chr, chr.getTemporaryStatManager(), buffItem);
                } else {
                    chr.chatMessage(String.format("Unhandled Summon Skill: %d, casted by Summon: %d", skillId, getSkillID()));
                }
                break;
        }
        if (skillId != DarkKnight.HEX_OF_THE_EVIL_EYE) {
            var eff = Effect.skillAffected(skillId, (byte) 1, getObjectId());
            chr.write(UserPacket.effect(eff));
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), eff), chr);
        }
    }

    /** Summon attacks the player casts from the summon: the cooldown runs from the first packet of a cast. */
    private static final Set<Integer> CAST_ATTACKS = Set.of(
            FirePoison.ELEMENTAL_FURY, DarkKnight.RADIANT_EVIL);

    /** Starts the cooldown of a cast attack unless it already runs; the packets of the same cast find it running. */
    public static void startAttackCooldown(Char chr, int attackSkillId) {
        if (!CAST_ATTACKS.contains(attackSkillId) || !chr.hasSkill(attackSkillId)
                || chr.hasSkillOnCooldown(attackSkillId)) {
            return;
        }
        chr.setSkillCooldown(attackSkillId, chr.getSkillLevel(attackSkillId));
    }

    public void onAttack(int attackSkillId) {
        onAttack(attackSkillId, 0, (byte) 0);
    }

    /** A summon skill attack the client reports (In SUMMONED_SKILL_ATTACK), with the skill that set it off */
    public void onAttack(int attackSkillId, int triggerSkillId, byte flag) {
        Char chr = getChr();
        if (!chr.hasSkill(attackSkillId)) {
            return;
        }
        Skill skill = chr.getSkill(attackSkillId);
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();

        switch (attackSkillId) {
            case FirePoison.ELEMENTAL_FURY:
            case DarkKnight.RADIANT_EVIL:
                startAttackCooldown(chr, attackSkillId);
                break;

            case net.swordie.ms.client.jobs.resistance.Mechanic.MECHA_CARRIER:
                ((Mechanic) chr.getJobHandler()).createMechaCarrierSummons(this);
                break;

            default:
                if (chr.getJobHandler() instanceof Illium illium
                        && illium.onSummonReaction(this, attackSkillId, slv, triggerSkillId, flag)) {
                    break;
                }
                chr.chatMessage(String.format("Unhandled Summon Attack: %d. Used by Summon: %d", attackSkillId, getSkillID()));
                log.error(String.format("Unhandled Summon Attack: %d. Used by Summon: %d", attackSkillId, getSkillID()));
                break;
        }
    }

    public void onHit(int damage, int mobTemplateId) {
        Char chr = getChr();
        Skill skill = chr.getSkill(getSkillID());

        if(skill == null) {
            return;
        }

        int summonHP = getHp();
        int newSummonHP = summonHP - damage;

        switch (getSkillID()) {
            case BladeMaster.MIRRORED_TARGET:
                ((Thief) chr.getJobHandler()).readyShadowMeld();
                break;
            case WindArcher.EMERALD_DUST:
                if (mobTemplateId != 0) { // 0: a trap, no monster to debuff
                    ((WindArcher) chr.getJobHandler()).applyEmeraldDustDebuffToMob(this, mobTemplateId);
                }
                // fall through
            case WindArcher.EMERALD_FLOWER:
                if (mobTemplateId != 0) {
                    ((WindArcher) chr.getJobHandler()).applyEmeraldFlowerDebuffToMob(this, mobTemplateId);
                }
                break;
            case Marksman.ARROW_ILLUSION:
                break;
            default:
                log.error(String.format("Unhandled HP Summon, id = %d", getSkillID()));
                break;
        }

        if(newSummonHP <= 0) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            tsm.removeStatsBySkill(skill.getSkillId());
        } else {
            setHp(newSummonHP);
            getChr().write(Summoned.summonedUpdateHPTag(this));
        }
    }

    private void onRemoved() {
        Char chr = getChr();
        int skillId = getSkillID();
        switch (skillId) {
            case ItemSkillHandler.MONOLITH:
                break;
            case Jett.GRAVITY_CRUSH:
                SkillInfo si = SkillData.getSkillInfoById(skillId);
                int slv = chr.getSkillLevel(skillId);
                break;
            case Kanna.YAKSHA_GHOST_GREAT_ONI_LORD:
                var tsm = chr.getTemporaryStatManager();
                tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, 0, 2), true);
                break;
            case Kanna.SPIRITS_DOMAIN:
                AffectedArea aa = getField().getAffectedAreas().stream().filter(sdaa -> sdaa.getOwner() == chr && sdaa.getSkillID() == Kanna.SPIRITS_DOMAIN).findFirst().orElse(null);
                if (aa != null) {
                    getField().removeLife(aa);
                }
                break;
            case WindArcher.EMERALD_FLOWER:
            case WindArcher.EMERALD_DUST:
                getField().removeAffectedAreas(skillId, chr.getId());
                break;
            case Illium.CRYSTAL_SKILL_DEUS:
                getField().getSummons().stream().filter(s -> s.getChr() == chr && s.getSkillID() == Illium.DEUS_SUB).forEach(s -> getField().removeLife(s));
                chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), Illium.EX, chr.getSkillLevel(Illium.EX), null, new SkillUseInfo());
                if (!chr.getTemporaryStatManager().hasStat(WingsOfGlory)) {
                    chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), Illium.MACHINA, chr.getSkillLevel(Illium.MACHINA), null, new SkillUseInfo());
                }
                break;
            case HoYoung.ABSORBING_VORTEX:
            case HoYoung.HEXA_ABSORBING_VORTEX:
                var count = getCount();
                var energy = Math.min(9, count / 4);
                if (energy > 0) {
                    int endId = getSkillID() == HoYoung.HEXA_ABSORBING_VORTEX ? HoYoung.HEXA_ABSORBING_VORTEX_END : HoYoung.ABSORBING_VORTEX_END;
                    Effect effect = Effect.starVortex(endId, getSlv(), getPosition(), energy);
                    chr.write(UserPacket.effect(effect));

                    // 5%HP/MP Healed per Energy absorbed (party affected)
                    List<Char> chrList = new ArrayList<>() {{
                        add(chr);
                    }};
                    if (chr.getParty() != null) {
                        chrList = chr.getParty().getPartyMembersInField(chr);
                    }
                    for (Char pChr : chrList) {
                        pChr.heal(pChr.getHPPerc((5 * energy)));
                        pChr.healMP(pChr.getMPPerc((5 * energy)));
                    }
                }
                break;
            case HoYoung.TELEPORT_GATE_DOOR:
                var sum = getField().getSummonByChrAndSkillId(getChr(), HoYoung.TELEPORT_GATE_CLONE);
                if (sum != null) {
                    getField().removeSummon(sum);
                }
                break;
            case Archer.FURY_OF_THE_WILD:
            case Archer.HEXA_FURY_OF_THE_WILD_BOW:
            case Archer.HEXA_FURY_OF_THE_WILD_XBOW:
            case Archer.HEXA_FURY_OF_THE_WILD_ANCIENT_BOW:
                var summonSkillId = 0;
                if (JobConstants.isBowMaster(chr.getJob())) {
                    summonSkillId = BowMaster.PHOENIX;
                } else if (JobConstants.isMarksman(chr.getJob())) {
                    summonSkillId = Marksman.FREEZER;
                } else if (JobConstants.isPathFinder(chr.getJob())) {
                    summonSkillId = Pathfinder.RAVEN;
                }
                if (summonSkillId > 0 && chr.hasSkill(summonSkillId)) {
                    chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), summonSkillId, chr.getSkillLevel(summonSkillId), null, null);
                }
                break;
        }
    }

    public int getState() {
        return state;
    }

    public void setState(int state) {
        this.state = state;
    }

    public void incState() {
        incState(1);
    }

    public void incState(int inc) {
        setState(getState() + inc);
    }

    public List<Integer> getLinkedSummonSkillIds() {
        return linkedSummonSkillIds;
    }

    public void setLinkedSummonSkillIds(List<Integer> linkedSummonSkillIds) {
        this.linkedSummonSkillIds = linkedSummonSkillIds;
    }

    public long getGravityCrushDmg() {
        return gravityCrushDmg;
    }

    public void setGravityCrushDmg(long gravityCrushDmg) {
        this.gravityCrushDmg = gravityCrushDmg;
    }

    public long getGravityCrushMaxDmg() {
        return gravityCrushMaxDmg;
    }

    public void setGravityCrushMaxDmg(long gravityCrushMaxDmg) {
        this.gravityCrushMaxDmg = gravityCrushMaxDmg;
    }

    public boolean hasChrAsOwner(Char chr) {
        return chr != null && chr.equals(getChr());
    }

    /**
     * Writes a packet about this summon to its owner as the owner's !remote copy has it: the copy's summon has the copy
     * as owner and an object id of its own. The packet gets the copy and that id; this summon is left as it is.
     */
    public void writeToOwnerCopy(BiFunction<Char, Integer, OutPacket> packet) {
        Char owner = getChr();
        Char copy = owner == null ? null : owner.getCopy();
        if (copy == null) {
            return;
        }
        owner.write(packet.apply(copy, COPY_OBJECT_ID_BASE + getObjectId()));
    }

    @Override
    public void broadcastSpawnPacket(Char onlyChar, EnterType enterType) {
        Field field = getField();
        if (onlyChar != null) {
            onlyChar.write(Summoned.summonedCreated(this, enterType));
        } else {
            field.broadcastPacket(Summoned.summonedCreated(this, enterType));
            writeToOwnerCopy((copy, id) -> Summoned.summonedCreated(this, copy, id, enterType));
        }
    }

    @Override
    public void broadcastLeavePacket() {
        Field field = getField();
        onRemoved();
        LeaveType leaveType = LeaveType.ANIMATION;
        if (replaced) {
            leaveType = LeaveType.REPLACED;
        } else if (recast) {
            leaveType = LeaveType.RECAST;
        } else if (NightWalker.isShadowBatSummon(getSkillID())) {
            leaveType = LeaveType.BAT_LEAVE_TYPE;
        } else if (SkillConstants.isSelfDestructSummon(getSkillID())) {
            leaveType = LeaveType.SELF_DESTRUCT;
        } else if (SkillConstants.isExplodeOnDeathSummon(getSkillID())) {
            leaveType = LeaveType.SELF_DESTRUCT;
        }
        field.broadcastPacket(Summoned.summonedRemoved(this, leaveType));
        LeaveType copyLeave = leaveType;
        writeToOwnerCopy((copy, id) -> Summoned.summonedRemoved(copy.getId(), id, copyLeave));
    }

    @Override
    public void reenterFieldAfterWarp(Char chr) {
        if (SkillConstants.isChangeFieldWithOwnerSummon(this)) {
            if (BattleMage.CONDEMNATION == getSkillID()
                    || BattleMage.CONDEMNATION_I == getSkillID()
                    || BattleMage.CONDEMNATION_II == getSkillID()
                    || BattleMage.CONDEMNATION_III == getSkillID()) {
                setSlv(getChr().getLevel());
                setCharLevel(getChr().getLevel());
            }
            setPosition(chr.getPosition().deepCopy()); // comes in at the owner
            setCurFoothold((short) 0); // as GMS: the old map's foothold means nothing here
            respawnIn(chr.getField());
        } else {
            chr.getTemporaryStatManager().removeStatsBySkill(getSkillID());
        }
    }

    /** Back at its owner after a revive, in whichever map the revive left the owner. */
    public void returnAfterRevive(Char chr) {
        setPosition(chr.getPosition().deepCopy());
        setCurFoothold((short) 0);
        respawnIn(chr.getField(), EnterType.Animation);
    }

    /**
     * Puts this summon (taken out of its field by a warp) into a field again, with the time it has left: a map change
     * doesn't restart it.
     */
    public void respawnIn(Field field) {
        respawnIn(field, EnterType.ChangeField);
    }

    public void respawnIn(Field field, EnterType enterType) {
        if (!SkillConstants.isStackingSummon(getSkillID())) {
            Summon old = field.getSummonByChrAndSkillId(getChr(), getSkillID());
            if (old != null && old != this) {
                field.removeLife(old.getObjectId(), false);
            }
        }
        if (getSummonTerm() > 0) {
            long end = getSpawnTime() + getSummonTerm() + (SkillConstants.isExplodeOnDeathSummon(getSkillID()) ? 2000 : 0);
            long left = getSpawnTime() > 0 ? end - Util.getCurrentTimeLong() : getSummonTerm();
            if (left <= 0) {
                return; // ran out on the way
            }
            ScheduledFuture sf = EventManager.addEvent(() -> field.removeSummon(this), left);
            field.addLifeSchedule(this, sf);
        }
        field.spawnLife(this, null, enterType);
    }
}
