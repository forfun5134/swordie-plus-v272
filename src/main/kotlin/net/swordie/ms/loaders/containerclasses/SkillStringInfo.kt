package net.swordie.ms.loaders.containerclasses

/**
 * Created on 1/11/2018.
 *
 * The getters default a null field to "", because the no-arg constructor's assignment is the only thing that ever sets
 * them to ""; a setter can put null back.
 */
class SkillStringInfo {
    private var name: String? = null
    private var desc: String? = null
    private var h: String? = null

    constructor(name: String?, desc: String?, h: String?) {
        this.name = name
        this.desc = desc
        this.h = h
    }

    constructor() {
        name = ""
        desc = ""
        h = ""
    }

    fun getName(): String = name ?: ""

    fun setName(name: String?) {
        this.name = name
    }

    fun getDesc(): String = desc ?: ""

    fun setDesc(desc: String?) {
        this.desc = desc
    }

    fun getH(): String = h ?: ""

    fun setH(h: String?) {
        this.h = h
    }

    override fun toString(): String = "Name: $name, Desc: $desc, H: $h"
}
