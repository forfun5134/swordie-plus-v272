package net.swordie.ms.enums;

import net.swordie.ms.util.Util;

/**
 * @author Sjonnie
 * Created on 8/31/2018.
 */
// v265.3 values (client switch at 0x143255eb0)
public enum InGameDirectionEventType {
    ForcedAction(0),
    ClearForcedAction(1), // v271: no body
    Delay(2),
    EffectPlay(3),
    ForcedInput(4),
    PatternInputRequest(5),
    CameraMove(7),
    CameraOnCharacter(8),
    CameraZoom(9),
    CameraReleaseFromUserPoint(11),
    Unk9(10),
    VansheeMode(13),
    FaceOff(14),
    Monologue(15),
    MonologueScroll(16),
    AvatarLookSet(17),
    Face(18), // v271: str expression, 4 duration
    Narration(31), // v271: str text, 1 clear, 4, 4, 4 offset y, 4 fade, 4 align, str back color
    Skipped(37), // v271: 1, 1, 1 (GMS: zeros); the skip's first answer
    RemoveAdditionalEffect(20),
    RemoveAdditionalEffect_2(21),
    SceneAlpha(22), // 271.5 0x14385dd40 case 0x16: 1 use the alpha, 4 time, 4 alpha (0x1450ed6d0 caps it at 255)
    ForcedMove(23), // v271: 23 reads 4 dir 4 speed 1
    ForcedFlip(24), // v271: 24 reads 4
    ActionHold(19), // v271 client 0x141eac750: 4 on
    InputUI(25),
    CloseUI(27), // v271: 27 closes UI 0xf3, reads nothing (26 is a new 1 [4])
    Monologue_2(41), // v271: 41 reads str 1 1
    Unk22(28), // v271: 28 reads 4
    BossGuide(40), // v271 0x14385dd30 case 0x28: str key; a boss guide page the character hasn't seen is shown (the client keeps what was seen) and answered when closed (60 s at most), a seen one at once (answer type 4)
    ;

    private int val;

    InGameDirectionEventType(int val) {
        this.val = val;
    }

    public static InGameDirectionEventType getByVal(byte val) {
        return Util.findWithPred(values(), v -> v.getVal() == val);
    }

    public int getVal() {
        return val;
    }
}
