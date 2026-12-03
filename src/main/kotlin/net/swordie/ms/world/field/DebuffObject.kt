package net.swordie.ms.world.field

import net.swordie.ms.enums.DebuffObjectType

class DebuffObject(
    private var enabled: Boolean,
    private var id: Int,
    private var debuffObjectType: DebuffObjectType?,
    private var name: String?,
    private var effectPath: String?,
) {
    fun getName(): String? = name

    fun setName(name: String?) {
        this.name = name
    }

    fun getEffectPath(): String? = effectPath

    fun setEffectPath(effectPath: String?) {
        this.effectPath = effectPath
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun isEnabled(): Boolean = enabled

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    fun getDebuffObjectType(): DebuffObjectType? = debuffObjectType

    fun setDebuffObjectType(debuffObjectType: DebuffObjectType?) {
        this.debuffObjectType = debuffObjectType
    }
}
