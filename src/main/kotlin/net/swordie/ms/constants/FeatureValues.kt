package net.swordie.ms.constants

import net.swordie.ms.constants.ServerFeatures.Feature
import net.swordie.ms.constants.ServerFeatures.Scope
import net.swordie.ms.constants.ServerFeatures.Type
import java.util.Collections
import java.util.EnumMap

/** The settings of one world, as a complete and validated set: every world-wide setting must be present. */
class FeatureValues(values: Map<Feature, Any>) {

    private val values: Map<Feature, Any>

    init {
        val copy = EnumMap<Feature, Any>(Feature::class.java)
        for ((feature, value) in values) {
            require(feature.scope == Scope.WORLD) { "World settings cannot contain $feature" }
            require(value == feature.parse(feature.format(value))) { "Invalid world setting ${feature.key}" }
            copy[feature] = value
        }
        for (feature in Feature.entries) {
            require(feature.scope != Scope.WORLD || copy.containsKey(feature)) {
                "Missing world setting ${feature.key}"
            }
        }
        this.values = Collections.unmodifiableMap(copy)
    }

    fun get(feature: Feature?): Any? {
        require(feature != null && feature.scope == Scope.WORLD) { "World settings cannot read $feature" }
        return values[feature]
    }

    fun on(feature: Feature): Boolean = get(feature) == true

    fun getInt(feature: Feature): Int = (get(feature) as? Int) ?: 0

    fun choice(feature: Feature): String {
        val value = get(feature)
        return if (feature.type == Type.CHOICE && value is String) value else ""
    }

    fun values(): Map<Feature, Any> = values

    override fun equals(other: Any?): Boolean = other is FeatureValues && values == other.values

    override fun hashCode(): Int = values.hashCode()

    override fun toString(): String = values.toString()
}
