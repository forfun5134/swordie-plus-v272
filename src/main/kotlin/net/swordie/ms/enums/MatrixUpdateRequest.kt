package net.swordie.ms.enums

/**
 * @author Sjonnie
 * Created on 10/2/2018.
 */
enum class MatrixUpdateRequest(
    internal var v: Int
) {

    Activate(0),
    Deactivate(1),
    Swap(2),
    Enhance(4),
    Disassemble(5),
    DisassembleGroup(7),
    CraftNode(9),
    EnhanceSlot(11),
    ExpandSlot(12),
    EnhanceReset(13),
    LockRecord(15),
    UnlockRecord(16);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(value: Int): MatrixUpdateRequest? = values().firstOrNull { it.v == value }
    }
}
