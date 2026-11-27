package net.swordie.ms.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.jobs.adventurer.BeastTamer;
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder;
import net.swordie.ms.client.jobs.adventurer.magician.FirePoison;
import net.swordie.ms.client.jobs.adventurer.pirate.Pirate;
import net.swordie.ms.client.jobs.adventurer.thief.NightLord;
import net.swordie.ms.client.jobs.adventurer.thief.Shadower;
import net.swordie.ms.client.jobs.anima.Lara;
import net.swordie.ms.client.jobs.common.OzSkillHandler;
import net.swordie.ms.client.jobs.cygnus.BlazeWizard;
import net.swordie.ms.client.jobs.flora.Illium;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.life.mob.boss.demian.sword.DemianFlyingSword;
import net.swordie.ms.life.mob.boss.demian.sword.DemianFlyingSwordPath;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.mob.skill.MobSkillModule;
import net.swordie.ms.life.mob.skill.MobSkillStat;
import net.swordie.ms.life.mob.skill.MultiScaleInstallArea;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static net.swordie.ms.client.jobs.sengoku.Kanna.*;

/**
 * Created on 1/6/2018.
 */
public class AffectedArea extends Life {
    /** An area's delay counts in steps of this many ms. */
    public static final int DELAY_UNIT_MS = 100;
    // Crimson Queen breath damage, split between the players standing in it
    private static final int CRIMSON_QUEEN_BREATH_DAMAGE = 50000;
    private static final int CHAOS_CRIMSON_QUEEN_BREATH_DAMAGE = 80000;
    public static final int DELAY_STEP_MS = 100;
    private static final Logger log = LogManager.getLogger();

    private Char owner;
    private Rect rect, skillRect, rect2;
    private int skillID;
    private int force;
    private int option;
    private int elemAttr;
    private int chrLv;
    private int mobLv;
    private int slv;
    private byte aaType;
    private short delay;
    private boolean flip;
    private boolean groupLead;
    private int duration;
    /** Decent Holy Fountain: heals still to give (-1 = not counted), and when the area ends (ms clock, 0 = unset). */
    private int healsLeft = -1;
    private long expireAtMs;
    private ScheduledFuture aaTimer;
    private int idk;
    private int mobOwnerOID;
    private int mobOwnerTID;
    private byte idk2;
    private List<AreaStrike> strikes = List.of();
    private MultiScaleInstallArea.Shape multiScale;
    private int strikeHits;
    public boolean byMistEruption;
    /** Set as the area leaves its field, before its buffs come off the characters inside; a later entry gives none. */
    private volatile boolean left;

    public AffectedArea(int templateId) {
        super(templateId);
    }

    public Rect getRect() {
        return rect;
    }

    public void setRect(Rect rect) {
        this.rect = rect;
    }

    public Rect getSkillRect() {
        return skillRect;
    }

    public void setSkillRect(Rect skillRect) {
        this.skillRect = skillRect;
    }

    public Rect getRect2() {
        return rect2;
    }

    public void setRect2(Rect rect2) {
        this.rect2 = rect2;
    }

    public int getCharID() {
        return owner == null ? 0 : owner.getId();
    }

    public void setOwner(Char owner) {
        this.owner = owner;
    }

    public Char getOwner() {
        return owner;
    }

    public int getSkillID() {
        return skillID;
    }

    public void setSkillID(int skillID) {
        this.skillID = skillID;
    }

    public int getForce() {
        return force;
    }

    public void setForce(int force) {
        this.force = force;
    }

    public int getOption() {
        return option;
    }

    public void setOption(int option) {
        this.option = option;
    }

    public int getElemAttr() {
        return elemAttr;
    }

    public void setElemAttr(int elemAttr) {
        this.elemAttr = elemAttr;
    }

    public int getChrLv() {
        return chrLv;
    }

    public void setChrLv(int chrLv) {
        this.chrLv = chrLv;
    }

    public int getSlv() {
        return slv;
    }

    public void setSlv(int slv) {
        this.slv = slv;
    }

    public byte getAaType() {
        return aaType;
    }

    public void setAaType(byte aaType) {
        this.aaType = aaType;
    }

    public short getDelay() {
        return delay;
    }

    public void setDelay(short delay) {
        this.delay = delay;
    }

