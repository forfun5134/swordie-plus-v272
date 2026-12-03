package net.swordie.ms.client.character.items

/**
 * Created on 20/9/2018.
 */
enum class RequiredJob(private val v: Int) {
    Beginner(-1),
    AnyJob(0),
    Warrior(0x1),
    Magician(0x2),
    Bowman(0x4),
    Thief(0x8),
    Pirate(0x10),

    ;

    fun getVal(): Int = v
}
