package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 2/9/2019.
 */
enum class LinkSkillResult {
    Unlink_Success,
    Link_Success,
    SkillLimitHit,
    AlreadyActive,
    AlreadyTransferred,
    UnableToActivate,
    InvalidRequest,
    UnknownError,
}
