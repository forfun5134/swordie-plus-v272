package net.swordie.ms.client.character;

import java.util.ArrayList;
import java.util.List;

/** What waits for the client to report its map loaded (In 266) after a character-data SET_FIELD; the client drops buffs and summons while it loads. */
public class ClientFieldLoad {
    private final List<Runnable> waiting = new ArrayList<>();

    /** Queues the task; true when it is the first one waiting (the caller then arms the fallback). */
    public boolean await(Runnable task) {
        synchronized (waiting) {
            boolean first = waiting.isEmpty();
            waiting.add(task);
            return first;
        }
    }

    /** Runs everything waiting, in order, once. */
    public void loaded() {
        List<Runnable> tasks;
        synchronized (waiting) {
            tasks = new ArrayList<>(waiting);
            waiting.clear();
        }
        tasks.forEach(Runnable::run);
    }
}
