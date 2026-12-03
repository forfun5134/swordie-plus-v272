package net.swordie.ms.client.character

import java.io.Serializable
import java.util.Objects
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.Id
import javax.persistence.Table

/**
 * @author Sjonnie
 * Created on 7/23/2018.
 */
@Entity
@Table(name = "monster_collection_rewards")
class MonsterCollectionReward : Serializable {

    @Id
    private var region: Int = 0

    @Id
    private var session: Int = 0

    @Id
    @Column(name = "groupid")
    private var group: Int = 0

    constructor()

    constructor(region: Int, session: Int, group: Int) {
        this.region = region
        this.session = session
        this.group = group
    }

    fun getRegion(): Int = region

    fun setRegion(region: Int) {
        this.region = region
    }

    fun getSession(): Int = session

    fun setSession(session: Int) {
        this.session = session
    }

    fun getGroup(): Int = group

    fun setGroup(group: Int) {
        this.group = group
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MonsterCollectionReward) return false
        return region == other.region && session == other.session && group == other.group
    }

    override fun hashCode(): Int = Objects.hash(region, session, group)

    override fun toString(): String = "$region:$session:$group"

    companion object {
        private const val serialVersionUID: Long = 1L

        /** A session of [WHOLE] is the region's reward (medal); a group of [WHOLE] is the session's. */
        const val WHOLE: Int = -1

        /** A session of [MEDAL] is one of the region's medals; its group is the medal's clear count. */
        const val MEDAL: Int = -2
    }
}
