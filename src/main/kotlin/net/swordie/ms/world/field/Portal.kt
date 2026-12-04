package net.swordie.ms.world.field

import net.swordie.ms.world.field.PortalType

class Portal {

    private var type: PortalType? = null
    private var name: String = ""
    private var targetMapId: Int = 0
    private var targetPortalName: String = ""
    private var x: Int = 0
    private var y: Int = 0
    private var horizontalImpact: Int = 0
    private var verticalImpact: Int = 0
    private var script: String = ""
    private var onlyOnce: Boolean = false
    private var hideTooltip: Boolean = false
    private var enabled: Boolean = false
    private var delay: Int = 0
    private var id: Int = 0

    constructor(
        id: Int, type: PortalType?, name: String, targetMapId: Int, targetPortalName: String, x: Int, y: Int,
        horizontalImpact: Int, verticalImpact: Int, script: String, onlyOnce: Boolean, hideTooltip: Boolean,
        delay: Int,
    ) {
        this.id = id
        this.type = type
        this.name = name
        this.targetMapId = targetMapId
        this.targetPortalName = targetPortalName
        this.x = x
        this.y = y
        this.horizontalImpact = horizontalImpact
        this.verticalImpact = verticalImpact
        this.script = script
        this.onlyOnce = onlyOnce
        this.hideTooltip = hideTooltip
        this.delay = delay
        this.enabled = type != PortalType.PortalChangable && type != PortalType.PortalChangableInvisible
    }

    constructor(id: Int) {
        this.id = id
    }

    fun getType(): PortalType? = type

    fun setType(type: PortalType?) {
        this.type = type
    }

    fun getName(): String = name

    fun setName(name: String) {
        this.name = name
    }

    fun getTargetMapId(): Int = targetMapId

    fun setTargetMapId(targetMapId: Int) {
        this.targetMapId = targetMapId
    }

    fun getTargetPortalName(): String = targetPortalName

    fun setTargetPortalName(targetPortalName: String) {
        this.targetPortalName = targetPortalName
    }

    fun getX(): Int = x

    fun setX(x: Int) {
        this.x = x
    }

    fun getY(): Int = y

    fun setY(y: Int) {
        this.y = y
    }

    fun getHorizontalImpact(): Int = horizontalImpact

    fun setHorizontalImpact(horizontalImpact: Int) {
        this.horizontalImpact = horizontalImpact
    }

    fun getVerticalImpact(): Int = verticalImpact

    fun setVerticalImpact(verticalImpact: Int) {
        this.verticalImpact = verticalImpact
    }

    fun getScript(): String = script

    fun setScript(script: String) {
        this.script = script
    }

    fun isOnlyOnce(): Boolean = onlyOnce

    fun setOnlyOnce(onlyOnce: Boolean) {
        this.onlyOnce = onlyOnce
    }

    fun isHideTooltip(): Boolean = hideTooltip

    fun setHideTooltip(hideTooltip: Boolean) {
        this.hideTooltip = hideTooltip
    }

    fun getDelay(): Int = delay

    fun setDelay(delay: Int) {
        this.delay = delay
    }

    /** Not isEnabled(): the original spells this getter out, so Java callers use getEnabled(). */
    fun getEnabled(): Boolean = enabled

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    fun getId(): Int = id

    fun deepCopy(): Portal {
        return Portal(
            getId(), getType(), getName(), getTargetMapId(), getTargetPortalName(), getX(), getY(),
            getHorizontalImpact(), getVerticalImpact(), getScript(), isOnlyOnce(), isHideTooltip(), getDelay()
        )
    }

    override fun toString(): String =
        "Portal{" +
            "name='" + name + '\'' +
            ", targetPortalName='" + targetPortalName + '\'' +
            ", script='" + script + '\'' +
            '}'
}
