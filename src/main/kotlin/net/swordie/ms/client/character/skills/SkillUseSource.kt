package net.swordie.ms.client.character.skills

/** Which client request a skill use came in on. */
enum class SkillUseSource {
    AttackUseRequest,
    SkillUseRequest,
    ThrowGrenadeRequest,
    ShootObjCreateRequest;

    fun isAttackRequest(): Boolean = this == AttackUseRequest

    fun isSkillRequest(): Boolean =
        this == SkillUseRequest || this == ThrowGrenadeRequest || this == ShootObjCreateRequest
}
