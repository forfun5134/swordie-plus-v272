package net.swordie.ms.enums

/**
 * The stage of a boss intro's Skip window (Out BOSS_INTRO_SKIP_BUTTON).
 */
enum class BossIntroSkipStage(private val v: Int) {

    SHOW(1),
    ARMED(2),
    CLOSE(3);

    fun getVal(): Int = v
}
