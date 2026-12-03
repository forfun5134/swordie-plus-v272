package net.swordie.ms.enums

enum class SendTypeFromClient(
    internal var v: Int
) {

    CameraResult(0),
    CameraStart(1),
    StarPlanetEnterLeave(2),
    StarPlanetUserInfoBTEXPBuff(3),
    SpinOffDungeonRequest(4),
    SpinOffReset(5),
    ItemCollectionFAQ(6),
    ScriptRunRectEvent(7),
    BingsooEventFAQ(8),
    UrusResultUIClose(9),
    MiniGamePinballExit(10),
    MonsterCollectionFAQ(11),
    PlatformerStageExit(12),
    DamageSkinSaveFAQ(13);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(value: Int): SendTypeFromClient? = values().firstOrNull { it.v == value }
    }
}
