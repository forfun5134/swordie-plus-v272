package net.swordie.ms.life.movement

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.Life
import net.swordie.ms.util.Position

/**
 * Created on 1/2/2018.
 * These classes + children/parents are basically the same as Mushy, credits to @MaxCloud.
 */
interface Movement {
    fun encode(outPacket: OutPacket)
    fun getPosition(): Position?

    fun getCommand(): Byte

    fun getMoveAction(): Byte

    fun getForcedStop(): Byte

    fun getStat(): Byte

    fun getFh(): Short

    fun getFootStart(): Short

    fun getIdk(): Int

    fun getAttackAction(): Short

    fun getVPosition(): Position?

    fun getOffset(): Position?

    fun applyTo(chr: Char)

    fun applyTo(life: Life)
}
