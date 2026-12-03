package net.swordie.ms.loaders.containerclasses

import java.io.Serializable
import javax.persistence.Entity
import javax.persistence.Id
import javax.persistence.Table

/**
 * @author Sjonnie
 * Created on 7/23/2018.
 */
@Entity
@Table(name = "monster_collection_group_rewards")
class MonsterCollectionGroupRewardInfo : Serializable {

    companion object {
        private const val serialVersionUID: Long = 1L
    }

    @Id
    private var region: Int = 0

    @Id
    private var session: Int = 0

    @Id
    private var groupID: Int = 0

    private var rewardID: Int = 0

    private var quantity: Int = 0

    fun getRegion(): Int = region

    fun getSession(): Int = session

    fun getGroupID(): Int = groupID

    fun getRewardID(): Int = rewardID

    fun getQuantity(): Int = quantity

    fun setRegion(region: Int) {
        this.region = region
    }

    fun setSession(session: Int) {
        this.session = session
    }

    fun setGroupID(groupID: Int) {
        this.groupID = groupID
    }

    fun setRewardID(rewardID: Int) {
        this.rewardID = rewardID
    }

    fun setQuantity(quantity: Int) {
        this.quantity = quantity
    }
}
