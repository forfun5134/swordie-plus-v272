package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.boss.lucid.*;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.bosses.gollux.FallingCatcher;

import java.util.ArrayList;
import java.util.List;

/**
 * Created on 22-9-2019.
 *
 * @author Asura
 */
public class LucidFieldPacket {

    public static OutPacket createFallingCatcher(FallingCatcher fallingCatcher) {
        OutPacket outPacket = new OutPacket(OutHeader.CREATE_FALLING_CATCHER);

        outPacket.encodeString(fallingCatcher.getTemplateStr());
        outPacket.encodeInt(fallingCatcher.getHpR());
        outPacket.encodeInt(fallingCatcher.getPositions().size());
        fallingCatcher.getPositions().forEach(outPacket::encodePositionInt);

        return outPacket;
    }

    public static OutPacket lucidButterflyCreated(int phase, List<Butterfly> butterflyList) {
        OutPacket outPacket = new OutPacket(OutHeader.LUCID_BUTTERFLY_CREATED);

        outPacket.encodeInt(phase);
        outPacket.encodeInt(butterflyList.size());
        for (Butterfly butterfly : butterflyList) {
            outPacket.encodeInt(butterfly.getType().getVal());
            outPacket.encodePositionInt(butterfly.getPosition());
        }

        return outPacket;
    }

    public static OutPacket lucidButterflyActionAdd(int phase, ButterflyType butterflyType, Position position) {
        OutPacket outPacket = butterflyAction(ButterflyActionType.Add);
        outPacket.encodeInt(phase);
        outPacket.encodeInt(butterflyType.getVal());
        outPacket.encodePositionInt(position);
        return outPacket;
    }

    public static OutPacket lucidButterflyActionMove(Position position) {
        OutPacket outPacket = butterflyAction(ButterflyActionType.Move);
        outPacket.encodePositionInt(position);
        return outPacket;
    }

    /** Each butterfly fires this many shots at its own target, one target char id per butterfly. */
    public static OutPacket lucidButterflyActionAttack(int shots, List<Integer> targetIds) {
        OutPacket outPacket = butterflyAction(ButterflyActionType.Attack);
        outPacket.encodeInt(shots);
        outPacket.encodeInt(targetIds.size());
        targetIds.forEach(outPacket::encodeInt);
        return outPacket;
    }

    public static OutPacket lucidButterflyActionRemove() {
        return butterflyAction(ButterflyActionType.Remove);
    }

    private static OutPacket butterflyAction(ButterflyActionType actionType) {
        OutPacket outPacket = new OutPacket(OutHeader.LUCID_BUTTERFLY_ACTION);
        outPacket.encodeInt(actionType.getVal());
        return outPacket;
    }

    public static OutPacket lucidDragonCreated(int phase, Position position, Position createPosition, boolean left) {
        OutPacket outPacket = new OutPacket(OutHeader.LUCID_DRAGON_CREATED);

        outPacket.encodeInt(phase);
        outPacket.encodePositionInt(position);
        outPacket.encodePositionInt(createPosition);
        outPacket.encodeByte(left);

        return outPacket;
    }

    public static OutPacket doLucidSkillFlowerTrap(LucidSkillType trap, Position position, int pattern, boolean flip) {
        return doLucidSkill(trap, position, new ArrayList<>(), pattern, flip);
    }

    public static OutPacket doLucidSkillFairyDust(List<Object> fairyDustList) {
        return doLucidSkill(LucidSkillType.FairyDust, new Position(), fairyDustList, 0, false);
    }

    public static OutPacket doLucidSkillLaserRain(List<Object> laserIntervalList, int delay) {
        return doLucidSkill(LucidSkillType.LaserRain, new Position(), laserIntervalList, delay, false);
    }

    public static OutPacket doLucidSkillTeleport(int portalId) {
        return doLucidSkill(LucidSkillType.Teleport, new Position(), new ArrayList<>(), portalId, false);
    }

    /** Easy Lucid's Forced Teleport: every player goes to the portal with this id. */
    public static OutPacket doLucidSkillTeleportEasy(int portalId) {
        return doLucidSkill(LucidSkillType.TeleportEasy, new Position(), new ArrayList<>(), portalId, false);
    }

    /** Lucid's Dream Bubbles, sent with her bomb: each one's strip (left, top, right, bottom) and x. */
    public static OutPacket doLucidSkillDreamBubble(List<LucidDreamBubble.Bubble> bubbles) {
        return doLucidSkill(LucidSkillType.DreamBubble, new Position(), new ArrayList<>(bubbles), 0, false);
    }

    public static OutPacket doLucidSkillRush() {
        return doLucidSkill(LucidSkillType.Rush, new Position(), new ArrayList<>(), 0, false);
    }

