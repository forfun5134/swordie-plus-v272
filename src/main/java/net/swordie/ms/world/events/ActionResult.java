package net.swordie.ms.world.events;

/** The outcome of an enrollment, claim or stage action. */
public enum ActionResult {
    APPLIED,
    ALREADY_APPLIED,
    INELIGIBLE,
    FULL_INVENTORY,
    RETRY
}
