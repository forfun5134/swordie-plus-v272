package net.swordie.ms.connection.packet.field.kaling

/** KALING_FIELD_RESULT types (CField_Kaling, client 0x14245ed00). */
enum class KalingResultType(private val v: Int) {
    Willpower(0),
    Seasons(1);

    fun getVal(): Int = v
}
