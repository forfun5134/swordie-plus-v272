package net.swordie.ms.connection.packet.field.kaling

/** KALING_SEASON_PICK types (Kaling's Four Seasons hub, client 0x142a115a0). */
enum class SeasonPickType(private val v: Int) {
    Init(0),
    Member(1),
    Choice(3),
    Ready(4),
    Leave(5);

    fun getVal(): Int = v
}