    /** The owner's IndieBuffIcon and IndieFloating for this area: its time plus its spawn delay, as GMS sends them. */
    public void putOwnerIcon(TemporaryStatManager tsm, int nOption, int timeSec) {
        Option icon = new Option(nOption, getSkillID(), (int) TimeUnit.SECONDS.toMillis(timeSec) + delay * DELAY_STEP_MS);
        icon.setInMillis(true);
        tsm.putCharacterStatValue(IndieBuffIcon, icon);
        tsm.putCharacterStatValue(IndieFloating, icon.deepCopy());
    }

    /** The time the area stays up: its duration plus its spawn delay. */
    public int getLifeMs() {
        return duration + delay * DELAY_STEP_MS;
    }

    public boolean isGroupLead() {
        return groupLead;
    }

    /** GMS sets this on the first area of a group cast together (Shardbreaker's first shard). */
    public void setGroupLead(boolean groupLead) {
        this.groupLead = groupLead;
    }

    public boolean isFlip() {
        return flip;
    }

    public void setFlip(boolean flip) {
        this.flip = flip;
    }

    public int getMobOwnerOID() {
        return mobOwnerOID;
    }

    public void setMobOwnerOID(int mobOwnerOID) {
        this.mobOwnerOID = mobOwnerOID;
    }

    public int getMobOwnerTID() {
        return mobOwnerTID;
    }

    public void setMobOwnerTID(int mobOwnerTID) {
        this.mobOwnerTID = mobOwnerTID;
    }

    public byte getIdk2() {
        return idk2;
    }

    public void setIdk2(byte idk2) {
        this.idk2 = idk2;
    }

    public static AffectedArea getAffectedArea(Char chr, AttackInfo attackInfo) {
        return getAffectedArea(chr, attackInfo, chr.getPosition());
    }

    public static AffectedArea getAffectedArea(Char chr, AttackInfo attackInfo, Position pos) {
        if (pos == null) {
            pos = chr.getPosition();
        }

        AffectedArea aa = new AffectedArea(attackInfo.skillId);
        aa.setSkillID(attackInfo.skillId);
        aa.setSlv(attackInfo.slv);
        aa.setElemAttr(attackInfo.elemAttr);
        aa.setForce(attackInfo.force);
        aa.setOption(attackInfo.option);
        aa.setOwner(chr);
        aa.setChrLv(chr.getLevel());
        aa.setFh(chr.getFoothold());
        aa.setPosition(pos);
        return aa;
    }

    public static AffectedArea getPassiveAA(Char chr, int skillId, int slv) {
        return getPassiveAA(chr, skillId, slv, chr.getPosition());
    }

    public static AffectedArea getPassiveAA(Char chr, int skillID, int slv, Position position) {
        SkillInfo si = SkillData.getSkillInfoById(skillID);
        AffectedArea aa = new AffectedArea(skillID);
        aa.setOwner(chr);
        aa.setChrLv(chr.getLevel());
        aa.setSkillID(skillID);
        aa.setSlv(slv);

        if (position == null) {
            position = chr.getPosition();
        }
        aa.setPosition(position);

        if (si != null && si.getFirstRect() != null) {
            aa.setRect(aa.getRectAround(si.getFirstRect()));
        }
        aa.setFh(chr.getFoothold());
        return aa;
    }

    /** A monster's area with no rect yet: its owner, skill and level, the skill's time as its duration. */
    public static AffectedArea getMobAAWithoutRect(Mob mob, short skill, short slv, MobSkillInfo msi) {
        AffectedArea aa = new AffectedArea(0);

        aa.setAaType((byte) 1); // From Mob Type
        aa.setSkillID(skill);
        aa.setMobOwnerOID(mob.getObjectId());
        aa.setMobOwnerTID(mob.getTemplateId());
        aa.setSlv(slv);
        aa.setMobLv(mob.getLevel());
        aa.setDuration(msi.getSkillStatIntValue(MobSkillStat.time) * 1000);
        aa.setChrLv(mob.getLevel());
        return aa;
    }

    public static AffectedArea getMobAA(Mob mob, short skill, short slv, MobSkillInfo msi) {
        AffectedArea aa = getMobAAWithoutRect(mob, skill, slv, msi);
        if (msi.getLt() != null) {
            aa.setRect(mob.getPosition().getRectAround(new Rect(msi.getLt(), msi.getRb())));
        } else {
            var otherMsi = SkillData.getMobSkillInfoByIdAndLevel(msi.getOtherSkillID(), msi.getOtherSkillLev());
            if (otherMsi != null) {
                aa.setRect(mob.getPosition().getRectAround(new Rect(otherMsi.getLt(), otherMsi.getRb())));
            } else {
                log.info("Unhandled AA Rect for mob skill:" + skill + " SLV:" + slv);
            }
        }

        return aa;
    }

