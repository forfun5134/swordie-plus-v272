package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 10/10/2018.
 */
enum class LegionType(private val v: Int) {

    Req_ChangeBoard(8);

    fun getVal(): Int = v
}
