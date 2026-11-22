package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.*;
import java.util.stream.Collectors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ScheduledFuture;
import net.swordie.ms.handlers.executors.EventManager;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class BlazeWizard extends Noblesse {

    public static final int ELEMENTAL_HARMONY_INT = 10000248;

    public static final int ORBITAL_FLAME = 12001020;
    public static final int GREATER_ORBITAL_FLAME = 12100020;
    public static final int GRAND_ORBITAL_FLAME = 12110020;
    public static final int FINAL_ORBITAL_FLAME = 12120006;

    public static final int ORBITAL_FLAME_ATOM = 12000026;
    public static final int GREATER_ORBITAL_FLAME_ATOM = 12100028;
    public static final int GRAND_ORBITAL_FLAME_ATOM = 12110028;
    public static final int FINAL_ORBITAL_FLAME_ATOM = 12120010;
    public static final int GRAND_ORBITAL_FLAME_ATOM_2 = 12110030;
    public static final int FINAL_ORBITAL_FLAME_ATOM_2 = 12120017;
    public static final int FINAL_ORBITAL_FLAME_ATOM_3 = 12120019;
    public static final int FINAL_ORBITAL_FLAME_ATOM_4 = 12120020;
    public static final int PHOENIX_DRIVE_ATOM = 12121057; // Phoenix Drive
    public static final int PHOENIX_DRIVE_ATOM_2 = 12121059; // Phoenix Drive
    public static final int HEXA_ORBITAL_FLAME = 12141000;
    public static final int HEXA_ORBITAL_FLAME_ATOM = 12141001;
    public static final int HEXA_ORBITAL_FLAME_ATOM_2 = 12141002;
    public static final int HEXA_ORBITAL_FLAME_ATOM_3 = 12141004;
    public static final int HEXA_ORBITAL_FLAME_ATOM_4 = 12141005;
    public static final int HEXA_PHOENIX_DRIVE_ATOM = 12141012; // HEXA Phoenix Drive
    public static final int HEXA_PHOENIX_DRIVE_ATOM_2 = 12141014; // HEXA Phoenix Drive

    public static final int FIREWALK_HORIZONTAL = 12001028;
    public static final int FIREWALK_VERTICAL = 12001027;

    public static final int IGNITION = 12100024; // Orbital Explosion (v265 12101024)
    public static final int IGNITION_EXPLOSION = 12100029; // Explosion Attack
    public static final int FLASHFIRE = 12101025; //Special Skill
    public static final int CONTROLLED_BURN = 12101022; //Special Skill

    public static final int PHOENIX_RUN = 12111023; //Special Buff
    public static final int PHOENIX_RUN_EFFECTS = 12111029;

    public static final int TOWERING_INFERNO = 12121002;
    public static final int BURNING_CONDUIT = 12121005;
    public static final int BURNING_CONDUIT_SELF = 12121016;
    private static final short BURNING_CONDUIT_AREA_DELAY = 6;
    private static final int PERCENT = 100;
    public static final int FIRES_OF_CREATION = 12121004; //only used for visual cooldown
    public static final int FIRES_OF_CREATION_FOX = 12120014; //Buff
    public static final int FIRES_OF_CREATION_LION = 12120013; //Buff
    public static final int FLAME_BARRIER = 12121003; //Buff
    public static final int CALL_OF_CYGNUS_BW = 12121000; //Buff
    public static final int ORBITAL_FLAME_RANGE = 12121043; // Buff - toggle

    public static final int CATACLYSM = 12121052;
    public static final int GLORY_OF_THE_GUARDIANS_BW = 12121053;
    public static final int DRAGON_BLAZE = 12121054;

    public static final int SAVAGE_FLAME = 400021042;
    public static final int SAVAGE_FLAME_LION = 400021043;
    public static final int SAVAGE_FLAME_FOX = 400021044;
    public static final int SAVAGE_FLAME_FOX_ATOM = 400021045;
    public static final int INFERNO_SPHERE = 400021072;
    public static final int SALAMANDER_MISCHIEF = 400021092;
    public static final int SALAMANDER_MISCHIEF_END_BUFF = 400021093;
    public static final int ORBITAL_INFERNO = 400021004;

    //Flame Elements
    public static final int FLAME_ELEMENT = 12000022;
    public static final int GREATER_FLAME_ELEMENT = 12100026;
    public static final int GRAND_FLAME_ELEMENT = 12110024;
    public static final int FINAL_FLAME_ELEMENT = 12120007;
    public static final int HEXA_IGNITION = 12140015; // HEXA Orbital Explosion (v265 12141015)
    public static final int ORBITAL_EXPLOSION_BONUS = 12101030;
    public static final int HEXA_PHOENIX_DRIVE = 12141010;
    public static final int BLAZING_EXTINCTION = 12121001;
    public static final int HEXA_BLAZING_EXTINCTION = 12141007;
    public static final int BLAZING_EXTINCTION_FOX = 12121025;
    public static final int HEXA_BLAZING_EXTINCTION_FOX = 12141009;
    public static final int HEXA_ORBITAL_EXPLOSION_BONUS = 12141016;
    // Orbital Explosion counts these landing (Skill.wz 12101030 skillList2)
    private static final java.util.Set<Integer> ORBITAL_EXPLOSION_COUNTED = java.util.Set.of(12000026, 12100028,
            GRAND_ORBITAL_FLAME_ATOM, GRAND_ORBITAL_FLAME_ATOM_2, FINAL_ORBITAL_FLAME_ATOM, FINAL_ORBITAL_FLAME_ATOM_2, FINAL_ORBITAL_FLAME_ATOM_3, FINAL_ORBITAL_FLAME_ATOM_4, PHOENIX_DRIVE_ATOM, PHOENIX_DRIVE_ATOM_2, ORBITAL_INFERNO, HEXA_ORBITAL_FLAME_ATOM,
            HEXA_ORBITAL_FLAME_ATOM_2, HEXA_ORBITAL_FLAME_ATOM_3, HEXA_ORBITAL_FLAME_ATOM_4, HEXA_PHOENIX_DRIVE_ATOM, HEXA_PHOENIX_DRIVE_ATOM_2, BlazeWizard.ETERNITY, BlazeWizard.ETERNITY_ATTACK, INFERNO_SPHERE);
    public static final int ETERNITY = 12141500;
    public static final int ETERNITY_ATTACK = 12141501;

    private static final int[] addedSkills = new int[]{
            ELEMENTAL_HARMONY_INT
    };


    boolean used;
    Position chrPos;
    int prevmap;
    private static final int CATACLYSM_INVINCIBLE_SEC = 5; // hardcode-ok: 12121052 y=5000 matches but isn't labelled
    private static final int EMBER_MS = 60000; // hardcode-ok

    private byte phoenixFeatherCount = 0;

    public byte getPhoenixFeatherCount() {
        return phoenixFeatherCount;
    }

    public void setPhoenixFeatherCount(byte phoenixFeatherCount) {
        this.phoenixFeatherCount = phoenixFeatherCount;
    }

    public BlazeWizard(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, true);
            removeSkillBeforeFourthJob(CALL_OF_CYGNUS_BW);
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isBlazeWizard(id);
    }

    private void summonFlameElement() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        var flameElement = getFlameElement();
        if (flameElement == 0) {
            return;
        }

        var skill = chr.getSkill(flameElement);
        var si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();

        var opt = tsm.getOptByCTSAndSkill(ElementFlameBuff, flameElement);
        if (opt == null) {
            var o1 = new Option();
            o1.nOption = si.getValue(x, slv);
            o1.rOption = flameElement;
            o1.tOption = si.getValue(time, slv);
            tsm.putCharacterStatValue(ElementFlameBuff, o1, true);
            tsm.sendSetStatPacket();
        } else {
            opt.tOption = si.getValue(time, slv) * 1000;
            tsm.updateBuffExtendTime(ElementFlameBuff, opt);
            if (opt.summon != null && opt.summon.getField() != null) {
                opt.summon.getField().rescheduleSummonRemoval(opt.summon);
            }
        }
    }

    // the client casts the element once the ElementFlameBuff arrives; the summon leaves with the buff
    private void castFlameElement(int skillId, int slv) {
        var summon = Summon.getSummonByNoCTS(chr, skillId, slv);
        summon.setFlyMob(false);
        summon.setAssistType(AssistType.None);
        chr.getField().spawnSummonAndRemoveOld(summon);
        var opt = chr.getTemporaryStatManager().getOptByCTSAndSkill(ElementFlameBuff, skillId);
        if (opt != null) {
            opt.summon = summon;
        }
    }

    private int getFlameElement() {
        int skill = 0;
        if (chr.hasSkill(FLAME_ELEMENT)) {
            skill = FLAME_ELEMENT;
        }
        if (chr.hasSkill(GREATER_FLAME_ELEMENT)) {
            skill = GREATER_FLAME_ELEMENT;
        }
        if (chr.hasSkill(GRAND_FLAME_ELEMENT)) {
            skill = GRAND_FLAME_ELEMENT;
        }
        if (chr.hasSkill(FINAL_FLAME_ELEMENT)) {
            skill = FINAL_FLAME_ELEMENT;
        }
        return skill;
    }


    // Attack related methods ------------------------------------------------------------------------------------------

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
            slv = (byte) skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }
        if (hasHitMobs) {
            if (attackInfo.skillId == SALAMANDER_MISCHIEF) {
                increaseSalamanderHitCount();
            }
            if (attackInfo.skillId != SALAMANDER_MISCHIEF && chr.getField().getSummonByChrAndSkillId(chr, SALAMANDER_MISCHIEF) != null) {
                var targetId = Util.getRandomFromCollection(attackInfo.mobAttackInfo).mobId;
                createSalamanderSecondAtom(targetId);
            }
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();

        switch (attackInfo.skillId) {
            case ORBITAL_FLAME_ATOM:
            case GRAND_ORBITAL_FLAME_ATOM:
            case FINAL_ORBITAL_FLAME_ATOM:
                break;
            case FIRES_OF_CREATION_LION:
                chr.setSkillCooldown(SAVAGE_FLAME, chr.getSkillLevel(SAVAGE_FLAME)); // hardcode-ok
                chr.dispose();
                break;
        }

        super.handleAttack(c, attackInfo);
    }

    /**
     * After the damage and kills, as GMS sends them: the Flame Elemental buff refresh, then the Orbital Explosion count,
     * then Cataclysm's invincibility. A Blaze Wizard skill attack refreshes the buff even when it hits nothing; a flame
     * that Orbital Explosion counts, and any other attack, only when it lands.
     */
    @Override
    public void afterAttackDamage(Client c, AttackInfo attackInfo) {
        int skillId = attackInfo.skillId;
        boolean landed = !attackInfo.mobAttackInfo.isEmpty();
        boolean ownDirectAttack = JobConstants.isBlazeWizard(SkillConstants.getSkillRootFromSkill(skillId))
                && !ORBITAL_EXPLOSION_COUNTED.contains(skillId);
        if (refreshesFlameElement(skillId) && (landed || ownDirectAttack)) {
            summonFlameElement();
        }
        if (landed) {
            orbitalExplosion(attackInfo);
        }
        if (attackInfo.skillId == CATACLYSM) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, CATACLYSM, CATACLYSM_INVINCIBLE_SEC), true);
            tsm.sendSetStatPacket();
        }
        super.afterAttackDamage(c, attackInfo);
    }

    private static boolean refreshesFlameElement(int skillId) {
        return skillId != DRAGON_BLAZE && skillId != HEXA_PHOENIX_DRIVE
                && skillId != ORBITAL_EXPLOSION_BONUS && skillId != HEXA_ORBITAL_EXPLOSION_BONUS;
    }

    public void createOrbitalFlameForceAtom(int skillID, int dir) {
        SkillInfo si = SkillData.getSkillInfoById(skillID);
        var slv = (byte) chr.getSkillLevel(skillID);
        int range = si.getValue(SkillStat.range, slv);
        ForceAtomEnum fae;
        switch (skillID) {
            case BlazeWizard.FINAL_ORBITAL_FLAME:
                fae = ForceAtomEnum.ORBITAL_FLAME_4;
                skillID = BlazeWizard.FINAL_ORBITAL_FLAME_ATOM;
                break;
            case BlazeWizard.GRAND_ORBITAL_FLAME:
                fae = ForceAtomEnum.ORBITAL_FLAME_3;
                skillID = BlazeWizard.GRAND_ORBITAL_FLAME_ATOM;
                break;
            case BlazeWizard.GREATER_ORBITAL_FLAME:
                fae = ForceAtomEnum.ORBITAL_FLAME_2;
                skillID = BlazeWizard.GREATER_ORBITAL_FLAME_ATOM;
                break;
            default:
                fae = ForceAtomEnum.ORBITAL_FLAME_1;
                skillID = BlazeWizard.ORBITAL_FLAME_ATOM;
                break;
        }

        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        boolean hasRangeHyperBuff = tsm.hasStatBySkillId(BlazeWizard.ORBITAL_FLAME_RANGE);
        if (hasRangeHyperBuff) {
            range = tsm.getOptByCTSAndSkill(CharacterTemporaryStat.AddRangeOnOff, BlazeWizard.ORBITAL_FLAME_RANGE).nOption;
        }
        int angle = 0;
        int curTime = Util.getCurrentTime();
        int firstImpact = 5;
        int secondImpact = 21;
        switch (dir) {
            case 1: // right
                break;
            case 2: // up
                angle = 90;
                firstImpact = 11;
                secondImpact = 13;
                if (tsm.hasStat(CharacterTemporaryStat.AddRangeOnOff)) {
                    range /= 1.4;
                }
                break;
            case 3: // down
                angle = 90;
                firstImpact = 11;
                secondImpact = 13;
                if (tsm.hasStat(CharacterTemporaryStat.AddRangeOnOff)) {
                    range /= 1.4;
                }
                break;
        }

        if (hasRangeHyperBuff) {
            secondImpact = (int) (secondImpact * (SkillChangeConstants.PRE_PORT_CUSTOMS ? SkillChangeConstants.ORBITAL_FLAME_RANGE_MULTIPLIER : 1)); // [BlazeWizard] Custom Skill Change
        }

        ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), firstImpact, secondImpact,
                angle, 0, curTime, si.getValue(SkillStat.mobCount, slv), skillID, new Position(0, 0));
        List<ForceAtomInfo> faiList = new ArrayList<>();
        faiList.add(fai);
        // GMS sends the flame to the others only: the caster's client already fires it
        ForceAtom flame = new ForceAtom(false, 0, chr.getId(), fae, false,
                new ArrayList<>(), skillID, faiList, null, dir, range, null, 0, null, 0);
        chr.getField().broadcastPacket(net.swordie.ms.connection.packet.field.FieldPacket.createForceAtom(flame), chr);
        chr.addForceAtom(flame);

        summonFlameElement();
    }

    /**
     * Orbital Explosion is a passive: n is 1 plus the counted hits that landed; the hit after x of them sends the flame
     * energy hit and starts the count again at 1.
     */
    private void orbitalExplosion(AttackInfo attackInfo) {
        if (!ORBITAL_EXPLOSION_COUNTED.contains(attackInfo.skillId)) {
            return;
        }
        int passive = chr.hasSkill(HEXA_IGNITION) ? HEXA_IGNITION : IGNITION;
        SkillInfo si = SkillData.getSkillInfoById(passive);
        if (si == null || !chr.hasSkill(passive)) {
            return;
        }
        int needed = si.getValue(x, chr.getSkillLevel(passive));
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option current = tsm.getOptByCTSAndSkill(OrbitalExplosion, passive);
        int count = current == null ? 1 : current.nOption;
        if (count > needed) {
            chr.write(UserLocal.userBonusAttackRequest(passive == HEXA_IGNITION ? HEXA_ORBITAL_EXPLOSION_BONUS
                    : ORBITAL_EXPLOSION_BONUS, attackInfo.getMobIds()));
            count = 1;
        } else {
            count++;
        }
        tsm.putCharacterStatValue(OrbitalExplosion, new Option(count, passive, 0), true);
        tsm.sendSetStatPacket();
    }

    @Override
    public int alterMpCon(int mpCon, int skillId, int slv, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (source.isAttackRequest() && skillId == SALAMANDER_MISCHIEF) {
            return chr.getSkillStatValue(v, SALAMANDER_MISCHIEF);
        }
        if (source.isAttackRequest() && isPhoenixDriveVolley(skillId)) {
            return 0; // paid on cast
        }
        return super.alterMpCon(mpCon, skillId, slv, attackInfo, sui, source);
    }

    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        if (source.isAttackRequest() && isPhoenixDriveVolley(attackInfo.skillId)) {
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        if (skillId == FLASHFIRE && isPlacingFlashfireTrail()) {
            return BypassCooldownCheckType.BypassCheckAndCooldown;
        }
        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    /** Only the teleport back to the trail has a cooldown; leaving the trail has none. */
    private boolean isPlacingFlashfireTrail() {
        return !used || chr.getFieldID() != prevmap;
    }

    /** Phoenix Drive's repeated hits while its buff is on (the cast set the cooldown). */
    private boolean isPhoenixDriveVolley(int skillId) {
        if (skillId != DRAGON_BLAZE && skillId != HEXA_PHOENIX_DRIVE) {
            return false;
        }
        Option o = chr.getTemporaryStatManager().getOption(DevilishPower);
        return o != null && o.rOption == skillId;
    }

    // Skill related methods -------------------------------------------------------------------------------------------

    private ScheduledFuture<?> eternityTimer;

    // Eternity: the phoenix strikes every 3 s while the buff lasts
    private void eternityAttack() {
        if (!chr.isOnline() || !chr.getTemporaryStatManager().hasStat(SixthPhoenix)) {
            eternityTimer = null;
            return;
        }
        chr.write(UserLocal.userBonusAttackRequest(ETERNITY_ATTACK));
        eternityTimer = EventManager.addEvent(this::eternityAttack, 3000, TimeUnit.MILLISECONDS);
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Summon summon;
        Field field = chr.getField();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case ETERNITY:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(SixthPhoenix, o1);
                tsm.sendSetStatPacket();
                if (eternityTimer == null || eternityTimer.isDone()) {
                    eternityTimer = EventManager.addEvent(this::eternityAttack, 3000, TimeUnit.MILLISECONDS);
                }
                break;
            case FLASHFIRE: // TODO
                Position flamepos = chr.getPosition();
                if (used) {
                    if (chr.getFieldID() != prevmap) {
                        //Set Blink
                        prevmap = chr.getFieldID();
                        chr.write(WvsContext.flameWizardFlareBlink(chr, flamepos, false));
                        chrPos = chr.getPosition();
                        used = true;
                    } else {
                        //Clear Blink + Teleport
                        chr.write(WvsContext.flameWizardFlareBlink(chr, chrPos, true));
                        used = false;
                    }
                } else {
                    //Set Blink
                    prevmap = chr.getFieldID();
                    chr.write(WvsContext.flameWizardFlareBlink(chr, flamepos, false));
                    chrPos = chr.getPosition();
                    used = true;
                }
                break;
            case CONTROLLED_BURN:
                int healmp = si.getValue(x, slv);
                int healpercent = (chr.getMaxMP() * healmp) / 100;
                chr.healMP(healpercent);
                break;
            case BURNING_CONDUIT:
                burningConduit(si, slv);
                break;
            case FIREWALK_HORIZONTAL:
            case FIREWALK_VERTICAL:
                field.broadcastPacket(WvsContext.flameWizardFlameWalkEffect(chr));
                break;
            case FLAME_BARRIER:
                // blocks x status conditions; the client times the shell itself and sends no expiry
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.xOption = (int) TimeUnit.SECONDS.toMillis(si.getValue(time, slv));
                tsm.putCharacterStatValue(AntiMagicShell, o1);
                break;
            case DRAGON_BLAZE: // Phoenix Drive
            case HEXA_PHOENIX_DRIVE:
                // v271 index 443: while n != 0 the client keys down r and sends a magic attack every subTime ms
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(DevilishPower, o1);
                break;
            case HEXA_BLAZING_EXTINCTION:
                // the plain throw's second cooldown (the fox, 12121025) comes from skill-cooldown-start.tsv; no GMS
                // log of the HEXA throw yet, and inheriting that row would put it on the plain fox's key
                chr.setSkillCooldown(HEXA_BLAZING_EXTINCTION_FOX, slv); // hardcode-ok
                break;
            case BLAZING_EXTINCTION_FOX:
            case HEXA_BLAZING_EXTINCTION_FOX: {
                Summon orb = Summon.getSummonBy(chr, skillId, slv);
                orb.setMoveAction((byte) 4);
                orb.setMoveAbility(MoveAbility.Stop);
                orb.setAssistType(AssistType.Attack);
                chr.getField().spawnSummonAndRemoveOld(orb);
                break;
            }
            case FIRES_OF_CREATION:
                // cast with the skill's own id: the plain cast is Blazing Lion
                if (!chr.hasSkillOnCooldown(FIRES_OF_CREATION_FOX) && !chr.hasSkillOnCooldown(FIRES_OF_CREATION_LION)) {
                    handleSkill(chr, tsm, FIRES_OF_CREATION_LION, slv, inPacket, skillUseInfo);
                }
                break;
            case FIRES_OF_CREATION_FOX:
            case FIRES_OF_CREATION_LION:
                si = SkillData.getSkillInfoById(FIRES_OF_CREATION);
                slv = chr.getSkillLevel(FIRES_OF_CREATION);

                if (chr.hasSkillOnCooldown(FIRES_OF_CREATION_FOX) || chr.hasSkillOnCooldown(FIRES_OF_CREATION_LION)) {
                    break;
                }
                chr.setSkillCooldown(FIRES_OF_CREATION, slv); // hardcode-ok; to display cooldown in quickslot
                chr.setSkillCooldown(FIRES_OF_CREATION_FOX, slv); // hardcode-ok
                chr.setSkillCooldown(FIRES_OF_CREATION_LION, slv); // hardcode-ok

                field.getSummons().stream()
                        .filter(s -> (s.getSkillID() == FIRES_OF_CREATION_FOX || s.getSkillID() == FIRES_OF_CREATION_LION)
                                && s.getChr() == chr)
                        .forEach(field::removeLife);

                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setFlyMob(skillId == FIRES_OF_CREATION_FOX);
                summon.setMoveAbility(skillId == FIRES_OF_CREATION_LION ? MoveAbility.WalkSmart : MoveAbility.Walk);
                summon.setAssistType(AssistType.AttackCounter);
                // the essence stays until it is switched (Skill.wz time 10000 sec): no term, no end
                summon.setSummonTerm(0);
                field.spawnSummonAndRemoveOld(summon);

                o1.nOption = si.getValue(y, slv);
                o1.rOption = skillId;
                tsm.putCharacterStatValue(IgnoreTargetDEF, o1, true);
                break;
            case PHOENIX_RUN:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(FlareTrick, o1, true);
                break;
            case GLORY_OF_THE_GUARDIANS_BW:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;

            case ORBITAL_FLAME_RANGE:
                if (tsm.hasStat(AddRangeOnOff)) {
                    tsm.removeStatsBySkill(skillId);
                    tsm.sendResetStatPacket();
                } else {
                    o1.nOption = (int) (si.getValue(range, slv) * (SkillChangeConstants.PRE_PORT_CUSTOMS ? SkillChangeConstants.ORBITAL_FLAME_RANGE_MULTIPLIER : 1)); // [BlazeWizard] Custom Skill Change
                    o1.rOption = skillId;
                    tsm.putCharacterStatValue(AddRangeOnOff, o1);
                }
                break;
            case SALAMANDER_MISCHIEF:
                createSalamanderSummon(slv);
                break;
            case FLAME_ELEMENT:
            case GREATER_FLAME_ELEMENT:
            case GRAND_FLAME_ELEMENT:
            case FINAL_FLAME_ELEMENT:
                castFlameElement(skillId, slv);
                break;
        }
        tsm.sendSetStatPacket();
    }

    /**
     * The pentacle lasts time sec stretched by buff duration; its own damage and speed (12121016) stay on the caster x ms
     * longer, also outside it. The area itself buffs the party members standing on it.
     */
    private void burningConduit(SkillInfo si, int slv) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int areaMs = (int) (si.getValue(time, slv) * 1000L * chr.getTotalStat(BaseStat.buffTimeR) / PERCENT);
        SkillInfo selfSi = SkillData.getSkillInfoById(BURNING_CONDUIT_SELF);
        if (selfSi != null) {
            int selfMs = areaMs + si.getValue(x, slv);
            Option booster = new Option(selfSi.getValue(indieBooster, slv), BURNING_CONDUIT_SELF, selfMs);
            booster.setInMillis(true);
            tsm.putCharacterStatValue(IndieBooster, booster, true);
            Option damage = new Option(selfSi.getValue(indieDamR, slv), BURNING_CONDUIT_SELF, selfMs);
            damage.setInMillis(true);
            tsm.putCharacterStatValue(IndieDamR, damage, true);
            tsm.sendSetStatPacket();
        }
        AffectedArea aa = AffectedArea.getPassiveAA(chr, BURNING_CONDUIT, slv);
        aa.setPosition(chr.getPosition());
        aa.setRect(aa.getPosition().getRectAround(si.getFirstRect()));
        aa.setDelay(BURNING_CONDUIT_AREA_DELAY);
        aa.setDuration(areaMs);
        chr.getField().spawnAffectedArea(aa);
    }

    @Override
    public void handleSkillPrepareStart(Char chr, int skillId, SkillUseInfo sui) {
        switch (skillId) {
            case SAVAGE_FLAME_LION:
                chr.setSkillCooldown(SAVAGE_FLAME, sui.slv); // hardcode-ok
                break;
        }
        super.handleSkillPrepareStart(chr, skillId, sui);
    }

    public void handleSecondAtomCollisionRequest(Map<Integer, Integer> attackMap) {
        for (var entry : attackMap.entrySet()) {
            var saObjId = entry.getKey();
            var targetId = entry.getValue();

            var sa = chr.getSecondAtomById(saObjId);
            if (sa != null && targetId == 0) {
                chr.removeSecondAtom(Collections.singletonList(saObjId));
                handleSecondAtomRemoveRequest(saObjId); // if targetid == 0 -> salamander will return to player. Thus we have to do that logic
            }
        }
    }

    private void increaseSalamanderHitCount() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        if (tsm.hasStat(SalamanderMischief)) {
            var si = SkillData.getSkillInfoById(SALAMANDER_MISCHIEF);
            var slv = chr.getSkillLevel(SALAMANDER_MISCHIEF);
            var maxCount = si.getValue(z, slv);
            var o = tsm.getOption(SalamanderMischief);

            o.nOption += 1;
            o.nOption = Math.min(maxCount, o.nOption);
            tsm.updateBuff(SalamanderMischief, o);
        } else {
            Option o = new Option(1, SALAMANDER_MISCHIEF, EMBER_MS);
            tsm.putCharacterStatValue(SalamanderMischief, o);
            tsm.sendSetStatPacket();
        }

    }

    private void createSalamanderSummon(int slv) {
        Summon summon = Summon.getSummonBy(chr, SALAMANDER_MISCHIEF, slv);
        chr.getField().spawnSummon(summon);
    }

    private void createSalamanderSecondAtom(int targetId) {
        var skillId = SALAMANDER_MISCHIEF;
        if (!chr.hasSkill(skillId)) {
            return;
        }

        Summon summon = chr.getField().getSummonByChrAndSkillId(chr, skillId);

        if (summon == null || summon.isHide()) {
            return;
        }

        var si = SkillData.getSkillInfoById(skillId);
        var sai = si.getSecondAtomInfos().get(0);

        var sa = SecondAtom.createFromInfo(chr, skillId, sai);
        sa.setTargetId(targetId);

        summon.setHide(true);
        chr.getField().broadcastPacket(Summoned.summonedSkill(summon, (byte) 0, 0, null));

        chr.spawnSecondAtoms(Collections.singletonList(sa));
    }

    @Override
    public boolean handleSecondAtomRemoveRequest(int objectId) {
        Summon summon = chr.getField().getSummonByChrAndSkillId(chr, SALAMANDER_MISCHIEF);
        if (summon != null) {
            summon.setHide(false);
            chr.getField().broadcastPacket(Summoned.summonedSkill(summon, (byte) 0, 0, null));
        }

        return super.handleSecondAtomRemoveRequest(objectId);
    }

    private void giveSalamanderMischiefEndBuff(int count) {
        Skill skill = chr.getSkill(SALAMANDER_MISCHIEF);
        if (count <= 0 || skill == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        var si = SkillData.getSkillInfoById(skill.getSkillId());
        var endBuffSI = SkillData.getSkillInfoById(SALAMANDER_MISCHIEF_END_BUFF);
        var slv = skill.getCurrentLevel();
        var maxCount = si.getValue(z, slv);
        count = Math.min(maxCount, count);
        var startMad = endBuffSI.getValue(indieMad, slv);
        var multiplier = endBuffSI.getValue(x, slv);
        var finalMad = startMad + (multiplier * count);
        Option o = new Option(finalMad, endBuffSI.getSkillId(), endBuffSI.getValue(time, slv));
        tsm.putCharacterStatValue(IndieMAD, o, true);
        tsm.sendSetStatPacket();
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option option) {
        if (cts == IndieSummon && option.rOption == SALAMANDER_MISCHIEF) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            if (tsm.hasStat(SalamanderMischief)) {
                int count = tsm.getOption(SalamanderMischief).nOption;
                tsm.removeStatsBySkill(SALAMANDER_MISCHIEF);
                giveSalamanderMischiefEndBuff(count);
            }
        }

        super.handleRemoveCTS(cts, option);
    }

    public void doFoxSavageFlameAttack() {
        createSavageFlameForceAtoms();
        chr.setSkillCooldown(BlazeWizard.SAVAGE_FLAME, chr.getSkillLevel(BlazeWizard.SAVAGE_FLAME)); // hardcode-ok
    }

    private void createSavageFlameForceAtoms() {
        SkillInfo si = SkillData.getSkillInfoById(SAVAGE_FLAME);
        Field field = chr.getField();
        int slv = chr.getSkillLevel(SAVAGE_FLAME);
        Rect rect = chr.getPosition().getRectAround(SkillData.getSkillInfoById(SAVAGE_FLAME_FOX).getFirstRect());
        if (!chr.isLeft()) {
            rect = rect.horizontalFlipAround(chr.getPosition().getX());
        }
        int atomsCreated = si.getValue(q, slv);
        int maxRecreations = si.getValue(u2, slv);
        List<Integer> targetList = new ArrayList<>();
        List<ForceAtomInfo> faiList = new ArrayList<>();
        ForceAtomEnum fae = ForceAtomEnum.FLAME_DISCHARGE;
        List<Mob> bossMobs = field.getBossMobsInRect(rect).stream().filter(m -> !MobConstants.isFriendlyMob(m.getTemplateId())).collect(Collectors.toList());
        List<Mob> possibleTargetMobs = field.getMobsInRect(rect).stream().filter(m -> !MobConstants.isFriendlyMob(m.getTemplateId())).collect(Collectors.toList());
        for (int i = 0; i < atomsCreated; i++) {
            Mob mob;
            if (field.getBossMobsInRect(rect).size() > 0) {
                mob = Util.getRandomFromCollection(bossMobs);
            } else {
                mob = Util.getRandomFromCollection(possibleTargetMobs);
            }
            if (mob != null) {
                targetList.add(mob.getObjectId());
            } else {
                targetList.add(0);
            }
            int fImpact = new Random().nextInt(4) + 10;
            int sImpact = new Random().nextInt(2) + 4;
            int angle = new Random().nextInt(20) + ((chr.isLeft() ? 260 : 260) - 10);
            ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), fImpact, sImpact,
                    angle, 750, Util.getCurrentTime(), 0, 0,
                    new Position());
            faiList.add(fai);
        }
        ForceAtom fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                true, targetList, SAVAGE_FLAME_FOX_ATOM, faiList, new Rect(), 0, 0,
                new Position(), 0, new Position(), 0);
        fa.setMaxRecreationCount(maxRecreations);
        chr.createForceAtom(fa);
    }


    // Hit related methods ---------------------------------------------------------------------------------------------

    public void reviveByPhoenixRun() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        Skill skill = chr.getSkill(PHOENIX_RUN);
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();

        chr.heal((int) ((long) chr.getMaxHP() * si.getValue(y, slv) / 100), false, true);
        tsm.removeStatsBySkill(PHOENIX_RUN);
        tsm.sendResetStatPacket();
        chr.chatMessage("You have been revived by Phoenix Run.");

        Position position = chr.getPosition();
        chr.write(FieldPacket.teleport(new Position(position.getX() + (chr.isLeft() ? +350 : -350), position.getY()), chr));

        // Hit effect
        chr.write(UserPacket.effect(Effect.skillUse(PHOENIX_RUN_EFFECTS, chr.getLevel(), slv, 0)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillUse(PHOENIX_RUN_EFFECTS, chr.getLevel(), slv, 0)));

        // Backstep effect
        chr.write(UserPacket.effect(Effect.skillAffected(PHOENIX_RUN_EFFECTS, slv, 0)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillAffected(PHOENIX_RUN_EFFECTS, slv, 0)));

        o.nOption = 1;
        o.rOption = PHOENIX_RUN;
        o.tOption = si.getValue(x, slv); // duration
        tsm.putCharacterStatValue(NotDamaged, o);
        tsm.sendSetStatPacket();
    }

    /** Flame Barrier: each status condition a monster puts on is cleared and uses up one of the blocks. */
    @Override
    public void handleMobDebuffSkill(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option shell = tsm.getOptByCTSAndSkill(AntiMagicShell, FLAME_BARRIER);
        if (shell == null) {
            return;
        }
        if (shell.tStartLong + shell.xOption < System.currentTimeMillis()) {
            tsm.removeStatsBySkill(FLAME_BARRIER);
            return;
        }
        tsm.removeAllDebuffs();
        if (shell.nOption <= 1) {
            tsm.removeStatsBySkill(FLAME_BARRIER);
            tsm.sendResetStatPacket();
        } else {
            shell.nOption--;
            tsm.putCharacterStatValue(AntiMagicShell, shell, true);
            tsm.sendSetStatPacket();
        }
    }
}
