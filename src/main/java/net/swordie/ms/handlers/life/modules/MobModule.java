package net.swordie.ms.handlers.life.modules;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.MobSkillAttackInfo;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.ProgressMessageColourType;
import net.swordie.ms.enums.ProgressMessageFontType;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobRequestResult;
import net.swordie.ms.life.mob.MobSkillMove;
import net.swordie.ms.life.mob.skill.*;
import net.swordie.ms.life.movement.MovementInfo;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.life.mob.MobSpeech;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class MobModule {
    private static final Logger log = LogManager.getLogger(MobModule.class);
    private static final String SKILL_ACTION = "skill", ATTACK_ACTION = "attack";
    // 272 0x142347a50: an attack order's action is this + the attack index (GMS Qiongqi: 13, 14, 15 for attacks 0-2)
    private static final int ATTACK_ORDER_ACTION = 13;
    // 272 0x142349f20 plays this + the skill's action: GMS sends 52 for Qiongqi's 274 level 2 (action 2, which has a
    // skillAfter2 animation); the base 50 is inferred from that one case
    private static final int SKILL_AFTER_ACTION = 50;
    // how early a MOB_REQUEST attack may arrive before the last one ends (inferred: GMS's client asked 55 ms after the
    // end at the soonest, by its own clock; this absorbs network jitter between two requests)
    private static final long ATTACK_REQUEST_SLACK_MS = 200;

    public static void processMobMove(Char chr, Field field, MobSkillAttackInfo msai, Mob mob, Char controller, short moveId, MovementInfo movementInfo) {
        int skillId = msai.skillID;
        int slv = msai.slv;
        int afterAttack = -1;
        int afterAttackCount = 0;

        boolean didSkill = false;
        var preparedSkill = mob.getPreparedSkill();
        if (isDoingSkill(msai, mob, slv)) {
            // Apply effect from the prepared skill.
            MobSkill mobSkill = mob.findPrepareSkill(msai);

            // skill prepared from attack
            if (mobSkill == null) {
                mobSkill = mob.getPreparedSkillFromAttack();
                if (mobSkill != null) {
                    mob.setPreparedSkillFromAttack(null);
                    // the attack's skill is done now: don't ask the client for it a second time as a skill of its own
                    if (mob.getForcedSkill() == mobSkill) {
                        mob.setForcedSkill(null);
                    }
                    skillId = mobSkill.getSkillID();
                    slv = mobSkill.getLevel();
                }
            }

            if (mobSkill == null) {
                chr.chatMessage(ChatType.Mob, String.format("Could not find prepared mob skill with id %d, slv %d for mob %d.",
                        skillId, slv, mob.getTemplateId()));
            } else {
                didSkill = true;
                doSkill(chr, field, mob, skillId, slv, mobSkill);
                MobSpeech.onAction(mob, SKILL_ACTION + mobSkill.getAction());
                afterAttack = mobSkill.getAfterAttack();
                afterAttackCount = mobSkill.getAfterAttackCount();

                if (afterAttackCount > 0) {
                    logToChars(field, mob, String.format("Prepared afterAttack action %s", mobSkill.getAfterAttack()));
                }
            }
            skillId = 0;
            slv = 0;
        } else if (canPrepareMobSkill(mob, slv)) {
            // prepare next skill
            var mobSkill = mob.getForcedSkill();
            if (mobSkill != null) {
                mob.setForcedSkill(null);
                if (mob.isBlockedSkill(mobSkill)) {
                    mobSkill = null;
                }
            }

            // no forced skill, grab random skill
            if (mobSkill == null) {
                mobSkill = mob.getRandomAvailableSkill();
            }
            if (mobSkill != null) {
                skillId = mobSkill.getSkillID();
                slv = mobSkill.getLevel();
                mob.setPreparedSkill(mobSkill);

                logToChars(field, mob, String.format("Prepared skill %s (%s), slv %s",
                        skillId, MobSkillID.getMobSkillIDByVal(skillId), slv));
            }
        } else if (preparedSkill != null) {
            skillId = preparedSkill.getSkillID();
            slv = preparedSkill.getLevel();
        }

        mob.setInAttack(false);
        if (didSkill || msai.skillID > 0) {
            mob.markActed();
        }

        if (!didSkill) {
            // didn't do a skill, so ensure that the attack gets properly formed
            int attackIdx = (msai.action + msai.actionAndDirMask - 27) / 2;
            var mobAttack = mob.getAttackById(attackIdx);
            if (mobAttack != null) {
                mob.markActed();
                logToChars(field, mob, String.format("Did attack %s", mobAttack.getSkillIdx()));
                MobSpeech.onAction(mob, ATTACK_ACTION + (attackIdx + 1));

                var mobAttackSkill = prepareNextAttack(mob, attackIdx);
                if (mobAttackSkill != null) {
                    afterAttack = mobAttackSkill.getAfterAttack();
                    afterAttackCount = mobAttackSkill.getAfterAttackCount();

                    if (afterAttackCount > 0) {
                        logToChars(field, mob, String.format("Prepared attack %s", mobAttack.getSkillIdx()));
                    }
                }
                // apply the attack's own cooltime (Mob.wz attack/N/cooltime) and the pause after it (afterDelay), or its
                // follow-up chain can fire every time
                if (mobAttack.getCoolTime() > 0 && mob.hasAttackOffCooldown(attackIdx)) {
                    mob.putAttackOnCooldown(attackIdx, mobAttack.getCoolTime());
                }
                // a boss waits at least BOSS_MIN_ATTACK_GAP_MS between attacks it starts (follow-up chains are sent apart and
                // aren't held)
                int pause = Math.max(mobAttack.getAfterDelay(), mob.isBoss() ? BOSS_MIN_ATTACK_GAP_MS : 0);
                if (pause > 0) {
                    mob.putAttackOnCooldown(AFTER_DELAY_KEY, pause);
                }

                if (mobAttack.getRange() != null) {
                    handleRange(mob, mobAttack);
                }

                var cswd = mobAttack.getCallSkillWithData();
                if (cswd != null) {
                    var cswdPreparedSkill = mob.getSkillByMobSkillInfo(cswd.getSkill(), cswd.getLevel());
                    if (cswdPreparedSkill != null) {
                        cswdPreparedSkill.setDelay(cswd.getDelay());

                        mob.setPreparedSkillFromAttack(cswdPreparedSkill);
                        mob.setForcedSkill(cswdPreparedSkill);
                        logToChars(field, mob, String.format("Prepared attack -> skill %s (%s), slv %s",
                                cswd.getSkill(), MobSkillID.getMobSkillIDByVal(cswd.getSkill()), cswd.getLevel()));

                    }
                }
                var callSkills = mobAttack.getCallSkills();
                if (callSkills != null) {
                    for (CallSkillWithData callSkill : callSkills) {
                        //Some additional skills aren't owned by mob, so we need to make our own skill (Queen/Vellum)
                        MobSkill ms = new MobSkill();
                        ms.setSkillID(callSkill.getSkill());
                        ms.setLevel(callSkill.getLevel());
                        if (callSkill.getDelay() == 0) {
                            ms.applyEffect(mob, true);
                        } else {
                            EventManager.addEvent(() -> ms.applyEffect(mob, true), callSkill.getDelay());
                        }
                    }
                }
            } else if (msai.action < 0) {
                MobSpeech.onAction(mob, MobSpeech.MOVE);
            }
        }

        if (mob.getAttackCooldown() > 0) {
            mob.setAttackCooldown(mob.getAttackCooldown() - 1);
        }

        boolean nextAttackPossible = !mob.isBlockEverything()
                && !mob.isBlockAttack()
                && mob.getAttackCooldown() == 0
                && mob.hasAttackOffCooldown(AFTER_DELAY_KEY) // the pause after the last attack
                && Util.succeedProp(GameConstants.MOB_ATTACK_CHANCE);

        mob.setInAttack(afterAttackCount > 0);

        chr.write(MobPool.ctrlAck(mob, nextAttackPossible, moveId, skillId, (short) slv, -1));

        if (afterAttackCount > 0) {
            chr.write(MobPool.setAfterAttack(mob.getObjectId(), (short) afterAttack, msai.action, afterAttackCount, mob.isLeft()));
        }
        field.checkMobInAffectedAreas(mob);
        field.checkCharsInMobZone(mob);

        field.broadcastPacket(MobPool.move(mob, msai, movementInfo), controller);



        Events.onMobMove(mob);


    }

    /** Attack-cooldown key of the pause after a mob's last attack (attack ids are 0-20 or so). */
    private static final int AFTER_DELAY_KEY = 999;
    private static final int BOSS_MIN_ATTACK_GAP_MS = 2500;

    private static boolean canPrepareMobSkill(Mob mob, int slv) {
        return slv == 0 && mob.hasSkillDelayExpired() && !mob.isInAttack() && mob.getPreparedSkill() == null;
    }

    private static MobSkill prepareNextAttack(Mob mob, int attackIdx) {
        if (mob.hasAttackOffCooldown(attackIdx)) {
            MobSkill ms = mob.getAttackById(attackIdx);
            if (ms != null && ms.getAfterAttack() >= 0) {
                mob.setInAttack(true);
                return ms;
            } else {
                if (attackIdx > 0) {
                    int min = GameConstants.MOB_ATTACK_COOLDOWN_MIN;
                    int max = GameConstants.MOB_ATTACK_COOLDOWN_MAX;
                    if (mob.isBoss()) {
                        max = max / 2 + 1;
                    }
                    mob.setAttackCooldown(Util.getRandom(min, max));
                }
            }
        }
        return null;
    }

    private static boolean isDoingSkill(MobSkillAttackInfo msai, Mob mob, int slv) {
        return (msai.skillID >= MobSkillID.PowerUp.getVal() && msai.skillID <= MobSkillID.No.getVal()
                && slv > 0
                && mob.hasSkillDelayExpired()
                && !mob.isInAttack()) || mob.getPreparedSkillFromAttack() != null;
    }

    private static boolean doSkill(Char chr, Field field, Mob mob, int skillID, int slv, MobSkill mobSkill) {
        MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(skillID, slv);
        if (msi == null) {
            return false; // a skill level that isn't in the WZ data
        }
        long curTime = System.currentTimeMillis();
        long interval = msi.getSkillStatIntValue(MobSkillStat.interval) * 1000L;
        long nextUseableTime = curTime + interval;
        String broadCastScreenMsg = msi.getMobSkillStats().get(MobSkillStat.broadCastScreenMsg);
        if (broadCastScreenMsg != null) {
            field.broadcastPacket(UserPacket.progressMessageFont(ProgressMessageFontType.Normal, 16, ProgressMessageColourType.Yellow, 2000, broadCastScreenMsg));
        }
        logToChars(field, mob, String.format("Did skill with ID %d (%s), level = %d", mobSkill.getSkillID(), MobSkillID.getMobSkillIDByVal(mobSkill.getSkillID()), mobSkill.getLevel()));
        mob.putSkillCooldown(skillID, slv, nextUseableTime);

        int skillAfter = mobSkill.getSkillAfter();
        if (skillAfter == 0) {
            skillAfter = msi.getSkillStatIntValue(MobSkillStat.skillAfter);
        }

        if (skillAfter > 0) {
            mob.getSkillDelays().add(mobSkill);
            mob.setSkillDelay(skillAfter + MobConstants.MOB_SKILL_DEFAULT_DELAY);

            List<Rect> rects = new ArrayList<>();
            MobSkill.extraSkillDelayInfo(mob, msi, rects); // adds rects according to MSI
            field.broadcastPacket(MobPool.setSkillDelay(mob.getObjectId(), skillAfter, skillID, slv, msi.getSkillStatIntValue(MobSkillStat.areaSequenceDelay), rects));
            if (MobConstants.isZakumArm(mob.getTemplateId()) && mobSkill.getAction() > 0) {
                // GMS follows an arm's delayed slam with 1750 to play it (attack index = action - 1)
                field.broadcastPacket(MobPool.mobAttackAction(mob.getObjectId(), mobSkill.getAction() - 1, false));
            }
        } else {
            mobSkill.applyEffect(mob, false);
            mob.setSkillDelay(MobConstants.getSkillDelay(mob.getTemplateId()));
        }

        mob.setPreparedSkill(null);
        return true;
    }

    /**
     * MOB_REQUEST skill use: the client of a mob it moves itself (272 sender 0x142346020) asks to use a skill of
     * the mob's list and waits for the answer. GMS: MOB_SKILL_DELAY, a move order to where the mob stands, then
     * the use answer (271 Kaling Easy.txt 18:01:17.334, First Adversary Kaling.txt 21:11:27.731). A request the
     * mob can't follow now gets no answer; the client asks again a second later.
     */
    public static void useRequestedSkill(Char chr, Mob mob, int skillId, int slv, boolean left, int requestNo) {
        Field field = mob.getField();
        if (field == null || field.getLifeToControllers().get(mob) != chr) {
            return;
        }
        Position at = mob.getPosition();
        if (at == null) {
            return;
        }
        MobSkill mobSkill = templateSkill(mob, skillId, slv);
        String refusal = skillRequestRefusal(mob, mobSkill);
        if (refusal != null) {
            log.debug("Mob {} (object {}) skill request {} lv {} from {} not used: {}", mob.getTemplateId(),
                    mob.getObjectId(), skillId, slv, chr.getId(), refusal);
            return;
        }
        if (!doSkill(chr, field, mob, skillId, slv, mobSkill)) {
            return;
        }
        startRequestedSkillCooldown(mob, mobSkill);
        MobSpeech.onAction(mob, SKILL_ACTION + mobSkill.getAction());
        mob.setOrderedLeft(left);
        field.broadcastPacket(MobPool.requestResult(mob.getObjectId(), MobRequestResult.moveOrder(
                mob.getTemplateId(), chr.getId(), MobRequestResult.MoveMode.facing(left), at)));
        int answered = requestNo + 1;
        field.broadcastPacket(MobPool.requestResult(mob.getObjectId(), MobRequestResult.skillUse(
                mobSkill.getSkillIdx(), false, true, at, answered)));
        startSkillMove(chr, field, mob, mobSkill, left, answered);
    }

    /**
     * A used skill with a Mob.wz positionList moves the mob: GMS sends the move (with the next request number) and
     * a move order to where the mob stands at the skill's skillAfter (Bosses 20261023.txt 17:19:19.624 answer,
     * 17:19:20.419 move; 788-815 ms after each answer for skillAfter 780). A skill without a skillAfter moves at
     * once (inferred: no GMS log has one). It isn't sent if chr no longer controls the mob by then, or a later move
     * is already pending.
     */
    static void startSkillMove(Char chr, Field field, Mob mob, MobSkill mobSkill, boolean left, int answered) {
        Position from = mob.getPosition();
        if (from == null) {
            return;
        }
        List<Position> points = MobSkillMove.positionList(mob.getTemplateId(), mobSkill.getSkillIdx());
        Position point = MobSkillMove.farthest(points, from, ThreadLocalRandom.current());
        if (point == null) {
            return;
        }
        Position target = MobSkillMove.onFloor(field, point);
        int requestNo = answered + 1;
        int gen = mob.nextSkillMoveGen();
        Runnable send = () -> {
            Position at = mob.getPosition();
            if (mob.isDead() || mob.getField() != field || at == null
                    || field.getLifeToControllers().get(mob) != chr
                    || !mob.offerSkillMove(gen, new MobSkillMove.Pending(requestNo, target, mobSkill.getAction()))) {
                return;
            }
            field.broadcastPacket(MobPool.requestResult(mob.getObjectId(), MobRequestResult.skillMove(requestNo,
                    mobSkill.getSkillID(), mobSkill.getLevel(), target)));
            field.broadcastPacket(MobPool.requestResult(mob.getObjectId(), MobRequestResult.moveOrder(
                    mob.getTemplateId(), chr.getId(), MobRequestResult.MoveMode.facing(left), at)));
        };
        if (mobSkill.getSkillAfter() > 0) {
            EventManager.addEvent(send, mobSkill.getSkillAfter());
        } else {
            send.run();
        }
    }

    /**
     * MOB_REQUEST subtype 6: the client reports the skill move arrived (request number, level, point). GMS answers
     * once, with the mob landing on the move's point (Bosses 20261023.txt 17:19:23.997 / 17:19:24.063, 6 of 6); the mob is
     * there from now on (later orders carry it). Only the mob's controller's report counts, and only the first.
     */
    public static void answerSkillMoveArrival(Char chr, Mob mob, int requestNo) {
        Field field = mob.getField();
        if (field == null || field.getLifeToControllers().get(mob) != chr || mob.isDead()) {
            return;
        }
        MobSkillMove.Pending move = mob.takeSkillMove(requestNo);
        if (move == null) {
            return;
        }
        mob.setPosition(move.target().deepCopy());
        field.broadcastPacket(MobPool.requestResult(mob.getObjectId(),
                MobRequestResult.skillMoveEnd(SKILL_AFTER_ACTION + move.action(), move.target())));
    }

    /**
     * MOB_REQUEST subtype 1: the client of a mob it moves itself asks to attack (action 13 + attack index, facing,
     * request number). GMS answers every one: a move order first when the facing changes, then the attack from
     * where the mob stands with the request number + 1 (Bosses 20261023.txt 17:19:02.998-17:21:40.464, 22 of 22).
     * GMS's client never asked while its last attack still ran, so such a request, and one for a mob the client
     * doesn't move itself (a pattern boss), gets no answer.
     */
    public static void answerAttackRequest(Char chr, Mob mob, int action, boolean left, int requestNo) {
        Field field = mob.getField();
        int attackIdx = action - ATTACK_ORDER_ACTION;
        Position at = mob.getPosition();
        if (field == null || at == null || field.getLifeToControllers().get(mob) != chr || mob.isDead()
                || mob.getHp() <= 0 || mob.getMobInfo() == null || mob.getAttackById(attackIdx) == null
                || !MobSkillMove.isClientMoved(mob)) {
            return;
        }
        if (!mob.tryStartRequestedAttack(System.currentTimeMillis(),
                MobSkillMove.attackLength(mob.getTemplateId(), attackIdx), ATTACK_REQUEST_SLACK_MS)) {
            log.debug("Mob {} (object {}) attack request {} from {} not answered: its last attack still runs",
                    mob.getTemplateId(), mob.getObjectId(), action, chr.getId());
            return;
        }
        if (!Boolean.valueOf(left).equals(mob.getOrderedLeft())) {
            field.broadcastPacket(MobPool.requestResult(mob.getObjectId(), MobRequestResult.moveOrder(
                    mob.getTemplateId(), chr.getId(), MobRequestResult.MoveMode.facing(left), at)));
        }
        mob.setOrderedLeft(left);
        field.broadcastPacket(MobPool.requestResult(mob.getObjectId(),
                MobRequestResult.attack(action, left, at, requestNo + 1)));
        mob.markActed();
        MobSpeech.onAction(mob, ATTACK_ACTION + (attackIdx + 1));
    }

    /** The entry of the mob's Mob.wz skill list (its index is the client's) with this skill and level. */
    static MobSkill templateSkill(Mob mob, int skillId, int slv) {
        var info = mob.getMobInfo();
        if (info == null || info.getSkills() == null) {
            return null;
        }
        return info.getSkills().stream()
                .filter(ms -> ms.getSkillID() == skillId && ms.getLevel() == slv)
                .findFirst().orElse(null);
    }

    /**
     * Why a requested skill isn't used now, or null. The move path's gates, without the onlyFsm filter: these
     * requests are the mob's own FSM asking.
     */
    static String skillRequestRefusal(Mob mob, MobSkill mobSkill) {
        if (mobSkill == null) {
            return "not in the mob's skill list";
        }
        if (mob.getHp() <= 0) {
            return "dead";
        }
        if (mob.isBlockEverything()) {
            return "blocks everything";
        }
        if (mob.isInAttack()) {
            return "in an attack";
        }
        if (!mob.hasSkillDelayExpired()) {
            return "skill delay";
        }
        if (!mob.isSkillFree(mobSkill)) {
            return "blocked or on cooldown";
        }
        if (!mob.isSkillReady(mobSkill)) {
            return "not in the skill data or outside its HP range";
        }
        return null;
    }

    /**
     * The skill's Mob.wz skillForbid as its cooldown when longer than the skill data's interval: GMS's Qiongqi asks
     * for 274 level 2 (skillForbid 20000) again 20.1 s after an answer at the soonest (First Adversary Kaling.txt
     * 21:11:27-21:13:52, 271 Kaling Easy.txt 18:01:17-18:01:37).
     */
    static void startRequestedSkillCooldown(Mob mob, MobSkill mobSkill) {
        if (mobSkill.getSkillForbid() > 0) {
            mob.extendSkillCooldown(mobSkill.getSkillID(), mobSkill.getLevel(),
                    System.currentTimeMillis() + mobSkill.getSkillForbid());
        }
    }

    private static void logToChars(Field field, Mob mob, String str) {
        if (Server.DEBUG) {
            for (var chr : field.getChars()) {
                chr.debugMessage(String.format("[Mob | TID = %s | OID = %s] %s", mob.getTemplateId(), mob.getObjectId(), str));
            }
        }
    }

    public static void afterMobSpawnByRevive(Mob mob) {
        if (MobConstants.isZakumArmRegen(mob.getTemplateId())) {
            mob.setForcedSkill(mob.getSkillByIdx(0));
        }
    }

    private static void handleRange(Mob mob, MobSkill attack) {
        if (mob.getTemplateId() == BossConstants.CHAOS_CRIMSON_QUEEN_JOYOUS && attack.getAction() == 2) { //Start of suck attack

            //Make aa on rect
            AffectedArea aa = new AffectedArea(0);
            Rect rect = attack.getRange();
            if (!mob.isLeft()) {
                rect = rect.horizontalFlipAround(0);
            }
            rect = rect.move(mob.getX(), mob.getY());
            aa.setAaType((byte) 1); // From Mob Type
            aa.setRect(rect);
            aa.setPosition(mob.getPosition());
            aa.setDuration(1);
            aa.setMobOwnerTID(mob.getObjectId());
            aa.setMobOwnerTID(mob.getTemplateId());
            aa.setMobLv(mob.getLevel());
            mob.getField().spawnAffectedArea(aa);
        }
    }
}
