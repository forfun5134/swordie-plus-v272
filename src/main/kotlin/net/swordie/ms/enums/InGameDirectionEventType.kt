package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 8/31/2018.
 */
enum class InGameDirectionEventType(
    internal var v: Int
) {

    ForcedAction(0),
    ClearForcedAction(1),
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
    Face(18),
    Narration(31),
    Skipped(37),
    RemoveAdditionalEffect(20),
    RemoveAdditionalEffect_2(21),
    SceneAlpha(22),
    ForcedMove(23),
    ForcedFlip(24),
    ActionHold(19),
    InputUI(25),
    CloseUI(27),
    Monologue_2(41),
    Unk22(28),
    BossGuide(40);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(value: Byte): InGameDirectionEventType? = values().firstOrNull { it.v == value.toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt().toInt() }
    }
}
