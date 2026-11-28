package net.swordie.ms.connection.netty;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** The send trails by login (User) id; a trail nothing was sent to for {@link #KEEP_MILLIS} is dropped on the next lookup. */
public final class SendTrails {
    public static final long KEEP_MILLIS = TimeUnit.MINUTES.toMillis(30);
    private static final long SWEEP_MILLIS = TimeUnit.MINUTES.toMillis(1);

    private final Map<Integer, SendTrail> byUser = new ConcurrentHashMap<>();
    private volatile long lastSweep;

    public SendTrail get(int userId, long now) {
        if (now - lastSweep >= SWEEP_MILLIS) {
            lastSweep = now;
            byUser.values().removeIf(t -> {
                boolean stale = now - t.getLastMillis() >= KEEP_MILLIS;
                if (stale) {
                    t.drop();
                }
                return stale;
            });
        }
        return byUser.computeIfAbsent(userId, id -> new SendTrail());
    }

    public int size() {
        return byUser.size();
    }
}
