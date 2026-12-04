package net.swordie.ms.enums

/**
 * Created by Asura on 28-8-2018.
 */
enum class SceneType(private val v: Int) {

    FieldEffect(0),
    Warp(2),
    playBGM(5),
    unknown(6),
    // more but unknown as of now.
    ;

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): SceneType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
