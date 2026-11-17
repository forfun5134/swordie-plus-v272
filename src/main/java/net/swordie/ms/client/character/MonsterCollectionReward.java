package net.swordie.ms.client.character;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

/**
 * @author Sjonnie
 * Created on 7/23/2018.
 */
@Entity
@Table(name = "monster_collection_rewards")
public class MonsterCollectionReward implements Serializable {
    /** A session of {@link #WHOLE} is the region's reward (medal); a group of {@link #WHOLE} is the session's. */
    public static final int WHOLE = -1;
    /** A session of {@link #MEDAL} is one of the region's medals; its group is the medal's clear count. */
    public static final int MEDAL = -2;

    @Id
    private int region;
    @Id
    private int session;
    @Id
    @Column(name = "groupid")
    private int group;

    public MonsterCollectionReward() {
    }

    public MonsterCollectionReward(int region, int session, int group) {
        this.region = region;
        this.session = session;
        this.group = group;
    }

    public int getRegion() {
        return region;
    }

    public void setRegion(int region) {
        this.region = region;
    }

    public int getSession() {
        return session;
    }

    public void setSession(int session) {
        this.session = session;
    }

    public int getGroup() {
        return group;
    }

    public void setGroup(int group) {
        this.group = group;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MonsterCollectionReward that = (MonsterCollectionReward) o;
        return region == that.region && session == that.session && group == that.group;
    }

    @Override
    public int hashCode() {
        return Objects.hash(region, session, group);
    }

    @Override
    public String toString() {
        return region + ":" + session + ":" + group;
    }
}
