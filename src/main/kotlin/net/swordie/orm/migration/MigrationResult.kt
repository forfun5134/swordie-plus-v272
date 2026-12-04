package net.swordie.orm.migration

/** How a migration ran: whether it got through, how many scripts it executed, and the script that failed. */
class MigrationResult(
    @JvmField var isSuccess: Boolean,
    @JvmField var successfulExecutes: Int,
    @JvmField var failureScript: String?,
)
