package net.swordie.ms.handlers.user;

import com.google.common.primitives.Ints;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.client.jobs.flora.Adele;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.*;
import net.swordie.ms.client.character.skills.atom.forceatom.GuideForceAtomInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.jupiterthunder.JupiterThunder;
import net.swordie.ms.client.character.skills.jupiterthunder.JupiterThunderUpdateInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.common.ContinuousRing;
import net.swordie.ms.client.jobs.common.LinkSkillHandler;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.jobs.adventurer.BeastTamer;
import net.swordie.ms.client.jobs.adventurer.Kinesis;
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import net.swordie.ms.client.jobs.adventurer.pirate.Buccaneer;
import net.swordie.ms.client.jobs.adventurer.pirate.Cannoneer;
import net.swordie.ms.client.jobs.adventurer.pirate.Corsair;
import net.swordie.ms.client.jobs.adventurer.pirate.Pirate;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import net.swordie.ms.client.jobs.adventurer.warrior.DarkKnight;
import net.swordie.ms.client.jobs.adventurer.warrior.Paladin;
import net.swordie.ms.client.jobs.anima.HoYoung;
import net.swordie.ms.client.jobs.anima.Lara;
import net.swordie.ms.client.jobs.cygnus.BlazeWizard;
import net.swordie.ms.client.jobs.cygnus.NightWalker;
import net.swordie.ms.client.jobs.flora.Ark;
import net.swordie.ms.client.jobs.flora.Illium;
import net.swordie.ms.client.jobs.jianghu.Lynn;
import net.swordie.ms.client.jobs.jianghu.MoXuan;
import net.swordie.ms.client.jobs.legend.Aran;
import net.swordie.ms.client.jobs.legend.Phantom;
import net.swordie.ms.client.jobs.legend.SkillStealManager;
import net.swordie.ms.client.jobs.nova.AngelicBuster;
import net.swordie.ms.client.jobs.nova.Kain;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import net.swordie.ms.client.jobs.nova.Kaiser;
import net.swordie.ms.client.jobs.resistance.*;
import net.swordie.ms.client.jobs.resistance.demon.DemonAvenger;
import net.swordie.ms.client.jobs.resistance.demon.DemonSlayer;
import net.swordie.ms.client.jobs.sengoku.Kanna;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.GuideForceAtomType;
import net.swordie.ms.enums.DebuffObjectType;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.PsychicLock;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.FieldAttackObj;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.loaders.StolenSkillData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import net.swordie.ms.client.jobs.sengoku.Hayato;
import net.swordie.ms.client.jobs.shine.SiaAstelle;

import static net.swordie.ms.client.character.skills.SkillStat.time;
import static net.swordie.ms.enums.StealMemoryType.REMOVE_STEAL_MEMORY;
import static net.swordie.ms.enums.StealMemoryType.STEAL_SKILL;
import static net.swordie.ms.life.mob.skill.MobSkillID.GiveMeHeal;

public class JobSkillHandler {

    private static final Logger log = LogManager.getLogger();
    /** Skill ids the client sends in place of a real one: Monkey Mortar readies one every w sec; v265's stacks. */
    private static final int MONKEY_MORTAR_READY = -1, STACK_SKILL_ID = -2;


