package net.swordie.ms.client.character.damage;

import com.google.common.base.CharMatcher;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.TrackedObject;
import net.swordie.ms.constants.DamageSkinConstants;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.FileTime;

import javax.persistence.*;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Created on 4/5/2018.
 */
@Entity
@Table(name = "damageskinsavedatas")
public class DamageSkinSaveData extends TrackedObject {

    /** The description of the Basic skin every collection holds hidden (Char#getSavedDamageSkins adds it). */
    public static final String DEFAULT_DESCRIPTION = "The default damage skin.";

    public static final DamageSkinSaveData DEFAULT_SKIN =
            new DamageSkinSaveData(0, 0, false, DEFAULT_DESCRIPTION);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private int damageSkinID;
    private int itemID;
    private boolean notSave;
    private String description;
    private FileTime dateExpire;

    public DamageSkinSaveData(boolean init) {
        if (init) {
            this.damageSkinID = -1;
            this.notSave = true;
        }
    }

    public DamageSkinSaveData(int damageSkinID, int itemID, boolean notSave, String description) {
        this.damageSkinID = damageSkinID;
        this.itemID = itemID;
        this.notSave = notSave;
        if (description == null) {
            description = "desc";
        } else if (!description.isEmpty()) {
            description = CharMatcher.ascii().matchesAllOf(description) ? description : "desc.";
        }
        this.description = description;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(getDamageSkinID());
        outPacket.encodeInt(getItemID());
        outPacket.encodeByte(isNotSave());
        outPacket.encodeString(getDescription());
        outPacket.encodeInt(0);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public int getDamageSkinID() {
        return damageSkinID;
    }

    public void setDamageSkinID(int damageSkinID) {
        this.damageSkinID = damageSkinID;
    }

    public int getItemID() {
        return itemID;
    }

    public void setItemID(int itemID) {
        this.itemID = itemID;
    }

    public boolean isNotSave() {
        return notSave;
    }

    public void setNotSave(boolean notSave) {
        this.notSave = notSave;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        if (description == null) {
            description = "desc";
        }
        if(!description.isEmpty()) {
            description = CharMatcher.ascii().matchesAllOf(description) ? description : "desc.";
        }
        this.description = description;
    }

    /** When the skin runs out, null for a permanent skin. */
    public FileTime getDateExpire() {
        return dateExpire;
    }

    public void setDateExpire(FileTime dateExpire) {
        this.dateExpire = dateExpire;
    }

    /**
     * The Basic skin kept in every collection so it can always be put back on, but not shown in storage. A Basic skin
     * a player stores carries its item's name instead and is listed.
     */
    public boolean isHiddenDefault() {
        return damageSkinID == 0 && DEFAULT_DESCRIPTION.equals(description);
    }

    public boolean isExpiredAt(long nowMillis) {
        return dateExpire != null && !dateExpire.isMaxTime() && dateExpire.toMillis() <= nowMillis;
    }

    @Override
    public int getTransactionalHash() {
        return Objects.hash(damageSkinID, itemID, notSave, description, dateExpire == null ? 0 : dateExpire.toMillis());
    }

    public static DamageSkinSaveData getByItemID(int itemID) {
        return new DamageSkinSaveData(DamageSkinConstants.getDamageSkinIdByItemId(itemID), itemID, false,
                StringData.getItemStringById(itemID));
    }

    /** The skin an item gives when used: a "(30 Days)" item's skin runs out that long after now. */
    public static DamageSkinSaveData usedFromItem(int itemID, long nowMillis) {
        DamageSkinSaveData skin = getByItemID(itemID);
        int days = DamageSkinConstants.periodDays(itemID);
        if (days > 0) {
            skin.setDateExpire(FileTime.fromEpochMillis(nowMillis + TimeUnit.DAYS.toMillis(days)));
        }
        return skin;
    }

}
