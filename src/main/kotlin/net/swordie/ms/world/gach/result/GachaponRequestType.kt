package net.swordie.ms.world.gach.result

/** The first byte of GACHAPON_REQUEST. */
enum class GachaponRequestType(private val v: Int) {
    SPIN(0),
    CLOSE(1),
    OPEN_FROM_TICKET(3);

    fun getValue(): Int = v

    companion object {
        /** @return the request with this value, or null */
        @JvmStatic
        fun getByValue(value: Int): GachaponRequestType? = entries.firstOrNull { it.getValue() == value }
    }
}
