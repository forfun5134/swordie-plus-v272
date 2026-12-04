package net.swordie.ms.client.character.union

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.FileTime

/** A Union Artifact crystal of an account: index 0-8, level 1-5, three stat skills and an expiry. */
class UnionArtifact {

    private var index: Int = 0
    private var level: Int = 1
    private val skills: IntArray = IntArray(3)
    private var expiration: FileTime? = FileTime.fromType(FileTime.Type.ZERO_TIME)

    constructor()

    constructor(index: Int, skill1: Int, skill2: Int, skill3: Int, expiration: FileTime?) {
        this.index = index
        skills[0] = skill1
        skills[1] = skill2
        skills[2] = skill3
        this.expiration = expiration
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(level)
        for (skill in skills) {
            outPacket.encodeInt(skill)
        }
        outPacket.encodeFT(expiration)
    }

    fun isExpired(): Boolean = expiration == null || expiration!!.toMillis() < System.currentTimeMillis()

    fun getIndex(): Int = index

    fun setIndex(index: Int) {
        this.index = index
    }

    fun getLevel(): Int = level

    fun setLevel(level: Int) {
        this.level = level
    }

    fun getSkill(i: Int): Int = skills[i]

    fun setSkill(i: Int, skill: Int) {
        skills[i] = skill
    }

    fun getExpiration(): FileTime? = expiration

    fun setExpiration(expiration: FileTime?) {
        this.expiration = expiration
    }
}
