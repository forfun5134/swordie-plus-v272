package net.swordie.ms.constants;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * @author Sjonnie
 * Created on 7/22/2018.
 */
public class MonsterCollectionSession {
    private static final int RECORD_BASE = 100000, RECORD_REGION_STEP = 100;
    private static final int RECORD_BITS = 192;
    private static final String REGISTERED_FIELD = "100", EMPTY_FIELD = "000";

    private Map<Integer, MonsterCollectionGroup> monsterCollectionGroups = new HashMap<>();
    private final Set<Integer> registeredSlots = new HashSet<>();
    private boolean rewardClaimed;
    private int reward;
    private int rewardQuantity;

    public MonsterCollectionSession() {
    }

    public int getReward() {
        return reward;
    }

    public void setReward(int reward) {
        this.reward = reward;
    }

    public Map<Integer, MonsterCollectionGroup> getMonsterCollectionGroups() {
        return monsterCollectionGroups;
    }

    public void setMonsterCollectionGroups(Map<Integer, MonsterCollectionGroup> monsterCollectionGroups) {
        this.monsterCollectionGroups = monsterCollectionGroups;
    }

    public boolean isRewardClaimed() {
        return rewardClaimed;
    }

    public void setRewardClaimed(boolean rewardClaimed) {
        this.rewardClaimed = rewardClaimed;
    }

    public void addMob(MonsterCollectionMobInfo mcmi) {
        int group = mcmi.getGroupId();
        if (!monsterCollectionGroups.containsKey(group)) {
            monsterCollectionGroups.put(group, new MonsterCollectionGroup());
        }
        monsterCollectionGroups.get(group).addMob(mcmi.getGroupPosition(), mcmi.getMobID());
        registeredSlots.add(mcmi.getRegionPosition());
    }

    public int getRegisteredCount() {
        return registeredSlots.size();
    }

    public void setRewardQuantity(int rewardQuantity) {
        this.rewardQuantity = rewardQuantity;
    }

    public int getRewardQuantity() {
        return rewardQuantity;
    }

    /** @return the quest-ex record id that holds a session's registered mobs */
    public static int recordKey(int region, int session) {
        return RECORD_BASE + region * RECORD_REGION_STEP + session;
    }

    /**
     * @return the record value: "session=" and the registered mobs as one hex number, 3 bits per mob in the order of
     * their Etc.wz mobCollection slot numbers (a group's slots need not follow its number: Omega Sector's 1st is 20-24)
     */
    public String recordValue(int session) {
        StringBuilder bits = new StringBuilder();
        for (int i = 0; i < GameConstants.MOBS_PER_PAGE; i++) {
            bits.append(registeredSlots.contains(i) ? REGISTERED_FIELD : EMPTY_FIELD);
        }
        bits.append("0".repeat(RECORD_BITS - bits.length()));
        String hex = new BigInteger(bits.toString(), 2).toString(16);
        return session + "=" + "0".repeat(RECORD_BITS / 4 - hex.length()) + hex;
    }

    public void sendCompletionInfo(Char chr, int sessionKey) {
        chr.write(WvsContext.message(MessagePacket.collectionRecordMessage(sessionKey,
                recordValue(sessionKey % RECORD_REGION_STEP))));
    }
}
