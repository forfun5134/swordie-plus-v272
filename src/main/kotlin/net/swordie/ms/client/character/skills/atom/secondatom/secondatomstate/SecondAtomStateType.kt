package net.swordie.ms.client.character.skills.atom.secondatom.secondatomstate

/** What a second atom does instead of flying straight. */
enum class SecondAtomStateType(private val v: Int) {
    ChaseUser(1);

    fun getVal(): Int = v
}
