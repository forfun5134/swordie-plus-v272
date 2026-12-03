package net.swordie.ms.life.mob

/**
 * An animation the client plays on a mob (MOB_EFFECTS): repeat times, -1 until the mob leaves, with a sound when one
 * is named.
 */
@JvmRecord
data class MobEffect(val path: String?, val repeat: Int, val sound: String?)
