package net.swordie.ms.life.mob.boss.lucid

/** Lucid's scripted skills, as the boss script names them. */
enum class LucidSkillType(private val v: Int) {
    FlowerTrap1(1),
    FlowerTrap2(2),
    FlowerTrap3(3),
    FairyDust(4),
    LaserRain(5),
    Teleport(6),
    Dragon(7),
    Rush(8),
    WelcomeBarrage(9),
    FairyDust2(10),
    TeleportEasy(11),
    DreamBubble(12);

    fun getVal(): Int = v

    companion object {
        /** @return the skill with this value, or null */
        @JvmStatic
        fun getSkillByVal(`val`: Int): LucidSkillType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
