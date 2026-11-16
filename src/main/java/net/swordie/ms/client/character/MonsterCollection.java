package net.swordie.ms.client.character;

import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.MonsterCollectionResultType;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.constants.MonsterCollectionGroup;
import net.swordie.ms.constants.MonsterCollectionRegion;
import net.swordie.ms.constants.MonsterCollectionSession;
import net.swordie.ms.loaders.MonsterCollectionData;
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.orm.dao.MonsterCollectionDao;
import net.swordie.orm.dao.MonsterCollectionExplorationDao;
import net.swordie.orm.dao.MonsterCollectionRewardDao;
import net.swordie.orm.dao.SworDaoFactory;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * @author Sjonnie
 * Created on 7/23/2018.
 */
public class MonsterCollection {
    private static final int EXPLORATION_POSITION_START = 20;
    private static final int PER_MILLE = 1000;
    private static final int LAST_COLLECTED_RECORD = 18821;
    /** Server-only record: the registration count whose last registration the window has shown. */
    private static final int LAST_SEEN_QR = 89999920;
    private static final String COLLECTION_GET_EFFECT = "Effect/BasicEff.img/monsterCollectionGet";
    private static final String CLAIMED_GROUP = "G:%d:%d:%d:0=1";
    private static final String ADDED_NOTICE = "%s has been added to your Monster Collection.";

    /** resources/data/monster-collection-rates.tsv: the chance in 1/1000 that a kill registers a mob, by slot type. */
    private static final Supplier<Map<Integer, Integer>> REGISTER_CHANCE_PER_MILLE = DataTable.cached(
            "monster-collection-rates", t -> {
                Map<Integer, Integer> rates = new HashMap<>();
                for (DataTable.Row r : t.rows()) {
                    rates.put(r.i("mob_type"), r.i("chance_per_mille"));
                }
                return rates;
            });

    private static final MonsterCollectionDao monsterCollectionDao = (MonsterCollectionDao) SworDaoFactory.getByClass(MonsterCollection.class);
    private static final MonsterCollectionRewardDao monsterCollectionRewardDao = (MonsterCollectionRewardDao) SworDaoFactory.getByClass(MonsterCollectionReward.class);
    private static final MonsterCollectionExplorationDao monsterCollectionExplorationDao = (MonsterCollectionExplorationDao) SworDaoFactory.getByClass(MonsterCollectionExploration.class);

    private int id;
    private boolean heroicAuthority;
    public boolean isHeroicAuthority(){return heroicAuthority;}
    public void setHeroicAuthority(boolean value){heroicAuthority=value;}
    private Map<Integer, MonsterCollectionRegion> collection = new HashMap<>();

    private Set<Integer> mobs;
    private Set<Integer> savedMobs;
    private boolean loaded;

    private Set<MonsterCollectionReward> monsterCollectionRewards;

    private Set<MonsterCollectionExploration> monsterCollectionExplorations;

