package net.swordie.ms.connection.packet.field.kaling

/** KALING_SPRING_RESULT types (CField_KalingQiongqi, client 0x142a08a20). */
enum class QiongqiResultType(private val v: Int) {
    DisturbanceTimer(0);

    fun getVal(): Int = v
}
