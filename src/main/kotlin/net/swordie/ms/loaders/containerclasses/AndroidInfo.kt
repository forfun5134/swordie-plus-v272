package net.swordie.ms.loaders.containerclasses

class AndroidInfo(private var id: Int) {
    private val hairs: MutableList<Int> = ArrayList()
    private val faces: MutableList<Int> = ArrayList()
    private val skins: MutableList<Int> = ArrayList()

    fun setId(id: Int) {
        this.id = id
    }

    fun getId(): Int = id

    fun addHair(hair: Int) {
        getHairs().add(hair)
    }

    fun addFace(face: Int) {
        getFaces().add(face)
    }

    fun addSkin(skin: Int) {
        getSkins().add(skin)
    }

    fun getHairs(): MutableList<Int> = hairs

    fun getFaces(): MutableList<Int> = faces

    fun getSkins(): MutableList<Int> = skins
}
