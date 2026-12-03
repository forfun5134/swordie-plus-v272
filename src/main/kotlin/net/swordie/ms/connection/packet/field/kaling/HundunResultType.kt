package net.swordie.ms.connection.packet.field.kaling

/** KALING_HUNDUN_FIELD types (CField_KalingHundun, client 0x142a08ff0). */
enum class HundunResultType(private val v: Int) {
    Bar(2),
    Animation(4),
    AmplifyTimer(5),
    BarValue(6),
    Init(7);

    fun getVal(): Int = v
}
