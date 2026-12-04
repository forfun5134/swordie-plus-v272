package net.swordie.ms.client.quicktimeevent

import net.swordie.ms.util.Util

/**
 * Created on 02/02/2022.
 *
 * @author Asura
 */
class QuickTimeEvent {

    private val arrowInputs: MutableList<ArrowInput>

    constructor(vararg arrowInputs: ArrowInput) {
        this.arrowInputs = arrowInputs.toMutableList()
    }

    constructor(arrowInputs: MutableList<ArrowInput>) {
        this.arrowInputs = arrowInputs
    }

    fun getArrowInputs(): MutableList<ArrowInput> = arrowInputs

    companion object {
        @JvmStatic
        fun generateRandom(amount: Int): QuickTimeEvent {
            val arrowInputs = arrayOf(ArrowInput.UP, ArrowInput.RIGHT, ArrowInput.DOWN, ArrowInput.LEFT)

            val list = ArrayList<ArrowInput>()
            for (i in 0 until amount) {
                list.add(Util.getRandomFromCollection(arrowInputs)!!)
            }

            return QuickTimeEvent(list)
        }
    }
}