    @Handler(op = InHeader.CREATE_KINESIS_PSYCHIC_AREA)
    public static void handleCreateKinesisPsychicArea(Char chr, InPacket inPacket) {
        PsychicArea pa = new PsychicArea();
        pa.action = inPacket.decodeInt();
        pa.actionSpeed = inPacket.decodeInt();
        pa.localPsychicAreaKey = inPacket.decodeInt() + 1;
        pa.psychicAreaKey = inPacket.decodeInt();
        pa.skillID = inPacket.decodeInt();
        pa.slv = inPacket.decodeShort();
        pa.duration = inPacket.decodeInt();
        pa.isLeft = inPacket.decodeByte() != 0;
        pa.skeletonFilePathIdx = inPacket.decodeShort();
        pa.skeletonAniIdx = inPacket.decodeShort();
        pa.skeletonLoop = inPacket.decodeShort();
        pa.start = inPacket.decodePositionInt();
        pa.success = true;
        if (!SkillConstants.isKinesisPsychicAreaSkill(pa.skillID) || !chr.hasSkill(pa.skillID)) {
            log.warn("Character {} asked for a psychic area of skill {}, which this request is not for", chr.getId(), pa.skillID);
            return;
        }
        chr.addPsychicArea(pa.localPsychicAreaKey, pa);
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), pa.skillID, chr.getSkillLevel(pa.skillID), inPacket, new SkillUseInfo());
        chr.getField().broadcastPacket(FieldPacket.createPsychicArea(chr.getId(), pa));

    }

    @Handler(op = InHeader.DO_ACTIVE_PSYCHIC_AREA)
    public static void handleDoActivePsychicArea(Char chr, InPacket inPacket) {
        int localKey = inPacket.decodeInt();
        short unk = inPacket.decodeShort(); // unk
        Position position = inPacket.decodePositionInt();
        PsychicArea pa = chr.getPsychicAreas().getOrDefault(localKey, null);
        if (pa == null) {
            return;
        }
        //pa.localPsychicAreaKey = localKey;
        pa.psychicAreaKey = localKey;
        chr.write(UserLocal.doActivePsychicArea(pa));
    }

    @Handler(op = InHeader.DEBUFF_PSYCHIC_AREA)
    public static void handleDebuffPsychicArea(Char chr, InPacket inPacket) {
        List<Mob> mobList = new ArrayList<>();

        int skillId = inPacket.decodeInt();
        int slv = inPacket.decodeShort();
        int localKey = inPacket.decodeInt();
        boolean isLeft = inPacket.decodeByte() != 0;
        Position position = inPacket.decodePositionInt();

        PsychicArea pa = chr.getPsychicAreas().getOrDefault(localKey, null);
        if (pa == null || !JobConstants.isKinesis(chr.getJob()) || chr.getSkillLevel(skillId) <= 0) {
            return;
        }

        short loopSize = inPacket.decodeShort();
        for (int i = 0; i < loopSize; i++) {
            int mobObjId = inPacket.decodeInt();

            Mob mob = (Mob) chr.getField().getLifeByObjectID(mobObjId);
            if (mob == null) {
                continue;
            }
            mobList.add(mob);
        }

        short unk = inPacket.decodeShort(); // not sure

    }

    @Handler(op = InHeader.RELEASE_PSYCHIC_AREA)
    public static void handleReleasePsychicArea(Char chr, InPacket inPacket) {
        int localPsychicAreaKey = inPacket.decodeInt();
        chr.getField().broadcastPacket(UserPool.releasePsychicArea(chr, localPsychicAreaKey));
        chr.removePsychicArea(localPsychicAreaKey);
    }

    @Handler(op = InHeader.PSYCHIC_TORNADO_TICK)
    public static void handlePsychicTornadoTick(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // area key
        // v265 Psychic Tornado only; v271 Kinesis has no tornado
    }

    @Handler(op = InHeader.CREATE_PSYCHIC_LOCK)
    public static void handleCreatePsychicLock(Char chr, InPacket inPacket) {
        Field f = chr.getField();
        PsychicLock pl = new PsychicLock();
        pl.skillID = inPacket.decodeInt();
        pl.slv = inPacket.decodeShort();
        pl.action = inPacket.decodeInt();
        pl.actionSpeed = inPacket.decodeInt();
        int i = 1;
        while (inPacket.decodeByte() != 0) {
            PsychicLockBall plb = new PsychicLockBall();
            plb.localKey = inPacket.decodeInt();
            plb.psychicLockKey = inPacket.decodeInt();
            plb.psychicLockKey = i++;
            int mobID = inPacket.decodeInt();
            Life life = f.getLifeByObjectID(mobID);
            plb.mob = life == null ? null : (Mob) life;
            plb.stuffID = inPacket.decodeShort();
            plb.unk = inPacket.decodeInt();
            plb.usableCount = inPacket.decodeShort();
            plb.posRelID = inPacket.decodeByte();
            plb.start = inPacket.decodePositionInt();
            plb.rel = inPacket.decodePositionInt();
            pl.psychicLockBalls.add(plb);
        }
        if (!chr.hasSkill(pl.skillID)) {
            return;
        }
        chr.setPsychicLock(pl);
        chr.getField().broadcastPacket(UserPacket.createPsychicLock(chr.getId(), pl));
    }

    @Handler(op = InHeader.RESET_PATH_PSYCHIC_LOCK)
    public static void handleResetPathPsychicLock(Char chr, InPacket inPacket) {
        int skillID = inPacket.decodeInt();
        if (!chr.hasSkill(skillID)) {
            return;
        }
        int slv = inPacket.decodeShort();
        int action = inPacket.decodeInt();
        int actionSpeed = inPacket.decodeInt();
        boolean left = inPacket.decodeByte() != 0;
        inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeInt();

        Map<Integer, Integer> skillMap = new HashMap<>();
        int loopSize = inPacket.decodeInt();
        for (int i = 0; i < loopSize; i++) {
            int skillID2 = inPacket.decodeInt();
            int slv2 = inPacket.decodeInt();
            skillMap.put(skillID2, slv2);
        }

        Map<Integer, Integer> lockMap = new HashMap<>();
        int loopSize2 = inPacket.decodeInt();
        for (int i = 0; i < loopSize2; i++) {
            int id = inPacket.decodeInt();
            int mobId = inPacket.decodeInt(); // either mobObjId or 0
            lockMap.put(id, mobId);
        }

        chr.getField().broadcastPacket(UserPool.recreatePathPsychicLock(chr, skillID, slv, action, actionSpeed, left, skillMap, lockMap), chr);
    }

    @Handler(op = InHeader.RELEASE_PSYCHIC_LOCK)
    public static void handleReleasePsychicLock(Char chr, InPacket inPacket) {
        int skillID = inPacket.decodeInt();
        int slv = inPacket.decodeInt();
        if (!chr.hasSkill(skillID)) {
            return;
        }
        int id = inPacket.decodeInt();
        int mobID = inPacket.decodeInt();
        int stuffId = inPacket.decodeInt();
        Position position = inPacket.decodePositionInt();

        if (mobID != 0) {
            List<Integer> l = new ArrayList<>();
            l.add(mobID);
            chr.getField().broadcastPacket(UserPool.releasePsychicLockMob(chr, l));
        } else {
            chr.getField().broadcastPacket(UserPool.releasePsychicLock(chr, id));
        }
        chr.setPsychicLock(null);
    }

    @Handler(op = InHeader.PSYCHIC_OVER_REQUEST)
    public static void handlePsychicOverRequest(Char chr, InPacket inPacket) {
        // No Packet Data; v271 Kinesis has no Psychic Points
    }

    @Handler(op = InHeader.DEC_PSYCHIC_POINT_REQUEST)
    public static void handleDecPsychicPointRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt(); // v271 Kinesis has no Psychic Points
    }


    @Handler(op = InHeader.REQUEST_ARROW_PLATTER_OBJ)
    public static void handleRequestArrowPlatterObj(Char chr, InPacket inPacket) {
        boolean flip = inPacket.decodeByte() != 0;
        Position position = inPacket.decodePositionInt(); // ignoring this, we just take the char's info we know
        // the client sends the same request for the base and HEXA version; use the best one the character knows
        boolean hexa = chr.getSkillLevel(BowMaster.HEXA_ARROW_BLASTER) > 0;
        int skillID = hexa ? BowMaster.HEXA_ARROW_BLASTER : BowMaster.ARROW_PLATTER;
        int templateId = hexa ? BowMaster.HEXA_ARROW_BLASTER_TURRET : BowMaster.ARROW_BLASTER_TURRET;
        Skill skill = chr.getSkill(skillID);
        if (skill != null && skill.getCurrentLevel() > 0) {
            Field field = chr.getField();
            Set<FieldAttackObj> currentFaos = field.getFieldAttackObjects();
            // remove the old arrow platter
            currentFaos.stream()
                    .filter(fao -> fao.getOwnerID() == chr.getId()
                            && (fao.getTemplateId() == BowMaster.ARROW_BLASTER_TURRET
                            || fao.getTemplateId() == BowMaster.HEXA_ARROW_BLASTER_TURRET))
                    .findAny().ifPresent(field::removeLife);
            SkillInfo si = SkillData.getSkillInfoOrLog(skillID, "arrow platter");
            if (si == null) {
                chr.dispose();
                return;
            }
            int slv = skill.getCurrentLevel();
            FieldAttackObj fao = new FieldAttackObj(templateId, chr.getId(), chr.getPosition().deepCopy(), flip);
            field.spawnLife(fao, chr);
            field.broadcastPacket(FieldAttackObjPool.objCreate(fao), chr);
            ScheduledFuture sf = EventManager.addEvent(() -> field.removeLife(fao.getObjectId(), true),
                    si.getValue(SkillStat.u, slv), TimeUnit.SECONDS);
            field.addLifeSchedule(fao, sf);
            field.broadcastPacket(FieldAttackObjPool.setAttack(fao.getObjectId(), 0));
            chr.setSkillCooldown(skillID, slv); // hardcode-ok
        }
        chr.dispose();
    }


    @Handler(op = InHeader.USER_FLAME_ORB_REQUEST)
    public static void handleUserFlameOrbRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // -1 in GMS
        int skillID = inPacket.decodeInt();
        int slv = inPacket.decodeByte();
        short dir = inPacket.decodeShort();
        if (!JobConstants.isBlazeWizard(chr.getJob()) || !chr.hasSkill(skillID)) {
            return;
        }

        ((BlazeWizard) chr.getJobHandler()).createOrbitalFlameForceAtom(skillID, dir);
    }

    @Handler(op = InHeader.ZERO_TAG)
    public static void handleZeroTag(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        inPacket.decodeInt();
        int leftFormTimeForce = inPacket.decodeInt();
        if (JobConstants.isZero(chr.getJob())) {
            ((Zero) chr.getJobHandler()).zeroTag(leftFormTimeForce);
        }
    }

    @Handler(op = InHeader.ZERO_LAST_ASSIST_STATE)
    public static void handleZeroLastAssistState(Char chr, InPacket inPacket) {
        if (JobConstants.isZero(chr.getJob())) {
            chr.getField().broadcastPacket(UserRemote.zeroLastAssistState(chr), chr);
        }
    }

    @Handler(op = InHeader.USER_ZERO_SKILL_COOLTIME_REQUEST)
    public static void handleZeroSkillCooltimeRequest(Char chr, InPacket inPacket) {
        int skillID = inPacket.decodeInt();
        SkillInfo si = SkillData.getSkillInfoById(skillID);
        int slv = chr.getSkillLevel(skillID);
        if (slv > 0 && si != null) {
            chr.addSkillCoolTime(skillID, si.getValue(SkillStat.cooltime, slv) * 1000);
        }
    }

    @Handler(op = InHeader.REQUEST_SET_BLESS_OF_DARKNESS)
    public static void handleRequestSetBlessOfDarkness(Client c, InPacket inPacket) {

    }

    @Handler(op = InHeader.RW_MULTI_CHARGE_CANCEL_REQUEST)
    public static void handleRWMultiChargeCancelRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        byte size = inPacket.decodeByte();

        List<Integer> chargeSkills = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            int skillid = inPacket.decodeInt();
            if (skillid > 0) {
                chargeSkills.add(skillid);
            }
        }

        field.broadcastPacket(UserRemote.rwMultiChargeCancelRequest(chr, chargeSkills), chr);
    }

    @Handler(op = InHeader.RELEASE_RW_GRAB)
    public static void handleReleaseRWGrab(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int mobObjId = inPacket.decodeInt();

        chr.getField().broadcastPacket(UserRemote.releaseRWGrab(chr, skillId, mobObjId), chr);
    }

    @Handler(op = InHeader.FOX_MAN_ACTION_SET_USE_REQUEST)
    public static void handleFoxManActionSetUseRequest(Char chr, InPacket inPacket) {
        if (!JobConstants.isKanna(chr.getJob()) || !chr.hasSkill(Kanna.HAKU_REBORN)) {
            return;
        }
        chr.write(FoxManPacket.foxManShowExclResult(chr));
    }

    @Handler(op = InHeader.USER_CREATE_HOLIDOM_REQUEST)
    public static void handleUserCreateHolidomRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();

        inPacket.decodeByte(); //unk
        var objectId = inPacket.decodeInt();
        int skillID = inPacket.decodeInt();
        Position position = inPacket.decodePositionInt();

        var life = field.getLifeByObjectID(objectId);
        if (!(life instanceof AffectedArea) && skillID == Job.DECENT_HOLY_FOUNTAIN) {
            return; // GMS: presses sent after the fountain is used up get no reply
        }
        if (!(life instanceof AffectedArea)) {
            chr.getOffenseManager().addOffense(String.format("Character %d tried to interact with AffectedArea (%d) whilst there isn't any on the field.", chr.getId(), skillID));
            return;
        }

        AffectedArea aa = (AffectedArea) life;

        switch (skillID) {
            case Bishop.HOLY_FOUNTAIN:
                chr.heal((int) (chr.getMaxHP() / ((double) 100 / 40)));
                break;

            case Job.DECENT_HOLY_FOUNTAIN:
                useDecentHolyFountain(chr, aa);
                break;

            case Cannoneer.POOLMAKER_AA:
                Cannoneer.openPoolmakerChest(chr, aa);
                break;

            case Lara.MANIFESTATION_WIND_SWING_ACTIVE_1:
                var tsm = chr.getTemporaryStatManager();
                SkillInfo swing = SkillData.getSkillInfoById(Lara.WIND_SWING_FLY_SKILLID);
                if (swing == null) {
                    break;
                }
                // Skill.wz 80003059 time is the swing's float in ms (4500 = the Wind Swing tooltip's 4.5 s)
                var o = new Option(1, Lara.WIND_SWING_FLY_SKILLID, swing.getValue(SkillStat.time, 1));
                o.setInMillis(true);
                tsm.putCharacterStatValue(CharacterTemporaryStat.NewFlying, o);
                tsm.sendSetStatPacket();
                break;
        }
    }

    /**
     * Only the fountain's owner and the owner's party members (String.wz 400001097: "Summon a Holy Fountain that
     * restores party members' HP. Even party members with the Undead status can use it.").
     */
    public static boolean mayUseDecentHolyFountain(Char chr, AffectedArea aa) {
        Char owner = aa.getOwner();
        if (owner == null || owner == chr || owner.getId() == chr.getId()) {
            return owner != null;
        }
        var party = owner.getParty();
        return party != null && party.getPartyMemberByID(chr.getId()) != null;
    }

    /** Decent Holy Fountain's heal in HP: x percent of the max HP, rounded down (as GMS). */
    public static int decentHolyFountainHeal(int maxHP, int percent) {
        return (int) ((long) maxHP * percent / 100);
    }

    /**
     * One press on the Decent Holy Fountain: heals x percent of max HP, and the y-th press turns the area into
     * Vestige of Divinity for the time left. GMS answers HP, then on the last press the area
     * removal and the Vestige, then the SkillAffected effect.
     */
    public static void useDecentHolyFountain(Char chr, AffectedArea aa) {
        if (!mayUseDecentHolyFountain(chr, aa)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(aa.getSkillID());
        if (si == null) {
            return;
        }
        AffectedArea.HealTake take = aa.takeHeal();
        if (take == AffectedArea.HealTake.NONE) {
            return;
        }
        int slv = aa.getSlv();
        chr.heal(decentHolyFountainHeal(chr.getMaxHP(), si.getValue(SkillStat.x, slv)));
        if (take == AffectedArea.HealTake.LAST) {
            Field field = aa.getField();
            int left = (int) Math.max(0, aa.getExpireAtMs() - System.currentTimeMillis());
            field.removeLife(aa.getObjectId(), false);
            AffectedArea vestige = AffectedArea.getPassiveAA(aa.getOwner(), SkillConstants.VESTIGE_OF_DIVINITY, slv, aa.getPosition());
            vestige.setRect(aa.getPosition().getRectAround(new Rect(0, 0, 0, 0)));
            vestige.setDuration(left);
            field.spawnAffectedArea(vestige, left);
        }
        chr.write(UserPacket.effect(Effect.skillAffected(aa.getSkillID(), slv, 0)));
    }

    @Handler(op = InHeader.REQUEST_DEC_COMBO)
    public static void handleRequestDecCombo(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (JobConstants.isAran(chr.getJob())) {
            Aran aranJobHandler = ((Aran) chr.getJobHandler());
            aranJobHandler.setComboAndBroadcast(aranJobHandler.getCombo() - 10);
        }
    }

    @Handler(op = InHeader.REQUEST_SET_HP_BASE_DAMAGE)
    public static void handleRequestSetHpBaseDamage(Char chr, InPacket inPacket) {
        if (chr.getJobHandler() instanceof DemonAvenger demonAvenger) {
            demonAvenger.sendHpUpdate();
        }
    }

    @Handler(op = InHeader.USER_REQUEST_FLYING_SWORD_START)
    public static void handleUserRequestFlyingSwordStart(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int targetCount = inPacket.decodeInt();

        int maxCount = chr.hasSkill(Kaiser.TEMPEST_BLADES_FIVE) ? 5 : 3;
        int[] targets = new int[maxCount];
        for (int i = 0; i < targetCount; i++) {
            targets[i] = inPacket.decodeInt();
        }

        if (JobConstants.isKaiser(chr.getJob())) {
            ((Kaiser) chr.getJobHandler()).createFlyingSwordForceAtom(skillId, Ints.asList(targets));
        }
    }


    @Handler(op = InHeader.USER_REQUEST_STEAL_SKILL_LIST)
    public static void handleUserRequestStealSkillList(Client c, InPacket inPacket) {
        // Sent when selecting a target whilst in 'Skill Swipe' mode.
        int targetChrID = inPacket.decodeInt();

        Char chr = c.getChr();
        Char targetChr = chr.getField().getCharByID(targetChrID);
        // the window shows whatever it's sent: only the skills the client lets a Phantom steal
        Set<Skill> targetSkillsList = SkillStealManager.stealableSkills(targetChr.getSkills());

        chr.write(UserLocal.resultStealSkillList(targetSkillsList, 4, targetChrID, targetChr.getJob()));
        chr.dispose();
    }

    @Handler(op = InHeader.USER_REQUEST_STEAL_SKILL_MEMORY)
    public static void handleUserRequestStealSkillMemory(Char chr, InPacket inPacket) {
        // Sent when selecting a skill to steal.
        int stolenSkillId = inPacket.decodeInt();
        int targetChrID = inPacket.decodeInt();
        boolean add = inPacket.decodeByte() == 0;   // 0 = add  |  1 = remove

        Char targetChr = chr.getField().getCharByID(targetChrID);

        Skill stolenSkill = SkillData.getSkillDeepCopyById(stolenSkillId);
        if (stolenSkill == null) {
            chr.dispose();
            return;
        }

        int stolenSkillMaxLv = stolenSkill.getMasterLevel();
        int stolenSkillCurLv = targetChr == null ? stolenSkillMaxLv : targetChr.getSkill(stolenSkillId).getCurrentLevel();

        if (add) {
            // Add Stolen Skill
            var stolenSkillInfo = StolenSkillData.getStolenSkillInfoBySkillId(stolenSkillId);


            // Null Check
            if (stolenSkillInfo == null) {
                chr.chatMessage(String.format("Unknown Stolen Skill (%d).", stolenSkillId));
                chr.dispose();
                return;
            }

            var tabPos = stolenSkillInfo.getTabPos();

            // Check if Player already has skill, if so compare skill levels
            var curStolenSkill = SkillStealManager.getStolenSkillBySkillId(chr, stolenSkillId);
            if (curStolenSkill != null) {
                if (curStolenSkill.getCurrentlv() >= stolenSkillCurLv) {
                    chr.chatMessage("You already have this stolen skill.");
                } else {
                    curStolenSkill.setCurrentlv(stolenSkillCurLv);
                    chr.write(UserLocal.changeStealMemoryResult(STEAL_SKILL, tabPos, curStolenSkill.getPosition(), curStolenSkill.getSkillId(), curStolenSkill.getCurrentlv(), stolenSkillMaxLv));
                }
                chr.dispose();
                return;
            }

            // Check if Player has enough space to steal the skill
            if (!SkillStealManager.hasEnoughSpace(chr, tabPos)) {
                chr.chatMessage("You do not have enough space.");
                chr.dispose();
                return;
            }

            // Extract First Empty Position, if -1. Means no Space
            var realPosition = SkillStealManager.getFirstEmptyPosition(chr, tabPos);
            if (realPosition == -1) {
                chr.chatMessage("You do not have enough space.");
                chr.dispose();
                return;
            }

            var adjusted = SkillStealManager.getAdjustedPositionByRealPosition(realPosition);
            if (adjusted == null) {
                chr.chatMessage("Could not continue with stealing skills due to an unknown error.");
                chr.dispose();
                return;
            }

            var adjustedTab = adjusted.getLeft();
            var adjustedPosition = adjusted.getRight();

            SkillStealManager.addStolenSkill(chr, stolenSkillId, stolenSkillCurLv, realPosition);
            chr.write(UserLocal.changeStealMemoryResult(STEAL_SKILL, adjustedTab, adjustedPosition, stolenSkillId, stolenSkillCurLv, stolenSkillMaxLv));
        } else {
            // Remove Stolen Skill

            var curStolenSkill = SkillStealManager.getStolenSkillBySkillId(chr, stolenSkillId);
            if (curStolenSkill == null) {
                chr.dispose();
                return;
            }

            SkillStealManager.removeStolenSkill(chr, curStolenSkill.getSkillId());
            var adjusted = SkillStealManager.getAdjustedPositionByRealPosition(curStolenSkill.getPosition());
            if (adjusted == null) {
                chr.dispose();
                return;
            }

            var adjustedTab = adjusted.getLeft();
            var adjustedPosition = adjusted.getRight();

            chr.write(UserLocal.changeStealMemoryResult(REMOVE_STEAL_MEMORY, adjustedTab, adjustedPosition, 0, 0, 0));
        }

        chr.dispose();
    }

    @Handler(op = InHeader.USER_REQUEST_SET_STEAL_SKILL_SLOT)
    public static void handleUserRequestSetStealSkillSlot(Char chr, InPacket inPacket) {
        int impeccableSkillId = inPacket.decodeInt();
        int stolenSkillId = inPacket.decodeInt();

        SkillStealManager.addChosenSkill(chr, stolenSkillId, impeccableSkillId);
        chr.write(UserLocal.resultSetStealSkill(true, impeccableSkillId, stolenSkillId));
        chr.dispose();
    }

    @Handler(op = InHeader.ENTER_OPEN_GATE_REQUEST)
    public static void handleEnterOpenGateRequest(Char chr, InPacket inPacket) {
        int chrId = inPacket.decodeInt();
        Position position = inPacket.decodePosition();
        byte gateId = inPacket.decodeByte();

        // Probably needs remote player position handling
        chr.dispose(); // Necessary as going through the portal will stuck you
    }

    @Handler(op = InHeader.USER_SET_DRESS_CHANGED_REQUEST)
    public static void handleUserSetDressChangedRequest(Char chr, InPacket inPacket) {
        // 0x1453db540: byte on, byte, byte. No reply: SET_DRESS_CHANGED makes the client send this again
        boolean on = inPacket.decodeByte() != 0;
        net.swordie.ms.client.character.BeautyModule.setDressedUp(chr, on);
    }

    @Handler(op = InHeader.BEAST_TAMER_REGROUP_REQUEST)
    public static void handleBeastTamerRegroupRequest(Char chr, InPacket inPacket) {
        // v265: two ints (shared builder 0x141484f00); which one is the skill isn't certain
        int a = inPacket.decodeInt();
        int b = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
        int skillId = a == BeastTamer.REGROUP ? a : b;

        if (skillId == BeastTamer.REGROUP) {
            BeastTamer.beastTamerRegroup(chr);
        } else {
            // log.error(String.format("Unhandled Beast Tamer Request %d", skillId));
            // chr.chatMessage(String.format("Unhandled Beast Tamer Request %d", skillId));
        }
    }

    @Handler(op = InHeader.DEMONIC_BLAST_KEYDOWN_COST)
    public static void handleDemonicBlastKeydownCost(Char chr, InPacket inPacket) {
        var skillId = inPacket.decodeInt();
        var stage = inPacket.decodeInt();

        if (skillId == DemonAvenger.DEMONIC_BLAST_HOLDDOWN && JobConstants.isDemonAvenger(chr.getJob())) {
            ((DemonAvenger) chr.getJobHandler()).demonicBlastKeydownCost();
        }
    }

    @Handler(op = InHeader.REVENANT_FURY_UPDATE)
    public static void handleRevanantFuryUpdate(Char chr, InPacket inPacket) {
        // v265: int type (4/5), int subtype (0/1/3/5/6), then nothing / an int / an int + list; nothing here is used
        var type = inPacket.decodeInt();
        var subtype = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : -1;

        if (JobConstants.isDemonAvenger(chr.getJob()) && chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.Revenant)) {
            ((DemonAvenger) chr.getJobHandler()).updateRevenant();
        }
    }

    @Handler(op = InHeader.USER_JAGUAR_CHANGE_REQUEST)
    public static void handleUserJaguarChangeRequest(Char chr, InPacket inPacket) {
        final int questID = QuestConstants.WILD_HUNTER_JAGUAR_STORAGE_ID;
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(questID);
        if (quest == null) {
            return;
        }
        int fromID = inPacket.decodeInt();
        int toID = inPacket.decodeInt();
        String value = quest.getProperty("" + (toID + 1));
        if (value != null) {
            WildHunterInfo whi = chr.getWildHunterInfo();
            whi.setIdx((byte) toID);
            whi.setRidingType((byte) toID);
            chr.write(WvsContext.wildHunterInfo(whi));
            // could make WildHunterInfo an entity for this
            Quest chosenQuest = qm.getQuestById(QuestConstants.WILD_HUNTER_JAGUAR_CHOSEN_ID);
            if (chosenQuest == null) {
                chosenQuest = QuestData.createQuestFromId(QuestConstants.WILD_HUNTER_JAGUAR_CHOSEN_ID);
                qm.addQuest(chosenQuest);
            }
            chosenQuest.setQrValue("" + toID);
        } else {
            chr.chatMessage("You do not have that jaguar.");
        }
    }

    /** A marked mob is gone (Wild Hunter's Predator's Pounce): as GMS, the mark is cleared and its buff ends. */
    @Handler(op = InHeader.ADVENTURER_MARK_TARGET_GONE)
    public static void handleAdventurerMarkTargetGone(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int count = inPacket.decodeInt();
        if (skillId == Lethe.ASSIZE) {
            List<Integer> mobObjectIds = new ArrayList<>();
            for (int i = 0; i < count && inPacket.getUnreadAmount() >= Integer.BYTES; i++) {
                mobObjectIds.add(inPacket.decodeInt());
            }
            if (chr.getJobHandler() instanceof Lethe lethe) {
                lethe.marksGone(mobObjectIds);
            }
            return;
        }
        inPacket.decodeInt(); // mob object id
        if (skillId == Job.EMPIRICAL_KNOWLEDGE) {
            chr.write(UserLocal.clearMobAdvMarks(skillId));
            return;
        }
        if (skillId != net.swordie.ms.client.jobs.resistance.WildHunter.PREDATORS_POUNCE
                && skillId != net.swordie.ms.client.jobs.resistance.demon.Lethe.PROSCRIBE) {
            return;
        }
        chr.write(UserLocal.clearMobAdvMarks(skillId));
        var tsm = chr.getTemporaryStatManager();
        if (tsm.hasStatBySkillId(skillId)) {
            tsm.removeStatsBySkill(skillId);
            tsm.sendResetStatPacket();
        }
    }

    @Handler(op = InHeader.XENON_CORE_OVERLOAD)
    public static void handleXenonCoreOverload(Char chr, InPacket inPacket) {
        ((Xenon) chr.getJobHandler()).coreOverloadManaConsumption();
    }

    @Handler(op = InHeader.LOADED_DICE_SELECTION_RESULT)
    public static void handleLoadedDiceSelectionResult(Char chr, InPacket inPacket) {
        int diceSelection = inPacket.decodeInt();
        if (chr.getQuestManager().getQuestById(GameConstants.LOADED_DICE_SELECTION) == null) {
            chr.getScriptManager().createQuestWithQRValue(GameConstants.LOADED_DICE_SELECTION, diceSelection + "");
        } else {
            chr.getScriptManager().setQRValue(GameConstants.LOADED_DICE_SELECTION, diceSelection + "");
        }
    }

    @Handler(ops = {InHeader.PEACEMAKER_EXPLOSION_CONTACT_COUNT, InHeader.PEACEMAKER_TRAVEL_CONTACT_COUNT})
    public static void handlePeacemakerContactCount(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int objId = inPacket.decodeInt();
        int unk1 = inPacket.decodeInt();
        Rect rect = inPacket.decodeIntRect();
        int contactCount = inPacket.decodeInt();
        int unk2 = inPacket.decodeInt();

        if (JobConstants.isBishop(chr.getJob())) {
            ((Bishop) chr.getJobHandler()).givePeacemakerBuffs(skillId, rect, contactCount);
        }
    }

    @Handler(op = InHeader.BULLET_BARRAGE_DURATION_EXTENSION_REQUEST)
    public static void handleBulletBarrageDurationExtensionRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();

        switch (skillId) {
            case Corsair.BULLET_BARRAGE:
                if (JobConstants.isCorsair(chr.getJob())) {
                    ((Corsair) chr.getJobHandler()).extendBulletBarrageDuration();
                }
                break;
        }
    }

    @Handler(op = InHeader.SEND_SUMMON_ATTACK_STATE_CHANGE)
    public static void handleSendSummonAttackStateChange(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        short job = chr.getJob();
        switch (skillId) {
            case DemonAvenger.DIMENSIONAL_SWORD_SUMMON:
                if (JobConstants.isDemonAvenger(job)) {
                    ((DemonAvenger) chr.getJobHandler()).changeDimensionalSword();
                }
                break;
        }
    }

    @Handler(op = InHeader.USER_SHADOW_MOMENTUM_REQUEST)
    public static void handleShadowMomentumRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        if (skillId == Job.TIDE_OF_BATTLE || skillId == Illium.ILLIUM_TIDE_OF_BATTLE) {
            tideOfBattleStackRequest(chr, skillId);
            return;
        }
        if (skillId != NightWalker.SHADOW_MOMENTUM || !chr.hasSkill(skillId)) {
            return;
        }
        // one more inertia stack (up to x) for the skill's time
        var tsm = chr.getTemporaryStatManager();
        var si = SkillData.getSkillInfoOrLog(skillId, "shadow momentum");
        if (si == null) {
            return;
        }
        int slv = chr.getSkillLevel(skillId);
        int maxStacks = si.getValue(SkillStat.x, slv);
        if (maxStacks <= 0) {
            return; // v271 data: a plain passive, no inertia stacks
        }
        int stacks = tsm.hasStat(CharacterTemporaryStat.ShadowMomentum) ? tsm.getOption(CharacterTemporaryStat.ShadowMomentum).nOption : 0;
        var o = new Option(Math.min(stacks + 1, maxStacks), skillId, si.getValue(time, slv));
        tsm.putCharacterStatValue(CharacterTemporaryStat.ShadowMomentum, o, true);
        tsm.sendSetStatPacket();
    }

    @Handler(op = InHeader.PATHFINDER_CURSE_PICK_REQUEST)
    public static void handlePathfinderCursePickRequest(Char chr, InPacket inPacket) {
        int curse = inPacket.decodeInt();
        var tsm = chr.getTemporaryStatManager();
        var o = tsm.getOptByCTSAndSkill(CharacterTemporaryStat.PathFinderForceCompulsion, Pathfinder.CURSE_ENCHANT_FORCE);
        if (o == null || curse < 1 || curse > 3) {
            return;
        }
        tsm.putCharacterStatValue(CharacterTemporaryStat.PathFinderForceCompulsion,
                new Option(curse, Pathfinder.CURSE_ENCHANT_FORCE, 0));
        tsm.sendSetStatPacket();
    }

    @Handler(op = InHeader.GREATER_DARK_SERVANT_SWAP_REQUEST)
    public static void handleGreaterDarkServantSwapRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        inPacket.decodeByte(); // set when the client's flag-0x28 state is on
        inPacket.decodeInt(); // x
        inPacket.decodeInt(); // y

        if (!chr.hasSkill(skillId)) {
            return;
        }

        switch (skillId) {
            case NightWalker.SHADOW_SLIDE:
            case NightWalker.HEXA_SHADOW_SLIDE:
                ((NightWalker) chr.getJobHandler()).swapWithServant();
                break;
        }
    }

    @Handler(op = InHeader.INHUMAN_SPEED_FORCE_ATOM_REQUEST)
    public static void handleInhumanSpeedForceAtomRequest(Char chr, InPacket inPacket) {
        int mobId = inPacket.decodeInt();
        int time = inPacket.decodeInt(); // tick

        if (JobConstants.isBowMaster(chr.getJob())) {
            ((BowMaster) chr.getJobHandler()).createInhumanSpeedForceAtom(mobId);
        }
    }

    @Handler(op = InHeader.CRYSTAL_BATTERY_CHARGE_REQUEST)
    public static void handleCrystalBatteryChargeRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        if (chr.getJobHandler() instanceof Illium illium) {
            illium.chargeCrystalByBattery(skillId);
        }
    }

    @Handler(op = InHeader.CRYSTAL_ATTUNEMENT_SELECT_REQUEST)
    public static void handleCrystalAttunementSelectRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        if (chr.getJobHandler() instanceof Illium illium) {
            illium.selectAttunement(skillId);
        }
    }

    @Handler(op = InHeader.UNITY_SELECT_REQUEST)
    public static void handleUnitySelectRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        if (chr.getJobHandler() instanceof Ren ren) {
            ren.selectUnity(skillId);
        }
    }

    @Handler(op = InHeader.CRYSTAL_SKILL_REQUEST)
    public static void handleCrystalSkillRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();

        if (JobConstants.isIllium(chr.getJob()) && ((Illium) chr.getJobHandler()).getCrystal() != null) {
            ((Illium) chr.getJobHandler()).handleCrystalSkillRequest(skillId);
        }
    }

    @Handler(op = InHeader.ILLIUM_RESONANCE_LINK)
    public static void handleIlliumResonanceLink(Char chr, InPacket inPacket) {
        Field field = chr.getField();

        int skillID = inPacket.decodeInt();
        if (skillID != Illium.RESONANCE) {
            return;
        }
        int unk = inPacket.decodeInt();
        int unk2 = inPacket.decodeInt();
        int mobLoop = inPacket.decodeInt();
        List<Mob> mobs = new ArrayList<>();
        for (int i = 0; i < mobLoop; i++) {
            int mobID = inPacket.decodeInt();
            Mob mob = (Mob) field.getLifeByObjectID(mobID);
            if (mob != null) {
                mobs.add(mob);
            }
        }
        int chrLoop = inPacket.decodeInt();
        List<Char> chrs = new ArrayList<>();
        for (int i = 0; i < chrLoop; i++) {
            // is in party check, is not null check
            int chrId = inPacket.decodeInt();
            Char pChr = field.getCharByID(chrId);
            if (pChr != null && (pChr == chr || chr.isInAPartyWith(pChr))) {
                chrs.add(pChr);
            }
        }
        if (JobConstants.isIllium(chr.getJob())) {
            ((Illium) chr.getJobHandler()).giveResonanceBenefits(mobs, chrs);
        }
    }

    @Handler(op = InHeader.SPOTLIGHT_STACK_REQUEST)
    public static void handleSpotlightStackRequest(Char chr, InPacket inPacket) {
        boolean giveBuff = inPacket.decodeByte() != 0; // remove if 0;
        int stackAmount = inPacket.decodeInt();

        if (JobConstants.isAngelicBuster(chr.getJob()) && chr.hasSkill(AngelicBuster.SUPER_STAR_SPOTLIGHT)) {
            ((AngelicBuster) chr.getJobHandler()).giveSpotlightBuff(giveBuff, stackAmount);
        } else if (chr.getJobHandler() instanceof net.swordie.ms.client.jobs.adventurer.PinkBean) {
            ((net.swordie.ms.client.jobs.adventurer.PinkBean) chr.getJobHandler()).giveSpotlightBuff(giveBuff, stackAmount);
        }
    }

    @Handler(op = InHeader.USER_CREATE_LUCK_OF_THE_DRAW)
    public static void handleUserCreateLuckOfTheDraw(Char chr, InPacket inPacket) {
        if (JobConstants.isPhantom(chr.getJob()) && chr.hasSkill(Phantom.LUCK_OF_THE_DRAW)) {
            ((Phantom) chr.getJobHandler()).createLuckOfTheDrawForceAtom();
        }
    }

    @Handler(op = InHeader.USER_KEY_DOWN_STEP_REQUEST)
    public static void handleUserKeyDownStepRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int keydownDurationMS = inPacket.decodeInt();

        if (keydownDurationMS <= 0) {
            return;
        }

        if (JobConstants.isPaladin(chr.getJob()) && skillId == Paladin.GRAND_GUARDIAN && chr.hasSkill(Paladin.GRAND_GUARDIAN)) {
            ((Paladin) chr.getJobHandler()).increaseGrandGuardianState();
        } else if (JobConstants.isBlaster(chr.getJob()) && skillId == Blaster.HYPER_MAGNUM_PUNCH && chr.hasSkill(Blaster.HYPER_MAGNUM_PUNCH)) {
            ((Blaster) chr.getJobHandler()).increaseHyperMagnumPunch(keydownDurationMS);
        }
    }

    @Handler(op = InHeader.USER_UPDATE_DEBUFF_OBJ)
    public static void handleUserDebuffObjUpdate(Char chr, InPacket inPacket){
        int id = inPacket.decodeInt();
        DebuffObjectType debuffObjectType = DebuffObjectType.getByVal(inPacket.decodeInt());
        switch (debuffObjectType){
            case SleepGas:
                MobSkillInfo mobskillInfo = SkillData.getMobSkillInfoByIdAndLevel(182, 1);
                TemporaryStatManager tsm = chr.getTemporaryStatManager();
                Option o = new Option(182);
                o.slv = 1;
                o.tOption = 5;
                o.nOption = 1;
                tsm.putCharacterStatValueFromMobSkill(GiveMeHeal.getAffectedCTS(), o);
                tsm.sendSetStatPacket();
                break;
        }
    }

    /**
     * Client 0x1459cb5a0: 4 phase. The client sends the stone's next phase (1 under 2.5 s petrified, 2 under 5 s, 3 up
     * to 7.5 s, then 4; 0x1459cb2a0) and 0 once the key mashing empties the escape gauge (0x1459cb3f0). GMS answers a
     * phase with the stat at that phase and the time left, and 0 with the stat's reset.
     */
    @Handler(op = InHeader.USER_UPDATE_LAPIDIFICATION)
    public static void handleUserLapidificationUpdate(Char chr, InPacket inPacket) {
        int phase = inPacket.decodeInt();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(CharacterTemporaryStat.Lapidification)) {
            return;
        }
        if (chr.isDead()) {
            tsm.removeStat(CharacterTemporaryStat.Lapidification, false);
            return;
        }
        if (phase == 0) {
            // gauge emptied: freed, no death
            tsm.removeStat(CharacterTemporaryStat.Lapidification, false);
            return;
        }
        Option cur = tsm.getOption(CharacterTemporaryStat.Lapidification);
        if (phase < 1 || phase > 4 || cur == null || cur.nOption == phase) {
            return;
        }
        // stone creeps up: the client asks for the next phase; keep the remaining time
        long left = cur.getRemainingTime();
        if (left <= 0) {
            return;
        }
        Option o = new Option(cur.rOption);
        o.rOption = cur.rOption;
        o.nOption = phase;
        o.slv = cur.slv;
        o.byMob = true;
        o.tOption = (int) left;
        o.setInMillis(true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.Lapidification, o, true);
        tsm.sendSetStatPacket();
    }

    @Handler(op = InHeader.USER_CHECK_TEMPORARY_STAT_DURATION_REQUEST)
    public static void handleUserCheckTemporaryStatDuration(Char chr, InPacket inPacket) {
        // a local stat ran out on the client; drop whatever has expired here too
        chr.getTemporaryStatManager().update();
    }

    @Handler(op = InHeader.EXPIRED_TEMP_STAT_NOTICE)
    public static void handleExpiredTempStatNotice(Char chr, InPacket inPacket) {
        // 160-byte mask of local stats whose time ran out on the client (bit = client stat index), then a context int
        if (inPacket.getUnreadAmount() < 160) {
            return;
        }
        BitSet reported = BitSet.valueOf(inPacket.decodeArr(160));
        if (!reported.isEmpty()) {
            chr.getTemporaryStatManager().onClientExpired(reported);
        }
    }

    @Handler(op = InHeader.KEY_DOWN_SKILL_COST)
    public static void handleKeyDownSkillCost(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();

        chr.getJobHandler().handleKeyDownSkillCost(skillId);
    }

    @Handler(ops = {InHeader.BEAST_FORM_WING_OFF, InHeader.SKILL_COMMAND_LOCK_ARK})
    public static void handleBeastFormWingOff(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int questId = QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2; // questId 1544
        Quest quest = chr.getQuestManager().getOrCreateQuestById(questId);
        var exVariable = "";
        switch (skillId) {
            case Mechanic.HOMING_BEACON:
            case Mechanic.ADV_HOMING_BEACON:
                // 35101002=
                exVariable = "35101002"; // hardcode-ok
                break;
            case WildHunter.FELINE_BERSERK:
                // wing=
                exVariable = "wing";
                break;
            case Ark.SPELL_BULLETS:
            case Ark.VENGEFUL_HATE:
                // <skillId>=
                exVariable = String.format("%d", skillId);
                break;

            default:
                exVariable = String.format("%d", skillId);
                break;
        }

        if (exVariable.length() > 0) {
            // flip only this key; the client reads each toggle as its own key (non-zero = on)
            if (!quest.hasProperty(exVariable)) {
                quest.setProperty(exVariable, 1);
            } else {
                quest.removeProperty(exVariable);
            }
        }

        if (quest != null) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
            chr.showSkillOnOffEffect();
        }
    }

    @Handler(op = InHeader.SKILL_COMMAND_LOCK_ARAN)
    public static void handleSkillCommandLockAran(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int questId = QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID;
        Quest quest = chr.getQuestManager().getQuestById(questId);
        int lockId = -1;
        String pre = "";

        if (JobConstants.isAran(chr.getJob())) {
            // the v265 client's lock index table (0x141070320); 1, 4, 6, 7 and 8 are no longer used
            switch (skillId) {
                case Aran.COMBAT_STEP -> lockId = 0;
                case Aran.FINAL_CHARGE_2 -> lockId = 2; // Final Charge
                case Aran.FINAL_TOSS_2 -> lockId = 3; // Final Toss
                case Aran.JUDGEMENT_DRAW -> lockId = 5;
                case Aran.FINISHER_HUNTER_PREY, Aran.HEXA_FINISHER_HUNTER_PREY -> lockId = 9;
                case Aran.MAHAS_CARNAGE -> lockId = 10;
                case Aran.PERMAFROST, Aran.HEXA_PERMAFROST -> lockId = 11;
                case Aran.ADRENALINE_SURGE -> lockId = 12;
                case Aran.GLACIAL_PRISON -> lockId = 13;
            }
        } else if (JobConstants.isSiaAstelle(chr.getJob())) {
            // gliding lock and the Stellagram fusion locks: a locked constellation is never auto-cast by the client
            pre = "sm";
            lockId = SiaAstelle.getCommandLockIndex(skillId);
        } else if (JobConstants.isZero(chr.getJob())) {
            pre = "z";
            lockId = Zero.getCommandLockIndex(skillId);
        } else if (JobConstants.isDemon(chr.getJob())) {
            pre = "ds";
            switch (skillId) {
                case DemonSlayer.DARK_WINDS:
                    lockId = 0;
                    break;
            }
        } else if (JobConstants.isAdventurerPirate(chr.getJob())) {
            switch (skillId) {
                // TODO: pre
                case Pirate.DASH:
                    lockId = 0;
                    break;
            }
        }
        if (lockId < 0) {
            org.apache.logging.log4j.LogManager.getLogger().debug("[SkillLock] no lock index for skill " + skillId
                    + " (job " + chr.getJob() + ")");
            chr.dispose();
            return;
        }
        if (quest == null) {
            chr.getScriptManager().createQuestWithQRValue(questId, String.format("%s%d=1", pre, lockId));
        } else {
            if (quest.getProperty(String.format("%s%d", pre, lockId)) == null) { // doesn't have the skill in qrValue yet
                quest.setProperty(String.format("%s%d", pre, lockId), "1");
            } else {
                quest.setProperty(String.format("%s%d", pre, lockId), quest.getIntProperty(String.format("%s%d", pre, lockId)) == 1 ? "0" : "1");
            }
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }

        chr.dispose();
    }

    /**
     * Right-click toggle (e.g. Double Jump's Action Customization: up/down + jump in the air), kept in quest-ex 1544
     * under the skill id. The client reads the player's own state from that record (272 0x145819050); other players
     * get SKILL_ON_OFF_EFFECT, which GMS leaves out for some toggles.
     */
    @Handler(op = InHeader.SKILL_ACTION_TOGGLE)
    public static void handleSkillActionToggle(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        if (!SkillConstants.isActionToggleSkill(skillId)) {
            log.debug("[SkillToggle] not a toggle skill: " + skillId + " (job " + chr.getJob() + ")");
            return;
        }
        int key = SkillConstants.getActionToggleBase(skillId);
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm.getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2);
        String prop = String.valueOf(key);
        boolean on = quest == null || !quest.hasProperty(prop);
        if (on) {
            quest = qm.putExKeys(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, Map.of(prop, 1));
        } else {
            quest.removeProperty(prop);
        }
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        if (!SkillConstants.isRecordOnlyActionToggle(key)) {
            chr.getField().broadcastPacket(UserPool.skillOnOffEffectOf(chr.getId(), key, on));
        }
        if (key == Hero.COMBO_ATTACK && chr.getJobHandler() instanceof Hero hero) {
            hero.refreshOrbEffect();
        }
        if (!on && chr.getJobHandler() instanceof NightWalker nw) {
            nw.toggleOff(key);
        }
    }

    /**
     * Modal Shift's popup pick (Xenon): the client shows and casts the mode it reads from the skill command record
     * (21770) under the id of the skill whose Skill.wz anotherModeInfo lists it (272 0x1459ac810).
     */
    @Handler(op = InHeader.SKILL_ANOTHER_MODE_REQUEST)
    public static void handleSkillAnotherModeRequest(Char chr, InPacket inPacket) {
        int modeSkillId = inPacket.decodeInt();
        int parent = SkillData.getAnotherModeParent(modeSkillId);
        if (parent == 0 || !chr.hasSkill(parent)) {
            log.debug("[ModalShift] no mode " + modeSkillId + " for char " + chr.getId() + " (parent " + parent + ")");
            return;
        }
        Quest quest = chr.getQuestManager().putExKeys(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID,
                Map.of(String.valueOf(parent), modeSkillId));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    /**
     * A pick from a skill's arrow-key popup (Skill.wz skillSelect, Shade's Blade Imp - Direct): GMS keeps it in the skill
     * command record (21770) as &lt;skill&gt;=&lt;pick&gt; and answers with that record alone.
     */
    @Handler(op = InHeader.SKILL_SELECT_REQUEST)
    public static void handleSkillSelectRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int pick = inPacket.decodeInt();
        if (!chr.hasSkill(skillId) || !SkillData.getSkillSelectOptions(skillId).contains(pick)) {
            log.debug("[SkillSelect] pick " + pick + " for skill " + skillId + " refused for char " + chr.getId());
            return;
        }
        Quest quest = chr.getQuestManager().putExKeys(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID,
                Map.of(String.valueOf(skillId), pick));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    @Handler(op = InHeader.USER_SKILL_KEYDOWN_CHARGE_REQUEST)
    public static void handleUserSkillKeydownChargeRequest(Char chr, InPacket inPacket) {
        boolean charging = inPacket.decodeByte() != 0;

        if (JobConstants.isXenon(chr.getJob()) && chr.hasSkill(Xenon.OMEGA_BLASTER)) {
            if (charging) {
                // Done by the TSM
            } else {
                ((Xenon) chr.getJobHandler()).useOmegaBlasterAttack();
            }
        }
    }

    @Handler(op = InHeader.USER_UPDATE_PARTY_BUFF_AREA)
    public static void handleUserUpdatePartyBuffArea(Char chr, InPacket inPacket) {
        if (JobConstants.isBishop(chr.getJob())) {
            ((Bishop) chr.getJobHandler()).giveBenedictionBuff();
        }
    }

    @Handler(op = InHeader.DIVINE_ECHO_EXPIRE_REQUEST)
    public static void handleDivineEchoExpireRequest(Char chr, InPacket inPacket) {
        Paladin.removeDivineEchoLinkedBuffs(chr);
    }

    @Handler(op = InHeader.DEMON_BLOOD_SPILL_REQUEST)
    public static void handleDemonBloodSpillRequest(Char chr, InPacket inPacket) {
        if (JobConstants.isDemonAvenger(chr.getJob())) {
            ((DemonAvenger) chr.getJobHandler()).giveDemonFrenzy();
        }
    }

    @Handler(op = InHeader.STACK_OVER_TIME_SKILL_INCREASE_REQUEST)
    public static void handleStackOverTimeSkillIncreaseRequest(Char chr, InPacket inPacket) {
        int skillID = inPacket.decodeInt();
        if (isOtherClassStackSkill(chr, skillID)) {
            return;
        }
        increaseStackOverTimeSkill(chr, skillID);
        // GMS answers every request after the stack it adds; the client restarts its timer. Aran's Combo Ability climbs on
        // the server's own timer and gets the tick result (Out 595) to every request
        if (skillID == Aran.COMBO_ABILITY) {
            int correction = chr.getJobHandler() instanceof Aran aran
                    ? aran.nextComboAbilityTick(System.currentTimeMillis()) : 0;
            chr.write(UserLocal.stackOverTimeSkillTickResult(skillID, correction));
        } else {
            chr.write(UserLocal.stackOverTimeSkillResult(skillID));
        }
    }

    /**
     * A class change keeps the old class's skills, and the 272 client keeps asking for their stacks: it sends the
     * request while the skill has a level and no request is open (0x145a24380), and the result closes it and restarts
     * the timer (0x1460ea880). Left unanswered, the request stays open and the client stops asking.
     */
    static boolean isOtherClassStackSkill(Char chr, int skillId) {
        return JobPathModule.isOtherClassSkill(chr.getJob(), skillId);
    }

    private static void increaseStackOverTimeSkill(Char chr, int skillID) {
        var jobId = chr.getJob();
        if (chr.getJobHandler() == null) {
            return;
        }
        if ((skillID == Lara.MOUNTAIN_SEEDS || skillID == Lara.DRAGON_VEIN_TRACES) && chr.getJobHandler() instanceof Lara lara) {
            lara.stackSkillManager(skillID); // Mountain Seeds / Dragon Vein Traces charges (starts the refill once)
            return;
        }
        if (chr.getJobHandler() instanceof net.swordie.ms.client.jobs.shine.SiaAstelle sia) {
            sia.addRabbitHoleCharge(skillID); // Antares: the client asks each time its 10 s recharge timer ends
            return;
        }
        if (chr.getJobHandler() instanceof Hayato hayato && hayato.addCharge(skillID)) {
            return;
        }
        if (skillID == Adele.ETHER && chr.getJobHandler() instanceof Adele adele) {
            adele.weaveEther();
            return;
        }
        switch (skillID) {
            case Job.WEAPON_AURA:
                Job.addWeaponAuraStack(chr);
                break;

            case Pathfinder.CARDINAL_TORRENT:
            case Pathfinder.CARDINAL_TORRENT_ADVANCED:
                if (JobConstants.isPathFinder(jobId)) {
                    ((Pathfinder) chr.getJobHandler()).incrementSwiftStrikeCharge(); // db?
                }
                break;

            case Cannoneer.HEXA_ROLLING_RAINBOW_2:
                if (chr.getJobHandler() instanceof Cannoneer cannoneer) {
                    cannoneer.increaseRollingRainbow();
                }
                break;

            case MONKEY_MORTAR_READY:
                if (chr.getJobHandler() instanceof Cannoneer cannoneer) {
                    cannoneer.increaseMonkeyMortar();
                }
                break;

            case Cannoneer.BIG_HUGE_GIGANTIC_ROCKET:
                if (JobConstants.isCannonShooter(jobId) && chr.getJobHandler() instanceof Cannoneer) {
                    ((Cannoneer) chr.getJobHandler()).increaseCannonOfMassDestruction();
                }
                break;

            case Buccaneer.SERPENT_VORTEX:
                if (JobConstants.isBuccaneer(jobId)) {
                    ((Buccaneer) chr.getJobHandler()).increaseSerpentVortex();
                }
                break;

            case Paladin.MIGHTY_MJOLNIR:
                if (JobConstants.isPaladin(jobId)) {
                    ((Paladin) chr.getJobHandler()).increaseMightyMjolnir();
                }
                break;

            case Bishop.DIVINE_PUNIHSMENT:
                if (JobConstants.isBishop(jobId)) {
                    ((Bishop) chr.getJobHandler()).increaseDivinePunishment();
                }
                break;

            case Hero.HEXA_BEAM_BLADE:
                if (chr.getJobHandler() instanceof Hero hero) {
                    hero.increaseBeamBlade();
                }
                break;

            case MoXuan.SECRET_ART_ARROW_FLIGHT:
            case Lynn.SWEEP:
            case STACK_SKILL_ID: {
                var handler = chr.getJobHandler();
                if (handler instanceof Hero hero && chr.hasSkill(Hero.HEXA_BEAM_BLADE)) {
                    hero.increaseBeamBlade();
                } else if (handler instanceof MoXuan moXuan) {
                    moXuan.increaseArrowFlight();
                } else if (handler instanceof Lynn lynn) {
                    lynn.increaseSweep();
                } else if (handler instanceof Cannoneer cannoneer && chr.hasSkill(Cannoneer.BIG_HUGE_GIGANTIC_ROCKET)) {
                    cannoneer.increaseCannonOfMassDestruction();
                } else if (handler instanceof Buccaneer buccaneer) {
                    buccaneer.increaseSerpentVortex();
                } else if (handler instanceof Paladin paladin && chr.hasSkill(Paladin.MIGHTY_MJOLNIR)) {
                    paladin.increaseMightyMjolnir();
                } else if (handler instanceof Bishop bishop && chr.hasSkill(Bishop.DIVINE_PUNIHSMENT)) {
                    bishop.increaseDivinePunishment();
                }
                break;
            }
        }
    }

    @Handler(op = InHeader.EXTRA_SYSTEM_ACK)
    public static void handleMoXuanStackRequest(Char chr, InPacket inPacket) {
        // the client's echo of an EXTRA_SYSTEM_RESULT type-49 gauge packet: nothing to do
    }

    @Handler(op = InHeader.AURA_SKILL_UPDATE_REQUEST)
    public static void handleBuffIncStackRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        int auraSize = inPacket.decodeInt();
        for (int i = 0; i < auraSize; i++) {
            inPacket.decodeInt();
            int skillId = inPacket.decodeInt();
            inPacket.decodeInt();
            int auraOwnerChrId = inPacket.decodeInt();
            inPacket.decodeInt();
            inPacket.decodeInt();


            if (JobConstants.isAran(chr.getJob()) && skillId == Aran.BLIZZARD_TEMPEST_MOB) {
                ((Aran) chr.getJobHandler()).applyDireWolfCurse();

            } else {
                SkillInfo si = SkillData.getSkillInfoById(skillId);
                if (si == null) {
                    continue; // an aura id from the client with no skill data
                }
                var isAuraOwner = chr.getId() == auraOwnerChrId;
                int slv = chr.getSkillLevel(skillId);
                if (isAuraOwner && (slv <= 0 || !tsm.hasStatBySkillId(skillId))) {
                    log.warn("Character {} reported an aura of skill {}, which it has no active aura of", chr.getId(), skillId);
                    continue;
                }
                if (isAuraOwner) {
                    if (chr.getParty() != null) {
                        Rect auraRect = chr.getRectAround(si.getFirstRect());
                        var partyChrs = chr.getParty().getPartyMembersInSameField(chr);
                        for (var partyChr : partyChrs) {
                            if (auraRect.hasPositionInside(partyChr.getPosition())) {
                                if (!partyChr.getTemporaryStatManager().hasStatBySkillId(skillId)) {
                                    chr.getJobHandler().handleSkill(chr, partyChr.getTemporaryStatManager(), skillId, slv, null, null);
                                }
                            } else if (partyChr.getTemporaryStatManager().hasStatBySkillId(skillId)) {
                                // Remove if chr has aura and is not in Rect
                                partyChr.getTemporaryStatManager().removeStatsBySkill(skillId);
                            }
                        }
                    }
                } else {
                    var auraOwner = field.getCharByID(auraOwnerChrId);
                    if (auraOwner == null) {
                        // Owner is in another field or offline -> Remove aura
                        tsm.removeStatsBySkill(skillId);
                        continue;
                    }

                    if (chr.getParty() == null || !chr.getParty().hasPartyMember(auraOwnerChrId)) {
                        // Owner is not in the party -> Remove aura
                        tsm.removeStatsBySkill(skillId);
                        continue;
                    }

                    if (!(auraOwner.getRectAround(si.getFirstRect()).hasPositionInside(chr.getPosition()))) {
                        // Chr is not within range of the Owner Aura
                        tsm.removeStatsBySkill(skillId);
                        continue;
                    }

                    if (!auraOwner.getTemporaryStatManager().hasStatBySkillId(skillId)) {
                        tsm.removeStatsBySkill(skillId);
                        continue;
                    }
                }

                if (JobConstants.isBattleMage(chr.getJob()) && isAuraOwner) {
                    ((BattleMage) chr.getJobHandler()).additionalAuraEffects(skillId);
                }
                if (JobConstants.isIceLightning(chr.getJob()) && isAuraOwner) {
                    ((IceLightning) chr.getJobHandler()).doIceAura();
                }
            }
        }
    }

    @Handler(op = InHeader.MOD_SPECTRA_ENERGY)
    public static void handleModSpectraEnergy(Char chr, InPacket inPacket) {
        int spectra = inPacket.decodeInt();
        if (JobConstants.isArk(chr.getJob())) {
            ((Ark) chr.getJobHandler()).modifySpectraEnergy();
        }
    }

    /** The Continuous Ring is ready and a skill was used: 4 that skill, 4 the ring's skill, 4 its level. */
    @Handler(op = InHeader.CONTINUOUS_RING_REQUEST)
    public static void handleContinuousRingRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt();
        int ringSkill = inPacket.decodeInt();
        ContinuousRing.onRequest(chr, ringSkill);
    }

    @Handler(op = InHeader.INCREASE_SKILL_STACK_REQUEST)
    public static void handleIncreaseSkillStackRequest(Char chr, InPacket inPacket) {
        int stack = inPacket.decodeInt();
        int skillID = inPacket.decodeInt();

        if (chr.hasSkill(skillID)) {
            switch (skillID) {
                case Job.SOLUS_ARK_LINK:
                case Ark.SOLUS:
                    LinkSkillHandler.solusStackRequest(chr, stack);
                    break;
            }
        }
    }

    private static void tideOfBattleStackRequest(Char chr, int skillId) {
        int slv = chr.getSkillLevel(skillId);
        SkillInfo si = slv <= 0 ? null : SkillData.getSkillInfoOrLog(skillId, "tide of battle");
        if (si == null) {
            return;
        }
        addTideOfBattleStack(chr.getTemporaryStatManager(), skillId, si.getValue(SkillStat.x, slv),
                si.getValue(SkillStat.y, slv), si.getValue(time, slv));
    }

    /** One more Tide of Battle stack, up to the most the skill allows; every request starts the time again. */
    public static void addTideOfBattleStack(TemporaryStatManager tsm, int skillId, int maxStacks, int damagePerStack,
                                            int seconds) {
        int held = tsm.hasStat(CharacterTemporaryStat.TideOfBattle)
                ? tsm.getOption(CharacterTemporaryStat.TideOfBattle).nOption : 0;
        int stacks = Math.min(held + 1, maxStacks);
        tsm.putCharacterStatValue(CharacterTemporaryStat.TideOfBattle, new Option(stacks, skillId, seconds), true);
        Option damage = new Option();
        damage.nOption = stacks * damagePerStack;
        damage.rOption = skillId;
        damage.tOption = seconds;
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamR, damage, true);
        tsm.sendSetStatPacket();
    }

    @Handler(op = InHeader.USER_LASER_INFO_FOR_REMOTE)
    public static void handleUserLaserInfoForRemote(Char chr, InPacket inPacket) {
        Field field = chr.getField();

        int direction = inPacket.decodeInt(); // direction
        int slv = inPacket.decodeInt(); // slv
        boolean flag = inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() != 0;

        field.broadcastPacket(UserRemote.laserInfoForRemote(chr, direction, slv, flag), chr);
    }

    @Handler(op = InHeader.GUIDE_FORCE_ATOM_FOR_REMOTE) // Used by Illium's Javelin Atoms
    public static void handleGuideForceAtomForRemote(Char chr, InPacket inPacket) {
        Field field = chr.getField();

        GuideForceAtomInfo gfai = GuideForceAtomRequest.decode(chr.getId(), inPacket);
        if (GuideForceAtomType.getByVal(gfai.type) == GuideForceAtomType.Mob) {
            return; // the request's type 4 carries one int; no GMS relay of it shows what the others read
        }
        field.broadcastPacket(FieldPacket.guideForceAtom(gfai), chr);
    }

    @Handler(op = InHeader.CLIENT_SYNC_COOLTIME_REQUEST)
    public static void handleClientSyncCooltimeRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        int loopSize = inPacket.decodeInt();

        Map<Integer, Integer> cooltimeMap = new HashMap<>();
        for (int i = 0; i < loopSize; i++) {
            int skillID = inPacket.decodeInt();
            int unk = inPacket.decodeInt(); // Remaining time  Client side

            if (unk <= 0 || chr.getRemainingCoolTime(skillID) <= 0) {
                cooltimeMap.put(skillID, 0);
            }
        }

        if (cooltimeMap.size() > 0) {
            chr.write(UserLocal.skillCooltimeSetM(cooltimeMap));
        }
    }

    @Handler(op = InHeader.BULLET_BLAST_RELOAD_REQUEST)
    public static void handleBulletBlastReloadRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        byte unk = inPacket.decodeByte();

        if (skillId == Blaster.BULLET_BLAST && JobConstants.isBlaster(chr.getJob()) && chr.hasSkill(Blaster.BULLET_BLAST)) {
            ((Blaster) chr.getJobHandler()).bulletBlastReloadRequest(skillId);
        }
    }

    @Handler(op = InHeader.V_BLESSING_UPDATE_REQUEST)
    public static void handleVBlessingUpdateRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        int skillId2 = inPacket.decodeInt();

        switch (skillId) {
            case DarkKnight.DARKNESS_AURA:
                if (JobConstants.isDarkKnight(chr.getJob())) {
                    ((DarkKnight) chr.getJobHandler()).increaseDarknessAuraProtectiveShield();
                }
                break;

            case BattleMage.ABYSSAL_LIGHTNING_PORTAL:
                if (JobConstants.isBattleMage(chr.getJob())) {
                    var size = inPacket.decodeInt();
                    for (int i = 0; i < size; i++) {
                        var pos = inPacket.decodePositionInt();
                        ((BattleMage) chr.getJobHandler()).createAbyssalPortal(pos);
                    }
                }
                break;

            case Illium.CRYSTAL_GATE_PORTAL:// Illium
                var pos = inPacket.decodePositionInt(); // chr Pos
                if (JobConstants.isIllium(chr.getJob())) {
                    ((Illium) chr.getJobHandler()).giveCrystalGateBuff(pos);
                }
                break;

            case HoYoung.MASTER_ELIXIR:
                if (JobConstants.isHoYoung(chr.getJob())) {
                    ((HoYoung) chr.getJobHandler()).giveMasterElixirBenefit();
                }
                break;

            case Xenon.CORE_OVERLOAD_ATTACK:
                if (JobConstants.isXenon(chr.getJob())) {
                    ((Xenon) chr.getJobHandler()).doOverloadModeAttack();
                }
                break;

            default:
                chr.getJobHandler().updateBlessingVSkill(skillId);
                break;
        }
    }

    @Handler(op = InHeader.USER_DRAGON_LINK_REQUEST)
    public static void handleUserDragonLinkRequest(Char chr, InPacket inPacket) {
        // No Packet Info
        if (JobConstants.isKaiser(chr.getJob())) {
            ((Kaiser) chr.getJobHandler()).activateDragonLink();
        }
    }

    @Handler(op = InHeader.XENON_CORE_INC_REQUEST)
    public static void handleXenonCoreIncRequest(Char chr, InPacket inPacket) {
        // No Packet Info
        if (JobConstants.isXenon(chr.getJob())) {
            ((Xenon) chr.getJobHandler()).incrementSupply();
        }
    }

    @Handler(op = InHeader.TRY_REGISTER_TELEPORT)
    public static void handleTryRegisterTeleport(Char chr, InPacket inPacket) {
        var skillId = inPacket.decodeInt();

        if (JobConstants.isPhantom(chr.getJob()) && skillId == Phantom.SHROUD_WALK) {

        }
    }

    @Handler(op = InHeader.JUPITER_THUNDER_CREATE_REQUEST)
    public static void handleJupiterThunderCreateRequest(Char chr, InPacket inPacket) {
        var request = JupiterThunderCreateRequest.decode(inPacket);
        if (!request.isAccepted()) {
            return;
        }
        var skillId = request.skillId;

        var slv = chr.getSkillLevel(skillId);
        if (slv <= 0 || chr.hasSkillOnCooldown(skillId)) {
            return;
        }
        var jupiterThunder = JupiterThunder.getByInfo(chr, skillId, slv, request.firstEntry, request.unk1, request.unk2, JupiterThunderCreateRequest.ENTRIES);

        chr.createJupiterThunder(jupiterThunder);
        chr.setSkillCooldown(skillId, slv); // hardcode-ok
    }

    @Handler(op = InHeader.JUPITER_THUNDER_REMOVE_REQUEST)
    public static void handleJupiterThunderRemoveRequest(Char chr, InPacket inPacket) {
        var request = JupiterThunderRemoveRequest.decode(inPacket);
        var jt = chr.getJupiterThunderById(request.objectId);
        if (jt == null || !jt.getOwner().equals(chr)) {
            return;
        }
        chr.removeJupiterThunder(request.objectId);
        chr.write(UserPacket.jupiterThunderRemoved(jt));
    }

    @Handler(op = InHeader.JUPITER_THUNDER_UPDATE_REQUEST)
    public static void handleJupiterThunderUpdateRequest(Char chr, InPacket inPacket) {
        var request = JupiterThunderUpdateRequest.decode(inPacket);
        var jt = chr.getJupiterThunderById(request.objectId);
        if (jt == null || !jt.getOwner().equals(chr)) {
            return;
        }
        var jtui = new JupiterThunderUpdateInfo();
        jtui.objectId = request.objectId;
        jtui.unk2 = request.state;
        jtui.curTime = request.curTime;
        jtui.w = request.w;
        jtui.y = request.y;
        jtui.z = request.z;
        chr.write(UserPacket.jupiterThunderUpdateResult(jt, jtui));
    }

    @Handler(op = InHeader.USER_SKILL_INFO)
    public static void handleUserSkillInfoRequest(Char chr, InPacket inPacket) {
        // UserSkill Decoding
        var sui = new SkillUseInfo();
        new UserSkillUseInfo(sui).decode(inPacket);

        chr.getJobHandler().handleUserSkillInfo(sui);
    }

    @Handler(op = InHeader.KAIN_DEATHBLESSING_REQUEST)
    public static void handleKainDeathBlessingRequest(Char chr, InPacket inPacket) {
        List<Integer> mobList = new ArrayList<>();
        var size = inPacket.decodeInt();

        for (int i = 0; i < size; i++) {
            mobList.add(inPacket.decodeInt());
        }

        if (JobConstants.isKain(chr.getJob())) {
            ((Kain) chr.getJobHandler()).applyDeathBlessing(mobList);
        }
    }

    @Handler(op = InHeader.KAIN_STACK_OVER_TIME_SKILL_INCREASE_REQUEST)
    public static void handleKainStackOverTimeSkillIncreaseRequest(Char chr, InPacket inPacket) {
        var skillId = inPacket.decodeInt();
        inPacket.decodeByte(); // 0

        if (!JobConstants.isKain(chr.getJob())) {
            return;
        }

        ((Kain) chr.getJobHandler()).increaseStackOverTimeSkill(skillId);
    }

    @Handler(op = InHeader.LARA_DRAGON_VEIN_READING_REQUEST)
    public static void handleLaraDragonVeinReadingRequest(Char chr, InPacket inPacket) {
        byte unk0 = inPacket.decodeByte();
        int veinIncrement = inPacket.decodeInt();
        byte veinType = inPacket.decodeByte();
        Position pos = inPacket.decodePositionInt();
        int unk = inPacket.decodeInt();

        if (JobConstants.isLara(chr.getJob())) {
            ((Lara) chr.getJobHandler()).createDragonVein(veinIncrement, veinType, pos, unk);
        }
    }

    @Handler(op = InHeader.LARA_STACK_OVER_TIME_SKILL_INCREASE_REQUEST)
    public static void handleLaraStackOverTimeSkillIncreaseRequest(Char chr, InPacket inPacket) {
        var skillId = inPacket.decodeInt();
        var curTime = inPacket.decodeInt();
        if (isOtherClassStackSkill(chr, skillId)) {
            return;
        }
        chr.write(UserLocal.stackOverTimeSkillResult(skillId));

        if (skillId == Job.WEAPON_AURA) {
            Job.initWeaponAuraStack(chr);
        } else if (JobConstants.isLara(chr.getJob())) {
            ((Lara) chr.getJobHandler()).stackSkillManager(skillId);
        }
    }

    @Handler(op = InHeader.USER_GUARD_AREA_REQUEST)
    public static void handleUserGuardAreaRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt();
        inPacket.decodeIntRect();
        chr.getJobHandler().handleGuardAreaRequest();
    }

    private static final int TRAP_SEED_POSITION_BYTES = 8;
    private static final int TRAP_SEED_INDEX_BYTES = 4;

    @Handler(op = InHeader.TRAP_SEED_PLACE_REQUEST)
    public static void handleTrapSeedPlace(Char chr, InPacket inPacket) {
        int areaObjectId = inPacket.decodeInt();
        int tick = inPacket.decodeInt();
        int delayMs = inPacket.decodeInt();
        int count = Math.min(inPacket.decodeInt(), inPacket.getUnreadAmount() / TRAP_SEED_POSITION_BYTES);
        List<Position> seeds = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            seeds.add(new Position(inPacket.decodeInt(), inPacket.decodeInt()));
        }
        if (WildHunter.ownsTrapSeedArea(chr, areaObjectId)) {
            chr.getField().broadcastPacket(UserLocal.trapSeedPlaced(areaObjectId, tick, delayMs, seeds));
        }
    }

    @Handler(op = InHeader.TRAP_SEED_TRIGGER_REQUEST)
    public static void handleTrapSeedTrigger(Char chr, InPacket inPacket) {
        int areaObjectId = inPacket.decodeInt();
        int tick = inPacket.decodeInt();
        boolean flag = inPacket.decodeByte() != 0;
        int count = Math.min(inPacket.decodeInt(), inPacket.getUnreadAmount() / TRAP_SEED_INDEX_BYTES);
        List<Integer> indexes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            indexes.add(inPacket.decodeInt());
        }
        if (WildHunter.ownsTrapSeedArea(chr, areaObjectId)) {
            chr.getField().broadcastPacket(UserLocal.trapSeedTriggered(areaObjectId, tick, flag, indexes));
        }
    }
}
