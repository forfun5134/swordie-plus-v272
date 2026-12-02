package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.progress.QuestProgressItemRequirement;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement;
import net.swordie.ms.client.character.quest.progress.QuestProgressMoneyRequirement;
import net.swordie.ms.client.character.quest.progress.QuestProgressRequirement;
import net.swordie.ms.connection.db.TrackedObject;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Util;
import net.swordie.orm.dao.QuestProgressRequirementDao;
import net.swordie.orm.dao.SworDaoFactory;

import javax.persistence.Entity;
import javax.persistence.Table;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;


/**
 * Created on 12/20/2017.
 */
@Entity
@Table(name = "quests")
public class Quest extends TrackedObject {

    private static final QuestProgressRequirementDao questProgressRequirementDao = (QuestProgressRequirementDao) SworDaoFactory.getByClass(QuestProgressRequirement.class);

    private long id;

    private int QRKey;
    private volatile String customQrValue;
    private volatile String customQrExValue;

    private QuestStatus status;

    private volatile List<QuestProgressRequirement> progressRequirements;
    private final Object requirementsLock = new Object();

    private FileTime completedTime;

    private Map<String, String> properties = new LinkedHashMap<>();
    private Map<String, String> propertiesEx = new LinkedHashMap<>();

    public Quest() {

    }

    public Quest(int QRKey, QuestStatus status) {
        this();
        this.QRKey = QRKey;
        this.status = status;
    }

    public int getQRKey() {
        return QRKey;
    }

    public void setQRKey(int QRKey) {
        this.QRKey = QRKey;
    }

    public QuestStatus getStatus() {
        return status;
    }

    public void setStatus(QuestStatus status) {
        this.status = status;
    }

    public Quest deepCopy() {
        Quest quest = new Quest();
        quest.setQRKey(getQRKey());
        for (QuestProgressRequirement qpr : getProgressRequirements()) {
            quest.addQuestProgressRequirement(qpr);
        }
        quest.setStatus(getStatus());
        return quest;
    }

    @Override
    public int getTransactionalHash() {
        return Objects.hash(QRKey, customQrValue, customQrExValue, status, completedTime);
    }

    public List<QuestProgressRequirement> getProgressRequirements() {
        List<QuestProgressRequirement> requirements = progressRequirements;
        if (requirements != null) {
            return requirements;
        }
        synchronized (requirementsLock) {
            if (progressRequirements == null) {
                progressRequirements = getId() == 0 ? new ArrayList<>() : questProgressRequirementDao.byQuest(this);
            }
            return progressRequirements;
        }
    }

    /** Set by the quest manager's load, which reads every quest's requirements in one query. */
    public void setProgressRequirements(List<QuestProgressRequirement> progressRequirements) {
        this.progressRequirements = progressRequirements;
    }

    public void addQuestProgressRequirement(QuestProgressRequirement qpr) {
        getProgressRequirements().add(qpr);
    }

    public List<QuestProgressMobRequirement> getMobReqs() {
        return getProgressRequirements().stream()
                .filter(qpr -> qpr instanceof QuestProgressMobRequirement)
                .map(qpr -> (QuestProgressMobRequirement) qpr)
                .collect(Collectors.toList());
    }

    public List<QuestProgressItemRequirement> getItemReqs() {
        return getProgressRequirements().stream()
                .filter(qpr -> qpr instanceof QuestProgressItemRequirement)
                .map(qpr -> (QuestProgressItemRequirement) qpr)
                .collect(Collectors.toList());
    }

    public QuestProgressMobRequirement getMobReqByMobID(int mobID) {
        return getMobReqs().stream().filter(qpmr -> qpmr.getMobID() == mobID).findFirst().orElse(null);
    }

    public boolean hasMobReq(int mobID) {
        return getMobReqByMobID(mobID) != null;
    }

    public FileTime getCompletedTime() {
        return completedTime;
    }

    public void completeQuest() {
        setStatus(QuestStatus.Completed);
        setCompletedTime(FileTime.currentTime());
    }

    public void setCompletedTime(FileTime completedTime) {
        this.completedTime = completedTime;
    }

    public boolean isComplete(Char chr) {
        QuestInfo qi = QuestData.getQuestInfoById(getQRKey());
        // v271 CQuestMan::CheckDemand (0x140e73323): a field-set objective needs quest-ex "kept".
        if (qi != null && qi.getFieldSet() != null && !qi.getFieldSet().isEmpty()) {
            String kept = getProperty("kept");
            if (kept == null || kept.isEmpty()) {
                return false;
            }
        }
        if (qi != null && qi.isCompleteItemOrOption()) {
            // Check.img ItemOrOption: any one of the listed items is enough
            boolean hasItemReqs = false;
            boolean anyItem = false;
            for (QuestProgressRequirement pr : getProgressRequirements()) {
                if (pr instanceof QuestProgressItemRequirement) {
                    hasItemReqs = true;
                    anyItem |= pr.isComplete(chr);
                } else if (!pr.isComplete(chr)) {
                    return false;
                }
            }
            return !hasItemReqs || anyItem;
        }
        return getProgressRequirements().stream().allMatch(pr -> pr.isComplete(chr));
    }

