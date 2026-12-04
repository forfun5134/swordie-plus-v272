package net.swordie.ms.client.character.damage

/**
 * The three-seed generator GMS uses for damage, miss chance and the like.
 * http://forum.ragezone.com/f427/implement-damage-calculation-damage-check-1080336/
 *
 * The shifts are on the long values and the masks make them 32-bit, so this stays on Long and masks rather than
 * moving to Int: the intermediate results are wider than an int.
 */
class Rand32 {

    private var seed1: Long = 0
    private var seed2: Long = 0
    private var seed3: Long = 0

    private var oldSeed1: Long = 0
    private var oldSeed2: Long = 0
    private var oldSeed3: Long = 0

    fun getSeed1(): Long = seed1

    fun getSeed2(): Long = seed2

    fun getSeed3(): Long = seed3

    fun random(): Long {
        val seed1 = getSeed1()
        val seed2 = getSeed2()
        val seed3 = getSeed3()

        oldSeed1 = seed1
        oldSeed2 = seed2
        oldSeed3 = seed3

        val newSeed1 = (seed1 shl 12) xor (seed1 ushr 19) xor (((seed1 ushr 6) xor (seed1 shl 12)) and 0x1FFF)
        val newSeed2 = 16 * seed2 xor (seed2 ushr 25) xor ((16 * seed2 xor (seed2 ushr 23)) and 0x7F)
        val newSeed3 = (seed3 ushr 11) xor (seed3 shl 17) xor (((seed3 ushr 8) xor (seed3 shl 17)) and 0x1FFFFF)

        this.seed1 = newSeed1 and 0xFFFFFFFFL
        this.seed2 = newSeed2 and 0xFFFFFFFFL
        this.seed3 = newSeed3 and 0xFFFFFFFFL
        return (newSeed1 xor newSeed2 xor newSeed3) and 0xFFFFFFFFL
    }

    /**
     * A float in [0, 1). The Java expression was `(0x7fffff & random() | 0x3F800000) - 1f`, an int result promoted to
     * float, so the mask and the constant stay ints here and the subtraction happens on the int.
     */
    fun randomFloat(): Float {
        val bits = (0x7FFFFF and random().toInt()) or 0x3F800000
        return bits - 1.0f
    }

    fun seed(s1: Int, s2: Int, s3: Int) {
        seed1 = (s1.toLong() and 0xFFFFFFFFL) or 0x100000
        oldSeed1 = (s1.toLong() and 0xFFFFFFFFL) or 0x100000

        seed2 = (s2.toLong() and 0xFFFFFFFFL) or 0x1000
        oldSeed2 = (s2.toLong() and 0xFFFFFFFFL) or 0x1000

        seed3 = (s3.toLong() and 0xFFFFFFFFL) or 0x10
        oldSeed3 = (s3.toLong() and 0xFFFFFFFFL) or 0x10
    }

    fun setRawSeed(s1: Long, s2: Long, s3: Long) {
        seed1 = s1
        oldSeed1 = s1

        seed2 = s2
        oldSeed2 = s2

        seed3 = s3
        oldSeed3 = s3
    }

    fun rollBack() {
        seed1 = oldSeed1
        seed2 = oldSeed2
        seed3 = oldSeed3
    }
}