    public boolean isMobOwnedAA() {
        return getAaType() == 1;
    }

    public void handleMobInside(Mob mob) {

        Char chr = getField().getCharByID(getCharID());
        if (chr != null) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            int skillID = getSkillID();
            Skill skill = chr.getSkill(getSkillID());
            int slv = getSlv();
            SkillInfo si = SkillData.getSkillInfoById(skillID);
            MobTemporaryStat mts = mob.getTemporaryStat();
            Option o = new Option();
            Option o1 = new Option();
            Option o2 = new Option();
            Option o3 = new Option();
            switch (skillID) {
                case FirePoison.POISON_MIST:
                    if (!mts.hasBurnFromSkillAndOwner(skillID, getCharID())) {
                        int dotDmg = si.getValue(dot, slv);
                        int dotDuration = (int) (si.getValue(dotTime, slv) * chr.getTotalStat(BaseStat.dotBuffTimeR) / 100D);
                        if (chr.hasSkill(FirePoison.MIST_ERUPTION)) {
                            dotDmg = chr.getSkillStatValue(SkillStat.x, FirePoison.MIST_ERUPTION); // passive DoT dmg boost to Poison Mist
                        }
                        if (chr.hasSkill(FirePoison.POISON_MIST_CRIPPLE)) {
                            dotDmg += chr.getSkillStatValue(dot, FirePoison.POISON_MIST_CRIPPLE);
                        }
                        if (chr.hasSkill(FirePoison.POISON_MIST_AFTERMATH)) {
                            dotDuration += chr.getSkillStatValue(SkillStat.dotTime, FirePoison.POISON_MIST_AFTERMATH);
                        }
                        mts.createAndAddBurnedInfo(chr, mob, skillID, slv, dotDmg, si.getValue(dotInterval, slv), dotDuration, 1);
                    }
                    break;
                case RuneStone.LIBERATE_THE_DESTRUCTIVE_RUNE:
                    if (!mts.hasBurnFromSkillAndOwner(skillID, getCharID())) {
                        mts.createAndAddBurnedInfo(chr, skillID, slv);
                    }
                    break;
                case Shade.SPIRIT_TRAP:
                    o.nOption = 1;
                    o.rOption = skillID;
                    o.tOption = si.getValue(time, slv);
                    mts.addStatOptionsAndBroadcast(chr, MobStat.Freeze, o);
                    break;
                case NightLord.FRAILTY_CURSE:
                    if (!mob.isBoss() || chr.hasSkill(NightLord.FRAILTY_CURSE_BOSS_RUSH)) {
                        o.nOption = si.getValue(SkillStat.y, slv) - chr.getSkillStatValue(s, NightLord.FRAILTY_CURSE_SLOW); // already negative in SI
                        o.rOption = skillID;
                        o.tOption = si.getValue(time, slv);
                        mts.addStatOptionsAndBroadcast(chr, MobStat.Speed, o);
                        o1.nOption = -si.getValue(w, slv) - chr.getSkillStatValue(v, NightLord.FRAILTY_CURSE_ENHANCE);
                        o1.rOption = skillID;
                        o1.tOption = si.getValue(time, slv);
                        mts.addStatOptionsAndBroadcast(chr, MobStat.PAD, o1);
                        mts.addStatOptionsAndBroadcast(chr, MobStat.PDR, o1);
                        mts.addStatOptionsAndBroadcast(chr, MobStat.MAD, o1);
                        mts.addStatOptionsAndBroadcast(chr, MobStat.MDR, o1);
                    }
                    break;
                case Zero.TIME_DISTORTION:
                    mts.removeBuffs();
                    o.nOption = 1;
                    o.rOption = skillID;
                    o.tOption = 5;
                    mts.addStatOptionsAndBroadcast(chr, MobStat.Freeze, o);
                    if (si.getValue(SkillStat.x, slv) > 0) { // v271: the damage bonus is the party's indieDamR
                        o1.nOption = si.getValue(SkillStat.x, slv);
                        o1.rOption = skillID;
                        o1.tOption = 5;
                        mts.addStatOptionsAndBroadcast(chr, MobStat.AddDamParty, o1);
                    }
                    break;
                case Pirate.PIRATES_BANNER:
                    o.nOption = -si.getValue(z, slv);
                    o.rOption = skillID;
                    o.tOption = 5;
                    mts.addStatOptionsAndBroadcast(chr, MobStat.PDR, o);
                    mts.addStatOptionsAndBroadcast(chr, MobStat.MDR, o);
                    break;
                case BeastTamer.CATS_CRADLE_BLITZKRIEG:
                    o.nOption = getCharID();
                    o.rOption = skillID;
                    o.tOption = 7;
                    mts.addStatOptionsAndBroadcast(chr, MobStat.CradleBlitzkrieg, o);
                    if (!mts.hasBurnFromSkillAndOwner(skillID, getCharID())) {
                        mts.createAndAddBurnedInfo(chr, mob, skillID, slv, si.getValue(damage, slv), 1, 4, 1);
                    }
                    break;
            }
        }

