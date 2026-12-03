package net.swordie.ms.world.events

/** The outcome of an enrollment, claim or stage action. */
enum class ActionResult {
    APPLIED,
    ALREADY_APPLIED,
    INELIGIBLE,
    FULL_INVENTORY,
    RETRY,
}