    private void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        for (int mob : new ArrayList<>(getMobs())) {
            addMob(mob);
        }
        for (MonsterCollectionReward reward : getMonsterCollectionRewards()) {
            applyClaim(reward);
        }
    }

    private void applyClaim(MonsterCollectionReward reward) {
        if (reward.getSession() == MonsterCollectionReward.WHOLE) {
            MonsterCollectionRegion region = getRegion(reward.getRegion());
            if (region != null) {
                region.setClaimedReward(true);
            }
        } else if (reward.getGroup() == MonsterCollectionReward.WHOLE) {
            MonsterCollectionSession session = getSession(reward.getRegion(), reward.getSession());
            if (session != null) {
                session.setRewardClaimed(true);
            }
        } else {
            MonsterCollectionGroup group = getGroup(reward.getRegion(), reward.getSession(), reward.getGroup());
            if (group != null) {
                group.setRewardClaimed(true);
            }
        }
    }

    /** Marks a reward claimed and writes it at once, before it is handed out; false when it was already claimed. */
    public boolean claimReward(int region, int session, int group) {
        load();
        MonsterCollectionReward reward = new MonsterCollectionReward(region, session, group);
        if (getMonsterCollectionRewards().contains(reward)) {
            return false;
        }
        boolean fresh = getId() == 0 || monsterCollectionRewardDao.claim(this, reward);
        getMonsterCollectionRewards().add(reward);
        applyClaim(reward);
        return fresh;
    }

    /** The records the window reads at login: every session's registered mobs, and the last-collected one with the count. */
    public Map<Integer, String> loginRecords() {
        load();
        Map<Integer, String> records = new LinkedHashMap<>();
        for (Map.Entry<Integer, MonsterCollectionRegion> region : collection.entrySet()) {
            for (Map.Entry<Integer, MonsterCollectionSession> session : region.getValue().getMonsterCollectionSessions().entrySet()) {
                records.put(MonsterCollectionSession.recordKey(region.getKey(), session.getKey()),
                        session.getValue().recordValue(session.getKey()));
                String claimed = claimedValue(region.getKey(), session.getKey());
                if (!claimed.isEmpty()) {
                    records.put(MonsterCollectionData.getSessionRecordId(region.getKey(), session.getKey()), claimed);
                }
            }
        }
        for (MonsterCollectionExploration mce : getMonsterCollectionExplorations()) {
            records.put(mce.getPosition(), mce.getValue(true));
        }
        getMobs().stream().map(MonsterCollectionData::getMobInfoByID).filter(Objects::nonNull)
                .max(Comparator.comparingInt(MonsterCollectionMobInfo::getRegion)
                        .thenComparingInt(MonsterCollectionMobInfo::getSession)
                        .thenComparingInt(MonsterCollectionMobInfo::getGroupId)
                        .thenComparingInt(MonsterCollectionMobInfo::getRegionPosition))
                .ifPresent(last -> records.put(LAST_COLLECTED_RECORD, lastCollectedValue(last)));
        return records;
    }

    /** {@link #loginRecords()}, without the last registration once chr's window has shown it. */
    public Map<Integer, String> loginRecords(Char chr) {
        Map<Integer, String> records = loginRecords();
        if (records.containsKey(LAST_COLLECTED_RECORD) && chr != null && chr.getQuestManager() != null
                && String.valueOf(getMobs().size()).equals(chr.getQuestManager().getHiddenRecord(LAST_SEEN_QR))) {
            records.put(LAST_COLLECTED_RECORD, countValue(getMobs().size()));
        }
        return records;
    }

    /** The window showed the last registration: the record keeps only the count, as on GMS. */
    public void lastCollectedSeen(Char chr) {
        load();
        int count = getMobs().size();
        chr.getQuestManager().setHiddenRecord(LAST_SEEN_QR, String.valueOf(count));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(LAST_COLLECTED_RECORD, countValue(count))));
    }

    static String countValue(int count) {
        return "count=" + count;
    }

    /** The groups of a session whose reward was claimed, as the window's record lists them. */
    public String claimedValue(int region, int session) {
        load();
        MonsterCollectionSession s = getSession(region, session);
        if (s == null) {
            return "";
        }
        return s.getMonsterCollectionGroups().entrySet().stream()
                .filter(g -> g.getValue().isRewardClaimed())
                .sorted(Map.Entry.comparingByKey())
                .map(g -> String.format(CLAIMED_GROUP, region, session, g.getKey()))
                .collect(Collectors.joining(";"));
    }

    /** Tells the window a group's reward was claimed. */
    public void sendClaimedRecord(Char chr, int region, int session) {
        chr.write(WvsContext.message(MessagePacket.collectionRecordMessage(
                MonsterCollectionData.getSessionRecordId(region, session), claimedValue(region, session))));
    }

    private String lastCollectedValue(MonsterCollectionMobInfo slot) {
        return String.format("lc=%d:%d:%d:%d;count=%d", slot.getRegion(), slot.getSession(), slot.getGroupId(),
                slot.getRegionPosition(), getMobs().size());
    }

    public void init(Char chr) {
        if(RewardPointWallet.heroic(chr)){HeroicMonsterCollection.sync(chr);return;}
        load();
    }

    /** @param key a mob template id, or {@link MonsterCollectionData#mobKey} for an elite one */
    public boolean hasMob(int key) {
        return getMobs().contains(key);
    }

    public void addMob(int key) {
        List<MonsterCollectionMobInfo> slots = MonsterCollectionData.getMobSlots(key);
        if (slots.isEmpty()) {
            return;
        }
        for (MonsterCollectionMobInfo slot : slots) {
            collection.computeIfAbsent(slot.getRegion(), r -> new MonsterCollectionRegion()).addMob(slot);
        }
        getMobs().add(key);
    }

    public Set<Integer> getMobs() {
        if (mobs == null) {
            mobs = monsterCollectionDao.getMobsByMonsterCollection(this);
            savedMobs = new HashSet<>(mobs);
        }
        return mobs;
    }

    public void setMobs(Set<Integer> mobs) {
        this.mobs = mobs;
        savedMobs = null;
    }

    public boolean isMobsLoaded() {
        return mobs != null;
    }

    /** The mobs the database holds for this collection, or null when that isn't known. */
    public Set<Integer> getSavedMobs() {
        return savedMobs;
    }

    public void setSavedMobs(Set<Integer> savedMobs) {
        this.savedMobs = savedMobs;
    }


    /** A kill of this mob: registers it with the chance for its kind, if the collection has it and it isn't in yet. */
    public void registerKill(int templateID, boolean elite, Char chr) {
        if (ChallengerWorld.isChallenger(chr)) {
            return;
        }
        int key = MonsterCollectionData.mobKey(templateID, elite);
        MonsterCollectionMobInfo slot = MonsterCollectionData.getMobInfoByID(key);
        if (slot == null || hasMob(key)) {
            return;
        }
        int chance = REGISTER_CHANCE_PER_MILLE.get().getOrDefault(slot.getMobType(), 0);
        if (Util.succeedProp(chance, PER_MILLE)) {
            addKilledMobAndUpdateClient(key, chr);
        }
    }

    /** A registration by a kill: the notice lists the mob. */
    private void addKilledMobAndUpdateClient(int key, Char chr) {
        if (registeredInHeroic(key, chr)) {
            return;
        }
        MonsterCollectionMobInfo first = register(key, chr);
        if (first == null) {
            return;
        }
        chr.write(UserPacket.effect(Effect.effectFromWZ(COLLECTION_GET_EFFECT, false, 0, 4, 0)));
        chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.NewMonsterAdded, null, first.getMobID()));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(LAST_COLLECTED_RECORD, lastCollectedValue(first))));
    }

    /** A registration by a Monsterbloom: the record, the empty notice, then the screen effect and the two messages. */
    public void addMobAndUpdateClient(int key, Char chr) {
        if (registeredInHeroic(key, chr)) {
            return;
        }
        MonsterCollectionMobInfo first = register(key, chr);
        if (first == null) {
            return;
        }
        String notice = String.format(ADDED_NOTICE, StringData.getMobStringById(first.getMobID()));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(LAST_COLLECTED_RECORD, lastCollectedValue(first))));
        chr.write(WvsContext.monsterCollectionResult(MonsterCollectionResultType.NewMonsterAdded, null));
        chr.write(UserPacket.scriptProgressMessage(notice));
        chr.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(COLLECTION_GET_EFFECT, 0)));
        chr.write(WvsContext.message(MessagePacket.systemMessage(notice)));
    }

    /** Heroic worlds keep their own collection: true when the registration went there. */
    private static boolean registeredInHeroic(int key, Char chr) {
        if (!RewardPointWallet.heroic(chr)) {
            return false;
        }
        if (HeroicMonsterCollection.register(chr, key)) {
            chr.write(UserPacket.effect(Effect.effectFromWZ(COLLECTION_GET_EFFECT, false, 0, 4, 0)));
        }
        return true;
    }

    private MonsterCollectionMobInfo register(int key, Char chr) {
        List<MonsterCollectionMobInfo> slots = MonsterCollectionData.getMobSlots(key);
        if (slots.isEmpty()) {
            return null;
        }
        addMob(key);
        Set<Integer> sent = new HashSet<>();
        for (MonsterCollectionMobInfo slot : slots) {
            int sessionKey = MonsterCollectionSession.recordKey(slot.getRegion(), slot.getSession());
            if (sent.add(sessionKey)) {
                collection.get(slot.getRegion()).getMonsterCollectionSessions().get(slot.getSession())
                        .sendCompletionInfo(chr, sessionKey);
            }
        }
        return slots.get(0);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Set<MonsterCollectionReward> getMonsterCollectionRewards() {
        if (monsterCollectionRewards == null) {
            monsterCollectionRewards = getId() == 0 ? new HashSet<>()
                    : monsterCollectionRewardDao.byMonsterCollection(this);
        }
        return monsterCollectionRewards;
    }

    public void setMonsterCollectionRewards(Set<MonsterCollectionReward> monsterCollectionRewards) {
        this.monsterCollectionRewards = monsterCollectionRewards;
    }

    public MonsterCollectionRegion getRegion(int region) {
        return collection.getOrDefault(region, null);
    }

    public MonsterCollectionSession getSession(int region, int session) {
        if (getRegion(region) != null) {
            return getRegion(region).getMonsterCollectionSessions().getOrDefault(session, null);
        }
        return null;
    }

    public MonsterCollectionGroup getGroup(int region, int session, int group) {
        if (getSession(region, session) != null) {
            return getSession(region, session).getMonsterCollectionGroups().getOrDefault(group, null);
        }
        return null;
    }

    public boolean isComplete(int region, int session, int groupID) {
        MonsterCollectionGroup group = getGroup(region, session, groupID);
        if (groupID == -1) {
            boolean complete = true;
            for (Map.Entry<Integer, MonsterCollectionGroup> entry : getSession(region, session).getMonsterCollectionGroups().entrySet()) {
                complete &= isComplete(region, session, entry.getKey());
            }
            return complete;
        }
        return group != null && group.getMobs().size() >= MonsterCollectionData.getRequiredMobs(region, session, groupID);
    }

    public MonsterCollectionExploration getExploration(int region, int session, int group) {
        int collectionKey = region * 10000 + session * 100 + group;
        return getMonsterCollectionExplorations().stream().filter(mce -> mce.getCollectionKey() == collectionKey)
                .findAny().orElse(null);
    }

    public Set<MonsterCollectionExploration> getMonsterCollectionExplorations() {
        if (monsterCollectionExplorations == null) {
            monsterCollectionExplorations = getId() == 0 ? new HashSet<>()
                    : monsterCollectionExplorationDao.byMonsterCollection(this);
        }
        return monsterCollectionExplorations;
    }

    public void setMonsterCollectionExplorations(Set<MonsterCollectionExploration> monsterCollectionExplorations) {
        this.monsterCollectionExplorations = monsterCollectionExplorations;
    }

    public MonsterCollectionExploration createExploration(int region, int session, int group) {
        int collectionKey = region * 10000 + session * 100 + group;
        int minutes = MonsterCollectionData.getExplorationMinutes(region, session, group);
        FileTime ft = FileTime.fromDate(LocalDateTime.now().plusMinutes(minutes));
        MonsterCollectionExploration mce = new MonsterCollectionExploration(this, collectionKey, ft);
        mce.setMonsterKey(String.format("%d:%d:%d:0", region, session, group));
        mce.setPosition(getFirstOpenSlot());
        return mce;
    }

    private int getFirstOpenSlot() {
        List<MonsterCollectionExploration> mces = getMonsterCollectionExplorations().stream()
                .sorted(Comparator.comparingInt(MonsterCollectionExploration::getPosition))
                .collect(Collectors.toList());
        int i;
        for (i = 0; i < mces.size(); i++) {
            MonsterCollectionExploration mce = mces.get(i);
            int pos = i + EXPLORATION_POSITION_START;
            if (mce.getPosition() != pos) {
                return pos;
            }
        }
        return EXPLORATION_POSITION_START + i;
    }

    /** Starts an exploration and writes it at once; one started before the collection has an id waits for its save. */
    public void addExploration(MonsterCollectionExploration mce) {
        monsterCollectionExplorationDao.saveOrUpdate(this, mce);
        getMonsterCollectionExplorations().add(mce);
    }

    public void removeExploration(MonsterCollectionExploration mce) {
        getMonsterCollectionExplorations().remove(mce);
        monsterCollectionExplorationDao.delete(mce);
    }

    private int getTotalAmountOfSlots() {
        int num;
        int mobs = getMobs().size();
        if (mobs >= 600) {
            num = 5;
        } else if (mobs >= 300) {
            num = 4;
        } else if (mobs >= 150) {
            num = 3;
        } else {
            num = 2;
        }
        return num;
    }

    public int getOpenExplorationSlots() {
        return getTotalAmountOfSlots() - getMonsterCollectionExplorations().size();
    }
}