    public static OutPacket doLucidSkill(LucidSkillType skillType, Position position, List<Object> list, int int1, boolean flip) {
        OutPacket outPacket = new OutPacket(OutHeader.DO_LUCID_SKILL);

        outPacket.encodeInt(MobSkillID.LucidAttack.getVal()); // hardcoded value check in IDA
        outPacket.encodeInt(skillType.getVal());

        switch (skillType) {
            case FlowerTrap1:
            case FlowerTrap2:
            case FlowerTrap3:
                outPacket.encodeInt(int1); // Pattern
                outPacket.encodePositionInt(position); // Position
                outPacket.encodeByte(flip); // flip
                break;
            case FairyDust:
            case FairyDust2:
                outPacket.encodeInt(list.size());
                for (Object fairyDust : list) {
                    if (fairyDust instanceof FairyDust) {
                        outPacket.encodeInt(((FairyDust) fairyDust).getScale()); // scale
                        outPacket.encodeInt(((FairyDust) fairyDust).getDelay()); // delay
                        outPacket.encodeInt(((FairyDust) fairyDust).getSpeed()); // moveSpeed
                        outPacket.encodeInt(((FairyDust) fairyDust).getAngle()); // angle
                    }
                }
                break;
            case LaserRain:
                outPacket.encodeInt(int1); // delay
                outPacket.encodeInt(list.size());
                for (Object interval : list) {
                    outPacket.encodeInt((int) interval); // interval
                }
                break;
            case Teleport:
            case TeleportEasy:
                outPacket.encodeInt(int1); // portalId
                break;
            case Rush:
                outPacket.encodeInt(0);
                break;
            case DreamBubble:
                outPacket.encodeInt(list.size());
                for (Object o : list) {
                    LucidDreamBubble.Bubble bubble = (LucidDreamBubble.Bubble) o;
                    outPacket.encodeInt(bubble.strip().left());
                    outPacket.encodeInt(bubble.strip().top());
                    outPacket.encodeInt(bubble.strip().right());
                    outPacket.encodeInt(bubble.strip().bottom());
                    outPacket.encodeInt(bubble.x());
                }
                break;
        }

        return outPacket;
    }

    public static OutPacket lucidStainedGlassOnOff(boolean enable, List<String> stringList) {
        OutPacket outPacket = new OutPacket(OutHeader.LUCID_PHASE_2_STAINED_GLASS_ON_OFF);

        outPacket.encodeByte(enable);
        outPacket.encodeInt(stringList.size());
        for (String string : stringList) {
            outPacket.encodeString(string);
        }

        return outPacket;
    }

    public static OutPacket lucidStainedGlassBreak(List<String> stringList) {
        OutPacket outPacket = new OutPacket(OutHeader.LUCID_PHASE_2_STAINED_GLASS_BREAK);

        outPacket.encodeInt(stringList.size());
        for (String string : stringList) {
            outPacket.encodeString(string);
        }

        return outPacket;
    }

    public static OutPacket lucidFlyingMode(boolean enable) {
        OutPacket outPacket = new OutPacket(OutHeader.LUCID_PHASE_2_SET_FLYING_MODE);

        outPacket.encodeByte(enable);

        return outPacket;
    }

    /**
     * placement false: the statues' uses left (gauge) and whether a statue was just sounded (flag);
     * placement true: whether the statues are shown (flag).
     */
    public static OutPacket lucidStatueStateChange(boolean placement, int gauge, boolean flag) {
        OutPacket outPacket = new OutPacket(OutHeader.LUCID_STATUE_STATE_CHANGE);

        outPacket.encodeInt(placement ? 1 : 0);
        if (!placement) {
            outPacket.encodeInt(gauge);
        }
        outPacket.encodeByte(flag);

        return outPacket;
    }

    public static OutPacket lucidWelcomeBarrage(int type, int... args) {
        OutPacket outPacket = new OutPacket(OutHeader.LUCID_PHASE_2_WELCOME_BARRAGE);

        outPacket.encodeInt(type);

        switch (type) {
            case 0:
                outPacket.encodeInt(args[0]); // angle
                outPacket.encodeInt(args[1]); // speed
                break;
            case 1:
            case 2:
                break;
            case 3:
                outPacket.encodeInt(args[0]); // angleRate
                outPacket.encodeInt(args[1]); // speed
                outPacket.encodeInt(args[2]); // interval
                outPacket.encodeInt(args[3]); // shotCount
                break;
            case 4:
            case 5:
                outPacket.encodeInt(args[0]); // angle
                outPacket.encodeInt(args[1]); // angleRate
                outPacket.encodeInt(args[2]); // angleDiff
                outPacket.encodeInt(args[3]); // speed
                outPacket.encodeInt(args[4]); // interval
                outPacket.encodeInt(args[5]); // shotCount
                outPacket.encodeInt(args[6]); // bulletAngleRate
                outPacket.encodeInt(args[7]); // bulletSpeedRate
                break;
        }

        return outPacket;
    }
}
