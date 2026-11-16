package net.swordie.webapi.routes;

import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Category;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.constants.ServerFeatures.Type;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.constants.ServerRates.Rate;
import net.swordie.ms.world.settings.WorldFeatureService.ApplyStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The rows every settings answer is built from, so each route shows a setting the same way. */
final class SettingsViews {

    private SettingsViews() {
    }

    /** @return a scope as requests name it: world or server */
    static String scopeName(Scope scope) {
        return scope.name().toLowerCase(Locale.ROOT);
    }

    /** @return every setting, grouped in the categories' display order, each group in declaration order */
    static List<Feature> ordered() {
        List<Feature> ordered = new ArrayList<>(List.of(Feature.values()));
        ordered.sort(Comparator.comparingInt(f -> f.getCategory().ordinal()));
        return ordered;
    }

    static List<String> categories() {
        List<String> categories = new ArrayList<>();
        for (Category c : Category.values()) {
            categories.add(c.name());
        }
        return categories;
    }

    /** @return the saved rows no shared setting uses: unknown keys, and the world settings from before the upgrade */
    static Map<String, String> unused(Map<String, String> raw) {
        Map<String, String> unused = new LinkedHashMap<>(raw);
        for (Feature f : Feature.values()) {
            if (f.getScope() == Scope.SERVER) {
                unused.remove(f.getKey());
            }
        }
        return unused;
    }

    static Map<String, Object> row(Feature f, Object initial, Object saved, boolean savedRow, boolean invalid,
                                   Object active, boolean applicable) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("key", f.getKey());
        r.put("scope", scopeName(f.getScope()));
        r.put("category", f.getCategory().name());
        r.put("categoryLabel", f.getCategory().getLabel());
        r.put("label", f.getLabel());
        r.put("description", f.getDescription());
        r.put("type", f.getType().name());
        if (f.getType() == Type.INT) {
            r.put("min", f.getMin());
            r.put("max", f.getMax());
        }
        if (f.getType() == Type.CHOICE || f.getType() == Type.ZONE) {
            r.put("choices", f.getChoices());
            if (!f.getChoiceLabels().isEmpty()) {
                r.put("choiceLabels", f.getChoiceLabels());
            }
        }
        r.put("default", initial);
        r.put("vanilla", f.getVanillaValue()); // the official servers' value; null: no official equivalent
        r.put("saved", saved);
        r.put("savedRow", savedRow);
        r.put("invalid", invalid);
        r.put("active", active);
        r.put("restartRequired", f.isRestartRequired());
        r.put("applicable", applicable);
        return r;
    }

    /** A shared setting: a missing or invalid row means the default, which the next start uses. */
    static Map<String, Object> serverRow(Feature f, String text) {
        return row(f, f.getDefaultValue(), SettingsWrites.sharedSaved(f, text), text != null,
                text != null && f.parse(text) == null, ServerFeatures.get(f), true);
    }

    /** The settings every world shares; status SAVED_NOT_APPLIED after a save whose reload failed. */
    static Map<String, Object> serverView(Map<String, String> raw, String message, boolean reloadFailed) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Feature f : ordered()) {
            if (f.getScope() == Scope.SERVER) {
                rows.add(serverRow(f, raw.get(f.getKey())));
            }
        }
        boolean pendingRestart = !SettingsWrites.nextStart(SettingsWrites.sharedSaved(raw), ServerFeatures::get)
                .isEmpty();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("scope", scopeName(Scope.SERVER));
        res.put("applicationStatus", (reloadFailed ? ApplyStatus.SAVED_NOT_APPLIED
                : pendingRestart ? ApplyStatus.PENDING_RESTART : ApplyStatus.APPLIED).name());
        if (message != null) {
            res.put("message", message);
        }
        res.put("categories", categories());
        res.put("features", rows);
        res.put("unused", unused(raw));
        res.put("presets", List.of());
        return res;
    }

    /** Every rate as the Game page lists it: in effect now, saved for the next start, its default and range. */
    static List<Map<String, Object>> rateRows(Map<Rate, Double> saved) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Rate rate : Rate.values()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("key", rate.getKey());
            r.put("label", rate.getLabel());
            r.put("description", rate.getDescription());
            r.put("active", ServerRates.get(rate));
            r.put("saved", saved.getOrDefault(rate, rate.getDefaultValue()));
            r.put("default", rate.getDefaultValue());
            r.put("min", rate.getMin());
            r.put("max", rate.getMax());
            r.put("decimal", rate.isDecimal());
            list.add(r);
        }
        return list;
    }

    /** @return PENDING_RESTART while a saved rate differs from the one in effect, else APPLIED */
    static ApplyStatus ratesStatus(Map<Rate, Double> saved) {
        for (Rate rate : Rate.values()) {
            if (saved.getOrDefault(rate, rate.getDefaultValue()) != ServerRates.get(rate)) {
                return ApplyStatus.PENDING_RESTART;
            }
        }
        return ApplyStatus.APPLIED;
    }
}
