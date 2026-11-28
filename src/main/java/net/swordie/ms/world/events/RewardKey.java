package net.swordie.ms.world.events;

import java.util.Objects;

/**
 * One reward of a run's track, named as the rule profile names it: a level milestone or the creation support. It
 * doesn't depend on any quest or UI id the client shows the reward with.
 *
 * @param milestone a level ("220"), {@link #CREATE}, a Tera Blink mission's start ({@code start:<n>}) or completion
 *                  ({@code mission:<n>}), or {@link #COMPLETE}
 */
public record RewardKey(Track track, String milestone) {
    public static final String CREATE = "create";
    /** finishing every mission of the track */
    public static final String COMPLETE = "complete";
    private static final String MISSION = "mission:";
    /** what a mission hands out when it starts */
    private static final String START = "start:";
    private static final String LEVEL_CLAIM = "level:";
    private static final String CREATE_CLAIM = "create:";

    public RewardKey {
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(milestone, "milestone");
        if (milestone.startsWith(MISSION)) {
            Integer.parseInt(milestone.substring(MISSION.length()));
        } else if (milestone.startsWith(START)) {
            Integer.parseInt(milestone.substring(START.length()));
        } else if (!milestone.equals(CREATE) && !milestone.equals(COMPLETE)) {
            Integer.parseInt(milestone);
        }
    }

    public static RewardKey level(Track track, int level) {
        return new RewardKey(track, Integer.toString(level));
    }

    public static RewardKey creation(Track track) {
        return new RewardKey(track, CREATE);
    }

    public static RewardKey mission(Track track, int mission) {
        return new RewardKey(track, MISSION + mission);
    }

    public static RewardKey start(Track track, int mission) {
        return new RewardKey(track, START + mission);
    }

    public static RewardKey completion(Track track) {
        return new RewardKey(track, COMPLETE);
    }

    /** @return whether it is a mission's or the final completion's reward, which belongs to the completing character */
    public boolean isMissionReward() {
        return milestone.startsWith(MISSION) || milestone.startsWith(START) || milestone.equals(COMPLETE);
    }

    public boolean isCreation() {
        return milestone.equals(CREATE);
    }

    /** @return the milestone's level; only for a level milestone */
    public int level() {
        if (isCreation() || isMissionReward()) {
            throw new IllegalStateException(this + " has no level");
        }
        return Integer.parseInt(milestone);
    }

    /**
     * @return the claim ledger's key: a level reward is the login's once per run and track, the creation reward is the
     * character's (a recreated character may claim it again)
     */
    public String claimKey(int characterId) {
        if (isMissionReward()) {
            return milestone + ":" + characterId;
        }
        return isCreation() ? CREATE_CLAIM + characterId : LEVEL_CLAIM + milestone;
    }

    @Override
    public String toString() {
        return track + "/" + milestone;
    }
}
