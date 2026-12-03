package net.swordie.ms.life.mob.boss.will

import net.swordie.ms.util.Rect

/** One of Will's destroy-dimension halves: the blue side, and the rect it covers. */
class DestroyDimensionInfo(@JvmField protected val blueDimension: Boolean, @JvmField protected val rect: Rect)
