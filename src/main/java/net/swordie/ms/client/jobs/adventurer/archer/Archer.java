package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.Beginner;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Archer extends Beginner {

    public static final int DOUBLE_JUMP = 3001007;

    // V Skills
    public static final int FURY_OF_THE_WILD = 400001012;
    public static final int HEXA_FURY_OF_THE_WILD_BOW = 500001024;
    public static final int HEXA_FURY_OF_THE_WILD_XBOW = 500001026;
    public static final int HEXA_FURY_OF_THE_WILD_ANCIENT_BOW = 500001028;

    /** Phoenix, Frostprey, Shadow Raven and their HEXA forms: Fury of the Wild needs one out */
    public static boolean isFuryOfTheWild(int skillId) {
        return skillId == FURY_OF_THE_WILD || skillId == HEXA_FURY_OF_THE_WILD_BOW
                || skillId == HEXA_FURY_OF_THE_WILD_XBOW || skillId == HEXA_FURY_OF_THE_WILD_ANCIENT_BOW;
    }

    /**
     * The bird Fury of the Wild gives back when it ends, as GMS does: the HEXA one once learned (inferred, its Skill.wz
     * entry needs the bird), 0 when the job has none.
     */
    public static int furyBirdOf(Char chr) {
        int bird = 0;
        int hexaBird = 0;
        if (JobConstants.isBowMaster(chr.getJob())) {
            bird = BowMaster.PHOENIX;
            hexaBird = BowMaster.HEXA_PHOENIX;
        } else if (JobConstants.isMarksman(chr.getJob())) {
            bird = Marksman.FREEZER;
            hexaBird = Marksman.HEXA_FREEZER;
        } else if (JobConstants.isPathFinder(chr.getJob())) {
            bird = Pathfinder.RAVEN;
            hexaBird = Pathfinder.HEXA_RAVEN;
        }
        if (hexaBird != 0 && chr.hasSkill(hexaBird)) {
            return hexaBird;
        }
        return bird != 0 && chr.hasSkill(bird) ? bird : 0;
    }

    public static boolean isFuryBird(int skillId) {
        return skillId == BowMaster.PHOENIX || skillId == BowMaster.HEXA_PHOENIX
                || skillId == Marksman.FREEZER || skillId == Marksman.HEXA_FREEZER
                || skillId == Pathfinder.RAVEN || skillId == Pathfinder.HEXA_RAVEN;
    }

    /** How far around the bird a mob can be for the server to ask it to attack (the client only targets ~480 px). */
    private static final Rect BIRD_REACH = new Rect(-480, -350, 480, 350);
    private static final int MIN_BIRD_ATTACK_DELAY_MS = 500;

    /**
     * The birds use the manual assist type (7): the client plays their attack only when the server asks, then answers
     * with SUMMONED_ATTACK (GMS asks about one attack delay after the summon). Asked once per attack delay while the
     * bird is in the field and a monster is in reach (otherwise the client fires the animation at the ground).
     */
    private static void startBirdAttackRequests(Summon summon, int attackDelay) {
        EventManager.addEvent(() -> {
            Field field = summon.getField();
            if (field == null || !field.getSummons().contains(summon)) {
                return;
            }
            if (!field.getMobsInRect(summon.getPosition().getRectAround(BIRD_REACH)).isEmpty()) {
                field.broadcastPacket(Summoned.summonedAssistAttackRequest(summon, 0));
            }
            startBirdAttackRequests(summon, attackDelay);
        }, Math.max(MIN_BIRD_ATTACK_DELAY_MS, attackDelay));
    }

    public Archer(Char chr) {
        super(chr);
    }

    /** Fury of the Wild infuses the Phoenix, Frostprey or Shadow Raven that is out: without one it isn't cast. */
    @Override
    public boolean refusesSkillUse(int skillId) {
        return isFuryOfTheWild(skillId) && !hasFuryBirdOut();
    }

    private boolean hasFuryBirdOut() {
        Field field = chr.getField();
        return field != null && field.getSummons().stream()
                .anyMatch(s -> s.getChr() == chr && isFuryBird(s.getSkillID()));
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return id == JobConstants.JobEnum.BOWMAN.getJobId();
    }

    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        if (!JobConstants.isPhantom(c.getChr().getJob())) {
            super.handleAttack(c, attackInfo);
        }
    }

    @Override
    public int getFinalAttackSkill() {
        int fa = rollFinalAttack(getFinalAtkSkill(), 0);
        return fa != 0 ? fa : super.getFinalAttackSkill();
    }

    private Skill getFinalAtkSkill() {
        Skill skill = null;
        if (chr.hasSkill(BowMaster.FINAL_ATTACK_BOW)) {
            skill = chr.getSkill(BowMaster.FINAL_ATTACK_BOW);
        }
        if (chr.hasSkill(Marksman.FINAL_ATTACK_XBOW)) {
            skill = chr.getSkill(Marksman.FINAL_ATTACK_XBOW);
        }
        if (chr.hasSkill(BowMaster.ADVANCED_FINAL_ATTACK_BOW)) {
            skill = chr.getSkill(BowMaster.ADVANCED_FINAL_ATTACK_BOW);
        }
        return skill;
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        if (!JobConstants.isPhantom(chr.getJob())) {
            super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        }
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case FURY_OF_THE_WILD:
            case HEXA_FURY_OF_THE_WILD_BOW:
            case HEXA_FURY_OF_THE_WILD_XBOW:
            case HEXA_FURY_OF_THE_WILD_ANCIENT_BOW:
                Summon oldSummon = chr.getField().getSummons()
                        .stream()
                        .filter(l -> isFuryBird(l.getSkillID()) && l.getChr() == chr)
                        .findAny().orElse(null);
                if (oldSummon == null) {
                    return;
                }
                oldSummon.setReplaced(true);
                chr.getField().removeLife(oldSummon.getObjectId(), true);
                tsm.removeStatsBySkill(BowMaster.PHOENIX);
                tsm.removeStatsBySkill(Marksman.FREEZER);
                tsm.removeStatsBySkill(Pathfinder.RAVEN);
                tsm.removeStatsBySkill(BowMaster.HEXA_PHOENIX);
                tsm.removeStatsBySkill(Marksman.HEXA_FREEZER);
                tsm.removeStatsBySkill(Pathfinder.HEXA_RAVEN);
                // fall through
            case BowMaster.PHOENIX:
            case Marksman.FREEZER:
            case Pathfinder.RAVEN:
            case BowMaster.HEXA_PHOENIX:
            case Marksman.HEXA_FREEZER:
            case Pathfinder.HEXA_RAVEN:
                Summon summon = Summon.getSummonBy(chr, skillId, slv);
                boolean walks = isFuryBird(skillId) && skillId != Pathfinder.RAVEN && skillId != Pathfinder.HEXA_RAVEN;
                // v271 Phoenix / Freezer have "move" but no "fly" action; Raven and Fury of the Wild fly (GMS v272 sends 3)
                summon.setMoveAbility(walks ? MoveAbility.Walk : MoveAbility.Fly);
                summon.setAssistType(AssistType.AttackCounter);
                Field field = chr.getField();
                field.spawnSummonAndRemoveOld(summon);
                startBirdAttackRequests(summon, si.getValue(attackDelay, slv));
                break;
            case BowMaster.BLINK_SHOT:
            case Marksman.BLINK_SHOT:
                // the marker; using it again sends the teleport skill (id + 1), which the client moves for
                Summon marker = Summon.getSummonBy(chr, skillId, slv);
                marker.setFlyMob(false);
                marker.setMoveAbility(MoveAbility.Stop);
                chr.getField().spawnSummonAndRemoveOld(marker);
                break;
            case BowMaster.SHARP_EYES_BOW:
            case Marksman.SHARP_EYES_XBOW:
            case Pathfinder.SHARP_EYES_ABOW:
                // Short nOption is split in  2 bytes,  first one = CritDmg  second one = Crit%
                int cr = si.getValue(x, slv)
                        + chr.getSkillStatValue(x, BowMaster.SHARP_EYES_BOW_CRITICAL_CHANCE)
                        + chr.getSkillStatValue(x, Pathfinder.SHARP_EYES_ABOW_CRITICAL_CHANCE)
                        + chr.getSkillStatValue(x, Marksman.SHARP_EYES_XBOW_CRITICAL_CHANCE);
                int crDmg = si.getValue(y, slv);
                o1.xOption = cr;
                o1.yOption = crDmg;
                o1.nOption = (cr << 8) + crDmg;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv)
                        + chr.getSkillStatValue(time, BowMaster.SHARP_EYES_BOW_PERSIST)
                        + chr.getSkillStatValue(time, Marksman.SHARP_EYES_XBOW_PERSIST)
                        + chr.getSkillStatValue(time, Pathfinder.SHARP_EYES_ABOW_PERSIST);
                //mOption is for the hyper passive
                if (chr.hasSkill(BowMaster.SHARP_EYES_BOW_GUARDBREAK) || chr.hasSkill(Marksman.SHARP_EYES_XBOW_GUARDBREAK) || chr.hasSkill(Pathfinder.SHARP_EYES_ABOW_GUARDBREAK)) {
                    o1.mOption =
                            chr.getSkillStatValue(ignoreMobpdpR, BowMaster.SHARP_EYES_BOW_GUARDBREAK)
                            + chr.getSkillStatValue(ignoreMobpdpR, Marksman.SHARP_EYES_XBOW_GUARDBREAK)
                            + chr.getSkillStatValue(ignoreMobpdpR, Pathfinder.SHARP_EYES_ABOW_GUARDBREAK); // IED
                }
                tsm.putCharacterStatValue(SharpEyes, o1);
                break;
            case Marksman.EPIC_ADVENTURE_XBOW:
            case BowMaster.EPIC_ADVENTURE_BOW:
            case Pathfinder.EPIC_ADVENTURE_ABOW:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
        }
        tsm.sendSetStatPacket();
    }


    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        if (hitInfo.hpDamage == 0 && hitInfo.mpDamage == 0) {
            chr.write(UserLocal.dodgeSkillReady());
        }
        super.handleHit(c, inPacket, hitInfo);
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
    }

    @Override
    public void stopTimers() {
        super.stopTimers();
    }
}
