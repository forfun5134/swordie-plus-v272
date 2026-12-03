package net.swordie.ms.client.character

import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.Table

/**
 * Created on 2/18/2017.
 */
@Entity
@Table(name = "spset")
class SPSet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private var id: Int = 0

    private var jobLevel: Byte = 0
    private var sp: Int = 0

    constructor()

    constructor(jobLevel: Byte, sp: Int) {
        this.jobLevel = jobLevel
        this.sp = sp
    }

    fun setJobLevel(jobLevel: Byte) {
        this.jobLevel = jobLevel
    }

    fun setSp(sp: Int) {
        this.sp = sp
    }

    fun getJobLevel(): Byte = jobLevel

    fun getSp(): Int = sp

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun addSp(sp: Int) {
        setSp(getSp() + sp)
    }

    override fun toString(): String = "SPSet{id=$id, jobLevel=$jobLevel, sp=$sp}"
}
