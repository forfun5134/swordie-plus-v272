package net.swordie.ms.client.jobs.resistance

/** A jaguar the Wild Hunter can ride, and the bit that unlocks it. */
enum class JaguarFlag(private val id: Int, private val flag: Int) {
    Grey(0, 0x0),
    Yellow(1, 0x0),
    Red(2, 0x0),
    Purple(3, 0x0),
    Blue(4, 0x0),

    Jaira(5, 0x1),
    SnowWhite(6, 0x2),
    Crimson(8, 0x4),
    Onyx(7, 0x8);

    fun getId(): Int = id

    fun getFlag(): Int = flag

    companion object {
        /** @return the jaguar with this id, or null */
        @JvmStatic
        fun getById(id: Int): JaguarFlag? = entries.firstOrNull { it.getId() == id }
    }
}
