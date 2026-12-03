package net.swordie.ms.enums

/**
 * In MAPLE_PLANNER_MODIFIED request types.
 */
enum class MaplePlannerRequest(
    internal val v: Int
) {

    Start(0),
    Complete(1),
    Move(2),
    StartAll(3),
    CompleteAll(4),
    Save(5),
    TypeOrder(6),
    CompleteAllClosed(8);

    fun getVal(): Int = v
    fun hasTab(): Boolean = this != StartAll && this != CompleteAll && this != CompleteAllClosed

    companion object {
        @JvmStatic
        fun getByVal(value: Int): MaplePlannerRequest? = values().firstOrNull { it.v == value }
    }
}