        MobSkillID msID = MobSkillID.getMobSkillIDByVal(skillID);
        if (msID != MobSkillID.Unk) {
            switch (msID) {
                case AreaTimezone: //slv 1 = decrease, slv 2 = increase
                    if (getField().getInstance() != null) {
                        boolean left = slv == 1;
                        int time = (int) (getField().getInstance().getRemainingTime() / 1000L);
                        if (left) {
                            time = Math.max(1, time - BossConstants.VON_BON_TIME_SHIFT);
                        } else {
                            time = Math.min(BossConstants.VON_BON_TIME, time + BossConstants.VON_BON_TIME_SHIFT);
                        }
                        getField().broadcastPacket(FieldPacket.clock(ClockPacket.shiftTimer(left, time)));

                        //Update Timeout
                        getField().getInstance().setTimeoutNoBroadcast(time);
                        break;
                    }
            }

        }
    }

    public void handleCharInside(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (left || tsm.hasAffectedArea(this) || (chr == getOwner() && Pirate.isHexaPiratesBanner(getSkillID()))) {
            return; // the HEXA banner's caster buff runs its own time, in the area or not
        }
        tsm.addAffectedArea(this);
        if (isMobOwnedAA()) {
            applyMobAreaTo(chr);
        } else {
            applyPlayerAreaTo(chr, tsm);
        }
        if (left) {
            // the leave ran while this was added and may not have seen it
            tsm.removeAffectedArea(this);
        }
    }

    @Override
    public void onFieldEnter() {
        left = false;
    }

    /** A monster's area on a character who steps in: the boss breath cases, else the area's mob skill (and its other). */
    private void applyMobAreaTo(Char chr) {
        switch (getMobOwnerTID()) {
            case BossConstants.NORMAL_CRIMSON_QUEEN_WRATHFUL: //Crimson Queen
                if (chr.getTemporaryStatManager().hasStat(FireBomb)) {
                    chr.getTemporaryStatManager().removeStat(FireBomb);
                }
                chr.damage(CRIMSON_QUEEN_BREATH_DAMAGE / getField().getCharsInRect(this.rect).size(), true); // shared by the players in it
                break;


            case BossConstants.CHAOS_CRIMSON_QUEEN_WRATHFUL: //Chaos crimson queen
                if (chr.getTemporaryStatManager().hasStat(FireBomb)) {
                    chr.getTemporaryStatManager().removeStat(FireBomb);
                }
                chr.damage(CHAOS_CRIMSON_QUEEN_BREATH_DAMAGE / getField().getCharsInRect(this.rect).size(), true); // shared by the players in it
                break;
            case BossConstants.CHAOS_CRIMSON_QUEEN_JOYOUS:
                //Suck damage AA
                if(getSkillID() != MobSkillID.AreaForce.getVal()) {
                    chr.damage(chr.getHP(), true); //Suck center damage
                }
                break;
            default:
                var mobSkill = SkillData.getMobSkillInfoByIdAndLevel(getSkillID(), getSlv());
                var ownerMob = getOwnerMob();
                if (mobSkill != null && ownerMob != null) {
                    var ownerSkill = ownerMob.getSkillByMobSkillInfo(mobSkill);
                    if (ownerSkill == null) {
                        ownerSkill = ownerMob.getAttackByDisease(getSkillID(), getSlv());
                    }
                    if (ownerSkill != null) {
                        MobSkillModule.applyEffect(chr, ownerSkill);
                    }

                    var otherId = mobSkill.getOtherSkillID();
                    var otherSlv = mobSkill.getOtherSkillLev();
                    if (otherId != 0) {
                        var otherSkill = ownerMob.getSkillByMobSkillInfo(otherId, otherSlv);
                        if (otherSkill != null) {
                            MobSkillModule.applyEffect(chr, otherSkill);
                        }
                    }
                }
                break;
        }
    }

    /** A player's area on a character who steps in: the buff its skill gives there. */
    private void applyPlayerAreaTo(Char chr, TemporaryStatManager tsm) {
        int skillID = getSkillID();
        int slv = getSlv();
        SkillInfo si = SkillData.getSkillInfoById(skillID);
        Option o = new Option();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (skillID) {
            case Zero.TIME_DISTORTION:
                tsm.removeAllDebuffs();
                o2.rOption = skillID;
                o2.nOption = si.getValue(indieBooster, slv);
                tsm.putCharacterStatValue(IndieBooster, o2); // Indie
                if (si.getValue(indieDamR, slv) > 0) {
                    o1.rOption = skillID;
                    o1.nOption = si.getValue(indieDamR, slv);
                    tsm.putCharacterStatValue(IndieDamR, o1); // Indie
                }
                break;
            case BlazeWizard.BURNING_CONDUIT:
                if (chr == getOwner()) {
                    break;
                }
                o1.rOption = skillID;
                o1.nOption = si.getValue(indieDamR, slv);
                tsm.putCharacterStatValue(IndieDamR, o1); // Indie
                o2.rOption = skillID;
                o2.nOption = si.getValue(indieBooster, slv);
                tsm.putCharacterStatValue(IndieBooster, o2); // Indie
                break;
            case BELLFLOWER_BARRIER:
                o1.rOption = skillID;
                o1.nOption = si.getValue(bdR, slv) + (getOwner().hasSkill(BELLFLOWER_BARRIER_BOSS_RUSH_H) ? 20 : 0);
                tsm.putCharacterStatValue(IndieBDR, o1); // Indie
                o2.rOption = skillID;
                o2.nOption = si.getValue(indieDamR, slv);
                tsm.putCharacterStatValue(IndieDamR, o2);
                break;
            case BLOSSOM_BARRIER:
                o1.nOption = si.getValue(SkillStat.x, slv);
                o1.rOption = skillID;
                tsm.putCharacterStatValue(DamageReduce, o1);
                o2.nOption = si.getValue(SkillStat.y, slv);
                o2.rOption = skillID;
                tsm.putCharacterStatValue(AsrR, o2);
                tsm.putCharacterStatValue(TerR, o2);
                o3.nOption = si.getValue(prop, slv);
                o3.rOption = skillID;
                tsm.putCharacterStatValue(IndieStance, o3);
                break;
            case BeastTamer.CHAMP_CHARGE_CAT_FINISHER:
                o1.nOption = si.getValue(q2, slv);
                o1.rOption = skillID;
                tsm.putCharacterStatValue(DamageReduce, o1);
                break;
            case Shadower.SHADOW_VEIL:
                o1.nOption = 1;
                o1.rOption = skillID;
                tsm.putCharacterStatValue(IndieACC, o1);
                break;
            case Xenon.TEMPORAL_POD:
                o1.nOption = 1;
                o1.rOption = skillID;
                tsm.putCharacterStatValue(OnCapsule, o1);
                break;
            case Xenon.HYPOGRAM_FIELD_FUSION:
                o1.rOption = skillID;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.wOption = getOwner().getId();
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            case Xenon.HYPOGRAM_FIELD_SUPPORT:
                o1.rOption = skillID;
                o1.nOption = si.getValue(indieMhpR, slv);
                o1.wOption = getOwner().getId();
                tsm.putCharacterStatValue(IndieMHPR, o1);
                break;
            case Pirate.PIRATES_BANNER:
                o1.rOption = skillID;
                o1.nOption = si.getValue(indieStatRBasic, slv);
                tsm.putCharacterStatValue(IndieStatR, o1);
                break;
            case Pirate.HEXA_PIRATES_BANNER:
            case Pirate.HEXA_PIRATES_BANNER_2:
            case Pirate.HEXA_PIRATES_BANNER_3:
                o1.rOption = skillID;
                o1.nOption = si.getValue(s2, slv);
                tsm.putCharacterStatValue(IndieStatR, o1);
                o2.rOption = skillID;
                o2.nOption = si.getValue(w2, slv);
                tsm.putCharacterStatValue(IndieIgnoreMobpdpR, o2);
                break;
            case SPIRITS_DOMAIN:
                int stateMultiplier = getOption() + 1;
                o1.nOption = si.getValue(SkillStat.x, slv) * stateMultiplier;
                o1.rOption = skillID;
                tsm.putCharacterStatValue(IndiePMdR, o1);
                o2.nOption = si.getValue(w, slv) * stateMultiplier;
                o2.rOption = skillID;
                tsm.putCharacterStatValue(IndieAsrR, o2);
                if (stateMultiplier == 3) {
                    o3.nOption = -2;
                    o3.rOption = skillID;
                    tsm.putCharacterStatValue(IndieBooster, o3);
                }
                break;
            case Pathfinder.OBSIDIAN_BARRIER_BURST:
            case Pathfinder.OBSIDIAN_BARRIER_TORRENT:
                o1.nOption = si.getValue(SkillStat.y, slv);
                o1.rOption = skillID;
                tsm.putCharacterStatValue(DamageReduce, o1);
                break;

            case OzSkillHandler.RING_OF_RESTRAINT:
                if (chr == getOwner()) {
                    o1.nOption = si.getValue(indiePadR, slv);
                    o1.rOption = skillID;
                    o1.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(IndiePADR, o1);
                    o2.nOption = si.getValue(indieMadR, slv);
                    o2.rOption = skillID;
                    o2.tOption = si.getValue(time, slv);
                    tsm.putCharacterStatValue(IndieMADR, o2);
                }
                break;
            case BattleMage.PARTY_SHIELD:
                o1.nOption = si.getValue(SkillStat.y, slv) + getOwner().getSkillStatValue(SkillStat.y, BattleMage.PARTY_SHIELD_ENHANCE);
                o1.rOption = skillID;
                tsm.putCharacterStatValue(PartyBarrier, o1);
                break;
            case Lara.MANIFESTATION_SUNLIGHT_FILLED_GROUND_ACTIVE_1:
                var buffSkillId = Lara.MANIFESTATION_SUNLIGHT_FILLED_GROUND_ACTIVE_2;
                var buffInfo = SkillData.getSkillInfoOrLog(buffSkillId, "Lara area buff");
                if (buffInfo == null) {
                    break;
                }
                var tOpt = chr.getId() == getOwner().getId() ? buffInfo.getValue(time, slv) : 20;
                o1.nOption = buffInfo.getValue(indieDamR, slv);
                o1.rOption = buffSkillId;
                o1.tOption = tOpt;
                tsm.putCharacterStatValue(IndieDamR, o1, true);
                break;
            case Lara.MANIFESTATION_WIND_SWING_ACTIVE_1:
                buffSkillId = Lara.MANIFESTATION_WIND_SWING_ACTIVE_2;
                buffInfo = SkillData.getSkillInfoOrLog(buffSkillId, "Lara area buff");
                if (buffInfo == null) {
                    break;
                }
                tOpt = chr.getId() == getOwner().getId() ? buffInfo.getValue(time, slv) : 20;
                o1.nOption = buffInfo.getValue(indieBooster, slv);
                o1.rOption = buffSkillId;
                o1.tOption = tOpt;
                tsm.putCharacterStatValue(IndieBooster, o1, true);
                o2.nOption = buffInfo.getValue(indieSpeed, slv);
                o2.rOption = buffSkillId;
                o2.tOption = tOpt;
                tsm.putCharacterStatValue(IndieSpeed, o2, true);
                o3.nOption = buffInfo.getValue(indieJump, slv);
                o3.rOption = buffSkillId;
                o3.tOption = tOpt;
                tsm.putCharacterStatValue(IndieJump, o3, true);
                break;
            case Lara.ARBOR_AWAY_1:
                o1.nOption = si.getValue(indieBDR, slv);
                o1.rOption = skillID;
                tsm.putCharacterStatValue(IndieBDR, o1);
                o2.nOption = si.getValue(SkillStat.x, slv);
                o2.rOption = skillID;
                tsm.putCharacterStatValue(IndieCrDmg, o2);
                o3.nOption = si.getValue(indieStance, slv);
                o3.rOption = skillID;
                tsm.putCharacterStatValue(IndieStance, o3);
                break;
        }
        tsm.sendSetStatPacket();
    }

    public void activateTimer(int initialDelayMS, int delayMS) {
        EventManager.stopTimer(aaTimer);
        aaTimer = EventManager.addFixedRateEvent(this::doScheduledFuture, initialDelayMS, delayMS);
    }

    private void doScheduledFuture() {
        int skillID = getSkillID();
        SkillInfo si = SkillData.getSkillInfoById(getSkillID());
        int slv = getSlv();
        Field field = getField();
        List<Char> chrList = field.getCharsInRect(getRect()); // probably should add a party members check.
        List<Mob> mobList = field.getMobsInRect(getRect());
        switch (skillID) {
            case Xenon.TEMPORAL_POD:
                for (Char chr : chrList) {
                    TemporaryStatManager tsm = chr.getTemporaryStatManager();
                    if (tsm.hasStat(OnCapsule) && !chr.hasSkillOnCooldown(SkillConstants.XENON_POD_FOR_COOLDOWN)) {
                        for (var skillId : chr.getSkillCoolTimes().keySet()) {
                            SkillInfo cooling = SkillData.getSkillInfoById(skillId);
                            if (cooling != null && !cooling.isNotCooltimeReset()) {
                                chr.reduceSkillCoolTime(skillId, 1000);

                            }
                        }
                        chr.addSkillCoolTime(SkillConstants.XENON_POD_FOR_COOLDOWN, 950);
                    }
                }
                break;
            case SPIRITS_DOMAIN:
                int stateMultiplier = getOption() + 1;
                int healed = si.getValue(SkillStat.y, slv) * stateMultiplier;
                for (Char chr : chrList) {
                    chr.heal(chr.getHPPerc(healed));
                    chr.healMP((int) ((chr.getMaxMP() * healed) / 100D));
                }
                break;
            case BeastTamer.PURR_ZONE:
                for (Char chr : chrList) {
                    chr.heal(si.getValue(hp, slv));
                }
                for (var mob : mobList) {
                    mob.damageBySkill(getOwner(), getSkillID(), getSlv(), 1, getOwner().getDamageCalc()
                            .calcDotDamage(mob, skillID, slv, si.getValue(damage, slv)));
                }
                break;
            case Lara.ERUPTION_SUNRISE_WELL_ACTIVE_2:
                var secondAtomSI = SkillData.getSkillInfoOrLog(Lara.ERUPTION_SUNRISE_WELL_ACTIVE_3, "Sunrise Well");
                if (secondAtomSI == null) {
                    break;
                }
                List<SecondAtom> saList = new ArrayList<>();
                for (var sai : secondAtomSI.getSecondAtomInfos()) {
                    var sa = SecondAtom.createFromInfo(getOwner(), Lara.ERUPTION_SUNRISE_WELL_ACTIVE_3, sai);
                    sa.setPosition(getRect().getRandomPositionInside());
                    sa.setCustomList(new ArrayList<>() {{
                        add(sa.getPosition().getX());
                        add(sa.getPosition().getY());
                    }});
                    saList.add(sa);
                }
                if (saList.size() > 0) {
                    getOwner().spawnSecondAtoms(saList);
                }
                break;
            case Lara.ERUPTION_SUNRISE_WELL_UPGRADE_4_ACTIVE_2:
            case Lara.HEXA_ERUPTION_SUNRISE_WELL_LAVA:
                int sunAtomId = getSkillID() == Lara.HEXA_ERUPTION_SUNRISE_WELL_LAVA
                        ? Lara.HEXA_ERUPTION_SUNRISE_WELL_ATOM : Lara.ERUPTION_SUNRISE_WELL_UPGRADE_4_ACTIVE_3;
                secondAtomSI = SkillData.getSkillInfoOrLog(sunAtomId, "Sunrise Well");
                if (secondAtomSI == null) {
                    break;
                }
                saList = new ArrayList<>();
                for (var sai : secondAtomSI.getSecondAtomInfos()) {
                    var sa = SecondAtom.createFromInfo(getOwner(), sunAtomId, sai);
                    sa.setPosition(getRect().getRandomPositionInside());
                    sa.setCustomList(new ArrayList<>() {{
                        add(sa.getPosition().getX());
                        add(sa.getPosition().getY());
                    }});
                    saList.add(sa);
                }
                if (saList.size() > 0) {
                    getOwner().spawnSecondAtoms(saList);
                }
                break;
            case Lara.MANIFESTATION_SUNLIGHT_FILLED_GROUND_ACTIVE_1:
                for (var chr : chrList) {
                    chr.heal(chr.getHPPerc(si.getValue(hp, slv)));
                }
                break;
            case Lara.ARBOR_AWAY_1:
                for (var chr : chrList) {
                    var cTsm = chr.getTemporaryStatManager();
                    cTsm.removeAllDebuffs();
                }
                break;
            default:
                log.error(String.format("Unhandled AffectedArea Timer. SkillId: %d", skillID));
                EventManager.stopTimer(aaTimer);
                break;
        }
    }

    public int getDuration() {
        return duration;
    }

    public synchronized int getHealsLeft() {
        return healsLeft;
    }

    public synchronized void setHealsLeft(int healsLeft) {
        this.healsLeft = healsLeft;
    }

    /** What one press on a counted area took: nothing (no heals left), a heal, or its last heal. */
    public enum HealTake {
        NONE, TAKEN, LAST
    }

    /** Takes one of the area's heals; only one press gets the last. */
    public synchronized HealTake takeHeal() {
        if (healsLeft <= 0) {
            return HealTake.NONE;
        }
        healsLeft--;
        return healsLeft == 0 ? HealTake.LAST : HealTake.TAKEN;
    }

    public long getExpireAtMs() {
        return expireAtMs;
    }

    public void setExpireAtMs(long expireAtMs) {
        this.expireAtMs = expireAtMs;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public void handleAARemoved() {
        Field field = getField();

        // Mob Affected Areas
        if (getAaType() == 1) {

            // Demian Flying Sword Affected Area.
            if (getSkillID() == 131 && getSlv() == 28) {
                DemianFlyingSword sword = (DemianFlyingSword) field.getLifeByObjectID(getIdk());
                if (sword != null) {
                    List<Position> path;
                    if (new Random().nextBoolean()) {
                        path = DemianFlyingSwordPath.flyingSwordPathBouncing1;
                    } else {
                        path = DemianFlyingSwordPath.flyingSwordPathBouncing2;
                    }
                    sword.setDemianFlyingSwordPath(DemianFlyingSwordPath.flyingSwordBouncingPath(path));
                    sword.startPath();
                    sword.target();
                }
            }

            // Char Affected Areas
        } else {

            switch (getSkillID()) {
                case Illium.LONGINUS_ZONE:
                    ((Illium) getOwner().getJobHandler()).swReactOnLonginusZone(getRect());
                    break;
            }

        }
    }

    @Override
    public void broadcastSpawnPacket(Char onlyChar, EnterType enterType) {
        Field field = getField();
        if (onlyChar == null) {
            field.broadcastPacket(FieldPacket.affectedAreaCreated(this));
        } else {
            onlyChar.write(FieldPacket.affectedAreaCreated(this));
        }
    }

    @Override
    public void broadcastLeavePacket() {
        left = true;
        EventManager.stopTimer(aaTimer);
        handleAARemoved(); // events to happen upon removal of AffectedArea
        Field field = getField();
        field.broadcastPacket(FieldPacket.affectedAreaRemoved(this, byMistEruption));
        for (Char chr : field.getCharsReadOnly()) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            if (tsm.hasAffectedArea(this)) {
                tsm.removeAffectedArea(this);
            }
        }
    }

    public List<AreaStrike> getStrikes() {
        return strikes;
    }

    public void setStrikes(List<AreaStrike> strikes) {
        this.strikes = List.copyOf(strikes);
    }

    /** The growing and shrinking steps of a multiScaleInstallArea mob area, or null for any other area. */
    public MultiScaleInstallArea.Shape getMultiScale() {
        return multiScale;
    }

    public void setMultiScale(MultiScaleInstallArea.Shape multiScale) {
        this.multiScale = multiScale;
    }

    /** Counts one hit of a strike; false once every strike has hit. */
    public synchronized boolean takeStrikeHit() {
        if (strikeHits >= strikes.size()) {
            return false;
        }
        strikeHits++;
        return true;
    }

    public void setIdk(int idk) {
        this.idk = idk;
    }

    public int getIdk() {
        return idk;
    }

    public Mob getOwnerMob() {
        var life = getField().getLifeByObjectID(getMobOwnerOID());
        if (life instanceof Mob) {
            return (Mob) life;
        }
        return null;
    }

    public int getMobLv() {
        return mobLv;
    }

    public void setMobLv(int mobLv) {
        this.mobLv = mobLv;
    }
}
