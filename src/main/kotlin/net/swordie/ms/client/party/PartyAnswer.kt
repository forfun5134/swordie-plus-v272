package net.swordie.ms.client.party

/** The client's answer to a party invite or join request (PARTY_RESULT in: type, answer int, party id int). */
enum class PartyAnswer(private val v: Int) {
    SHOWN(0),
    BLOCKED(1),
    BUSY(2),
    ALREADY_INVITED(3),
    DECLINED(4),
    ACCEPTED(5);

    fun getVal(): Int = v

    companion object {
        /** Reply types: to an invite dialog (types 4 and 8 of PARTY_RESULT out) and to a join request (type 5). */
        const val REPLY_INVITE: Int = 47
        const val REPLY_JOIN_REQUEST: Int = 48
        const val REPLY_APPLY: Int = 49

        /** @return the answer with this value, or null */
        @JvmStatic
        fun fromVal(`val`: Int): PartyAnswer? = entries.firstOrNull { it.getVal() == `val` }

        @JvmStatic
        fun isReplyType(type: Int): Boolean = type in REPLY_INVITE..REPLY_APPLY
    }
}
