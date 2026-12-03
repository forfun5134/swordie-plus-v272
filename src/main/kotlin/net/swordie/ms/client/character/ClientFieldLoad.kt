package net.swordie.ms.client.character

/**
 * What waits for the client to report its map loaded (In 266) after a character-data SET_FIELD; the client drops buffs
 * and summons while it loads.
 */
class ClientFieldLoad {
    private val waiting: MutableList<Runnable> = ArrayList()

    /** Queues the task; true when it is the first one waiting (the caller then arms the fallback). */
    fun await(task: Runnable): Boolean {
        synchronized(waiting) {
            val first = waiting.isEmpty()
            waiting.add(task)
            return first
        }
    }

    /** Runs everything waiting, in order, once. */
    fun loaded() {
        val tasks: List<Runnable>
        synchronized(waiting) {
            tasks = ArrayList(waiting)
            waiting.clear()
        }
        tasks.forEach { it.run() }
    }
}
