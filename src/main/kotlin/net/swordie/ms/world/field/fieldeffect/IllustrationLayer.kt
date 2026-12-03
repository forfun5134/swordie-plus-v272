package net.swordie.ms.world.field.fieldeffect

/** Where a scene illustration is drawn (Effect/BasicEff.img JobChanged6thBack is sent with 1, JobChanged6thFront with 2). */
enum class IllustrationLayer(private val v: Int) {
    DEFAULT(0),
    BACK(1),
    FRONT(2);

    fun getVal(): Int = v
}
