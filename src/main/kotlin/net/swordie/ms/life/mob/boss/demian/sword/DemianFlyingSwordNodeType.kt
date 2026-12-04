package net.swordie.ms.life.mob.boss.demian.sword

/** What a flying sword node does: bounce along its path, or aim at a player. */
enum class DemianFlyingSwordNodeType(private val v: Byte) {
    Bouncing(1),
    Targeting(2);

    fun getVal(): Byte = v
}
