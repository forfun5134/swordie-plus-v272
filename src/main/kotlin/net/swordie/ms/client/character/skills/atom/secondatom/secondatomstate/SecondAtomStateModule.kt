package net.swordie.ms.client.character.skills.atom.secondatom.secondatomstate

/** Makes the module for a second atom's state, and names a module's state. */
object SecondAtomStateModule {

    @JvmStatic
    fun getStateByType(type: SecondAtomStateType?): ISecondAtomState? = when (type) {
        SecondAtomStateType.ChaseUser -> SecondAtomChaseUser()
        else -> null
    }

    @JvmStatic
    fun getTypeByState(state: ISecondAtomState?): SecondAtomStateType? {
        if (state == null) {
            return null
        }

        if (state.javaClass == SecondAtomChaseUser::class.java) {
            return SecondAtomStateType.ChaseUser
        }

        return null
    }
}
