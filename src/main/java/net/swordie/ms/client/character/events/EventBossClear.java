package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.events.EventBossEncounters.Encounter;

import java.time.Instant;
import java.util.Set;

/**
 * One completed boss fight as Item Burning Plus evidence, for one enrolled character of one run.
 *
 * @param runId        the burning-event run the evidence is for; it never counts for another run
 * @param encounterId  the fight (its instance), the same for every monster whose death ends it
 * @param completedAt  when the boss died
 * @param participants every character admitted to the fight, those who left before the kill included
 * @param recipient    the enrolled character the evidence is for
 * @param practice     whether the recipient fought in Practice Mode
 */
public record EventBossClear(long runId, String encounterId, Instant completedAt, int worldId, Encounter encounter,
                             Set<Integer> participants, int recipient, boolean practice) {
    public EventBossClear {
        participants = Set.copyOf(participants);
    }

    /** @return whether the recipient fought alone: nobody else was ever admitted to the fight */
    public boolean solo() {
        return participants.size() == 1 && participants.contains(recipient);
    }
}
