package net.swordie.ms.life.movement

import net.swordie.ms.util.Position

/**
 * Created on 1/2/2018.
 * These classes + children/parents are basically the same as Mushy, credits to @MaxCloud.
 */
abstract class MovementBase : Movement {

    /**
     * The Java subclasses assign these fields directly (`this.command = command`,
     * `position = new Position(...)`), so they have to stay real fields rather than
     * Kotlin properties with accessors: @JvmField keeps the same field, and the
     * accessors the Movement interface requires are written out below.
     */
    @JvmField
    protected var command: Byte = 0

    @JvmField
    protected var moveAction: Byte = 0

    @JvmField
    protected var forcedStop: Byte = 0

    @JvmField
    protected var stat: Byte = 0

    @JvmField
    protected var tailByte: Byte = 0

    @JvmField
    protected var fh: Short = 0

    @JvmField
    protected var footStart: Short = 0

    @JvmField
    protected var elapse: Short = 0

    @JvmField
    protected var attackAction: Short = 0

    @JvmField
    protected var position: Position? = null

    @JvmField
    protected var vPosition: Position? = null

    @JvmField
    protected var offset: Position? = null

    @JvmField
    protected var idk: Int = 0

    override fun getCommand(): Byte = command

    fun setCommand(command: Byte) {
        this.command = command
    }

    override fun getMoveAction(): Byte = moveAction

    fun setMoveAction(moveAction: Byte) {
        this.moveAction = moveAction
    }

    override fun getForcedStop(): Byte = forcedStop

    fun setForcedStop(forcedStop: Byte) {
        this.forcedStop = forcedStop
    }

    override fun getStat(): Byte = stat

    fun setStat(stat: Byte) {
        this.stat = stat
    }

    override fun getFh(): Short = fh

    fun setFh(fh: Short) {
        this.fh = fh
    }

    override fun getFootStart(): Short = footStart

    fun setFhFootStart(footStart: Short) {
        this.footStart = footStart
    }

    fun getElapse(): Short = elapse

    fun setElapse(elapse: Short) {
        this.elapse = elapse
    }

    override fun getPosition(): Position? = position

    fun setPosition(position: Position?) {
        this.position = position
    }

    override fun getVPosition(): Position? = vPosition

    fun setVPosition(vPosition: Position?) {
        this.vPosition = vPosition
    }

    override fun getOffset(): Position? = offset

    fun setOffset(offset: Position?) {
        this.offset = offset
    }

    override fun getIdk(): Int = idk

    fun setIdk(idk: Int) {
        this.idk = idk
    }

    fun setAttackAction(attackAction: Short) {
        this.attackAction = attackAction
    }

    override fun getAttackAction(): Short = attackAction
}
