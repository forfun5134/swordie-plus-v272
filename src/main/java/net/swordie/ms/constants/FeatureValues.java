package net.swordie.ms.constants;

import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.constants.ServerFeatures.Type;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public final class FeatureValues {
    private final Map<Feature, Object> values;

    public FeatureValues(Map<Feature, Object> values) {
        Map<Feature, Object> copy = new EnumMap<>(Feature.class);
        for (Map.Entry<Feature, Object> entry : values.entrySet()) {
            Feature feature = entry.getKey();
            Object value = entry.getValue();
            if (feature == null || feature.getScope() != Scope.WORLD) {
                throw new IllegalArgumentException("World settings cannot contain " + feature);
            }
            if (value == null || !value.equals(feature.parse(feature.format(value)))) {
                throw new IllegalArgumentException("Invalid world setting " + feature.getKey());
            }
            copy.put(feature, value);
        }
        for (Feature feature : Feature.values()) {
            if (feature.getScope() == Scope.WORLD && !copy.containsKey(feature)) {
                throw new IllegalArgumentException("Missing world setting " + feature.getKey());
            }
        }
        this.values = Collections.unmodifiableMap(copy);
    }

    public Object get(Feature feature) {
        if (feature == null || feature.getScope() != Scope.WORLD) {
            throw new IllegalArgumentException("World settings cannot read " + feature);
        }
        return values.get(feature);
    }

    public boolean on(Feature feature) {
        return Boolean.TRUE.equals(get(feature));
    }

    public int getInt(Feature feature) {
        return get(feature) instanceof Integer value ? value : 0;
    }

    public String choice(Feature feature) {
        Object value = get(feature);
        return feature.getType() == Type.CHOICE && value instanceof String choice ? choice : "";
    }

    public Map<Feature, Object> values() {
        return values;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FeatureValues other && values.equals(other.values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    @Override
    public String toString() {
        return values.toString();
    }
}
