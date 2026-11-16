package net.swordie.ms.client.jobs.legend;

/**
 * Fox God Flash's Foxlights: the client fires them by itself while its ElementalFocus stat has activation time left.
 * The server keeps that time: it starts at the cast, an attack that lands adds to it (at most once per gap, a
 * limited number of times), and it runs out.
 */
final class Foxlights {

    private static final long NEVER = Long.MIN_VALUE / 2;

    private long activeUntil;
    private long lastExtendAt = NEVER;
    private int extendsLeft;

    /** A new cast: {@code activeMs} of Foxlights, extendable {@code extendCount} times. */
    synchronized void start(long now, int activeMs, int extendCount) {
        activeUntil = now + Math.max(0, activeMs);
        lastExtendAt = NEVER;
        extendsLeft = Math.max(0, extendCount);
    }

    synchronized void stop() {
        activeUntil = 0;
        extendsLeft = 0;
    }

    /** An attack landed: adds {@code addMs} unless the last one was under {@code gapMs} ago. @return whether it did */
    synchronized boolean extend(long now, int addMs, int gapMs) {
        if (extendsLeft <= 0 || now - lastExtendAt < gapMs) {
            return false;
        }
        activeUntil = Math.max(activeUntil, now) + addMs;
        lastExtendAt = now;
        extendsLeft--;
        return true;
    }

    /** Activation time left, in ms (0 once it ran out). */
    synchronized int remaining(long now) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, activeUntil - now));
    }

    synchronized int extendsLeft() {
        return extendsLeft;
    }
}
