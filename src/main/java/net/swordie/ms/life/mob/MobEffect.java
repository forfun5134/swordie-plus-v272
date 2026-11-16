package net.swordie.ms.life.mob;

/**
 * An animation the client plays on a mob (MOB_EFFECTS): repeat times, -1 until the mob leaves, with a sound when
 * one is named.
 */
public record MobEffect(String path, int repeat, String sound) {
}
