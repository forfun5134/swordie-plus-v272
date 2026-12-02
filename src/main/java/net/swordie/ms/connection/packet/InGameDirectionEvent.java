package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InGameDirectionEventType;
import net.swordie.ms.util.Position;

/**
 * InGameDirectionEvent, for when a client is in InGameDirection mode
 * (by using {@link net.swordie.ms.connection.packet.UserLocal(boolean)})
 * @author Sjonnie
 * Created on 8/31/2018.
 */
public class InGameDirectionEvent implements Encodable {
    private static final int FORCED_ACTION_NONE = -1;
    private static final int SCENE_END_VALUE = 700;
    /** An EffectPlay z or extend NPC of this value is left out (its flag byte 0); GMS v272 sends negative z with the flag. */
    public static final int EFFECT_PLAY_ABSENT = -2;
    private InGameDirectionEventType type;
    private int arg1, arg2, arg3, arg4, arg5, arg6;
    private String str, str2;
    private Position pos;
    private int[] arr;

    public InGameDirectionEvent(InGameDirectionEventType type) {
        this.type = type;
    }

    @Override
    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(type.getVal());
        switch (type) {
            case ForcedAction:
                outPacket.encodeInt(arg1); // nAction
                outPacket.encodeInt(arg2); // nDuration
                outPacket.encodeInt(FORCED_ACTION_NONE);
                outPacket.encodeInt(0);
                break;
            case Delay:
                outPacket.encodeInt(arg1); // nDelay
                break;
            case BossGuide:
                outPacket.encodeString(str); // the guide page's key, e.g. limbo_common_1
                break;
            case EffectPlay:
                outPacket.encodeString(str); // sEffectUOL
                outPacket.encodeInt(arg1); // tDuration (0 => take effect's duration)
                outPacket.encodePositionInt(pos);
                outPacket.encodeByte(arg2 != EFFECT_PLAY_ABSENT);
                if (arg2 != EFFECT_PLAY_ABSENT) {
                    outPacket.encodeInt(arg2); // z
                }
                outPacket.encodeByte(arg3 != EFFECT_PLAY_ABSENT);
                if (arg3 != EFFECT_PLAY_ABSENT) {
                    outPacket.encodeInt(arg3); // dwNpcID (for CNpcPool::GetNpcForExtend)
                    outPacket.encodeByte(arg4);
                    outPacket.encodeByte(arg5);
                }
                outPacket.encodeByte(arg6); // new 214
                if (arg6 != 0) {
                    outPacket.encodeString("");
                }
                break;
            case ForcedInput:
                outPacket.encodeInt(arg1); // nForcedInput
                break;
            case PatternInputRequest:
                outPacket.encodeString(str); // sPattern
                outPacket.encodeInt(arg1); // nAct
                outPacket.encodeInt(arg2); // nRequestCount
                outPacket.encodeInt(arg3); // nTime
                break;
            case CameraMove:
                outPacket.encodeByte(arg1); // bBack
                outPacket.encodeInt(arg2); // nPixelPerSec
                if (arg1 == 0) {
                    outPacket.encodePositionInt(pos);
                } else {
                    outPacket.encodeByte(0);// not sure if really exists but in GMS(v198) there is extra 0 byte
                }
                break;
            case CameraOnCharacter:
                outPacket.encodeInt(arg1); // dwNpcID
                break;
            case CameraZoom:
                outPacket.encodeByte(arg4); // bBack
                if (arg4 == 0) {
                    outPacket.encodeInt(arg1); // nTime
                    outPacket.encodeInt(arg2); // nScale
                    outPacket.encodeInt(arg3); // nTimePos
                    outPacket.encodePositionInt(pos);
                    outPacket.encodeInt(arg5); // 272: the zoom's curve (0, 1, 3 or 5 in GMS)
                    // a string and two bytes: GMS 272.3 sends curve -1 with the curve's name here ("easy ease in",
                    // Resistance intro log); the bytes' meaning isn't mapped
                    outPacket.encodeString(str == null ? "" : str);
                    outPacket.encodeByte(false);
                    outPacket.encodeByte(false);
                }
                break;
            case CameraReleaseFromUserPoint:
                outPacket.encodeInt(arg1); // 272: the time back, ms (0 or on GMS v272)
                break;
            case VansheeMode:
                outPacket.encodeByte(arg1); // bVanshee
                break;
            case FaceOff:
                outPacket.encodeInt(arg1); // nFaceItemID
                break;
            case Monologue:
                outPacket.encodeString(str); // sStr
                outPacket.encodeByte(arg1); // bIsEnd
                break;
            case MonologueScroll:
                outPacket.encodeString(str); // sStr
                outPacket.encodeByte(arg1); // stayModal
                outPacket.encodeShort(arg2); // nAlign
                outPacket.encodeInt(arg3); // nUpdateSpeedTime
                outPacket.encodeInt(arg4); // nDecTic
                break;
            case AvatarLookSet:
                outPacket.encodeByte(arr.length);
                for (int itemID : arr) {
                    outPacket.encodeInt(itemID);
                }
                break;
            case ForcedMove:
                outPacket.encodeInt(arg1); // nDir
                outPacket.encodeInt(arg2); // nSpeed
                outPacket.encodeByte(arg3 != 0); // the client answers when the move ends
                break;
            case ForcedFlip:
                outPacket.encodeInt(arg1); // nForcedFlip
                break;
            case SceneAlpha:
                outPacket.encodeByte(true);
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                break;
            case ActionHold:
            case Unk22:
                outPacket.encodeInt(arg1);
                break;
            case ClearForcedAction:
                break;
            case Skipped:
                outPacket.encodeByte(0); // GMS sends 0
                outPacket.encodeByte(0); // GMS sends 0
                outPacket.encodeByte(0); // GMS sends 0
                break;
            case Face:
                outPacket.encodeString(str); // expression
                outPacket.encodeInt(arg1); // duration ms, -1 until changed
                break;
            case Narration:
                outPacket.encodeString(str); // text
                outPacket.encodeByte(arg1); // clear
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeInt(arg2); // offset y
                outPacket.encodeInt(arg3); // fade ms
                outPacket.encodeInt(arg4); // align
                outPacket.encodeString(str2); // back color
                break;
            case InputUI:
                outPacket.encodeByte(arg1); // nIdx
                break;
            case CloseUI:
                break;
            case Monologue_2:
                outPacket.encodeString(str);
                outPacket.encodeByte(arg1);
                outPacket.encodeByte(arg2);
                break;
        }
    }

    public static InGameDirectionEvent forcedAction(int action, int duration) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.ForcedAction);

        igdr.arg1 = action;
        igdr.arg2 = duration;

        return igdr;
    }

    /** The skip's first answer (then stand-alone mode off), as GMS. */
    public static InGameDirectionEvent skipped() {
        return new InGameDirectionEvent(InGameDirectionEventType.Skipped);
    }

    /** The event GMS sends right after a scene's direction mode starts. */
    public static InGameDirectionEvent sceneStart() {
        return new InGameDirectionEvent(InGameDirectionEventType.RemoveAdditionalEffect_2);
    }

    /** Ends the avatar's forced action (client 0x14385dd30 case 1: action -1). */
    public static InGameDirectionEvent clearForcedAction() {
        return new InGameDirectionEvent(InGameDirectionEventType.ClearForcedAction);
    }

    /** The avatar flag GMS sets on before a held forced action and off after it (client 0x141eac750). */
    public static InGameDirectionEvent actionHold(boolean on) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.ActionHold);
        igdr.arg1 = on ? 1 : 0;
        return igdr;
    }

    /** The avatar's face for a while (-1: until changed), e.g. "blink/1", "hit", "smile". */
    public static InGameDirectionEvent face(String expression, int durationMs) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.Face);
        igdr.str = expression;
        igdr.arg1 = durationMs;
        return igdr;
    }

    /**
     * Narration text over the scene; an empty text with clear set takes it away.
     *
     * @param offsetY   shift from the screen centre
     * @param align     text alignment (GMS: 2 centred, 0 left)
     * @param backColor ARGB as "0xAARRGGBB"
     */
    public static InGameDirectionEvent narration(String text, boolean clear, int offsetY, int fadeMs, int align,
                                                 String backColor) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.Narration);
        igdr.str = text;
        igdr.arg1 = clear ? 1 : 0;
        igdr.arg2 = offsetY;
        igdr.arg3 = fadeMs;
        igdr.arg4 = align;
        igdr.str2 = backColor;
        return igdr;
    }

    /** A boss guide page (e.g. "limbo_common_1"); the client answers once it is closed or was already seen. */
    public static InGameDirectionEvent bossGuide(String key) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.BossGuide);
        igdr.str = key;
        return igdr;
    }

    public static InGameDirectionEvent delay(int delay) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.Delay);

        igdr.arg1 = delay;

        return igdr;
    }

    public static InGameDirectionEvent effectPlay(String effectUOL, int duration, Position position, int z,
                                                    int npcIdForExtend, boolean onUser, int idk2) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.EffectPlay);

        igdr.str = effectUOL;
        igdr.arg1 = duration;
        igdr.pos = position;
        igdr.arg2 = z;
        igdr.arg3 = npcIdForExtend;
        igdr.arg4 = onUser ? 0 : 1;
        igdr.arg5 = idk2; // flip with user

        return igdr;
    }

    /** Type 28 (reads an int): GMS sends it with 700 as a scene's last event, before direction mode goes off. */
    public static InGameDirectionEvent sceneEnd(int value) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.Unk22);
        igdr.arg1 = value;
        return igdr;
    }

    public static InGameDirectionEvent forcedInput(int forcedInput) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.ForcedInput);

        igdr.arg1 = forcedInput;

        return igdr;
    }

    public static InGameDirectionEvent patternInputRequest(String pattern, int act, int requestCount, int time) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.PatternInputRequest);

        igdr.str = pattern;
        igdr.arg1 = act;
        igdr.arg2 = requestCount;
        igdr.arg3 = time;

        return igdr;
    }

    /**
     * Moves the camera.
     * @param back if the camera move should go back to its original state
     * @param pixelPerSec speed of camera movement
     * @param pos position the camera should move to (not applicable if back is true)
     * @return the event
     */
    public static InGameDirectionEvent cameraMove(boolean back, int pixelPerSec, Position pos) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.CameraMove);

        igdr.arg1 = back ? 1 : 0;
        igdr.arg2 = pixelPerSec;
        igdr.pos = pos;

        return igdr;
    }

    /**
     * Sets a camera on a character or npc.
     * @param npcID the npc's id on which the camera should focus on, or 0 if the camera should focus on the player
     * @return the event
     */
    public static InGameDirectionEvent cameraOnCharacter(int npcID) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.CameraOnCharacter);

        igdr.arg1 = npcID;

        return igdr;
    }

    public static InGameDirectionEvent cameraZoom(int time, int scale, int timePos, Position position) {
        return cameraZoom(time, scale, timePos, position, 0);
    }

    public static InGameDirectionEvent cameraZoom(int time, int scale, int timePos, Position position, int curve) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.CameraZoom);

        igdr.arg1 = time;
        igdr.arg2 = scale;
        igdr.arg3 = timePos;
        igdr.pos = position;
        igdr.arg5 = curve;

        return igdr;
    }

    /** A zoom with a named curve, as GMS 272.3 sends it: curve -1 and the name ("easy ease in"). */
    public static InGameDirectionEvent cameraZoom(int time, int scale, int timePos, Position position,
                                                  String curveName) {
        InGameDirectionEvent igdr = cameraZoom(time, scale, timePos, position, -1);
        igdr.str = curveName;
        return igdr;
    }

    /** The camera back to its normal zoom. */
    public static InGameDirectionEvent cameraZoomBack() {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.CameraZoom);
        igdr.arg4 = 1;
        return igdr;
    }

    /** The alpha (0-255) GMS sets at the start of a story scene map, reached over the time. */
    public static InGameDirectionEvent sceneAlpha(int alpha, int timeMs) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.SceneAlpha);
        igdr.arg1 = timeMs;
        igdr.arg2 = alpha;
        return igdr;
    }

    public static InGameDirectionEvent cameraReleaseFromUserPoint(int timeMs) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.CameraReleaseFromUserPoint);
        igdr.arg1 = timeMs;
        return igdr;
    }

    /** cameraReleaseFromUserPoint with no time (the scripts call it so). */
    public static InGameDirectionEvent cameraReleaseFromUserPoint() {
        return cameraReleaseFromUserPoint(0);
    }

    /**
     * Sent right before every scene unlock on GMS v272, always with 700; 271.5 0x14385dd30 case 0x1c keeps it on
     * the local user.
     */
    public static InGameDirectionEvent sceneEnd() {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.Unk22);
        igdr.arg1 = SCENE_END_VALUE;
        return igdr;
    }

    public static InGameDirectionEvent vansheeMode(boolean vansheeMode) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.VansheeMode);

        igdr.arg1 = vansheeMode ? 1 : 0;

        return igdr;
    }

    public static InGameDirectionEvent faceOff(int faceItemID) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.FaceOff);

        igdr.arg1 = faceItemID;

        return igdr;
    }

    public static InGameDirectionEvent monologue(String msg, boolean isEnd) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.Monologue);

        igdr.str = msg;
        igdr.arg1 = isEnd ? 1 : 0;

        return igdr;
    }

    public static InGameDirectionEvent monologueScroll(String msg, boolean stayModal, short align, int updateSpeedTime,
                                                       int decTic) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.MonologueScroll);

        igdr.str = msg;
        igdr.arg1 = stayModal ? 1 : 0;
        igdr.arg2 = align;
        igdr.arg3 = updateSpeedTime;
        igdr.arg4 = decTic;

        return igdr;
    }

    public static InGameDirectionEvent avatarLookSet(int[] equipIDs) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.AvatarLookSet);

        igdr.arr = equipIDs;

        return igdr;
    }

    public static InGameDirectionEvent removeAdditionalEffect() {
        return new InGameDirectionEvent(InGameDirectionEventType.RemoveAdditionalEffect);
    }

    public static InGameDirectionEvent forcedMove(boolean left, int distance) {
        return forcedMove(left, distance, false);
    }

    public static InGameDirectionEvent forcedMove(boolean left, int distance, boolean answerWhenDone) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.ForcedMove);

        igdr.arg1 = left ? 1 : 2; // left = 1, right = 2
        igdr.arg2 = distance;
        igdr.arg3 = answerWhenDone ? 1 : 0;

        return igdr;
    }

    public static InGameDirectionEvent forcedFlip(boolean left) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.ForcedFlip);

        igdr.arg1 = left ? -1 : 1; // left = -1, right = 1

        return igdr;
    }

    public static InGameDirectionEvent inputUI(int idx) {
        InGameDirectionEvent igdr = new InGameDirectionEvent(InGameDirectionEventType.ForcedAction);

        igdr.arg1 = idx;

        return igdr;
    }


}
