package net.swordie.ms.connection.db

/**
 * The parts of one save (a character, an account, a login). Every part is written even when an earlier one failed, so
 * one broken table never stops the rest from saving; [finish] then throws a [DatabaseException] naming the parts that
 * were not written. Their rows stay unsaved and are written again by the next save. Inside a [UnitOfWork] the first
 * failure stops the save, so the whole unit is rolled back.
 */
class SaveSteps(private val what: String) {

    private val failed = ArrayList<String>()

    fun run(part: String, step: Runnable) {
        try {
            step.run()
        } catch (e: RuntimeException) {
            if (UnitOfWork.active()) {
                throw DatabaseException("$what not saved, $part failed: ${e.message}", e)
            }
            failed.add("$part (${e.message})")
        }
    }

    /** A part later parts depend on (a new row's id): a failure stops the save here. */
    fun required(part: String, step: Runnable) {
        run(part, step)
        finish()
    }

    fun finish() {
        if (failed.isNotEmpty()) {
            throw DatabaseException("$what partly saved, not written: " + failed.joinToString(", "))
        }
    }
}
