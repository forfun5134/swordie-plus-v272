package net.swordie.ms.enums

enum class InGameDirectionAsk(private val v: Int) {

    NOT(0),
    DELAY(1),
    PATTERN_INPUT_REQUEST(2),
    CAMERA_MOVE_TIME(3),
    BOSS_GUIDE(4); // a boss guide page closed (or already seen); two ints follow

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): InGameDirectionAsk? = if (`val` >= 0 && `val` < values().size) values()[`val`] else null
    }

}
