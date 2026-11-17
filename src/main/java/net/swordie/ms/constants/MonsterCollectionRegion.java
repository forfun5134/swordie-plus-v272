package net.swordie.ms.constants;

import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * @author Sjonnie
 * Created on 7/22/2018.
 */
public class MonsterCollectionRegion {
    private Map<Integer, MonsterCollectionSession> monsterCollectionSessions = new HashMap<>();
    private boolean claimedReward;
    private final Set<Integer> claimedMedals = new TreeSet<>();

    public MonsterCollectionRegion() {
    }

    public Map<Integer, MonsterCollectionSession> getMonsterCollectionSessions() {
        return monsterCollectionSessions;
    }

    public void setMonsterCollectionSessions(Map<Integer, MonsterCollectionSession> monsterCollectionSessions) {
        this.monsterCollectionSessions = monsterCollectionSessions;
    }

    public void addMob(MonsterCollectionMobInfo mcmi) {
        int session = mcmi.getSession();
        if (!monsterCollectionSessions.containsKey(session)) {
            monsterCollectionSessions.put(session, new MonsterCollectionSession());
        }
        monsterCollectionSessions.get(session).addMob(mcmi);
    }


    public int getRegisteredCount() {
        return monsterCollectionSessions.values().stream().mapToInt(MonsterCollectionSession::getRegisteredCount).sum();
    }

    public Set<Integer> getClaimedMedals() {
        return claimedMedals;
    }

    public boolean isClaimedReward() {
        return claimedReward;
    }

    public void setClaimedReward(boolean claimedReward) {
        this.claimedReward = claimedReward;
    }
}
