package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.constants.ServerFeatures.Type;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.settings.UserPresetStore;
import net.swordie.ms.world.settings.UserPresetStore.UserPreset;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The presets a world lists: the built-in ones from the code, then the ones the server's admins saved. A preset holds
 * world settings only (never a shared setting or the world's name, type or flags), and applying one only fills the
 * launcher's form: the world's normal save checks and writes it.
 */
final class UserPresets {

    static final String NAME = "name";

    /** Why a key of a saved preset isn't filled in when it is applied. */
    enum Skip {
        /** no setting has the key any more */
        UNKNOWN_SETTING,
        /** the key is now a setting every world shares, which a preset doesn't hold */
        SHARED_SETTING,
        /** the setting no longer takes the saved value */
        INVALID_VALUE
    }

    /** What applying a preset fills in, as the world save takes the values, and the keys it leaves out. */
    record Applied(Map<String, String> values, List<Map<String, Object>> skipped) {
    }

    private UserPresets() {
    }

    /**
     * Built-in and saved presets both apply through here: each world setting the type uses, its value checked as a
     * world save checks it. A setting the type has no use for is left out quietly (the world keeps it); a key that
     * is no setting or whose value isn't allowed any more is left out and listed.
     */
    static Applied applied(Map<String, String> texts, WorldType type, boolean sharedAllowed) {
        Map<String, String> values = new LinkedHashMap<>();
        List<Map<String, Object>> skipped = new ArrayList<>();
        texts.forEach((key, text) -> {
            Feature f = Feature.getByKey(key);
            if (f == null) {
                skipped.add(skip(key, Skip.UNKNOWN_SETTING, text));
            } else if (f.getScope() != Scope.WORLD) {
                if (!sharedAllowed) {
                    skipped.add(skip(key, Skip.SHARED_SETTING, text));
                }
            } else if (!f.isApplicableTo(type)) {
                return;
            } else if (text == null || f.parse(text) == null) {
                skipped.add(skip(key, Skip.INVALID_VALUE, text));
            } else {
                values.put(key, text);
            }
        });
        return new Applied(values, skipped);
    }

    /** @return the built-in presets a world of this type lists: the Heroic one only on a Heroic world */
    static List<Map<String, Object>> builtIn(WorldType type) {
        List<Map<String, Object>> presets = new ArrayList<>();
        for (Preset p : Preset.values()) {
            if (p == Preset.HEROIC && !type.isHeroic()) {
                continue;
            }
            Applied applied = applied(p.getValueTexts(), type, true);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put(NAME, p.getName());
            m.put("description", p.getDescription());
            m.put("user", false);
            m.put("values", applied.values()); // as the PUT takes them: "1"/"0", a number or a choice
            m.put("skipped", applied.skipped());
            presets.add(m);
        }
        return presets;
    }

    /** @return a saved preset as a world of this type lists it */
    static Map<String, Object> row(UserPreset p, WorldType type) {
        Applied applied = applied(p.values(), type, false);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.id());
        m.put(NAME, p.name());
        m.put("user", true);
        m.put("worldType", WorldConfig.typeName(p.worldType()));
        m.put("createdBy", p.createdBy());
        m.put("createdAt", p.createdAt() == null ? null : p.createdAt().toString());
        m.put("updatedAt", p.updatedAt() == null ? null : p.updatedAt().toString());
        m.put("values", applied.values());
        m.put("skipped", applied.skipped());
        return m;
    }

    private static Map<String, Object> skip(String key, Skip reason, String text) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("reason", reason.name());
        m.put("value", text);
        return m;
    }

    /**
     * What a new or overwritten preset holds: every world setting at the world's saved value, or at the value sent
     * for it (the launcher's form, saved or not), in the text form a world save takes.
     */
    static Map<String, String> held(Profile current, Map<Feature, Object> sent) {
        Map<String, String> res = new LinkedHashMap<>();
        for (Feature f : SettingsViews.ordered()) {
            if (f.getScope() != Scope.WORLD || f.getType() == Type.ZONE) {
                continue;
            }
            Object value = sent.containsKey(f) ? sent.get(f) : current.saved().get(f);
            res.put(f.getKey(), f.format(value));
        }
        return res;
    }

    /**
     * @return the name trimmed: 1 to {@link UserPresetStore#MAX_NAME_LENGTH} characters, no control characters
     * @throws BadRequestException naming what is wrong with it
     */
    static String validName(Object raw) {
        if (!(raw instanceof String text)) {
            throw new BadRequestException("A preset needs a name.");
        }
        String name = text.trim();
        if (name.isEmpty()) {
            throw new BadRequestException("A preset needs a name.");
        }
        if (name.codePointCount(0, name.length()) > UserPresetStore.MAX_NAME_LENGTH) {
            throw new BadRequestException("A preset's name is at most " + UserPresetStore.MAX_NAME_LENGTH
                    + " characters.");
        }
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            throw new BadRequestException("A preset's name can't hold control characters such as tabs or line breaks.");
        }
        return name;
    }

    /** @return the built-in preset with this name, case aside; null when it is no built-in's */
    static Preset builtInNamed(String name) {
        for (Preset p : Preset.values()) {
            if (p.getName().equalsIgnoreCase(name)) {
                return p;
            }
        }
        return null;
    }

    /** @return the body's name part, null when it was left out */
    static Object namePart(JSONObject body) {
        Object name = body.opt(NAME);
        return JSONObject.NULL.equals(name) ? null : name;
    }
}
