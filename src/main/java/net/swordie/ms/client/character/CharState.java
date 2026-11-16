package net.swordie.ms.client.character;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BinaryOperator;
import java.util.function.Supplier;

/**
 * State a system keeps for one character, under a key the system declares (its value type stays the system's own).
 * {@link Char#getSession()} lives as long as the character's Char: a login, or until a channel change.
 * {@link #kept(int)} lives as long as the server, across the character's logins (notice and use throttles).
 */
public final class CharState {

    public static final class Key<T> {
        private Key() {
        }
    }

    public static <T> Key<T> key() {
        return new Key<>();
    }

    private final Map<Key<?>, Object> values = new ConcurrentHashMap<>();

    /** The state kept for a character id until the server stops, whichever Char it is logged in as. */
    public static CharState kept(int charId) {
        return Char.keptState(charId);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Key<T> key) {
        return (T) values.get(key);
    }

    @SuppressWarnings("unchecked")
    public <T> T getOrDefault(Key<T> key, T fallback) {
        return (T) values.getOrDefault(key, fallback);
    }

    public <T> void put(Key<T> key, T value) {
        values.put(key, value);
    }

    /** @return the value it replaced, or null */
    @SuppressWarnings("unchecked")
    public <T> T replace(Key<T> key, T value) {
        return (T) values.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public <T> T remove(Key<T> key) {
        return (T) values.remove(key);
    }

    public boolean has(Key<?> key) {
        return values.containsKey(key);
    }

    /** Removes the value only while it is still this one. */
    public <T> boolean remove(Key<T> key, T value) {
        return values.remove(key, value);
    }

    @SuppressWarnings("unchecked")
    public <T> T computeIfAbsent(Key<T> key, Supplier<T> value) {
        return (T) values.computeIfAbsent(key, k -> value.get());
    }

    @SuppressWarnings("unchecked")
    public <T> T merge(Key<T> key, T value, BinaryOperator<T> remapping) {
        return (T) values.merge(key, value, (a, b) -> remapping.apply((T) a, (T) b));
    }
}
