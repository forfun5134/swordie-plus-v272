package net.swordie.ms.enums;

/** The mission kinds of the Union Artifact mission window (the mission type of UNION_ARTIFACT_QUEST_MSG). */
public enum ArtifactMissionType {
    COMMON(0),
    HUNT(1),
    SPECIAL(2);

    private final int val;

    ArtifactMissionType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }
}
