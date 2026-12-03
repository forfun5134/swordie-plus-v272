package net.swordie.ms.connection.api

/** The launcher's request opcodes. */
enum class ApiInHeader(private val v: Int) {
    REQUEST_TOKEN(100), // the v232 launcher's login: answered with WrongVersion
    CREATE_ACCOUNT_REQUEST(101),
    REQUEST_TOKEN_X64(102),
    REQUEST_ACCOUNT_DATA_X64(103),
    LOGOUT_REQUEST(104);

    fun getVal(): Int = v

    companion object {
        /** @return the header with this opcode, or null */
        @JvmStatic
        fun getByVal(op: Int): ApiInHeader? = entries.firstOrNull { it.getVal() == op }

        /** @return the header with this opcode, or null */
        @JvmStatic
        fun getInHeaderByOp(op: Int): ApiInHeader? = getByVal(op)

        /** @return the header with this opcode, or null */
        @JvmStatic
        fun getInHeaderByOp(op: Short): ApiInHeader? = getByVal(op.toInt())
    }
}
