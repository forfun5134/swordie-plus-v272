package net.swordie.ms.loaders.containerclasses

import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.Table

/**
 * @author Sjonnie
 * Created on 7/23/2018.
 */
@Entity
@Table(name = "monster_collection")
class MonsterCollectionMobInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private var id: Int = 0

    private var mobID: Int = 0

    private var region: Int = 0

    private var session: Int = 0

    private var groupId: Int = 0

    private var groupPosition: Int = 0

    private var regionPosition: Int = 0

    private var mobType: Int = 0

    constructor()

    constructor(
        mobID: Int, region: Int, session: Int, groupId: Int, groupPosition: Int, regionPosition: Int, mobType: Int,
    ) {
        this.mobID = mobID
        this.region = region
        this.session = session
        this.groupId = groupId
        this.groupPosition = groupPosition
        this.regionPosition = regionPosition
        this.mobType = mobType
    }

    fun getId(): Int = id

    fun getMobID(): Int = mobID

    fun getRegion(): Int = region

    fun getSession(): Int = session

    fun getGroupId(): Int = groupId

    fun getGroupPosition(): Int = groupPosition

    fun getRegionPosition(): Int = regionPosition

    fun getMobType(): Int = mobType

    fun setId(id: Int) {
        this.id = id
    }

    fun setMobID(mobID: Int) {
        this.mobID = mobID
    }

    fun setRegion(region: Int) {
        this.region = region
    }

    fun setSession(session: Int) {
        this.session = session
    }

    fun setGroupId(groupId: Int) {
        this.groupId = groupId
    }

    fun setGroupPosition(groupPosition: Int) {
        this.groupPosition = groupPosition
    }

    fun setRegionPosition(regionPosition: Int) {
        this.regionPosition = regionPosition
    }

    fun setMobType(mobType: Int) {
        this.mobType = mobType
    }
}
