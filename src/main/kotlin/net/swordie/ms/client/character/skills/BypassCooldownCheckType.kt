package net.swordie.ms.client.character.skills

/** How a skill use treats the cooldown check. */
enum class BypassCooldownCheckType {
    /** Do not bypass check */
    Check,

    /** Bypass cooldown check only */
    BypassCheck,

    /** Bypass cooldown check and do not set cooldown */
    BypassCheckAndCooldown,
}
