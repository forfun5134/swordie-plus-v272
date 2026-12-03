package net.swordie.ms.world.gach.result

/** What a gachapon spin answers with. */
enum class GachaponResult(private val v: Int) {
    SUCCESS(0),
    EXIT(1),
    ERROR(3);

    fun getValue(): Int = v

    companion object {
        /** @return the result with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): GachaponResult? = entries.firstOrNull { it.getValue() == `val` }
    }
}
