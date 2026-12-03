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
    var id: Int = 0

    var mobID: Int = 0

    var region: Int = 0

    var session: Int = 0

    var groupId: Int = 0

    var groupPosition: Int = 0

    var regionPosition: Int = 0

    var mobType: Int = 0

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
}
