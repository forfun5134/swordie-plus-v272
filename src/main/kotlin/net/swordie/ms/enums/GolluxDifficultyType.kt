package net.swordie.ms.enums

enum class GolluxDifficultyType(private val v: Byte) {

    Hell(0),
    Hard(1),
    Normal(2),
    Easy(3);

    fun getVal(): Byte = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Byte): GolluxDifficultyType? = values().firstOrNull { it.getVal().toInt() == `val`.toInt() }
    }

}
