package net.swordie.ms.world.events;

import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.events.TeraBlinkSummons.Stats;
import net.swordie.ms.world.events.RunRewards.RewardValue;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;

/** What an admin changed for one run: rule values, dialogue lines, the Tera Blink summon table and reward slots. */
public final class RunOverrides {
    public static final RunOverrides EMPTY = new RunOverrides(Map.of(), Map.of(), null, Map.of());
    private static final String DIALOGUE_KEY_SEPARATOR = ":";

    private final Map<String, String> rules;
    private final Map<String, List<String>> dialogue;
    private final NavigableMap<Integer, Stats> summons;
    private final Map<String, RewardValue> rewards;

    private RunOverrides(Map<String, String> rules, Map<String, List<String>> dialogue, NavigableMap<Integer, Stats> summons,
                         Map<String, RewardValue> rewards) {
        this.rules = rules;
        this.dialogue = dialogue;
        this.summons = summons;
        this.rewards = rewards;
    }

    /** @param summons the replacement summon table, or null when it is not overridden */
    public static RunOverrides of(Map<String, String> rules, Map<String, List<String>> dialogue, NavigableMap<Integer, Stats> summons) {
        return of(rules, dialogue, summons, Map.of());
    }

    /** @param rewards the replaced reward slots, by {@link RunRewards#key} */
    public static RunOverrides of(Map<String, String> rules, Map<String, List<String>> dialogue, NavigableMap<Integer, Stats> summons,
                                  Map<String, RewardValue> rewards) {
        Map<String, List<String>> lines = new HashMap<>();
        dialogue.forEach((moment, text) -> lines.put(moment, List.copyOf(text)));
        return new RunOverrides(Map.copyOf(rules), Map.copyOf(lines),
                summons == null ? null : Collections.unmodifiableNavigableMap(new TreeMap<>(summons)), Map.copyOf(rewards));
    }

    public Optional<String> rule(String key) {
        return Optional.ofNullable(rules.get(key));
    }

    public Optional<List<String>> dialogue(int mission, String moment) {
        return Optional.ofNullable(dialogue.get(mission + DIALOGUE_KEY_SEPARATOR + moment));
    }

    public Optional<NavigableMap<Integer, Stats>> summons() {
        return Optional.ofNullable(summons);
    }

    public Map<String, RewardValue> rewards() {
        return rewards;
    }

    public Optional<RewardValue> reward(Kind kind, int level, int slot) {
        return Optional.ofNullable(rewards.get(RunRewards.key(kind, level, slot)));
    }

    public Optional<RewardValue> reward(String key) {
        return Optional.ofNullable(rewards.get(key));
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    public int size() {
        return rules.size() + dialogue.size() + (summons == null ? 0 : 1) + rewards.size();
    }
}
