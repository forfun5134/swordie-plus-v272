package net.swordie.ms.world.gach.result

/** Which gachapon dialog the client opens. */
enum class GachaponDlgType(private val type: Int) {
    TOWN(0),

    // 1 is same as town dlg but can't click on the start.
    NEBULITE(2),
    CHAIR(3),
    MOUNT(4),
    SPECIAL(5); // or you can call it powergach

    fun getType(): Int = type
}
