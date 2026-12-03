package net.swordie.ms.enums

/**
 * The mission kinds of the Union Artifact mission window (the mission type of UNION_ARTIFACT_QUEST_MSG).
 */
enum class ArtifactMissionType(private val v: Int) {

    COMMON(0),
    HUNT(1),
    SPECIAL(2);

    fun getVal(): Int = v
}
