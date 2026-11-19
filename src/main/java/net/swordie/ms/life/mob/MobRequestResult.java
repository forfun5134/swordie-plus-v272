package net.swordie.ms.life.mob;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.Position;

/**
 * Body of MOB_REQUEST_RESULT after the mob id (272 dispatcher 0x142340be0: 4 type, then the type's reader).
 */
public class MobRequestResult {

    public enum Type {
        /** 272 0x142347500: target user, move mode, destination, move direction. */
        MOVE_ORDER(0),
        /** 272 0x142347a50: answers a MOB_REQUEST attack: action, facing, the mob's position, next request number. */
        ATTACK(1),
        /** 272 0x142348550: answers a MOB_REQUEST skill use (sender 0x142346020). */
        SKILL_USE(2),
        /** 272 0x142349190: a used skill's move to a point of its positionList, at its skillAfter. */
        SKILL_MOVE(6),
        /** 272 0x142349f20: answers the client's report that the skill move arrived; the mob lands there. */
        SKILL_MOVE_END(22);

        private final int val;

        Type(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /**
     * Move mode of a move order: the reader turns the mob left for 1 (and 11, 12), right for 2 (and 13, 14); GMS
     * sends 0 when a walking boss stops (Lotus, Quanah World Bosses 22:33:06.198).
     */
    public enum MoveMode {
        STOP(0),
        LEFT(1),
        RIGHT(2);

        private final int val;

        MoveMode(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }

        public static MoveMode facing(boolean left) {
            return left ? LEFT : RIGHT;
        }
    }

    // the move direction the client starts with (two floats, 0x142347500 stores them at layer +0xff0)
    private static final float DEFAULT_DIRECTION_X = 1f;
    private static final float DEFAULT_DIRECTION_Y = 0f;

    private final Type type;
    private int templateId;
    private int targetCharId;
    private MoveMode moveMode;
    private int skillIdx;
    private boolean playAction;
    private boolean withEffect;
    private Position position;
    private int requestNo;
    private int action;
    private boolean left;
    private int skillId;
    private int slv;

    private MobRequestResult(Type type, Position position) {
        this.type = type;
        this.position = position == null ? new Position(0, 0) : position;
    }

    /** Move order to where the mob stands, keeping its facing (GMS sends it before each skill use answer). */
    public static MobRequestResult moveOrder(int templateId, int targetCharId, MoveMode moveMode, Position position) {
        MobRequestResult r = new MobRequestResult(Type.MOVE_ORDER, position);
        r.templateId = templateId;
        r.targetCharId = targetCharId;
        r.moveMode = moveMode;
        return r;
    }

    /**
     * Skill use answer: skillIdx is the skill's index in the mob's skill list (the reader looks it up in the
     * template and starts that action's cooldown); position is set as the mob's; requestNo is the next number the
     * client puts in its skill requests (GMS: the request's number + 1). playAction plays the skill's action on
     * the client (0x143fd8ad0), withEffect also applies its level data there.
     */
    public static MobRequestResult skillUse(int skillIdx, boolean playAction, boolean withEffect, Position position,
                                            int requestNo) {
        MobRequestResult r = new MobRequestResult(Type.SKILL_USE, position);
        r.skillIdx = skillIdx;
        r.playAction = playAction;
        r.withEffect = withEffect;
        r.requestNo = requestNo;
        return r;
    }

    /**
     * Attack answer: action is the client's mob action (13 + attack index); position is the mob's; requestNo is the
     * next number the client puts in its requests (GMS: the request's number + 1).
     */
    public static MobRequestResult attack(int action, boolean left, Position position, int requestNo) {
        MobRequestResult r = new MobRequestResult(Type.ATTACK, position);
        r.action = action;
        r.left = left;
        r.requestNo = requestNo;
        return r;
    }

    /** Skill move to target; requestNo is the next request number (the skill use answer's + 1). */
    public static MobRequestResult skillMove(int requestNo, int skillId, int slv, Position target) {
        MobRequestResult r = new MobRequestResult(Type.SKILL_MOVE, target);
        r.requestNo = requestNo;
        r.skillId = skillId;
        r.slv = slv;
        return r;
    }

    /** End of a skill move: the client sets the mob at position and plays action. */
    public static MobRequestResult skillMoveEnd(int action, Position position) {
        MobRequestResult r = new MobRequestResult(Type.SKILL_MOVE_END, position);
        r.action = action;
        return r;
    }

    public Type getType() {
        return type;
    }

    public void encode(OutPacket out) {
        out.encodeInt(type.getVal());
        switch (type) {
            case MOVE_ORDER -> {
                out.encodeInt(templateId);
                out.encodeInt(targetCharId);
                out.encodeInt(0);
                out.encodeInt(moveMode.getVal());
                out.encodeInt(position.getX());
                out.encodeInt(position.getY());
                // facing for move modes 100-199 only (0x142347896)
                out.encodeByte(false);
                out.encodeInt(Float.floatToIntBits(DEFAULT_DIRECTION_X));
                out.encodeInt(Float.floatToIntBits(DEFAULT_DIRECTION_Y));
            }
            case SKILL_USE -> {
                out.encodeInt(skillIdx);
                out.encodeByte(playAction);
                out.encodeByte(withEffect);
                out.encodeInt(position.getX());
                out.encodeInt(position.getY());
                out.encodeInt(requestNo);
            }
            case ATTACK -> {
                out.encodeInt(action);
                out.encodeInt(left ? 1 : 0);
                out.encodeLong(0);
                out.encodeInt(position.getX());
                out.encodeInt(position.getY());
                out.encodeInt(requestNo);
            }
            case SKILL_MOVE -> {
                out.encodeInt(requestNo);
                out.encodeInt(skillId);
                out.encodeInt(slv);
                out.encodeInt(position.getX());
                out.encodeInt(position.getY());
            }
            case SKILL_MOVE_END -> {
                out.encodeInt(action);
                out.encodeInt(position.getX());
                out.encodeInt(position.getY());
            }
        }
    }
}
