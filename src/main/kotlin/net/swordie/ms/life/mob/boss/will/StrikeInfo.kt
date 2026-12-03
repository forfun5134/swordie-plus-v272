package net.swordie.ms.life.mob.boss.will

import net.swordie.ms.util.Position

/** One of Will's leg strikes: its id, how late it lands, and where. */
class StrikeInfo(@JvmField protected val id: Int, @JvmField protected val delayMs: Int, @JvmField protected val pos: Position)
