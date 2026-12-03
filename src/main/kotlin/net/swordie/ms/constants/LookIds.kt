package net.swordie.ms.constants

/** Face and hair id ranges, as Character.wz/Face and Character.wz/Hair hold them. */
object LookIds {

    private const val RANGE = 10_000

    @JvmStatic
    fun isFace(itemId: Int): Boolean {
        val range = itemId / RANGE
        return range == 2 || range == 5 || range == 8
    }

    @JvmStatic
    fun isHair(itemId: Int): Boolean {
        val range = itemId / RANGE
        return range == 3 || range == 4 || range == 6 || range == 7
    }
}
