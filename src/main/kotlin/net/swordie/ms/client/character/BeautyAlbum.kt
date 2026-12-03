package net.swordie.ms.client.character

import java.util.Arrays

/**
 * A character's Beauty Album (saved hair, face and skin slots) and Angelic Buster's dress-up look.
 * Slot codes are the client's: 20000 + i face, 30000 + i hair, 40000 + i skin. Empty slots are -1.
 */
class BeautyAlbum(private val charId: Int) {

    private var hairs: IntArray = empty(START_SLOTS)
    private var faces: IntArray = empty(START_SLOTS)
    private var skins: IntArray = empty(START_SKIN_SLOTS)
    private var dressFace: Int = 0
    private var dressHair: Int = 0
    private var dressSkin: Int = 0
    private var dressOn: Boolean = false

    /** The slot array of an album type, or null for a type this album does not keep. */
    fun slots(type: Int): IntArray? = when (type) {
        HAIR -> hairs
        FACE -> faces
        SKIN -> skins
        else -> null
    }

    fun setSlots(type: Int, arr: IntArray) {
        when (type) {
            HAIR -> hairs = arr
            FACE -> faces = arr
            SKIN -> skins = arr
        }
    }

    fun maxSlots(type: Int): Int = if (type == SKIN) MAX_SKIN_SLOTS else MAX_SLOTS

    /** @return the id in that slot, or -1 */
    fun get(code: Int): Int {
        val arr = slots(typeOf(code))
        val i = slotOf(code)
        return if (arr != null && i >= 0 && i < arr.size) arr[i] else -1
    }

    fun set(code: Int, id: Int): Boolean {
        val arr = slots(typeOf(code))
        val i = slotOf(code)
        if (arr == null || i < 0 || i >= arr.size) {
            return false
        }
        arr[i] = id
        return true
    }

    fun isFull(type: Int): Boolean {
        val arr = slots(type) ?: return false
        return arr.none { it < 0 }
    }

    /** Grows every type to its cap. @return true if any grew */
    fun openAll(): Boolean {
        var grew = false
        for (type in intArrayOf(HAIR, FACE, SKIN)) {
            val arr = slots(type)!!
            if (arr.size < maxSlots(type)) {
                val grown = Arrays.copyOf(arr, maxSlots(type))
                Arrays.fill(grown, arr.size, grown.size, -1)
                setSlots(type, grown)
                grew = true
            }
        }
        return grew
    }

    /** Adds [EXTEND_STEP] free slots, up to the cap. @return true if it grew */
    fun extend(type: Int): Boolean = extend(type, EXTEND_STEP)

    /** Adds [count] free slots, up to the cap. @return true if it grew */
    fun extend(type: Int, count: Int): Boolean {
        val arr = slots(type) ?: return false
        if (arr.size >= maxSlots(type)) {
            return false
        }
        val n = minOf(maxSlots(type), arr.size + count)
        val grown = Arrays.copyOf(arr, n)
        Arrays.fill(grown, arr.size, n, -1)
        setSlots(type, grown)
        return true
    }

    fun getCharId(): Int = charId

    fun getDressFace(): Int = dressFace

    fun setDressFace(dressFace: Int) {
        this.dressFace = dressFace
    }

    fun getDressHair(): Int = dressHair

    fun setDressHair(dressHair: Int) {
        this.dressHair = dressHair
    }

    fun getDressSkin(): Int = dressSkin

    fun setDressSkin(dressSkin: Int) {
        this.dressSkin = dressSkin
    }

    fun isDressOn(): Boolean = dressOn

    fun setDressOn(dressOn: Boolean) {
        this.dressOn = dressOn
    }

    companion object {
        const val FACE: Int = 2
        const val HAIR: Int = 3
        const val SKIN: Int = 4
        const val START_SLOTS: Int = 9
        const val START_SKIN_SLOTS: Int = 6
        const val MAX_SLOTS: Int = 60
        const val MAX_SKIN_SLOTS: Int = 30
        const val EXTEND_STEP: Int = 3

        private const val CODE_TYPE_STEP = 10000

        private fun empty(n: Int): IntArray {
            val arr = IntArray(n)
            Arrays.fill(arr, -1)
            return arr
        }

        @JvmStatic
        fun typeOf(code: Int): Int = code / CODE_TYPE_STEP

        /** The slot of a slot code. */
        @JvmStatic
        fun slotOf(code: Int): Int = code % CODE_TYPE_STEP

        /** The slot code of slot [i] of that album type. */
        @JvmStatic
        fun codeOf(type: Int, i: Int): Int = type * CODE_TYPE_STEP + i
    }
}
