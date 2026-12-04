package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 10/5/2018.
 */
enum class ApiTokenResultType(private val v: Int) {

    Success(0),
    InvalidUserPassCombination(1),
    TooManyRequest(2),
    WrongVersion(3),
    WrongWZFiles(4),
    Banned(5),
    AlreadyLogin(6);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): ApiTokenResultType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
