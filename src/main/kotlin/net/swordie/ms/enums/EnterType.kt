package net.swordie.ms.enums

/**
 * Created on 1/6/2018.
 */
enum class EnterType(private val v: Byte) {

    NoAnimation(0),
    Animation(1),
    ChangeField(2), // back in after the owner's map change
    Replaced(3); // the same summon put at another spot

    fun getVal(): Byte = v
}