    public void handleMobKill(int mobID) {
        var mob = MobData.getMobInfoById(mobID);
        if (mob == null) {
            return;
        }
        // get requirement for which this mob (or a containing QuestCountGroup) is a part of
        QuestProgressMobRequirement qpmr = (QuestProgressMobRequirement) getProgressRequirements()
                .stream()
                .filter(q -> q instanceof QuestProgressMobRequirement
                        && ((((QuestProgressMobRequirement) q).getMobID() == mobID)
                        || mob.getParentMobSet().contains(((QuestProgressMobRequirement) q).getMobID())))
                .findFirst().get();
        // should never return null, as this method should only be called when this quest indeed has this mob
        if (qpmr.getCurrentCount() < qpmr.getRequiredCount()) {
            qpmr.incCurrentCount(1);
        }
    }

    @Override
    public String toString() {
        return String.format("%d, %s", getQRKey(), getQRValue());
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public boolean hasMoneyReq() {
        return getProgressRequirements().stream().anyMatch(q -> q instanceof QuestProgressMoneyRequirement);
    }

    public void addMoney(int money) {
        getProgressRequirements().stream()
                .filter(q -> q instanceof QuestProgressMoneyRequirement)
                .map(q -> (QuestProgressMoneyRequirement) q)
                .findAny().ifPresent(qpmr -> qpmr.addMoney(money));
    }

    public String getCustomQrValue() {
        return customQrValue;
    }

    public synchronized void setQrValue(String customQrValue) {
        this.customQrValue = customQrValue;
    }

    public String getCustomQrValueEx() {
        return customQrExValue;
    }

    public synchronized void setQrValueEx(String customQrExValue) {
        this.customQrExValue = customQrExValue;
    }

    public String getQRValue() {
        var customQrVal = getCustomQrValue();
        if (customQrVal != null && !customQrVal.equalsIgnoreCase("")) {
            return customQrVal;
        } else {
            StringBuilder sb = new StringBuilder();
            if (getProgressRequirements() == null) {
                return "";
            }
            List<QuestProgressMobRequirement> requirements = new ArrayList<>(getMobReqs());
            requirements.sort(Comparator.comparingInt(QuestProgressMobRequirement::getOrder));
            if (QuestConstants.M0_QR_QUESTS.contains(getQRKey())) {
                for (QuestProgressMobRequirement qpmr : requirements) {
                    sb.append("m0=" + qpmr.getValue());
                }
            } else {
                for (QuestProgressMobRequirement qpmr : requirements) {
                    sb.append(Util.leftPaddedString(3, '0', qpmr.getValue()));
                }
            }
            return sb.toString();
        }
    }


    public synchronized void convertQRValueToProperties() {
        String val = getQRValue();
        String[] props = val.split(";");
        boolean any = false;
        for (String prop : props) {
            String[] keyVal = prop.split("=");
            if (keyVal.length == 2) {
                properties.put(keyVal[0], keyVal[1]);
                any = true;
            }
        }
        if (any) {
            setQRValueToProperties();
        }
    }

    /** A copy of the key map in its order; changes go through the setters below, which write the record back. */
    public synchronized Map<String, String> getProperties() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(properties));
    }

    /** Puts the values in order and writes the record back. */
    public synchronized void setProperties(Map<String, String> values) {
        properties.putAll(values);
        setQRValueToProperties();
    }

    /** The key map becomes exactly the values, and the record is written back. */
    public synchronized void replaceProperties(Map<String, String> values) {
        properties.clear();
        properties.putAll(values);
        setQRValueToProperties();
    }

    /** The record's own keys (keys only in the key map are dropped) with the values put over them, written back. */
    public synchronized void putRecordKeys(Map<?, ?> values) {
        properties.clear();
        convertQRValueToProperties();
        values.forEach((key, value) -> properties.put(String.valueOf(key), String.valueOf(value)));
        setQRValueToProperties();
    }

    /** Removes the key and writes the record back if it was there. */
    public synchronized boolean removeProperty(String key) {
        if (properties.remove(key) == null) {
            return false;
        }
        setQRValueToProperties();
        return true;
    }

    public synchronized void removePropertiesIf(Predicate<String> key) {
        properties.keySet().removeIf(key);
        setQRValueToProperties();
    }

    /** Empties the key map only; the record keeps its value until the next write. */
    public synchronized void clearProperties() {
        properties.clear();
    }

    /** Empties the key map and sets the record to the value. */
    public synchronized void resetRecord(String value) {
        properties.clear();
        setQrValue(value);
    }

    public synchronized boolean hasProperty(String key) {
        convertQRValueToProperties();
        return properties.keySet().contains(key);
    }

    public synchronized void setProperty(String key, String value) {
        properties.put(key, value);
        setQRValueToProperties();
    }

    public synchronized void setProperty(String key, int value) {
        properties.put(key, String.valueOf(value));
        setQRValueToProperties();
    }

    public synchronized void setProperty(String key, long value) {
        properties.put(key, String.valueOf(value));
        setQRValueToProperties();
    }

    /** key=value pairs joined by ';' with none after the last, in GMS's key order (QuestRecordOrder). */
    public synchronized void setQRValueToProperties() {
        StringJoiner joiner = new StringJoiner(";");
        List<String> keys = QuestRecordOrder.order(QuestRecordOrder.keysOf(getCustomQrValue()),
                new ArrayList<>(properties.keySet()));
        for (String key : keys) {
            joiner.add(key + "=" + properties.get(key));
        }
        setQrValue(joiner.toString());
    }

    public synchronized String getProperty(String key) {
        convertQRValueToProperties();
        String value = properties.get(key);
        return value == null && keepsExBesideRecord() ? getPropertyEx(key) : value;
    }

    public synchronized int getIntProperty(String key) {
        convertQRValueToProperties();
        return Integer.parseInt(properties.getOrDefault(key, "0"));
    }

    public synchronized long getLongProperty(String key) {
        convertQRValueToProperties();
        return Long.parseLong(properties.getOrDefault(key, "0"));
    }

    public boolean isCompletedToday() {
        var completeTime = getCompletedTime();
        return completeTime != null && net.swordie.ms.util.ResetClock.isToday(completeTime.toMillis());
    }

    public String getQRExValue() {
        var customQrVal = getCustomQrValueEx();
        if (customQrVal != null) {
            return customQrVal;
        }
        return "";
    }

    public synchronized void convertQRExValueToPropertiesEx() {
        String val = getQRExValue();
        String[] props = val.split(";");
        for (String prop : props) {
            String[] keyVal = prop.split("=");
            if (keyVal.length == 2) {
                setPropertyEx(keyVal[0], keyVal[1]);
            }
        }
    }

    public synchronized Map<String, String> getPropertiesEx() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(propertiesEx));
    }

    public synchronized boolean hasPropertyEx(String key) {
        convertQRExValueToPropertiesEx();
        return propertiesEx.keySet().contains(key);
    }

    /** Drops every quest-ex key (a record whose ex keys are replaced as a whole). */
    public synchronized void clearPropertiesEx() {
        propertiesEx.clear();
        customQrExValue = "";
    }

    public synchronized void setPropertyEx(String key, String value) {
        propertiesEx.put(key, value);
        setQRExValueToPropertiesEx();
    }

    public synchronized void setPropertyEx(String key, int value) {
        propertiesEx.put(key, String.valueOf(value));
        setQRExValueToPropertiesEx();
    }

    public synchronized void setPropertyEx(String key, long value) {
        propertiesEx.put(key, String.valueOf(value));
        setQRExValueToPropertiesEx();
    }

    public synchronized void setQRExValueToPropertiesEx() {
        StringJoiner joiner = new StringJoiner(";");
        propertiesEx.forEach((key, value) -> joiner.add(key + "=" + value));
        setQrValueEx(joiner.toString());
    }

    /**
     * A started quest's record holds its kill counts, so its quest-ex keys are kept beside the record (and stay there
     * once the quest is done).
     */
    public boolean keepsExBesideRecord() {
        return !getQRExValue().isEmpty() || getStatus() == QuestStatus.Started && !getMobReqs().isEmpty();
    }

    /** The value the client gets as this record's quest-ex. */
    public String exMessageValue() {
        return QuestConstants.is2QrQuest(getQRKey()) || keepsExBesideRecord() ? getQRExValue() : getQRValue();
    }

    public synchronized void putPropertiesEx(Map<?, ?> values) {
        convertQRExValueToPropertiesEx();
        values.forEach((key, value) -> propertiesEx.put(String.valueOf(key), String.valueOf(value)));
        setQRExValueToPropertiesEx();
    }

    public synchronized String getPropertyEx(String key) {
        convertQRExValueToPropertiesEx();
        return propertiesEx.getOrDefault(key, null);
    }

    public synchronized int getIntPropertyEx(String key) {
        convertQRExValueToPropertiesEx();
        return Integer.parseInt(propertiesEx.getOrDefault(key, "0"));
    }

    public synchronized long getLongPropertyEx(String key) {
        convertQRExValueToPropertiesEx();
        return Long.parseLong(propertiesEx.getOrDefault(key, "0"));
    }
}
